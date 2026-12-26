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
import com.example.data.PanelPreferences
import com.example.data.ThemeMode
import com.example.system.SystemThemeObserver

val LocalIsDarkTheme = staticCompositionLocalOf { true }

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
            LocalExpressiveColors provides expressiveColors,
            LocalIndication provides NoOpIndication,
            @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
            androidx.compose.material3.LocalRippleConfiguration provides null
        ) {
            content()
        }
    }
}

// App settings theme alias
@Composable
fun AppSettingsTheme(
    darkTheme: Boolean? = null,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    QuickPanelTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
}
