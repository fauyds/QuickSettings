package com.example.model

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Size-specific proportion buckets for complication tiles.
 * Each bucket exposes its own tailored set of layout-driven styles.
 */
enum class ComplicationSizeBucket(
    val id: String,
    val label: String,
    val shortLabel: String
) {
    SQUARE_1X1("1x1", "1×1 Compact", "1×1"),
    WIDE_2X1("2x1", "2×1 Pill", "2×1"),
    TALL_1X2("1x2", "1×2 Column", "1×2"),
    SQUARE_2X2("2x2", "2×2 Hero", "2×2"),
    BANNER_WIDE("wide", "Wide Strip", "Wide"),
    CUSTOM_LARGE("custom", "Large Custom", "Custom");

    companion object {
        fun fromSpan(colSpan: Int, rowSpan: Int): ComplicationSizeBucket {
            val c = colSpan.coerceAtLeast(1)
            val r = rowSpan.coerceAtLeast(1)
            return when {
                c == 1 && r == 1 -> SQUARE_1X1
                c == 2 && r == 1 -> WIDE_2X1
                c == 1 && r >= 2 -> TALL_1X2
                c == 2 && r == 2 -> SQUARE_2X2
                c >= 3 && r == 1 -> BANNER_WIDE
                else -> CUSTOM_LARGE
            }
        }

        fun fromId(id: String?): ComplicationSizeBucket? =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) }
    }
}

/**
 * Dedicated, size-specific layout-driven styles for complication tiles.
 * Each non-DEFAULT style belongs to a single [ComplicationSizeBucket] so every
 * size gets styles crafted specifically for its proportions and element hierarchy.
 */
