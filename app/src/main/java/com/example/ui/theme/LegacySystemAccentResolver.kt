package com.example.ui.theme

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.view.ContextThemeWrapper
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import org.json.JSONObject

/**
 * Resolves and builds Material 3 ColorSchemes from the Android 9, 10, and 11
 * "Styles & Wallpapers" system accent color (RRO framework accent overlays &
 * `theme_customization_overlay_packages` setting).
 */
object LegacySystemAccentResolver {

    const val SETTING_THEME_CUSTOMIZATION_OVERLAY_PACKAGES = "theme_customization_overlay_packages"
    private const val KEY_ACCENT_COLOR = "android.theme.customization.accent_color"
    private const val KEY_SYSTEM_PALETTE = "android.theme.customization.system_palette"

    private data class AccentPair(val lightArgb: Int, val darkArgb: Int)

    /**
     * Authentic AOSP / Pixel Android 10 & 11 "Styles & Wallpapers" accent palette pairs
     * (from AOSP packages/overlays/AccentColor*Overlay/res/values/colors.xml).
     */
    private val AOSP_OVERLAY_ACCENTS: Map<String, AccentPair> = mapOf(
        "default" to AccentPair(lightArgb = 0xFF1A73E8.toInt(), darkArgb = 0xFF8AB4F8.toInt()),
        "blue" to AccentPair(lightArgb = 0xFF1A73E8.toInt(), darkArgb = 0xFF8AB4F8.toInt()),
        "cinnamon" to AccentPair(lightArgb = 0xFFAF6050.toInt(), darkArgb = 0xFFC3A6A2.toInt()),
        "black" to AccentPair(lightArgb = 0xFF202124.toInt(), darkArgb = 0xFFE8EAED.toInt()),
        "green" to AccentPair(lightArgb = 0xFF1E8E3E.toInt(), darkArgb = 0xFF81C995.toInt()),
        "ocean" to AccentPair(lightArgb = 0xFF0C80A7.toInt(), darkArgb = 0xFF28BDD7.toInt()),
        "space" to AccentPair(lightArgb = 0xFF47618A.toInt(), darkArgb = 0xFF99ACCC.toInt()),
        "orchid" to AccentPair(lightArgb = 0xFFC42CC9.toInt(), darkArgb = 0xFFE68AE8.toInt()),
        "purple" to AccentPair(lightArgb = 0xFF725AFF.toInt(), darkArgb = 0xFFB5A9FC.toInt()),
        "amethyst" to AccentPair(lightArgb = 0xFFA03EFF.toInt(), darkArgb = 0xFFBD78FF.toInt()),
        "aquamarine" to AccentPair(lightArgb = 0xFF23847D.toInt(), darkArgb = 0xFF1AFFCB.toInt()),
        "carbon" to AccentPair(lightArgb = 0xFF434E58.toInt(), darkArgb = 0xFFB0BEC5.toInt()),
        "palette" to AccentPair(lightArgb = 0xFFC01668.toInt(), darkArgb = 0xFFF56099.toInt()),
        "sand" to AccentPair(lightArgb = 0xFF795548.toInt(), darkArgb = 0xFFD7CCC8.toInt()),
        "tangerine" to AccentPair(lightArgb = 0xFFC85125.toInt(), darkArgb = 0xFFFF8A65.toInt())
    )

    /**
     * Returns true ONLY on Android 11 (API 30) and lower. Hidden on Android 12+ (API 31+)
     * where native Material You (Monet) dynamic colors are used.
     */
    fun isLegacySystemAccentSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean {
        return sdkInt <= Build.VERSION_CODES.R
    }

    /**
     * Resolves the active system accent color (opaque ARGB) from Android 9/10/11
     * "Styles & Wallpapers" Secure Settings overlay metadata and RRO framework resources.
     *
     * Priority:
     * 1. Explicit non-default accent from `theme_customization_overlay_packages` (updates instantly
     *    when the user switches accent in Android 10/11 Styles & Wallpapers, even before a process restart).
     * 2. Live framework RRO accent (`accent_device_default_dark` / `accent_device_default_light` /
     *    `Theme_DeviceDefault` `colorAccent`), covering Android 9 Pie, default accents, and OEM overlays.
     * 3. Default overlay setting color fallback if framework lookup fails.
     */
    fun resolveLegacySystemAccentArgb(
        context: Context,
        isDark: Boolean
    ): Int? {
        val overlayJson = runCatching {
            Settings.Secure.getString(context.contentResolver, SETTING_THEME_CUSTOMIZATION_OVERLAY_PACKAGES)
        }.getOrNull()
        val overlaySettingColor = resolveAccentFromOverlayJson(overlayJson, isDark)
        if (overlaySettingColor != null && !isDefaultOverlayJson(overlayJson)) {
            return ensureOpaque(overlaySettingColor)
        }

        val frameworkColor = resolveFrameworkAccentArgb(context, isDark)
        if (frameworkColor != null) {
            return ensureOpaque(frameworkColor)
        }

        return overlaySettingColor?.let { ensureOpaque(it) }
    }

