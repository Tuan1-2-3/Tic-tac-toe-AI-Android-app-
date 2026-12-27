package com.example.data

import android.content.Context
import androidx.core.content.edit
import com.example.game.AiDifficulty
import com.example.game.AppLanguage
import com.example.game.ColorPalette
import com.example.game.GameSettings
import com.example.game.PlayCategory
import com.example.game.Player
import com.example.game.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) {
  private val prefs =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _settings = MutableStateFlow(load())
  val settings: StateFlow<GameSettings> = _settings.asStateFlow()

  private fun load(): GameSettings {
    val language =
      prefs.getString(KEY_LANGUAGE, AppLanguage.VI.name)
        ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
        ?: AppLanguage.VI

    val hasNewThemeKeys = prefs.contains(KEY_THEME_MODE) || prefs.contains(KEY_COLOR_PALETTE)
    val (themeMode, colorPalette) =
      if (hasNewThemeKeys) {
        val mode =
          prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        val palette =
          prefs.getString(KEY_COLOR_PALETTE, ColorPalette.DEFAULT.name)
            ?.let { runCatching { ColorPalette.valueOf(it) }.getOrNull() }
            ?: ColorPalette.DEFAULT
        mode to palette
      } else {
        // Seamless one-time migration from legacy single BoardTheme key
        when (prefs.getString(KEY_LEGACY_BOARD_THEME, null)) {
          "CLASSIC" -> ThemeMode.LIGHT to ColorPalette.DEFAULT
          "OCEAN" -> ThemeMode.LIGHT to ColorPalette.OCEAN
          "DARK" -> ThemeMode.DARK to ColorPalette.DEFAULT
          else -> ThemeMode.SYSTEM to ColorPalette.DEFAULT
        }
      }

    val playCategory =
      prefs.getString(KEY_PLAY_CATEGORY, PlayCategory.VS_AI.name)
        ?.let { runCatching { PlayCategory.valueOf(it) }.getOrNull() }
        ?: PlayCategory.VS_AI
    val difficulty =
      prefs.getString(KEY_DIFFICULTY, AiDifficulty.OPTIMAL.name)
        ?.let { runCatching { AiDifficulty.valueOf(it) }.getOrNull() }
        ?: AiDifficulty.OPTIMAL
    val humanSymbol =
      prefs.getString(KEY_HUMAN_SYMBOL, Player.X.name)
        ?.let { runCatching { Player.valueOf(it) }.getOrNull() }
        ?: Player.X

    return GameSettings(
      language = language,
      themeMode = themeMode,
      colorPalette = colorPalette,
      playCategory = playCategory,
      difficulty = difficulty,
      humanSymbol = humanSymbol,
      showHints = prefs.getBoolean(KEY_SHOW_HINTS, false),
      soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
      hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true),
    )
  }

  fun update(transform: (GameSettings) -> GameSettings) {
    val updated = transform(_settings.value)
    _settings.value = updated
    prefs.edit {
      putString(KEY_LANGUAGE, updated.language.name)
      putString(KEY_THEME_MODE, updated.themeMode.name)
      putString(KEY_COLOR_PALETTE, updated.colorPalette.name)
      putString(KEY_PLAY_CATEGORY, updated.playCategory.name)
      putString(KEY_DIFFICULTY, updated.difficulty.name)
      putString(KEY_HUMAN_SYMBOL, updated.humanSymbol.name)
      putBoolean(KEY_SHOW_HINTS, updated.showHints)
      putBoolean(KEY_SOUND_ENABLED, updated.soundEnabled)
      putBoolean(KEY_HAPTICS_ENABLED, updated.hapticsEnabled)
    }
  }

  companion object {
    const val PREFS_NAME = "tictactoe_ai_prefs_v2"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_LEGACY_BOARD_THEME = "board_theme"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_COLOR_PALETTE = "color_palette"
    private const val KEY_PLAY_CATEGORY = "play_category"
    private const val KEY_DIFFICULTY = "difficulty"
    private const val KEY_HUMAN_SYMBOL = "human_symbol"
    private const val KEY_SHOW_HINTS = "show_hints"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
  }
}