enum class ComplicationLayoutStyle(
    val id: String,
    val label: String,
    val description: String,
    val bucket: ComplicationSizeBucket?
) {
    DEFAULT(
        id = "default",
        label = "Default",
        description = "Standard complication tile layout for this size",
        bucket = null
    ),

    // ── 1×1 Compact styles ──────────────────────────────────────────────────
    COMPACT_RING_BADGE(
        id = "compact_ring_badge",
        label = "Ring & Pill",
        description = "Top circular progress ring with icon and crisp value pill below",
        bucket = ComplicationSizeBucket.SQUARE_1X1
    ),
    CORNER_DIAL(
        id = "corner_dial",
        label = "Corner Dial",
        description = "Top-right icon chip, bold bottom-left value, bottom progress edge",
        bucket = ComplicationSizeBucket.SQUARE_1X1
    ),
    LIQUID_FILL(
        id = "liquid_fill",
        label = "Level Fill",
        description = "Rising bottom-up progress fill behind centered icon and value",
        bucket = ComplicationSizeBucket.SQUARE_1X1
    ),
    SPLIT_METER(
        id = "split_meter",
        label = "Split Badge",
        description = "Two-zone card with icon header above a divider bar and readout",
        bucket = ComplicationSizeBucket.SQUARE_1X1
    ),
    SPLIT_CONTAINERS_1X1(
        id = "split_containers_1x1",
        label = "Split Containers",
        description = "Two separated Expressive cards for icon badge and progress readout",
        bucket = ComplicationSizeBucket.SQUARE_1X1
    ),

    // ── 2×1 Pill styles ─────────────────────────────────────────────────────
    QQS_ROW_2X1(
        id = "qqs_row_2x1",
        label = "QQS Row",
        description = "QQS complication card with ring, horizontal line, or edge bar",
        bucket = ComplicationSizeBucket.WIDE_2X1
    ),
    METRO_SPLIT(
        id = "metro_split",
        label = "Metro Split",
        description = "Left icon chip, middle title & sleek bar, right hero value",
        bucket = ComplicationSizeBucket.WIDE_2X1
    ),
    CAPSULE_GAUGE(
        id = "capsule_gauge",
        label = "Capsule Gauge",
        description = "Full-bleed horizontal fill gauge with left title and value pill",
        bucket = ComplicationSizeBucket.WIDE_2X1
    ),
    DUAL_PILL_HEADER(
        id = "dual_pill_header",
        label = "Dual Pill",
        description = "Top icon & title row over stepped progress blocks and value chip",
        bucket = ComplicationSizeBucket.WIDE_2X1
    ),
    SPLIT_CONTAINERS_2X1(
        id = "split_containers_2x1",
        label = "Split Containers",
        description = "Separated icon container beside title, progress bar, and value card",
        bucket = ComplicationSizeBucket.WIDE_2X1
    ),
    ACTION_RAIL_2X1(
        id = "action_rail_2x1",
        label = "Action Rail",
        description = "Left content summary paired with a pinned trailing action rail",
        bucket = ComplicationSizeBucket.WIDE_2X1
    ),

    // ── 1×2 Column styles ───────────────────────────────────────────────────
    VERTICAL_TOWER(
        id = "vertical_tower",
        label = "Tower Meter",
        description = "Top icon medallion, tall vertical capsule meter, bottom value",
        bucket = ComplicationSizeBucket.TALL_1X2
    ),
    TOP_VALUE_STACK(
        id = "top_value_stack",
        label = "Hero Readout",
        description = "Large value on top, bottom-left icon chip, right-edge gauge rail",
        bucket = ComplicationSizeBucket.TALL_1X2
    ),
    FLOATING_ORBIT(
        id = "floating_orbit",
        label = "Orbit Stack",
        description = "Centered sweeping progress ring with stacked value and label",
        bucket = ComplicationSizeBucket.TALL_1X2
    ),
    THERMOMETER_FILL(
        id = "thermometer_fill",
        label = "Rising Fill",
        description = "Bottom-up tonal fill with top icon badge and anchored readout",
        bucket = ComplicationSizeBucket.TALL_1X2
    ),
    SPLIT_CONTAINERS_1X2(
        id = "split_containers_1x2",
        label = "Split Containers",
        description = "Stacked split cards pairing top header with vertical progress readout",
        bucket = ComplicationSizeBucket.TALL_1X2
    ),
    ACTION_RAIL_1X2(
        id = "action_rail_1x2",
        label = "Action Rail",
        description = "Stacked info column with a compact trailing action rail",
        bucket = ComplicationSizeBucket.TALL_1X2
    ),

    // ── 2×2 Hero styles ─────────────────────────────────────────────────────
    EDITORIAL_HERO(
        id = "editorial_hero",
        label = "Editorial Hero",
        description = "Top icon & title bar, oversized lower-left value, crisp footer bar",
        bucket = ComplicationSizeBucket.SQUARE_2X2
    ),
    RING_DASHBOARD(
        id = "ring_dashboard",
        label = "Ring Dial",
        description = "Large 270° open gauge dial with value inside and bottom title",
        bucket = ComplicationSizeBucket.SQUARE_2X2
    ),
    BENTO_QUAD(
        id = "bento_quad",
        label = "Bento Split",
        description = "Header strip above a split value column and vertical level bar",
        bucket = ComplicationSizeBucket.SQUARE_2X2
    ),
    RADIAL_CORNER_ACCENT(
        id = "radial_corner_accent",
        label = "Corner Sweep",
        description = "Subtle watermark icon, top-left hero value, and edge accent track",
        bucket = ComplicationSizeBucket.SQUARE_2X2
    ),
    SPLIT_CONTAINERS_2X2(
        id = "split_containers_2x2",
        label = "Split Containers",
        description = "Bento grid of separated Expressive cards for icon, label, and meter",
        bucket = ComplicationSizeBucket.SQUARE_2X2
    ),
    ACTION_RAIL_2X2(
        id = "action_rail_2x2",
        label = "Action Rail",
        description = "Content column paired with uniform trailing quick-action controls",
        bucket = ComplicationSizeBucket.SQUARE_2X2
    ),

    // ── Wide Strip (3×1 / 4×1) styles ───────────────────────────────────────
    HORIZON_DASH(
        id = "horizon_dash",
        label = "Horizon Bar",
        description = "Left icon medallion, wide center title & bar, right large value",
        bucket = ComplicationSizeBucket.BANNER_WIDE
    ),
    TICKER_PILLS(
        id = "ticker_pills",
        label = "Metric Pills",
        description = "Left title badge, stepped center blocks, right high-contrast pill",
        bucket = ComplicationSizeBucket.BANNER_WIDE
    ),
    SPLIT_TELEMETRY(
        id = "split_telemetry",
        label = "Telemetry Strip",
        description = "Left progress ring, middle label & status, right stacked readout",
        bucket = ComplicationSizeBucket.BANNER_WIDE
    ),
    SPLIT_CONTAINERS_WIDE(
        id = "split_containers_wide",
        label = "Split Containers",
        description = "Three separated cards for icon badge, progress bar, and hero value",
        bucket = ComplicationSizeBucket.BANNER_WIDE
    ),
    ACTION_RAIL_WIDE(
        id = "action_rail_wide",
        label = "Action Rail",
        description = "Expanded content column paired with a pinned trailing action rail",
        bucket = ComplicationSizeBucket.BANNER_WIDE
    ),

    // ── Large Custom (3×2, 4×2, 2×3, etc.) styles ───────────────────────────
    COMMAND_DECK(
        id = "command_deck",
        label = "Command Deck",
        description = "Large sweeping gauge paired with a structured metric & bar panel",
        bucket = ComplicationSizeBucket.CUSTOM_LARGE
    ),
    GLASS_KPI(
        id = "glass_kpi",
        label = "KPI Poster",
        description = "Editorial header, giant central readout, bottom segmented track",
        bucket = ComplicationSizeBucket.CUSTOM_LARGE
    ),
    SIDE_RAIL_METRIC(
        id = "side_rail_metric",
        label = "Side Rail",
        description = "Dedicated vertical edge meter rail with corner icon & hero stat",
        bucket = ComplicationSizeBucket.CUSTOM_LARGE
    ),
    SPLIT_CANVAS(
        id = "split_canvas",
        label = "Split Canvas",
        description = "Two-tone proportional progress split with diagonal hierarchy",
        bucket = ComplicationSizeBucket.CUSTOM_LARGE
    ),
    SPLIT_CONTAINERS_LARGE(
        id = "split_containers_large",
        label = "Split Containers",
        description = "Multi-card Expressive layout splitting dial gauge, info, and footer bar",
        bucket = ComplicationSizeBucket.CUSTOM_LARGE
    ),
    ACTION_RAIL_LARGE(
        id = "action_rail_custom",
        label = "Action Rail",
        description = "Rich info column with multi-action trailing control rail",
        bucket = ComplicationSizeBucket.CUSTOM_LARGE
    );

    companion object {
        val ACTION_RAIL_BUCKETS: List<ComplicationSizeBucket> = listOf(
            ComplicationSizeBucket.WIDE_2X1,
            ComplicationSizeBucket.TALL_1X2,
            ComplicationSizeBucket.SQUARE_2X2,
            ComplicationSizeBucket.BANNER_WIDE,
            ComplicationSizeBucket.CUSTOM_LARGE
        )

        fun actionRailStyleForBucket(bucket: ComplicationSizeBucket): ComplicationLayoutStyle? = when (bucket) {
            ComplicationSizeBucket.SQUARE_1X1 -> null
            ComplicationSizeBucket.WIDE_2X1 -> ACTION_RAIL_2X1
            ComplicationSizeBucket.TALL_1X2 -> ACTION_RAIL_1X2
            ComplicationSizeBucket.SQUARE_2X2 -> ACTION_RAIL_2X2
            ComplicationSizeBucket.BANNER_WIDE -> ACTION_RAIL_WIDE
            ComplicationSizeBucket.CUSTOM_LARGE -> ACTION_RAIL_LARGE
        }

        fun fromId(id: String?): ComplicationLayoutStyle? =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) }

        fun stylesForBucket(bucket: ComplicationSizeBucket): List<ComplicationLayoutStyle> =
            listOf(DEFAULT) + entries.filter { it.bucket == bucket }
    }
}

