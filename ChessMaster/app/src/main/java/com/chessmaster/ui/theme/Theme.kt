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
    WALNUT("Walnut", Color(0xFFE7DCC8), Color(0xFF806047), false),
    EMERALD("Emerald", Color(0xFF183D31), Color(0xFF071C16), true),
    ICE("Ice", Color(0xFFDDE8E4), Color(0xFF6F9588), false),
    MIDNIGHT("Midnight", Color(0xFF68766F), Color(0xFF25332D), true),
    CHARCOAL("Charcoal", Color(0xFF555B58), Color(0xFF202523), true),
}

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF36D98A),
    onPrimary = Color(0xFF03140C),
    primaryContainer = Color(0xFF12432D),
    onPrimaryContainer = Color(0xFFB8F5D2),
    secondary = Color(0xFF83B99C),
    background = Color(0xFF050907),
    onBackground = Color(0xFFE6F1E9),
    surface = Color(0xFF0D1510),
    onSurface = Color(0xFFE6F1E9),
    surfaceVariant = Color(0xFF17251D),
    onSurfaceVariant = Color(0xFFADC4B5),
    outline = Color(0xFF365344),
    error = Color(0xFFFF6B6B),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF176B43),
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
