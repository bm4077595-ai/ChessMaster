package com.chessmaster.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    SYSTEM("System"), LIGHT("Light"), DARK("Dark")
}

/** Board colour sets. Light palettes are bright; the dark palettes suit dim rooms and OLED screens. */
enum class BoardPalette(val label: String, val light: Color, val dark: Color, val isDark: Boolean) {
    WALNUT("Walnut", Color(0xFFF0D9B5), Color(0xFFB58863), false),
    EMERALD("Emerald", Color(0xFFEEEED2), Color(0xFF769656), false),
    ICE("Ice", Color(0xFFDEE3E6), Color(0xFF8CA2AD), false),
    MIDNIGHT("Midnight", Color(0xFF8A93A8), Color(0xFF4B5368), true),
    CHARCOAL("Charcoal", Color(0xFF6E6E73), Color(0xFF38383D), true),
}

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFD4AF37),
    onPrimary = Color(0xFF1A1400),
    primaryContainer = Color(0xFF3A3010),
    onPrimaryContainer = Color(0xFFF3DE8C),
    secondary = Color(0xFF8FA8C8),
    background = Color(0xFF0F1218),
    onBackground = Color(0xFFE8EAF0),
    surface = Color(0xFF171B24),
    onSurface = Color(0xFFE8EAF0),
    surfaceVariant = Color(0xFF232937),
    onSurfaceVariant = Color(0xFFB8BECC),
    outline = Color(0xFF4A5164),
    error = Color(0xFFFF6B6B),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF8A6D0B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF7E7A8),
    onPrimaryContainer = Color(0xFF2A2000),
    secondary = Color(0xFF42597A),
    background = Color(0xFFF6F4EE),
    onBackground = Color(0xFF1A1C20),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1C20),
    surfaceVariant = Color(0xFFEAE6DA),
    onSurfaceVariant = Color(0xFF4A4D55),
    outline = Color(0xFF8B8E96),
    error = Color(0xFFB3261E),
)

@Composable
fun ChessMasterTheme(themeMode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, content = content)
}