/**
 * Distinct visual rendering styles for the brand-new Visualizer Complication.
 */
enum class VisualizerComplicationStyle(
    val id: String,
    val label: String,
    val description: String
) {
    VERTICAL_BARS(
        id = "vertical_bars",
        label = "Vertical Bars",
        description = "Smooth rising frequency columns with subtle peak caps"
    ),
    SMOOTH_WAVEFORM(
        id = "smooth_waveform",
        label = "Smooth Waveform",
        description = "Layered dual-harmonic audio wave curves with luminous fill"
    ),
    EQUALIZER_BLOCKS(
        id = "equalizer_blocks",
        label = "Equalizer Blocks",
        description = "Segmented LED-inspired block columns that step cleanly"
    ),
    RADIAL_ARC(
        id = "radial_arc",
        label = "Radial Meter",
        description = "Circular spectrum rays pulsing smoothly around a central core"
    ),
    MIRRORED_PULSE(
        id = "mirrored_pulse",
        label = "Mirrored Pulse",
        description = "Symmetrical audio bars pulsing above and below a center axis"
    );

    companion object {
        fun fromId(id: String?): VisualizerComplicationStyle =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: VERTICAL_BARS
    }
}

/**
 * Density presets for Visualizer Complication bar/wave/block resolution.
 */
enum class VisualizerDensityLevel(val value: Int, val label: String) {
    MINIMAL(0, "Minimal"),
    BALANCED(1, "Balanced"),
    DENSE(2, "Dense");

    companion object {
        fun fromValue(value: Int?): VisualizerDensityLevel =
            entries.firstOrNull { it.value == value } ?: BALANCED
    }
}

/**
 * Animation energy presets for Visualizer Complication live playback motion.
 */
enum class VisualizerEnergyLevel(val value: Int, val label: String, val speedMultiplier: Float, val amplitudeBoost: Float) {
    CALM(0, "Calm", 0.68f, 0.78f),
    DYNAMIC(1, "Dynamic", 1.0f, 1.0f),
    ENERGETIC(2, "Energetic", 1.42f, 1.18f);

