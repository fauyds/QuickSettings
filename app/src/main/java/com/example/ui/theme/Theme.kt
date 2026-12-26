@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.ripple
import androidx.compose.ui.unit.dp
import com.example.data.PanelPreferences
import com.example.data.ThemeMode
import com.example.system.SystemThemeObserver

val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalIsMaterial2Settings = staticCompositionLocalOf { false }

object NoOpIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode {
        return object : androidx.compose.ui.Modifier.Node() {}
    }

    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = System.identityHashCode(this)
}

/**
 * Desaturates and softens tertiary accent colors so they are elegant, non-glaring, and pleasant.
 */
fun softenTertiaryColor(color: Color, isDark: Boolean): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(
        android.graphics.Color.argb(
            (color.alpha * 255).toInt().coerceIn(0, 255),
            (color.red * 255).toInt().coerceIn(0, 255),
            (color.green * 255).toInt().coerceIn(0, 255),
            (color.blue * 255).toInt().coerceIn(0, 255)
        ),
        hsv
    )
    hsv[1] = (hsv[1] * 0.50f).coerceIn(0f, 1f)
    if (isDark) {
        hsv[2] = hsv[2].coerceAtMost(0.78f)
    } else {
        hsv[2] = (hsv[2] * 0.90f).coerceIn(0f, 1f)
    }
    return Color(android.graphics.Color.HSVToColor((color.alpha * 255).toInt().coerceIn(0, 255), hsv))
}

fun softenTertiaryContainerColor(color: Color, isDark: Boolean): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(
        android.graphics.Color.argb(
            (color.alpha * 255).toInt().coerceIn(0, 255),
            (color.red * 255).toInt().coerceIn(0, 255),
            (color.green * 255).toInt().coerceIn(0, 255),
            (color.blue * 255).toInt().coerceIn(0, 255)
        ),
        hsv
    )
    hsv[1] = (hsv[1] * 0.45f).coerceIn(0f, 1f)
    if (isDark) {
        hsv[2] = hsv[2].coerceIn(0.18f, 0.32f)
    } else {
        hsv[2] = hsv[2].coerceIn(0.84f, 0.92f)
    }
    return Color(android.graphics.Color.HSVToColor((color.alpha * 255).toInt().coerceIn(0, 255), hsv))
}

internal val ExpressiveDarkColorScheme = darkColorScheme(
    primary = DarkMonetPrimary,
    onPrimary = DarkMonetOnPrimary,
    primaryContainer = DarkMonetPrimaryContainer,
    onPrimaryContainer = DarkMonetOnPrimaryContainer,
    secondary = MonetSecondary,
    onSecondary = MonetOnSecondary,
    secondaryContainer = MonetSecondaryContainer,
    onSecondaryContainer = Color(0xFFC2E8FF),
    tertiary = MonetTertiary,
    onTertiary = MonetOnTertiary,
    tertiaryContainer = MonetTertiaryContainer,
    onTertiaryContainer = MonetOnTertiaryContainer,
    background = DarkUiBackground,
    onBackground = Color(0xFFEDF2F7),
    surface = DarkUiSurface,
    onSurface = Color(0xFFEDF2F7),
    surfaceVariant = DarkUiSurfaceVariant,
    onSurfaceVariant = Color(0xFFCAD4E0),
    surfaceContainer = DarkUiSurface,
    surfaceContainerHigh = DarkUiSurfaceContainerHigh,
    outline = Color(0xFF4A5568),
    outlineVariant = Color(0xFF2D3748)
)

internal val ExpressiveLightColorScheme = lightColorScheme(
    primary = LightMonetPrimary,
    onPrimary = LightMonetOnPrimary,
    primaryContainer = LightMonetPrimaryContainer,
    onPrimaryContainer = LightMonetOnPrimaryContainer,
    secondary = Color(0xFF006684),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFBEE9FF),
    onSecondaryContainer = Color(0xFF001F2A),
    tertiary = Color(0xFF7D4E62),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8D5DC),
    onTertiaryContainer = Color(0xFF381B26),
    background = Color(0xFFEBF3F2),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFE4F0EF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFDCECEB),
    onSurfaceVariant = Color(0xFF233533),
    surfaceContainer = Color(0xFFE4F0EF),
    surfaceContainerLow = Color(0xFFE8F3F2),
    surfaceContainerLowest = Color(0xFFF2F8F7),
    surfaceContainerHigh = Color(0xFFD8E8E7),
    surfaceContainerHighest = Color(0xFFD0E2E1),
    outline = Color(0xFF889C9A),
    outlineVariant = Color(0xFFC0D2D0)
)

