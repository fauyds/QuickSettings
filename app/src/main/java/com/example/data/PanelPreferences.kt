package com.example.data

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.example.model.AppliedLayoutPresetResult
import com.example.model.BrightnessTileSliderStyle
import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.PresetComplicationSection
import com.example.model.PresetQqsSection
import com.example.model.PresetTileStyleSection
import com.example.model.PresetWidgetPositionsSection
import com.example.model.PresetWidgetSizesSection
import com.example.model.QqsGlobalTileSettings
import com.example.model.QsLandscapeLayoutConfig
import com.example.model.QsGridLayout
import com.example.model.QsTileModel
import com.example.model.SavedLayoutPreset
import com.example.model.TileGridPosition
import com.example.model.TileGridSpan
import com.example.model.Media4x1Config
import com.example.model.TileIconBgStyle
import com.example.model.TileInsideIconPosition
import com.example.model.TileInsideLabelPosition
import com.example.model.Volume2x2Variant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ThemeMode(val id: String, val displayName: String) {
    SYSTEM("system", "System Default"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SYSTEM
    }
}

enum class GlassBackdropMode(val id: String, val label: String) {
    OFF("off", "Off"),
    FROSTED("frosted", "Frosted"),
    LIQUID("liquid", "Liquid");

    companion object {
        fun fromId(id: String?): GlassBackdropMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: OFF
    }
}

enum class RefractionStyle(
    val id: String,
    val label: String,
    val shaderIndex: Int,
    val defaultSensitivity: Float = 0.60f,
    val defaultScale: Float = 0.50f,
    val defaultDispersion: Float = 0.60f,
    val customSliderTitle: String? = null,
    val customSliderDescription: String? = null,
    val defaultCustomParam: Float = 0.50f
) {
    LIQUID("liquid", "Liquid", 0, defaultSensitivity = 0.50f, defaultScale = 0.50f, defaultDispersion = 0.55f),
    GRID(
        id = "grid",
        label = "Grid",
        shaderIndex = 1,
        defaultSensitivity = 0.60f,
        defaultScale = 0.45f,
        defaultDispersion = 0.65f,
        customSliderTitle = "Tile Curvature",
        customSliderDescription = "Convex spherical pillow dome curvature per tile (0% – 100%)",
        defaultCustomParam = 0.50f
    ),
    RIBBED("ribbed", "Ribbed", 2, defaultSensitivity = 0.65f, defaultScale = 0.45f, defaultDispersion = 0.60f),
    HEX("hex", "Hex", 3, defaultSensitivity = 0.60f, defaultScale = 0.50f, defaultDispersion = 0.60f),
    HAMMER(
        id = "hammer",
        label = "Hammer",
        shaderIndex = 4,
        defaultSensitivity = 0.60f,
        defaultScale = 0.50f,
        defaultDispersion = 0.55f,
        customSliderTitle = "Hammer Depth",
        customSliderDescription = "Hammered dimple indentation depth & curvature (0% – 100%)",
        defaultCustomParam = 0.55f
    ),
    VORONOI(
        id = "voronoi",
        label = "Voronoi",
        shaderIndex = 5,
        defaultSensitivity = 0.65f,
        defaultScale = 0.55f,
        defaultDispersion = 0.65f,
        customSliderTitle = "Shard Tilt",
        customSliderDescription = "Crystal shard facet prism tilt intensity (0% – 100%)",
        defaultCustomParam = 0.60f
    ),
    CHEVRON(
        id = "chevron",
        label = "Chevron",
        shaderIndex = 6,
        defaultSensitivity = 0.60f,
        defaultScale = 0.45f,
        defaultDispersion = 0.60f,
        customSliderTitle = "Chevron Width",
        customSliderDescription = "Horizontal zigzag span & V-angle width (0% – 100%)",
        defaultCustomParam = 0.50f
    ),
    WAVY("wavy", "Wavy", 7, defaultSensitivity = 0.65f, defaultScale = 0.50f, defaultDispersion = 0.70f),
    DIAMOND(
        id = "diamond",
        label = "Diamond",
        shaderIndex = 8,
        defaultSensitivity = 0.60f,
        defaultScale = 0.45f,
        defaultDispersion = 0.60f,
        customSliderTitle = "Facet Depth",
        customSliderDescription = "Diamond bevel depth & pyramidal slope (0% – 100%)",
        defaultCustomParam = 0.55f
    ),
    SCALES(
        id = "scales",
        label = "Scales",
        shaderIndex = 9,
        defaultSensitivity = 0.60f,
        defaultScale = 0.50f,
        defaultDispersion = 0.60f,
        customSliderTitle = "Scallop Curve",
        customSliderDescription = "Arch curvature & dome profile of overlapping scales (0% – 100%)",
        defaultCustomParam = 0.55f
    ),
    LOUVRE(
        id = "louvre",
        label = "Louvre",
        shaderIndex = 10,
        defaultSensitivity = 0.65f,
        defaultScale = 0.45f,
        defaultDispersion = 0.60f,
        customSliderTitle = "Prism Ramp",
        customSliderDescription = "Slat wedge tilt & asymmetric prism slope steepness (0% – 100%)",
        defaultCustomParam = 0.55f
    ),
    PLASMA(
        id = "plasma",
        label = "Plasma",
        shaderIndex = 11,
        defaultSensitivity = 0.65f,
        defaultScale = 0.50f,
        defaultDispersion = 0.70f,
        customSliderTitle = "Molten Warp",
        customSliderDescription = "Fluid wave phase coupling & turbulence warp (0% – 100%)",
        defaultCustomParam = 0.60f
    ),
    OCTAGON("octagon", "Octagon", 12, defaultSensitivity = 0.60f, defaultScale = 0.48f, defaultDispersion = 0.65f),
    SCAN(
        id = "scan",
        label = "Scan",
        shaderIndex = 13,
        defaultSensitivity = 0.65f,
        defaultScale = 0.40f,
        defaultDispersion = 0.60f,
        customSliderTitle = "Raster Shift",
        customSliderDescription = "Horizontal scanline phase stagger & raster shear (0% – 100%)",
        defaultCustomParam = 0.55f
    );

    companion object {
        fun fromId(id: String?): RefractionStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: LIQUID
    }
}

enum class ComplicationArcMonetMode(val id: String, val label: String) {
    DEFAULT("default", "Auto (Default)"),
    PRIMARY("primary", "Primary"),
    SECONDARY("secondary", "Secondary"),
    TERTIARY("tertiary", "Tertiary");

    companion object {
        fun fromId(id: String?): ComplicationArcMonetMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
    }
}

enum class QsPanelStyle(val id: String, val displayName: String, val description: String) {
    DEFAULT("default", "Default (Modern)", "Modern Jetpack Compose dynamic theme layout"),
    ANDROID_OREO("android_oreo", "Android 8.0 Oreo Style", "Classic Android 8.0 Oreo Quick Settings layout"),
    ANDROID_MARSHMALLOW("android_marshmallow", "Android 6.0 Marshmallow Style", "Classic Android 6.0 Marshmallow two-tone flat Quick Settings layout"),
    ANDROID_KITKAT("android_kitkat", "Android 4.4 KitKat Style", "Classic Android 4.4 KitKat Flat Holo Quick Settings layout");

    companion object {
        fun fromId(id: String?): QsPanelStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
    }
}

enum class ScreenRecordResolution(val id: String, val title: String, val subtitle: String, val targetWidth: Int?) {
    NATIVE("native", "Native", "Device display resolution", null),
    RES_1080P("1080p", "1080p Full HD", "1080p (High clarity)", 1080),
    RES_720P("720p", "720p HD", "720p (Balanced)", 720),
    RES_480P("480p", "480p SD", "480p (Smaller size)", 480);

    companion object {
        fun fromId(id: String?): ScreenRecordResolution =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NATIVE
    }
}

enum class ScreenRecordAudioSource(val id: String, val title: String, val subtitle: String) {
    MUTE("mute", "Mute", "No audio"),
    INTERNAL("internal", "Internal Audio", "System & app playback"),
    MIC("mic", "Microphone", "Device microphone"),
    INTERNAL_AND_MIC("internal_mic", "System + Mic", "Internal audio & microphone");

    companion object {
        fun fromId(id: String?): ScreenRecordAudioSource =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MIC
    }
}

enum class ScreenRecordFps(val id: String, val fps: Int, val title: String) {
    FPS_60("60", 60, "60 FPS (Smoother)"),
    FPS_30("30", 30, "30 FPS (Standard)");

    companion object {
        fun fromId(id: String?): ScreenRecordFps =
            entries.firstOrNull { it.id == id } ?: FPS_60
    }
}

enum class EditButtonPosition(val id: String, val label: String) {
    FOOTER("footer", "Footer Only"),
    HEADER("header", "Header Only"),
    BOTH("both", "Header & Footer"),
    NONE("none", "Hidden");

    companion object {
        fun fromId(id: String?): EditButtonPosition =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FOOTER
    }
}

enum class DatePosition(val id: String, val label: String) {
    NEXT_TO_TIME("inline", "Next to Time"),
    BELOW_TIME("below", "Below Time"),
    HEADER_RIGHT("right", "Header Right"),
    QQS_PANEL("qqs_panel", "QQS Panel"),
    HIDDEN("hidden", "Hidden");

    companion object {
        fun fromId(id: String?): DatePosition =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BELOW_TIME
    }
}

enum class HeaderClockCategory(val id: String, val label: String) {
    CLASSIC("classic", "Classic"),
    CAPSULES("capsules", "Capsules"),
    DISPLAY("display", "Display"),
    ANALOG("analog", "Analog");
}

enum class HeaderClockStyle(
    val id: String,
    val label: String,
    val description: String,
    val category: HeaderClockCategory
) {
    DEFAULT("default", "Classic", "Clean bold digits matching standard header typography", HeaderClockCategory.CLASSIC),
    EDITORIAL("editorial", "Editorial", "Serif hours paired with an accent colon and Sans minutes badge", HeaderClockCategory.CLASSIC),
    ACCENT_UNDERLINE("accent_underline", "Underline", "Modern display digits anchored on a two-tone accent bar", HeaderClockCategory.CLASSIC),
    TWO_TONE_TYPO("two_tone_typo", "Dual Tone", "Tight-tracked heavy hours beside Monet-tinted light minutes", HeaderClockCategory.CLASSIC),

    SPLIT_PILLS("split_pills", "Split Pills", "Dual modular capsules separating hours and minutes", HeaderClockCategory.CAPSULES),
    STACKED_BAR("stacked_bar", "Stacked Bar", "Slender Monet accent bar alongside stacked digits", HeaderClockCategory.CAPSULES),
    MONO_TERMINAL("mono_terminal", "Terminal", "Tabular monospace digits framed in crisp accent brackets", HeaderClockCategory.CAPSULES),
    OUTLINE_CAPSULE("outline_capsule", "Outline Pill", "Crisp accented border capsule housing tabular digits", HeaderClockCategory.CAPSULES),
    SOLID_CAPSULE("solid_capsule", "Solid Pill", "Full Monet-filled pill housing crisp high-contrast tabular time", HeaderClockCategory.CAPSULES),
    NESTED_CAPSULE("nested_capsule", "Inset Duo", "Tactile outer soft pill cradling a solid Monet hour capsule", HeaderClockCategory.CAPSULES),
    MERIDIAN_CAPSULE("meridian_capsule", "AM/PM Pill", "Soft time capsule paired with a docked solid meridian badge", HeaderClockCategory.CAPSULES),
    OUTLINED_SPLIT_PILLS("outlined_split_pills", "Dual Frame", "Solid Monet hour capsule paired beside a framed minute capsule", HeaderClockCategory.CAPSULES),

    VERTICAL_STACK("vertical_stack", "Tall Stack", "Oversized stacked hours above accented minutes", HeaderClockCategory.DISPLAY),
    SLASH_DIGITAL("slash_digital", "Slash Time", "Diagonal accent slash dividing bold hours and crisp minutes", HeaderClockCategory.DISPLAY),
    SERIF_DISPLAY("serif_display", "Grand Serif", "Editorial serif numerals separated by a warm Monet jewel dot", HeaderClockCategory.DISPLAY),
    BADGE_DUO("badge_duo", "Badge Duo", "Monet-filled hour pill paired beside lightweight minute numerals", HeaderClockCategory.DISPLAY),
    TALL_WIRE("tall_wire", "N95 Digital", "Tall narrow rounded-stroke geometric digits with lower-anchored dots", HeaderClockCategory.DISPLAY),

    ANALOG_MINIMAL("analog_minimal", "Minimal Dial", "Clean circular analog dial with cardinal markers and Monet hands", HeaderClockCategory.ANALOG),
    ANALOG_SWISS("analog_swiss", "Swiss Rail", "High-contrast 12-tick watch face with a lollipop minute hand", HeaderClockCategory.ANALOG),
    ANALOG_SQUIRCLE("analog_squircle", "Squircle Dial", "Rounded-square Expressive dial with a minute progress arc", HeaderClockCategory.ANALOG),
    ANALOG_COMBO("analog_combo", "Chronograph", "Compact analog dial paired side-by-side with bold digital time", HeaderClockCategory.ANALOG),
    ANALOG_BAUHAUS("analog_bauhaus", "Bauhaus", "Geometric modernist watch face with quarter accent indices and baton hands", HeaderClockCategory.ANALOG),
    ANALOG_DIVER("analog_diver", "Diver Bezel", "Thick outer bezel with 12-o'clock triangle marker and bold hands", HeaderClockCategory.ANALOG),
    ANALOG_OCTAGON("analog_octagon", "Octagon Case", "Chamfered octagonal bezel framing a precision brushed inner dial", HeaderClockCategory.ANALOG),
    ANALOG_ORBIT("analog_orbit", "Orbit Track", "Concentric orbital tracks with gliding hour and minute planet spheres", HeaderClockCategory.ANALOG),
    ANALOG_SKELETON("analog_skeleton", "Sweep Arc", "Ringless dial tracing live Monet sweep arcs for both hour and minute", HeaderClockCategory.ANALOG),
    ANALOG_NEO_DUO("analog_neo_duo", "Split Face", "Two-tone pie-sector dial shaded to the minute with inverted hands", HeaderClockCategory.ANALOG),
    ANALOG_DRESS("analog_dress", "Dress Ring", "Double-ring classic dress watch with 12 indices and slender hands", HeaderClockCategory.ANALOG),
    ANALOG_COMPASS("analog_compass", "Field Compass", "Tactical crosshair field dial with triangular north 12-o'clock index", HeaderClockCategory.ANALOG),
    ANALOG_FRAME_SQUARE("analog_frame_square", "N95 Analog", "Outlined rounded-square dial with 12-o'clock tick, 3-o'clock dot, and hollow hub", HeaderClockCategory.ANALOG);

    companion object {
        fun fromId(id: String?): HeaderClockStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
    }
}

enum class HeaderDateCategory(val id: String, val label: String) {
    TYPOGRAPHY("typography", "Type"),
    BADGES("badges", "Badges"),
    COMPACT("compact", "Compact"),
    JOURNAL("journal", "Journal");
}

enum class HeaderDateStyle(
    val id: String,
    val label: String,
    val description: String,
    val category: HeaderDateCategory
) {
    DEFAULT("default", "Classic", "Clean weekday, month, and day matching standard header typography", HeaderDateCategory.TYPOGRAPHY),
    FULL_EDITORIAL("full_editorial", "Editorial", "Serif weekday paired with accent dot and sans-serif date", HeaderDateCategory.TYPOGRAPHY),
    UPPERCASE_TRACKED("uppercase_tracked", "Micro Caps", "Wide-tracked uppercase weekday and month with accent dot", HeaderDateCategory.TYPOGRAPHY),
    WEEKDAY_SPLIT("weekday_split", "Split Weight", "Bold weekday alongside light translucent month and day", HeaderDateCategory.TYPOGRAPHY),

    DAY_CAPSULE("day_capsule", "Day Badge", "Monet accent badge for weekday beside bold month and day", HeaderDateCategory.BADGES),
    CALENDAR_CHIP("calendar_chip", "Day Card", "Mini calendar card showing day number beside weekday and month", HeaderDateCategory.BADGES),
    SOFT_PILL("soft_pill", "Tinted Pill", "Rounded pill capsule with Monet indicator dot and date", HeaderDateCategory.BADGES),
    OUTLINED_TAG("outlined_tag", "Outline Tag", "Stroked minimalist tag framing uppercase weekday and date", HeaderDateCategory.BADGES),
    DUO_DATE_PILLS("duo_date_pills", "Dual Pills", "Monet weekday pill paired beside a soft month-day capsule", HeaderDateCategory.BADGES),
    DAY_CIRCLE_BADGE("day_circle_badge", "Day Circle", "Circular Monet day badge paired with weekday and month", HeaderDateCategory.BADGES),
    RIBBON_FLAG("ribbon_flag", "Banner Tag", "Expressive asymmetric flag badge highlighting weekday and date", HeaderDateCategory.BADGES),
    DOT_MATRIX_CHIP("dot_matrix_chip", "Status Chip", "Outlined capsule with double-ring Monet indicator dot and date", HeaderDateCategory.BADGES),

    SLASH_COMPACT("slash_compact", "Tabular", "Compact weekday label paired with tabular numeric date", HeaderDateCategory.COMPACT),
    ISO_MONO("iso_mono", "ISO Mono", "Monospace tabular YYYY-MM-DD readout with accent dashes", HeaderDateCategory.COMPACT),
    SLASH_DAY_NUM("slash_day_num", "Slash Date", "Day-month slash format paired with compact weekday label", HeaderDateCategory.COMPACT),
    STACKED_DATE("stacked_date", "Stacked", "Monet accent bar beside micro weekday stacked over bold date", HeaderDateCategory.COMPACT),
    STACKED_CLEAN("stacked_clean", "Stacked Clean", "Micro uppercase weekday stacked cleanly over bold date without a side bar", HeaderDateCategory.COMPACT),

    STAMP_POSTAL("stamp_postal", "Date Stamp", "Framed dual-cell calendar stamp beside compact weekday label", HeaderDateCategory.JOURNAL),
    UNDERLINE_DATE("underline_date", "Underline", "Crisp date display anchored on a two-tone Monet accent bar", HeaderDateCategory.JOURNAL),
    ORDINAL_SERIF("ordinal_serif", "Ordinal", "Literary serif weekday and ordinal day suffix in high contrast", HeaderDateCategory.JOURNAL),
    WEEK_PROGRESS("week_progress", "Week Bar", "Date readout above a 7-day weekly progress indicator bar", HeaderDateCategory.JOURNAL);

    companion object {
        fun fromId(id: String?): HeaderDateStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
    }
}

enum class BatteryIndicatorCategory(val id: String, val label: String) {
    CLASSIC("classic", "Classic"),
    CAPSULES("capsules", "Capsules"),
    RINGS("rings", "Rings"),
    BARS("bars", "Meters");
}

enum class BatteryIndicatorStyle(
    val id: String,
    val label: String,
    val description: String,
    val category: BatteryIndicatorCategory
) {
    // CLASSIC (12 styles — Pages 1..3)
    DEFAULT("default", "Classic", "Standard upright battery icon paired with percentage", BatteryIndicatorCategory.CLASSIC),
    IOS_PILL("ios_pill", "Capsule Cell", "Rounded horizontal battery cell with positive cap and fill", BatteryIndicatorCategory.CLASSIC),
    VERTICAL_TUBE("vertical_tube", "Vertical Cell", "Upright cylinder battery tube with liquid fill level", BatteryIndicatorCategory.CLASSIC),
    SOLID_BLOCK("solid_block", "Solid Cell", "Wide filled battery block with percentage inside body", BatteryIndicatorCategory.CLASSIC),
    HORIZONTAL_CELL("horizontal_cell", "Landscape", "Sleek landscape battery cell with separated percentage readout", BatteryIndicatorCategory.CLASSIC),
    SEGMENTED_CELL("segmented_cell", "4-Cell", "Horizontal battery shell divided into 4 solid charge blocks", BatteryIndicatorCategory.CLASSIC),
    RETRO_CELL("retro_cell", "Retro Cell", "Chamfered industrial battery cell with vertical tick fill", BatteryIndicatorCategory.CLASSIC),
    VERTICAL_SPLIT("vertical_split", "Upright Dual", "Tall rounded upright cell with crisp two-tone fill and %", BatteryIndicatorCategory.CLASSIC),
    ICON_INSIDE("icon_inside", "Inside Cell", "Upright classic battery icon displaying percentage inside body", BatteryIndicatorCategory.CLASSIC),
    SLANT_CELL("slant_cell", "Slant Cell", "Forward-tilted horizontal battery shell with external %", BatteryIndicatorCategory.CLASSIC),
    DETACHED_CAP("detached_cap", "Floating Cap", "Clean rounded cell with detached pill cap and percentage", BatteryIndicatorCategory.CLASSIC),
    TEXT_ONLY("text_only", "Minimal Text", "Clean numeric battery percentage with subtle status accent", BatteryIndicatorCategory.CLASSIC),

    // CAPSULES (12 styles — Pages 1..3)
    SOLID_PILL("solid_pill", "Solid Pill", "Full Monet accent capsule housing battery icon and percent", BatteryIndicatorCategory.CAPSULES),
    OUTLINE_CAPSULE("outline_capsule", "Outline Pill", "Crisp stroked capsule with battery glyph and percentage", BatteryIndicatorCategory.CAPSULES),
    DUAL_BADGE("dual_badge", "Split Badge", "Docked Monet icon badge beside soft percent chip", BatteryIndicatorCategory.CAPSULES),
    DOT_INDICATOR("dot_indicator", "Status Dot", "Expressive capsule with live battery status dot", BatteryIndicatorCategory.CAPSULES),
    PERCENT_CHIP("percent_chip", "Ribbon Tag", "Tabular percent chip anchored by left Monet accent bar", BatteryIndicatorCategory.CAPSULES),
    LEAF_BADGE("leaf_badge", "Leaf Badge", "Asymmetric 12dp/4dp Expressive badge with charge meter", BatteryIndicatorCategory.CAPSULES),
    TERMINAL_BRACKET("terminal_bracket", "Terminal", "Monospace [ 85% ] bracket readout with charge accent", BatteryIndicatorCategory.CAPSULES),
    SPLIT_VALUE("split_value", "Bold Split", "Heavy numeric readout paired with micro % and level bar", BatteryIndicatorCategory.CAPSULES),
    PROGRESS_PILL("progress_pill", "Fill Pill", "Capsule whose horizontal fill matches current battery charge", BatteryIndicatorCategory.CAPSULES),
    HEX_TAG("hex_tag", "Cut Tag", "Chamfered octagonal tag badge with mini charge stripe", BatteryIndicatorCategory.CAPSULES),
    MICRO_PILLS("micro_pills", "Paired Pills", "Round icon orb paired beside crisp outlined percent chip", BatteryIndicatorCategory.CAPSULES),
    GLASS_CHIP("glass_chip", "Frost Chip", "Translucent bordered chip with soft specular rim and %", BatteryIndicatorCategory.CAPSULES),

    // RINGS (12 styles — Pages 1..3)
    ARC_RING("arc_ring", "Circle Ring", "Circular progress arc surrounding crisp status readout", BatteryIndicatorCategory.RINGS),
    DASHED_RING("dashed_ring", "Tick Ring", "10-step radial tick dial lighting up with charge level", BatteryIndicatorCategory.RINGS),
    THICK_GAUGE("thick_gauge", "Bold Donut", "Thick rounded-cap Monet donut gauge beside percentage", BatteryIndicatorCategory.RINGS),
    ORBIT_DIAL("orbit_dial", "Orbit Dial", "Thin orbital ring with glowing position dot at charge angle", BatteryIndicatorCategory.RINGS),
    SEMI_ARC("semi_arc", "Speedo Arc", "240-degree open speedometer meter with bold percent", BatteryIndicatorCategory.RINGS),
    EXPRESSIVE_PILL("expressive_pill", "M3 Pill", "Material 3 Expressive pill badge with dynamic asymmetrical corners", BatteryIndicatorCategory.RINGS),
    DOUBLE_RING("double_ring", "Dual Ring", "Outer charge arc paired with inner contrasting status ring", BatteryIndicatorCategory.RINGS),
    RADAR_PIE("radar_pie", "Pie Sector", "Radial filled pie disk reflecting remaining battery charge", BatteryIndicatorCategory.RINGS),
    HEX_RING("hex_ring", "Hex Gauge", "Six-sided hexagonal perimeter progress trace around %", BatteryIndicatorCategory.RINGS),
    CLOCK_DIAL("clock_dial", "12-Dot Dial", "Twelve-point circular dot ring lighting up with charge", BatteryIndicatorCategory.RINGS),
    SPLIT_HALVES("split_halves", "Split Arcs", "Twin balanced upper and lower arcs around bold %", BatteryIndicatorCategory.RINGS),
    DIAMOND_GAUGE("diamond_gauge", "Diamond", "Rotated diamond perimeter trace around numeric readout", BatteryIndicatorCategory.RINGS),

    // BARS / METERS (8 styles — Pages 1..2)
    SEGMENTED_BAR("segmented_bar", "5-Step Bars", "Five stepped vertical equalizer bars showing battery steps", BatteryIndicatorCategory.BARS),
    HORIZONTAL_SLIM("horizontal_slim", "Slim Meter", "Compact pill meter track with smooth fill beside %", BatteryIndicatorCategory.BARS),
    WAVE_BAR("wave_bar", "Wavy Meter", "Expressive undulating wave meter paired with percent", BatteryIndicatorCategory.BARS),
    TEXT_UNDERLINE("text_underline", "Underbar", "Bold tabular numerals resting on two-tone charge bar", BatteryIndicatorCategory.BARS),
    DOT_MATRIX("dot_matrix", "LED Dots", "Five circular LED dot nodes glowing to match battery level", BatteryIndicatorCategory.BARS),
    STEPPED_RULER("stepped_ruler", "Tick Ruler", "Calibrated scale ticks filling horizontally beside %", BatteryIndicatorCategory.BARS),
    SIGNAL_WEDGES("signal_wedges", "Wedge Ramp", "Sloped triangular wedge ramp meter paired with percent", BatteryIndicatorCategory.BARS),
    DUAL_RAIL("dual_rail", "Dual Rails", "Symmetrical top and bottom progress rails framing %", BatteryIndicatorCategory.BARS);

    companion object {
        fun fromId(id: String?): BatteryIndicatorStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
    }
}

enum class BatteryPercentageLocation(val id: String, val label: String) {
    HEADER("header", "In Header"),
    QQS_RIGHT("qqs_right", "In QQS (Right)"),
    HIDDEN("hidden", "Hidden");

    companion object {
        fun fromId(id: String?): BatteryPercentageLocation =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: HEADER
    }
}

enum class IndicatorIconsPosition(val id: String, val label: String) {
    ABOVE_BATTERY("above_battery", "Above Battery"),
    UNDER_BATTERY("under_battery", "Under the battery indicator"),
    BESIDE_BATTERY("beside_battery", "Beside Battery"),
    HEADER_LEFT("header_left", "Header Left"),
    QQS_PANEL("qqs_panel", "In QQS (Right)"),
    HIDDEN("hidden", "Hidden");

    companion object {
        fun fromId(id: String?): IndicatorIconsPosition =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ABOVE_BATTERY
    }
}

enum class IndicatorIconsStyleCategory(val id: String, val label: String) {
    MINIMAL("minimal", "Minimal"),
    ACCENTED("accented", "Badges & Accents")
}

enum class IndicatorIconsStyle(
    val id: String,
    val label: String,
    val category: IndicatorIconsStyleCategory
) {
    DEFAULT("default", "Default", IndicatorIconsStyleCategory.MINIMAL),
    OUTLINED("outlined", "Outlined", IndicatorIconsStyleCategory.MINIMAL),
    MONET_ACCENT("monet_accent", "Monet Accent", IndicatorIconsStyleCategory.MINIMAL),
    COLOR_CODED("color_coded", "Color Coded", IndicatorIconsStyleCategory.MINIMAL),
    CIRCLE_CHIPS("circle_chips", "Circle Chips", IndicatorIconsStyleCategory.ACCENTED),
    SQUIRCLE_CHIPS("squircle_chips", "Squircle Chips", IndicatorIconsStyleCategory.ACCENTED),
    ACCENT_DOTS("accent_dots", "Accent Dots", IndicatorIconsStyleCategory.ACCENTED),
    UNDERLINE_BAR("underline_bar", "Underline", IndicatorIconsStyleCategory.ACCENTED);

    companion object {
        fun fromId(id: String?): IndicatorIconsStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
    }
}

enum class SettingsIconLocation(val id: String, val label: String) {
    HEADER("header", "In header"),
    EXPANDED_QS("expanded_qs", "In expanded QS alongside power icon"),
    CARRIER_RIGHT("carrier_right", "In carrier container at right side"),
    HIDDEN("hidden", "Hidden");

    companion object {
        fun fromId(id: String?): SettingsIconLocation =
            entries.firstOrNull { 
                it.id.equals(id, ignoreCase = true) ||
                (it == HEADER && id.equals("in header", ignoreCase = true)) ||
                (it == EXPANDED_QS && (id.equals("in expanded qs", ignoreCase = true) || id.equals("expanded", ignoreCase = true))) ||
                (it == CARRIER_RIGHT && id.equals("carrier right", ignoreCase = true))
            } ?: EXPANDED_QS
    }
}

enum class TileShape(val id: String, val label: String, val description: String) {
    CIRCLE("circle", "Circle", "Classic round tile shape"),
    SQUIRCLE("squircle", "Squircle", "Rounded square with 14dp corners"),
    SQUARE("square", "Square", "Sharp square with 4dp corners"),
    TEARDROP("teardrop", "Teardrop", "Asymmetric teardrop style"),
    PILL("pill", "12dp Square", "Square with 12dp rounded corners"),
    CUSTOM_1("custom_1", "Leaf", "Leaf shape with diagonal rounded corners"),
    CUSTOM_3("custom_3", "Arch", "Arch / dome with rounded top corners"),
    CUSTOM_8("custom_8", "Hexagon", "Six-sided regular hexagon"),
    CLOUD("cloud", "Cloud", "Fluffy cloud shape with rounded bumps"),
    OCTAGON("octagon", "Octagon", "Eight-sided symmetrical polygon"),
    STAMP("stamp", "Stamp", "Postage stamp style with scalloped edges");

    companion object {
        fun fromId(id: String?): TileShape =
            entries.firstOrNull { 
                it.id.equals(id, ignoreCase = true) || 
                (it == PILL && (
                    id.equals("12dp_square", ignoreCase = true) || 
                    id.equals("12dp square", ignoreCase = true) ||
                    id.equals("12dp", ignoreCase = true) ||
                    id.equals("8dp_square", ignoreCase = true) || 
                    id.equals("8dp square", ignoreCase = true) ||
                    id.equals("8dp", ignoreCase = true) ||
                    id.equals("16dp_square", ignoreCase = true) || 
                    id.equals("16dp square", ignoreCase = true)
                )) ||
                (it == CUSTOM_8 && id.equals("hexagon", ignoreCase = true))
            } ?: CIRCLE
    }
}

enum class ProgressBarStyle(val id: String, val label: String, val description: String) {
    DEFAULT("default", "M3", "Standard Material 3 slider"),
    STRAIGHT("straight", "Straight", "Clean minimal straight progress bar"),
    WAVY("wavy", "Wavy", "Android 13/14 squiggly wave progress bar"),
    ANDROID_12("android_12", "Android 12", "Android 12 thick pill style slider bar");

    companion object {
        fun fromId(id: String?): ProgressBarStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
    }
}

enum class QsPageIndicatorStyle(val id: String, val label: String, val description: String) {
    DOTS("dots", "Dots", "Circular page indicator dots"),
    HORIZONTAL_LINES("horizontal_lines", "Lines", "Horizontal dashes for each page"),
    DOTS_WITH_ACTIVE_LINE("dots_active_line", "Dots + Line", "Dots for inactive tabs and a line for active"),
    SLIDING_TRACK("sliding_track", "Sliding Line", "A horizontal line with an active sliding bar");

    companion object {
        fun fromId(id: String?): QsPageIndicatorStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DOTS
    }
}

enum class QsTilePressAnimation(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    NONE(
        id = "none",
        label = "None",
        shortLabel = "None",
        description = "Instant tap response without press transform or motion"
    ),
    BOUNCE(
        id = "bounce",
        label = "Squish Bounce",
        shortLabel = "Bounce",
        description = "Compresses inward on press with spring overshoot on release"
    ),
    ELASTIC_SQUEEZE(
        id = "elastic_squeeze",
        label = "Elastic Squeeze",
        shortLabel = "Squeeze",
        description = "Squashes vertically and stretches horizontally like a soft pill"
    ),
    DEPTH_TILT(
        id = "depth_tilt",
        label = "3D Depth Push",
        shortLabel = "3D Push",
        description = "Rocks gently in 3D perspective and presses downward like a keycap"
    ),
    WOBBLE(
        id = "wobble",
        label = "Playful Wobble",
        shortLabel = "Wobble",
        description = "Tilts and rocks side-to-side with spring oscillation on tap"
    ),
    POP_EXPAND(
        id = "pop_expand",
        label = "Pop Expand",
        shortLabel = "Pop",
        description = "Swells outward larger on press and snaps cleanly back"
    ),
    JELLY_SPRING(
        id = "jelly_spring",
        label = "Jelly Shake",
        shortLabel = "Jelly",
        description = "Squishy horizontal and vertical rubbery wobble on release"
    ),
    SPIN_NUDGE(
        id = "spin_nudge",
        label = "Playful Tilt",
        shortLabel = "Tilt",
        description = "Twists gently to an angle and shrinks slightly when tapped"
    ),
    HEARTBEAT(
        id = "heartbeat",
        label = "Double Pulse",
        shortLabel = "Pulse",
        description = "Two quick rhythmic heart-beat swells on tap"
    ),
    SPRING_HOP(
        id = "spring_hop",
        label = "Spring Hop",
        shortLabel = "Hop",
        description = "Lifts upward with a buoyant spring bounce on tap"
    ),
    RUBBER_BAND(
        id = "rubber_band",
        label = "Rubber Band",
        shortLabel = "Rubber",
        description = "Snaps wide horizontally and snaps back elastically"
    ),
    TACTILE_CLICK(
        id = "tactile_click",
        label = "Tactile Click",
        shortLabel = "Click",
        description = "Crisp mechanical key-switch depression with rapid snapback"
    );

    companion object {
        fun fromId(id: String?): QsTilePressAnimation =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

enum class QsTileRippleEffect(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    NONE(
        id = "none",
        label = "None",
        shortLabel = "None",
        description = "No surface ripple or glow feedback on tap"
    ),
    STANDARD_RIPPLE(
        id = "standard_ripple",
        label = "System Ripple",
        shortLabel = "Ripple",
        description = "Clean Material circular touch wave inside the tile shape"
    ),
    GLOW_PULSE(
        id = "glow_pulse",
        label = "Glow Pulse",
        shortLabel = "Glow",
        description = "Radiates a luminous expanding highlight and ring across the tile"
    ),
    SOFT_FLASH(
        id = "soft_flash",
        label = "Soft Flash",
        shortLabel = "Flash",
        description = "Smooth full-tile illumination flash that fades out cleanly"
    ),
    DOUBLE_RING(
        id = "double_ring",
        label = "Double Shockwave",
        shortLabel = "Rings",
        description = "Two staggered expanding concentric rings on every tap"
    ),
    BORDER_GLOW(
        id = "border_glow",
        label = "Edge Halo",
        shortLabel = "Halo",
        description = "Illuminates the outer tile contour with a bright glowing outline"
    ),
    SHIMMER_SWEEP(
        id = "shimmer_sweep",
        label = "Shimmer Sweep",
        shortLabel = "Shimmer",
        description = "Sweeps an angled metallic light beam across the tile surface"
    ),
    SPARK_BURST(
        id = "spark_burst",
        label = "Sparkle Burst",
        shortLabel = "Spark",
        description = "Radiates crisp radial starlight streaks outward from center"
    );

    companion object {
        fun fromId(id: String?): QsTileRippleEffect =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: STANDARD_RIPPLE
    }
}

enum class NotificationExpandButtonStyle(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    CHEVRON(
        id = "chevron",
        label = "Classic Chevron",
        shortLabel = "Chevron",
        description = "Clean minimal arrow without a background container"
    ),
    PILL_CIRCLE(
        id = "pill_circle",
        label = "Circle Badge",
        shortLabel = "Circle",
        description = "Tinted circular container around the expand arrow"
    ),
    ROUNDED_SQUARE(
        id = "rounded_square",
        label = "Soft Squircle",
        shortLabel = "Squircle",
        description = "Rounded square chip with subtle outline"
    ),
    OUTLINED_RING(
        id = "outlined_ring",
        label = "Outlined Ring",
        shortLabel = "Ring",
        description = "Crisp circular border framing the arrow"
    ),
    LABEL_PILL(
        id = "label_pill",
        label = "More / Less Pill",
        shortLabel = "Text Pill",
        description = "Compact pill showing More or Less beside the arrow"
    ),
    ACCENT_FILLED(
        id = "accent_filled",
        label = "Accent Badge",
        shortLabel = "Accent",
        description = "High-contrast Monet primary circle badge"
    );

    companion object {
        fun fromId(id: String?): NotificationExpandButtonStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CHEVRON
    }
}

enum class NotificationQuickActionStyle(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    PILL_FILLED(
        id = "pill_filled",
        label = "Tinted Pill",
        shortLabel = "Tinted",
        description = "Soft Monet-tinted rounded pill buttons"
    ),
    OUTLINED_PILL(
        id = "outlined_pill",
        label = "Outlined Pill",
        shortLabel = "Outlined",
        description = "Transparent pill with a crisp Monet border"
    ),
    SOFT_ROUNDED(
        id = "soft_rounded",
        label = "Soft Rounded",
        shortLabel = "Rounded",
        description = "Gentle 10dp rounded rectangular action chips"
    ),
    ACCENT_SOLID(
        id = "accent_solid",
        label = "Solid Accent",
        shortLabel = "Solid",
        description = "Bold Monet primary filled buttons with high-contrast text"
    ),
    TEXT_MINIMAL(
        id = "text_minimal",
        label = "Minimal Text",
        shortLabel = "Minimal",
        description = "Borderless text-only action labels with touch ripple"
    ),
    TONAL_UNDERLINE(
        id = "tonal_underline",
        label = "Tonal Accent Bar",
        shortLabel = "Tonal Bar",
        description = "Subtle tinted chip with a crisp bottom accent indicator"
    ),
    OREO_ACTION_BAR(
        id = "oreo_action_bar",
        label = "Oreo Action Strip",
        shortLabel = "Action Strip",
        description = "Borderless buttons inside a darker full-width bottom section"
    );

    companion object {
        fun fromId(id: String?): NotificationQuickActionStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: PILL_FILLED
    }
}

enum class QsSliderTarget(val id: String, val label: String) {
    BRIGHTNESS("brightness", "Brightness"),
    VOLUME("volume", "Volume"),
    MEDIA("media", "Media Player");

    companion object {
        fun fromId(id: String?): QsSliderTarget =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BRIGHTNESS
    }
}

enum class MediaNotificationStyle(val id: String, val title: String, val description: String) {
    ANDROID_10("android_10", "Android 10", "Classic Android 10 wavy seekbar card"),
    COMPACT("compact", "Android 6 Style", "Android 6 style compact layout with artwork, song, artist, album, and playback controls");

    companion object {
        fun fromId(id: String?): MediaNotificationStyle {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ANDROID_10
        }
    }
}

enum class ClearAllFabPosition(val id: String, val label: String) {
    CENTER("center", "Anchor to center"),
    LEFT("left", "Anchor to left side"),
    RIGHT("right", "Anchor to right side");

    companion object {
        fun fromId(id: String?): ClearAllFabPosition =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CENTER
    }
}

enum class ClearAllFabShape(val id: String, val label: String) {
    CIRCLE("circle", "Circle"),
    PILL("pill", "Squircle / Pill"),
    ROUNDED("rounded", "Rounded Square"),
    CUT_CORNER("cut_corner", "Cut Corner / Diamond"),
    STAR("star", "Star / Tile");

    companion object {
        fun fromId(id: String?): ClearAllFabShape =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CIRCLE
    }
}

enum class ClearAllFabIcon(val id: String, val label: String, val drawableRes: Int) {
    CLEAR_ALL("clear_all", "Clear All / Sweep", com.example.R.drawable.ic_notif_clear_all),
    BARS("bars", "Bars / Lines", com.example.R.drawable.ic_notif_bars),
    BROOM("broom", "Broom / Clean", com.example.R.drawable.ic_notif_broom),
    DELETE("delete", "Delete / Trash", com.example.R.drawable.ic_notif_trash),
    DONE_ALL("done_all", "Done All", com.example.R.drawable.ic_notif_done_all),
    CHECK_CIRCLE("check_circle", "Check Circle", com.example.R.drawable.ic_notif_check_circle),
    BELL_OFF("bell_off", "Bell Off", com.example.R.drawable.ic_notif_bell_off),
    SPARKLES("sparkles", "Sparkles", com.example.R.drawable.ic_notif_sparkles),
    ARCHIVE("archive", "Archive", com.example.R.drawable.ic_notif_archive),
    LAYERS_CLEAR("layers_clear", "Layers Clear", com.example.R.drawable.ic_notif_layers_clear),
    PLAYLIST_REMOVE("playlist_remove", "List Dismiss", com.example.R.drawable.ic_notif_playlist_remove),
    CANCEL("cancel", "Cancel Circle", com.example.R.drawable.ic_notif_cancel),
    CLOSE("close", "Close / X", com.example.R.drawable.ic_notif_close),
    BRUSH("brush", "Brush", com.example.R.drawable.ic_notif_brush),
    DOUBLE_ARROW("double_arrow", "Double Arrow", com.example.R.drawable.ic_notif_double_arrow),
    REFRESH("refresh", "Refresh", com.example.R.drawable.ic_notif_refresh),
    ERASER("eraser", "Eraser", com.example.R.drawable.ic_notif_eraser),
    FIRE("fire", "Flame / Burn", com.example.R.drawable.ic_notif_fire),
    SPARKLE_CLEAN("sparkle_clean", "Magic Wand", com.example.R.drawable.ic_notif_sparkle_clean),
    BOLT("bolt", "Lightning / Zap", com.example.R.drawable.ic_notif_bolt),
    HISTORY_CLEAR("history_clear", "Reset History", com.example.R.drawable.ic_notif_history_toggle),
    DISMISS("dismiss", "Dismiss Cross", com.example.R.drawable.ic_notif_dismiss),
    SWEEP("sweep", "Clean Sweep", com.example.R.drawable.ic_notif_sweep),
    CHECK("check", "Checkmark", com.example.R.drawable.ic_notif_check),
    STAGGERED_BARS("staggered_bars", "Staggered Bars", com.example.R.drawable.ic_notif_staggered_bars);

    companion object {
        fun fromId(id: String?): ClearAllFabIcon =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CLEAR_ALL
    }
}

object PanelPreferences {
    const val PREFS_NAME = "quickpanel_prefs"
    private const val KEY_STYLE_INITIALIZED = "style_initialized"

    fun getSafeString(prefs: android.content.SharedPreferences, key: String, defValue: String?): String? {
        return try {
            prefs.getString(key, defValue)
        } catch (_: Exception) {
            defValue
        }
    }

    fun getStyleKey(key: String, style: QsPanelStyle = _panelStyle.value): String =
        "style_${style.id}_$key"

    private const val KEY_DISABLE_CLEAR_ALL_BG = "disable_clear_all_bg"
    private const val KEY_DISABLE_CLEAR_ALL_LABEL = "disable_clear_all_label"
    private const val KEY_CLEAR_ALL_ICON_SIZE = "clear_all_icon_size"
    private const val KEY_ENABLE_QQS_HORIZONTAL_SCROLL = "enable_qqs_horizontal_scroll"
    private const val KEY_EXPERIMENTAL_ADVANCED_EDIT_MODE = "experimental_advanced_edit_mode"
    private const val KEY_TILE_CELL_SPANS = "tile_cell_spans"
    private const val KEY_LARGE_TILE_STYLES = "large_tile_styles"
    private const val KEY_GLOBAL_TILE_STYLE = "global_tile_style"
    private const val KEY_TILE_CUSTOM_SHAPES = "tile_custom_shapes"
    private const val KEY_TILE_CUSTOM_INACTIVE_SHAPES = "tile_custom_inactive_shapes"
    private const val KEY_REPLACE_XML_WITH_ROUNDED_SHAPE = "replace_xml_with_rounded_shape"
    private const val KEY_GLOBAL_TILE_ACTIVE_CORNER_DP = "global_tile_active_corner_dp"
    private const val KEY_GLOBAL_TILE_INACTIVE_CORNER_DP = "global_tile_inactive_corner_dp"
    private const val KEY_TILE_CORNER_STYLES = "tile_corner_styles"
    private const val KEY_TILE_INSIDE_STYLES = "tile_inside_styles"
    private const val KEY_QQS_LARGE_TILE_STYLES = "qqs_large_tile_styles"
    private const val KEY_QQS_TILE_CUSTOM_SHAPES = "qqs_tile_custom_shapes"
    private const val KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES = "qqs_tile_custom_inactive_shapes"
    private const val KEY_QQS_TILE_CORNER_STYLES = "qqs_tile_corner_styles"
    private const val KEY_QQS_TILE_INSIDE_STYLES = "qqs_tile_inside_styles"
    private const val KEY_TILE_INSIDE_ICON_POSITION = "tile_inside_icon_position"
    private const val KEY_TILE_ICON_BG_ENABLED = "tile_icon_bg_enabled"
    private const val KEY_TILE_ICON_BG_USE_ROUNDED = "tile_icon_bg_use_rounded"
    private const val KEY_TILE_ICON_BG_CORNER_DP = "tile_icon_bg_corner_dp"
    private const val KEY_TILE_ICON_BG_SHAPE_ID = "tile_icon_bg_shape_id"
    private const val KEY_TILE_ICON_BG_STYLE = "tile_icon_bg_style"
    private const val KEY_TILE_LABELS_INSIDE = "tile_labels_inside"
    private const val KEY_HIDE_TILE_SUBTITLES = "hide_tile_subtitles"
    private const val KEY_TILE_SUBTITLES_INSIDE = "tile_subtitles_inside"
    private const val KEY_TILE_INSIDE_LABEL_POSITION = "tile_inside_label_position"
    private const val KEY_TILE_INSIDE_ICON_SIZE_DP = "tile_inside_icon_size_dp"
    private const val KEY_TILE_INSIDE_LABEL_SIZE_SP = "tile_inside_label_size_sp"
    private const val KEY_TILE_INSIDE_ICON_OFFSET_PADDING_DP = "tile_inside_icon_offset_padding_dp"
    private const val KEY_TILE_INSIDE_LABEL_OFFSET_PADDING_DP = "tile_inside_label_offset_padding_dp"
    private const val KEY_ADVANCED_TILE_SPACING_DP = "advanced_tile_spacing_dp"
    private const val KEY_ADVANCED_TILE_HEIGHT_DP = "advanced_tile_height_dp"
    private const val KEY_APP_WIDGET_REMOVE_BACKGROUND = "app_widget_remove_background"
    private const val KEY_APP_WIDGET_CONTENT_PADDING_DP = "app_widget_content_padding_dp"
    private const val KEY_APP_WIDGET_WIDTH_SCALE = "app_widget_width_scale"
    private const val KEY_APP_WIDGET_HIDE_SUBTITLES = "app_widget_hide_subtitles"
    private const val KEY_COMPLICATION_WIDTH_SCALE = "complication_width_scale"
    private const val KEY_CUSTOM_LAYOUT_PRESETS = "custom_layout_presets_json"
    const val DEFAULT_TILE_WIDTH_SCALE = 1.0f
    const val MIN_TILE_WIDTH_SCALE = 0.50f
    const val MAX_TILE_WIDTH_SCALE = 1.00f
    const val MAX_COMPLICATION_WIDTH_SCALE = 2.00f
    const val DEFAULT_APP_WIDGET_CONTENT_PADDING_DP = 0.0f
    const val MIN_APP_WIDGET_CONTENT_PADDING_DP = -24.0f
    const val MAX_APP_WIDGET_CONTENT_PADDING_DP = 24.0f
    const val MIN_TILE_CORNER_DP = 0.0f
    const val MAX_TILE_CORNER_DP = 100.0f
    const val DEFAULT_ADVANCED_TILE_SPACING_DP = 9.0f
    const val MIN_ADVANCED_TILE_SPACING_DP = 0.0f
    const val MAX_ADVANCED_TILE_SPACING_DP = 24.0f
    const val AUTO_ADVANCED_TILE_HEIGHT_DP = 0.0f
    const val MIN_ADVANCED_TILE_HEIGHT_DP = 56.0f
    const val MAX_ADVANCED_TILE_HEIGHT_DP = 148.0f
    private const val KEY_ADVANCED_ADDITIONAL_ROWS = "advanced_additional_rows"
    private const val KEY_ADVANCED_SEPARATE_ROW_HEIGHT = "advanced_separate_row_height"
    private const val KEY_ADVANCED_PAGE_ROW_HEIGHTS = "advanced_page_row_heights"
    private const val KEY_ADVANCED_PAGE_LAYER_ORDERS = "advanced_page_layer_orders"
    private const val KEY_ADVANCED_ALLOW_OVERLAP_EDITING = "advanced_allow_overlap_editing"
    private const val KEY_ADVANCED_TILE_POSITIONS = "advanced_tile_positions"
    const val DEFAULT_ADVANCED_ADDITIONAL_ROWS = 0
    const val MIN_ADVANCED_ADDITIONAL_ROWS = 0
    const val MAX_ADVANCED_ADDITIONAL_ROWS = 4
    fun advancedRowHeightKey(pageIndex: Int, rowIndex: Int): String = "${pageIndex}_${rowIndex}"
    private const val KEY_BRIGHTNESS_TILE_SLIDER_STYLE = "brightness_tile_slider_style"
    private const val KEY_VOLUME_TILE_SLIDER_STYLE = "volume_tile_slider_style"
    private const val KEY_VOLUME_2X2_VARIANT = "volume_2x2_variant"
    private const val KEY_MEDIA_4X1_HIDE_ARTWORK = "media_4x1_hide_artwork"
    private const val KEY_MEDIA_4X1_SHOW_PREV = "media_4x1_show_prev"
    private const val KEY_MEDIA_4X1_SHOW_PLAY_PAUSE = "media_4x1_show_play_pause"
    private const val KEY_MEDIA_4X1_SHOW_NEXT = "media_4x1_show_next"
    private const val KEY_BATTERY_COMPLICATION_CORNER_DP = "battery_complication_corner_dp"
    const val DEFAULT_BATTERY_COMPLICATION_CORNER_DP = 8f
    private const val KEY_ENABLE_QQS_COMPLICATIONS_ROW = "enable_qqs_complications_row"
    private const val KEY_QQS_2X1_COMPLICATION_IDS = "qqs_2x1_complication_ids"
    private const val KEY_QQS_2X1_HORIZONTAL_LINE = "qqs_2x1_horizontal_line"
    private const val KEY_QQS_2X1_PERIMETER_PROGRESS = "qqs_2x1_perimeter_progress"
    private const val KEY_QQS_2X1_ACTIVE_CORNER_DP = "qqs_2x1_active_corner_dp"
    private const val KEY_QQS_2X1_INACTIVE_CORNER_DP = "qqs_2x1_inactive_corner_dp"
    private const val KEY_QQS_2X1_TILE_HEIGHT_DP = "qqs_2x1_tile_height_dp"
    val DEFAULT_QQS_2X1_COMPLICATION_IDS = listOf("comp_battery", "comp_storage")
    private const val KEY_ENABLE_PANEL_SHADOWS = "enable_panel_shadows"
    private const val KEY_ENABLE_PANEL_TOP_RIM = "enable_panel_top_rim"
    private const val KEY_ENABLE_TILE_TOP_RIM = "enable_tile_top_rim"
    private const val KEY_TOP_RIM_ALPHA = "top_rim_alpha"
    private const val KEY_ENABLE_PANEL_BOTTOM_ACCENT_LINE = "enable_panel_bottom_accent_line"
    private const val KEY_PANEL_BOTTOM_ACCENT_THICKNESS = "panel_bottom_accent_thickness"
    private const val KEY_PANEL_BOTTOM_ACCENT_LENGTH = "panel_bottom_accent_length"
    private const val KEY_PANEL_BOTTOM_ACCENT_SIDE_EXT = "panel_bottom_accent_side_ext"
    private const val KEY_PANEL_BOTTOM_ACCENT_END_TAPER = "panel_bottom_accent_end_taper"
    private const val KEY_PANEL_BOTTOM_ACCENT_ALPHA = "panel_bottom_accent_alpha"
    private const val KEY_PANEL_SHADOW_ELEVATION = "panel_shadow_elevation"
    private const val KEY_PANEL_SHADOW_OFFSET_Y = "panel_shadow_offset_y"
    private const val KEY_PANEL_SHADOW_ALPHA = "panel_shadow_alpha"
    private const val KEY_USE_CLEAR_ALL_FAB = "use_clear_all_fab"
    private const val KEY_CLEAR_ALL_FAB_POSITION = "clear_all_fab_position"
    private const val KEY_CLEAR_ALL_FAB_SHAPE = "clear_all_fab_shape"
    private const val KEY_CLEAR_ALL_FAB_SHAPE_ID = "clear_all_fab_shape_id"
    private const val KEY_CLEAR_ALL_FAB_ICON = "clear_all_fab_icon"
    private const val KEY_CLEAR_ALL_FAB_OFFSET_X = "clear_all_fab_offset_x"
    private const val KEY_CLEAR_ALL_FAB_OFFSET_Y = "clear_all_fab_offset_y"
    private const val KEY_CLEAR_ALL_FAB_SIZE = "clear_all_fab_size"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_FOLLOW_LEGACY_SYSTEM_ACCENT = "follow_legacy_system_accent"
    private const val KEY_LEGACY_OVERLAY_OVER_SYSTEM_BARS = "legacy_overlay_over_system_bars"
    private const val KEY_MATERIAL2_SETTINGS_DESIGN = "material2_settings_design"
    private const val KEY_GRID_LAYOUT = "qs_grid_layout"
    private const val KEY_QQS_TILE_SIZE = "qqs_tile_size"
    private const val KEY_QQS_TILE_COUNT = "qqs_tile_count"
    private const val KEY_QQS_CUSTOM_TILE_IDS = "qqs_custom_tile_ids"
    private const val KEY_QQS_CUSTOM_LAYOUT_ENABLED = "qqs_custom_layout_enabled"
    private const val KEY_QQS_TILE_CELL_SPANS = "qqs_tile_cell_spans"
    private const val KEY_QQS_ADVANCED_TILE_POSITIONS = "qqs_advanced_tile_positions"
    private const val KEY_QQS_ROW_COUNT = "qqs_row_count"
    private const val KEY_QQS_PAGE_ROW_HEIGHTS = "qqs_page_row_heights"
    private const val KEY_QQS_PAGE_LAYER_ORDERS = "qqs_page_layer_orders"
    private const val KEY_QQS_GLOBAL_TILE_SETTINGS = "qqs_global_tile_settings"
    private const val KEY_QS_LANDSCAPE_LAYOUT = "qs_landscape_layout"
    const val MIN_QQS_ROW_COUNT = 1
    const val MAX_QQS_ROW_COUNT = 5
    const val DEFAULT_QQS_ROW_COUNT = 1
    private const val KEY_EDIT_BUTTON_POSITION = "edit_button_position"
    private const val KEY_SHOW_DATE_IN_QQS_HEADER = "show_date_in_qqs_header"
    private const val KEY_DATE_POSITION = "date_position"
    private const val KEY_INDICATOR_ICONS_POSITION = "indicator_icons_position"
    private const val KEY_TILE_SHAPE = "tile_shape"
    private const val KEY_ENABLED_TILE_SHAPE = "enabled_tile_shape"
    private const val KEY_DISABLED_TILE_SHAPE = "disabled_tile_shape"
    private const val KEY_COMPLICATION_TILE_SHAPE = "complication_tile_shape"
    private const val KEY_INACTIVE_COMPLICATION_TILE_SHAPE = "inactive_complication_tile_shape"
    private const val KEY_COMPLICATION_ARC_THICKNESS = "complication_arc_thickness"
    private const val KEY_ACTIVE_SQUARE_SHAPE = "active_square_shape"
    private const val KEY_TILE_OUTLINE_ENABLED = "tile_outline_enabled"
    private const val KEY_TILE_OUTLINE_THICKNESS = "tile_outline_thickness"
    private const val KEY_COMPLICATION_OUTLINE_ENABLED = "complication_outline_enabled"
    private const val KEY_HIDE_QQS_DRAG_HANDLE = "hide_qqs_drag_handle"
    private const val KEY_HIDE_QQS_TILES = "hide_qqs_tiles"
    private const val KEY_HIDE_QQS_EMPTY_NOTIF_LABELS = "hide_qqs_empty_notif_labels"
    private const val KEY_SHOW_CARRIER = "show_carrier"
    private const val KEY_SHOW_CARRIER_DIVIDER = "show_carrier_divider"
    private const val KEY_HIDE_CARRIER_IN_EXPANDED = "hide_carrier_in_expanded"
    private const val KEY_BRIGHTNESS_AT_BOTTOM = "brightness_at_bottom"
    private const val KEY_BRIGHTNESS_IN_QQS = "brightness_in_qqs"
    private const val KEY_HIDE_BRIGHTNESS_SLIDER = "hide_brightness_slider"
    private const val KEY_HIDE_BRIGHTNESS_PERCENTAGE = "hide_brightness_percentage"
    private const val KEY_HIDE_BRIGHTNESS_ICON = "hide_brightness_icon"
    private const val KEY_SHOW_BRIGHTNESS_PLUS_MINUS = "show_brightness_plus_minus"
    private const val KEY_SHOW_BRIGHTNESS_CONTROLS_BACKGROUND = "show_brightness_controls_background"
    private const val KEY_SHOW_BRIGHTNESS_GRADIENT = "show_brightness_gradient"
    private const val KEY_MIN_BRIGHTNESS = "min_brightness"
    private const val KEY_MAX_BRIGHTNESS = "max_brightness"
    private const val KEY_WAVY_PROGRESS_BARS = "wavy_progress_bars"
    private const val KEY_PROGRESS_BAR_STYLE = "progress_bar_style"
    private const val KEY_ENABLE_CONTAINER_BLUR = "enable_container_blur"
    private const val KEY_BLUR_ONLY_BEHIND_QS_CARD = "blur_only_behind_qs_card"
    private const val KEY_ENABLE_NOTIFICATION_BLUR = "enable_notification_blur"
    private const val KEY_CONTAINER_BLUR_SENSITIVITY_DP = "container_blur_sensitivity_dp"
    private const val KEY_CONTAINER_BLUR_TRANSPARENCY = "container_blur_transparency"
    private const val KEY_QS_BLUR_TRANSPARENCY = "qs_blur_transparency"
    private const val KEY_NOTIFICATION_BLUR_TRANSPARENCY = "notification_blur_transparency"
    private const val KEY_INVISIBLE_STATUS_BAR_TRIGGER = "invisible_status_bar_trigger"
    private const val KEY_FORCE_IMMERSIVE_TRIGGER = "force_immersive_trigger"
    private const val KEY_OVERRIDE_SYSTEM_QS = "override_system_qs"
    private const val KEY_STRICT_SHADE_DETECTION = "strict_shade_detection"
    private const val KEY_AUTO_SYSTEM_PANEL_CLOSING = "auto_system_panel_closing"
    private const val KEY_STOCK_SHADE_WHITELIST = "stock_shade_whitelist"
    private const val KEY_CUSTOM_BLACKLIST_PACKAGES = "custom_blacklist_packages"
    private const val KEY_CUSTOM_BLACKLIST_CLASSES = "custom_blacklist_classes"
    private const val KEY_DETECTOR_COOLDOWN_MS = "detector_cooldown_ms"
    private const val KEY_PANEL_REPLACEMENT_DELAY_MS = "panel_replacement_delay_ms"
    private const val KEY_DRAG_HANDLE_VERTICAL_OFFSET = "drag_handle_vertical_offset"
    private const val KEY_DRAG_HANDLE_LENGTH = "drag_handle_length"
    private const val KEY_FORCE_SHOW_MEDIA_PREVIEW = "force_show_media_preview"
    private const val KEY_ENDLESS_ROOT_MODE = "endless_root_mode"
    private const val KEY_SHOW_MEDIA_IN_NOTIFICATION_CONTAINER = "show_media_in_notification_container"
    private const val KEY_MEDIA_NOTIFICATION_STYLE = "media_notification_style"
    private const val KEY_USE_MEDIA_ARTWORK_COLORS = "use_media_artwork_colors"
    private const val KEY_ENABLE_CUSTOM_VOLUME_PANEL = "enable_custom_volume_panel"
    private const val KEY_ANIMATION_SPEED_SCALE = "animation_speed_scale"
    private const val KEY_DISABLE_PANEL_ANIMATIONS = "disable_panel_animations"
    private const val KEY_USE_PRIME_CORE_AFFINITY = "use_prime_core_affinity"
    private const val KEY_SHOW_CUSTOM_HEADER_IMAGE = "show_custom_header_image"
    private const val KEY_CUSTOM_HEADER_IMAGE_URI = "custom_header_image_uri"
    private const val KEY_CUSTOM_HEADER_IMAGE_TITLE = "custom_header_image_title"
    private const val KEY_CUSTOM_HEADER_IMAGE_HEIGHT = "custom_header_image_height"
    private const val KEY_CUSTOM_HEADER_IMAGE_OPACITY = "custom_header_image_opacity"
    private const val KEY_SHOW_CUSTOM_HEADER_MONET_GRADIENT = "show_custom_header_monet_gradient"
    private const val KEY_CUSTOM_HEADER_MONET_GRADIENT_HEIGHT = "custom_header_monet_gradient_height"
    private const val KEY_SHOW_MONET_SURFACE_BACKGROUND = "show_monet_surface_background"
    private const val KEY_COLLAPSE_EXPAND_OPTIONS = "collapse_expand_options"
    private const val KEY_COLLAPSE_EXPAND_SUBHEADERS = "collapse_expand_subheaders"
    private const val KEY_ANDROID_OREO_STYLE = "android_oreo_style"
    private const val KEY_PANEL_STYLE = "qs_panel_style"

    private val _panelStyle = MutableStateFlow(QsPanelStyle.DEFAULT)
    val panelStyle: StateFlow<QsPanelStyle> = _panelStyle.asStateFlow()

    private val _isAndroidOreoStyle = MutableStateFlow(false)
    val isAndroidOreoStyle: StateFlow<Boolean> = _isAndroidOreoStyle.asStateFlow()

    private val _isAndroidMarshmallowStyle = MutableStateFlow(false)
    val isAndroidMarshmallowStyle: StateFlow<Boolean> = _isAndroidMarshmallowStyle.asStateFlow()

    private val _isAndroidKitKatStyle = MutableStateFlow(false)
    val isAndroidKitKatStyle: StateFlow<Boolean> = _isAndroidKitKatStyle.asStateFlow()

    private val _showCustomHeaderImage = MutableStateFlow(false)
    val showCustomHeaderImage: StateFlow<Boolean> = _showCustomHeaderImage.asStateFlow()

    private val _collapseExpandOptions = MutableStateFlow(false)
    val collapseExpandOptions: StateFlow<Boolean> = _collapseExpandOptions.asStateFlow()

    private val _collapseExpandSubheaders = MutableStateFlow(false)
    val collapseExpandSubheaders: StateFlow<Boolean> = _collapseExpandSubheaders.asStateFlow()

    private val _customHeaderImageUri = MutableStateFlow("")
    val customHeaderImageUri: StateFlow<String> = _customHeaderImageUri.asStateFlow()

    private val _customHeaderImageTitle = MutableStateFlow("Header Banner")
    val customHeaderImageTitle: StateFlow<String> = _customHeaderImageTitle.asStateFlow()

    private val _customHeaderImageHeight = MutableStateFlow(85f)
    val customHeaderImageHeight: StateFlow<Float> = _customHeaderImageHeight.asStateFlow()

    private val _customHeaderImageOpacity = MutableStateFlow(1.0f)
    val customHeaderImageOpacity: StateFlow<Float> = _customHeaderImageOpacity.asStateFlow()

    private val _showCustomHeaderMonetGradient = MutableStateFlow(false)
    val showCustomHeaderMonetGradient: StateFlow<Boolean> = _showCustomHeaderMonetGradient.asStateFlow()

    private val _customHeaderMonetGradientHeight = MutableStateFlow(85f)
    val customHeaderMonetGradientHeight: StateFlow<Float> = _customHeaderMonetGradientHeight.asStateFlow()

    private val _showMonetSurfaceBackground = MutableStateFlow(false)
    val showMonetSurfaceBackground: StateFlow<Boolean> = _showMonetSurfaceBackground.asStateFlow()

    private val _monetSurfaceTransparency = MutableStateFlow(0.0f)
    val monetSurfaceTransparency: StateFlow<Float> = _monetSurfaceTransparency.asStateFlow()

    private val _glassBackdropMode = MutableStateFlow(GlassBackdropMode.OFF)
    val glassBackdropMode: StateFlow<GlassBackdropMode> = _glassBackdropMode.asStateFlow()

    private val _enableGlassRefraction = MutableStateFlow(false)
    val enableGlassRefraction: StateFlow<Boolean> = _enableGlassRefraction.asStateFlow()

    private val _glassRefractionSensitivity = MutableStateFlow(0.5f)
    val glassRefractionSensitivity: StateFlow<Float> = _glassRefractionSensitivity.asStateFlow()

    private val _glassBevelSensitivity = MutableStateFlow(0.5f)
    val glassBevelSensitivity: StateFlow<Float> = _glassBevelSensitivity.asStateFlow()

    private val _refractionStyle = MutableStateFlow(RefractionStyle.LIQUID)
    val refractionStyle: StateFlow<RefractionStyle> = _refractionStyle.asStateFlow()

    private val _refractionStyleSensitivities = MutableStateFlow(
        RefractionStyle.entries.associateWith { it.defaultSensitivity }
    )
    val refractionStyleSensitivities: StateFlow<Map<RefractionStyle, Float>> =
        _refractionStyleSensitivities.asStateFlow()

    private val _refractionStyleScales = MutableStateFlow(
        RefractionStyle.entries.associateWith { it.defaultScale }
    )
    val refractionStyleScales: StateFlow<Map<RefractionStyle, Float>> =
        _refractionStyleScales.asStateFlow()

    private val _refractionStyleDispersions = MutableStateFlow(
        RefractionStyle.entries.associateWith { it.defaultDispersion }
    )
    val refractionStyleDispersions: StateFlow<Map<RefractionStyle, Float>> =
        _refractionStyleDispersions.asStateFlow()

    private val _glassRefractionScale = MutableStateFlow(RefractionStyle.LIQUID.defaultScale)
    val glassRefractionScale: StateFlow<Float> = _glassRefractionScale.asStateFlow()

    private val _glassRefractionDispersion = MutableStateFlow(RefractionStyle.LIQUID.defaultDispersion)
    val glassRefractionDispersion: StateFlow<Float> = _glassRefractionDispersion.asStateFlow()

    private val _refractionStyleCustomParams = MutableStateFlow(
        RefractionStyle.entries.associateWith { it.defaultCustomParam }
    )
    val refractionStyleCustomParams: StateFlow<Map<RefractionStyle, Float>> =
        _refractionStyleCustomParams.asStateFlow()

    private val _glassRefractionCustomParam = MutableStateFlow(RefractionStyle.LIQUID.defaultCustomParam)
    val glassRefractionCustomParam: StateFlow<Float> = _glassRefractionCustomParam.asStateFlow()

    private val _diamondCrossedCut = MutableStateFlow(false)
    val diamondCrossedCut: StateFlow<Boolean> = _diamondCrossedCut.asStateFlow()


    fun isGlassBackdropSupported(): Boolean =
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.BAKLAVA

    fun effectiveGlassBackdropMode(): GlassBackdropMode =
        if (isGlassBackdropSupported()) _glassBackdropMode.value else GlassBackdropMode.OFF

    fun isFrostedGlassActive(): Boolean =
        effectiveGlassBackdropMode() == GlassBackdropMode.FROSTED

    fun isLiquidGlassActive(): Boolean =
        effectiveGlassBackdropMode() == GlassBackdropMode.LIQUID

    fun isAnyGlassActive(): Boolean =
        effectiveGlassBackdropMode() != GlassBackdropMode.OFF

    private const val KEY_MONET_SURFACE_TRANSPARENCY = "monet_surface_transparency"
    private const val KEY_GLASS_BACKDROP_MODE = "glass_backdrop_mode"
    private const val KEY_ENABLE_GLASS_REFRACTION = "enable_glass_refraction"
    private const val KEY_GLASS_REFRACTION_SENSITIVITY = "glass_refraction_sensitivity"
    private const val KEY_GLASS_BEVEL_SENSITIVITY = "glass_bevel_sensitivity"
    private const val KEY_REFRACTION_STYLE = "glass_refraction_style"
    private const val KEY_GLASS_PERFORMANCE_MODE = "glass_performance_mode"
    private const val KEY_DIAMOND_CROSSED_CUT = "glass_refraction_diamond_crossed_cut"

    fun refractionSensitivityKey(style: RefractionStyle): String = "glass_refraction_sens_${style.id}"
    fun refractionScaleKey(style: RefractionStyle): String = "glass_refraction_scale_${style.id}"
    fun refractionDispersionKey(style: RefractionStyle): String = "glass_refraction_dispersion_${style.id}"
    fun refractionCustomParamKey(style: RefractionStyle): String = "glass_refraction_param_${style.id}"

    private const val KEY_SHOW_HEADER_COMPLICATIONS = "show_header_complications"
    private const val KEY_COMPLICATION_SUBLINE_PLACEMENT = "complication_subline_placement"
    private const val KEY_FOOTER_ICON_BACKGROUND = "footer_icon_background"
    private const val KEY_FOOTER_OUTER_SPACING = "footer_outer_spacing"
    private const val KEY_FOOTER_OUTER_CORNER = "footer_outer_corner"
    private const val KEY_FOOTER_INNER_CORNER = "footer_inner_corner"
    private const val KEY_FOOTER_SPACING = "footer_spacing"

    private const val KEY_DATE_BACKGROUND_ENABLED = "date_background_enabled"
    private const val KEY_DATE_BACKGROUND_CORNER = "date_background_corner"
    private const val KEY_BATTERY_BACKGROUND_ENABLED = "battery_background_enabled"
    private const val KEY_BATTERY_BACKGROUND_CORNER = "battery_background_corner"
    private const val KEY_CLOCK_BACKGROUND_ENABLED = "clock_background_enabled"
    private const val KEY_CLOCK_BACKGROUND_CORNER = "clock_background_corner"
    private const val KEY_HEADER_CLOCK_STYLE = "header_clock_style"
    private const val KEY_HEADER_DATE_STYLE = "header_date_style"
    private const val KEY_BATTERY_INDICATOR_STYLE = "battery_indicator_style"
    private const val KEY_BATTERY_INDICATOR_SIZE_SCALE = "battery_indicator_size_scale"
    private const val KEY_HEADER_CLOCK_SIZE_SCALE = "header_clock_size_scale"
    private const val KEY_HEADER_DATE_SIZE_SCALE = "header_date_size_scale"
    private const val KEY_HEADER_ANALOG_SHOW_DIGITAL = "header_analog_show_digital"
    private const val KEY_HEADER_CLOCK_DATE_SPACING_DP = "header_clock_date_spacing_dp"
    private const val KEY_CARRIER_BACKGROUND_ENABLED = "carrier_background_enabled"
    private const val KEY_CARRIER_BACKGROUND_CORNER = "carrier_background_corner"
    private const val KEY_INDICATOR_ICONS_BACKGROUND_ENABLED = "indicator_icons_background_enabled"
    private const val KEY_INDICATOR_ICONS_BACKGROUND_CORNER = "indicator_icons_background_corner"
    private const val KEY_INDICATOR_ICONS_STYLE = "indicator_icons_style"
    private const val KEY_INDICATOR_ICONS_SIZE_SCALE = "indicator_icons_size_scale"
    private const val KEY_BATTERY_INDICATOR_ICONS_DISTANCE_DP = "battery_indicator_icons_distance_dp"
    private const val KEY_QQS_CARRIER_SIZE_SCALE = "qqs_carrier_size_scale"
    private const val KEY_QQS_EXPAND_BUTTON_SIZE_SCALE = "qqs_expand_button_size_scale"
    private const val KEY_QS_PAGE_INDICATOR_STYLE = "qs_page_indicator_style"
    private const val KEY_PI_ACTIVE_LINE_THICKNESS = "pi_active_line_thickness"
    private const val KEY_PI_INACTIVE_LINE_THICKNESS = "pi_inactive_line_thickness"
    private const val KEY_PI_ACTIVE_LINE_WIDTH = "pi_active_line_width"
    private const val KEY_PI_INACTIVE_LINE_WIDTH = "pi_inactive_line_width"
    private const val KEY_PI_ACTIVE_DOT_RADIUS = "pi_active_dot_radius"
    private const val KEY_PI_INACTIVE_DOT_RADIUS = "pi_inactive_dot_radius"
    private const val KEY_PI_ACTIVE_SLIDING_THICKNESS = "pi_active_sliding_thickness"
    private const val KEY_PI_INACTIVE_SLIDING_THICKNESS = "pi_inactive_sliding_thickness"
    private const val KEY_MOVE_COLLAPSE_TO_QQS_FOOTER = "move_collapse_to_qqs_footer"
    private const val KEY_CARRIER_DIVIDER_AS_LINE = "carrier_divider_as_line"
    private const val KEY_QS_TILE_PRESS_ANIMATION = "qs_tile_press_animation"
    private const val KEY_QS_TILE_RIPPLE_EFFECT = "qs_tile_ripple_effect"
    private const val KEY_NOTIFICATION_EXPAND_STYLE = "notification_expand_button_style"
    private const val KEY_NOTIFICATION_QUICK_ACTION_STYLE = "notification_quick_action_style"
    private const val KEY_QS_PRESS_BOUNCE_SCALE = "qs_press_bounce_scale"
    private const val KEY_QS_PRESS_BOUNCE_BOUNCINESS = "qs_press_bounce_bounciness"
    private const val KEY_QS_PRESS_BOUNCE_DURATION_MS = "qs_press_bounce_duration_ms"
    private const val KEY_QS_PRESS_SQUEEZE_SCALE_Y = "qs_press_squeeze_scale_y"
    private const val KEY_QS_PRESS_SQUEEZE_SCALE_X = "qs_press_squeeze_scale_x"
    private const val KEY_QS_PRESS_SQUEEZE_BOUNCINESS = "qs_press_squeeze_bounciness"
    private const val KEY_QS_PRESS_TILT_ANGLE = "qs_press_tilt_angle"
    private const val KEY_QS_PRESS_TILT_SCALE = "qs_press_tilt_scale"
    private const val KEY_QS_PRESS_TILT_DEPTH_DP = "qs_press_tilt_depth_dp"
    private const val KEY_QS_PRESS_GLOW_INTENSITY = "qs_press_glow_intensity"
    private const val KEY_QS_PRESS_GLOW_SCALE = "qs_press_glow_scale"
    private const val KEY_QS_PRESS_GLOW_DURATION_MS = "qs_press_glow_duration_ms"
    private const val KEY_QS_PRESS_WOBBLE_ANGLE = "qs_press_wobble_angle"
    private const val KEY_QS_PRESS_WOBBLE_SCALE = "qs_press_wobble_scale"
    private const val KEY_QS_PRESS_WOBBLE_DURATION_MS = "qs_press_wobble_duration_ms"
    private const val KEY_QS_PRESS_POP_SCALE = "qs_press_pop_scale"
    private const val KEY_QS_PRESS_POP_BOUNCINESS = "qs_press_pop_bounciness"
    private const val KEY_QS_PRESS_POP_DURATION_MS = "qs_press_pop_duration_ms"
    private const val KEY_QS_PRESS_JELLY_STRENGTH = "qs_press_jelly_strength"
    private const val KEY_QS_PRESS_JELLY_DURATION_MS = "qs_press_jelly_duration_ms"
    private const val KEY_QS_PRESS_SPIN_ANGLE = "qs_press_spin_angle"
    private const val KEY_QS_PRESS_SPIN_SCALE = "qs_press_spin_scale"
    private const val KEY_QS_PRESS_HEARTBEAT_SCALE = "qs_press_heartbeat_scale"
    private const val KEY_QS_PRESS_HEARTBEAT_DURATION_MS = "qs_press_heartbeat_duration_ms"
    private const val KEY_QS_PRESS_HOP_HEIGHT_DP = "qs_press_hop_height_dp"
    private const val KEY_QS_PRESS_HOP_SCALE = "qs_press_hop_scale"
    private const val KEY_QS_PRESS_HOP_BOUNCINESS = "qs_press_hop_bounciness"
    private const val KEY_QS_PRESS_RUBBER_STRETCH = "qs_press_rubber_stretch"
    private const val KEY_QS_PRESS_RUBBER_DURATION_MS = "qs_press_rubber_duration_ms"
    private const val KEY_QS_PRESS_CLICK_SCALE = "qs_press_click_scale"
    private const val KEY_QS_PRESS_CLICK_DEPTH_DP = "qs_press_click_depth_dp"

    private val _showHeaderComplications = MutableStateFlow(true)
    val showHeaderComplications: StateFlow<Boolean> = _showHeaderComplications.asStateFlow()

    private val _complicationSublinePlacement = MutableStateFlow(com.example.model.ComplicationSublinePlacement.INSIDE_RING)
    val complicationSublinePlacement: StateFlow<com.example.model.ComplicationSublinePlacement> = _complicationSublinePlacement.asStateFlow()

    private val _footerIconBackground = MutableStateFlow(false)
    val footerIconBackground: StateFlow<Boolean> = _footerIconBackground.asStateFlow()

    private val _footerOuterSpacing = MutableStateFlow(false)
    val footerOuterSpacing: StateFlow<Boolean> = _footerOuterSpacing.asStateFlow()

    private val _footerOuterCorner = MutableStateFlow(10.0f)
    val footerOuterCorner: StateFlow<Float> = _footerOuterCorner.asStateFlow()

    private val _footerInnerCorner = MutableStateFlow(3.0f)
    val footerInnerCorner: StateFlow<Float> = _footerInnerCorner.asStateFlow()

    private val _footerSpacing = MutableStateFlow(3.0f)
    val footerSpacing: StateFlow<Float> = _footerSpacing.asStateFlow()

    private val _dateBackgroundEnabled = MutableStateFlow(false)
    val dateBackgroundEnabled: StateFlow<Boolean> = _dateBackgroundEnabled.asStateFlow()

    private val _dateBackgroundCorner = MutableStateFlow(10.0f)
    val dateBackgroundCorner: StateFlow<Float> = _dateBackgroundCorner.asStateFlow()

    private val _batteryBackgroundEnabled = MutableStateFlow(false)
    val batteryBackgroundEnabled: StateFlow<Boolean> = _batteryBackgroundEnabled.asStateFlow()

    private val _batteryBackgroundCorner = MutableStateFlow(10.0f)
    val batteryBackgroundCorner: StateFlow<Float> = _batteryBackgroundCorner.asStateFlow()

    private val _clockBackgroundEnabled = MutableStateFlow(false)
    val clockBackgroundEnabled: StateFlow<Boolean> = _clockBackgroundEnabled.asStateFlow()

    private val _clockBackgroundCorner = MutableStateFlow(10.0f)
    val clockBackgroundCorner: StateFlow<Float> = _clockBackgroundCorner.asStateFlow()

    private val _headerClockStyle = MutableStateFlow(HeaderClockStyle.DEFAULT)
    val headerClockStyle: StateFlow<HeaderClockStyle> = _headerClockStyle.asStateFlow()

    private val _headerDateStyle = MutableStateFlow(HeaderDateStyle.DEFAULT)
    val headerDateStyle: StateFlow<HeaderDateStyle> = _headerDateStyle.asStateFlow()

    private val _batteryIndicatorStyle = MutableStateFlow(BatteryIndicatorStyle.DEFAULT)
    val batteryIndicatorStyle: StateFlow<BatteryIndicatorStyle> = _batteryIndicatorStyle.asStateFlow()

    private val _batteryIndicatorSizeScale = MutableStateFlow(1.0f)
    val batteryIndicatorSizeScale: StateFlow<Float> = _batteryIndicatorSizeScale.asStateFlow()

    private val _headerClockSizeScale = MutableStateFlow(1.0f)
    val headerClockSizeScale: StateFlow<Float> = _headerClockSizeScale.asStateFlow()

    private val _headerDateSizeScale = MutableStateFlow(1.0f)
    val headerDateSizeScale: StateFlow<Float> = _headerDateSizeScale.asStateFlow()

    private val _headerAnalogShowDigital = MutableStateFlow(false)
    val headerAnalogShowDigital: StateFlow<Boolean> = _headerAnalogShowDigital.asStateFlow()

    private val _headerClockDateSpacingDp = MutableStateFlow(4.0f)
    val headerClockDateSpacingDp: StateFlow<Float> = _headerClockDateSpacingDp.asStateFlow()

    private val _carrierBackgroundEnabled = MutableStateFlow(false)
    val carrierBackgroundEnabled: StateFlow<Boolean> = _carrierBackgroundEnabled.asStateFlow()

    private val _carrierBackgroundCorner = MutableStateFlow(10.0f)
    val carrierBackgroundCorner: StateFlow<Float> = _carrierBackgroundCorner.asStateFlow()

    private val _indicatorIconsBackgroundEnabled = MutableStateFlow(false)
    val indicatorIconsBackgroundEnabled: StateFlow<Boolean> = _indicatorIconsBackgroundEnabled.asStateFlow()

    private val _indicatorIconsBackgroundCorner = MutableStateFlow(10.0f)
    val indicatorIconsBackgroundCorner: StateFlow<Float> = _indicatorIconsBackgroundCorner.asStateFlow()

    private val _indicatorIconsStyle = MutableStateFlow(IndicatorIconsStyle.DEFAULT)
    val indicatorIconsStyle: StateFlow<IndicatorIconsStyle> = _indicatorIconsStyle.asStateFlow()

    private val _indicatorIconsSizeScale = MutableStateFlow(1.0f)
    val indicatorIconsSizeScale: StateFlow<Float> = _indicatorIconsSizeScale.asStateFlow()

    private val _batteryIndicatorIconsDistanceDp = MutableStateFlow(2.0f)
    val batteryIndicatorIconsDistanceDp: StateFlow<Float> = _batteryIndicatorIconsDistanceDp.asStateFlow()

    private val _qqsCarrierSizeScale = MutableStateFlow(1.0f)
    val qqsCarrierSizeScale: StateFlow<Float> = _qqsCarrierSizeScale.asStateFlow()

    private val _qqsExpandButtonSizeScale = MutableStateFlow(1.0f)
    val qqsExpandButtonSizeScale: StateFlow<Float> = _qqsExpandButtonSizeScale.asStateFlow()

    private val _qsPageIndicatorStyle = MutableStateFlow(QsPageIndicatorStyle.DOTS)
    val qsPageIndicatorStyle: StateFlow<QsPageIndicatorStyle> = _qsPageIndicatorStyle.asStateFlow()

    private val _piActiveLineThickness = MutableStateFlow(4.0f)
    val piActiveLineThickness: StateFlow<Float> = _piActiveLineThickness.asStateFlow()

    private val _piInactiveLineThickness = MutableStateFlow(3.0f)
    val piInactiveLineThickness: StateFlow<Float> = _piInactiveLineThickness.asStateFlow()

    private val _piActiveLineWidth = MutableStateFlow(22.0f)
    val piActiveLineWidth: StateFlow<Float> = _piActiveLineWidth.asStateFlow()

    private val _piInactiveLineWidth = MutableStateFlow(12.0f)
    val piInactiveLineWidth: StateFlow<Float> = _piInactiveLineWidth.asStateFlow()

    private val _piActiveDotRadius = MutableStateFlow(3.5f)
    val piActiveDotRadius: StateFlow<Float> = _piActiveDotRadius.asStateFlow()

    private val _piInactiveDotRadius = MutableStateFlow(2.5f)
    val piInactiveDotRadius: StateFlow<Float> = _piInactiveDotRadius.asStateFlow()

    private val _piActiveSlidingThickness = MutableStateFlow(4.0f)
    val piActiveSlidingThickness: StateFlow<Float> = _piActiveSlidingThickness.asStateFlow()

    private val _piInactiveSlidingThickness = MutableStateFlow(4.0f)
    val piInactiveSlidingThickness: StateFlow<Float> = _piInactiveSlidingThickness.asStateFlow()

    private val _moveCollapseToQqsFooter = MutableStateFlow(false)
    val moveCollapseToQqsFooter: StateFlow<Boolean> = _moveCollapseToQqsFooter.asStateFlow()

    private val _carrierDividerAsLine = MutableStateFlow(false)
    val carrierDividerAsLine: StateFlow<Boolean> = _carrierDividerAsLine.asStateFlow()

    private val _qsTilePressAnimation = MutableStateFlow(QsTilePressAnimation.NONE)
    val qsTilePressAnimation: StateFlow<QsTilePressAnimation> = _qsTilePressAnimation.asStateFlow()

    private val _qsTileRippleEffect = MutableStateFlow(QsTileRippleEffect.STANDARD_RIPPLE)
    val qsTileRippleEffect: StateFlow<QsTileRippleEffect> = _qsTileRippleEffect.asStateFlow()

    private val _notificationExpandStyle = MutableStateFlow(NotificationExpandButtonStyle.CHEVRON)
    val notificationExpandStyle: StateFlow<NotificationExpandButtonStyle> = _notificationExpandStyle.asStateFlow()

    private val _notificationQuickActionStyle = MutableStateFlow(NotificationQuickActionStyle.PILL_FILLED)
    val notificationQuickActionStyle: StateFlow<NotificationQuickActionStyle> = _notificationQuickActionStyle.asStateFlow()

    private val _qsTilePressBounceScale = MutableStateFlow(0.90f)
    val qsTilePressBounceScale: StateFlow<Float> = _qsTilePressBounceScale.asStateFlow()

    private val _qsTilePressBounceBounciness = MutableStateFlow(0.60f)
    val qsTilePressBounceBounciness: StateFlow<Float> = _qsTilePressBounceBounciness.asStateFlow()

    private val _qsTilePressBounceDurationMs = MutableStateFlow(150f)
    val qsTilePressBounceDurationMs: StateFlow<Float> = _qsTilePressBounceDurationMs.asStateFlow()

    private val _qsTilePressSqueezeScaleY = MutableStateFlow(0.86f)
    val qsTilePressSqueezeScaleY: StateFlow<Float> = _qsTilePressSqueezeScaleY.asStateFlow()

    private val _qsTilePressSqueezeScaleX = MutableStateFlow(1.08f)
    val qsTilePressSqueezeScaleX: StateFlow<Float> = _qsTilePressSqueezeScaleX.asStateFlow()

    private val _qsTilePressSqueezeBounciness = MutableStateFlow(0.65f)
    val qsTilePressSqueezeBounciness: StateFlow<Float> = _qsTilePressSqueezeBounciness.asStateFlow()

    private val _qsTilePressTiltAngle = MutableStateFlow(14f)
    val qsTilePressTiltAngle: StateFlow<Float> = _qsTilePressTiltAngle.asStateFlow()

    private val _qsTilePressTiltScale = MutableStateFlow(0.94f)
    val qsTilePressTiltScale: StateFlow<Float> = _qsTilePressTiltScale.asStateFlow()

    private val _qsTilePressTiltDepthDp = MutableStateFlow(3.0f)
    val qsTilePressTiltDepthDp: StateFlow<Float> = _qsTilePressTiltDepthDp.asStateFlow()

    private val _qsTilePressGlowIntensity = MutableStateFlow(0.55f)
    val qsTilePressGlowIntensity: StateFlow<Float> = _qsTilePressGlowIntensity.asStateFlow()

    private val _qsTilePressGlowScale = MutableStateFlow(0.95f)
    val qsTilePressGlowScale: StateFlow<Float> = _qsTilePressGlowScale.asStateFlow()

    private val _qsTilePressGlowDurationMs = MutableStateFlow(240f)
    val qsTilePressGlowDurationMs: StateFlow<Float> = _qsTilePressGlowDurationMs.asStateFlow()

    private val _qsTilePressWobbleAngle = MutableStateFlow(7f)
    val qsTilePressWobbleAngle: StateFlow<Float> = _qsTilePressWobbleAngle.asStateFlow()

    private val _qsTilePressWobbleScale = MutableStateFlow(0.92f)
    val qsTilePressWobbleScale: StateFlow<Float> = _qsTilePressWobbleScale.asStateFlow()

    private val _qsTilePressWobbleDurationMs = MutableStateFlow(220f)
    val qsTilePressWobbleDurationMs: StateFlow<Float> = _qsTilePressWobbleDurationMs.asStateFlow()

    private val _qsTilePressPopScale = MutableStateFlow(1.10f)
    val qsTilePressPopScale: StateFlow<Float> = _qsTilePressPopScale.asStateFlow()

    private val _qsTilePressPopBounciness = MutableStateFlow(0.55f)
    val qsTilePressPopBounciness: StateFlow<Float> = _qsTilePressPopBounciness.asStateFlow()

    private val _qsTilePressPopDurationMs = MutableStateFlow(140f)
    val qsTilePressPopDurationMs: StateFlow<Float> = _qsTilePressPopDurationMs.asStateFlow()

    private val _qsTilePressJellyStrength = MutableStateFlow(0.12f)
    val qsTilePressJellyStrength: StateFlow<Float> = _qsTilePressJellyStrength.asStateFlow()

    private val _qsTilePressJellyDurationMs = MutableStateFlow(280f)
    val qsTilePressJellyDurationMs: StateFlow<Float> = _qsTilePressJellyDurationMs.asStateFlow()

    private val _qsTilePressSpinAngle = MutableStateFlow(10f)
    val qsTilePressSpinAngle: StateFlow<Float> = _qsTilePressSpinAngle.asStateFlow()

    private val _qsTilePressSpinScale = MutableStateFlow(0.94f)
    val qsTilePressSpinScale: StateFlow<Float> = _qsTilePressSpinScale.asStateFlow()

    private val _qsTilePressHeartbeatScale = MutableStateFlow(1.12f)
    val qsTilePressHeartbeatScale: StateFlow<Float> = _qsTilePressHeartbeatScale.asStateFlow()

    private val _qsTilePressHeartbeatDurationMs = MutableStateFlow(300f)
    val qsTilePressHeartbeatDurationMs: StateFlow<Float> = _qsTilePressHeartbeatDurationMs.asStateFlow()

    private val _qsTilePressHopHeightDp = MutableStateFlow(6.0f)
    val qsTilePressHopHeightDp: StateFlow<Float> = _qsTilePressHopHeightDp.asStateFlow()

    private val _qsTilePressHopScale = MutableStateFlow(1.04f)
    val qsTilePressHopScale: StateFlow<Float> = _qsTilePressHopScale.asStateFlow()

    private val _qsTilePressHopBounciness = MutableStateFlow(0.65f)
    val qsTilePressHopBounciness: StateFlow<Float> = _qsTilePressHopBounciness.asStateFlow()

    private val _qsTilePressRubberStretch = MutableStateFlow(1.15f)
    val qsTilePressRubberStretch: StateFlow<Float> = _qsTilePressRubberStretch.asStateFlow()

    private val _qsTilePressRubberDurationMs = MutableStateFlow(260f)
    val qsTilePressRubberDurationMs: StateFlow<Float> = _qsTilePressRubberDurationMs.asStateFlow()

    private val _qsTilePressClickScale = MutableStateFlow(0.94f)
    val qsTilePressClickScale: StateFlow<Float> = _qsTilePressClickScale.asStateFlow()

    private val _qsTilePressClickDepthDp = MutableStateFlow(2.5f)
    val qsTilePressClickDepthDp: StateFlow<Float> = _qsTilePressClickDepthDp.asStateFlow()

    fun setFooterIconBackground(context: Context, enabled: Boolean) {
        _footerIconBackground.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_FOOTER_ICON_BACKGROUND, enabled).apply()
    }

    fun setFooterOuterSpacing(context: Context, enabled: Boolean) {
        _footerOuterSpacing.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!enabled) {
            _footerInnerCorner.value = 0f
            _footerSpacing.value = 0f
            prefs.edit()
                .putBoolean(KEY_FOOTER_OUTER_SPACING, false)
                .putFloat(KEY_FOOTER_INNER_CORNER, 0f)
                .putFloat(KEY_FOOTER_SPACING, 0f)
                .apply()
        } else {
            if (_footerInnerCorner.value == 0f) _footerInnerCorner.value = 3f
            if (_footerSpacing.value == 0f) _footerSpacing.value = 3f
            prefs.edit()
                .putBoolean(KEY_FOOTER_OUTER_SPACING, true)
                .putFloat(KEY_FOOTER_INNER_CORNER, _footerInnerCorner.value)
                .putFloat(KEY_FOOTER_SPACING, _footerSpacing.value)
                .apply()
        }
    }

    fun setFooterOuterCorner(context: Context, value: Float) {
        _footerOuterCorner.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_FOOTER_OUTER_CORNER, value).apply()
    }

    fun setFooterInnerCorner(context: Context, value: Float) {
        _footerInnerCorner.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_FOOTER_INNER_CORNER, value).apply()
        if (value > 0f && !_footerOuterSpacing.value) {
            _footerOuterSpacing.value = true
            prefs.edit().putBoolean(KEY_FOOTER_OUTER_SPACING, true).apply()
        } else if (value == 0f && _footerSpacing.value == 0f && _footerOuterSpacing.value) {
            _footerOuterSpacing.value = false
            prefs.edit().putBoolean(KEY_FOOTER_OUTER_SPACING, false).apply()
        }
    }

    fun setFooterSpacing(context: Context, value: Float) {
        _footerSpacing.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_FOOTER_SPACING, value).apply()
        if (value > 0f && !_footerOuterSpacing.value) {
            _footerOuterSpacing.value = true
            prefs.edit().putBoolean(KEY_FOOTER_OUTER_SPACING, true).apply()
        } else if (value == 0f && _footerInnerCorner.value == 0f && _footerOuterSpacing.value) {
            _footerOuterSpacing.value = false
            prefs.edit().putBoolean(KEY_FOOTER_OUTER_SPACING, false).apply()
        }
    }

    fun setDateBackgroundEnabled(context: Context, enabled: Boolean) {
        _dateBackgroundEnabled.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_DATE_BACKGROUND_ENABLED, enabled).apply()
    }

    fun setDateBackgroundCorner(context: Context, value: Float) {
        val clamped = value.coerceIn(0f, 24f)
        _dateBackgroundCorner.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_DATE_BACKGROUND_CORNER, clamped).apply()
    }

    fun setBatteryBackgroundEnabled(context: Context, enabled: Boolean) {
        _batteryBackgroundEnabled.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_BATTERY_BACKGROUND_ENABLED, enabled).apply()
    }

    fun setBatteryBackgroundCorner(context: Context, value: Float) {
        val clamped = value.coerceIn(0f, 24f)
        _batteryBackgroundCorner.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_BATTERY_BACKGROUND_CORNER, clamped).apply()
    }

    fun setClockBackgroundEnabled(context: Context, enabled: Boolean) {
        _clockBackgroundEnabled.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_CLOCK_BACKGROUND_ENABLED, enabled).apply()
    }

    fun setClockBackgroundCorner(context: Context, value: Float) {
        val clamped = value.coerceIn(0f, 24f)
        _clockBackgroundCorner.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_CLOCK_BACKGROUND_CORNER, clamped).apply()
    }

    fun setIndicatorIconsBackgroundEnabled(context: Context, enabled: Boolean) {
        _indicatorIconsBackgroundEnabled.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_INDICATOR_ICONS_BACKGROUND_ENABLED, enabled).apply()
    }

    fun setIndicatorIconsBackgroundCorner(context: Context, value: Float) {
        val clamped = value.coerceIn(0f, 24f)
        _indicatorIconsBackgroundCorner.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_INDICATOR_ICONS_BACKGROUND_CORNER, clamped).apply()
    }

    fun setCarrierBackgroundEnabled(context: Context, enabled: Boolean) {
        _carrierBackgroundEnabled.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_CARRIER_BACKGROUND_ENABLED, enabled).apply()
    }

    fun setCarrierBackgroundCorner(context: Context, value: Float) {
        val clamped = value.coerceIn(0f, 24f)
        _carrierBackgroundCorner.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_CARRIER_BACKGROUND_CORNER, clamped).apply()
    }

    fun setQsPageIndicatorStyle(context: Context, style: QsPageIndicatorStyle) {
        _qsPageIndicatorStyle.value = style
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_QS_PAGE_INDICATOR_STYLE, style.id).apply()
    }

    fun setPiActiveLineThickness(context: Context, value: Float) {
        val clamped = value.coerceIn(1f, 10f)
        _piActiveLineThickness.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_PI_ACTIVE_LINE_THICKNESS, clamped).apply()
    }

    fun setPiInactiveLineThickness(context: Context, value: Float) {
        val clamped = value.coerceIn(1f, 10f)
        _piInactiveLineThickness.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_PI_INACTIVE_LINE_THICKNESS, clamped).apply()
    }

    fun setPiActiveLineWidth(context: Context, value: Float) {
        val clamped = value.coerceIn(8f, 48f)
        _piActiveLineWidth.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_PI_ACTIVE_LINE_WIDTH, clamped).apply()
    }

    fun setPiInactiveLineWidth(context: Context, value: Float) {
        val clamped = value.coerceIn(4f, 32f)
        _piInactiveLineWidth.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_PI_INACTIVE_LINE_WIDTH, clamped).apply()
    }

    fun setPiActiveDotRadius(context: Context, value: Float) {
        val clamped = value.coerceIn(1.5f, 8f)
        _piActiveDotRadius.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_PI_ACTIVE_DOT_RADIUS, clamped).apply()
    }

    fun setPiInactiveDotRadius(context: Context, value: Float) {
        val clamped = value.coerceIn(1.0f, 6f)
        _piInactiveDotRadius.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_PI_INACTIVE_DOT_RADIUS, clamped).apply()
    }

    fun setPiActiveSlidingThickness(context: Context, value: Float) {
        val clamped = value.coerceIn(1f, 12f)
        _piActiveSlidingThickness.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_PI_ACTIVE_SLIDING_THICKNESS, clamped).apply()
    }

    fun setPiInactiveSlidingThickness(context: Context, value: Float) {
        val clamped = value.coerceIn(1f, 12f)
        _piInactiveSlidingThickness.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_PI_INACTIVE_SLIDING_THICKNESS, clamped).apply()
    }

    fun setQsTilePressAnimation(context: Context, anim: QsTilePressAnimation) {
        _qsTilePressAnimation.value = anim
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_QS_TILE_PRESS_ANIMATION, anim.id)
            .apply()
    }

    fun setQsTilePressBounceScale(context: Context, value: Float) {
        val clamped = value.coerceIn(0.72f, 0.98f)
        _qsTilePressBounceScale.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_BOUNCE_SCALE, clamped).apply()
    }

    fun setQsTilePressBounceBounciness(context: Context, value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        _qsTilePressBounceBounciness.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_BOUNCE_BOUNCINESS, clamped).apply()
    }

    fun setQsTilePressBounceDurationMs(context: Context, value: Float) {
        val clamped = value.coerceIn(80f, 320f)
        _qsTilePressBounceDurationMs.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_BOUNCE_DURATION_MS, clamped).apply()
    }

    fun setQsTilePressSqueezeScaleY(context: Context, value: Float) {
        val clamped = value.coerceIn(0.72f, 0.96f)
        _qsTilePressSqueezeScaleY.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_SQUEEZE_SCALE_Y, clamped).apply()
    }

    fun setQsTilePressSqueezeScaleX(context: Context, value: Float) {
        val clamped = value.coerceIn(1.00f, 1.20f)
        _qsTilePressSqueezeScaleX.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_SQUEEZE_SCALE_X, clamped).apply()
    }

    fun setQsTilePressSqueezeBounciness(context: Context, value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        _qsTilePressSqueezeBounciness.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_SQUEEZE_BOUNCINESS, clamped).apply()
    }

    fun setQsTilePressTiltAngle(context: Context, value: Float) {
        val clamped = value.coerceIn(4f, 24f)
        _qsTilePressTiltAngle.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_TILT_ANGLE, clamped).apply()
    }

    fun setQsTilePressTiltScale(context: Context, value: Float) {
        val clamped = value.coerceIn(0.84f, 1.00f)
        _qsTilePressTiltScale.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_TILT_SCALE, clamped).apply()
    }

    fun setQsTilePressTiltDepthDp(context: Context, value: Float) {
        val clamped = value.coerceIn(0f, 8f)
        _qsTilePressTiltDepthDp.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_TILT_DEPTH_DP, clamped).apply()
    }

    fun setQsTilePressGlowIntensity(context: Context, value: Float) {
        val clamped = value.coerceIn(0.15f, 0.95f)
        _qsTilePressGlowIntensity.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_GLOW_INTENSITY, clamped).apply()
    }

    fun setQsTilePressGlowScale(context: Context, value: Float) {
        val clamped = value.coerceIn(0.82f, 1.00f)
        _qsTilePressGlowScale.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_GLOW_SCALE, clamped).apply()
    }

    fun setQsTilePressGlowDurationMs(context: Context, value: Float) {
        val clamped = value.coerceIn(120f, 450f)
        _qsTilePressGlowDurationMs.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_GLOW_DURATION_MS, clamped).apply()
    }

    fun setQsTilePressWobbleAngle(context: Context, value: Float) {
        val clamped = value.coerceIn(2f, 16f)
        _qsTilePressWobbleAngle.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_WOBBLE_ANGLE, clamped).apply()
    }

    fun setQsTilePressWobbleScale(context: Context, value: Float) {
        val clamped = value.coerceIn(0.82f, 0.98f)
        _qsTilePressWobbleScale.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_WOBBLE_SCALE, clamped).apply()
    }

    fun setQsTilePressWobbleDurationMs(context: Context, value: Float) {
        val clamped = value.coerceIn(120f, 400f)
        _qsTilePressWobbleDurationMs.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_WOBBLE_DURATION_MS, clamped).apply()
    }

    fun setQsTilePressPopScale(context: Context, value: Float) {
        val clamped = value.coerceIn(1.03f, 1.22f)
        _qsTilePressPopScale.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_POP_SCALE, clamped).apply()
    }

    fun setQsTilePressPopBounciness(context: Context, value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        _qsTilePressPopBounciness.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_POP_BOUNCINESS, clamped).apply()
    }

    fun setQsTilePressPopDurationMs(context: Context, value: Float) {
        val clamped = value.coerceIn(80f, 300f)
        _qsTilePressPopDurationMs.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_POP_DURATION_MS, clamped).apply()
    }

    fun resetQsTilePressAnimationParams(context: Context, anim: QsTilePressAnimation) {
        when (anim) {
            QsTilePressAnimation.NONE -> Unit
            QsTilePressAnimation.BOUNCE -> {
                setQsTilePressBounceScale(context, 0.90f)
                setQsTilePressBounceBounciness(context, 0.60f)
                setQsTilePressBounceDurationMs(context, 150f)
            }
            QsTilePressAnimation.ELASTIC_SQUEEZE -> {
                setQsTilePressSqueezeScaleY(context, 0.86f)
                setQsTilePressSqueezeScaleX(context, 1.08f)
                setQsTilePressSqueezeBounciness(context, 0.65f)
            }
            QsTilePressAnimation.DEPTH_TILT -> {
                setQsTilePressTiltAngle(context, 14f)
                setQsTilePressTiltScale(context, 0.94f)
                setQsTilePressTiltDepthDp(context, 3.0f)
            }
            QsTilePressAnimation.WOBBLE -> {
                setQsTilePressWobbleAngle(context, 7f)
                setQsTilePressWobbleScale(context, 0.92f)
                setQsTilePressWobbleDurationMs(context, 220f)
            }
            QsTilePressAnimation.POP_EXPAND -> {
                setQsTilePressPopScale(context, 1.10f)
                setQsTilePressPopBounciness(context, 0.55f)
                setQsTilePressPopDurationMs(context, 140f)
            }
            QsTilePressAnimation.JELLY_SPRING -> {
                setQsTilePressJellyStrength(context, 0.12f)
                setQsTilePressJellyDurationMs(context, 280f)
            }
            QsTilePressAnimation.SPIN_NUDGE -> {
                setQsTilePressSpinAngle(context, 10f)
                setQsTilePressSpinScale(context, 0.94f)
            }
            QsTilePressAnimation.HEARTBEAT -> {
                setQsTilePressHeartbeatScale(context, 1.12f)
                setQsTilePressHeartbeatDurationMs(context, 300f)
            }
            QsTilePressAnimation.SPRING_HOP -> {
                setQsTilePressHopHeightDp(context, 6.0f)
                setQsTilePressHopScale(context, 1.04f)
                setQsTilePressHopBounciness(context, 0.65f)
            }
            QsTilePressAnimation.RUBBER_BAND -> {
                setQsTilePressRubberStretch(context, 1.15f)
                setQsTilePressRubberDurationMs(context, 260f)
            }
            QsTilePressAnimation.TACTILE_CLICK -> {
                setQsTilePressClickScale(context, 0.94f)
                setQsTilePressClickDepthDp(context, 2.5f)
            }
        }
    }

    fun setQsTilePressJellyStrength(context: Context, value: Float) {
        val clamped = value.coerceIn(0.04f, 0.22f)
        _qsTilePressJellyStrength.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_JELLY_STRENGTH, clamped).apply()
    }

    fun setQsTilePressJellyDurationMs(context: Context, value: Float) {
        val clamped = value.coerceIn(160f, 480f)
        _qsTilePressJellyDurationMs.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_JELLY_DURATION_MS, clamped).apply()
    }

    fun setQsTilePressSpinAngle(context: Context, value: Float) {
        val clamped = value.coerceIn(3f, 20f)
        _qsTilePressSpinAngle.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_SPIN_ANGLE, clamped).apply()
    }

    fun setQsTilePressSpinScale(context: Context, value: Float) {
        val clamped = value.coerceIn(0.84f, 1.12f)
        _qsTilePressSpinScale.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_SPIN_SCALE, clamped).apply()
    }

    fun setQsTilePressHeartbeatScale(context: Context, value: Float) {
        val clamped = value.coerceIn(1.04f, 1.24f)
        _qsTilePressHeartbeatScale.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_HEARTBEAT_SCALE, clamped).apply()
    }

    fun setQsTilePressHeartbeatDurationMs(context: Context, value: Float) {
        val clamped = value.coerceIn(180f, 460f)
        _qsTilePressHeartbeatDurationMs.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_HEARTBEAT_DURATION_MS, clamped).apply()
    }

    fun setQsTilePressHopHeightDp(context: Context, value: Float) {
        val clamped = value.coerceIn(2f, 14f)
        _qsTilePressHopHeightDp.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_HOP_HEIGHT_DP, clamped).apply()
    }

    fun setQsTilePressHopScale(context: Context, value: Float) {
        val clamped = value.coerceIn(0.92f, 1.15f)
        _qsTilePressHopScale.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_HOP_SCALE, clamped).apply()
    }

    fun setQsTilePressHopBounciness(context: Context, value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        _qsTilePressHopBounciness.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_HOP_BOUNCINESS, clamped).apply()
    }

    fun setQsTilePressRubberStretch(context: Context, value: Float) {
        val clamped = value.coerceIn(1.05f, 1.28f)
        _qsTilePressRubberStretch.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_RUBBER_STRETCH, clamped).apply()
    }

    fun setQsTilePressRubberDurationMs(context: Context, value: Float) {
        val clamped = value.coerceIn(150f, 440f)
        _qsTilePressRubberDurationMs.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_RUBBER_DURATION_MS, clamped).apply()
    }

    fun setQsTilePressClickScale(context: Context, value: Float) {
        val clamped = value.coerceIn(0.88f, 0.98f)
        _qsTilePressClickScale.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_CLICK_SCALE, clamped).apply()
    }

    fun setQsTilePressClickDepthDp(context: Context, value: Float) {
        val clamped = value.coerceIn(1f, 6f)
        _qsTilePressClickDepthDp.value = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putFloat(KEY_QS_PRESS_CLICK_DEPTH_DP, clamped).apply()
    }

    fun setQsTileRippleEffect(context: Context, effect: QsTileRippleEffect) {
        _qsTileRippleEffect.value = effect
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_QS_TILE_RIPPLE_EFFECT, effect.id)
            .apply()
    }

    fun setNotificationExpandStyle(context: Context, style: NotificationExpandButtonStyle) {
        _notificationExpandStyle.value = style
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_NOTIFICATION_EXPAND_STYLE, style.id)
            .apply()
    }

    fun setNotificationQuickActionStyle(context: Context, style: NotificationQuickActionStyle) {
        _notificationQuickActionStyle.value = style
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_NOTIFICATION_QUICK_ACTION_STYLE, style.id)
            .apply()
    }

    fun resetQsTileRippleEffectParams(context: Context, effect: QsTileRippleEffect) {
        when (effect) {
            QsTileRippleEffect.GLOW_PULSE,
            QsTileRippleEffect.SOFT_FLASH,
            QsTileRippleEffect.DOUBLE_RING,
            QsTileRippleEffect.BORDER_GLOW,
            QsTileRippleEffect.SHIMMER_SWEEP,
            QsTileRippleEffect.SPARK_BURST -> {
                setQsTilePressGlowIntensity(context, 0.55f)
                setQsTilePressGlowDurationMs(context, 240f)
            }
            QsTileRippleEffect.NONE,
            QsTileRippleEffect.STANDARD_RIPPLE -> Unit
        }
    }

    // Per-Element Monet Accent Color Preferences (false = Primary, true = Tertiary)
    private const val KEY_ELEM_SURFACE_BG_TERTIARY = "elem_surface_bg_tertiary"
    private const val KEY_ELEM_PANEL_CONTAINER_TERTIARY = "elem_panel_container_tertiary"
    private const val KEY_ELEM_NOTIF_CONTAINER_TERTIARY = "elem_notif_container_tertiary"
    private const val KEY_ELEM_HEADER_GRADIENT_TERTIARY = "elem_header_gradient_tertiary"
    private const val KEY_ELEM_QS_TILES_TERTIARY = "elem_qs_tiles_tertiary"
    private const val KEY_ELEM_INACTIVE_TILES_TERTIARY = "elem_inactive_tiles_tertiary"
    private const val KEY_ELEM_INACTIVE_TILES_PRIMARY = "elem_inactive_tiles_primary"
    private const val KEY_ELEM_SLIDERS_TERTIARY = "elem_sliders_tertiary"
    private const val KEY_ELEM_MISC_ELEMENTS_TERTIARY = "elem_misc_elements_tertiary"
    private const val KEY_ELEM_CLEAR_ALL_TERTIARY = "elem_clear_all_tertiary"
    private const val KEY_DISABLE_MONET_NOTIF_TEXT = "disable_monet_notif_text"

    private const val KEY_ELEM_SURFACE_BG_HUE = "elem_surface_bg_hue"
    private const val KEY_ELEM_SURFACE_BG_SAT = "elem_surface_bg_sat"
    private const val KEY_ELEM_SURFACE_BG_VAL = "elem_surface_bg_val"

    private const val KEY_ELEM_PANEL_CONTAINER_HUE = "elem_panel_container_hue"
    private const val KEY_ELEM_PANEL_CONTAINER_SAT = "elem_panel_container_sat"
    private const val KEY_ELEM_PANEL_CONTAINER_VAL = "elem_panel_container_val"

    private const val KEY_ELEM_HEADER_GRADIENT_HUE = "elem_header_gradient_hue"
    private const val KEY_ELEM_HEADER_GRADIENT_SAT = "elem_header_gradient_sat"
    private const val KEY_ELEM_HEADER_GRADIENT_VAL = "elem_header_gradient_val"

    private const val KEY_ELEM_QS_TILES_HUE = "elem_qs_tiles_hue"
    private const val KEY_ELEM_QS_TILES_SAT = "elem_qs_tiles_sat"
    private const val KEY_ELEM_QS_TILES_VAL = "elem_qs_tiles_val"

    private const val KEY_ELEM_INACTIVE_TILES_HUE = "elem_inactive_tiles_hue"
    private const val KEY_ELEM_INACTIVE_TILES_SAT = "elem_inactive_tiles_sat"
    private const val KEY_ELEM_INACTIVE_TILES_VAL = "elem_inactive_tiles_val"

    private const val KEY_ELEM_SLIDERS_HUE = "elem_sliders_hue"
    private const val KEY_ELEM_SLIDERS_SAT = "elem_sliders_sat"
    private const val KEY_ELEM_SLIDERS_VAL = "elem_sliders_val"

    private const val KEY_ELEM_MISC_ELEMENTS_HUE = "elem_misc_elements_hue"
    private const val KEY_ELEM_MISC_ELEMENTS_SAT = "elem_misc_elements_sat"
    private const val KEY_ELEM_MISC_ELEMENTS_VAL = "elem_misc_elements_val"

    private const val KEY_ELEM_CLEAR_ALL_HUE = "elem_clear_all_hue"
    private const val KEY_ELEM_CLEAR_ALL_SAT = "elem_clear_all_sat"
    private const val KEY_ELEM_CLEAR_ALL_VAL = "elem_clear_all_val"

    // Per-mode keys: Light mode
    private const val KEY_ELEM_SURFACE_BG_TERTIARY_LIGHT = "elem_surface_bg_tertiary_light"
    private const val KEY_ELEM_PANEL_CONTAINER_TERTIARY_LIGHT = "elem_panel_container_tertiary_light"
    private const val KEY_ELEM_HEADER_GRADIENT_TERTIARY_LIGHT = "elem_header_gradient_tertiary_light"
    private const val KEY_ELEM_QS_TILES_TERTIARY_LIGHT = "elem_qs_tiles_tertiary_light"
    private const val KEY_ELEM_INACTIVE_TILES_TERTIARY_LIGHT = "elem_inactive_tiles_tertiary_light"
    private const val KEY_ELEM_INACTIVE_TILES_PRIMARY_LIGHT = "elem_inactive_tiles_primary_light"
    private const val KEY_ELEM_SLIDERS_TERTIARY_LIGHT = "elem_sliders_tertiary_light"
    private const val KEY_ELEM_MISC_ELEMENTS_TERTIARY_LIGHT = "elem_misc_elements_tertiary_light"
    private const val KEY_ELEM_CLEAR_ALL_TERTIARY_LIGHT = "elem_clear_all_tertiary_light"

    private const val KEY_ELEM_SURFACE_BG_HUE_LIGHT = "elem_surface_bg_hue_light"
    private const val KEY_ELEM_SURFACE_BG_SAT_LIGHT = "elem_surface_bg_sat_light"
    private const val KEY_ELEM_SURFACE_BG_VAL_LIGHT = "elem_surface_bg_val_light"

    private const val KEY_ELEM_PANEL_CONTAINER_HUE_LIGHT = "elem_panel_container_hue_light"
    private const val KEY_ELEM_PANEL_CONTAINER_SAT_LIGHT = "elem_panel_container_sat_light"
    private const val KEY_ELEM_PANEL_CONTAINER_VAL_LIGHT = "elem_panel_container_val_light"

    private const val KEY_ELEM_HEADER_GRADIENT_HUE_LIGHT = "elem_header_gradient_hue_light"
    private const val KEY_ELEM_HEADER_GRADIENT_SAT_LIGHT = "elem_header_gradient_sat_light"
    private const val KEY_ELEM_HEADER_GRADIENT_VAL_LIGHT = "elem_header_gradient_val_light"

    private const val KEY_ELEM_QS_TILES_HUE_LIGHT = "elem_qs_tiles_hue_light"
    private const val KEY_ELEM_QS_TILES_SAT_LIGHT = "elem_qs_tiles_sat_light"
    private const val KEY_ELEM_QS_TILES_VAL_LIGHT = "elem_qs_tiles_val_light"

    private const val KEY_ELEM_INACTIVE_TILES_HUE_LIGHT = "elem_inactive_tiles_hue_light"
    private const val KEY_ELEM_INACTIVE_TILES_SAT_LIGHT = "elem_inactive_tiles_sat_light"
    private const val KEY_ELEM_INACTIVE_TILES_VAL_LIGHT = "elem_inactive_tiles_val_light"

    private const val KEY_ELEM_SLIDERS_HUE_LIGHT = "elem_sliders_hue_light"
    private const val KEY_ELEM_SLIDERS_SAT_LIGHT = "elem_sliders_sat_light"
    private const val KEY_ELEM_SLIDERS_VAL_LIGHT = "elem_sliders_val_light"

    private const val KEY_ELEM_MISC_ELEMENTS_HUE_LIGHT = "elem_misc_elements_hue_light"
    private const val KEY_ELEM_MISC_ELEMENTS_SAT_LIGHT = "elem_misc_elements_sat_light"
    private const val KEY_ELEM_MISC_ELEMENTS_VAL_LIGHT = "elem_misc_elements_val_light"

    private const val KEY_ELEM_CLEAR_ALL_HUE_LIGHT = "elem_clear_all_hue_light"
    private const val KEY_ELEM_CLEAR_ALL_SAT_LIGHT = "elem_clear_all_sat_light"
    private const val KEY_ELEM_CLEAR_ALL_VAL_LIGHT = "elem_clear_all_val_light"

    // Per-mode keys: Dark mode
    private const val KEY_ELEM_SURFACE_BG_TERTIARY_DARK = "elem_surface_bg_tertiary_dark"
    private const val KEY_ELEM_PANEL_CONTAINER_TERTIARY_DARK = "elem_panel_container_tertiary_dark"
    private const val KEY_ELEM_HEADER_GRADIENT_TERTIARY_DARK = "elem_header_gradient_tertiary_dark"
    private const val KEY_ELEM_QS_TILES_TERTIARY_DARK = "elem_qs_tiles_tertiary_dark"
    private const val KEY_ELEM_INACTIVE_TILES_TERTIARY_DARK = "elem_inactive_tiles_tertiary_dark"
    private const val KEY_ELEM_INACTIVE_TILES_PRIMARY_DARK = "elem_inactive_tiles_primary_dark"
    private const val KEY_ELEM_SLIDERS_TERTIARY_DARK = "elem_sliders_tertiary_dark"
    private const val KEY_ELEM_MISC_ELEMENTS_TERTIARY_DARK = "elem_misc_elements_tertiary_dark"
    private const val KEY_ELEM_CLEAR_ALL_TERTIARY_DARK = "elem_clear_all_tertiary_dark"

    private const val KEY_ELEM_SURFACE_BG_HUE_DARK = "elem_surface_bg_hue_dark"
    private const val KEY_ELEM_SURFACE_BG_SAT_DARK = "elem_surface_bg_sat_dark"
    private const val KEY_ELEM_SURFACE_BG_VAL_DARK = "elem_surface_bg_val_dark"

    private const val KEY_ELEM_PANEL_CONTAINER_HUE_DARK = "elem_panel_container_hue_dark"
    private const val KEY_ELEM_PANEL_CONTAINER_SAT_DARK = "elem_panel_container_sat_dark"
    private const val KEY_ELEM_PANEL_CONTAINER_VAL_DARK = "elem_panel_container_val_dark"

    private const val KEY_ELEM_HEADER_GRADIENT_HUE_DARK = "elem_header_gradient_hue_dark"
    private const val KEY_ELEM_HEADER_GRADIENT_SAT_DARK = "elem_header_gradient_sat_dark"
    private const val KEY_ELEM_HEADER_GRADIENT_VAL_DARK = "elem_header_gradient_val_dark"

    private const val KEY_ELEM_QS_TILES_HUE_DARK = "elem_qs_tiles_hue_dark"
    private const val KEY_ELEM_QS_TILES_SAT_DARK = "elem_qs_tiles_sat_dark"
    private const val KEY_ELEM_QS_TILES_VAL_DARK = "elem_qs_tiles_val_dark"

    private const val KEY_ELEM_INACTIVE_TILES_HUE_DARK = "elem_inactive_tiles_hue_dark"
    private const val KEY_ELEM_INACTIVE_TILES_SAT_DARK = "elem_inactive_tiles_sat_dark"
    private const val KEY_ELEM_INACTIVE_TILES_VAL_DARK = "elem_inactive_tiles_val_dark"

    private const val KEY_ELEM_SLIDERS_HUE_DARK = "elem_sliders_hue_dark"
    private const val KEY_ELEM_SLIDERS_SAT_DARK = "elem_sliders_sat_dark"
    private const val KEY_ELEM_SLIDERS_VAL_DARK = "elem_sliders_val_dark"

    private const val KEY_ELEM_MISC_ELEMENTS_HUE_DARK = "elem_misc_elements_hue_dark"
    private const val KEY_ELEM_MISC_ELEMENTS_SAT_DARK = "elem_misc_elements_sat_dark"
    private const val KEY_ELEM_MISC_ELEMENTS_VAL_DARK = "elem_misc_elements_val_dark"

    private const val KEY_ELEM_CLEAR_ALL_HUE_DARK = "elem_clear_all_hue_dark"
    private const val KEY_ELEM_CLEAR_ALL_SAT_DARK = "elem_clear_all_sat_dark"
    private const val KEY_ELEM_CLEAR_ALL_VAL_DARK = "elem_clear_all_val_dark"

    // Custom Color Keys
    private const val KEY_ELEM_SURFACE_BG_USE_CUSTOM_LIGHT = "elem_surface_bg_use_custom_light"
    private const val KEY_ELEM_SURFACE_BG_USE_CUSTOM_DARK = "elem_surface_bg_use_custom_dark"
    private const val KEY_ELEM_SURFACE_BG_CUSTOM_COLOR_LIGHT = "elem_surface_bg_custom_color_light"
    private const val KEY_ELEM_SURFACE_BG_CUSTOM_COLOR_DARK = "elem_surface_bg_custom_color_dark"

    private const val KEY_ELEM_PANEL_CONTAINER_USE_CUSTOM_LIGHT = "elem_panel_container_use_custom_light"
    private const val KEY_ELEM_PANEL_CONTAINER_USE_CUSTOM_DARK = "elem_panel_container_use_custom_dark"
    private const val KEY_ELEM_PANEL_CONTAINER_CUSTOM_COLOR_LIGHT = "elem_panel_container_custom_color_light"
    private const val KEY_ELEM_PANEL_CONTAINER_CUSTOM_COLOR_DARK = "elem_panel_container_custom_color_dark"

    private const val KEY_ELEM_HEADER_GRADIENT_USE_CUSTOM_LIGHT = "elem_header_gradient_use_custom_light"
    private const val KEY_ELEM_HEADER_GRADIENT_USE_CUSTOM_DARK = "elem_header_gradient_use_custom_dark"
    private const val KEY_ELEM_HEADER_GRADIENT_CUSTOM_COLOR_LIGHT = "elem_header_gradient_custom_color_light"
    private const val KEY_ELEM_HEADER_GRADIENT_CUSTOM_COLOR_DARK = "elem_header_gradient_custom_color_dark"

    private const val KEY_ELEM_QS_TILES_USE_CUSTOM_LIGHT = "elem_qs_tiles_use_custom_light"
    private const val KEY_ELEM_QS_TILES_USE_CUSTOM_DARK = "elem_qs_tiles_use_custom_dark"
    private const val KEY_ELEM_QS_TILES_CUSTOM_COLOR_LIGHT = "elem_qs_tiles_custom_color_light"
    private const val KEY_ELEM_QS_TILES_CUSTOM_COLOR_DARK = "elem_qs_tiles_custom_color_dark"

    private const val KEY_ELEM_INACTIVE_TILES_USE_CUSTOM_LIGHT = "elem_inactive_tiles_use_custom_light"
    private const val KEY_ELEM_INACTIVE_TILES_USE_CUSTOM_DARK = "elem_inactive_tiles_use_custom_dark"
    private const val KEY_ELEM_INACTIVE_TILES_CUSTOM_COLOR_LIGHT = "elem_inactive_tiles_custom_color_light"
    private const val KEY_ELEM_INACTIVE_TILES_CUSTOM_COLOR_DARK = "elem_inactive_tiles_custom_color_dark"

    private const val KEY_ELEM_SLIDERS_USE_CUSTOM_LIGHT = "elem_sliders_use_custom_light"
    private const val KEY_ELEM_SLIDERS_USE_CUSTOM_DARK = "elem_sliders_use_custom_dark"
    private const val KEY_ELEM_SLIDERS_CUSTOM_COLOR_LIGHT = "elem_sliders_custom_color_light"
    private const val KEY_ELEM_SLIDERS_CUSTOM_COLOR_DARK = "elem_sliders_custom_color_dark"

    private const val KEY_ELEM_MISC_ELEMENTS_USE_CUSTOM_LIGHT = "elem_misc_elements_use_custom_light"
    private const val KEY_ELEM_MISC_ELEMENTS_USE_CUSTOM_DARK = "elem_misc_elements_use_custom_dark"
    private const val KEY_ELEM_MISC_ELEMENTS_CUSTOM_COLOR_LIGHT = "elem_misc_elements_custom_color_light"
    private const val KEY_ELEM_MISC_ELEMENTS_CUSTOM_COLOR_DARK = "elem_misc_elements_custom_color_dark"

    private const val KEY_ELEM_CLEAR_ALL_USE_CUSTOM_LIGHT = "elem_clear_all_use_custom_light"
    private const val KEY_ELEM_CLEAR_ALL_USE_CUSTOM_DARK = "elem_clear_all_use_custom_dark"
    private const val KEY_ELEM_CLEAR_ALL_CUSTOM_COLOR_LIGHT = "elem_clear_all_custom_color_light"
    private const val KEY_ELEM_CLEAR_ALL_CUSTOM_COLOR_DARK = "elem_clear_all_custom_color_dark"

    // Unified Per-Element Color Mode Keys (Light & Dark)
    private const val KEY_ELEM_SURFACE_BG_MODE_LIGHT = "elem_surface_bg_mode_light"
    private const val KEY_ELEM_SURFACE_BG_MODE_DARK = "elem_surface_bg_mode_dark"
    private const val KEY_ELEM_PANEL_CONTAINER_MODE_LIGHT = "elem_panel_container_mode_light"
    private const val KEY_ELEM_PANEL_CONTAINER_MODE_DARK = "elem_panel_container_mode_dark"
    private const val KEY_ELEM_HEADER_GRADIENT_MODE_LIGHT = "elem_header_gradient_mode_light"
    private const val KEY_ELEM_HEADER_GRADIENT_MODE_DARK = "elem_header_gradient_mode_dark"
    private const val KEY_ELEM_QS_TILES_MODE_LIGHT = "elem_qs_tiles_mode_light"
    private const val KEY_ELEM_QS_TILES_MODE_DARK = "elem_qs_tiles_mode_dark"
    private const val KEY_ELEM_INACTIVE_TILES_MODE_LIGHT = "elem_inactive_tiles_mode_light"
    private const val KEY_ELEM_INACTIVE_TILES_MODE_DARK = "elem_inactive_tiles_mode_dark"
    private const val KEY_ELEM_SLIDERS_MODE_LIGHT = "elem_sliders_mode_light"
    private const val KEY_ELEM_SLIDERS_MODE_DARK = "elem_sliders_mode_dark"
    private const val KEY_ELEM_MISC_ELEMENTS_MODE_LIGHT = "elem_misc_elements_mode_light"
    private const val KEY_ELEM_MISC_ELEMENTS_MODE_DARK = "elem_misc_elements_mode_dark"
    private const val KEY_ELEM_CLEAR_ALL_MODE_LIGHT = "elem_clear_all_mode_light"
    private const val KEY_ELEM_CLEAR_ALL_MODE_DARK = "elem_clear_all_mode_dark"

    // Active / Inactive Complication Arc & Track Per-Element Color Keys (Light & Dark)
    private const val KEY_ELEM_ACTIVE_COMP_ARC_MODE_LIGHT = "elem_active_comp_arc_mode_light"
    private const val KEY_ELEM_ACTIVE_COMP_ARC_MODE_DARK = "elem_active_comp_arc_mode_dark"
    private const val KEY_ELEM_ACTIVE_COMP_ARC_HUE_LIGHT = "elem_active_comp_arc_hue_light"
    private const val KEY_ELEM_ACTIVE_COMP_ARC_SAT_LIGHT = "elem_active_comp_arc_sat_light"
    private const val KEY_ELEM_ACTIVE_COMP_ARC_VAL_LIGHT = "elem_active_comp_arc_val_light"
    private const val KEY_ELEM_ACTIVE_COMP_ARC_HUE_DARK = "elem_active_comp_arc_hue_dark"
    private const val KEY_ELEM_ACTIVE_COMP_ARC_SAT_DARK = "elem_active_comp_arc_sat_dark"
    private const val KEY_ELEM_ACTIVE_COMP_ARC_VAL_DARK = "elem_active_comp_arc_val_dark"
    private const val KEY_ELEM_ACTIVE_COMP_ARC_USE_CUSTOM_LIGHT = "elem_active_comp_arc_use_custom_light"
    private const val KEY_ELEM_ACTIVE_COMP_ARC_USE_CUSTOM_DARK = "elem_active_comp_arc_use_custom_dark"
    private const val KEY_ELEM_ACTIVE_COMP_ARC_CUSTOM_COLOR_LIGHT = "elem_active_comp_arc_custom_color_light"
    private const val KEY_ELEM_ACTIVE_COMP_ARC_CUSTOM_COLOR_DARK = "elem_active_comp_arc_custom_color_dark"

    private const val KEY_ELEM_INACTIVE_COMP_ARC_MODE_LIGHT = "elem_inactive_comp_arc_mode_light"
    private const val KEY_ELEM_INACTIVE_COMP_ARC_MODE_DARK = "elem_inactive_comp_arc_mode_dark"
    private const val KEY_ELEM_INACTIVE_COMP_ARC_HUE_LIGHT = "elem_inactive_comp_arc_hue_light"
    private const val KEY_ELEM_INACTIVE_COMP_ARC_SAT_LIGHT = "elem_inactive_comp_arc_sat_light"
    private const val KEY_ELEM_INACTIVE_COMP_ARC_VAL_LIGHT = "elem_inactive_comp_arc_val_light"
    private const val KEY_ELEM_INACTIVE_COMP_ARC_HUE_DARK = "elem_inactive_comp_arc_hue_dark"
    private const val KEY_ELEM_INACTIVE_COMP_ARC_SAT_DARK = "elem_inactive_comp_arc_sat_dark"
    private const val KEY_ELEM_INACTIVE_COMP_ARC_VAL_DARK = "elem_inactive_comp_arc_val_dark"
    private const val KEY_ELEM_INACTIVE_COMP_ARC_USE_CUSTOM_LIGHT = "elem_inactive_comp_arc_use_custom_light"
    private const val KEY_ELEM_INACTIVE_COMP_ARC_USE_CUSTOM_DARK = "elem_inactive_comp_arc_use_custom_dark"
    private const val KEY_ELEM_INACTIVE_COMP_ARC_CUSTOM_COLOR_LIGHT = "elem_inactive_comp_arc_custom_color_light"
    private const val KEY_ELEM_INACTIVE_COMP_ARC_CUSTOM_COLOR_DARK = "elem_inactive_comp_arc_custom_color_dark"

    private const val KEY_ELEM_COMP_ARC_TRACK_MODE_LIGHT = "elem_comp_arc_track_mode_light"
    private const val KEY_ELEM_COMP_ARC_TRACK_MODE_DARK = "elem_comp_arc_track_mode_dark"
    private const val KEY_ELEM_COMP_ARC_TRACK_HUE_LIGHT = "elem_comp_arc_track_hue_light"
    private const val KEY_ELEM_COMP_ARC_TRACK_SAT_LIGHT = "elem_comp_arc_track_sat_light"
    private const val KEY_ELEM_COMP_ARC_TRACK_VAL_LIGHT = "elem_comp_arc_track_val_light"
    private const val KEY_ELEM_COMP_ARC_TRACK_HUE_DARK = "elem_comp_arc_track_hue_dark"
    private const val KEY_ELEM_COMP_ARC_TRACK_SAT_DARK = "elem_comp_arc_track_sat_dark"
    private const val KEY_ELEM_COMP_ARC_TRACK_VAL_DARK = "elem_comp_arc_track_val_dark"
    private const val KEY_ELEM_COMP_ARC_TRACK_USE_CUSTOM_LIGHT = "elem_comp_arc_track_use_custom_light"
    private const val KEY_ELEM_COMP_ARC_TRACK_USE_CUSTOM_DARK = "elem_comp_arc_track_use_custom_dark"
    private const val KEY_ELEM_COMP_ARC_TRACK_CUSTOM_COLOR_LIGHT = "elem_comp_arc_track_custom_color_light"
    private const val KEY_ELEM_COMP_ARC_TRACK_CUSTOM_COLOR_DARK = "elem_comp_arc_track_custom_color_dark"

    private const val KEY_ELEM_HEADER_INDICATORS_MODE_LIGHT = "elem_header_indicators_mode_light"
    private const val KEY_ELEM_HEADER_INDICATORS_MODE_DARK = "elem_header_indicators_mode_dark"
    private const val KEY_ELEM_HEADER_INDICATORS_HUE_LIGHT = "elem_header_indicators_hue_light"
    private const val KEY_ELEM_HEADER_INDICATORS_SAT_LIGHT = "elem_header_indicators_sat_light"
    private const val KEY_ELEM_HEADER_INDICATORS_VAL_LIGHT = "elem_header_indicators_val_light"
    private const val KEY_ELEM_HEADER_INDICATORS_HUE_DARK = "elem_header_indicators_hue_dark"
    private const val KEY_ELEM_HEADER_INDICATORS_SAT_DARK = "elem_header_indicators_sat_dark"
    private const val KEY_ELEM_HEADER_INDICATORS_VAL_DARK = "elem_header_indicators_val_dark"
    private const val KEY_ELEM_HEADER_INDICATORS_USE_CUSTOM_LIGHT = "elem_header_indicators_use_custom_light"
    private const val KEY_ELEM_HEADER_INDICATORS_USE_CUSTOM_DARK = "elem_header_indicators_use_custom_dark"
    private const val KEY_ELEM_HEADER_INDICATORS_CUSTOM_COLOR_LIGHT = "elem_header_indicators_custom_color_light"
    private const val KEY_ELEM_HEADER_INDICATORS_CUSTOM_COLOR_DARK = "elem_header_indicators_custom_color_dark"
    private const val KEY_QS_BACKGROUND_COLOR = "qs_background_color"
    private const val KEY_QS_PANEL_BACKGROUND_COLOR = "qs_panel_background_color"
    private const val KEY_QS_BACKGROUND_CORNER = "qs_background_corner"
    private const val KEY_SHOW_QS_TILE_GRADIENT = "show_qs_tile_gradient"
    private const val KEY_QS_TILE_LABEL_FONT_SIZE = "qs_tile_label_font_size"
    private const val KEY_QS_TILE_SUBTITLE_FONT_SIZE = "qs_tile_subtitle_font_size"
    private const val KEY_HIDE_DATE_IN_EXPANDED = "hide_date_in_expanded"
    private const val KEY_DISABLE_LABELS_IN_EXPANDED = "disable_labels_in_expanded"
    private const val KEY_PINNED_FEATURES = "pinned_features"
    private const val KEY_HIDDEN_FEATURES = "hidden_features"
    private const val KEY_WAVY_THICKNESS = "wavy_thickness"
    private const val KEY_WAVY_WOBBLINESS = "wavy_wobbliness"
    private const val KEY_WAVY_WAVELENGTH = "wavy_wavelength"
    private const val KEY_WAVY_THUMB_RADIUS = "wavy_thumb_radius"
    private const val KEY_WAVY_THUMB_HEIGHT = "wavy_thumb_height"
    private const val KEY_WAVY_THUMB_LENGTH = "wavy_thumb_length"
    private const val KEY_WAVY_SPEED = "wavy_speed"
    private const val KEY_SLIDER_INACTIVE_TRACK_THICKNESS = "slider_inactive_track_thickness"
    private const val KEY_SLIDER_CORNER_RADIUS = "slider_corner_radius"
    private const val KEY_SLIDER_SYNC_ALL = "slider_sync_all"
    private const val KEY_BRIGHTNESS_SLIDER_STYLE = "brightness_slider_style"
    private const val KEY_VOLUME_SLIDER_STYLE = "volume_slider_style"
    private const val KEY_MEDIA_SLIDER_STYLE = "media_slider_style"
    private const val KEY_A12_INACTIVE_THICKNESS = "a12_inactive_thickness"
    private const val KEY_A12_CORNER_RADIUS = "a12_corner_radius"
    private const val KEY_WAVY_INACTIVE_THICKNESS = "wavy_inactive_thickness"
    private const val KEY_WAVY_CORNER_RADIUS = "wavy_corner_radius"
    private const val KEY_STRAIGHT_THICKNESS = "straight_thickness"
    private const val KEY_STRAIGHT_INACTIVE_THICKNESS = "straight_inactive_thickness"
    private const val KEY_STRAIGHT_CORNER_RADIUS = "straight_corner_radius"
    private const val KEY_STRAIGHT_THUMB_RADIUS = "straight_thumb_radius"
    private const val KEY_STRAIGHT_THUMB_HEIGHT = "straight_thumb_height"
    private const val KEY_STRAIGHT_THUMB_LENGTH = "straight_thumb_length"
    private const val KEY_M3_TRACK_HEIGHT = "m3_track_height"
    private const val KEY_M3_INACTIVE_TRACK_HEIGHT = "m3_inactive_track_height"
    private const val KEY_M3_OUTER_CORNER_RADIUS = "m3_outer_corner_radius"
    private const val KEY_M3_INNER_CORNER_RADIUS = "m3_inner_corner_radius"
    private const val KEY_M3_THUMB_WIDTH = "m3_thumb_width"
    private const val KEY_M3_THUMB_HEIGHT = "m3_thumb_height"
    private const val KEY_M3_THUMB_GAP = "m3_thumb_gap"
    private const val KEY_M3_SHOW_STOP_INDICATOR = "m3_show_stop_indicator"
    private const val KEY_PANEL_GLOBAL_CORNER_ENABLED = "panel_global_corner_enabled"
    private const val KEY_PANEL_OUTER_CORNER = "panel_outer_corner"
    private const val KEY_PANEL_INNER_CORNER = "panel_inner_corner"
    private const val KEY_PANEL_SIDE_PADDING = "panel_side_padding"
    private const val KEY_REMOVE_NOTIFICATION_SPACING = "remove_notification_spacing"
    private const val KEY_ENABLE_LEGACY_TILE_SHAPES = "enable_legacy_tile_shapes"

    private val _panelGlobalCornerEnabled = MutableStateFlow(false)
    val panelGlobalCornerEnabled: StateFlow<Boolean> = _panelGlobalCornerEnabled.asStateFlow()

    private val _enableLegacyTileShapes = MutableStateFlow(false)
    val enableLegacyTileShapes: StateFlow<Boolean> = _enableLegacyTileShapes.asStateFlow()

    private val _panelOuterCorner = MutableStateFlow(20.0f)
    val panelOuterCorner: StateFlow<Float> = _panelOuterCorner.asStateFlow()

    private val _panelInnerCorner = MutableStateFlow(5.0f)
    val panelInnerCorner: StateFlow<Float> = _panelInnerCorner.asStateFlow()

    private val _panelSidePadding = MutableStateFlow(12.0f)
    val panelSidePadding: StateFlow<Float> = _panelSidePadding.asStateFlow()

    private val _removeNotificationSpacing = MutableStateFlow(false)
    val removeNotificationSpacing: StateFlow<Boolean> = _removeNotificationSpacing.asStateFlow()

    private val _qsBackgroundCorner = MutableStateFlow(20.0f)
    val qsBackgroundCorner: StateFlow<Float> = _qsBackgroundCorner.asStateFlow()

    private val _qsBackgroundColor = MutableStateFlow<Int?>(null)
    val qsBackgroundColor: StateFlow<Int?> = _qsBackgroundColor.asStateFlow()

    private val _qsPanelBackgroundColor = MutableStateFlow<Int?>(null)
    val qsPanelBackgroundColor: StateFlow<Int?> = _qsPanelBackgroundColor.asStateFlow()

    private val _surfaceBgColorTertiary = MutableStateFlow(false)
    val surfaceBgColorTertiary: StateFlow<Boolean> = _surfaceBgColorTertiary.asStateFlow()

    private val _panelContainerColorTertiary = MutableStateFlow(false)
    val panelContainerColorTertiary: StateFlow<Boolean> = _panelContainerColorTertiary.asStateFlow()

    private val _notifContainerColorTertiary = MutableStateFlow(false)
    val notifContainerColorTertiary: StateFlow<Boolean> = _notifContainerColorTertiary.asStateFlow()

    private val _headerGradientColorTertiary = MutableStateFlow(false)
    val headerGradientColorTertiary: StateFlow<Boolean> = _headerGradientColorTertiary.asStateFlow()

    private val _qsTilesColorTertiary = MutableStateFlow(false)
    val qsTilesColorTertiary: StateFlow<Boolean> = _qsTilesColorTertiary.asStateFlow()

    private val _inactiveTilesColorTertiary = MutableStateFlow(false)
    val inactiveTilesColorTertiary: StateFlow<Boolean> = _inactiveTilesColorTertiary.asStateFlow()

    private val _inactiveTilesColorPrimary = MutableStateFlow(false)
    val inactiveTilesColorPrimary: StateFlow<Boolean> = _inactiveTilesColorPrimary.asStateFlow()

    private val _slidersColorTertiary = MutableStateFlow(false)
    val slidersColorTertiary: StateFlow<Boolean> = _slidersColorTertiary.asStateFlow()

    private val _miscElementsColorTertiary = MutableStateFlow(false)
    val miscElementsColorTertiary: StateFlow<Boolean> = _miscElementsColorTertiary.asStateFlow()

    private val _clearAllColorTertiary = MutableStateFlow(false)
    val clearAllColorTertiary: StateFlow<Boolean> = _clearAllColorTertiary.asStateFlow()

    // Surface Bg HSB
    private val _surfaceBgHue = MutableStateFlow(0f)
    val surfaceBgHue: StateFlow<Float> = _surfaceBgHue.asStateFlow()
    private val _surfaceBgSat = MutableStateFlow(1f)
    val surfaceBgSat: StateFlow<Float> = _surfaceBgSat.asStateFlow()
    private val _surfaceBgVal = MutableStateFlow(1f)
    val surfaceBgVal: StateFlow<Float> = _surfaceBgVal.asStateFlow()

    // Panel Container HSB
    private val _panelContainerHue = MutableStateFlow(0f)
    val panelContainerHue: StateFlow<Float> = _panelContainerHue.asStateFlow()
    private val _panelContainerSat = MutableStateFlow(1f)
    val panelContainerSat: StateFlow<Float> = _panelContainerSat.asStateFlow()
    private val _panelContainerVal = MutableStateFlow(1f)
    val panelContainerVal: StateFlow<Float> = _panelContainerVal.asStateFlow()

    // Header Gradient HSB
    private val _headerGradientHue = MutableStateFlow(0f)
    val headerGradientHue: StateFlow<Float> = _headerGradientHue.asStateFlow()
    private val _headerGradientSat = MutableStateFlow(1f)
    val headerGradientSat: StateFlow<Float> = _headerGradientSat.asStateFlow()
    private val _headerGradientVal = MutableStateFlow(1f)
    val headerGradientVal: StateFlow<Float> = _headerGradientVal.asStateFlow()

    // QS Tiles HSB
    private val _qsTilesHue = MutableStateFlow(0f)
    val qsTilesHue: StateFlow<Float> = _qsTilesHue.asStateFlow()
    private val _qsTilesSat = MutableStateFlow(1f)
    val qsTilesSat: StateFlow<Float> = _qsTilesSat.asStateFlow()
    private val _qsTilesVal = MutableStateFlow(1f)
    val qsTilesVal: StateFlow<Float> = _qsTilesVal.asStateFlow()

    // Inactive Tiles HSB
    private val _inactiveTilesHue = MutableStateFlow(0f)
    val inactiveTilesHue: StateFlow<Float> = _inactiveTilesHue.asStateFlow()
    private val _inactiveTilesSat = MutableStateFlow(1f)
    val inactiveTilesSat: StateFlow<Float> = _inactiveTilesSat.asStateFlow()
    private val _inactiveTilesVal = MutableStateFlow(1f)
    val inactiveTilesVal: StateFlow<Float> = _inactiveTilesVal.asStateFlow()

    // Sliders HSB
    private val _slidersHue = MutableStateFlow(0f)
    val slidersHue: StateFlow<Float> = _slidersHue.asStateFlow()
    private val _slidersSat = MutableStateFlow(1f)
    val slidersSat: StateFlow<Float> = _slidersSat.asStateFlow()
    private val _slidersVal = MutableStateFlow(1f)
    val slidersVal: StateFlow<Float> = _slidersVal.asStateFlow()

    // Misc Elements HSB
    private val _miscElementsHue = MutableStateFlow(0f)
    val miscElementsHue: StateFlow<Float> = _miscElementsHue.asStateFlow()
    private val _miscElementsSat = MutableStateFlow(1f)
    val miscElementsSat: StateFlow<Float> = _miscElementsSat.asStateFlow()
    private val _miscElementsVal = MutableStateFlow(1f)
    val miscElementsVal: StateFlow<Float> = _miscElementsVal.asStateFlow()

    // Clear All HSB
    private val _clearAllHue = MutableStateFlow(0f)
    val clearAllHue: StateFlow<Float> = _clearAllHue.asStateFlow()
    private val _clearAllSat = MutableStateFlow(1f)
    val clearAllSat: StateFlow<Float> = _clearAllSat.asStateFlow()
    private val _clearAllVal = MutableStateFlow(1f)
    val clearAllVal: StateFlow<Float> = _clearAllVal.asStateFlow()

    private val _disableMonetNotifText = MutableStateFlow(false)
    val disableMonetNotifText: StateFlow<Boolean> = _disableMonetNotifText.asStateFlow()

    // Per-mode state flows: Light Mode
    private val _surfaceBgColorTertiaryLight = MutableStateFlow(false)
    val surfaceBgColorTertiaryLight: StateFlow<Boolean> = _surfaceBgColorTertiaryLight.asStateFlow()
    private val _panelContainerColorTertiaryLight = MutableStateFlow(false)
    val panelContainerColorTertiaryLight: StateFlow<Boolean> = _panelContainerColorTertiaryLight.asStateFlow()
    private val _headerGradientColorTertiaryLight = MutableStateFlow(false)
    val headerGradientColorTertiaryLight: StateFlow<Boolean> = _headerGradientColorTertiaryLight.asStateFlow()
    private val _qsTilesColorTertiaryLight = MutableStateFlow(false)
    val qsTilesColorTertiaryLight: StateFlow<Boolean> = _qsTilesColorTertiaryLight.asStateFlow()
    private val _inactiveTilesColorTertiaryLight = MutableStateFlow(false)
    val inactiveTilesColorTertiaryLight: StateFlow<Boolean> = _inactiveTilesColorTertiaryLight.asStateFlow()
    private val _inactiveTilesColorPrimaryLight = MutableStateFlow(false)
    val inactiveTilesColorPrimaryLight: StateFlow<Boolean> = _inactiveTilesColorPrimaryLight.asStateFlow()
    private val _slidersColorTertiaryLight = MutableStateFlow(false)
    val slidersColorTertiaryLight: StateFlow<Boolean> = _slidersColorTertiaryLight.asStateFlow()
    private val _miscElementsColorTertiaryLight = MutableStateFlow(false)
    val miscElementsColorTertiaryLight: StateFlow<Boolean> = _miscElementsColorTertiaryLight.asStateFlow()
    private val _clearAllColorTertiaryLight = MutableStateFlow(false)
    val clearAllColorTertiaryLight: StateFlow<Boolean> = _clearAllColorTertiaryLight.asStateFlow()

    private val _surfaceBgHueLight = MutableStateFlow(0f)
    val surfaceBgHueLight: StateFlow<Float> = _surfaceBgHueLight.asStateFlow()
    private val _surfaceBgSatLight = MutableStateFlow(1f)
    val surfaceBgSatLight: StateFlow<Float> = _surfaceBgSatLight.asStateFlow()
    private val _surfaceBgValLight = MutableStateFlow(1f)
    val surfaceBgValLight: StateFlow<Float> = _surfaceBgValLight.asStateFlow()

    private val _panelContainerHueLight = MutableStateFlow(0f)
    val panelContainerHueLight: StateFlow<Float> = _panelContainerHueLight.asStateFlow()
    private val _panelContainerSatLight = MutableStateFlow(1f)
    val panelContainerSatLight: StateFlow<Float> = _panelContainerSatLight.asStateFlow()
    private val _panelContainerValLight = MutableStateFlow(1f)
    val panelContainerValLight: StateFlow<Float> = _panelContainerValLight.asStateFlow()

    private val _headerGradientHueLight = MutableStateFlow(0f)
    val headerGradientHueLight: StateFlow<Float> = _headerGradientHueLight.asStateFlow()
    private val _headerGradientSatLight = MutableStateFlow(1f)
    val headerGradientSatLight: StateFlow<Float> = _headerGradientSatLight.asStateFlow()
    private val _headerGradientValLight = MutableStateFlow(1f)
    val headerGradientValLight: StateFlow<Float> = _headerGradientValLight.asStateFlow()

    private val _qsTilesHueLight = MutableStateFlow(0f)
    val qsTilesHueLight: StateFlow<Float> = _qsTilesHueLight.asStateFlow()
    private val _qsTilesSatLight = MutableStateFlow(1f)
    val qsTilesSatLight: StateFlow<Float> = _qsTilesSatLight.asStateFlow()
    private val _qsTilesValLight = MutableStateFlow(1f)
    val qsTilesValLight: StateFlow<Float> = _qsTilesValLight.asStateFlow()

    private val _inactiveTilesHueLight = MutableStateFlow(0f)
    val inactiveTilesHueLight: StateFlow<Float> = _inactiveTilesHueLight.asStateFlow()
    private val _inactiveTilesSatLight = MutableStateFlow(1f)
    val inactiveTilesSatLight: StateFlow<Float> = _inactiveTilesSatLight.asStateFlow()
    private val _inactiveTilesValLight = MutableStateFlow(1f)
    val inactiveTilesValLight: StateFlow<Float> = _inactiveTilesValLight.asStateFlow()

    private val _slidersHueLight = MutableStateFlow(0f)
    val slidersHueLight: StateFlow<Float> = _slidersHueLight.asStateFlow()
    private val _slidersSatLight = MutableStateFlow(1f)
    val slidersSatLight: StateFlow<Float> = _slidersSatLight.asStateFlow()
    private val _slidersValLight = MutableStateFlow(1f)
    val slidersValLight: StateFlow<Float> = _slidersValLight.asStateFlow()

    private val _miscElementsHueLight = MutableStateFlow(0f)
    val miscElementsHueLight: StateFlow<Float> = _miscElementsHueLight.asStateFlow()
    private val _miscElementsSatLight = MutableStateFlow(1f)
    val miscElementsSatLight: StateFlow<Float> = _miscElementsSatLight.asStateFlow()
    private val _miscElementsValLight = MutableStateFlow(1f)
    val miscElementsValLight: StateFlow<Float> = _miscElementsValLight.asStateFlow()

    private val _clearAllHueLight = MutableStateFlow(0f)
    val clearAllHueLight: StateFlow<Float> = _clearAllHueLight.asStateFlow()
    private val _clearAllSatLight = MutableStateFlow(1f)
    val clearAllSatLight: StateFlow<Float> = _clearAllSatLight.asStateFlow()
    private val _clearAllValLight = MutableStateFlow(1f)
    val clearAllValLight: StateFlow<Float> = _clearAllValLight.asStateFlow()

    // Per-mode state flows: Dark Mode
    private val _surfaceBgColorTertiaryDark = MutableStateFlow(false)
    val surfaceBgColorTertiaryDark: StateFlow<Boolean> = _surfaceBgColorTertiaryDark.asStateFlow()
    private val _panelContainerColorTertiaryDark = MutableStateFlow(false)
    val panelContainerColorTertiaryDark: StateFlow<Boolean> = _panelContainerColorTertiaryDark.asStateFlow()
    private val _headerGradientColorTertiaryDark = MutableStateFlow(false)
    val headerGradientColorTertiaryDark: StateFlow<Boolean> = _headerGradientColorTertiaryDark.asStateFlow()
    private val _qsTilesColorTertiaryDark = MutableStateFlow(false)
    val qsTilesColorTertiaryDark: StateFlow<Boolean> = _qsTilesColorTertiaryDark.asStateFlow()
    private val _inactiveTilesColorTertiaryDark = MutableStateFlow(false)
    val inactiveTilesColorTertiaryDark: StateFlow<Boolean> = _inactiveTilesColorTertiaryDark.asStateFlow()
    private val _inactiveTilesColorPrimaryDark = MutableStateFlow(false)
    val inactiveTilesColorPrimaryDark: StateFlow<Boolean> = _inactiveTilesColorPrimaryDark.asStateFlow()
    private val _slidersColorTertiaryDark = MutableStateFlow(false)
    val slidersColorTertiaryDark: StateFlow<Boolean> = _slidersColorTertiaryDark.asStateFlow()
    private val _miscElementsColorTertiaryDark = MutableStateFlow(false)
    val miscElementsColorTertiaryDark: StateFlow<Boolean> = _miscElementsColorTertiaryDark.asStateFlow()
    private val _clearAllColorTertiaryDark = MutableStateFlow(false)
    val clearAllColorTertiaryDark: StateFlow<Boolean> = _clearAllColorTertiaryDark.asStateFlow()

    private val _surfaceBgHueDark = MutableStateFlow(0f)
    val surfaceBgHueDark: StateFlow<Float> = _surfaceBgHueDark.asStateFlow()
    private val _surfaceBgSatDark = MutableStateFlow(1f)
    val surfaceBgSatDark: StateFlow<Float> = _surfaceBgSatDark.asStateFlow()
    private val _surfaceBgValDark = MutableStateFlow(1f)
    val surfaceBgValDark: StateFlow<Float> = _surfaceBgValDark.asStateFlow()

    private val _panelContainerHueDark = MutableStateFlow(0f)
    val panelContainerHueDark: StateFlow<Float> = _panelContainerHueDark.asStateFlow()
    private val _panelContainerSatDark = MutableStateFlow(1f)
    val panelContainerSatDark: StateFlow<Float> = _panelContainerSatDark.asStateFlow()
    private val _panelContainerValDark = MutableStateFlow(1f)
    val panelContainerValDark: StateFlow<Float> = _panelContainerValDark.asStateFlow()

    private val _headerGradientHueDark = MutableStateFlow(0f)
    val headerGradientHueDark: StateFlow<Float> = _headerGradientHueDark.asStateFlow()
    private val _headerGradientSatDark = MutableStateFlow(1f)
    val headerGradientSatDark: StateFlow<Float> = _headerGradientSatDark.asStateFlow()
    private val _headerGradientValDark = MutableStateFlow(1f)
    val headerGradientValDark: StateFlow<Float> = _headerGradientValDark.asStateFlow()

    private val _qsTilesHueDark = MutableStateFlow(0f)
    val qsTilesHueDark: StateFlow<Float> = _qsTilesHueDark.asStateFlow()
    private val _qsTilesSatDark = MutableStateFlow(1f)
    val qsTilesSatDark: StateFlow<Float> = _qsTilesSatDark.asStateFlow()
    private val _qsTilesValDark = MutableStateFlow(1f)
    val qsTilesValDark: StateFlow<Float> = _qsTilesValDark.asStateFlow()

    private val _inactiveTilesHueDark = MutableStateFlow(0f)
    val inactiveTilesHueDark: StateFlow<Float> = _inactiveTilesHueDark.asStateFlow()
    private val _inactiveTilesSatDark = MutableStateFlow(1f)
    val inactiveTilesSatDark: StateFlow<Float> = _inactiveTilesSatDark.asStateFlow()
    private val _inactiveTilesValDark = MutableStateFlow(1f)
    val inactiveTilesValDark: StateFlow<Float> = _inactiveTilesValDark.asStateFlow()

    private val _slidersHueDark = MutableStateFlow(0f)
    val slidersHueDark: StateFlow<Float> = _slidersHueDark.asStateFlow()
    private val _slidersSatDark = MutableStateFlow(1f)
    val slidersSatDark: StateFlow<Float> = _slidersSatDark.asStateFlow()
    private val _slidersValDark = MutableStateFlow(1f)
    val slidersValDark: StateFlow<Float> = _slidersValDark.asStateFlow()

    private val _miscElementsHueDark = MutableStateFlow(0f)
    val miscElementsHueDark: StateFlow<Float> = _miscElementsHueDark.asStateFlow()
    private val _miscElementsSatDark = MutableStateFlow(1f)
    val miscElementsSatDark: StateFlow<Float> = _miscElementsSatDark.asStateFlow()
    private val _miscElementsValDark = MutableStateFlow(1f)
    val miscElementsValDark: StateFlow<Float> = _miscElementsValDark.asStateFlow()

    private val _clearAllHueDark = MutableStateFlow(0f)
    val clearAllHueDark: StateFlow<Float> = _clearAllHueDark.asStateFlow()
    private val _clearAllSatDark = MutableStateFlow(1f)
    val clearAllSatDark: StateFlow<Float> = _clearAllSatDark.asStateFlow()
    private val _clearAllValDark = MutableStateFlow(1f)
    val clearAllValDark: StateFlow<Float> = _clearAllValDark.asStateFlow()

    // Light Mode Custom Color StateFlows
    private val _surfaceBgUseCustomLight = MutableStateFlow(false)
    val surfaceBgUseCustomLight: StateFlow<Boolean> = _surfaceBgUseCustomLight.asStateFlow()
    private val _surfaceBgCustomColorLight = MutableStateFlow(0xFFECECEC.toInt())
    val surfaceBgCustomColorLight: StateFlow<Int> = _surfaceBgCustomColorLight.asStateFlow()

    private val _panelContainerUseCustomLight = MutableStateFlow(false)
    val panelContainerUseCustomLight: StateFlow<Boolean> = _panelContainerUseCustomLight.asStateFlow()
    private val _panelContainerCustomColorLight = MutableStateFlow(0xFF673AB7.toInt())
    val panelContainerCustomColorLight: StateFlow<Int> = _panelContainerCustomColorLight.asStateFlow()

    private val _headerGradientUseCustomLight = MutableStateFlow(false)
    val headerGradientUseCustomLight: StateFlow<Boolean> = _headerGradientUseCustomLight.asStateFlow()
    private val _headerGradientCustomColorLight = MutableStateFlow(0xFF673AB7.toInt())
    val headerGradientCustomColorLight: StateFlow<Int> = _headerGradientCustomColorLight.asStateFlow()

    private val _qsTilesUseCustomLight = MutableStateFlow(false)
    val qsTilesUseCustomLight: StateFlow<Boolean> = _qsTilesUseCustomLight.asStateFlow()
    private val _qsTilesCustomColorLight = MutableStateFlow(0xFF673AB7.toInt())
    val qsTilesCustomColorLight: StateFlow<Int> = _qsTilesCustomColorLight.asStateFlow()

    private val _inactiveTilesUseCustomLight = MutableStateFlow(false)
    val inactiveTilesUseCustomLight: StateFlow<Boolean> = _inactiveTilesUseCustomLight.asStateFlow()
    private val _inactiveTilesCustomColorLight = MutableStateFlow(0xFFE0E0E0.toInt())
    val inactiveTilesCustomColorLight: StateFlow<Int> = _inactiveTilesCustomColorLight.asStateFlow()

    private val _slidersUseCustomLight = MutableStateFlow(false)
    val slidersUseCustomLight: StateFlow<Boolean> = _slidersUseCustomLight.asStateFlow()
    private val _slidersCustomColorLight = MutableStateFlow(0xFF673AB7.toInt())
    val slidersCustomColorLight: StateFlow<Int> = _slidersCustomColorLight.asStateFlow()

    private val _miscElementsUseCustomLight = MutableStateFlow(false)
    val miscElementsUseCustomLight: StateFlow<Boolean> = _miscElementsUseCustomLight.asStateFlow()
    private val _miscElementsCustomColorLight = MutableStateFlow(0xFF673AB7.toInt())
    val miscElementsCustomColorLight: StateFlow<Int> = _miscElementsCustomColorLight.asStateFlow()

    private val _clearAllUseCustomLight = MutableStateFlow(false)
    val clearAllUseCustomLight: StateFlow<Boolean> = _clearAllUseCustomLight.asStateFlow()
    private val _clearAllCustomColorLight = MutableStateFlow(0xFF673AB7.toInt())
    val clearAllCustomColorLight: StateFlow<Int> = _clearAllCustomColorLight.asStateFlow()

    // Dark Mode Custom Color StateFlows
    private val _surfaceBgUseCustomDark = MutableStateFlow(false)
    val surfaceBgUseCustomDark: StateFlow<Boolean> = _surfaceBgUseCustomDark.asStateFlow()
    private val _surfaceBgCustomColorDark = MutableStateFlow(0xFF121212.toInt())
    val surfaceBgCustomColorDark: StateFlow<Int> = _surfaceBgCustomColorDark.asStateFlow()

    private val _panelContainerUseCustomDark = MutableStateFlow(false)
    val panelContainerUseCustomDark: StateFlow<Boolean> = _panelContainerUseCustomDark.asStateFlow()
    private val _panelContainerCustomColorDark = MutableStateFlow(0xFF673AB7.toInt())
    val panelContainerCustomColorDark: StateFlow<Int> = _panelContainerCustomColorDark.asStateFlow()

    private val _headerGradientUseCustomDark = MutableStateFlow(false)
    val headerGradientUseCustomDark: StateFlow<Boolean> = _headerGradientUseCustomDark.asStateFlow()
    private val _headerGradientCustomColorDark = MutableStateFlow(0xFF673AB7.toInt())
    val headerGradientCustomColorDark: StateFlow<Int> = _headerGradientCustomColorDark.asStateFlow()

    private val _qsTilesUseCustomDark = MutableStateFlow(false)
    val qsTilesUseCustomDark: StateFlow<Boolean> = _qsTilesUseCustomDark.asStateFlow()
    private val _qsTilesCustomColorDark = MutableStateFlow(0xFF673AB7.toInt())
    val qsTilesCustomColorDark: StateFlow<Int> = _qsTilesCustomColorDark.asStateFlow()

    private val _inactiveTilesUseCustomDark = MutableStateFlow(false)
    val inactiveTilesUseCustomDark: StateFlow<Boolean> = _inactiveTilesUseCustomDark.asStateFlow()
    private val _inactiveTilesCustomColorDark = MutableStateFlow(0xFF404040.toInt())
    val inactiveTilesCustomColorDark: StateFlow<Int> = _inactiveTilesCustomColorDark.asStateFlow()

    private val _slidersUseCustomDark = MutableStateFlow(false)
    val slidersUseCustomDark: StateFlow<Boolean> = _slidersUseCustomDark.asStateFlow()
    private val _slidersCustomColorDark = MutableStateFlow(0xFF673AB7.toInt())
    val slidersCustomColorDark: StateFlow<Int> = _slidersCustomColorDark.asStateFlow()

    private val _miscElementsUseCustomDark = MutableStateFlow(false)
    val miscElementsUseCustomDark: StateFlow<Boolean> = _miscElementsUseCustomDark.asStateFlow()
    private val _miscElementsCustomColorDark = MutableStateFlow(0xFF673AB7.toInt())
    val miscElementsCustomColorDark: StateFlow<Int> = _miscElementsCustomColorDark.asStateFlow()

    private val _clearAllUseCustomDark = MutableStateFlow(false)
    val clearAllUseCustomDark: StateFlow<Boolean> = _clearAllUseCustomDark.asStateFlow()
    private val _clearAllCustomColorDark = MutableStateFlow(0xFF673AB7.toInt())
    val clearAllCustomColorDark: StateFlow<Int> = _clearAllCustomColorDark.asStateFlow()

    // Unified Per-Element Color Mode StateFlows (Light & Dark)
    private val _surfaceBgColorModeLight = MutableStateFlow(ComplicationArcMonetMode.DEFAULT)
    val surfaceBgColorModeLight: StateFlow<ComplicationArcMonetMode> = _surfaceBgColorModeLight.asStateFlow()
    private val _surfaceBgColorModeDark = MutableStateFlow(ComplicationArcMonetMode.DEFAULT)
    val surfaceBgColorModeDark: StateFlow<ComplicationArcMonetMode> = _surfaceBgColorModeDark.asStateFlow()

    private val _panelContainerColorModeLight = MutableStateFlow(ComplicationArcMonetMode.DEFAULT)
    val panelContainerColorModeLight: StateFlow<ComplicationArcMonetMode> = _panelContainerColorModeLight.asStateFlow()
    private val _panelContainerColorModeDark = MutableStateFlow(ComplicationArcMonetMode.DEFAULT)
    val panelContainerColorModeDark: StateFlow<ComplicationArcMonetMode> = _panelContainerColorModeDark.asStateFlow()

    private val _headerGradientColorModeLight = MutableStateFlow(ComplicationArcMonetMode.PRIMARY)
    val headerGradientColorModeLight: StateFlow<ComplicationArcMonetMode> = _headerGradientColorModeLight.asStateFlow()
    private val _headerGradientColorModeDark = MutableStateFlow(ComplicationArcMonetMode.PRIMARY)
    val headerGradientColorModeDark: StateFlow<ComplicationArcMonetMode> = _headerGradientColorModeDark.asStateFlow()

    private val _qsTilesColorModeLight = MutableStateFlow(ComplicationArcMonetMode.PRIMARY)
    val qsTilesColorModeLight: StateFlow<ComplicationArcMonetMode> = _qsTilesColorModeLight.asStateFlow()
    private val _qsTilesColorModeDark = MutableStateFlow(ComplicationArcMonetMode.PRIMARY)
    val qsTilesColorModeDark: StateFlow<ComplicationArcMonetMode> = _qsTilesColorModeDark.asStateFlow()

    private val _inactiveTilesColorModeLight = MutableStateFlow(ComplicationArcMonetMode.DEFAULT)
    val inactiveTilesColorModeLight: StateFlow<ComplicationArcMonetMode> = _inactiveTilesColorModeLight.asStateFlow()
    private val _inactiveTilesColorModeDark = MutableStateFlow(ComplicationArcMonetMode.DEFAULT)
    val inactiveTilesColorModeDark: StateFlow<ComplicationArcMonetMode> = _inactiveTilesColorModeDark.asStateFlow()

    private val _slidersColorModeLight = MutableStateFlow(ComplicationArcMonetMode.PRIMARY)
    val slidersColorModeLight: StateFlow<ComplicationArcMonetMode> = _slidersColorModeLight.asStateFlow()
    private val _slidersColorModeDark = MutableStateFlow(ComplicationArcMonetMode.PRIMARY)
    val slidersColorModeDark: StateFlow<ComplicationArcMonetMode> = _slidersColorModeDark.asStateFlow()

    private val _miscElementsColorModeLight = MutableStateFlow(ComplicationArcMonetMode.PRIMARY)
    val miscElementsColorModeLight: StateFlow<ComplicationArcMonetMode> = _miscElementsColorModeLight.asStateFlow()
    private val _miscElementsColorModeDark = MutableStateFlow(ComplicationArcMonetMode.PRIMARY)
    val miscElementsColorModeDark: StateFlow<ComplicationArcMonetMode> = _miscElementsColorModeDark.asStateFlow()

    private val _clearAllColorModeLight = MutableStateFlow(ComplicationArcMonetMode.PRIMARY)
    val clearAllColorModeLight: StateFlow<ComplicationArcMonetMode> = _clearAllColorModeLight.asStateFlow()
    private val _clearAllColorModeDark = MutableStateFlow(ComplicationArcMonetMode.PRIMARY)
    val clearAllColorModeDark: StateFlow<ComplicationArcMonetMode> = _clearAllColorModeDark.asStateFlow()

    // Active Complication Arcs StateFlows (Light & Dark)
    private val _activeCompArcModeLight = MutableStateFlow(ComplicationArcMonetMode.DEFAULT)
    val activeCompArcModeLight: StateFlow<ComplicationArcMonetMode> = _activeCompArcModeLight.asStateFlow()
    private val _activeCompArcModeDark = MutableStateFlow(ComplicationArcMonetMode.DEFAULT)
    val activeCompArcModeDark: StateFlow<ComplicationArcMonetMode> = _activeCompArcModeDark.asStateFlow()
    private val _activeCompArcHueLight = MutableStateFlow(0f)
    val activeCompArcHueLight: StateFlow<Float> = _activeCompArcHueLight.asStateFlow()
    private val _activeCompArcSatLight = MutableStateFlow(1f)
    val activeCompArcSatLight: StateFlow<Float> = _activeCompArcSatLight.asStateFlow()
    private val _activeCompArcValLight = MutableStateFlow(1f)
    val activeCompArcValLight: StateFlow<Float> = _activeCompArcValLight.asStateFlow()
    private val _activeCompArcHueDark = MutableStateFlow(0f)
    val activeCompArcHueDark: StateFlow<Float> = _activeCompArcHueDark.asStateFlow()
    private val _activeCompArcSatDark = MutableStateFlow(1f)
    val activeCompArcSatDark: StateFlow<Float> = _activeCompArcSatDark.asStateFlow()
    private val _activeCompArcValDark = MutableStateFlow(1f)
    val activeCompArcValDark: StateFlow<Float> = _activeCompArcValDark.asStateFlow()
    private val _activeCompArcUseCustomLight = MutableStateFlow(false)
    val activeCompArcUseCustomLight: StateFlow<Boolean> = _activeCompArcUseCustomLight.asStateFlow()
    private val _activeCompArcUseCustomDark = MutableStateFlow(false)
    val activeCompArcUseCustomDark: StateFlow<Boolean> = _activeCompArcUseCustomDark.asStateFlow()
    private val _activeCompArcCustomColorLight = MutableStateFlow(0xFFFFFFFF.toInt())
    val activeCompArcCustomColorLight: StateFlow<Int> = _activeCompArcCustomColorLight.asStateFlow()
    private val _activeCompArcCustomColorDark = MutableStateFlow(0xFFFFFFFF.toInt())
    val activeCompArcCustomColorDark: StateFlow<Int> = _activeCompArcCustomColorDark.asStateFlow()

    // Inactive Complication Arcs StateFlows (Light & Dark)
    private val _inactiveCompArcModeLight = MutableStateFlow(ComplicationArcMonetMode.DEFAULT)
    val inactiveCompArcModeLight: StateFlow<ComplicationArcMonetMode> = _inactiveCompArcModeLight.asStateFlow()
    private val _inactiveCompArcModeDark = MutableStateFlow(ComplicationArcMonetMode.DEFAULT)
    val inactiveCompArcModeDark: StateFlow<ComplicationArcMonetMode> = _inactiveCompArcModeDark.asStateFlow()
    private val _inactiveCompArcHueLight = MutableStateFlow(0f)
    val inactiveCompArcHueLight: StateFlow<Float> = _inactiveCompArcHueLight.asStateFlow()
    private val _inactiveCompArcSatLight = MutableStateFlow(1f)
    val inactiveCompArcSatLight: StateFlow<Float> = _inactiveCompArcSatLight.asStateFlow()
    private val _inactiveCompArcValLight = MutableStateFlow(1f)
    val inactiveCompArcValLight: StateFlow<Float> = _inactiveCompArcValLight.asStateFlow()
    private val _inactiveCompArcHueDark = MutableStateFlow(0f)
    val inactiveCompArcHueDark: StateFlow<Float> = _inactiveCompArcHueDark.asStateFlow()
    private val _inactiveCompArcSatDark = MutableStateFlow(1f)
    val inactiveCompArcSatDark: StateFlow<Float> = _inactiveCompArcSatDark.asStateFlow()
    private val _inactiveCompArcValDark = MutableStateFlow(1f)
    val inactiveCompArcValDark: StateFlow<Float> = _inactiveCompArcValDark.asStateFlow()
    private val _inactiveCompArcUseCustomLight = MutableStateFlow(false)
    val inactiveCompArcUseCustomLight: StateFlow<Boolean> = _inactiveCompArcUseCustomLight.asStateFlow()
    private val _inactiveCompArcUseCustomDark = MutableStateFlow(false)
    val inactiveCompArcUseCustomDark: StateFlow<Boolean> = _inactiveCompArcUseCustomDark.asStateFlow()
    private val _inactiveCompArcCustomColorLight = MutableStateFlow(0xFF673AB7.toInt())
    val inactiveCompArcCustomColorLight: StateFlow<Int> = _inactiveCompArcCustomColorLight.asStateFlow()
    private val _inactiveCompArcCustomColorDark = MutableStateFlow(0xFF4EE3D0.toInt())
    val inactiveCompArcCustomColorDark: StateFlow<Int> = _inactiveCompArcCustomColorDark.asStateFlow()

    // Complication Arc Tracks StateFlows (Light & Dark)
    private val _compArcTrackModeLight = MutableStateFlow(ComplicationArcMonetMode.DEFAULT)
    val compArcTrackModeLight: StateFlow<ComplicationArcMonetMode> = _compArcTrackModeLight.asStateFlow()
    private val _compArcTrackModeDark = MutableStateFlow(ComplicationArcMonetMode.DEFAULT)
    val compArcTrackModeDark: StateFlow<ComplicationArcMonetMode> = _compArcTrackModeDark.asStateFlow()
    private val _compArcTrackHueLight = MutableStateFlow(0f)
    val compArcTrackHueLight: StateFlow<Float> = _compArcTrackHueLight.asStateFlow()
    private val _compArcTrackSatLight = MutableStateFlow(1f)
    val compArcTrackSatLight: StateFlow<Float> = _compArcTrackSatLight.asStateFlow()
    private val _compArcTrackValLight = MutableStateFlow(1f)
    val compArcTrackValLight: StateFlow<Float> = _compArcTrackValLight.asStateFlow()
    private val _compArcTrackHueDark = MutableStateFlow(0f)
    val compArcTrackHueDark: StateFlow<Float> = _compArcTrackHueDark.asStateFlow()
    private val _compArcTrackSatDark = MutableStateFlow(1f)
    val compArcTrackSatDark: StateFlow<Float> = _compArcTrackSatDark.asStateFlow()
    private val _compArcTrackValDark = MutableStateFlow(1f)
    val compArcTrackValDark: StateFlow<Float> = _compArcTrackValDark.asStateFlow()
    private val _compArcTrackUseCustomLight = MutableStateFlow(false)
    val compArcTrackUseCustomLight: StateFlow<Boolean> = _compArcTrackUseCustomLight.asStateFlow()
    private val _compArcTrackUseCustomDark = MutableStateFlow(false)
    val compArcTrackUseCustomDark: StateFlow<Boolean> = _compArcTrackUseCustomDark.asStateFlow()
    private val _compArcTrackCustomColorLight = MutableStateFlow(0xFFCBD5E1.toInt())
    val compArcTrackCustomColorLight: StateFlow<Int> = _compArcTrackCustomColorLight.asStateFlow()
    private val _compArcTrackCustomColorDark = MutableStateFlow(0xFF334155.toInt())
    val compArcTrackCustomColorDark: StateFlow<Int> = _compArcTrackCustomColorDark.asStateFlow()

    // Header & Indicator Styles Accent StateFlows (Light & Dark, defaults to Monet Primary)
    private val _headerIndicatorsModeLight = MutableStateFlow(ComplicationArcMonetMode.PRIMARY)
    val headerIndicatorsModeLight: StateFlow<ComplicationArcMonetMode> = _headerIndicatorsModeLight.asStateFlow()
    private val _headerIndicatorsModeDark = MutableStateFlow(ComplicationArcMonetMode.PRIMARY)
    val headerIndicatorsModeDark: StateFlow<ComplicationArcMonetMode> = _headerIndicatorsModeDark.asStateFlow()
    private val _headerIndicatorsHueLight = MutableStateFlow(0f)
    val headerIndicatorsHueLight: StateFlow<Float> = _headerIndicatorsHueLight.asStateFlow()
    private val _headerIndicatorsSatLight = MutableStateFlow(1f)
    val headerIndicatorsSatLight: StateFlow<Float> = _headerIndicatorsSatLight.asStateFlow()
    private val _headerIndicatorsValLight = MutableStateFlow(1f)
    val headerIndicatorsValLight: StateFlow<Float> = _headerIndicatorsValLight.asStateFlow()
    private val _headerIndicatorsHueDark = MutableStateFlow(0f)
    val headerIndicatorsHueDark: StateFlow<Float> = _headerIndicatorsHueDark.asStateFlow()
    private val _headerIndicatorsSatDark = MutableStateFlow(1f)
    val headerIndicatorsSatDark: StateFlow<Float> = _headerIndicatorsSatDark.asStateFlow()
    private val _headerIndicatorsValDark = MutableStateFlow(1f)
    val headerIndicatorsValDark: StateFlow<Float> = _headerIndicatorsValDark.asStateFlow()
    private val _headerIndicatorsUseCustomLight = MutableStateFlow(false)
    val headerIndicatorsUseCustomLight: StateFlow<Boolean> = _headerIndicatorsUseCustomLight.asStateFlow()
    private val _headerIndicatorsUseCustomDark = MutableStateFlow(false)
    val headerIndicatorsUseCustomDark: StateFlow<Boolean> = _headerIndicatorsUseCustomDark.asStateFlow()
    private val _headerIndicatorsCustomColorLight = MutableStateFlow(0xFF673AB7.toInt())
    val headerIndicatorsCustomColorLight: StateFlow<Int> = _headerIndicatorsCustomColorLight.asStateFlow()
    private val _headerIndicatorsCustomColorDark = MutableStateFlow(0xFF673AB7.toInt())
    val headerIndicatorsCustomColorDark: StateFlow<Int> = _headerIndicatorsCustomColorDark.asStateFlow()

    private val _showQsTileGradient = MutableStateFlow(false)
    val showQsTileGradient: StateFlow<Boolean> = _showQsTileGradient.asStateFlow()

    private val _showBrightnessGradient = MutableStateFlow(false)
    val showBrightnessGradient: StateFlow<Boolean> = _showBrightnessGradient.asStateFlow()

    private val _qsTileLabelFontSize = MutableStateFlow(12.0f)
    val qsTileLabelFontSize: StateFlow<Float> = _qsTileLabelFontSize.asStateFlow()

    private val _qsTileSubtitleFontSize = MutableStateFlow(9.0f)
    val qsTileSubtitleFontSize: StateFlow<Float> = _qsTileSubtitleFontSize.asStateFlow()

    private val _wavyThickness = MutableStateFlow(4.0f)
    val wavyThickness: StateFlow<Float> = _wavyThickness.asStateFlow()

    private val _wavyWobbliness = MutableStateFlow(3.5f)
    val wavyWobbliness: StateFlow<Float> = _wavyWobbliness.asStateFlow()

    private val _wavyWavelength = MutableStateFlow(26.0f)
    val wavyWavelength: StateFlow<Float> = _wavyWavelength.asStateFlow()

    private val _wavyThumbRadius = MutableStateFlow(6.0f)
    val wavyThumbRadius: StateFlow<Float> = _wavyThumbRadius.asStateFlow()

    private val _wavyThumbHeight = MutableStateFlow(12.0f)
    val wavyThumbHeight: StateFlow<Float> = _wavyThumbHeight.asStateFlow()

    private val _wavyThumbLength = MutableStateFlow(12.0f)
    val wavyThumbLength: StateFlow<Float> = _wavyThumbLength.asStateFlow()

    private val _wavySpeed = MutableStateFlow(1300)
    val wavySpeed: StateFlow<Int> = _wavySpeed.asStateFlow()

    private val _sliderInactiveTrackThickness = MutableStateFlow<Float?>(null)
    val sliderInactiveTrackThickness: StateFlow<Float?> = _sliderInactiveTrackThickness.asStateFlow()

    private val _sliderCornerRadius = MutableStateFlow(19.0f)
    val sliderCornerRadius: StateFlow<Float> = _sliderCornerRadius.asStateFlow()

    private val _sliderSyncAll = MutableStateFlow(true)
    val sliderSyncAll: StateFlow<Boolean> = _sliderSyncAll.asStateFlow()

    private val _brightnessSliderStyle = MutableStateFlow(ProgressBarStyle.DEFAULT)
    val brightnessSliderStyle: StateFlow<ProgressBarStyle> = _brightnessSliderStyle.asStateFlow()

    private val _volumeSliderStyle = MutableStateFlow(ProgressBarStyle.DEFAULT)
    val volumeSliderStyle: StateFlow<ProgressBarStyle> = _volumeSliderStyle.asStateFlow()

    private val _mediaSliderStyle = MutableStateFlow(ProgressBarStyle.DEFAULT)
    val mediaSliderStyle: StateFlow<ProgressBarStyle> = _mediaSliderStyle.asStateFlow()

    private val _a12InactiveTrackThickness = MutableStateFlow(38.0f)
    val a12InactiveTrackThickness: StateFlow<Float> = _a12InactiveTrackThickness.asStateFlow()

    private val _a12CornerRadius = MutableStateFlow(19.0f)
    val a12CornerRadius: StateFlow<Float> = _a12CornerRadius.asStateFlow()

    private val _wavyInactiveTrackThickness = MutableStateFlow(4.0f)
    val wavyInactiveTrackThickness: StateFlow<Float> = _wavyInactiveTrackThickness.asStateFlow()

    private val _wavyCornerRadius = MutableStateFlow(4.0f)
    val wavyCornerRadius: StateFlow<Float> = _wavyCornerRadius.asStateFlow()

    private val _straightThickness = MutableStateFlow(4.0f)
    val straightThickness: StateFlow<Float> = _straightThickness.asStateFlow()

    private val _straightInactiveTrackThickness = MutableStateFlow(4.0f)
    val straightInactiveTrackThickness: StateFlow<Float> = _straightInactiveTrackThickness.asStateFlow()

    private val _straightCornerRadius = MutableStateFlow(4.0f)
    val straightCornerRadius: StateFlow<Float> = _straightCornerRadius.asStateFlow()

    private val _straightThumbRadius = MutableStateFlow(6.0f)
    val straightThumbRadius: StateFlow<Float> = _straightThumbRadius.asStateFlow()

    private val _straightThumbHeight = MutableStateFlow(12.0f)
    val straightThumbHeight: StateFlow<Float> = _straightThumbHeight.asStateFlow()

    private val _straightThumbLength = MutableStateFlow(12.0f)
    val straightThumbLength: StateFlow<Float> = _straightThumbLength.asStateFlow()

    private val _m3TrackHeight = MutableStateFlow(16.0f)
    val m3TrackHeight: StateFlow<Float> = _m3TrackHeight.asStateFlow()

    private val _m3InactiveTrackHeight = MutableStateFlow(16.0f)
    val m3InactiveTrackHeight: StateFlow<Float> = _m3InactiveTrackHeight.asStateFlow()

    private val _m3OuterCornerRadius = MutableStateFlow(8.0f)
    val m3OuterCornerRadius: StateFlow<Float> = _m3OuterCornerRadius.asStateFlow()

    private val _m3InnerCornerRadius = MutableStateFlow(2.0f)
    val m3InnerCornerRadius: StateFlow<Float> = _m3InnerCornerRadius.asStateFlow()

    private val _m3ThumbWidth = MutableStateFlow(4.0f)
    val m3ThumbWidth: StateFlow<Float> = _m3ThumbWidth.asStateFlow()

    private val _m3ThumbHeight = MutableStateFlow(34.0f)
    val m3ThumbHeight: StateFlow<Float> = _m3ThumbHeight.asStateFlow()

    private val _m3ThumbGap = MutableStateFlow(4.0f)
    val m3ThumbGap: StateFlow<Float> = _m3ThumbGap.asStateFlow()

    private val _m3ShowStopIndicator = MutableStateFlow(true)
    val m3ShowStopIndicator: StateFlow<Boolean> = _m3ShowStopIndicator.asStateFlow()

    private val _usePrimeCoreAffinity = MutableStateFlow(false)
    val usePrimeCoreAffinity: StateFlow<Boolean> = _usePrimeCoreAffinity.asStateFlow()

    private val _disablePanelAnimations = MutableStateFlow(false)
    val disablePanelAnimations: StateFlow<Boolean> = _disablePanelAnimations.asStateFlow()

    private val _animationSpeedScale = MutableStateFlow(1.0f)
    val animationSpeedScale: StateFlow<Float> = _animationSpeedScale.asStateFlow()

    private val _enableCustomVolumePanel = MutableStateFlow(true)
    val enableCustomVolumePanel: StateFlow<Boolean> = _enableCustomVolumePanel.asStateFlow()
    private const val KEY_HIDDEN_TILE_IDS = "hidden_tile_ids"
    private const val KEY_ENABLE_HEADS_UP_OVERLAY = "enable_heads_up_overlay"
    private const val KEY_HEADS_UP_TIMEOUT_SECONDS = "heads_up_timeout_seconds"
    private const val KEY_INITIAL_SETUP_COMPLETED = "initial_setup_completed"
    private val _initialSetupCompleted = MutableStateFlow(false)
    val initialSetupCompleted: StateFlow<Boolean> = _initialSetupCompleted.asStateFlow()

    // Privilege Engine Mode Preference
    private const val KEY_PRIVILEGE_MODE = "privilege_mode"
    private val _privilegeMode = MutableStateFlow(com.example.model.PrivilegeMode.STANDARD)
    val privilegeMode: StateFlow<com.example.model.PrivilegeMode> = _privilegeMode.asStateFlow()

    // Heads-Up Overlay Preferences
    private const val KEY_ENABLE_SYSTEM_HEADS_UP = "enable_system_heads_up"
    private val _enableSystemHeadsUp = MutableStateFlow(true)
    val enableSystemHeadsUp: StateFlow<Boolean> = _enableSystemHeadsUp.asStateFlow()

    private val _enableHeadsUpOverlay = MutableStateFlow(true)
    val enableHeadsUpOverlay: StateFlow<Boolean> = _enableHeadsUpOverlay.asStateFlow()

    private val _headsUpTimeoutSeconds = MutableStateFlow(4)
    val headsUpTimeoutSeconds: StateFlow<Int> = _headsUpTimeoutSeconds.asStateFlow()

    // Heads-Up Design Preferences
    private const val KEY_HEADS_UP_EDGE_TO_EDGE = "heads_up_edge_to_edge"
    private val _headsUpEdgeToEdge = MutableStateFlow(false)
    val headsUpEdgeToEdge: StateFlow<Boolean> = _headsUpEdgeToEdge.asStateFlow()

    private const val KEY_HEADS_UP_CORNER_RADIUS = "heads_up_corner_radius"
    private val _headsUpCornerRadius = MutableStateFlow(8)
    val headsUpCornerRadius: StateFlow<Int> = _headsUpCornerRadius.asStateFlow()

    private const val KEY_HEADS_UP_ELEVATION = "heads_up_elevation"
    private val _headsUpElevation = MutableStateFlow(8)
    val headsUpElevation: StateFlow<Int> = _headsUpElevation.asStateFlow()

    private const val KEY_HEADS_UP_TOP_MARGIN = "heads_up_top_margin"
    private val _headsUpTopMargin = MutableStateFlow(8)
    val headsUpTopMargin: StateFlow<Int> = _headsUpTopMargin.asStateFlow()

    // Heads-Up Interaction (Swipe, Tap & Snooze) Preferences
    private const val KEY_HEADS_UP_SWIPE_UP_ACTION = "heads_up_swipe_up_action"
    private val _headsUpSwipeUpAction = MutableStateFlow(HeadsUpAction.HIDE_BANNER)
    val headsUpSwipeUpAction: StateFlow<HeadsUpAction> = _headsUpSwipeUpAction.asStateFlow()

    private const val KEY_HEADS_UP_SWIPE_DOWN_ACTION = "heads_up_swipe_down_action"
    private val _headsUpSwipeDownAction = MutableStateFlow(HeadsUpAction.OPEN_NOTIFICATION)
    val headsUpSwipeDownAction: StateFlow<HeadsUpAction> = _headsUpSwipeDownAction.asStateFlow()

    private const val KEY_HEADS_UP_SWIPE_LEFT_ACTION = "heads_up_swipe_left_action"
    private val _headsUpSwipeLeftAction = MutableStateFlow(HeadsUpAction.DISMISS)
    val headsUpSwipeLeftAction: StateFlow<HeadsUpAction> = _headsUpSwipeLeftAction.asStateFlow()

    private const val KEY_HEADS_UP_SWIPE_RIGHT_ACTION = "heads_up_swipe_right_action"
    private val _headsUpSwipeRightAction = MutableStateFlow(HeadsUpAction.DISMISS)
    val headsUpSwipeRightAction: StateFlow<HeadsUpAction> = _headsUpSwipeRightAction.asStateFlow()

    private const val KEY_HEADS_UP_SINGLE_TAP_ACTION = "heads_up_single_tap_action"
    private val _headsUpSingleTapAction = MutableStateFlow(HeadsUpAction.OPEN_NOTIFICATION)
    val headsUpSingleTapAction: StateFlow<HeadsUpAction> = _headsUpSingleTapAction.asStateFlow()

    private const val KEY_HEADS_UP_DOUBLE_TAP_ACTION = "heads_up_double_tap_action"
    private val _headsUpDoubleTapAction = MutableStateFlow(HeadsUpAction.NONE)
    val headsUpDoubleTapAction: StateFlow<HeadsUpAction> = _headsUpDoubleTapAction.asStateFlow()

    private const val KEY_HEADS_UP_LONG_PRESS_ACTION = "heads_up_long_press_action"
    private val _headsUpLongPressAction = MutableStateFlow(HeadsUpAction.SNOOZE_APP)
    val headsUpLongPressAction: StateFlow<HeadsUpAction> = _headsUpLongPressAction.asStateFlow()

    private const val KEY_HEADS_UP_SNOOZE_DURATION_MINUTES = "heads_up_snooze_duration_minutes"
    private val _headsUpSnoozeDurationMinutes = MutableStateFlow(15)
    val headsUpSnoozeDurationMinutes: StateFlow<Int> = _headsUpSnoozeDurationMinutes.asStateFlow()

    // Screen Recording Preferences
    private const val KEY_SCREEN_RECORD_RESOLUTION = "screen_record_resolution"
    private const val KEY_SCREEN_RECORD_AUDIO_SOURCE = "screen_record_audio_source"
    private const val KEY_SCREEN_RECORD_FPS = "screen_record_fps"
    private const val KEY_SCREEN_RECORD_SHOW_TOUCHES = "screen_record_show_touches"

    private val _screenRecordResolution = MutableStateFlow(ScreenRecordResolution.NATIVE)
    val screenRecordResolution: StateFlow<ScreenRecordResolution> = _screenRecordResolution.asStateFlow()

    private val _screenRecordAudioSource = MutableStateFlow(ScreenRecordAudioSource.MIC)
    val screenRecordAudioSource: StateFlow<ScreenRecordAudioSource> = _screenRecordAudioSource.asStateFlow()

    private val _screenRecordFps = MutableStateFlow(ScreenRecordFps.FPS_60)
    val screenRecordFps: StateFlow<ScreenRecordFps> = _screenRecordFps.asStateFlow()

    private val _screenRecordShowTouches = MutableStateFlow(false)
    val screenRecordShowTouches: StateFlow<Boolean> = _screenRecordShowTouches.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _followLegacySystemAccent = MutableStateFlow(false)
    val followLegacySystemAccent: StateFlow<Boolean> = _followLegacySystemAccent.asStateFlow()

    private val _legacyOverlayOverSystemBars = MutableStateFlow(false)
    val legacyOverlayOverSystemBars: StateFlow<Boolean> = _legacyOverlayOverSystemBars.asStateFlow()

    private val _material2SettingsDesign = MutableStateFlow(false)
    val material2SettingsDesign: StateFlow<Boolean> = _material2SettingsDesign.asStateFlow()

    private val _hiddenTileIds = MutableStateFlow<Set<String>>(emptySet())
    val hiddenTileIds: StateFlow<Set<String>> = _hiddenTileIds.asStateFlow()

    private val _gridLayout = MutableStateFlow(QsGridLayout.DEFAULT)
    val gridLayout: StateFlow<QsGridLayout> = _gridLayout.asStateFlow()

    private val _qqsTileSize = MutableStateFlow(48)
    val qqsTileSize: StateFlow<Int> = _qqsTileSize.asStateFlow()

    private val _qqsTileCount = MutableStateFlow(6)
    val qqsTileCount: StateFlow<Int> = _qqsTileCount.asStateFlow()

    private val _qqsCustomTileIds = MutableStateFlow<List<String>>(emptyList())
    val qqsCustomTileIds: StateFlow<List<String>> = _qqsCustomTileIds.asStateFlow()

    private val _qqsCustomLayoutEnabled = MutableStateFlow(false)
    val qqsCustomLayoutEnabled: StateFlow<Boolean> = _qqsCustomLayoutEnabled.asStateFlow()

    private val _qqsTileCellSpans = MutableStateFlow<Map<String, TileGridSpan>>(emptyMap())
    val qqsTileCellSpans: StateFlow<Map<String, TileGridSpan>> = _qqsTileCellSpans.asStateFlow()

    private val _qqsAdvancedTilePositions = MutableStateFlow<Map<String, com.example.model.TileGridPosition>>(emptyMap())
    val qqsAdvancedTilePositions: StateFlow<Map<String, com.example.model.TileGridPosition>> = _qqsAdvancedTilePositions.asStateFlow()

    private val _qqsRowCount = MutableStateFlow(DEFAULT_QQS_ROW_COUNT)
    val qqsRowCount: StateFlow<Int> = _qqsRowCount.asStateFlow()

    private val _qqsPageRowHeights = MutableStateFlow<Map<String, Float>>(emptyMap())
    val qqsPageRowHeights: StateFlow<Map<String, Float>> = _qqsPageRowHeights.asStateFlow()

    private val _qqsPageLayerOrders = MutableStateFlow<Map<Int, List<String>>>(emptyMap())
    val qqsPageLayerOrders: StateFlow<Map<Int, List<String>>> = _qqsPageLayerOrders.asStateFlow()

    private val _qqsGlobalTileSettings = MutableStateFlow(QqsGlobalTileSettings())
    val qqsGlobalTileSettings: StateFlow<QqsGlobalTileSettings> = _qqsGlobalTileSettings.asStateFlow()

    private val _qsLandscapeLayout = MutableStateFlow(QsLandscapeLayoutConfig())
    val qsLandscapeLayout: StateFlow<QsLandscapeLayoutConfig> = _qsLandscapeLayout.asStateFlow()

    private fun parseQqsCustomTileIds(raw: String?): List<String> {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.startsWith("[")) {
            return try {
                val arr = org.json.JSONArray(trimmed)
                buildList {
                    for (i in 0 until arr.length()) {
                        val id = arr.optString(i, "").trim()
                        if (id.isNotEmpty() && id !in this) add(id)
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
        return trimmed.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    private fun serializeQqsCustomTileIds(ids: List<String>): String {
        val clean = ids.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return if (clean.isEmpty()) "" else org.json.JSONArray(clean).toString()
    }

    private val _editButtonPosition = MutableStateFlow(EditButtonPosition.FOOTER)
    val editButtonPosition: StateFlow<EditButtonPosition> = _editButtonPosition.asStateFlow()

    private val _showDateInQqsHeader = MutableStateFlow(false)
    val showDateInQqsHeader: StateFlow<Boolean> = _showDateInQqsHeader.asStateFlow()

    private val _hideDateInExpanded = MutableStateFlow(false)
    val hideDateInExpanded: StateFlow<Boolean> = _hideDateInExpanded.asStateFlow()

    private val _disableLabelsInExpanded = MutableStateFlow(false)
    val disableLabelsInExpanded: StateFlow<Boolean> = _disableLabelsInExpanded.asStateFlow()

    private val _pinnedFeatures = MutableStateFlow<List<String>>(emptyList())
    val pinnedFeatures: StateFlow<List<String>> = _pinnedFeatures.asStateFlow()

    private val _hiddenFeatures = MutableStateFlow<List<String>>(emptyList())
    val hiddenFeatures: StateFlow<List<String>> = _hiddenFeatures.asStateFlow()

    private val _datePosition = MutableStateFlow(DatePosition.BELOW_TIME)
    val datePosition: StateFlow<DatePosition> = _datePosition.asStateFlow()

    private val _batteryPercentageLocation = MutableStateFlow(BatteryPercentageLocation.HEADER)
    val batteryPercentageLocation: StateFlow<BatteryPercentageLocation> = _batteryPercentageLocation.asStateFlow()

    private val _indicatorIconsPosition = MutableStateFlow(IndicatorIconsPosition.ABOVE_BATTERY)
    val indicatorIconsPosition: StateFlow<IndicatorIconsPosition> = _indicatorIconsPosition.asStateFlow()

    private val _settingsIconLocation = MutableStateFlow(SettingsIconLocation.EXPANDED_QS)
    val settingsIconLocation: StateFlow<SettingsIconLocation> = _settingsIconLocation.asStateFlow()

    private val _disableClearAllBackground = MutableStateFlow(false)
    val disableClearAllBackground: StateFlow<Boolean> = _disableClearAllBackground.asStateFlow()

    private val _disableClearAllLabel = MutableStateFlow(false)
    val disableClearAllLabel: StateFlow<Boolean> = _disableClearAllLabel.asStateFlow()

    private val _clearAllIconSize = MutableStateFlow(24)
    val clearAllIconSize: StateFlow<Int> = _clearAllIconSize.asStateFlow()

    private val _enableQqsHorizontalScroll = MutableStateFlow(false)
    val enableQqsHorizontalScroll: StateFlow<Boolean> = _enableQqsHorizontalScroll.asStateFlow()

    private val _experimentalAdvancedEditMode = MutableStateFlow(false)
    val experimentalAdvancedEditMode: StateFlow<Boolean> = _experimentalAdvancedEditMode.asStateFlow()

    private val _tileCellSpans = MutableStateFlow<Map<String, TileGridSpan>>(emptyMap())
    val tileCellSpans: StateFlow<Map<String, TileGridSpan>> = _tileCellSpans.asStateFlow()

    private fun parseTileCellSpansJson(raw: String?): Map<String, TileGridSpan> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val result = mutableMapOf<String, TileGridSpan>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val tileId = keys.next()
                val entry = obj.optJSONObject(tileId) ?: continue
                val c = entry.optInt("c", 1).coerceAtLeast(1)
                val r = entry.optInt("r", 1).coerceAtLeast(1)
                if (c > 1 || r > 1) {
                    result[tileId] = TileGridSpan(c, r)
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeTileCellSpansJson(map: Map<String, TileGridSpan>): String {
        val obj = org.json.JSONObject()
        map.forEach { (tileId, span) ->
            val c = span.colSpan.coerceAtLeast(1)
            val r = span.rowSpan.coerceAtLeast(1)
            if (c > 1 || r > 1) {
                obj.put(tileId, org.json.JSONObject().apply {
                    put("c", c)
                    put("r", r)
                })
            }
        }
        return obj.toString()
    }

    private val _largeTileStyles = MutableStateFlow<Map<String, LargeTileCustomStyle>>(emptyMap())
    val largeTileStyles: StateFlow<Map<String, LargeTileCustomStyle>> = _largeTileStyles.asStateFlow()

    private val _globalTileStyle = MutableStateFlow(LargeTileCustomStyle())
    val globalTileStyle: StateFlow<LargeTileCustomStyle> = _globalTileStyle.asStateFlow()

    private val _tileCustomShapes = MutableStateFlow<Map<String, String>>(emptyMap())
    val tileCustomShapes: StateFlow<Map<String, String>> = _tileCustomShapes.asStateFlow()

    private val _tileCustomInactiveShapes = MutableStateFlow<Map<String, String>>(emptyMap())
    val tileCustomInactiveShapes: StateFlow<Map<String, String>> = _tileCustomInactiveShapes.asStateFlow()

    private val _qqsLargeTileStyles = MutableStateFlow<Map<String, LargeTileCustomStyle>>(emptyMap())
    val qqsLargeTileStyles: StateFlow<Map<String, LargeTileCustomStyle>> = _qqsLargeTileStyles.asStateFlow()

    private val _qqsTileCustomShapes = MutableStateFlow<Map<String, String>>(emptyMap())
    val qqsTileCustomShapes: StateFlow<Map<String, String>> = _qqsTileCustomShapes.asStateFlow()

    private val _qqsTileCustomInactiveShapes = MutableStateFlow<Map<String, String>>(emptyMap())
    val qqsTileCustomInactiveShapes: StateFlow<Map<String, String>> = _qqsTileCustomInactiveShapes.asStateFlow()

    private fun parseComplicationSizeStylesObj(entry: org.json.JSONObject): Map<String, String> {
        val cssObj = entry.optJSONObject("css") ?: return emptyMap()
        val map = linkedMapOf<String, String>()
        val keys = cssObj.keys()
        while (keys.hasNext()) {
            val bucketId = keys.next().trim()
            val styleId = cssObj.optString(bucketId, "").trim()
            if (bucketId.isNotEmpty() && styleId.isNotEmpty()) {
                map[bucketId] = styleId
            }
        }
        return map
    }

    private fun parseLargeTileStyleEntry(entry: org.json.JSONObject): LargeTileCustomStyle {
        val preset = LargeTileStylePreset.fromId(entry.optString("p", "default"))
        val accent = if (entry.has("a") && !entry.isNull("a")) entry.optInt("a") else null
        val rim = if (entry.has("r") && !entry.isNull("r")) entry.optBoolean("r") else null
        val noBg = if (entry.has("nb") && !entry.isNull("nb")) entry.optBoolean("nb") else null
        val contentPad = if (entry.has("cp") && !entry.isNull("cp")) {
            entry.optDouble("cp", DEFAULT_APP_WIDGET_CONTENT_PADDING_DP.toDouble())
                .toFloat()
                .coerceIn(MIN_APP_WIDGET_CONTENT_PADDING_DP, MAX_APP_WIDGET_CONTENT_PADDING_DP)
        } else null
        val widthScale = if (entry.has("ws") && !entry.isNull("ws")) {
            entry.optDouble("ws", DEFAULT_TILE_WIDTH_SCALE.toDouble())
                .toFloat()
                .coerceIn(MIN_TILE_WIDTH_SCALE, MAX_COMPLICATION_WIDTH_SCALE)
        } else null
        val useQqsRow2x1 = if (entry.has("qr") && !entry.isNull("qr")) entry.optBoolean("qr") else null
        val qqsRow2x1HorizLine = if (entry.has("qhl") && !entry.isNull("qhl")) entry.optBoolean("qhl") else null
        val qqsRow2x1Perimeter = if (entry.has("qpp") && !entry.isNull("qpp")) entry.optBoolean("qpp") else null
        val compSizeStyles = parseComplicationSizeStylesObj(entry)
        val visStyleId = if (entry.has("vs") && !entry.isNull("vs")) {
            entry.optString("vs", "").trim().takeIf { it.isNotEmpty() }
        } else null
        val visDensity = if (entry.has("vd") && !entry.isNull("vd")) entry.optInt("vd").coerceIn(0, 2) else null
        val visEnergy = if (entry.has("ve") && !entry.isNull("ve")) entry.optInt("ve").coerceIn(0, 2) else null
        val visRoundedCaps = if (entry.has("vr") && !entry.isNull("vr")) entry.optBoolean("vr") else null
        val visShowTrack = if (entry.has("vt") && !entry.isNull("vt")) entry.optBoolean("vt") else null
        val compShowIcon = if (entry.has("csi") && !entry.isNull("csi")) entry.optBoolean("csi") else null
        val compShowTitle = if (entry.has("cst") && !entry.isNull("cst")) entry.optBoolean("cst") else null
        val compShowValue = if (entry.has("csv") && !entry.isNull("csv")) entry.optBoolean("csv") else null
        val compShowIndicator = if (entry.has("csp") && !entry.isNull("csp")) entry.optBoolean("csp") else null
        val compShowSecondary = if (entry.has("csm") && !entry.isNull("csm")) entry.optBoolean("csm") else null
        val compThickness = if (entry.has("cit") && !entry.isNull("cit")) entry.optInt("cit").coerceIn(0, 2) else null
        val compFlip = if (entry.has("cfa") && !entry.isNull("cfa")) entry.optBoolean("cfa") else null
        val compAccentFill = if (entry.has("caf") && !entry.isNull("caf")) entry.optInt("caf").coerceIn(0, 2) else null
        val compScale = if (entry.has("cis") && !entry.isNull("cis")) {
            entry.optDouble("cis", 1.0).toFloat().coerceIn(
                com.example.model.ResolvedComplicationElementsConfig.MIN_INNER_SCALE,
                com.example.model.ResolvedComplicationElementsConfig.MAX_INNER_SCALE
            )
        } else null
        val batteryGaugeStyleId = if (entry.has("bgs") && !entry.isNull("bgs")) {
            entry.optString("bgs", "").trim().takeIf { it.isNotEmpty() }
        } else null
        val batteryInsideHeightScale = if (entry.has("bih") && !entry.isNull("bih")) {
            entry.optDouble(
                "bih",
                LargeTileCustomStyle.DEFAULT_BATTERY_INSIDE_HEIGHT_SCALE.toDouble()
            ).toFloat().coerceIn(
                LargeTileCustomStyle.MIN_BATTERY_INSIDE_HEIGHT_SCALE,
                LargeTileCustomStyle.MAX_BATTERY_INSIDE_HEIGHT_SCALE
            )
        } else null
        val mediaLongStyleId = if (entry.has("mls") && !entry.isNull("mls")) {
            entry.optString("mls", "").trim().takeIf { it.isNotEmpty() }
        } else null
        return LargeTileCustomStyle(
            preset = preset,
            customAccentArgb = accent,
            topRimOverride = rim,
            removeBackground = noBg,
            contentPaddingDp = contentPad,
            widthScale = widthScale,
            useQqsRow2x1Style = useQqsRow2x1,
            qqsRow2x1HorizontalLine = qqsRow2x1HorizLine,
            qqsRow2x1PerimeterProgress = qqsRow2x1Perimeter,
            complicationSizeStyles = compSizeStyles,
            visualizerStyleId = visStyleId,
            visualizerDensity = visDensity,
            visualizerEnergy = visEnergy,
            visualizerRoundedCaps = visRoundedCaps,
            visualizerShowTrackInfo = visShowTrack,
            compShowIcon = compShowIcon,
            compShowTitle = compShowTitle,
            compShowValue = compShowValue,
            compShowIndicator = compShowIndicator,
            compShowSecondaryMeta = compShowSecondary,
            compIndicatorThickness = compThickness,
            compFlipArrangement = compFlip,
            compAccentFillStyle = compAccentFill,
            compInnerScale = compScale,
            batteryGaugeStyleId = batteryGaugeStyleId,
            batteryInsideHeightScale = batteryInsideHeightScale,
            mediaLongStyleId = mediaLongStyleId
        )
    }

    private fun serializeLargeTileStyleEntry(style: LargeTileCustomStyle): org.json.JSONObject =
        org.json.JSONObject().apply {
            put("p", style.preset.id)
            if (style.customAccentArgb != null) put("a", style.customAccentArgb)
            if (style.topRimOverride != null) put("r", style.topRimOverride)
            if (style.removeBackground != null) put("nb", style.removeBackground)
            if (style.contentPaddingDp != null) {
                put(
                    "cp",
                    style.contentPaddingDp
                        .coerceIn(MIN_APP_WIDGET_CONTENT_PADDING_DP, MAX_APP_WIDGET_CONTENT_PADDING_DP)
                        .toDouble()
                )
            }
            if (style.widthScale != null) {
                put(
                    "ws",
                    style.widthScale
                        .coerceIn(MIN_TILE_WIDTH_SCALE, MAX_COMPLICATION_WIDTH_SCALE)
                        .toDouble()
                )
            }
            if (style.useQqsRow2x1Style != null) put("qr", style.useQqsRow2x1Style)
            if (style.qqsRow2x1HorizontalLine != null) put("qhl", style.qqsRow2x1HorizontalLine)
            if (style.qqsRow2x1PerimeterProgress != null) put("qpp", style.qqsRow2x1PerimeterProgress)
            if (style.complicationSizeStyles.isNotEmpty()) {
                val cssObj = org.json.JSONObject()
                style.complicationSizeStyles.forEach { (bucketId, styleId) ->
                    if (bucketId.isNotBlank() && styleId.isNotBlank()) {
                        cssObj.put(bucketId, styleId)
                    }
                }
                if (cssObj.length() > 0) put("css", cssObj)
            }
            if (!style.visualizerStyleId.isNullOrBlank()) put("vs", style.visualizerStyleId)
            if (style.visualizerDensity != null) put("vd", style.visualizerDensity.coerceIn(0, 2))
            if (style.visualizerEnergy != null) put("ve", style.visualizerEnergy.coerceIn(0, 2))
            if (style.visualizerRoundedCaps != null) put("vr", style.visualizerRoundedCaps)
            if (style.visualizerShowTrackInfo != null) put("vt", style.visualizerShowTrackInfo)
            if (style.compShowIcon != null) put("csi", style.compShowIcon)
            if (style.compShowTitle != null) put("cst", style.compShowTitle)
            if (style.compShowValue != null) put("csv", style.compShowValue)
            if (style.compShowIndicator != null) put("csp", style.compShowIndicator)
            if (style.compShowSecondaryMeta != null) put("csm", style.compShowSecondaryMeta)
            if (style.compIndicatorThickness != null) put("cit", style.compIndicatorThickness.coerceIn(0, 2))
            if (style.compFlipArrangement != null) put("cfa", style.compFlipArrangement)
            if (style.compAccentFillStyle != null) put("caf", style.compAccentFillStyle.coerceIn(0, 2))
            if (style.compInnerScale != null) {
                put(
                    "cis",
                    style.compInnerScale.coerceIn(
                        com.example.model.ResolvedComplicationElementsConfig.MIN_INNER_SCALE,
                        com.example.model.ResolvedComplicationElementsConfig.MAX_INNER_SCALE
                    ).toDouble()
                )
            }
            if (!style.batteryGaugeStyleId.isNullOrBlank()) put("bgs", style.batteryGaugeStyleId)
            if (style.batteryInsideHeightScale != null) {
                put(
                    "bih",
                    style.batteryInsideHeightScale.coerceIn(
                        LargeTileCustomStyle.MIN_BATTERY_INSIDE_HEIGHT_SCALE,
                        LargeTileCustomStyle.MAX_BATTERY_INSIDE_HEIGHT_SCALE
                    ).toDouble()
                )
            }
            if (!style.mediaLongStyleId.isNullOrBlank()) put("mls", style.mediaLongStyleId)
        }

    private fun parseSingleLargeTileStyleJson(raw: String?): LargeTileCustomStyle {
        if (raw.isNullOrBlank()) return LargeTileCustomStyle()
        return try {
            parseLargeTileStyleEntry(org.json.JSONObject(raw))
        } catch (_: Exception) {
            LargeTileCustomStyle()
        }
    }

    private fun serializeSingleLargeTileStyleJson(style: LargeTileCustomStyle): String {
        if (style.isDefault) return "{}"
        return serializeLargeTileStyleEntry(style).toString()
    }

    private fun parseLargeTileStylesJson(raw: String?): Map<String, LargeTileCustomStyle> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val result = mutableMapOf<String, LargeTileCustomStyle>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val tileId = keys.next()
                val entry = obj.optJSONObject(tileId) ?: continue
                val style = parseLargeTileStyleEntry(entry)
                if (!style.isDefault) {
                    result[tileId] = style
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeLargeTileStylesJson(map: Map<String, LargeTileCustomStyle>): String {
        val obj = org.json.JSONObject()
        map.forEach { (tileId, style) ->
            if (!style.isDefault) {
                obj.put(tileId, serializeLargeTileStyleEntry(style))
            }
        }
        return obj.toString()
    }

    private fun parseTileCustomShapesJson(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val result = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val tileId = keys.next()
                val shapeId = obj.optString(tileId, "").trim()
                if (shapeId.isNotEmpty()) {
                    result[tileId] = shapeId
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeTileCustomShapesJson(map: Map<String, String>): String {
        val obj = org.json.JSONObject()
        map.forEach { (tileId, shapeId) ->
            val trimmed = shapeId.trim()
            if (trimmed.isNotEmpty()) {
                obj.put(tileId, trimmed)
            }
        }
        return obj.toString()
    }

    private val _replaceCustomXmlWithRoundedShape = MutableStateFlow(false)
    val replaceCustomXmlWithRoundedShape: StateFlow<Boolean> = _replaceCustomXmlWithRoundedShape.asStateFlow()

    private val _globalTileActiveCornerDp = MutableStateFlow(22.0f)
    val globalTileActiveCornerDp: StateFlow<Float> = _globalTileActiveCornerDp.asStateFlow()

    private val _globalTileInactiveCornerDp = MutableStateFlow(22.0f)
    val globalTileInactiveCornerDp: StateFlow<Float> = _globalTileInactiveCornerDp.asStateFlow()

    private val _tileCornerStyles = MutableStateFlow<Map<String, com.example.model.TileCornerStyle>>(emptyMap())
    val tileCornerStyles: StateFlow<Map<String, com.example.model.TileCornerStyle>> = _tileCornerStyles.asStateFlow()

    private val _tileInsideStyles = MutableStateFlow<Map<String, com.example.model.TileInsideStyle>>(emptyMap())
    val tileInsideStyles: StateFlow<Map<String, com.example.model.TileInsideStyle>> = _tileInsideStyles.asStateFlow()

    private val _qqsTileCornerStyles = MutableStateFlow<Map<String, com.example.model.TileCornerStyle>>(emptyMap())
    val qqsTileCornerStyles: StateFlow<Map<String, com.example.model.TileCornerStyle>> = _qqsTileCornerStyles.asStateFlow()

    private val _qqsTileInsideStyles = MutableStateFlow<Map<String, com.example.model.TileInsideStyle>>(emptyMap())
    val qqsTileInsideStyles: StateFlow<Map<String, com.example.model.TileInsideStyle>> = _qqsTileInsideStyles.asStateFlow()

    private val _tileInsideIconPosition = MutableStateFlow(TileInsideIconPosition.CENTER)
    val tileInsideIconPosition: StateFlow<TileInsideIconPosition> = _tileInsideIconPosition.asStateFlow()

    private val _tileIconBgEnabled = MutableStateFlow(false)
    val tileIconBgEnabled: StateFlow<Boolean> = _tileIconBgEnabled.asStateFlow()

    private val _tileIconBgUseRounded = MutableStateFlow(true)
    val tileIconBgUseRounded: StateFlow<Boolean> = _tileIconBgUseRounded.asStateFlow()

    private val _tileIconBgCornerDp = MutableStateFlow(12.0f)
    val tileIconBgCornerDp: StateFlow<Float> = _tileIconBgCornerDp.asStateFlow()

    private val _tileIconBgShapeId = MutableStateFlow("circle")
    val tileIconBgShapeId: StateFlow<String> = _tileIconBgShapeId.asStateFlow()

    private val _tileIconBgStyle = MutableStateFlow(TileIconBgStyle.SOFT_TINTED)
    val tileIconBgStyle: StateFlow<TileIconBgStyle> = _tileIconBgStyle.asStateFlow()

    private val _tileLabelsInside = MutableStateFlow(false)
    val tileLabelsInside: StateFlow<Boolean> = _tileLabelsInside.asStateFlow()

    private val _hideTileSubtitles = MutableStateFlow(false)
    val hideTileSubtitles: StateFlow<Boolean> = _hideTileSubtitles.asStateFlow()

    private val _tileSubtitlesInside = MutableStateFlow(false)
    val tileSubtitlesInside: StateFlow<Boolean> = _tileSubtitlesInside.asStateFlow()

    private val _tileInsideLabelPosition = MutableStateFlow(TileInsideLabelPosition.BOTTOM_CENTER)
    val tileInsideLabelPosition: StateFlow<TileInsideLabelPosition> = _tileInsideLabelPosition.asStateFlow()

    private val _tileInsideIconSizeDp = MutableStateFlow(com.example.model.TileInsideStyle.DEFAULT_ICON_SIZE_DP)
    val tileInsideIconSizeDp: StateFlow<Float> = _tileInsideIconSizeDp.asStateFlow()

    private val _tileInsideLabelSizeSp = MutableStateFlow(com.example.model.TileInsideStyle.DEFAULT_LABEL_SIZE_SP)
    val tileInsideLabelSizeSp: StateFlow<Float> = _tileInsideLabelSizeSp.asStateFlow()

    private val _tileInsideIconOffsetPaddingDp = MutableStateFlow(com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP)
    val tileInsideIconOffsetPaddingDp: StateFlow<Float> = _tileInsideIconOffsetPaddingDp.asStateFlow()

    private val _tileInsideLabelOffsetPaddingDp = MutableStateFlow(com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP)
    val tileInsideLabelOffsetPaddingDp: StateFlow<Float> = _tileInsideLabelOffsetPaddingDp.asStateFlow()

    private val _advancedTileSpacingDp = MutableStateFlow(DEFAULT_ADVANCED_TILE_SPACING_DP)
    val advancedTileSpacingDp: StateFlow<Float> = _advancedTileSpacingDp.asStateFlow()

    private val _advancedTileHeightDp = MutableStateFlow(AUTO_ADVANCED_TILE_HEIGHT_DP)
    val advancedTileHeightDp: StateFlow<Float> = _advancedTileHeightDp.asStateFlow()

    private val _advancedAdditionalRows = MutableStateFlow(DEFAULT_ADVANCED_ADDITIONAL_ROWS)
    val advancedAdditionalRows: StateFlow<Int> = _advancedAdditionalRows.asStateFlow()

    private val _advancedSeparateRowHeight = MutableStateFlow(false)
    val advancedSeparateRowHeight: StateFlow<Boolean> = _advancedSeparateRowHeight.asStateFlow()

    private val _advancedPageRowHeights = MutableStateFlow<Map<String, Float>>(emptyMap())
    val advancedPageRowHeights: StateFlow<Map<String, Float>> = _advancedPageRowHeights.asStateFlow()

    private val _advancedPageLayerOrders = MutableStateFlow<Map<Int, List<String>>>(emptyMap())
    val advancedPageLayerOrders: StateFlow<Map<Int, List<String>>> = _advancedPageLayerOrders.asStateFlow()

    private fun parsePageLayerOrdersJson(raw: String?): Map<Int, List<String>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val result = mutableMapOf<Int, List<String>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val pageIdx = key.toIntOrNull() ?: continue
                if (pageIdx < 0) continue
                val arr = obj.optJSONArray(key) ?: continue
                val ids = buildList {
                    for (i in 0 until arr.length()) {
                        val id = arr.optString(i, "").trim()
                        if (id.isNotEmpty() && id !in this) add(id)
                    }
                }
                if (ids.isNotEmpty()) result[pageIdx] = ids
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializePageLayerOrdersJson(map: Map<Int, List<String>>): String {
        val obj = org.json.JSONObject()
        map.entries.sortedBy { it.key }.forEach { (pageIdx, order) ->
            if (pageIdx >= 0 && order.isNotEmpty()) {
                val arr = org.json.JSONArray()
                order.distinct().forEach { id -> if (id.isNotBlank()) arr.put(id) }
                if (arr.length() > 0) obj.put(pageIdx.toString(), arr)
            }
        }
        return obj.toString()
    }

    private fun parseAdvancedPageRowHeightsJson(raw: String?): Map<String, Float> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val result = mutableMapOf<String, Float>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val parts = key.split("_")
                val pageIdx = parts.getOrNull(0)?.toIntOrNull() ?: continue
                val rowIdx = parts.getOrNull(1)?.toIntOrNull() ?: continue
                if (pageIdx < 0 || rowIdx < 0) continue
                val heightDp = obj.optDouble(key, 0.0).toFloat()
                if (heightDp > 0.5f) {
                    result[advancedRowHeightKey(pageIdx, rowIdx)] = heightDp.coerceIn(
                        MIN_ADVANCED_TILE_HEIGHT_DP,
                        MAX_ADVANCED_TILE_HEIGHT_DP
                    )
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeAdvancedPageRowHeightsJson(map: Map<String, Float>): String {
        val obj = org.json.JSONObject()
        map.entries.sortedBy { it.key }.forEach { (key, heightDp) ->
            if (heightDp > 0.5f) {
                obj.put(
                    key,
                    heightDp.coerceIn(MIN_ADVANCED_TILE_HEIGHT_DP, MAX_ADVANCED_TILE_HEIGHT_DP).toDouble()
                )
            }
        }
        return obj.toString()
    }

    private val _advancedAllowOverlapEditing = MutableStateFlow(false)
    val advancedAllowOverlapEditing: StateFlow<Boolean> = _advancedAllowOverlapEditing.asStateFlow()

    private val _advancedTilePositions = MutableStateFlow<Map<String, com.example.model.TileGridPosition>>(emptyMap())
    val advancedTilePositions: StateFlow<Map<String, com.example.model.TileGridPosition>> = _advancedTilePositions.asStateFlow()

    private fun parseAdvancedTilePositionsJson(raw: String?): Map<String, com.example.model.TileGridPosition> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val result = mutableMapOf<String, com.example.model.TileGridPosition>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val tileId = keys.next()
                val rawPos = obj.optString(tileId, "")
                val parts = rawPos.split(",")
                if (parts.size == 3) {
                    val pageIdx = parts[0].toIntOrNull() ?: continue
                    val col = parts[1].toIntOrNull() ?: continue
                    val row = parts[2].toIntOrNull() ?: continue
                    if (pageIdx >= 0 && col >= 0 && row >= 0) {
                        result[tileId] = com.example.model.TileGridPosition(
                            pageIndex = pageIdx,
                            col = col,
                            row = row
                        )
                    }
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeAdvancedTilePositionsJson(map: Map<String, com.example.model.TileGridPosition>): String {
        val obj = org.json.JSONObject()
        map.entries.sortedBy { it.key }.forEach { (tileId, pos) ->
            val p = pos.pageIndex.coerceAtLeast(0)
            val c = pos.col.coerceAtLeast(0)
            val r = pos.row.coerceAtLeast(0)
            obj.put(tileId, "$p,$c,$r")
        }
        return obj.toString()
    }

    private val _brightnessTileSliderStyle = MutableStateFlow(BrightnessTileSliderStyle.MATERIAL_3)
    val brightnessTileSliderStyle: StateFlow<BrightnessTileSliderStyle> = _brightnessTileSliderStyle.asStateFlow()

    private val _volumeTileSliderStyle = MutableStateFlow(BrightnessTileSliderStyle.MATERIAL_3)
    val volumeTileSliderStyle: StateFlow<BrightnessTileSliderStyle> = _volumeTileSliderStyle.asStateFlow()

    private val _volume2x2Variant = MutableStateFlow(Volume2x2Variant.SLIDER_STEPPER)
    val volume2x2Variant: StateFlow<Volume2x2Variant> = _volume2x2Variant.asStateFlow()

    private val _media4x1Config = MutableStateFlow(Media4x1Config())
    val media4x1Config: StateFlow<Media4x1Config> = _media4x1Config.asStateFlow()

    private val _batteryComplicationCornerDp = MutableStateFlow(DEFAULT_BATTERY_COMPLICATION_CORNER_DP)
    val batteryComplicationCornerDp: StateFlow<Float> = _batteryComplicationCornerDp.asStateFlow()

    private val _appWidgetRemoveBackground = MutableStateFlow(false)
    val appWidgetRemoveBackground: StateFlow<Boolean> = _appWidgetRemoveBackground.asStateFlow()

    private val _appWidgetContentPaddingDp = MutableStateFlow(DEFAULT_APP_WIDGET_CONTENT_PADDING_DP)
    val appWidgetContentPaddingDp: StateFlow<Float> = _appWidgetContentPaddingDp.asStateFlow()

    private val _appWidgetWidthScale = MutableStateFlow(DEFAULT_TILE_WIDTH_SCALE)
    val appWidgetWidthScale: StateFlow<Float> = _appWidgetWidthScale.asStateFlow()

    private val _hideWidgetSubtitles = MutableStateFlow(true)
    val hideWidgetSubtitles: StateFlow<Boolean> = _hideWidgetSubtitles.asStateFlow()

    private val _complicationWidthScale = MutableStateFlow(DEFAULT_TILE_WIDTH_SCALE)
    val complicationWidthScale: StateFlow<Float> = _complicationWidthScale.asStateFlow()

    private val _savedLayoutPresets = MutableStateFlow<List<SavedLayoutPreset>>(emptyList())
    val savedLayoutPresets: StateFlow<List<SavedLayoutPreset>> = _savedLayoutPresets.asStateFlow()

    private fun parseTileCornerStylesJson(raw: String?): Map<String, com.example.model.TileCornerStyle> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val result = mutableMapOf<String, com.example.model.TileCornerStyle>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val tileId = keys.next()
                val entry = obj.optJSONObject(tileId) ?: continue
                val activeCorner = entry.optDouble("a", 22.0).toFloat().coerceIn(0f, MAX_TILE_CORNER_DP)
                val inactiveCorner = entry.optDouble("i", 22.0).toFloat().coerceIn(0f, MAX_TILE_CORNER_DP)
                val roundedOverride = if (entry.has("r") && !entry.isNull("r")) entry.optBoolean("r") else null
                val style = com.example.model.TileCornerStyle(
                    activeCornerDp = activeCorner,
                    inactiveCornerDp = inactiveCorner,
                    replaceXmlWithRounded = roundedOverride
                )
                if (!style.isDefault) {
                    result[tileId] = style
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeTileCornerStylesJson(map: Map<String, com.example.model.TileCornerStyle>): String {
        val obj = org.json.JSONObject()
        map.forEach { (tileId, style) ->
            if (!style.isDefault) {
                obj.put(tileId, org.json.JSONObject().apply {
                    put("a", style.activeCornerDp.coerceIn(0f, MAX_TILE_CORNER_DP).toDouble())
                    put("i", style.inactiveCornerDp.coerceIn(0f, MAX_TILE_CORNER_DP).toDouble())
                    if (style.replaceXmlWithRounded != null) put("r", style.replaceXmlWithRounded)
                })
            }
        }
        return obj.toString()
    }

    private fun parseTileInsideStylesJson(raw: String?): Map<String, com.example.model.TileInsideStyle> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val result = mutableMapOf<String, com.example.model.TileInsideStyle>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val tileId = keys.next()
                val entry = obj.optJSONObject(tileId) ?: continue
                val iconPos = if (entry.has("ip") && !entry.isNull("ip")) {
                    TileInsideIconPosition.fromId(entry.optString("ip"))
                } else null
                val iconBgEn = if (entry.has("ibe") && !entry.isNull("ibe")) entry.optBoolean("ibe") else null
                val iconBgRnd = if (entry.has("ibr") && !entry.isNull("ibr")) entry.optBoolean("ibr") else null
                val iconBgCor = if (entry.has("ibc") && !entry.isNull("ibc")) {
                    entry.optDouble("ibc", 12.0).toFloat().coerceIn(0f, 28f)
                } else null
                val iconBgShp = if (entry.has("ibs") && !entry.isNull("ibs")) {
                    entry.optString("ibs").takeIf { it.isNotBlank() }
                } else null
                val iconBgStl = if (entry.has("ibst") && !entry.isNull("ibst")) {
                    TileIconBgStyle.fromId(entry.optString("ibst"))
                } else null
                val hideLbl = if (entry.has("hl") && !entry.isNull("hl")) entry.optBoolean("hl") else null
                val lblInside = if (entry.has("li") && !entry.isNull("li")) entry.optBoolean("li") else null
                val lblPos = if (entry.has("lp") && !entry.isNull("lp")) {
                    TileInsideLabelPosition.fromId(entry.optString("lp"))
                } else null
                val iconSz = if (entry.has("is") && !entry.isNull("is")) {
                    entry.optDouble("is", com.example.model.TileInsideStyle.DEFAULT_ICON_SIZE_DP.toDouble()).toFloat()
                        .coerceIn(com.example.model.TileInsideStyle.MIN_ICON_SIZE_DP, com.example.model.TileInsideStyle.MAX_ICON_SIZE_DP)
                } else null
                val lblSz = if (entry.has("ls") && !entry.isNull("ls")) {
                    entry.optDouble("ls", com.example.model.TileInsideStyle.DEFAULT_LABEL_SIZE_SP.toDouble()).toFloat()
                        .coerceIn(com.example.model.TileInsideStyle.MIN_LABEL_SIZE_SP, com.example.model.TileInsideStyle.MAX_LABEL_SIZE_SP)
                } else null
                val iconPad = if (entry.has("iop") && !entry.isNull("iop")) {
                    entry.optDouble("iop", com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP.toDouble()).toFloat()
                        .coerceIn(com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP, com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP)
                } else null
                val lblPad = if (entry.has("lop") && !entry.isNull("lop")) {
                    entry.optDouble("lop", com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP.toDouble()).toFloat()
                        .coerceIn(com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP, com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP)
                } else null
                val hideSub = if (entry.has("hs") && !entry.isNull("hs")) entry.optBoolean("hs") else null
                val subInside = if (entry.has("si") && !entry.isNull("si")) entry.optBoolean("si") else null
                val style = com.example.model.TileInsideStyle(
                    iconPosition = iconPos,
                    iconBgEnabled = iconBgEn,
                    iconBgUseRounded = iconBgRnd,
                    iconBgCornerDp = iconBgCor,
                    iconBgShapeId = iconBgShp,
                    iconBgStyle = iconBgStl,
                    hideLabel = hideLbl,
                    labelsInside = lblInside,
                    labelPosition = lblPos,
                    iconSizeDp = iconSz,
                    labelSizeSp = lblSz,
                    iconOffsetPaddingDp = iconPad,
                    labelOffsetPaddingDp = lblPad,
                    hideSubtitle = hideSub,
                    subtitlesInside = subInside
                )
                if (!style.isDefault) {
                    result[tileId] = style
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeTileInsideStylesJson(map: Map<String, com.example.model.TileInsideStyle>): String {
        val obj = org.json.JSONObject()
        map.forEach { (tileId, style) ->
            if (!style.isDefault) {
                obj.put(tileId, org.json.JSONObject().apply {
                    style.iconPosition?.let { put("ip", it.id) }
                    style.iconBgEnabled?.let { put("ibe", it) }
                    style.iconBgUseRounded?.let { put("ibr", it) }
                    style.iconBgCornerDp?.let { put("ibc", it.coerceIn(0f, 28f).toDouble()) }
                    style.iconBgShapeId?.takeIf { it.isNotBlank() }?.let { put("ibs", it) }
                    style.iconBgStyle?.let { put("ibst", it.id) }
                    style.hideLabel?.let { put("hl", it) }
                    style.labelsInside?.let { put("li", it) }
                    style.labelPosition?.let { put("lp", it.id) }
                    style.iconSizeDp?.let {
                        put("is", it.coerceIn(com.example.model.TileInsideStyle.MIN_ICON_SIZE_DP, com.example.model.TileInsideStyle.MAX_ICON_SIZE_DP).toDouble())
                    }
                    style.labelSizeSp?.let {
                        put("ls", it.coerceIn(com.example.model.TileInsideStyle.MIN_LABEL_SIZE_SP, com.example.model.TileInsideStyle.MAX_LABEL_SIZE_SP).toDouble())
                    }
                    style.iconOffsetPaddingDp?.let {
                        put("iop", it.coerceIn(com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP, com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP).toDouble())
                    }
                    style.labelOffsetPaddingDp?.let {
                        put("lop", it.coerceIn(com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP, com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP).toDouble())
                    }
                    style.hideSubtitle?.let { put("hs", it) }
                    style.subtitlesInside?.let { put("si", it) }
                })
            }
        }
        return obj.toString()
    }

    private val _enableQqsComplicationsRow = MutableStateFlow(false)
    val enableQqsComplicationsRow: StateFlow<Boolean> = _enableQqsComplicationsRow.asStateFlow()

    private val _qqs2x1ComplicationIds = MutableStateFlow(DEFAULT_QQS_2X1_COMPLICATION_IDS)
    val qqs2x1ComplicationIds: StateFlow<List<String>> = _qqs2x1ComplicationIds.asStateFlow()

    private val _qqs2x1HorizontalLine = MutableStateFlow(false)
    val qqs2x1HorizontalLine: StateFlow<Boolean> = _qqs2x1HorizontalLine.asStateFlow()

    private val _qqs2x1PerimeterProgress = MutableStateFlow(false)
    val qqs2x1PerimeterProgress: StateFlow<Boolean> = _qqs2x1PerimeterProgress.asStateFlow()

    private val _qqs2x1ActiveCornerDp = MutableStateFlow(28.0f)
    val qqs2x1ActiveCornerDp: StateFlow<Float> = _qqs2x1ActiveCornerDp.asStateFlow()

    private val _qqs2x1InactiveCornerDp = MutableStateFlow(12.0f)
    val qqs2x1InactiveCornerDp: StateFlow<Float> = _qqs2x1InactiveCornerDp.asStateFlow()

    private val _qqs2x1TileHeightDp = MutableStateFlow(56)
    val qqs2x1TileHeightDp: StateFlow<Int> = _qqs2x1TileHeightDp.asStateFlow()

    private val _enablePanelShadows = MutableStateFlow(false)
    val enablePanelShadows: StateFlow<Boolean> = _enablePanelShadows.asStateFlow()

    private val _enablePanelTopRim = MutableStateFlow(false)
    val enablePanelTopRim: StateFlow<Boolean> = _enablePanelTopRim.asStateFlow()

    private val _enableTileTopRim = MutableStateFlow(false)
    val enableTileTopRim: StateFlow<Boolean> = _enableTileTopRim.asStateFlow()

    private val _topRimAlpha = MutableStateFlow(0.20f)
    val topRimAlpha: StateFlow<Float> = _topRimAlpha.asStateFlow()

    private val _enablePanelBottomAccentLine = MutableStateFlow(false)
    val enablePanelBottomAccentLine: StateFlow<Boolean> = _enablePanelBottomAccentLine.asStateFlow()

    private val _panelBottomAccentThickness = MutableStateFlow(4.0f)
    val panelBottomAccentThickness: StateFlow<Float> = _panelBottomAccentThickness.asStateFlow()

    private val _panelBottomAccentLength = MutableStateFlow(1.0f)
    val panelBottomAccentLength: StateFlow<Float> = _panelBottomAccentLength.asStateFlow()

    private val _panelBottomAccentSideExt = MutableStateFlow(0.0f)
    val panelBottomAccentSideExt: StateFlow<Float> = _panelBottomAccentSideExt.asStateFlow()

    private val _panelBottomAccentEndTaper = MutableStateFlow(0.0f)
    val panelBottomAccentEndTaper: StateFlow<Float> = _panelBottomAccentEndTaper.asStateFlow()

    private val _panelBottomAccentAlpha = MutableStateFlow(1.0f)
    val panelBottomAccentAlpha: StateFlow<Float> = _panelBottomAccentAlpha.asStateFlow()

    private val _panelShadowElevation = MutableStateFlow(8f)
    val panelShadowElevation: StateFlow<Float> = _panelShadowElevation.asStateFlow()

    private val _panelShadowOffsetY = MutableStateFlow(0f)
    val panelShadowOffsetY: StateFlow<Float> = _panelShadowOffsetY.asStateFlow()

    private val _panelShadowAlpha = MutableStateFlow(0.35f)
    val panelShadowAlpha: StateFlow<Float> = _panelShadowAlpha.asStateFlow()

    private val _useClearAllFab = MutableStateFlow(false)
    val useClearAllFab: StateFlow<Boolean> = _useClearAllFab.asStateFlow()

    private val _clearAllFabPosition = MutableStateFlow(ClearAllFabPosition.CENTER)
    val clearAllFabPosition: StateFlow<ClearAllFabPosition> = _clearAllFabPosition.asStateFlow()

    private val _clearAllFabShape = MutableStateFlow(ClearAllFabShape.CIRCLE)
    val clearAllFabShape: StateFlow<ClearAllFabShape> = _clearAllFabShape.asStateFlow()

    private val _clearAllFabShapeId = MutableStateFlow("circle")
    val clearAllFabShapeId: StateFlow<String> = _clearAllFabShapeId.asStateFlow()

    private val _clearAllFabIcon = MutableStateFlow(ClearAllFabIcon.CLEAR_ALL)
    val clearAllFabIcon: StateFlow<ClearAllFabIcon> = _clearAllFabIcon.asStateFlow()

    private val _clearAllFabOffsetX = MutableStateFlow(0f)
    val clearAllFabOffsetX: StateFlow<Float> = _clearAllFabOffsetX.asStateFlow()

    private val _clearAllFabOffsetY = MutableStateFlow(0f)
    val clearAllFabOffsetY: StateFlow<Float> = _clearAllFabOffsetY.asStateFlow()

    private val _clearAllFabSize = MutableStateFlow(64)
    val clearAllFabSize: StateFlow<Int> = _clearAllFabSize.asStateFlow()

    private val _enabledTileShapeId = MutableStateFlow("circle")
    val enabledTileShapeId: StateFlow<String> = _enabledTileShapeId.asStateFlow()

    private val _disabledTileShapeId = MutableStateFlow("circle")
    val disabledTileShapeId: StateFlow<String> = _disabledTileShapeId.asStateFlow()

    private val _complicationTileShapeId = MutableStateFlow("circle")
    val complicationTileShapeId: StateFlow<String> = _complicationTileShapeId.asStateFlow()

    private val _complicationTileShape = MutableStateFlow(TileShape.CIRCLE)
    val complicationTileShape: StateFlow<TileShape> = _complicationTileShape.asStateFlow()

    private val _inactiveComplicationTileShapeId = MutableStateFlow("circle")
    val inactiveComplicationTileShapeId: StateFlow<String> = _inactiveComplicationTileShapeId.asStateFlow()

    private val _inactiveComplicationTileShape = MutableStateFlow(TileShape.CIRCLE)
    val inactiveComplicationTileShape: StateFlow<TileShape> = _inactiveComplicationTileShape.asStateFlow()

    private val _complicationArcThicknessDp = MutableStateFlow(4.0f)
    val complicationArcThicknessDp: StateFlow<Float> = _complicationArcThicknessDp.asStateFlow()

    private val _enabledTileShape = MutableStateFlow(TileShape.CIRCLE)
    val enabledTileShape: StateFlow<TileShape> = _enabledTileShape.asStateFlow()

    private val _disabledTileShape = MutableStateFlow(TileShape.CIRCLE)
    val disabledTileShape: StateFlow<TileShape> = _disabledTileShape.asStateFlow()

    private val _tileShape = _enabledTileShape
    val tileShape: StateFlow<TileShape> = _tileShape.asStateFlow()

    private val _activeSquareShape = MutableStateFlow(false)
    val activeSquareShape: StateFlow<Boolean> = _activeSquareShape.asStateFlow()

    private val _tileOutlineEnabled = MutableStateFlow(false)
    val tileOutlineEnabled: StateFlow<Boolean> = _tileOutlineEnabled.asStateFlow()

    private val _tileOutlineThicknessDp = MutableStateFlow(1.2f)
    val tileOutlineThicknessDp: StateFlow<Float> = _tileOutlineThicknessDp.asStateFlow()

    private val _complicationOutlineEnabled = MutableStateFlow(false)
    val complicationOutlineEnabled: StateFlow<Boolean> = _complicationOutlineEnabled.asStateFlow()

    private val _hideQqsDragHandle = MutableStateFlow(false)
    val hideQqsDragHandle: StateFlow<Boolean> = _hideQqsDragHandle.asStateFlow()

    private val _hideQqsTiles = MutableStateFlow(false)
    val hideQqsTiles: StateFlow<Boolean> = _hideQqsTiles.asStateFlow()

    private val _hideQqsEmptyNotifLabels = MutableStateFlow(false)
    val hideQqsEmptyNotifLabels: StateFlow<Boolean> = _hideQqsEmptyNotifLabels.asStateFlow()

    private val _dragHandleVerticalOffset = MutableStateFlow(4f)
    val dragHandleVerticalOffset: StateFlow<Float> = _dragHandleVerticalOffset.asStateFlow()

    private val _dragHandleLength = MutableStateFlow(36f)
    val dragHandleLength: StateFlow<Float> = _dragHandleLength.asStateFlow()

    private val _showCarrier = MutableStateFlow(true)
    val showCarrier: StateFlow<Boolean> = _showCarrier.asStateFlow()

    private val _showCarrierDivider = MutableStateFlow(true)
    val showCarrierDivider: StateFlow<Boolean> = _showCarrierDivider.asStateFlow()

    private val _hideCarrierInExpanded = MutableStateFlow(false)
    val hideCarrierInExpanded: StateFlow<Boolean> = _hideCarrierInExpanded.asStateFlow()

    private val _brightnessAtBottom = MutableStateFlow(false)
    val brightnessAtBottom: StateFlow<Boolean> = _brightnessAtBottom.asStateFlow()

    private val _brightnessInQqs = MutableStateFlow(false)
    val brightnessInQqs: StateFlow<Boolean> = _brightnessInQqs.asStateFlow()

    private val _hideBrightnessSlider = MutableStateFlow(false)
    val hideBrightnessSlider: StateFlow<Boolean> = _hideBrightnessSlider.asStateFlow()

    private val _hideBrightnessPercentage = MutableStateFlow(false)
    val hideBrightnessPercentage: StateFlow<Boolean> = _hideBrightnessPercentage.asStateFlow()

    private val _hideBrightnessIcon = MutableStateFlow(false)
    val hideBrightnessIcon: StateFlow<Boolean> = _hideBrightnessIcon.asStateFlow()

    private val _showBrightnessPlusMinus = MutableStateFlow(false)
    val showBrightnessPlusMinus: StateFlow<Boolean> = _showBrightnessPlusMinus.asStateFlow()

    private val _showBrightnessControlsBackground = MutableStateFlow(false)
    val showBrightnessControlsBackground: StateFlow<Boolean> = _showBrightnessControlsBackground.asStateFlow()

    private val _minBrightness = MutableStateFlow(1)
    val minBrightness: StateFlow<Int> = _minBrightness.asStateFlow()

    private val _maxBrightness = MutableStateFlow(2047)
    val maxBrightness: StateFlow<Int> = _maxBrightness.asStateFlow()

    private val _progressBarStyle = MutableStateFlow(ProgressBarStyle.DEFAULT)
    val progressBarStyle: StateFlow<ProgressBarStyle> = _progressBarStyle.asStateFlow()

    private val _wavyProgressBars = MutableStateFlow(false)
    val wavyProgressBars: StateFlow<Boolean> = _wavyProgressBars.asStateFlow()

    private val _enableContainerBlur = MutableStateFlow(false)
    val enableContainerBlur: StateFlow<Boolean> = _enableContainerBlur.asStateFlow()

    private val _blurOnlyBehindQsCard = MutableStateFlow(false)
    val blurOnlyBehindQsCard: StateFlow<Boolean> = _blurOnlyBehindQsCard.asStateFlow()

    private val _enableNotificationBlur = MutableStateFlow(true)
    val enableNotificationBlur: StateFlow<Boolean> = _enableNotificationBlur.asStateFlow()

    private val _containerBlurRadiusDp = MutableStateFlow(24f)
    val containerBlurRadiusDp: StateFlow<Float> = _containerBlurRadiusDp.asStateFlow()

    private val _containerBlurTransparency = MutableStateFlow(0f)
    val containerBlurTransparency: StateFlow<Float> = _containerBlurTransparency.asStateFlow()

    private val _qsTransparency = MutableStateFlow(0f)
    val qsTransparency: StateFlow<Float> = _qsTransparency.asStateFlow()

    private val _notificationTransparency = MutableStateFlow(0f)
    val notificationTransparency: StateFlow<Float> = _notificationTransparency.asStateFlow()

    private val _glassPerformanceMode = MutableStateFlow(false)
    val glassPerformanceMode: StateFlow<Boolean> = _glassPerformanceMode.asStateFlow()

    private val _invisibleStatusBarTrigger = MutableStateFlow(false)
    val invisibleStatusBarTrigger: StateFlow<Boolean> = _invisibleStatusBarTrigger.asStateFlow()

    private val _forceImmersiveTrigger = MutableStateFlow(false)
    val forceImmersiveTrigger: StateFlow<Boolean> = _forceImmersiveTrigger.asStateFlow()

    private val _overrideSystemQs = MutableStateFlow(false)
    val overrideSystemQs: StateFlow<Boolean> = _overrideSystemQs.asStateFlow()

    private val _strictShadeDetection = MutableStateFlow(false)
    val strictShadeDetection: StateFlow<Boolean> = _strictShadeDetection.asStateFlow()

    private val _autoSystemPanelClosing = MutableStateFlow(android.os.Build.VERSION.SDK_INT in 31..35)
    val autoSystemPanelClosing: StateFlow<Boolean> = _autoSystemPanelClosing.asStateFlow()

    private val _detectorCooldownMs = MutableStateFlow(280)
    val detectorCooldownMs: StateFlow<Int> = _detectorCooldownMs.asStateFlow()

    private val _panelReplacementDelayMs = MutableStateFlow(0)
    val panelReplacementDelayMs: StateFlow<Int> = _panelReplacementDelayMs.asStateFlow()

    private val defaultWhitelist = setOf(
        "com.android.systemui",
        "com.google.android.systemui",
        "com.miui.systemui",
        "com.samsung.android.systemui",
        "com.nothing.systemui",
        "com.oneplus.systemui",
        "com.oppo.systemui",
        "com.vivo.systemui",
        "com.motorola.systemui",
        "com.transsion.systemui",
        "com.realme.systemui",
        "com.asus.systemui",
        "com.huawei.systemui",
        "com.honor.systemui",
        "com.sony.systemui",
        "com.lge.systemui"
    )

    private val _stockShadeWhitelist = MutableStateFlow<Set<String>>(defaultWhitelist)
    val stockShadeWhitelist: StateFlow<Set<String>> = _stockShadeWhitelist.asStateFlow()

    private val _customBlacklistPackages = MutableStateFlow<Set<String>>(emptySet())
    val customBlacklistPackages: StateFlow<Set<String>> = _customBlacklistPackages.asStateFlow()

    private val _customBlacklistClasses = MutableStateFlow<Set<String>>(emptySet())
    val customBlacklistClasses: StateFlow<Set<String>> = _customBlacklistClasses.asStateFlow()

    private val _forceShowMediaPreview = MutableStateFlow(false)
    val forceShowMediaPreview: StateFlow<Boolean> = _forceShowMediaPreview.asStateFlow()

    private val _endlessRootMode = MutableStateFlow(false)
    val endlessRootMode: StateFlow<Boolean> = _endlessRootMode.asStateFlow()

    private val _showMediaInNotificationContainer = MutableStateFlow(false)
    val showMediaInNotificationContainer: StateFlow<Boolean> = _showMediaInNotificationContainer.asStateFlow()

    private val _mediaNotificationStyle = MutableStateFlow(MediaNotificationStyle.ANDROID_10)
    val mediaNotificationStyle: StateFlow<MediaNotificationStyle> = _mediaNotificationStyle.asStateFlow()

    private val _useMediaArtworkColors = MutableStateFlow(true)
    val useMediaArtworkColors: StateFlow<Boolean> = _useMediaArtworkColors.asStateFlow()

    private val _backupImportedCounter = MutableStateFlow(0)
    val backupImportedCounter: StateFlow<Int> = _backupImportedCounter.asStateFlow()

    fun notifyBackupImported() {
        _backupImportedCounter.value += 1
    }

    private val initLock = Any()
    @Volatile
    private var isPrefsInitialized = false

    fun init(context: Context, forceRefresh: Boolean = false) {
        if (isPrefsInitialized && !forceRefresh) return
        synchronized(initLock) {
            if (isPrefsInitialized && !forceRefresh) return
            val appContext = context.applicationContext
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val themeSaved = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.id)
        _themeMode.value = ThemeMode.fromId(themeSaved)
        _followLegacySystemAccent.value = prefs.getBoolean(KEY_FOLLOW_LEGACY_SYSTEM_ACCENT, false)
        _legacyOverlayOverSystemBars.value = prefs.getBoolean(KEY_LEGACY_OVERLAY_OVER_SYSTEM_BARS, false)
        _material2SettingsDesign.value = prefs.getBoolean(KEY_MATERIAL2_SETTINGS_DESIGN, false)
        val saved = prefs.getString(KEY_GRID_LAYOUT, QsGridLayout.DEFAULT.id)
        _gridLayout.value = QsGridLayout.fromId(saved)
        val savedTileSize = prefs.getInt(KEY_QQS_TILE_SIZE, 48)
        _qqsTileSize.value = if (savedTileSize in 32..72) savedTileSize else 48
        _qqsTileCount.value = prefs.getInt(KEY_QQS_TILE_COUNT, 6)
        _qqsCustomTileIds.value = parseQqsCustomTileIds(getSafeString(prefs, KEY_QQS_CUSTOM_TILE_IDS, null))
        _qqsTileCellSpans.value = parseTileCellSpansJson(getSafeString(prefs, KEY_QQS_TILE_CELL_SPANS, null))
        _qqsAdvancedTilePositions.value = parseAdvancedTilePositionsJson(getSafeString(prefs, KEY_QQS_ADVANCED_TILE_POSITIONS, null))
        _qqsRowCount.value = prefs.getInt(KEY_QQS_ROW_COUNT, DEFAULT_QQS_ROW_COUNT).coerceIn(MIN_QQS_ROW_COUNT, MAX_QQS_ROW_COUNT)
        _qqsPageRowHeights.value = parseAdvancedPageRowHeightsJson(getSafeString(prefs, KEY_QQS_PAGE_ROW_HEIGHTS, null))
        _qqsPageLayerOrders.value = parsePageLayerOrdersJson(getSafeString(prefs, KEY_QQS_PAGE_LAYER_ORDERS, null))
        _qqsCustomLayoutEnabled.value = prefs.getBoolean(KEY_QQS_CUSTOM_LAYOUT_ENABLED, false) ||
            _qqsCustomTileIds.value.isNotEmpty() ||
            _qqsTileCellSpans.value.isNotEmpty() ||
            _qqsAdvancedTilePositions.value.isNotEmpty() ||
            _qqsRowCount.value > DEFAULT_QQS_ROW_COUNT
        _qqsGlobalTileSettings.value = QqsGlobalTileSettings.fromJsonString(
            getSafeString(prefs, KEY_QQS_GLOBAL_TILE_SETTINGS, null)
        )
        _qsLandscapeLayout.value = QsLandscapeLayoutConfig.fromJsonString(
            getSafeString(prefs, KEY_QS_LANDSCAPE_LAYOUT, null)
        )
        val editPosSaved = prefs.getString(KEY_EDIT_BUTTON_POSITION, EditButtonPosition.FOOTER.id)
        _editButtonPosition.value = EditButtonPosition.fromId(editPosSaved)

        val savedDatePos = prefs.getString(KEY_DATE_POSITION, null)
        if (savedDatePos != null) {
            _datePosition.value = DatePosition.fromId(savedDatePos)
            _showDateInQqsHeader.value = (_datePosition.value == DatePosition.NEXT_TO_TIME)
        } else {
            val legacyInline = prefs.getBoolean(KEY_SHOW_DATE_IN_QQS_HEADER, false)
            _datePosition.value = if (legacyInline) DatePosition.NEXT_TO_TIME else DatePosition.BELOW_TIME
            _showDateInQqsHeader.value = legacyInline
        }

        val savedBatteryLoc = prefs.getString("battery_percentage_location", BatteryPercentageLocation.HEADER.id)
        _batteryPercentageLocation.value = BatteryPercentageLocation.fromId(savedBatteryLoc)

        val savedIndicatorIconsPos = prefs.getString(KEY_INDICATOR_ICONS_POSITION, IndicatorIconsPosition.ABOVE_BATTERY.id)
        _indicatorIconsPosition.value = IndicatorIconsPosition.fromId(savedIndicatorIconsPos)

        val savedSettingsLoc = prefs.getString("settings_icon_location", SettingsIconLocation.EXPANDED_QS.id)
        _settingsIconLocation.value = SettingsIconLocation.fromId(savedSettingsLoc)

        _disableClearAllBackground.value = prefs.getBoolean(KEY_DISABLE_CLEAR_ALL_BG, false)
        _disableClearAllLabel.value = prefs.getBoolean(KEY_DISABLE_CLEAR_ALL_LABEL, false)
        _clearAllIconSize.value = prefs.getInt(KEY_CLEAR_ALL_ICON_SIZE, 24)
        _enableQqsHorizontalScroll.value = prefs.getBoolean(KEY_ENABLE_QQS_HORIZONTAL_SCROLL, false)
        _experimentalAdvancedEditMode.value = prefs.getBoolean(KEY_EXPERIMENTAL_ADVANCED_EDIT_MODE, false)
        _tileCellSpans.value = parseTileCellSpansJson(getSafeString(prefs, KEY_TILE_CELL_SPANS, null))
        _largeTileStyles.value = parseLargeTileStylesJson(getSafeString(prefs, KEY_LARGE_TILE_STYLES, null))
        _globalTileStyle.value = parseSingleLargeTileStyleJson(getSafeString(prefs, KEY_GLOBAL_TILE_STYLE, null))
        _tileCustomShapes.value = parseTileCustomShapesJson(getSafeString(prefs, KEY_TILE_CUSTOM_SHAPES, null))
        _tileCustomInactiveShapes.value = parseTileCustomShapesJson(getSafeString(prefs, KEY_TILE_CUSTOM_INACTIVE_SHAPES, null))
        _replaceCustomXmlWithRoundedShape.value = prefs.getBoolean(KEY_REPLACE_XML_WITH_ROUNDED_SHAPE, false)
        _globalTileActiveCornerDp.value = prefs.getFloat(KEY_GLOBAL_TILE_ACTIVE_CORNER_DP, 22.0f).coerceIn(0f, MAX_TILE_CORNER_DP)
        _globalTileInactiveCornerDp.value = prefs.getFloat(KEY_GLOBAL_TILE_INACTIVE_CORNER_DP, 22.0f).coerceIn(0f, MAX_TILE_CORNER_DP)
        _tileCornerStyles.value = parseTileCornerStylesJson(getSafeString(prefs, KEY_TILE_CORNER_STYLES, null))
        _tileInsideStyles.value = parseTileInsideStylesJson(getSafeString(prefs, KEY_TILE_INSIDE_STYLES, null))
        _qqsLargeTileStyles.value = parseLargeTileStylesJson(getSafeString(prefs, KEY_QQS_LARGE_TILE_STYLES, null))
        _qqsTileCustomShapes.value = parseTileCustomShapesJson(getSafeString(prefs, KEY_QQS_TILE_CUSTOM_SHAPES, null))
        _qqsTileCustomInactiveShapes.value = parseTileCustomShapesJson(getSafeString(prefs, KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES, null))
        _qqsTileCornerStyles.value = parseTileCornerStylesJson(getSafeString(prefs, KEY_QQS_TILE_CORNER_STYLES, null))
        _qqsTileInsideStyles.value = parseTileInsideStylesJson(getSafeString(prefs, KEY_QQS_TILE_INSIDE_STYLES, null))
        _tileInsideIconPosition.value = TileInsideIconPosition.fromId(getSafeString(prefs, KEY_TILE_INSIDE_ICON_POSITION, null))
        _tileIconBgEnabled.value = prefs.getBoolean(KEY_TILE_ICON_BG_ENABLED, false)
        _tileIconBgUseRounded.value = prefs.getBoolean(KEY_TILE_ICON_BG_USE_ROUNDED, true)
        _tileIconBgCornerDp.value = prefs.getFloat(KEY_TILE_ICON_BG_CORNER_DP, 12.0f).coerceIn(0f, 28f)
        _tileIconBgShapeId.value = getSafeString(prefs, KEY_TILE_ICON_BG_SHAPE_ID, "circle")?.ifBlank { "circle" } ?: "circle"
        _tileIconBgStyle.value = TileIconBgStyle.fromId(getSafeString(prefs, KEY_TILE_ICON_BG_STYLE, null))
        _tileLabelsInside.value = prefs.getBoolean(KEY_TILE_LABELS_INSIDE, false)
        _hideTileSubtitles.value = prefs.getBoolean(KEY_HIDE_TILE_SUBTITLES, false)
        _tileSubtitlesInside.value = prefs.getBoolean(KEY_TILE_SUBTITLES_INSIDE, false)
        _tileInsideLabelPosition.value = TileInsideLabelPosition.fromId(getSafeString(prefs, KEY_TILE_INSIDE_LABEL_POSITION, null))
        _tileInsideIconSizeDp.value = prefs.getFloat(KEY_TILE_INSIDE_ICON_SIZE_DP, com.example.model.TileInsideStyle.DEFAULT_ICON_SIZE_DP)
            .coerceIn(com.example.model.TileInsideStyle.MIN_ICON_SIZE_DP, com.example.model.TileInsideStyle.MAX_ICON_SIZE_DP)
        _tileInsideLabelSizeSp.value = prefs.getFloat(KEY_TILE_INSIDE_LABEL_SIZE_SP, com.example.model.TileInsideStyle.DEFAULT_LABEL_SIZE_SP)
            .coerceIn(com.example.model.TileInsideStyle.MIN_LABEL_SIZE_SP, com.example.model.TileInsideStyle.MAX_LABEL_SIZE_SP)
        _tileInsideIconOffsetPaddingDp.value = prefs.getFloat(KEY_TILE_INSIDE_ICON_OFFSET_PADDING_DP, com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP)
            .coerceIn(com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP, com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP)
        _tileInsideLabelOffsetPaddingDp.value = prefs.getFloat(KEY_TILE_INSIDE_LABEL_OFFSET_PADDING_DP, com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP)
            .coerceIn(com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP, com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP)
        _advancedTileSpacingDp.value = prefs.getFloat(KEY_ADVANCED_TILE_SPACING_DP, DEFAULT_ADVANCED_TILE_SPACING_DP)
            .coerceIn(MIN_ADVANCED_TILE_SPACING_DP, MAX_ADVANCED_TILE_SPACING_DP)
        val rawTileHeight = prefs.getFloat(KEY_ADVANCED_TILE_HEIGHT_DP, AUTO_ADVANCED_TILE_HEIGHT_DP)
        _advancedTileHeightDp.value = if (rawTileHeight <= 0.5f) AUTO_ADVANCED_TILE_HEIGHT_DP else rawTileHeight.coerceIn(MIN_ADVANCED_TILE_HEIGHT_DP, MAX_ADVANCED_TILE_HEIGHT_DP)
        _advancedAdditionalRows.value = prefs.getInt(KEY_ADVANCED_ADDITIONAL_ROWS, DEFAULT_ADVANCED_ADDITIONAL_ROWS)
            .coerceIn(MIN_ADVANCED_ADDITIONAL_ROWS, MAX_ADVANCED_ADDITIONAL_ROWS)
        _advancedSeparateRowHeight.value = prefs.getBoolean(KEY_ADVANCED_SEPARATE_ROW_HEIGHT, false)
        _advancedPageRowHeights.value = parseAdvancedPageRowHeightsJson(getSafeString(prefs, KEY_ADVANCED_PAGE_ROW_HEIGHTS, null))
        _advancedPageLayerOrders.value = parsePageLayerOrdersJson(getSafeString(prefs, KEY_ADVANCED_PAGE_LAYER_ORDERS, null))
        _advancedAllowOverlapEditing.value = prefs.getBoolean(KEY_ADVANCED_ALLOW_OVERLAP_EDITING, false)
        _advancedTilePositions.value = parseAdvancedTilePositionsJson(getSafeString(prefs, KEY_ADVANCED_TILE_POSITIONS, null))
        _brightnessTileSliderStyle.value = BrightnessTileSliderStyle.fromId(getSafeString(prefs, KEY_BRIGHTNESS_TILE_SLIDER_STYLE, null))
        _volumeTileSliderStyle.value = BrightnessTileSliderStyle.fromId(getSafeString(prefs, KEY_VOLUME_TILE_SLIDER_STYLE, null))
        _volume2x2Variant.value = Volume2x2Variant.fromId(getSafeString(prefs, KEY_VOLUME_2X2_VARIANT, null))
        _media4x1Config.value = Media4x1Config(
            hideArtwork = prefs.getBoolean(KEY_MEDIA_4X1_HIDE_ARTWORK, false),
            showPrevButton = prefs.getBoolean(KEY_MEDIA_4X1_SHOW_PREV, false),
            showPlayPauseButton = prefs.getBoolean(KEY_MEDIA_4X1_SHOW_PLAY_PAUSE, true),
            showNextButton = prefs.getBoolean(KEY_MEDIA_4X1_SHOW_NEXT, false)
        )
        _batteryComplicationCornerDp.value = prefs.getFloat(
            KEY_BATTERY_COMPLICATION_CORNER_DP,
            DEFAULT_BATTERY_COMPLICATION_CORNER_DP
        ).coerceIn(0f, 20f)
        _appWidgetRemoveBackground.value = prefs.getBoolean(KEY_APP_WIDGET_REMOVE_BACKGROUND, false)
        _appWidgetContentPaddingDp.value = prefs.getFloat(
            KEY_APP_WIDGET_CONTENT_PADDING_DP,
            DEFAULT_APP_WIDGET_CONTENT_PADDING_DP
        ).coerceIn(MIN_APP_WIDGET_CONTENT_PADDING_DP, MAX_APP_WIDGET_CONTENT_PADDING_DP)
        _appWidgetWidthScale.value = prefs.getFloat(
            KEY_APP_WIDGET_WIDTH_SCALE,
            DEFAULT_TILE_WIDTH_SCALE
        ).coerceIn(MIN_TILE_WIDTH_SCALE, MAX_TILE_WIDTH_SCALE)
        _hideWidgetSubtitles.value = prefs.getBoolean(KEY_APP_WIDGET_HIDE_SUBTITLES, true)
        _complicationWidthScale.value = prefs.getFloat(
            KEY_COMPLICATION_WIDTH_SCALE,
            DEFAULT_TILE_WIDTH_SCALE
        ).coerceIn(MIN_TILE_WIDTH_SCALE, MAX_COMPLICATION_WIDTH_SCALE)
        _enableQqsComplicationsRow.value = prefs.getBoolean(KEY_ENABLE_QQS_COMPLICATIONS_ROW, false)
        val savedQqs2x1Ids = prefs.getString(KEY_QQS_2X1_COMPLICATION_IDS, null)
        _qqs2x1ComplicationIds.value = if (!savedQqs2x1Ids.isNullOrBlank()) {
            savedQqs2x1Ids.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { DEFAULT_QQS_2X1_COMPLICATION_IDS }
        } else {
            DEFAULT_QQS_2X1_COMPLICATION_IDS
        }
        _qqs2x1HorizontalLine.value = prefs.getBoolean(KEY_QQS_2X1_HORIZONTAL_LINE, false)
        _qqs2x1PerimeterProgress.value = prefs.getBoolean(KEY_QQS_2X1_PERIMETER_PROGRESS, false)
        _qqs2x1ActiveCornerDp.value = prefs.getFloat(KEY_QQS_2X1_ACTIVE_CORNER_DP, 28.0f).coerceIn(0.0f, 40.0f)
        _qqs2x1InactiveCornerDp.value = prefs.getFloat(KEY_QQS_2X1_INACTIVE_CORNER_DP, 12.0f).coerceIn(0.0f, 40.0f)
        _qqs2x1TileHeightDp.value = prefs.getInt(KEY_QQS_2X1_TILE_HEIGHT_DP, 56).coerceIn(40, 84)
        _enablePanelShadows.value = prefs.getBoolean(KEY_ENABLE_PANEL_SHADOWS, false)
        _enablePanelTopRim.value = prefs.getBoolean(KEY_ENABLE_PANEL_TOP_RIM, false)
        _enableTileTopRim.value = prefs.getBoolean(KEY_ENABLE_TILE_TOP_RIM, false)
        _topRimAlpha.value = prefs.getFloat(KEY_TOP_RIM_ALPHA, 0.20f).coerceIn(0.05f, 0.30f)
        _enablePanelBottomAccentLine.value = prefs.getBoolean(KEY_ENABLE_PANEL_BOTTOM_ACCENT_LINE, false)
        _panelBottomAccentThickness.value = prefs.getFloat(KEY_PANEL_BOTTOM_ACCENT_THICKNESS, 4.0f).coerceIn(1.0f, 14.0f)
        _panelBottomAccentLength.value = prefs.getFloat(KEY_PANEL_BOTTOM_ACCENT_LENGTH, 1.0f).coerceIn(0.20f, 1.0f)
        _panelBottomAccentSideExt.value = prefs.getFloat(KEY_PANEL_BOTTOM_ACCENT_SIDE_EXT, 0.0f).coerceIn(0.0f, 32.0f)
        _panelBottomAccentEndTaper.value = prefs.getFloat(KEY_PANEL_BOTTOM_ACCENT_END_TAPER, 0.0f).coerceIn(0.0f, 1.0f)
        _panelBottomAccentAlpha.value = prefs.getFloat(KEY_PANEL_BOTTOM_ACCENT_ALPHA, 1.0f).coerceIn(0.10f, 1.0f)
        _panelShadowElevation.value = prefs.getFloat(KEY_PANEL_SHADOW_ELEVATION, 8f)
        _panelShadowOffsetY.value = prefs.getFloat(KEY_PANEL_SHADOW_OFFSET_Y, 0f)
        _panelShadowAlpha.value = prefs.getFloat(KEY_PANEL_SHADOW_ALPHA, 0.35f)
        _useClearAllFab.value = prefs.getBoolean(KEY_USE_CLEAR_ALL_FAB, false)
        _clearAllFabPosition.value = ClearAllFabPosition.fromId(prefs.getString(KEY_CLEAR_ALL_FAB_POSITION, null))
        _clearAllFabShape.value = ClearAllFabShape.fromId(prefs.getString(KEY_CLEAR_ALL_FAB_SHAPE, null))
        val savedFabShapeId = prefs.getString(KEY_CLEAR_ALL_FAB_SHAPE_ID, null)
            ?: prefs.getString(KEY_CLEAR_ALL_FAB_SHAPE, "circle") ?: "circle"
        _clearAllFabShapeId.value = savedFabShapeId
        _clearAllFabIcon.value = ClearAllFabIcon.fromId(prefs.getString(KEY_CLEAR_ALL_FAB_ICON, null))
        _clearAllFabOffsetX.value = prefs.getFloat(KEY_CLEAR_ALL_FAB_OFFSET_X, 0f)
        _clearAllFabOffsetY.value = prefs.getFloat(KEY_CLEAR_ALL_FAB_OFFSET_Y, 0f)
        _clearAllFabSize.value = prefs.getInt(KEY_CLEAR_ALL_FAB_SIZE, 64)
        com.example.ui.shape.QsShapeManager.init(context)
        val savedEnabledTileShape = prefs.getString(KEY_ENABLED_TILE_SHAPE, null) ?: prefs.getString(KEY_TILE_SHAPE, null)
        if (savedEnabledTileShape != null) {
            _enabledTileShapeId.value = savedEnabledTileShape
            val shape = TileShape.fromId(savedEnabledTileShape)
            _enabledTileShape.value = shape
            _activeSquareShape.value = (shape == TileShape.SQUIRCLE || shape == TileShape.SQUARE)
        } else {
            val legacySquare = prefs.getBoolean(KEY_ACTIVE_SQUARE_SHAPE, false)
            _activeSquareShape.value = legacySquare
            val shape = if (legacySquare) TileShape.SQUIRCLE else TileShape.CIRCLE
            _enabledTileShape.value = shape
            _enabledTileShapeId.value = shape.id
        }
        val savedDisabledTileShape = prefs.getString(KEY_DISABLED_TILE_SHAPE, null)
        if (savedDisabledTileShape != null) {
            _disabledTileShapeId.value = savedDisabledTileShape
            _disabledTileShape.value = TileShape.fromId(savedDisabledTileShape)
        } else {
            _disabledTileShapeId.value = "circle"
            _disabledTileShape.value = TileShape.CIRCLE
        }
        val savedComplicationShape = try {
            prefs.getString(KEY_COMPLICATION_TILE_SHAPE, null) ?: "circle"
        } catch (_: ClassCastException) {
            prefs.edit().putString(KEY_COMPLICATION_TILE_SHAPE, "circle").apply()
            "circle"
        }
        _complicationTileShapeId.value = savedComplicationShape
        _complicationTileShape.value = TileShape.fromId(savedComplicationShape)
        val savedInactiveComplicationShape = try {
            prefs.getString(KEY_INACTIVE_COMPLICATION_TILE_SHAPE, null) ?: "circle"
        } catch (_: ClassCastException) {
            prefs.edit().putString(KEY_INACTIVE_COMPLICATION_TILE_SHAPE, "circle").apply()
            "circle"
        }
        _inactiveComplicationTileShapeId.value = savedInactiveComplicationShape
        _inactiveComplicationTileShape.value = TileShape.fromId(savedInactiveComplicationShape)
        _complicationArcThicknessDp.value = prefs.getFloat(KEY_COMPLICATION_ARC_THICKNESS, 4.0f).coerceIn(1.0f, 8.0f)
        _footerIconBackground.value = prefs.getBoolean(KEY_FOOTER_ICON_BACKGROUND, false)
        _footerOuterSpacing.value = prefs.getBoolean(KEY_FOOTER_OUTER_SPACING, false)
        _footerOuterCorner.value = prefs.getFloat(KEY_FOOTER_OUTER_CORNER, 10.0f)
        _footerInnerCorner.value = prefs.getFloat(KEY_FOOTER_INNER_CORNER, 3.0f)
        _footerSpacing.value = prefs.getFloat(KEY_FOOTER_SPACING, 3.0f)
        _dateBackgroundEnabled.value = prefs.getBoolean(KEY_DATE_BACKGROUND_ENABLED, false)
        _dateBackgroundCorner.value = prefs.getFloat(KEY_DATE_BACKGROUND_CORNER, 10.0f).coerceIn(0f, 24f)
        _batteryBackgroundEnabled.value = prefs.getBoolean(KEY_BATTERY_BACKGROUND_ENABLED, false)
        _batteryBackgroundCorner.value = prefs.getFloat(KEY_BATTERY_BACKGROUND_CORNER, 10.0f).coerceIn(0f, 24f)
        _clockBackgroundEnabled.value = prefs.getBoolean(KEY_CLOCK_BACKGROUND_ENABLED, false)
        _clockBackgroundCorner.value = prefs.getFloat(KEY_CLOCK_BACKGROUND_CORNER, 10.0f).coerceIn(0f, 24f)
        _headerClockStyle.value = HeaderClockStyle.fromId(getSafeString(prefs, KEY_HEADER_CLOCK_STYLE, HeaderClockStyle.DEFAULT.id))
        _headerDateStyle.value = HeaderDateStyle.fromId(getSafeString(prefs, KEY_HEADER_DATE_STYLE, HeaderDateStyle.DEFAULT.id))
        _batteryIndicatorStyle.value = BatteryIndicatorStyle.fromId(getSafeString(prefs, KEY_BATTERY_INDICATOR_STYLE, BatteryIndicatorStyle.DEFAULT.id))
        _batteryIndicatorSizeScale.value = prefs.getFloat(KEY_BATTERY_INDICATOR_SIZE_SCALE, 1.0f).coerceIn(0.65f, 1.50f)
        _headerClockSizeScale.value = prefs.getFloat(KEY_HEADER_CLOCK_SIZE_SCALE, 1.0f).coerceIn(0.65f, 1.50f)
        _headerDateSizeScale.value = prefs.getFloat(KEY_HEADER_DATE_SIZE_SCALE, 1.0f).coerceIn(0.65f, 1.50f)
        _headerAnalogShowDigital.value = prefs.getBoolean(KEY_HEADER_ANALOG_SHOW_DIGITAL, false)
        _headerClockDateSpacingDp.value = Math.round(prefs.getFloat(KEY_HEADER_CLOCK_DATE_SPACING_DP, 4.0f).coerceIn(0f, 32f)).toFloat()
        _carrierBackgroundEnabled.value = prefs.getBoolean(KEY_CARRIER_BACKGROUND_ENABLED, false)
        _carrierBackgroundCorner.value = prefs.getFloat(KEY_CARRIER_BACKGROUND_CORNER, 10.0f).coerceIn(0f, 24f)
        _indicatorIconsBackgroundEnabled.value = prefs.getBoolean(KEY_INDICATOR_ICONS_BACKGROUND_ENABLED, false)
        _indicatorIconsBackgroundCorner.value = prefs.getFloat(KEY_INDICATOR_ICONS_BACKGROUND_CORNER, 10.0f).coerceIn(0f, 24f)
        _indicatorIconsStyle.value = IndicatorIconsStyle.fromId(getSafeString(prefs, KEY_INDICATOR_ICONS_STYLE, IndicatorIconsStyle.DEFAULT.id))
        _indicatorIconsSizeScale.value = prefs.getFloat(KEY_INDICATOR_ICONS_SIZE_SCALE, 1.0f).coerceIn(0.65f, 1.50f)
        _batteryIndicatorIconsDistanceDp.value = Math.round(prefs.getFloat(KEY_BATTERY_INDICATOR_ICONS_DISTANCE_DP, 2.0f).coerceIn(0f, 24f)).toFloat()
        _qqsCarrierSizeScale.value = prefs.getFloat(KEY_QQS_CARRIER_SIZE_SCALE, 1.0f).coerceIn(0.65f, 1.50f)
        _qqsExpandButtonSizeScale.value = prefs.getFloat(KEY_QQS_EXPAND_BUTTON_SIZE_SCALE, 1.0f).coerceIn(0.65f, 1.50f)
        _qsPageIndicatorStyle.value = QsPageIndicatorStyle.fromId(prefs.getString(KEY_QS_PAGE_INDICATOR_STYLE, null))
        _piActiveLineThickness.value = prefs.getFloat(KEY_PI_ACTIVE_LINE_THICKNESS, 4.0f).coerceIn(1f, 10f)
        _piInactiveLineThickness.value = prefs.getFloat(KEY_PI_INACTIVE_LINE_THICKNESS, 3.0f).coerceIn(1f, 10f)
        _piActiveLineWidth.value = prefs.getFloat(KEY_PI_ACTIVE_LINE_WIDTH, 22.0f).coerceIn(8f, 48f)
        _piInactiveLineWidth.value = prefs.getFloat(KEY_PI_INACTIVE_LINE_WIDTH, 12.0f).coerceIn(4f, 32f)
        _piActiveDotRadius.value = prefs.getFloat(KEY_PI_ACTIVE_DOT_RADIUS, 3.5f).coerceIn(1.5f, 8f)
        _piInactiveDotRadius.value = prefs.getFloat(KEY_PI_INACTIVE_DOT_RADIUS, 2.5f).coerceIn(1.0f, 6f)
        _piActiveSlidingThickness.value = prefs.getFloat(KEY_PI_ACTIVE_SLIDING_THICKNESS, 4.0f).coerceIn(1f, 12f)
        _piInactiveSlidingThickness.value = prefs.getFloat(KEY_PI_INACTIVE_SLIDING_THICKNESS, 4.0f).coerceIn(1f, 12f)
        _qsTilePressAnimation.value = QsTilePressAnimation.fromId(prefs.getString(KEY_QS_TILE_PRESS_ANIMATION, null))
        _qsTileRippleEffect.value = QsTileRippleEffect.fromId(prefs.getString(KEY_QS_TILE_RIPPLE_EFFECT, null))
        _notificationExpandStyle.value = NotificationExpandButtonStyle.fromId(prefs.getString(KEY_NOTIFICATION_EXPAND_STYLE, null))
        _notificationQuickActionStyle.value = NotificationQuickActionStyle.fromId(prefs.getString(KEY_NOTIFICATION_QUICK_ACTION_STYLE, null))
        _qsTilePressBounceScale.value = prefs.getFloat(KEY_QS_PRESS_BOUNCE_SCALE, 0.90f).coerceIn(0.72f, 0.98f)
        _qsTilePressBounceBounciness.value = prefs.getFloat(KEY_QS_PRESS_BOUNCE_BOUNCINESS, 0.60f).coerceIn(0.0f, 1.0f)
        _qsTilePressBounceDurationMs.value = prefs.getFloat(KEY_QS_PRESS_BOUNCE_DURATION_MS, 150f).coerceIn(80f, 320f)
        _qsTilePressSqueezeScaleY.value = prefs.getFloat(KEY_QS_PRESS_SQUEEZE_SCALE_Y, 0.86f).coerceIn(0.72f, 0.96f)
        _qsTilePressSqueezeScaleX.value = prefs.getFloat(KEY_QS_PRESS_SQUEEZE_SCALE_X, 1.08f).coerceIn(1.00f, 1.20f)
        _qsTilePressSqueezeBounciness.value = prefs.getFloat(KEY_QS_PRESS_SQUEEZE_BOUNCINESS, 0.65f).coerceIn(0.0f, 1.0f)
        _qsTilePressTiltAngle.value = prefs.getFloat(KEY_QS_PRESS_TILT_ANGLE, 14f).coerceIn(4f, 24f)
        _qsTilePressTiltScale.value = prefs.getFloat(KEY_QS_PRESS_TILT_SCALE, 0.94f).coerceIn(0.84f, 1.00f)
        _qsTilePressTiltDepthDp.value = prefs.getFloat(KEY_QS_PRESS_TILT_DEPTH_DP, 3.0f).coerceIn(0f, 8f)
        _qsTilePressGlowIntensity.value = prefs.getFloat(KEY_QS_PRESS_GLOW_INTENSITY, 0.55f).coerceIn(0.15f, 0.95f)
        _qsTilePressGlowScale.value = prefs.getFloat(KEY_QS_PRESS_GLOW_SCALE, 0.95f).coerceIn(0.82f, 1.00f)
        _qsTilePressGlowDurationMs.value = prefs.getFloat(KEY_QS_PRESS_GLOW_DURATION_MS, 240f).coerceIn(120f, 450f)
        _qsTilePressWobbleAngle.value = prefs.getFloat(KEY_QS_PRESS_WOBBLE_ANGLE, 7f).coerceIn(2f, 16f)
        _qsTilePressWobbleScale.value = prefs.getFloat(KEY_QS_PRESS_WOBBLE_SCALE, 0.92f).coerceIn(0.82f, 0.98f)
        _qsTilePressWobbleDurationMs.value = prefs.getFloat(KEY_QS_PRESS_WOBBLE_DURATION_MS, 220f).coerceIn(120f, 400f)
        _qsTilePressPopScale.value = prefs.getFloat(KEY_QS_PRESS_POP_SCALE, 1.10f).coerceIn(1.03f, 1.22f)
        _qsTilePressPopBounciness.value = prefs.getFloat(KEY_QS_PRESS_POP_BOUNCINESS, 0.55f).coerceIn(0.0f, 1.0f)
        _qsTilePressPopDurationMs.value = prefs.getFloat(KEY_QS_PRESS_POP_DURATION_MS, 140f).coerceIn(80f, 300f)
        _qsTilePressJellyStrength.value = prefs.getFloat(KEY_QS_PRESS_JELLY_STRENGTH, 0.12f).coerceIn(0.04f, 0.22f)
        _qsTilePressJellyDurationMs.value = prefs.getFloat(KEY_QS_PRESS_JELLY_DURATION_MS, 280f).coerceIn(160f, 480f)
        _qsTilePressSpinAngle.value = prefs.getFloat(KEY_QS_PRESS_SPIN_ANGLE, 10f).coerceIn(3f, 20f)
        _qsTilePressSpinScale.value = prefs.getFloat(KEY_QS_PRESS_SPIN_SCALE, 0.94f).coerceIn(0.84f, 1.12f)
        _qsTilePressHeartbeatScale.value = prefs.getFloat(KEY_QS_PRESS_HEARTBEAT_SCALE, 1.12f).coerceIn(1.04f, 1.24f)
        _qsTilePressHeartbeatDurationMs.value = prefs.getFloat(KEY_QS_PRESS_HEARTBEAT_DURATION_MS, 300f).coerceIn(180f, 460f)
        _qsTilePressHopHeightDp.value = prefs.getFloat(KEY_QS_PRESS_HOP_HEIGHT_DP, 6.0f).coerceIn(2f, 14f)
        _qsTilePressHopScale.value = prefs.getFloat(KEY_QS_PRESS_HOP_SCALE, 1.04f).coerceIn(0.92f, 1.15f)
        _qsTilePressHopBounciness.value = prefs.getFloat(KEY_QS_PRESS_HOP_BOUNCINESS, 0.65f).coerceIn(0f, 1f)
        _qsTilePressRubberStretch.value = prefs.getFloat(KEY_QS_PRESS_RUBBER_STRETCH, 1.15f).coerceIn(1.05f, 1.28f)
        _qsTilePressRubberDurationMs.value = prefs.getFloat(KEY_QS_PRESS_RUBBER_DURATION_MS, 260f).coerceIn(150f, 440f)
        _qsTilePressClickScale.value = prefs.getFloat(KEY_QS_PRESS_CLICK_SCALE, 0.94f).coerceIn(0.88f, 0.98f)
        _qsTilePressClickDepthDp.value = prefs.getFloat(KEY_QS_PRESS_CLICK_DEPTH_DP, 2.5f).coerceIn(1f, 6f)
        _moveCollapseToQqsFooter.value = prefs.getBoolean(KEY_MOVE_COLLAPSE_TO_QQS_FOOTER, false)
        _carrierDividerAsLine.value = prefs.getBoolean(KEY_CARRIER_DIVIDER_AS_LINE, false)
        _tileOutlineEnabled.value = prefs.getBoolean(KEY_TILE_OUTLINE_ENABLED, false)
        _tileOutlineThicknessDp.value = prefs.getFloat(KEY_TILE_OUTLINE_THICKNESS, 1.2f).coerceIn(0.5f, 6.0f)
        _complicationOutlineEnabled.value = prefs.getBoolean(KEY_COMPLICATION_OUTLINE_ENABLED, false)
        _hideQqsDragHandle.value = prefs.getBoolean(KEY_HIDE_QQS_DRAG_HANDLE, false)
        _hideQqsTiles.value = prefs.getBoolean(KEY_HIDE_QQS_TILES, false)
        _hideQqsEmptyNotifLabels.value = prefs.getBoolean(KEY_HIDE_QQS_EMPTY_NOTIF_LABELS, false)
        _dragHandleVerticalOffset.value = prefs.getFloat(KEY_DRAG_HANDLE_VERTICAL_OFFSET, 4f)
        _dragHandleLength.value = prefs.getFloat(KEY_DRAG_HANDLE_LENGTH, 36f)
        _showCarrier.value = prefs.getBoolean(KEY_SHOW_CARRIER, true)
        _showCarrierDivider.value = prefs.getBoolean(KEY_SHOW_CARRIER_DIVIDER, true)
        _hideCarrierInExpanded.value = prefs.getBoolean(KEY_HIDE_CARRIER_IN_EXPANDED, false)
        _brightnessAtBottom.value = prefs.getBoolean(KEY_BRIGHTNESS_AT_BOTTOM, false)
        _brightnessInQqs.value = prefs.getBoolean(KEY_BRIGHTNESS_IN_QQS, false)
        _hideBrightnessSlider.value = prefs.getBoolean(KEY_HIDE_BRIGHTNESS_SLIDER, false)
        _hideBrightnessPercentage.value = prefs.getBoolean(KEY_HIDE_BRIGHTNESS_PERCENTAGE, false)
        _hideBrightnessIcon.value = prefs.getBoolean(KEY_HIDE_BRIGHTNESS_ICON, false)
        _showBrightnessPlusMinus.value = prefs.getBoolean(KEY_SHOW_BRIGHTNESS_PLUS_MINUS, false)
        _showBrightnessControlsBackground.value = prefs.getBoolean(KEY_SHOW_BRIGHTNESS_CONTROLS_BACKGROUND, false)
        _showBrightnessGradient.value = prefs.getBoolean(KEY_SHOW_BRIGHTNESS_GRADIENT, false)
        _minBrightness.value = prefs.getInt(KEY_MIN_BRIGHTNESS, 1)
        _maxBrightness.value = prefs.getInt(KEY_MAX_BRIGHTNESS, 2047)
        val savedStyleId = prefs.getString(KEY_PROGRESS_BAR_STYLE, null)
        val resolvedStyle = if (savedStyleId != null) {
            ProgressBarStyle.fromId(savedStyleId)
        } else {
            if (prefs.contains(KEY_WAVY_PROGRESS_BARS)) {
                if (prefs.getBoolean(KEY_WAVY_PROGRESS_BARS, false)) ProgressBarStyle.WAVY else ProgressBarStyle.DEFAULT
            } else {
                ProgressBarStyle.DEFAULT
            }
        }
        _progressBarStyle.value = resolvedStyle
        _wavyProgressBars.value = (resolvedStyle == ProgressBarStyle.WAVY)
        val savedGlassModeRaw = getSafeString(prefs, KEY_GLASS_BACKDROP_MODE, null)
        val resolvedGlassMode = if (savedGlassModeRaw != null) {
            GlassBackdropMode.fromId(savedGlassModeRaw)
        } else {
            val legacyBlur = prefs.getBoolean(KEY_ENABLE_CONTAINER_BLUR, false)
            val legacyRefraction = prefs.getBoolean(KEY_ENABLE_GLASS_REFRACTION, false)
            when {
                !legacyBlur -> GlassBackdropMode.OFF
                legacyRefraction -> GlassBackdropMode.LIQUID
                else -> GlassBackdropMode.FROSTED
            }
        }
        _glassBackdropMode.value = resolvedGlassMode
        _enableContainerBlur.value = resolvedGlassMode != GlassBackdropMode.OFF
        _enableGlassRefraction.value = resolvedGlassMode == GlassBackdropMode.LIQUID
        _blurOnlyBehindQsCard.value = prefs.getBoolean(KEY_BLUR_ONLY_BEHIND_QS_CARD, false)
        _enableNotificationBlur.value = prefs.getBoolean(KEY_ENABLE_NOTIFICATION_BLUR, true)
        _containerBlurRadiusDp.value = prefs.getFloat(KEY_CONTAINER_BLUR_SENSITIVITY_DP, 24f).coerceIn(0f, 60f)
        val defaultTransparency = if (resolvedGlassMode != GlassBackdropMode.OFF && isGlassBackdropSupported()) 0.40f else 0f
        val legacyTransparency = prefs.getFloat(KEY_CONTAINER_BLUR_TRANSPARENCY, defaultTransparency).coerceIn(0f, 1f)
        val resolvedQsTransparency = prefs.getFloat(KEY_QS_BLUR_TRANSPARENCY, legacyTransparency).coerceIn(0f, 1f)
        val resolvedNotifTransparency = prefs.getFloat(KEY_NOTIFICATION_BLUR_TRANSPARENCY, legacyTransparency).coerceIn(0f, 1f)
        _qsTransparency.value = resolvedQsTransparency
        _notificationTransparency.value = resolvedNotifTransparency
        _containerBlurTransparency.value = resolvedQsTransparency
        _glassPerformanceMode.value = prefs.getBoolean(KEY_GLASS_PERFORMANCE_MODE, false)
        val savedPanelStyleId = prefs.getString(KEY_PANEL_STYLE, null)
        val resolvedPanelStyle = if (savedPanelStyleId != null) {
            QsPanelStyle.fromId(savedPanelStyleId)
        } else if (prefs.getBoolean(KEY_ANDROID_OREO_STYLE, false)) {
            QsPanelStyle.ANDROID_OREO
        } else {
            QsPanelStyle.DEFAULT
        }
        _panelStyle.value = resolvedPanelStyle
        _isAndroidOreoStyle.value = (resolvedPanelStyle == QsPanelStyle.ANDROID_OREO)
        _isAndroidMarshmallowStyle.value = (resolvedPanelStyle == QsPanelStyle.ANDROID_MARSHMALLOW)
        _isAndroidKitKatStyle.value = (resolvedPanelStyle == QsPanelStyle.ANDROID_KITKAT)
        if ((resolvedPanelStyle == QsPanelStyle.ANDROID_KITKAT || resolvedPanelStyle == QsPanelStyle.ANDROID_MARSHMALLOW) && !prefs.contains(KEY_GRID_LAYOUT)) {
            _gridLayout.value = QsGridLayout.GRID_3X3
        }
        _invisibleStatusBarTrigger.value = prefs.getBoolean(KEY_INVISIBLE_STATUS_BAR_TRIGGER, false)
        _forceImmersiveTrigger.value = prefs.getBoolean(KEY_FORCE_IMMERSIVE_TRIGGER, false)
        _overrideSystemQs.value = prefs.getBoolean(KEY_OVERRIDE_SYSTEM_QS, false)
        _strictShadeDetection.value = prefs.getBoolean(KEY_STRICT_SHADE_DETECTION, false)
        _autoSystemPanelClosing.value = prefs.getBoolean(
            KEY_AUTO_SYSTEM_PANEL_CLOSING,
            android.os.Build.VERSION.SDK_INT in 31..35
        )
        val savedCooldown = prefs.getInt(KEY_DETECTOR_COOLDOWN_MS, 280)
        _detectorCooldownMs.value = savedCooldown.coerceIn(10, 1000)
        val savedReplacementDelay = prefs.getInt(KEY_PANEL_REPLACEMENT_DELAY_MS, 0)
        _panelReplacementDelayMs.value = savedReplacementDelay.coerceIn(0, 1000)
        val savedWhitelist = prefs.getStringSet(KEY_STOCK_SHADE_WHITELIST, null)
        if (!savedWhitelist.isNullOrEmpty()) {
            _stockShadeWhitelist.value = savedWhitelist
        } else {
            _stockShadeWhitelist.value = defaultWhitelist
        }
        val savedBlacklistPkgs = prefs.getStringSet(KEY_CUSTOM_BLACKLIST_PACKAGES, null)
        if (!savedBlacklistPkgs.isNullOrEmpty()) {
            _customBlacklistPackages.value = savedBlacklistPkgs
        }
        val savedBlacklistClasses = prefs.getStringSet(KEY_CUSTOM_BLACKLIST_CLASSES, null)
        if (!savedBlacklistClasses.isNullOrEmpty()) {
            _customBlacklistClasses.value = savedBlacklistClasses
        }
        _forceShowMediaPreview.value = prefs.getBoolean(KEY_FORCE_SHOW_MEDIA_PREVIEW, false)
        _endlessRootMode.value = prefs.getBoolean(KEY_ENDLESS_ROOT_MODE, false)
        _showMediaInNotificationContainer.value = prefs.getBoolean(KEY_SHOW_MEDIA_IN_NOTIFICATION_CONTAINER, false)
        val savedMediaNotifStyle = prefs.getString(KEY_MEDIA_NOTIFICATION_STYLE, null)
        _mediaNotificationStyle.value = MediaNotificationStyle.fromId(savedMediaNotifStyle)
        _useMediaArtworkColors.value = prefs.getBoolean(KEY_USE_MEDIA_ARTWORK_COLORS, true)
        _enableCustomVolumePanel.value = prefs.getBoolean(KEY_ENABLE_CUSTOM_VOLUME_PANEL, true)
        _enableSystemHeadsUp.value = prefs.getBoolean(KEY_ENABLE_SYSTEM_HEADS_UP, true)
        _enableHeadsUpOverlay.value = prefs.getBoolean(KEY_ENABLE_HEADS_UP_OVERLAY, true)
        _headsUpTimeoutSeconds.value = prefs.getInt(KEY_HEADS_UP_TIMEOUT_SECONDS, 4)
        _headsUpEdgeToEdge.value = prefs.getBoolean(KEY_HEADS_UP_EDGE_TO_EDGE, false)
        _headsUpCornerRadius.value = prefs.getInt(KEY_HEADS_UP_CORNER_RADIUS, 8)
        _headsUpElevation.value = prefs.getInt(KEY_HEADS_UP_ELEVATION, 8)
        _headsUpTopMargin.value = prefs.getInt(KEY_HEADS_UP_TOP_MARGIN, 8)
        _headsUpSwipeUpAction.value = HeadsUpAction.fromId(prefs.getString(KEY_HEADS_UP_SWIPE_UP_ACTION, HeadsUpAction.HIDE_BANNER.id))
        _headsUpSwipeDownAction.value = HeadsUpAction.fromId(prefs.getString(KEY_HEADS_UP_SWIPE_DOWN_ACTION, HeadsUpAction.OPEN_NOTIFICATION.id))
        _headsUpSwipeLeftAction.value = HeadsUpAction.fromId(prefs.getString(KEY_HEADS_UP_SWIPE_LEFT_ACTION, HeadsUpAction.DISMISS.id))
        _headsUpSwipeRightAction.value = HeadsUpAction.fromId(prefs.getString(KEY_HEADS_UP_SWIPE_RIGHT_ACTION, HeadsUpAction.DISMISS.id))
        _headsUpSingleTapAction.value = HeadsUpAction.fromId(prefs.getString(KEY_HEADS_UP_SINGLE_TAP_ACTION, HeadsUpAction.OPEN_NOTIFICATION.id))
        _headsUpDoubleTapAction.value = HeadsUpAction.fromId(prefs.getString(KEY_HEADS_UP_DOUBLE_TAP_ACTION, HeadsUpAction.NONE.id))
        _headsUpLongPressAction.value = HeadsUpAction.fromId(prefs.getString(KEY_HEADS_UP_LONG_PRESS_ACTION, HeadsUpAction.SNOOZE_APP.id))
        _headsUpSnoozeDurationMinutes.value = prefs.getInt(KEY_HEADS_UP_SNOOZE_DURATION_MINUTES, 15)
        val hiddenSaved = prefs.getString(KEY_HIDDEN_TILE_IDS, "") ?: ""
        _hiddenTileIds.value = hiddenSaved.split(",").filter { it.isNotBlank() }.toSet()

        // Screen Record
        val resSaved = prefs.getString(KEY_SCREEN_RECORD_RESOLUTION, ScreenRecordResolution.NATIVE.id)
        _screenRecordResolution.value = ScreenRecordResolution.fromId(resSaved)
        val audioSaved = prefs.getString(KEY_SCREEN_RECORD_AUDIO_SOURCE, ScreenRecordAudioSource.MIC.id)
        _screenRecordAudioSource.value = ScreenRecordAudioSource.fromId(audioSaved)
        val fpsSaved = prefs.getString(KEY_SCREEN_RECORD_FPS, ScreenRecordFps.FPS_60.id)
        _screenRecordFps.value = ScreenRecordFps.fromId(fpsSaved)
        _screenRecordShowTouches.value = prefs.getBoolean(KEY_SCREEN_RECORD_SHOW_TOUCHES, false)

        val sysAnimatorScale = try {
            android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f)
        } catch (e: Exception) {
            1.0f
        }
        _animationSpeedScale.value = prefs.getFloat(KEY_ANIMATION_SPEED_SCALE, sysAnimatorScale)
        _disablePanelAnimations.value = prefs.getBoolean(KEY_DISABLE_PANEL_ANIMATIONS, false)
        _usePrimeCoreAffinity.value = prefs.getBoolean(KEY_USE_PRIME_CORE_AFFINITY, false)
        _showCustomHeaderImage.value = prefs.getBoolean(KEY_SHOW_CUSTOM_HEADER_IMAGE, false)
        _customHeaderImageUri.value = prefs.getString(KEY_CUSTOM_HEADER_IMAGE_URI, "") ?: ""
        _customHeaderImageTitle.value = prefs.getString(KEY_CUSTOM_HEADER_IMAGE_TITLE, "Header Banner") ?: "Header Banner"
        _customHeaderImageHeight.value = prefs.getFloat(KEY_CUSTOM_HEADER_IMAGE_HEIGHT, 85f)
        _customHeaderImageOpacity.value = prefs.getFloat(KEY_CUSTOM_HEADER_IMAGE_OPACITY, 1.0f)
        _showCustomHeaderMonetGradient.value = prefs.getBoolean(KEY_SHOW_CUSTOM_HEADER_MONET_GRADIENT, false)
        _customHeaderMonetGradientHeight.value = prefs.getFloat(KEY_CUSTOM_HEADER_MONET_GRADIENT_HEIGHT, 85f)
        _showMonetSurfaceBackground.value = prefs.getBoolean(KEY_SHOW_MONET_SURFACE_BACKGROUND, false)
        _monetSurfaceTransparency.value = prefs.getFloat(KEY_MONET_SURFACE_TRANSPARENCY, 0.0f).coerceIn(0f, 0.95f)
        val activeRefStyle = RefractionStyle.fromId(getSafeString(prefs, KEY_REFRACTION_STYLE, RefractionStyle.LIQUID.id))
        _refractionStyle.value = activeRefStyle
        val legacySens = prefs.getFloat(KEY_GLASS_REFRACTION_SENSITIVITY, RefractionStyle.LIQUID.defaultSensitivity).coerceIn(0.1f, 1.0f)
        val loadedSensitivities = RefractionStyle.entries.associateWith { st ->
            val fallback = if (st == RefractionStyle.LIQUID) legacySens else st.defaultSensitivity
            prefs.getFloat(refractionSensitivityKey(st), fallback).coerceIn(0.1f, 1.0f)
        }
        val loadedScales = RefractionStyle.entries.associateWith { st ->
            prefs.getFloat(refractionScaleKey(st), st.defaultScale).coerceIn(0.1f, 1.0f)
        }
        val loadedDispersions = RefractionStyle.entries.associateWith { st ->
            prefs.getFloat(refractionDispersionKey(st), st.defaultDispersion).coerceIn(0.0f, 1.0f)
        }
        val loadedCustomParams = RefractionStyle.entries.associateWith { st ->
            prefs.getFloat(refractionCustomParamKey(st), st.defaultCustomParam).coerceIn(0.0f, 1.0f)
        }
        _refractionStyleSensitivities.value = loadedSensitivities
        _refractionStyleScales.value = loadedScales
        _refractionStyleDispersions.value = loadedDispersions
        _refractionStyleCustomParams.value = loadedCustomParams
        _glassRefractionSensitivity.value = loadedSensitivities[activeRefStyle] ?: legacySens
        _glassRefractionScale.value = loadedScales[activeRefStyle] ?: activeRefStyle.defaultScale
        _glassRefractionDispersion.value = loadedDispersions[activeRefStyle] ?: activeRefStyle.defaultDispersion
        _glassRefractionCustomParam.value = loadedCustomParams[activeRefStyle] ?: activeRefStyle.defaultCustomParam
        _glassBevelSensitivity.value = prefs.getFloat(KEY_GLASS_BEVEL_SENSITIVITY, 0.50f).coerceIn(0.0f, 1.0f)
        _diamondCrossedCut.value = prefs.getBoolean(KEY_DIAMOND_CROSSED_CUT, false)
        _showHeaderComplications.value = prefs.getBoolean(KEY_SHOW_HEADER_COMPLICATIONS, true)
        _complicationSublinePlacement.value = com.example.model.ComplicationSublinePlacement.fromId(
            prefs.getString(KEY_COMPLICATION_SUBLINE_PLACEMENT, com.example.model.ComplicationSublinePlacement.INSIDE_RING.id)
        )
        _collapseExpandOptions.value = prefs.getBoolean(KEY_COLLAPSE_EXPAND_OPTIONS, false)
        _collapseExpandSubheaders.value = prefs.getBoolean(KEY_COLLAPSE_EXPAND_SUBHEADERS, false)
        _surfaceBgColorTertiary.value = prefs.getBoolean(KEY_ELEM_SURFACE_BG_TERTIARY, false)
        _panelContainerColorTertiary.value = prefs.getBoolean(KEY_ELEM_PANEL_CONTAINER_TERTIARY, false)
        _notifContainerColorTertiary.value = prefs.getBoolean(KEY_ELEM_NOTIF_CONTAINER_TERTIARY, false)
        _headerGradientColorTertiary.value = prefs.getBoolean(KEY_ELEM_HEADER_GRADIENT_TERTIARY, false)
        _qsTilesColorTertiary.value = prefs.getBoolean(KEY_ELEM_QS_TILES_TERTIARY, false)
        _inactiveTilesColorTertiary.value = prefs.getBoolean(KEY_ELEM_INACTIVE_TILES_TERTIARY, false)
        _inactiveTilesColorPrimary.value = prefs.getBoolean(KEY_ELEM_INACTIVE_TILES_PRIMARY, false)
        _slidersColorTertiary.value = prefs.getBoolean(KEY_ELEM_SLIDERS_TERTIARY, false)
        _miscElementsColorTertiary.value = prefs.getBoolean(KEY_ELEM_MISC_ELEMENTS_TERTIARY, false)

        _surfaceBgHue.value = prefs.getFloat(KEY_ELEM_SURFACE_BG_HUE, 0f)
        _surfaceBgSat.value = prefs.getFloat(KEY_ELEM_SURFACE_BG_SAT, 1f)
        _surfaceBgVal.value = prefs.getFloat(KEY_ELEM_SURFACE_BG_VAL, 1f)

        _panelContainerHue.value = prefs.getFloat(KEY_ELEM_PANEL_CONTAINER_HUE, 0f)
        _panelContainerSat.value = prefs.getFloat(KEY_ELEM_PANEL_CONTAINER_SAT, 1f)
        _panelContainerVal.value = prefs.getFloat(KEY_ELEM_PANEL_CONTAINER_VAL, 1f)

        _headerGradientHue.value = prefs.getFloat(KEY_ELEM_HEADER_GRADIENT_HUE, 0f)
        _headerGradientSat.value = prefs.getFloat(KEY_ELEM_HEADER_GRADIENT_SAT, 1f)
        _headerGradientVal.value = prefs.getFloat(KEY_ELEM_HEADER_GRADIENT_VAL, 1f)

        _qsTilesHue.value = prefs.getFloat(KEY_ELEM_QS_TILES_HUE, 0f)
        _qsTilesSat.value = prefs.getFloat(KEY_ELEM_QS_TILES_SAT, 1f)
        _qsTilesVal.value = prefs.getFloat(KEY_ELEM_QS_TILES_VAL, 1f)

        _inactiveTilesHue.value = prefs.getFloat(KEY_ELEM_INACTIVE_TILES_HUE, 0f)
        _inactiveTilesSat.value = prefs.getFloat(KEY_ELEM_INACTIVE_TILES_SAT, 1f)
        _inactiveTilesVal.value = prefs.getFloat(KEY_ELEM_INACTIVE_TILES_VAL, 1f)

        _slidersHue.value = prefs.getFloat(KEY_ELEM_SLIDERS_HUE, 0f)
        _slidersSat.value = prefs.getFloat(KEY_ELEM_SLIDERS_SAT, 1f)
        _slidersVal.value = prefs.getFloat(KEY_ELEM_SLIDERS_VAL, 1f)

        _miscElementsHue.value = prefs.getFloat(KEY_ELEM_MISC_ELEMENTS_HUE, 0f)
        _miscElementsSat.value = prefs.getFloat(KEY_ELEM_MISC_ELEMENTS_SAT, 1f)
        _miscElementsVal.value = prefs.getFloat(KEY_ELEM_MISC_ELEMENTS_VAL, 1f)

        // Initialize Light & Dark mode settings
        val defSurfaceBgTertiary = _surfaceBgColorTertiary.value
        _surfaceBgColorTertiaryLight.value = prefs.getBoolean(KEY_ELEM_SURFACE_BG_TERTIARY_LIGHT, defSurfaceBgTertiary)
        _surfaceBgColorTertiaryDark.value = prefs.getBoolean(KEY_ELEM_SURFACE_BG_TERTIARY_DARK, defSurfaceBgTertiary)

        val defPanelContainerTertiary = _panelContainerColorTertiary.value
        _panelContainerColorTertiaryLight.value = prefs.getBoolean(KEY_ELEM_PANEL_CONTAINER_TERTIARY_LIGHT, defPanelContainerTertiary)
        _panelContainerColorTertiaryDark.value = prefs.getBoolean(KEY_ELEM_PANEL_CONTAINER_TERTIARY_DARK, defPanelContainerTertiary)

        val defHeaderGradientTertiary = _headerGradientColorTertiary.value
        _headerGradientColorTertiaryLight.value = prefs.getBoolean(KEY_ELEM_HEADER_GRADIENT_TERTIARY_LIGHT, defHeaderGradientTertiary)
        _headerGradientColorTertiaryDark.value = prefs.getBoolean(KEY_ELEM_HEADER_GRADIENT_TERTIARY_DARK, defHeaderGradientTertiary)

        val defQsTilesTertiary = _qsTilesColorTertiary.value
        _qsTilesColorTertiaryLight.value = prefs.getBoolean(KEY_ELEM_QS_TILES_TERTIARY_LIGHT, defQsTilesTertiary)
        _qsTilesColorTertiaryDark.value = prefs.getBoolean(KEY_ELEM_QS_TILES_TERTIARY_DARK, defQsTilesTertiary)

        val defInactiveTilesTertiary = _inactiveTilesColorTertiary.value
        _inactiveTilesColorTertiaryLight.value = prefs.getBoolean(KEY_ELEM_INACTIVE_TILES_TERTIARY_LIGHT, defInactiveTilesTertiary)
        _inactiveTilesColorTertiaryDark.value = prefs.getBoolean(KEY_ELEM_INACTIVE_TILES_TERTIARY_DARK, defInactiveTilesTertiary)

        val defInactiveTilesPrimary = _inactiveTilesColorPrimary.value
        _inactiveTilesColorPrimaryLight.value = prefs.getBoolean(KEY_ELEM_INACTIVE_TILES_PRIMARY_LIGHT, defInactiveTilesPrimary)
        _inactiveTilesColorPrimaryDark.value = prefs.getBoolean(KEY_ELEM_INACTIVE_TILES_PRIMARY_DARK, defInactiveTilesPrimary)

        val defSlidersTertiary = _slidersColorTertiary.value
        _slidersColorTertiaryLight.value = prefs.getBoolean(KEY_ELEM_SLIDERS_TERTIARY_LIGHT, defSlidersTertiary)
        _slidersColorTertiaryDark.value = prefs.getBoolean(KEY_ELEM_SLIDERS_TERTIARY_DARK, defSlidersTertiary)

        val defMiscElementsTertiary = _miscElementsColorTertiary.value
        _miscElementsColorTertiaryLight.value = prefs.getBoolean(KEY_ELEM_MISC_ELEMENTS_TERTIARY_LIGHT, defMiscElementsTertiary)
        _miscElementsColorTertiaryDark.value = prefs.getBoolean(KEY_ELEM_MISC_ELEMENTS_TERTIARY_DARK, defMiscElementsTertiary)

        val defClearAllTertiary = _clearAllColorTertiary.value
        _clearAllColorTertiaryLight.value = prefs.getBoolean(KEY_ELEM_CLEAR_ALL_TERTIARY_LIGHT, defClearAllTertiary)
        _clearAllColorTertiaryDark.value = prefs.getBoolean(KEY_ELEM_CLEAR_ALL_TERTIARY_DARK, defClearAllTertiary)

        val defSurfaceBgHue = _surfaceBgHue.value
        val defSurfaceBgSat = _surfaceBgSat.value
        val defSurfaceBgVal = _surfaceBgVal.value
        _surfaceBgHueLight.value = prefs.getFloat(KEY_ELEM_SURFACE_BG_HUE_LIGHT, defSurfaceBgHue)
        _surfaceBgSatLight.value = prefs.getFloat(KEY_ELEM_SURFACE_BG_SAT_LIGHT, defSurfaceBgSat)
        _surfaceBgValLight.value = prefs.getFloat(KEY_ELEM_SURFACE_BG_VAL_LIGHT, defSurfaceBgVal)
        _surfaceBgHueDark.value = prefs.getFloat(KEY_ELEM_SURFACE_BG_HUE_DARK, defSurfaceBgHue)
        _surfaceBgSatDark.value = prefs.getFloat(KEY_ELEM_SURFACE_BG_SAT_DARK, defSurfaceBgSat)
        _surfaceBgValDark.value = prefs.getFloat(KEY_ELEM_SURFACE_BG_VAL_DARK, defSurfaceBgVal)

        val defPanelContainerHue = _panelContainerHue.value
        val defPanelContainerSat = _panelContainerSat.value
        val defPanelContainerVal = _panelContainerVal.value
        _panelContainerHueLight.value = prefs.getFloat(KEY_ELEM_PANEL_CONTAINER_HUE_LIGHT, defPanelContainerHue)
        _panelContainerSatLight.value = prefs.getFloat(KEY_ELEM_PANEL_CONTAINER_SAT_LIGHT, defPanelContainerSat)
        _panelContainerValLight.value = prefs.getFloat(KEY_ELEM_PANEL_CONTAINER_VAL_LIGHT, defPanelContainerVal)
        _panelContainerHueDark.value = prefs.getFloat(KEY_ELEM_PANEL_CONTAINER_HUE_DARK, defPanelContainerHue)
        _panelContainerSatDark.value = prefs.getFloat(KEY_ELEM_PANEL_CONTAINER_SAT_DARK, defPanelContainerSat)
        _panelContainerValDark.value = prefs.getFloat(KEY_ELEM_PANEL_CONTAINER_VAL_DARK, defPanelContainerVal)

        val defHeaderGradientHue = _headerGradientHue.value
        val defHeaderGradientSat = _headerGradientSat.value
        val defHeaderGradientVal = _headerGradientVal.value
        _headerGradientHueLight.value = prefs.getFloat(KEY_ELEM_HEADER_GRADIENT_HUE_LIGHT, defHeaderGradientHue)
        _headerGradientSatLight.value = prefs.getFloat(KEY_ELEM_HEADER_GRADIENT_SAT_LIGHT, defHeaderGradientSat)
        _headerGradientValLight.value = prefs.getFloat(KEY_ELEM_HEADER_GRADIENT_VAL_LIGHT, defHeaderGradientVal)
        _headerGradientHueDark.value = prefs.getFloat(KEY_ELEM_HEADER_GRADIENT_HUE_DARK, defHeaderGradientHue)
        _headerGradientSatDark.value = prefs.getFloat(KEY_ELEM_HEADER_GRADIENT_SAT_DARK, defHeaderGradientSat)
        _headerGradientValDark.value = prefs.getFloat(KEY_ELEM_HEADER_GRADIENT_VAL_DARK, defHeaderGradientVal)

        val defQsTilesHue = _qsTilesHue.value
        val defQsTilesSat = _qsTilesSat.value
        val defQsTilesVal = _qsTilesVal.value
        _qsTilesHueLight.value = prefs.getFloat(KEY_ELEM_QS_TILES_HUE_LIGHT, defQsTilesHue)
        _qsTilesSatLight.value = prefs.getFloat(KEY_ELEM_QS_TILES_SAT_LIGHT, defQsTilesSat)
        _qsTilesValLight.value = prefs.getFloat(KEY_ELEM_QS_TILES_VAL_LIGHT, defQsTilesVal)
        _qsTilesHueDark.value = prefs.getFloat(KEY_ELEM_QS_TILES_HUE_DARK, defQsTilesHue)
        _qsTilesSatDark.value = prefs.getFloat(KEY_ELEM_QS_TILES_SAT_DARK, defQsTilesSat)
        _qsTilesValDark.value = prefs.getFloat(KEY_ELEM_QS_TILES_VAL_DARK, defQsTilesVal)

        val defInactiveTilesHue = _inactiveTilesHue.value
        val defInactiveTilesSat = _inactiveTilesSat.value
        val defInactiveTilesVal = _inactiveTilesVal.value
        _inactiveTilesHueLight.value = prefs.getFloat(KEY_ELEM_INACTIVE_TILES_HUE_LIGHT, defInactiveTilesHue)
        _inactiveTilesSatLight.value = prefs.getFloat(KEY_ELEM_INACTIVE_TILES_SAT_LIGHT, defInactiveTilesSat)
        _inactiveTilesValLight.value = prefs.getFloat(KEY_ELEM_INACTIVE_TILES_VAL_LIGHT, defInactiveTilesVal)
        _inactiveTilesHueDark.value = prefs.getFloat(KEY_ELEM_INACTIVE_TILES_HUE_DARK, defInactiveTilesHue)
        _inactiveTilesSatDark.value = prefs.getFloat(KEY_ELEM_INACTIVE_TILES_SAT_DARK, defInactiveTilesSat)
        _inactiveTilesValDark.value = prefs.getFloat(KEY_ELEM_INACTIVE_TILES_VAL_DARK, defInactiveTilesVal)

        val defSlidersHue = _slidersHue.value
        val defSlidersSat = _slidersSat.value
        val defSlidersVal = _slidersVal.value
        _slidersHueLight.value = prefs.getFloat(KEY_ELEM_SLIDERS_HUE_LIGHT, defSlidersHue)
        _slidersSatLight.value = prefs.getFloat(KEY_ELEM_SLIDERS_SAT_LIGHT, defSlidersSat)
        _slidersValLight.value = prefs.getFloat(KEY_ELEM_SLIDERS_VAL_LIGHT, defSlidersVal)
        _slidersHueDark.value = prefs.getFloat(KEY_ELEM_SLIDERS_HUE_DARK, defSlidersHue)
        _slidersSatDark.value = prefs.getFloat(KEY_ELEM_SLIDERS_SAT_DARK, defSlidersSat)
        _slidersValDark.value = prefs.getFloat(KEY_ELEM_SLIDERS_VAL_DARK, defSlidersVal)

        val defMiscElementsHue = _miscElementsHue.value
        val defMiscElementsSat = _miscElementsSat.value
        val defMiscElementsVal = _miscElementsVal.value
        _miscElementsHueLight.value = prefs.getFloat(KEY_ELEM_MISC_ELEMENTS_HUE_LIGHT, defMiscElementsHue)
        _miscElementsSatLight.value = prefs.getFloat(KEY_ELEM_MISC_ELEMENTS_SAT_LIGHT, defMiscElementsSat)
        _miscElementsValLight.value = prefs.getFloat(KEY_ELEM_MISC_ELEMENTS_VAL_LIGHT, defMiscElementsVal)
        _miscElementsHueDark.value = prefs.getFloat(KEY_ELEM_MISC_ELEMENTS_HUE_DARK, defMiscElementsHue)
        _miscElementsSatDark.value = prefs.getFloat(KEY_ELEM_MISC_ELEMENTS_SAT_DARK, defMiscElementsSat)
        _miscElementsValDark.value = prefs.getFloat(KEY_ELEM_MISC_ELEMENTS_VAL_DARK, defMiscElementsVal)

        val defClearAllHue = _clearAllHue.value
        val defClearAllSat = _clearAllSat.value
        val defClearAllVal = _clearAllVal.value
        _clearAllHueLight.value = prefs.getFloat(KEY_ELEM_CLEAR_ALL_HUE_LIGHT, defClearAllHue)
        _clearAllSatLight.value = prefs.getFloat(KEY_ELEM_CLEAR_ALL_SAT_LIGHT, defClearAllSat)
        _clearAllValLight.value = prefs.getFloat(KEY_ELEM_CLEAR_ALL_VAL_LIGHT, defClearAllVal)
        _clearAllHueDark.value = prefs.getFloat(KEY_ELEM_CLEAR_ALL_HUE_DARK, defClearAllHue)
        _clearAllSatDark.value = prefs.getFloat(KEY_ELEM_CLEAR_ALL_SAT_DARK, defClearAllSat)
        _clearAllValDark.value = prefs.getFloat(KEY_ELEM_CLEAR_ALL_VAL_DARK, defClearAllVal)

        _surfaceBgUseCustomLight.value = prefs.getBoolean(KEY_ELEM_SURFACE_BG_USE_CUSTOM_LIGHT, false)
        _surfaceBgUseCustomDark.value = prefs.getBoolean(KEY_ELEM_SURFACE_BG_USE_CUSTOM_DARK, false)
        _surfaceBgCustomColorLight.value = prefs.getInt(KEY_ELEM_SURFACE_BG_CUSTOM_COLOR_LIGHT, 0xFFECECEC.toInt())
        _surfaceBgCustomColorDark.value = prefs.getInt(KEY_ELEM_SURFACE_BG_CUSTOM_COLOR_DARK, 0xFF121212.toInt())

        _panelContainerUseCustomLight.value = prefs.getBoolean(KEY_ELEM_PANEL_CONTAINER_USE_CUSTOM_LIGHT, false)
        _panelContainerUseCustomDark.value = prefs.getBoolean(KEY_ELEM_PANEL_CONTAINER_USE_CUSTOM_DARK, false)
        _panelContainerCustomColorLight.value = prefs.getInt(KEY_ELEM_PANEL_CONTAINER_CUSTOM_COLOR_LIGHT, 0xFF673AB7.toInt())
        _panelContainerCustomColorDark.value = prefs.getInt(KEY_ELEM_PANEL_CONTAINER_CUSTOM_COLOR_DARK, 0xFF673AB7.toInt())

        _headerGradientUseCustomLight.value = prefs.getBoolean(KEY_ELEM_HEADER_GRADIENT_USE_CUSTOM_LIGHT, false)
        _headerGradientUseCustomDark.value = prefs.getBoolean(KEY_ELEM_HEADER_GRADIENT_USE_CUSTOM_DARK, false)
        _headerGradientCustomColorLight.value = prefs.getInt(KEY_ELEM_HEADER_GRADIENT_CUSTOM_COLOR_LIGHT, 0xFF673AB7.toInt())
        _headerGradientCustomColorDark.value = prefs.getInt(KEY_ELEM_HEADER_GRADIENT_CUSTOM_COLOR_DARK, 0xFF673AB7.toInt())

        _qsTilesUseCustomLight.value = prefs.getBoolean(KEY_ELEM_QS_TILES_USE_CUSTOM_LIGHT, false)
        _qsTilesUseCustomDark.value = prefs.getBoolean(KEY_ELEM_QS_TILES_USE_CUSTOM_DARK, false)
        _qsTilesCustomColorLight.value = prefs.getInt(KEY_ELEM_QS_TILES_CUSTOM_COLOR_LIGHT, 0xFF673AB7.toInt())
        _qsTilesCustomColorDark.value = prefs.getInt(KEY_ELEM_QS_TILES_CUSTOM_COLOR_DARK, 0xFF673AB7.toInt())

        _inactiveTilesUseCustomLight.value = prefs.getBoolean(KEY_ELEM_INACTIVE_TILES_USE_CUSTOM_LIGHT, false)
        _inactiveTilesUseCustomDark.value = prefs.getBoolean(KEY_ELEM_INACTIVE_TILES_USE_CUSTOM_DARK, false)
        _inactiveTilesCustomColorLight.value = prefs.getInt(KEY_ELEM_INACTIVE_TILES_CUSTOM_COLOR_LIGHT, 0xFFE0E0E0.toInt())
        _inactiveTilesCustomColorDark.value = prefs.getInt(KEY_ELEM_INACTIVE_TILES_CUSTOM_COLOR_DARK, 0xFF404040.toInt())

        _slidersUseCustomLight.value = prefs.getBoolean(KEY_ELEM_SLIDERS_USE_CUSTOM_LIGHT, false)
        _slidersUseCustomDark.value = prefs.getBoolean(KEY_ELEM_SLIDERS_USE_CUSTOM_DARK, false)
        _slidersCustomColorLight.value = prefs.getInt(KEY_ELEM_SLIDERS_CUSTOM_COLOR_LIGHT, 0xFF673AB7.toInt())
        _slidersCustomColorDark.value = prefs.getInt(KEY_ELEM_SLIDERS_CUSTOM_COLOR_DARK, 0xFF673AB7.toInt())

        _miscElementsUseCustomLight.value = prefs.getBoolean(KEY_ELEM_MISC_ELEMENTS_USE_CUSTOM_LIGHT, false)
        _miscElementsUseCustomDark.value = prefs.getBoolean(KEY_ELEM_MISC_ELEMENTS_USE_CUSTOM_DARK, false)
        _miscElementsCustomColorLight.value = prefs.getInt(KEY_ELEM_MISC_ELEMENTS_CUSTOM_COLOR_LIGHT, 0xFF673AB7.toInt())
        _miscElementsCustomColorDark.value = prefs.getInt(KEY_ELEM_MISC_ELEMENTS_CUSTOM_COLOR_DARK, 0xFF673AB7.toInt())

        _clearAllUseCustomLight.value = prefs.getBoolean(KEY_ELEM_CLEAR_ALL_USE_CUSTOM_LIGHT, false)
        _clearAllUseCustomDark.value = prefs.getBoolean(KEY_ELEM_CLEAR_ALL_USE_CUSTOM_DARK, false)
        _clearAllCustomColorLight.value = prefs.getInt(KEY_ELEM_CLEAR_ALL_CUSTOM_COLOR_LIGHT, 0xFF673AB7.toInt())
        _clearAllCustomColorDark.value = prefs.getInt(KEY_ELEM_CLEAR_ALL_CUSTOM_COLOR_DARK, 0xFF673AB7.toInt())

        _surfaceBgColorModeLight.value = prefs.getString(KEY_ELEM_SURFACE_BG_MODE_LIGHT, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_surfaceBgColorTertiaryLight.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.DEFAULT
        _surfaceBgColorModeDark.value = prefs.getString(KEY_ELEM_SURFACE_BG_MODE_DARK, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_surfaceBgColorTertiaryDark.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.DEFAULT

        _panelContainerColorModeLight.value = prefs.getString(KEY_ELEM_PANEL_CONTAINER_MODE_LIGHT, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_panelContainerColorTertiaryLight.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.DEFAULT
        _panelContainerColorModeDark.value = prefs.getString(KEY_ELEM_PANEL_CONTAINER_MODE_DARK, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_panelContainerColorTertiaryDark.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.DEFAULT

        _headerGradientColorModeLight.value = prefs.getString(KEY_ELEM_HEADER_GRADIENT_MODE_LIGHT, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_headerGradientColorTertiaryLight.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY
        _headerGradientColorModeDark.value = prefs.getString(KEY_ELEM_HEADER_GRADIENT_MODE_DARK, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_headerGradientColorTertiaryDark.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY

        _qsTilesColorModeLight.value = prefs.getString(KEY_ELEM_QS_TILES_MODE_LIGHT, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_qsTilesColorTertiaryLight.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY
        _qsTilesColorModeDark.value = prefs.getString(KEY_ELEM_QS_TILES_MODE_DARK, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_qsTilesColorTertiaryDark.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY

        _inactiveTilesColorModeLight.value = prefs.getString(KEY_ELEM_INACTIVE_TILES_MODE_LIGHT, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: when {
            _inactiveTilesColorTertiaryLight.value -> ComplicationArcMonetMode.TERTIARY
            _inactiveTilesColorPrimaryLight.value -> ComplicationArcMonetMode.PRIMARY
            else -> ComplicationArcMonetMode.DEFAULT
        }
        _inactiveTilesColorModeDark.value = prefs.getString(KEY_ELEM_INACTIVE_TILES_MODE_DARK, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: when {
            _inactiveTilesColorTertiaryDark.value -> ComplicationArcMonetMode.TERTIARY
            _inactiveTilesColorPrimaryDark.value -> ComplicationArcMonetMode.PRIMARY
            else -> ComplicationArcMonetMode.DEFAULT
        }

        _slidersColorModeLight.value = prefs.getString(KEY_ELEM_SLIDERS_MODE_LIGHT, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_slidersColorTertiaryLight.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY
        _slidersColorModeDark.value = prefs.getString(KEY_ELEM_SLIDERS_MODE_DARK, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_slidersColorTertiaryDark.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY

        _miscElementsColorModeLight.value = prefs.getString(KEY_ELEM_MISC_ELEMENTS_MODE_LIGHT, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_miscElementsColorTertiaryLight.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY
        _miscElementsColorModeDark.value = prefs.getString(KEY_ELEM_MISC_ELEMENTS_MODE_DARK, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_miscElementsColorTertiaryDark.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY

        _clearAllColorModeLight.value = prefs.getString(KEY_ELEM_CLEAR_ALL_MODE_LIGHT, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_clearAllColorTertiaryLight.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY
        _clearAllColorModeDark.value = prefs.getString(KEY_ELEM_CLEAR_ALL_MODE_DARK, null)?.let {
            ComplicationArcMonetMode.fromId(it)
        } ?: if (_clearAllColorTertiaryDark.value) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY

        _activeCompArcModeLight.value = ComplicationArcMonetMode.fromId(
            prefs.getString(KEY_ELEM_ACTIVE_COMP_ARC_MODE_LIGHT, ComplicationArcMonetMode.DEFAULT.id)
        )
        _activeCompArcModeDark.value = ComplicationArcMonetMode.fromId(
            prefs.getString(KEY_ELEM_ACTIVE_COMP_ARC_MODE_DARK, ComplicationArcMonetMode.DEFAULT.id)
        )
        _activeCompArcHueLight.value = prefs.getFloat(KEY_ELEM_ACTIVE_COMP_ARC_HUE_LIGHT, 0f)
        _activeCompArcSatLight.value = prefs.getFloat(KEY_ELEM_ACTIVE_COMP_ARC_SAT_LIGHT, 1f)
        _activeCompArcValLight.value = prefs.getFloat(KEY_ELEM_ACTIVE_COMP_ARC_VAL_LIGHT, 1f)
        _activeCompArcHueDark.value = prefs.getFloat(KEY_ELEM_ACTIVE_COMP_ARC_HUE_DARK, 0f)
        _activeCompArcSatDark.value = prefs.getFloat(KEY_ELEM_ACTIVE_COMP_ARC_SAT_DARK, 1f)
        _activeCompArcValDark.value = prefs.getFloat(KEY_ELEM_ACTIVE_COMP_ARC_VAL_DARK, 1f)
        _activeCompArcUseCustomLight.value = prefs.getBoolean(KEY_ELEM_ACTIVE_COMP_ARC_USE_CUSTOM_LIGHT, false)
        _activeCompArcUseCustomDark.value = prefs.getBoolean(KEY_ELEM_ACTIVE_COMP_ARC_USE_CUSTOM_DARK, false)
        _activeCompArcCustomColorLight.value = prefs.getInt(KEY_ELEM_ACTIVE_COMP_ARC_CUSTOM_COLOR_LIGHT, 0xFFFFFFFF.toInt())
        _activeCompArcCustomColorDark.value = prefs.getInt(KEY_ELEM_ACTIVE_COMP_ARC_CUSTOM_COLOR_DARK, 0xFFFFFFFF.toInt())

        _inactiveCompArcModeLight.value = ComplicationArcMonetMode.fromId(
            prefs.getString(KEY_ELEM_INACTIVE_COMP_ARC_MODE_LIGHT, ComplicationArcMonetMode.DEFAULT.id)
        )
        _inactiveCompArcModeDark.value = ComplicationArcMonetMode.fromId(
            prefs.getString(KEY_ELEM_INACTIVE_COMP_ARC_MODE_DARK, ComplicationArcMonetMode.DEFAULT.id)
        )
        _inactiveCompArcHueLight.value = prefs.getFloat(KEY_ELEM_INACTIVE_COMP_ARC_HUE_LIGHT, 0f)
        _inactiveCompArcSatLight.value = prefs.getFloat(KEY_ELEM_INACTIVE_COMP_ARC_SAT_LIGHT, 1f)
        _inactiveCompArcValLight.value = prefs.getFloat(KEY_ELEM_INACTIVE_COMP_ARC_VAL_LIGHT, 1f)
        _inactiveCompArcHueDark.value = prefs.getFloat(KEY_ELEM_INACTIVE_COMP_ARC_HUE_DARK, 0f)
        _inactiveCompArcSatDark.value = prefs.getFloat(KEY_ELEM_INACTIVE_COMP_ARC_SAT_DARK, 1f)
        _inactiveCompArcValDark.value = prefs.getFloat(KEY_ELEM_INACTIVE_COMP_ARC_VAL_DARK, 1f)
        _inactiveCompArcUseCustomLight.value = prefs.getBoolean(KEY_ELEM_INACTIVE_COMP_ARC_USE_CUSTOM_LIGHT, false)
        _inactiveCompArcUseCustomDark.value = prefs.getBoolean(KEY_ELEM_INACTIVE_COMP_ARC_USE_CUSTOM_DARK, false)
        _inactiveCompArcCustomColorLight.value = prefs.getInt(KEY_ELEM_INACTIVE_COMP_ARC_CUSTOM_COLOR_LIGHT, 0xFF673AB7.toInt())
        _inactiveCompArcCustomColorDark.value = prefs.getInt(KEY_ELEM_INACTIVE_COMP_ARC_CUSTOM_COLOR_DARK, 0xFF4EE3D0.toInt())

        _compArcTrackModeLight.value = ComplicationArcMonetMode.fromId(
            prefs.getString(KEY_ELEM_COMP_ARC_TRACK_MODE_LIGHT, ComplicationArcMonetMode.DEFAULT.id)
        )
        _compArcTrackModeDark.value = ComplicationArcMonetMode.fromId(
            prefs.getString(KEY_ELEM_COMP_ARC_TRACK_MODE_DARK, ComplicationArcMonetMode.DEFAULT.id)
        )
        _compArcTrackHueLight.value = prefs.getFloat(KEY_ELEM_COMP_ARC_TRACK_HUE_LIGHT, 0f)
        _compArcTrackSatLight.value = prefs.getFloat(KEY_ELEM_COMP_ARC_TRACK_SAT_LIGHT, 1f)
        _compArcTrackValLight.value = prefs.getFloat(KEY_ELEM_COMP_ARC_TRACK_VAL_LIGHT, 1f)
        _compArcTrackHueDark.value = prefs.getFloat(KEY_ELEM_COMP_ARC_TRACK_HUE_DARK, 0f)
        _compArcTrackSatDark.value = prefs.getFloat(KEY_ELEM_COMP_ARC_TRACK_SAT_DARK, 1f)
        _compArcTrackValDark.value = prefs.getFloat(KEY_ELEM_COMP_ARC_TRACK_VAL_DARK, 1f)
        _compArcTrackUseCustomLight.value = prefs.getBoolean(KEY_ELEM_COMP_ARC_TRACK_USE_CUSTOM_LIGHT, false)
        _compArcTrackUseCustomDark.value = prefs.getBoolean(KEY_ELEM_COMP_ARC_TRACK_USE_CUSTOM_DARK, false)
        _compArcTrackCustomColorLight.value = prefs.getInt(KEY_ELEM_COMP_ARC_TRACK_CUSTOM_COLOR_LIGHT, 0xFFCBD5E1.toInt())
        _compArcTrackCustomColorDark.value = prefs.getInt(KEY_ELEM_COMP_ARC_TRACK_CUSTOM_COLOR_DARK, 0xFF334155.toInt())

        _headerIndicatorsModeLight.value = ComplicationArcMonetMode.fromId(
            prefs.getString(KEY_ELEM_HEADER_INDICATORS_MODE_LIGHT, ComplicationArcMonetMode.PRIMARY.id)
        )
        _headerIndicatorsModeDark.value = ComplicationArcMonetMode.fromId(
            prefs.getString(KEY_ELEM_HEADER_INDICATORS_MODE_DARK, ComplicationArcMonetMode.PRIMARY.id)
        )
        _headerIndicatorsHueLight.value = prefs.getFloat(KEY_ELEM_HEADER_INDICATORS_HUE_LIGHT, 0f)
        _headerIndicatorsSatLight.value = prefs.getFloat(KEY_ELEM_HEADER_INDICATORS_SAT_LIGHT, 1f)
        _headerIndicatorsValLight.value = prefs.getFloat(KEY_ELEM_HEADER_INDICATORS_VAL_LIGHT, 1f)
        _headerIndicatorsHueDark.value = prefs.getFloat(KEY_ELEM_HEADER_INDICATORS_HUE_DARK, 0f)
        _headerIndicatorsSatDark.value = prefs.getFloat(KEY_ELEM_HEADER_INDICATORS_SAT_DARK, 1f)
        _headerIndicatorsValDark.value = prefs.getFloat(KEY_ELEM_HEADER_INDICATORS_VAL_DARK, 1f)
        _headerIndicatorsUseCustomLight.value = prefs.getBoolean(KEY_ELEM_HEADER_INDICATORS_USE_CUSTOM_LIGHT, false)
        _headerIndicatorsUseCustomDark.value = prefs.getBoolean(KEY_ELEM_HEADER_INDICATORS_USE_CUSTOM_DARK, false)
        _headerIndicatorsCustomColorLight.value = prefs.getInt(KEY_ELEM_HEADER_INDICATORS_CUSTOM_COLOR_LIGHT, 0xFF673AB7.toInt())
        _headerIndicatorsCustomColorDark.value = prefs.getInt(KEY_ELEM_HEADER_INDICATORS_CUSTOM_COLOR_DARK, 0xFF673AB7.toInt())

        _disableMonetNotifText.value = prefs.getBoolean(KEY_DISABLE_MONET_NOTIF_TEXT, false)
        _showQsTileGradient.value = prefs.getBoolean(KEY_SHOW_QS_TILE_GRADIENT, false)
        _qsTileLabelFontSize.value = prefs.getFloat(KEY_QS_TILE_LABEL_FONT_SIZE, 12.0f)
        _qsTileSubtitleFontSize.value = prefs.getFloat(KEY_QS_TILE_SUBTITLE_FONT_SIZE, 9.0f)
        _hideDateInExpanded.value = prefs.getBoolean(KEY_HIDE_DATE_IN_EXPANDED, false)
        _disableLabelsInExpanded.value = prefs.getBoolean(KEY_DISABLE_LABELS_IN_EXPANDED, false)
        _pinnedFeatures.value = (prefs.getStringSet(KEY_PINNED_FEATURES, emptySet()) ?: emptySet()).toList()
        _hiddenFeatures.value = (prefs.getStringSet(KEY_HIDDEN_FEATURES, emptySet()) ?: emptySet()).toList()
        _wavyThickness.value = prefs.getFloat(KEY_WAVY_THICKNESS, 4.0f)
        _wavyWobbliness.value = prefs.getFloat(KEY_WAVY_WOBBLINESS, 3.5f)
        _wavyWavelength.value = prefs.getFloat(KEY_WAVY_WAVELENGTH, 26.0f)
        _wavyThumbRadius.value = prefs.getFloat(KEY_WAVY_THUMB_RADIUS, 6.0f)
        _wavyThumbHeight.value = prefs.getFloat(KEY_WAVY_THUMB_HEIGHT, 12.0f)
        _wavyThumbLength.value = prefs.getFloat(KEY_WAVY_THUMB_LENGTH, 12.0f)
        _wavySpeed.value = prefs.getInt(KEY_WAVY_SPEED, 1300)
        _sliderInactiveTrackThickness.value = if (prefs.contains(KEY_SLIDER_INACTIVE_TRACK_THICKNESS)) {
            prefs.getFloat(KEY_SLIDER_INACTIVE_TRACK_THICKNESS, 4.0f)
        } else null
        _sliderCornerRadius.value = prefs.getFloat(KEY_SLIDER_CORNER_RADIUS, 19.0f)
        _sliderSyncAll.value = prefs.getBoolean(KEY_SLIDER_SYNC_ALL, true)
        val savedBrightnessStyle = getSafeString(prefs, KEY_BRIGHTNESS_SLIDER_STYLE, null)
        _brightnessSliderStyle.value = if (savedBrightnessStyle != null) ProgressBarStyle.fromId(savedBrightnessStyle) else resolvedStyle
        val savedVolumeStyle = getSafeString(prefs, KEY_VOLUME_SLIDER_STYLE, null)
        _volumeSliderStyle.value = if (savedVolumeStyle != null) ProgressBarStyle.fromId(savedVolumeStyle) else resolvedStyle
        val savedMediaStyle = getSafeString(prefs, KEY_MEDIA_SLIDER_STYLE, null)
        _mediaSliderStyle.value = if (savedMediaStyle != null) ProgressBarStyle.fromId(savedMediaStyle) else resolvedStyle

        _a12InactiveTrackThickness.value = prefs.getFloat(KEY_A12_INACTIVE_THICKNESS, 38.0f)
        _a12CornerRadius.value = prefs.getFloat(KEY_A12_CORNER_RADIUS, 19.0f)
        _wavyInactiveTrackThickness.value = prefs.getFloat(KEY_WAVY_INACTIVE_THICKNESS, 4.0f)
        _wavyCornerRadius.value = prefs.getFloat(KEY_WAVY_CORNER_RADIUS, 4.0f)
        _straightThickness.value = prefs.getFloat(KEY_STRAIGHT_THICKNESS, 4.0f)
        _straightInactiveTrackThickness.value = prefs.getFloat(KEY_STRAIGHT_INACTIVE_THICKNESS, 4.0f)
        _straightCornerRadius.value = prefs.getFloat(KEY_STRAIGHT_CORNER_RADIUS, 4.0f)
        _straightThumbRadius.value = prefs.getFloat(KEY_STRAIGHT_THUMB_RADIUS, 6.0f)
        _straightThumbHeight.value = prefs.getFloat(KEY_STRAIGHT_THUMB_HEIGHT, 12.0f)
        _straightThumbLength.value = prefs.getFloat(KEY_STRAIGHT_THUMB_LENGTH, 12.0f)
        _m3TrackHeight.value = prefs.getFloat(KEY_M3_TRACK_HEIGHT, 16.0f)
        _m3InactiveTrackHeight.value = prefs.getFloat(KEY_M3_INACTIVE_TRACK_HEIGHT, 16.0f)
        _m3OuterCornerRadius.value = prefs.getFloat(KEY_M3_OUTER_CORNER_RADIUS, 8.0f)
        _m3InnerCornerRadius.value = prefs.getFloat(KEY_M3_INNER_CORNER_RADIUS, 2.0f)
        _m3ThumbWidth.value = prefs.getFloat(KEY_M3_THUMB_WIDTH, 4.0f)
        _m3ThumbHeight.value = prefs.getFloat(KEY_M3_THUMB_HEIGHT, 34.0f)
        _m3ThumbGap.value = prefs.getFloat(KEY_M3_THUMB_GAP, 4.0f)
        _m3ShowStopIndicator.value = prefs.getBoolean(KEY_M3_SHOW_STOP_INDICATOR, true)
        _panelGlobalCornerEnabled.value = prefs.getBoolean(KEY_PANEL_GLOBAL_CORNER_ENABLED, false)
        _enableLegacyTileShapes.value = prefs.getBoolean(KEY_ENABLE_LEGACY_TILE_SHAPES, false)
        _panelOuterCorner.value = prefs.getFloat(KEY_PANEL_OUTER_CORNER, 20.0f)
        _panelInnerCorner.value = prefs.getFloat(KEY_PANEL_INNER_CORNER, 5.0f)
        _panelSidePadding.value = prefs.getFloat(KEY_PANEL_SIDE_PADDING, 12.0f).coerceIn(0.0f, 32.0f)
        _removeNotificationSpacing.value = prefs.getBoolean(KEY_REMOVE_NOTIFICATION_SPACING, false)
        _qsBackgroundCorner.value = prefs.getFloat(KEY_QS_BACKGROUND_CORNER, 20.0f)
        _qsBackgroundColor.value = if (prefs.contains(KEY_QS_BACKGROUND_COLOR)) prefs.getInt(KEY_QS_BACKGROUND_COLOR, 0) else null
        _qsPanelBackgroundColor.value = if (prefs.contains(KEY_QS_PANEL_BACKGROUND_COLOR)) prefs.getInt(KEY_QS_PANEL_BACKGROUND_COLOR, 0) else null
        _initialSetupCompleted.value = prefs.getBoolean(KEY_INITIAL_SETUP_COMPLETED, false)
        val savedMode = getSafeString(prefs, KEY_PRIVILEGE_MODE, com.example.model.PrivilegeMode.STANDARD.name)
        _privilegeMode.value = try {
            com.example.model.PrivilegeMode.valueOf(savedMode ?: com.example.model.PrivilegeMode.STANDARD.name)
        } catch (_: Exception) {
            com.example.model.PrivilegeMode.STANDARD
        }
        if (!prefs.getBoolean(getStyleKey(KEY_STYLE_INITIALIZED, resolvedPanelStyle), false)) {
            saveStylePreferences(appContext, resolvedPanelStyle)
        } else {
            loadStylePreferences(appContext, resolvedPanelStyle)
        }
        ThemeManager.init(appContext, forceRefresh = forceRefresh)
        _savedLayoutPresets.value = parseSavedLayoutPresetsJson(
            getSafeString(prefs, KEY_CUSTOM_LAYOUT_PRESETS, null)
        )
        isPrefsInitialized = true
        }
    }

    fun setInitialSetupCompleted(context: Context, completed: Boolean) {
        _initialSetupCompleted.value = completed
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_INITIAL_SETUP_COMPLETED, completed).apply()
    }

    fun setPrivilegeMode(context: Context, mode: com.example.model.PrivilegeMode) {
        _privilegeMode.value = mode
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_PRIVILEGE_MODE, mode.name).apply()
    }

    fun setUsePrimeCoreAffinity(context: Context, enabled: Boolean) {
        _usePrimeCoreAffinity.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_USE_PRIME_CORE_AFFINITY, enabled).apply()
    }

    fun setDisablePanelAnimations(context: Context, disable: Boolean) {
        _disablePanelAnimations.value = disable
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_DISABLE_PANEL_ANIMATIONS, disable).apply()
    }

    fun setScreenRecordResolution(context: Context, res: ScreenRecordResolution) {
        _screenRecordResolution.value = res
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SCREEN_RECORD_RESOLUTION, res.id).apply()
    }

    fun setScreenRecordAudioSource(context: Context, source: ScreenRecordAudioSource) {
        _screenRecordAudioSource.value = source
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SCREEN_RECORD_AUDIO_SOURCE, source.id).apply()
    }

    fun setScreenRecordFps(context: Context, fps: ScreenRecordFps) {
        _screenRecordFps.value = fps
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SCREEN_RECORD_FPS, fps.id).apply()
    }

    fun setScreenRecordShowTouches(context: Context, enabled: Boolean) {
        _screenRecordShowTouches.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_SCREEN_RECORD_SHOW_TOUCHES, enabled).apply()
    }

    fun setEnableCustomVolumePanel(context: Context, enabled: Boolean) {
        _enableCustomVolumePanel.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ENABLE_CUSTOM_VOLUME_PANEL, enabled).apply()
    }

    fun saveStylePreferences(context: Context, style: QsPanelStyle) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putBoolean(getStyleKey(KEY_STYLE_INITIALIZED, style), true)
            putString(getStyleKey(KEY_GRID_LAYOUT, style), _gridLayout.value.id)
            putInt(getStyleKey(KEY_QQS_TILE_SIZE, style), _qqsTileSize.value)
            putInt(getStyleKey(KEY_QQS_TILE_COUNT, style), _qqsTileCount.value)
            putString(getStyleKey(KEY_QQS_CUSTOM_TILE_IDS, style), serializeQqsCustomTileIds(_qqsCustomTileIds.value))
            putBoolean(getStyleKey(KEY_QQS_CUSTOM_LAYOUT_ENABLED, style), _qqsCustomLayoutEnabled.value)
            putString(getStyleKey(KEY_QQS_TILE_CELL_SPANS, style), serializeTileCellSpansJson(_qqsTileCellSpans.value))
            putString(getStyleKey(KEY_QQS_ADVANCED_TILE_POSITIONS, style), serializeAdvancedTilePositionsJson(_qqsAdvancedTilePositions.value))
            putInt(getStyleKey(KEY_QQS_ROW_COUNT, style), _qqsRowCount.value)
            putString(getStyleKey(KEY_QQS_PAGE_ROW_HEIGHTS, style), serializeAdvancedPageRowHeightsJson(_qqsPageRowHeights.value))
            putString(getStyleKey(KEY_QQS_PAGE_LAYER_ORDERS, style), serializePageLayerOrdersJson(_qqsPageLayerOrders.value))
            putString(getStyleKey(KEY_QQS_GLOBAL_TILE_SETTINGS, style), _qqsGlobalTileSettings.value.toJsonString())
            putString(getStyleKey(KEY_QS_LANDSCAPE_LAYOUT, style), _qsLandscapeLayout.value.toJsonString())
            putBoolean(getStyleKey(KEY_SHOW_MEDIA_IN_NOTIFICATION_CONTAINER, style), _showMediaInNotificationContainer.value)
            putString(getStyleKey(KEY_MEDIA_NOTIFICATION_STYLE, style), _mediaNotificationStyle.value.id)
            putBoolean(getStyleKey(KEY_BRIGHTNESS_AT_BOTTOM, style), _brightnessAtBottom.value)
            putBoolean(getStyleKey(KEY_BRIGHTNESS_IN_QQS, style), _brightnessInQqs.value)
            putBoolean(getStyleKey(KEY_SHOW_BRIGHTNESS_GRADIENT, style), _showBrightnessGradient.value)
            putString(getStyleKey(KEY_PROGRESS_BAR_STYLE, style), _progressBarStyle.value.id)
            putString(getStyleKey(KEY_BRIGHTNESS_SLIDER_STYLE, style), _brightnessSliderStyle.value.id)
            putString(getStyleKey(KEY_VOLUME_SLIDER_STYLE, style), _volumeSliderStyle.value.id)
            putString(getStyleKey(KEY_MEDIA_SLIDER_STYLE, style), _mediaSliderStyle.value.id)
            putBoolean(getStyleKey(KEY_SLIDER_SYNC_ALL, style), _sliderSyncAll.value)
            putFloat(getStyleKey(KEY_PANEL_OUTER_CORNER, style), _panelOuterCorner.value)
            putFloat(getStyleKey(KEY_PANEL_INNER_CORNER, style), _panelInnerCorner.value)
            putBoolean(getStyleKey(KEY_PANEL_GLOBAL_CORNER_ENABLED, style), _panelGlobalCornerEnabled.value)
            putFloat(getStyleKey(KEY_PANEL_SIDE_PADDING, style), _panelSidePadding.value)
            putBoolean(getStyleKey(KEY_REMOVE_NOTIFICATION_SPACING, style), _removeNotificationSpacing.value)
            putFloat(getStyleKey(KEY_QS_BACKGROUND_CORNER, style), _qsBackgroundCorner.value)
            putString(getStyleKey(KEY_ENABLED_TILE_SHAPE, style), _enabledTileShapeId.value)
            putString(getStyleKey(KEY_DISABLED_TILE_SHAPE, style), _disabledTileShapeId.value)
            putString(getStyleKey(KEY_COMPLICATION_TILE_SHAPE, style), _complicationTileShapeId.value)
            putString(getStyleKey(KEY_INACTIVE_COMPLICATION_TILE_SHAPE, style), _inactiveComplicationTileShapeId.value)
            putFloat(getStyleKey(KEY_COMPLICATION_ARC_THICKNESS, style), _complicationArcThicknessDp.value)
            putBoolean(getStyleKey(KEY_TILE_OUTLINE_ENABLED, style), _tileOutlineEnabled.value)
            putFloat(getStyleKey(KEY_TILE_OUTLINE_THICKNESS, style), _tileOutlineThicknessDp.value)
            putBoolean(getStyleKey(KEY_COMPLICATION_OUTLINE_ENABLED, style), _complicationOutlineEnabled.value)
            putBoolean(getStyleKey(KEY_ENABLE_LEGACY_TILE_SHAPES, style), _enableLegacyTileShapes.value)
            putBoolean(getStyleKey(KEY_SHOW_MONET_SURFACE_BACKGROUND, style), _showMonetSurfaceBackground.value)
            putFloat(getStyleKey(KEY_MONET_SURFACE_TRANSPARENCY, style), _monetSurfaceTransparency.value)
            putBoolean(getStyleKey(KEY_ENABLE_GLASS_REFRACTION, style), _enableGlassRefraction.value)
            putFloat(getStyleKey(KEY_GLASS_REFRACTION_SENSITIVITY, style), _glassRefractionSensitivity.value)
            putString(getStyleKey(KEY_REFRACTION_STYLE, style), _refractionStyle.value.id)
            putBoolean(getStyleKey(KEY_SHOW_QS_TILE_GRADIENT, style), _showQsTileGradient.value)
            putBoolean(getStyleKey(KEY_SHOW_CARRIER, style), _showCarrier.value)
            putBoolean(getStyleKey(KEY_SHOW_CARRIER_DIVIDER, style), _showCarrierDivider.value)
            putBoolean(getStyleKey(KEY_HIDE_CARRIER_IN_EXPANDED, style), _hideCarrierInExpanded.value)
            putBoolean(getStyleKey(KEY_USE_CLEAR_ALL_FAB, style), _useClearAllFab.value)
            putString(getStyleKey(KEY_CLEAR_ALL_FAB_POSITION, style), _clearAllFabPosition.value.id)
            putString(getStyleKey(KEY_CLEAR_ALL_FAB_SHAPE_ID, style), _clearAllFabShapeId.value)
            putString(getStyleKey(KEY_CLEAR_ALL_FAB_SHAPE, style), _clearAllFabShape.value.id)
            putString(getStyleKey(KEY_CLEAR_ALL_FAB_ICON, style), _clearAllFabIcon.value.id)
            putFloat(getStyleKey(KEY_CLEAR_ALL_FAB_OFFSET_X, style), _clearAllFabOffsetX.value)
            putFloat(getStyleKey(KEY_CLEAR_ALL_FAB_OFFSET_Y, style), _clearAllFabOffsetY.value)
            putInt(getStyleKey(KEY_CLEAR_ALL_FAB_SIZE, style), _clearAllFabSize.value)
            putBoolean(getStyleKey(KEY_DISABLE_CLEAR_ALL_BG, style), _disableClearAllBackground.value)
            putBoolean(getStyleKey(KEY_DISABLE_CLEAR_ALL_LABEL, style), _disableClearAllLabel.value)
            putInt(getStyleKey(KEY_CLEAR_ALL_ICON_SIZE, style), _clearAllIconSize.value)
            putBoolean(getStyleKey(KEY_ENABLE_QQS_HORIZONTAL_SCROLL, style), _enableQqsHorizontalScroll.value)
            putBoolean(getStyleKey(KEY_EXPERIMENTAL_ADVANCED_EDIT_MODE, style), _experimentalAdvancedEditMode.value)
            putString(getStyleKey(KEY_TILE_CELL_SPANS, style), serializeTileCellSpansJson(_tileCellSpans.value))
            putString(getStyleKey(KEY_LARGE_TILE_STYLES, style), serializeLargeTileStylesJson(_largeTileStyles.value))
            putString(getStyleKey(KEY_GLOBAL_TILE_STYLE, style), serializeSingleLargeTileStyleJson(_globalTileStyle.value))
            putString(getStyleKey(KEY_TILE_CUSTOM_SHAPES, style), serializeTileCustomShapesJson(_tileCustomShapes.value))
            putString(getStyleKey(KEY_TILE_CUSTOM_INACTIVE_SHAPES, style), serializeTileCustomShapesJson(_tileCustomInactiveShapes.value))
            putBoolean(getStyleKey(KEY_REPLACE_XML_WITH_ROUNDED_SHAPE, style), _replaceCustomXmlWithRoundedShape.value)
            putFloat(getStyleKey(KEY_GLOBAL_TILE_ACTIVE_CORNER_DP, style), _globalTileActiveCornerDp.value)
            putFloat(getStyleKey(KEY_GLOBAL_TILE_INACTIVE_CORNER_DP, style), _globalTileInactiveCornerDp.value)
            putString(getStyleKey(KEY_TILE_CORNER_STYLES, style), serializeTileCornerStylesJson(_tileCornerStyles.value))
            putString(getStyleKey(KEY_TILE_INSIDE_STYLES, style), serializeTileInsideStylesJson(_tileInsideStyles.value))
            putString(getStyleKey(KEY_QQS_LARGE_TILE_STYLES, style), serializeLargeTileStylesJson(_qqsLargeTileStyles.value))
            putString(getStyleKey(KEY_QQS_TILE_CUSTOM_SHAPES, style), serializeTileCustomShapesJson(_qqsTileCustomShapes.value))
            putString(getStyleKey(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES, style), serializeTileCustomShapesJson(_qqsTileCustomInactiveShapes.value))
            putString(getStyleKey(KEY_QQS_TILE_CORNER_STYLES, style), serializeTileCornerStylesJson(_qqsTileCornerStyles.value))
            putString(getStyleKey(KEY_QQS_TILE_INSIDE_STYLES, style), serializeTileInsideStylesJson(_qqsTileInsideStyles.value))
            putString(getStyleKey(KEY_TILE_INSIDE_ICON_POSITION, style), _tileInsideIconPosition.value.id)
            putBoolean(getStyleKey(KEY_TILE_ICON_BG_ENABLED, style), _tileIconBgEnabled.value)
            putBoolean(getStyleKey(KEY_TILE_ICON_BG_USE_ROUNDED, style), _tileIconBgUseRounded.value)
            putFloat(getStyleKey(KEY_TILE_ICON_BG_CORNER_DP, style), _tileIconBgCornerDp.value)
            putString(getStyleKey(KEY_TILE_ICON_BG_SHAPE_ID, style), _tileIconBgShapeId.value)
            putString(getStyleKey(KEY_TILE_ICON_BG_STYLE, style), _tileIconBgStyle.value.id)
            putBoolean(getStyleKey(KEY_TILE_LABELS_INSIDE, style), _tileLabelsInside.value)
            putBoolean(getStyleKey(KEY_HIDE_TILE_SUBTITLES, style), _hideTileSubtitles.value)
            putBoolean(getStyleKey(KEY_TILE_SUBTITLES_INSIDE, style), _tileSubtitlesInside.value)
            putString(getStyleKey(KEY_TILE_INSIDE_LABEL_POSITION, style), _tileInsideLabelPosition.value.id)
            putFloat(getStyleKey(KEY_TILE_INSIDE_ICON_SIZE_DP, style), _tileInsideIconSizeDp.value)
            putFloat(getStyleKey(KEY_TILE_INSIDE_LABEL_SIZE_SP, style), _tileInsideLabelSizeSp.value)
            putFloat(getStyleKey(KEY_TILE_INSIDE_ICON_OFFSET_PADDING_DP, style), _tileInsideIconOffsetPaddingDp.value)
            putFloat(getStyleKey(KEY_TILE_INSIDE_LABEL_OFFSET_PADDING_DP, style), _tileInsideLabelOffsetPaddingDp.value)
            putFloat(getStyleKey(KEY_ADVANCED_TILE_SPACING_DP, style), _advancedTileSpacingDp.value)
            putFloat(getStyleKey(KEY_ADVANCED_TILE_HEIGHT_DP, style), _advancedTileHeightDp.value)
            putInt(getStyleKey(KEY_ADVANCED_ADDITIONAL_ROWS, style), _advancedAdditionalRows.value)
            putBoolean(getStyleKey(KEY_ADVANCED_SEPARATE_ROW_HEIGHT, style), _advancedSeparateRowHeight.value)
            putString(getStyleKey(KEY_ADVANCED_PAGE_ROW_HEIGHTS, style), serializeAdvancedPageRowHeightsJson(_advancedPageRowHeights.value))
            putString(getStyleKey(KEY_ADVANCED_PAGE_LAYER_ORDERS, style), serializePageLayerOrdersJson(_advancedPageLayerOrders.value))
            putBoolean(getStyleKey(KEY_ADVANCED_ALLOW_OVERLAP_EDITING, style), _advancedAllowOverlapEditing.value)
            putString(getStyleKey(KEY_ADVANCED_TILE_POSITIONS, style), serializeAdvancedTilePositionsJson(_advancedTilePositions.value))
            putString(getStyleKey(KEY_BRIGHTNESS_TILE_SLIDER_STYLE, style), _brightnessTileSliderStyle.value.id)
            putString(getStyleKey(KEY_VOLUME_TILE_SLIDER_STYLE, style), _volumeTileSliderStyle.value.id)
            putString(getStyleKey(KEY_VOLUME_2X2_VARIANT, style), _volume2x2Variant.value.id)
            putBoolean(getStyleKey(KEY_MEDIA_4X1_HIDE_ARTWORK, style), _media4x1Config.value.hideArtwork)
            putBoolean(getStyleKey(KEY_MEDIA_4X1_SHOW_PREV, style), _media4x1Config.value.showPrevButton)
            putBoolean(getStyleKey(KEY_MEDIA_4X1_SHOW_PLAY_PAUSE, style), _media4x1Config.value.showPlayPauseButton)
            putBoolean(getStyleKey(KEY_MEDIA_4X1_SHOW_NEXT, style), _media4x1Config.value.showNextButton)
            putFloat(getStyleKey(KEY_BATTERY_COMPLICATION_CORNER_DP, style), _batteryComplicationCornerDp.value)
            putBoolean(getStyleKey(KEY_APP_WIDGET_REMOVE_BACKGROUND, style), _appWidgetRemoveBackground.value)
            putFloat(getStyleKey(KEY_APP_WIDGET_CONTENT_PADDING_DP, style), _appWidgetContentPaddingDp.value)
            putFloat(getStyleKey(KEY_APP_WIDGET_WIDTH_SCALE, style), _appWidgetWidthScale.value)
            putBoolean(getStyleKey(KEY_APP_WIDGET_HIDE_SUBTITLES, style), _hideWidgetSubtitles.value)
            putFloat(getStyleKey(KEY_COMPLICATION_WIDTH_SCALE, style), _complicationWidthScale.value)
            putBoolean(getStyleKey(KEY_ENABLE_QQS_COMPLICATIONS_ROW, style), _enableQqsComplicationsRow.value)
            putString(getStyleKey(KEY_QQS_2X1_COMPLICATION_IDS, style), _qqs2x1ComplicationIds.value.joinToString(","))
            putBoolean(getStyleKey(KEY_QQS_2X1_HORIZONTAL_LINE, style), _qqs2x1HorizontalLine.value)
            putBoolean(getStyleKey(KEY_QQS_2X1_PERIMETER_PROGRESS, style), _qqs2x1PerimeterProgress.value)
            putFloat(getStyleKey(KEY_QQS_2X1_ACTIVE_CORNER_DP, style), _qqs2x1ActiveCornerDp.value)
            putFloat(getStyleKey(KEY_QQS_2X1_INACTIVE_CORNER_DP, style), _qqs2x1InactiveCornerDp.value)
            putInt(getStyleKey(KEY_QQS_2X1_TILE_HEIGHT_DP, style), _qqs2x1TileHeightDp.value)
            putBoolean(getStyleKey(KEY_HIDE_DATE_IN_EXPANDED, style), _hideDateInExpanded.value)
            putBoolean(getStyleKey(KEY_DISABLE_LABELS_IN_EXPANDED, style), _disableLabelsInExpanded.value)
            putFloat(getStyleKey(KEY_QS_TILE_LABEL_FONT_SIZE, style), _qsTileLabelFontSize.value)
            putFloat(getStyleKey(KEY_QS_TILE_SUBTITLE_FONT_SIZE, style), _qsTileSubtitleFontSize.value)
            putBoolean(getStyleKey(KEY_ENABLE_PANEL_SHADOWS, style), _enablePanelShadows.value)
            putBoolean(getStyleKey(KEY_ENABLE_PANEL_TOP_RIM, style), _enablePanelTopRim.value)
            putBoolean(getStyleKey(KEY_ENABLE_TILE_TOP_RIM, style), _enableTileTopRim.value)
            putFloat(getStyleKey(KEY_TOP_RIM_ALPHA, style), _topRimAlpha.value)
            putBoolean(getStyleKey(KEY_ENABLE_PANEL_BOTTOM_ACCENT_LINE, style), _enablePanelBottomAccentLine.value)
            putFloat(getStyleKey(KEY_PANEL_BOTTOM_ACCENT_THICKNESS, style), _panelBottomAccentThickness.value)
            putFloat(getStyleKey(KEY_PANEL_BOTTOM_ACCENT_LENGTH, style), _panelBottomAccentLength.value)
            putFloat(getStyleKey(KEY_PANEL_BOTTOM_ACCENT_SIDE_EXT, style), _panelBottomAccentSideExt.value)
            putFloat(getStyleKey(KEY_PANEL_BOTTOM_ACCENT_END_TAPER, style), _panelBottomAccentEndTaper.value)
            putFloat(getStyleKey(KEY_PANEL_BOTTOM_ACCENT_ALPHA, style), _panelBottomAccentAlpha.value)
            putFloat(getStyleKey(KEY_PANEL_SHADOW_ELEVATION, style), _panelShadowElevation.value)
            putFloat(getStyleKey(KEY_PANEL_SHADOW_OFFSET_Y, style), _panelShadowOffsetY.value)
            putFloat(getStyleKey(KEY_PANEL_SHADOW_ALPHA, style), _panelShadowAlpha.value)
            putBoolean(getStyleKey(KEY_SHOW_CUSTOM_HEADER_IMAGE, style), _showCustomHeaderImage.value)
            putString(getStyleKey(KEY_CUSTOM_HEADER_IMAGE_URI, style), _customHeaderImageUri.value)
            putString(getStyleKey(KEY_CUSTOM_HEADER_IMAGE_TITLE, style), _customHeaderImageTitle.value)
            putFloat(getStyleKey(KEY_CUSTOM_HEADER_IMAGE_HEIGHT, style), _customHeaderImageHeight.value)
            putFloat(getStyleKey(KEY_CUSTOM_HEADER_IMAGE_OPACITY, style), _customHeaderImageOpacity.value)
            putBoolean(getStyleKey(KEY_SHOW_CUSTOM_HEADER_MONET_GRADIENT, style), _showCustomHeaderMonetGradient.value)
            putFloat(getStyleKey(KEY_CUSTOM_HEADER_MONET_GRADIENT_HEIGHT, style), _customHeaderMonetGradientHeight.value)
            putBoolean(getStyleKey(KEY_HIDE_BRIGHTNESS_SLIDER, style), _hideBrightnessSlider.value)
            putBoolean(getStyleKey(KEY_HIDE_BRIGHTNESS_PERCENTAGE, style), _hideBrightnessPercentage.value)
            putBoolean(getStyleKey(KEY_HIDE_BRIGHTNESS_ICON, style), _hideBrightnessIcon.value)
            putBoolean(getStyleKey(KEY_SHOW_BRIGHTNESS_PLUS_MINUS, style), _showBrightnessPlusMinus.value)
            putBoolean(getStyleKey(KEY_SHOW_BRIGHTNESS_CONTROLS_BACKGROUND, style), _showBrightnessControlsBackground.value)
            apply()
        }
    }

    fun loadStylePreferences(context: Context, style: QsPanelStyle) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isInitialized = prefs.getBoolean(getStyleKey(KEY_STYLE_INITIALIZED, style), false)

        val defaultGridLayout = when (style) {
            QsPanelStyle.DEFAULT -> QsGridLayout.DEFAULT
            QsPanelStyle.ANDROID_OREO, QsPanelStyle.ANDROID_MARSHMALLOW, QsPanelStyle.ANDROID_KITKAT -> QsGridLayout.GRID_3X3
        }
        val defaultQqsTileSize = when (style) {
            QsPanelStyle.DEFAULT -> 48
            QsPanelStyle.ANDROID_OREO -> 54
            else -> 24
        }
        val defaultQqsTileCount = when (style) {
            QsPanelStyle.DEFAULT -> 6
            QsPanelStyle.ANDROID_OREO -> 6
            else -> 5
        }
        val defaultMediaInNotif = when (style) {
            QsPanelStyle.DEFAULT -> false
            else -> true
        }
        val defaultMediaNotifStyle = when (style) {
            QsPanelStyle.ANDROID_MARSHMALLOW, QsPanelStyle.ANDROID_KITKAT -> MediaNotificationStyle.COMPACT
            else -> MediaNotificationStyle.ANDROID_10
        }
        val defaultBrightnessAtBottom = false
        val defaultBrightnessInQqs = (style == QsPanelStyle.ANDROID_OREO)
        val defaultPanelOuterCorner = when (style) {
            QsPanelStyle.DEFAULT -> 20.0f
            QsPanelStyle.ANDROID_MARSHMALLOW -> 4.0f
            else -> 0.0f
        }
        val defaultPanelInnerCorner = when (style) {
            QsPanelStyle.DEFAULT -> 5.0f
            QsPanelStyle.ANDROID_MARSHMALLOW -> 4.0f
            else -> 0.0f
        }
        val defaultGlobalCornerEnabled = when (style) {
            QsPanelStyle.DEFAULT -> false
            else -> true
        }
        val defaultPanelSidePadding = when (style) {
            QsPanelStyle.ANDROID_OREO, QsPanelStyle.ANDROID_KITKAT -> 0.0f
            else -> 12.0f
        }
        val defaultTileOutline = (style == QsPanelStyle.ANDROID_OREO)
        val defaultUseClearAllFab = (style == QsPanelStyle.DEFAULT)

        fun readStyleBool(key: String, default: Boolean): Boolean {
            val globalVal = prefs.getBoolean(key, default)
            val styleKey = getStyleKey(key, style)
            return if (isInitialized && prefs.contains(styleKey)) prefs.getBoolean(styleKey, globalVal)
            else if (isInitialized) globalVal
            else default
        }

        fun readStyleInt(key: String, default: Int): Int {
            val globalVal = prefs.getInt(key, default)
            val styleKey = getStyleKey(key, style)
            return if (isInitialized && prefs.contains(styleKey)) prefs.getInt(styleKey, globalVal)
            else if (isInitialized) globalVal
            else default
        }

        fun readStyleFloat(key: String, default: Float): Float {
            val globalVal = prefs.getFloat(key, default)
            val styleKey = getStyleKey(key, style)
            return if (isInitialized && prefs.contains(styleKey)) prefs.getFloat(styleKey, globalVal)
            else if (isInitialized) globalVal
            else default
        }

        fun readStyleString(key: String, default: String): String {
            val globalVal = getSafeString(prefs, key, default) ?: default
            val styleKey = getStyleKey(key, style)
            return if (isInitialized && prefs.contains(styleKey)) getSafeString(prefs, styleKey, globalVal) ?: globalVal
            else if (isInitialized) globalVal
            else default
        }

        val targetGridLayout = if (isInitialized) {
            QsGridLayout.fromId(readStyleString(KEY_GRID_LAYOUT, defaultGridLayout.id))
        } else defaultGridLayout

        val targetQqsTileSize = if (isInitialized) {
            val size = readStyleInt(KEY_QQS_TILE_SIZE, defaultQqsTileSize)
            when {
                style == QsPanelStyle.ANDROID_OREO && size == 24 -> defaultQqsTileSize
                style == QsPanelStyle.DEFAULT && size !in 32..72 -> defaultQqsTileSize
                else -> size
            }
        } else defaultQqsTileSize
        val targetQqsTileCount = if (isInitialized) readStyleInt(KEY_QQS_TILE_COUNT, defaultQqsTileCount) else defaultQqsTileCount
        val targetQqsCustomTileIds = if (isInitialized) {
            val styleCustomKey = getStyleKey(KEY_QQS_CUSTOM_TILE_IDS, style)
            val rawCustom = if (prefs.contains(styleCustomKey)) {
                getSafeString(prefs, styleCustomKey, "")
            } else {
                getSafeString(prefs, KEY_QQS_CUSTOM_TILE_IDS, "")
            }
            parseQqsCustomTileIds(rawCustom)
        } else emptyList()
        val targetQqsTileCellSpans = parseTileCellSpansJson(if (isInitialized) readStyleString(KEY_QQS_TILE_CELL_SPANS, "{}") else "{}")
        val targetQqsAdvancedTilePositions = parseAdvancedTilePositionsJson(if (isInitialized) readStyleString(KEY_QQS_ADVANCED_TILE_POSITIONS, "{}") else "{}")
        val targetQqsRowCount = if (isInitialized) {
            readStyleInt(KEY_QQS_ROW_COUNT, DEFAULT_QQS_ROW_COUNT).coerceIn(MIN_QQS_ROW_COUNT, MAX_QQS_ROW_COUNT)
        } else DEFAULT_QQS_ROW_COUNT
        val targetQqsPageRowHeights = parseAdvancedPageRowHeightsJson(if (isInitialized) readStyleString(KEY_QQS_PAGE_ROW_HEIGHTS, "{}") else "{}")
        val targetQqsPageLayerOrders = parsePageLayerOrdersJson(if (isInitialized) readStyleString(KEY_QQS_PAGE_LAYER_ORDERS, "{}") else "{}")
        val targetQqsCustomLayoutEnabled = (if (isInitialized) readStyleBool(KEY_QQS_CUSTOM_LAYOUT_ENABLED, false) else false) ||
            targetQqsCustomTileIds.isNotEmpty() ||
            targetQqsTileCellSpans.isNotEmpty() ||
            targetQqsAdvancedTilePositions.isNotEmpty() ||
            targetQqsRowCount > DEFAULT_QQS_ROW_COUNT
        val targetQqsGlobalTileSettings = QqsGlobalTileSettings.fromJsonString(
            if (isInitialized) readStyleString(KEY_QQS_GLOBAL_TILE_SETTINGS, "") else ""
        )
        val targetQsLandscapeLayout = QsLandscapeLayoutConfig.fromJsonString(
            if (isInitialized) readStyleString(KEY_QS_LANDSCAPE_LAYOUT, "") else ""
        )
        val targetMediaInNotif = if (isInitialized) readStyleBool(KEY_SHOW_MEDIA_IN_NOTIFICATION_CONTAINER, defaultMediaInNotif) else defaultMediaInNotif
        val targetMediaNotifStyle = if (isInitialized) {
            MediaNotificationStyle.fromId(readStyleString(KEY_MEDIA_NOTIFICATION_STYLE, defaultMediaNotifStyle.id))
        } else defaultMediaNotifStyle
        val targetBrightnessAtBottom = if (isInitialized) readStyleBool(KEY_BRIGHTNESS_AT_BOTTOM, defaultBrightnessAtBottom) else defaultBrightnessAtBottom
        val defaultBrightnessInQqsForStyle = if (style == QsPanelStyle.ANDROID_OREO) false else defaultBrightnessInQqs
        val targetBrightnessInQqs = if (style == QsPanelStyle.ANDROID_OREO) false else if (isInitialized) readStyleBool(KEY_BRIGHTNESS_IN_QQS, defaultBrightnessInQqsForStyle) else defaultBrightnessInQqsForStyle
        val targetShowBrightnessGradient = if (isInitialized) readStyleBool(KEY_SHOW_BRIGHTNESS_GRADIENT, false) else false

        val targetProgressBarStyle = if (isInitialized) {
            ProgressBarStyle.fromId(readStyleString(KEY_PROGRESS_BAR_STYLE, ProgressBarStyle.DEFAULT.id))
        } else ProgressBarStyle.DEFAULT

        val targetBrightnessSliderStyle = if (isInitialized) {
            ProgressBarStyle.fromId(readStyleString(KEY_BRIGHTNESS_SLIDER_STYLE, targetProgressBarStyle.id))
        } else ProgressBarStyle.DEFAULT

        val targetVolumeSliderStyle = if (isInitialized) {
            ProgressBarStyle.fromId(readStyleString(KEY_VOLUME_SLIDER_STYLE, targetProgressBarStyle.id))
        } else ProgressBarStyle.DEFAULT

        val targetMediaSliderStyle = if (isInitialized) {
            ProgressBarStyle.fromId(readStyleString(KEY_MEDIA_SLIDER_STYLE, targetProgressBarStyle.id))
        } else ProgressBarStyle.DEFAULT

        val targetSliderSyncAll = if (isInitialized) readStyleBool(KEY_SLIDER_SYNC_ALL, true) else true

        val targetPanelOuterCorner = if (isInitialized) {
            val corner = readStyleFloat(KEY_PANEL_OUTER_CORNER, defaultPanelOuterCorner)
            if (style == QsPanelStyle.ANDROID_MARSHMALLOW && corner == 0.0f) defaultPanelOuterCorner else corner
        } else defaultPanelOuterCorner
        val targetPanelInnerCorner = if (isInitialized) {
            val corner = readStyleFloat(KEY_PANEL_INNER_CORNER, defaultPanelInnerCorner)
            if (style == QsPanelStyle.ANDROID_MARSHMALLOW && corner == 0.0f) defaultPanelInnerCorner else corner
        } else defaultPanelInnerCorner
        val targetGlobalCorner = if (isInitialized) readStyleBool(KEY_PANEL_GLOBAL_CORNER_ENABLED, defaultGlobalCornerEnabled) else defaultGlobalCornerEnabled
        val targetPanelSidePadding = (if (isInitialized) readStyleFloat(KEY_PANEL_SIDE_PADDING, defaultPanelSidePadding) else defaultPanelSidePadding).coerceIn(0.0f, 32.0f)
        val targetRemoveNotificationSpacing = if (isInitialized) readStyleBool(KEY_REMOVE_NOTIFICATION_SPACING, false) else false
        val targetQsBgCorner = if (isInitialized) readStyleFloat(KEY_QS_BACKGROUND_CORNER, targetPanelOuterCorner) else targetPanelOuterCorner

        val targetEnabledShapeId = if (isInitialized) {
            val styleEnabledKey = getStyleKey(KEY_ENABLED_TILE_SHAPE, style)
            val fallbackEnabled = getSafeString(prefs, KEY_ENABLED_TILE_SHAPE, null)
                ?: getSafeString(prefs, KEY_TILE_SHAPE, null)
                ?: "circle"
            if (prefs.contains(styleEnabledKey)) {
                getSafeString(prefs, styleEnabledKey, fallbackEnabled) ?: fallbackEnabled
            } else {
                fallbackEnabled
            }
        } else "circle"
        val targetDisabledShapeId = if (isInitialized) readStyleString(KEY_DISABLED_TILE_SHAPE, "circle") else "circle"
        val targetTileOutline = if (isInitialized) readStyleBool(KEY_TILE_OUTLINE_ENABLED, defaultTileOutline) else defaultTileOutline
        val targetTileOutlineThickness = readStyleFloat(KEY_TILE_OUTLINE_THICKNESS, 1.2f).coerceIn(0.5f, 6.0f)
        val targetComplicationOutline = readStyleBool(KEY_COMPLICATION_OUTLINE_ENABLED, false)
        val targetLegacyShapes = if (isInitialized) readStyleBool(KEY_ENABLE_LEGACY_TILE_SHAPES, false) else false

        val targetShowMonetSurfaceBg = if (isInitialized) readStyleBool(KEY_SHOW_MONET_SURFACE_BACKGROUND, false) else false
        val targetMonetSurfaceTransparency = if (isInitialized) readStyleFloat(KEY_MONET_SURFACE_TRANSPARENCY, 0.0f).coerceIn(0f, 0.95f) else 0.0f
        val targetEnableGlassRefraction = _glassBackdropMode.value == GlassBackdropMode.LIQUID
        val targetRefractionStyle = if (isInitialized) RefractionStyle.fromId(readStyleString(KEY_REFRACTION_STYLE, RefractionStyle.LIQUID.id)) else RefractionStyle.LIQUID
        val targetGlassRefractionSensitivity = if (isInitialized) readStyleFloat(KEY_GLASS_REFRACTION_SENSITIVITY, targetRefractionStyle.defaultSensitivity).coerceIn(0.1f, 1.0f) else targetRefractionStyle.defaultSensitivity
        val targetShowQsTileGradient = if (isInitialized) readStyleBool(KEY_SHOW_QS_TILE_GRADIENT, false) else false
        val targetShowCarrier = if (isInitialized) readStyleBool(KEY_SHOW_CARRIER, true) else true
        val targetShowCarrierDivider = if (isInitialized) readStyleBool(KEY_SHOW_CARRIER_DIVIDER, true) else true
        val targetHideCarrierInExpanded = if (isInitialized) readStyleBool(KEY_HIDE_CARRIER_IN_EXPANDED, false) else false

        val savedGlobalUseClearAllFab = prefs.getBoolean(KEY_USE_CLEAR_ALL_FAB, defaultUseClearAllFab)
        val targetUseClearAllFab = if (isInitialized) readStyleBool(KEY_USE_CLEAR_ALL_FAB, savedGlobalUseClearAllFab) else defaultUseClearAllFab
        val savedGlobalPos = getSafeString(prefs, KEY_CLEAR_ALL_FAB_POSITION, ClearAllFabPosition.CENTER.id) ?: ClearAllFabPosition.CENTER.id
        val targetClearAllFabPos = if (isInitialized) ClearAllFabPosition.fromId(readStyleString(KEY_CLEAR_ALL_FAB_POSITION, savedGlobalPos)) else ClearAllFabPosition.fromId(savedGlobalPos)
        val savedGlobalFabShapeId = getSafeString(prefs, KEY_CLEAR_ALL_FAB_SHAPE_ID, "circle") ?: "circle"
        val targetClearAllFabShapeId = if (isInitialized) readStyleString(KEY_CLEAR_ALL_FAB_SHAPE_ID, savedGlobalFabShapeId) else savedGlobalFabShapeId
        val savedGlobalFabShape = getSafeString(prefs, KEY_CLEAR_ALL_FAB_SHAPE, ClearAllFabShape.CIRCLE.id) ?: ClearAllFabShape.CIRCLE.id
        val targetClearAllFabShape = if (isInitialized) ClearAllFabShape.fromId(readStyleString(KEY_CLEAR_ALL_FAB_SHAPE, savedGlobalFabShape)) else ClearAllFabShape.fromId(savedGlobalFabShape)
        val savedGlobalFabIcon = getSafeString(prefs, KEY_CLEAR_ALL_FAB_ICON, ClearAllFabIcon.CLEAR_ALL.id) ?: ClearAllFabIcon.CLEAR_ALL.id
        val targetClearAllFabIcon = if (isInitialized) ClearAllFabIcon.fromId(readStyleString(KEY_CLEAR_ALL_FAB_ICON, savedGlobalFabIcon)) else ClearAllFabIcon.fromId(savedGlobalFabIcon)
        val savedGlobalFabOffsetX = prefs.getFloat(KEY_CLEAR_ALL_FAB_OFFSET_X, 0f)
        val targetClearAllFabOffsetX = if (isInitialized) readStyleFloat(KEY_CLEAR_ALL_FAB_OFFSET_X, savedGlobalFabOffsetX) else savedGlobalFabOffsetX
        val savedGlobalFabOffsetY = prefs.getFloat(KEY_CLEAR_ALL_FAB_OFFSET_Y, 0f)
        val targetClearAllFabOffsetY = if (isInitialized) readStyleFloat(KEY_CLEAR_ALL_FAB_OFFSET_Y, savedGlobalFabOffsetY) else savedGlobalFabOffsetY
        val savedGlobalFabSize = prefs.getInt(KEY_CLEAR_ALL_FAB_SIZE, 64)
        val targetClearAllFabSize = if (isInitialized) readStyleInt(KEY_CLEAR_ALL_FAB_SIZE, savedGlobalFabSize) else savedGlobalFabSize
        val targetDisableClearAllBg = if (isInitialized) readStyleBool(KEY_DISABLE_CLEAR_ALL_BG, false) else false
        val targetDisableClearAllLabel = if (isInitialized) readStyleBool(KEY_DISABLE_CLEAR_ALL_LABEL, false) else false
        val targetClearAllIconSize = if (isInitialized) readStyleInt(KEY_CLEAR_ALL_ICON_SIZE, 24) else 24
        val targetEnableQqsHorizontalScroll = if (isInitialized) readStyleBool(KEY_ENABLE_QQS_HORIZONTAL_SCROLL, false) else false
        val targetExperimentalAdvancedEditMode = if (isInitialized) readStyleBool(KEY_EXPERIMENTAL_ADVANCED_EDIT_MODE, false) else false
        val targetTileCellSpansRaw = if (isInitialized) readStyleString(KEY_TILE_CELL_SPANS, "{}") else "{}"
        val targetTileCellSpans = parseTileCellSpansJson(targetTileCellSpansRaw)
        val targetLargeTileStyles = parseLargeTileStylesJson(if (isInitialized) readStyleString(KEY_LARGE_TILE_STYLES, "{}") else "{}")
        val targetGlobalTileStyle = parseSingleLargeTileStyleJson(if (isInitialized) readStyleString(KEY_GLOBAL_TILE_STYLE, "{}") else "{}")
        val targetTileCustomShapes = parseTileCustomShapesJson(if (isInitialized) readStyleString(KEY_TILE_CUSTOM_SHAPES, "{}") else "{}")
        val targetTileCustomInactiveShapes = parseTileCustomShapesJson(if (isInitialized) readStyleString(KEY_TILE_CUSTOM_INACTIVE_SHAPES, "{}") else "{}")
        val targetReplaceXmlWithRounded = if (isInitialized) readStyleBool(KEY_REPLACE_XML_WITH_ROUNDED_SHAPE, false) else false
        val targetGlobalTileActiveCornerDp = if (isInitialized) readStyleFloat(KEY_GLOBAL_TILE_ACTIVE_CORNER_DP, 22.0f).coerceIn(0f, MAX_TILE_CORNER_DP) else 22.0f
        val targetGlobalTileInactiveCornerDp = if (isInitialized) readStyleFloat(KEY_GLOBAL_TILE_INACTIVE_CORNER_DP, 22.0f).coerceIn(0f, MAX_TILE_CORNER_DP) else 22.0f
        val targetTileCornerStyles = parseTileCornerStylesJson(if (isInitialized) readStyleString(KEY_TILE_CORNER_STYLES, "{}") else "{}")
        val targetTileInsideStyles = parseTileInsideStylesJson(if (isInitialized) readStyleString(KEY_TILE_INSIDE_STYLES, "{}") else "{}")
        val targetQqsLargeTileStyles = parseLargeTileStylesJson(if (isInitialized) readStyleString(KEY_QQS_LARGE_TILE_STYLES, "{}") else "{}")
        val targetQqsTileCustomShapes = parseTileCustomShapesJson(if (isInitialized) readStyleString(KEY_QQS_TILE_CUSTOM_SHAPES, "{}") else "{}")
        val targetQqsTileCustomInactiveShapes = parseTileCustomShapesJson(if (isInitialized) readStyleString(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES, "{}") else "{}")
        val targetQqsTileCornerStyles = parseTileCornerStylesJson(if (isInitialized) readStyleString(KEY_QQS_TILE_CORNER_STYLES, "{}") else "{}")
        val targetQqsTileInsideStyles = parseTileInsideStylesJson(if (isInitialized) readStyleString(KEY_QQS_TILE_INSIDE_STYLES, "{}") else "{}")
        val targetTileInsideIconPosition = TileInsideIconPosition.fromId(
            if (isInitialized) readStyleString(KEY_TILE_INSIDE_ICON_POSITION, TileInsideIconPosition.CENTER.id)
            else TileInsideIconPosition.CENTER.id
        )
        val targetTileIconBgEnabled = if (isInitialized) readStyleBool(KEY_TILE_ICON_BG_ENABLED, false) else false
        val targetTileIconBgUseRounded = if (isInitialized) readStyleBool(KEY_TILE_ICON_BG_USE_ROUNDED, true) else true
        val targetTileIconBgCornerDp = if (isInitialized) readStyleFloat(KEY_TILE_ICON_BG_CORNER_DP, 12.0f).coerceIn(0f, 28f) else 12.0f
        val targetTileIconBgShapeId = if (isInitialized) readStyleString(KEY_TILE_ICON_BG_SHAPE_ID, "circle").ifBlank { "circle" } else "circle"
        val targetTileIconBgStyle = TileIconBgStyle.fromId(
            if (isInitialized) readStyleString(KEY_TILE_ICON_BG_STYLE, TileIconBgStyle.SOFT_TINTED.id)
            else TileIconBgStyle.SOFT_TINTED.id
        )
        val targetTileLabelsInside = if (isInitialized) readStyleBool(KEY_TILE_LABELS_INSIDE, false) else false
        val targetHideTileSubtitles = if (isInitialized) readStyleBool(KEY_HIDE_TILE_SUBTITLES, false) else false
        val targetTileSubtitlesInside = if (isInitialized) readStyleBool(KEY_TILE_SUBTITLES_INSIDE, false) else false
        val targetTileInsideLabelPosition = TileInsideLabelPosition.fromId(
            if (isInitialized) readStyleString(KEY_TILE_INSIDE_LABEL_POSITION, TileInsideLabelPosition.BOTTOM_CENTER.id)
            else TileInsideLabelPosition.BOTTOM_CENTER.id
        )
        val targetTileInsideIconSizeDp = if (isInitialized) {
            readStyleFloat(KEY_TILE_INSIDE_ICON_SIZE_DP, com.example.model.TileInsideStyle.DEFAULT_ICON_SIZE_DP)
                .coerceIn(com.example.model.TileInsideStyle.MIN_ICON_SIZE_DP, com.example.model.TileInsideStyle.MAX_ICON_SIZE_DP)
        } else com.example.model.TileInsideStyle.DEFAULT_ICON_SIZE_DP
        val targetTileInsideLabelSizeSp = if (isInitialized) {
            readStyleFloat(KEY_TILE_INSIDE_LABEL_SIZE_SP, com.example.model.TileInsideStyle.DEFAULT_LABEL_SIZE_SP)
                .coerceIn(com.example.model.TileInsideStyle.MIN_LABEL_SIZE_SP, com.example.model.TileInsideStyle.MAX_LABEL_SIZE_SP)
        } else com.example.model.TileInsideStyle.DEFAULT_LABEL_SIZE_SP
        val targetTileInsideIconOffsetPaddingDp = if (isInitialized) {
            readStyleFloat(KEY_TILE_INSIDE_ICON_OFFSET_PADDING_DP, com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP)
                .coerceIn(com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP, com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP)
        } else com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP
        val targetTileInsideLabelOffsetPaddingDp = if (isInitialized) {
            readStyleFloat(KEY_TILE_INSIDE_LABEL_OFFSET_PADDING_DP, com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP)
                .coerceIn(com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP, com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP)
        } else com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP
        val targetAdvancedTileSpacingDp = if (isInitialized) {
            readStyleFloat(KEY_ADVANCED_TILE_SPACING_DP, DEFAULT_ADVANCED_TILE_SPACING_DP)
                .coerceIn(MIN_ADVANCED_TILE_SPACING_DP, MAX_ADVANCED_TILE_SPACING_DP)
        } else DEFAULT_ADVANCED_TILE_SPACING_DP
        val rawTargetTileHeightDp = if (isInitialized) {
            readStyleFloat(KEY_ADVANCED_TILE_HEIGHT_DP, AUTO_ADVANCED_TILE_HEIGHT_DP)
        } else AUTO_ADVANCED_TILE_HEIGHT_DP
        val targetAdvancedTileHeightDp = if (rawTargetTileHeightDp <= 0.5f) {
            AUTO_ADVANCED_TILE_HEIGHT_DP
        } else {
            rawTargetTileHeightDp.coerceIn(MIN_ADVANCED_TILE_HEIGHT_DP, MAX_ADVANCED_TILE_HEIGHT_DP)
        }
        val targetAdvancedAdditionalRows = if (isInitialized) {
            readStyleInt(KEY_ADVANCED_ADDITIONAL_ROWS, DEFAULT_ADVANCED_ADDITIONAL_ROWS)
                .coerceIn(MIN_ADVANCED_ADDITIONAL_ROWS, MAX_ADVANCED_ADDITIONAL_ROWS)
        } else DEFAULT_ADVANCED_ADDITIONAL_ROWS
        val targetAdvancedSeparateRowHeight = if (isInitialized) {
            readStyleBool(KEY_ADVANCED_SEPARATE_ROW_HEIGHT, false)
        } else false
        val targetAdvancedPageRowHeights = if (isInitialized) {
            val styleRowHeightsKey = getStyleKey(KEY_ADVANCED_PAGE_ROW_HEIGHTS, style)
            val rawRowHeights = if (prefs.contains(styleRowHeightsKey)) {
                getSafeString(prefs, styleRowHeightsKey, null)
            } else {
                getSafeString(prefs, KEY_ADVANCED_PAGE_ROW_HEIGHTS, null)
            }
            parseAdvancedPageRowHeightsJson(rawRowHeights)
        } else emptyMap()
        val targetAdvancedPageLayerOrders = if (isInitialized) {
            val styleLayerOrdersKey = getStyleKey(KEY_ADVANCED_PAGE_LAYER_ORDERS, style)
            val rawLayerOrders = if (prefs.contains(styleLayerOrdersKey)) {
                getSafeString(prefs, styleLayerOrdersKey, null)
            } else {
                getSafeString(prefs, KEY_ADVANCED_PAGE_LAYER_ORDERS, null)
            }
            parsePageLayerOrdersJson(rawLayerOrders)
        } else emptyMap()
        val targetAdvancedAllowOverlapEditing = if (isInitialized) {
            readStyleBool(KEY_ADVANCED_ALLOW_OVERLAP_EDITING, false)
        } else false
        val targetAdvancedTilePositions = if (isInitialized) {
            val stylePositionsKey = getStyleKey(KEY_ADVANCED_TILE_POSITIONS, style)
            val rawPositions = if (prefs.contains(stylePositionsKey)) {
                getSafeString(prefs, stylePositionsKey, null)
            } else {
                getSafeString(prefs, KEY_ADVANCED_TILE_POSITIONS, null)
            }
            parseAdvancedTilePositionsJson(rawPositions)
        } else emptyMap()
        val targetBrightnessTileSliderStyle = BrightnessTileSliderStyle.fromId(
            if (isInitialized) readStyleString(KEY_BRIGHTNESS_TILE_SLIDER_STYLE, BrightnessTileSliderStyle.MATERIAL_3.id)
            else BrightnessTileSliderStyle.MATERIAL_3.id
        )
        val targetVolumeTileSliderStyle = BrightnessTileSliderStyle.fromId(
            if (isInitialized) readStyleString(KEY_VOLUME_TILE_SLIDER_STYLE, BrightnessTileSliderStyle.MATERIAL_3.id)
            else BrightnessTileSliderStyle.MATERIAL_3.id
        )
        val targetVolume2x2Variant = Volume2x2Variant.fromId(
            if (isInitialized) readStyleString(KEY_VOLUME_2X2_VARIANT, Volume2x2Variant.SLIDER_STEPPER.id)
            else Volume2x2Variant.SLIDER_STEPPER.id
        )
        val targetMedia4x1Config = Media4x1Config(
            hideArtwork = if (isInitialized) readStyleBool(KEY_MEDIA_4X1_HIDE_ARTWORK, false) else false,
            showPrevButton = if (isInitialized) readStyleBool(KEY_MEDIA_4X1_SHOW_PREV, false) else false,
            showPlayPauseButton = if (isInitialized) readStyleBool(KEY_MEDIA_4X1_SHOW_PLAY_PAUSE, true) else true,
            showNextButton = if (isInitialized) readStyleBool(KEY_MEDIA_4X1_SHOW_NEXT, false) else false
        )
        val targetBatteryComplicationCornerDp = (
            if (isInitialized) readStyleFloat(KEY_BATTERY_COMPLICATION_CORNER_DP, DEFAULT_BATTERY_COMPLICATION_CORNER_DP)
            else DEFAULT_BATTERY_COMPLICATION_CORNER_DP
        ).coerceIn(0f, 20f)
        val targetAppWidgetRemoveBackground = if (isInitialized) readStyleBool(KEY_APP_WIDGET_REMOVE_BACKGROUND, false) else false
        val targetAppWidgetContentPaddingDp = (
            if (isInitialized) readStyleFloat(KEY_APP_WIDGET_CONTENT_PADDING_DP, DEFAULT_APP_WIDGET_CONTENT_PADDING_DP)
            else DEFAULT_APP_WIDGET_CONTENT_PADDING_DP
        ).coerceIn(MIN_APP_WIDGET_CONTENT_PADDING_DP, MAX_APP_WIDGET_CONTENT_PADDING_DP)
        val targetAppWidgetWidthScale = (
            if (isInitialized) readStyleFloat(KEY_APP_WIDGET_WIDTH_SCALE, DEFAULT_TILE_WIDTH_SCALE)
            else DEFAULT_TILE_WIDTH_SCALE
        ).coerceIn(MIN_TILE_WIDTH_SCALE, MAX_TILE_WIDTH_SCALE)
        val targetHideWidgetSubtitles = if (isInitialized) readStyleBool(KEY_APP_WIDGET_HIDE_SUBTITLES, true) else true
        val targetComplicationWidthScale = (
            if (isInitialized) readStyleFloat(KEY_COMPLICATION_WIDTH_SCALE, DEFAULT_TILE_WIDTH_SCALE)
            else DEFAULT_TILE_WIDTH_SCALE
        ).coerceIn(MIN_TILE_WIDTH_SCALE, MAX_COMPLICATION_WIDTH_SCALE)
        val targetEnableQqsComplicationsRow = if (isInitialized) readStyleBool(KEY_ENABLE_QQS_COMPLICATIONS_ROW, false) else false
        val styleQqs2x1Raw = if (isInitialized) {
            val style2x1Key = getStyleKey(KEY_QQS_2X1_COMPLICATION_IDS, style)
            if (prefs.contains(style2x1Key)) getSafeString(prefs, style2x1Key, null)
            else getSafeString(prefs, KEY_QQS_2X1_COMPLICATION_IDS, null)
        } else null
        val targetQqs2x1ComplicationIds = if (!styleQqs2x1Raw.isNullOrBlank()) {
            styleQqs2x1Raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { DEFAULT_QQS_2X1_COMPLICATION_IDS }
        } else {
            DEFAULT_QQS_2X1_COMPLICATION_IDS
        }
        val targetQqs2x1HorizontalLine = if (isInitialized) readStyleBool(KEY_QQS_2X1_HORIZONTAL_LINE, false) else false
        val targetQqs2x1PerimeterProgress = if (isInitialized) readStyleBool(KEY_QQS_2X1_PERIMETER_PROGRESS, false) else false
        val targetQqs2x1ActiveCornerDp = if (isInitialized) readStyleFloat(KEY_QQS_2X1_ACTIVE_CORNER_DP, 28.0f).coerceIn(0.0f, 40.0f) else 28.0f
        val targetQqs2x1InactiveCornerDp = if (isInitialized) readStyleFloat(KEY_QQS_2X1_INACTIVE_CORNER_DP, 12.0f).coerceIn(0.0f, 40.0f) else 12.0f
        val targetQqs2x1TileHeightDp = if (isInitialized) readStyleInt(KEY_QQS_2X1_TILE_HEIGHT_DP, 56).coerceIn(40, 84) else 56

        val targetHideDateInExpanded = if (isInitialized) readStyleBool(KEY_HIDE_DATE_IN_EXPANDED, false) else false
        val targetDisableLabelsInExpanded = if (isInitialized) readStyleBool(KEY_DISABLE_LABELS_IN_EXPANDED, false) else false
        val targetQsTileLabelFontSize = if (isInitialized) readStyleFloat(KEY_QS_TILE_LABEL_FONT_SIZE, 12f) else 12f
        val targetQsTileSubtitleFontSize = if (isInitialized) readStyleFloat(KEY_QS_TILE_SUBTITLE_FONT_SIZE, 9.0f) else 9.0f

        val targetEnablePanelShadows = if (isInitialized) readStyleBool(KEY_ENABLE_PANEL_SHADOWS, false) else prefs.getBoolean(KEY_ENABLE_PANEL_SHADOWS, false)
        val targetEnablePanelTopRim = if (isInitialized) readStyleBool(KEY_ENABLE_PANEL_TOP_RIM, false) else prefs.getBoolean(KEY_ENABLE_PANEL_TOP_RIM, false)
        val targetEnableTileTopRim = if (isInitialized) readStyleBool(KEY_ENABLE_TILE_TOP_RIM, false) else prefs.getBoolean(KEY_ENABLE_TILE_TOP_RIM, false)
        val targetTopRimAlpha = readStyleFloat(KEY_TOP_RIM_ALPHA, 0.20f).coerceIn(0.05f, 0.30f)
        val targetEnablePanelBottomAccentLine = if (isInitialized) readStyleBool(KEY_ENABLE_PANEL_BOTTOM_ACCENT_LINE, false) else prefs.getBoolean(KEY_ENABLE_PANEL_BOTTOM_ACCENT_LINE, false)
        val targetPanelBottomAccentThickness = readStyleFloat(KEY_PANEL_BOTTOM_ACCENT_THICKNESS, 4.0f).coerceIn(1.0f, 14.0f)
        val targetPanelBottomAccentLength = readStyleFloat(KEY_PANEL_BOTTOM_ACCENT_LENGTH, 1.0f).coerceIn(0.20f, 1.0f)
        val targetPanelBottomAccentSideExt = readStyleFloat(KEY_PANEL_BOTTOM_ACCENT_SIDE_EXT, 0.0f).coerceIn(0.0f, 32.0f)
        val targetPanelBottomAccentEndTaper = readStyleFloat(KEY_PANEL_BOTTOM_ACCENT_END_TAPER, 0.0f).coerceIn(0.0f, 1.0f)
        val targetPanelBottomAccentAlpha = readStyleFloat(KEY_PANEL_BOTTOM_ACCENT_ALPHA, 1.0f).coerceIn(0.10f, 1.0f)
        val targetPanelShadowElevation = readStyleFloat(KEY_PANEL_SHADOW_ELEVATION, 8.0f)
        val targetPanelShadowOffsetY = readStyleFloat(KEY_PANEL_SHADOW_OFFSET_Y, 0.0f)
        val targetPanelShadowAlpha = readStyleFloat(KEY_PANEL_SHADOW_ALPHA, 0.35f)

        val targetCollapseExpandOptions = prefs.getBoolean(KEY_COLLAPSE_EXPAND_OPTIONS, false)
        val targetShowCustomHeaderImage = readStyleBool(KEY_SHOW_CUSTOM_HEADER_IMAGE, false)
        val targetCustomHeaderImageUri = if (isInitialized && prefs.contains(getStyleKey(KEY_CUSTOM_HEADER_IMAGE_URI, style))) {
            val styleUri = getSafeString(prefs, getStyleKey(KEY_CUSTOM_HEADER_IMAGE_URI, style), "") ?: ""
            if (styleUri.isNotBlank()) styleUri else (getSafeString(prefs, KEY_CUSTOM_HEADER_IMAGE_URI, "") ?: "")
        } else {
            getSafeString(prefs, KEY_CUSTOM_HEADER_IMAGE_URI, "") ?: ""
        }
        val targetCustomHeaderImageTitle = readStyleString(KEY_CUSTOM_HEADER_IMAGE_TITLE, "Header Banner")
        val targetCustomHeaderImageHeight = readStyleFloat(KEY_CUSTOM_HEADER_IMAGE_HEIGHT, 85f)
        val targetCustomHeaderImageOpacity = readStyleFloat(KEY_CUSTOM_HEADER_IMAGE_OPACITY, 1.0f)
        val targetShowCustomHeaderMonetGradient = readStyleBool(KEY_SHOW_CUSTOM_HEADER_MONET_GRADIENT, false)
        val targetCustomHeaderMonetGradientHeight = readStyleFloat(KEY_CUSTOM_HEADER_MONET_GRADIENT_HEIGHT, 85f)
        val targetHideBrightnessSlider = if (isInitialized) readStyleBool(KEY_HIDE_BRIGHTNESS_SLIDER, false) else false
        val targetHideBrightnessPercentage = if (isInitialized) readStyleBool(KEY_HIDE_BRIGHTNESS_PERCENTAGE, false) else false
        val targetHideBrightnessIcon = if (isInitialized) readStyleBool(KEY_HIDE_BRIGHTNESS_ICON, false) else false
        val targetShowBrightnessPlusMinus = if (isInitialized) readStyleBool(KEY_SHOW_BRIGHTNESS_PLUS_MINUS, false) else false
        val targetShowBrightnessControlsBg = if (isInitialized) readStyleBool(KEY_SHOW_BRIGHTNESS_CONTROLS_BACKGROUND, false) else false
        val styleComplicationKey = getStyleKey(KEY_COMPLICATION_TILE_SHAPE, style)
        val globalComplicationShapeId = try {
            prefs.getString(KEY_COMPLICATION_TILE_SHAPE, null) ?: "circle"
        } catch (_: ClassCastException) {
            prefs.edit().putString(KEY_COMPLICATION_TILE_SHAPE, "circle").apply()
            "circle"
        }
        val targetComplicationShapeId = if (isInitialized && prefs.contains(styleComplicationKey)) {
            try {
                prefs.getString(styleComplicationKey, null) ?: globalComplicationShapeId
            } catch (_: ClassCastException) {
                prefs.edit().putString(styleComplicationKey, globalComplicationShapeId).apply()
                globalComplicationShapeId
            }
        } else {
            globalComplicationShapeId
        }

        val styleInactiveComplicationKey = getStyleKey(KEY_INACTIVE_COMPLICATION_TILE_SHAPE, style)
        val globalInactiveComplicationShapeId = try {
            prefs.getString(KEY_INACTIVE_COMPLICATION_TILE_SHAPE, null) ?: "circle"
        } catch (_: ClassCastException) {
            prefs.edit().putString(KEY_INACTIVE_COMPLICATION_TILE_SHAPE, "circle").apply()
            "circle"
        }
        val targetInactiveComplicationShapeId = if (isInitialized && prefs.contains(styleInactiveComplicationKey)) {
            try {
                prefs.getString(styleInactiveComplicationKey, null) ?: globalInactiveComplicationShapeId
            } catch (_: ClassCastException) {
                prefs.edit().putString(styleInactiveComplicationKey, globalInactiveComplicationShapeId).apply()
                globalInactiveComplicationShapeId
            }
        } else {
            globalInactiveComplicationShapeId
        }
        val styleComplicationArcKey = getStyleKey(KEY_COMPLICATION_ARC_THICKNESS, style)
        val globalComplicationArcThickness = prefs.getFloat(KEY_COMPLICATION_ARC_THICKNESS, 4.0f).coerceIn(1.0f, 8.0f)
        val targetComplicationArcThickness = if (isInitialized && prefs.contains(styleComplicationArcKey)) {
            prefs.getFloat(styleComplicationArcKey, globalComplicationArcThickness).coerceIn(1.0f, 8.0f)
        } else {
            globalComplicationArcThickness
        }

        // Update StateFlows
        _gridLayout.value = targetGridLayout
        _qqsTileSize.value = targetQqsTileSize
        _qqsTileCount.value = targetQqsTileCount
        _qqsCustomTileIds.value = targetQqsCustomTileIds
        _qqsTileCellSpans.value = targetQqsTileCellSpans
        _qqsAdvancedTilePositions.value = targetQqsAdvancedTilePositions
        _qqsRowCount.value = targetQqsRowCount
        _qqsPageRowHeights.value = targetQqsPageRowHeights
        _qqsPageLayerOrders.value = targetQqsPageLayerOrders
        _qqsCustomLayoutEnabled.value = targetQqsCustomLayoutEnabled
        _qqsGlobalTileSettings.value = targetQqsGlobalTileSettings
        _qsLandscapeLayout.value = targetQsLandscapeLayout
        _showMediaInNotificationContainer.value = targetMediaInNotif
        _mediaNotificationStyle.value = targetMediaNotifStyle
        _brightnessAtBottom.value = targetBrightnessAtBottom
        _brightnessInQqs.value = targetBrightnessInQqs
        _showBrightnessGradient.value = targetShowBrightnessGradient
        _progressBarStyle.value = targetProgressBarStyle
        _wavyProgressBars.value = (targetProgressBarStyle == ProgressBarStyle.WAVY)
        _brightnessSliderStyle.value = targetBrightnessSliderStyle
        _volumeSliderStyle.value = targetVolumeSliderStyle
        _mediaSliderStyle.value = targetMediaSliderStyle
        _sliderSyncAll.value = targetSliderSyncAll
        _panelOuterCorner.value = targetPanelOuterCorner
        _panelInnerCorner.value = targetPanelInnerCorner
        _panelGlobalCornerEnabled.value = targetGlobalCorner
        _panelSidePadding.value = targetPanelSidePadding
        _removeNotificationSpacing.value = targetRemoveNotificationSpacing
        _qsBackgroundCorner.value = targetQsBgCorner
        _enabledTileShapeId.value = targetEnabledShapeId
        _enabledTileShape.value = TileShape.fromId(targetEnabledShapeId)
        _activeSquareShape.value = (_enabledTileShape.value == TileShape.SQUIRCLE || _enabledTileShape.value == TileShape.SQUARE)
        _disabledTileShapeId.value = targetDisabledShapeId
        _disabledTileShape.value = TileShape.fromId(targetDisabledShapeId)
        _complicationTileShapeId.value = targetComplicationShapeId
        _complicationTileShape.value = TileShape.fromId(targetComplicationShapeId)
        _inactiveComplicationTileShapeId.value = targetInactiveComplicationShapeId
        _inactiveComplicationTileShape.value = TileShape.fromId(targetInactiveComplicationShapeId)
        _complicationArcThicknessDp.value = targetComplicationArcThickness
        _tileOutlineEnabled.value = targetTileOutline
        _tileOutlineThicknessDp.value = targetTileOutlineThickness
        _complicationOutlineEnabled.value = targetComplicationOutline
        _enableLegacyTileShapes.value = targetLegacyShapes
        _showMonetSurfaceBackground.value = targetShowMonetSurfaceBg
        _monetSurfaceTransparency.value = targetMonetSurfaceTransparency
        _enableGlassRefraction.value = targetEnableGlassRefraction
        _refractionStyle.value = targetRefractionStyle
        _glassRefractionSensitivity.value = _refractionStyleSensitivities.value[targetRefractionStyle] ?: targetGlassRefractionSensitivity
        _glassRefractionScale.value = _refractionStyleScales.value[targetRefractionStyle] ?: targetRefractionStyle.defaultScale
        _glassRefractionDispersion.value = _refractionStyleDispersions.value[targetRefractionStyle] ?: targetRefractionStyle.defaultDispersion
        _glassRefractionCustomParam.value = _refractionStyleCustomParams.value[targetRefractionStyle] ?: targetRefractionStyle.defaultCustomParam
        _showQsTileGradient.value = targetShowQsTileGradient
        _showCarrier.value = targetShowCarrier
        _showCarrierDivider.value = targetShowCarrierDivider
        _hideCarrierInExpanded.value = targetHideCarrierInExpanded
        _useClearAllFab.value = targetUseClearAllFab
        _clearAllFabPosition.value = targetClearAllFabPos
        _clearAllFabShapeId.value = targetClearAllFabShapeId
        _clearAllFabShape.value = targetClearAllFabShape
        _clearAllFabIcon.value = targetClearAllFabIcon
        _clearAllFabOffsetX.value = targetClearAllFabOffsetX
        _clearAllFabOffsetY.value = targetClearAllFabOffsetY
        _clearAllFabSize.value = targetClearAllFabSize
        _disableClearAllBackground.value = targetDisableClearAllBg
        _disableClearAllLabel.value = targetDisableClearAllLabel
        _clearAllIconSize.value = targetClearAllIconSize
        _enableQqsHorizontalScroll.value = targetEnableQqsHorizontalScroll
        _experimentalAdvancedEditMode.value = targetExperimentalAdvancedEditMode
        _tileCellSpans.value = targetTileCellSpans
        _largeTileStyles.value = targetLargeTileStyles
        _globalTileStyle.value = targetGlobalTileStyle
        _tileCustomShapes.value = targetTileCustomShapes
        _tileCustomInactiveShapes.value = targetTileCustomInactiveShapes
        _replaceCustomXmlWithRoundedShape.value = targetReplaceXmlWithRounded
        _globalTileActiveCornerDp.value = targetGlobalTileActiveCornerDp
        _globalTileInactiveCornerDp.value = targetGlobalTileInactiveCornerDp
        _tileCornerStyles.value = targetTileCornerStyles
        _tileInsideStyles.value = targetTileInsideStyles
        _qqsLargeTileStyles.value = targetQqsLargeTileStyles
        _qqsTileCustomShapes.value = targetQqsTileCustomShapes
        _qqsTileCustomInactiveShapes.value = targetQqsTileCustomInactiveShapes
        _qqsTileCornerStyles.value = targetQqsTileCornerStyles
        _qqsTileInsideStyles.value = targetQqsTileInsideStyles
        _tileInsideIconPosition.value = targetTileInsideIconPosition
        _tileIconBgEnabled.value = targetTileIconBgEnabled
        _tileIconBgUseRounded.value = targetTileIconBgUseRounded
        _tileIconBgCornerDp.value = targetTileIconBgCornerDp
        _tileIconBgShapeId.value = targetTileIconBgShapeId
        _tileIconBgStyle.value = targetTileIconBgStyle
        _tileLabelsInside.value = targetTileLabelsInside
        _hideTileSubtitles.value = targetHideTileSubtitles
        _tileSubtitlesInside.value = targetTileSubtitlesInside
        _tileInsideLabelPosition.value = targetTileInsideLabelPosition
        _tileInsideIconSizeDp.value = targetTileInsideIconSizeDp
        _tileInsideLabelSizeSp.value = targetTileInsideLabelSizeSp
        _tileInsideIconOffsetPaddingDp.value = targetTileInsideIconOffsetPaddingDp
        _tileInsideLabelOffsetPaddingDp.value = targetTileInsideLabelOffsetPaddingDp
        _advancedTileSpacingDp.value = targetAdvancedTileSpacingDp
        _advancedTileHeightDp.value = targetAdvancedTileHeightDp
        _advancedAdditionalRows.value = targetAdvancedAdditionalRows
        _advancedSeparateRowHeight.value = targetAdvancedSeparateRowHeight
        _advancedPageRowHeights.value = targetAdvancedPageRowHeights
        _advancedPageLayerOrders.value = targetAdvancedPageLayerOrders
        _advancedAllowOverlapEditing.value = targetAdvancedAllowOverlapEditing
        _advancedTilePositions.value = targetAdvancedTilePositions
        _brightnessTileSliderStyle.value = targetBrightnessTileSliderStyle
        _volumeTileSliderStyle.value = targetVolumeTileSliderStyle
        _volume2x2Variant.value = targetVolume2x2Variant
        _media4x1Config.value = targetMedia4x1Config
        _batteryComplicationCornerDp.value = targetBatteryComplicationCornerDp
        _appWidgetRemoveBackground.value = targetAppWidgetRemoveBackground
        _appWidgetContentPaddingDp.value = targetAppWidgetContentPaddingDp
        _appWidgetWidthScale.value = targetAppWidgetWidthScale
        _hideWidgetSubtitles.value = targetHideWidgetSubtitles
        _complicationWidthScale.value = targetComplicationWidthScale
        _enableQqsComplicationsRow.value = targetEnableQqsComplicationsRow
        _qqs2x1ComplicationIds.value = targetQqs2x1ComplicationIds
        _qqs2x1HorizontalLine.value = targetQqs2x1HorizontalLine
        _qqs2x1PerimeterProgress.value = targetQqs2x1PerimeterProgress
        _qqs2x1ActiveCornerDp.value = targetQqs2x1ActiveCornerDp
        _qqs2x1InactiveCornerDp.value = targetQqs2x1InactiveCornerDp
        _qqs2x1TileHeightDp.value = targetQqs2x1TileHeightDp
        _hideDateInExpanded.value = targetHideDateInExpanded
        _disableLabelsInExpanded.value = targetDisableLabelsInExpanded
        _qsTileLabelFontSize.value = targetQsTileLabelFontSize
        _qsTileSubtitleFontSize.value = targetQsTileSubtitleFontSize
        _enablePanelShadows.value = targetEnablePanelShadows
        _enablePanelTopRim.value = targetEnablePanelTopRim
        _enableTileTopRim.value = targetEnableTileTopRim
        _topRimAlpha.value = targetTopRimAlpha
        _enablePanelBottomAccentLine.value = targetEnablePanelBottomAccentLine
        _panelBottomAccentThickness.value = targetPanelBottomAccentThickness
        _panelBottomAccentLength.value = targetPanelBottomAccentLength
        _panelBottomAccentSideExt.value = targetPanelBottomAccentSideExt
        _panelBottomAccentEndTaper.value = targetPanelBottomAccentEndTaper
        _panelBottomAccentAlpha.value = targetPanelBottomAccentAlpha
        _panelShadowElevation.value = targetPanelShadowElevation
        _panelShadowOffsetY.value = targetPanelShadowOffsetY
        _panelShadowAlpha.value = targetPanelShadowAlpha
        _collapseExpandOptions.value = targetCollapseExpandOptions
        _showCustomHeaderImage.value = targetShowCustomHeaderImage
        _customHeaderImageUri.value = targetCustomHeaderImageUri
        _customHeaderImageTitle.value = targetCustomHeaderImageTitle
        _customHeaderImageHeight.value = targetCustomHeaderImageHeight
        _customHeaderImageOpacity.value = targetCustomHeaderImageOpacity
        _showCustomHeaderMonetGradient.value = targetShowCustomHeaderMonetGradient
        _customHeaderMonetGradientHeight.value = targetCustomHeaderMonetGradientHeight
        _hideBrightnessSlider.value = targetHideBrightnessSlider
        _hideBrightnessPercentage.value = targetHideBrightnessPercentage
        _hideBrightnessIcon.value = targetHideBrightnessIcon
        _showBrightnessPlusMinus.value = targetShowBrightnessPlusMinus
        _showBrightnessControlsBackground.value = targetShowBrightnessControlsBg

        // Write active keys into prefs
        prefs.edit().apply {
            putString(KEY_GRID_LAYOUT, targetGridLayout.id)
            putInt(KEY_QQS_TILE_SIZE, targetQqsTileSize)
            putInt(KEY_QQS_TILE_COUNT, targetQqsTileCount)
            putString(KEY_QQS_CUSTOM_TILE_IDS, serializeQqsCustomTileIds(targetQqsCustomTileIds))
            putBoolean(KEY_QQS_CUSTOM_LAYOUT_ENABLED, targetQqsCustomLayoutEnabled)
            putString(KEY_QQS_TILE_CELL_SPANS, serializeTileCellSpansJson(targetQqsTileCellSpans))
            putString(KEY_QQS_ADVANCED_TILE_POSITIONS, serializeAdvancedTilePositionsJson(targetQqsAdvancedTilePositions))
            putInt(KEY_QQS_ROW_COUNT, targetQqsRowCount)
            putString(KEY_QQS_PAGE_ROW_HEIGHTS, serializeAdvancedPageRowHeightsJson(targetQqsPageRowHeights))
            putString(KEY_QQS_PAGE_LAYER_ORDERS, serializePageLayerOrdersJson(targetQqsPageLayerOrders))
            putString(KEY_QQS_GLOBAL_TILE_SETTINGS, targetQqsGlobalTileSettings.toJsonString())
            putString(KEY_QS_LANDSCAPE_LAYOUT, targetQsLandscapeLayout.toJsonString())
            putBoolean(KEY_SHOW_MEDIA_IN_NOTIFICATION_CONTAINER, targetMediaInNotif)
            putString(KEY_MEDIA_NOTIFICATION_STYLE, targetMediaNotifStyle.id)
            putBoolean(KEY_BRIGHTNESS_AT_BOTTOM, targetBrightnessAtBottom)
            putBoolean(KEY_BRIGHTNESS_IN_QQS, targetBrightnessInQqs)
            putBoolean(KEY_SHOW_BRIGHTNESS_GRADIENT, targetShowBrightnessGradient)
            putString(KEY_PROGRESS_BAR_STYLE, targetProgressBarStyle.id)
            putString(KEY_BRIGHTNESS_SLIDER_STYLE, targetBrightnessSliderStyle.id)
            putString(KEY_VOLUME_SLIDER_STYLE, targetVolumeSliderStyle.id)
            putString(KEY_MEDIA_SLIDER_STYLE, targetMediaSliderStyle.id)
            putBoolean(KEY_SLIDER_SYNC_ALL, targetSliderSyncAll)
            putFloat(KEY_PANEL_OUTER_CORNER, targetPanelOuterCorner)
            putFloat(KEY_PANEL_INNER_CORNER, targetPanelInnerCorner)
            putBoolean(KEY_PANEL_GLOBAL_CORNER_ENABLED, targetGlobalCorner)
            putFloat(KEY_PANEL_SIDE_PADDING, targetPanelSidePadding)
            putBoolean(KEY_REMOVE_NOTIFICATION_SPACING, targetRemoveNotificationSpacing)
            putFloat(KEY_QS_BACKGROUND_CORNER, targetQsBgCorner)
            putString(KEY_ENABLED_TILE_SHAPE, targetEnabledShapeId)
            putString(KEY_DISABLED_TILE_SHAPE, targetDisabledShapeId)
            putString(KEY_COMPLICATION_TILE_SHAPE, targetComplicationShapeId)
            putString(KEY_INACTIVE_COMPLICATION_TILE_SHAPE, targetInactiveComplicationShapeId)
            putFloat(KEY_COMPLICATION_ARC_THICKNESS, targetComplicationArcThickness)
            putBoolean(KEY_TILE_OUTLINE_ENABLED, targetTileOutline)
            putFloat(KEY_TILE_OUTLINE_THICKNESS, targetTileOutlineThickness)
            putBoolean(KEY_COMPLICATION_OUTLINE_ENABLED, targetComplicationOutline)
            putBoolean(KEY_ENABLE_LEGACY_TILE_SHAPES, targetLegacyShapes)
            putBoolean(KEY_SHOW_MONET_SURFACE_BACKGROUND, targetShowMonetSurfaceBg)
            putFloat(KEY_MONET_SURFACE_TRANSPARENCY, targetMonetSurfaceTransparency)
            putBoolean(KEY_ENABLE_GLASS_REFRACTION, targetEnableGlassRefraction)
            putFloat(KEY_GLASS_REFRACTION_SENSITIVITY, _glassRefractionSensitivity.value)
            putString(KEY_REFRACTION_STYLE, targetRefractionStyle.id)
            putBoolean(KEY_SHOW_QS_TILE_GRADIENT, targetShowQsTileGradient)
            putBoolean(KEY_SHOW_CARRIER, targetShowCarrier)
            putBoolean(KEY_SHOW_CARRIER_DIVIDER, targetShowCarrierDivider)
            putBoolean(KEY_HIDE_CARRIER_IN_EXPANDED, targetHideCarrierInExpanded)
            putBoolean(KEY_USE_CLEAR_ALL_FAB, targetUseClearAllFab)
            putString(KEY_CLEAR_ALL_FAB_POSITION, targetClearAllFabPos.id)
            putString(KEY_CLEAR_ALL_FAB_SHAPE_ID, targetClearAllFabShapeId)
            putString(KEY_CLEAR_ALL_FAB_SHAPE, targetClearAllFabShape.id)
            putString(KEY_CLEAR_ALL_FAB_ICON, targetClearAllFabIcon.id)
            putFloat(KEY_CLEAR_ALL_FAB_OFFSET_X, targetClearAllFabOffsetX)
            putFloat(KEY_CLEAR_ALL_FAB_OFFSET_Y, targetClearAllFabOffsetY)
            putInt(KEY_CLEAR_ALL_FAB_SIZE, targetClearAllFabSize)
            putBoolean(KEY_DISABLE_CLEAR_ALL_BG, targetDisableClearAllBg)
            putBoolean(KEY_DISABLE_CLEAR_ALL_LABEL, targetDisableClearAllLabel)
            putInt(KEY_CLEAR_ALL_ICON_SIZE, targetClearAllIconSize)
            putBoolean(KEY_ENABLE_QQS_HORIZONTAL_SCROLL, targetEnableQqsHorizontalScroll)
            putBoolean(KEY_EXPERIMENTAL_ADVANCED_EDIT_MODE, targetExperimentalAdvancedEditMode)
            putString(KEY_TILE_CELL_SPANS, serializeTileCellSpansJson(targetTileCellSpans))
            putString(KEY_LARGE_TILE_STYLES, serializeLargeTileStylesJson(targetLargeTileStyles))
            putString(KEY_GLOBAL_TILE_STYLE, serializeSingleLargeTileStyleJson(targetGlobalTileStyle))
            putString(KEY_TILE_CUSTOM_SHAPES, serializeTileCustomShapesJson(targetTileCustomShapes))
            putString(KEY_TILE_CUSTOM_INACTIVE_SHAPES, serializeTileCustomShapesJson(targetTileCustomInactiveShapes))
            putBoolean(KEY_REPLACE_XML_WITH_ROUNDED_SHAPE, targetReplaceXmlWithRounded)
            putFloat(KEY_GLOBAL_TILE_ACTIVE_CORNER_DP, targetGlobalTileActiveCornerDp)
            putFloat(KEY_GLOBAL_TILE_INACTIVE_CORNER_DP, targetGlobalTileInactiveCornerDp)
            putString(KEY_TILE_CORNER_STYLES, serializeTileCornerStylesJson(targetTileCornerStyles))
            putString(KEY_TILE_INSIDE_STYLES, serializeTileInsideStylesJson(targetTileInsideStyles))
            putString(KEY_QQS_LARGE_TILE_STYLES, serializeLargeTileStylesJson(targetQqsLargeTileStyles))
            putString(KEY_QQS_TILE_CUSTOM_SHAPES, serializeTileCustomShapesJson(targetQqsTileCustomShapes))
            putString(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES, serializeTileCustomShapesJson(targetQqsTileCustomInactiveShapes))
            putString(KEY_QQS_TILE_CORNER_STYLES, serializeTileCornerStylesJson(targetQqsTileCornerStyles))
            putString(KEY_QQS_TILE_INSIDE_STYLES, serializeTileInsideStylesJson(targetQqsTileInsideStyles))
            putString(KEY_TILE_INSIDE_ICON_POSITION, targetTileInsideIconPosition.id)
            putBoolean(KEY_TILE_ICON_BG_ENABLED, targetTileIconBgEnabled)
            putBoolean(KEY_TILE_ICON_BG_USE_ROUNDED, targetTileIconBgUseRounded)
            putFloat(KEY_TILE_ICON_BG_CORNER_DP, targetTileIconBgCornerDp)
            putString(KEY_TILE_ICON_BG_SHAPE_ID, targetTileIconBgShapeId)
            putString(KEY_TILE_ICON_BG_STYLE, targetTileIconBgStyle.id)
            putBoolean(KEY_TILE_LABELS_INSIDE, targetTileLabelsInside)
            putBoolean(KEY_HIDE_TILE_SUBTITLES, targetHideTileSubtitles)
            putBoolean(KEY_TILE_SUBTITLES_INSIDE, targetTileSubtitlesInside)
            putString(KEY_TILE_INSIDE_LABEL_POSITION, targetTileInsideLabelPosition.id)
            putFloat(KEY_TILE_INSIDE_ICON_SIZE_DP, targetTileInsideIconSizeDp)
            putFloat(KEY_TILE_INSIDE_LABEL_SIZE_SP, targetTileInsideLabelSizeSp)
            putFloat(KEY_TILE_INSIDE_ICON_OFFSET_PADDING_DP, targetTileInsideIconOffsetPaddingDp)
            putFloat(KEY_TILE_INSIDE_LABEL_OFFSET_PADDING_DP, targetTileInsideLabelOffsetPaddingDp)
            putFloat(KEY_ADVANCED_TILE_SPACING_DP, targetAdvancedTileSpacingDp)
            putFloat(KEY_ADVANCED_TILE_HEIGHT_DP, targetAdvancedTileHeightDp)
            putInt(KEY_ADVANCED_ADDITIONAL_ROWS, targetAdvancedAdditionalRows)
            putBoolean(KEY_ADVANCED_SEPARATE_ROW_HEIGHT, targetAdvancedSeparateRowHeight)
            putString(KEY_ADVANCED_PAGE_ROW_HEIGHTS, serializeAdvancedPageRowHeightsJson(targetAdvancedPageRowHeights))
            putString(KEY_ADVANCED_PAGE_LAYER_ORDERS, serializePageLayerOrdersJson(targetAdvancedPageLayerOrders))
            putBoolean(KEY_ADVANCED_ALLOW_OVERLAP_EDITING, targetAdvancedAllowOverlapEditing)
            putString(KEY_ADVANCED_TILE_POSITIONS, serializeAdvancedTilePositionsJson(targetAdvancedTilePositions))
            putString(KEY_BRIGHTNESS_TILE_SLIDER_STYLE, targetBrightnessTileSliderStyle.id)
            putString(KEY_VOLUME_TILE_SLIDER_STYLE, targetVolumeTileSliderStyle.id)
            putString(KEY_VOLUME_2X2_VARIANT, targetVolume2x2Variant.id)
            putBoolean(KEY_MEDIA_4X1_HIDE_ARTWORK, targetMedia4x1Config.hideArtwork)
            putBoolean(KEY_MEDIA_4X1_SHOW_PREV, targetMedia4x1Config.showPrevButton)
            putBoolean(KEY_MEDIA_4X1_SHOW_PLAY_PAUSE, targetMedia4x1Config.showPlayPauseButton)
            putBoolean(KEY_MEDIA_4X1_SHOW_NEXT, targetMedia4x1Config.showNextButton)
            putFloat(KEY_BATTERY_COMPLICATION_CORNER_DP, targetBatteryComplicationCornerDp)
            putBoolean(KEY_APP_WIDGET_REMOVE_BACKGROUND, targetAppWidgetRemoveBackground)
            putFloat(KEY_APP_WIDGET_CONTENT_PADDING_DP, targetAppWidgetContentPaddingDp)
            putFloat(KEY_APP_WIDGET_WIDTH_SCALE, targetAppWidgetWidthScale)
            putBoolean(KEY_APP_WIDGET_HIDE_SUBTITLES, targetHideWidgetSubtitles)
            putFloat(KEY_COMPLICATION_WIDTH_SCALE, targetComplicationWidthScale)
            putBoolean(KEY_ENABLE_QQS_COMPLICATIONS_ROW, targetEnableQqsComplicationsRow)
            putString(KEY_QQS_2X1_COMPLICATION_IDS, targetQqs2x1ComplicationIds.joinToString(","))
            putBoolean(KEY_QQS_2X1_HORIZONTAL_LINE, targetQqs2x1HorizontalLine)
            putBoolean(KEY_QQS_2X1_PERIMETER_PROGRESS, targetQqs2x1PerimeterProgress)
            putFloat(KEY_QQS_2X1_ACTIVE_CORNER_DP, targetQqs2x1ActiveCornerDp)
            putFloat(KEY_QQS_2X1_INACTIVE_CORNER_DP, targetQqs2x1InactiveCornerDp)
            putInt(KEY_QQS_2X1_TILE_HEIGHT_DP, targetQqs2x1TileHeightDp)
            putBoolean(KEY_HIDE_DATE_IN_EXPANDED, targetHideDateInExpanded)
            putBoolean(KEY_DISABLE_LABELS_IN_EXPANDED, targetDisableLabelsInExpanded)
            putFloat(KEY_QS_TILE_LABEL_FONT_SIZE, targetQsTileLabelFontSize)
            putFloat(KEY_QS_TILE_SUBTITLE_FONT_SIZE, targetQsTileSubtitleFontSize)
            putBoolean(KEY_ENABLE_PANEL_SHADOWS, targetEnablePanelShadows)
            putBoolean(KEY_ENABLE_PANEL_TOP_RIM, targetEnablePanelTopRim)
            putBoolean(KEY_ENABLE_TILE_TOP_RIM, targetEnableTileTopRim)
            putFloat(KEY_TOP_RIM_ALPHA, targetTopRimAlpha)
            putBoolean(KEY_ENABLE_PANEL_BOTTOM_ACCENT_LINE, targetEnablePanelBottomAccentLine)
            putFloat(KEY_PANEL_BOTTOM_ACCENT_THICKNESS, targetPanelBottomAccentThickness)
            putFloat(KEY_PANEL_BOTTOM_ACCENT_LENGTH, targetPanelBottomAccentLength)
            putFloat(KEY_PANEL_BOTTOM_ACCENT_SIDE_EXT, targetPanelBottomAccentSideExt)
            putFloat(KEY_PANEL_BOTTOM_ACCENT_END_TAPER, targetPanelBottomAccentEndTaper)
            putFloat(KEY_PANEL_BOTTOM_ACCENT_ALPHA, targetPanelBottomAccentAlpha)
            putFloat(KEY_PANEL_SHADOW_ELEVATION, targetPanelShadowElevation)
            putFloat(KEY_PANEL_SHADOW_OFFSET_Y, targetPanelShadowOffsetY)
            putFloat(KEY_PANEL_SHADOW_ALPHA, targetPanelShadowAlpha)
            putBoolean(KEY_COLLAPSE_EXPAND_OPTIONS, targetCollapseExpandOptions)
            putBoolean(KEY_SHOW_CUSTOM_HEADER_IMAGE, targetShowCustomHeaderImage)
            putString(KEY_CUSTOM_HEADER_IMAGE_URI, targetCustomHeaderImageUri)
            putString(KEY_CUSTOM_HEADER_IMAGE_TITLE, targetCustomHeaderImageTitle)
            putFloat(KEY_CUSTOM_HEADER_IMAGE_HEIGHT, targetCustomHeaderImageHeight)
            putFloat(KEY_CUSTOM_HEADER_IMAGE_OPACITY, targetCustomHeaderImageOpacity)
            putBoolean(KEY_SHOW_CUSTOM_HEADER_MONET_GRADIENT, targetShowCustomHeaderMonetGradient)
            putFloat(KEY_CUSTOM_HEADER_MONET_GRADIENT_HEIGHT, targetCustomHeaderMonetGradientHeight)
            putBoolean(KEY_HIDE_BRIGHTNESS_SLIDER, targetHideBrightnessSlider)
            putBoolean(KEY_HIDE_BRIGHTNESS_PERCENTAGE, targetHideBrightnessPercentage)
            putBoolean(KEY_HIDE_BRIGHTNESS_ICON, targetHideBrightnessIcon)
            putBoolean(KEY_SHOW_BRIGHTNESS_PLUS_MINUS, targetShowBrightnessPlusMinus)
            putBoolean(KEY_SHOW_BRIGHTNESS_CONTROLS_BACKGROUND, targetShowBrightnessControlsBg)
            if (!isInitialized) {
                saveStylePreferences(context, style)
            }
            apply()
        }
    }

    fun setPanelStyle(context: Context, style: QsPanelStyle) {
        if (_panelStyle.value == style) return
        val oldStyle = _panelStyle.value
        saveStylePreferences(context, oldStyle)

        _panelStyle.value = style
        _isAndroidOreoStyle.value = (style == QsPanelStyle.ANDROID_OREO)
        _isAndroidMarshmallowStyle.value = (style == QsPanelStyle.ANDROID_MARSHMALLOW)
        _isAndroidKitKatStyle.value = (style == QsPanelStyle.ANDROID_KITKAT)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_PANEL_STYLE, style.id)
            .putBoolean(KEY_ANDROID_OREO_STYLE, style == QsPanelStyle.ANDROID_OREO)
            .apply()

        loadStylePreferences(context, style)
    }

    fun isAndroidOreoStyle(context: Context): Boolean {
        return _isAndroidOreoStyle.value || (_panelStyle.value == QsPanelStyle.ANDROID_OREO)
    }

    fun isAndroidMarshmallowStyle(context: Context): Boolean {
        return _isAndroidMarshmallowStyle.value || (_panelStyle.value == QsPanelStyle.ANDROID_MARSHMALLOW)
    }

    fun isAndroidKitKatStyle(context: Context): Boolean {
        return _isAndroidKitKatStyle.value || (_panelStyle.value == QsPanelStyle.ANDROID_KITKAT)
    }

    fun isClassicStyle(context: Context): Boolean {
        return isAndroidOreoStyle(context) || isAndroidMarshmallowStyle(context) || isAndroidKitKatStyle(context)
    }

    fun setAndroidOreoStyle(context: Context, enabled: Boolean) {
        val style = if (enabled) QsPanelStyle.ANDROID_OREO else QsPanelStyle.DEFAULT
        setPanelStyle(context, style)
    }

    fun setTileHidden(context: Context, tileId: String, hidden: Boolean) {
        val current = _hiddenTileIds.value.toMutableSet()
        if (hidden) {
            current.add(tileId)
        } else {
            current.remove(tileId)
        }
        _hiddenTileIds.value = current
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HIDDEN_TILE_IDS, current.joinToString(",")).apply()
    }

    fun setAllTilesHidden(context: Context, hiddenIds: Set<String>) {
        _hiddenTileIds.value = hiddenIds
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HIDDEN_TILE_IDS, hiddenIds.joinToString(",")).apply()
    }

    fun setForceShowMediaPreview(context: Context, force: Boolean) {
        _forceShowMediaPreview.value = force
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_FORCE_SHOW_MEDIA_PREVIEW, force).apply()
    }

    fun setEndlessRootMode(context: Context, enabled: Boolean) {
        _endlessRootMode.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ENDLESS_ROOT_MODE, enabled).apply()
        try {
            val engine = com.example.system.NativeTileManager.instance?.privilegeEngine
                ?: com.example.system.PrivilegeEngine.getShared(context)
            engine.setEndlessRootMode(enabled)
        } catch (_: Exception) {}
    }

    fun setShowMediaInNotificationContainer(context: Context, show: Boolean) {
        _showMediaInNotificationContainer.value = show
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SHOW_MEDIA_IN_NOTIFICATION_CONTAINER, show)
            .putBoolean(getStyleKey(KEY_SHOW_MEDIA_IN_NOTIFICATION_CONTAINER), show)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setMediaNotificationStyle(context: Context, style: MediaNotificationStyle) {
        _mediaNotificationStyle.value = style
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_MEDIA_NOTIFICATION_STYLE, style.id)
            .putString(getStyleKey(KEY_MEDIA_NOTIFICATION_STYLE), style.id)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setUseMediaArtworkColors(context: Context, useArtwork: Boolean) {
        _useMediaArtworkColors.value = useArtwork
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_USE_MEDIA_ARTWORK_COLORS, useArtwork)
            .apply()
    }

    fun setAnimationSpeedScale(context: Context, value: Float) {
        _animationSpeedScale.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_ANIMATION_SPEED_SCALE, value).apply()
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        _themeMode.value = mode
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME_MODE, mode.id).apply()
    }

    fun setFollowLegacySystemAccent(context: Context, enabled: Boolean) {
        _followLegacySystemAccent.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_FOLLOW_LEGACY_SYSTEM_ACCENT, enabled).apply()
    }

    fun setLegacyOverlayOverSystemBars(context: Context, enabled: Boolean) {
        _legacyOverlayOverSystemBars.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_LEGACY_OVERLAY_OVER_SYSTEM_BARS, enabled).apply()
    }

    fun setMaterial2SettingsDesign(context: Context, enabled: Boolean) {
        _material2SettingsDesign.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_MATERIAL2_SETTINGS_DESIGN, enabled).apply()
    }

    fun setDragHandleVerticalOffset(context: Context, offset: Float) {
        _dragHandleVerticalOffset.value = offset
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_DRAG_HANDLE_VERTICAL_OFFSET, offset).apply()
    }

    fun setDragHandleLength(context: Context, length: Float) {
        _dragHandleLength.value = length
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_DRAG_HANDLE_LENGTH, length).apply()
    }

    fun setGridLayout(context: Context, layout: QsGridLayout) {
        _gridLayout.value = layout
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_GRID_LAYOUT, layout.id)
            .putString(getStyleKey(KEY_GRID_LAYOUT), layout.id)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsTileSize(context: Context, size: Int) {
        _qqsTileSize.value = size
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_QQS_TILE_SIZE, size)
            .putInt(getStyleKey(KEY_QQS_TILE_SIZE), size)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsTileCount(context: Context, count: Int) {
        _qqsTileCount.value = count
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_QQS_TILE_COUNT, count)
            .putInt(getStyleKey(KEY_QQS_TILE_COUNT), count)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsCustomLayoutEnabled(context: Context, enabled: Boolean) {
        _qqsCustomLayoutEnabled.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_QQS_CUSTOM_LAYOUT_ENABLED, enabled)
            .putBoolean(getStyleKey(KEY_QQS_CUSTOM_LAYOUT_ENABLED), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsCustomTileIds(context: Context, ids: List<String>, markCustomEnabled: Boolean = ids.isNotEmpty()) {
        val sanitized = ids.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        _qqsCustomTileIds.value = sanitized
        val nextEnabled = markCustomEnabled || sanitized.isNotEmpty()
        _qqsCustomLayoutEnabled.value = nextEnabled
        val serialized = serializeQqsCustomTileIds(sanitized)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_CUSTOM_TILE_IDS, serialized)
            .putString(getStyleKey(KEY_QQS_CUSTOM_TILE_IDS), serialized)
            .putBoolean(KEY_QQS_CUSTOM_LAYOUT_ENABLED, nextEnabled)
            .putBoolean(getStyleKey(KEY_QQS_CUSTOM_LAYOUT_ENABLED), nextEnabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetQqsCustomTileIds(context: Context) {
        val hasExtraLayout = _qqsTileCellSpans.value.isNotEmpty() ||
            _qqsAdvancedTilePositions.value.isNotEmpty() ||
            _qqsRowCount.value > DEFAULT_QQS_ROW_COUNT
        setQqsCustomTileIds(context, emptyList(), markCustomEnabled = hasExtraLayout)
    }

    fun setQqsTileCellSpan(context: Context, tileId: String, colSpan: Int, rowSpan: Int) {
        val c = colSpan.coerceAtLeast(1)
        val r = rowSpan.coerceAtLeast(1)
        val updated = _qqsTileCellSpans.value.toMutableMap()
        if (c == 1 && r == 1) {
            updated.remove(tileId)
        } else {
            updated[tileId] = TileGridSpan(c, r)
        }
        val snapshot = updated.toMap()
        _qqsTileCellSpans.value = snapshot
        val nextCustomEnabled = _qqsCustomLayoutEnabled.value || snapshot.isNotEmpty()
        _qqsCustomLayoutEnabled.value = nextCustomEnabled
        val serialized = serializeTileCellSpansJson(snapshot)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_TILE_CELL_SPANS, serialized)
            .putString(getStyleKey(KEY_QQS_TILE_CELL_SPANS), serialized)
            .putBoolean(KEY_QQS_CUSTOM_LAYOUT_ENABLED, nextCustomEnabled)
            .putBoolean(getStyleKey(KEY_QQS_CUSTOM_LAYOUT_ENABLED), nextCustomEnabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsTileCellSpansBatch(context: Context, spans: Map<String, TileGridSpan>) {
        val cleaned = spans.mapNotNull { (tileId, span) ->
            val c = span.colSpan.coerceAtLeast(1)
            val r = span.rowSpan.coerceAtLeast(1)
            if (c == 1 && r == 1) null else tileId to TileGridSpan(c, r)
        }.toMap()
        _qqsTileCellSpans.value = cleaned
        val nextCustomEnabled = _qqsCustomLayoutEnabled.value || cleaned.isNotEmpty()
        _qqsCustomLayoutEnabled.value = nextCustomEnabled
        val serialized = serializeTileCellSpansJson(cleaned)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_TILE_CELL_SPANS, serialized)
            .putString(getStyleKey(KEY_QQS_TILE_CELL_SPANS), serialized)
            .putBoolean(KEY_QQS_CUSTOM_LAYOUT_ENABLED, nextCustomEnabled)
            .putBoolean(getStyleKey(KEY_QQS_CUSTOM_LAYOUT_ENABLED), nextCustomEnabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetAllQqsTileCellSpans(context: Context) {
        _qqsTileCellSpans.value = emptyMap()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_TILE_CELL_SPANS, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_CELL_SPANS), "{}")
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsAdvancedTilePositions(context: Context, positions: Map<String, com.example.model.TileGridPosition>) {
        val cleaned = positions.mapValues { (_, pos) ->
            com.example.model.TileGridPosition(
                pageIndex = pos.pageIndex.coerceAtLeast(0),
                col = pos.col.coerceAtLeast(0),
                row = pos.row.coerceAtLeast(0)
            )
        }
        _qqsAdvancedTilePositions.value = cleaned
        val nextCustomEnabled = _qqsCustomLayoutEnabled.value || cleaned.isNotEmpty()
        _qqsCustomLayoutEnabled.value = nextCustomEnabled
        val serialized = serializeAdvancedTilePositionsJson(cleaned)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_ADVANCED_TILE_POSITIONS, serialized)
            .putString(getStyleKey(KEY_QQS_ADVANCED_TILE_POSITIONS), serialized)
            .putBoolean(KEY_QQS_CUSTOM_LAYOUT_ENABLED, nextCustomEnabled)
            .putBoolean(getStyleKey(KEY_QQS_CUSTOM_LAYOUT_ENABLED), nextCustomEnabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetQqsAdvancedTilePositions(context: Context) {
        _qqsAdvancedTilePositions.value = emptyMap()
        val serialized = serializeAdvancedTilePositionsJson(emptyMap())
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_ADVANCED_TILE_POSITIONS, serialized)
            .putString(getStyleKey(KEY_QQS_ADVANCED_TILE_POSITIONS), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsRowCount(context: Context, rows: Int) {
        val clamped = rows.coerceIn(MIN_QQS_ROW_COUNT, MAX_QQS_ROW_COUNT)
        _qqsRowCount.value = clamped
        val nextCustomEnabled = _qqsCustomLayoutEnabled.value || clamped > DEFAULT_QQS_ROW_COUNT
        _qqsCustomLayoutEnabled.value = nextCustomEnabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_QQS_ROW_COUNT, clamped)
            .putInt(getStyleKey(KEY_QQS_ROW_COUNT), clamped)
            .putBoolean(KEY_QQS_CUSTOM_LAYOUT_ENABLED, nextCustomEnabled)
            .putBoolean(getStyleKey(KEY_QQS_CUSTOM_LAYOUT_ENABLED), nextCustomEnabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsRowHeightDp(context: Context, pageIndex: Int, rowIndex: Int, heightDp: Float) {
        if (pageIndex < 0 || rowIndex < 0) return
        setQqsRowHeightsDp(context, pageIndex, listOf(rowIndex), heightDp)
    }

    fun setQqsRowHeightsDp(
        context: Context,
        pageIndex: Int,
        rowIndices: Collection<Int>,
        heightDp: Float
    ) {
        if (pageIndex < 0 || rowIndices.isEmpty()) return
        val validRows = rowIndices.filter { it >= 0 }.distinct()
        if (validRows.isEmpty()) return
        val updated = _qqsPageRowHeights.value.toMutableMap().apply {
            for (rowIndex in validRows) {
                val key = advancedRowHeightKey(pageIndex, rowIndex)
                if (heightDp <= 0.5f) {
                    remove(key)
                } else {
                    this[key] = heightDp.coerceIn(MIN_ADVANCED_TILE_HEIGHT_DP, MAX_ADVANCED_TILE_HEIGHT_DP)
                }
            }
        }
        _qqsPageRowHeights.value = updated
        val serialized = serializeAdvancedPageRowHeightsJson(updated)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_PAGE_ROW_HEIGHTS, serialized)
            .putString(getStyleKey(KEY_QQS_PAGE_ROW_HEIGHTS), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsPageRowHeightsBatch(context: Context, heights: Map<String, Float>) {
        val sanitized = heights.mapValues { (_, v) ->
            v.coerceIn(MIN_ADVANCED_TILE_HEIGHT_DP, MAX_ADVANCED_TILE_HEIGHT_DP)
        }
        _qqsPageRowHeights.value = sanitized
        val serialized = serializeAdvancedPageRowHeightsJson(sanitized)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_PAGE_ROW_HEIGHTS, serialized)
            .putString(getStyleKey(KEY_QQS_PAGE_ROW_HEIGHTS), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetQqsPageRowHeights(context: Context) {
        _qqsPageRowHeights.value = emptyMap()
        val serialized = serializeAdvancedPageRowHeightsJson(emptyMap())
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_PAGE_ROW_HEIGHTS, serialized)
            .putString(getStyleKey(KEY_QQS_PAGE_ROW_HEIGHTS), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsPageLayerOrders(context: Context, orders: Map<Int, List<String>>) {
        val cleaned = orders.entries
            .filter { it.key >= 0 && it.value.isNotEmpty() }
            .associate { (k, v) -> k to v.map { it.trim() }.filter { it.isNotEmpty() }.distinct() }
            .filterValues { it.isNotEmpty() }
        _qqsPageLayerOrders.value = cleaned
        val serialized = serializePageLayerOrdersJson(cleaned)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_PAGE_LAYER_ORDERS, serialized)
            .putString(getStyleKey(KEY_QQS_PAGE_LAYER_ORDERS), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetQqsPageLayerOrders(context: Context) {
        setQqsPageLayerOrders(context, emptyMap())
    }

    fun resetQqsAdvancedLayout(context: Context) {
        _qqsCustomTileIds.value = emptyList()
        _qqsCustomLayoutEnabled.value = false
        _qqsTileCellSpans.value = emptyMap()
        _qqsAdvancedTilePositions.value = emptyMap()
        _qqsRowCount.value = DEFAULT_QQS_ROW_COUNT
        _qqsPageRowHeights.value = emptyMap()
        _qqsPageLayerOrders.value = emptyMap()
        _qqsLargeTileStyles.value = emptyMap()
        _qqsTileCustomShapes.value = emptyMap()
        _qqsTileCustomInactiveShapes.value = emptyMap()
        _qqsTileCornerStyles.value = emptyMap()
        _qqsTileInsideStyles.value = emptyMap()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_CUSTOM_TILE_IDS, "")
            .putString(getStyleKey(KEY_QQS_CUSTOM_TILE_IDS), "")
            .putBoolean(KEY_QQS_CUSTOM_LAYOUT_ENABLED, false)
            .putBoolean(getStyleKey(KEY_QQS_CUSTOM_LAYOUT_ENABLED), false)
            .putString(KEY_QQS_TILE_CELL_SPANS, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_CELL_SPANS), "{}")
            .putString(KEY_QQS_ADVANCED_TILE_POSITIONS, "{}")
            .putString(getStyleKey(KEY_QQS_ADVANCED_TILE_POSITIONS), "{}")
            .putInt(KEY_QQS_ROW_COUNT, DEFAULT_QQS_ROW_COUNT)
            .putInt(getStyleKey(KEY_QQS_ROW_COUNT), DEFAULT_QQS_ROW_COUNT)
            .putString(KEY_QQS_PAGE_ROW_HEIGHTS, "{}")
            .putString(getStyleKey(KEY_QQS_PAGE_ROW_HEIGHTS), "{}")
            .putString(KEY_QQS_PAGE_LAYER_ORDERS, "{}")
            .putString(getStyleKey(KEY_QQS_PAGE_LAYER_ORDERS), "{}")
            .putString(KEY_QQS_LARGE_TILE_STYLES, "{}")
            .putString(getStyleKey(KEY_QQS_LARGE_TILE_STYLES), "{}")
            .putString(KEY_QQS_TILE_CUSTOM_SHAPES, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_CUSTOM_SHAPES), "{}")
            .putString(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES), "{}")
            .putString(KEY_QQS_TILE_CORNER_STYLES, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_CORNER_STYLES), "{}")
            .putString(KEY_QQS_TILE_INSIDE_STYLES, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_INSIDE_STYLES), "{}")
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun moveQqsCustomTileId(
        context: Context,
        fromIndex: Int,
        toIndex: Int,
        fallbackAutoIds: List<String> = emptyList()
    ) {
        val current = (if (_qqsCustomLayoutEnabled.value) _qqsCustomTileIds.value else _qqsCustomTileIds.value.ifEmpty { fallbackAutoIds }).toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        setQqsCustomTileIds(context, current, markCustomEnabled = true)
    }

    fun addQqsCustomTileId(
        context: Context,
        id: String,
        fallbackAutoIds: List<String> = emptyList(),
        targetIndex: Int? = null
    ) {
        val cleanId = id.trim()
        if (cleanId.isEmpty()) return
        val current = (if (_qqsCustomLayoutEnabled.value) _qqsCustomTileIds.value else _qqsCustomTileIds.value.ifEmpty { fallbackAutoIds }).toMutableList()
        if (!current.contains(cleanId)) {
            val insertIdx = targetIndex?.coerceIn(0, current.size) ?: current.size
            current.add(insertIdx, cleanId)
        }
        setQqsCustomTileIds(context, current, markCustomEnabled = true)
    }

    fun removeQqsCustomTileId(
        context: Context,
        id: String,
        fallbackAutoIds: List<String> = emptyList()
    ) {
        val current = (if (_qqsCustomLayoutEnabled.value) _qqsCustomTileIds.value else _qqsCustomTileIds.value.ifEmpty { fallbackAutoIds }).toMutableList()
        if (current.contains(id)) {
            current.remove(id)
            setQqsCustomTileIds(context, current, markCustomEnabled = true)
        }
        if (_qqsTileCellSpans.value.containsKey(id)) {
            setQqsTileCellSpan(context, id, 1, 1)
        }
        if (_qqsAdvancedTilePositions.value.containsKey(id)) {
            setQqsAdvancedTilePositions(context, _qqsAdvancedTilePositions.value - id)
        }
    }

    // --- Independent QQS Global Tile Settings ---

    fun setQqsGlobalTileSettings(context: Context, settings: QqsGlobalTileSettings) {
        _qqsGlobalTileSettings.value = settings
        val serialized = settings.toJsonString()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_GLOBAL_TILE_SETTINGS, serialized)
            .putString(getStyleKey(KEY_QQS_GLOBAL_TILE_SETTINGS), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun updateQqsGlobalTileSettings(
        context: Context,
        transform: (QqsGlobalTileSettings) -> QqsGlobalTileSettings
    ) {
        setQqsGlobalTileSettings(context, transform(_qqsGlobalTileSettings.value))
    }

    fun resetQqsGlobalShapeSettings(context: Context) {
        updateQqsGlobalTileSettings(context) { it.resetShape() }
    }

    fun resetQqsGlobalStyleSettings(context: Context) {
        updateQqsGlobalTileSettings(context) { it.resetStyle() }
    }

    fun resetQqsGlobalInsideSettings(context: Context) {
        updateQqsGlobalTileSettings(context) { it.resetInside() }
    }

    fun resetAllQqsGlobalSettings(context: Context) {
        setQqsGlobalTileSettings(context, QqsGlobalTileSettings())
    }

    fun setQqsComplicationTileShapeId(context: Context, shapeId: String) {
        val clean = shapeId.ifBlank { "circle" }
        updateQqsGlobalTileSettings(context) { it.copy(complicationTileShapeId = clean) }
    }

    fun setQqsInactiveComplicationTileShapeId(context: Context, shapeId: String) {
        val clean = shapeId.ifBlank { "circle" }
        updateQqsGlobalTileSettings(context) { it.copy(inactiveComplicationTileShapeId = clean) }
    }

    fun setQqsComplicationOutlineEnabled(context: Context, enabled: Boolean) {
        updateQqsGlobalTileSettings(context) { it.copy(complicationOutlineEnabled = enabled) }
    }

    fun setQqsComplicationArcThicknessDp(context: Context, thicknessDp: Float) {
        val clamped = thicknessDp.coerceIn(1.0f, 8.0f)
        updateQqsGlobalTileSettings(context) { it.copy(complicationArcThicknessDp = clamped) }
    }

    fun setQqsBrightnessTileSliderStyle(context: Context, style: BrightnessTileSliderStyle) {
        updateQqsGlobalTileSettings(context) { it.copy(brightnessTileSliderStyle = style) }
    }

    fun setQqsVolumeTileSliderStyle(context: Context, style: BrightnessTileSliderStyle) {
        updateQqsGlobalTileSettings(context) { it.copy(volumeTileSliderStyle = style) }
    }

    fun setQqsVolume2x2Variant(context: Context, variant: Volume2x2Variant) {
        updateQqsGlobalTileSettings(context) { it.copy(volume2x2Variant = variant) }
    }

    fun setQqsMedia4x1Config(context: Context, config: Media4x1Config) {
        updateQqsGlobalTileSettings(context) { it.copy(media4x1Config = config) }
    }

    fun setQqsBatteryComplicationCornerDp(context: Context, cornerDp: Float) {
        val clamped = cornerDp.coerceIn(0f, 20f)
        updateQqsGlobalTileSettings(context) { it.copy(batteryComplicationCornerDp = clamped) }
    }

    /**
     * Synchronizes visual/shape/inside styles only between Expanded QS and QQS
     * without altering tile order, visibility, spans, positions, row counts, or tile sizes.
     */
    fun syncOnlyStylesBetweenQsAndQqs(context: Context, fromQsToQqs: Boolean = true) {
        val appCtx = context.applicationContext
        if (fromQsToQqs) {
            val syncedQqsGlobal = _qqsGlobalTileSettings.value.copy(
                enabledTileShapeId = _enabledTileShapeId.value,
                disabledTileShapeId = _disabledTileShapeId.value,
                replaceCustomXmlWithRoundedShape = _replaceCustomXmlWithRoundedShape.value,
                activeCornerDp = _globalTileActiveCornerDp.value.coerceIn(0f, 36f),
                inactiveCornerDp = _globalTileInactiveCornerDp.value.coerceIn(0f, 36f),
                tileSpacingDp = _advancedTileSpacingDp.value.coerceIn(0f, 20f),
                globalTileStyle = _globalTileStyle.value,
                tileOutlineEnabled = _tileOutlineEnabled.value,
                tileOutlineThicknessDp = _tileOutlineThicknessDp.value.coerceIn(1.0f, 6.0f),
                showTileGradient = _showQsTileGradient.value,
                enableTileTopRim = _enableTileTopRim.value,
                appWidgetRemoveBackground = _appWidgetRemoveBackground.value,
                hideWidgetSubtitles = _hideWidgetSubtitles.value,
                appWidgetContentPaddingDp = _appWidgetContentPaddingDp.value.coerceIn(
                    MIN_APP_WIDGET_CONTENT_PADDING_DP,
                    MAX_APP_WIDGET_CONTENT_PADDING_DP
                ),
                appWidgetWidthScale = _appWidgetWidthScale.value.coerceIn(0.60f, 1.0f),
                complicationWidthScale = _complicationWidthScale.value.coerceIn(0.60f, 1.0f),
                complicationTileShapeId = _complicationTileShapeId.value,
                inactiveComplicationTileShapeId = _inactiveComplicationTileShapeId.value,
                complicationOutlineEnabled = _complicationOutlineEnabled.value,
                complicationArcThicknessDp = _complicationArcThicknessDp.value.coerceIn(1.0f, 8.0f),
                brightnessTileSliderStyle = _brightnessTileSliderStyle.value,
                volumeTileSliderStyle = _volumeTileSliderStyle.value,
                volume2x2Variant = _volume2x2Variant.value,
                media4x1Config = _media4x1Config.value,
                batteryComplicationCornerDp = _batteryComplicationCornerDp.value.coerceIn(0f, 20f),
                iconPosition = _tileInsideIconPosition.value,
                iconBgEnabled = _tileIconBgEnabled.value,
                iconBgUseRounded = _tileIconBgUseRounded.value,
                iconBgCornerDp = _tileIconBgCornerDp.value.coerceIn(0f, 28f),
                iconBgShapeId = _tileIconBgShapeId.value,
                iconBgStyle = _tileIconBgStyle.value,
                hideLabels = _disableLabelsInExpanded.value,
                labelsInside = _tileLabelsInside.value,
                hideSubtitles = _hideTileSubtitles.value,
                subtitlesInside = _tileSubtitlesInside.value,
                labelPosition = _tileInsideLabelPosition.value,
                iconSizeDp = _tileInsideIconSizeDp.value,
                iconSizeCustomized = kotlin.math.abs(
                    _tileInsideIconSizeDp.value - com.example.model.TileInsideStyle.DEFAULT_ICON_SIZE_DP
                ) > 0.05f,
                labelSizeSp = _tileInsideLabelSizeSp.value,
                iconOffsetPaddingDp = _tileInsideIconOffsetPaddingDp.value,
                labelOffsetPaddingDp = _tileInsideLabelOffsetPaddingDp.value
            )
            setQqsGlobalTileSettings(appCtx, syncedQqsGlobal)
            setAllQqsPerTileStyleSections(
                context = appCtx,
                activeShapes = _tileCustomShapes.value,
                inactiveShapes = _tileCustomInactiveShapes.value,
                cornerStyles = _tileCornerStyles.value,
                largeStyles = _largeTileStyles.value,
                insideStyles = _tileInsideStyles.value
            )
        } else {
            val qqs = _qqsGlobalTileSettings.value
            setEnabledTileShapeId(appCtx, qqs.enabledTileShapeId)
            setDisabledTileShapeId(appCtx, qqs.disabledTileShapeId)
            setReplaceCustomXmlWithRoundedShape(appCtx, qqs.replaceCustomXmlWithRoundedShape)
            setGlobalTileActiveCornerDp(appCtx, qqs.activeCornerDp)
            setGlobalTileInactiveCornerDp(appCtx, qqs.inactiveCornerDp)
            setAdvancedTileSpacingDp(appCtx, qqs.tileSpacingDp)
            setGlobalTileStyle(appCtx, qqs.globalTileStyle)
            setTileOutlineEnabled(appCtx, qqs.tileOutlineEnabled)
            setTileOutlineThicknessDp(appCtx, qqs.tileOutlineThicknessDp)
            setShowQsTileGradient(appCtx, qqs.showTileGradient)
            setEnableTileTopRim(appCtx, qqs.enableTileTopRim)
            setAppWidgetRemoveBackground(appCtx, qqs.appWidgetRemoveBackground)
            setHideWidgetSubtitles(appCtx, qqs.hideWidgetSubtitles)
            setAppWidgetContentPaddingDp(appCtx, qqs.appWidgetContentPaddingDp)
            setAppWidgetWidthScale(appCtx, qqs.appWidgetWidthScale)
            setComplicationWidthScale(appCtx, qqs.complicationWidthScale)
            setComplicationTileShapeId(appCtx, qqs.complicationTileShapeId)
            setInactiveComplicationTileShapeId(appCtx, qqs.inactiveComplicationTileShapeId)
            setComplicationOutlineEnabled(appCtx, qqs.complicationOutlineEnabled)
            setComplicationArcThicknessDp(appCtx, qqs.complicationArcThicknessDp)
            setBrightnessTileSliderStyle(appCtx, qqs.brightnessTileSliderStyle)
            setVolumeTileSliderStyle(appCtx, qqs.volumeTileSliderStyle)
            setVolume2x2Variant(appCtx, qqs.volume2x2Variant)
            setMedia4x1Config(appCtx, qqs.media4x1Config)
            setBatteryComplicationCornerDp(appCtx, qqs.batteryComplicationCornerDp)
            setTileInsideIconPosition(appCtx, qqs.iconPosition)
            setTileIconBgEnabled(appCtx, qqs.iconBgEnabled)
            setTileIconBgUseRounded(appCtx, qqs.iconBgUseRounded)
            setTileIconBgCornerDp(appCtx, qqs.iconBgCornerDp)
            setTileIconBgShapeId(appCtx, qqs.iconBgShapeId)
            setTileIconBgStyle(appCtx, qqs.iconBgStyle)
            setDisableLabelsInExpanded(appCtx, qqs.hideLabels)
            setTileLabelsInside(appCtx, qqs.labelsInside)
            setHideTileSubtitles(appCtx, qqs.hideSubtitles)
            setTileSubtitlesInside(appCtx, qqs.subtitlesInside)
            setTileInsideLabelPosition(appCtx, qqs.labelPosition)
            setTileInsideIconSizeDp(appCtx, qqs.iconSizeDp)
            setTileInsideLabelSizeSp(appCtx, qqs.labelSizeSp)
            setTileInsideIconOffsetPaddingDp(appCtx, qqs.iconOffsetPaddingDp)
            setTileInsideLabelOffsetPaddingDp(appCtx, qqs.labelOffsetPaddingDp)
            setAllPerTileStyleSections(
                context = appCtx,
                activeShapes = _qqsTileCustomShapes.value,
                inactiveShapes = _qqsTileCustomInactiveShapes.value,
                cornerStyles = _qqsTileCornerStyles.value,
                largeStyles = _qqsLargeTileStyles.value,
                insideStyles = _qqsTileInsideStyles.value
            )
        }
    }

    // --- Independent Landscape QQS Tile Layout ---

    fun setQsLandscapeLayout(context: Context, layout: QsLandscapeLayoutConfig) {
        _qsLandscapeLayout.value = layout
        val serialized = layout.toJsonString()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QS_LANDSCAPE_LAYOUT, serialized)
            .putString(getStyleKey(KEY_QS_LANDSCAPE_LAYOUT), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQsLandscapeActiveTileIds(
        context: Context,
        ids: List<String>,
        markCustomEnabled: Boolean = true
    ) {
        val sanitized = ids.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val nextEnabled = markCustomEnabled || sanitized.isNotEmpty()
        setQsLandscapeLayout(
            context,
            _qsLandscapeLayout.value.copy(
                activeTileIds = sanitized,
                customLayoutEnabled = nextEnabled
            )
        )
    }

    fun setQsLandscapeTileCellSpan(context: Context, tileId: String, colSpan: Int, rowSpan: Int) {
        val c = colSpan.coerceAtLeast(1)
        val r = rowSpan.coerceAtLeast(1)
        val cur = _qsLandscapeLayout.value
        val updated = cur.tileCellSpans.toMutableMap()
        if (c == 1 && r == 1) updated.remove(tileId) else updated[tileId] = TileGridSpan(c, r)
        val snapshot = updated.toMap()
        setQsLandscapeLayout(
            context,
            cur.copy(
                tileCellSpans = snapshot,
                customLayoutEnabled = cur.customLayoutEnabled || snapshot.isNotEmpty()
            )
        )
    }

    fun setQsLandscapeTileCellSpansBatch(context: Context, spans: Map<String, TileGridSpan>) {
        val cleaned = spans.mapNotNull { (tileId, span) ->
            val c = span.colSpan.coerceAtLeast(1)
            val r = span.rowSpan.coerceAtLeast(1)
            if (c == 1 && r == 1) null else tileId to TileGridSpan(c, r)
        }.toMap()
        val cur = _qsLandscapeLayout.value
        setQsLandscapeLayout(
            context,
            cur.copy(
                tileCellSpans = cleaned,
                customLayoutEnabled = cur.customLayoutEnabled || cleaned.isNotEmpty()
            )
        )
    }

    fun resetAllQsLandscapeTileCellSpans(context: Context) {
        setQsLandscapeLayout(context, _qsLandscapeLayout.value.copy(tileCellSpans = emptyMap()))
    }

    fun setQsLandscapeAdvancedTilePositions(
        context: Context,
        positions: Map<String, com.example.model.TileGridPosition>
    ) {
        val cleaned = positions.mapValues { (_, pos) ->
            com.example.model.TileGridPosition(
                pageIndex = pos.pageIndex.coerceAtLeast(0),
                col = pos.col.coerceAtLeast(0),
                row = pos.row.coerceAtLeast(0)
            )
        }
        val cur = _qsLandscapeLayout.value
        setQsLandscapeLayout(
            context,
            cur.copy(
                advancedTilePositions = cleaned,
                customLayoutEnabled = cur.customLayoutEnabled || cleaned.isNotEmpty()
            )
        )
    }

    fun resetQsLandscapeAdvancedTilePositions(context: Context) {
        setQsLandscapeLayout(context, _qsLandscapeLayout.value.copy(advancedTilePositions = emptyMap()))
    }

    fun setQsLandscapeAdditionalRows(context: Context, rows: Int) {
        val clamped = rows.coerceIn(0, MAX_ADVANCED_ADDITIONAL_ROWS)
        val cur = _qsLandscapeLayout.value
        setQsLandscapeLayout(
            context,
            cur.copy(
                additionalRows = clamped,
                customLayoutEnabled = cur.customLayoutEnabled || clamped > 0
            )
        )
    }

    fun setQsLandscapeRowHeightsDp(
        context: Context,
        pageIndex: Int,
        rowIndices: Collection<Int>,
        heightDp: Float
    ) {
        if (pageIndex < 0 || rowIndices.isEmpty()) return
        val validRows = rowIndices.filter { it >= 0 }.distinct()
        if (validRows.isEmpty()) return
        val cur = _qsLandscapeLayout.value
        val updated = cur.pageRowHeights.toMutableMap().apply {
            for (rowIndex in validRows) {
                val key = advancedRowHeightKey(pageIndex, rowIndex)
                if (heightDp <= 0.5f) remove(key)
                else this[key] = heightDp.coerceIn(MIN_ADVANCED_TILE_HEIGHT_DP, MAX_ADVANCED_TILE_HEIGHT_DP)
            }
        }
        setQsLandscapeLayout(
            context,
            cur.copy(
                pageRowHeights = updated,
                customLayoutEnabled = cur.customLayoutEnabled || updated.isNotEmpty()
            )
        )
    }

    fun setQsLandscapePageRowHeightsBatch(context: Context, heights: Map<String, Float>) {
        val sanitized = heights.mapValues { (_, v) ->
            v.coerceIn(MIN_ADVANCED_TILE_HEIGHT_DP, MAX_ADVANCED_TILE_HEIGHT_DP)
        }
        val cur = _qsLandscapeLayout.value
        setQsLandscapeLayout(
            context,
            cur.copy(
                pageRowHeights = sanitized,
                customLayoutEnabled = cur.customLayoutEnabled || sanitized.isNotEmpty()
            )
        )
    }

    fun resetQsLandscapePageRowHeights(context: Context) {
        setQsLandscapeLayout(context, _qsLandscapeLayout.value.copy(pageRowHeights = emptyMap()))
    }

    fun setQsLandscapePageLayerOrders(context: Context, orders: Map<Int, List<String>>) {
        val cleaned = orders.entries
            .filter { it.key >= 0 && it.value.isNotEmpty() }
            .associate { (k, v) -> k to v.map { it.trim() }.filter { it.isNotEmpty() }.distinct() }
            .filterValues { it.isNotEmpty() }
        val cur = _qsLandscapeLayout.value
        setQsLandscapeLayout(
            context,
            cur.copy(
                pageLayerOrders = cleaned,
                customLayoutEnabled = cur.customLayoutEnabled || cleaned.isNotEmpty()
            )
        )
    }

    fun resetQsLandscapePageLayerOrders(context: Context) {
        setQsLandscapeLayout(context, _qsLandscapeLayout.value.copy(pageLayerOrders = emptyMap()))
    }

    fun resetQsLandscapeLayout(context: Context) {
        setQsLandscapeLayout(context, QsLandscapeLayoutConfig())
    }

    fun updateQsLandscapeLayout(
        context: Context,
        transform: (QsLandscapeLayoutConfig) -> QsLandscapeLayoutConfig
    ) {
        setQsLandscapeLayout(context, transform(_qsLandscapeLayout.value))
    }

    fun updateQsLandscapeGlobalSettings(
        context: Context,
        transform: (QqsGlobalTileSettings) -> QqsGlobalTileSettings
    ) {
        val cur = _qsLandscapeLayout.value
        setQsLandscapeLayout(context, cur.copy(globalSettings = transform(cur.globalSettings)))
    }

    fun resetQsLandscapeGlobalShapeSettings(context: Context) {
        updateQsLandscapeLayout(context) { cur ->
            cur.copy(
                globalSettings = cur.globalSettings.resetShapeForDefaultSpacing(
                    com.example.model.DEFAULT_LANDSCAPE_QS_TILE_SPACING_DP
                ),
                complicationTileShapeId = "circle",
                inactiveComplicationTileShapeId = "circle"
            )
        }
    }

    fun resetQsLandscapeGlobalStyleSettings(context: Context) {
        updateQsLandscapeLayout(context) { cur ->
            cur.copy(
                globalSettings = cur.globalSettings.resetStyle(),
                complicationOutlineEnabled = false,
                complicationArcThicknessDp = 4.0f
            )
        }
    }

    fun resetQsLandscapeGlobalInsideSettings(context: Context) {
        updateQsLandscapeGlobalSettings(context) { it.resetInside() }
    }

    fun resetAllQsLandscapeGlobalSettings(context: Context) {
        updateQsLandscapeLayout(context) { cur ->
            cur.copy(
                globalSettings = com.example.model.defaultLandscapeGlobalTileSettings(),
                complicationTileShapeId = "circle",
                inactiveComplicationTileShapeId = "circle",
                complicationOutlineEnabled = false,
                complicationArcThicknessDp = 4.0f,
                brightnessTileSliderStyle = BrightnessTileSliderStyle.MATERIAL_3,
                volumeTileSliderStyle = BrightnessTileSliderStyle.MATERIAL_3,
                volume2x2Variant = Volume2x2Variant.SLIDER_STEPPER,
                media4x1Config = Media4x1Config(),
                batteryComplicationCornerDp = DEFAULT_BATTERY_COMPLICATION_CORNER_DP
            )
        }
    }

    fun setQsLandscapeComplicationTileShapeId(context: Context, shapeId: String) {
        val clean = shapeId.trim().ifBlank { "circle" }
        updateQsLandscapeLayout(context) { it.copy(complicationTileShapeId = clean) }
    }

    fun setQsLandscapeInactiveComplicationTileShapeId(context: Context, shapeId: String) {
        val clean = shapeId.trim().ifBlank { "circle" }
        updateQsLandscapeLayout(context) { it.copy(inactiveComplicationTileShapeId = clean) }
    }

    fun setQsLandscapeComplicationOutlineEnabled(context: Context, enabled: Boolean) {
        updateQsLandscapeLayout(context) { it.copy(complicationOutlineEnabled = enabled) }
    }

    fun setQsLandscapeComplicationArcThicknessDp(context: Context, thicknessDp: Float) {
        val clamped = thicknessDp.coerceIn(1.0f, 8.0f)
        updateQsLandscapeLayout(context) { it.copy(complicationArcThicknessDp = clamped) }
    }

    fun setQsLandscapeLargeTileCustomStyle(
        context: Context,
        tileId: String,
        style: LargeTileCustomStyle?
    ) {
        updateQsLandscapeLayout(context) { cur ->
            val updated = cur.largeTileStyles.toMutableMap()
            if (style == null || style.isDefault) {
                updated.remove(tileId)
            } else {
                updated[tileId] = style
            }
            cur.copy(largeTileStyles = updated.toMap())
        }
    }

    fun setQsLandscapeTileCustomActiveShapeId(context: Context, tileId: String, shapeId: String?) {
        val trimmed = shapeId?.trim().orEmpty()
        updateQsLandscapeLayout(context) { cur ->
            val updated = cur.tileCustomShapes.toMutableMap()
            if (trimmed.isEmpty()) updated.remove(tileId) else updated[tileId] = trimmed
            cur.copy(tileCustomShapes = updated.toMap())
        }
    }

    fun setQsLandscapeTileCustomInactiveShapeId(context: Context, tileId: String, shapeId: String?) {
        val trimmed = shapeId?.trim().orEmpty()
        updateQsLandscapeLayout(context) { cur ->
            val updated = cur.tileCustomInactiveShapes.toMutableMap()
            if (trimmed.isEmpty()) updated.remove(tileId) else updated[tileId] = trimmed
            cur.copy(tileCustomInactiveShapes = updated.toMap())
        }
    }

    fun setQsLandscapeTileCustomShapeId(context: Context, tileId: String, shapeId: String?) {
        val trimmed = shapeId?.trim().orEmpty()
        updateQsLandscapeLayout(context) { cur ->
            val active = cur.tileCustomShapes.toMutableMap()
            val inactive = cur.tileCustomInactiveShapes.toMutableMap()
            if (trimmed.isEmpty()) {
                active.remove(tileId)
                inactive.remove(tileId)
            } else {
                active[tileId] = trimmed
                inactive[tileId] = trimmed
            }
            cur.copy(
                tileCustomShapes = active.toMap(),
                tileCustomInactiveShapes = inactive.toMap()
            )
        }
    }

    fun setQsLandscapeTileCornerStyle(
        context: Context,
        tileId: String,
        style: com.example.model.TileCornerStyle?
    ) {
        updateQsLandscapeLayout(context) { cur ->
            val updated = cur.tileCornerStyles.toMutableMap()
            if (style == null || style.isDefault) {
                updated.remove(tileId)
            } else {
                updated[tileId] = style.copy(
                    activeCornerDp = style.activeCornerDp.coerceIn(0f, MAX_TILE_CORNER_DP),
                    inactiveCornerDp = style.inactiveCornerDp.coerceIn(0f, MAX_TILE_CORNER_DP)
                )
            }
            cur.copy(tileCornerStyles = updated.toMap())
        }
    }

    fun setQsLandscapeTileInsideStyle(
        context: Context,
        tileId: String,
        style: com.example.model.TileInsideStyle?
    ) {
        updateQsLandscapeLayout(context) { cur ->
            val updated = cur.tileInsideStyles.toMutableMap()
            if (style == null || style.isDefault) {
                updated.remove(tileId)
            } else {
                updated[tileId] = style.copy(
                    iconBgCornerDp = style.iconBgCornerDp?.coerceIn(0f, 28f),
                    iconBgShapeId = style.iconBgShapeId?.takeIf { it.isNotBlank() },
                    iconSizeDp = style.iconSizeDp?.coerceIn(
                        com.example.model.TileInsideStyle.MIN_ICON_SIZE_DP,
                        com.example.model.TileInsideStyle.MAX_ICON_SIZE_DP
                    ),
                    labelSizeSp = style.labelSizeSp?.coerceIn(
                        com.example.model.TileInsideStyle.MIN_LABEL_SIZE_SP,
                        com.example.model.TileInsideStyle.MAX_LABEL_SIZE_SP
                    ),
                    iconOffsetPaddingDp = style.iconOffsetPaddingDp?.coerceIn(
                        com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP,
                        com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP
                    ),
                    labelOffsetPaddingDp = style.labelOffsetPaddingDp?.coerceIn(
                        com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP,
                        com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP
                    )
                )
            }
            cur.copy(tileInsideStyles = updated.toMap())
        }
    }

    fun resetAllQsLandscapeTileCustomShapes(context: Context) {
        updateQsLandscapeLayout(context) {
            it.copy(tileCustomShapes = emptyMap(), tileCustomInactiveShapes = emptyMap())
        }
    }

    fun resetAllQsLandscapeTileCornerStyles(context: Context) {
        updateQsLandscapeLayout(context) { it.copy(tileCornerStyles = emptyMap()) }
    }

    fun resetAllQsLandscapeLargeTileStyles(context: Context) {
        updateQsLandscapeLayout(context) { it.copy(largeTileStyles = emptyMap()) }
    }

    fun resetAllQsLandscapeTileInsideStyles(context: Context) {
        updateQsLandscapeLayout(context) { it.copy(tileInsideStyles = emptyMap()) }
    }

    fun resetAllQsLandscapeTileStyles(context: Context) {
        updateQsLandscapeLayout(context) {
            it.copy(
                tileCustomShapes = emptyMap(),
                tileCustomInactiveShapes = emptyMap(),
                tileCornerStyles = emptyMap(),
                largeTileStyles = emptyMap(),
                tileInsideStyles = emptyMap()
            )
        }
    }

    fun setQsLandscapeBrightnessTileSliderStyle(context: Context, style: BrightnessTileSliderStyle) {
        updateQsLandscapeLayout(context) { it.copy(brightnessTileSliderStyle = style) }
    }

    fun setQsLandscapeVolumeTileSliderStyle(context: Context, style: BrightnessTileSliderStyle) {
        updateQsLandscapeLayout(context) { it.copy(volumeTileSliderStyle = style) }
    }

    fun setQsLandscapeVolume2x2Variant(context: Context, variant: Volume2x2Variant) {
        updateQsLandscapeLayout(context) { it.copy(volume2x2Variant = variant) }
    }

    fun setQsLandscapeMedia4x1Config(context: Context, config: Media4x1Config) {
        updateQsLandscapeLayout(context) { it.copy(media4x1Config = config) }
    }

    fun setQsLandscapeBatteryComplicationCornerDp(context: Context, cornerDp: Float) {
        val clamped = cornerDp.coerceIn(0f, 20f)
        updateQsLandscapeLayout(context) { it.copy(batteryComplicationCornerDp = clamped) }
    }

    fun resetQsLandscapeTileStylingOptions(context: Context, tileId: String) {
        val trimmedId = tileId.trim()
        if (trimmedId.isEmpty()) return
        updateQsLandscapeLayout(context) { cur ->
            val nextSpans = cur.tileCellSpans - trimmedId
            val nextPositions = cur.advancedTilePositions - trimmedId
            var next = cur.copy(
                tileCustomShapes = cur.tileCustomShapes - trimmedId,
                tileCustomInactiveShapes = cur.tileCustomInactiveShapes - trimmedId,
                tileCornerStyles = cur.tileCornerStyles - trimmedId,
                largeTileStyles = cur.largeTileStyles - trimmedId,
                tileInsideStyles = cur.tileInsideStyles - trimmedId,
                tileCellSpans = nextSpans,
                advancedTilePositions = nextPositions
            )
            next = when (trimmedId) {
                "comp_brightness", "complication_brightness" ->
                    next.copy(brightnessTileSliderStyle = BrightnessTileSliderStyle.MATERIAL_3)
                "comp_volume", "complication_volume" ->
                    next.copy(
                        volumeTileSliderStyle = BrightnessTileSliderStyle.MATERIAL_3,
                        volume2x2Variant = Volume2x2Variant.SLIDER_STEPPER
                    )
                "comp_media_progress", "complication_media_progress", "comp_media" ->
                    next.copy(media4x1Config = Media4x1Config())
                "comp_battery", "complication_battery" ->
                    next.copy(batteryComplicationCornerDp = DEFAULT_BATTERY_COMPLICATION_CORNER_DP)
                else -> next
            }
            next
        }
    }

    /**
     * Migrates all Landscape QQS references (active order, spans, positions, layer orders, and
     * per-tile styling maps) from [oldId] to [newId] without touching Portrait QS or Portrait QQS.
     */
    fun migrateQsLandscapeTileIdReferences(context: Context, oldId: String, newId: String) {
        val from = oldId.trim()
        val to = newId.trim()
        if (from.isEmpty() || to.isEmpty() || from == to) return
        updateQsLandscapeLayout(context) { cur ->
            val nextActiveIds = cur.activeTileIds
                .map { if (it == from) to else it }
                .distinct()
            val nextSpans = cur.tileCellSpans.toMutableMap().apply {
                remove(from)?.let { put(to, it) }
            }
            val nextPositions = cur.advancedTilePositions.toMutableMap().apply {
                remove(from)?.let { put(to, it) }
            }
            val nextLayerOrders = cur.pageLayerOrders.mapValues { (_, list) ->
                list.map { if (it == from) to else it }.distinct()
            }
            val nextActiveShapes = cur.tileCustomShapes.toMutableMap().apply {
                remove(from)?.let { put(to, it) }
            }
            val nextInactiveShapes = cur.tileCustomInactiveShapes.toMutableMap().apply {
                remove(from)?.let { put(to, it) }
            }
            val nextCorners = cur.tileCornerStyles.toMutableMap().apply {
                remove(from)?.let { put(to, it) }
            }
            val nextLarge = cur.largeTileStyles.toMutableMap().apply {
                remove(from)?.let { put(to, it) }
            }
            val nextInside = cur.tileInsideStyles.toMutableMap().apply {
                remove(from)?.let { put(to, it) }
            }
            cur.copy(
                activeTileIds = nextActiveIds,
                tileCellSpans = nextSpans,
                advancedTilePositions = nextPositions,
                pageLayerOrders = nextLayerOrders,
                tileCustomShapes = nextActiveShapes,
                tileCustomInactiveShapes = nextInactiveShapes,
                tileCornerStyles = nextCorners,
                largeTileStyles = nextLarge,
                tileInsideStyles = nextInside
            )
        }
    }

    fun setAllQsLandscapePerTileStyleSections(
        context: Context,
        activeShapes: Map<String, String>,
        inactiveShapes: Map<String, String>,
        cornerStyles: Map<String, com.example.model.TileCornerStyle>,
        largeStyles: Map<String, LargeTileCustomStyle>,
        insideStyles: Map<String, com.example.model.TileInsideStyle>
    ) {
        updateQsLandscapeLayout(context) { cur ->
            cur.copy(
                tileCustomShapes = activeShapes.filterValues { it.isNotBlank() },
                tileCustomInactiveShapes = inactiveShapes.filterValues { it.isNotBlank() },
                tileCornerStyles = cornerStyles.filterValues { !it.isDefault },
                largeTileStyles = largeStyles.filterValues { !it.isDefault },
                tileInsideStyles = insideStyles.filterValues { !it.isDefault }
            )
        }
    }

    fun setEditButtonPosition(context: Context, position: EditButtonPosition) {
        _editButtonPosition.value = position
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_EDIT_BUTTON_POSITION, position.id).apply()
    }

    fun setDatePosition(context: Context, position: DatePosition) {
        _datePosition.value = position
        _showDateInQqsHeader.value = (position == DatePosition.NEXT_TO_TIME)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_DATE_POSITION, position.id)
            .putBoolean(KEY_SHOW_DATE_IN_QQS_HEADER, position == DatePosition.NEXT_TO_TIME)
            .apply()
    }

    fun setHeaderClockStyle(context: Context, style: HeaderClockStyle) {
        _headerClockStyle.value = style
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HEADER_CLOCK_STYLE, style.id).apply()
    }

    fun setHeaderDateStyle(context: Context, style: HeaderDateStyle) {
        _headerDateStyle.value = style
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HEADER_DATE_STYLE, style.id).apply()
    }

    fun setBatteryIndicatorStyle(context: Context, style: BatteryIndicatorStyle) {
        _batteryIndicatorStyle.value = style
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_BATTERY_INDICATOR_STYLE, style.id).apply()
    }

    fun setBatteryIndicatorSizeScale(context: Context, scale: Float) {
        val clamped = Math.round(scale.coerceIn(0.65f, 1.50f) * 100f) / 100f
        _batteryIndicatorSizeScale.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_BATTERY_INDICATOR_SIZE_SCALE, clamped).apply()
    }

    fun setHeaderClockSizeScale(context: Context, scale: Float) {
        val clamped = Math.round(scale.coerceIn(0.65f, 1.50f) * 100f) / 100f
        _headerClockSizeScale.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_HEADER_CLOCK_SIZE_SCALE, clamped).apply()
    }

    fun setHeaderDateSizeScale(context: Context, scale: Float) {
        val clamped = Math.round(scale.coerceIn(0.65f, 1.50f) * 100f) / 100f
        _headerDateSizeScale.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_HEADER_DATE_SIZE_SCALE, clamped).apply()
    }

    fun setHeaderAnalogShowDigital(context: Context, enabled: Boolean) {
        _headerAnalogShowDigital.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_HEADER_ANALOG_SHOW_DIGITAL, enabled).apply()
    }

    fun setHeaderClockDateSpacingDp(context: Context, spacingDp: Float) {
        val clamped = Math.round(spacingDp.coerceIn(0f, 32f)).toFloat()
        _headerClockDateSpacingDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_HEADER_CLOCK_DATE_SPACING_DP, clamped).apply()
    }

    fun setBatteryPercentageLocation(context: Context, location: BatteryPercentageLocation) {
        _batteryPercentageLocation.value = location
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString("battery_percentage_location", location.id).apply()
    }

    fun setIndicatorIconsPosition(context: Context, position: IndicatorIconsPosition) {
        _indicatorIconsPosition.value = position
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_INDICATOR_ICONS_POSITION, position.id).apply()
    }

    fun setIndicatorIconsStyle(context: Context, style: IndicatorIconsStyle) {
        _indicatorIconsStyle.value = style
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_INDICATOR_ICONS_STYLE, style.id).apply()
    }

    fun setIndicatorIconsSizeScale(context: Context, scale: Float) {
        val clamped = Math.round(scale.coerceIn(0.65f, 1.50f) * 100f) / 100f
        _indicatorIconsSizeScale.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_INDICATOR_ICONS_SIZE_SCALE, clamped).apply()
    }

    fun setBatteryIndicatorIconsDistanceDp(context: Context, distanceDp: Float) {
        val clamped = Math.round(distanceDp.coerceIn(0f, 24f)).toFloat()
        _batteryIndicatorIconsDistanceDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_BATTERY_INDICATOR_ICONS_DISTANCE_DP, clamped).apply()
    }

    fun setQqsCarrierSizeScale(context: Context, scale: Float) {
        val clamped = Math.round(scale.coerceIn(0.65f, 1.50f) * 100f) / 100f
        _qqsCarrierSizeScale.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_QQS_CARRIER_SIZE_SCALE, clamped).apply()
    }

    fun setQqsExpandButtonSizeScale(context: Context, scale: Float) {
        val clamped = Math.round(scale.coerceIn(0.65f, 1.50f) * 100f) / 100f
        _qqsExpandButtonSizeScale.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_QQS_EXPAND_BUTTON_SIZE_SCALE, clamped).apply()
    }

    fun setSettingsIconLocation(context: Context, location: SettingsIconLocation) {
        _settingsIconLocation.value = location
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString("settings_icon_location", location.id).apply()
    }

    fun setDisableClearAllBackground(context: Context, disable: Boolean) {
        _disableClearAllBackground.value = disable
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_DISABLE_CLEAR_ALL_BG, disable)
            .putBoolean(getStyleKey(KEY_DISABLE_CLEAR_ALL_BG), disable)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setDisableClearAllLabel(context: Context, disable: Boolean) {
        _disableClearAllLabel.value = disable
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_DISABLE_CLEAR_ALL_LABEL, disable)
            .putBoolean(getStyleKey(KEY_DISABLE_CLEAR_ALL_LABEL), disable)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setClearAllIconSize(context: Context, size: Int) {
        _clearAllIconSize.value = size
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_CLEAR_ALL_ICON_SIZE, size)
            .putInt(getStyleKey(KEY_CLEAR_ALL_ICON_SIZE), size)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setEnableQqsHorizontalScroll(context: Context, enable: Boolean) {
        _enableQqsHorizontalScroll.value = enable
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLE_QQS_HORIZONTAL_SCROLL, enable)
            .putBoolean(getStyleKey(KEY_ENABLE_QQS_HORIZONTAL_SCROLL), enable)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setExperimentalAdvancedEditMode(context: Context, enable: Boolean) {
        _experimentalAdvancedEditMode.value = enable
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_EXPERIMENTAL_ADVANCED_EDIT_MODE, enable)
            .putBoolean(getStyleKey(KEY_EXPERIMENTAL_ADVANCED_EDIT_MODE), enable)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileCellSpan(context: Context, tileId: String, colSpan: Int, rowSpan: Int) {
        val c = colSpan.coerceAtLeast(1)
        val r = rowSpan.coerceAtLeast(1)
        val updated = _tileCellSpans.value.toMutableMap()
        if (c == 1 && r == 1) {
            updated.remove(tileId)
        } else {
            updated[tileId] = TileGridSpan(c, r)
        }
        val snapshot = updated.toMap()
        _tileCellSpans.value = snapshot
        val serialized = serializeTileCellSpansJson(snapshot)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_CELL_SPANS, serialized)
            .putString(getStyleKey(KEY_TILE_CELL_SPANS), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileCellSpansBatch(context: Context, spans: Map<String, TileGridSpan>) {
        val cleaned = spans.mapNotNull { (tileId, span) ->
            val c = span.colSpan.coerceAtLeast(1)
            val r = span.rowSpan.coerceAtLeast(1)
            if (c == 1 && r == 1) null else tileId to TileGridSpan(c, r)
        }.toMap()
        _tileCellSpans.value = cleaned
        val serialized = serializeTileCellSpansJson(cleaned)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_CELL_SPANS, serialized)
            .putString(getStyleKey(KEY_TILE_CELL_SPANS), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetAllTileCellSpans(context: Context) {
        _tileCellSpans.value = emptyMap()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_CELL_SPANS, "{}")
            .putString(getStyleKey(KEY_TILE_CELL_SPANS), "{}")
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setLargeTileCustomStyle(context: Context, tileId: String, style: LargeTileCustomStyle?) {
        val updated = _largeTileStyles.value.toMutableMap()
        if (style == null || style.isDefault) {
            updated.remove(tileId)
        } else {
            updated[tileId] = style
        }
        val snapshot = updated.toMap()
        _largeTileStyles.value = snapshot
        val serialized = serializeLargeTileStylesJson(snapshot)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_LARGE_TILE_STYLES, serialized)
            .putString(getStyleKey(KEY_LARGE_TILE_STYLES), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setGlobalTileStyle(context: Context, style: LargeTileCustomStyle?) {
        val resolved = style?.takeIf { !it.isDefault } ?: LargeTileCustomStyle()
        _globalTileStyle.value = resolved
        val serialized = serializeSingleLargeTileStyleJson(resolved)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_GLOBAL_TILE_STYLE, serialized)
            .putString(getStyleKey(KEY_GLOBAL_TILE_STYLE), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setAppWidgetRemoveBackground(context: Context, value: Boolean) {
        _appWidgetRemoveBackground.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_APP_WIDGET_REMOVE_BACKGROUND, value)
            .putBoolean(getStyleKey(KEY_APP_WIDGET_REMOVE_BACKGROUND), value)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setAppWidgetContentPaddingDp(context: Context, paddingDp: Float) {
        val clamped = paddingDp.coerceIn(MIN_APP_WIDGET_CONTENT_PADDING_DP, MAX_APP_WIDGET_CONTENT_PADDING_DP)
        _appWidgetContentPaddingDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_APP_WIDGET_CONTENT_PADDING_DP, clamped)
            .putFloat(getStyleKey(KEY_APP_WIDGET_CONTENT_PADDING_DP), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setAppWidgetWidthScale(context: Context, scale: Float) {
        val clamped = scale.coerceIn(MIN_TILE_WIDTH_SCALE, MAX_TILE_WIDTH_SCALE)
        _appWidgetWidthScale.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_APP_WIDGET_WIDTH_SCALE, clamped)
            .putFloat(getStyleKey(KEY_APP_WIDGET_WIDTH_SCALE), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setHideWidgetSubtitles(context: Context, hide: Boolean) {
        _hideWidgetSubtitles.value = hide
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_APP_WIDGET_HIDE_SUBTITLES, hide)
            .putBoolean(getStyleKey(KEY_APP_WIDGET_HIDE_SUBTITLES), hide)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setComplicationWidthScale(context: Context, scale: Float) {
        val clamped = scale.coerceIn(MIN_TILE_WIDTH_SCALE, MAX_COMPLICATION_WIDTH_SCALE)
        _complicationWidthScale.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_COMPLICATION_WIDTH_SCALE, clamped)
            .putFloat(getStyleKey(KEY_COMPLICATION_WIDTH_SCALE), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetAllLargeTileStyles(context: Context) {
        _largeTileStyles.value = emptyMap()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_LARGE_TILE_STYLES, "{}")
            .putString(getStyleKey(KEY_LARGE_TILE_STYLES), "{}")
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileCustomActiveShapeId(context: Context, tileId: String, shapeId: String?) {
        val updated = _tileCustomShapes.value.toMutableMap()
        val trimmed = shapeId?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            updated.remove(tileId)
        } else {
            updated[tileId] = trimmed
        }
        val snapshot = updated.toMap()
        _tileCustomShapes.value = snapshot
        val serialized = serializeTileCustomShapesJson(snapshot)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_CUSTOM_SHAPES, serialized)
            .putString(getStyleKey(KEY_TILE_CUSTOM_SHAPES), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileCustomInactiveShapeId(context: Context, tileId: String, shapeId: String?) {
        val updated = _tileCustomInactiveShapes.value.toMutableMap()
        val trimmed = shapeId?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            updated.remove(tileId)
        } else {
            updated[tileId] = trimmed
        }
        val snapshot = updated.toMap()
        _tileCustomInactiveShapes.value = snapshot
        val serialized = serializeTileCustomShapesJson(snapshot)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_CUSTOM_INACTIVE_SHAPES, serialized)
            .putString(getStyleKey(KEY_TILE_CUSTOM_INACTIVE_SHAPES), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileCustomShapeId(context: Context, tileId: String, shapeId: String?) {
        setTileCustomActiveShapeId(context, tileId, shapeId)
        setTileCustomInactiveShapeId(context, tileId, shapeId)
    }

    fun resetAllTileCustomShapes(context: Context) {
        _tileCustomShapes.value = emptyMap()
        _tileCustomInactiveShapes.value = emptyMap()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_CUSTOM_SHAPES, "{}")
            .putString(getStyleKey(KEY_TILE_CUSTOM_SHAPES), "{}")
            .putString(KEY_TILE_CUSTOM_INACTIVE_SHAPES, "{}")
            .putString(getStyleKey(KEY_TILE_CUSTOM_INACTIVE_SHAPES), "{}")
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setReplaceCustomXmlWithRoundedShape(context: Context, replace: Boolean) {
        _replaceCustomXmlWithRoundedShape.value = replace
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_REPLACE_XML_WITH_ROUNDED_SHAPE, replace)
            .putBoolean(getStyleKey(KEY_REPLACE_XML_WITH_ROUNDED_SHAPE), replace)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setGlobalTileActiveCornerDp(context: Context, cornerDp: Float) {
        val clamped = cornerDp.coerceIn(0f, MAX_TILE_CORNER_DP)
        _globalTileActiveCornerDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_GLOBAL_TILE_ACTIVE_CORNER_DP, clamped)
            .putFloat(getStyleKey(KEY_GLOBAL_TILE_ACTIVE_CORNER_DP), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setGlobalTileInactiveCornerDp(context: Context, cornerDp: Float) {
        val clamped = cornerDp.coerceIn(0f, MAX_TILE_CORNER_DP)
        _globalTileInactiveCornerDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_GLOBAL_TILE_INACTIVE_CORNER_DP, clamped)
            .putFloat(getStyleKey(KEY_GLOBAL_TILE_INACTIVE_CORNER_DP), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileCornerStyle(context: Context, tileId: String, style: com.example.model.TileCornerStyle?) {
        val updated = _tileCornerStyles.value.toMutableMap()
        if (style == null || style.isDefault) {
            updated.remove(tileId)
        } else {
            updated[tileId] = style.copy(
                activeCornerDp = style.activeCornerDp.coerceIn(0f, MAX_TILE_CORNER_DP),
                inactiveCornerDp = style.inactiveCornerDp.coerceIn(0f, MAX_TILE_CORNER_DP)
            )
        }
        val snapshot = updated.toMap()
        _tileCornerStyles.value = snapshot
        val serialized = serializeTileCornerStylesJson(snapshot)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_CORNER_STYLES, serialized)
            .putString(getStyleKey(KEY_TILE_CORNER_STYLES), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetAllTileCornerStyles(context: Context) {
        _tileCornerStyles.value = emptyMap()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_CORNER_STYLES, "{}")
            .putString(getStyleKey(KEY_TILE_CORNER_STYLES), "{}")
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileInsideStyle(context: Context, tileId: String, style: com.example.model.TileInsideStyle?) {
        val updated = _tileInsideStyles.value.toMutableMap()
        if (style == null || style.isDefault) {
            updated.remove(tileId)
        } else {
            updated[tileId] = style.copy(
                iconBgCornerDp = style.iconBgCornerDp?.coerceIn(0f, 28f),
                iconBgShapeId = style.iconBgShapeId?.takeIf { it.isNotBlank() },
                iconSizeDp = style.iconSizeDp?.coerceIn(
                    com.example.model.TileInsideStyle.MIN_ICON_SIZE_DP,
                    com.example.model.TileInsideStyle.MAX_ICON_SIZE_DP
                ),
                labelSizeSp = style.labelSizeSp?.coerceIn(
                    com.example.model.TileInsideStyle.MIN_LABEL_SIZE_SP,
                    com.example.model.TileInsideStyle.MAX_LABEL_SIZE_SP
                ),
                iconOffsetPaddingDp = style.iconOffsetPaddingDp?.coerceIn(
                    com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP,
                    com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP
                ),
                labelOffsetPaddingDp = style.labelOffsetPaddingDp?.coerceIn(
                    com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP,
                    com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP
                )
            )
        }
        val snapshot = updated.toMap()
        _tileInsideStyles.value = snapshot
        val serialized = serializeTileInsideStylesJson(snapshot)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_INSIDE_STYLES, serialized)
            .putString(getStyleKey(KEY_TILE_INSIDE_STYLES), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetAllTileInsideStyles(context: Context) {
        _tileInsideStyles.value = emptyMap()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_INSIDE_STYLES, "{}")
            .putString(getStyleKey(KEY_TILE_INSIDE_STYLES), "{}")
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    /**
     * Resets all per-tile styling, shape, corner, inside-layout, span, position, and
     * tile-specific appearance options for [tileId] back to their defaults.
     */
    fun resetTileStylingOptions(context: Context, tileId: String) {
        val trimmedId = tileId.trim()
        if (trimmedId.isEmpty()) return

        setTileCustomShapeId(context, trimmedId, null)
        setLargeTileCustomStyle(context, trimmedId, null)
        setTileCornerStyle(context, trimmedId, null)
        setTileInsideStyle(context, trimmedId, null)
        setTileCellSpan(context, trimmedId, 1, 1)

        if (_advancedTilePositions.value.containsKey(trimmedId)) {
            setAdvancedTilePositions(context, _advancedTilePositions.value - trimmedId)
        }

        when (trimmedId) {
            "comp_brightness", "complication_brightness" -> {
                setBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.MATERIAL_3)
            }
            "comp_volume", "complication_volume" -> {
                setVolumeTileSliderStyle(context, BrightnessTileSliderStyle.MATERIAL_3)
                setVolume2x2Variant(context, Volume2x2Variant.SLIDER_STEPPER)
            }
            "comp_media_progress", "complication_media_progress", "comp_media" -> {
                setMedia4x1Config(context, Media4x1Config())
            }
            "comp_battery", "complication_battery" -> {
                setBatteryComplicationCornerDp(context, DEFAULT_BATTERY_COMPLICATION_CORNER_DP)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Separate QQS Per-Tile / Widget / Complication Styling Setters & Resetters
    // -------------------------------------------------------------------------

    fun setQqsLargeTileCustomStyle(context: Context, tileId: String, style: LargeTileCustomStyle?) {
        val updated = _qqsLargeTileStyles.value.toMutableMap()
        if (style == null || style.isDefault) {
            updated.remove(tileId)
        } else {
            updated[tileId] = style
        }
        val snapshot = updated.toMap()
        _qqsLargeTileStyles.value = snapshot
        val serialized = serializeLargeTileStylesJson(snapshot)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_LARGE_TILE_STYLES, serialized)
            .putString(getStyleKey(KEY_QQS_LARGE_TILE_STYLES), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsTileCustomActiveShapeId(context: Context, tileId: String, shapeId: String?) {
        val updated = _qqsTileCustomShapes.value.toMutableMap()
        val trimmed = shapeId?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            updated.remove(tileId)
        } else {
            updated[tileId] = trimmed
        }
        val snapshot = updated.toMap()
        _qqsTileCustomShapes.value = snapshot
        val serialized = serializeTileCustomShapesJson(snapshot)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_TILE_CUSTOM_SHAPES, serialized)
            .putString(getStyleKey(KEY_QQS_TILE_CUSTOM_SHAPES), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsTileCustomInactiveShapeId(context: Context, tileId: String, shapeId: String?) {
        val updated = _qqsTileCustomInactiveShapes.value.toMutableMap()
        val trimmed = shapeId?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            updated.remove(tileId)
        } else {
            updated[tileId] = trimmed
        }
        val snapshot = updated.toMap()
        _qqsTileCustomInactiveShapes.value = snapshot
        val serialized = serializeTileCustomShapesJson(snapshot)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES, serialized)
            .putString(getStyleKey(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsTileCustomShapeId(context: Context, tileId: String, shapeId: String?) {
        setQqsTileCustomActiveShapeId(context, tileId, shapeId)
        setQqsTileCustomInactiveShapeId(context, tileId, shapeId)
    }

    fun setQqsTileCornerStyle(context: Context, tileId: String, style: com.example.model.TileCornerStyle?) {
        val updated = _qqsTileCornerStyles.value.toMutableMap()
        if (style == null || style.isDefault) {
            updated.remove(tileId)
        } else {
            updated[tileId] = style.copy(
                activeCornerDp = style.activeCornerDp.coerceIn(0f, MAX_TILE_CORNER_DP),
                inactiveCornerDp = style.inactiveCornerDp.coerceIn(0f, MAX_TILE_CORNER_DP)
            )
        }
        val snapshot = updated.toMap()
        _qqsTileCornerStyles.value = snapshot
        val serialized = serializeTileCornerStylesJson(snapshot)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_TILE_CORNER_STYLES, serialized)
            .putString(getStyleKey(KEY_QQS_TILE_CORNER_STYLES), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqsTileInsideStyle(context: Context, tileId: String, style: com.example.model.TileInsideStyle?) {
        val updated = _qqsTileInsideStyles.value.toMutableMap()
        if (style == null || style.isDefault) {
            updated.remove(tileId)
        } else {
            updated[tileId] = style.copy(
                iconBgCornerDp = style.iconBgCornerDp?.coerceIn(0f, 28f),
                iconBgShapeId = style.iconBgShapeId?.takeIf { it.isNotBlank() },
                iconSizeDp = style.iconSizeDp?.coerceIn(
                    com.example.model.TileInsideStyle.MIN_ICON_SIZE_DP,
                    com.example.model.TileInsideStyle.MAX_ICON_SIZE_DP
                ),
                labelSizeSp = style.labelSizeSp?.coerceIn(
                    com.example.model.TileInsideStyle.MIN_LABEL_SIZE_SP,
                    com.example.model.TileInsideStyle.MAX_LABEL_SIZE_SP
                ),
                iconOffsetPaddingDp = style.iconOffsetPaddingDp?.coerceIn(
                    com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP,
                    com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP
                ),
                labelOffsetPaddingDp = style.labelOffsetPaddingDp?.coerceIn(
                    com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP,
                    com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP
                )
            )
        }
        val snapshot = updated.toMap()
        _qqsTileInsideStyles.value = snapshot
        val serialized = serializeTileInsideStylesJson(snapshot)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_TILE_INSIDE_STYLES, serialized)
            .putString(getStyleKey(KEY_QQS_TILE_INSIDE_STYLES), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetAllQqsTileStyles(context: Context) {
        _qqsLargeTileStyles.value = emptyMap()
        _qqsTileCustomShapes.value = emptyMap()
        _qqsTileCustomInactiveShapes.value = emptyMap()
        _qqsTileCornerStyles.value = emptyMap()
        _qqsTileInsideStyles.value = emptyMap()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_LARGE_TILE_STYLES, "{}")
            .putString(getStyleKey(KEY_QQS_LARGE_TILE_STYLES), "{}")
            .putString(KEY_QQS_TILE_CUSTOM_SHAPES, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_CUSTOM_SHAPES), "{}")
            .putString(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES), "{}")
            .putString(KEY_QQS_TILE_CORNER_STYLES, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_CORNER_STYLES), "{}")
            .putString(KEY_QQS_TILE_INSIDE_STYLES, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_INSIDE_STYLES), "{}")
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetAllQqsTileCustomShapes(context: Context) {
        _qqsTileCustomShapes.value = emptyMap()
        _qqsTileCustomInactiveShapes.value = emptyMap()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_TILE_CUSTOM_SHAPES, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_CUSTOM_SHAPES), "{}")
            .putString(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES), "{}")
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetAllQqsTileCornerStyles(context: Context) {
        _qqsTileCornerStyles.value = emptyMap()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_TILE_CORNER_STYLES, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_CORNER_STYLES), "{}")
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetAllQqsLargeTileStyles(context: Context) {
        _qqsLargeTileStyles.value = emptyMap()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_LARGE_TILE_STYLES, "{}")
            .putString(getStyleKey(KEY_QQS_LARGE_TILE_STYLES), "{}")
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetAllQqsTileInsideStyles(context: Context) {
        _qqsTileInsideStyles.value = emptyMap()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_TILE_INSIDE_STYLES, "{}")
            .putString(getStyleKey(KEY_QQS_TILE_INSIDE_STYLES), "{}")
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    /**
     * Resets QQS-only per-tile styling, shape, corner, inside-layout, span, and position for [tileId]
     * without affecting Full QS styling.
     */
    fun resetQqsTileStylingOptions(context: Context, tileId: String) {
        val trimmedId = tileId.trim()
        if (trimmedId.isEmpty()) return

        setQqsTileCustomShapeId(context, trimmedId, null)
        setQqsLargeTileCustomStyle(context, trimmedId, null)
        setQqsTileCornerStyle(context, trimmedId, null)
        setQqsTileInsideStyle(context, trimmedId, null)
        setQqsTileCellSpan(context, trimmedId, 1, 1)

        if (_qqsAdvancedTilePositions.value.containsKey(trimmedId)) {
            setQqsAdvancedTilePositions(context, _qqsAdvancedTilePositions.value - trimmedId)
        }

        when (trimmedId) {
            "comp_brightness", "complication_brightness" ->
                setQqsBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.MATERIAL_3)
            "comp_volume", "complication_volume" -> {
                setQqsVolumeTileSliderStyle(context, BrightnessTileSliderStyle.MATERIAL_3)
                setQqsVolume2x2Variant(context, Volume2x2Variant.SLIDER_STEPPER)
            }
            "comp_media_progress", "complication_media_progress", "comp_media" ->
                setQqsMedia4x1Config(context, Media4x1Config())
            "comp_battery", "complication_battery" ->
                setQqsBatteryComplicationCornerDp(context, DEFAULT_BATTERY_COMPLICATION_CORNER_DP)
        }
    }

    /**
     * Migrates all Portrait QQS references (custom tile list, spans, positions, layer orders, and
     * per-tile styling maps) from [oldId] to [newId] without modifying Portrait QS or Landscape QQS.
     */
    fun migrateQqsTileIdReferences(context: Context, oldId: String, newId: String) {
        val from = oldId.trim()
        val to = newId.trim()
        if (from.isEmpty() || to.isEmpty() || from == to) return

        val curIds = _qqsCustomTileIds.value
        if (from in curIds) {
            val nextIds = curIds.map { if (it == from) to else it }.distinct()
            setQqsCustomTileIds(
                context,
                nextIds,
                markCustomEnabled = _qqsCustomLayoutEnabled.value || nextIds.isNotEmpty()
            )
        }
        val curSpans = _qqsTileCellSpans.value
        if (curSpans.containsKey(from)) {
            val nextSpans = curSpans.toMutableMap().apply {
                remove(from)?.let { put(to, it) }
            }
            setQqsTileCellSpansBatch(context, nextSpans)
        }
        val curPositions = _qqsAdvancedTilePositions.value
        if (curPositions.containsKey(from)) {
            val nextPositions = curPositions.toMutableMap().apply {
                remove(from)?.let { put(to, it) }
            }
            setQqsAdvancedTilePositions(context, nextPositions)
        }
        val curLayers = _qqsPageLayerOrders.value
        if (curLayers.values.any { from in it }) {
            val nextLayers = curLayers.mapValues { (_, list) ->
                list.map { if (it == from) to else it }.distinct()
            }
            setQqsPageLayerOrders(context, nextLayers)
        }
        val activeShapes = _qqsTileCustomShapes.value
        val inactiveShapes = _qqsTileCustomInactiveShapes.value
        val cornerStyles = _qqsTileCornerStyles.value
        val largeStyles = _qqsLargeTileStyles.value
        val insideStyles = _qqsTileInsideStyles.value
        if (activeShapes.containsKey(from) ||
            inactiveShapes.containsKey(from) ||
            cornerStyles.containsKey(from) ||
            largeStyles.containsKey(from) ||
            insideStyles.containsKey(from)
        ) {
            setAllQqsPerTileStyleSections(
                context = context,
                activeShapes = activeShapes.toMutableMap().apply { remove(from)?.let { put(to, it) } },
                inactiveShapes = inactiveShapes.toMutableMap().apply { remove(from)?.let { put(to, it) } },
                cornerStyles = cornerStyles.toMutableMap().apply { remove(from)?.let { put(to, it) } },
                largeStyles = largeStyles.toMutableMap().apply { remove(from)?.let { put(to, it) } },
                insideStyles = insideStyles.toMutableMap().apply { remove(from)?.let { put(to, it) } }
            )
        }
    }

    fun setTileInsideIconPosition(context: Context, position: TileInsideIconPosition) {
        _tileInsideIconPosition.value = position
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_INSIDE_ICON_POSITION, position.id)
            .putString(getStyleKey(KEY_TILE_INSIDE_ICON_POSITION), position.id)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileIconBgEnabled(context: Context, enabled: Boolean) {
        _tileIconBgEnabled.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_TILE_ICON_BG_ENABLED, enabled)
            .putBoolean(getStyleKey(KEY_TILE_ICON_BG_ENABLED), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileIconBgUseRounded(context: Context, useRounded: Boolean) {
        _tileIconBgUseRounded.value = useRounded
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_TILE_ICON_BG_USE_ROUNDED, useRounded)
            .putBoolean(getStyleKey(KEY_TILE_ICON_BG_USE_ROUNDED), useRounded)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileIconBgCornerDp(context: Context, cornerDp: Float) {
        val clamped = cornerDp.coerceIn(0f, 28f)
        _tileIconBgCornerDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_TILE_ICON_BG_CORNER_DP, clamped)
            .putFloat(getStyleKey(KEY_TILE_ICON_BG_CORNER_DP), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileIconBgShapeId(context: Context, shapeId: String) {
        val clean = shapeId.trim().ifBlank { "circle" }
        _tileIconBgShapeId.value = clean
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_ICON_BG_SHAPE_ID, clean)
            .putString(getStyleKey(KEY_TILE_ICON_BG_SHAPE_ID), clean)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileIconBgStyle(context: Context, style: TileIconBgStyle) {
        _tileIconBgStyle.value = style
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_ICON_BG_STYLE, style.id)
            .putString(getStyleKey(KEY_TILE_ICON_BG_STYLE), style.id)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileLabelsInside(context: Context, inside: Boolean) {
        _tileLabelsInside.value = inside
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_TILE_LABELS_INSIDE, inside)
            .putBoolean(getStyleKey(KEY_TILE_LABELS_INSIDE), inside)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setHideTileSubtitles(context: Context, hide: Boolean) {
        _hideTileSubtitles.value = hide
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_HIDE_TILE_SUBTITLES, hide)
            .putBoolean(getStyleKey(KEY_HIDE_TILE_SUBTITLES), hide)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileSubtitlesInside(context: Context, inside: Boolean) {
        _tileSubtitlesInside.value = inside
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_TILE_SUBTITLES_INSIDE, inside)
            .putBoolean(getStyleKey(KEY_TILE_SUBTITLES_INSIDE), inside)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileInsideLabelPosition(context: Context, position: TileInsideLabelPosition) {
        _tileInsideLabelPosition.value = position
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TILE_INSIDE_LABEL_POSITION, position.id)
            .putString(getStyleKey(KEY_TILE_INSIDE_LABEL_POSITION), position.id)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileInsideIconSizeDp(context: Context, sizeDp: Float) {
        val clamped = sizeDp.coerceIn(
            com.example.model.TileInsideStyle.MIN_ICON_SIZE_DP,
            com.example.model.TileInsideStyle.MAX_ICON_SIZE_DP
        )
        _tileInsideIconSizeDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_TILE_INSIDE_ICON_SIZE_DP, clamped)
            .putFloat(getStyleKey(KEY_TILE_INSIDE_ICON_SIZE_DP), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileInsideLabelSizeSp(context: Context, sizeSp: Float) {
        val clamped = sizeSp.coerceIn(
            com.example.model.TileInsideStyle.MIN_LABEL_SIZE_SP,
            com.example.model.TileInsideStyle.MAX_LABEL_SIZE_SP
        )
        _tileInsideLabelSizeSp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_TILE_INSIDE_LABEL_SIZE_SP, clamped)
            .putFloat(getStyleKey(KEY_TILE_INSIDE_LABEL_SIZE_SP), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileInsideIconOffsetPaddingDp(context: Context, paddingDp: Float) {
        val clamped = paddingDp.coerceIn(
            com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP,
            com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP
        )
        _tileInsideIconOffsetPaddingDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_TILE_INSIDE_ICON_OFFSET_PADDING_DP, clamped)
            .putFloat(getStyleKey(KEY_TILE_INSIDE_ICON_OFFSET_PADDING_DP), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileInsideLabelOffsetPaddingDp(context: Context, paddingDp: Float) {
        val clamped = paddingDp.coerceIn(
            com.example.model.TileInsideStyle.MIN_OFFSET_PADDING_DP,
            com.example.model.TileInsideStyle.MAX_OFFSET_PADDING_DP
        )
        _tileInsideLabelOffsetPaddingDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_TILE_INSIDE_LABEL_OFFSET_PADDING_DP, clamped)
            .putFloat(getStyleKey(KEY_TILE_INSIDE_LABEL_OFFSET_PADDING_DP), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setAdvancedTileSpacingDp(context: Context, spacingDp: Float) {
        val clamped = spacingDp.coerceIn(MIN_ADVANCED_TILE_SPACING_DP, MAX_ADVANCED_TILE_SPACING_DP)
        _advancedTileSpacingDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_ADVANCED_TILE_SPACING_DP, clamped)
            .putFloat(getStyleKey(KEY_ADVANCED_TILE_SPACING_DP), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setAdvancedTileHeightDp(context: Context, heightDp: Float) {
        val resolved = if (heightDp <= 0.5f) {
            AUTO_ADVANCED_TILE_HEIGHT_DP
        } else {
            heightDp.coerceIn(MIN_ADVANCED_TILE_HEIGHT_DP, MAX_ADVANCED_TILE_HEIGHT_DP)
        }
        _advancedTileHeightDp.value = resolved
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_ADVANCED_TILE_HEIGHT_DP, resolved)
            .putFloat(getStyleKey(KEY_ADVANCED_TILE_HEIGHT_DP), resolved)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setAdvancedAdditionalRows(context: Context, additionalRows: Int) {
        val clamped = additionalRows.coerceIn(MIN_ADVANCED_ADDITIONAL_ROWS, MAX_ADVANCED_ADDITIONAL_ROWS)
        _advancedAdditionalRows.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_ADVANCED_ADDITIONAL_ROWS, clamped)
            .putInt(getStyleKey(KEY_ADVANCED_ADDITIONAL_ROWS), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setAdvancedSeparateRowHeight(context: Context, enabled: Boolean) {
        _advancedSeparateRowHeight.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ADVANCED_SEPARATE_ROW_HEIGHT, enabled)
            .putBoolean(getStyleKey(KEY_ADVANCED_SEPARATE_ROW_HEIGHT), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setAdvancedRowHeightDp(context: Context, pageIndex: Int, rowIndex: Int, heightDp: Float) {
        if (pageIndex < 0 || rowIndex < 0) return
        setAdvancedRowHeightsDp(context, pageIndex, listOf(rowIndex), heightDp)
    }

    fun setAdvancedRowHeightsDp(
        context: Context,
        pageIndex: Int,
        rowIndices: Collection<Int>,
        heightDp: Float
    ) {
        if (pageIndex < 0 || rowIndices.isEmpty()) return
        val validRows = rowIndices.filter { it >= 0 }.distinct()
        if (validRows.isEmpty()) return
        val updated = _advancedPageRowHeights.value.toMutableMap().apply {
            for (rowIndex in validRows) {
                val key = advancedRowHeightKey(pageIndex, rowIndex)
                if (heightDp <= 0.5f) {
                    remove(key)
                } else {
                    this[key] = heightDp.coerceIn(MIN_ADVANCED_TILE_HEIGHT_DP, MAX_ADVANCED_TILE_HEIGHT_DP)
                }
            }
        }
        _advancedPageRowHeights.value = updated
        val serialized = serializeAdvancedPageRowHeightsJson(updated)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ADVANCED_PAGE_ROW_HEIGHTS, serialized)
            .putString(getStyleKey(KEY_ADVANCED_PAGE_ROW_HEIGHTS), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetAdvancedPageRowHeights(context: Context) {
        _advancedPageRowHeights.value = emptyMap()
        val serialized = serializeAdvancedPageRowHeightsJson(emptyMap())
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ADVANCED_PAGE_ROW_HEIGHTS, serialized)
            .putString(getStyleKey(KEY_ADVANCED_PAGE_ROW_HEIGHTS), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setAdvancedPageLayerOrders(context: Context, orders: Map<Int, List<String>>) {
        val cleaned = orders.entries
            .filter { it.key >= 0 && it.value.isNotEmpty() }
            .associate { (k, v) -> k to v.map { it.trim() }.filter { it.isNotEmpty() }.distinct() }
            .filterValues { it.isNotEmpty() }
        _advancedPageLayerOrders.value = cleaned
        val serialized = serializePageLayerOrdersJson(cleaned)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ADVANCED_PAGE_LAYER_ORDERS, serialized)
            .putString(getStyleKey(KEY_ADVANCED_PAGE_LAYER_ORDERS), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetAdvancedPageLayerOrders(context: Context) {
        setAdvancedPageLayerOrders(context, emptyMap())
    }

    fun setAdvancedAllowOverlapEditing(context: Context, enabled: Boolean) {
        _advancedAllowOverlapEditing.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ADVANCED_ALLOW_OVERLAP_EDITING, enabled)
            .putBoolean(getStyleKey(KEY_ADVANCED_ALLOW_OVERLAP_EDITING), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setAdvancedTilePositions(context: Context, positions: Map<String, com.example.model.TileGridPosition>) {
        val cleaned = positions.mapValues { (_, pos) ->
            com.example.model.TileGridPosition(
                pageIndex = pos.pageIndex.coerceAtLeast(0),
                col = pos.col.coerceAtLeast(0),
                row = pos.row.coerceAtLeast(0)
            )
        }
        _advancedTilePositions.value = cleaned
        val serialized = serializeAdvancedTilePositionsJson(cleaned)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ADVANCED_TILE_POSITIONS, serialized)
            .putString(getStyleKey(KEY_ADVANCED_TILE_POSITIONS), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetAdvancedTilePositions(context: Context) {
        _advancedTilePositions.value = emptyMap()
        val serialized = serializeAdvancedTilePositionsJson(emptyMap())
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ADVANCED_TILE_POSITIONS, serialized)
            .putString(getStyleKey(KEY_ADVANCED_TILE_POSITIONS), serialized)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    /**
     * Resets all Advanced Tile Editor layout settings (cell spans, custom positions,
     * per-row heights, separate row heights, tile height/spacing, additional rows, and
     * free-placement overlap mode) back to their defaults while keeping tile styling intact.
     */
    fun resetAdvancedTileLayout(context: Context) {
        resetAllTileCellSpans(context)
        resetAdvancedTilePositions(context)
        resetAdvancedPageRowHeights(context)
        resetAdvancedPageLayerOrders(context)
        setAdvancedSeparateRowHeight(context, false)
        setAdvancedTileHeightDp(context, AUTO_ADVANCED_TILE_HEIGHT_DP)
        setAdvancedTileSpacingDp(context, DEFAULT_ADVANCED_TILE_SPACING_DP)
        setAdvancedAdditionalRows(context, DEFAULT_ADVANCED_ADDITIONAL_ROWS)
        setAdvancedAllowOverlapEditing(context, false)
    }

    /**
     * Resets all Portrait QS global and per-tile settings (shapes, corners, styles, inside
     * options, widget appearance) and Portrait QS complication settings back to defaults
     * without affecting Portrait QQS or Landscape QQS modes.
     */
    fun resetAllPortraitQsTileAndComplicationSettings(context: Context) {
        // Per-tile overrides
        resetAllTileCustomShapes(context)
        resetAllTileCornerStyles(context)
        resetAllLargeTileStyles(context)
        resetAllTileInsideStyles(context)

        // Global Portrait QS tile shape & corner settings
        setReplaceCustomXmlWithRoundedShape(context, false)
        setGlobalTileActiveCornerDp(context, 22.0f)
        setGlobalTileInactiveCornerDp(context, 22.0f)
        setEnabledTileShapeId(context, "circle")
        setDisabledTileShapeId(context, "circle")

        // Global Portrait QS tile & widget style settings
        setGlobalTileStyle(context, LargeTileCustomStyle())
        setTileOutlineEnabled(context, false)
        setTileOutlineThicknessDp(context, 2.0f)
        setShowQsTileGradient(context, false)
        setEnableTileTopRim(context, false)
        setAppWidgetRemoveBackground(context, false)
        setHideWidgetSubtitles(context, true)
        setAppWidgetContentPaddingDp(context, DEFAULT_APP_WIDGET_CONTENT_PADDING_DP)
        setAppWidgetWidthScale(context, DEFAULT_TILE_WIDTH_SCALE)

        // Global Portrait QS inside tile settings
        setTileInsideIconPosition(context, TileInsideIconPosition.CENTER)
        setTileIconBgEnabled(context, false)
        setTileIconBgUseRounded(context, true)
        setTileIconBgCornerDp(context, 12.0f)
        setTileIconBgShapeId(context, "circle")
        setTileIconBgStyle(context, TileIconBgStyle.SOFT_TINTED)
        setDisableLabelsInExpanded(context, false)
        setTileLabelsInside(context, false)
        setHideTileSubtitles(context, false)
        setTileSubtitlesInside(context, false)
        setTileInsideLabelPosition(context, TileInsideLabelPosition.BOTTOM_CENTER)
        setTileInsideIconSizeDp(context, com.example.model.TileInsideStyle.DEFAULT_ICON_SIZE_DP)
        setTileInsideLabelSizeSp(context, com.example.model.TileInsideStyle.DEFAULT_LABEL_SIZE_SP)
        setTileInsideIconOffsetPaddingDp(context, com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP)
        setTileInsideLabelOffsetPaddingDp(context, com.example.model.TileInsideStyle.DEFAULT_OFFSET_PADDING_DP)

        // Global Portrait QS complication settings
        setComplicationTileShapeId(context, "circle")
        setInactiveComplicationTileShapeId(context, "circle")
        setComplicationArcThicknessDp(context, 4.0f)
        setComplicationOutlineEnabled(context, false)
        setComplicationSublinePlacement(context, com.example.model.ComplicationSublinePlacement.INSIDE_RING)
        setComplicationWidthScale(context, DEFAULT_TILE_WIDTH_SCALE)
        setBrightnessTileSliderStyle(context, BrightnessTileSliderStyle.MATERIAL_3)
        setVolumeTileSliderStyle(context, BrightnessTileSliderStyle.MATERIAL_3)
        setVolume2x2Variant(context, Volume2x2Variant.SLIDER_STEPPER)
        setMedia4x1Config(context, Media4x1Config())
        setBatteryComplicationCornerDp(context, DEFAULT_BATTERY_COMPLICATION_CORNER_DP)
    }

    fun setBrightnessTileSliderStyle(context: Context, style: BrightnessTileSliderStyle) {
        _brightnessTileSliderStyle.value = style
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_BRIGHTNESS_TILE_SLIDER_STYLE, style.id)
            .putString(getStyleKey(KEY_BRIGHTNESS_TILE_SLIDER_STYLE), style.id)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setVolumeTileSliderStyle(context: Context, style: BrightnessTileSliderStyle) {
        _volumeTileSliderStyle.value = style
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_VOLUME_TILE_SLIDER_STYLE, style.id)
            .putString(getStyleKey(KEY_VOLUME_TILE_SLIDER_STYLE), style.id)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setVolume2x2Variant(context: Context, variant: Volume2x2Variant) {
        _volume2x2Variant.value = variant
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_VOLUME_2X2_VARIANT, variant.id)
            .putString(getStyleKey(KEY_VOLUME_2X2_VARIANT), variant.id)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setMedia4x1Config(context: Context, config: Media4x1Config) {
        _media4x1Config.value = config
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_MEDIA_4X1_HIDE_ARTWORK, config.hideArtwork)
            .putBoolean(KEY_MEDIA_4X1_SHOW_PREV, config.showPrevButton)
            .putBoolean(KEY_MEDIA_4X1_SHOW_PLAY_PAUSE, config.showPlayPauseButton)
            .putBoolean(KEY_MEDIA_4X1_SHOW_NEXT, config.showNextButton)
            .putBoolean(getStyleKey(KEY_MEDIA_4X1_HIDE_ARTWORK), config.hideArtwork)
            .putBoolean(getStyleKey(KEY_MEDIA_4X1_SHOW_PREV), config.showPrevButton)
            .putBoolean(getStyleKey(KEY_MEDIA_4X1_SHOW_PLAY_PAUSE), config.showPlayPauseButton)
            .putBoolean(getStyleKey(KEY_MEDIA_4X1_SHOW_NEXT), config.showNextButton)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setBatteryComplicationCornerDp(context: Context, cornerDp: Float) {
        val clamped = cornerDp.coerceIn(0f, 20f)
        _batteryComplicationCornerDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_BATTERY_COMPLICATION_CORNER_DP, clamped)
            .putFloat(getStyleKey(KEY_BATTERY_COMPLICATION_CORNER_DP), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setEnableQqsComplicationsRow(context: Context, enable: Boolean) {
        _enableQqsComplicationsRow.value = enable
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLE_QQS_COMPLICATIONS_ROW, enable)
            .putBoolean(getStyleKey(KEY_ENABLE_QQS_COMPLICATIONS_ROW), enable)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqs2x1ComplicationIds(context: Context, ids: List<String>) {
        val sanitized = ids.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            .ifEmpty { DEFAULT_QQS_2X1_COMPLICATION_IDS }
        _qqs2x1ComplicationIds.value = sanitized
        val joined = sanitized.joinToString(",")
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_QQS_2X1_COMPLICATION_IDS, joined)
            .putString(getStyleKey(KEY_QQS_2X1_COMPLICATION_IDS), joined)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqs2x1HorizontalLine(context: Context, enabled: Boolean) {
        _qqs2x1HorizontalLine.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_QQS_2X1_HORIZONTAL_LINE, enabled)
            .putBoolean(getStyleKey(KEY_QQS_2X1_HORIZONTAL_LINE), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    data class Qqs2x1ProgressDisplayMode(
        val showPerimeterBar: Boolean,
        val showHorizontalLine: Boolean,
        val showIconArc: Boolean
    )

    fun resolveQqs2x1ProgressDisplayMode(
        useHorizontalLine: Boolean,
        usePerimeterProgress: Boolean
    ): Qqs2x1ProgressDisplayMode {
        return when {
            usePerimeterProgress -> Qqs2x1ProgressDisplayMode(
                showPerimeterBar = true,
                showHorizontalLine = false,
                showIconArc = false
            )
            useHorizontalLine -> Qqs2x1ProgressDisplayMode(
                showPerimeterBar = false,
                showHorizontalLine = true,
                showIconArc = false
            )
            else -> Qqs2x1ProgressDisplayMode(
                showPerimeterBar = false,
                showHorizontalLine = false,
                showIconArc = true
            )
        }
    }

    fun setQqs2x1PerimeterProgress(context: Context, enabled: Boolean) {
        _qqs2x1PerimeterProgress.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_QQS_2X1_PERIMETER_PROGRESS, enabled)
            .putBoolean(getStyleKey(KEY_QQS_2X1_PERIMETER_PROGRESS), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqs2x1ActiveCornerDp(context: Context, cornerDp: Float) {
        val clamped = cornerDp.coerceIn(0.0f, 40.0f)
        _qqs2x1ActiveCornerDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_QQS_2X1_ACTIVE_CORNER_DP, clamped)
            .putFloat(getStyleKey(KEY_QQS_2X1_ACTIVE_CORNER_DP), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqs2x1InactiveCornerDp(context: Context, cornerDp: Float) {
        val clamped = cornerDp.coerceIn(0.0f, 40.0f)
        _qqs2x1InactiveCornerDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_QQS_2X1_INACTIVE_CORNER_DP, clamped)
            .putFloat(getStyleKey(KEY_QQS_2X1_INACTIVE_CORNER_DP), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQqs2x1TileHeightDp(context: Context, heightDp: Int) {
        val clamped = heightDp.coerceIn(40, 84)
        _qqs2x1TileHeightDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_QQS_2X1_TILE_HEIGHT_DP, clamped)
            .putInt(getStyleKey(KEY_QQS_2X1_TILE_HEIGHT_DP), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun toggleQqs2x1ComplicationId(context: Context, id: String) {
        val current = _qqs2x1ComplicationIds.value.toMutableList()
        if (current.contains(id)) {
            if (current.size > 1) {
                current.remove(id)
            }
        } else {
            current.add(id)
        }
        setQqs2x1ComplicationIds(context, current)
    }

    fun moveQqs2x1ComplicationId(context: Context, fromIndex: Int, toIndex: Int) {
        val current = _qqs2x1ComplicationIds.value.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        setQqs2x1ComplicationIds(context, current)
    }

    fun insertQqs2x1ComplicationId(context: Context, id: String, targetIndex: Int? = null) {
        val cleanId = id.trim()
        if (cleanId.isEmpty()) return
        val current = _qqs2x1ComplicationIds.value.toMutableList()
        val existingIdx = current.indexOf(cleanId)
        if (existingIdx != -1) {
            if (targetIndex != null && targetIndex in current.indices && existingIdx != targetIndex) {
                current.removeAt(existingIdx)
                current.add(targetIndex.coerceIn(0, current.size), cleanId)
            }
        } else {
            val insertIdx = targetIndex?.coerceIn(0, current.size) ?: current.size
            current.add(insertIdx, cleanId)
        }
        setQqs2x1ComplicationIds(context, current)
    }

    fun removeQqs2x1ComplicationId(context: Context, id: String) {
        val current = _qqs2x1ComplicationIds.value.toMutableList()
        if (current.contains(id) && current.size > 1) {
            current.remove(id)
            setQqs2x1ComplicationIds(context, current)
        }
    }

    fun setEnablePanelShadows(context: Context, enable: Boolean) {
        _enablePanelShadows.value = enable
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLE_PANEL_SHADOWS, enable)
            .putBoolean(getStyleKey(KEY_ENABLE_PANEL_SHADOWS), enable)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setEnablePanelTopRim(context: Context, enable: Boolean) {
        _enablePanelTopRim.value = enable
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLE_PANEL_TOP_RIM, enable)
            .putBoolean(getStyleKey(KEY_ENABLE_PANEL_TOP_RIM), enable)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setEnableTileTopRim(context: Context, enable: Boolean) {
        _enableTileTopRim.value = enable
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLE_TILE_TOP_RIM, enable)
            .putBoolean(getStyleKey(KEY_ENABLE_TILE_TOP_RIM), enable)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTopRimAlpha(context: Context, alpha: Float) {
        val clamped = alpha.coerceIn(0.05f, 0.30f)
        _topRimAlpha.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_TOP_RIM_ALPHA, clamped)
            .putFloat(getStyleKey(KEY_TOP_RIM_ALPHA), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setEnablePanelBottomAccentLine(context: Context, enable: Boolean) {
        _enablePanelBottomAccentLine.value = enable
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLE_PANEL_BOTTOM_ACCENT_LINE, enable)
            .putBoolean(getStyleKey(KEY_ENABLE_PANEL_BOTTOM_ACCENT_LINE), enable)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setPanelBottomAccentThickness(context: Context, thickness: Float) {
        val clamped = thickness.coerceIn(1.0f, 14.0f)
        _panelBottomAccentThickness.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_PANEL_BOTTOM_ACCENT_THICKNESS, clamped)
            .putFloat(getStyleKey(KEY_PANEL_BOTTOM_ACCENT_THICKNESS), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setPanelBottomAccentLength(context: Context, lengthFraction: Float) {
        val clamped = lengthFraction.coerceIn(0.20f, 1.0f)
        _panelBottomAccentLength.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_PANEL_BOTTOM_ACCENT_LENGTH, clamped)
            .putFloat(getStyleKey(KEY_PANEL_BOTTOM_ACCENT_LENGTH), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setPanelBottomAccentSideExt(context: Context, sideExtDp: Float) {
        val clamped = sideExtDp.coerceIn(0.0f, 32.0f)
        _panelBottomAccentSideExt.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_PANEL_BOTTOM_ACCENT_SIDE_EXT, clamped)
            .putFloat(getStyleKey(KEY_PANEL_BOTTOM_ACCENT_SIDE_EXT), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setPanelBottomAccentEndTaper(context: Context, taperFraction: Float) {
        val clamped = taperFraction.coerceIn(0.0f, 1.0f)
        _panelBottomAccentEndTaper.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_PANEL_BOTTOM_ACCENT_END_TAPER, clamped)
            .putFloat(getStyleKey(KEY_PANEL_BOTTOM_ACCENT_END_TAPER), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setPanelBottomAccentAlpha(context: Context, alpha: Float) {
        val clamped = alpha.coerceIn(0.10f, 1.0f)
        _panelBottomAccentAlpha.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_PANEL_BOTTOM_ACCENT_ALPHA, clamped)
            .putFloat(getStyleKey(KEY_PANEL_BOTTOM_ACCENT_ALPHA), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setPanelShadowElevation(context: Context, elevation: Float) {
        _panelShadowElevation.value = elevation
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_PANEL_SHADOW_ELEVATION, elevation)
            .putFloat(getStyleKey(KEY_PANEL_SHADOW_ELEVATION), elevation)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setPanelShadowOffsetY(context: Context, offset: Float) {
        _panelShadowOffsetY.value = offset
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_PANEL_SHADOW_OFFSET_Y, offset)
            .putFloat(getStyleKey(KEY_PANEL_SHADOW_OFFSET_Y), offset)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setPanelShadowAlpha(context: Context, alpha: Float) {
        _panelShadowAlpha.value = alpha
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_PANEL_SHADOW_ALPHA, alpha)
            .putFloat(getStyleKey(KEY_PANEL_SHADOW_ALPHA), alpha)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetPanelShadowParams(context: Context) {
        _panelShadowElevation.value = 8f
        _panelShadowOffsetY.value = 0f
        _panelShadowAlpha.value = 0.35f
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_PANEL_SHADOW_ELEVATION, 8f)
            .putFloat(KEY_PANEL_SHADOW_OFFSET_Y, 0f)
            .putFloat(KEY_PANEL_SHADOW_ALPHA, 0.35f)
            .putFloat(getStyleKey(KEY_PANEL_SHADOW_ELEVATION), 8f)
            .putFloat(getStyleKey(KEY_PANEL_SHADOW_OFFSET_Y), 0f)
            .putFloat(getStyleKey(KEY_PANEL_SHADOW_ALPHA), 0.35f)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setUseClearAllFab(context: Context, use: Boolean) {
        _useClearAllFab.value = use
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_USE_CLEAR_ALL_FAB, use)
            .putBoolean(getStyleKey(KEY_USE_CLEAR_ALL_FAB), use)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setClearAllFabPosition(context: Context, pos: ClearAllFabPosition) {
        _clearAllFabPosition.value = pos
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_CLEAR_ALL_FAB_POSITION, pos.id)
            .putString(getStyleKey(KEY_CLEAR_ALL_FAB_POSITION), pos.id)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setClearAllFabShape(context: Context, shape: ClearAllFabShape) {
        _clearAllFabShape.value = shape
        _clearAllFabShapeId.value = shape.id
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_CLEAR_ALL_FAB_SHAPE, shape.id)
            .putString(KEY_CLEAR_ALL_FAB_SHAPE_ID, shape.id)
            .putString(getStyleKey(KEY_CLEAR_ALL_FAB_SHAPE), shape.id)
            .putString(getStyleKey(KEY_CLEAR_ALL_FAB_SHAPE_ID), shape.id)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setClearAllFabShapeId(context: Context, shapeId: String) {
        _clearAllFabShapeId.value = shapeId
        val shape = ClearAllFabShape.fromId(shapeId)
        _clearAllFabShape.value = shape
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_CLEAR_ALL_FAB_SHAPE_ID, shapeId)
            .putString(KEY_CLEAR_ALL_FAB_SHAPE, shapeId)
            .putString(getStyleKey(KEY_CLEAR_ALL_FAB_SHAPE_ID), shapeId)
            .putString(getStyleKey(KEY_CLEAR_ALL_FAB_SHAPE), shapeId)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setClearAllFabIcon(context: Context, icon: ClearAllFabIcon) {
        _clearAllFabIcon.value = icon
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_CLEAR_ALL_FAB_ICON, icon.id)
            .putString(getStyleKey(KEY_CLEAR_ALL_FAB_ICON), icon.id)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setClearAllFabOffsetX(context: Context, offset: Float) {
        _clearAllFabOffsetX.value = offset
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_CLEAR_ALL_FAB_OFFSET_X, offset)
            .putFloat(getStyleKey(KEY_CLEAR_ALL_FAB_OFFSET_X), offset)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setClearAllFabOffsetY(context: Context, offset: Float) {
        _clearAllFabOffsetY.value = offset
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_CLEAR_ALL_FAB_OFFSET_Y, offset)
            .putFloat(getStyleKey(KEY_CLEAR_ALL_FAB_OFFSET_Y), offset)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setClearAllFabSize(context: Context, size: Int) {
        _clearAllFabSize.value = size
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_CLEAR_ALL_FAB_SIZE, size)
            .putInt(getStyleKey(KEY_CLEAR_ALL_FAB_SIZE), size)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun resetClearAllFabOffsets(context: Context) {
        _clearAllFabOffsetX.value = 0f
        _clearAllFabOffsetY.value = 0f
        _clearAllFabSize.value = 64
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_CLEAR_ALL_FAB_OFFSET_X, 0f)
            .putFloat(KEY_CLEAR_ALL_FAB_OFFSET_Y, 0f)
            .putInt(KEY_CLEAR_ALL_FAB_SIZE, 64)
            .putFloat(getStyleKey(KEY_CLEAR_ALL_FAB_OFFSET_X), 0f)
            .putFloat(getStyleKey(KEY_CLEAR_ALL_FAB_OFFSET_Y), 0f)
            .putInt(getStyleKey(KEY_CLEAR_ALL_FAB_SIZE), 64)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setShowDateInQqsHeader(context: Context, enabled: Boolean) {
        val pos = if (enabled) DatePosition.NEXT_TO_TIME else DatePosition.BELOW_TIME
        setDatePosition(context, pos)
    }

    fun setEnabledTileShapeId(context: Context, shapeId: String) {
        _enabledTileShapeId.value = shapeId
        val shape = TileShape.fromId(shapeId)
        _enabledTileShape.value = shape
        _activeSquareShape.value = (shape == TileShape.SQUIRCLE || shape == TileShape.SQUARE)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ENABLED_TILE_SHAPE, shapeId)
            .putString(KEY_TILE_SHAPE, shapeId)
            .putBoolean(KEY_ACTIVE_SQUARE_SHAPE, shape == TileShape.SQUIRCLE || shape == TileShape.SQUARE)
            .putString(getStyleKey(KEY_ENABLED_TILE_SHAPE), shapeId)
            .putString(getStyleKey(KEY_TILE_SHAPE), shapeId)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setDisabledTileShapeId(context: Context, shapeId: String) {
        _disabledTileShapeId.value = shapeId
        val shape = TileShape.fromId(shapeId)
        _disabledTileShape.value = shape
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_DISABLED_TILE_SHAPE, shapeId)
            .putString(getStyleKey(KEY_DISABLED_TILE_SHAPE), shapeId)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setComplicationTileShapeId(context: Context, shapeId: String) {
        _complicationTileShapeId.value = shapeId
        val shape = TileShape.fromId(shapeId)
        _complicationTileShape.value = shape
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_COMPLICATION_TILE_SHAPE, shapeId)
            .putString(getStyleKey(KEY_COMPLICATION_TILE_SHAPE), shapeId)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setInactiveComplicationTileShapeId(context: Context, shapeId: String) {
        _inactiveComplicationTileShapeId.value = shapeId
        val shape = TileShape.fromId(shapeId)
        _inactiveComplicationTileShape.value = shape
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_INACTIVE_COMPLICATION_TILE_SHAPE, shapeId)
            .putString(getStyleKey(KEY_INACTIVE_COMPLICATION_TILE_SHAPE), shapeId)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setComplicationArcThicknessDp(context: Context, thicknessDp: Float) {
        val clamped = kotlin.math.round(thicknessDp.coerceIn(1.0f, 8.0f) * 10f) / 10f
        _complicationArcThicknessDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_COMPLICATION_ARC_THICKNESS, clamped)
            .putFloat(getStyleKey(KEY_COMPLICATION_ARC_THICKNESS), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setEnabledTileShape(context: Context, shape: TileShape) {
        setEnabledTileShapeId(context, shape.id)
    }

    fun setDisabledTileShape(context: Context, shape: TileShape) {
        setDisabledTileShapeId(context, shape.id)
    }

    fun setTileShape(context: Context, shape: TileShape) {
        setEnabledTileShape(context, shape)
    }

    fun setActiveSquareShape(context: Context, enabled: Boolean) {
        val shape = if (enabled) TileShape.SQUIRCLE else TileShape.CIRCLE
        setTileShape(context, shape)
    }

    fun setTileOutlineEnabled(context: Context, enabled: Boolean) {
        _tileOutlineEnabled.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_TILE_OUTLINE_ENABLED, enabled)
            .putBoolean(getStyleKey(KEY_TILE_OUTLINE_ENABLED), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setTileOutlineThicknessDp(context: Context, thicknessDp: Float) {
        val clamped = kotlin.math.round(thicknessDp.coerceIn(0.5f, 6.0f) * 10f) / 10f
        _tileOutlineThicknessDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_TILE_OUTLINE_THICKNESS, clamped)
            .putFloat(getStyleKey(KEY_TILE_OUTLINE_THICKNESS), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setComplicationOutlineEnabled(context: Context, enabled: Boolean) {
        _complicationOutlineEnabled.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_COMPLICATION_OUTLINE_ENABLED, enabled)
            .putBoolean(getStyleKey(KEY_COMPLICATION_OUTLINE_ENABLED), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setHideQqsDragHandle(context: Context, hide: Boolean) {
        _hideQqsDragHandle.value = hide
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_HIDE_QQS_DRAG_HANDLE, hide).apply()
    }

    fun setHideQqsTiles(context: Context, hide: Boolean) {
        _hideQqsTiles.value = hide
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_HIDE_QQS_TILES, hide).apply()
    }

    fun setHideQqsEmptyNotifLabels(context: Context, hide: Boolean) {
        _hideQqsEmptyNotifLabels.value = hide
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_HIDE_QQS_EMPTY_NOTIF_LABELS, hide).apply()
    }

    fun setShowCarrier(context: Context, show: Boolean) {
        _showCarrier.value = show
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SHOW_CARRIER, show)
            .putBoolean(getStyleKey(KEY_SHOW_CARRIER), show)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
        if (show && !_showCarrierDivider.value) {
            setShowCarrierDivider(context, true)
        }
    }

    fun setShowCarrierDivider(context: Context, show: Boolean) {
        _showCarrierDivider.value = show
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SHOW_CARRIER_DIVIDER, show)
            .putBoolean(getStyleKey(KEY_SHOW_CARRIER_DIVIDER), show)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setMoveCollapseToQqsFooter(context: Context, enabled: Boolean) {
        _moveCollapseToQqsFooter.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_MOVE_COLLAPSE_TO_QQS_FOOTER, enabled).apply()
    }

    fun setCarrierDividerAsLine(context: Context, asLine: Boolean) {
        _carrierDividerAsLine.value = asLine
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_CARRIER_DIVIDER_AS_LINE, asLine).apply()
    }

    fun setHideCarrierInExpanded(context: Context, hide: Boolean) {
        _hideCarrierInExpanded.value = hide
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_HIDE_CARRIER_IN_EXPANDED, hide)
            .putBoolean(getStyleKey(KEY_HIDE_CARRIER_IN_EXPANDED), hide)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setBrightnessAtBottom(context: Context, value: Boolean) {
        _brightnessAtBottom.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_BRIGHTNESS_AT_BOTTOM, value)
            .putBoolean(getStyleKey(KEY_BRIGHTNESS_AT_BOTTOM), value)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setBrightnessInQqs(context: Context, value: Boolean) {
        val effectiveValue = if (_isAndroidOreoStyle.value || _panelStyle.value == QsPanelStyle.ANDROID_OREO) false else value
        _brightnessInQqs.value = effectiveValue
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_BRIGHTNESS_IN_QQS, effectiveValue)
            .putBoolean(getStyleKey(KEY_BRIGHTNESS_IN_QQS), effectiveValue)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setHideBrightnessSlider(context: Context, value: Boolean) {
        _hideBrightnessSlider.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_HIDE_BRIGHTNESS_SLIDER, value)
            .putBoolean(getStyleKey(KEY_HIDE_BRIGHTNESS_SLIDER), value)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setHideBrightnessPercentage(context: Context, value: Boolean) {
        _hideBrightnessPercentage.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_HIDE_BRIGHTNESS_PERCENTAGE, value)
            .putBoolean(getStyleKey(KEY_HIDE_BRIGHTNESS_PERCENTAGE), value)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setHideBrightnessIcon(context: Context, value: Boolean) {
        _hideBrightnessIcon.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_HIDE_BRIGHTNESS_ICON, value)
            .putBoolean(getStyleKey(KEY_HIDE_BRIGHTNESS_ICON), value)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setShowBrightnessPlusMinus(context: Context, value: Boolean) {
        _showBrightnessPlusMinus.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SHOW_BRIGHTNESS_PLUS_MINUS, value)
            .putBoolean(getStyleKey(KEY_SHOW_BRIGHTNESS_PLUS_MINUS), value)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setShowBrightnessControlsBackground(context: Context, value: Boolean) {
        _showBrightnessControlsBackground.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SHOW_BRIGHTNESS_CONTROLS_BACKGROUND, value)
            .putBoolean(getStyleKey(KEY_SHOW_BRIGHTNESS_CONTROLS_BACKGROUND), value)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setShowBrightnessGradient(context: Context, value: Boolean) {
        _showBrightnessGradient.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SHOW_BRIGHTNESS_GRADIENT, value)
            .putBoolean(getStyleKey(KEY_SHOW_BRIGHTNESS_GRADIENT), value)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setMinBrightness(context: Context, value: Int) {
        val clampedMin = value.coerceIn(1, 2047)
        val finalMin = if (clampedMin > _maxBrightness.value) _maxBrightness.value else clampedMin
        _minBrightness.value = finalMin
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_MIN_BRIGHTNESS, finalMin).apply()
    }

    fun setMaxBrightness(context: Context, value: Int) {
        val clampedMax = value.coerceIn(1, 2047)
        val finalMax = if (clampedMax < _minBrightness.value) _minBrightness.value else clampedMax
        _maxBrightness.value = finalMax
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_MAX_BRIGHTNESS, finalMax).apply()
    }

    fun setProgressBarStyle(context: Context, style: ProgressBarStyle) {
        _progressBarStyle.value = style
        _wavyProgressBars.value = (style == ProgressBarStyle.WAVY)
        if (_sliderSyncAll.value) {
            _brightnessSliderStyle.value = style
            _volumeSliderStyle.value = style
            _mediaSliderStyle.value = style
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .putString(KEY_PROGRESS_BAR_STYLE, style.id)
            .putString(getStyleKey(KEY_PROGRESS_BAR_STYLE), style.id)
            .putBoolean(KEY_WAVY_PROGRESS_BARS, style == ProgressBarStyle.WAVY)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
        if (_sliderSyncAll.value) {
            editor.putString(KEY_BRIGHTNESS_SLIDER_STYLE, style.id)
                .putString(getStyleKey(KEY_BRIGHTNESS_SLIDER_STYLE), style.id)
                .putString(KEY_VOLUME_SLIDER_STYLE, style.id)
                .putString(getStyleKey(KEY_VOLUME_SLIDER_STYLE), style.id)
                .putString(KEY_MEDIA_SLIDER_STYLE, style.id)
                .putString(getStyleKey(KEY_MEDIA_SLIDER_STYLE), style.id)
        }
        editor.apply()
    }

    fun setSliderSyncAll(context: Context, sync: Boolean) {
        _sliderSyncAll.value = sync
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .putBoolean(KEY_SLIDER_SYNC_ALL, sync)
            .putBoolean(getStyleKey(KEY_SLIDER_SYNC_ALL), sync)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
        if (sync) {
            val style = _progressBarStyle.value
            _brightnessSliderStyle.value = style
            _volumeSliderStyle.value = style
            _mediaSliderStyle.value = style
            editor.putString(KEY_BRIGHTNESS_SLIDER_STYLE, style.id)
                .putString(getStyleKey(KEY_BRIGHTNESS_SLIDER_STYLE), style.id)
                .putString(KEY_VOLUME_SLIDER_STYLE, style.id)
                .putString(getStyleKey(KEY_VOLUME_SLIDER_STYLE), style.id)
                .putString(KEY_MEDIA_SLIDER_STYLE, style.id)
                .putString(getStyleKey(KEY_MEDIA_SLIDER_STYLE), style.id)
        }
        editor.apply()
    }

    fun setSliderStyleForTarget(context: Context, target: QsSliderTarget, style: ProgressBarStyle) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit().putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
        when (target) {
            QsSliderTarget.BRIGHTNESS -> {
                _brightnessSliderStyle.value = style
                editor.putString(KEY_BRIGHTNESS_SLIDER_STYLE, style.id)
                editor.putString(getStyleKey(KEY_BRIGHTNESS_SLIDER_STYLE), style.id)
            }
            QsSliderTarget.VOLUME -> {
                _volumeSliderStyle.value = style
                editor.putString(KEY_VOLUME_SLIDER_STYLE, style.id)
                editor.putString(getStyleKey(KEY_VOLUME_SLIDER_STYLE), style.id)
            }
            QsSliderTarget.MEDIA -> {
                _mediaSliderStyle.value = style
                editor.putString(KEY_MEDIA_SLIDER_STYLE, style.id)
                editor.putString(getStyleKey(KEY_MEDIA_SLIDER_STYLE), style.id)
            }
        }
        editor.apply()
    }

    fun setWavyProgressBars(context: Context, enabled: Boolean) {
        val style = if (enabled) ProgressBarStyle.WAVY else ProgressBarStyle.DEFAULT
        setProgressBarStyle(context, style)
    }

    fun setGlassBackdropMode(context: Context, mode: GlassBackdropMode) {
        _glassBackdropMode.value = mode
        val blurActive = mode != GlassBackdropMode.OFF
        val refractionActive = mode == GlassBackdropMode.LIQUID
        _enableContainerBlur.value = blurActive
        _enableGlassRefraction.value = refractionActive
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hasCustomContainer = prefs.contains(KEY_CONTAINER_BLUR_TRANSPARENCY)
        if (!prefs.contains(KEY_QS_BLUR_TRANSPARENCY) && !hasCustomContainer) {
            val defaultTrans = if (blurActive && isGlassBackdropSupported()) 0.40f else 0f
            _qsTransparency.value = defaultTrans
            _containerBlurTransparency.value = defaultTrans
        }
        if (!prefs.contains(KEY_NOTIFICATION_BLUR_TRANSPARENCY) && !hasCustomContainer) {
            _notificationTransparency.value = if (blurActive && isGlassBackdropSupported()) 0.40f else 0f
        }
        prefs.edit()
            .putString(KEY_GLASS_BACKDROP_MODE, mode.id)
            .putBoolean(KEY_ENABLE_CONTAINER_BLUR, blurActive)
            .putBoolean(KEY_ENABLE_GLASS_REFRACTION, refractionActive)
            .putBoolean(getStyleKey(KEY_ENABLE_GLASS_REFRACTION), refractionActive)
            .apply()
    }

    fun setEnableContainerBlur(context: Context, enabled: Boolean) {
        val nextMode = when {
            !enabled -> GlassBackdropMode.OFF
            _glassBackdropMode.value == GlassBackdropMode.LIQUID -> GlassBackdropMode.LIQUID
            else -> GlassBackdropMode.FROSTED
        }
        setGlassBackdropMode(context, nextMode)
    }

    fun setBlurOnlyBehindQsCard(context: Context, enabled: Boolean) {
        _blurOnlyBehindQsCard.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_BLUR_ONLY_BEHIND_QS_CARD, enabled).apply()
    }

    fun setEnableNotificationBlur(context: Context, enabled: Boolean) {
        _enableNotificationBlur.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ENABLE_NOTIFICATION_BLUR, enabled).apply()
    }

    fun setContainerBlurRadiusDp(context: Context, radiusDp: Float) {
        val clamped = radiusDp.coerceIn(0f, 60f)
        _containerBlurRadiusDp.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_CONTAINER_BLUR_SENSITIVITY_DP, clamped).apply()
    }

    fun setContainerBlurTransparency(context: Context, transparency: Float) {
        val clamped = transparency.coerceIn(0f, 1f)
        _containerBlurTransparency.value = clamped
        _qsTransparency.value = clamped
        _notificationTransparency.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_CONTAINER_BLUR_TRANSPARENCY, clamped)
            .putFloat(KEY_QS_BLUR_TRANSPARENCY, clamped)
            .putFloat(KEY_NOTIFICATION_BLUR_TRANSPARENCY, clamped)
            .apply()
    }

    fun setQsTransparency(context: Context, transparency: Float) {
        val clamped = transparency.coerceIn(0f, 1f)
        _qsTransparency.value = clamped
        _containerBlurTransparency.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_QS_BLUR_TRANSPARENCY, clamped)
            .putFloat(KEY_CONTAINER_BLUR_TRANSPARENCY, clamped)
            .apply()
    }

    fun setNotificationTransparency(context: Context, transparency: Float) {
        val clamped = transparency.coerceIn(0f, 1f)
        _notificationTransparency.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_NOTIFICATION_BLUR_TRANSPARENCY, clamped)
            .apply()
    }

    fun setGlassPerformanceMode(context: Context, enabled: Boolean) {
        _glassPerformanceMode.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_GLASS_PERFORMANCE_MODE, enabled).apply()
    }

    fun setInvisibleStatusBarTrigger(context: Context, enabled: Boolean) {
        _invisibleStatusBarTrigger.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_INVISIBLE_STATUS_BAR_TRIGGER, enabled).apply()
    }

    fun setForceImmersiveTrigger(context: Context, enabled: Boolean) {
        _forceImmersiveTrigger.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_FORCE_IMMERSIVE_TRIGGER, enabled).apply()
    }

    fun setOverrideSystemQs(context: Context, enabled: Boolean) {
        _overrideSystemQs.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_OVERRIDE_SYSTEM_QS, enabled).apply()
    }

    fun setStrictShadeDetection(context: Context, enabled: Boolean) {
        _strictShadeDetection.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_STRICT_SHADE_DETECTION, enabled).apply()
    }

    fun setAutoSystemPanelClosing(context: Context, enabled: Boolean) {
        _autoSystemPanelClosing.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_AUTO_SYSTEM_PANEL_CLOSING, enabled).apply()
    }

    fun setDetectorCooldownMs(context: Context, ms: Int) {
        val clamped = ms.coerceIn(10, 1000)
        _detectorCooldownMs.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_DETECTOR_COOLDOWN_MS, clamped).apply()
    }

    fun setPanelReplacementDelayMs(context: Context, ms: Int) {
        val clamped = ms.coerceIn(0, 1000)
        _panelReplacementDelayMs.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_PANEL_REPLACEMENT_DELAY_MS, clamped).apply()
    }

    fun addStockShadeWhitelistPackage(context: Context, pkg: String) {
        val trimmed = pkg.trim().lowercase()
        if (trimmed.isEmpty()) return
        val newSet = _stockShadeWhitelist.value + trimmed
        _stockShadeWhitelist.value = newSet
        saveWhitelist(context, newSet)
    }

    fun removeStockShadeWhitelistPackage(context: Context, pkg: String) {
        val newSet = _stockShadeWhitelist.value - pkg
        _stockShadeWhitelist.value = newSet
        saveWhitelist(context, newSet)
    }

    fun addCustomBlacklistPackage(context: Context, pkg: String) {
        val trimmed = pkg.trim()
        if (trimmed.isEmpty()) return
        val newSet = _customBlacklistPackages.value + trimmed
        _customBlacklistPackages.value = newSet
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_CUSTOM_BLACKLIST_PACKAGES, newSet).apply()
    }

    fun removeCustomBlacklistPackage(context: Context, pkg: String) {
        val newSet = _customBlacklistPackages.value - pkg
        _customBlacklistPackages.value = newSet
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_CUSTOM_BLACKLIST_PACKAGES, newSet).apply()
    }

    fun addCustomBlacklistClass(context: Context, cls: String) {
        val trimmed = cls.trim()
        if (trimmed.isEmpty()) return
        val newSet = _customBlacklistClasses.value + trimmed
        _customBlacklistClasses.value = newSet
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_CUSTOM_BLACKLIST_CLASSES, newSet).apply()
    }

    fun removeCustomBlacklistClass(context: Context, cls: String) {
        val newSet = _customBlacklistClasses.value - cls
        _customBlacklistClasses.value = newSet
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_CUSTOM_BLACKLIST_CLASSES, newSet).apply()
    }

    fun setStockShadeWhitelist(context: Context, packages: Set<String>) {
        _stockShadeWhitelist.value = packages
        saveWhitelist(context, packages)
    }

    private fun saveWhitelist(context: Context, packages: Set<String>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_STOCK_SHADE_WHITELIST, packages).apply()
    }

    fun setEnableHeadsUpOverlay(context: Context, enabled: Boolean) {
        _enableHeadsUpOverlay.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ENABLE_HEADS_UP_OVERLAY, enabled).apply()

        // When custom heads-up overlay is turned off, if system heads-up is enabled in prefs, ensure system heads-up is active
        if (!enabled && _enableSystemHeadsUp.value) {
            setEnableSystemHeadsUp(context, true)
        }
    }

    fun setEnableSystemHeadsUp(context: Context, enabled: Boolean) {
        _enableSystemHeadsUp.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ENABLE_SYSTEM_HEADS_UP, enabled).apply()

        val nativeMgr = com.example.system.NativeTileManager.instance
        if (nativeMgr != null) {
            nativeMgr.setHeadsUpEnabled(enabled)
        } else {
            val valInt = if (enabled) 1 else 0
            try {
                Settings.Global.putInt(context.contentResolver, "heads_up_notifications_enabled", valInt)
            } catch (_: Exception) {}

            val engine = com.example.system.NativeTileManager.instance?.privilegeEngine
                ?: com.example.system.PrivilegeEngine.getShared(context)
            if (engine.currentMode.value != com.example.model.PrivilegeMode.STANDARD) {
                val cmd = "settings put global heads_up_notifications_enabled $valInt"
                CoroutineScope(Dispatchers.IO).launch {
                    engine.executeCommand(cmd)
                }
            }
        }
    }

    fun setHeadsUpTimeoutSeconds(context: Context, seconds: Int) {
        val clamped = seconds.coerceIn(2, 10)
        _headsUpTimeoutSeconds.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_HEADS_UP_TIMEOUT_SECONDS, clamped).apply()
    }

    fun setHeadsUpEdgeToEdge(context: Context, enabled: Boolean) {
        _headsUpEdgeToEdge.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_HEADS_UP_EDGE_TO_EDGE, enabled).apply()
    }

    fun setHeadsUpCornerRadius(context: Context, radius: Int) {
        val clamped = radius.coerceIn(0, 24)
        _headsUpCornerRadius.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_HEADS_UP_CORNER_RADIUS, clamped).apply()
    }

    fun setHeadsUpElevation(context: Context, elevation: Int) {
        val clamped = elevation.coerceIn(0, 24)
        _headsUpElevation.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_HEADS_UP_ELEVATION, clamped).apply()
    }

    fun setHeadsUpTopMargin(context: Context, margin: Int) {
        val clamped = margin.coerceIn(0, 24)
        _headsUpTopMargin.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_HEADS_UP_TOP_MARGIN, clamped).apply()
    }

    fun setHeadsUpSwipeUpAction(context: Context, action: HeadsUpAction) {
        _headsUpSwipeUpAction.value = action
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HEADS_UP_SWIPE_UP_ACTION, action.id).apply()
    }

    fun setHeadsUpSwipeDownAction(context: Context, action: HeadsUpAction) {
        _headsUpSwipeDownAction.value = action
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HEADS_UP_SWIPE_DOWN_ACTION, action.id).apply()
    }

    fun setHeadsUpSwipeLeftAction(context: Context, action: HeadsUpAction) {
        _headsUpSwipeLeftAction.value = action
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HEADS_UP_SWIPE_LEFT_ACTION, action.id).apply()
    }

    fun setHeadsUpSwipeRightAction(context: Context, action: HeadsUpAction) {
        _headsUpSwipeRightAction.value = action
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HEADS_UP_SWIPE_RIGHT_ACTION, action.id).apply()
    }

    fun setHeadsUpSingleTapAction(context: Context, action: HeadsUpAction) {
        _headsUpSingleTapAction.value = action
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HEADS_UP_SINGLE_TAP_ACTION, action.id).apply()
    }

    fun setHeadsUpDoubleTapAction(context: Context, action: HeadsUpAction) {
        _headsUpDoubleTapAction.value = action
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HEADS_UP_DOUBLE_TAP_ACTION, action.id).apply()
    }

    fun setHeadsUpLongPressAction(context: Context, action: HeadsUpAction) {
        _headsUpLongPressAction.value = action
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HEADS_UP_LONG_PRESS_ACTION, action.id).apply()
    }

    fun setHeadsUpSnoozeDurationMinutes(context: Context, minutes: Int) {
        val clamped = minutes.coerceIn(1, 120)
        _headsUpSnoozeDurationMinutes.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_HEADS_UP_SNOOZE_DURATION_MINUTES, clamped).apply()
    }

    private const val KEY_SAVED_ACTIVE_TILE_IDS = "saved_active_tile_ids"

    fun saveActiveTileIds(context: Context, ids: List<String>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SAVED_ACTIVE_TILE_IDS, ids.joinToString(",")).apply()
    }

    fun getSavedActiveTileIds(context: Context): List<String>? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_SAVED_ACTIVE_TILE_IDS, null) ?: return null
        return saved.split(",").filter { it.isNotBlank() }
    }

    fun setShowCustomHeaderImage(context: Context, enabled: Boolean) {
        _showCustomHeaderImage.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SHOW_CUSTOM_HEADER_IMAGE, enabled)
            .putBoolean(getStyleKey(KEY_SHOW_CUSTOM_HEADER_IMAGE), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setCustomHeaderImageUri(context: Context, uri: String) {
        _customHeaderImageUri.value = uri
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_CUSTOM_HEADER_IMAGE_URI, uri)
            .putString(getStyleKey(KEY_CUSTOM_HEADER_IMAGE_URI), uri)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setCustomHeaderImageTitle(context: Context, title: String) {
        _customHeaderImageTitle.value = title
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_CUSTOM_HEADER_IMAGE_TITLE, title)
            .putString(getStyleKey(KEY_CUSTOM_HEADER_IMAGE_TITLE), title)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setCustomHeaderImageHeight(context: Context, height: Float) {
        _customHeaderImageHeight.value = height
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_CUSTOM_HEADER_IMAGE_HEIGHT, height)
            .putFloat(getStyleKey(KEY_CUSTOM_HEADER_IMAGE_HEIGHT), height)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setCustomHeaderImageOpacity(context: Context, opacity: Float) {
        _customHeaderImageOpacity.value = opacity
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_CUSTOM_HEADER_IMAGE_OPACITY, opacity)
            .putFloat(getStyleKey(KEY_CUSTOM_HEADER_IMAGE_OPACITY), opacity)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setShowCustomHeaderMonetGradient(context: Context, enabled: Boolean) {
        _showCustomHeaderMonetGradient.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SHOW_CUSTOM_HEADER_MONET_GRADIENT, enabled)
            .putBoolean(getStyleKey(KEY_SHOW_CUSTOM_HEADER_MONET_GRADIENT), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setCustomHeaderMonetGradientHeight(context: Context, height: Float) {
        _customHeaderMonetGradientHeight.value = height
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_CUSTOM_HEADER_MONET_GRADIENT_HEIGHT, height)
            .putFloat(getStyleKey(KEY_CUSTOM_HEADER_MONET_GRADIENT_HEIGHT), height)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setShowMonetSurfaceBackground(context: Context, enabled: Boolean) {
        _showMonetSurfaceBackground.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SHOW_MONET_SURFACE_BACKGROUND, enabled)
            .putBoolean(getStyleKey(KEY_SHOW_MONET_SURFACE_BACKGROUND), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setMonetSurfaceTransparency(context: Context, transparency: Float) {
        val clamped = transparency.coerceIn(0f, 0.95f)
        _monetSurfaceTransparency.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_MONET_SURFACE_TRANSPARENCY, clamped)
            .putFloat(getStyleKey(KEY_MONET_SURFACE_TRANSPARENCY), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setEnableGlassRefraction(context: Context, enabled: Boolean) {
        val nextMode = when {
            enabled -> GlassBackdropMode.LIQUID
            _enableContainerBlur.value -> GlassBackdropMode.FROSTED
            else -> GlassBackdropMode.OFF
        }
        setGlassBackdropMode(context, nextMode)
    }

    fun setGlassRefractionSensitivity(context: Context, sensitivity: Float) {
        setRefractionStyleSensitivity(context, _refractionStyle.value, sensitivity)
    }

    fun setGlassBevelSensitivity(context: Context, sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.0f, 1.0f)
        _glassBevelSensitivity.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_GLASS_BEVEL_SENSITIVITY, clamped)
            .apply()
    }

    fun setRefractionStyle(context: Context, style: RefractionStyle) {
        _refractionStyle.value = style
        val sens = _refractionStyleSensitivities.value[style] ?: style.defaultSensitivity
        val scale = _refractionStyleScales.value[style] ?: style.defaultScale
        val disp = _refractionStyleDispersions.value[style] ?: style.defaultDispersion
        val customParam = _refractionStyleCustomParams.value[style] ?: style.defaultCustomParam
        _glassRefractionSensitivity.value = sens
        _glassRefractionScale.value = scale
        _glassRefractionDispersion.value = disp
        _glassRefractionCustomParam.value = customParam
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_REFRACTION_STYLE, style.id)
            .putString(getStyleKey(KEY_REFRACTION_STYLE), style.id)
            .putFloat(KEY_GLASS_REFRACTION_SENSITIVITY, sens)
            .putFloat(getStyleKey(KEY_GLASS_REFRACTION_SENSITIVITY), sens)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setRefractionStyleSensitivity(context: Context, style: RefractionStyle, sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.1f, 1.0f)
        _refractionStyleSensitivities.value = _refractionStyleSensitivities.value + (style to clamped)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .putFloat(refractionSensitivityKey(style), clamped)
        if (style == _refractionStyle.value) {
            _glassRefractionSensitivity.value = clamped
            editor
                .putFloat(KEY_GLASS_REFRACTION_SENSITIVITY, clamped)
                .putFloat(getStyleKey(KEY_GLASS_REFRACTION_SENSITIVITY), clamped)
                .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
        }
        editor.apply()
    }

    fun setRefractionStyleScale(context: Context, style: RefractionStyle, scale: Float) {
        val clamped = scale.coerceIn(0.1f, 1.0f)
        _refractionStyleScales.value = _refractionStyleScales.value + (style to clamped)
        if (style == _refractionStyle.value) {
            _glassRefractionScale.value = clamped
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(refractionScaleKey(style), clamped)
            .apply()
    }

    fun setRefractionStyleDispersion(context: Context, style: RefractionStyle, dispersion: Float) {
        val clamped = dispersion.coerceIn(0.0f, 1.0f)
        _refractionStyleDispersions.value = _refractionStyleDispersions.value + (style to clamped)
        if (style == _refractionStyle.value) {
            _glassRefractionDispersion.value = clamped
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(refractionDispersionKey(style), clamped)
            .apply()
    }

    fun setRefractionStyleCustomParam(context: Context, style: RefractionStyle, value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        _refractionStyleCustomParams.value = _refractionStyleCustomParams.value + (style to clamped)
        if (style == _refractionStyle.value) {
            _glassRefractionCustomParam.value = clamped
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(refractionCustomParamKey(style), clamped)
            .apply()
    }

    fun setDiamondCrossedCut(context: Context, enabled: Boolean) {
        _diamondCrossedCut.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_DIAMOND_CROSSED_CUT, enabled)
            .apply()
    }

    fun setShowHeaderComplications(context: Context, enabled: Boolean) {
        _showHeaderComplications.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_SHOW_HEADER_COMPLICATIONS, enabled).apply()
    }

    fun setComplicationSublinePlacement(context: Context, placement: com.example.model.ComplicationSublinePlacement) {
        _complicationSublinePlacement.value = placement
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_COMPLICATION_SUBLINE_PLACEMENT, placement.id).apply()
    }

    fun setCollapseExpandOptions(context: Context, enabled: Boolean) {
        _collapseExpandOptions.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_COLLAPSE_EXPAND_OPTIONS, enabled).apply()
    }

    fun setCollapseExpandSubheaders(context: Context, enabled: Boolean) {
        _collapseExpandSubheaders.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_COLLAPSE_EXPAND_SUBHEADERS, enabled).apply()
    }

    fun setSurfaceBgColorTertiary(context: Context, enabled: Boolean) {
        _surfaceBgColorTertiary.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ELEM_SURFACE_BG_TERTIARY, enabled).apply()
    }

    fun setPanelContainerColorTertiary(context: Context, enabled: Boolean) {
        _panelContainerColorTertiary.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ELEM_PANEL_CONTAINER_TERTIARY, enabled).apply()
    }

    fun setNotifContainerColorTertiary(context: Context, enabled: Boolean) {
        _notifContainerColorTertiary.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ELEM_NOTIF_CONTAINER_TERTIARY, enabled).apply()
    }

    fun setQsTilesColorTertiary(context: Context, enabled: Boolean) {
        _qsTilesColorTertiary.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ELEM_QS_TILES_TERTIARY, enabled).apply()
    }

    fun setSlidersColorTertiary(context: Context, enabled: Boolean) {
        _slidersColorTertiary.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ELEM_SLIDERS_TERTIARY, enabled).apply()
    }

    fun setMiscElementsColorTertiary(context: Context, enabled: Boolean) {
        _miscElementsColorTertiary.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ELEM_MISC_ELEMENTS_TERTIARY, enabled).apply()
    }

    fun setHeaderGradientColorTertiary(context: Context, enabled: Boolean) {
        _headerGradientColorTertiary.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ELEM_HEADER_GRADIENT_TERTIARY, enabled).apply()
    }

    fun setSurfaceBgHsb(context: Context, hue: Float, sat: Float, valFactor: Float) {
        _surfaceBgHue.value = hue
        _surfaceBgSat.value = sat
        _surfaceBgVal.value = valFactor
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_ELEM_SURFACE_BG_HUE, hue).putFloat(KEY_ELEM_SURFACE_BG_SAT, sat).putFloat(KEY_ELEM_SURFACE_BG_VAL, valFactor).apply()
    }

    fun setPanelContainerHsb(context: Context, hue: Float, sat: Float, valFactor: Float) {
        _panelContainerHue.value = hue
        _panelContainerSat.value = sat
        _panelContainerVal.value = valFactor
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_ELEM_PANEL_CONTAINER_HUE, hue).putFloat(KEY_ELEM_PANEL_CONTAINER_SAT, sat).putFloat(KEY_ELEM_PANEL_CONTAINER_VAL, valFactor).apply()
    }

    fun setHeaderGradientHsb(context: Context, hue: Float, sat: Float, valFactor: Float) {
        _headerGradientHue.value = hue
        _headerGradientSat.value = sat
        _headerGradientVal.value = valFactor
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_ELEM_HEADER_GRADIENT_HUE, hue).putFloat(KEY_ELEM_HEADER_GRADIENT_SAT, sat).putFloat(KEY_ELEM_HEADER_GRADIENT_VAL, valFactor).apply()
    }

    fun setQsTilesHsb(context: Context, hue: Float, sat: Float, valFactor: Float) {
        _qsTilesHue.value = hue
        _qsTilesSat.value = sat
        _qsTilesVal.value = valFactor
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_ELEM_QS_TILES_HUE, hue).putFloat(KEY_ELEM_QS_TILES_SAT, sat).putFloat(KEY_ELEM_QS_TILES_VAL, valFactor).apply()
    }

    fun setSlidersHsb(context: Context, hue: Float, sat: Float, valFactor: Float) {
        _slidersHue.value = hue
        _slidersSat.value = sat
        _slidersVal.value = valFactor
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_ELEM_SLIDERS_HUE, hue).putFloat(KEY_ELEM_SLIDERS_SAT, sat).putFloat(KEY_ELEM_SLIDERS_VAL, valFactor).apply()
    }

    fun setMiscElementsHsb(context: Context, hue: Float, sat: Float, valFactor: Float) {
        _miscElementsHue.value = hue
        _miscElementsSat.value = sat
        _miscElementsVal.value = valFactor
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_ELEM_MISC_ELEMENTS_HUE, hue).putFloat(KEY_ELEM_MISC_ELEMENTS_SAT, sat).putFloat(KEY_ELEM_MISC_ELEMENTS_VAL, valFactor).apply()
    }

    fun setDisableMonetNotifText(context: Context, enabled: Boolean) {
        _disableMonetNotifText.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_DISABLE_MONET_NOTIF_TEXT, enabled).apply()
    }

    fun setSurfaceBgColorTertiary(context: Context, isDark: Boolean, enabled: Boolean) {
        val mode = if (enabled) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.DEFAULT
        if (isDark) {
            _surfaceBgColorTertiaryDark.value = enabled
            _surfaceBgColorModeDark.value = mode
        } else {
            _surfaceBgColorTertiaryLight.value = enabled
            _surfaceBgColorModeLight.value = mode
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(if (isDark) KEY_ELEM_SURFACE_BG_TERTIARY_DARK else KEY_ELEM_SURFACE_BG_TERTIARY_LIGHT, enabled)
            .putString(if (isDark) KEY_ELEM_SURFACE_BG_MODE_DARK else KEY_ELEM_SURFACE_BG_MODE_LIGHT, mode.id)
            .apply()
    }

    fun setPanelContainerColorTertiary(context: Context, isDark: Boolean, enabled: Boolean) {
        val mode = if (enabled) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.DEFAULT
        if (isDark) {
            _panelContainerColorTertiaryDark.value = enabled
            _panelContainerColorModeDark.value = mode
        } else {
            _panelContainerColorTertiaryLight.value = enabled
            _panelContainerColorModeLight.value = mode
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(if (isDark) KEY_ELEM_PANEL_CONTAINER_TERTIARY_DARK else KEY_ELEM_PANEL_CONTAINER_TERTIARY_LIGHT, enabled)
            .putString(if (isDark) KEY_ELEM_PANEL_CONTAINER_MODE_DARK else KEY_ELEM_PANEL_CONTAINER_MODE_LIGHT, mode.id)
            .apply()
    }

    fun setHeaderGradientColorTertiary(context: Context, isDark: Boolean, enabled: Boolean) {
        _headerGradientColorTertiary.value = enabled
        val mode = if (enabled) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY
        if (isDark) {
            _headerGradientColorTertiaryDark.value = enabled
            _headerGradientColorModeDark.value = mode
        } else {
            _headerGradientColorTertiaryLight.value = enabled
            _headerGradientColorModeLight.value = mode
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ELEM_HEADER_GRADIENT_TERTIARY, enabled)
            .putBoolean(if (isDark) KEY_ELEM_HEADER_GRADIENT_TERTIARY_DARK else KEY_ELEM_HEADER_GRADIENT_TERTIARY_LIGHT, enabled)
            .putString(if (isDark) KEY_ELEM_HEADER_GRADIENT_MODE_DARK else KEY_ELEM_HEADER_GRADIENT_MODE_LIGHT, mode.id)
            .apply()
    }

    fun setQsTilesColorTertiary(context: Context, isDark: Boolean, enabled: Boolean) {
        val mode = if (enabled) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY
        if (isDark) {
            _qsTilesColorTertiaryDark.value = enabled
            _qsTilesColorModeDark.value = mode
        } else {
            _qsTilesColorTertiaryLight.value = enabled
            _qsTilesColorModeLight.value = mode
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(if (isDark) KEY_ELEM_QS_TILES_TERTIARY_DARK else KEY_ELEM_QS_TILES_TERTIARY_LIGHT, enabled)
            .putString(if (isDark) KEY_ELEM_QS_TILES_MODE_DARK else KEY_ELEM_QS_TILES_MODE_LIGHT, mode.id)
            .apply()
    }

    fun setInactiveTilesColorTertiary(context: Context, isDark: Boolean, enabled: Boolean) {
        val curPrimary = if (isDark) _inactiveTilesColorPrimaryDark.value else _inactiveTilesColorPrimaryLight.value
        val mode = when {
            enabled -> ComplicationArcMonetMode.TERTIARY
            curPrimary -> ComplicationArcMonetMode.PRIMARY
            else -> ComplicationArcMonetMode.DEFAULT
        }
        if (isDark) {
            _inactiveTilesColorTertiaryDark.value = enabled
            _inactiveTilesColorModeDark.value = mode
        } else {
            _inactiveTilesColorTertiaryLight.value = enabled
            _inactiveTilesColorModeLight.value = mode
        }
        _inactiveTilesColorTertiary.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(if (isDark) KEY_ELEM_INACTIVE_TILES_TERTIARY_DARK else KEY_ELEM_INACTIVE_TILES_TERTIARY_LIGHT, enabled)
            .putString(if (isDark) KEY_ELEM_INACTIVE_TILES_MODE_DARK else KEY_ELEM_INACTIVE_TILES_MODE_LIGHT, mode.id)
            .apply()
    }

    fun setInactiveTilesColorPrimary(context: Context, isDark: Boolean, enabled: Boolean) {
        val curTertiary = if (isDark) _inactiveTilesColorTertiaryDark.value else _inactiveTilesColorTertiaryLight.value
        val mode = when {
            enabled -> ComplicationArcMonetMode.PRIMARY
            curTertiary -> ComplicationArcMonetMode.TERTIARY
            else -> ComplicationArcMonetMode.DEFAULT
        }
        if (isDark) {
            _inactiveTilesColorPrimaryDark.value = enabled
            _inactiveTilesColorModeDark.value = mode
        } else {
            _inactiveTilesColorPrimaryLight.value = enabled
            _inactiveTilesColorModeLight.value = mode
        }
        _inactiveTilesColorPrimary.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(if (isDark) KEY_ELEM_INACTIVE_TILES_PRIMARY_DARK else KEY_ELEM_INACTIVE_TILES_PRIMARY_LIGHT, enabled)
            .putString(if (isDark) KEY_ELEM_INACTIVE_TILES_MODE_DARK else KEY_ELEM_INACTIVE_TILES_MODE_LIGHT, mode.id)
            .apply()
    }

    fun setSlidersColorTertiary(context: Context, isDark: Boolean, enabled: Boolean) {
        val mode = if (enabled) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY
        if (isDark) {
            _slidersColorTertiaryDark.value = enabled
            _slidersColorModeDark.value = mode
        } else {
            _slidersColorTertiaryLight.value = enabled
            _slidersColorModeLight.value = mode
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(if (isDark) KEY_ELEM_SLIDERS_TERTIARY_DARK else KEY_ELEM_SLIDERS_TERTIARY_LIGHT, enabled)
            .putString(if (isDark) KEY_ELEM_SLIDERS_MODE_DARK else KEY_ELEM_SLIDERS_MODE_LIGHT, mode.id)
            .apply()
    }

    fun setMiscElementsColorTertiary(context: Context, isDark: Boolean, enabled: Boolean) {
        _miscElementsColorTertiary.value = enabled
        val mode = if (enabled) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY
        if (isDark) {
            _miscElementsColorTertiaryDark.value = enabled
            _miscElementsColorModeDark.value = mode
        } else {
            _miscElementsColorTertiaryLight.value = enabled
            _miscElementsColorModeLight.value = mode
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ELEM_MISC_ELEMENTS_TERTIARY, enabled)
            .putBoolean(if (isDark) KEY_ELEM_MISC_ELEMENTS_TERTIARY_DARK else KEY_ELEM_MISC_ELEMENTS_TERTIARY_LIGHT, enabled)
            .putString(if (isDark) KEY_ELEM_MISC_ELEMENTS_MODE_DARK else KEY_ELEM_MISC_ELEMENTS_MODE_LIGHT, mode.id)
            .apply()
    }

    fun setClearAllColorTertiary(context: Context, isDark: Boolean, enabled: Boolean) {
        _clearAllColorTertiary.value = enabled
        val mode = if (enabled) ComplicationArcMonetMode.TERTIARY else ComplicationArcMonetMode.PRIMARY
        if (isDark) {
            _clearAllColorTertiaryDark.value = enabled
            _clearAllColorModeDark.value = mode
        } else {
            _clearAllColorTertiaryLight.value = enabled
            _clearAllColorModeLight.value = mode
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ELEM_CLEAR_ALL_TERTIARY, enabled)
            .putBoolean(if (isDark) KEY_ELEM_CLEAR_ALL_TERTIARY_DARK else KEY_ELEM_CLEAR_ALL_TERTIARY_LIGHT, enabled)
            .putString(if (isDark) KEY_ELEM_CLEAR_ALL_MODE_DARK else KEY_ELEM_CLEAR_ALL_MODE_LIGHT, mode.id)
            .apply()
    }

    fun setSurfaceBgColorMode(context: Context, isDark: Boolean, mode: ComplicationArcMonetMode) {
        val isTertiary = mode == ComplicationArcMonetMode.TERTIARY
        if (isDark) {
            _surfaceBgColorModeDark.value = mode
            _surfaceBgColorTertiaryDark.value = isTertiary
        } else {
            _surfaceBgColorModeLight.value = mode
            _surfaceBgColorTertiaryLight.value = isTertiary
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(if (isDark) KEY_ELEM_SURFACE_BG_MODE_DARK else KEY_ELEM_SURFACE_BG_MODE_LIGHT, mode.id)
            .putBoolean(if (isDark) KEY_ELEM_SURFACE_BG_TERTIARY_DARK else KEY_ELEM_SURFACE_BG_TERTIARY_LIGHT, isTertiary)
            .apply()
    }

    fun setPanelContainerColorMode(context: Context, isDark: Boolean, mode: ComplicationArcMonetMode) {
        val isTertiary = mode == ComplicationArcMonetMode.TERTIARY
        if (isDark) {
            _panelContainerColorModeDark.value = mode
            _panelContainerColorTertiaryDark.value = isTertiary
        } else {
            _panelContainerColorModeLight.value = mode
            _panelContainerColorTertiaryLight.value = isTertiary
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(if (isDark) KEY_ELEM_PANEL_CONTAINER_MODE_DARK else KEY_ELEM_PANEL_CONTAINER_MODE_LIGHT, mode.id)
            .putBoolean(if (isDark) KEY_ELEM_PANEL_CONTAINER_TERTIARY_DARK else KEY_ELEM_PANEL_CONTAINER_TERTIARY_LIGHT, isTertiary)
            .apply()
    }

    fun setHeaderGradientColorMode(context: Context, isDark: Boolean, mode: ComplicationArcMonetMode) {
        val isTertiary = mode == ComplicationArcMonetMode.TERTIARY
        _headerGradientColorTertiary.value = isTertiary
        if (isDark) {
            _headerGradientColorModeDark.value = mode
            _headerGradientColorTertiaryDark.value = isTertiary
        } else {
            _headerGradientColorModeLight.value = mode
            _headerGradientColorTertiaryLight.value = isTertiary
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(if (isDark) KEY_ELEM_HEADER_GRADIENT_MODE_DARK else KEY_ELEM_HEADER_GRADIENT_MODE_LIGHT, mode.id)
            .putBoolean(if (isDark) KEY_ELEM_HEADER_GRADIENT_TERTIARY_DARK else KEY_ELEM_HEADER_GRADIENT_TERTIARY_LIGHT, isTertiary)
            .putBoolean(KEY_ELEM_HEADER_GRADIENT_TERTIARY, isTertiary)
            .apply()
    }

    fun setQsTilesColorMode(context: Context, isDark: Boolean, mode: ComplicationArcMonetMode) {
        val isTertiary = mode == ComplicationArcMonetMode.TERTIARY
        _qsTilesColorTertiary.value = isTertiary
        if (isDark) {
            _qsTilesColorModeDark.value = mode
            _qsTilesColorTertiaryDark.value = isTertiary
        } else {
            _qsTilesColorModeLight.value = mode
            _qsTilesColorTertiaryLight.value = isTertiary
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(if (isDark) KEY_ELEM_QS_TILES_MODE_DARK else KEY_ELEM_QS_TILES_MODE_LIGHT, mode.id)
            .putBoolean(if (isDark) KEY_ELEM_QS_TILES_TERTIARY_DARK else KEY_ELEM_QS_TILES_TERTIARY_LIGHT, isTertiary)
            .putBoolean(KEY_ELEM_QS_TILES_TERTIARY, isTertiary)
            .apply()
    }

    fun setInactiveTilesColorMode(context: Context, isDark: Boolean, mode: ComplicationArcMonetMode) {
        val isPrimary = mode == ComplicationArcMonetMode.PRIMARY
        val isTertiary = mode == ComplicationArcMonetMode.TERTIARY
        _inactiveTilesColorPrimary.value = isPrimary
        _inactiveTilesColorTertiary.value = isTertiary
        if (isDark) {
            _inactiveTilesColorModeDark.value = mode
            _inactiveTilesColorPrimaryDark.value = isPrimary
            _inactiveTilesColorTertiaryDark.value = isTertiary
        } else {
            _inactiveTilesColorModeLight.value = mode
            _inactiveTilesColorPrimaryLight.value = isPrimary
            _inactiveTilesColorTertiaryLight.value = isTertiary
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(if (isDark) KEY_ELEM_INACTIVE_TILES_MODE_DARK else KEY_ELEM_INACTIVE_TILES_MODE_LIGHT, mode.id)
            .putBoolean(if (isDark) KEY_ELEM_INACTIVE_TILES_PRIMARY_DARK else KEY_ELEM_INACTIVE_TILES_PRIMARY_LIGHT, isPrimary)
            .putBoolean(if (isDark) KEY_ELEM_INACTIVE_TILES_TERTIARY_DARK else KEY_ELEM_INACTIVE_TILES_TERTIARY_LIGHT, isTertiary)
            .apply()
    }

    fun setSlidersColorMode(context: Context, isDark: Boolean, mode: ComplicationArcMonetMode) {
        val isTertiary = mode == ComplicationArcMonetMode.TERTIARY
        _slidersColorTertiary.value = isTertiary
        if (isDark) {
            _slidersColorModeDark.value = mode
            _slidersColorTertiaryDark.value = isTertiary
        } else {
            _slidersColorModeLight.value = mode
            _slidersColorTertiaryLight.value = isTertiary
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(if (isDark) KEY_ELEM_SLIDERS_MODE_DARK else KEY_ELEM_SLIDERS_MODE_LIGHT, mode.id)
            .putBoolean(if (isDark) KEY_ELEM_SLIDERS_TERTIARY_DARK else KEY_ELEM_SLIDERS_TERTIARY_LIGHT, isTertiary)
            .putBoolean(KEY_ELEM_SLIDERS_TERTIARY, isTertiary)
            .apply()
    }

    fun setMiscElementsColorMode(context: Context, isDark: Boolean, mode: ComplicationArcMonetMode) {
        val isTertiary = mode == ComplicationArcMonetMode.TERTIARY
        _miscElementsColorTertiary.value = isTertiary
        if (isDark) {
            _miscElementsColorModeDark.value = mode
            _miscElementsColorTertiaryDark.value = isTertiary
        } else {
            _miscElementsColorModeLight.value = mode
            _miscElementsColorTertiaryLight.value = isTertiary
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(if (isDark) KEY_ELEM_MISC_ELEMENTS_MODE_DARK else KEY_ELEM_MISC_ELEMENTS_MODE_LIGHT, mode.id)
            .putBoolean(if (isDark) KEY_ELEM_MISC_ELEMENTS_TERTIARY_DARK else KEY_ELEM_MISC_ELEMENTS_TERTIARY_LIGHT, isTertiary)
            .putBoolean(KEY_ELEM_MISC_ELEMENTS_TERTIARY, isTertiary)
            .apply()
    }

    fun setClearAllColorMode(context: Context, isDark: Boolean, mode: ComplicationArcMonetMode) {
        val isTertiary = mode == ComplicationArcMonetMode.TERTIARY
        _clearAllColorTertiary.value = isTertiary
        if (isDark) {
            _clearAllColorModeDark.value = mode
            _clearAllColorTertiaryDark.value = isTertiary
        } else {
            _clearAllColorModeLight.value = mode
            _clearAllColorTertiaryLight.value = isTertiary
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(if (isDark) KEY_ELEM_CLEAR_ALL_MODE_DARK else KEY_ELEM_CLEAR_ALL_MODE_LIGHT, mode.id)
            .putBoolean(if (isDark) KEY_ELEM_CLEAR_ALL_TERTIARY_DARK else KEY_ELEM_CLEAR_ALL_TERTIARY_LIGHT, isTertiary)
            .putBoolean(KEY_ELEM_CLEAR_ALL_TERTIARY, isTertiary)
            .apply()
    }

    fun setSurfaceBgHsb(context: Context, isDark: Boolean, hue: Float, sat: Float, valFactor: Float) {
        if (isDark) {
            _surfaceBgHueDark.value = hue
            _surfaceBgSatDark.value = sat
            _surfaceBgValDark.value = valFactor
        } else {
            _surfaceBgHueLight.value = hue
            _surfaceBgSatLight.value = sat
            _surfaceBgValLight.value = valFactor
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(if (isDark) KEY_ELEM_SURFACE_BG_HUE_DARK else KEY_ELEM_SURFACE_BG_HUE_LIGHT, hue)
            .putFloat(if (isDark) KEY_ELEM_SURFACE_BG_SAT_DARK else KEY_ELEM_SURFACE_BG_SAT_LIGHT, sat)
            .putFloat(if (isDark) KEY_ELEM_SURFACE_BG_VAL_DARK else KEY_ELEM_SURFACE_BG_VAL_LIGHT, valFactor)
            .apply()
    }

    fun setPanelContainerHsb(context: Context, isDark: Boolean, hue: Float, sat: Float, valFactor: Float) {
        if (isDark) {
            _panelContainerHueDark.value = hue
            _panelContainerSatDark.value = sat
            _panelContainerValDark.value = valFactor
        } else {
            _panelContainerHueLight.value = hue
            _panelContainerSatLight.value = sat
            _panelContainerValLight.value = valFactor
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(if (isDark) KEY_ELEM_PANEL_CONTAINER_HUE_DARK else KEY_ELEM_PANEL_CONTAINER_HUE_LIGHT, hue)
            .putFloat(if (isDark) KEY_ELEM_PANEL_CONTAINER_SAT_DARK else KEY_ELEM_PANEL_CONTAINER_SAT_LIGHT, sat)
            .putFloat(if (isDark) KEY_ELEM_PANEL_CONTAINER_VAL_DARK else KEY_ELEM_PANEL_CONTAINER_VAL_LIGHT, valFactor)
            .apply()
    }

    fun setHeaderGradientHsb(context: Context, isDark: Boolean, hue: Float, sat: Float, valFactor: Float) {
        if (isDark) {
            _headerGradientHueDark.value = hue
            _headerGradientSatDark.value = sat
            _headerGradientValDark.value = valFactor
        } else {
            _headerGradientHueLight.value = hue
            _headerGradientSatLight.value = sat
            _headerGradientValLight.value = valFactor
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(if (isDark) KEY_ELEM_HEADER_GRADIENT_HUE_DARK else KEY_ELEM_HEADER_GRADIENT_HUE_LIGHT, hue)
            .putFloat(if (isDark) KEY_ELEM_HEADER_GRADIENT_SAT_DARK else KEY_ELEM_HEADER_GRADIENT_SAT_LIGHT, sat)
            .putFloat(if (isDark) KEY_ELEM_HEADER_GRADIENT_VAL_DARK else KEY_ELEM_HEADER_GRADIENT_VAL_LIGHT, valFactor)
            .apply()
    }

    fun setQsTilesHsb(context: Context, isDark: Boolean, hue: Float, sat: Float, valFactor: Float) {
        if (isDark) {
            _qsTilesHueDark.value = hue
            _qsTilesSatDark.value = sat
            _qsTilesValDark.value = valFactor
        } else {
            _qsTilesHueLight.value = hue
            _qsTilesSatLight.value = sat
            _qsTilesValLight.value = valFactor
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(if (isDark) KEY_ELEM_QS_TILES_HUE_DARK else KEY_ELEM_QS_TILES_HUE_LIGHT, hue)
            .putFloat(if (isDark) KEY_ELEM_QS_TILES_SAT_DARK else KEY_ELEM_QS_TILES_SAT_LIGHT, sat)
            .putFloat(if (isDark) KEY_ELEM_QS_TILES_VAL_DARK else KEY_ELEM_QS_TILES_VAL_LIGHT, valFactor)
            .apply()
    }

    fun setInactiveTilesHsb(context: Context, isDark: Boolean, hue: Float, sat: Float, valFactor: Float) {
        if (isDark) {
            _inactiveTilesHueDark.value = hue
            _inactiveTilesSatDark.value = sat
            _inactiveTilesValDark.value = valFactor
        } else {
            _inactiveTilesHueLight.value = hue
            _inactiveTilesSatLight.value = sat
            _inactiveTilesValLight.value = valFactor
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(if (isDark) KEY_ELEM_INACTIVE_TILES_HUE_DARK else KEY_ELEM_INACTIVE_TILES_HUE_LIGHT, hue)
            .putFloat(if (isDark) KEY_ELEM_INACTIVE_TILES_SAT_DARK else KEY_ELEM_INACTIVE_TILES_SAT_LIGHT, sat)
            .putFloat(if (isDark) KEY_ELEM_INACTIVE_TILES_VAL_DARK else KEY_ELEM_INACTIVE_TILES_VAL_LIGHT, valFactor)
            .apply()
    }

    fun setSlidersHsb(context: Context, isDark: Boolean, hue: Float, sat: Float, valFactor: Float) {
        if (isDark) {
            _slidersHueDark.value = hue
            _slidersSatDark.value = sat
            _slidersValDark.value = valFactor
        } else {
            _slidersHueLight.value = hue
            _slidersSatLight.value = sat
            _slidersValLight.value = valFactor
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(if (isDark) KEY_ELEM_SLIDERS_HUE_DARK else KEY_ELEM_SLIDERS_HUE_LIGHT, hue)
            .putFloat(if (isDark) KEY_ELEM_SLIDERS_SAT_DARK else KEY_ELEM_SLIDERS_SAT_LIGHT, sat)
            .putFloat(if (isDark) KEY_ELEM_SLIDERS_VAL_DARK else KEY_ELEM_SLIDERS_VAL_LIGHT, valFactor)
            .apply()
    }

    fun setMiscElementsHsb(context: Context, isDark: Boolean, hue: Float, sat: Float, valFactor: Float) {
        if (isDark) {
            _miscElementsHueDark.value = hue
            _miscElementsSatDark.value = sat
            _miscElementsValDark.value = valFactor
        } else {
            _miscElementsHueLight.value = hue
            _miscElementsSatLight.value = sat
            _miscElementsValLight.value = valFactor
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(if (isDark) KEY_ELEM_MISC_ELEMENTS_HUE_DARK else KEY_ELEM_MISC_ELEMENTS_HUE_LIGHT, hue)
            .putFloat(if (isDark) KEY_ELEM_MISC_ELEMENTS_SAT_DARK else KEY_ELEM_MISC_ELEMENTS_SAT_LIGHT, sat)
            .putFloat(if (isDark) KEY_ELEM_MISC_ELEMENTS_VAL_DARK else KEY_ELEM_MISC_ELEMENTS_VAL_LIGHT, valFactor)
            .apply()
    }

    fun setClearAllHsb(context: Context, isDark: Boolean, hue: Float, sat: Float, valFactor: Float) {
        if (isDark) {
            _clearAllHueDark.value = hue
            _clearAllSatDark.value = sat
            _clearAllValDark.value = valFactor
        } else {
            _clearAllHueLight.value = hue
            _clearAllSatLight.value = sat
            _clearAllValLight.value = valFactor
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(if (isDark) KEY_ELEM_CLEAR_ALL_HUE_DARK else KEY_ELEM_CLEAR_ALL_HUE_LIGHT, hue)
            .putFloat(if (isDark) KEY_ELEM_CLEAR_ALL_SAT_DARK else KEY_ELEM_CLEAR_ALL_SAT_LIGHT, sat)
            .putFloat(if (isDark) KEY_ELEM_CLEAR_ALL_VAL_DARK else KEY_ELEM_CLEAR_ALL_VAL_LIGHT, valFactor)
            .apply()
    }

    fun getSurfaceBgColorTertiary(isDark: Boolean): StateFlow<Boolean> = if (isDark) surfaceBgColorTertiaryDark else surfaceBgColorTertiaryLight
    fun getPanelContainerColorTertiary(isDark: Boolean): StateFlow<Boolean> = if (isDark) panelContainerColorTertiaryDark else panelContainerColorTertiaryLight
    fun getHeaderGradientColorTertiary(isDark: Boolean): StateFlow<Boolean> = if (isDark) headerGradientColorTertiaryDark else headerGradientColorTertiaryLight
    fun getQsTilesColorTertiary(isDark: Boolean): StateFlow<Boolean> = if (isDark) qsTilesColorTertiaryDark else qsTilesColorTertiaryLight
    fun getInactiveTilesColorTertiary(isDark: Boolean): StateFlow<Boolean> = if (isDark) inactiveTilesColorTertiaryDark else inactiveTilesColorTertiaryLight
    fun getInactiveTilesColorPrimary(isDark: Boolean): StateFlow<Boolean> = if (isDark) inactiveTilesColorPrimaryDark else inactiveTilesColorPrimaryLight
    fun getSlidersColorTertiary(isDark: Boolean): StateFlow<Boolean> = if (isDark) slidersColorTertiaryDark else slidersColorTertiaryLight
    fun getMiscElementsColorTertiary(isDark: Boolean): StateFlow<Boolean> = if (isDark) miscElementsColorTertiaryDark else miscElementsColorTertiaryLight
    fun getClearAllColorTertiary(isDark: Boolean): StateFlow<Boolean> = if (isDark) clearAllColorTertiaryDark else clearAllColorTertiaryLight

    fun getSurfaceBgColorMode(isDark: Boolean): StateFlow<ComplicationArcMonetMode> = if (isDark) surfaceBgColorModeDark else surfaceBgColorModeLight
    fun getPanelContainerColorMode(isDark: Boolean): StateFlow<ComplicationArcMonetMode> = if (isDark) panelContainerColorModeDark else panelContainerColorModeLight
    fun getHeaderGradientColorMode(isDark: Boolean): StateFlow<ComplicationArcMonetMode> = if (isDark) headerGradientColorModeDark else headerGradientColorModeLight
    fun getQsTilesColorMode(isDark: Boolean): StateFlow<ComplicationArcMonetMode> = if (isDark) qsTilesColorModeDark else qsTilesColorModeLight
    fun getInactiveTilesColorMode(isDark: Boolean): StateFlow<ComplicationArcMonetMode> = if (isDark) inactiveTilesColorModeDark else inactiveTilesColorModeLight
    fun getSlidersColorMode(isDark: Boolean): StateFlow<ComplicationArcMonetMode> = if (isDark) slidersColorModeDark else slidersColorModeLight
    fun getMiscElementsColorMode(isDark: Boolean): StateFlow<ComplicationArcMonetMode> = if (isDark) miscElementsColorModeDark else miscElementsColorModeLight
    fun getClearAllColorMode(isDark: Boolean): StateFlow<ComplicationArcMonetMode> = if (isDark) clearAllColorModeDark else clearAllColorModeLight

    fun getSurfaceBgHue(isDark: Boolean): StateFlow<Float> = if (isDark) surfaceBgHueDark else surfaceBgHueLight
    fun getSurfaceBgSat(isDark: Boolean): StateFlow<Float> = if (isDark) surfaceBgSatDark else surfaceBgSatLight
    fun getSurfaceBgVal(isDark: Boolean): StateFlow<Float> = if (isDark) surfaceBgValDark else surfaceBgValLight

    fun getPanelContainerHue(isDark: Boolean): StateFlow<Float> = if (isDark) panelContainerHueDark else panelContainerHueLight
    fun getPanelContainerSat(isDark: Boolean): StateFlow<Float> = if (isDark) panelContainerSatDark else panelContainerSatLight
    fun getPanelContainerVal(isDark: Boolean): StateFlow<Float> = if (isDark) panelContainerValDark else panelContainerValLight

    fun getHeaderGradientHue(isDark: Boolean): StateFlow<Float> = if (isDark) headerGradientHueDark else headerGradientHueLight
    fun getHeaderGradientSat(isDark: Boolean): StateFlow<Float> = if (isDark) headerGradientSatDark else headerGradientSatLight
    fun getHeaderGradientVal(isDark: Boolean): StateFlow<Float> = if (isDark) headerGradientValDark else headerGradientValLight

    fun getQsTilesHue(isDark: Boolean): StateFlow<Float> = if (isDark) qsTilesHueDark else qsTilesHueLight
    fun getQsTilesSat(isDark: Boolean): StateFlow<Float> = if (isDark) qsTilesSatDark else qsTilesSatLight
    fun getQsTilesVal(isDark: Boolean): StateFlow<Float> = if (isDark) qsTilesValDark else qsTilesValLight

    fun getInactiveTilesHue(isDark: Boolean): StateFlow<Float> = if (isDark) inactiveTilesHueDark else inactiveTilesHueLight
    fun getInactiveTilesSat(isDark: Boolean): StateFlow<Float> = if (isDark) inactiveTilesSatDark else inactiveTilesSatLight
    fun getInactiveTilesVal(isDark: Boolean): StateFlow<Float> = if (isDark) inactiveTilesValDark else inactiveTilesValLight

    fun getSlidersHue(isDark: Boolean): StateFlow<Float> = if (isDark) slidersHueDark else slidersHueLight
    fun getSlidersSat(isDark: Boolean): StateFlow<Float> = if (isDark) slidersSatDark else slidersSatLight
    fun getSlidersVal(isDark: Boolean): StateFlow<Float> = if (isDark) slidersValDark else slidersValLight

    fun getMiscElementsHue(isDark: Boolean): StateFlow<Float> = if (isDark) miscElementsHueDark else miscElementsHueLight
    fun getMiscElementsSat(isDark: Boolean): StateFlow<Float> = if (isDark) miscElementsSatDark else miscElementsSatLight
    fun getMiscElementsVal(isDark:Boolean): StateFlow<Float> = if (isDark) miscElementsValDark else miscElementsValLight

    fun getClearAllHue(isDark: Boolean): StateFlow<Float> = if (isDark) clearAllHueDark else clearAllHueLight
    fun getClearAllSat(isDark: Boolean): StateFlow<Float> = if (isDark) clearAllSatDark else clearAllSatLight
    fun getClearAllVal(isDark: Boolean): StateFlow<Float> = if (isDark) clearAllValDark else clearAllValLight

    // Surface Background Custom Color
    fun getSurfaceBgUseCustom(isDark: Boolean): StateFlow<Boolean> = if (isDark) surfaceBgUseCustomDark else surfaceBgUseCustomLight
    fun getSurfaceBgCustomColor(isDark: Boolean): StateFlow<Int> = if (isDark) surfaceBgCustomColorDark else surfaceBgCustomColorLight
    fun setSurfaceBgUseCustom(context: Context, isDark: Boolean, useCustom: Boolean) {
        if (isDark) _surfaceBgUseCustomDark.value = useCustom else _surfaceBgUseCustomLight.value = useCustom
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(if (isDark) KEY_ELEM_SURFACE_BG_USE_CUSTOM_DARK else KEY_ELEM_SURFACE_BG_USE_CUSTOM_LIGHT, useCustom).apply()
    }
    fun setSurfaceBgCustomColor(context: Context, isDark: Boolean, color: Int) {
        if (isDark) _surfaceBgCustomColorDark.value = color else _surfaceBgCustomColorLight.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(if (isDark) KEY_ELEM_SURFACE_BG_CUSTOM_COLOR_DARK else KEY_ELEM_SURFACE_BG_CUSTOM_COLOR_LIGHT, color).apply()
    }

    // Panel Containers Custom Color
    fun getPanelContainerUseCustom(isDark: Boolean): StateFlow<Boolean> = if (isDark) panelContainerUseCustomDark else panelContainerUseCustomLight
    fun getPanelContainerCustomColor(isDark: Boolean): StateFlow<Int> = if (isDark) panelContainerCustomColorDark else panelContainerCustomColorLight
    fun setPanelContainerUseCustom(context: Context, isDark: Boolean, useCustom: Boolean) {
        if (isDark) _panelContainerUseCustomDark.value = useCustom else _panelContainerUseCustomLight.value = useCustom
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(if (isDark) KEY_ELEM_PANEL_CONTAINER_USE_CUSTOM_DARK else KEY_ELEM_PANEL_CONTAINER_USE_CUSTOM_LIGHT, useCustom).apply()
    }
    fun setPanelContainerCustomColor(context: Context, isDark: Boolean, color: Int) {
        if (isDark) _panelContainerCustomColorDark.value = color else _panelContainerCustomColorLight.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(if (isDark) KEY_ELEM_PANEL_CONTAINER_CUSTOM_COLOR_DARK else KEY_ELEM_PANEL_CONTAINER_CUSTOM_COLOR_LIGHT, color).apply()
    }

    // Header Gradient Custom Color
    fun getHeaderGradientUseCustom(isDark: Boolean): StateFlow<Boolean> = if (isDark) headerGradientUseCustomDark else headerGradientUseCustomLight
    fun getHeaderGradientCustomColor(isDark: Boolean): StateFlow<Int> = if (isDark) headerGradientCustomColorDark else headerGradientCustomColorLight
    fun setHeaderGradientUseCustom(context: Context, isDark: Boolean, useCustom: Boolean) {
        if (isDark) _headerGradientUseCustomDark.value = useCustom else _headerGradientUseCustomLight.value = useCustom
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(if (isDark) KEY_ELEM_HEADER_GRADIENT_USE_CUSTOM_DARK else KEY_ELEM_HEADER_GRADIENT_USE_CUSTOM_LIGHT, useCustom).apply()
    }
    fun setHeaderGradientCustomColor(context: Context, isDark: Boolean, color: Int) {
        if (isDark) _headerGradientCustomColorDark.value = color else _headerGradientCustomColorLight.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(if (isDark) KEY_ELEM_HEADER_GRADIENT_CUSTOM_COLOR_DARK else KEY_ELEM_HEADER_GRADIENT_CUSTOM_COLOR_LIGHT, color).apply()
    }

    // Active QS Tiles Custom Color
    fun getQsTilesUseCustom(isDark: Boolean): StateFlow<Boolean> = if (isDark) qsTilesUseCustomDark else qsTilesUseCustomLight
    fun getQsTilesCustomColor(isDark: Boolean): StateFlow<Int> = if (isDark) qsTilesCustomColorDark else qsTilesCustomColorLight
    fun setQsTilesUseCustom(context: Context, isDark: Boolean, useCustom: Boolean) {
        if (isDark) _qsTilesUseCustomDark.value = useCustom else _qsTilesUseCustomLight.value = useCustom
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(if (isDark) KEY_ELEM_QS_TILES_USE_CUSTOM_DARK else KEY_ELEM_QS_TILES_USE_CUSTOM_LIGHT, useCustom).apply()
    }
    fun setQsTilesCustomColor(context: Context, isDark: Boolean, color: Int) {
        if (isDark) _qsTilesCustomColorDark.value = color else _qsTilesCustomColorLight.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(if (isDark) KEY_ELEM_QS_TILES_CUSTOM_COLOR_DARK else KEY_ELEM_QS_TILES_CUSTOM_COLOR_LIGHT, color).apply()
    }

    // Inactive QS Tiles Custom Color
    fun getInactiveTilesUseCustom(isDark: Boolean): StateFlow<Boolean> = if (isDark) inactiveTilesUseCustomDark else inactiveTilesUseCustomLight
    fun getInactiveTilesCustomColor(isDark: Boolean): StateFlow<Int> = if (isDark) inactiveTilesCustomColorDark else inactiveTilesCustomColorLight
    fun setInactiveTilesUseCustom(context: Context, isDark: Boolean, useCustom: Boolean) {
        if (isDark) _inactiveTilesUseCustomDark.value = useCustom else _inactiveTilesUseCustomLight.value = useCustom
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(if (isDark) KEY_ELEM_INACTIVE_TILES_USE_CUSTOM_DARK else KEY_ELEM_INACTIVE_TILES_USE_CUSTOM_LIGHT, useCustom).apply()
    }
    fun setInactiveTilesCustomColor(context: Context, isDark: Boolean, color: Int) {
        if (isDark) _inactiveTilesCustomColorDark.value = color else _inactiveTilesCustomColorLight.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(if (isDark) KEY_ELEM_INACTIVE_TILES_CUSTOM_COLOR_DARK else KEY_ELEM_INACTIVE_TILES_CUSTOM_COLOR_LIGHT, color).apply()
    }

    // Sliders Custom Color
    fun getSlidersUseCustom(isDark: Boolean): StateFlow<Boolean> = if (isDark) slidersUseCustomDark else slidersUseCustomLight
    fun getSlidersCustomColor(isDark: Boolean): StateFlow<Int> = if (isDark) slidersCustomColorDark else slidersCustomColorLight
    fun setSlidersUseCustom(context: Context, isDark: Boolean, useCustom: Boolean) {
        if (isDark) _slidersUseCustomDark.value = useCustom else _slidersUseCustomLight.value = useCustom
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(if (isDark) KEY_ELEM_SLIDERS_USE_CUSTOM_DARK else KEY_ELEM_SLIDERS_USE_CUSTOM_LIGHT, useCustom).apply()
    }
    fun setSlidersCustomColor(context: Context, isDark: Boolean, color: Int) {
        if (isDark) _slidersCustomColorDark.value = color else _slidersCustomColorLight.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(if (isDark) KEY_ELEM_SLIDERS_CUSTOM_COLOR_DARK else KEY_ELEM_SLIDERS_CUSTOM_COLOR_LIGHT, color).apply()
    }

    // Misc Elements Custom Color
    fun getMiscElementsUseCustom(isDark: Boolean): StateFlow<Boolean> = if (isDark) miscElementsUseCustomDark else miscElementsUseCustomLight
    fun getMiscElementsCustomColor(isDark: Boolean): StateFlow<Int> = if (isDark) miscElementsCustomColorDark else miscElementsCustomColorLight
    fun setMiscElementsUseCustom(context: Context, isDark: Boolean, useCustom: Boolean) {
        if (isDark) _miscElementsUseCustomDark.value = useCustom else _miscElementsUseCustomLight.value = useCustom
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(if (isDark) KEY_ELEM_MISC_ELEMENTS_USE_CUSTOM_DARK else KEY_ELEM_MISC_ELEMENTS_USE_CUSTOM_LIGHT, useCustom).apply()
    }
    fun setMiscElementsCustomColor(context: Context, isDark: Boolean, color: Int) {
        if (isDark) _miscElementsCustomColorDark.value = color else _miscElementsCustomColorLight.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(if (isDark) KEY_ELEM_MISC_ELEMENTS_CUSTOM_COLOR_DARK else KEY_ELEM_MISC_ELEMENTS_CUSTOM_COLOR_LIGHT, color).apply()
    }

    // Clear All Custom Color
    fun getClearAllUseCustom(isDark: Boolean): StateFlow<Boolean> = if (isDark) clearAllUseCustomDark else clearAllUseCustomLight
    fun getClearAllCustomColor(isDark: Boolean): StateFlow<Int> = if (isDark) clearAllCustomColorDark else clearAllCustomColorLight
    fun setClearAllUseCustom(context: Context, isDark: Boolean, useCustom: Boolean) {
        if (isDark) _clearAllUseCustomDark.value = useCustom else _clearAllUseCustomLight.value = useCustom
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(if (isDark) KEY_ELEM_CLEAR_ALL_USE_CUSTOM_DARK else KEY_ELEM_CLEAR_ALL_USE_CUSTOM_LIGHT, useCustom).apply()
    }
    fun setClearAllCustomColor(context: Context, isDark: Boolean, color: Int) {
        if (isDark) _clearAllCustomColorDark.value = color else _clearAllCustomColorLight.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(if (isDark) KEY_ELEM_CLEAR_ALL_CUSTOM_COLOR_DARK else KEY_ELEM_CLEAR_ALL_CUSTOM_COLOR_LIGHT, color).apply()
    }

    // Active Complication Arcs Getters & Setters
    fun getActiveCompArcMode(isDark: Boolean): StateFlow<ComplicationArcMonetMode> =
        if (isDark) activeCompArcModeDark else activeCompArcModeLight
    fun getActiveCompArcHue(isDark: Boolean): StateFlow<Float> =
        if (isDark) activeCompArcHueDark else activeCompArcHueLight
    fun getActiveCompArcSat(isDark: Boolean): StateFlow<Float> =
        if (isDark) activeCompArcSatDark else activeCompArcSatLight
    fun getActiveCompArcVal(isDark: Boolean): StateFlow<Float> =
        if (isDark) activeCompArcValDark else activeCompArcValLight
    fun getActiveCompArcUseCustom(isDark: Boolean): StateFlow<Boolean> =
        if (isDark) activeCompArcUseCustomDark else activeCompArcUseCustomLight
    fun getActiveCompArcCustomColor(isDark: Boolean): StateFlow<Int> =
        if (isDark) activeCompArcCustomColorDark else activeCompArcCustomColorLight

    fun setActiveCompArcMode(context: Context, isDark: Boolean, mode: ComplicationArcMonetMode) {
        if (isDark) _activeCompArcModeDark.value = mode else _activeCompArcModeLight.value = mode
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(if (isDark) KEY_ELEM_ACTIVE_COMP_ARC_MODE_DARK else KEY_ELEM_ACTIVE_COMP_ARC_MODE_LIGHT, mode.id).apply()
    }
    fun setActiveCompArcHsb(context: Context, isDark: Boolean, hue: Float, sat: Float, valFactor: Float) {
        if (isDark) {
            _activeCompArcHueDark.value = hue
            _activeCompArcSatDark.value = sat
            _activeCompArcValDark.value = valFactor
        } else {
            _activeCompArcHueLight.value = hue
            _activeCompArcSatLight.value = sat
            _activeCompArcValLight.value = valFactor
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(if (isDark) KEY_ELEM_ACTIVE_COMP_ARC_HUE_DARK else KEY_ELEM_ACTIVE_COMP_ARC_HUE_LIGHT, hue)
            .putFloat(if (isDark) KEY_ELEM_ACTIVE_COMP_ARC_SAT_DARK else KEY_ELEM_ACTIVE_COMP_ARC_SAT_LIGHT, sat)
            .putFloat(if (isDark) KEY_ELEM_ACTIVE_COMP_ARC_VAL_DARK else KEY_ELEM_ACTIVE_COMP_ARC_VAL_LIGHT, valFactor)
            .apply()
    }
    fun setActiveCompArcUseCustom(context: Context, isDark: Boolean, useCustom: Boolean) {
        if (isDark) _activeCompArcUseCustomDark.value = useCustom else _activeCompArcUseCustomLight.value = useCustom
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(if (isDark) KEY_ELEM_ACTIVE_COMP_ARC_USE_CUSTOM_DARK else KEY_ELEM_ACTIVE_COMP_ARC_USE_CUSTOM_LIGHT, useCustom).apply()
    }
    fun setActiveCompArcCustomColor(context: Context, isDark: Boolean, color: Int) {
        if (isDark) _activeCompArcCustomColorDark.value = color else _activeCompArcCustomColorLight.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(if (isDark) KEY_ELEM_ACTIVE_COMP_ARC_CUSTOM_COLOR_DARK else KEY_ELEM_ACTIVE_COMP_ARC_CUSTOM_COLOR_LIGHT, color).apply()
    }

    // Inactive Complication Arcs Getters & Setters
    fun getInactiveCompArcMode(isDark: Boolean): StateFlow<ComplicationArcMonetMode> =
        if (isDark) inactiveCompArcModeDark else inactiveCompArcModeLight
    fun getInactiveCompArcHue(isDark: Boolean): StateFlow<Float> =
        if (isDark) inactiveCompArcHueDark else inactiveCompArcHueLight
    fun getInactiveCompArcSat(isDark: Boolean): StateFlow<Float> =
        if (isDark) inactiveCompArcSatDark else inactiveCompArcSatLight
    fun getInactiveCompArcVal(isDark: Boolean): StateFlow<Float> =
        if (isDark) inactiveCompArcValDark else inactiveCompArcValLight
    fun getInactiveCompArcUseCustom(isDark: Boolean): StateFlow<Boolean> =
        if (isDark) inactiveCompArcUseCustomDark else inactiveCompArcUseCustomLight
    fun getInactiveCompArcCustomColor(isDark: Boolean): StateFlow<Int> =
        if (isDark) inactiveCompArcCustomColorDark else inactiveCompArcCustomColorLight

    fun setInactiveCompArcMode(context: Context, isDark: Boolean, mode: ComplicationArcMonetMode) {
        if (isDark) _inactiveCompArcModeDark.value = mode else _inactiveCompArcModeLight.value = mode
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(if (isDark) KEY_ELEM_INACTIVE_COMP_ARC_MODE_DARK else KEY_ELEM_INACTIVE_COMP_ARC_MODE_LIGHT, mode.id).apply()
    }
    fun setInactiveCompArcHsb(context: Context, isDark: Boolean, hue: Float, sat: Float, valFactor: Float) {
        if (isDark) {
            _inactiveCompArcHueDark.value = hue
            _inactiveCompArcSatDark.value = sat
            _inactiveCompArcValDark.value = valFactor
        } else {
            _inactiveCompArcHueLight.value = hue
            _inactiveCompArcSatLight.value = sat
            _inactiveCompArcValLight.value = valFactor
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(if (isDark) KEY_ELEM_INACTIVE_COMP_ARC_HUE_DARK else KEY_ELEM_INACTIVE_COMP_ARC_HUE_LIGHT, hue)
            .putFloat(if (isDark) KEY_ELEM_INACTIVE_COMP_ARC_SAT_DARK else KEY_ELEM_INACTIVE_COMP_ARC_SAT_LIGHT, sat)
            .putFloat(if (isDark) KEY_ELEM_INACTIVE_COMP_ARC_VAL_DARK else KEY_ELEM_INACTIVE_COMP_ARC_VAL_LIGHT, valFactor)
            .apply()
    }
    fun setInactiveCompArcUseCustom(context: Context, isDark: Boolean, useCustom: Boolean) {
        if (isDark) _inactiveCompArcUseCustomDark.value = useCustom else _inactiveCompArcUseCustomLight.value = useCustom
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(if (isDark) KEY_ELEM_INACTIVE_COMP_ARC_USE_CUSTOM_DARK else KEY_ELEM_INACTIVE_COMP_ARC_USE_CUSTOM_LIGHT, useCustom).apply()
    }
    fun setInactiveCompArcCustomColor(context: Context, isDark: Boolean, color: Int) {
        if (isDark) _inactiveCompArcCustomColorDark.value = color else _inactiveCompArcCustomColorLight.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(if (isDark) KEY_ELEM_INACTIVE_COMP_ARC_CUSTOM_COLOR_DARK else KEY_ELEM_INACTIVE_COMP_ARC_CUSTOM_COLOR_LIGHT, color).apply()
    }

    // Complication Arc Tracks Getters & Setters
    fun getCompArcTrackMode(isDark: Boolean): StateFlow<ComplicationArcMonetMode> =
        if (isDark) compArcTrackModeDark else compArcTrackModeLight
    fun getCompArcTrackHue(isDark: Boolean): StateFlow<Float> =
        if (isDark) compArcTrackHueDark else compArcTrackHueLight
    fun getCompArcTrackSat(isDark: Boolean): StateFlow<Float> =
        if (isDark) compArcTrackSatDark else compArcTrackSatLight
    fun getCompArcTrackVal(isDark: Boolean): StateFlow<Float> =
        if (isDark) compArcTrackValDark else compArcTrackValLight
    fun getCompArcTrackUseCustom(isDark: Boolean): StateFlow<Boolean> =
        if (isDark) compArcTrackUseCustomDark else compArcTrackUseCustomLight
    fun getCompArcTrackCustomColor(isDark: Boolean): StateFlow<Int> =
        if (isDark) compArcTrackCustomColorDark else compArcTrackCustomColorLight

    fun setCompArcTrackMode(context: Context, isDark: Boolean, mode: ComplicationArcMonetMode) {
        if (isDark) _compArcTrackModeDark.value = mode else _compArcTrackModeLight.value = mode
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(if (isDark) KEY_ELEM_COMP_ARC_TRACK_MODE_DARK else KEY_ELEM_COMP_ARC_TRACK_MODE_LIGHT, mode.id).apply()
    }
    fun setCompArcTrackHsb(context: Context, isDark: Boolean, hue: Float, sat: Float, valFactor: Float) {
        if (isDark) {
            _compArcTrackHueDark.value = hue
            _compArcTrackSatDark.value = sat
            _compArcTrackValDark.value = valFactor
        } else {
            _compArcTrackHueLight.value = hue
            _compArcTrackSatLight.value = sat
            _compArcTrackValLight.value = valFactor
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(if (isDark) KEY_ELEM_COMP_ARC_TRACK_HUE_DARK else KEY_ELEM_COMP_ARC_TRACK_HUE_LIGHT, hue)
            .putFloat(if (isDark) KEY_ELEM_COMP_ARC_TRACK_SAT_DARK else KEY_ELEM_COMP_ARC_TRACK_SAT_LIGHT, sat)
            .putFloat(if (isDark) KEY_ELEM_COMP_ARC_TRACK_VAL_DARK else KEY_ELEM_COMP_ARC_TRACK_VAL_LIGHT, valFactor)
            .apply()
    }
    fun setCompArcTrackUseCustom(context: Context, isDark: Boolean, useCustom: Boolean) {
        if (isDark) _compArcTrackUseCustomDark.value = useCustom else _compArcTrackUseCustomLight.value = useCustom
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(if (isDark) KEY_ELEM_COMP_ARC_TRACK_USE_CUSTOM_DARK else KEY_ELEM_COMP_ARC_TRACK_USE_CUSTOM_LIGHT, useCustom).apply()
    }
    fun setCompArcTrackCustomColor(context: Context, isDark: Boolean, color: Int) {
        if (isDark) _compArcTrackCustomColorDark.value = color else _compArcTrackCustomColorLight.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(if (isDark) KEY_ELEM_COMP_ARC_TRACK_CUSTOM_COLOR_DARK else KEY_ELEM_COMP_ARC_TRACK_CUSTOM_COLOR_LIGHT, color).apply()
    }

    // Header & Indicator Styles Getters & Setters (Indicator Icons, Battery Indicator, Header Date, Header Clock)
    fun getHeaderIndicatorsMode(isDark: Boolean): StateFlow<ComplicationArcMonetMode> =
        if (isDark) headerIndicatorsModeDark else headerIndicatorsModeLight
    fun getHeaderIndicatorsHue(isDark: Boolean): StateFlow<Float> =
        if (isDark) headerIndicatorsHueDark else headerIndicatorsHueLight
    fun getHeaderIndicatorsSat(isDark: Boolean): StateFlow<Float> =
        if (isDark) headerIndicatorsSatDark else headerIndicatorsSatLight
    fun getHeaderIndicatorsVal(isDark: Boolean): StateFlow<Float> =
        if (isDark) headerIndicatorsValDark else headerIndicatorsValLight
    fun getHeaderIndicatorsUseCustom(isDark: Boolean): StateFlow<Boolean> =
        if (isDark) headerIndicatorsUseCustomDark else headerIndicatorsUseCustomLight
    fun getHeaderIndicatorsCustomColor(isDark: Boolean): StateFlow<Int> =
        if (isDark) headerIndicatorsCustomColorDark else headerIndicatorsCustomColorLight

    fun setHeaderIndicatorsMode(context: Context, isDark: Boolean, mode: ComplicationArcMonetMode) {
        if (isDark) _headerIndicatorsModeDark.value = mode else _headerIndicatorsModeLight.value = mode
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(if (isDark) KEY_ELEM_HEADER_INDICATORS_MODE_DARK else KEY_ELEM_HEADER_INDICATORS_MODE_LIGHT, mode.id).apply()
    }
    fun setHeaderIndicatorsHsb(context: Context, isDark: Boolean, hue: Float, sat: Float, valFactor: Float) {
        if (isDark) {
            _headerIndicatorsHueDark.value = hue
            _headerIndicatorsSatDark.value = sat
            _headerIndicatorsValDark.value = valFactor
        } else {
            _headerIndicatorsHueLight.value = hue
            _headerIndicatorsSatLight.value = sat
            _headerIndicatorsValLight.value = valFactor
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(if (isDark) KEY_ELEM_HEADER_INDICATORS_HUE_DARK else KEY_ELEM_HEADER_INDICATORS_HUE_LIGHT, hue)
            .putFloat(if (isDark) KEY_ELEM_HEADER_INDICATORS_SAT_DARK else KEY_ELEM_HEADER_INDICATORS_SAT_LIGHT, sat)
            .putFloat(if (isDark) KEY_ELEM_HEADER_INDICATORS_VAL_DARK else KEY_ELEM_HEADER_INDICATORS_VAL_LIGHT, valFactor)
            .apply()
    }
    fun setHeaderIndicatorsUseCustom(context: Context, isDark: Boolean, useCustom: Boolean) {
        if (isDark) _headerIndicatorsUseCustomDark.value = useCustom else _headerIndicatorsUseCustomLight.value = useCustom
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(if (isDark) KEY_ELEM_HEADER_INDICATORS_USE_CUSTOM_DARK else KEY_ELEM_HEADER_INDICATORS_USE_CUSTOM_LIGHT, useCustom).apply()
    }
    fun setHeaderIndicatorsCustomColor(context: Context, isDark: Boolean, color: Int) {
        if (isDark) _headerIndicatorsCustomColorDark.value = color else _headerIndicatorsCustomColorLight.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(if (isDark) KEY_ELEM_HEADER_INDICATORS_CUSTOM_COLOR_DARK else KEY_ELEM_HEADER_INDICATORS_CUSTOM_COLOR_LIGHT, color).apply()
    }

    fun syncElementColors(context: Context, fromDark: Boolean) {
        val toDark = !fromDark
        setSurfaceBgColorMode(context, toDark, getSurfaceBgColorMode(fromDark).value)
        setPanelContainerColorMode(context, toDark, getPanelContainerColorMode(fromDark).value)
        setHeaderGradientColorMode(context, toDark, getHeaderGradientColorMode(fromDark).value)
        setQsTilesColorMode(context, toDark, getQsTilesColorMode(fromDark).value)
        setInactiveTilesColorMode(context, toDark, getInactiveTilesColorMode(fromDark).value)
        setSlidersColorMode(context, toDark, getSlidersColorMode(fromDark).value)
        setMiscElementsColorMode(context, toDark, getMiscElementsColorMode(fromDark).value)
        setClearAllColorMode(context, toDark, getClearAllColorMode(fromDark).value)

        setSurfaceBgHsb(context, toDark, getSurfaceBgHue(fromDark).value, getSurfaceBgSat(fromDark).value, getSurfaceBgVal(fromDark).value)
        setPanelContainerHsb(context, toDark, getPanelContainerHue(fromDark).value, getPanelContainerSat(fromDark).value, getPanelContainerVal(fromDark).value)
        setHeaderGradientHsb(context, toDark, getHeaderGradientHue(fromDark).value, getHeaderGradientSat(fromDark).value, getHeaderGradientVal(fromDark).value)
        setQsTilesHsb(context, toDark, getQsTilesHue(fromDark).value, getQsTilesSat(fromDark).value, getQsTilesVal(fromDark).value)
        setInactiveTilesHsb(context, toDark, getInactiveTilesHue(fromDark).value, getInactiveTilesSat(fromDark).value, getInactiveTilesVal(fromDark).value)
        setSlidersHsb(context, toDark, getSlidersHue(fromDark).value, getSlidersSat(fromDark).value, getSlidersVal(fromDark).value)
        setMiscElementsHsb(context, toDark, getMiscElementsHue(fromDark).value, getMiscElementsSat(fromDark).value, getMiscElementsVal(fromDark).value)
        setClearAllHsb(context, toDark, getClearAllHue(fromDark).value, getClearAllSat(fromDark).value, getClearAllVal(fromDark).value)

        setSurfaceBgUseCustom(context, toDark, getSurfaceBgUseCustom(fromDark).value)
        setSurfaceBgCustomColor(context, toDark, getSurfaceBgCustomColor(fromDark).value)
        setPanelContainerUseCustom(context, toDark, getPanelContainerUseCustom(fromDark).value)
        setPanelContainerCustomColor(context, toDark, getPanelContainerCustomColor(fromDark).value)
        setHeaderGradientUseCustom(context, toDark, getHeaderGradientUseCustom(fromDark).value)
        setHeaderGradientCustomColor(context, toDark, getHeaderGradientCustomColor(fromDark).value)
        setQsTilesUseCustom(context, toDark, getQsTilesUseCustom(fromDark).value)
        setQsTilesCustomColor(context, toDark, getQsTilesCustomColor(fromDark).value)
        setInactiveTilesUseCustom(context, toDark, getInactiveTilesUseCustom(fromDark).value)
        setInactiveTilesCustomColor(context, toDark, getInactiveTilesCustomColor(fromDark).value)
        setSlidersUseCustom(context, toDark, getSlidersUseCustom(fromDark).value)
        setSlidersCustomColor(context, toDark, getSlidersCustomColor(fromDark).value)
        setMiscElementsUseCustom(context, toDark, getMiscElementsUseCustom(fromDark).value)
        setMiscElementsCustomColor(context, toDark, getMiscElementsCustomColor(fromDark).value)
        setClearAllUseCustom(context, toDark, getClearAllUseCustom(fromDark).value)
        setClearAllCustomColor(context, toDark, getClearAllCustomColor(fromDark).value)

        setActiveCompArcMode(context, toDark, getActiveCompArcMode(fromDark).value)
        setActiveCompArcHsb(context, toDark, getActiveCompArcHue(fromDark).value, getActiveCompArcSat(fromDark).value, getActiveCompArcVal(fromDark).value)
        setActiveCompArcUseCustom(context, toDark, getActiveCompArcUseCustom(fromDark).value)
        setActiveCompArcCustomColor(context, toDark, getActiveCompArcCustomColor(fromDark).value)

        setInactiveCompArcMode(context, toDark, getInactiveCompArcMode(fromDark).value)
        setInactiveCompArcHsb(context, toDark, getInactiveCompArcHue(fromDark).value, getInactiveCompArcSat(fromDark).value, getInactiveCompArcVal(fromDark).value)
        setInactiveCompArcUseCustom(context, toDark, getInactiveCompArcUseCustom(fromDark).value)
        setInactiveCompArcCustomColor(context, toDark, getInactiveCompArcCustomColor(fromDark).value)

        setCompArcTrackMode(context, toDark, getCompArcTrackMode(fromDark).value)
        setCompArcTrackHsb(context, toDark, getCompArcTrackHue(fromDark).value, getCompArcTrackSat(fromDark).value, getCompArcTrackVal(fromDark).value)
        setCompArcTrackUseCustom(context, toDark, getCompArcTrackUseCustom(fromDark).value)
        setCompArcTrackCustomColor(context, toDark, getCompArcTrackCustomColor(fromDark).value)

        setHeaderIndicatorsMode(context, toDark, getHeaderIndicatorsMode(fromDark).value)
        setHeaderIndicatorsHsb(context, toDark, getHeaderIndicatorsHue(fromDark).value, getHeaderIndicatorsSat(fromDark).value, getHeaderIndicatorsVal(fromDark).value)
        setHeaderIndicatorsUseCustom(context, toDark, getHeaderIndicatorsUseCustom(fromDark).value)
        setHeaderIndicatorsCustomColor(context, toDark, getHeaderIndicatorsCustomColor(fromDark).value)
    }

    fun setShowQsTileGradient(context: Context, enabled: Boolean) {
        _showQsTileGradient.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SHOW_QS_TILE_GRADIENT, enabled)
            .putBoolean(getStyleKey(KEY_SHOW_QS_TILE_GRADIENT), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQsTileLabelFontSize(context: Context, size: Float) {
        _qsTileLabelFontSize.value = size
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_QS_TILE_LABEL_FONT_SIZE, size)
            .putFloat(getStyleKey(KEY_QS_TILE_LABEL_FONT_SIZE), size)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setQsTileSubtitleFontSize(context: Context, size: Float) {
        _qsTileSubtitleFontSize.value = size
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_QS_TILE_SUBTITLE_FONT_SIZE, size)
            .putFloat(getStyleKey(KEY_QS_TILE_SUBTITLE_FONT_SIZE), size)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setHideDateInExpanded(context: Context, hide: Boolean) {
        _hideDateInExpanded.value = hide
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_HIDE_DATE_IN_EXPANDED, hide)
            .putBoolean(getStyleKey(KEY_HIDE_DATE_IN_EXPANDED), hide)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setDisableLabelsInExpanded(context: Context, disabled: Boolean) {
        _disableLabelsInExpanded.value = disabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_DISABLE_LABELS_IN_EXPANDED, disabled)
            .putBoolean(getStyleKey(KEY_DISABLE_LABELS_IN_EXPANDED), disabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun isFeaturePinned(featureId: String): Boolean = _pinnedFeatures.value.contains(featureId)

    fun toggleFeaturePinned(context: Context, featureId: String): Boolean {
        val current = _pinnedFeatures.value.toMutableList()
        val isNowPinned = if (current.contains(featureId)) {
            current.remove(featureId)
            false
        } else {
            current.add(0, featureId)
            true
        }
        android.util.Log.d("PanelPreferences", "Feature $featureId pinned: $isNowPinned")
        _pinnedFeatures.value = current.toList()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_PINNED_FEATURES, current.toSet()).apply()
        android.util.Log.d("PanelPreferences", "New pinned list: $current")
        return isNowPinned
    }

    fun setPinnedFeatures(context: Context, featureIds: List<String>) {
        _pinnedFeatures.value = featureIds
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_PINNED_FEATURES, featureIds.toSet()).apply()
    }

    fun isFeatureHidden(featureId: String): Boolean = _hiddenFeatures.value.contains(featureId)

    fun toggleFeatureHidden(context: Context, featureId: String): Boolean {
        val current = _hiddenFeatures.value.toMutableList()
        val isNowHidden = if (current.contains(featureId)) {
            current.remove(featureId)
            false
        } else {
            current.add(0, featureId)
            true
        }
        _hiddenFeatures.value = current.toList()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_HIDDEN_FEATURES, current.toSet()).apply()
        return isNowHidden
    }

    fun hideFeature(context: Context, featureId: String) {
        if (!_hiddenFeatures.value.contains(featureId)) {
            toggleFeatureHidden(context, featureId)
        }
    }

    fun unhideFeature(context: Context, featureId: String) {
        val current = _hiddenFeatures.value.toMutableList()
        if (current.remove(featureId)) {
            _hiddenFeatures.value = current.toList()
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putStringSet(KEY_HIDDEN_FEATURES, current.toSet()).apply()
        }
    }

    fun setHiddenFeatures(context: Context, featureIds: List<String>) {
        _hiddenFeatures.value = featureIds.distinct()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_HIDDEN_FEATURES, featureIds.toSet()).apply()
    }

    fun unhideAllFeatures(context: Context) {
        setHiddenFeatures(context, emptyList())
    }

    fun setWavyThickness(context: Context, value: Float) {
        _wavyThickness.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_WAVY_THICKNESS, value).apply()
    }

    fun setWavyWobbliness(context: Context, value: Float) {
        _wavyWobbliness.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_WAVY_WOBBLINESS, value).apply()
    }

    fun setWavyWavelength(context: Context, value: Float) {
        _wavyWavelength.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_WAVY_WAVELENGTH, value).apply()
    }

    fun setWavyThumbRadius(context: Context, value: Float) {
        _wavyThumbRadius.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_WAVY_THUMB_RADIUS, value).apply()
    }

    fun setWavyThumbHeight(context: Context, value: Float) {
        _wavyThumbHeight.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_WAVY_THUMB_HEIGHT, value).apply()
    }

    fun setWavyThumbLength(context: Context, value: Float) {
        _wavyThumbLength.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_WAVY_THUMB_LENGTH, value).apply()
    }

    fun setWavySpeed(context: Context, value: Int) {
        _wavySpeed.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_WAVY_SPEED, value).apply()
    }

    fun setSliderInactiveTrackThickness(context: Context, value: Float) {
        _sliderInactiveTrackThickness.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_SLIDER_INACTIVE_TRACK_THICKNESS, value).apply()
    }

    fun setSliderCornerRadius(context: Context, value: Float) {
        _sliderCornerRadius.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_SLIDER_CORNER_RADIUS, value).apply()
    }

    fun setA12InactiveTrackThickness(context: Context, value: Float) {
        _a12InactiveTrackThickness.value = value
        _sliderInactiveTrackThickness.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_A12_INACTIVE_THICKNESS, value)
            .putFloat(KEY_SLIDER_INACTIVE_TRACK_THICKNESS, value)
            .apply()
    }

    fun setA12CornerRadius(context: Context, value: Float) {
        _a12CornerRadius.value = value
        _sliderCornerRadius.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_A12_CORNER_RADIUS, value)
            .putFloat(KEY_SLIDER_CORNER_RADIUS, value)
            .apply()
    }

    fun setWavyInactiveTrackThickness(context: Context, value: Float) {
        _wavyInactiveTrackThickness.value = value
        _sliderInactiveTrackThickness.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_WAVY_INACTIVE_THICKNESS, value)
            .putFloat(KEY_SLIDER_INACTIVE_TRACK_THICKNESS, value)
            .apply()
    }

    fun setWavyCornerRadius(context: Context, value: Float) {
        _wavyCornerRadius.value = value
        _sliderCornerRadius.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_WAVY_CORNER_RADIUS, value)
            .putFloat(KEY_SLIDER_CORNER_RADIUS, value)
            .apply()
    }

    fun setStraightThickness(context: Context, value: Float) {
        _straightThickness.value = value
        _wavyThickness.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_STRAIGHT_THICKNESS, value)
            .putFloat(KEY_WAVY_THICKNESS, value)
            .apply()
    }

    fun setStraightInactiveTrackThickness(context: Context, value: Float) {
        _straightInactiveTrackThickness.value = value
        _sliderInactiveTrackThickness.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_STRAIGHT_INACTIVE_THICKNESS, value)
            .putFloat(KEY_SLIDER_INACTIVE_TRACK_THICKNESS, value)
            .apply()
    }

    fun setStraightCornerRadius(context: Context, value: Float) {
        _straightCornerRadius.value = value
        _sliderCornerRadius.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_STRAIGHT_CORNER_RADIUS, value)
            .putFloat(KEY_SLIDER_CORNER_RADIUS, value)
            .apply()
    }

    fun setStraightThumbRadius(context: Context, value: Float) {
        _straightThumbRadius.value = value
        _wavyThumbRadius.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_STRAIGHT_THUMB_RADIUS, value)
            .putFloat(KEY_WAVY_THUMB_RADIUS, value)
            .apply()
    }

    fun setStraightThumbHeight(context: Context, value: Float) {
        _straightThumbHeight.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_STRAIGHT_THUMB_HEIGHT, value).apply()
    }

    fun setStraightThumbLength(context: Context, value: Float) {
        _straightThumbLength.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_STRAIGHT_THUMB_LENGTH, value).apply()
    }

    fun setM3TrackHeight(context: Context, value: Float) {
        _m3TrackHeight.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_M3_TRACK_HEIGHT, value).apply()
    }

    fun setM3InactiveTrackHeight(context: Context, value: Float) {
        _m3InactiveTrackHeight.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_M3_INACTIVE_TRACK_HEIGHT, value).apply()
    }

    fun setM3OuterCornerRadius(context: Context, value: Float) {
        _m3OuterCornerRadius.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_M3_OUTER_CORNER_RADIUS, value).apply()
    }

    fun setM3InnerCornerRadius(context: Context, value: Float) {
        _m3InnerCornerRadius.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_M3_INNER_CORNER_RADIUS, value).apply()
    }

    fun setM3ThumbWidth(context: Context, value: Float) {
        _m3ThumbWidth.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_M3_THUMB_WIDTH, value).apply()
    }

    fun setM3ThumbHeight(context: Context, value: Float) {
        _m3ThumbHeight.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_M3_THUMB_HEIGHT, value).apply()
    }

    fun setM3ThumbGap(context: Context, value: Float) {
        _m3ThumbGap.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KEY_M3_THUMB_GAP, value).apply()
    }

    fun setM3ShowStopIndicator(context: Context, enabled: Boolean) {
        _m3ShowStopIndicator.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_M3_SHOW_STOP_INDICATOR, enabled).apply()
    }

    fun resetWavyParamsToDefault(context: Context) {
        _wavyThickness.value = 4.0f
        _wavyWobbliness.value = 3.5f
        _wavyWavelength.value = 26.0f
        _wavyThumbRadius.value = 6.0f
        _wavyThumbHeight.value = 12.0f
        _wavyThumbLength.value = 12.0f
        _wavySpeed.value = 1300
        _sliderInactiveTrackThickness.value = null
        _sliderCornerRadius.value = 19.0f
        _a12InactiveTrackThickness.value = 38.0f
        _a12CornerRadius.value = 19.0f
        _wavyInactiveTrackThickness.value = 4.0f
        _wavyCornerRadius.value = 4.0f
        _straightThickness.value = 4.0f
        _straightInactiveTrackThickness.value = 4.0f
        _straightCornerRadius.value = 4.0f
        _straightThumbRadius.value = 6.0f
        _straightThumbHeight.value = 12.0f
        _straightThumbLength.value = 12.0f
        _m3TrackHeight.value = 16.0f
        _m3InactiveTrackHeight.value = 16.0f
        _m3OuterCornerRadius.value = 8.0f
        _m3InnerCornerRadius.value = 2.0f
        _m3ThumbWidth.value = 4.0f
        _m3ThumbHeight.value = 34.0f
        _m3ThumbGap.value = 4.0f
        _m3ShowStopIndicator.value = true
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_WAVY_THICKNESS, 4.0f)
            .putFloat(KEY_WAVY_WOBBLINESS, 3.5f)
            .putFloat(KEY_WAVY_WAVELENGTH, 26.0f)
            .putFloat(KEY_WAVY_THUMB_RADIUS, 6.0f)
            .putFloat(KEY_WAVY_THUMB_HEIGHT, 12.0f)
            .putFloat(KEY_WAVY_THUMB_LENGTH, 12.0f)
            .putInt(KEY_WAVY_SPEED, 1300)
            .remove(KEY_SLIDER_INACTIVE_TRACK_THICKNESS)
            .putFloat(KEY_SLIDER_CORNER_RADIUS, 19.0f)
            .putFloat(KEY_A12_INACTIVE_THICKNESS, 38.0f)
            .putFloat(KEY_A12_CORNER_RADIUS, 19.0f)
            .putFloat(KEY_WAVY_INACTIVE_THICKNESS, 4.0f)
            .putFloat(KEY_WAVY_CORNER_RADIUS, 4.0f)
            .putFloat(KEY_STRAIGHT_THICKNESS, 4.0f)
            .putFloat(KEY_STRAIGHT_INACTIVE_THICKNESS, 4.0f)
            .putFloat(KEY_STRAIGHT_CORNER_RADIUS, 4.0f)
            .putFloat(KEY_STRAIGHT_THUMB_RADIUS, 6.0f)
            .putFloat(KEY_STRAIGHT_THUMB_HEIGHT, 12.0f)
            .putFloat(KEY_STRAIGHT_THUMB_LENGTH, 12.0f)
            .putFloat(KEY_M3_TRACK_HEIGHT, 16.0f)
            .putFloat(KEY_M3_INACTIVE_TRACK_HEIGHT, 16.0f)
            .putFloat(KEY_M3_OUTER_CORNER_RADIUS, 8.0f)
            .putFloat(KEY_M3_INNER_CORNER_RADIUS, 2.0f)
            .putFloat(KEY_M3_THUMB_WIDTH, 4.0f)
            .putFloat(KEY_M3_THUMB_HEIGHT, 34.0f)
            .putFloat(KEY_M3_THUMB_GAP, 4.0f)
            .putBoolean(KEY_M3_SHOW_STOP_INDICATOR, true)
            .apply()
    }

    fun setPanelGlobalCornerEnabled(context: Context, enabled: Boolean) {
        _panelGlobalCornerEnabled.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_PANEL_GLOBAL_CORNER_ENABLED, enabled)
            .putBoolean(getStyleKey(KEY_PANEL_GLOBAL_CORNER_ENABLED), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
        if (enabled) {
            setPanelInnerCorner(context, _panelOuterCorner.value)
        }
    }

    fun setEnableLegacyTileShapes(context: Context, enabled: Boolean) {
        _enableLegacyTileShapes.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLE_LEGACY_TILE_SHAPES, enabled)
            .putBoolean(getStyleKey(KEY_ENABLE_LEGACY_TILE_SHAPES), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setPanelOuterCorner(context: Context, value: Float) {
        _panelOuterCorner.value = value
        _qsBackgroundCorner.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_PANEL_OUTER_CORNER, value)
            .putFloat(KEY_QS_BACKGROUND_CORNER, value)
            .putFloat(getStyleKey(KEY_PANEL_OUTER_CORNER), value)
            .putFloat(getStyleKey(KEY_QS_BACKGROUND_CORNER), value)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
        if (_panelGlobalCornerEnabled.value) {
            _panelInnerCorner.value = value
            prefs.edit()
                .putFloat(KEY_PANEL_INNER_CORNER, value)
                .putFloat(getStyleKey(KEY_PANEL_INNER_CORNER), value)
                .apply()
        }
    }

    fun setPanelInnerCorner(context: Context, value: Float) {
        _panelInnerCorner.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_PANEL_INNER_CORNER, value)
            .putFloat(getStyleKey(KEY_PANEL_INNER_CORNER), value)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setPanelSidePadding(context: Context, value: Float) {
        val clamped = value.coerceIn(0f, 32f)
        _panelSidePadding.value = clamped
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_PANEL_SIDE_PADDING, clamped)
            .putFloat(getStyleKey(KEY_PANEL_SIDE_PADDING), clamped)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun setRemoveNotificationSpacing(context: Context, enabled: Boolean) {
        _removeNotificationSpacing.value = enabled
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_REMOVE_NOTIFICATION_SPACING, enabled)
            .putBoolean(getStyleKey(KEY_REMOVE_NOTIFICATION_SPACING), enabled)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    fun exportSettingsJson(context: Context): String {
        return exportAllPrefsToJson(context).toString(2)
    }

    fun exportAllPrefsToJson(context: Context): org.json.JSONObject {
        init(context)
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = org.json.JSONObject()

        // Include all existing persisted keys first (including all style_<id>_* keys across styles)
        for ((key, value) in prefs.all) {
            if (key == "root_access_granted" || key == "firebase_appcheck_debug_token") continue
            when (value) {
                is Boolean -> json.put(key, value)
                is Int -> json.put(key, value)
                is Long -> json.put(key, value)
                is Float -> json.put(key, value.toDouble())
                is String -> json.put(key, value)
                is Set<*> -> {
                    val array = org.json.JSONArray()
                    value.forEach { array.put(it.toString()) }
                    json.put(key, array)
                }
            }
        }

        // Explicitly ensure every current PanelPreferences setting (including untouched defaults & active style keys) is present
        populateAllSettingsToJson(appCtx, json)
        return json
    }

    private val INT_BASE_KEYS = setOf(
        KEY_QQS_TILE_SIZE,
        KEY_QQS_TILE_COUNT,
        KEY_QQS_ROW_COUNT,
        KEY_CLEAR_ALL_FAB_SIZE,
        KEY_CLEAR_ALL_ICON_SIZE,
        KEY_QQS_2X1_TILE_HEIGHT_DP,
        KEY_ADVANCED_ADDITIONAL_ROWS,
        KEY_WAVY_SPEED,
        KEY_MIN_BRIGHTNESS,
        KEY_MAX_BRIGHTNESS,
        KEY_DETECTOR_COOLDOWN_MS,
        KEY_PANEL_REPLACEMENT_DELAY_MS,
        KEY_HEADS_UP_TIMEOUT_SECONDS,
        KEY_HEADS_UP_CORNER_RADIUS,
        KEY_HEADS_UP_ELEVATION,
        KEY_HEADS_UP_TOP_MARGIN,
        KEY_HEADS_UP_SNOOZE_DURATION_MINUTES,
        KEY_QS_BACKGROUND_COLOR,
        KEY_QS_PANEL_BACKGROUND_COLOR,
        "caffeine_default_timeout"
    )

    private val THEME_MANAGED_KEYS = setOf(
        // Panel Style / Background / Blur
        KEY_PANEL_STYLE,
        KEY_ANDROID_OREO_STYLE,
        KEY_QS_BACKGROUND_CORNER,
        KEY_ENABLE_CONTAINER_BLUR,
        KEY_BLUR_ONLY_BEHIND_QS_CARD,
        KEY_ENABLE_NOTIFICATION_BLUR,
        KEY_CONTAINER_BLUR_SENSITIVITY_DP,
        KEY_CONTAINER_BLUR_TRANSPARENCY,
        KEY_QS_BLUR_TRANSPARENCY,
        KEY_NOTIFICATION_BLUR_TRANSPARENCY,
        KEY_GLASS_BACKDROP_MODE,
        KEY_ENABLE_GLASS_REFRACTION,
        KEY_GLASS_REFRACTION_SENSITIVITY,
        KEY_GLASS_BEVEL_SENSITIVITY,
        KEY_REFRACTION_STYLE,
        KEY_GLASS_PERFORMANCE_MODE,
        KEY_DIAMOND_CROSSED_CUT,
    ) + RefractionStyle.entries.flatMap { st ->
        listOf(
            "glass_refraction_sens_${st.id}",
            "glass_refraction_scale_${st.id}",
            "glass_refraction_dispersion_${st.id}",
            "glass_refraction_param_${st.id}"
        )
    }.toSet() + setOf(
        // Grid / QQS / Tiles / Fonts / Labels
        KEY_GRID_LAYOUT,
        KEY_QQS_TILE_SIZE,
        KEY_QQS_TILE_COUNT,
        KEY_QQS_CUSTOM_TILE_IDS,
        KEY_QQS_CUSTOM_LAYOUT_ENABLED,
        KEY_QQS_TILE_CELL_SPANS,
        KEY_QQS_ADVANCED_TILE_POSITIONS,
        KEY_QQS_ROW_COUNT,
        KEY_QQS_PAGE_ROW_HEIGHTS,
        KEY_QQS_PAGE_LAYER_ORDERS,
        KEY_QQS_GLOBAL_TILE_SETTINGS,
        KEY_QS_LANDSCAPE_LAYOUT,
        KEY_ENABLE_QQS_HORIZONTAL_SCROLL,
        KEY_EXPERIMENTAL_ADVANCED_EDIT_MODE,
        KEY_TILE_CELL_SPANS,
        KEY_LARGE_TILE_STYLES,
        KEY_GLOBAL_TILE_STYLE,
        KEY_TILE_CUSTOM_SHAPES,
        KEY_TILE_CUSTOM_INACTIVE_SHAPES,
        KEY_REPLACE_XML_WITH_ROUNDED_SHAPE,
        KEY_GLOBAL_TILE_ACTIVE_CORNER_DP,
        KEY_GLOBAL_TILE_INACTIVE_CORNER_DP,
        KEY_TILE_CORNER_STYLES,
        KEY_TILE_INSIDE_STYLES,
        KEY_QQS_LARGE_TILE_STYLES,
        KEY_QQS_TILE_CUSTOM_SHAPES,
        KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES,
        KEY_QQS_TILE_CORNER_STYLES,
        KEY_QQS_TILE_INSIDE_STYLES,
        KEY_TILE_INSIDE_ICON_POSITION,
        KEY_TILE_ICON_BG_ENABLED,
        KEY_TILE_ICON_BG_USE_ROUNDED,
        KEY_TILE_ICON_BG_CORNER_DP,
        KEY_TILE_ICON_BG_SHAPE_ID,
        KEY_TILE_ICON_BG_STYLE,
        KEY_TILE_LABELS_INSIDE,
        KEY_HIDE_TILE_SUBTITLES,
        KEY_TILE_SUBTITLES_INSIDE,
        KEY_TILE_INSIDE_LABEL_POSITION,
        KEY_TILE_INSIDE_ICON_SIZE_DP,
        KEY_TILE_INSIDE_LABEL_SIZE_SP,
        KEY_TILE_INSIDE_ICON_OFFSET_PADDING_DP,
        KEY_TILE_INSIDE_LABEL_OFFSET_PADDING_DP,
        KEY_ADVANCED_TILE_SPACING_DP,
        KEY_ADVANCED_TILE_HEIGHT_DP,
        KEY_ADVANCED_ADDITIONAL_ROWS,
        KEY_ADVANCED_SEPARATE_ROW_HEIGHT,
        KEY_ADVANCED_PAGE_ROW_HEIGHTS,
        KEY_ADVANCED_PAGE_LAYER_ORDERS,
        KEY_ADVANCED_ALLOW_OVERLAP_EDITING,
        KEY_ADVANCED_TILE_POSITIONS,
        KEY_BRIGHTNESS_TILE_SLIDER_STYLE,
        KEY_VOLUME_TILE_SLIDER_STYLE,
        KEY_VOLUME_2X2_VARIANT,
        KEY_MEDIA_4X1_HIDE_ARTWORK,
        KEY_MEDIA_4X1_SHOW_PREV,
        KEY_MEDIA_4X1_SHOW_PLAY_PAUSE,
        KEY_MEDIA_4X1_SHOW_NEXT,
        KEY_BATTERY_COMPLICATION_CORNER_DP,
        KEY_APP_WIDGET_REMOVE_BACKGROUND,
        KEY_APP_WIDGET_CONTENT_PADDING_DP,
        KEY_APP_WIDGET_WIDTH_SCALE,
        KEY_APP_WIDGET_HIDE_SUBTITLES,
        KEY_COMPLICATION_WIDTH_SCALE,
        KEY_QS_TILE_LABEL_FONT_SIZE,
        KEY_QS_TILE_SUBTITLE_FONT_SIZE,
        KEY_HIDE_DATE_IN_EXPANDED,
        KEY_DISABLE_LABELS_IN_EXPANDED,
        // Shapes, Outlines, Gradients & Rim
        KEY_ENABLE_LEGACY_TILE_SHAPES,
        KEY_ENABLED_TILE_SHAPE,
        KEY_DISABLED_TILE_SHAPE,
        KEY_TILE_SHAPE,
        KEY_ACTIVE_SQUARE_SHAPE,
        KEY_COMPLICATION_TILE_SHAPE,
        KEY_INACTIVE_COMPLICATION_TILE_SHAPE,
        KEY_COMPLICATION_ARC_THICKNESS,
        KEY_TILE_OUTLINE_ENABLED,
        KEY_TILE_OUTLINE_THICKNESS,
        KEY_COMPLICATION_OUTLINE_ENABLED,
        KEY_SHOW_QS_TILE_GRADIENT,
        KEY_ENABLE_PANEL_TOP_RIM,
        KEY_ENABLE_TILE_TOP_RIM,
        KEY_TOP_RIM_ALPHA,
        KEY_ENABLE_PANEL_BOTTOM_ACCENT_LINE,
        KEY_PANEL_BOTTOM_ACCENT_THICKNESS,
        KEY_PANEL_BOTTOM_ACCENT_LENGTH,
        KEY_PANEL_BOTTOM_ACCENT_SIDE_EXT,
        KEY_PANEL_BOTTOM_ACCENT_END_TAPER,
        KEY_PANEL_BOTTOM_ACCENT_ALPHA,
        // QQS 2x1 Complications & Header Complications
        KEY_ENABLE_QQS_COMPLICATIONS_ROW,
        KEY_QQS_2X1_COMPLICATION_IDS,
        KEY_QQS_2X1_HORIZONTAL_LINE,
        KEY_QQS_2X1_PERIMETER_PROGRESS,
        KEY_QQS_2X1_ACTIVE_CORNER_DP,
        KEY_QQS_2X1_INACTIVE_CORNER_DP,
        KEY_QQS_2X1_TILE_HEIGHT_DP,
        KEY_SHOW_HEADER_COMPLICATIONS,
        KEY_COMPLICATION_SUBLINE_PLACEMENT,
        // Header Image, Monet Gradient & Surface Background
        KEY_SHOW_CUSTOM_HEADER_IMAGE,
        KEY_CUSTOM_HEADER_IMAGE_URI,
        KEY_CUSTOM_HEADER_IMAGE_TITLE,
        KEY_CUSTOM_HEADER_IMAGE_HEIGHT,
        KEY_CUSTOM_HEADER_IMAGE_OPACITY,
        KEY_SHOW_CUSTOM_HEADER_MONET_GRADIENT,
        KEY_CUSTOM_HEADER_MONET_GRADIENT_HEIGHT,
        KEY_SHOW_MONET_SURFACE_BACKGROUND,
        KEY_MONET_SURFACE_TRANSPARENCY,
        // Brightness & Sliders
        KEY_BRIGHTNESS_AT_BOTTOM,
        KEY_BRIGHTNESS_IN_QQS,
        KEY_HIDE_BRIGHTNESS_SLIDER,
        KEY_HIDE_BRIGHTNESS_PERCENTAGE,
        KEY_HIDE_BRIGHTNESS_ICON,
        KEY_SHOW_BRIGHTNESS_PLUS_MINUS,
        KEY_SHOW_BRIGHTNESS_CONTROLS_BACKGROUND,
        KEY_SHOW_BRIGHTNESS_GRADIENT,
        KEY_WAVY_PROGRESS_BARS,
        KEY_PROGRESS_BAR_STYLE,
        KEY_SLIDER_SYNC_ALL,
        KEY_BRIGHTNESS_SLIDER_STYLE,
        KEY_VOLUME_SLIDER_STYLE,
        KEY_MEDIA_SLIDER_STYLE,
        KEY_WAVY_THICKNESS,
        KEY_WAVY_WOBBLINESS,
        KEY_WAVY_WAVELENGTH,
        KEY_WAVY_THUMB_RADIUS,
        KEY_WAVY_THUMB_HEIGHT,
        KEY_WAVY_THUMB_LENGTH,
        KEY_WAVY_SPEED,
        KEY_SLIDER_INACTIVE_TRACK_THICKNESS,
        KEY_SLIDER_CORNER_RADIUS,
        KEY_A12_INACTIVE_THICKNESS,
        KEY_A12_CORNER_RADIUS,
        KEY_WAVY_INACTIVE_THICKNESS,
        KEY_WAVY_CORNER_RADIUS,
        KEY_STRAIGHT_THICKNESS,
        KEY_STRAIGHT_INACTIVE_THICKNESS,
        KEY_STRAIGHT_CORNER_RADIUS,
        KEY_STRAIGHT_THUMB_RADIUS,
        KEY_STRAIGHT_THUMB_HEIGHT,
        KEY_STRAIGHT_THUMB_LENGTH,
        KEY_M3_TRACK_HEIGHT,
        KEY_M3_INACTIVE_TRACK_HEIGHT,
        KEY_M3_OUTER_CORNER_RADIUS,
        KEY_M3_INNER_CORNER_RADIUS,
        KEY_M3_THUMB_WIDTH,
        KEY_M3_THUMB_HEIGHT,
        KEY_M3_THUMB_GAP,
        KEY_M3_SHOW_STOP_INDICATOR,
        // Panel Corners, Side Padding, Notification Spacing & Shadows
        KEY_PANEL_GLOBAL_CORNER_ENABLED,
        KEY_PANEL_OUTER_CORNER,
        KEY_PANEL_INNER_CORNER,
        KEY_PANEL_SIDE_PADDING,
        KEY_REMOVE_NOTIFICATION_SPACING,
        KEY_ENABLE_PANEL_SHADOWS,
        KEY_PANEL_SHADOW_ELEVATION,
        KEY_PANEL_SHADOW_OFFSET_Y,
        KEY_PANEL_SHADOW_ALPHA,
        // Clear All FAB & Button
        KEY_USE_CLEAR_ALL_FAB,
        KEY_CLEAR_ALL_FAB_POSITION,
        KEY_CLEAR_ALL_FAB_SHAPE,
        KEY_CLEAR_ALL_FAB_SHAPE_ID,
        KEY_CLEAR_ALL_FAB_ICON,
        KEY_CLEAR_ALL_FAB_OFFSET_X,
        KEY_CLEAR_ALL_FAB_OFFSET_Y,
        KEY_CLEAR_ALL_FAB_SIZE,
        KEY_DISABLE_CLEAR_ALL_BG,
        KEY_DISABLE_CLEAR_ALL_LABEL,
        KEY_CLEAR_ALL_ICON_SIZE,
        // Media Notification Container
        KEY_SHOW_MEDIA_IN_NOTIFICATION_CONTAINER,
        KEY_MEDIA_NOTIFICATION_STYLE,
        // Footer Icon Backgrounds
        KEY_FOOTER_ICON_BACKGROUND,
        KEY_FOOTER_OUTER_SPACING,
        KEY_FOOTER_OUTER_CORNER,
        KEY_FOOTER_INNER_CORNER,
        KEY_FOOTER_SPACING,
        // Header & Status Backgrounds
        KEY_DATE_BACKGROUND_ENABLED,
        KEY_DATE_BACKGROUND_CORNER,
        KEY_BATTERY_BACKGROUND_ENABLED,
        KEY_BATTERY_BACKGROUND_CORNER,
        KEY_CLOCK_BACKGROUND_ENABLED,
        KEY_CLOCK_BACKGROUND_CORNER,
        KEY_HEADER_CLOCK_STYLE,
        KEY_HEADER_DATE_STYLE,
        KEY_BATTERY_INDICATOR_STYLE,
        KEY_BATTERY_INDICATOR_SIZE_SCALE,
        KEY_HEADER_CLOCK_SIZE_SCALE,
        KEY_HEADER_DATE_SIZE_SCALE,
        KEY_HEADER_ANALOG_SHOW_DIGITAL,
        KEY_HEADER_CLOCK_DATE_SPACING_DP,
        KEY_CARRIER_BACKGROUND_ENABLED,
        KEY_CARRIER_BACKGROUND_CORNER,
        KEY_INDICATOR_ICONS_BACKGROUND_ENABLED,
        KEY_INDICATOR_ICONS_BACKGROUND_CORNER,
        KEY_INDICATOR_ICONS_STYLE,
        KEY_INDICATOR_ICONS_SIZE_SCALE,
        KEY_BATTERY_INDICATOR_ICONS_DISTANCE_DP,
        KEY_QQS_CARRIER_SIZE_SCALE,
        KEY_QQS_EXPAND_BUTTON_SIZE_SCALE,
        // Page Indicator Style & Geometry
        KEY_QS_PAGE_INDICATOR_STYLE,
        KEY_PI_ACTIVE_LINE_THICKNESS,
        KEY_PI_INACTIVE_LINE_THICKNESS,
        KEY_PI_ACTIVE_LINE_WIDTH,
        KEY_PI_INACTIVE_LINE_WIDTH,
        KEY_PI_ACTIVE_DOT_RADIUS,
        KEY_PI_INACTIVE_DOT_RADIUS,
        KEY_PI_ACTIVE_SLIDING_THICKNESS,
        KEY_PI_INACTIVE_SLIDING_THICKNESS,
        // QS Tile On-Press Animation & Parameters
        KEY_QS_TILE_PRESS_ANIMATION,
        KEY_QS_TILE_RIPPLE_EFFECT,
        KEY_NOTIFICATION_EXPAND_STYLE,
        KEY_NOTIFICATION_QUICK_ACTION_STYLE,
        KEY_QS_PRESS_BOUNCE_SCALE,
        KEY_QS_PRESS_BOUNCE_BOUNCINESS,
        KEY_QS_PRESS_BOUNCE_DURATION_MS,
        KEY_QS_PRESS_SQUEEZE_SCALE_Y,
        KEY_QS_PRESS_SQUEEZE_SCALE_X,
        KEY_QS_PRESS_SQUEEZE_BOUNCINESS,
        KEY_QS_PRESS_TILT_ANGLE,
        KEY_QS_PRESS_TILT_SCALE,
        KEY_QS_PRESS_TILT_DEPTH_DP,
        KEY_QS_PRESS_GLOW_INTENSITY,
        KEY_QS_PRESS_GLOW_SCALE,
        KEY_QS_PRESS_GLOW_DURATION_MS,
        KEY_QS_PRESS_WOBBLE_ANGLE,
        KEY_QS_PRESS_WOBBLE_SCALE,
        KEY_QS_PRESS_WOBBLE_DURATION_MS,
        KEY_QS_PRESS_POP_SCALE,
        KEY_QS_PRESS_POP_BOUNCINESS,
        KEY_QS_PRESS_POP_DURATION_MS,
        KEY_QS_PRESS_JELLY_STRENGTH,
        KEY_QS_PRESS_JELLY_DURATION_MS,
        KEY_QS_PRESS_SPIN_ANGLE,
        KEY_QS_PRESS_SPIN_SCALE,
        KEY_QS_PRESS_HEARTBEAT_SCALE,
        KEY_QS_PRESS_HEARTBEAT_DURATION_MS,
        KEY_QS_PRESS_HOP_HEIGHT_DP,
        KEY_QS_PRESS_HOP_SCALE,
        KEY_QS_PRESS_HOP_BOUNCINESS,
        KEY_QS_PRESS_RUBBER_STRETCH,
        KEY_QS_PRESS_RUBBER_DURATION_MS,
        KEY_QS_PRESS_CLICK_SCALE,
        KEY_QS_PRESS_CLICK_DEPTH_DP,
        // Header / Footer / Carrier / Drag Handle Tweaks
        KEY_DATE_POSITION,
        KEY_SHOW_DATE_IN_QQS_HEADER,
        KEY_EDIT_BUTTON_POSITION,
        KEY_MOVE_COLLAPSE_TO_QQS_FOOTER,
        "battery_percentage_location",
        KEY_INDICATOR_ICONS_POSITION,
        "settings_icon_location",
        KEY_HIDE_QQS_DRAG_HANDLE,
        KEY_HIDE_QQS_TILES,
        KEY_HIDE_QQS_EMPTY_NOTIF_LABELS,
        KEY_DRAG_HANDLE_VERTICAL_OFFSET,
        KEY_DRAG_HANDLE_LENGTH,
        KEY_SHOW_CARRIER,
        KEY_SHOW_CARRIER_DIVIDER,
        KEY_CARRIER_DIVIDER_AS_LINE,
        KEY_HIDE_CARRIER_IN_EXPANDED,
        // Element Monet Colors
        KEY_DISABLE_MONET_NOTIF_TEXT,
        KEY_ELEM_SURFACE_BG_TERTIARY,
        KEY_ELEM_PANEL_CONTAINER_TERTIARY,
        KEY_ELEM_NOTIF_CONTAINER_TERTIARY,
        KEY_ELEM_HEADER_GRADIENT_TERTIARY,
        KEY_ELEM_QS_TILES_TERTIARY,
        KEY_ELEM_INACTIVE_TILES_TERTIARY,
        KEY_ELEM_INACTIVE_TILES_PRIMARY,
        KEY_ELEM_SLIDERS_TERTIARY,
        KEY_ELEM_MISC_ELEMENTS_TERTIARY,
        KEY_ELEM_CLEAR_ALL_TERTIARY,
        KEY_ELEM_SURFACE_BG_HUE, KEY_ELEM_SURFACE_BG_SAT, KEY_ELEM_SURFACE_BG_VAL,
        KEY_ELEM_PANEL_CONTAINER_HUE, KEY_ELEM_PANEL_CONTAINER_SAT, KEY_ELEM_PANEL_CONTAINER_VAL,
        KEY_ELEM_HEADER_GRADIENT_HUE, KEY_ELEM_HEADER_GRADIENT_SAT, KEY_ELEM_HEADER_GRADIENT_VAL,
        KEY_ELEM_QS_TILES_HUE, KEY_ELEM_QS_TILES_SAT, KEY_ELEM_QS_TILES_VAL,
        KEY_ELEM_INACTIVE_TILES_HUE, KEY_ELEM_INACTIVE_TILES_SAT, KEY_ELEM_INACTIVE_TILES_VAL,
        KEY_ELEM_SLIDERS_HUE, KEY_ELEM_SLIDERS_SAT, KEY_ELEM_SLIDERS_VAL,
        KEY_ELEM_MISC_ELEMENTS_HUE, KEY_ELEM_MISC_ELEMENTS_SAT, KEY_ELEM_MISC_ELEMENTS_VAL,
        KEY_ELEM_CLEAR_ALL_HUE, KEY_ELEM_CLEAR_ALL_SAT, KEY_ELEM_CLEAR_ALL_VAL
    )

    private fun stripStylePrefix(key: String): String {
        for (style in QsPanelStyle.entries) {
            val prefix = "style_${style.id}_"
            if (key.startsWith(prefix)) {
                return key.removePrefix(prefix)
            }
        }
        return key
    }

    fun isIntPrefKey(key: String): Boolean {
        val baseKey = stripStylePrefix(key)
        return baseKey in INT_BASE_KEYS || baseKey.contains("custom_color")
    }

    fun writeJsonValueToEditor(editor: android.content.SharedPreferences.Editor, key: String, value: Any) {
        when (value) {
            is Boolean -> editor.putBoolean(key, value)
            is Number -> {
                if (isIntPrefKey(key)) {
                    editor.putInt(key, value.toInt())
                } else {
                    editor.putFloat(key, value.toFloat())
                }
            }
            is String -> editor.putString(key, value)
            is org.json.JSONArray -> {
                val set = mutableSetOf<String>()
                for (i in 0 until value.length()) {
                    val item = value.optString(i, "")
                    if (item.isNotEmpty()) set.add(item)
                }
                editor.putStringSet(key, set)
            }
        }
    }

    fun isQsDesignOrTweaksKey(key: String): Boolean {
        return key in THEME_MANAGED_KEYS ||
            key.startsWith("elem_") ||
            key.startsWith("style_")
    }

    fun clearQsDesignAndTweaksFromEditor(
        editor: android.content.SharedPreferences.Editor,
        existingKeys: Set<String>
    ) {
        for (key in existingKeys) {
            if (isQsDesignOrTweaksKey(key)) {
                editor.remove(key)
            }
        }
    }

    /**
     * Ensures every QS Design and QS Tweaks setting (including untouched defaults and style-scoped keys)
     * is explicitly populated into [settingsJson] when saving or updating a theme.
     */
    fun populateAllQsDesignAndTweaksToJson(context: Context, settingsJson: org.json.JSONObject) {
        saveStylePreferences(context, _panelStyle.value)

        // Panel Style / Background / Blur
        settingsJson.put(KEY_PANEL_STYLE, _panelStyle.value.id)
        settingsJson.put(KEY_ANDROID_OREO_STYLE, _panelStyle.value == QsPanelStyle.ANDROID_OREO)
        settingsJson.put(KEY_QS_BACKGROUND_CORNER, _qsBackgroundCorner.value.toDouble())
        settingsJson.put(KEY_GLASS_BACKDROP_MODE, _glassBackdropMode.value.id)
        settingsJson.put(KEY_ENABLE_CONTAINER_BLUR, _enableContainerBlur.value)
        settingsJson.put(KEY_BLUR_ONLY_BEHIND_QS_CARD, _blurOnlyBehindQsCard.value)
        settingsJson.put(KEY_ENABLE_NOTIFICATION_BLUR, _enableNotificationBlur.value)
        settingsJson.put(KEY_CONTAINER_BLUR_SENSITIVITY_DP, _containerBlurRadiusDp.value.toDouble())
        settingsJson.put(KEY_CONTAINER_BLUR_TRANSPARENCY, _containerBlurTransparency.value.toDouble())
        settingsJson.put(KEY_QS_BLUR_TRANSPARENCY, _qsTransparency.value.toDouble())
        settingsJson.put(KEY_NOTIFICATION_BLUR_TRANSPARENCY, _notificationTransparency.value.toDouble())
        settingsJson.put(KEY_ENABLE_GLASS_REFRACTION, _enableGlassRefraction.value)
        settingsJson.put(KEY_GLASS_REFRACTION_SENSITIVITY, _glassRefractionSensitivity.value.toDouble())
        settingsJson.put(KEY_GLASS_BEVEL_SENSITIVITY, _glassBevelSensitivity.value.toDouble())
        settingsJson.put(KEY_REFRACTION_STYLE, _refractionStyle.value.id)
        settingsJson.put(KEY_GLASS_PERFORMANCE_MODE, _glassPerformanceMode.value)
        settingsJson.put(KEY_DIAMOND_CROSSED_CUT, _diamondCrossedCut.value)
        RefractionStyle.entries.forEach { st ->
            settingsJson.put(refractionSensitivityKey(st), (_refractionStyleSensitivities.value[st] ?: st.defaultSensitivity).toDouble())
            settingsJson.put(refractionScaleKey(st), (_refractionStyleScales.value[st] ?: st.defaultScale).toDouble())
            settingsJson.put(refractionDispersionKey(st), (_refractionStyleDispersions.value[st] ?: st.defaultDispersion).toDouble())
            settingsJson.put(refractionCustomParamKey(st), (_refractionStyleCustomParams.value[st] ?: st.defaultCustomParam).toDouble())
        }

        // Grid / QQS / Tiles / Fonts / Labels
        settingsJson.put(KEY_GRID_LAYOUT, _gridLayout.value.id)
        settingsJson.put(KEY_QQS_TILE_SIZE, _qqsTileSize.value)
        settingsJson.put(KEY_QQS_TILE_COUNT, _qqsTileCount.value)
        settingsJson.put(KEY_QQS_CUSTOM_TILE_IDS, serializeQqsCustomTileIds(_qqsCustomTileIds.value))
        settingsJson.put(KEY_QQS_CUSTOM_LAYOUT_ENABLED, _qqsCustomLayoutEnabled.value)
        settingsJson.put(KEY_QQS_TILE_CELL_SPANS, serializeTileCellSpansJson(_qqsTileCellSpans.value))
        settingsJson.put(KEY_QQS_ADVANCED_TILE_POSITIONS, serializeAdvancedTilePositionsJson(_qqsAdvancedTilePositions.value))
        settingsJson.put(KEY_QQS_ROW_COUNT, _qqsRowCount.value)
        settingsJson.put(KEY_QQS_PAGE_ROW_HEIGHTS, serializeAdvancedPageRowHeightsJson(_qqsPageRowHeights.value))
        settingsJson.put(KEY_QQS_PAGE_LAYER_ORDERS, serializePageLayerOrdersJson(_qqsPageLayerOrders.value))
        settingsJson.put(KEY_QQS_GLOBAL_TILE_SETTINGS, _qqsGlobalTileSettings.value.toJsonString())
        settingsJson.put(KEY_QS_LANDSCAPE_LAYOUT, _qsLandscapeLayout.value.toJsonString())
        settingsJson.put(KEY_ENABLE_QQS_HORIZONTAL_SCROLL, _enableQqsHorizontalScroll.value)
        settingsJson.put(KEY_EXPERIMENTAL_ADVANCED_EDIT_MODE, _experimentalAdvancedEditMode.value)
        settingsJson.put(KEY_TILE_CELL_SPANS, serializeTileCellSpansJson(_tileCellSpans.value))
        settingsJson.put(KEY_LARGE_TILE_STYLES, serializeLargeTileStylesJson(_largeTileStyles.value))
        settingsJson.put(KEY_GLOBAL_TILE_STYLE, serializeSingleLargeTileStyleJson(_globalTileStyle.value))
        settingsJson.put(KEY_TILE_CUSTOM_SHAPES, serializeTileCustomShapesJson(_tileCustomShapes.value))
        settingsJson.put(KEY_TILE_CUSTOM_INACTIVE_SHAPES, serializeTileCustomShapesJson(_tileCustomInactiveShapes.value))
        settingsJson.put(KEY_REPLACE_XML_WITH_ROUNDED_SHAPE, _replaceCustomXmlWithRoundedShape.value)
        settingsJson.put(KEY_GLOBAL_TILE_ACTIVE_CORNER_DP, _globalTileActiveCornerDp.value.toDouble())
        settingsJson.put(KEY_GLOBAL_TILE_INACTIVE_CORNER_DP, _globalTileInactiveCornerDp.value.toDouble())
        settingsJson.put(KEY_TILE_CORNER_STYLES, serializeTileCornerStylesJson(_tileCornerStyles.value))
        settingsJson.put(KEY_TILE_INSIDE_STYLES, serializeTileInsideStylesJson(_tileInsideStyles.value))
        settingsJson.put(KEY_QQS_LARGE_TILE_STYLES, serializeLargeTileStylesJson(_qqsLargeTileStyles.value))
        settingsJson.put(KEY_QQS_TILE_CUSTOM_SHAPES, serializeTileCustomShapesJson(_qqsTileCustomShapes.value))
        settingsJson.put(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES, serializeTileCustomShapesJson(_qqsTileCustomInactiveShapes.value))
        settingsJson.put(KEY_QQS_TILE_CORNER_STYLES, serializeTileCornerStylesJson(_qqsTileCornerStyles.value))
        settingsJson.put(KEY_QQS_TILE_INSIDE_STYLES, serializeTileInsideStylesJson(_qqsTileInsideStyles.value))
        settingsJson.put(KEY_TILE_INSIDE_ICON_POSITION, _tileInsideIconPosition.value.id)
        settingsJson.put(KEY_TILE_ICON_BG_ENABLED, _tileIconBgEnabled.value)
        settingsJson.put(KEY_TILE_ICON_BG_USE_ROUNDED, _tileIconBgUseRounded.value)
        settingsJson.put(KEY_TILE_ICON_BG_CORNER_DP, _tileIconBgCornerDp.value.toDouble())
        settingsJson.put(KEY_TILE_ICON_BG_SHAPE_ID, _tileIconBgShapeId.value)
        settingsJson.put(KEY_TILE_ICON_BG_STYLE, _tileIconBgStyle.value.id)
        settingsJson.put(KEY_TILE_LABELS_INSIDE, _tileLabelsInside.value)
        settingsJson.put(KEY_HIDE_TILE_SUBTITLES, _hideTileSubtitles.value)
        settingsJson.put(KEY_TILE_SUBTITLES_INSIDE, _tileSubtitlesInside.value)
        settingsJson.put(KEY_TILE_INSIDE_LABEL_POSITION, _tileInsideLabelPosition.value.id)
        settingsJson.put(KEY_TILE_INSIDE_ICON_SIZE_DP, _tileInsideIconSizeDp.value.toDouble())
        settingsJson.put(KEY_TILE_INSIDE_LABEL_SIZE_SP, _tileInsideLabelSizeSp.value.toDouble())
        settingsJson.put(KEY_TILE_INSIDE_ICON_OFFSET_PADDING_DP, _tileInsideIconOffsetPaddingDp.value.toDouble())
        settingsJson.put(KEY_TILE_INSIDE_LABEL_OFFSET_PADDING_DP, _tileInsideLabelOffsetPaddingDp.value.toDouble())
        settingsJson.put(KEY_ADVANCED_TILE_SPACING_DP, _advancedTileSpacingDp.value.toDouble())
        settingsJson.put(KEY_ADVANCED_TILE_HEIGHT_DP, _advancedTileHeightDp.value.toDouble())
        settingsJson.put(KEY_ADVANCED_ADDITIONAL_ROWS, _advancedAdditionalRows.value)
        settingsJson.put(KEY_ADVANCED_SEPARATE_ROW_HEIGHT, _advancedSeparateRowHeight.value)
        settingsJson.put(KEY_ADVANCED_PAGE_ROW_HEIGHTS, serializeAdvancedPageRowHeightsJson(_advancedPageRowHeights.value))
        settingsJson.put(KEY_ADVANCED_PAGE_LAYER_ORDERS, serializePageLayerOrdersJson(_advancedPageLayerOrders.value))
        settingsJson.put(KEY_ADVANCED_ALLOW_OVERLAP_EDITING, _advancedAllowOverlapEditing.value)
        settingsJson.put(KEY_ADVANCED_TILE_POSITIONS, serializeAdvancedTilePositionsJson(_advancedTilePositions.value))
        settingsJson.put(KEY_BRIGHTNESS_TILE_SLIDER_STYLE, _brightnessTileSliderStyle.value.id)
        settingsJson.put(KEY_VOLUME_TILE_SLIDER_STYLE, _volumeTileSliderStyle.value.id)
        settingsJson.put(KEY_VOLUME_2X2_VARIANT, _volume2x2Variant.value.id)
        settingsJson.put(KEY_MEDIA_4X1_HIDE_ARTWORK, _media4x1Config.value.hideArtwork)
        settingsJson.put(KEY_MEDIA_4X1_SHOW_PREV, _media4x1Config.value.showPrevButton)
        settingsJson.put(KEY_MEDIA_4X1_SHOW_PLAY_PAUSE, _media4x1Config.value.showPlayPauseButton)
        settingsJson.put(KEY_MEDIA_4X1_SHOW_NEXT, _media4x1Config.value.showNextButton)
        settingsJson.put(KEY_BATTERY_COMPLICATION_CORNER_DP, _batteryComplicationCornerDp.value.toDouble())
        settingsJson.put(KEY_APP_WIDGET_REMOVE_BACKGROUND, _appWidgetRemoveBackground.value)
        settingsJson.put(KEY_APP_WIDGET_CONTENT_PADDING_DP, _appWidgetContentPaddingDp.value.toDouble())
        settingsJson.put(KEY_APP_WIDGET_WIDTH_SCALE, _appWidgetWidthScale.value.toDouble())
        settingsJson.put(KEY_APP_WIDGET_HIDE_SUBTITLES, _hideWidgetSubtitles.value)
        settingsJson.put(KEY_COMPLICATION_WIDTH_SCALE, _complicationWidthScale.value.toDouble())
        settingsJson.put(KEY_QS_TILE_LABEL_FONT_SIZE, _qsTileLabelFontSize.value.toDouble())
        settingsJson.put(KEY_QS_TILE_SUBTITLE_FONT_SIZE, _qsTileSubtitleFontSize.value.toDouble())
        settingsJson.put(KEY_HIDE_DATE_IN_EXPANDED, _hideDateInExpanded.value)
        settingsJson.put(KEY_DISABLE_LABELS_IN_EXPANDED, _disableLabelsInExpanded.value)

        // Shapes, Outlines, Gradients & Rim
        settingsJson.put(KEY_ENABLE_LEGACY_TILE_SHAPES, _enableLegacyTileShapes.value)
        settingsJson.put(KEY_ENABLED_TILE_SHAPE, _enabledTileShapeId.value)
        settingsJson.put(KEY_DISABLED_TILE_SHAPE, _disabledTileShapeId.value)
        settingsJson.put(KEY_TILE_SHAPE, _enabledTileShapeId.value)
        settingsJson.put(KEY_ACTIVE_SQUARE_SHAPE, _activeSquareShape.value)
        settingsJson.put(KEY_COMPLICATION_TILE_SHAPE, _complicationTileShapeId.value)
        settingsJson.put(KEY_INACTIVE_COMPLICATION_TILE_SHAPE, _inactiveComplicationTileShapeId.value)
        settingsJson.put(KEY_COMPLICATION_ARC_THICKNESS, _complicationArcThicknessDp.value.toDouble())
        settingsJson.put(KEY_TILE_OUTLINE_ENABLED, _tileOutlineEnabled.value)
        settingsJson.put(KEY_TILE_OUTLINE_THICKNESS, _tileOutlineThicknessDp.value.toDouble())
        settingsJson.put(KEY_COMPLICATION_OUTLINE_ENABLED, _complicationOutlineEnabled.value)
        settingsJson.put(KEY_SHOW_QS_TILE_GRADIENT, _showQsTileGradient.value)
        settingsJson.put(KEY_ENABLE_PANEL_TOP_RIM, _enablePanelTopRim.value)
        settingsJson.put(KEY_ENABLE_TILE_TOP_RIM, _enableTileTopRim.value)
        settingsJson.put(KEY_TOP_RIM_ALPHA, _topRimAlpha.value.toDouble())
        settingsJson.put(KEY_ENABLE_PANEL_BOTTOM_ACCENT_LINE, _enablePanelBottomAccentLine.value)
        settingsJson.put(KEY_PANEL_BOTTOM_ACCENT_THICKNESS, _panelBottomAccentThickness.value.toDouble())
        settingsJson.put(KEY_PANEL_BOTTOM_ACCENT_LENGTH, _panelBottomAccentLength.value.toDouble())
        settingsJson.put(KEY_PANEL_BOTTOM_ACCENT_SIDE_EXT, _panelBottomAccentSideExt.value.toDouble())
        settingsJson.put(KEY_PANEL_BOTTOM_ACCENT_END_TAPER, _panelBottomAccentEndTaper.value.toDouble())
        settingsJson.put(KEY_PANEL_BOTTOM_ACCENT_ALPHA, _panelBottomAccentAlpha.value.toDouble())

        // QQS 2x1 Complications & Header Complications
        settingsJson.put(KEY_ENABLE_QQS_COMPLICATIONS_ROW, _enableQqsComplicationsRow.value)
        settingsJson.put(KEY_QQS_2X1_COMPLICATION_IDS, _qqs2x1ComplicationIds.value.joinToString(","))
        settingsJson.put(KEY_QQS_2X1_HORIZONTAL_LINE, _qqs2x1HorizontalLine.value)
        settingsJson.put(KEY_QQS_2X1_PERIMETER_PROGRESS, _qqs2x1PerimeterProgress.value)
        settingsJson.put(KEY_QQS_2X1_ACTIVE_CORNER_DP, _qqs2x1ActiveCornerDp.value.toDouble())
        settingsJson.put(KEY_QQS_2X1_INACTIVE_CORNER_DP, _qqs2x1InactiveCornerDp.value.toDouble())
        settingsJson.put(KEY_QQS_2X1_TILE_HEIGHT_DP, _qqs2x1TileHeightDp.value)
        settingsJson.put(KEY_SHOW_HEADER_COMPLICATIONS, _showHeaderComplications.value)
        settingsJson.put(KEY_COMPLICATION_SUBLINE_PLACEMENT, _complicationSublinePlacement.value.id)

        // Header Image, Monet Gradient & Surface Background
        settingsJson.put(KEY_SHOW_CUSTOM_HEADER_IMAGE, _showCustomHeaderImage.value)
        settingsJson.put(KEY_CUSTOM_HEADER_IMAGE_URI, _customHeaderImageUri.value)
        settingsJson.put(KEY_CUSTOM_HEADER_IMAGE_TITLE, _customHeaderImageTitle.value)
        settingsJson.put(KEY_CUSTOM_HEADER_IMAGE_HEIGHT, _customHeaderImageHeight.value.toDouble())
        settingsJson.put(KEY_CUSTOM_HEADER_IMAGE_OPACITY, _customHeaderImageOpacity.value.toDouble())
        settingsJson.put(KEY_SHOW_CUSTOM_HEADER_MONET_GRADIENT, _showCustomHeaderMonetGradient.value)
        settingsJson.put(KEY_CUSTOM_HEADER_MONET_GRADIENT_HEIGHT, _customHeaderMonetGradientHeight.value.toDouble())
        settingsJson.put(KEY_SHOW_MONET_SURFACE_BACKGROUND, _showMonetSurfaceBackground.value)
        settingsJson.put(KEY_MONET_SURFACE_TRANSPARENCY, _monetSurfaceTransparency.value.toDouble())

        // Brightness & Sliders
        settingsJson.put(KEY_BRIGHTNESS_AT_BOTTOM, _brightnessAtBottom.value)
        settingsJson.put(KEY_BRIGHTNESS_IN_QQS, _brightnessInQqs.value)
        settingsJson.put(KEY_HIDE_BRIGHTNESS_SLIDER, _hideBrightnessSlider.value)
        settingsJson.put(KEY_HIDE_BRIGHTNESS_PERCENTAGE, _hideBrightnessPercentage.value)
        settingsJson.put(KEY_HIDE_BRIGHTNESS_ICON, _hideBrightnessIcon.value)
        settingsJson.put(KEY_SHOW_BRIGHTNESS_PLUS_MINUS, _showBrightnessPlusMinus.value)
        settingsJson.put(KEY_SHOW_BRIGHTNESS_CONTROLS_BACKGROUND, _showBrightnessControlsBackground.value)
        settingsJson.put(KEY_SHOW_BRIGHTNESS_GRADIENT, _showBrightnessGradient.value)
        settingsJson.put(KEY_WAVY_PROGRESS_BARS, _wavyProgressBars.value)
        settingsJson.put(KEY_PROGRESS_BAR_STYLE, _progressBarStyle.value.id)
        settingsJson.put(KEY_SLIDER_SYNC_ALL, _sliderSyncAll.value)
        settingsJson.put(KEY_BRIGHTNESS_SLIDER_STYLE, _brightnessSliderStyle.value.id)
        settingsJson.put(KEY_VOLUME_SLIDER_STYLE, _volumeSliderStyle.value.id)
        settingsJson.put(KEY_MEDIA_SLIDER_STYLE, _mediaSliderStyle.value.id)
        settingsJson.put(KEY_WAVY_THICKNESS, _wavyThickness.value.toDouble())
        settingsJson.put(KEY_WAVY_WOBBLINESS, _wavyWobbliness.value.toDouble())
        settingsJson.put(KEY_WAVY_WAVELENGTH, _wavyWavelength.value.toDouble())
        settingsJson.put(KEY_WAVY_THUMB_RADIUS, _wavyThumbRadius.value.toDouble())
        settingsJson.put(KEY_WAVY_THUMB_HEIGHT, _wavyThumbHeight.value.toDouble())
        settingsJson.put(KEY_WAVY_THUMB_LENGTH, _wavyThumbLength.value.toDouble())
        settingsJson.put(KEY_WAVY_SPEED, _wavySpeed.value)
        _sliderInactiveTrackThickness.value?.let { settingsJson.put(KEY_SLIDER_INACTIVE_TRACK_THICKNESS, it.toDouble()) }
        settingsJson.put(KEY_SLIDER_CORNER_RADIUS, _sliderCornerRadius.value.toDouble())
        settingsJson.put(KEY_A12_INACTIVE_THICKNESS, _a12InactiveTrackThickness.value.toDouble())
        settingsJson.put(KEY_A12_CORNER_RADIUS, _a12CornerRadius.value.toDouble())
        settingsJson.put(KEY_WAVY_INACTIVE_THICKNESS, _wavyInactiveTrackThickness.value.toDouble())
        settingsJson.put(KEY_WAVY_CORNER_RADIUS, _wavyCornerRadius.value.toDouble())
        settingsJson.put(KEY_STRAIGHT_THICKNESS, _straightThickness.value.toDouble())
        settingsJson.put(KEY_STRAIGHT_INACTIVE_THICKNESS, _straightInactiveTrackThickness.value.toDouble())
        settingsJson.put(KEY_STRAIGHT_CORNER_RADIUS, _straightCornerRadius.value.toDouble())
        settingsJson.put(KEY_STRAIGHT_THUMB_RADIUS, _straightThumbRadius.value.toDouble())
        settingsJson.put(KEY_STRAIGHT_THUMB_HEIGHT, _straightThumbHeight.value.toDouble())
        settingsJson.put(KEY_STRAIGHT_THUMB_LENGTH, _straightThumbLength.value.toDouble())
        settingsJson.put(KEY_M3_TRACK_HEIGHT, _m3TrackHeight.value.toDouble())
        settingsJson.put(KEY_M3_INACTIVE_TRACK_HEIGHT, _m3InactiveTrackHeight.value.toDouble())
        settingsJson.put(KEY_M3_OUTER_CORNER_RADIUS, _m3OuterCornerRadius.value.toDouble())
        settingsJson.put(KEY_M3_INNER_CORNER_RADIUS, _m3InnerCornerRadius.value.toDouble())
        settingsJson.put(KEY_M3_THUMB_WIDTH, _m3ThumbWidth.value.toDouble())
        settingsJson.put(KEY_M3_THUMB_HEIGHT, _m3ThumbHeight.value.toDouble())
        settingsJson.put(KEY_M3_THUMB_GAP, _m3ThumbGap.value.toDouble())
        settingsJson.put(KEY_M3_SHOW_STOP_INDICATOR, _m3ShowStopIndicator.value)

        // Panel Corners, Side Padding, Notification Spacing & Shadows
        settingsJson.put(KEY_PANEL_GLOBAL_CORNER_ENABLED, _panelGlobalCornerEnabled.value)
        settingsJson.put(KEY_PANEL_OUTER_CORNER, _panelOuterCorner.value.toDouble())
        settingsJson.put(KEY_PANEL_INNER_CORNER, _panelInnerCorner.value.toDouble())
        settingsJson.put(KEY_PANEL_SIDE_PADDING, _panelSidePadding.value.toDouble())
        settingsJson.put(KEY_REMOVE_NOTIFICATION_SPACING, _removeNotificationSpacing.value)
        settingsJson.put(KEY_ENABLE_PANEL_SHADOWS, _enablePanelShadows.value)
        settingsJson.put(KEY_PANEL_SHADOW_ELEVATION, _panelShadowElevation.value.toDouble())
        settingsJson.put(KEY_PANEL_SHADOW_OFFSET_Y, _panelShadowOffsetY.value.toDouble())
        settingsJson.put(KEY_PANEL_SHADOW_ALPHA, _panelShadowAlpha.value.toDouble())

        // Clear All FAB & Button
        settingsJson.put(KEY_USE_CLEAR_ALL_FAB, _useClearAllFab.value)
        settingsJson.put(KEY_CLEAR_ALL_FAB_POSITION, _clearAllFabPosition.value.id)
        settingsJson.put(KEY_CLEAR_ALL_FAB_SHAPE, _clearAllFabShape.value.id)
        settingsJson.put(KEY_CLEAR_ALL_FAB_SHAPE_ID, _clearAllFabShapeId.value)
        settingsJson.put(KEY_CLEAR_ALL_FAB_ICON, _clearAllFabIcon.value.id)
        settingsJson.put(KEY_CLEAR_ALL_FAB_OFFSET_X, _clearAllFabOffsetX.value.toDouble())
        settingsJson.put(KEY_CLEAR_ALL_FAB_OFFSET_Y, _clearAllFabOffsetY.value.toDouble())
        settingsJson.put(KEY_CLEAR_ALL_FAB_SIZE, _clearAllFabSize.value)
        settingsJson.put(KEY_DISABLE_CLEAR_ALL_BG, _disableClearAllBackground.value)
        settingsJson.put(KEY_DISABLE_CLEAR_ALL_LABEL, _disableClearAllLabel.value)
        settingsJson.put(KEY_CLEAR_ALL_ICON_SIZE, _clearAllIconSize.value)

        // Media Notification Container
        settingsJson.put(KEY_SHOW_MEDIA_IN_NOTIFICATION_CONTAINER, _showMediaInNotificationContainer.value)
        settingsJson.put(KEY_MEDIA_NOTIFICATION_STYLE, _mediaNotificationStyle.value.id)

        // Footer Icon Backgrounds
        settingsJson.put(KEY_FOOTER_ICON_BACKGROUND, _footerIconBackground.value)
        settingsJson.put(KEY_FOOTER_OUTER_SPACING, _footerOuterSpacing.value)
        settingsJson.put(KEY_FOOTER_OUTER_CORNER, _footerOuterCorner.value.toDouble())
        settingsJson.put(KEY_FOOTER_INNER_CORNER, _footerInnerCorner.value.toDouble())
        settingsJson.put(KEY_FOOTER_SPACING, _footerSpacing.value.toDouble())

        // Header & Status Backgrounds
        settingsJson.put(KEY_DATE_BACKGROUND_ENABLED, _dateBackgroundEnabled.value)
        settingsJson.put(KEY_DATE_BACKGROUND_CORNER, _dateBackgroundCorner.value.toDouble())
        settingsJson.put(KEY_BATTERY_BACKGROUND_ENABLED, _batteryBackgroundEnabled.value)
        settingsJson.put(KEY_BATTERY_BACKGROUND_CORNER, _batteryBackgroundCorner.value.toDouble())
        settingsJson.put(KEY_CLOCK_BACKGROUND_ENABLED, _clockBackgroundEnabled.value)
        settingsJson.put(KEY_CLOCK_BACKGROUND_CORNER, _clockBackgroundCorner.value.toDouble())
        settingsJson.put(KEY_HEADER_CLOCK_STYLE, _headerClockStyle.value.id)
        settingsJson.put(KEY_HEADER_DATE_STYLE, _headerDateStyle.value.id)
        settingsJson.put(KEY_BATTERY_INDICATOR_STYLE, _batteryIndicatorStyle.value.id)
        settingsJson.put(KEY_BATTERY_INDICATOR_SIZE_SCALE, _batteryIndicatorSizeScale.value.toDouble())
        settingsJson.put(KEY_HEADER_CLOCK_SIZE_SCALE, _headerClockSizeScale.value.toDouble())
        settingsJson.put(KEY_HEADER_DATE_SIZE_SCALE, _headerDateSizeScale.value.toDouble())
        settingsJson.put(KEY_HEADER_ANALOG_SHOW_DIGITAL, _headerAnalogShowDigital.value)
        settingsJson.put(KEY_HEADER_CLOCK_DATE_SPACING_DP, _headerClockDateSpacingDp.value.toDouble())
        settingsJson.put(KEY_CARRIER_BACKGROUND_ENABLED, _carrierBackgroundEnabled.value)
        settingsJson.put(KEY_CARRIER_BACKGROUND_CORNER, _carrierBackgroundCorner.value.toDouble())
        settingsJson.put(KEY_INDICATOR_ICONS_BACKGROUND_ENABLED, _indicatorIconsBackgroundEnabled.value)
        settingsJson.put(KEY_INDICATOR_ICONS_BACKGROUND_CORNER, _indicatorIconsBackgroundCorner.value.toDouble())
        settingsJson.put(KEY_INDICATOR_ICONS_STYLE, _indicatorIconsStyle.value.id)
        settingsJson.put(KEY_INDICATOR_ICONS_SIZE_SCALE, _indicatorIconsSizeScale.value.toDouble())
        settingsJson.put(KEY_BATTERY_INDICATOR_ICONS_DISTANCE_DP, _batteryIndicatorIconsDistanceDp.value.toDouble())
        settingsJson.put(KEY_QQS_CARRIER_SIZE_SCALE, _qqsCarrierSizeScale.value.toDouble())
        settingsJson.put(KEY_QQS_EXPAND_BUTTON_SIZE_SCALE, _qqsExpandButtonSizeScale.value.toDouble())

        // Page Indicator Style & Geometry
        settingsJson.put(KEY_QS_PAGE_INDICATOR_STYLE, _qsPageIndicatorStyle.value.id)
        settingsJson.put(KEY_PI_ACTIVE_LINE_THICKNESS, _piActiveLineThickness.value.toDouble())
        settingsJson.put(KEY_PI_INACTIVE_LINE_THICKNESS, _piInactiveLineThickness.value.toDouble())
        settingsJson.put(KEY_PI_ACTIVE_LINE_WIDTH, _piActiveLineWidth.value.toDouble())
        settingsJson.put(KEY_PI_INACTIVE_LINE_WIDTH, _piInactiveLineWidth.value.toDouble())
        settingsJson.put(KEY_PI_ACTIVE_DOT_RADIUS, _piActiveDotRadius.value.toDouble())
        settingsJson.put(KEY_PI_INACTIVE_DOT_RADIUS, _piInactiveDotRadius.value.toDouble())
        settingsJson.put(KEY_PI_ACTIVE_SLIDING_THICKNESS, _piActiveSlidingThickness.value.toDouble())
        settingsJson.put(KEY_PI_INACTIVE_SLIDING_THICKNESS, _piInactiveSlidingThickness.value.toDouble())

        // QS Tile On-Press Animation & Parameters
        settingsJson.put(KEY_QS_TILE_PRESS_ANIMATION, _qsTilePressAnimation.value.id)
        settingsJson.put(KEY_QS_TILE_RIPPLE_EFFECT, _qsTileRippleEffect.value.id)
        settingsJson.put(KEY_NOTIFICATION_EXPAND_STYLE, _notificationExpandStyle.value.id)
        settingsJson.put(KEY_NOTIFICATION_QUICK_ACTION_STYLE, _notificationQuickActionStyle.value.id)
        settingsJson.put(KEY_QS_PRESS_BOUNCE_SCALE, _qsTilePressBounceScale.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_BOUNCE_BOUNCINESS, _qsTilePressBounceBounciness.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_BOUNCE_DURATION_MS, _qsTilePressBounceDurationMs.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_SQUEEZE_SCALE_Y, _qsTilePressSqueezeScaleY.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_SQUEEZE_SCALE_X, _qsTilePressSqueezeScaleX.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_SQUEEZE_BOUNCINESS, _qsTilePressSqueezeBounciness.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_TILT_ANGLE, _qsTilePressTiltAngle.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_TILT_SCALE, _qsTilePressTiltScale.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_TILT_DEPTH_DP, _qsTilePressTiltDepthDp.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_GLOW_INTENSITY, _qsTilePressGlowIntensity.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_GLOW_SCALE, _qsTilePressGlowScale.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_GLOW_DURATION_MS, _qsTilePressGlowDurationMs.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_WOBBLE_ANGLE, _qsTilePressWobbleAngle.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_WOBBLE_SCALE, _qsTilePressWobbleScale.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_WOBBLE_DURATION_MS, _qsTilePressWobbleDurationMs.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_POP_SCALE, _qsTilePressPopScale.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_POP_BOUNCINESS, _qsTilePressPopBounciness.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_POP_DURATION_MS, _qsTilePressPopDurationMs.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_JELLY_STRENGTH, _qsTilePressJellyStrength.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_JELLY_DURATION_MS, _qsTilePressJellyDurationMs.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_SPIN_ANGLE, _qsTilePressSpinAngle.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_SPIN_SCALE, _qsTilePressSpinScale.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_HEARTBEAT_SCALE, _qsTilePressHeartbeatScale.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_HEARTBEAT_DURATION_MS, _qsTilePressHeartbeatDurationMs.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_HOP_HEIGHT_DP, _qsTilePressHopHeightDp.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_HOP_SCALE, _qsTilePressHopScale.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_HOP_BOUNCINESS, _qsTilePressHopBounciness.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_RUBBER_STRETCH, _qsTilePressRubberStretch.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_RUBBER_DURATION_MS, _qsTilePressRubberDurationMs.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_CLICK_SCALE, _qsTilePressClickScale.value.toDouble())
        settingsJson.put(KEY_QS_PRESS_CLICK_DEPTH_DP, _qsTilePressClickDepthDp.value.toDouble())

        // Header / Footer / Carrier / Drag Handle Tweaks
        settingsJson.put(KEY_DATE_POSITION, _datePosition.value.id)
        settingsJson.put(KEY_SHOW_DATE_IN_QQS_HEADER, _showDateInQqsHeader.value)
        settingsJson.put(KEY_EDIT_BUTTON_POSITION, _editButtonPosition.value.id)
        settingsJson.put(KEY_MOVE_COLLAPSE_TO_QQS_FOOTER, _moveCollapseToQqsFooter.value)
        settingsJson.put("battery_percentage_location", _batteryPercentageLocation.value.id)
        settingsJson.put(KEY_INDICATOR_ICONS_POSITION, _indicatorIconsPosition.value.id)
        settingsJson.put("settings_icon_location", _settingsIconLocation.value.id)
        settingsJson.put(KEY_HIDE_QQS_DRAG_HANDLE, _hideQqsDragHandle.value)
        settingsJson.put(KEY_HIDE_QQS_TILES, _hideQqsTiles.value)
        settingsJson.put(KEY_HIDE_QQS_EMPTY_NOTIF_LABELS, _hideQqsEmptyNotifLabels.value)
        settingsJson.put(KEY_DRAG_HANDLE_VERTICAL_OFFSET, _dragHandleVerticalOffset.value.toDouble())
        settingsJson.put(KEY_DRAG_HANDLE_LENGTH, _dragHandleLength.value.toDouble())
        settingsJson.put(KEY_SHOW_CARRIER, _showCarrier.value)
        settingsJson.put(KEY_SHOW_CARRIER_DIVIDER, _showCarrierDivider.value)
        settingsJson.put(KEY_CARRIER_DIVIDER_AS_LINE, _carrierDividerAsLine.value)
        settingsJson.put(KEY_HIDE_CARRIER_IN_EXPANDED, _hideCarrierInExpanded.value)

        // Per-Element Monet Colors
        settingsJson.put(KEY_DISABLE_MONET_NOTIF_TEXT, _disableMonetNotifText.value)
        settingsJson.put(KEY_ELEM_NOTIF_CONTAINER_TERTIARY, _notifContainerColorTertiary.value)
        settingsJson.put(KEY_ELEM_SURFACE_BG_TERTIARY_LIGHT, _surfaceBgColorTertiaryLight.value)
        settingsJson.put(KEY_ELEM_SURFACE_BG_TERTIARY_DARK, _surfaceBgColorTertiaryDark.value)
        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_TERTIARY_LIGHT, _panelContainerColorTertiaryLight.value)
        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_TERTIARY_DARK, _panelContainerColorTertiaryDark.value)
        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_TERTIARY_LIGHT, _headerGradientColorTertiaryLight.value)
        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_TERTIARY_DARK, _headerGradientColorTertiaryDark.value)
        settingsJson.put(KEY_ELEM_QS_TILES_TERTIARY_LIGHT, _qsTilesColorTertiaryLight.value)
        settingsJson.put(KEY_ELEM_QS_TILES_TERTIARY_DARK, _qsTilesColorTertiaryDark.value)
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_TERTIARY_LIGHT, _inactiveTilesColorTertiaryLight.value)
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_TERTIARY_DARK, _inactiveTilesColorTertiaryDark.value)
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_PRIMARY_LIGHT, _inactiveTilesColorPrimaryLight.value)
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_PRIMARY_DARK, _inactiveTilesColorPrimaryDark.value)
        settingsJson.put(KEY_ELEM_SLIDERS_TERTIARY_LIGHT, _slidersColorTertiaryLight.value)
        settingsJson.put(KEY_ELEM_SLIDERS_TERTIARY_DARK, _slidersColorTertiaryDark.value)
        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_TERTIARY_LIGHT, _miscElementsColorTertiaryLight.value)
        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_TERTIARY_DARK, _miscElementsColorTertiaryDark.value)
        settingsJson.put(KEY_ELEM_CLEAR_ALL_TERTIARY_LIGHT, _clearAllColorTertiaryLight.value)
        settingsJson.put(KEY_ELEM_CLEAR_ALL_TERTIARY_DARK, _clearAllColorTertiaryDark.value)

        settingsJson.put(KEY_ELEM_SURFACE_BG_HUE_LIGHT, _surfaceBgHueLight.value.toDouble())
        settingsJson.put(KEY_ELEM_SURFACE_BG_SAT_LIGHT, _surfaceBgSatLight.value.toDouble())
        settingsJson.put(KEY_ELEM_SURFACE_BG_VAL_LIGHT, _surfaceBgValLight.value.toDouble())
        settingsJson.put(KEY_ELEM_SURFACE_BG_HUE_DARK, _surfaceBgHueDark.value.toDouble())
        settingsJson.put(KEY_ELEM_SURFACE_BG_SAT_DARK, _surfaceBgSatDark.value.toDouble())
        settingsJson.put(KEY_ELEM_SURFACE_BG_VAL_DARK, _surfaceBgValDark.value.toDouble())
        settingsJson.put(KEY_ELEM_SURFACE_BG_USE_CUSTOM_LIGHT, _surfaceBgUseCustomLight.value)
        settingsJson.put(KEY_ELEM_SURFACE_BG_USE_CUSTOM_DARK, _surfaceBgUseCustomDark.value)
        settingsJson.put(KEY_ELEM_SURFACE_BG_CUSTOM_COLOR_LIGHT, _surfaceBgCustomColorLight.value)
        settingsJson.put(KEY_ELEM_SURFACE_BG_CUSTOM_COLOR_DARK, _surfaceBgCustomColorDark.value)
        settingsJson.put(KEY_ELEM_SURFACE_BG_MODE_LIGHT, _surfaceBgColorModeLight.value.id)
        settingsJson.put(KEY_ELEM_SURFACE_BG_MODE_DARK, _surfaceBgColorModeDark.value.id)

        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_HUE_LIGHT, _panelContainerHueLight.value.toDouble())
        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_SAT_LIGHT, _panelContainerSatLight.value.toDouble())
        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_VAL_LIGHT, _panelContainerValLight.value.toDouble())
        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_HUE_DARK, _panelContainerHueDark.value.toDouble())
        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_SAT_DARK, _panelContainerSatDark.value.toDouble())
        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_VAL_DARK, _panelContainerValDark.value.toDouble())
        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_USE_CUSTOM_LIGHT, _panelContainerUseCustomLight.value)
        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_USE_CUSTOM_DARK, _panelContainerUseCustomDark.value)
        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_CUSTOM_COLOR_LIGHT, _panelContainerCustomColorLight.value)
        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_CUSTOM_COLOR_DARK, _panelContainerCustomColorDark.value)
        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_MODE_LIGHT, _panelContainerColorModeLight.value.id)
        settingsJson.put(KEY_ELEM_PANEL_CONTAINER_MODE_DARK, _panelContainerColorModeDark.value.id)

        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_HUE_LIGHT, _headerGradientHueLight.value.toDouble())
        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_SAT_LIGHT, _headerGradientSatLight.value.toDouble())
        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_VAL_LIGHT, _headerGradientValLight.value.toDouble())
        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_HUE_DARK, _headerGradientHueDark.value.toDouble())
        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_SAT_DARK, _headerGradientSatDark.value.toDouble())
        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_VAL_DARK, _headerGradientValDark.value.toDouble())
        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_USE_CUSTOM_LIGHT, _headerGradientUseCustomLight.value)
        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_USE_CUSTOM_DARK, _headerGradientUseCustomDark.value)
        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_CUSTOM_COLOR_LIGHT, _headerGradientCustomColorLight.value)
        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_CUSTOM_COLOR_DARK, _headerGradientCustomColorDark.value)
        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_MODE_LIGHT, _headerGradientColorModeLight.value.id)
        settingsJson.put(KEY_ELEM_HEADER_GRADIENT_MODE_DARK, _headerGradientColorModeDark.value.id)

        settingsJson.put(KEY_ELEM_QS_TILES_HUE_LIGHT, _qsTilesHueLight.value.toDouble())
        settingsJson.put(KEY_ELEM_QS_TILES_SAT_LIGHT, _qsTilesSatLight.value.toDouble())
        settingsJson.put(KEY_ELEM_QS_TILES_VAL_LIGHT, _qsTilesValLight.value.toDouble())
        settingsJson.put(KEY_ELEM_QS_TILES_HUE_DARK, _qsTilesHueDark.value.toDouble())
        settingsJson.put(KEY_ELEM_QS_TILES_SAT_DARK, _qsTilesSatDark.value.toDouble())
        settingsJson.put(KEY_ELEM_QS_TILES_VAL_DARK, _qsTilesValDark.value.toDouble())
        settingsJson.put(KEY_ELEM_QS_TILES_USE_CUSTOM_LIGHT, _qsTilesUseCustomLight.value)
        settingsJson.put(KEY_ELEM_QS_TILES_USE_CUSTOM_DARK, _qsTilesUseCustomDark.value)
        settingsJson.put(KEY_ELEM_QS_TILES_CUSTOM_COLOR_LIGHT, _qsTilesCustomColorLight.value)
        settingsJson.put(KEY_ELEM_QS_TILES_CUSTOM_COLOR_DARK, _qsTilesCustomColorDark.value)
        settingsJson.put(KEY_ELEM_QS_TILES_MODE_LIGHT, _qsTilesColorModeLight.value.id)
        settingsJson.put(KEY_ELEM_QS_TILES_MODE_DARK, _qsTilesColorModeDark.value.id)

        settingsJson.put(KEY_ELEM_INACTIVE_TILES_HUE_LIGHT, _inactiveTilesHueLight.value.toDouble())
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_SAT_LIGHT, _inactiveTilesSatLight.value.toDouble())
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_VAL_LIGHT, _inactiveTilesValLight.value.toDouble())
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_HUE_DARK, _inactiveTilesHueDark.value.toDouble())
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_SAT_DARK, _inactiveTilesSatDark.value.toDouble())
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_VAL_DARK, _inactiveTilesValDark.value.toDouble())
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_USE_CUSTOM_LIGHT, _inactiveTilesUseCustomLight.value)
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_USE_CUSTOM_DARK, _inactiveTilesUseCustomDark.value)
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_CUSTOM_COLOR_LIGHT, _inactiveTilesCustomColorLight.value)
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_CUSTOM_COLOR_DARK, _inactiveTilesCustomColorDark.value)
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_MODE_LIGHT, _inactiveTilesColorModeLight.value.id)
        settingsJson.put(KEY_ELEM_INACTIVE_TILES_MODE_DARK, _inactiveTilesColorModeDark.value.id)

        settingsJson.put(KEY_ELEM_SLIDERS_HUE_LIGHT, _slidersHueLight.value.toDouble())
        settingsJson.put(KEY_ELEM_SLIDERS_SAT_LIGHT, _slidersSatLight.value.toDouble())
        settingsJson.put(KEY_ELEM_SLIDERS_VAL_LIGHT, _slidersValLight.value.toDouble())
        settingsJson.put(KEY_ELEM_SLIDERS_HUE_DARK, _slidersHueDark.value.toDouble())
        settingsJson.put(KEY_ELEM_SLIDERS_SAT_DARK, _slidersSatDark.value.toDouble())
        settingsJson.put(KEY_ELEM_SLIDERS_VAL_DARK, _slidersValDark.value.toDouble())
        settingsJson.put(KEY_ELEM_SLIDERS_USE_CUSTOM_LIGHT, _slidersUseCustomLight.value)
        settingsJson.put(KEY_ELEM_SLIDERS_USE_CUSTOM_DARK, _slidersUseCustomDark.value)
        settingsJson.put(KEY_ELEM_SLIDERS_CUSTOM_COLOR_LIGHT, _slidersCustomColorLight.value)
        settingsJson.put(KEY_ELEM_SLIDERS_CUSTOM_COLOR_DARK, _slidersCustomColorDark.value)
        settingsJson.put(KEY_ELEM_SLIDERS_MODE_LIGHT, _slidersColorModeLight.value.id)
        settingsJson.put(KEY_ELEM_SLIDERS_MODE_DARK, _slidersColorModeDark.value.id)

        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_HUE_LIGHT, _miscElementsHueLight.value.toDouble())
        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_SAT_LIGHT, _miscElementsSatLight.value.toDouble())
        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_VAL_LIGHT, _miscElementsValLight.value.toDouble())
        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_HUE_DARK, _miscElementsHueDark.value.toDouble())
        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_SAT_DARK, _miscElementsSatDark.value.toDouble())
        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_VAL_DARK, _miscElementsValDark.value.toDouble())
        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_USE_CUSTOM_LIGHT, _miscElementsUseCustomLight.value)
        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_USE_CUSTOM_DARK, _miscElementsUseCustomDark.value)
        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_CUSTOM_COLOR_LIGHT, _miscElementsCustomColorLight.value)
        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_CUSTOM_COLOR_DARK, _miscElementsCustomColorDark.value)
        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_MODE_LIGHT, _miscElementsColorModeLight.value.id)
        settingsJson.put(KEY_ELEM_MISC_ELEMENTS_MODE_DARK, _miscElementsColorModeDark.value.id)

        settingsJson.put(KEY_ELEM_CLEAR_ALL_HUE_LIGHT, _clearAllHueLight.value.toDouble())
        settingsJson.put(KEY_ELEM_CLEAR_ALL_SAT_LIGHT, _clearAllSatLight.value.toDouble())
        settingsJson.put(KEY_ELEM_CLEAR_ALL_VAL_LIGHT, _clearAllValLight.value.toDouble())
        settingsJson.put(KEY_ELEM_CLEAR_ALL_HUE_DARK, _clearAllHueDark.value.toDouble())
        settingsJson.put(KEY_ELEM_CLEAR_ALL_SAT_DARK, _clearAllSatDark.value.toDouble())
        settingsJson.put(KEY_ELEM_CLEAR_ALL_VAL_DARK, _clearAllValDark.value.toDouble())
        settingsJson.put(KEY_ELEM_CLEAR_ALL_USE_CUSTOM_LIGHT, _clearAllUseCustomLight.value)
        settingsJson.put(KEY_ELEM_CLEAR_ALL_USE_CUSTOM_DARK, _clearAllUseCustomDark.value)
        settingsJson.put(KEY_ELEM_CLEAR_ALL_CUSTOM_COLOR_LIGHT, _clearAllCustomColorLight.value)
        settingsJson.put(KEY_ELEM_CLEAR_ALL_CUSTOM_COLOR_DARK, _clearAllCustomColorDark.value)
        settingsJson.put(KEY_ELEM_CLEAR_ALL_MODE_LIGHT, _clearAllColorModeLight.value.id)
        settingsJson.put(KEY_ELEM_CLEAR_ALL_MODE_DARK, _clearAllColorModeDark.value.id)

        settingsJson.put(KEY_ELEM_ACTIVE_COMP_ARC_MODE_LIGHT, _activeCompArcModeLight.value.id)
        settingsJson.put(KEY_ELEM_ACTIVE_COMP_ARC_MODE_DARK, _activeCompArcModeDark.value.id)
        settingsJson.put(KEY_ELEM_ACTIVE_COMP_ARC_HUE_LIGHT, _activeCompArcHueLight.value.toDouble())
        settingsJson.put(KEY_ELEM_ACTIVE_COMP_ARC_SAT_LIGHT, _activeCompArcSatLight.value.toDouble())
        settingsJson.put(KEY_ELEM_ACTIVE_COMP_ARC_VAL_LIGHT, _activeCompArcValLight.value.toDouble())
        settingsJson.put(KEY_ELEM_ACTIVE_COMP_ARC_HUE_DARK, _activeCompArcHueDark.value.toDouble())
        settingsJson.put(KEY_ELEM_ACTIVE_COMP_ARC_SAT_DARK, _activeCompArcSatDark.value.toDouble())
        settingsJson.put(KEY_ELEM_ACTIVE_COMP_ARC_VAL_DARK, _activeCompArcValDark.value.toDouble())
        settingsJson.put(KEY_ELEM_ACTIVE_COMP_ARC_USE_CUSTOM_LIGHT, _activeCompArcUseCustomLight.value)
        settingsJson.put(KEY_ELEM_ACTIVE_COMP_ARC_USE_CUSTOM_DARK, _activeCompArcUseCustomDark.value)
        settingsJson.put(KEY_ELEM_ACTIVE_COMP_ARC_CUSTOM_COLOR_LIGHT, _activeCompArcCustomColorLight.value)
        settingsJson.put(KEY_ELEM_ACTIVE_COMP_ARC_CUSTOM_COLOR_DARK, _activeCompArcCustomColorDark.value)

        settingsJson.put(KEY_ELEM_INACTIVE_COMP_ARC_MODE_LIGHT, _inactiveCompArcModeLight.value.id)
        settingsJson.put(KEY_ELEM_INACTIVE_COMP_ARC_MODE_DARK, _inactiveCompArcModeDark.value.id)
        settingsJson.put(KEY_ELEM_INACTIVE_COMP_ARC_HUE_LIGHT, _inactiveCompArcHueLight.value.toDouble())
        settingsJson.put(KEY_ELEM_INACTIVE_COMP_ARC_SAT_LIGHT, _inactiveCompArcSatLight.value.toDouble())
        settingsJson.put(KEY_ELEM_INACTIVE_COMP_ARC_VAL_LIGHT, _inactiveCompArcValLight.value.toDouble())
        settingsJson.put(KEY_ELEM_INACTIVE_COMP_ARC_HUE_DARK, _inactiveCompArcHueDark.value.toDouble())
        settingsJson.put(KEY_ELEM_INACTIVE_COMP_ARC_SAT_DARK, _inactiveCompArcSatDark.value.toDouble())
        settingsJson.put(KEY_ELEM_INACTIVE_COMP_ARC_VAL_DARK, _inactiveCompArcValDark.value.toDouble())
        settingsJson.put(KEY_ELEM_INACTIVE_COMP_ARC_USE_CUSTOM_LIGHT, _inactiveCompArcUseCustomLight.value)
        settingsJson.put(KEY_ELEM_INACTIVE_COMP_ARC_USE_CUSTOM_DARK, _inactiveCompArcUseCustomDark.value)
        settingsJson.put(KEY_ELEM_INACTIVE_COMP_ARC_CUSTOM_COLOR_LIGHT, _inactiveCompArcCustomColorLight.value)
        settingsJson.put(KEY_ELEM_INACTIVE_COMP_ARC_CUSTOM_COLOR_DARK, _inactiveCompArcCustomColorDark.value)

        settingsJson.put(KEY_ELEM_COMP_ARC_TRACK_MODE_LIGHT, _compArcTrackModeLight.value.id)
        settingsJson.put(KEY_ELEM_COMP_ARC_TRACK_MODE_DARK, _compArcTrackModeDark.value.id)
        settingsJson.put(KEY_ELEM_COMP_ARC_TRACK_HUE_LIGHT, _compArcTrackHueLight.value.toDouble())
        settingsJson.put(KEY_ELEM_COMP_ARC_TRACK_SAT_LIGHT, _compArcTrackSatLight.value.toDouble())
        settingsJson.put(KEY_ELEM_COMP_ARC_TRACK_VAL_LIGHT, _compArcTrackValLight.value.toDouble())
        settingsJson.put(KEY_ELEM_COMP_ARC_TRACK_HUE_DARK, _compArcTrackHueDark.value.toDouble())
        settingsJson.put(KEY_ELEM_COMP_ARC_TRACK_SAT_DARK, _compArcTrackSatDark.value.toDouble())
        settingsJson.put(KEY_ELEM_COMP_ARC_TRACK_VAL_DARK, _compArcTrackValDark.value.toDouble())
        settingsJson.put(KEY_ELEM_COMP_ARC_TRACK_USE_CUSTOM_LIGHT, _compArcTrackUseCustomLight.value)
        settingsJson.put(KEY_ELEM_COMP_ARC_TRACK_USE_CUSTOM_DARK, _compArcTrackUseCustomDark.value)
        settingsJson.put(KEY_ELEM_COMP_ARC_TRACK_CUSTOM_COLOR_LIGHT, _compArcTrackCustomColorLight.value)
        settingsJson.put(KEY_ELEM_COMP_ARC_TRACK_CUSTOM_COLOR_DARK, _compArcTrackCustomColorDark.value)

        settingsJson.put(KEY_ELEM_HEADER_INDICATORS_MODE_LIGHT, _headerIndicatorsModeLight.value.id)
        settingsJson.put(KEY_ELEM_HEADER_INDICATORS_MODE_DARK, _headerIndicatorsModeDark.value.id)
        settingsJson.put(KEY_ELEM_HEADER_INDICATORS_HUE_LIGHT, _headerIndicatorsHueLight.value.toDouble())
        settingsJson.put(KEY_ELEM_HEADER_INDICATORS_SAT_LIGHT, _headerIndicatorsSatLight.value.toDouble())
        settingsJson.put(KEY_ELEM_HEADER_INDICATORS_VAL_LIGHT, _headerIndicatorsValLight.value.toDouble())
        settingsJson.put(KEY_ELEM_HEADER_INDICATORS_HUE_DARK, _headerIndicatorsHueDark.value.toDouble())
        settingsJson.put(KEY_ELEM_HEADER_INDICATORS_SAT_DARK, _headerIndicatorsSatDark.value.toDouble())
        settingsJson.put(KEY_ELEM_HEADER_INDICATORS_VAL_DARK, _headerIndicatorsValDark.value.toDouble())
        settingsJson.put(KEY_ELEM_HEADER_INDICATORS_USE_CUSTOM_LIGHT, _headerIndicatorsUseCustomLight.value)
        settingsJson.put(KEY_ELEM_HEADER_INDICATORS_USE_CUSTOM_DARK, _headerIndicatorsUseCustomDark.value)
        settingsJson.put(KEY_ELEM_HEADER_INDICATORS_CUSTOM_COLOR_LIGHT, _headerIndicatorsCustomColorLight.value)
        settingsJson.put(KEY_ELEM_HEADER_INDICATORS_CUSTOM_COLOR_DARK, _headerIndicatorsCustomColorDark.value)

        // Ensure all style-scoped QS Design & Tweaks keys in quickpanel_prefs are mirrored into JSON
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        for ((k, v) in prefs.all) {
            if (!k.startsWith("style_")) continue
            when (v) {
                is Boolean -> settingsJson.put(k, v)
                is Int -> settingsJson.put(k, v)
                is Long -> settingsJson.put(k, v)
                is Float -> settingsJson.put(k, v.toDouble())
                is String -> settingsJson.put(k, v)
            }
        }
    }

    fun populateAllSettingsToJson(context: Context, settingsJson: org.json.JSONObject) {
        populateAllQsDesignAndTweaksToJson(context, settingsJson)

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Basic Settings / Theme / Legacy Panel Color & Media Artwork
        settingsJson.put(KEY_THEME_MODE, _themeMode.value.id)
        settingsJson.put(KEY_FOLLOW_LEGACY_SYSTEM_ACCENT, _followLegacySystemAccent.value)
        settingsJson.put(KEY_LEGACY_OVERLAY_OVER_SYSTEM_BARS, _legacyOverlayOverSystemBars.value)
        settingsJson.put(KEY_MATERIAL2_SETTINGS_DESIGN, _material2SettingsDesign.value)
        _qsBackgroundColor.value?.let { settingsJson.put(KEY_QS_BACKGROUND_COLOR, it) }
        _qsPanelBackgroundColor.value?.let { settingsJson.put(KEY_QS_PANEL_BACKGROUND_COLOR, it) }
        settingsJson.put(KEY_USE_MEDIA_ARTWORK_COLORS, _useMediaArtworkColors.value)

        // App & Privilege / Performance / Debug / Miscellaneous
        settingsJson.put(KEY_INITIAL_SETUP_COMPLETED, _initialSetupCompleted.value)
        settingsJson.put(KEY_PRIVILEGE_MODE, _privilegeMode.value.name)
        settingsJson.put(KEY_USE_PRIME_CORE_AFFINITY, _usePrimeCoreAffinity.value)
        settingsJson.put(KEY_ANIMATION_SPEED_SCALE, _animationSpeedScale.value.toDouble())
        settingsJson.put(KEY_DISABLE_PANEL_ANIMATIONS, _disablePanelAnimations.value)
        settingsJson.put(KEY_MIN_BRIGHTNESS, _minBrightness.value)
        settingsJson.put(KEY_MAX_BRIGHTNESS, _maxBrightness.value)
        settingsJson.put(KEY_FORCE_SHOW_MEDIA_PREVIEW, _forceShowMediaPreview.value)
        settingsJson.put(KEY_ENDLESS_ROOT_MODE, _endlessRootMode.value)
        settingsJson.put(KEY_COLLAPSE_EXPAND_OPTIONS, _collapseExpandOptions.value)
        settingsJson.put(KEY_COLLAPSE_EXPAND_SUBHEADERS, _collapseExpandSubheaders.value)
        settingsJson.put("overlay_enabled", prefs.getBoolean("overlay_enabled", true))
        settingsJson.put("caffeine_default_timeout", prefs.getInt("caffeine_default_timeout", 30000))

        // Feature Pinning & Hiding
        settingsJson.put(KEY_PINNED_FEATURES, org.json.JSONArray(_pinnedFeatures.value))
        settingsJson.put(KEY_HIDDEN_FEATURES, org.json.JSONArray(_hiddenFeatures.value))
        settingsJson.put(KEY_HIDDEN_TILE_IDS, _hiddenTileIds.value.joinToString(","))
        prefs.getString(KEY_SAVED_ACTIVE_TILE_IDS, null)?.let {
            settingsJson.put(KEY_SAVED_ACTIVE_TILE_IDS, it)
        }
        if (_savedLayoutPresets.value.isNotEmpty()) {
            settingsJson.put(KEY_CUSTOM_LAYOUT_PRESETS, serializeSavedLayoutPresetsJson(_savedLayoutPresets.value))
        }

        // Triggers, Override & Detectors
        settingsJson.put(KEY_INVISIBLE_STATUS_BAR_TRIGGER, _invisibleStatusBarTrigger.value)
        settingsJson.put(KEY_FORCE_IMMERSIVE_TRIGGER, _forceImmersiveTrigger.value)
        settingsJson.put(KEY_OVERRIDE_SYSTEM_QS, _overrideSystemQs.value)
        settingsJson.put(KEY_STRICT_SHADE_DETECTION, _strictShadeDetection.value)
        settingsJson.put(KEY_AUTO_SYSTEM_PANEL_CLOSING, _autoSystemPanelClosing.value)
        settingsJson.put(KEY_DETECTOR_COOLDOWN_MS, _detectorCooldownMs.value)
        settingsJson.put(KEY_PANEL_REPLACEMENT_DELAY_MS, _panelReplacementDelayMs.value)
        settingsJson.put(KEY_STOCK_SHADE_WHITELIST, org.json.JSONArray(_stockShadeWhitelist.value.sorted()))
        settingsJson.put(KEY_CUSTOM_BLACKLIST_PACKAGES, org.json.JSONArray(_customBlacklistPackages.value.sorted()))
        settingsJson.put(KEY_CUSTOM_BLACKLIST_CLASSES, org.json.JSONArray(_customBlacklistClasses.value.sorted()))

        // Volume Panel
        settingsJson.put(KEY_ENABLE_CUSTOM_VOLUME_PANEL, _enableCustomVolumePanel.value)

        // Heads-Up Overlay, Design & Interactions
        settingsJson.put(KEY_ENABLE_SYSTEM_HEADS_UP, _enableSystemHeadsUp.value)
        settingsJson.put(KEY_ENABLE_HEADS_UP_OVERLAY, _enableHeadsUpOverlay.value)
        settingsJson.put(KEY_HEADS_UP_TIMEOUT_SECONDS, _headsUpTimeoutSeconds.value)
        settingsJson.put(KEY_HEADS_UP_EDGE_TO_EDGE, _headsUpEdgeToEdge.value)
        settingsJson.put(KEY_HEADS_UP_CORNER_RADIUS, _headsUpCornerRadius.value)
        settingsJson.put(KEY_HEADS_UP_ELEVATION, _headsUpElevation.value)
        settingsJson.put(KEY_HEADS_UP_TOP_MARGIN, _headsUpTopMargin.value)
        settingsJson.put(KEY_HEADS_UP_SWIPE_UP_ACTION, _headsUpSwipeUpAction.value.id)
        settingsJson.put(KEY_HEADS_UP_SWIPE_DOWN_ACTION, _headsUpSwipeDownAction.value.id)
        settingsJson.put(KEY_HEADS_UP_SWIPE_LEFT_ACTION, _headsUpSwipeLeftAction.value.id)
        settingsJson.put(KEY_HEADS_UP_SWIPE_RIGHT_ACTION, _headsUpSwipeRightAction.value.id)
        settingsJson.put(KEY_HEADS_UP_SINGLE_TAP_ACTION, _headsUpSingleTapAction.value.id)
        settingsJson.put(KEY_HEADS_UP_DOUBLE_TAP_ACTION, _headsUpDoubleTapAction.value.id)
        settingsJson.put(KEY_HEADS_UP_LONG_PRESS_ACTION, _headsUpLongPressAction.value.id)
        settingsJson.put(KEY_HEADS_UP_SNOOZE_DURATION_MINUTES, _headsUpSnoozeDurationMinutes.value)

        // Screen Recording
        settingsJson.put(KEY_SCREEN_RECORD_RESOLUTION, _screenRecordResolution.value.id)
        settingsJson.put(KEY_SCREEN_RECORD_AUDIO_SOURCE, _screenRecordAudioSource.value.id)
        settingsJson.put(KEY_SCREEN_RECORD_FPS, _screenRecordFps.value.id)
        settingsJson.put(KEY_SCREEN_RECORD_SHOW_TOUCHES, _screenRecordShowTouches.value)
    }

    fun importPrefsFromJsonObject(
        context: Context,
        json: org.json.JSONObject,
        clearExisting: Boolean = true
    ): Boolean {
        return try {
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val preserveRootGrant = prefs.getBoolean("root_access_granted", false)
            val preserveDebugToken = prefs.getString("firebase_appcheck_debug_token", null)
            val preserveOverlayEnabled = prefs.getBoolean("overlay_enabled", true)
            val preserveSetupCompleted = prefs.getBoolean(KEY_INITIAL_SETUP_COMPLETED, false)

            val editor = prefs.edit()
            if (clearExisting) {
                editor.clear()
                if (preserveRootGrant) editor.putBoolean("root_access_granted", true)
                if (preserveDebugToken != null) editor.putString("firebase_appcheck_debug_token", preserveDebugToken)
                if (!json.has("overlay_enabled")) {
                    editor.putBoolean("overlay_enabled", preserveOverlayEnabled)
                }
                if (!json.has(KEY_INITIAL_SETUP_COMPLETED)) {
                    editor.putBoolean(KEY_INITIAL_SETUP_COMPLETED, preserveSetupCompleted)
                }
            }

            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (json.isNull(key)) continue
                if (key == "root_access_granted" || key == "firebase_appcheck_debug_token") continue
                writeJsonValueToEditor(editor, key, json.get(key))
            }
            editor.commit()
            init(appCtx, forceRefresh = true)
            notifyBackupImported()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun importSettingsJson(context: Context, jsonString: String): Boolean {
        return try {
            val json = org.json.JSONObject(jsonString)
            if (json.length() == 0) return false
            importPrefsFromJsonObject(context, json, clearExisting = true)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun setQsBackgroundColor(context: Context, color: Int?) {
        _qsBackgroundColor.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        if (color != null) {
            editor.putInt(KEY_QS_BACKGROUND_COLOR, color)
        } else {
            editor.remove(KEY_QS_BACKGROUND_COLOR)
        }
        editor.apply()
    }

    fun setQsPanelBackgroundColor(context: Context, color: Int?) {
        _qsPanelBackgroundColor.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        if (color != null) {
            editor.putInt(KEY_QS_PANEL_BACKGROUND_COLOR, color)
        } else {
            editor.remove(KEY_QS_PANEL_BACKGROUND_COLOR)
        }
        editor.apply()
    }

    fun setQsBackgroundCorner(context: Context, corner: Float) {
        _qsBackgroundCorner.value = corner
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat(KEY_QS_BACKGROUND_CORNER, corner)
            .putFloat(getStyleKey(KEY_QS_BACKGROUND_CORNER), corner)
            .putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            .apply()
    }

    // -------------------------------------------------------------------------
    // Custom Layout Presets (0..5: Global, Tile Positions/Sizes, Tile Styling,
    // Complication Styling, Widget Positions, Widget Sizes)
    // -------------------------------------------------------------------------

    private fun isPresetWidgetTileId(tileId: String): Boolean =
        tileId.startsWith("app_widget_") && tileId.removePrefix("app_widget_").toIntOrNull() != null

    private fun isPresetComplicationTileId(tileId: String): Boolean =
        tileId.startsWith("comp_") || tileId.startsWith("complication_") || tileId == "battery"

    private val PRESET_BUCKET_EXCLUDED_GLOBAL_BASE_KEYS = setOf(
        // Handled by buckets 1, 2, 4, 5
        KEY_TILE_CELL_SPANS,
        KEY_ADVANCED_TILE_POSITIONS,
        KEY_ADVANCED_PAGE_LAYER_ORDERS,
        KEY_TILE_CUSTOM_SHAPES,
        KEY_TILE_CUSTOM_INACTIVE_SHAPES,
        KEY_TILE_CORNER_STYLES,
        KEY_LARGE_TILE_STYLES,
        KEY_TILE_INSIDE_STYLES,
        KEY_HIDDEN_TILE_IDS,
        // Handled by bucket 3 (Complication Styling)
        KEY_COMPLICATION_TILE_SHAPE,
        KEY_INACTIVE_COMPLICATION_TILE_SHAPE,
        KEY_COMPLICATION_ARC_THICKNESS,
        KEY_COMPLICATION_OUTLINE_ENABLED,
        KEY_COMPLICATION_SUBLINE_PLACEMENT,
        KEY_BRIGHTNESS_TILE_SLIDER_STYLE,
        KEY_VOLUME_TILE_SLIDER_STYLE,
        KEY_VOLUME_2X2_VARIANT,
        KEY_MEDIA_4X1_HIDE_ARTWORK,
        KEY_MEDIA_4X1_SHOW_PREV,
        KEY_MEDIA_4X1_SHOW_PLAY_PAUSE,
        KEY_MEDIA_4X1_SHOW_NEXT,
        KEY_BATTERY_COMPLICATION_CORNER_DP,
        KEY_COMPLICATION_WIDTH_SCALE,
        KEY_ENABLE_QQS_COMPLICATIONS_ROW,
        KEY_QQS_2X1_COMPLICATION_IDS,
        KEY_QQS_2X1_HORIZONTAL_LINE,
        KEY_QQS_2X1_PERIMETER_PROGRESS,
        KEY_QQS_2X1_ACTIVE_CORNER_DP,
        KEY_QQS_2X1_INACTIVE_CORNER_DP,
        KEY_QQS_2X1_TILE_HEIGHT_DP,
        // Handled by bucket 5 (Widget Sizes & Defaults)
        KEY_APP_WIDGET_REMOVE_BACKGROUND,
        KEY_APP_WIDGET_CONTENT_PADDING_DP,
        KEY_APP_WIDGET_WIDTH_SCALE,
        KEY_APP_WIDGET_HIDE_SUBTITLES,
        // Handled by bucket 6 (QQS Layout, Per-Category Styling, Rows, Tile Size, Icons/Row)
        KEY_QQS_CUSTOM_TILE_IDS,
        KEY_QQS_CUSTOM_LAYOUT_ENABLED,
        KEY_QQS_TILE_CELL_SPANS,
        KEY_QQS_ADVANCED_TILE_POSITIONS,
        KEY_QQS_ROW_COUNT,
        KEY_QQS_PAGE_ROW_HEIGHTS,
        KEY_QQS_PAGE_LAYER_ORDERS,
        KEY_QQS_TILE_SIZE,
        KEY_QQS_TILE_COUNT,
        KEY_QQS_LARGE_TILE_STYLES,
        KEY_QQS_TILE_CUSTOM_SHAPES,
        KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES,
        KEY_QQS_TILE_CORNER_STYLES,
        KEY_QQS_TILE_INSIDE_STYLES,
        KEY_QQS_GLOBAL_TILE_SETTINGS,
        KEY_QS_LANDSCAPE_LAYOUT
    )

    private fun isExcludedFromPresetGlobalJson(key: String): Boolean {
        val base = stripStylePrefix(key)
        return base in PRESET_BUCKET_EXCLUDED_GLOBAL_BASE_KEYS
    }

    private fun buildPresetStyleSection(
        activeShapes: Map<String, String>,
        inactiveShapes: Map<String, String>,
        cornerStyles: Map<String, com.example.model.TileCornerStyle>,
        largeStyles: Map<String, LargeTileCustomStyle>,
        insideStyles: Map<String, com.example.model.TileInsideStyle>,
        predicate: (String) -> Boolean
    ): PresetTileStyleSection {
        return PresetTileStyleSection(
            customActiveShapes = activeShapes.filterKeys(predicate),
            customInactiveShapes = inactiveShapes.filterKeys(predicate),
            cornerStyles = cornerStyles.filterKeys(predicate),
            largeStyles = largeStyles.filterKeys(predicate),
            insideStyles = insideStyles.filterKeys(predicate)
        )
    }

    private fun serializePresetStyleSectionJson(section: PresetTileStyleSection): org.json.JSONObject {
        return org.json.JSONObject().apply {
            put("activeShapes", org.json.JSONObject(serializeTileCustomShapesJson(section.customActiveShapes)))
            put("inactiveShapes", org.json.JSONObject(serializeTileCustomShapesJson(section.customInactiveShapes)))
            put("cornerStyles", org.json.JSONObject(serializeTileCornerStylesJson(section.cornerStyles)))
            put("largeStyles", org.json.JSONObject(serializeLargeTileStylesJson(section.largeStyles)))
            put("insideStyles", org.json.JSONObject(serializeTileInsideStylesJson(section.insideStyles)))
        }
    }

    private fun parsePresetStyleSectionJson(obj: org.json.JSONObject?): PresetTileStyleSection {
        if (obj == null) return PresetTileStyleSection()
        return PresetTileStyleSection(
            customActiveShapes = parseTileCustomShapesJson(obj.optJSONObject("activeShapes")?.toString()),
            customInactiveShapes = parseTileCustomShapesJson(obj.optJSONObject("inactiveShapes")?.toString()),
            cornerStyles = parseTileCornerStylesJson(obj.optJSONObject("cornerStyles")?.toString()),
            largeStyles = parseLargeTileStylesJson(obj.optJSONObject("largeStyles")?.toString()),
            insideStyles = parseTileInsideStylesJson(obj.optJSONObject("insideStyles")?.toString())
        )
    }

    internal fun serializeLayoutPresetToJsonObject(preset: SavedLayoutPreset): org.json.JSONObject {
        return org.json.JSONObject().apply {
            put("schemaVersion", LayoutJsonBackupManager.CURRENT_SCHEMA_VERSION)
            put("id", preset.id)
            put("name", preset.name)
            put("createdAtMs", preset.createdAtMs)
            put("updatedAtMs", preset.updatedAtMs)
            // 0. Global settings
            put("globalSettings", runCatching { org.json.JSONObject(preset.globalSettingsJson) }.getOrElse { org.json.JSONObject() })
            // 1. Tile positions and sizes
            put("tilePositions", org.json.JSONObject(serializeAdvancedTilePositionsJson(preset.tilePositions)))
            put("tileSpans", org.json.JSONObject(serializeTileCellSpansJson(preset.tileSpans)))
            put("activeTileIds", org.json.JSONArray(preset.activeTileIds))
            // 2. Tile styling settings
            put("tileStyling", serializePresetStyleSectionJson(preset.tileStyling))
            // 3. Complication styling settings
            val comp = preset.complicationStyling
            put("complicationStyling", org.json.JSONObject().apply {
                put("activeShapeId", comp.activeShapeId)
                put("inactiveShapeId", comp.inactiveShapeId)
                put("arcThicknessDp", comp.arcThicknessDp.toDouble())
                put("outlineEnabled", comp.outlineEnabled)
                put("sublinePlacementId", comp.sublinePlacementId)
                put("brightnessTileSliderStyleId", comp.brightnessTileSliderStyleId)
                put("volumeTileSliderStyleId", comp.volumeTileSliderStyleId)
                put("volume2x2VariantId", comp.volume2x2VariantId)
                put("media4x1HideArtwork", comp.media4x1Config.hideArtwork)
                put("media4x1ShowPrev", comp.media4x1Config.showPrevButton)
                put("media4x1ShowPlayPause", comp.media4x1Config.showPlayPauseButton)
                put("media4x1ShowNext", comp.media4x1Config.showNextButton)
                put("batteryCornerDp", comp.batteryCornerDp.toDouble())
                put("widthScale", comp.widthScale.toDouble())
                put("enableQqsRow", comp.enableQqsComplicationsRow)
                put("qqs2x1Ids", org.json.JSONArray(comp.qqs2x1ComplicationIds))
                put("qqs2x1HorizontalLine", comp.qqs2x1HorizontalLine)
                put("qqs2x1PerimeterProgress", comp.qqs2x1PerimeterProgress)
                put("qqs2x1ActiveCornerDp", comp.qqs2x1ActiveCornerDp.toDouble())
                put("qqs2x1InactiveCornerDp", comp.qqs2x1InactiveCornerDp.toDouble())
                put("qqs2x1TileHeightDp", comp.qqs2x1TileHeightDp)
                put("perTileStyling", serializePresetStyleSectionJson(comp.perTileStyling))
            })
            // 4. Widget positions
            val wPos = preset.widgetPositions
            put("widgetPositions", org.json.JSONObject().apply {
                put("positions", org.json.JSONObject(serializeAdvancedTilePositionsJson(wPos.positions)))
                put("activeOrderIndices", org.json.JSONObject().apply {
                    wPos.activeOrderIndices.forEach { (id, idx) -> put(id, idx) }
                })
            })
            // 5. Widget sizes
            val wSizes = preset.widgetSizes
            put("widgetSizes", org.json.JSONObject().apply {
                put("spans", org.json.JSONObject(serializeTileCellSpansJson(wSizes.spans)))
                put("removeBackground", wSizes.removeBackground)
                put("contentPaddingDp", wSizes.contentPaddingDp.toDouble())
                put("widthScale", wSizes.widthScale.toDouble())
                put("hideSubtitles", wSizes.hideSubtitles)
                put("perWidgetStyling", serializePresetStyleSectionJson(wSizes.perWidgetStyling))
            })
            // 6. QQS layout, styling (icon/widget/complication), rows, tile size, icons/row
            val qqs = preset.qqsSection
            if (qqs.isPresent) {
                put("qqsSection", org.json.JSONObject().apply {
                    put("customLayoutEnabled", qqs.customLayoutEnabled)
                    put("activeTileIds", org.json.JSONArray(qqs.activeTileIds))
                    put("tilePositions", org.json.JSONObject(serializeAdvancedTilePositionsJson(qqs.tilePositions)))
                    put("tileSpans", org.json.JSONObject(serializeTileCellSpansJson(qqs.tileSpans)))
                    put("pageRowHeights", org.json.JSONObject(serializeAdvancedPageRowHeightsJson(qqs.pageRowHeights)))
                    if (qqs.pageLayerOrders.isNotEmpty()) {
                        put("pageLayerOrders", org.json.JSONObject(serializePageLayerOrdersJson(qqs.pageLayerOrders)))
                    }
                    put("iconStyling", serializePresetStyleSectionJson(qqs.iconStyling))
                    put("widgetStyling", serializePresetStyleSectionJson(qqs.widgetStyling))
                    put("complicationStyling", serializePresetStyleSectionJson(qqs.complicationStyling))
                    put("rowCount", qqs.rowCount)
                    put("tileSizeDp", qqs.tileSizeDp)
                    put("iconsPerRow", qqs.iconsPerRow)
                    qqs.globalSettings?.let { put("globalSettings", it.toJsonObject()) }
                })
            }
            preset.landscapeQsLayout?.let { put("landscapeQsLayout", it.toJsonObject()) }
            if (preset.tilePageLayerOrders.isNotEmpty()) {
                put("tilePageLayerOrders", org.json.JSONObject(serializePageLayerOrdersJson(preset.tilePageLayerOrders)))
            }
            preset.hiddenTileIds?.let { hiddenSet ->
                val arr = org.json.JSONArray()
                hiddenSet.sorted().forEach { id -> if (id.isNotBlank()) arr.put(id) }
                put("hiddenTileIds", arr)
            }
            preset.multiComplicationsJson?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { org.json.JSONObject(raw) }.getOrNull()?.let { put("multiComplications", it) }
            }
            preset.complicationActionsJson?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { org.json.JSONObject(raw) }.getOrNull()?.let { put("complicationActions", it) }
            }
            preset.tileCommandsJson?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { org.json.JSONObject(raw) }.getOrNull()?.let { put("tileCommands", it) }
            }
            preset.customShapesJson?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { org.json.JSONArray(raw) }.getOrNull()?.let { put("customShapes", it) }
            }
        }
    }

    internal fun parseLayoutPresetFromJsonObject(
        obj: org.json.JSONObject,
        fallbackId: String? = null,
        fallbackName: String? = null
    ): SavedLayoutPreset? {
        val presetSchemaVersion = obj.optInt("schemaVersion", 1).coerceAtLeast(1)
        LayoutJsonBackupManager.migratePresetObjectInPlace(obj, presetSchemaVersion)
        val id = obj.optString("id", "").trim().ifEmpty { fallbackId.orEmpty() }
        val name = obj.optString("name", "").trim().ifEmpty { fallbackName.orEmpty() }
        if (id.isEmpty() || name.isEmpty()) return null
        val createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis())
        val updatedAtMs = obj.optLong("updatedAtMs", createdAtMs)
        val globalSettingsJson = obj.optJSONObject("globalSettings")?.toString() ?: "{}"
        val tilePositions = parseAdvancedTilePositionsJson(obj.optJSONObject("tilePositions")?.toString())
        val tileSpans = parseTileCellSpansJson(obj.optJSONObject("tileSpans")?.toString())
        val activeIdsArr = obj.optJSONArray("activeTileIds")
        val activeTileIds = buildList {
            if (activeIdsArr != null) {
                for (j in 0 until activeIdsArr.length()) {
                    val tid = activeIdsArr.optString(j, "").trim()
                    if (tid.isNotEmpty()) add(tid)
                }
            }
        }
        val tileStyling = parsePresetStyleSectionJson(obj.optJSONObject("tileStyling"))
        val compObj = obj.optJSONObject("complicationStyling")
        val compQqsArr = compObj?.optJSONArray("qqs2x1Ids")
        val compQqsIds = buildList {
            if (compQqsArr != null) {
                for (j in 0 until compQqsArr.length()) {
                    val cid = compQqsArr.optString(j, "").trim()
                    if (cid.isNotEmpty()) add(cid)
                }
            }
        }.ifEmpty { DEFAULT_QQS_2X1_COMPLICATION_IDS }
        val complicationStyling = if (compObj != null) {
            PresetComplicationSection(
                activeShapeId = compObj.optString("activeShapeId", "circle").ifBlank { "circle" },
                inactiveShapeId = compObj.optString("inactiveShapeId", "circle").ifBlank { "circle" },
                arcThicknessDp = compObj.optDouble("arcThicknessDp", 4.0).toFloat().coerceIn(1.0f, 8.0f),
                outlineEnabled = compObj.optBoolean("outlineEnabled", false),
                sublinePlacementId = compObj.optString("sublinePlacementId", com.example.model.ComplicationSublinePlacement.INSIDE_RING.id),
                brightnessTileSliderStyleId = compObj.optString("brightnessTileSliderStyleId", BrightnessTileSliderStyle.MATERIAL_3.id),
                volumeTileSliderStyleId = compObj.optString("volumeTileSliderStyleId", BrightnessTileSliderStyle.MATERIAL_3.id),
                volume2x2VariantId = compObj.optString("volume2x2VariantId", Volume2x2Variant.SLIDER_STEPPER.id),
                media4x1Config = Media4x1Config(
                    hideArtwork = compObj.optBoolean("media4x1HideArtwork", false),
                    showPrevButton = compObj.optBoolean("media4x1ShowPrev", false),
                    showPlayPauseButton = compObj.optBoolean("media4x1ShowPlayPause", true),
                    showNextButton = compObj.optBoolean("media4x1ShowNext", false)
                ),
                batteryCornerDp = compObj.optDouble("batteryCornerDp", DEFAULT_BATTERY_COMPLICATION_CORNER_DP.toDouble())
                    .toFloat()
                    .coerceIn(0f, 20f),
                widthScale = compObj.optDouble("widthScale", DEFAULT_TILE_WIDTH_SCALE.toDouble())
                    .toFloat()
                    .coerceIn(MIN_TILE_WIDTH_SCALE, MAX_COMPLICATION_WIDTH_SCALE),
                enableQqsComplicationsRow = compObj.optBoolean("enableQqsRow", false),
                qqs2x1ComplicationIds = compQqsIds,
                qqs2x1HorizontalLine = compObj.optBoolean("qqs2x1HorizontalLine", false),
                qqs2x1PerimeterProgress = compObj.optBoolean("qqs2x1PerimeterProgress", false),
                qqs2x1ActiveCornerDp = compObj.optDouble("qqs2x1ActiveCornerDp", 28.0).toFloat().coerceIn(0f, 40f),
                qqs2x1InactiveCornerDp = compObj.optDouble("qqs2x1InactiveCornerDp", 12.0).toFloat().coerceIn(0f, 40f),
                qqs2x1TileHeightDp = compObj.optInt("qqs2x1TileHeightDp", 56).coerceIn(40, 84),
                perTileStyling = parsePresetStyleSectionJson(compObj.optJSONObject("perTileStyling"))
            )
        } else {
            PresetComplicationSection()
        }
        val wPosObj = obj.optJSONObject("widgetPositions")
        val wPosMap = parseAdvancedTilePositionsJson(wPosObj?.optJSONObject("positions")?.toString())
        val wOrderObj = wPosObj?.optJSONObject("activeOrderIndices")
        val wOrderMap = mutableMapOf<String, Int>()
        if (wOrderObj != null) {
            val keys = wOrderObj.keys()
            while (keys.hasNext()) {
                val wid = keys.next()
                wOrderMap[wid] = wOrderObj.optInt(wid, 0).coerceAtLeast(0)
            }
        }
        val widgetPositions = PresetWidgetPositionsSection(
            positions = wPosMap.filterKeys { isPresetWidgetTileId(it) },
            activeOrderIndices = wOrderMap.filterKeys { isPresetWidgetTileId(it) }
        )
        val wSizesObj = obj.optJSONObject("widgetSizes")
        val widgetSizes = if (wSizesObj != null) {
            PresetWidgetSizesSection(
                spans = parseTileCellSpansJson(wSizesObj.optJSONObject("spans")?.toString())
                    .filterKeys { isPresetWidgetTileId(it) },
                removeBackground = wSizesObj.optBoolean("removeBackground", false),
                contentPaddingDp = wSizesObj.optDouble("contentPaddingDp", DEFAULT_APP_WIDGET_CONTENT_PADDING_DP.toDouble())
                    .toFloat()
                    .coerceIn(MIN_APP_WIDGET_CONTENT_PADDING_DP, MAX_APP_WIDGET_CONTENT_PADDING_DP),
                widthScale = wSizesObj.optDouble("widthScale", DEFAULT_TILE_WIDTH_SCALE.toDouble())
                    .toFloat()
                    .coerceIn(MIN_TILE_WIDTH_SCALE, MAX_TILE_WIDTH_SCALE),
                hideSubtitles = wSizesObj.optBoolean("hideSubtitles", true),
                perWidgetStyling = parsePresetStyleSectionJson(wSizesObj.optJSONObject("perWidgetStyling"))
            )
        } else {
            PresetWidgetSizesSection()
        }
        val qqsObj = obj.optJSONObject("qqsSection")
        val qqsSection = if (qqsObj != null) {
            val qqsIdsArr = qqsObj.optJSONArray("activeTileIds")
            val qqsIds = buildList {
                if (qqsIdsArr != null) {
                    for (j in 0 until qqsIdsArr.length()) {
                        val tid = qqsIdsArr.optString(j, "").trim()
                        if (tid.isNotEmpty()) add(tid)
                    }
                }
            }
            val parsedQqsPositions = parseAdvancedTilePositionsJson(
                qqsObj.optJSONObject("tilePositions")?.toString()
            ).mapValues { (_, pos) -> if (pos.pageIndex == 0) pos else pos.copy(pageIndex = 0) }
            PresetQqsSection(
                isPresent = true,
                customLayoutEnabled = qqsObj.optBoolean("customLayoutEnabled", false),
                activeTileIds = qqsIds,
                tilePositions = parsedQqsPositions,
                tileSpans = parseTileCellSpansJson(qqsObj.optJSONObject("tileSpans")?.toString()),
                pageRowHeights = parseAdvancedPageRowHeightsJson(qqsObj.optJSONObject("pageRowHeights")?.toString()),
                iconStyling = parsePresetStyleSectionJson(qqsObj.optJSONObject("iconStyling")),
                widgetStyling = parsePresetStyleSectionJson(qqsObj.optJSONObject("widgetStyling")),
                complicationStyling = parsePresetStyleSectionJson(qqsObj.optJSONObject("complicationStyling")),
                rowCount = qqsObj.optInt("rowCount", DEFAULT_QQS_ROW_COUNT).coerceIn(MIN_QQS_ROW_COUNT, MAX_QQS_ROW_COUNT),
                tileSizeDp = qqsObj.optInt("tileSizeDp", 48).coerceIn(32, 72),
                iconsPerRow = qqsObj.optInt("iconsPerRow", 6).coerceIn(2, 10),
                globalSettings = qqsObj.optJSONObject("globalSettings")?.let { QqsGlobalTileSettings.fromJsonObject(it) },
                pageLayerOrders = parsePageLayerOrdersJson(qqsObj.optJSONObject("pageLayerOrders")?.toString())
            )
        } else {
            PresetQqsSection(isPresent = false)
        }
        val landscapeQsLayout = obj.optJSONObject("landscapeQsLayout")?.let {
            QsLandscapeLayoutConfig.fromJsonObject(it)
        }
        val tilePageLayerOrders = parsePageLayerOrdersJson(obj.optJSONObject("tilePageLayerOrders")?.toString())
        val hiddenTileIds: Set<String>? = if (obj.has("hiddenTileIds") && !obj.isNull("hiddenTileIds")) {
            when (val rawHidden = obj.opt("hiddenTileIds")) {
                is org.json.JSONArray -> buildSet {
                    for (j in 0 until rawHidden.length()) {
                        val hid = rawHidden.optString(j, "").trim()
                        if (hid.isNotEmpty()) add(hid)
                    }
                }
                is String -> rawHidden.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                else -> null
            }
        } else {
            null
        }
        val multiComplicationsJson = obj.optJSONObject("multiComplications")?.toString()
        val complicationActionsJson = obj.optJSONObject("complicationActions")?.toString()
        val tileCommandsJson = obj.optJSONObject("tileCommands")?.toString()
        val customShapesJson = obj.optJSONArray("customShapes")?.toString()
        return SavedLayoutPreset(
            id = id,
            name = name,
            createdAtMs = createdAtMs,
            updatedAtMs = updatedAtMs,
            globalSettingsJson = globalSettingsJson,
            tilePositions = tilePositions.filterKeys { !isPresetWidgetTileId(it) },
            tileSpans = tileSpans.filterKeys { !isPresetWidgetTileId(it) },
            activeTileIds = activeTileIds,
            tileStyling = tileStyling,
            complicationStyling = complicationStyling,
            widgetPositions = widgetPositions,
            widgetSizes = widgetSizes,
            qqsSection = qqsSection,
            landscapeQsLayout = landscapeQsLayout,
            tilePageLayerOrders = tilePageLayerOrders,
            hiddenTileIds = hiddenTileIds,
            multiComplicationsJson = multiComplicationsJson,
            complicationActionsJson = complicationActionsJson,
            tileCommandsJson = tileCommandsJson,
            customShapesJson = customShapesJson
        )
    }

    private fun serializeSavedLayoutPresetsJson(presets: List<SavedLayoutPreset>): String {
        val arr = org.json.JSONArray()
        presets.forEach { preset ->
            arr.put(serializeLayoutPresetToJsonObject(preset))
        }
        return arr.toString()
    }

    private fun parseSavedLayoutPresetsJson(raw: String?): List<SavedLayoutPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            val result = mutableListOf<SavedLayoutPreset>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                parseLayoutPresetFromJsonObject(obj)?.let { result.add(it) }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistSavedLayoutPresets(context: Context, presets: List<SavedLayoutPreset>) {
        _savedLayoutPresets.value = presets
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CUSTOM_LAYOUT_PRESETS, serializeSavedLayoutPresetsJson(presets)).apply()
    }

    fun captureCustomLayoutPreset(
        context: Context,
        name: String,
        id: String = "preset_${java.util.UUID.randomUUID().toString().take(8)}",
        createdAtMs: Long = System.currentTimeMillis(),
        activeTiles: List<QsTileModel>? = null,
        tileSpansOverride: Map<String, TileGridSpan>? = null,
        tilePositionsOverride: Map<String, TileGridPosition>? = null,
        qqsActiveTiles: List<QsTileModel>? = null,
        qqsTileSpansOverride: Map<String, TileGridSpan>? = null,
        qqsTilePositionsOverride: Map<String, TileGridPosition>? = null
    ): SavedLayoutPreset {
        val appCtx = context.applicationContext
        val fullGlobalObj = org.json.JSONObject()
        populateAllQsDesignAndTweaksToJson(appCtx, fullGlobalObj)
        val keysToRemove = buildList {
            val kIter = fullGlobalObj.keys()
            while (kIter.hasNext()) {
                val key = kIter.next()
                if (isExcludedFromPresetGlobalJson(key)) add(key)
            }
        }
        keysToRemove.forEach { fullGlobalObj.remove(it) }

        val effectiveActiveIds = (activeTiles?.map { it.id } ?: getSavedActiveTileIds(appCtx)).orEmpty()
        val effectivePositions = tilePositionsOverride ?: _advancedTilePositions.value
        val effectiveSpans = tileSpansOverride ?: _tileCellSpans.value

        val activeShapes = _tileCustomShapes.value
        val inactiveShapes = _tileCustomInactiveShapes.value
        val cornerStyles = _tileCornerStyles.value
        val largeStyles = _largeTileStyles.value
        val insideStyles = _tileInsideStyles.value

        val qqsActiveShapes = _qqsTileCustomShapes.value
        val qqsInactiveShapes = _qqsTileCustomInactiveShapes.value
        val qqsCornerStyles = _qqsTileCornerStyles.value
        val qqsLargeStyles = _qqsLargeTileStyles.value
        val qqsInsideStyles = _qqsTileInsideStyles.value

        val effectiveQqsActiveIds = if (_qqsCustomLayoutEnabled.value) {
            qqsActiveTiles?.map { it.id } ?: _qqsCustomTileIds.value
        } else {
            _qqsCustomTileIds.value.ifEmpty { qqsActiveTiles?.map { it.id }.orEmpty() }
        }
        val effectiveQqsSpans = qqsTileSpansOverride ?: _qqsTileCellSpans.value
        val effectiveQqsPositions = (qqsTilePositionsOverride ?: _qqsAdvancedTilePositions.value)
            .mapValues { (_, pos) -> if (pos.pageIndex == 0) pos else pos.copy(pageIndex = 0) }

        val widgetOrderIndices = buildMap {
            effectiveActiveIds.forEachIndexed { idx, tileId ->
                if (isPresetWidgetTileId(tileId)) {
                    put(tileId, idx)
                }
            }
        }
        val now = System.currentTimeMillis()
        return SavedLayoutPreset(
            id = id,
            name = name.trim().ifEmpty { "Layout Preset" },
            createdAtMs = createdAtMs,
            updatedAtMs = now,
            globalSettingsJson = fullGlobalObj.toString(),
            tilePositions = effectivePositions.filterKeys { !isPresetWidgetTileId(it) },
            tileSpans = effectiveSpans.filterKeys { !isPresetWidgetTileId(it) },
            activeTileIds = effectiveActiveIds,
            tileStyling = buildPresetStyleSection(
                activeShapes = activeShapes,
                inactiveShapes = inactiveShapes,
                cornerStyles = cornerStyles,
                largeStyles = largeStyles,
                insideStyles = insideStyles,
                predicate = { !isPresetWidgetTileId(it) && !isPresetComplicationTileId(it) }
            ),
            complicationStyling = PresetComplicationSection(
                activeShapeId = _complicationTileShapeId.value,
                inactiveShapeId = _inactiveComplicationTileShapeId.value,
                arcThicknessDp = _complicationArcThicknessDp.value,
                outlineEnabled = _complicationOutlineEnabled.value,
                sublinePlacementId = _complicationSublinePlacement.value.id,
                brightnessTileSliderStyleId = _brightnessTileSliderStyle.value.id,
                volumeTileSliderStyleId = _volumeTileSliderStyle.value.id,
                volume2x2VariantId = _volume2x2Variant.value.id,
                media4x1Config = _media4x1Config.value,
                batteryCornerDp = _batteryComplicationCornerDp.value,
                widthScale = _complicationWidthScale.value,
                enableQqsComplicationsRow = _enableQqsComplicationsRow.value,
                qqs2x1ComplicationIds = _qqs2x1ComplicationIds.value,
                qqs2x1HorizontalLine = _qqs2x1HorizontalLine.value,
                qqs2x1PerimeterProgress = _qqs2x1PerimeterProgress.value,
                qqs2x1ActiveCornerDp = _qqs2x1ActiveCornerDp.value,
                qqs2x1InactiveCornerDp = _qqs2x1InactiveCornerDp.value,
                qqs2x1TileHeightDp = _qqs2x1TileHeightDp.value,
                perTileStyling = buildPresetStyleSection(
                    activeShapes = activeShapes,
                    inactiveShapes = inactiveShapes,
                    cornerStyles = cornerStyles,
                    largeStyles = largeStyles,
                    insideStyles = insideStyles,
                    predicate = { isPresetComplicationTileId(it) }
                )
            ),
            widgetPositions = PresetWidgetPositionsSection(
                positions = effectivePositions.filterKeys { isPresetWidgetTileId(it) },
                activeOrderIndices = widgetOrderIndices
            ),
            widgetSizes = PresetWidgetSizesSection(
                spans = effectiveSpans.filterKeys { isPresetWidgetTileId(it) },
                removeBackground = _appWidgetRemoveBackground.value,
                contentPaddingDp = _appWidgetContentPaddingDp.value,
                widthScale = _appWidgetWidthScale.value,
                hideSubtitles = _hideWidgetSubtitles.value,
                perWidgetStyling = buildPresetStyleSection(
                    activeShapes = activeShapes,
                    inactiveShapes = inactiveShapes,
                    cornerStyles = cornerStyles,
                    largeStyles = largeStyles,
                    insideStyles = insideStyles,
                    predicate = { isPresetWidgetTileId(it) }
                )
            ),
            qqsSection = PresetQqsSection(
                isPresent = true,
                customLayoutEnabled = _qqsCustomLayoutEnabled.value,
                activeTileIds = effectiveQqsActiveIds,
                tilePositions = effectiveQqsPositions,
                tileSpans = effectiveQqsSpans,
                pageRowHeights = _qqsPageRowHeights.value,
                iconStyling = buildPresetStyleSection(
                    activeShapes = qqsActiveShapes,
                    inactiveShapes = qqsInactiveShapes,
                    cornerStyles = qqsCornerStyles,
                    largeStyles = qqsLargeStyles,
                    insideStyles = qqsInsideStyles,
                    predicate = { !isPresetWidgetTileId(it) && !isPresetComplicationTileId(it) }
                ),
                widgetStyling = buildPresetStyleSection(
                    activeShapes = qqsActiveShapes,
                    inactiveShapes = qqsInactiveShapes,
                    cornerStyles = qqsCornerStyles,
                    largeStyles = qqsLargeStyles,
                    insideStyles = qqsInsideStyles,
                    predicate = { isPresetWidgetTileId(it) }
                ),
                complicationStyling = buildPresetStyleSection(
                    activeShapes = qqsActiveShapes,
                    inactiveShapes = qqsInactiveShapes,
                    cornerStyles = qqsCornerStyles,
                    largeStyles = qqsLargeStyles,
                    insideStyles = qqsInsideStyles,
                    predicate = { isPresetComplicationTileId(it) }
                ),
                rowCount = _qqsRowCount.value,
                tileSizeDp = _qqsTileSize.value,
                iconsPerRow = _qqsTileCount.value,
                globalSettings = _qqsGlobalTileSettings.value,
                pageLayerOrders = _qqsPageLayerOrders.value
            ),
            landscapeQsLayout = _qsLandscapeLayout.value,
            tilePageLayerOrders = _advancedPageLayerOrders.value,
            hiddenTileIds = _hiddenTileIds.value,
            multiComplicationsJson = runCatching {
                com.example.system.ComplicationDataHub.exportPortableLayoutJson(appCtx).toString()
            }.getOrNull(),
            complicationActionsJson = runCatching {
                ComplicationCommandRepository.exportBackupJson(appCtx).toString()
            }.getOrNull(),
            tileCommandsJson = runCatching {
                TileCommandRepository.exportBackupJson(appCtx).toString()
            }.getOrNull(),
            customShapesJson = runCatching {
                com.example.ui.shape.QsShapeManager.exportBackupJson(appCtx).toString()
            }.getOrNull()
        )
    }

    fun saveCustomLayoutPreset(
        context: Context,
        name: String,
        activeTiles: List<QsTileModel>? = null,
        tileSpansOverride: Map<String, TileGridSpan>? = null,
        tilePositionsOverride: Map<String, TileGridPosition>? = null,
        qqsActiveTiles: List<QsTileModel>? = null,
        qqsTileSpansOverride: Map<String, TileGridSpan>? = null,
        qqsTilePositionsOverride: Map<String, TileGridPosition>? = null
    ): SavedLayoutPreset {
        val cleanName = name.trim().ifEmpty { "Layout Preset ${_savedLayoutPresets.value.size + 1}" }
        val captured = captureCustomLayoutPreset(
            context = context,
            name = cleanName,
            activeTiles = activeTiles,
            tileSpansOverride = tileSpansOverride,
            tilePositionsOverride = tilePositionsOverride,
            qqsActiveTiles = qqsActiveTiles,
            qqsTileSpansOverride = qqsTileSpansOverride,
            qqsTilePositionsOverride = qqsTilePositionsOverride
        )
        val updated = listOf(captured) + _savedLayoutPresets.value.filterNot { it.id == captured.id }
        persistSavedLayoutPresets(context, updated)
        return captured
    }

    fun overwriteCustomLayoutPreset(
        context: Context,
        presetId: String,
        activeTiles: List<QsTileModel>? = null,
        tileSpansOverride: Map<String, TileGridSpan>? = null,
        tilePositionsOverride: Map<String, TileGridPosition>? = null,
        qqsActiveTiles: List<QsTileModel>? = null,
        qqsTileSpansOverride: Map<String, TileGridSpan>? = null,
        qqsTilePositionsOverride: Map<String, TileGridPosition>? = null
    ): SavedLayoutPreset? {
        val existing = _savedLayoutPresets.value.firstOrNull { it.id == presetId } ?: return null
        val updatedPreset = captureCustomLayoutPreset(
            context = context,
            name = existing.name,
            id = existing.id,
            createdAtMs = existing.createdAtMs,
            activeTiles = activeTiles,
            tileSpansOverride = tileSpansOverride,
            tilePositionsOverride = tilePositionsOverride,
            qqsActiveTiles = qqsActiveTiles,
            qqsTileSpansOverride = qqsTileSpansOverride,
            qqsTilePositionsOverride = qqsTilePositionsOverride
        )
        val updatedList = _savedLayoutPresets.value.map { if (it.id == presetId) updatedPreset else it }
        persistSavedLayoutPresets(context, updatedList)
        return updatedPreset
    }

    fun renameCustomLayoutPreset(context: Context, presetId: String, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return
        val now = System.currentTimeMillis()
        val updated = _savedLayoutPresets.value.map { preset ->
            if (preset.id == presetId) preset.copy(name = cleanName, updatedAtMs = now) else preset
        }
        persistSavedLayoutPresets(context, updated)
    }

    fun deleteCustomLayoutPreset(context: Context, presetId: String) {
        val updated = _savedLayoutPresets.value.filterNot { it.id == presetId }
        persistSavedLayoutPresets(context, updated)
    }

    private fun setAllPerTileStyleSections(
        context: Context,
        activeShapes: Map<String, String>,
        inactiveShapes: Map<String, String>,
        cornerStyles: Map<String, com.example.model.TileCornerStyle>,
        largeStyles: Map<String, LargeTileCustomStyle>,
        insideStyles: Map<String, com.example.model.TileInsideStyle>
    ) {
        val cleanActiveShapes = activeShapes.filterValues { it.isNotBlank() }
        val cleanInactiveShapes = inactiveShapes.filterValues { it.isNotBlank() }
        val cleanCorners = cornerStyles.filterValues { !it.isDefault }
        val cleanLarge = largeStyles.filterValues { !it.isDefault }
        val cleanInside = insideStyles.filterValues { !it.isDefault }

        _tileCustomShapes.value = cleanActiveShapes
        _tileCustomInactiveShapes.value = cleanInactiveShapes
        _tileCornerStyles.value = cleanCorners
        _largeTileStyles.value = cleanLarge
        _tileInsideStyles.value = cleanInside

        val serActive = serializeTileCustomShapesJson(cleanActiveShapes)
        val serInactive = serializeTileCustomShapesJson(cleanInactiveShapes)
        val serCorners = serializeTileCornerStylesJson(cleanCorners)
        val serLarge = serializeLargeTileStylesJson(cleanLarge)
        val serInside = serializeTileInsideStylesJson(cleanInside)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString(KEY_TILE_CUSTOM_SHAPES, serActive)
            putString(getStyleKey(KEY_TILE_CUSTOM_SHAPES), serActive)
            putString(KEY_TILE_CUSTOM_INACTIVE_SHAPES, serInactive)
            putString(getStyleKey(KEY_TILE_CUSTOM_INACTIVE_SHAPES), serInactive)
            putString(KEY_TILE_CORNER_STYLES, serCorners)
            putString(getStyleKey(KEY_TILE_CORNER_STYLES), serCorners)
            putString(KEY_LARGE_TILE_STYLES, serLarge)
            putString(getStyleKey(KEY_LARGE_TILE_STYLES), serLarge)
            putString(KEY_TILE_INSIDE_STYLES, serInside)
            putString(getStyleKey(KEY_TILE_INSIDE_STYLES), serInside)
            putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            apply()
        }
    }

    private fun setAllQqsPerTileStyleSections(
        context: Context,
        activeShapes: Map<String, String>,
        inactiveShapes: Map<String, String>,
        cornerStyles: Map<String, com.example.model.TileCornerStyle>,
        largeStyles: Map<String, LargeTileCustomStyle>,
        insideStyles: Map<String, com.example.model.TileInsideStyle>
    ) {
        val cleanActiveShapes = activeShapes.filterValues { it.isNotBlank() }
        val cleanInactiveShapes = inactiveShapes.filterValues { it.isNotBlank() }
        val cleanCorners = cornerStyles.filterValues { !it.isDefault }
        val cleanLarge = largeStyles.filterValues { !it.isDefault }
        val cleanInside = insideStyles.filterValues { !it.isDefault }

        _qqsTileCustomShapes.value = cleanActiveShapes
        _qqsTileCustomInactiveShapes.value = cleanInactiveShapes
        _qqsTileCornerStyles.value = cleanCorners
        _qqsLargeTileStyles.value = cleanLarge
        _qqsTileInsideStyles.value = cleanInside

        val serActive = serializeTileCustomShapesJson(cleanActiveShapes)
        val serInactive = serializeTileCustomShapesJson(cleanInactiveShapes)
        val serCorners = serializeTileCornerStylesJson(cleanCorners)
        val serLarge = serializeLargeTileStylesJson(cleanLarge)
        val serInside = serializeTileInsideStylesJson(cleanInside)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString(KEY_QQS_TILE_CUSTOM_SHAPES, serActive)
            putString(getStyleKey(KEY_QQS_TILE_CUSTOM_SHAPES), serActive)
            putString(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES, serInactive)
            putString(getStyleKey(KEY_QQS_TILE_CUSTOM_INACTIVE_SHAPES), serInactive)
            putString(KEY_QQS_TILE_CORNER_STYLES, serCorners)
            putString(getStyleKey(KEY_QQS_TILE_CORNER_STYLES), serCorners)
            putString(KEY_QQS_LARGE_TILE_STYLES, serLarge)
            putString(getStyleKey(KEY_QQS_LARGE_TILE_STYLES), serLarge)
            putString(KEY_QQS_TILE_INSIDE_STYLES, serInside)
            putString(getStyleKey(KEY_QQS_TILE_INSIDE_STYLES), serInside)
            putBoolean(getStyleKey(KEY_STYLE_INITIALIZED), true)
            apply()
        }
    }

    fun applyCustomLayoutPreset(
        context: Context,
        preset: SavedLayoutPreset,
        currentActiveTiles: List<QsTileModel> = emptyList(),
        currentInactiveTiles: List<QsTileModel> = emptyList(),
        restoreEmbeddedSideData: Boolean = true
    ): AppliedLayoutPresetResult {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Preserve independent modes (Landscape QQS, Portrait QQS, hidden tiles) when a partial/legacy preset omits them
        val prevLandscapeLayout = _qsLandscapeLayout.value
        val prevHiddenTileIds = _hiddenTileIds.value
        val prevQqsGlobalSettings = _qqsGlobalTileSettings.value
        val prevQqsSnapshot = if (!preset.qqsSection.isPresent) {
            PresetQqsSection(
                isPresent = true,
                customLayoutEnabled = _qqsCustomLayoutEnabled.value,
                activeTileIds = _qqsCustomTileIds.value,
                tilePositions = _qqsAdvancedTilePositions.value,
                tileSpans = _qqsTileCellSpans.value,
                pageRowHeights = _qqsPageRowHeights.value,
                iconStyling = buildPresetStyleSection(
                    activeShapes = _qqsTileCustomShapes.value,
                    inactiveShapes = _qqsTileCustomInactiveShapes.value,
                    cornerStyles = _qqsTileCornerStyles.value,
                    largeStyles = _qqsLargeTileStyles.value,
                    insideStyles = _qqsTileInsideStyles.value,
                    predicate = { !isPresetWidgetTileId(it) && !isPresetComplicationTileId(it) }
                ),
                widgetStyling = buildPresetStyleSection(
                    activeShapes = _qqsTileCustomShapes.value,
                    inactiveShapes = _qqsTileCustomInactiveShapes.value,
                    cornerStyles = _qqsTileCornerStyles.value,
                    largeStyles = _qqsLargeTileStyles.value,
                    insideStyles = _qqsTileInsideStyles.value,
                    predicate = { isPresetWidgetTileId(it) }
                ),
                complicationStyling = buildPresetStyleSection(
                    activeShapes = _qqsTileCustomShapes.value,
                    inactiveShapes = _qqsTileCustomInactiveShapes.value,
                    cornerStyles = _qqsTileCornerStyles.value,
                    largeStyles = _qqsLargeTileStyles.value,
                    insideStyles = _qqsTileInsideStyles.value,
                    predicate = { isPresetComplicationTileId(it) }
                ),
                rowCount = _qqsRowCount.value,
                tileSizeDp = _qqsTileSize.value,
                iconsPerRow = _qqsTileCount.value,
                globalSettings = _qqsGlobalTileSettings.value,
                pageLayerOrders = _qqsPageLayerOrders.value
            )
        } else {
            null
        }

        // Restore embedded side-data snapshots (shapes first so tile/folder shape IDs resolve cleanly)
        if (restoreEmbeddedSideData) {
            preset.customShapesJson?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching {
                    com.example.ui.shape.QsShapeManager.importBackupJson(appCtx, org.json.JSONArray(raw))
                }
            }
            preset.tileCommandsJson?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching {
                    TileCommandRepository.importBackupJson(appCtx, org.json.JSONObject(raw))
                }
            }
            preset.complicationActionsJson?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching {
                    ComplicationCommandRepository.importBackupJson(appCtx, org.json.JSONObject(raw))
                }
            }
            preset.multiComplicationsJson?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching {
                    com.example.system.ComplicationDataHub.importPortableLayoutJson(appCtx, org.json.JSONObject(raw))
                }
            }
        }

        // 0. Restore Global settings cleanly without wiping custom presets list
        val globalJson = runCatching { org.json.JSONObject(preset.globalSettingsJson) }.getOrNull()
        if (globalJson != null && globalJson.length() > 0) {
            val editor = prefs.edit()
            clearQsDesignAndTweaksFromEditor(editor, prefs.all.keys.toSet())
            val keys = globalJson.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (globalJson.isNull(key) || isExcludedFromPresetGlobalJson(key)) continue
                writeJsonValueToEditor(editor, key, globalJson.get(key))
            }
            editor.commit()
            init(appCtx, forceRefresh = true)
        }

        // 1 & 4. Restore Tile + Widget Positions and Sizes
        val mergedPositions = buildMap {
            putAll(preset.tilePositions.filterKeys { !isPresetWidgetTileId(it) })
            putAll(preset.widgetPositions.positions.filterKeys { isPresetWidgetTileId(it) })
        }
        val mergedSpans = buildMap {
            putAll(preset.tileSpans.filterKeys { !isPresetWidgetTileId(it) })
            putAll(preset.widgetSizes.spans.filterKeys { isPresetWidgetTileId(it) })
        }
        setAdvancedTilePositions(appCtx, mergedPositions)
        setTileCellSpansBatch(appCtx, mergedSpans)
        setAdvancedPageLayerOrders(appCtx, preset.tilePageLayerOrders)
        setAllTilesHidden(appCtx, preset.hiddenTileIds ?: prevHiddenTileIds)

        // 2, 3, 5. Merge per-tile styling across regular tiles, complications, and widgets
        val mergedActiveShapes = buildMap {
            putAll(preset.tileStyling.customActiveShapes)
            putAll(preset.complicationStyling.perTileStyling.customActiveShapes)
            putAll(preset.widgetSizes.perWidgetStyling.customActiveShapes)
        }
        val mergedInactiveShapes = buildMap {
            putAll(preset.tileStyling.customInactiveShapes)
            putAll(preset.complicationStyling.perTileStyling.customInactiveShapes)
            putAll(preset.widgetSizes.perWidgetStyling.customInactiveShapes)
        }
        val mergedCorners = buildMap {
            putAll(preset.tileStyling.cornerStyles)
            putAll(preset.complicationStyling.perTileStyling.cornerStyles)
            putAll(preset.widgetSizes.perWidgetStyling.cornerStyles)
        }
        val mergedLarge = buildMap {
            putAll(preset.tileStyling.largeStyles)
            putAll(preset.complicationStyling.perTileStyling.largeStyles)
            putAll(preset.widgetSizes.perWidgetStyling.largeStyles)
        }
        val mergedInside = buildMap {
            putAll(preset.tileStyling.insideStyles)
            putAll(preset.complicationStyling.perTileStyling.insideStyles)
            putAll(preset.widgetSizes.perWidgetStyling.insideStyles)
        }
        setAllPerTileStyleSections(
            context = appCtx,
            activeShapes = mergedActiveShapes,
            inactiveShapes = mergedInactiveShapes,
            cornerStyles = mergedCorners,
            largeStyles = mergedLarge,
            insideStyles = mergedInside
        )

        // 3. Restore global Complication styling settings
        val comp = preset.complicationStyling
        setComplicationTileShapeId(appCtx, comp.activeShapeId)
        setInactiveComplicationTileShapeId(appCtx, comp.inactiveShapeId)
        setComplicationArcThicknessDp(appCtx, comp.arcThicknessDp)
        setComplicationOutlineEnabled(appCtx, comp.outlineEnabled)
        setComplicationSublinePlacement(
            appCtx,
            com.example.model.ComplicationSublinePlacement.fromId(comp.sublinePlacementId)
        )
        setBrightnessTileSliderStyle(appCtx, BrightnessTileSliderStyle.fromId(comp.brightnessTileSliderStyleId))
        setVolumeTileSliderStyle(appCtx, BrightnessTileSliderStyle.fromId(comp.volumeTileSliderStyleId))
        setVolume2x2Variant(appCtx, Volume2x2Variant.fromId(comp.volume2x2VariantId))
        setMedia4x1Config(appCtx, comp.media4x1Config)
        setBatteryComplicationCornerDp(appCtx, comp.batteryCornerDp)
        setComplicationWidthScale(appCtx, comp.widthScale)
        setEnableQqsComplicationsRow(appCtx, comp.enableQqsComplicationsRow)
        if (comp.qqs2x1ComplicationIds.isNotEmpty()) {
            setQqs2x1ComplicationIds(appCtx, comp.qqs2x1ComplicationIds)
        }
        setQqs2x1HorizontalLine(appCtx, comp.qqs2x1HorizontalLine)
        setQqs2x1PerimeterProgress(appCtx, comp.qqs2x1PerimeterProgress)
        setQqs2x1ActiveCornerDp(appCtx, comp.qqs2x1ActiveCornerDp)
        setQqs2x1InactiveCornerDp(appCtx, comp.qqs2x1InactiveCornerDp)
        setQqs2x1TileHeightDp(appCtx, comp.qqs2x1TileHeightDp)

        // 5. Restore Widget global settings
        val wSizes = preset.widgetSizes
        setAppWidgetRemoveBackground(appCtx, wSizes.removeBackground)
        setAppWidgetContentPaddingDp(appCtx, wSizes.contentPaddingDp)
        setAppWidgetWidthScale(appCtx, wSizes.widthScale)
        setHideWidgetSubtitles(appCtx, wSizes.hideSubtitles)

        // Restore active tile list + order (including widget ordering and synthesized multi-instance complications)
        val allKnownTiles = (currentActiveTiles + currentInactiveTiles).distinctBy { it.id }
        val byId = allKnownTiles.associateBy { it.id }
        fun resolveTileForRestore(tileId: String): QsTileModel? {
            byId[tileId]?.let { return it }
            if (com.example.model.isComplicationInstanceId(tileId)) {
                val baseId = com.example.model.complicationBaseId(tileId)
                val baseTile = byId[baseId] ?: return null
                val num = com.example.model.complicationInstanceNumber(tileId)
                val cleanBaseLabel = baseTile.label.substringBefore(" #").trim()
                val label = if (num != null && num > 0) "$cleanBaseLabel #$num" else cleanBaseLabel
                return baseTile.copy(id = tileId, label = label, isVisible = true)
            }
            return null
        }

        val (restoredActive, restoredInactive) = if (allKnownTiles.isNotEmpty() && preset.activeTileIds.isNotEmpty()) {
            val activeOrdered = mutableListOf<QsTileModel>()
            val usedIds = mutableSetOf<String>()
            for (tileId in preset.activeTileIds) {
                val tile = resolveTileForRestore(tileId)
                if (tile != null && usedIds.add(tileId)) {
                    activeOrdered.add(tile.copy(isVisible = true))
                }
            }
            preset.widgetPositions.activeOrderIndices
                .entries
                .sortedBy { it.value }
                .forEach { (wid, targetIdx) ->
                    if (wid !in usedIds) {
                        val wTile = byId[wid]
                        if (wTile != null) {
                            usedIds.add(wid)
                            activeOrdered.add(targetIdx.coerceIn(0, activeOrdered.size), wTile.copy(isVisible = true))
                        }
                    }
                }
            val inactiveRemaining = allKnownTiles
                .filter { it.id !in usedIds && !com.example.model.isComplicationInstanceId(it.id) }
                .map { it.copy(isVisible = false) }
            activeOrdered.toList() to inactiveRemaining
        } else {
            currentActiveTiles to currentInactiveTiles
        }

        if (restoredActive.isNotEmpty()) {
            saveActiveTileIds(appCtx, restoredActive.map { it.id })
        } else if (preset.activeTileIds.isNotEmpty()) {
            saveActiveTileIds(appCtx, preset.activeTileIds)
        }

        // 6. Restore QQS layout, icon/widget/complication styling, rows, tile size, and icons/row
        val qqs = if (preset.qqsSection.isPresent) preset.qqsSection else prevQqsSnapshot
        var restoredQqsActive: List<QsTileModel> = emptyList()
        var restoredQqsSpans: Map<String, TileGridSpan> = _qqsTileCellSpans.value
        var restoredQqsPositions: Map<String, TileGridPosition> = _qqsAdvancedTilePositions.value
        if (qqs != null && qqs.isPresent) {
            val normalizedQqsPositions = qqs.tilePositions.mapValues { (_, pos) ->
                if (pos.pageIndex == 0) pos else pos.copy(pageIndex = 0)
            }
            setQqsCustomTileIds(appCtx, qqs.activeTileIds, markCustomEnabled = false)
            setQqsCustomLayoutEnabled(appCtx, qqs.customLayoutEnabled)
            setQqsTileCellSpansBatch(appCtx, qqs.tileSpans)
            setQqsAdvancedTilePositions(appCtx, normalizedQqsPositions)
            setQqsPageRowHeightsBatch(appCtx, qqs.pageRowHeights)
            setQqsPageLayerOrders(appCtx, qqs.pageLayerOrders)
            setQqsRowCount(appCtx, qqs.rowCount)
            setQqsTileSize(appCtx, qqs.tileSizeDp)
            setQqsTileCount(appCtx, qqs.iconsPerRow)
            setQqsGlobalTileSettings(appCtx, qqs.globalSettings ?: prevQqsGlobalSettings)

            val mergedQqsActiveShapes = buildMap {
                putAll(qqs.iconStyling.customActiveShapes)
                putAll(qqs.widgetStyling.customActiveShapes)
                putAll(qqs.complicationStyling.customActiveShapes)
            }
            val mergedQqsInactiveShapes = buildMap {
                putAll(qqs.iconStyling.customInactiveShapes)
                putAll(qqs.widgetStyling.customInactiveShapes)
                putAll(qqs.complicationStyling.customInactiveShapes)
            }
            val mergedQqsCorners = buildMap {
                putAll(qqs.iconStyling.cornerStyles)
                putAll(qqs.widgetStyling.cornerStyles)
                putAll(qqs.complicationStyling.cornerStyles)
            }
            val mergedQqsLarge = buildMap {
                putAll(qqs.iconStyling.largeStyles)
                putAll(qqs.widgetStyling.largeStyles)
                putAll(qqs.complicationStyling.largeStyles)
            }
            val mergedQqsInside = buildMap {
                putAll(qqs.iconStyling.insideStyles)
                putAll(qqs.widgetStyling.insideStyles)
                putAll(qqs.complicationStyling.insideStyles)
            }
            setAllQqsPerTileStyleSections(
                context = appCtx,
                activeShapes = mergedQqsActiveShapes,
                inactiveShapes = mergedQqsInactiveShapes,
                cornerStyles = mergedQqsCorners,
                largeStyles = mergedQqsLarge,
                insideStyles = mergedQqsInside
            )

            restoredQqsSpans = qqs.tileSpans
            restoredQqsPositions = normalizedQqsPositions
            if (byId.isNotEmpty() && qqs.activeTileIds.isNotEmpty()) {
                val seen = mutableSetOf<String>()
                restoredQqsActive = qqs.activeTileIds.mapNotNull { tid ->
                    if (seen.add(tid)) resolveTileForRestore(tid)?.copy(isVisible = true) else null
                }
            }
        }
        // 7. Restore Landscape QQS layout (or preserve existing if preset omitted it)
        val restoredLandscapeLayout = preset.landscapeQsLayout ?: prevLandscapeLayout
        setQsLandscapeLayout(appCtx, restoredLandscapeLayout)

        // Retain any QQS-only, 2x1-only, or Landscape-only spawned multi-instance complication tiles
        // inside restoredInactive so Room persists them and TileRegistry never orphan-deletes them.
        val activeIdSet = restoredActive.map { it.id }.toSet()
        val inactiveIdSet = restoredInactive.map { it.id }.toMutableSet()
        val finalInactive = restoredInactive.toMutableList()
        val crossModeSpawnedIds = buildSet {
            qqs?.activeTileIds?.forEach { if (com.example.model.isComplicationInstanceId(it)) add(it) }
            comp.qqs2x1ComplicationIds.forEach { if (com.example.model.isComplicationInstanceId(it)) add(it) }
            restoredLandscapeLayout.activeTileIds.forEach { if (com.example.model.isComplicationInstanceId(it)) add(it) }
        }
        for (spawnedId in crossModeSpawnedIds) {
            if (spawnedId !in activeIdSet && inactiveIdSet.add(spawnedId)) {
                resolveTileForRestore(spawnedId)?.let { tile ->
                    finalInactive.add(tile.copy(isVisible = false))
                }
            }
        }

        return AppliedLayoutPresetResult(
            activeTiles = restoredActive,
            inactiveTiles = finalInactive.toList(),
            tileSpans = mergedSpans,
            tilePositions = mergedPositions,
            qqsActiveTiles = restoredQqsActive,
            qqsTileSpans = restoredQqsSpans,
            qqsTilePositions = restoredQqsPositions
        )
    }
}
