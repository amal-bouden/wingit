package com.example.gestionbudget.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Our own design tokens. Material's color scheme has no slot for "glass border" or "orb glow",
 * so we define our own set and give every screen access to it.
 */
@Immutable
data class AppColors(
    val isDark: Boolean,
    val background: Color,
    val text: Color,
    val textMuted: Color,
    val lavender: Color,    // primary accent (buttons, selection)
    val sage: Color,        // positive: income, savings, "good"
    val rose: Color,        // negative: spending up, delete, errors
    val onAccent: Color,    // text/icons drawn ON a lavender or sage fill
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassStrokeTop: Color,
    val glassStrokeBottom: Color,
    val track: Color,       // empty part of progress bars, chip backgrounds
    val orbAlpha: Float,    // how strong the background glows are
)

val DarkAppColors = AppColors(
    isDark = true,
    background = Plum,
    text = Petal,
    textMuted = PetalMuted,
    lavender = Lavender,
    sage = Seafoam,
    rose = Rose,
    onAccent = PlumInk,
    glassFillTop = Color(0x26FFF1E4),
    glassFillBottom = Color(0x0CFFE9D8),
    glassStrokeTop = Color(0x66FFF1E4),
    glassStrokeBottom = Color(0x12FFE9D8),
    track = Color(0x1FFFF1E4),
    orbAlpha = 1f,
)

val LightAppColors = AppColors(
    isDark = false,
    background = Paper,
    text = Aubergine,
    textMuted = AubergineMuted,
    lavender = LavenderDeep,
    sage = SageDeep,
    rose = RoseDeep,
    onAccent = Color.White,
    glassFillTop = Color(0xD9FFFCF6),
    glassFillBottom = Color(0x99FFF8EE),
    glassStrokeTop = Color(0xFFFFFFFF),
    glassStrokeBottom = Color(0x1F2A1A24),
    track = Color(0x172A1A24),
    orbAlpha = 0.8f,
)

/**
 * A CompositionLocal passes a value down the whole UI tree without adding a parameter
 * to every function. Any composable can read it with AppTheme.colors.
 */
val LocalAppColors = staticCompositionLocalOf { DarkAppColors }

object AppTheme {
    val colors: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current
}

@Composable
fun GestionBudgetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    arabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkAppColors else LightAppColors
    // We still give Material a matching scheme so its built-in components (switches, dialogs,
    // text fields) pick up our colors automatically.
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.lavender, onPrimary = PlumInk,
            secondary = colors.sage, onSecondary = PlumInk,
            error = colors.rose,
            background = colors.background, onBackground = colors.text,
            surface = Color(0xFF241C21), onSurface = colors.text,
            onSurfaceVariant = colors.textMuted,
            surfaceContainerHigh = Color(0xFF2B2228),
        )
    } else {
        lightColorScheme(
            primary = colors.lavender, onPrimary = Color.White,
            secondary = colors.sage, onSecondary = Color.White,
            error = colors.rose,
            background = colors.background, onBackground = colors.text,
            surface = Color.White, onSurface = colors.text,
            onSurfaceVariant = colors.textMuted,
            surfaceContainerHigh = Color(0xFFFFFAF2),
        )
    }
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = if (arabic) ArabicTypography else Typography, content = content)
    }
}
