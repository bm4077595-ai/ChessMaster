package com.chessmaster.ui.game

import android.content.Context
import com.chessmaster.ui.theme.BoardPalette
import com.chessmaster.ui.theme.ThemeMode

data class Settings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val palette: BoardPalette = BoardPalette.EMERALD,
    val autoFlip: Boolean = false,
    val soundEnabled: Boolean = true,
)

/** Persists user preferences on-device with SharedPreferences (no network, no account). */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("chessmaster_settings", Context.MODE_PRIVATE)

    fun load(): Settings = Settings(
        themeMode = runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, "") ?: "") }
            .getOrDefault(ThemeMode.DARK),
        palette = runCatching { BoardPalette.valueOf(prefs.getString(KEY_PALETTE, "") ?: "") }
            .getOrDefault(BoardPalette.EMERALD),
        autoFlip = prefs.getBoolean(KEY_AUTO_FLIP, false),
        soundEnabled = prefs.getBoolean(KEY_SOUND, true),
    )

    fun save(settings: Settings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putString(KEY_PALETTE, settings.palette.name)
            .putBoolean(KEY_AUTO_FLIP, settings.autoFlip)
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .apply()
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_PALETTE = "board_palette"
        const val KEY_AUTO_FLIP = "auto_flip"
        const val KEY_SOUND = "sound_enabled"
    }
}