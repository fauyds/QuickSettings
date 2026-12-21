package com.example.model

enum class QsGridLayout(
    val id: String,
    val label: String,
    val columns: Int,
    val rows: Int
) {
    GRID_3X1("3x1", "3x1", 3, 1),
    GRID_3X2("3x2", "3x2", 3, 2),
    GRID_3X3("3x3", "3x3", 3, 3),
    GRID_4X1("4x1", "4x1", 4, 1),
    GRID_4X2("4x2", "4x2", 4, 2),
    GRID_4X3("4x3", "4x3", 4, 3),
    GRID_4X4("4x4", "4x4", 4, 4);

    val maxTiles: Int get() = columns * rows

    companion object {
        val DEFAULT = GRID_4X3

        fun fromId(id: String?): QsGridLayout {
            return when (id?.lowercase()?.trim()) {
                "3x1", "3_1" -> GRID_3X1
                "3x2", "3_2" -> GRID_3X2
                "3x3", "3_3", "3" -> GRID_3X3
                "4x1", "4_1", "1" -> GRID_4X1
                "4x2", "4_2", "2" -> GRID_4X2
                "4x3", "4_3" -> GRID_4X3
                "4x4", "4_4", "4" -> GRID_4X4
                else -> DEFAULT
            }
        }
    }
}

data class TileGridSpan(
    val colSpan: Int = 1,
    val rowSpan: Int = 1
) {
    val isSquareAspect: Boolean get() = colSpan == rowSpan
    val isLargeTile: Boolean get() = colSpan > 1 || rowSpan > 1
}

data class TileGridPosition(
    val pageIndex: Int = 0,
    val col: Int = 0,
    val row: Int = 0
)

enum class LargeTileStylePreset(val id: String, val label: String) {
    DEFAULT("default", "Default"),
    TONAL("tonal", "Tonal"),
    GRADIENT("gradient", "Gradient"),
    OUTLINE("outline", "Outline"),
    GLASS("glass", "Glass"),
    CONTRAST("contrast", "Contrast"),
    SECONDARY("secondary", "Secondary"),
    TERTIARY("tertiary", "Tertiary");

    companion object {
        fun fromId(id: String?): LargeTileStylePreset {
            return entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: DEFAULT
        }
    }
}

data class LargeTileCustomStyle(
    val preset: LargeTileStylePreset = LargeTileStylePreset.DEFAULT,
    val customAccentArgb: Int? = null,
    val topRimOverride: Boolean? = null,
    val removeBackground: Boolean? = null,
    val contentPaddingDp: Float? = null,
    val widthScale: Float? = null,
    val useQqsRow2x1Style: Boolean? = null,
    val qqsRow2x1HorizontalLine: Boolean? = null,
    val qqsRow2x1PerimeterProgress: Boolean? = null,
    val complicationSizeStyles: Map<String, String> = emptyMap(),
    val visualizerStyleId: String? = null,
    val visualizerDensity: Int? = null,
    val visualizerEnergy: Int? = null,
    val visualizerRoundedCaps: Boolean? = null,
    val visualizerShowTrackInfo: Boolean? = null,
    val compShowIcon: Boolean? = null,
    val compShowTitle: Boolean? = null,
    val compShowValue: Boolean? = null,
    val compShowIndicator: Boolean? = null,
    val compShowSecondaryMeta: Boolean? = null,
    val compIndicatorThickness: Int? = null,
    val compFlipArrangement: Boolean? = null,
    val compAccentFillStyle: Int? = null,
    val compInnerScale: Float? = null,
    val batteryGaugeStyleId: String? = null,
    val batteryInsideHeightScale: Float? = null,
    val mediaLongStyleId: String? = null
) {
    val hasComplicationInsideOverride: Boolean
        get() = compShowIcon != null ||
            compShowTitle != null ||
            compShowValue != null ||
            compShowIndicator != null ||
            compShowSecondaryMeta != null ||
            compIndicatorThickness != null ||
            compFlipArrangement != null ||
            compAccentFillStyle != null ||
            compInnerScale != null

    val isDefault: Boolean
        get() = preset == LargeTileStylePreset.DEFAULT &&
            customAccentArgb == null &&
            topRimOverride == null &&
            removeBackground == null &&
            contentPaddingDp == null &&
            widthScale == null &&
            useQqsRow2x1Style == null &&
            qqsRow2x1HorizontalLine == null &&
            qqsRow2x1PerimeterProgress == null &&
            complicationSizeStyles.isEmpty() &&
            visualizerStyleId == null &&
            visualizerDensity == null &&
            visualizerEnergy == null &&
            visualizerRoundedCaps == null &&
            visualizerShowTrackInfo == null &&
            batteryGaugeStyleId == null &&
            batteryInsideHeightScale == null &&
            mediaLongStyleId == null &&
            !hasComplicationInsideOverride

    companion object {
        const val MIN_BATTERY_INSIDE_HEIGHT_SCALE = 0.40f
        const val MAX_BATTERY_INSIDE_HEIGHT_SCALE = 1.80f
        const val MAX_CLASSIC_BATTERY_INSIDE_HEIGHT_SCALE = 1.00f
        const val DEFAULT_BATTERY_INSIDE_HEIGHT_SCALE = 1.00f
    }
}

