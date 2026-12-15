package com.chessmaster.ui.game

import android.content.Context
import com.chessmaster.ui.theme.BoardPalette
import com.chessmaster.ui.theme.ThemeMode

data class Settings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val palette: BoardPalette = BoardPalette.EMERALD,
    val autoFlip: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val backgroundMusicEnabled: Boolean = false,
)

/** Persists user preferences on-device with SharedPreferences (no network, no account). */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("chessmaster_settings", Context.MODE_PRIVATE)

    fun load(): Settings {
        val theme = runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, "") ?: "") }
            .getOrDefault(ThemeMode.DARK)
        val savedPalette = runCatching { BoardPalette.valueOf(prefs.getString(KEY_PALETTE, "") ?: "") }
            .getOrDefault(BoardPalette.EMERALD)
        val palette = if (!prefs.getBoolean(KEY_EMERALD_MIGRATED, false)) {
            prefs.edit()
                .putString(KEY_PALETTE, BoardPalette.EMERALD.name)
                .putBoolean(KEY_EMERALD_MIGRATED, true)
                .apply()
            BoardPalette.EMERALD
        } else savedPalette
        return Settings(
            themeMode = theme,
            palette = palette,
            autoFlip = prefs.getBoolean(KEY_AUTO_FLIP, false),
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
            backgroundMusicEnabled = prefs.getBoolean(KEY_MUSIC, false),
        )
    }

    fun save(settings: Settings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putString(KEY_PALETTE, settings.palette.name)
            .putBoolean(KEY_AUTO_FLIP, settings.autoFlip)
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .putBoolean(KEY_VIBRATION, settings.vibrationEnabled)
            .putBoolean(KEY_MUSIC, settings.backgroundMusicEnabled)
            .apply()
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_PALETTE = "board_palette"
        const val KEY_AUTO_FLIP = "auto_flip"
        const val KEY_SOUND = "sound_enabled"
        const val KEY_VIBRATION = "vibration_enabled"
        const val KEY_MUSIC = "background_music_enabled"
        const val KEY_EMERALD_MIGRATED = "emerald_palette_migrated"
    }
}