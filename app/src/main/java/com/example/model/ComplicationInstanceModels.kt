package com.example.model

import androidx.compose.runtime.Immutable

const val COMP_INSTANCE_DELIMITER = "__inst_"
const val COMP_COUNTDOWN_BASE_ID = "comp_countdown"
const val COMP_TILE_GRID_BASE_ID = "comp_tile_grid"
const val COMP_GRID_BASE_ID = "comp_comp_grid"
const val COMP_TIMER_BASE_ID = "comp_timer"
const val COMP_STOPWATCH_BASE_ID = "comp_stopwatch"
const val COMP_NOTES_BASE_ID = "comp_notes"
const val COMP_CHECKLIST_BASE_ID = "comp_checklist"
const val COMP_APP_LAUNCHER_BASE_ID = "comp_app_launcher"
const val COMP_HABIT_COUNTER_BASE_ID = "comp_habit_counter"
const val COMP_GOAL_PROGRESS_BASE_ID = "comp_goal_progress"
const val COMP_PHOTO_BASE_ID = "comp_photo"
const val COMP_TEXT_NAME_BASE_ID = "comp_text_name"
const val COMP_CLIPBOARD_SNIPPET_BASE_ID = "comp_clipboard_snippet"
const val COMP_EXPANDABLE_ROW_BASE_ID = "comp_expandable_row"
const val COMP_RANDOMIZER_BASE_ID = "comp_randomizer"
const val COMP_NOTIFICATION_RADAR_BASE_ID = "comp_notification_radar"
const val COMP_TILT_FLUID_BASE_ID = "comp_tilt_fluid"

/**
 * Complication base IDs that support creating unlimited independent instances in Quick Settings.
 */
val MULTI_INSTANCE_COMPLICATION_BASE_IDS: Set<String> = linkedSetOf(
    COMP_COUNTDOWN_BASE_ID,
    COMP_TILE_GRID_BASE_ID,
    COMP_GRID_BASE_ID,
    COMP_TIMER_BASE_ID,
    COMP_STOPWATCH_BASE_ID,
    COMP_NOTES_BASE_ID,
    COMP_CHECKLIST_BASE_ID,
    COMP_APP_LAUNCHER_BASE_ID,
    COMP_HABIT_COUNTER_BASE_ID,
    COMP_GOAL_PROGRESS_BASE_ID,
    COMP_PHOTO_BASE_ID,
    COMP_TEXT_NAME_BASE_ID,
    COMP_EXPANDABLE_ROW_BASE_ID
)

/**
 * Extracts the canonical base complication ID from either a base ID (e.g. "comp_countdown")
 * or a spawned multi-instance ID (e.g. "comp_countdown__inst_2" -> "comp_countdown").
 */
fun complicationBaseId(tileId: String?): String {
    if (tileId.isNullOrBlank()) return ""
    val idx = tileId.indexOf(COMP_INSTANCE_DELIMITER)
    return if (idx > 0) tileId.substring(0, idx) else tileId
}

/**
 * Returns true if [tileId] is a spawned secondary instance of a complication
 * (e.g. "comp_countdown__inst_1").
 */
fun isComplicationInstanceId(tileId: String?): Boolean =
    tileId != null && tileId.contains(COMP_INSTANCE_DELIMITER)

/**
 * Returns the 1-based instance suffix number for a spawned complication instance, or null if base.
 */
fun complicationInstanceNumber(tileId: String?): Int? {
    if (tileId == null) return null
    val idx = tileId.indexOf(COMP_INSTANCE_DELIMITER)
    if (idx <= 0) return null
    return tileId.substring(idx + COMP_INSTANCE_DELIMITER.length).toIntOrNull()
}

/**
 * Returns true if the complication type identified by [tileId] (base or instance) supports
 * adding multiple independent instances in Quick Settings.
 */
fun isMultiInstanceSupportedComplication(tileId: String?): Boolean =
    complicationBaseId(tileId) in MULTI_INSTANCE_COMPLICATION_BASE_IDS

/**
 * Returns true if [tileId] refers to any instance of the 4-Slot Tile Grid complication.
 */
fun isTileGrid4SlotComplicationId(tileId: String?): Boolean =
    complicationBaseId(tileId) == COMP_TILE_GRID_BASE_ID

/**
 * Returns true if [tileId] refers to any instance of the Complication Grid container.
 */
fun isComplicationGridComplicationId(tileId: String?): Boolean =
    complicationBaseId(tileId) == COMP_GRID_BASE_ID

/**
 * Returns true if [tileId] refers to any instance of the App Launcher complication.
 */
fun isAppLauncherComplicationId(tileId: String?): Boolean =
    complicationBaseId(tileId) == COMP_APP_LAUNCHER_BASE_ID

/**
 * Returns true if [tileId] refers to any instance of the Image / Photo complication.
 */
fun isPhotoComplicationId(tileId: String?): Boolean =
    complicationBaseId(tileId) == COMP_PHOTO_BASE_ID

/**
 * Returns true if [tileId] refers to any instance of the Text / Name complication.
 */
fun isTextNameComplicationId(tileId: String?): Boolean =
    complicationBaseId(tileId) == COMP_TEXT_NAME_BASE_ID