    companion object {
        fun fromValue(value: Int?): VisualizerEnergyLevel =
            entries.firstOrNull { it.value == value } ?: DYNAMIC
    }
}

/**
 * Distinct visual styles for long/wide Media Player complications (2x1, 3x1, 4x1, 3x2, 4x2, etc.)
 * selectable under `Comp Style` in the media complication style settings.
 */
enum class MediaLongComplicationStyle(
    val id: String,
    val label: String,
    val shortButtonLabel: String,
    val description: String
) {
    DEFAULT(
        id = "default",
        label = "Default",
        shortButtonLabel = "Default",
        description = "Standard adaptive media player strip or expanded deck layout"
    ),
    SPLIT_WAVEFORM(
        id = "split_waveform",
        label = "Split Waveform",
        shortButtonLabel = "Split Wave",
        description = "Left album art, source & output icons, crisp digital timer, and symmetric waveform scrubber"
    ),
    DOT_MATRIX_DECK(
        id = "dot_matrix_deck",
        label = "Dot Matrix Deck",
        shortButtonLabel = "Dot Matrix",
        description = "Artwork with app badge, dot-matrix equalizer scrubber with red playhead, and transport row"
    ),
    SPLIT_CONTAINERS(
        id = "split_containers",
        label = "Split Containers",
        shortButtonLabel = "Split Cards",
        description = "Separated Expressive cards for artwork, track scrubber, and transport controls"
    );

    companion object {
        fun fromId(id: String?): MediaLongComplicationStyle =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: DEFAULT
    }
}

enum class ComplicationIndicatorThickness(
    val value: Int,
    val label: String,
    val strokeMultiplier: Float
) {
    THIN(0, "Thin", 0.72f),
    REGULAR(1, "Regular", 1.0f),
    BOLD(2, "Bold", 1.38f);

    val barHeightDp: Dp
        get() = (5.5f * strokeMultiplier).dp

    val ringStrokeDp: Dp
        get() = (5.0f * strokeMultiplier).dp

    companion object {
        fun fromValue(value: Int?): ComplicationIndicatorThickness =
            entries.firstOrNull { it.value == value } ?: REGULAR
    }
}

enum class ComplicationAccentFillStyle(
    val value: Int,
    val label: String
) {
    TONAL(0, "Tonal"),
    VIVID(1, "Vivid"),
    MINIMAL(2, "Minimal");

    companion object {
        fun fromValue(value: Int?): ComplicationAccentFillStyle =
            entries.firstOrNull { it.value == value } ?: TONAL
    }
}

enum class ComplicationStyleControlKind {
    DEFAULT,
    QQS_ROW_2X1,
    RING_ARC,
    DIAL_BAR,
    LEVEL_FILL,
    SPLIT_METER,
    ACTION_RAIL
}

val ComplicationLayoutStyle.controlKind: ComplicationStyleControlKind
    get() = when (this) {
        ComplicationLayoutStyle.DEFAULT -> ComplicationStyleControlKind.DEFAULT
        ComplicationLayoutStyle.QQS_ROW_2X1 -> ComplicationStyleControlKind.QQS_ROW_2X1
        ComplicationLayoutStyle.COMPACT_RING_BADGE,
        ComplicationLayoutStyle.FLOATING_ORBIT,
        ComplicationLayoutStyle.RING_DASHBOARD,
        ComplicationLayoutStyle.SPLIT_TELEMETRY,
        ComplicationLayoutStyle.COMMAND_DECK -> ComplicationStyleControlKind.RING_ARC
        ComplicationLayoutStyle.CORNER_DIAL,
        ComplicationLayoutStyle.METRO_SPLIT,
        ComplicationLayoutStyle.VERTICAL_TOWER,
        ComplicationLayoutStyle.TOP_VALUE_STACK,
        ComplicationLayoutStyle.EDITORIAL_HERO,
        ComplicationLayoutStyle.HORIZON_DASH,
        ComplicationLayoutStyle.SIDE_RAIL_METRIC -> ComplicationStyleControlKind.DIAL_BAR
        ComplicationLayoutStyle.LIQUID_FILL,
        ComplicationLayoutStyle.CAPSULE_GAUGE,
        ComplicationLayoutStyle.THERMOMETER_FILL,
        ComplicationLayoutStyle.RADIAL_CORNER_ACCENT,
        ComplicationLayoutStyle.SPLIT_CANVAS -> ComplicationStyleControlKind.LEVEL_FILL
        ComplicationLayoutStyle.SPLIT_METER,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_1X1,
        ComplicationLayoutStyle.DUAL_PILL_HEADER,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_2X1,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_1X2,
        ComplicationLayoutStyle.BENTO_QUAD,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_2X2,
        ComplicationLayoutStyle.TICKER_PILLS,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_WIDE,
        ComplicationLayoutStyle.GLASS_KPI,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_LARGE -> ComplicationStyleControlKind.SPLIT_METER
        ComplicationLayoutStyle.ACTION_RAIL_2X1,
        ComplicationLayoutStyle.ACTION_RAIL_1X2,
        ComplicationLayoutStyle.ACTION_RAIL_2X2,
        ComplicationLayoutStyle.ACTION_RAIL_WIDE,
        ComplicationLayoutStyle.ACTION_RAIL_LARGE -> ComplicationStyleControlKind.ACTION_RAIL
    }

