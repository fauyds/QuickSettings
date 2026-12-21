package com.example.ui.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import android.media.AudioManager
import com.example.data.PanelPreferences
import com.example.model.BrightnessTileSliderStyle
import com.example.model.ComplicationLayoutStyle
import com.example.model.ComplicationSizeBucket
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
import com.example.model.TileState
import com.example.model.VisualizerComplicationStyle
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
import kotlinx.coroutines.launch

/**
 * Renders an authentic tile composable at its true realistic grid dimensions and scales it
 * proportionally ONLY when it exceeds the popup preview viewport width or max height.
 */
@Composable
internal fun ScaledRealTilePreviewBox(
    realWidthDp: Dp,
    realHeightDp: Dp,
    maxViewportHeightDp: Dp = 240.dp,
    modifier: Modifier = Modifier,
    content: @Composable (renderWidth: Dp, renderHeight: Dp) -> Unit
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val metrics = computeRealisticTilePreviewMetrics(
            realTileWidthDp = realWidthDp,
            realTileHeightDp = realHeightDp,
            availableWidthDp = maxWidth,
            maxViewportHeightDp = maxViewportHeightDp
        )
        Box(
            modifier = Modifier.size(width = metrics.displayWidthDp, height = metrics.displayHeightDp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .requiredSize(width = metrics.renderWidthDp, height = metrics.renderHeightDp)
                    .graphicsLayer {
                        scaleX = metrics.scale
                        scaleY = metrics.scale
                    },
                contentAlignment = Alignment.Center
            ) {
                content(metrics.renderWidthDp, metrics.renderHeightDp)
            }
        }
    }
}