/**
 * Returns true if [tileId] refers to any instance of the Clipboard Snippet / Quick Copy complication.
 */
fun isClipboardSnippetComplicationId(tileId: String?): Boolean =
    complicationBaseId(tileId) == COMP_CLIPBOARD_SNIPPET_BASE_ID

/**
 * Returns true if [tileId] refers to any instance of the Expandable Row / Hidden Folder container.
 */
fun isExpandableRowComplicationId(tileId: String?): Boolean =
    complicationBaseId(tileId) == COMP_EXPANDABLE_ROW_BASE_ID

/**
 * Returns true if [tileId] refers to any instance of the Randomizer / RNG complication.
 */
fun isRandomizerComplicationId(tileId: String?): Boolean =
    complicationBaseId(tileId) == COMP_RANDOMIZER_BASE_ID

/**
 * Returns true if [tileId] refers to any instance of the Notification Radar / Counter complication.
 */
fun isNotificationRadarComplicationId(tileId: String?): Boolean =
    complicationBaseId(tileId) == COMP_NOTIFICATION_RADAR_BASE_ID

/**
 * Returns true if [tileId] refers to any instance of the Tilt Fluid Pill complication.
 */
fun isTiltFluidComplicationId(tileId: String?): Boolean =
    complicationBaseId(tileId) == COMP_TILT_FLUID_BASE_ID

/**
 * Generates a unique, deterministic instance ID for [baseId] that does not collide with [existingIds].
 * Example: "comp_countdown" + {"comp_countdown", "comp_countdown__inst_1"} -> "comp_countdown__inst_2".
 */
fun nextComplicationInstanceId(baseId: String, existingIds: Collection<String>): String {
    val canonicalBase = complicationBaseId(baseId)
    val existingSet = existingIds.toSet()
    var index = 1
    while (true) {
        val candidate = "$canonicalBase$COMP_INSTANCE_DELIMITER$index"
        if (candidate !in existingSet) return candidate
        index++
    }
}

/**
 * Visual layout styles for the 4-Slot Tile Grid (2x2) complication.
 */
enum class TileGridComplicationStyle(
    val id: String,
    val label: String,
    val description: String
) {
    SPLIT_QUADRANTS(
        id = "split_quadrants",
        label = "Split Quadrants",
        description = "4 joined quadrant tiles filling the 2×2 square"
    ),
    SQUARED_SLOTS_CIRCLE(
        id = "squared_slots_circle",
        label = "Squared Slots",
        description = "Square container with 4 squared slots, circular tile icon, and bottom label"
    );

    companion object {
        fun fromId(id: String?): TileGridComplicationStyle =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: SPLIT_QUADRANTS
    }
}

/**
 * Configuration for a single 4-Slot Tile Grid (2x2 split square) complication instance.
 */
@Immutable
data class TileGridComplicationConfig(
    val activeSlotCount: Int = MAX_SLOTS,
    val slotTileIds: List<String?> = List(MAX_SLOTS) { null },
    val style: TileGridComplicationStyle = TileGridComplicationStyle.SPLIT_QUADRANTS
) {
    val normalizedSlotCount: Int
        get() = activeSlotCount.coerceIn(MIN_SLOTS, MAX_SLOTS)

    val normalizedSlots: List<String?>
        get() = List(MAX_SLOTS) { index ->
            slotTileIds.getOrNull(index)?.takeIf { it.isNotBlank() }
        }

    val assignedActiveCount: Int
        get() = normalizedSlots.take(normalizedSlotCount).count { it != null }

    fun slotTileIdAt(index: Int): String? {
        if (index !in 0 until normalizedSlotCount) return null
        return normalizedSlots[index]
    }

    fun withSlotCount(count: Int): TileGridComplicationConfig =
        copy(
            activeSlotCount = count.coerceIn(MIN_SLOTS, MAX_SLOTS),
            slotTileIds = normalizedSlots
        )

    fun withSlotTile(index: Int, tileId: String?): TileGridComplicationConfig {
        if (index !in 0 until MAX_SLOTS) return this
        val next = normalizedSlots.toMutableList()
        next[index] = tileId?.takeIf { it.isNotBlank() }
        return copy(
            activeSlotCount = normalizedSlotCount,
            slotTileIds = next
        )
    }

    fun withStyle(nextStyle: TileGridComplicationStyle): TileGridComplicationConfig =
        copy(
            activeSlotCount = normalizedSlotCount,
            slotTileIds = normalizedSlots,
            style = nextStyle
        )

    companion object {
        const val MIN_SLOTS = 1
        const val MAX_SLOTS = 4
    }
}

/**
 * Layout modes for the Complication Grid container.
 */
enum class ComplicationGridLayoutMode(
    val id: String,
    val label: String,
    val description: String
) {
    GRID(
        id = "grid",
        label = "Grid",
        description = "Balanced 2×2 grid that dynamically reflows active complications"
    ),
    SPLIT_QUADRANTS(
        id = "split_quadrants",
        label = "Split Quadrants",
        description = "Joined quadrant tiles matching exact QS tile theming and corner radii"
    ),
    LIST(
        id = "list",
        label = "List",
        description = "Clean vertical stack (or horizontal row on wide tiles) with dividers or cards"
    );

    companion object {
        fun fromId(id: String?): ComplicationGridLayoutMode =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: GRID
    }
}