/**
 * Authentic Material Design 2 (Android 9–11) dark color scheme for the Settings app.
 */
internal val Material2DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF0D2342),
    primaryContainer = Color(0xFF1F3452),
    onPrimaryContainer = Color(0xFFD2E3FC),
    secondary = Color(0xFF03DAC6),
    onSecondary = Color(0xFF00201E),
    secondaryContainer = Color(0xFF1A3A38),
    onSecondaryContainer = Color(0xFFB2DFDB),
    tertiary = Color(0xFF9AA0A6),
    onTertiary = Color(0xFF202124),
    tertiaryContainer = Color(0xFF2C2C2C),
    onTertiaryContainer = Color(0xFFE8EAED),
    background = Color(0xFF121212),
    onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF242424),
    onSurfaceVariant = Color(0xFF9AA0A6),
    surfaceContainer = Color(0xFF1E1E1E),
    surfaceContainerLow = Color(0xFF181818),
    surfaceContainerLowest = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF242424),
    surfaceContainerHighest = Color(0xFF2C2C2C),
    outline = Color(0xFF5F6368),
    outlineVariant = Color(0xFF2F2F2F)
)

/**
 * Authentic Material Design 2 (Android 9–11) light color scheme for the Settings app.
 */
internal val Material2LightColorScheme = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8F0FE),
    onPrimaryContainer = Color(0xFF174EA6),
    secondary = Color(0xFF018786),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0F2F1),
    onSecondaryContainer = Color(0xFF004D40),
    tertiary = Color(0xFF5F6368),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF1F3F4),
    onTertiaryContainer = Color(0xFF3C4043),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF202124),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF202124),
    surfaceVariant = Color(0xFFF1F3F4),
    onSurfaceVariant = Color(0xFF5F6368),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF5F5F5),
    surfaceContainerHighest = Color(0xFFEEEEEE),
    outline = Color(0xFFBDC1C6),
    outlineVariant = Color(0xFFE0E0E0)
)

/**
 * Classic Material Design 2 shape scale (4dp baseline corners on cards, buttons, menus, and dialogs).
 */
internal val Material2Shapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(4.dp)
)

data class ExpressiveColors(
    val appBackground: Color,
    val cardSurface: Color,
    val nestedElementSurface: Color,
    val buttonPrimary: Color,
    val buttonTertiarySubtle: Color,
    val selectorSelected: Color,
    val selectorUnselected: Color
)

val LocalExpressiveColors = staticCompositionLocalOf {
    ExpressiveColors(
        appBackground = Color(0xFF262626),
        cardSurface = Color(0xFF404040),
        nestedElementSurface = Color(0xFF262626),
        buttonPrimary = DarkMonetPrimary,
        buttonTertiarySubtle = MonetTertiaryContainer.copy(alpha = 0.85f),
        selectorSelected = DarkMonetPrimary,
        selectorUnselected = Color(0xFF404040)
    )
}

object ExpressiveTheme {
    val colors: ExpressiveColors
        @Composable
        get() = LocalExpressiveColors.current
}

/**
 * Resolves the authentic Material 3 / Monet ColorScheme for the requested [isDark] mode.
 * On Android 12+ (API 31+), uses native Material You dynamic colors.
 * On Android 11 and lower (API <= 30), when [followLegacySystemAccent] is enabled,
 * resolves the system accent chosen in "Styles & Wallpapers" (Android 9/10/11).
 */