    /**
     * Reads the live Android framework RRO accent color for Android 9, 10, and 11.
     */
    internal fun resolveFrameworkAccentArgb(context: Context, isDark: Boolean): Int? {
        val resourceNames = if (isDark) {
            listOf(
                "accent_device_default_dark",
                "accent_device_default",
                "accent_material_dark"
            )
        } else {
            listOf(
                "accent_device_default_light",
                "accent_device_default",
                "accent_material_light"
            )
        }

        for (name in resourceNames) {
            val resolved = runCatching {
                val resId = context.resources.getIdentifier(name, "color", "android")
                if (resId != 0) ContextCompat.getColor(context, resId) else 0
            }.getOrDefault(0)
            if (resolved != 0 && android.graphics.Color.alpha(resolved) > 0) {
                return ensureOpaque(resolved)
            }
        }

        // Secondary fallback: resolve android.R.attr.colorAccent against the system DeviceDefault theme
        // (wrapped so the app's own Material/Compose theme never shadows the RRO system accent).
        val themeRes = if (isDark) {
            android.R.style.Theme_DeviceDefault
        } else {
            android.R.style.Theme_DeviceDefault_Light
        }
        val attrColor = runCatching {
            val themedContext = ContextThemeWrapper(context, themeRes)
            val typedValue = TypedValue()
            if (themedContext.theme.resolveAttribute(android.R.attr.colorAccent, typedValue, true)) {
                when {
                    typedValue.type in TypedValue.TYPE_FIRST_COLOR_INT..TypedValue.TYPE_LAST_COLOR_INT -> {
                        typedValue.data
                    }
                    typedValue.resourceId != 0 -> {
                        ContextCompat.getColor(themedContext, typedValue.resourceId)
                    }
                    else -> 0
                }
            } else {
                0
            }
        }.getOrDefault(0)

        return if (attrColor != 0 && android.graphics.Color.alpha(attrColor) > 0) {
            ensureOpaque(attrColor)
        } else {
            null
        }
    }

    /**
     * Parses Android 10/11 "Styles & Wallpapers" `theme_customization_overlay_packages` JSON
     * into an opaque ARGB color for the requested [isDark] mode.
     */
    fun resolveAccentFromOverlayJson(rawJson: String?, isDark: Boolean): Int? {
        if (rawJson.isNullOrBlank()) return null
        val json = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null

        val rawValue = json.optString(KEY_ACCENT_COLOR, "").trim()
            .ifEmpty { json.optString(KEY_SYSTEM_PALETTE, "").trim() }
        if (rawValue.isEmpty()) return null

        // 1. Direct hex color value (e.g., "1A73E8", "#1A73E8", "#FF1A73E8")
        parseHexColorOrNull(rawValue)?.let { return ensureOpaque(it) }

        // 2. Known AOSP/Pixel accent overlay package name (e.g., "com.android.theme.color.ocean")
        val normalized = rawValue.lowercase()
        val token = normalized.substringAfterLast('.').removePrefix("accent_").removeSuffix("_overlay")
        val matchedPair = AOSP_OVERLAY_ACCENTS[token]
            ?: AOSP_OVERLAY_ACCENTS.entries.firstOrNull { (key, _) ->
                key != "default" && normalized.contains(key)
            }?.value

        return matchedPair?.let { if (isDark) it.darkArgb else it.lightArgb }
    }

    private fun isDefaultOverlayJson(rawJson: String?): Boolean {
        if (rawJson.isNullOrBlank()) return true
        val json = runCatching { JSONObject(rawJson) }.getOrNull() ?: return true
        val rawValue = json.optString(KEY_ACCENT_COLOR, "").trim()
            .ifEmpty { json.optString(KEY_SYSTEM_PALETTE, "").trim() }
            .lowercase()
        return rawValue.isEmpty() || rawValue == "default" || rawValue.endsWith(".default")
    }