/**
 * Represents an enabled, assigned slot inside a [ComplicationGridConfig] after dynamic reflow.
 */
@Immutable
data class ComplicationGridActiveSlot(
    val slotIndex: Int,
    val complicationId: String
)

/**
 * Per-instance configuration for a Complication Grid container holding up to 4 nested complications.
 *
 * Enforces infinite-nesting prevention (rejects [COMP_GRID_BASE_ID] and any of its instances)
 * and dynamically reflows remaining active complications whenever a slot is disabled or removed.
 */
@Immutable
data class ComplicationGridConfig(
    val slotComplicationIds: List<String?> = List(MAX_SLOTS) { null },
    val slotEnabled: List<Boolean> = List(MAX_SLOTS) { true },
    val layoutMode: ComplicationGridLayoutMode = ComplicationGridLayoutMode.GRID,
    val spacingDp: Int = DEFAULT_SPACING_DP,
    val showBackgroundCard: Boolean = true,
    val showListDividers: Boolean = true
) {
    val normalizedSlots: List<String?>
        get() = List(MAX_SLOTS) { index ->
            slotComplicationIds.getOrNull(index)
                ?.takeIf { it.isNotBlank() && !isComplicationGridComplicationId(it) }
        }

    val normalizedSlotEnabled: List<Boolean>
        get() = List(MAX_SLOTS) { index ->
            slotEnabled.getOrNull(index) ?: true
        }

    val normalizedSpacingDp: Int
        get() = spacingDp.coerceIn(MIN_SPACING_DP, MAX_SPACING_DP)

    val enabledSlotCount: Int
        get() = normalizedSlotEnabled.count { it }

    /**
     * Ordered list of enabled, assigned nested complications used for dynamic reflow rendering.
     * Any disabled or unassigned slot is omitted so remaining complications fill the container
     * cleanly with zero dead gaps.
     */
    val reflowedActiveSlots: List<ComplicationGridActiveSlot>
        get() {
            val slots = normalizedSlots
            val enabled = normalizedSlotEnabled
            return buildList {
                for (i in 0 until MAX_SLOTS) {
                    val id = slots[i]
                    if (enabled[i] && id != null) {
                        add(ComplicationGridActiveSlot(slotIndex = i, complicationId = id))
                    }
                }
            }
        }

    val assignedActiveCount: Int
        get() = reflowedActiveSlots.size

    fun slotComplicationIdAt(index: Int): String? {
        if (index !in 0 until MAX_SLOTS) return null
        return normalizedSlots[index]
    }

    fun isSlotEnabledAt(index: Int): Boolean {
        if (index !in 0 until MAX_SLOTS) return false
        return normalizedSlotEnabled[index]
    }

    fun withSlotComplication(index: Int, complicationId: String?): ComplicationGridConfig {
        if (index !in 0 until MAX_SLOTS) return this
        val cleanId = complicationId?.trim()?.takeIf { it.isNotBlank() }
        if (cleanId != null && isComplicationGridComplicationId(cleanId)) return this
        val nextSlots = normalizedSlots.toMutableList()
        nextSlots[index] = cleanId
        val nextEnabled = normalizedSlotEnabled.toMutableList()
        if (cleanId != null) {
            nextEnabled[index] = true
        }
        return copy(
            slotComplicationIds = nextSlots,
            slotEnabled = nextEnabled,
            spacingDp = normalizedSpacingDp
        )
    }

    fun withSlotEnabled(index: Int, enabled: Boolean): ComplicationGridConfig {
        if (index !in 0 until MAX_SLOTS) return this
        val nextEnabled = normalizedSlotEnabled.toMutableList()
        nextEnabled[index] = enabled
        return copy(
            slotComplicationIds = normalizedSlots,
            slotEnabled = nextEnabled,
            spacingDp = normalizedSpacingDp
        )
    }

    fun withLayoutMode(mode: ComplicationGridLayoutMode): ComplicationGridConfig =
        copy(
            slotComplicationIds = normalizedSlots,
            slotEnabled = normalizedSlotEnabled,
            layoutMode = mode,
            spacingDp = normalizedSpacingDp
        )

    fun withSpacingDp(dp: Int): ComplicationGridConfig =
        copy(
            slotComplicationIds = normalizedSlots,
            slotEnabled = normalizedSlotEnabled,
            spacingDp = dp.coerceIn(MIN_SPACING_DP, MAX_SPACING_DP)
        )

    fun withShowBackgroundCard(show: Boolean): ComplicationGridConfig =
        copy(
            slotComplicationIds = normalizedSlots,
            slotEnabled = normalizedSlotEnabled,
            spacingDp = normalizedSpacingDp,
            showBackgroundCard = show
        )

    fun withShowListDividers(show: Boolean): ComplicationGridConfig =
        copy(
            slotComplicationIds = normalizedSlots,
            slotEnabled = normalizedSlotEnabled,
            spacingDp = normalizedSpacingDp,
            showListDividers = show
        )

    companion object {
        const val MAX_SLOTS = 4
        const val MIN_SPACING_DP = 0
        const val MAX_SPACING_DP = 12
        const val DEFAULT_SPACING_DP = 4
    }
}