fun getDynamicColorScheme(
    context: android.content.Context,
    isDark: Boolean,
    dynamicColor: Boolean = true,
    followLegacySystemAccent: Boolean = PanelPreferences.followLegacySystemAccent.value,
    sdkInt: Int = Build.VERSION.SDK_INT
): androidx.compose.material3.ColorScheme {
    return when {
        dynamicColor && sdkInt >= Build.VERSION_CODES.S -> {
            val base = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (isDark) {
                base.copy(background = DarkUiBackground)
            } else {
                base
            }
        }
        dynamicColor && LegacySystemAccentResolver.isLegacySystemAccentSupported(sdkInt) && followLegacySystemAccent -> {
            val legacyAccentArgb = LegacySystemAccentResolver.resolveLegacySystemAccentArgb(
                context = context,
                isDark = isDark
            )
            val legacyBgArgb = LegacySystemAccentResolver.resolveLegacySystemBackgroundArgb(
                context = context,
                isDark = isDark
            )
            val resolvedAccent = if (legacyAccentArgb != null) {
                Color(legacyAccentArgb)
            } else if (isDark) {
                ExpressiveDarkColorScheme.primary
            } else {
                ExpressiveLightColorScheme.primary
            }
            LegacySystemAccentResolver.buildLegacyAccentColorScheme(
                accentColor = resolvedAccent,
                isDark = isDark,
                systemBackgroundColor = Color(legacyBgArgb)
            )
        }
        isDark -> ExpressiveDarkColorScheme
        else -> ExpressiveLightColorScheme
    }
}