val ComplicationLayoutStyle.isSplitContainersStyle: Boolean
    get() = when (this) {
        ComplicationLayoutStyle.SPLIT_CONTAINERS_1X1,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_2X1,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_1X2,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_2X2,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_WIDE,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_LARGE -> true
        else -> false
    }

val ComplicationLayoutStyle.isActionRailStyle: Boolean
    get() = when (this) {
        ComplicationLayoutStyle.ACTION_RAIL_2X1,
        ComplicationLayoutStyle.ACTION_RAIL_1X2,
        ComplicationLayoutStyle.ACTION_RAIL_2X2,
        ComplicationLayoutStyle.ACTION_RAIL_WIDE,
        ComplicationLayoutStyle.ACTION_RAIL_LARGE -> true
        else -> false
    }

val ComplicationLayoutStyle.styleButtonLabel: String
    get() = when (this) {
        ComplicationLayoutStyle.DEFAULT -> "Standard"
        ComplicationLayoutStyle.QQS_ROW_2X1 -> "QQS Progress"
        ComplicationLayoutStyle.COMPACT_RING_BADGE -> "Ring & Pill"
        ComplicationLayoutStyle.CORNER_DIAL -> "Corner Edge"
        ComplicationLayoutStyle.LIQUID_FILL -> "Level Fill"
        ComplicationLayoutStyle.SPLIT_METER -> "Split Zone"
        ComplicationLayoutStyle.SPLIT_CONTAINERS_1X1,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_2X1,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_1X2,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_2X2,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_WIDE,
        ComplicationLayoutStyle.SPLIT_CONTAINERS_LARGE -> "Split Cards"
        ComplicationLayoutStyle.ACTION_RAIL_2X1,
        ComplicationLayoutStyle.ACTION_RAIL_1X2,
        ComplicationLayoutStyle.ACTION_RAIL_2X2,
        ComplicationLayoutStyle.ACTION_RAIL_WIDE,
        ComplicationLayoutStyle.ACTION_RAIL_LARGE -> "Action Rail"
        ComplicationLayoutStyle.METRO_SPLIT -> "Metro Bar"
        ComplicationLayoutStyle.CAPSULE_GAUGE -> "Gauge Fill"
        ComplicationLayoutStyle.DUAL_PILL_HEADER -> "Step Blocks"
        ComplicationLayoutStyle.VERTICAL_TOWER -> "Tower Rail"
        ComplicationLayoutStyle.TOP_VALUE_STACK -> "Hero Rail"
        ComplicationLayoutStyle.FLOATING_ORBIT -> "Orbit Ring"
        ComplicationLayoutStyle.THERMOMETER_FILL -> "Rise Fill"
        ComplicationLayoutStyle.EDITORIAL_HERO -> "Hero Bar"
        ComplicationLayoutStyle.RING_DASHBOARD -> "Dial Ring"
        ComplicationLayoutStyle.BENTO_QUAD -> "Bento Split"
        ComplicationLayoutStyle.RADIAL_CORNER_ACCENT -> "Corner Sweep"
        ComplicationLayoutStyle.HORIZON_DASH -> "Horizon Bar"
        ComplicationLayoutStyle.TICKER_PILLS -> "Metric Blocks"
        ComplicationLayoutStyle.SPLIT_TELEMETRY -> "Telemetry Ring"
        ComplicationLayoutStyle.COMMAND_DECK -> "Deck Gauge"
        ComplicationLayoutStyle.GLASS_KPI -> "KPI Track"
        ComplicationLayoutStyle.SIDE_RAIL_METRIC -> "Side Rail"
        ComplicationLayoutStyle.SPLIT_CANVAS -> "Canvas Split"
    }

val VisualizerComplicationStyle.shortButtonLabel: String
    get() = when (this) {
        VisualizerComplicationStyle.VERTICAL_BARS -> "Bars"
        VisualizerComplicationStyle.SMOOTH_WAVEFORM -> "Wave"
        VisualizerComplicationStyle.EQUALIZER_BLOCKS -> "Blocks"
        VisualizerComplicationStyle.RADIAL_ARC -> "Radial"
        VisualizerComplicationStyle.MIRRORED_PULSE -> "Pulse"
    }