data class TileCornerStyle(
    val activeCornerDp: Float = 22f,
    val inactiveCornerDp: Float = 22f,
    val replaceXmlWithRounded: Boolean? = null
) {
    val isDefault: Boolean
        get() = kotlin.math.abs(activeCornerDp - 22f) < 0.05f &&
            kotlin.math.abs(inactiveCornerDp - 22f) < 0.05f &&
            replaceXmlWithRounded == null
}

enum class TileIconBgStyle(val id: String, val label: String) {
    SOFT_TINTED("soft_tinted", "Soft Fill"),
    FILLED("filled", "Solid Fill"),
    OUTLINED("outlined", "Outline"),
    TONAL_RING("tonal_ring", "Tinted Ring"),
    GLASS("glass", "Glass"),
    GRADIENT("gradient", "Gradient");

    companion object {
        fun fromId(id: String?): TileIconBgStyle {
            return entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: SOFT_TINTED
        }
    }
}

enum class TileInsideIconPosition(val id: String, val label: String) {
    TOP_START("top_left", "Top Left"),
    TOP_CENTER("top_center", "Top Center"),
    TOP_END("top_right", "Top Right"),
    CENTER_START("left_center", "Left Center"),
    CENTER("center", "Center"),
    CENTER_END("right_center", "Right Center"),
    BOTTOM_START("bottom_left", "Bottom Left"),
    BOTTOM_CENTER("bottom_center", "Bottom Center"),
    BOTTOM_END("bottom_right", "Bottom Right");

    companion object {
        fun fromId(id: String?): TileInsideIconPosition {
            return entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: CENTER
        }
    }
}

enum class TileInsideLabelPosition(val id: String, val label: String) {
    TOP_START("top_left", "Top Left"),
    TOP_CENTER("top_center", "Top Center"),
    TOP_END("top_right", "Top Right"),
    CENTER_START("left_center", "Left Center"),
    CENTER("center", "Center"),
    CENTER_END("right_center", "Right Center"),
    BOTTOM_START("bottom_left", "Bottom Left"),
    BOTTOM_CENTER("bottom_center", "Bottom Center"),
    BOTTOM_END("bottom_right", "Bottom Right");

    companion object {
        fun fromId(id: String?): TileInsideLabelPosition {
            return entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: BOTTOM_CENTER
        }
    }
}

/**
 * Per-tile overrides for inside-tile styling in Advanced Edit Mode.
 * Any null field inherits the corresponding global preference in PanelPreferences.
 */