@Composable
fun QuickPanelTheme(
    darkTheme: Boolean? = null,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    SystemThemeObserver.init(context)

    val userThemeMode by PanelPreferences.themeMode.collectAsState()
    val observerSystemInDark by SystemThemeObserver.isDarkTheme.collectAsState()
    val followLegacySystemAccent by PanelPreferences.followLegacySystemAccent.collectAsState()
    val legacyAccentRevision by SystemThemeObserver.legacyAccentRevision.collectAsState()
    val composeSystemInDark = isSystemInDarkTheme()

    val systemInDark = if (userThemeMode == ThemeMode.SYSTEM) {
        observerSystemInDark || composeSystemInDark
    } else {
        composeSystemInDark
    }

    val isDark = darkTheme ?: when (userThemeMode) {
        ThemeMode.SYSTEM -> observerSystemInDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Re-read legacy system accent whenever the toggle or system overlay revision changes
    @Suppress("UNUSED_EXPRESSION")
    legacyAccentRevision
    val colorScheme = getDynamicColorScheme(
        context = context,
        isDark = isDark,
        dynamicColor = dynamicColor,
        followLegacySystemAccent = followLegacySystemAccent
    )

    val appBg = if (isDark) Color(0xFF262626) else Color(0xFFCCCCCC)
    val cardSurf = if (isDark) Color(0xFF404040) else Color(0xFFFFFFFF)
    val selectorUnselected = if (isDark) Color(0xFF333333) else cardSurf.copy(alpha = 0.92f)
    val expressiveColors = ExpressiveColors(
        appBackground = appBg,
        cardSurface = cardSurf,
        nestedElementSurface = appBg,
        buttonPrimary = colorScheme.primary,
        buttonTertiarySubtle = colorScheme.tertiaryContainer.copy(alpha = 0.85f),
        selectorSelected = colorScheme.primary,
        selectorUnselected = selectorUnselected
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography
    ) {
        CompositionLocalProvider(
            LocalIsDarkTheme provides isDark,
            LocalIsMaterial2Settings provides false,
            LocalExpressiveColors provides expressiveColors,
            LocalIndication provides NoOpIndication,
            @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
            androidx.compose.material3.LocalRippleConfiguration provides null
        ) {
            content()
        }
    }
}

/**
 * Resolves the Material Design 2 ColorScheme for the Settings app.
 * On Android 11 and lower (API <= 30), follows the active "Styles & Wallpapers"
 * system accent color when available, while preserving classic Material 2 neutral surfaces.
 * On Android 12+ (API 31+), preserves classic Material Design 2 blue accents (#1A73E8 / #8AB4F8).
 */
fun getMaterial2SettingsColorScheme(
    context: android.content.Context,
    isDark: Boolean,
    dynamicColor: Boolean = true,
    sdkInt: Int = Build.VERSION.SDK_INT
): androidx.compose.material3.ColorScheme {
    val baseScheme = if (isDark) Material2DarkColorScheme else Material2LightColorScheme
    if (dynamicColor && LegacySystemAccentResolver.isLegacySystemAccentSupported(sdkInt)) {
        val legacyAccentArgb = LegacySystemAccentResolver.resolveLegacySystemAccentArgb(
            context = context,
            isDark = isDark
        )
        if (legacyAccentArgb != null) {
            val accentPalette = LegacySystemAccentResolver.buildLegacyAccentColorScheme(
                accentColor = Color(legacyAccentArgb),
                isDark = isDark
            )
            return baseScheme.copy(
                primary = accentPalette.primary,
                onPrimary = accentPalette.onPrimary,
                primaryContainer = accentPalette.primaryContainer,
                onPrimaryContainer = accentPalette.onPrimaryContainer,
                secondary = accentPalette.secondary,
                onSecondary = accentPalette.onSecondary,
                secondaryContainer = accentPalette.secondaryContainer,
                onSecondaryContainer = accentPalette.onSecondaryContainer,
                tertiary = accentPalette.tertiary,
                onTertiary = accentPalette.onTertiary,
                tertiaryContainer = accentPalette.tertiaryContainer,
                onTertiaryContainer = accentPalette.onTertiaryContainer,
                surfaceTint = accentPalette.primary
            )
        }
    }
    return baseScheme
}

/**
 * Settings app theme wrapper.
 * When "Material 2 Design" is enabled in Basic Settings, renders ONLY the Settings app
 * using classic Material Design 2 surfaces, 4dp shapes, hairline borders, and standard ripple
 * (following the Android 9–11 Styles & Wallpapers accent when on Android 11 and lower)
 * while leaving QuickPanelTheme (the Quick Settings overlay panel) untouched.
 */
@Composable
fun AppSettingsTheme(
    darkTheme: Boolean? = null,
    dynamicColor: Boolean = true,
    forceMaterial2: Boolean? = null,
    sdkInt: Int = Build.VERSION.SDK_INT,
    content: @Composable () -> Unit
) {
    val prefMaterial2 by PanelPreferences.material2SettingsDesign.collectAsState()
    val useMaterial2 = forceMaterial2 ?: prefMaterial2
    if (!useMaterial2) {
        QuickPanelTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
        return
    }

    val context = LocalContext.current
    SystemThemeObserver.init(context)

    val userThemeMode by PanelPreferences.themeMode.collectAsState()
    val observerSystemInDark by SystemThemeObserver.isDarkTheme.collectAsState()
    val legacyAccentRevision by SystemThemeObserver.legacyAccentRevision.collectAsState()
    val isDark = darkTheme ?: when (userThemeMode) {
        ThemeMode.SYSTEM -> observerSystemInDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    @Suppress("UNUSED_EXPRESSION")
    legacyAccentRevision
    val m2Scheme = getMaterial2SettingsColorScheme(
        context = context,
        isDark = isDark,
        dynamicColor = dynamicColor,
        sdkInt = sdkInt
    )
    val appBg = if (isDark) Color(0xFF121212) else Color(0xFFFFFFFF)
    val cardSurf = if (isDark) Color(0xFF1E1E1E) else Color(0xFFFFFFFF)
    val nestedSurf = if (isDark) Color(0xFF242424) else Color(0xFFF1F3F4)
    val m2ExpressiveColors = ExpressiveColors(
        appBackground = appBg,
        cardSurface = cardSurf,
        nestedElementSurface = nestedSurf,
        buttonPrimary = m2Scheme.primary,
        buttonTertiarySubtle = m2Scheme.surfaceVariant,
        selectorSelected = m2Scheme.primary,
        selectorUnselected = if (isDark) Color(0xFF1E1E1E) else Color(0xFFFFFFFF)
    )

    MaterialTheme(
        colorScheme = m2Scheme,
        shapes = Material2Shapes,
        typography = Typography
    ) {
        CompositionLocalProvider(
            LocalIsDarkTheme provides isDark,
            LocalIsMaterial2Settings provides true,
            LocalExpressiveColors provides m2ExpressiveColors,
            LocalIndication provides ripple()
        ) {
            content()
        }
    }
}