data class ResolvedVisualizerConfig(
    val style: VisualizerComplicationStyle = VisualizerComplicationStyle.VERTICAL_BARS,
    val density: VisualizerDensityLevel = VisualizerDensityLevel.BALANCED,
    val energy: VisualizerEnergyLevel = VisualizerEnergyLevel.DYNAMIC,
    val roundedCaps: Boolean = true,
    val showTrackInfo: Boolean = false
)

data class ResolvedComplicationElementsConfig(
    val showIcon: Boolean = true,
    val showTitle: Boolean = true,
    val showValue: Boolean = true,
    val showIndicator: Boolean = true,
    val showSecondaryMeta: Boolean = true,
    val indicatorThickness: ComplicationIndicatorThickness = ComplicationIndicatorThickness.REGULAR,
    val flipArrangement: Boolean = false,
    val accentFillStyle: ComplicationAccentFillStyle = ComplicationAccentFillStyle.TONAL,
    val innerScale: Float = 1.0f
) {
    val hasHiddenElements: Boolean
        get() = !showIcon || !showTitle || !showValue || !showIndicator || !showSecondaryMeta

    fun accentFillAlpha(baseAlpha: Float): Float = when (accentFillStyle) {
        ComplicationAccentFillStyle.TONAL -> baseAlpha
        ComplicationAccentFillStyle.VIVID -> (baseAlpha * 1.48f).coerceAtMost(0.62f)
        ComplicationAccentFillStyle.MINIMAL -> (baseAlpha * 0.45f).coerceAtLeast(0.06f)
    }

    companion object {
        const val MIN_INNER_SCALE = 0.78f
        const val MAX_INNER_SCALE = 1.24f
    }
}

enum class ComplicationElementToggleKey(val id: String) {
    ICON("icon"),
    TITLE("title"),
    VALUE("value"),
    INDICATOR("indicator"),
    SECONDARY_META("secondary")
}

data class ComplicationInsideElementSpec(
    val key: ComplicationElementToggleKey,
    val label: String,
    val subtitle: String
)

/**
 * Returns tailored, human-friendly inside element toggles for every complication type
 * so users can turn off unneeded icons, titles, readouts, gauges, or badges.
 */