data class TileInsideStyle(
    val iconPosition: TileInsideIconPosition? = null,
    val iconBgEnabled: Boolean? = null,
    val iconBgUseRounded: Boolean? = null,
    val iconBgCornerDp: Float? = null,
    val iconBgShapeId: String? = null,
    val iconBgStyle: TileIconBgStyle? = null,
    val hideLabel: Boolean? = null,
    val labelsInside: Boolean? = null,
    val labelPosition: TileInsideLabelPosition? = null,
    val iconSizeDp: Float? = null,
    val labelSizeSp: Float? = null,
    val iconOffsetPaddingDp: Float? = null,
    val labelOffsetPaddingDp: Float? = null,
    val hideSubtitle: Boolean? = null,
    val subtitlesInside: Boolean? = null
) {
    val isDefault: Boolean
        get() = iconPosition == null &&
            iconBgEnabled == null &&
            iconBgUseRounded == null &&
            iconBgCornerDp == null &&
            iconBgShapeId == null &&
            iconBgStyle == null &&
            hideLabel == null &&
            labelsInside == null &&
            labelPosition == null &&
            iconSizeDp == null &&
            labelSizeSp == null &&
            iconOffsetPaddingDp == null &&
            labelOffsetPaddingDp == null &&
            hideSubtitle == null &&
            subtitlesInside == null

    companion object {
        const val DEFAULT_ICON_SIZE_DP = 24.0f
        const val MIN_ICON_SIZE_DP = 12.0f
        const val MAX_ICON_SIZE_DP = 44.0f

        const val DEFAULT_LABEL_SIZE_SP = 10.0f
        const val MIN_LABEL_SIZE_SP = 7.0f
        const val MAX_LABEL_SIZE_SP = 18.0f

        const val DEFAULT_OFFSET_PADDING_DP = 6.0f
        const val MIN_OFFSET_PADDING_DP = 0.0f
        const val MAX_OFFSET_PADDING_DP = 24.0f
    }
}

enum class BrightnessTileSliderStyle(
    val id: String,
    val label: String,
    val description: String
) {
    MATERIAL_3("material_3", "Material 3", "Track with tonal capsule thumb & crisp gap"),
    PILL("pill", "Pill", "Full-bleed rounded pill fill with live percentage"),
    WAVY("wavy", "Wavy", "Playful animated sine-wave progress track"),
    MINIMAL("minimal", "Minimal Line", "Thin precision bar with subtle glowing dot"),
    GRADIENT_PILL("gradient_pill", "Gradient Pill", "Luminous multi-tone gradient slider bar"),
    SPLIT_CAPSULE("split_capsule", "Split Capsule", "Split rounded bar with protruding handle and adaptive icon");

    companion object {
        fun fromId(id: String?): BrightnessTileSliderStyle {
            return entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: MATERIAL_3
        }
    }
}

enum class Volume2x2Variant(
    val id: String,
    val label: String,
    val description: String
) {
    SLIDER_STEPPER(
        "slider_stepper",
        "Slider & +/-",
        "Volume slider on the left, + top-right, - bottom-right"
    ),
    SOUND_MODES(
        "sound_modes",
        "Sound Modes",
        "Sound ON button on top, Vibrate bottom-left, Silent bottom-right"
    );

    companion object {
        fun fromId(id: String?): Volume2x2Variant {
            return entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: SLIDER_STEPPER
        }
    }
}

/**
 * Customization settings for the 4x1 Media Complication strip.
 */
data class Media4x1Config(
    val hideArtwork: Boolean = false,
    val showPrevButton: Boolean = false,
    val showPlayPauseButton: Boolean = true,
    val showNextButton: Boolean = false
) {
    val isDefault: Boolean
        get() = !hideArtwork && !showPrevButton && showPlayPauseButton && !showNextButton
}

data class PresetTileStyleSection(
    val customActiveShapes: Map<String, String> = emptyMap(),
    val customInactiveShapes: Map<String, String> = emptyMap(),
    val cornerStyles: Map<String, TileCornerStyle> = emptyMap(),
    val largeStyles: Map<String, LargeTileCustomStyle> = emptyMap(),
    val insideStyles: Map<String, TileInsideStyle> = emptyMap()
)

data class PresetComplicationSection(
    val activeShapeId: String = "circle",
    val inactiveShapeId: String = "circle",
    val arcThicknessDp: Float = 4.0f,
    val outlineEnabled: Boolean = false,
    val sublinePlacementId: String = "inside_ring",
    val brightnessTileSliderStyleId: String = BrightnessTileSliderStyle.MATERIAL_3.id,
    val volumeTileSliderStyleId: String = BrightnessTileSliderStyle.MATERIAL_3.id,
    val volume2x2VariantId: String = Volume2x2Variant.SLIDER_STEPPER.id,
    val media4x1Config: Media4x1Config = Media4x1Config(),
    val batteryCornerDp: Float = 8.0f,
    val widthScale: Float = 1.0f,
    val enableQqsComplicationsRow: Boolean = false,
    val qqs2x1ComplicationIds: List<String> = emptyList(),
    val qqs2x1HorizontalLine: Boolean = false,
    val qqs2x1PerimeterProgress: Boolean = false,
    val qqs2x1ActiveCornerDp: Float = 28.0f,
    val qqs2x1InactiveCornerDp: Float = 12.0f,
    val qqs2x1TileHeightDp: Int = 56,
    val perTileStyling: PresetTileStyleSection = PresetTileStyleSection()
)

