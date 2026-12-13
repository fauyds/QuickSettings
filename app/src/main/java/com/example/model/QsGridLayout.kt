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
    val contentPaddingDp: Float? = null
) {
    val isDefault: Boolean
        get() = preset == LargeTileStylePreset.DEFAULT &&
            customAccentArgb == null &&
            topRimOverride == null &&
            removeBackground == null &&
            contentPaddingDp == null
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



