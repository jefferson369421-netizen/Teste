package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.domain.entities.ActionButtonColor
import com.example.domain.entities.ThemeMode
import com.example.domain.entities.ThemePalette

@Immutable
data class AppSemanticColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val critical: Color,
    val criticalContainer: Color,
    val onCriticalContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

private val DarkSemanticColors = AppSemanticColors(
    success = SemanticSuccessDark,
    successContainer = SemanticSuccessContainerDark,
    onSuccessContainer = SemanticOnSuccessContainerDark,
    critical = SemanticCriticalDark,
    criticalContainer = SemanticCriticalContainerDark,
    onCriticalContainer = SemanticOnCriticalContainerDark,
    warning = SemanticWarningDark,
    warningContainer = SemanticWarningContainerDark,
    onWarningContainer = SemanticOnWarningContainerDark,
)

private val LightSemanticColors = AppSemanticColors(
    success = SemanticSuccessLight,
    successContainer = SemanticSuccessContainerLight,
    onSuccessContainer = SemanticOnSuccessContainerLight,
    critical = SemanticCriticalLight,
    criticalContainer = SemanticCriticalContainerLight,
    onCriticalContainer = SemanticOnCriticalContainerLight,
    warning = SemanticWarningLight,
    warningContainer = SemanticWarningContainerLight,
    onWarningContainer = SemanticOnWarningContainerLight,
)

val LocalAppSemanticColors = staticCompositionLocalOf { DarkSemanticColors }
val LocalIsDarkTheme = staticCompositionLocalOf { true }

@Composable
fun resolveButtonColorPair(choice: ActionButtonColor): Pair<Color, Color> {
    val isDark = LocalIsDarkTheme.current
    val seed = when (choice) {
        ActionButtonColor.THEME_DEFAULT -> return MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
        ActionButtonColor.GREEN -> ButtonColorPalette.Green
        ActionButtonColor.BLUE -> ButtonColorPalette.Blue
        ActionButtonColor.INDIGO -> ButtonColorPalette.Indigo
        ActionButtonColor.TEAL -> ButtonColorPalette.Teal
        ActionButtonColor.AMBER -> ButtonColorPalette.Amber
        ActionButtonColor.ORANGE -> ButtonColorPalette.Orange
        ActionButtonColor.PURPLE -> ButtonColorPalette.Purple
        ActionButtonColor.CRIMSON -> ButtonColorPalette.Crimson
    }
    return if (isDark) {
        seed.containerDark to seed.onContainerDark
    } else {
        seed.containerLight to seed.onContainerLight
    }
}

@Composable
fun resolveStepperTonalPair(choice: ActionButtonColor): Pair<Color, Color> {
    val isDark = LocalIsDarkTheme.current
    val seed = when (choice) {
        ActionButtonColor.THEME_DEFAULT -> return MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        ActionButtonColor.GREEN -> ButtonColorPalette.Green
        ActionButtonColor.BLUE -> ButtonColorPalette.Blue
        ActionButtonColor.INDIGO -> ButtonColorPalette.Indigo
        ActionButtonColor.TEAL -> ButtonColorPalette.Teal
        ActionButtonColor.AMBER -> ButtonColorPalette.Amber
        ActionButtonColor.ORANGE -> ButtonColorPalette.Orange
        ActionButtonColor.PURPLE -> ButtonColorPalette.Purple
        ActionButtonColor.CRIMSON -> ButtonColorPalette.Crimson
    }
    return if (isDark) {
        seed.tonalContainerDark to seed.onTonalContainerDark
    } else {
        seed.tonalContainerLight to seed.onTonalContainerLight
    }
}

fun buildColorSchemeForPalette(
    palette: ThemePalette,
    darkTheme: Boolean,
): ColorScheme {
    val seed = PaletteSeeds.forPalette(palette)
    return if (darkTheme) {
        darkColorScheme(
            primary = seed.primaryDark,
            onPrimary = seed.onPrimaryDark,
            primaryContainer = seed.primaryContainerDark,
            onPrimaryContainer = seed.onPrimaryContainerDark,
            secondary = SemanticSuccessDark,
            onSecondary = Color(0xFF052E16),
            secondaryContainer = SemanticSuccessContainerDark,
            onSecondaryContainer = SemanticOnSuccessContainerDark,
            tertiary = seed.tertiaryAccent,
            onTertiary = Color(0xFF0F172A),
            error = SemanticCriticalDark,
            onError = Color.White,
            errorContainer = SemanticCriticalContainerDark,
            onErrorContainer = SemanticOnCriticalContainerDark,
            background = DarkBg,
            onBackground = DarkOnSurface,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            outline = DarkOutline,
        )
    } else {
        lightColorScheme(
            primary = seed.primaryLight,
            onPrimary = seed.onPrimaryLight,
            primaryContainer = seed.primaryContainerLight,
            onPrimaryContainer = seed.onPrimaryContainerLight,
            secondary = SemanticSuccessLight,
            onSecondary = Color.White,
            secondaryContainer = SemanticSuccessContainerLight,
            onSecondaryContainer = SemanticOnSuccessContainerLight,
            tertiary = seed.tertiaryAccent,
            onTertiary = Color.White,
            error = SemanticCriticalLight,
            onError = Color.White,
            errorContainer = SemanticCriticalContainerLight,
            onErrorContainer = SemanticOnCriticalContainerLight,
            background = LightBg,
            onBackground = LightOnSurface,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            outline = LightOutline,
        )
    }
}

@Composable
fun TransferenciasTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    palette: ThemePalette = ThemePalette.INDIGO_TECH,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = buildColorSchemeForPalette(palette = palette, darkTheme = useDarkTheme)
    val semanticColors = if (useDarkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(
        LocalAppSemanticColors provides semanticColors,
        LocalIsDarkTheme provides useDarkTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(fontScale = fontScale),
            content = content,
        )
    }
}