/**
 * Per-instance state for a Quick Notes complication.
 */
@Immutable
data class NotesComplicationConfig(
    val title: String = "Quick Note",
    val body: String = "",
    val updatedAtMs: Long = 0L
) {
    val resolvedTitle: String get() = title.trim().ifBlank { "Quick Note" }
    val previewLine: String
        get() = body.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?: "Tap to write a note"
    val compactSubline: String
        get() = if (body.isBlank()) "Empty" else previewLine.take(14)
    val hasContent: Boolean get() = body.isNotBlank()
}

/**
 * Single toggleable item inside a Checklist / Daily Tasks complication instance.
 */
@Immutable
data class ChecklistItem(
    val id: String,
    val text: String,
    val isChecked: Boolean = false
)

/**
 * Per-instance state for a Checklist / Daily Tasks complication.
 */
@Immutable
data class ChecklistComplicationConfig(
    val title: String = "Daily Tasks",
    val items: List<ChecklistItem> = emptyList()
) {
    val resolvedTitle: String get() = title.trim().ifBlank { "Daily Tasks" }
    val totalCount: Int get() = items.size
    val completedCount: Int get() = items.count { it.isChecked }
    val progress: Float
        get() = if (items.isEmpty()) 0f else (completedCount.toFloat() / items.size.toFloat()).coerceIn(0f, 1f)
    val isAllDone: Boolean get() = items.isNotEmpty() && completedCount == items.size
    val compactSubline: String
        get() = if (items.isEmpty()) "0 tasks" else "$completedCount/$totalCount"
}

/**
 * Single launchable app shortcut configured inside an App Launcher complication instance.
 */
@Immutable
data class AppLauncherShortcut(
    val packageName: String,
    val label: String,
    val activityClassName: String? = null
)

/**
 * Per-instance state for an App Launcher complication (up to 4 configurable app shortcuts).
 */
@Immutable
data class AppLauncherComplicationConfig(
    val title: String = "App Launcher",
    val apps: List<AppLauncherShortcut> = emptyList(),
    val style: TileGridComplicationStyle = TileGridComplicationStyle.SPLIT_QUADRANTS
) {
    val resolvedTitle: String get() = title.trim().ifBlank { "App Launcher" }
    val normalizedApps: List<AppLauncherShortcut>
        get() = apps.filter { it.packageName.isNotBlank() }.take(MAX_APPS)
    val compactSubline: String
        get() = when (val n = normalizedApps.size) {
            0 -> "Tap to set"
            1 -> normalizedApps.first().label.take(12)
            else -> "$n apps"
        }

    fun withStyle(nextStyle: TileGridComplicationStyle): AppLauncherComplicationConfig =
        copy(style = nextStyle)

    companion object {
        const val MAX_APPS = 4
    }
}

/**
 * Per-instance state for a Repetition Counter / Habit Tracker complication.
 */
@Immutable
data class HabitCounterComplicationConfig(
    val title: String = "Habit Counter",
    val count: Int = 0,
    val step: Int = 1,
    val unit: String = ""
) {
    val resolvedTitle: String get() = title.trim().ifBlank { "Habit Counter" }
    val safeCount: Int get() = count.coerceAtLeast(0)
    val safeStep: Int get() = step.coerceIn(1, 1000)
    val formattedValue: String
        get() = if (unit.isBlank()) "$safeCount" else "$safeCount ${unit.trim()}"
    val compactSubline: String get() = formattedValue
}

/**
 * Per-instance state for a Progress Bar / Goal complication.
 */