    private fun parseHexColorOrNull(value: String): Int? {
        val cleaned = value.removePrefix("#").removePrefix("0x").removePrefix("0X")
        if (cleaned.length != 6 && cleaned.length != 8) return null
        if (!cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        return runCatching {
            val parsed = cleaned.toLong(16)
            if (cleaned.length == 6) {
                (0xFF000000L or parsed).toInt()
            } else {
                parsed.toInt()
            }
        }.getOrNull()
    }

    private fun ensureOpaque(argb: Int): Int = argb or (0xFF shl 24)

    /**
     * Derives a cohesive, WCAG-readable Material 3 [ColorScheme] built from a single
     * Android 9/10/11 "Styles & Wallpapers" accent color.
     */
    fun buildLegacyAccentColorScheme(accentColor: Color, isDark: Boolean): ColorScheme {
        val opaqueAccent = accentColor.copy(alpha = 1f)
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(opaqueAccent.toArgb(), hsv)
        val hue = hsv[0]
        val sat = hsv[1]
        val value = hsv[2]

        // Preserve authentic chosen accent color, only nudging extreme black-on-dark or white-on-light
        // so buttons and active tiles stay clearly legible.
        val adjustedPrimary = when {
            isDark && value < 0.28f -> Color(
                android.graphics.Color.HSVToColor(floatArrayOf(hue, sat.coerceAtMost(0.45f), 0.78f))
            )
            !isDark && value > 0.90f && sat < 0.25f -> Color(
                android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, 0.30f))
            )
            else -> opaqueAccent
        }

        val onPrimary = if (ColorUtils.calculateLuminance(adjustedPrimary.toArgb()) > 0.36) {
            Color(0xFF111318)
        } else {
            Color.White
        }

        val primaryContainer = if (isDark) {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, (sat * 0.65f).coerceIn(0f, 0.80f), 0.30f)))
        } else {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, (sat * 0.32f).coerceIn(0f, 0.42f), 0.94f)))
        }

        val onPrimaryContainer = if (isDark) {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, (sat * 0.28f).coerceIn(0f, 0.35f), 0.96f)))
        } else {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, (sat * 0.85f).coerceIn(0f, 0.90f), 0.20f)))
        }

        // Secondary: harmonious desaturated tone from the same hue
        val secondary = if (isDark) {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, (sat * 0.48f).coerceIn(0f, 0.55f), 0.82f)))
        } else {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, (sat * 0.55f).coerceIn(0f, 0.65f), 0.45f)))
        }
        val onSecondary = if (ColorUtils.calculateLuminance(secondary.toArgb()) > 0.36) {
            Color(0xFF111318)
        } else {
            Color.White
        }
        val secondaryContainer = if (isDark) {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, (sat * 0.42f).coerceIn(0f, 0.50f), 0.26f)))
        } else {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, (sat * 0.22f).coerceIn(0f, 0.30f), 0.91f)))
        }
        val onSecondaryContainer = if (isDark) {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, (sat * 0.20f).coerceIn(0f, 0.28f), 0.94f)))
        } else {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, (sat * 0.65f).coerceIn(0f, 0.75f), 0.22f)))
        }

        // Tertiary: gentle +35° hue-shifted softened accent for subtle tonal buttons
        val tertiaryHue = (hue + 35f) % 360f
        val rawTertiary = Color(
            android.graphics.Color.HSVToColor(
                floatArrayOf(tertiaryHue, (sat * 0.65f).coerceIn(0f, 0.70f), if (isDark) 0.78f else 0.48f)
            )
        )
        val tertiary = softenTertiaryColor(rawTertiary, isDark)
        val onTertiary = if (ColorUtils.calculateLuminance(tertiary.toArgb()) > 0.36) {
            Color(0xFF111318)
        } else {
            Color.White
        }
        val tertiaryContainer = softenTertiaryContainerColor(rawTertiary, isDark)
        val onTertiaryContainer = if (isDark) {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(tertiaryHue, (sat * 0.22f).coerceIn(0f, 0.30f), 0.93f)))
        } else {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(tertiaryHue, (sat * 0.65f).coerceIn(0f, 0.75f), 0.22f)))
        }

        val baseScheme = if (isDark) ExpressiveDarkColorScheme else ExpressiveLightColorScheme
        return baseScheme.copy(
            primary = adjustedPrimary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer
        )
    }
}