fun complicationInsideElementsFor(
    tileId: String,
    isVisualizer: Boolean = false
): List<ComplicationInsideElementSpec> {
    val baseId = complicationBaseId(tileId)
    if (isVisualizer || baseId == "comp_visualizer") {
        return listOf(
            ComplicationInsideElementSpec(
                key = ComplicationElementToggleKey.ICON,
                label = "Idle Icon",
                subtitle = "Centered visualizer emblem shown when no audio is playing"
            ),
            ComplicationInsideElementSpec(
                key = ComplicationElementToggleKey.SECONDARY_META,
                label = "Ambient Halo & Glow",
                subtitle = "Soft background ring when idle and subtle live accent glow"
            ),
            ComplicationInsideElementSpec(
                key = ComplicationElementToggleKey.INDICATOR,
                label = "Track Grid & Guides",
                subtitle = "Subtle baseline, dim step tracks, and radial guide ring"
            ),
            ComplicationInsideElementSpec(
                key = ComplicationElementToggleKey.TITLE,
                label = "Live Track Caption",
                subtitle = "Display the currently playing track pill over the visualizer"
            )
        )
    }
    return when (baseId) {
        "comp_tile_grid" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Slot Icons", "Show assigned tile icons inside each quadrant"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Slot Labels", "Show compact tile names inside each quadrant"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Empty Slot Hints", "Show subtle add prompts on unassigned active slots")
        )
        "comp_comp_grid" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Nested Icons", "Show complication icons inside each nested slot"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Nested Titles", "Show complication names inside each nested slot"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Live Values", "Show live metric readouts inside each nested slot"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Progress Bars", "Show live progress meters inside nested complications"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Empty State Cue", "Show setup hint when no complications are assigned")
        )
        "comp_notes" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Note Icon", "Show note emblem inside the complication"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Note Title", "Show note heading inside the card"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Note Preview", "Show note body preview text"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Edit Badge", "Show quick edit cue and subtle divider")
        )
        "comp_checklist" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Checklist Icon", "Show checklist emblem in the header"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "List Title", "Show checklist heading inside the card"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Task Items", "Show interactive task rows and completion count"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Completion Bar", "Show task completion progress bar")
        )
        "comp_app_launcher" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "App Icons", "Show shortcut app icons inside each slot"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "App Names", "Show shortcut app labels under icons"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Header & Add Cue", "Show group title and add-shortcut prompt")
        )
        "comp_habit_counter" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Habit Icon", "Show habit counter glyph"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Habit Title", "Show habit name inside the card"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Counter Readout", "Show live repetition count and unit"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Quick Action Controls", "Show + and reset buttons right on the card")
        )
        "comp_goal_progress" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Goal Icon", "Show goal progress glyph"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Goal Title", "Show goal heading inside the card"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Progress Readout", "Show current/target ratio and percentage"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Progress Bar", "Show visual goal completion bar"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "+ / - Controls", "Show quick increment and decrement buttons")
        )
        "comp_photo" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Empty State Icon", "Show photo placeholder icon before an image is picked"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Empty Hint", "Show setup hint label when no photo is selected")
        )
        "comp_text_name" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Badge Avatar", "Show circular avatar image when Combined Badge mode is enabled"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Custom Text", "Show styled text or name inside the complication")
        )
        "comp_clipboard_snippet" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Clipboard Icon", "Show clipboard or copied checkmark icon"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Label", "Show clipboard title inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Clipboard Preview", "Show saved clipboard preview or masked dots on larger tiles")
        )
        "comp_expandable_row" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Toggle Icon", "Show header folder/more icon"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Header Label", "Show custom label on the toggle pill"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Item Count Badge", "Show count of nested tiles inside the header")
        )
        "comp_randomizer" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Mode Icon", "Show coin, dice, or list icon"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Label", "Show custom title on the randomizer tile")
        )
        "comp_notification_radar" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Radar Icon", "Show notification radar status icon"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Label", "Show tile title inside notification radar")
        )
        "comp_tilt_fluid" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Overlay Label", "Show percentage or custom overlay text over the liquid")
        )
        "comp_battery" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Battery Icon", "Show battery level or charging icon"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Title Label", "Show Battery title text inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Charge Percentage", "Show live battery % readout"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Charge Gauge", "Show progress ring, bar, or fill level"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Status Badges & Chips", "Show charging badge, temperature, or pill backdrop")
        )
        "comp_cpu" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "CPU Icon", "Show processor glyph inside the complication"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "CPU Title", "Show CPU heading inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Load Readout", "Show live CPU utilization percentage"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Usage Meter", "Show load progress ring, track, or bar"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Icon Chip & Accents", "Show decorative icon medallion and divider accents")
        )
        "comp_ram" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Memory Icon", "Show RAM glyph inside the complication"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "RAM Title", "Show RAM heading inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Memory Usage", "Show live memory percentage or GB metric"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Memory Bar / Ring", "Show memory allocation gauge"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Icon Chip & Accents", "Show icon backdrop pill and secondary details")
        )
        "comp_storage" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Storage Icon", "Show storage glyph inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Storage Title", "Show Storage heading inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Used Space Value", "Show storage usage percentage or capacity"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Capacity Meter", "Show storage fill ring, bar, or stepped track"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Icon Chip & Badges", "Show icon badge and auxiliary status details")
        )
        "comp_brightness" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Brightness Icon", "Show sun brightness glyph"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Brightness Title", "Show Brightness label inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Level Readout", "Show current brightness percentage"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Level Gauge", "Show brightness arc, fill, or track bar"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Backdrop & Accents", "Show icon pill backdrop and decorative dividers")
        )
        "comp_volume" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Volume Icon", "Show speaker volume glyph"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Volume Title", "Show Volume label inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Volume Readout", "Show current audio volume percentage"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Volume Meter", "Show volume gauge ring or progress bar"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Backdrop & Accents", "Show icon chip backdrop and accent pills")
        )
        "comp_bt_battery" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Bluetooth Icon", "Show connected headset or Bluetooth glyph"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Device Name", "Show Bluetooth device title inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Battery Readout", "Show connected device battery %"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Charge Gauge", "Show Bluetooth battery arc or bar"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Device Pill & Chips", "Show icon medallion and secondary badges")
        )
        "comp_net_speed" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Network Icon", "Show speed or network arrows glyph"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Speed Title", "Show Net Speed heading inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Transfer Rate", "Show live KB/s or MB/s readout"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Throughput Gauge", "Show live network activity meter"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Badges & Backdrop", "Show icon pill and secondary direction cues")
        )
        "comp_timer", "comp_stopwatch", "comp_countdown" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Clock Icon", "Show timer or stopwatch glyph"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Mode Label", "Show Timer / Stopwatch heading inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Time Readout", "Show live elapsed or remaining time"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Time Progress Gauge", "Show circular or linear elapsed progress"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Controls & Badges", "Show icon chip and auxiliary state badges")
        )
        "comp_media_progress" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Media Icon", "Show music note or playback glyph"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Track Title", "Show song or media label inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Playback Readout", "Show progress timestamp or percentage"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Seek Progress Meter", "Show track elapsed progress arc or bar"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Media Chip & Badges", "Show icon medallion and playback accents")
        )
        "comp_signal" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Signal Icon", "Show Wi-Fi or cellular signal glyph"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Carrier / SSID Title", "Show Signal heading inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Strength Readout", "Show signal bars or dBm / % metric"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Strength Gauge", "Show signal level ring or stepped bars"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Network Badge & Chip", "Show icon chip and status pill accents")
        )
        "comp_download", "comp_lux" -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Sensor Icon", "Show complication icon inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Metric Title", "Show complication title inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Live Readout", "Show numeric measurement value"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Progress Gauge", "Show visual meter ring, bar, or fill"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Backdrop & Accents", "Show icon chip and secondary visual accents")
        )
        else -> listOf(
            ComplicationInsideElementSpec(ComplicationElementToggleKey.ICON, "Icon", "Show complication icon inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.TITLE, "Title Label", "Show title text inside the complication"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.VALUE, "Value Readout", "Show live metric value inside the tile"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.INDICATOR, "Progress Indicator", "Show progress ring, bar, blocks, or level fill"),
            ComplicationInsideElementSpec(ComplicationElementToggleKey.SECONDARY_META, "Icon Chip & Badges", "Show icon backdrop pill and secondary accents")
        )
    }
}