@Immutable
data class GoalProgressComplicationConfig(
    val title: String = "Goal",
    val current: Int = 0,
    val target: Int = 10,
    val step: Int = 1,
    val unit: String = ""
) {
    val resolvedTitle: String get() = title.trim().ifBlank { "Goal" }
    val safeTarget: Int get() = target.coerceAtLeast(1)
    val safeCurrent: Int get() = current.coerceAtLeast(0)
    val safeStep: Int get() = step.coerceIn(1, 10_000)
    val progress: Float get() = (safeCurrent.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val percent: Int get() = (progress * 100f).toInt().coerceIn(0, 100)
    val isCompleted: Boolean get() = safeCurrent >= safeTarget
    val formattedRatio: String
        get() = if (unit.isBlank()) "$safeCurrent/$safeTarget" else "$safeCurrent/$safeTarget ${unit.trim()}"
    val compactSubline: String get() = "$safeCurrent/$safeTarget"
}

/**
 * Scale mode for the Image / Photo multi-instance complication.
 */
enum class PhotoComplicationScaleType(
    val id: String,
    val label: String
) {
    CROP("crop", "Crop"),
    FIT("fit", "Fit");

    companion object {
        fun fromId(id: String?): PhotoComplicationScaleType =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: CROP
    }
}

/**
 * Shape / corner rounding mode for the Image / Photo multi-instance complication.
 */
enum class PhotoComplicationShape(
    val id: String,
    val label: String
) {
    GRID("grid", "Follow Grid"),
    PILL_CIRCLE("pill_circle", "Pill / Circle"),
    SHARP("sharp", "Sharp");

    companion object {
        fun fromId(id: String?): PhotoComplicationShape =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: GRID
    }
}

/**
 * Per-instance state for an Image / Photo multi-complication.
 */
@Immutable
data class PhotoComplicationConfig(
    val imagePath: String? = null,
    val scaleType: PhotoComplicationScaleType = PhotoComplicationScaleType.CROP,
    val shape: PhotoComplicationShape = PhotoComplicationShape.GRID,
    val tintOverlayAlpha: Float = 0f,
    val showBorderOverlay: Boolean = false,
    val imageVersion: Long = 0L
) {
    val hasImage: Boolean get() = !imagePath.isNullOrBlank()
    val safeTintAlpha: Float get() = tintOverlayAlpha.coerceIn(0f, MAX_TINT_ALPHA)
    val compactSubline: String
        get() = if (hasImage) scaleType.label else "Tap to pick"

    companion object {
        const val MAX_TINT_ALPHA = 0.60f
    }
}

/**
 * Clean, modern bundled Google Fonts available for the Text / Name multi-complication.
 * Contains exclusively UI-friendly sans-serif, geometric, condensed, and monospace fonts.
 */
enum class BundledComplicationFont(
    val id: String,
    val label: String,
    val subtitle: String
) {
    DEFAULT("default", "Default", "System UI"),
    INTER("inter", "Inter", "Neutral sans"),
    PLUS_JAKARTA_SANS("plus_jakarta_sans", "Plus Jakarta Sans", "Modern geometric"),
    DM_SANS("dm_sans", "DM Sans", "Minimal UI sans"),
    OUTFIT("outfit", "Outfit", "Soft geometric"),
    SPACE_GROTESK("space_grotesk", "Space Grotesk", "Technical sans"),
    MANROPE("manrope", "Manrope", "Clean rounded sans"),
    ROBOTO("roboto", "Roboto", "Classic Android"),
    JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono", "Clean monospace"),
    IBM_PLEX_MONO("ibm_plex_mono", "IBM Plex Mono", "Neutral monospace"),
    BARLOW_CONDENSED("barlow_condensed", "Barlow Condensed", "Clean condensed");

    companion object {
        const val CUSTOM_FONT_ID = "custom"

        fun fromId(id: String?): BundledComplicationFont =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: DEFAULT
    }
}

/**
 * Font weight choices for the Text / Name multi-complication.
 */
enum class TextComplicationWeight(
    val id: String,
    val label: String,
    val numericWeight: Int
) {
    NORMAL("normal", "Normal", 400),
    MEDIUM("medium", "Medium", 500),
    BOLD("bold", "Bold", 700);

    companion object {
        fun fromId(id: String?): TextComplicationWeight =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: BOLD
    }
}

/**
 * Text alignment choices for the Text / Name multi-complication.
 */
enum class TextComplicationAlignment(
    val id: String,
    val label: String
) {
    START("start", "Start"),
    CENTER("center", "Center"),
    END("end", "End");

    companion object {
        fun fromId(id: String?): TextComplicationAlignment =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: CENTER
    }
}

/**
 * Text color modes for the Text / Name multi-complication.
 */
enum class TextComplicationColorMode(
    val id: String,
    val label: String
) {
    DEFAULT_TEXT("default_text", "Theme"),
    MONET_ACCENT("monet_accent", "Monet"),
    CUSTOM("custom", "Custom");

    companion object {
        fun fromId(id: String?): TextComplicationColorMode =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: DEFAULT_TEXT
    }
}

/**
 * Background card styles for the Text / Name multi-complication.
 */
enum class TextComplicationBackgroundMode(
    val id: String,
    val label: String
) {
    SOLID("solid", "Solid"),
    TRANSLUCENT("translucent", "Translucent"),
    TRANSPARENT("transparent", "None");

    companion object {
        fun fromId(id: String?): TextComplicationBackgroundMode =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: SOLID
    }
}

/**
 * Per-instance state for a Text / Name multi-complication (including optional Combined Badge mode
 * pairing a circular avatar image with styled text).
 */
@Immutable
data class TextNameComplicationConfig(
    val text: String = DEFAULT_TEXT,
    val fontId: String = BundledComplicationFont.DEFAULT.id,
    val customFontPath: String? = null,
    val customFontName: String? = null,
    val fontWeight: TextComplicationWeight = TextComplicationWeight.BOLD,
    val fontSizeSp: Int = DEFAULT_FONT_SIZE_SP,
    val alignment: TextComplicationAlignment = TextComplicationAlignment.CENTER,
    val colorMode: TextComplicationColorMode = TextComplicationColorMode.DEFAULT_TEXT,
    val customColorArgb: Int = DEFAULT_CUSTOM_COLOR_ARGB,
    val backgroundMode: TextComplicationBackgroundMode = TextComplicationBackgroundMode.SOLID,
    val badgeModeEnabled: Boolean = false,
    val badgeImagePath: String? = null,
    val badgeImageVersion: Long = 0L
) {
    val resolvedText: String get() = text.trim().ifBlank { DEFAULT_TEXT }
    val safeFontSizeSp: Int get() = fontSizeSp.coerceIn(MIN_FONT_SIZE_SP, MAX_FONT_SIZE_SP)
    val usingCustomFont: Boolean
        get() = fontId == BundledComplicationFont.CUSTOM_FONT_ID && !customFontPath.isNullOrBlank()
    val hasBadgeImage: Boolean get() = !badgeImagePath.isNullOrBlank()
    val activeFontDisplayName: String
        get() = if (usingCustomFont) {
            customFontName?.takeIf { it.isNotBlank() } ?: "Custom Font"
        } else {
            BundledComplicationFont.fromId(fontId).label
        }
    val compactSubline: String
        get() = if (badgeModeEnabled) "Badge • $activeFontDisplayName" else activeFontDisplayName

    companion object {
        const val DEFAULT_TEXT = "Your Name"
        const val MIN_FONT_SIZE_SP = 10
        const val MAX_FONT_SIZE_SP = 40
        const val DEFAULT_FONT_SIZE_SP = 18
        const val DEFAULT_CUSTOM_COLOR_ARGB: Int = 0xFF6750A4.toInt()
    }
}

/**
 * Clean Material 3 icon choices for each Clipboard Snippet / Quick Copy complication instance.
 */
enum class ClipboardSnippetIcon(
    val id: String,
    val label: String
) {
    CLIPBOARD("clipboard", "Copy"),
    EMAIL("email", "Email"),
    LOCATION("location", "Address"),
    TAG("tag", "Code"),
    CHAT("chat", "Reply"),
    KEY("key", "Key"),
    LINK("link", "Link"),
    PHONE("phone", "Phone"),
    STAR("star", "Favorite"),
    PERSON("person", "Contact");

    companion object {
        fun fromId(id: String?): ClipboardSnippetIcon =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: CLIPBOARD
    }
}

/**
 * Saved clipboard text entry recorded by the Clipboard basic complication.
 */
@Immutable
data class ClipboardHistoryEntry(
    val id: String,
    val text: String,
    val copiedAtMs: Long,
    val isPinned: Boolean = false,
    val isSensitive: Boolean = false
) {
    val previewLine: String
        get() = text.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: text.trim()

    companion object {
        const val MAX_HISTORY_ITEMS = 30
        const val MAX_ENTRY_LENGTH = 2000
    }
}

/**
 * Configuration for the Clipboard complication.
 */
@Immutable
data class ClipboardSnippetComplicationConfig(
    val title: String = DEFAULT_TITLE,
    val snippetText: String = "",
    val maskPreview: Boolean = false,
    val iconId: String = ClipboardSnippetIcon.CLIPBOARD.id,
    val customAccentColorArgb: Int? = null,
    val showToastOnCopy: Boolean = true
) {
    val resolvedTitle: String
        get() = title.trim().ifEmpty { DEFAULT_TITLE }

    val hasSnippet: Boolean
        get() = snippetText.isNotEmpty()

    val resolvedIcon: ClipboardSnippetIcon
        get() = ClipboardSnippetIcon.fromId(iconId)

    val previewLine: String
        get() = when {
            snippetText.isBlank() -> "Empty"
            maskPreview -> "••••••••"
            else -> snippetText.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: snippetText.trim()
        }

    val compactSubline: String
        get() = when {
            snippetText.isBlank() -> "Empty"
            maskPreview -> "Hidden"
            else -> previewLine.take(18)
        }

    companion object {
        const val DEFAULT_TITLE = "Clipboard"
        const val MAX_TITLE_LENGTH = 36
        const val MAX_SNIPPET_LENGTH = 2000
    }
}

/**
 * Expanded drawer layout mode for an Expandable Row / Hidden Folder container.
 */
enum class ExpandableRowLayoutMode(
    val id: String,
    val label: String,
    val description: String
) {
    ROW("row", "Row", "Single horizontal row of nested items"),
    GRID("grid", "Grid", "Multi-row grid of nested items");

    companion object {
        fun fromId(id: String?): ExpandableRowLayoutMode =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: GRID
    }
}

/**
 * Header toggle icon options for an Expandable Row / Hidden Folder container.
 */
enum class ExpandableRowHeaderIcon(
    val id: String,
    val label: String
) {
    MORE_HORIZ("more_horiz", "More"),
    APPS("apps", "Apps"),
    FOLDER("folder", "Folder"),
    TUNE("tune", "Tools"),
    WIDGETS("widgets", "Widgets"),
    STAR("star", "Favorites");

    companion object {
        fun fromId(id: String?): ExpandableRowHeaderIcon =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: MORE_HORIZ
    }
}

/**
 * Size category for per-span collapsed Folder tile layout styles.
 */
enum class FolderSpanCategory(
    val id: String,
    val chipLabel: String,
    val badgeLabel: String,
    val previewColSpan: Int,
    val previewRowSpan: Int
) {
    COMPACT("compact", "1×1", "Compact", 1, 1),
    WIDE("wide", "Wide", "Wide", 2, 1),
    VERTICAL("vertical", "1×2", "Vertical", 1, 2),
    LARGE("large", "2×2", "Large", 2, 2);

    companion object {
        fun fromId(id: String?): FolderSpanCategory? =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) }

        fun fromSpan(colSpan: Int, rowSpan: Int): FolderSpanCategory {
            val c = colSpan.coerceAtLeast(1)
            val r = rowSpan.coerceAtLeast(1)
            return when {
                c >= 2 && r >= 2 -> LARGE
                c >= 2 && r == 1 -> WIDE
                c == 1 && r >= 2 -> VERTICAL
                else -> COMPACT
            }
        }
    }
}