data class PresetWidgetPositionsSection(
    val positions: Map<String, TileGridPosition> = emptyMap(),
    val activeOrderIndices: Map<String, Int> = emptyMap()
)

data class PresetWidgetSizesSection(
    val spans: Map<String, TileGridSpan> = emptyMap(),
    val removeBackground: Boolean = false,
    val contentPaddingDp: Float = 0.0f,
    val widthScale: Float = 1.0f,
    val hideSubtitles: Boolean = true,
    val perWidgetStyling: PresetTileStyleSection = PresetTileStyleSection()
)

data class PresetQqsSection(
    val isPresent: Boolean = false,
    // 1. QQS layout
    val customLayoutEnabled: Boolean = false,
    val activeTileIds: List<String> = emptyList(),
    val tilePositions: Map<String, TileGridPosition> = emptyMap(),
    val tileSpans: Map<String, TileGridSpan> = emptyMap(),
    val pageRowHeights: Map<String, Float> = emptyMap(),
    // 2. QQS icon styling (regular tiles)
    val iconStyling: PresetTileStyleSection = PresetTileStyleSection(),
    // 3. QQS widget styling
    val widgetStyling: PresetTileStyleSection = PresetTileStyleSection(),
    // 4. QQS complication styling
    val complicationStyling: PresetTileStyleSection = PresetTileStyleSection(),
    // 5. QQS rows
    val rowCount: Int = 1,
    // 6. QQS tile size (dp)
    val tileSizeDp: Int = 48,
    // 7. QQS icons/row
    val iconsPerRow: Int = 6,
    // 8. Independent QQS global settings
    val globalSettings: QqsGlobalTileSettings? = null,
    // 9. Per-page z-order layer ordering (send-to-back)
    val pageLayerOrders: Map<Int, List<String>> = emptyMap()
)

data class SavedLayoutPreset(
    val id: String,
    val name: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    // 0. Global settings
    val globalSettingsJson: String = "{}",
    // 1. Tile positions and sizes
    val tilePositions: Map<String, TileGridPosition> = emptyMap(),
    val tileSpans: Map<String, TileGridSpan> = emptyMap(),
    val activeTileIds: List<String> = emptyList(),
    // 2. Tile styling settings
    val tileStyling: PresetTileStyleSection = PresetTileStyleSection(),
    // 3. Complication styling settings
    val complicationStyling: PresetComplicationSection = PresetComplicationSection(),
    // 4. Widget positions
    val widgetPositions: PresetWidgetPositionsSection = PresetWidgetPositionsSection(),
    // 5. Widget sizes
    val widgetSizes: PresetWidgetSizesSection = PresetWidgetSizesSection(),
    // 6. QQS layout, per-category styling, rows, tile size, and icons/row
    val qqsSection: PresetQqsSection = PresetQqsSection(),
    // 7. Separate Landscape QQS tile layout (historically named landscapeQsLayout)
    val landscapeQsLayout: QsLandscapeLayoutConfig? = null,
    // 8. Portrait QS per-page z-order layer ordering (send-to-back)
    val tilePageLayerOrders: Map<Int, List<String>> = emptyMap(),
    // 9. Hidden tile IDs (nullable so legacy presets without this field preserve current hidden tiles)
    val hiddenTileIds: Set<String>? = null,
    // 10. Full side-data snapshots so presets and JSON export/import carry the exact same state graph
    val multiComplicationsJson: String? = null,
    val complicationActionsJson: String? = null,
    val tileCommandsJson: String? = null,
    val customShapesJson: String? = null
)

data class AppliedLayoutPresetResult(
    val activeTiles: List<QsTileModel>,
    val inactiveTiles: List<QsTileModel>,
    val tileSpans: Map<String, TileGridSpan>,
    val tilePositions: Map<String, TileGridPosition>,
    val qqsActiveTiles: List<QsTileModel> = emptyList(),
    val qqsTileSpans: Map<String, TileGridSpan> = emptyMap(),
    val qqsTilePositions: Map<String, TileGridPosition> = emptyMap()
)