private enum class TileCustomizeTab(
    val id: String,
    val label: String,
    val compactLabel: String,
    val icon: ImageVector
) {
    MEDIA_4X1("media_4x1", "Media 4×1", "Media", Icons.Default.PlayArrow),
    SHAPE("shape", "Shape & Corners", "Shape", Icons.Default.Widgets),
    STYLE("style", "Tile Style", "Style", Icons.Default.Palette),
    INSIDE("inside", "Inside", "Inside", Icons.Default.Layers)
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
    onSelectInactiveShape: ((String?) -> Unit)? = null,
    onCopyTileStyle: (() -> Unit)? = null,
    previewSingleCellWidthDp: Dp? = null,
    previewTileWidthDp: Dp? = null,
    previewTileHeightDp: Dp? = null,
    previewShapeWidthDp: Dp? = null,
    previewShapeHeightDp: Dp? = null,
    previewColumns: Int = 4,
    embeddedInSplitPane: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val allShapes by QsShapeManager.allShapes.collectAsState()

    val useQqsStyling = LocalUseQqsTileStyling.current
    val isLandscapeQs = !useQqsStyling && currentEffectiveTileStylingScope() == TileStylingScope.LANDSCAPE_QS
    val previewScope = when {
        useQqsStyling -> TileStylingScope.QQS
        isLandscapeQs -> TileStylingScope.LANDSCAPE_QS
        else -> TileStylingScope.PORTRAIT_QS
    }
    val qqsGlobal by PanelPreferences.qqsGlobalTileSettings.collectAsState()
    val qsLandscapeLayout by PanelPreferences.qsLandscapeLayout.collectAsState()

    val qsGlobalInsideIconPos by PanelPreferences.tileInsideIconPosition.collectAsState()
    val qsGlobalIconBgEnabled by PanelPreferences.tileIconBgEnabled.collectAsState()
    val qsGlobalIconBgUseRounded by PanelPreferences.tileIconBgUseRounded.collectAsState()
    val qsGlobalIconBgCornerDp by PanelPreferences.tileIconBgCornerDp.collectAsState()
    val qsGlobalIconBgShapeId by PanelPreferences.tileIconBgShapeId.collectAsState()
    val qsGlobalIconBgStyle by PanelPreferences.tileIconBgStyle.collectAsState()
    val qsGlobalHideLabels by PanelPreferences.disableLabelsInExpanded.collectAsState()
    val qsGlobalLabelsInside by PanelPreferences.tileLabelsInside.collectAsState()
    val qsGlobalHideSubtitles by PanelPreferences.hideTileSubtitles.collectAsState()
    val qsGlobalHideWidgetSubtitles by PanelPreferences.hideWidgetSubtitles.collectAsState()
    val qsGlobalSubtitlesInside by PanelPreferences.tileSubtitlesInside.collectAsState()
    val qsGlobalInsideLabelPos by PanelPreferences.tileInsideLabelPosition.collectAsState()
    val qsGlobalInsideIconSizeDp by PanelPreferences.tileInsideIconSizeDp.collectAsState()
    val qsGlobalInsideLabelSizeSp by PanelPreferences.tileInsideLabelSizeSp.collectAsState()
    val qsGlobalInsideIconOffsetPaddingDp by PanelPreferences.tileInsideIconOffsetPaddingDp.collectAsState()
    val qsGlobalInsideLabelOffsetPaddingDp by PanelPreferences.tileInsideLabelOffsetPaddingDp.collectAsState()
    val qsGlobalWidgetWidthScale by PanelPreferences.appWidgetWidthScale.collectAsState()
    val qsGlobalComplicationWidthScale by PanelPreferences.complicationWidthScale.collectAsState()

    val globalInsideIconPos = when {
        useQqsStyling -> qqsGlobal.iconPosition
        isLandscapeQs -> qsLandscapeLayout.globalSettings.iconPosition
        else -> qsGlobalInsideIconPos
    }
    val globalIconBgEnabled = when {
        useQqsStyling -> qqsGlobal.iconBgEnabled
        isLandscapeQs -> qsLandscapeLayout.globalSettings.iconBgEnabled
        else -> qsGlobalIconBgEnabled
    }
    val globalIconBgUseRounded = when {
        useQqsStyling -> qqsGlobal.iconBgUseRounded
        isLandscapeQs -> qsLandscapeLayout.globalSettings.iconBgUseRounded
        else -> qsGlobalIconBgUseRounded
    }
    val globalIconBgCornerDp = when {
        useQqsStyling -> qqsGlobal.iconBgCornerDp
        isLandscapeQs -> qsLandscapeLayout.globalSettings.iconBgCornerDp
        else -> qsGlobalIconBgCornerDp
    }
    val globalIconBgShapeId = when {
        useQqsStyling -> qqsGlobal.iconBgShapeId
        isLandscapeQs -> qsLandscapeLayout.globalSettings.iconBgShapeId
        else -> qsGlobalIconBgShapeId
    }
    val globalIconBgStyle = when {
        useQqsStyling -> qqsGlobal.iconBgStyle
        isLandscapeQs -> qsLandscapeLayout.globalSettings.iconBgStyle
        else -> qsGlobalIconBgStyle
    }
    val globalHideLabels = when {
        useQqsStyling -> qqsGlobal.hideLabels
        isLandscapeQs -> qsLandscapeLayout.globalSettings.hideLabels
        else -> qsGlobalHideLabels
    }
    val globalLabelsInside = when {
        useQqsStyling -> qqsGlobal.labelsInside
        isLandscapeQs -> qsLandscapeLayout.globalSettings.labelsInside
        else -> qsGlobalLabelsInside
    }
    val globalHideSubtitles = when {
        useQqsStyling -> qqsGlobal.hideSubtitles
        isLandscapeQs -> qsLandscapeLayout.globalSettings.hideSubtitles
        else -> qsGlobalHideSubtitles
    }
    val globalHideWidgetSubtitles = when {
        useQqsStyling -> qqsGlobal.hideWidgetSubtitles
        isLandscapeQs -> qsLandscapeLayout.globalSettings.hideWidgetSubtitles
        else -> qsGlobalHideWidgetSubtitles
    }
    val globalSubtitlesInside = when {
        useQqsStyling -> qqsGlobal.subtitlesInside
        isLandscapeQs -> qsLandscapeLayout.globalSettings.subtitlesInside
        else -> qsGlobalSubtitlesInside
    }
    val globalInsideLabelPos = when {
        useQqsStyling -> qqsGlobal.labelPosition
        isLandscapeQs -> qsLandscapeLayout.globalSettings.labelPosition
        else -> qsGlobalInsideLabelPos
    }
    val globalInsideIconSizeDp = when {
        useQqsStyling -> qqsGlobal.iconSizeDp
        isLandscapeQs -> qsLandscapeLayout.globalSettings.iconSizeDp
        else -> qsGlobalInsideIconSizeDp
    }
    val globalInsideLabelSizeSp = when {
        useQqsStyling -> qqsGlobal.labelSizeSp
        isLandscapeQs -> qsLandscapeLayout.globalSettings.labelSizeSp
        else -> qsGlobalInsideLabelSizeSp
    }
    val globalInsideIconOffsetPaddingDp = when {
        useQqsStyling -> qqsGlobal.iconOffsetPaddingDp
        isLandscapeQs -> qsLandscapeLayout.globalSettings.iconOffsetPaddingDp
        else -> qsGlobalInsideIconOffsetPaddingDp
    }
    val globalInsideLabelOffsetPaddingDp = when {
        useQqsStyling -> qqsGlobal.labelOffsetPaddingDp
        isLandscapeQs -> qsLandscapeLayout.globalSettings.labelOffsetPaddingDp
        else -> qsGlobalInsideLabelOffsetPaddingDp
    }
    val globalWidgetWidthScale = when {
        useQqsStyling -> qqsGlobal.appWidgetWidthScale
        isLandscapeQs -> qsLandscapeLayout.globalSettings.appWidgetWidthScale
        else -> qsGlobalWidgetWidthScale
    }
    val globalComplicationWidthScale = when {
        useQqsStyling -> qqsGlobal.complicationWidthScale
        isLandscapeQs -> qsLandscapeLayout.globalSettings.complicationWidthScale
        else -> qsGlobalComplicationWidthScale
    }

    val effectiveIconPos = currentInsideStyle?.iconPosition ?: globalInsideIconPos
    val effectiveIconBgEnabled = currentInsideStyle?.iconBgEnabled ?: globalIconBgEnabled
    val effectiveIconBgUseRounded = currentInsideStyle?.iconBgUseRounded ?: globalIconBgUseRounded
    val effectiveIconBgCornerDp = (currentInsideStyle?.iconBgCornerDp ?: globalIconBgCornerDp).coerceIn(0f, 28f)
    val effectiveIconBgShapeId = currentInsideStyle?.iconBgShapeId?.takeIf { it.isNotBlank() } ?: globalIconBgShapeId
    val effectiveIconBgStyle = currentInsideStyle?.iconBgStyle ?: globalIconBgStyle
    val effectiveHideLabels = currentInsideStyle?.hideLabel ?: globalHideLabels
    val effectiveLabelsInside = currentInsideStyle?.labelsInside ?: globalLabelsInside
    val isAppWidget = isAppWidgetTileId(tile.id)
    val isComplicationTileAny = !isAppWidget && isComplicationAnyTile(tile)
    val effectiveHideSubtitles = currentInsideStyle?.hideSubtitle
        ?: if (isAppWidget) (globalHideWidgetSubtitles || globalHideSubtitles) else globalHideSubtitles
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
    val isMediaLong = isMediaLongComplicationTile(tile.id, colSpan, rowSpan)
    val context = LocalContext.current
    val isBatteryWidget = isBatteryWidgetTile(tile.id, colSpan, rowSpan)
    val isBatteryVertical = isBattery1x2Tile(tile.id, colSpan, rowSpan)
    val richCompKind = resolveRichComplicationWidgetKind(tile.id, colSpan, rowSpan)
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
    val qsGlobalTileStyle by PanelPreferences.globalTileStyle.collectAsState()
    val globalTileStyle = when {
        useQqsStyling -> qqsGlobal.globalTileStyle
        isLandscapeQs -> qsLandscapeLayout.globalSettings.globalTileStyle
        else -> qsGlobalTileStyle
    }
    val resolvedLargeStyle = currentLargeStyle ?: LargeTileCustomStyle()
    val effectiveMediaLongStyle = if (isMediaLong) {
        resolveMediaLongComplicationStyle(currentLargeStyle, globalTileStyle)
    } else {
        com.example.model.MediaLongComplicationStyle.DEFAULT
    }
    val isMediaWidget = isMedia4x1 ||
        isMedia2x2 ||
        isMedia4x2 ||
        (isMediaLong && (colSpan >= 3 || effectiveMediaLongStyle != com.example.model.MediaLongComplicationStyle.DEFAULT))
    val isVisualizerComplication = isVisualizerComplicationId(tile.id)
    val isAnyComplication = isVisualizerComplication ||
        isComplicationTileAny ||
        isComplicationSlider ||
        isMediaWidget ||
        isBatteryWidget ||
        richCompKind != null
    val compSizeBucket = remember(colSpan, rowSpan) {
        ComplicationSizeBucket.fromSpan(colSpan, rowSpan)
    }
    val qqsRow2x1Config = resolveQqsRow2x1ComplicationConfig(
        tile = tile,
        colSpan = colSpan,
        rowSpan = rowSpan,
        perTileLargeStyle = currentLargeStyle,
        globalLargeStyle = globalTileStyle
    )
    val effectiveCompLayoutStyle = resolveEffectiveComplicationLayoutStyle(
        tile = tile,
        colSpan = colSpan,
        rowSpan = rowSpan,
        perTileLargeStyle = currentLargeStyle,
        globalLargeStyle = globalTileStyle
    )
    val effectiveVisualizerConfig = resolveVisualizerConfig(
        perTileLargeStyle = currentLargeStyle,
        globalLargeStyle = globalTileStyle
    )
    val liveVisualizerFrame by com.example.service.AudioVisualizerCaptureEngine.frame.collectAsState()
    val requestVisualizerPermission = rememberRequestAudioPermissionAction()

    val isStandardDefaultSliderOrMedia = isLargeTile &&
        effectiveCompLayoutStyle == ComplicationLayoutStyle.DEFAULT &&
        !qqsRow2x1Config.enabled && (
            isComplicationSlider ||
                isMediaWidget ||
                tile.id == BRIGHTNESS_COMPLICATION_TILE_ID ||
                tile.id == BRIGHTNESS_COMPLICATION_ALT_TILE_ID ||
                tile.id == VOLUME_COMPLICATION_TILE_ID ||
                tile.id == VOLUME_COMPLICATION_ALT_TILE_ID ||
                isMediaComplicationId(tile.id)
        )

    val hideInsideTabForStandardCustomComp = isLargeTile &&
        effectiveCompLayoutStyle == ComplicationLayoutStyle.DEFAULT &&
        !qqsRow2x1Config.enabled &&
        richCompKind == RichComplicationWidgetKind.TIMER

    val isTileGrid4Slot = com.example.model.isTileGrid4SlotComplicationId(tile.id)
    val isComplicationGrid = com.example.model.isComplicationGridComplicationId(tile.id)
    val isAppLauncherComp = com.example.model.isAppLauncherComplicationId(tile.id)
    val isExpandableFolder = com.example.model.isExpandableRowComplicationId(tile.id)
    val isTitleNameComp = com.example.model.isTextNameComplicationId(tile.id)
    val isPhotoComp = com.example.model.isPhotoComplicationId(tile.id)
    val isClipboardComp = com.example.model.isClipboardSnippetComplicationId(tile.id)
    val isNoteComp = com.example.model.complicationBaseId(tile.id) == com.example.model.COMP_NOTES_BASE_ID
    val isRandomizerComp = com.example.model.isRandomizerComplicationId(tile.id)
    val isTiltFluidComp = com.example.model.isTiltFluidComplicationId(tile.id)
    val isBatteryAny = isBatteryWidget || isBatteryComplicationId(tile.id)
    val tileGridLiveSnap by ComplicationDataHub.snapshot.collectAsState()
    val defaultFolderSpan = remember(colSpan, rowSpan) {
        com.example.model.FolderSpanCategory.fromSpan(colSpan, rowSpan)
    }

    val availableTabs = remember(
        isAnyComplication,
        isVisualizerComplication,
        isComplicationSlider,
        isMedia4x1,
        isMediaWidget,
        isBatteryWidget,
        isTileGrid4Slot,
        isComplicationGrid,
        richCompKind,
        isAppWidget,
        isSquareAspect,
        hideInsideTabForStandardCustomComp
    ) {
        buildList {
            if (isMedia4x1) {
                add(TileCustomizeTab.MEDIA_4X1)
                add(TileCustomizeTab.STYLE)
            } else if (isComplicationSlider || isVisualizerComplication || isMediaWidget || isBatteryWidget || isTileGrid4Slot || isComplicationGrid || richCompKind != null || isAppWidget) {
                add(TileCustomizeTab.STYLE)
            } else if (isSquareAspect) {
                add(TileCustomizeTab.SHAPE)
                add(TileCustomizeTab.STYLE)
            } else {
                add(TileCustomizeTab.STYLE)
            }
            if (!hideInsideTabForStandardCustomComp) {
                add(TileCustomizeTab.INSIDE)
            }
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

    var isPreviewExpanded by remember(tile.id) { mutableStateOf(true) }
    var previewRegularStateActive by remember(tile.id) {
        mutableStateOf(tile.state != TileState.INACTIVE)
    }

    // Compute realistic grid dimensions for this tile (preferring live EditModeTileStudio measurements)
    val qsAdvancedSpacingDp by PanelPreferences.advancedTileSpacingDp.collectAsState()
    val qsAdvancedTileHeightPref by PanelPreferences.advancedTileHeightDp.collectAsState()
    val advancedSpacingDp = when {
        useQqsStyling -> qqsGlobal.tileSpacingDp
        isLandscapeQs -> qsLandscapeLayout.globalSettings.tileSpacingDp
        else -> qsAdvancedSpacingDp
    }
    val advancedTileHeightPref = when {
        useQqsStyling -> qqsGlobal.tileHeightDp
        isLandscapeQs -> qsLandscapeLayout.globalSettings.tileHeightDp
        else -> qsAdvancedTileHeightPref
    }
    val fallbackCellW = (previewSingleCellWidthDp ?: 78.dp).coerceAtLeast(52.dp)
    val fallbackGap = advancedSpacingDp.coerceIn(
        PanelPreferences.MIN_ADVANCED_TILE_SPACING_DP,
        PanelPreferences.MAX_ADVANCED_TILE_SPACING_DP
    ).dp
    val fallbackRowH = resolveEffectiveAdvancedRowHeightDp(
        advancedModeEnabled = true,
        customTileHeightDp = advancedTileHeightPref,
        disableLabels = effectiveHideLabels,
        labelsInside = effectiveLabelsInside,
        defaultWithLabelsDp = 96.dp,
        hideSubtitles = effectiveHideSubtitles,
        subtitlesInside = effectiveSubtitlesInside
    )
    val realisticTileW = previewTileWidthDp
        ?: (fallbackCellW * colSpan.coerceAtLeast(1) + fallbackGap * (colSpan - 1).coerceAtLeast(0))
    val realisticTileH = previewTileHeightDp
        ?: (fallbackRowH * rowSpan.coerceAtLeast(1) + fallbackGap * (rowSpan - 1).coerceAtLeast(0))
    val previewNoOutsideLabel = useQqsStyling || effectiveHideLabels || effectiveLabelsInside
    val previewHasOutsideSubtitle = isTileOutsideSubtitleShown(
        tile = tile,
        colSpan = colSpan,
        rowSpan = rowSpan,
        advancedModeEnabled = true,
        globalDisableLabels = globalHideLabels,
        globalHideSubtitles = globalHideSubtitles,
        globalSubtitlesInside = globalSubtitlesInside,
        perTileInsideStyles = currentInsideStyle?.let { mapOf(tile.id to it) } ?: emptyMap(),
        globalHideWidgetSubtitles = globalHideWidgetSubtitles
    )
    val previewNoOutsideText = previewNoOutsideLabel && !previewHasOutsideSubtitle
    val previewBaseShapeSize = computeAdvancedBaseShapeSize(
        columns = previewColumns,
        cellWidth = fallbackCellW,
        hideLabels = previewNoOutsideText
    )
    val computedShapePair = computeAdvancedShapeBoxSize(
        tileWidth = realisticTileW,
        tileHeight = realisticTileH,
        singleCellWidth = fallbackCellW,
        singleCellHeight = fallbackRowH,
        baseShapeSize = previewBaseShapeSize,
        isSquareAspect = isSquareAspect,
        noOutsideLabel = previewNoOutsideText,
        hasCustomTileHeight = hasCustomRowHeight,
        reserveSubtitleSpace = previewHasOutsideSubtitle
    )
    val baseRealisticShapeW = previewShapeWidthDp ?: computedShapePair.first
    val previewWidthScale = resolveEffectiveTileWidthScale(
        tile = tile,
        perTileLargeStyle = resolvedLargeStyle,
        globalWidgetWidthScale = globalWidgetWidthScale,
        globalComplicationWidthScale = globalComplicationWidthScale
    )
    val realisticShapeW = applyWidthScaleToShapeWidth(baseRealisticShapeW, previewWidthScale)
    val realisticShapeH = previewShapeHeightDp ?: computedShapePair.second
    val previewElementAccent = com.example.ui.theme.getQsTilesElementColor(isDark)
    val previewInactiveElementColor = com.example.ui.theme.getInactiveTilesElementColor(isDark)

    val hasAnyCustomXmlShape = !currentPerTileShapeId.isNullOrBlank() || !currentPerTileInactiveShapeId.isNullOrBlank()
    val hasAnyOverride =
        (isSquareAspect && !isBrightness2x2 && !isVolume2x2 && !isMedia2x2 && !isMedia4x2 && !isBatteryWidget && richCompKind == null && !isAppWidget && hasAnyCustomXmlShape) ||
            !resolvedLargeStyle.isDefault ||
            (currentCornerStyle != null && !currentCornerStyle.isDefault) ||
            (currentInsideStyle != null && !currentInsideStyle.isDefault) ||
            (isComplicationSlider && currentBrightnessSliderStyle != BrightnessTileSliderStyle.MATERIAL_3) ||
            (isVolume2x2 && currentVolume2x2Variant != Volume2x2Variant.SLIDER_STEPPER) ||
            (isMedia4x1 && !currentMedia4x1Config.isDefault)

    val tileKindLabel = when {
        isAppWidget -> "App Widget"
        isVisualizerComplication -> "Visualizer"
        isMedia4x1 -> "Media Strip"
        isAnyComplication -> "Complication"
        else -> "Quick Tile"
    }

    val compStyleHasOverride = if (isMediaLong) {
        resolvedLargeStyle.mediaLongStyleId != null
    } else if (isVisualizerComplication) {
        resolvedLargeStyle.visualizerStyleId != null ||
            resolvedLargeStyle.visualizerDensity != null ||
            resolvedLargeStyle.visualizerRoundedCaps != null
    } else {
        resolvedLargeStyle.complicationSizeStyles.containsKey(compSizeBucket.id) ||
            (compSizeBucket == ComplicationSizeBucket.WIDE_2X1 && (
                resolvedLargeStyle.useQqsRow2x1Style != null ||
                    resolvedLargeStyle.qqsRow2x1HorizontalLine != null ||
                    resolvedLargeStyle.qqsRow2x1PerimeterProgress != null
                ))
    }

    val tabItems = remember(
        availableTabs,
        compStyleHasOverride,
        isComplicationSlider,
        currentBrightnessSliderStyle,
        isVolume2x2,
        currentVolume2x2Variant,
        isMedia4x1,
        currentMedia4x1Config,
        isSquareAspect,
        isBrightness2x2,
        isMedia2x2,
        isMedia4x2,
        isTileGrid4Slot,
        isComplicationGrid,
        isAppLauncherComp,
        tileGridLiveSnap,
        richCompKind,
        isAppWidget,
        isVisualizerComplication,
        isBatteryWidget,
        hasAnyCustomXmlShape,
        currentCornerStyle,
        resolvedLargeStyle,
        currentInsideStyle
    ) {
        val sliderHasOverride = (isComplicationSlider && currentBrightnessSliderStyle != BrightnessTileSliderStyle.MATERIAL_3) ||
            (isVolume2x2 && currentVolume2x2Variant != Volume2x2Variant.SLIDER_STEPPER)
        val mediaHasOverride = isMedia4x1 && !currentMedia4x1Config.isDefault
        val compGridCfg = if (isComplicationGrid) tileGridLiveSnap.complicationGridConfigFor(tile.id) else null
        val compGridContainerHasOverride = compGridCfg != null && (
            compGridCfg.layoutMode != com.example.model.ComplicationGridLayoutMode.GRID ||
                compGridCfg.normalizedSpacingDp != com.example.model.ComplicationGridConfig.DEFAULT_SPACING_DP ||
                !compGridCfg.showBackgroundCard ||
                !compGridCfg.showListDividers
            )
        val gridStyleHasOverride = (isTileGrid4Slot && tileGridLiveSnap.tileGridConfigFor(tile.id).style != com.example.model.TileGridComplicationStyle.SPLIT_QUADRANTS) ||
            (isAppLauncherComp && tileGridLiveSnap.appLauncherFor(tile.id).style != com.example.model.TileGridComplicationStyle.SPLIT_QUADRANTS)
        val shapeHasOverride = (isSquareAspect && !isBrightness2x2 && !isVolume2x2 && !isMedia2x2 && !isMedia4x2 && !isTileGrid4Slot && !isComplicationGrid && !isBatteryWidget && richCompKind == null && !isAppWidget && !isVisualizerComplication && hasAnyCustomXmlShape) ||
            (isSquareAspect && !isTileGrid4Slot && !isComplicationGrid && !isBatteryWidget && currentCornerStyle != null && !currentCornerStyle.isDefault)
        val styleHasOverride = !resolvedLargeStyle.isDefault ||
            compStyleHasOverride ||
            gridStyleHasOverride ||
            sliderHasOverride ||
            ((!isSquareAspect || isTileGrid4Slot || isComplicationGrid || isBatteryWidget) && currentCornerStyle != null && !currentCornerStyle.isDefault)
        val insideHasOverride = (currentInsideStyle != null && !currentInsideStyle.isDefault) ||
            (isAnyComplication && (
                resolvedLargeStyle.hasComplicationInsideOverride ||
                    (isBatteryWidget && resolvedLargeStyle.batteryInsideHeightScale != null) ||
                    (isVisualizerComplication && (resolvedLargeStyle.visualizerEnergy != null || resolvedLargeStyle.visualizerShowTrackInfo != null))
                )) ||
            compGridContainerHasOverride

        availableTabs.map { tab ->
            ExpressiveTabItem(
                value = tab,
                label = if (availableTabs.size >= 3) tab.compactLabel else tab.label,
                icon = tab.icon,
                hasDot = when (tab) {
                    TileCustomizeTab.MEDIA_4X1 -> mediaHasOverride
                    TileCustomizeTab.SHAPE -> shapeHasOverride
                    TileCustomizeTab.STYLE -> styleHasOverride
                    TileCustomizeTab.INSIDE -> insideHasOverride
                },
                testTag = "unified_tile_tab_${tab.id}"
            )
        }
    }

    val isStandardRealTile = !isVisualizerComplication && !isComplicationSlider && !isMediaWidget && !isBatteryWidget && !isTileGrid4Slot && !isComplicationGrid && richCompKind == null && !isAppWidget
    val activePresetSummary = resolvedLargeStyle.preset
    val previewStatusSubtitle = when {
        isVisualizerComplication -> {
            val statusWord = when {
                !liveVisualizerFrame.hasPermission -> "Audio access needed"
                liveVisualizerFrame.isPlaybackActive -> "Live audio"
                else -> "Idle"
            }
            "${effectiveVisualizerConfig.style.label} • $statusWord"
        }
        isTileGrid4Slot -> {
            val gridStyleLabel = tileGridLiveSnap.tileGridConfigFor(tile.id).style.label
            "$gridStyleLabel • ${colSpan}×${rowSpan}"
        }
        isComplicationGrid -> {
            val cg = tileGridLiveSnap.complicationGridConfigFor(tile.id)
            "${cg.layoutMode.label} • ${cg.assignedActiveCount} active • ${colSpan}×${rowSpan}"
        }
        isAppLauncherComp -> {
            val launcherStyleLabel = tileGridLiveSnap.appLauncherFor(tile.id).style.label
            "$launcherStyleLabel • ${colSpan}×${rowSpan}"
        }
        isMediaLong && effectiveMediaLongStyle != com.example.model.MediaLongComplicationStyle.DEFAULT ->
            "${effectiveMediaLongStyle.label} • ${colSpan}×${rowSpan}"
        qqsRow2x1Config.enabled -> buildString {
            append("QQS Row 2×1")
            if (qqsRow2x1Config.useHorizontalLine) append(" • Line")
            if (qqsRow2x1Config.usePerimeterProgress) append(" • Around")
        }
        effectiveCompLayoutStyle != ComplicationLayoutStyle.DEFAULT ->
            "${effectiveCompLayoutStyle.label} • ${colSpan}×${rowSpan}"
        isStandardRealTile && activePresetSummary != LargeTileStylePreset.DEFAULT ->
            "${activePresetSummary.label} style • ${colSpan}×${rowSpan}"
        isStandardRealTile && (!isSquareAspect || usesRounded) ->
            "Rounded (${effectiveActiveCornerDp.roundToInt()} dp) • ${colSpan}×${rowSpan}"
        isStandardRealTile && selectedShapeItem.id != selectedInactiveShapeItem.id ->
            "${selectedShapeItem.label} / ${selectedInactiveShapeItem.label}"
        isStandardRealTile -> selectedShapeItem.label
        else -> "${colSpan}×${rowSpan} live preview"
    }

    val qsGlobalRemoveWidgetBg by PanelPreferences.appWidgetRemoveBackground.collectAsState()
    val qsGlobalWidgetPaddingDp by PanelPreferences.appWidgetContentPaddingDp.collectAsState()
    val globalRemoveWidgetBg = when {
        useQqsStyling -> qqsGlobal.appWidgetRemoveBackground
        isLandscapeQs -> qsLandscapeLayout.globalSettings.appWidgetRemoveBackground
        else -> qsGlobalRemoveWidgetBg
    }
    val globalWidgetPaddingDp = when {
        useQqsStyling -> qqsGlobal.appWidgetContentPaddingDp
        isLandscapeQs -> qsLandscapeLayout.globalSettings.appWidgetContentPaddingDp
        else -> qsGlobalWidgetPaddingDp
    }

    val currentTabCategories: List<ExpressiveCategoryItem> = when (selectedTab) {
        TileCustomizeTab.MEDIA_4X1 -> listOf(
            ExpressiveCategoryItem(
                id = "media_4x1_controls",
                label = "Controls",
                icon = Icons.Default.MusicNote,
                summary = if (currentMedia4x1Config.hideArtwork) "Compact" else "Artwork",
                hasOverride = !currentMedia4x1Config.isDefault,
                testTag = "unified_tile_cat_media_controls"
            ) {
                Media4x1SettingsSection(
                    config = currentMedia4x1Config,
                    onConfigChange = onMedia4x1ConfigChange
                )
            }
        )

        TileCustomizeTab.SHAPE -> listOf(
            ExpressiveCategoryItem(
                id = "tile_corners",
                label = "Corners",
                icon = Icons.Default.BorderOuter,
                summary = if (usesRounded) "${effectiveActiveCornerDp.roundToInt()} dp" else "XML",
                hasOverride = currentCornerStyle != null && !currentCornerStyle.isDefault,
                testTag = "unified_tile_cat_corners"
            ) {
                PerTileCornerControlsContent(
                    isSquareAspect = isSquareAspect,
                    currentCornerStyle = currentCornerStyle,
                    globalReplaceXmlWithRounded = globalReplaceXmlWithRounded,
                    globalActiveCornerDp = globalActiveCornerDp,
                    globalInactiveCornerDp = globalInactiveCornerDp,
                    onCornerStyleChange = onCornerStyleChange,
                    tagPrefix = "per_tile_shape"
                )
            },
            ExpressiveCategoryItem(
                id = "tile_xml_shape",
                label = "Shapes",
                icon = Icons.Default.Widgets,
                summary = if (shapeTarget == PerTileShapeTarget.INACTIVE) {
                    selectedInactiveShapeItem.label
                } else {
                    selectedShapeItem.label
                },
                hasOverride = hasAnyCustomXmlShape,
                testTag = "unified_tile_cat_shapes"
            ) {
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
                    embedWithoutOuterCard = true,
                    onSelectShapeForTarget = { target, shapeId ->
                        when (target) {
                            PerTileShapeTarget.BOTH -> onSelectShape(shapeId)
                            PerTileShapeTarget.ACTIVE -> (onSelectActiveShape ?: onSelectShape)(shapeId)
                            PerTileShapeTarget.INACTIVE -> (onSelectInactiveShape ?: onSelectShape)(shapeId)
                        }
                    }
                )
            }
        )

        TileCustomizeTab.STYLE -> buildList {
            if (isComplicationSlider) {
                if (isVolume2x2) {
                    add(
                        ExpressiveCategoryItem(
                            id = "volume_variant",
                            label = "Layout",
                            icon = Icons.Default.ViewQuilt,
                            summary = currentVolume2x2Variant.label,
                            hasOverride = currentVolume2x2Variant != Volume2x2Variant.SLIDER_STEPPER,
                            testTag = "unified_tile_cat_volume_variant"
                        ) {
                            Volume2x2VariantSection(
                                currentVariant = currentVolume2x2Variant,
                                onSelectVariant = onSelectVolume2x2Variant
                            )
                        }
                    )
                }
                if (!isVolume2x2 || currentVolume2x2Variant == Volume2x2Variant.SLIDER_STEPPER) {
                    add(
                        ExpressiveCategoryItem(
                            id = "slider_style",
                            label = "Slider",
                            icon = Icons.Default.Tune,
                            summary = currentBrightnessSliderStyle.label,
                            hasOverride = currentBrightnessSliderStyle != BrightnessTileSliderStyle.MATERIAL_3,
                            testTag = "unified_tile_cat_slider_style"
                        ) {
                            BrightnessSliderStyleSection(
                                currentStyle = currentBrightnessSliderStyle,
                                onSelectStyle = onSelectBrightnessSliderStyle
                            )
                        }
                    )
                }
            }
            if (isTileGrid4Slot) {
                val currentGridStyle = tileGridLiveSnap.tileGridConfigFor(tile.id).style
                add(
                    ExpressiveCategoryItem(
                        id = "tile_grid_style",
                        label = "Grid Style",
                        icon = Icons.Default.GridView,
                        summary = currentGridStyle.label,
                        hasOverride = currentGridStyle != com.example.model.TileGridComplicationStyle.SPLIT_QUADRANTS,
                        testTag = "unified_tile_cat_tile_grid_style"
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val styles = com.example.model.TileGridComplicationStyle.entries
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                styles.forEachIndexed { idx, styleOption ->
                                    val isSelected = currentGridStyle == styleOption
                                    val segShape = if (isSelected) {
                                        RoundedCornerShape(percent = 50)
                                    } else if (idx == 0) {
                                        RoundedCornerShape(
                                            topStart = CornerSize(50),
                                            bottomStart = CornerSize(50),
                                            topEnd = CornerSize(4.dp),
                                            bottomEnd = CornerSize(4.dp)
                                        )
                                    } else {
                                        RoundedCornerShape(
                                            topStart = CornerSize(4.dp),
                                            bottomStart = CornerSize(4.dp),
                                            topEnd = CornerSize(50),
                                            bottomEnd = CornerSize(50)
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            ComplicationDataHub.setTileGridStyle(tile.id, styleOption)
                                        },
                                        shape = segShape,
                                        color = if (isSelected) {
                                            ExpressiveTheme.colors.selectorSelected
                                        } else {
                                            ExpressiveTheme.colors.nestedElementSurface
                                        },
                                        contentColor = if (isSelected) scheme.onPrimary else scheme.onSurface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("customizer_tile_grid_style_${styleOption.id}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = styleOption.label,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) scheme.onPrimary else scheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = currentGridStyle.description,
                                fontSize = 11.5.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }
            if (isAppLauncherComp) {
                val currentLauncherStyle = tileGridLiveSnap.appLauncherFor(tile.id).style
                add(
                    ExpressiveCategoryItem(
                        id = "app_launcher_style",
                        label = "Grid Style",
                        icon = Icons.Default.GridView,
                        summary = currentLauncherStyle.label,
                        hasOverride = currentLauncherStyle != com.example.model.TileGridComplicationStyle.SPLIT_QUADRANTS,
                        testTag = "unified_tile_cat_app_launcher_style"
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val styles = com.example.model.TileGridComplicationStyle.entries
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                styles.forEachIndexed { idx, styleOption ->
                                    val isSelected = currentLauncherStyle == styleOption
                                    val segShape = if (isSelected) {
                                        RoundedCornerShape(percent = 50)
                                    } else if (idx == 0) {
                                        RoundedCornerShape(
                                            topStart = CornerSize(50),
                                            bottomStart = CornerSize(50),
                                            topEnd = CornerSize(4.dp),
                                            bottomEnd = CornerSize(4.dp)
                                        )
                                    } else {
                                        RoundedCornerShape(
                                            topStart = CornerSize(4.dp),
                                            bottomStart = CornerSize(4.dp),
                                            topEnd = CornerSize(50),
                                            bottomEnd = CornerSize(50)
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            ComplicationDataHub.setAppLauncherStyle(tile.id, styleOption)
                                        },
                                        shape = segShape,
                                        color = if (isSelected) {
                                            ExpressiveTheme.colors.selectorSelected
                                        } else {
                                            ExpressiveTheme.colors.nestedElementSurface
                                        },
                                        contentColor = if (isSelected) scheme.onPrimary else scheme.onSurface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("customizer_app_launcher_style_${styleOption.id}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = styleOption.label,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) scheme.onPrimary else scheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = currentLauncherStyle.description,
                                fontSize = 11.5.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }
            if (isExpandableFolder) {
                val folderCfg = tileGridLiveSnap.expandableRowFor(tile.id)
                val activeFolderStyle = folderCfg.styleForSpan(defaultFolderSpan)
                add(
                    ExpressiveCategoryItem(
                        id = "folder_comp_style",
                        label = "Comp Style",
                        icon = Icons.Default.ViewQuilt,
                        summary = "${defaultFolderSpan.badgeLabel} • ${activeFolderStyle.label}",
                        hasOverride = folderCfg.stylesBySpan.isNotEmpty() ||
                            !folderCfg.showExpandChevron ||
                            !folderCfg.showItemCountSubtitle,
                        testTag = "unified_tile_cat_complication_style"
                    ) {
                        FolderCompStyleControlsContent(
                            config = folderCfg,
                            selectedSpan = defaultFolderSpan,
                            onSelectStyle = { span, style ->
                                ComplicationDataHub.setExpandableRowStyleForSpan(tile.id, span, style)
                            },
                            onToggleShowChevron = { show ->
                                ComplicationDataHub.setExpandableRowShowChevron(tile.id, show)
                            },
                            onToggleShowItemCount = { show ->
                                ComplicationDataHub.setExpandableRowShowItemCount(tile.id, show)
                            }
                        )
                    }
                )
            }
            // Complication Grid Container layout options moved into the Inside tab alongside its Slots
            if (isAnyComplication &&
                !isTileGrid4Slot &&
                !isComplicationGrid &&
                !isAppLauncherComp &&
                !isBatteryWidget &&
                !isExpandableFolder &&
                !isTitleNameComp &&
                !isPhotoComp &&
                !isClipboardComp &&
                !isNoteComp &&
                !isRandomizerComp &&
                !isTiltFluidComp
            ) {
                addAll(
                    buildPerTileComplicationStyleCategories(
                        isVisualizerComplication = isVisualizerComplication,
                        isMediaLongComplication = isMediaLong,
                        effectiveMediaLongStyle = effectiveMediaLongStyle,
                        bucket = compSizeBucket,
                        resolved = resolvedLargeStyle,
                        effectiveStyle = effectiveCompLayoutStyle,
                        effectiveQqs2x1Config = qqsRow2x1Config,
                        effectiveVisualizerConfig = effectiveVisualizerConfig,
                        globalStyle = globalTileStyle,
                        onStyleChange = onLargeStyleChange
                    )
                )
            }
            if (!isSquareAspect || isVisualizerComplication || isBrightness2x2 || isVolume2x2 || isMedia2x2 || isMedia4x2 || isMediaWidget || isTileGrid4Slot || isComplicationGrid || isBatteryWidget || richCompKind != null || isAppWidget) {
                add(
                    ExpressiveCategoryItem(
                        id = "style_corners",
                        label = "Corners",
                        icon = Icons.Default.BorderOuter,
                        summary = "${effectiveActiveCornerDp.roundToInt()} dp",
                        hasOverride = currentCornerStyle != null && !currentCornerStyle.isDefault,
                        testTag = "unified_tile_cat_style_corners"
                    ) {
                        PerTileCornerControlsContent(
                            isSquareAspect = false,
                            currentCornerStyle = currentCornerStyle,
                            globalReplaceXmlWithRounded = globalReplaceXmlWithRounded,
                            globalActiveCornerDp = globalActiveCornerDp,
                            globalInactiveCornerDp = globalInactiveCornerDp,
                            onCornerStyleChange = onCornerStyleChange,
                            tagPrefix = "large_tile_corner"
                        )
                    }
                )
            }
            if (isBatteryWidget) {
                val activeBatteryStyle = com.example.model.resolveBatteryComplicationStyle(
                    largeTileStyle = resolvedLargeStyle,
                    globalStyle = globalTileStyle
                )
                val isClassicPillSelected =
                    activeBatteryStyle is com.example.model.BatteryComplicationStyleSelection.ClassicAndroid16Pill
                val activeHeaderIndicatorStyle =
                    (activeBatteryStyle as? com.example.model.BatteryComplicationStyleSelection.HeaderIndicator)?.style
                val hasCustomBatteryStyle = resolvedLargeStyle.batteryGaugeStyleId != null
                add(
                    ExpressiveCategoryItem(
                        id = "battery_corners",
                        label = "Battery",
                        icon = Icons.Default.BatteryChargingFull,
                        summary = activeBatteryStyle.label,
                        hasOverride = hasCustomBatteryStyle,
                        testTag = "unified_tile_cat_battery_corners"
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Battery Style",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurfaceVariant
                            )
                            val classicBg by animateColorAsState(
                                targetValue = if (isClassicPillSelected) {
                                    ExpressiveTheme.colors.selectorSelected
                                } else {
                                    ExpressiveTheme.colors.nestedElementSurface
                                },
                                animationSpec = tween(180),
                                label = "classic_battery_card_bg"
                            )
                            Surface(
                                onClick = {
                                    val updated = resolvedLargeStyle.copy(batteryGaugeStyleId = null)
                                    onLargeStyleChange(updated.takeIf { !it.isDefault })
                                },
                                shape = if (isClassicPillSelected) RoundedCornerShape(percent = 50) else RoundedCornerShape(16.dp),
                                color = classicBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .testTag("battery_comp_style_item_${com.example.model.BATTERY_COMPLICATION_CLASSIC_PILL_ID}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ClassicAndroid16BatteryMiniPreview(
                                        percentage = liveBatteryPct,
                                        isCharging = false,
                                        isVertical = false,
                                        fillColor = if (isClassicPillSelected) scheme.onPrimary else scheme.primary,
                                        trackColor = if (isClassicPillSelected) {
                                            scheme.onPrimary.copy(alpha = 0.22f)
                                        } else {
                                            scheme.onSurface.copy(alpha = 0.14f)
                                        },
                                        onFillColor = if (isClassicPillSelected) scheme.primary else scheme.onPrimary,
                                        onTrackColor = if (isClassicPillSelected) scheme.onPrimary else scheme.onSurface,
                                        capColor = if (isClassicPillSelected) {
                                            scheme.onPrimary.copy(alpha = 0.72f)
                                        } else {
                                            scheme.primary.copy(alpha = 0.55f)
                                        }
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Android 16 Battery",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isClassicPillSelected) scheme.onPrimary else scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Classic full-tile charge capsule",
                                            fontSize = 11.sp,
                                            color = if (isClassicPillSelected) {
                                                scheme.onPrimary.copy(alpha = 0.82f)
                                            } else {
                                                scheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            com.example.ui.customizer.TabbedBatteryStyleChooser(
                                selectedStyle = activeHeaderIndicatorStyle,
                                onSelectStyle = { style ->
                                    val updated = resolvedLargeStyle.copy(batteryGaugeStyleId = style.id)
                                    onLargeStyleChange(updated.takeIf { !it.isDefault })
                                },
                                previewPercentage = liveBatteryPct,
                                tabTagPrefix = "battery_comp_style_tab",
                                pagerTag = "battery_comp_style_pager",
                                itemTagPrefix = "battery_comp_style_item"
                            )
                        }
                    }
                )
            }
            if (isAppWidget) {
                val isRemoved = resolvedLargeStyle.removeBackground ?: globalRemoveWidgetBg
                val effectiveWidgetPaddingDp = (resolvedLargeStyle.contentPaddingDp ?: globalWidgetPaddingDp)
                    .coerceIn(
                        PanelPreferences.MIN_APP_WIDGET_CONTENT_PADDING_DP,
                        PanelPreferences.MAX_APP_WIDGET_CONTENT_PADDING_DP
                    )
                val effectiveWidgetWidthScale = (resolvedLargeStyle.widthScale ?: globalWidgetWidthScale)
                    .coerceIn(PanelPreferences.MIN_TILE_WIDTH_SCALE, PanelPreferences.MAX_TILE_WIDTH_SCALE)

                add(
                    ExpressiveCategoryItem(
                        id = "widget_bg",
                        label = "Backdrop",
                        icon = Icons.Default.Layers,
                        summary = if (isRemoved) "Hidden" else "Visible",
                        hasOverride = resolvedLargeStyle.removeBackground != null,
                        testTag = "unified_tile_cat_widget_bg"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = "Remove Background",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Render widget transparently without container background, outline or top rim",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            ExpressiveAnimatedSwitch(
                                checked = isRemoved,
                                onCheckedChange = { nextVal ->
                                    val updated = resolvedLargeStyle.copy(removeBackground = nextVal)
                                    onLargeStyleChange(updated.takeIf { !it.isDefault })
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("app_widget_remove_background_switch")
                            )
                        }
                    }
                )
                add(
                    ExpressiveCategoryItem(
                        id = "widget_padding",
                        label = "Padding",
                        icon = Icons.Default.SpaceBar,
                        summary = "${effectiveWidgetPaddingDp.roundToInt()} dp",
                        hasOverride = resolvedLargeStyle.contentPaddingDp != null,
                        testTag = "unified_tile_cat_widget_padding"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        text = "Around Padding",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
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
                )
                add(
                    ExpressiveCategoryItem(
                        id = "widget_width",
                        label = "Width",
                        icon = Icons.Default.SwapHoriz,
                        summary = "${(effectiveWidgetWidthScale * 100f).roundToInt()}%",
                        hasOverride = resolvedLargeStyle.widthScale != null,
                        testTag = "unified_tile_cat_widget_width"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        text = "Widget Width",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Scale horizontal width of this widget inside its cell",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${(effectiveWidgetWidthScale * 100f).roundToInt()}%",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = effectiveWidgetWidthScale,
                                onValueChange = { nextVal ->
                                    val snapped = ((nextVal * 20f).roundToInt() / 20f).coerceIn(
                                        PanelPreferences.MIN_TILE_WIDTH_SCALE,
                                        PanelPreferences.MAX_TILE_WIDTH_SCALE
                                    )
                                    val nextOverride = if (
                                        kotlin.math.abs(snapped - PanelPreferences.DEFAULT_TILE_WIDTH_SCALE) < 0.005f &&
                                        kotlin.math.abs(globalWidgetWidthScale - PanelPreferences.DEFAULT_TILE_WIDTH_SCALE) < 0.005f
                                    ) {
                                        null
                                    } else {
                                        snapped
                                    }
                                    val updated = resolvedLargeStyle.copy(widthScale = nextOverride)
                                    onLargeStyleChange(updated.takeIf { !it.isDefault })
                                },
                                valueRange = PanelPreferences.MIN_TILE_WIDTH_SCALE..PanelPreferences.MAX_TILE_WIDTH_SCALE,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("app_widget_width_slider")
                            )
                        }
                    }
                )
            } else if (isComplicationTileAny) {
                val effectiveCompWidthScale = (resolvedLargeStyle.widthScale ?: globalComplicationWidthScale)
                    .coerceIn(
                        PanelPreferences.MIN_TILE_WIDTH_SCALE,
                        PanelPreferences.MAX_COMPLICATION_WIDTH_SCALE
                    )
                add(
                    ExpressiveCategoryItem(
                        id = "complication_width",
                        label = "Width",
                        icon = Icons.Default.SwapHoriz,
                        summary = "${(effectiveCompWidthScale * 100f).roundToInt()}%",
                        hasOverride = resolvedLargeStyle.widthScale != null,
                        testTag = "unified_tile_cat_complication_width"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        text = "Complication Width",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Scale horizontal width of this complication (up to ${(PanelPreferences.MAX_COMPLICATION_WIDTH_SCALE * 100f).roundToInt()}%)",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${(effectiveCompWidthScale * 100f).roundToInt()}%",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = effectiveCompWidthScale,
                                onValueChange = { nextVal ->
                                    val snapped = ((nextVal * 20f).roundToInt() / 20f).coerceIn(
                                        PanelPreferences.MIN_TILE_WIDTH_SCALE,
                                        PanelPreferences.MAX_COMPLICATION_WIDTH_SCALE
                                    )
                                    val nextOverride = if (
                                        kotlin.math.abs(snapped - PanelPreferences.DEFAULT_TILE_WIDTH_SCALE) < 0.005f &&
                                        kotlin.math.abs(globalComplicationWidthScale - PanelPreferences.DEFAULT_TILE_WIDTH_SCALE) < 0.005f
                                    ) {
                                        null
                                    } else {
                                        snapped
                                    }
                                    val updated = resolvedLargeStyle.copy(widthScale = nextOverride)
                                    onLargeStyleChange(updated.takeIf { !it.isDefault })
                                },
                                valueRange = PanelPreferences.MIN_TILE_WIDTH_SCALE..PanelPreferences.MAX_COMPLICATION_WIDTH_SCALE,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("complication_width_slider")
                            )
                        }
                    }
                )
            }
            if (!isPhotoComp) {
                add(
                    ExpressiveCategoryItem(
                        id = "style_preset",
                        label = "Preset",
                        icon = Icons.Default.AutoAwesome,
                        summary = resolvedLargeStyle.preset.label,
                        hasOverride = resolvedLargeStyle.preset != LargeTileStylePreset.DEFAULT,
                        testTag = "unified_tile_cat_preset"
                    ) {
                        TileStylePresetControlsContent(
                            resolved = resolvedLargeStyle,
                            showOutlineAndGradientPresets = true,
                            onStyleChange = onLargeStyleChange
                        )
                    }
                )
            }
            add(
                ExpressiveCategoryItem(
                    id = "style_accent",
                    label = "Accent",
                    icon = Icons.Default.Palette,
                    summary = if (resolvedLargeStyle.customAccentArgb != null) "Custom" else "Theme",
                    hasOverride = resolvedLargeStyle.customAccentArgb != null,
                    testTag = "unified_tile_cat_accent"
                ) {
                    TileAccentTintControlsContent(
                        resolved = resolvedLargeStyle,
                        onStyleChange = onLargeStyleChange
                    )
                }
            )
            if (!isPhotoComp) {
                add(
                    ExpressiveCategoryItem(
                        id = "style_top_rim",
                        label = "Top Rim",
                        icon = Icons.Default.Star,
                        summary = when (resolvedLargeStyle.topRimOverride) {
                            true -> "On"
                            false -> "Off"
                            null -> "Auto"
                        },
                        hasOverride = resolvedLargeStyle.topRimOverride != null,
                        testTag = "unified_tile_cat_top_rim"
                    ) {
                        TileTopRimControlsContent(
                            resolved = resolvedLargeStyle,
                            onStyleChange = onLargeStyleChange
                        )
                    }
                )
            }
        }

        TileCustomizeTab.INSIDE -> if (isAnyComplication) {
            buildList {
                if (isComplicationGrid) {
                    val cg = tileGridLiveSnap.complicationGridConfigFor(tile.id)
                    add(
                        ExpressiveCategoryItem(
                            id = "comp_grid_layout",
                            label = "Container",
                            icon = Icons.Default.Widgets,
                            summary = "${cg.layoutMode.label} • ${cg.normalizedSpacingDp}dp",
                            hasOverride = cg.layoutMode != com.example.model.ComplicationGridLayoutMode.GRID ||
                                cg.normalizedSpacingDp != com.example.model.ComplicationGridConfig.DEFAULT_SPACING_DP ||
                                !cg.showBackgroundCard ||
                                !cg.showListDividers,
                            testTag = "unified_tile_cat_comp_grid_layout"
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val modes = com.example.model.ComplicationGridLayoutMode.entries
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    modes.forEachIndexed { idx, modeOption ->
                                        val isSelected = cg.layoutMode == modeOption
                                        val segShape = when {
                                            isSelected -> RoundedCornerShape(percent = 50)
                                            idx == 0 -> RoundedCornerShape(
                                                topStart = CornerSize(50),
                                                bottomStart = CornerSize(50),
                                                topEnd = CornerSize(4.dp),
                                                bottomEnd = CornerSize(4.dp)
                                            )
                                            idx == modes.lastIndex -> RoundedCornerShape(
                                                topStart = CornerSize(4.dp),
                                                bottomStart = CornerSize(4.dp),
                                                topEnd = CornerSize(50),
                                                bottomEnd = CornerSize(50)
                                            )
                                            else -> RoundedCornerShape(4.dp)
                                        }
                                        Surface(
                                            onClick = {
                                                ComplicationDataHub.setComplicationGridLayoutMode(tile.id, modeOption)
                                            },
                                            shape = segShape,
                                            color = if (isSelected) {
                                                ExpressiveTheme.colors.selectorSelected
                                            } else {
                                                ExpressiveTheme.colors.nestedElementSurface
                                            },
                                            contentColor = if (isSelected) scheme.onPrimary else scheme.onSurface,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("customizer_comp_grid_mode_${modeOption.id}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = modeOption.label,
                                                    fontSize = 11.5.sp,
                                                    lineHeight = 13.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    textAlign = TextAlign.Center,
                                                    color = if (isSelected) scheme.onPrimary else scheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = cg.layoutMode.description,
                                    fontSize = 11.5.sp,
                                    color = scheme.onSurfaceVariant
                                )
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = ExpressiveTheme.colors.nestedElementSurface
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Item Spacing",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = scheme.onSurface
                                            )
                                            Text(
                                                text = "${cg.normalizedSpacingDp} dp",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ExpressiveTheme.colors.buttonPrimary
                                            )
                                        }
                                        Slider(
                                            value = cg.normalizedSpacingDp.toFloat(),
                                            onValueChange = { v ->
                                                ComplicationDataHub.setComplicationGridSpacingDp(tile.id, v.roundToInt())
                                            },
                                            valueRange = com.example.model.ComplicationGridConfig.MIN_SPACING_DP.toFloat()..com.example.model.ComplicationGridConfig.MAX_SPACING_DP.toFloat(),
                                            steps = (com.example.model.ComplicationGridConfig.MAX_SPACING_DP - com.example.model.ComplicationGridConfig.MIN_SPACING_DP - 1).coerceAtLeast(0),
                                            colors = SliderDefaults.colors(
                                                thumbColor = ExpressiveTheme.colors.buttonPrimary,
                                                activeTrackColor = ExpressiveTheme.colors.buttonPrimary
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("customizer_comp_grid_spacing_slider")
                                        )
                                    }
                                }
                                if (cg.layoutMode != com.example.model.ComplicationGridLayoutMode.SPLIT_QUADRANTS) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = ExpressiveTheme.colors.nestedElementSurface
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Background Card",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = scheme.onSurface
                                                )
                                                Text(
                                                    text = "Wrap nested complications in a cohesive M3 surface",
                                                    fontSize = 11.sp,
                                                    color = scheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = cg.showBackgroundCard,
                                                onCheckedChange = { checked ->
                                                    ComplicationDataHub.setComplicationGridShowBackgroundCard(tile.id, checked)
                                                },
                                                modifier = Modifier.testTag("customizer_comp_grid_bg_switch")
                                            )
                                        }
                                    }
                                }
                                if (cg.layoutMode == com.example.model.ComplicationGridLayoutMode.LIST && cg.showBackgroundCard) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = ExpressiveTheme.colors.nestedElementSurface
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "List Dividers",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = scheme.onSurface
                                                )
                                                Text(
                                                    text = "Separate list items with subtle hairline dividers",
                                                    fontSize = 11.sp,
                                                    color = scheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = cg.showListDividers,
                                                onCheckedChange = { checked ->
                                                    ComplicationDataHub.setComplicationGridShowListDividers(tile.id, checked)
                                                },
                                                modifier = Modifier.testTag("customizer_comp_grid_dividers_switch")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
                addAll(
                    buildComplicationInsideCategoryItems(
                        tileId = tile.id,
                        tileLabel = tile.label,
                        isVisualizerComplication = isVisualizerComplication,
                        isBatteryWidget = isBatteryWidget,
                        includeClassicIconPosAndBackdrop = !isVisualizerComplication &&
                            isSquareAspect &&
                            effectiveCompLayoutStyle == ComplicationLayoutStyle.DEFAULT &&
                            !isComplicationSlider &&
                            !isMediaWidget &&
                            !isBatteryWidget &&
                            !isExpandableFolder &&
                            richCompKind == null,
                        includeElements = !isClipboardComp &&
                            !isPhotoComp &&
                            !isNoteComp &&
                            !isTiltFluidComp &&
                            !isBatteryAny &&
                            !isExpandableFolder &&
                            !isStandardDefaultSliderOrMedia,
                        includeLayout = !isClipboardComp &&
                            !isPhotoComp &&
                            !isNoteComp &&
                            !isTiltFluidComp &&
                            !isExpandableFolder &&
                            !isStandardDefaultSliderOrMedia,
                        resolvedLargeStyle = resolvedLargeStyle,
                        globalLargeStyle = globalTileStyle,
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
                        effectiveVisualizerConfig = effectiveVisualizerConfig,
                        onLargeStyleChange = onLargeStyleChange,
                        onInsideStyleChange = onInsideStyleChange
                    )
                )
            }
        } else {
            buildTileInsideCategoryItems(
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
                tagPrefix = "unified_tile_cat_inside",
                onInsideStyleChange = onInsideStyleChange
            )
        }
    }

    ExpressiveCustomizeBottomSheetShell(
        animationKey = tile.id,
        tabKey = selectedTab,
        title = tile.label,
        subtitle = "${colSpan}×${rowSpan} • $tileKindLabel",
        isEdited = hasAnyOverride,
        editedBadgeTestTag = "unified_tile_customize_edited_badge",
        sheetTestTag = "unified_tile_customize_bottom_sheet",
        dragHandleTestTag = "unified_tile_customize_drag_handle",
        optionsPanelTestTag = "unified_tile_customize_options_panel",
        categoryBarTestTag = "unified_tile_customize_category_bar",
        showReset = hasAnyOverride,
        resetLabel = "Reset",
        resetBtnTestTag = "unified_tile_customize_reset_btn",
        doneBtnTestTag = "unified_tile_customize_done_btn",
        onReset = {
            if (isSquareAspect && !isBrightness2x2 && !isVolume2x2 && !isMedia2x2 && !isMedia4x2 && richCompKind == null && !isAppWidget) onSelectShape(null)
            onLargeStyleChange(null)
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
                when {
                    useQqsStyling -> PanelPreferences.setQqsBatteryComplicationCornerDp(
                        context,
                        PanelPreferences.DEFAULT_BATTERY_COMPLICATION_CORNER_DP
                    )
                    isLandscapeQs -> PanelPreferences.setQsLandscapeBatteryComplicationCornerDp(
                        context,
                        PanelPreferences.DEFAULT_BATTERY_COMPLICATION_CORNER_DP
                    )
                    else -> PanelPreferences.setBatteryComplicationCornerDp(
                        context,
                        PanelPreferences.DEFAULT_BATTERY_COMPLICATION_CORNER_DP
                    )
                }
            }
        },
        onDismiss = onDismiss,
        categories = currentTabCategories,
        headerSecondaryAction = if (onCopyTileStyle != null) {
            {
                Surface(
                    onClick = onCopyTileStyle,
                    shape = RoundedCornerShape(percent = 50),
                    color = ExpressiveTheme.colors.buttonTertiarySubtle,
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("unified_tile_customize_copy_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Apply style to other tiles",
                            tint = scheme.onTertiaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Apply to others",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onTertiaryContainer,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        } else null,
        tabs = if (availableTabs.size > 1) tabItems else emptyList(),
        selectedTab = selectedTab,
        onSelectTab = { tab ->
            selectedTab = tab
        },
        tabBarTestTag = "unified_tile_customize_tabs",
        embeddedInSplitPane = embeddedInSplitPane,
        landscapePreviewCategory = run {
            val renderActionChip: @Composable (Boolean) -> Unit = { forceVisible ->
                if (isVisualizerComplication && (forceVisible || isPreviewExpanded) && !liveVisualizerFrame.hasPermission) {
                    Surface(
                        onClick = requestVisualizerPermission,
                        shape = RoundedCornerShape(percent = 50),
                        color = ExpressiveTheme.colors.buttonPrimary,
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("visualizer_enable_audio_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = "Allow Audio Access",
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Allow Audio",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimary
                            )
                        }
                    }
                } else if ((isStandardRealTile || qqsRow2x1Config.enabled || effectiveCompLayoutStyle != ComplicationLayoutStyle.DEFAULT) &&
                    (forceVisible || isPreviewExpanded) &&
                    (colSpan > 1 || rowSpan > 1 || effectiveCompLayoutStyle != ComplicationLayoutStyle.DEFAULT)
                ) {
                    Surface(
                        onClick = { previewRegularStateActive = !previewRegularStateActive },
                        shape = RoundedCornerShape(percent = 50),
                        color = if (previewRegularStateActive) {
                            ExpressiveTheme.colors.selectorSelected
                        } else {
                            ExpressiveTheme.colors.nestedElementSurface
                        },
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("tile_preview_state_toggle_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (previewRegularStateActive) "On" else "Off",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (previewRegularStateActive) scheme.onPrimary else scheme.onSurface
                            )
                        }
                    }
                }
            }
            ExpressiveCategoryItem(
                id = "preview",
                label = "Preview",
                icon = Icons.Default.Visibility,
                summary = previewStatusSubtitle,
                testTag = "unified_tile_cat_preview"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${tile.label} Preview",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    renderActionChip(true)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ExpressiveTheme.colors.nestedElementSurface)
                        .padding(vertical = 10.dp, horizontal = 8.dp)
                        .testTag("tile_preview_expanded_body"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompositionLocalProvider(LocalTileStylingScope provides previewScope) {
                            val adaptivePreviewMaxHeightDp = 156.dp
                            if (isVisualizerComplication) {
                                val effectiveLargeForPreview = resolveEffectiveLargeTileStyle(
                                    advancedModeEnabled = true,
                                    colSpan = colSpan,
                                    rowSpan = rowSpan,
                                    storedStyle = currentLargeStyle,
                                    globalStyle = globalTileStyle,
                                    allow1x1TileStyle = true
                                )
                                ScaledRealTilePreviewBox(
                                    realWidthDp = realisticTileW,
                                    realHeightDp = realisticTileH,
                                    maxViewportHeightDp = adaptivePreviewMaxHeightDp
                                ) { renderW, renderH ->
                                    VisualizerComplicationGridCell(
                                        tile = tile,
                                        config = effectiveVisualizerConfig,
                                        cornerDp = if (liveVisualizerFrame.isPlaybackActive && liveVisualizerFrame.hasPermission) {
                                            effectiveActiveCornerDp
                                        } else {
                                            effectiveInactiveCornerDp
                                        },
                                        accentColor = previewElementAccent,
                                        inactiveTrackColor = previewInactiveElementColor,
                                        isInteractive = false,
                                        largeTileStyle = effectiveLargeForPreview,
                                        tileWidth = renderW,
                                        tileHeight = renderH,
                                        shapeWidth = realisticShapeW,
                                        shapeHeight = realisticShapeH,
                                        onRequestAudioPermission = requestVisualizerPermission
                                    )
                                }
                            } else if (qqsRow2x1Config.enabled) {
                                val effectiveLargeForPreview = resolveEffectiveLargeTileStyle(
                                    advancedModeEnabled = true,
                                    colSpan = colSpan,
                                    rowSpan = rowSpan,
                                    storedStyle = currentLargeStyle,
                                    globalStyle = globalTileStyle,
                                    allow1x1TileStyle = true
                                )
                                val previewCornerDp = if (previewRegularStateActive) effectiveActiveCornerDp else effectiveInactiveCornerDp
                                val (previewProgOverride, previewSubOverride) = resolveQqsRow2x1LiveOverrides(
                                    tileId = tile.id,
                                    brightness = previewSliderValue,
                                    minBrightness = 1,
                                    maxBrightness = 2047,
                                    volumeFraction = (previewSliderValue / 1000f).coerceIn(0f, 1f)
                                )
                                ScaledRealTilePreviewBox(
                                    realWidthDp = realisticTileW,
                                    realHeightDp = realisticTileH,
                                    maxViewportHeightDp = adaptivePreviewMaxHeightDp
                                ) { renderW, renderH ->
                                    QqsRow2x1ComplicationGridCell(
                                        tile = tile.copy(
                                            state = if (previewRegularStateActive) TileState.ACTIVE else TileState.INACTIVE
                                        ),
                                        config = qqsRow2x1Config,
                                        cornerDp = previewCornerDp,
                                        accentColor = previewElementAccent,
                                        inactiveTrackColor = previewInactiveElementColor,
                                        isInteractive = false,
                                        largeTileStyle = effectiveLargeForPreview,
                                        tileWidth = renderW,
                                        tileHeight = renderH,
                                        shapeWidth = realisticShapeW,
                                        shapeHeight = realisticShapeH,
                                        progressOverride = previewProgOverride,
                                        sublineOverride = previewSubOverride
                                    )
                                }
                            } else if (effectiveCompLayoutStyle != ComplicationLayoutStyle.DEFAULT) {
                                val effectiveLargeForPreview = resolveEffectiveLargeTileStyle(
                                    advancedModeEnabled = true,
                                    colSpan = colSpan,
                                    rowSpan = rowSpan,
                                    storedStyle = currentLargeStyle,
                                    globalStyle = globalTileStyle,
                                    allow1x1TileStyle = true
                                )
                                val previewCornerDp = if (previewRegularStateActive) effectiveActiveCornerDp else effectiveInactiveCornerDp
                                val (previewProgOverride, previewSubOverride) = resolveQqsRow2x1LiveOverrides(
                                    tileId = tile.id,
                                    brightness = previewSliderValue,
                                    minBrightness = 1,
                                    maxBrightness = 2047,
                                    volumeFraction = (previewSliderValue / 1000f).coerceIn(0f, 1f)
                                )
                                ScaledRealTilePreviewBox(
                                    realWidthDp = realisticTileW,
                                    realHeightDp = realisticTileH,
                                    maxViewportHeightDp = adaptivePreviewMaxHeightDp
                                ) { renderW, renderH ->
                                    SizedComplicationStyleGridCell(
                                        tile = tile.copy(
                                            state = if (previewRegularStateActive) TileState.ACTIVE else TileState.INACTIVE
                                        ),
                                        style = effectiveCompLayoutStyle,
                                        cornerDp = previewCornerDp,
                                        accentColor = previewElementAccent,
                                        inactiveTrackColor = previewInactiveElementColor,
                                        isInteractive = false,
                                        largeTileStyle = effectiveLargeForPreview,
                                        tileWidth = renderW,
                                        tileHeight = renderH,
                                        shapeWidth = realisticShapeW,
                                        shapeHeight = realisticShapeH,
                                        progressOverride = previewProgOverride,
                                        sublineOverride = previewSubOverride
                                    )
                                }
                            } else if (isComplicationSlider) {
                                ScaledRealTilePreviewBox(
                                    realWidthDp = realisticTileW,
                                    realHeightDp = realisticTileH,
                                    maxViewportHeightDp = adaptivePreviewMaxHeightDp
                                ) { renderW, renderH ->
                                    if (isBrightness2x2) {
                                        Brightness2x2ComplicationCell(
                                            tile = tile,
                                            brightness = previewSliderValue,
                                            minBrightness = 1,
                                            maxBrightness = 2047,
                                            style = currentBrightnessSliderStyle,
                                            cornerDp = effectiveActiveCornerDp,
                                            accentColor = previewElementAccent,
                                            inactiveTrackColor = previewInactiveElementColor,
                                            isInteractive = true,
                                            largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                            tileWidth = renderW,
                                            tileHeight = renderH,
                                            shapeWidth = realisticShapeW,
                                            shapeHeight = realisticShapeH,
                                            onBrightnessChange = { previewSliderValue = it }
                                        )
                                    } else if (isVolume2x2) {
                                        Volume2x2ComplicationCell(
                                            tile = tile,
                                            volume = (previewSliderValue / 1000f).coerceIn(0f, 1f),
                                            ringerMode = previewRingerMode,
                                            variant = currentVolume2x2Variant,
                                            style = currentBrightnessSliderStyle,
                                            cornerDp = effectiveActiveCornerDp,
                                            accentColor = previewElementAccent,
                                            inactiveTrackColor = previewInactiveElementColor,
                                            isInteractive = true,
                                            largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                            tileWidth = renderW,
                                            tileHeight = renderH,
                                            shapeWidth = realisticShapeW,
                                            shapeHeight = realisticShapeH,
                                            onVolumeChange = { nextFrac ->
                                                previewSliderValue = (nextFrac * 1000f).roundToInt().coerceIn(0, 1000)
                                            },
                                            onRingerModeChange = { nextMode ->
                                                previewRingerMode = nextMode
                                            }
                                        )
                                    } else {
                                        BrightnessComplicationSliderCell(
                                            tile = tile,
                                            brightness = previewSliderValue,
                                            minBrightness = if (isVolumeSlider) 0 else 1,
                                            maxBrightness = if (isVolumeSlider) 1000 else 2047,
                                            isVertical = isVerticalSlider,
                                            style = currentBrightnessSliderStyle,
                                            cornerDp = effectiveActiveCornerDp,
                                            accentColor = previewElementAccent,
                                            inactiveTrackColor = previewInactiveElementColor,
                                            isInteractive = true,
                                            largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                            tileWidth = renderW,
                                            tileHeight = renderH,
                                            shapeWidth = realisticShapeW,
                                            shapeHeight = realisticShapeH,
                                            sliderKind = if (isVolumeSlider) ComplicationSliderKind.VOLUME else ComplicationSliderKind.BRIGHTNESS,
                                            onBrightnessChange = { previewSliderValue = it }
                                        )
                                    }
                                }
                            } else if (isMediaWidget) {
                                val effectiveLargeForMediaPreview = resolveEffectiveLargeTileStyle(
                                    advancedModeEnabled = true,
                                    colSpan = colSpan,
                                    rowSpan = rowSpan,
                                    storedStyle = currentLargeStyle,
                                    globalStyle = globalTileStyle,
                                    allow1x1TileStyle = true
                                )
                                ScaledRealTilePreviewBox(
                                    realWidthDp = realisticTileW,
                                    realHeightDp = realisticTileH,
                                    maxViewportHeightDp = adaptivePreviewMaxHeightDp
                                ) { renderW, renderH ->
                                    when {
                                        isMediaLong && (effectiveMediaLongStyle != com.example.model.MediaLongComplicationStyle.DEFAULT || (!isMedia4x1 && !isMedia4x2)) -> MediaLongStyledComplicationCell(
                                            tile = tile,
                                            style = effectiveMediaLongStyle,
                                            mediaState = previewMediaState,
                                            sessions = listOf(previewMediaState),
                                            selectedSessionIndex = 0,
                                            cornerDp = effectiveActiveCornerDp,
                                            accentColor = previewElementAccent,
                                            inactiveTrackColor = previewInactiveElementColor,
                                            isInteractive = true,
                                            largeTileStyle = effectiveLargeForMediaPreview,
                                            tileWidth = renderW,
                                            tileHeight = renderH,
                                            shapeWidth = realisticShapeW,
                                            shapeHeight = realisticShapeH,
                                            onPlayPauseClick = {
                                                previewMediaState = previewMediaState.copy(isPlaying = !previewMediaState.isPlaying)
                                            },
                                            onPreviousClick = {
                                                previewMediaState = previewMediaState.copy(progress = 0f, currentPositionMs = 0L)
                                            },
                                            onNextClick = {
                                                previewMediaState = previewMediaState.copy(progress = 0.15f)
                                            },
                                            onFavoriteClick = {
                                                previewMediaState = previewMediaState.copy(isFavorite = !previewMediaState.isFavorite)
                                            },
                                            onShuffleClick = {
                                                previewMediaState = previewMediaState.copy(
                                                    shuffleMode = if (previewMediaState.shuffleMode == 1) 0 else 1
                                                )
                                            },
                                            onSeek = { frac ->
                                                previewMediaState = previewMediaState.copy(
                                                    progress = frac,
                                                    currentPositionMs = (frac * previewMediaState.totalDurationMs).toLong()
                                                )
                                            },
                                            onOutputDeviceClick = {
                                                com.example.service.MediaSessionManagerHelper.openAudioOutputPicker(context)
                                            }
                                        )
                                        isMedia4x1 -> Media4x1ComplicationCell(
                                            tile = tile,
                                            mediaState = previewMediaState,
                                            config = currentMedia4x1Config,
                                            cornerDp = effectiveActiveCornerDp,
                                            accentColor = previewElementAccent,
                                            inactiveTrackColor = previewInactiveElementColor,
                                            isInteractive = true,
                                            largeTileStyle = effectiveLargeForMediaPreview,
                                            tileWidth = renderW,
                                            tileHeight = renderH,
                                            shapeWidth = realisticShapeW,
                                            shapeHeight = realisticShapeH,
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
                                            }
                                        )
                                        isMedia2x2 -> Media2x2ComplicationCell(
                                            tile = tile,
                                            mediaState = previewMediaState,
                                            cornerDp = effectiveActiveCornerDp,
                                            accentColor = previewElementAccent,
                                            inactiveTrackColor = previewInactiveElementColor,
                                            isInteractive = true,
                                            largeTileStyle = effectiveLargeForMediaPreview,
                                            tileWidth = renderW,
                                            tileHeight = renderH,
                                            shapeWidth = realisticShapeW,
                                            shapeHeight = realisticShapeH,
                                            onPlayPauseClick = {
                                                previewMediaState = previewMediaState.copy(isPlaying = !previewMediaState.isPlaying)
                                            },
                                            onPreviousClick = {
                                                previewMediaState = previewMediaState.copy(progress = 0f, currentPositionMs = 0L)
                                            },
                                            onNextClick = {
                                                previewMediaState = previewMediaState.copy(progress = 0.15f)
                                            }
                                        )
                                        else -> Media4x2ComplicationCell(
                                            tile = tile,
                                            mediaState = previewMediaState,
                                            sessions = listOf(previewMediaState),
                                            selectedSessionIndex = 0,
                                            cornerDp = effectiveActiveCornerDp,
                                            accentColor = previewElementAccent,
                                            inactiveTrackColor = previewInactiveElementColor,
                                            isInteractive = true,
                                            largeTileStyle = effectiveLargeForMediaPreview,
                                            tileWidth = renderW,
                                            tileHeight = renderH,
                                            shapeWidth = realisticShapeW,
                                            shapeHeight = realisticShapeH,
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
                                            }
                                        )
                                    }
                                }
                            } else if (isBatteryWidget) {
                                ScaledRealTilePreviewBox(
                                    realWidthDp = realisticTileW,
                                    realHeightDp = realisticTileH,
                                    maxViewportHeightDp = adaptivePreviewMaxHeightDp
                                ) { renderW, renderH ->
                                    BatteryComplicationCell(
                                        tile = tile,
                                        isVertical = isBatteryVertical,
                                        cornerDp = effectiveActiveCornerDp,
                                        accentColor = previewElementAccent,
                                        inactiveTrackColor = previewInactiveElementColor,
                                        isInteractive = true,
                                        largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                        tileWidth = renderW,
                                        tileHeight = renderH,
                                        shapeWidth = realisticShapeW,
                                        shapeHeight = realisticShapeH
                                    )
                                }
                            } else if (com.example.model.isTileGrid4SlotComplicationId(tile.id)) {
                                ScaledRealTilePreviewBox(
                                    realWidthDp = realisticTileW,
                                    realHeightDp = realisticTileH,
                                    maxViewportHeightDp = adaptivePreviewMaxHeightDp
                                ) { renderW, renderH ->
                                    TileGrid4SlotComplicationCell(
                                        tile = tile,
                                        allTiles = LocalAllQsTiles.current,
                                        cornerDp = effectiveActiveCornerDp,
                                        accentColor = previewElementAccent,
                                        inactiveTrackColor = previewInactiveElementColor,
                                        isInteractive = false,
                                        largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                        tileWidth = renderW,
                                        tileHeight = renderH,
                                        shapeWidth = realisticShapeW,
                                        shapeHeight = realisticShapeH,
                                        colSpan = colSpan,
                                        rowSpan = rowSpan
                                    )
                                }
                            } else if (com.example.model.isComplicationGridComplicationId(tile.id)) {
                                ScaledRealTilePreviewBox(
                                    realWidthDp = realisticTileW,
                                    realHeightDp = realisticTileH,
                                    maxViewportHeightDp = adaptivePreviewMaxHeightDp
                                ) { renderW, renderH ->
                                    ComplicationGridContainerCell(
                                        tile = tile,
                                        allTiles = LocalAllQsTiles.current,
                                        cornerDp = effectiveActiveCornerDp,
                                        accentColor = previewElementAccent,
                                        inactiveTrackColor = previewInactiveElementColor,
                                        isInteractive = false,
                                        largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                        tileWidth = renderW,
                                        tileHeight = renderH,
                                        shapeWidth = realisticShapeW,
                                        shapeHeight = realisticShapeH,
                                        colSpan = colSpan,
                                        rowSpan = rowSpan
                                    )
                                }
                            } else if (isExpandableFolder) {
                                ScaledRealTilePreviewBox(
                                    realWidthDp = realisticTileW,
                                    realHeightDp = realisticTileH,
                                    maxViewportHeightDp = adaptivePreviewMaxHeightDp
                                ) { renderW, renderH ->
                                    ExpandableRowHeaderCell(
                                        tile = tile,
                                        isExpanded = false,
                                        cornerDp = effectiveActiveCornerDp,
                                        accentColor = previewElementAccent,
                                        inactiveTrackColor = previewInactiveElementColor,
                                        isInteractive = false,
                                        largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                        tileWidth = renderW,
                                        tileHeight = renderH,
                                        shapeWidth = realisticShapeW,
                                        shapeHeight = realisticShapeH,
                                        colSpan = colSpan,
                                        rowSpan = rowSpan,
                                        allowCustomShape = isSquareAspect,
                                        perTileActiveShapeId = currentPerTileShapeId,
                                        perTileInactiveShapeId = currentPerTileInactiveShapeId
                                    )
                                }
                            } else if (richCompKind != null) {
                                ScaledRealTilePreviewBox(
                                    realWidthDp = realisticTileW,
                                    realHeightDp = realisticTileH,
                                    maxViewportHeightDp = adaptivePreviewMaxHeightDp
                                ) { renderW, renderH ->
                                    RichComplicationWidgetCell(
                                        kind = richCompKind,
                                        tile = tile,
                                        colSpan = colSpan,
                                        rowSpan = rowSpan,
                                        cornerDp = effectiveActiveCornerDp,
                                        accentColor = previewElementAccent,
                                        inactiveTrackColor = previewInactiveElementColor,
                                        isInteractive = false,
                                        largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                        tileWidth = renderW,
                                        tileHeight = renderH,
                                        shapeWidth = realisticShapeW,
                                        shapeHeight = realisticShapeH
                                    )
                                }
                            } else if (isAppWidget) {
                                val effectivePreviewWidgetPaddingDp = (
                                    resolvedLargeStyle.contentPaddingDp ?: globalWidgetPaddingDp
                                ).coerceIn(
                                    PanelPreferences.MIN_APP_WIDGET_CONTENT_PADDING_DP,
                                    PanelPreferences.MAX_APP_WIDGET_CONTENT_PADDING_DP
                                )
                                val previewExpandPadDp = (-effectivePreviewWidgetPaddingDp).coerceAtLeast(0f).dp
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = previewExpandPadDp)
                                ) {
                                    ScaledRealTilePreviewBox(
                                        realWidthDp = realisticTileW,
                                        realHeightDp = realisticTileH,
                                        maxViewportHeightDp = adaptivePreviewMaxHeightDp
                                    ) { renderW, renderH ->
                                        AppWidgetTileCell(
                                            tile = tile,
                                            cornerDp = effectiveActiveCornerDp,
                                            accentColor = previewElementAccent,
                                            inactiveTrackColor = previewInactiveElementColor,
                                            isInteractive = false,
                                            largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                            tileWidth = renderW,
                                            tileHeight = renderH,
                                            shapeWidth = realisticShapeW,
                                            shapeHeight = realisticShapeH
                                        )
                                    }
                                }
                            } else {
                                val effectiveLargeForPreview = resolveEffectiveLargeTileStyle(
                                    advancedModeEnabled = true,
                                    colSpan = colSpan,
                                    rowSpan = rowSpan,
                                    storedStyle = currentLargeStyle,
                                    globalStyle = globalTileStyle,
                                    allow1x1TileStyle = true
                                )
                                val perTileActivePreviewShape = if (isSquareAspect) currentPerTileShapeId else null
                                val perTileInactivePreviewShape = if (isSquareAspect) currentPerTileInactiveShapeId else null
                                val previewMorphProgress = if (useQqsStyling) 0f else 1f
                                ScaledRealTilePreviewBox(
                                    realWidthDp = realisticTileW,
                                    realHeightDp = realisticTileH,
                                    maxViewportHeightDp = adaptivePreviewMaxHeightDp
                                ) { renderW, renderH ->
                                    CircularQsTile(
                                        tile = tile.copy(
                                            state = if (previewRegularStateActive) TileState.ACTIVE else TileState.INACTIVE,
                                            subtitle = if (previewRegularStateActive) tile.subtitle.ifBlank { "On" } else "Off"
                                        ),
                                        morphProgress = previewMorphProgress,
                                        tileWidth = renderW,
                                        isInteractive = false,
                                        columns = previewColumns,
                                        singleCellWidth = fallbackCellW,
                                        tileHeightOverride = renderH,
                                        customShapeWidth = realisticShapeW,
                                        customShapeHeight = realisticShapeH,
                                        allowCustomShape = isSquareAspect,
                                        isCustomSizedTile = isLargeTile,
                                        perTileCustomShapeId = perTileActivePreviewShape,
                                        perTileCustomInactiveShapeId = perTileInactivePreviewShape,
                                        largeTileStyle = effectiveLargeForPreview
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        pinnedPreview = { adaptivePreviewMaxHeightDp ->
            CompositionLocalProvider(LocalTileStylingScope provides previewScope) {
                ExpressivePreviewStageCard(
                    title = "Preview",
                    subtitle = previewStatusSubtitle,
                    isExpanded = isPreviewExpanded,
                    onToggleExpanded = { isPreviewExpanded = !isPreviewExpanded },
                    cardTestTag = "tile_preview_sticky_card",
                    bodyTestTag = "tile_preview_expanded_body",
                    collapseBtnTestTag = "tile_preview_collapse_toggle_btn",
                    headerTrailingAction = {
                        if (isVisualizerComplication && isPreviewExpanded && !liveVisualizerFrame.hasPermission) {
                            Surface(
                                onClick = requestVisualizerPermission,
                                shape = RoundedCornerShape(percent = 50),
                                color = ExpressiveTheme.colors.buttonPrimary,
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .testTag("visualizer_enable_audio_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.GraphicEq,
                                        contentDescription = "Allow Audio Access",
                                        tint = scheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Allow Audio",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onPrimary
                                    )
                                }
                            }
                        } else if ((isStandardRealTile || qqsRow2x1Config.enabled || effectiveCompLayoutStyle != ComplicationLayoutStyle.DEFAULT) &&
                            isPreviewExpanded &&
                            (colSpan > 1 || rowSpan > 1 || effectiveCompLayoutStyle != ComplicationLayoutStyle.DEFAULT)
                        ) {
                            Surface(
                                onClick = { previewRegularStateActive = !previewRegularStateActive },
                                shape = RoundedCornerShape(percent = 50),
                                color = if (previewRegularStateActive) {
                                    ExpressiveTheme.colors.selectorSelected
                                } else {
                                    ExpressiveTheme.colors.nestedElementSurface
                                },
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .testTag("tile_preview_state_toggle_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (previewRegularStateActive) "On" else "Off",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (previewRegularStateActive) scheme.onPrimary else scheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                ) {
                if (isVisualizerComplication) {
                    val effectiveLargeForPreview = resolveEffectiveLargeTileStyle(
                        advancedModeEnabled = true,
                        colSpan = colSpan,
                        rowSpan = rowSpan,
                        storedStyle = currentLargeStyle,
                        globalStyle = globalTileStyle,
                        allow1x1TileStyle = true
                    )
                    ScaledRealTilePreviewBox(
                        realWidthDp = realisticTileW,
                        realHeightDp = realisticTileH,
                        maxViewportHeightDp = adaptivePreviewMaxHeightDp
                    ) { renderW, renderH ->
                        VisualizerComplicationGridCell(
                            tile = tile,
                            config = effectiveVisualizerConfig,
                            cornerDp = if (liveVisualizerFrame.isPlaybackActive && liveVisualizerFrame.hasPermission) {
                                effectiveActiveCornerDp
                            } else {
                                effectiveInactiveCornerDp
                            },
                            accentColor = previewElementAccent,
                            inactiveTrackColor = previewInactiveElementColor,
                            isInteractive = false,
                            largeTileStyle = effectiveLargeForPreview,
                            tileWidth = renderW,
                            tileHeight = renderH,
                            shapeWidth = realisticShapeW,
                            shapeHeight = realisticShapeH,
                            onRequestAudioPermission = requestVisualizerPermission
                        )
                    }
                } else if (qqsRow2x1Config.enabled) {
                    val effectiveLargeForPreview = resolveEffectiveLargeTileStyle(
                        advancedModeEnabled = true,
                        colSpan = colSpan,
                        rowSpan = rowSpan,
                        storedStyle = currentLargeStyle,
                        globalStyle = globalTileStyle,
                        allow1x1TileStyle = true
                    )
                    val previewCornerDp = if (previewRegularStateActive) effectiveActiveCornerDp else effectiveInactiveCornerDp
                    val (previewProgOverride, previewSubOverride) = resolveQqsRow2x1LiveOverrides(
                        tileId = tile.id,
                        brightness = previewSliderValue,
                        minBrightness = 1,
                        maxBrightness = 2047,
                        volumeFraction = (previewSliderValue / 1000f).coerceIn(0f, 1f)
                    )
                    ScaledRealTilePreviewBox(
                        realWidthDp = realisticTileW,
                        realHeightDp = realisticTileH,
                        maxViewportHeightDp = adaptivePreviewMaxHeightDp
                    ) { renderW, renderH ->
                        QqsRow2x1ComplicationGridCell(
                            tile = tile.copy(
                                state = if (previewRegularStateActive) TileState.ACTIVE else TileState.INACTIVE
                            ),
                            config = qqsRow2x1Config,
                            cornerDp = previewCornerDp,
                            accentColor = previewElementAccent,
                            inactiveTrackColor = previewInactiveElementColor,
                            isInteractive = false,
                            largeTileStyle = effectiveLargeForPreview,
                            tileWidth = renderW,
                            tileHeight = renderH,
                            shapeWidth = realisticShapeW,
                            shapeHeight = realisticShapeH,
                            progressOverride = previewProgOverride,
                            sublineOverride = previewSubOverride
                        )
                    }
                } else if (effectiveCompLayoutStyle != ComplicationLayoutStyle.DEFAULT) {
                    val effectiveLargeForPreview = resolveEffectiveLargeTileStyle(
                        advancedModeEnabled = true,
                        colSpan = colSpan,
                        rowSpan = rowSpan,
                        storedStyle = currentLargeStyle,
                        globalStyle = globalTileStyle,
                        allow1x1TileStyle = true
                    )
                    val previewCornerDp = if (previewRegularStateActive) effectiveActiveCornerDp else effectiveInactiveCornerDp
                    val (previewProgOverride, previewSubOverride) = resolveQqsRow2x1LiveOverrides(
                        tileId = tile.id,
                        brightness = previewSliderValue,
                        minBrightness = 1,
                        maxBrightness = 2047,
                        volumeFraction = (previewSliderValue / 1000f).coerceIn(0f, 1f)
                    )
                    ScaledRealTilePreviewBox(
                        realWidthDp = realisticTileW,
                        realHeightDp = realisticTileH,
                        maxViewportHeightDp = adaptivePreviewMaxHeightDp
                    ) { renderW, renderH ->
                        SizedComplicationStyleGridCell(
                            tile = tile.copy(
                                state = if (previewRegularStateActive) TileState.ACTIVE else TileState.INACTIVE
                            ),
                            style = effectiveCompLayoutStyle,
                            cornerDp = previewCornerDp,
                            accentColor = previewElementAccent,
                            inactiveTrackColor = previewInactiveElementColor,
                            isInteractive = false,
                            largeTileStyle = effectiveLargeForPreview,
                            tileWidth = renderW,
                            tileHeight = renderH,
                            shapeWidth = realisticShapeW,
                            shapeHeight = realisticShapeH,
                            progressOverride = previewProgOverride,
                            sublineOverride = previewSubOverride
                        )
                    }
                } else if (isComplicationSlider) {
                    ScaledRealTilePreviewBox(
                        realWidthDp = realisticTileW,
                        realHeightDp = realisticTileH,
                        maxViewportHeightDp = adaptivePreviewMaxHeightDp
                    ) { renderW, renderH ->
                        if (isBrightness2x2) {
                            Brightness2x2ComplicationCell(
                                tile = tile,
                                brightness = previewSliderValue,
                                minBrightness = 1,
                                maxBrightness = 2047,
                                style = currentBrightnessSliderStyle,
                                cornerDp = effectiveActiveCornerDp,
                                accentColor = previewElementAccent,
                                inactiveTrackColor = previewInactiveElementColor,
                                isInteractive = true,
                                largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                tileWidth = renderW,
                                tileHeight = renderH,
                                shapeWidth = realisticShapeW,
                                shapeHeight = realisticShapeH,
                                onBrightnessChange = { previewSliderValue = it }
                            )
                        } else if (isVolume2x2) {
                            Volume2x2ComplicationCell(
                                tile = tile,
                                volume = (previewSliderValue / 1000f).coerceIn(0f, 1f),
                                ringerMode = previewRingerMode,
                                variant = currentVolume2x2Variant,
                                style = currentBrightnessSliderStyle,
                                cornerDp = effectiveActiveCornerDp,
                                accentColor = previewElementAccent,
                                inactiveTrackColor = previewInactiveElementColor,
                                isInteractive = true,
                                largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                tileWidth = renderW,
                                tileHeight = renderH,
                                shapeWidth = realisticShapeW,
                                shapeHeight = realisticShapeH,
                                onVolumeChange = { nextFrac ->
                                    previewSliderValue = (nextFrac * 1000f).roundToInt().coerceIn(0, 1000)
                                },
                                onRingerModeChange = { nextMode ->
                                    previewRingerMode = nextMode
                                }
                            )
                        } else {
                            BrightnessComplicationSliderCell(
                                tile = tile,
                                brightness = previewSliderValue,
                                minBrightness = if (isVolumeSlider) 0 else 1,
                                maxBrightness = if (isVolumeSlider) 1000 else 2047,
                                isVertical = isVerticalSlider,
                                style = currentBrightnessSliderStyle,
                                cornerDp = effectiveActiveCornerDp,
                                accentColor = previewElementAccent,
                                inactiveTrackColor = previewInactiveElementColor,
                                isInteractive = true,
                                largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                tileWidth = renderW,
                                tileHeight = renderH,
                                shapeWidth = realisticShapeW,
                                shapeHeight = realisticShapeH,
                                sliderKind = if (isVolumeSlider) ComplicationSliderKind.VOLUME else ComplicationSliderKind.BRIGHTNESS,
                                onBrightnessChange = { previewSliderValue = it }
                            )
                        }
                    }
                } else if (isMediaWidget) {
                    val effectiveLargeForMediaPreview = resolveEffectiveLargeTileStyle(
                        advancedModeEnabled = true,
                        colSpan = colSpan,
                        rowSpan = rowSpan,
                        storedStyle = currentLargeStyle,
                        globalStyle = globalTileStyle,
                        allow1x1TileStyle = true
                    )
                    ScaledRealTilePreviewBox(
                        realWidthDp = realisticTileW,
                        realHeightDp = realisticTileH,
                        maxViewportHeightDp = adaptivePreviewMaxHeightDp
                    ) { renderW, renderH ->
                        when {
                            isMediaLong && (effectiveMediaLongStyle != com.example.model.MediaLongComplicationStyle.DEFAULT || (!isMedia4x1 && !isMedia4x2)) -> {
                                MediaLongStyledComplicationCell(
                                    tile = tile,
                                    style = effectiveMediaLongStyle,
                                    mediaState = previewMediaState,
                                    sessions = listOf(previewMediaState),
                                    selectedSessionIndex = 0,
                                    cornerDp = effectiveActiveCornerDp,
                                    accentColor = previewElementAccent,
                                    inactiveTrackColor = previewInactiveElementColor,
                                    isInteractive = true,
                                    largeTileStyle = effectiveLargeForMediaPreview,
                                    tileWidth = renderW,
                                    tileHeight = renderH,
                                    shapeWidth = realisticShapeW,
                                    shapeHeight = realisticShapeH,
                                    onPlayPauseClick = {
                                        previewMediaState = previewMediaState.copy(isPlaying = !previewMediaState.isPlaying)
                                    },
                                    onPreviousClick = {
                                        previewMediaState = previewMediaState.copy(progress = 0f, currentPositionMs = 0L)
                                    },
                                    onNextClick = {
                                        previewMediaState = previewMediaState.copy(progress = 0.15f)
                                    },
                                    onFavoriteClick = {
                                        previewMediaState = previewMediaState.copy(isFavorite = !previewMediaState.isFavorite)
                                    },
                                    onShuffleClick = {
                                        previewMediaState = previewMediaState.copy(
                                            shuffleMode = if (previewMediaState.shuffleMode == 1) 0 else 1
                                        )
                                    },
                                    onSeek = { frac ->
                                        previewMediaState = previewMediaState.copy(
                                            progress = frac,
                                            currentPositionMs = (frac * previewMediaState.totalDurationMs).toLong()
                                        )
                                    },
                                    onOutputDeviceClick = {
                                        com.example.service.MediaSessionManagerHelper.openAudioOutputPicker(context)
                                    }
                                )
                            }
                            isMedia4x1 -> {
                                Media4x1ComplicationCell(
                                    tile = tile,
                                    mediaState = previewMediaState,
                                    config = currentMedia4x1Config,
                                    cornerDp = effectiveActiveCornerDp,
                                    accentColor = previewElementAccent,
                                    inactiveTrackColor = previewInactiveElementColor,
                                    isInteractive = true,
                                    largeTileStyle = effectiveLargeForMediaPreview,
                                    tileWidth = renderW,
                                    tileHeight = renderH,
                                    shapeWidth = realisticShapeW,
                                    shapeHeight = realisticShapeH,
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
                                    }
                                )
                            }
                            isMedia2x2 -> {
                                Media2x2ComplicationCell(
                                    tile = tile,
                                    mediaState = previewMediaState,
                                    cornerDp = effectiveActiveCornerDp,
                                    accentColor = previewElementAccent,
                                    inactiveTrackColor = previewInactiveElementColor,
                                    isInteractive = true,
                                    largeTileStyle = effectiveLargeForMediaPreview,
                                    tileWidth = renderW,
                                    tileHeight = renderH,
                                    shapeWidth = realisticShapeW,
                                    shapeHeight = realisticShapeH,
                                    onPlayPauseClick = {
                                        previewMediaState = previewMediaState.copy(isPlaying = !previewMediaState.isPlaying)
                                    },
                                    onPreviousClick = {
                                        previewMediaState = previewMediaState.copy(progress = 0f, currentPositionMs = 0L)
                                    },
                                    onNextClick = {
                                        previewMediaState = previewMediaState.copy(progress = 0.15f)
                                    }
                                )
                            }
                            else -> {
                                Media4x2ComplicationCell(
                                    tile = tile,
                                    mediaState = previewMediaState,
                                    sessions = listOf(previewMediaState),
                                    selectedSessionIndex = 0,
                                    cornerDp = effectiveActiveCornerDp,
                                    accentColor = previewElementAccent,
                                    inactiveTrackColor = previewInactiveElementColor,
                                    isInteractive = true,
                                    largeTileStyle = effectiveLargeForMediaPreview,
                                    tileWidth = renderW,
                                    tileHeight = renderH,
                                    shapeWidth = realisticShapeW,
                                    shapeHeight = realisticShapeH,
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
                                    }
                                )
                            }
                        }
                    }
                } else if (isBatteryWidget) {
                    ScaledRealTilePreviewBox(
                        realWidthDp = realisticTileW,
                        realHeightDp = realisticTileH,
                        maxViewportHeightDp = adaptivePreviewMaxHeightDp
                    ) { renderW, renderH ->
                        BatteryComplicationCell(
                            tile = tile,
                            isVertical = isBatteryVertical,
                            cornerDp = effectiveActiveCornerDp,
                            accentColor = previewElementAccent,
                            inactiveTrackColor = previewInactiveElementColor,
                            isInteractive = true,
                            largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                            tileWidth = renderW,
                            tileHeight = renderH,
                            shapeWidth = realisticShapeW,
                            shapeHeight = realisticShapeH
                        )
                    }
                } else if (com.example.model.isTileGrid4SlotComplicationId(tile.id)) {
                    ScaledRealTilePreviewBox(
                        realWidthDp = realisticTileW,
                        realHeightDp = realisticTileH,
                        maxViewportHeightDp = adaptivePreviewMaxHeightDp
                    ) { renderW, renderH ->
                        TileGrid4SlotComplicationCell(
                            tile = tile,
                            allTiles = LocalAllQsTiles.current,
                            cornerDp = effectiveActiveCornerDp,
                            accentColor = previewElementAccent,
                            inactiveTrackColor = previewInactiveElementColor,
                            isInteractive = false,
                            largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                            tileWidth = renderW,
                            tileHeight = renderH,
                            shapeWidth = realisticShapeW,
                            shapeHeight = realisticShapeH,
                            colSpan = colSpan,
                            rowSpan = rowSpan
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            ComplicationDataHub.openMicroWindow(
                                ComplicationMicroWindowType.TILE_GRID_4_SLOT,
                                tile.id
                            )
                        },
                        shape = RoundedCornerShape(percent = 50),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tile_grid_open_config_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Configure 4-Slot Grid",
                            fontSize = 12.sp
                        )
                    }
                } else if (com.example.model.isComplicationGridComplicationId(tile.id)) {
                    ScaledRealTilePreviewBox(
                        realWidthDp = realisticTileW,
                        realHeightDp = realisticTileH,
                        maxViewportHeightDp = adaptivePreviewMaxHeightDp
                    ) { renderW, renderH ->
                        ComplicationGridContainerCell(
                            tile = tile,
                            allTiles = LocalAllQsTiles.current,
                            cornerDp = effectiveActiveCornerDp,
                            accentColor = previewElementAccent,
                            inactiveTrackColor = previewInactiveElementColor,
                            isInteractive = false,
                            largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                            tileWidth = renderW,
                            tileHeight = renderH,
                            shapeWidth = realisticShapeW,
                            shapeHeight = realisticShapeH,
                            colSpan = colSpan,
                            rowSpan = rowSpan
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            ComplicationDataHub.openMicroWindow(
                                ComplicationMicroWindowType.COMPLICATION_GRID,
                                tile.id
                            )
                        },
                        shape = RoundedCornerShape(percent = 50),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("comp_grid_open_config_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Configure Complication Grid",
                            fontSize = 12.sp
                        )
                    }
                } else if (isExpandableFolder) {
                    ScaledRealTilePreviewBox(
                        realWidthDp = realisticTileW,
                        realHeightDp = realisticTileH,
                        maxViewportHeightDp = adaptivePreviewMaxHeightDp
                    ) { renderW, renderH ->
                        ExpandableRowHeaderCell(
                            tile = tile,
                            isExpanded = false,
                            cornerDp = effectiveActiveCornerDp,
                            accentColor = previewElementAccent,
                            inactiveTrackColor = previewInactiveElementColor,
                            isInteractive = false,
                            largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                            tileWidth = renderW,
                            tileHeight = renderH,
                            shapeWidth = realisticShapeW,
                            shapeHeight = realisticShapeH,
                            colSpan = colSpan,
                            rowSpan = rowSpan,
                            allowCustomShape = isSquareAspect,
                            perTileActiveShapeId = currentPerTileShapeId,
                            perTileInactiveShapeId = currentPerTileInactiveShapeId
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            ComplicationDataHub.openMicroWindow(
                                ComplicationMicroWindowType.EXPANDABLE_ROW,
                                tile.id
                            )
                        },
                        shape = RoundedCornerShape(percent = 50),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("expandable_row_open_config_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Configure Folder Items",
                            fontSize = 12.sp
                        )
                    }
                } else if (richCompKind != null) {
                    ScaledRealTilePreviewBox(
                        realWidthDp = realisticTileW,
                        realHeightDp = realisticTileH,
                        maxViewportHeightDp = adaptivePreviewMaxHeightDp
                    ) { renderW, renderH ->
                        RichComplicationWidgetCell(
                            kind = richCompKind,
                            tile = tile,
                            colSpan = colSpan,
                            rowSpan = rowSpan,
                            cornerDp = effectiveActiveCornerDp,
                            accentColor = previewElementAccent,
                            inactiveTrackColor = previewInactiveElementColor,
                            isInteractive = false,
                            largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                            tileWidth = renderW,
                            tileHeight = renderH,
                            shapeWidth = realisticShapeW,
                            shapeHeight = realisticShapeH
                        )
                    }
                    val microType = when (richCompKind) {
                        RichComplicationWidgetKind.TIMER -> ComplicationMicroWindowType.TIMER
                        RichComplicationWidgetKind.STOPWATCH -> ComplicationMicroWindowType.STOPWATCH
                        RichComplicationWidgetKind.TARGET_EVENT -> ComplicationMicroWindowType.EVENT_COUNTDOWN
                        RichComplicationWidgetKind.CPU -> ComplicationMicroWindowType.CPU_MONITOR
                        RichComplicationWidgetKind.RAM -> ComplicationMicroWindowType.RAM_MONITOR
                        RichComplicationWidgetKind.NOTES -> ComplicationMicroWindowType.NOTES
                        RichComplicationWidgetKind.CHECKLIST -> ComplicationMicroWindowType.CHECKLIST
                        RichComplicationWidgetKind.APP_LAUNCHER -> ComplicationMicroWindowType.APP_LAUNCHER
                        RichComplicationWidgetKind.HABIT_COUNTER -> ComplicationMicroWindowType.HABIT_COUNTER
                        RichComplicationWidgetKind.GOAL_PROGRESS -> ComplicationMicroWindowType.GOAL_PROGRESS
                        RichComplicationWidgetKind.PHOTO -> ComplicationMicroWindowType.PHOTO
                        RichComplicationWidgetKind.TEXT_NAME -> ComplicationMicroWindowType.TEXT_NAME
                        RichComplicationWidgetKind.CLIPBOARD_SNIPPET -> ComplicationMicroWindowType.CLIPBOARD_SNIPPET
                        RichComplicationWidgetKind.RANDOMIZER -> ComplicationMicroWindowType.RANDOMIZER
                        RichComplicationWidgetKind.NOTIFICATION_RADAR -> ComplicationMicroWindowType.NOTIFICATION_RADAR
                        RichComplicationWidgetKind.TILT_FLUID -> ComplicationMicroWindowType.TILT_FLUID
                        else -> null
                    }
                    if (microType != null) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                ComplicationDataHub.openMicroWindow(microType, tile.id)
                            },
                            shape = RoundedCornerShape(percent = 50),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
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
                                    RichComplicationWidgetKind.NOTES -> "Edit Note"
                                    RichComplicationWidgetKind.CHECKLIST -> "Edit Tasks"
                                    RichComplicationWidgetKind.APP_LAUNCHER -> "Pick Apps"
                                    RichComplicationWidgetKind.HABIT_COUNTER -> "Configure Habit"
                                    RichComplicationWidgetKind.GOAL_PROGRESS -> "Configure Goal"
                                    RichComplicationWidgetKind.PHOTO -> "Configure Photo"
                                    RichComplicationWidgetKind.TEXT_NAME -> "Edit Text & Font"
                                    RichComplicationWidgetKind.CLIPBOARD_SNIPPET -> "Open Clipboard"
                                    RichComplicationWidgetKind.RANDOMIZER -> "Configure Randomizer"
                                    RichComplicationWidgetKind.NOTIFICATION_RADAR -> "Configure Notification Radar"
                                    RichComplicationWidgetKind.TILT_FLUID -> "Configure Tilt Fluid"
                                    else -> "Open Monitor"
                                },
                                fontSize = 12.sp
                            )
                        }
                    }
                } else if (isAppWidget) {
                    val effectivePreviewWidgetPaddingDp = (
                        resolvedLargeStyle.contentPaddingDp ?: globalWidgetPaddingDp
                    ).coerceIn(
                        PanelPreferences.MIN_APP_WIDGET_CONTENT_PADDING_DP,
                        PanelPreferences.MAX_APP_WIDGET_CONTENT_PADDING_DP
                    )
                    val previewExpandPadDp = (-effectivePreviewWidgetPaddingDp).coerceAtLeast(0f).dp
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = previewExpandPadDp)
                    ) {
                        ScaledRealTilePreviewBox(
                            realWidthDp = realisticTileW,
                            realHeightDp = realisticTileH,
                            maxViewportHeightDp = adaptivePreviewMaxHeightDp
                        ) { renderW, renderH ->
                            AppWidgetTileCell(
                                tile = tile,
                                cornerDp = effectiveActiveCornerDp,
                                accentColor = previewElementAccent,
                                inactiveTrackColor = previewInactiveElementColor,
                                isInteractive = false,
                                largeTileStyle = resolvedLargeStyle.takeIf { !it.isDefault },
                                tileWidth = renderW,
                                tileHeight = renderH,
                                shapeWidth = realisticShapeW,
                                shapeHeight = realisticShapeH
                            )
                        }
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
                } else {
                    val effectiveLargeForPreview = resolveEffectiveLargeTileStyle(
                        advancedModeEnabled = true,
                        colSpan = colSpan,
                        rowSpan = rowSpan,
                        storedStyle = currentLargeStyle,
                        globalStyle = globalTileStyle,
                        allow1x1TileStyle = true
                    )
                    val perTileActivePreviewShape = if (isSquareAspect) currentPerTileShapeId else null
                    val perTileInactivePreviewShape = if (isSquareAspect) currentPerTileInactiveShapeId else null
                    val previewMorphProgress = if (useQqsStyling) 0f else 1f
                    val showDual1x1Preview = colSpan == 1 && rowSpan == 1
                    if (showDual1x1Preview) {
                        val dualTotalW = realisticTileW * 2 + 16.dp
                        ScaledRealTilePreviewBox(
                            realWidthDp = dualTotalW,
                            realHeightDp = realisticTileH + 18.dp,
                            maxViewportHeightDp = adaptivePreviewMaxHeightDp
                        ) { _, _ ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    CircularQsTile(
                                        tile = tile.copy(
                                            state = TileState.ACTIVE,
                                            subtitle = tile.subtitle.ifBlank { "On" }
                                        ),
                                        morphProgress = previewMorphProgress,
                                        tileWidth = realisticTileW,
                                        isInteractive = false,
                                        columns = previewColumns,
                                        singleCellWidth = fallbackCellW,
                                        tileHeightOverride = realisticTileH,
                                        customShapeWidth = realisticShapeW,
                                        customShapeHeight = realisticShapeH,
                                        allowCustomShape = isSquareAspect,
                                        perTileCustomShapeId = perTileActivePreviewShape,
                                        perTileCustomInactiveShapeId = perTileInactivePreviewShape,
                                        largeTileStyle = effectiveLargeForPreview
                                    )
                                    Text(
                                        text = "On",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.primary
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    CircularQsTile(
                                        tile = tile.copy(
                                            state = TileState.INACTIVE,
                                            subtitle = "Off"
                                        ),
                                        morphProgress = previewMorphProgress,
                                        tileWidth = realisticTileW,
                                        isInteractive = false,
                                        columns = previewColumns,
                                        singleCellWidth = fallbackCellW,
                                        tileHeightOverride = realisticTileH,
                                        customShapeWidth = realisticShapeW,
                                        customShapeHeight = realisticShapeH,
                                        allowCustomShape = isSquareAspect,
                                        perTileCustomShapeId = perTileActivePreviewShape,
                                        perTileCustomInactiveShapeId = perTileInactivePreviewShape,
                                        largeTileStyle = effectiveLargeForPreview
                                    )
                                    Text(
                                        text = "Off",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        ScaledRealTilePreviewBox(
                            realWidthDp = realisticTileW,
                            realHeightDp = realisticTileH,
                            maxViewportHeightDp = adaptivePreviewMaxHeightDp
                        ) { renderW, renderH ->
                            CircularQsTile(
                                tile = tile.copy(
                                    state = if (previewRegularStateActive) TileState.ACTIVE else TileState.INACTIVE,
                                    subtitle = if (previewRegularStateActive) {
                                        tile.subtitle.ifBlank { "On" }
                                    } else {
                                        "Off"
                                    }
                                ),
                                morphProgress = previewMorphProgress,
                                tileWidth = renderW,
                                isInteractive = false,
                                columns = previewColumns,
                                singleCellWidth = fallbackCellW,
                                tileHeightOverride = renderH,
                                customShapeWidth = realisticShapeW,
                                customShapeHeight = realisticShapeH,
                                allowCustomShape = isSquareAspect,
                                isCustomSizedTile = isLargeTile,
                                perTileCustomShapeId = perTileActivePreviewShape,
                                perTileCustomInactiveShapeId = perTileInactivePreviewShape,
                                largeTileStyle = effectiveLargeForPreview
                            )
                        }
                    }
                }
            }
            }
        }
    )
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
            val shape = if (isSelected) {
                RoundedCornerShape(16.dp)
            } else {
                expressiveGroupedCardShape(idx, styles.size)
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
                        .padding(horizontal = 14.dp, vertical = 12.dp),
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
    embedWithoutOuterCard: Boolean = false,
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
        showTargetSelector = false,
        embedWithoutOuterCard = embedWithoutOuterCard
    )
}

@Composable
internal fun Complication2x1QqsRowControlsContent(
    resolved: LargeTileCustomStyle,
    effectiveConfig: ResolvedQqsRow2x1ComplicationConfig,
    globalStyle: LargeTileCustomStyle,
    onStyleChange: (LargeTileCustomStyle?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val globalEnabled = globalStyle.useQqsRow2x1Style == true
    val globalHorizLine = globalStyle.qqsRow2x1HorizontalLine == true
    val globalPerimeter = globalStyle.qqsRow2x1PerimeterProgress == true

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "2×1 Complication Layout",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface
            )
            Text(
                text = "Choose between the default tile appearance or the QQS complication row card style",
                fontSize = 11.sp,
                color = scheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .testTag("comp_2x1_style_selector"),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val options = listOf(
                    false to "Default",
                    true to "QQS Row"
                )
                options.forEachIndexed { idx, (useQqsRow, label) ->
                    val isSelected = effectiveConfig.enabled == useQqsRow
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
                        onClick = {
                            val nextFlag = if (useQqsRow == globalEnabled) null else useQqsRow
                            val updated = resolved.copy(useQqsRow2x1Style = nextFlag)
                            onStyleChange(updated.takeIf { !it.isDefault })
                        },
                        shape = segShape,
                        color = if (isSelected) {
                            ExpressiveTheme.colors.selectorSelected
                        } else {
                            ExpressiveTheme.colors.nestedElementSurface
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(if (useQqsRow) "comp_2x1_style_qqs_row_btn" else "comp_2x1_style_default_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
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

        AnimatedVisibility(visible = effectiveConfig.enabled) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = 4.dp,
                        bottomEnd = 4.dp
                    ),
                    color = ExpressiveTheme.colors.nestedElementSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Text(
                                text = "Horizontal Progress Line",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Show a horizontal progress bar inside the 2×1 complication card",
                                fontSize = 11.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        ExpressiveAnimatedSwitch(
                            checked = effectiveConfig.useHorizontalLine,
                            onCheckedChange = { checked ->
                                val nextVal = if (checked == globalHorizLine) null else checked
                                val updated = resolved.copy(qqsRow2x1HorizontalLine = nextVal)
                                onStyleChange(updated.takeIf { !it.isDefault })
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = scheme.onPrimary,
                                checkedTrackColor = scheme.primary
                            ),
                            modifier = Modifier.testTag("comp_2x1_qqs_row_horizontal_line_switch")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 4.dp,
                        bottomStart = 16.dp,
                        bottomEnd = 16.dp
                    ),
                    color = ExpressiveTheme.colors.nestedElementSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Text(
                                text = "Progress Bar Around 2×1 Tiles",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Draw the complication progress bar around the outer edge of the 2×1 tile",
                                fontSize = 11.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        ExpressiveAnimatedSwitch(
                            checked = effectiveConfig.usePerimeterProgress,
                            onCheckedChange = { checked ->
                                val nextVal = if (checked == globalPerimeter) null else checked
                                val updated = resolved.copy(qqsRow2x1PerimeterProgress = nextVal)
                                onStyleChange(updated.takeIf { !it.isDefault })
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = scheme.onPrimary,
                                checkedTrackColor = scheme.primary
                            ),
                            modifier = Modifier.testTag("comp_2x1_qqs_row_perimeter_progress_switch")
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
    shapeTarget: PerTileShapeTarget,
    onShapeTargetChange: (PerTileShapeTarget) -> Unit,
    selectedShapeItem: QsShapeItem,
    currentPerTileActiveShapeId: String?,
    currentPerTileInactiveShapeId: String?,
    globalActiveShapeId: String,
    globalInactiveShapeId: String,
    onSelectShapeForTarget: (PerTileShapeTarget, String?) -> Unit,
    showTargetSelector: Boolean = true,
    embedWithoutOuterCard: Boolean = false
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

    @Composable
    fun PickerBodyContent() {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Expressive 3-way State Target Selector (Both / On / Off)
            if (showTargetSelector) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "Apply shape to",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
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
                                    ExpressiveTheme.colors.nestedElementSurface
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
                            ExpressiveTheme.colors.nestedElementSurface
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
                        .background(ExpressiveTheme.colors.nestedElementSurface)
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(shapeRows) { rowShapes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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

    if (embedWithoutOuterCard) {
        PickerBodyContent()
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ExpressiveTheme.colors.cardSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressiveSectionHeaderRow(
                icon = Icons.Default.Widgets,
                title = "Tile Shape",
                summaryValue = selectedShapeItem.label,
                isExpanded = isPickerExp,
                onClick = { expandedSections["per_tile_shape_picker"] = !isPickerExp }
            )

            AnimatedVisibility(visible = isPickerExp) {
                PickerBodyContent()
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
internal fun TileStylePresetControlsContent(
    resolved: LargeTileCustomStyle,
    showOutlineAndGradientPresets: Boolean = true,
    onStyleChange: (LargeTileCustomStyle?) -> Unit
) {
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

@Composable
internal fun TileAccentTintControlsContent(
    resolved: LargeTileCustomStyle,
    onStyleChange: (LargeTileCustomStyle?) -> Unit
) {
    var showCustomColorPicker by remember { mutableStateOf(false) }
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

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                tint = if (com.example.ui.theme.isLightTileAccentColor(dotColor)) Color.Black else Color.White,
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
                            tint = if (com.example.ui.theme.isLightTileAccentColor(customDotColor)) Color.Black else Color.White,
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

        AnimatedVisibility(visible = showCustomColorPicker) {
            val primaryArgb = MaterialTheme.colorScheme.primary.toArgb()
            var pendingColor by remember(showCustomColorPicker, resolved.customAccentArgb) {
                mutableIntStateOf(resolved.customAccentArgb ?: primaryArgb)
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ExpressiveTheme.colors.nestedElementSurface,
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
}

@Composable
internal fun TileTopRimControlsContent(
    resolved: LargeTileCustomStyle,
    onStyleChange: (LargeTileCustomStyle?) -> Unit
) {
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
                    .heightIn(min = 44.dp)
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

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Visual Preset Section
        val isPresetExp = isSecExp("visual_preset")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ExpressiveTheme.colors.cardSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressiveSectionHeaderRow(
                icon = Icons.Default.Tune,
                title = "Visual Preset",
                summaryValue = resolved.preset.label,
                isExpanded = isPresetExp,
                onClick = { toggleSec("visual_preset") }
            )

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
        val selectedSwatchLabel = remember(resolved.customAccentArgb, swatchOptions) {
            swatchOptions.firstOrNull { it.argb == resolved.customAccentArgb }?.label ?: "Custom"
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ExpressiveTheme.colors.cardSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressiveSectionHeaderRow(
                icon = Icons.Default.Palette,
                title = "Accent Tint",
                summaryValue = selectedSwatchLabel,
                isExpanded = isTintExp,
                onClick = { toggleSec("accent_tint") }
            )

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
                                        tint = if (com.example.ui.theme.isLightTileAccentColor(dotColor)) Color.Black else Color.White,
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
                                    tint = if (com.example.ui.theme.isLightTileAccentColor(customDotColor)) Color.Black else Color.White,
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
                    color = ExpressiveTheme.colors.nestedElementSurface,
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
            val rimSummary = when (resolved.topRimOverride) {
                true -> "On"
                false -> "Off"
                null -> "Auto"
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ExpressiveTheme.colors.cardSurface)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExpressiveSectionHeaderRow(
                    icon = Icons.Default.Star,
                    title = "Top Rim Highlight",
                    summaryValue = rimSummary,
                    isExpanded = isRimExp,
                    onClick = { toggleSec("top_rim") }
                )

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
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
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
            .background(ExpressiveTheme.colors.cardSurface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ExpressiveSectionHeaderRow(
            icon = Icons.Default.BorderOuter,
            title = "Rounded Shape & Corners",
            summaryValue = if (resolvedReplaceRounded) "${activeCornerDp.roundToInt()} dp" else "Off",
            isExpanded = isCornerExp,
            onClick = { expandedSections["per_tile_corner"] = !isCornerExp }
        )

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
                ExpressiveAnimatedSwitch(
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
                value = activeCornerDp.coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP),
                onValueChange = { nextVal ->
                    val updated = baseStyle.copy(activeCornerDp = nextVal.roundToInt().toFloat().coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP))
                    onCornerStyleChange(updated.takeIf { !it.isDefault })
                },
                valueRange = 0f..PanelPreferences.MAX_TILE_CORNER_DP,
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
                value = inactiveCornerDp.coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP),
                onValueChange = { nextVal ->
                    val updated = baseStyle.copy(inactiveCornerDp = nextVal.roundToInt().toFloat().coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP))
                    onCornerStyleChange(updated.takeIf { !it.isDefault })
                },
                valueRange = 0f..PanelPreferences.MAX_TILE_CORNER_DP,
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
internal fun PerTileCornerControlsContent(
    isSquareAspect: Boolean,
    currentCornerStyle: TileCornerStyle?,
    globalReplaceXmlWithRounded: Boolean,
    globalActiveCornerDp: Float,
    globalInactiveCornerDp: Float,
    onCornerStyleChange: (TileCornerStyle?) -> Unit,
    tagPrefix: String
) {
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
                ExpressiveAnimatedSwitch(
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
                value = activeCornerDp.coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP),
                onValueChange = { nextVal ->
                    val updated = baseStyle.copy(activeCornerDp = nextVal.roundToInt().toFloat().coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP))
                    onCornerStyleChange(updated.takeIf { !it.isDefault })
                },
                valueRange = 0f..PanelPreferences.MAX_TILE_CORNER_DP,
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
                value = inactiveCornerDp.coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP),
                onValueChange = { nextVal ->
                    val updated = baseStyle.copy(inactiveCornerDp = nextVal.roundToInt().toFloat().coerceIn(0f, PanelPreferences.MAX_TILE_CORNER_DP))
                    onCornerStyleChange(updated.takeIf { !it.isDefault })
                },
                valueRange = 0f..PanelPreferences.MAX_TILE_CORNER_DP,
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
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "2×2 VOLUME LAYOUT VARIANT",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        val entries = Volume2x2Variant.entries
        entries.forEachIndexed { idx, variant ->
            val selected = variant == currentVariant
            val cardShape = if (selected) {
                RoundedCornerShape(16.dp)
            } else {
                expressiveGroupedCardShape(idx, entries.size)
            }
            Surface(
                onClick = { onSelectVariant(variant) },
                shape = cardShape,
                color = if (selected) {
                    ExpressiveTheme.colors.selectorSelected
                } else {
                    ExpressiveTheme.colors.nestedElementSurface
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("volume_2x2_variant_${variant.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Variant ${idx + 1} • ${variant.label}",
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) scheme.onPrimary else scheme.onSurface
                        )
                        Text(
                            text = variant.description,
                            fontSize = 11.5.sp,
                            color = if (selected) scheme.onPrimary.copy(alpha = 0.85f) else scheme.onSurfaceVariant
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(18.dp)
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
            .testTag("media_4x1_settings_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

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
            ExpressiveAnimatedSwitch(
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
            ExpressiveAnimatedSwitch(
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
            ExpressiveAnimatedSwitch(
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
            ExpressiveAnimatedSwitch(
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