/**
 * Responsive collapsed layout styles for an Expandable Folder tile, keyed per [FolderSpanCategory].
 */
enum class FolderCollapsedStyle(
    val id: String,
    val span: FolderSpanCategory,
    val label: String,
    val description: String,
    val hidesExternalLabel: Boolean = false
) {
    // 1x1 (Compact)
    COMPACT_MINI_GRID_2X2(
        id = "compact_mini_grid_2x2",
        span = FolderSpanCategory.COMPACT,
        label = "2x2 Mini Grid",
        description = "Tight 2×2 mini-icon preview cluster inside the tile"
    ),
    COMPACT_MINI_GRID_ARROW(
        id = "compact_mini_grid_arrow",
        span = FolderSpanCategory.COMPACT,
        label = "2x2 + Corner Arrow",
        description = "2×2 mini grid with a subtle bottom-right chevron"
    ),
    COMPACT_FOLDER_ICON(
        id = "compact_folder_icon",
        span = FolderSpanCategory.COMPACT,
        label = "Folder Icon",
        description = "Single clean folder glyph centered inside the tile"
    ),

    // Horizontal / Wide (2x1, 3x1, 4x1)
    WIDE_PREVIEW_TITLE_ARROW(
        id = "wide_preview_title_arrow",
        span = FolderSpanCategory.WIDE,
        label = "Preview + Title + Arrow",
        description = "Mini preview icons on left, title & count, chevron on right",
        hidesExternalLabel = true
    ),
    WIDE_TITLE_ARROW(
        id = "wide_title_arrow",
        span = FolderSpanCategory.WIDE,
        label = "Title + Arrow",
        description = "Clean text-only pill with title & count and chevron",
        hidesExternalLabel = true
    ),
    WIDE_ICON_STRIP_ARROW(
        id = "wide_icon_strip_arrow",
        span = FolderSpanCategory.WIDE,
        label = "Icon Strip + Arrow",
        description = "Horizontal row of up to 4 mini icons with chevron on right",
        hidesExternalLabel = false
    ),

    // Vertical (1x2, 1x3+)
    VERTICAL_STACKED_ICONS_ARROW(
        id = "vertical_stacked_icons_arrow",
        span = FolderSpanCategory.VERTICAL,
        label = "Stacked Icons + Arrow",
        description = "Vertical stack of mini icons with centered bottom chevron"
    ),
    VERTICAL_GRID_2X2_ARROW(
        id = "vertical_grid_2x2_arrow",
        span = FolderSpanCategory.VERTICAL,
        label = "2x2 Grid + Arrow",
        description = "2×2 mini-icon cluster above with expand chevron below"
    ),
    VERTICAL_GRID_2X2_TITLE(
        id = "vertical_grid_2x2_title",
        span = FolderSpanCategory.VERTICAL,
        label = "2x2 Grid + Title",
        description = "2×2 mini-icon cluster with compact folder title below",
        hidesExternalLabel = true
    ),

    // 2x2+ (Large) - all based on Preview Only (clean icon preview grids with external label & subtitle)
    LARGE_PREVIEW_ONLY(
        id = "large_preview_only",
        span = FolderSpanCategory.LARGE,
        label = "Preview Only",
        description = "Auto 2×2 or 3×3 clean circular preview grid",
        hidesExternalLabel = false
    ),
    LARGE_PREVIEW_2X2(
        id = "large_preview_2x2",
        span = FolderSpanCategory.LARGE,
        label = "2×2 Preview",
        description = "Clean 2×2 large circular preview tiles",
        hidesExternalLabel = false
    ),
    LARGE_PREVIEW_3X3(
        id = "large_preview_3x3",
        span = FolderSpanCategory.LARGE,
        label = "3×3 Preview",
        description = "Dense 3×3 mini circular preview grid",
        hidesExternalLabel = false
    ),
    LARGE_PREVIEW_SQUIRCLE(
        id = "large_preview_squircle",
        span = FolderSpanCategory.LARGE,
        label = "Rounded Tiles",
        description = "Soft rounded-square mini preview badges",
        hidesExternalLabel = false
    ),
    LARGE_PREVIEW_SPOTLIGHT(
        id = "large_preview_spotlight",
        span = FolderSpanCategory.LARGE,
        label = "Spotlight + 4",
        description = "Hero first tile paired with a 2×2 cluster",
        hidesExternalLabel = false
    ),
    LARGE_PREVIEW_PILL_STACK(
        id = "large_preview_pill_stack",
        span = FolderSpanCategory.LARGE,
        label = "Pill Stack",
        description = "Two wide capsule tiles over 3 circular icons",
        hidesExternalLabel = false
    );

    companion object {
        fun defaultForSpan(span: FolderSpanCategory): FolderCollapsedStyle = when (span) {
            FolderSpanCategory.COMPACT -> COMPACT_MINI_GRID_2X2
            FolderSpanCategory.WIDE -> WIDE_ICON_STRIP_ARROW
            FolderSpanCategory.VERTICAL -> VERTICAL_STACKED_ICONS_ARROW
            FolderSpanCategory.LARGE -> LARGE_PREVIEW_ONLY
        }

        fun stylesForSpan(span: FolderSpanCategory): List<FolderCollapsedStyle> =
            entries.filter { it.span == span }

        fun fromIdForSpan(id: String?, span: FolderSpanCategory): FolderCollapsedStyle {
            val trimmed = id?.trim()
            if (span == FolderSpanCategory.LARGE) {
                when {
                    trimmed.equals("large_grid_2x2_footer", ignoreCase = true) -> return LARGE_PREVIEW_ONLY
                    trimmed.equals("large_grid_3x3_footer", ignoreCase = true) -> return LARGE_PREVIEW_3X3
                }
            }
            return entries.firstOrNull { it.span == span && it.id.equals(trimmed, ignoreCase = true) }
                ?: defaultForSpan(span)
        }
    }
}

