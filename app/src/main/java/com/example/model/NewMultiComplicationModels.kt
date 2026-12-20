package com.example.model

import androidx.compose.runtime.Immutable

// =============================================================================
// 1. Randomizer / RNG Multi-Complication Models
// =============================================================================

enum class RandomizerMode(
    val id: String,
    val label: String,
    val description: String
) {
    COIN_FLIP("coin_flip", "Coin Flip", "Heads or Tails"),
    RANDOM_NUMBER("random_number", "Dice / Number", "Random integer in min–max range"),
    CUSTOM_LIST("custom_list", "Custom List", "Pick randomly from your own items");

    companion object {
        fun fromId(id: String?): RandomizerMode =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: RANDOM_NUMBER
    }
}

@Immutable
data class RandomizerComplicationConfig(
    val title: String = DEFAULT_TITLE,
    val mode: RandomizerMode = RandomizerMode.RANDOM_NUMBER,
    val minValue: Int = DEFAULT_MIN,
    val maxValue: Int = DEFAULT_MAX,
    val customItemsRaw: String = DEFAULT_CUSTOM_ITEMS,
    val lastResult: String = "",
    val hapticsEnabled: Boolean = true,
    val showTitle: Boolean = true
) {
    val resolvedTitle: String
        get() = title.trim().ifEmpty {
            when (mode) {
                RandomizerMode.COIN_FLIP -> "Coin Flip"
                RandomizerMode.RANDOM_NUMBER -> if (safeMin == 1 && (safeMax == 6 || safeMax == 20 || safeMax == 100)) "d$safeMax" else "Random"
                RandomizerMode.CUSTOM_LIST -> "Picker"
            }
        }

    val safeMin: Int
        get() = minValue.coerceIn(MIN_BOUND, MAX_BOUND)

    val safeMax: Int
        get() = maxValue.coerceIn(safeMin, MAX_BOUND)

    val parsedCustomItems: List<String>
        get() = customItemsRaw
            .split('\n', ',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(MAX_CUSTOM_ITEMS)

    val displayResult: String
        get() = lastResult.trim().ifEmpty {
            when (mode) {
                RandomizerMode.COIN_FLIP -> "Flip"
                RandomizerMode.RANDOM_NUMBER -> "$safeMin–$safeMax"
                RandomizerMode.CUSTOM_LIST -> if (parsedCustomItems.isEmpty()) "Add items" else "Tap"
            }
        }

    val compactSubline: String
        get() = displayResult.take(16)

    companion object {
        const val DEFAULT_TITLE = "Randomizer"
        const val MAX_TITLE_LENGTH = 28
        const val DEFAULT_MIN = 1
        const val DEFAULT_MAX = 6
        const val MIN_BOUND = -99999
        const val MAX_BOUND = 99999
        const val MAX_CUSTOM_ITEMS = 60
        const val MAX_CUSTOM_RAW_LENGTH = 2000
        const val DEFAULT_CUSTOM_ITEMS = "Pizza\nSushi\nTacos\nBurgers"
    }
}

// =============================================================================
// 2. Notification Radar / Counter Multi-Complication Models
// =============================================================================

enum class NotificationRadarMode(
    val id: String,
    val label: String,
    val description: String
) {
    ACTIVE_UNREAD("active_unread", "Active Unread", "Total currently active notifications"),
    TOP_APPS("top_apps", "Top Apps", "Unread breakdown of top 2–4 apps"),
    DAILY_COUNTER("daily_counter", "Daily Total", "Total notifications received today"),
    COMBINED("combined", "Combined", "Active unread count + today's total");

    companion object {
        fun fromId(id: String?): NotificationRadarMode =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: COMBINED
    }
}

enum class NotificationRadarFilterMode(
    val id: String,
    val label: String
) {
    ALL("all", "All Apps"),
    ALLOWLIST("allowlist", "Only Selected"),
    BLOCKLIST("blocklist", "Exclude Selected");

    companion object {
        fun fromId(id: String?): NotificationRadarFilterMode =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: ALL
    }
}

enum class NotificationRadarTapAction(
    val id: String,
    val label: String
) {
    OPEN_TOP_APP("open_top_app", "Open Top App"),
    CLEAR_NOTIFICATIONS("clear_notifications", "Clear Active"),
    OPEN_SHADE("open_shade", "Open Shade / Radar");

    companion object {
        fun fromId(id: String?): NotificationRadarTapAction =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: OPEN_TOP_APP
    }
}

@Immutable
data class NotificationRadarAppCount(
    val packageName: String,
    val appName: String,
    val count: Int
)

@Immutable
data class NotificationRadarComplicationConfig(
    val title: String = DEFAULT_TITLE,
    val mode: NotificationRadarMode = NotificationRadarMode.COMBINED,
    val ignoreOngoingAndSilent: Boolean = true,
    val filterMode: NotificationRadarFilterMode = NotificationRadarFilterMode.ALL,
    val filterPackages: List<String> = emptyList(),
    val tapAction: NotificationRadarTapAction = NotificationRadarTapAction.OPEN_TOP_APP
) {
    val resolvedTitle: String
        get() = title.trim().ifEmpty { DEFAULT_TITLE }

    val normalizedFilterPackages: Set<String>
        get() = filterPackages.asSequence().map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    fun matchesPackage(packageName: String): Boolean {
        val pkgs = normalizedFilterPackages
        return when (filterMode) {
            NotificationRadarFilterMode.ALL -> true
            NotificationRadarFilterMode.ALLOWLIST -> pkgs.isEmpty() || packageName in pkgs
            NotificationRadarFilterMode.BLOCKLIST -> packageName !in pkgs
        }
    }

    companion object {
        const val DEFAULT_TITLE = "Notifications"
        const val MAX_TITLE_LENGTH = 28
    }
}

// =============================================================================
// 3. Tilt Fluid Pill (Accelerometer-Driven Liquid) Multi-Complication Models
// =============================================================================

enum class TiltFluidFillMode(
    val id: String,
    val label: String,
    val description: String
) {
    BATTERY("battery", "Battery Level", "Liquid height mirrors live device battery"),
    CUSTOM("custom", "Fixed Level", "Static fill percentage controlled by slider");

    companion object {
        fun fromId(id: String?): TiltFluidFillMode =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: BATTERY
    }
}

enum class TiltFluidColorMode(
    val id: String,
    val label: String
) {
    MONET("monet", "Monet Accent"),
    SOLID("solid", "Custom Solid"),
    GRADIENT("gradient", "2-Color Gradient");

    companion object {
        fun fromId(id: String?): TiltFluidColorMode =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: MONET
    }
}

@Immutable
data class TiltFluidComplicationConfig(
    val fillMode: TiltFluidFillMode = TiltFluidFillMode.BATTERY,
    val customFillPercent: Int = DEFAULT_CUSTOM_FILL_PERCENT,
    val colorMode: TiltFluidColorMode = TiltFluidColorMode.MONET,
    val solidColorArgb: Int = DEFAULT_SOLID_COLOR_ARGB,
    val gradientTopArgb: Int = DEFAULT_GRADIENT_TOP_ARGB,
    val gradientBottomArgb: Int = DEFAULT_GRADIENT_BOTTOM_ARGB,
    /** 0f = Calm (heavily damped), 1f = Bouncy (lively slosh). */
    val sloshiness: Float = DEFAULT_SLOSHINESS,
    /** 0f = Fine (smaller, more numerous droplets), 1f = Large (bigger droplets). */
    val particleSize: Float = DEFAULT_PARTICLE_SIZE,
    val showLabel: Boolean = true,
    val customLabel: String = ""
) {
    val safeCustomFillPercent: Int
        get() = customFillPercent.coerceIn(MIN_CUSTOM_FILL_PERCENT, MAX_CUSTOM_FILL_PERCENT)

    val safeSloshiness: Float
        get() = sloshiness.coerceIn(0f, 1f)

    val safeParticleSize: Float
        get() = particleSize.coerceIn(0f, 1f)

    val sloshinessLabel: String
        get() = when {
            safeSloshiness < 0.34f -> "Calm"
            safeSloshiness < 0.68f -> "Balanced"
            else -> "Bouncy"
        }

    val particleSizeLabel: String
        get() = when {
            safeParticleSize < 0.34f -> "Fine"
            safeParticleSize < 0.68f -> "Medium"
            else -> "Large"
        }

    fun resolveFillFraction(batteryPercent: Int): Float {
        val pct = when (fillMode) {
            TiltFluidFillMode.BATTERY -> batteryPercent.coerceIn(4, 100)
            TiltFluidFillMode.CUSTOM -> safeCustomFillPercent
        }
        return (pct / 100f).coerceIn(0.06f, 0.96f)
    }

    fun resolveOverlayLabel(batteryPercent: Int, isCharging: Boolean): String {
        val custom = customLabel.trim()
        if (custom.isNotEmpty()) return custom
        return when (fillMode) {
            TiltFluidFillMode.BATTERY -> if (isCharging) "$batteryPercent% ⚡" else "$batteryPercent%"
            TiltFluidFillMode.CUSTOM -> "$safeCustomFillPercent%"
        }
    }

    companion object {
        const val MIN_CUSTOM_FILL_PERCENT = 10
        const val MAX_CUSTOM_FILL_PERCENT = 90
        const val DEFAULT_CUSTOM_FILL_PERCENT = 58
        const val DEFAULT_SLOSHINESS = 0.52f
        const val DEFAULT_PARTICLE_SIZE = 0.35f
        const val MAX_LABEL_LENGTH = 20
        const val DEFAULT_SOLID_COLOR_ARGB: Int = 0xFF00897B.toInt()
        const val DEFAULT_GRADIENT_TOP_ARGB: Int = 0xFF4FC3F7.toInt()
        const val DEFAULT_GRADIENT_BOTTOM_ARGB: Int = 0xFF0277BD.toInt()
    }
}