const val BATTERY_COMPLICATION_CLASSIC_PILL_ID = "android_16_pill"

sealed class BatteryComplicationStyleSelection {
    abstract val id: String
    abstract val label: String

    data object ClassicAndroid16Pill : BatteryComplicationStyleSelection() {
        override val id: String = BATTERY_COMPLICATION_CLASSIC_PILL_ID
        override val label: String = "Android 16 Battery"
    }

    data class HeaderIndicator(
        val style: com.example.data.BatteryIndicatorStyle
    ) : BatteryComplicationStyleSelection() {
        override val id: String get() = style.id
        override val label: String get() = style.label
    }
}

/**
 * Resolves the selected battery style for custom-sized Battery complications (2x1, 1x2, 2x2, etc.),
 * supporting both the classic full-bleed Android 16 Battery complication style and all 44 styles
 * from the Battery Header Chooser.
 */
fun resolveBatteryComplicationStyle(
    largeTileStyle: LargeTileCustomStyle?,
    globalStyle: LargeTileCustomStyle? = null
): BatteryComplicationStyleSelection {
    val rawId = largeTileStyle?.batteryGaugeStyleId?.takeIf { it.isNotBlank() }
        ?: globalStyle?.batteryGaugeStyleId?.takeIf { it.isNotBlank() }
    if (rawId == null || rawId.equals(BATTERY_COMPLICATION_CLASSIC_PILL_ID, ignoreCase = true)) {
        return BatteryComplicationStyleSelection.ClassicAndroid16Pill
    }
    val matched = com.example.data.BatteryIndicatorStyle.entries
        .firstOrNull { it.id.equals(rawId, ignoreCase = true) }
    return if (matched != null) {
        BatteryComplicationStyleSelection.HeaderIndicator(matched)
    } else {
        BatteryComplicationStyleSelection.ClassicAndroid16Pill
    }
}

/**
 * Resolves the selected [com.example.data.BatteryIndicatorStyle] for custom-sized Battery
 * complications (e.g. 2x1, 1x2, 2x2) using the full Battery Header style catalog.
 */
fun resolveBatteryComplicationIndicatorStyle(
    largeTileStyle: LargeTileCustomStyle?,
    globalStyle: LargeTileCustomStyle? = null
): com.example.data.BatteryIndicatorStyle {
    val rawId = largeTileStyle?.batteryGaugeStyleId?.takeIf { it.isNotBlank() }
        ?: globalStyle?.batteryGaugeStyleId?.takeIf { it.isNotBlank() }
    return com.example.data.BatteryIndicatorStyle.fromId(rawId)
}

/**
 * Resolves the inside battery height multiplier for custom-sized Battery complications.
 * Clamped to [LargeTileCustomStyle.MIN_BATTERY_INSIDE_HEIGHT_SCALE]..[LargeTileCustomStyle.MAX_BATTERY_INSIDE_HEIGHT_SCALE].
 */
fun resolveBatteryInsideHeightScale(
    largeTileStyle: LargeTileCustomStyle?,
    globalStyle: LargeTileCustomStyle? = null
): Float {
    val raw = largeTileStyle?.batteryInsideHeightScale
        ?: globalStyle?.batteryInsideHeightScale
        ?: LargeTileCustomStyle.DEFAULT_BATTERY_INSIDE_HEIGHT_SCALE
    return raw.coerceIn(
        LargeTileCustomStyle.MIN_BATTERY_INSIDE_HEIGHT_SCALE,
        LargeTileCustomStyle.MAX_BATTERY_INSIDE_HEIGHT_SCALE
    )
}