/**
 * Per-instance configuration for an Expandable Row / Hidden Folder multi-complication.
 *
 * Strictly rejects any [COMP_EXPANDABLE_ROW_BASE_ID] (base or instance) in [sanitizedItemIds]
 * to prevent infinite container nesting.
 */
@Immutable
data class ExpandableRowComplicationConfig(
    val label: String = DEFAULT_LABEL,
    val itemTileIds: List<String> = emptyList(),
    val layoutMode: ExpandableRowLayoutMode = ExpandableRowLayoutMode.GRID,
    val gridColumns: Int = DEFAULT_GRID_COLUMNS,
    val autoCollapseOnClose: Boolean = true,
    val headerIconId: String = ExpandableRowHeaderIcon.MORE_HORIZ.id,
    val stylesBySpan: Map<FolderSpanCategory, String> = emptyMap(),
    val showExpandChevron: Boolean = true,
    val showItemCountSubtitle: Boolean = true
) {
    val resolvedLabel: String
        get() = label.trim().ifEmpty { DEFAULT_LABEL }

    val resolvedHeaderIcon: ExpandableRowHeaderIcon
        get() = ExpandableRowHeaderIcon.fromId(headerIconId)

    val safeGridColumns: Int
        get() = gridColumns.coerceIn(MIN_GRID_COLUMNS, MAX_GRID_COLUMNS)

    val sanitizedItemIds: List<String>
        get() = itemTileIds
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !isExpandableRowComplicationId(it) }
            .distinct()
            .take(MAX_ITEMS)
            .toList()

    val itemCount: Int
        get() = sanitizedItemIds.size

    val compactSubline: String
        get() = when (itemCount) {
            0 -> "Empty"
            1 -> "1 item"
            else -> "$itemCount items"
        }

    fun styleForSpan(span: FolderSpanCategory): FolderCollapsedStyle =
        FolderCollapsedStyle.fromIdForSpan(stylesBySpan[span], span)

    fun styleForGridSpan(colSpan: Int, rowSpan: Int): FolderCollapsedStyle =
        styleForSpan(FolderSpanCategory.fromSpan(colSpan, rowSpan))

    fun withStyleForSpan(span: FolderSpanCategory, style: FolderCollapsedStyle): ExpandableRowComplicationConfig {
        val next = stylesBySpan.toMutableMap()
        next[span] = style.id
        return copy(stylesBySpan = next)
    }

    fun computeRowCount(): Int {
        val count = itemCount
        if (count == 0) return 1
        return when (layoutMode) {
            ExpandableRowLayoutMode.ROW -> 1
            ExpandableRowLayoutMode.GRID -> {
                val cols = safeGridColumns
                ((count + cols - 1) / cols).coerceAtLeast(1)
            }
        }
    }

    fun computeDrawerContentHeightDp(isQqsCompact: Boolean = false): Float {
        if (itemCount == 0) return if (isQqsCompact) 58f else 66f
        val rows = computeRowCount()
        val itemRowHeight = if (isQqsCompact) 56f else 64f
        val verticalPadding = 16f
        val interRowGap = 4f
        return verticalPadding + (rows * itemRowHeight) + ((rows - 1).coerceAtLeast(0) * interRowGap)
    }

    companion object {
        const val DEFAULT_LABEL = "More"
        const val MAX_LABEL_LENGTH = 28
        const val MAX_ITEMS = 12
        const val MIN_GRID_COLUMNS = 2
        const val MAX_GRID_COLUMNS = 4
        const val DEFAULT_GRID_COLUMNS = 4
        const val HEADER_DRAWER_GAP_DP = 4f
    }
}

