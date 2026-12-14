package com.example.model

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
    WAVE_BANNER(
        id = "wave_banner",
        label = "Full Fill Strip",
        description = "Edge-to-edge progress sweep behind icon, title, and hero value",
        bucket = ComplicationSizeBucket.BANNER_WIDE
    ),
    SPLIT_TELEMETRY(
        id = "split_telemetry",
        label = "Telemetry Strip",
        description = "Left progress ring, middle label & status, right stacked readout",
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
    );

    companion object {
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

data class ResolvedVisualizerConfig(
    val style: VisualizerComplicationStyle = VisualizerComplicationStyle.VERTICAL_BARS,
    val density: VisualizerDensityLevel = VisualizerDensityLevel.BALANCED,
    val energy: VisualizerEnergyLevel = VisualizerEnergyLevel.DYNAMIC,
    val roundedCaps: Boolean = true,
    val showTrackInfo: Boolean = false
)
