package com.habitvault.presentation.common.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppThemeChoice(val title: String, val primaryHex: String) {
    EMERALD("Emerald Growth", "#34D399"),
    MIDNIGHT("Deep Midnight", "#06B6D4"),
    SUNSET("Sunset Serenity", "#F59E0B"),
    CYBER("Cyber Violet", "#8B5CF6"),
    ROSE("Rose Gold", "#F43F5E"),
    NORD("Nord Frost", "#3B82F6"),
    DRACULA("Dracula Dark", "#EC4899"),
    MONOCHROME("Monochrome Minimal", "#9CA3AF")
}

private val EmeraldColorScheme = darkColorScheme(
    primary = Color(0xFF34D399),
    background = Color(0xFF0F172A),
    surface = Color(0xFF1E293B),
    onPrimary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White,
    secondary = Color(0xFF34D399) // mint accent
)

private val MidnightColorScheme = darkColorScheme(
    primary = Color(0xFF06B6D4),
    background = Color(0xFF090D16),
    surface = Color(0xFF111827),
    onPrimary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White,
    secondary = Color(0xFF06B6D4)
)

private val SunsetColorScheme = darkColorScheme(
    primary = Color(0xFFF59E0B),
    background = Color(0xFF181116),
    surface = Color(0xFF261C23),
    onPrimary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White,
    secondary = Color(0xFFF43F5E) // rose secondary
)

private val CyberColorScheme = darkColorScheme(
    primary = Color(0xFF8B5CF6),
    background = Color(0xFF120E24),
    surface = Color(0xFF1D1738),
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
    secondary = Color(0xFF0EA5E9) // sky accent
)

private val RoseColorScheme = darkColorScheme(
    primary = Color(0xFFF43F5E),
    background = Color(0xFF1A1114),
    surface = Color(0xFF2B1D22),
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
    secondary = Color(0xFFF43F5E)
)

private val NordColorScheme = darkColorScheme(
    primary = Color(0xFF3B82F6),
    background = Color(0xFF2E3440),
    surface = Color(0xFF3B4252),
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
    secondary = Color(0xFF81A1C1)
)

private val DraculaColorScheme = darkColorScheme(
    primary = Color(0xFFEC4899),
    background = Color(0xFF282A36),
    surface = Color(0xFF44475A),
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
    secondary = Color(0xFFBD93F9)
)

private val MonochromeColorScheme = darkColorScheme(
    primary = Color(0xFF9CA3AF),
    background = Color(0xFF111827),
    surface = Color(0xFF1F2937),
    onPrimary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White,
    secondary = Color(0xFF6B7280)
)

@Composable
fun HabitVaultTheme(
    themeChoice: AppThemeChoice = AppThemeChoice.EMERALD,
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeChoice) {
        AppThemeChoice.EMERALD -> EmeraldColorScheme
        AppThemeChoice.MIDNIGHT -> MidnightColorScheme
        AppThemeChoice.SUNSET -> SunsetColorScheme
        AppThemeChoice.CYBER -> CyberColorScheme
        AppThemeChoice.ROSE -> RoseColorScheme
        AppThemeChoice.NORD -> NordColorScheme
        AppThemeChoice.DRACULA -> DraculaColorScheme
        AppThemeChoice.MONOCHROME -> MonochromeColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = HabitVaultTypography,
        content = content
    )
}
