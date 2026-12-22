package com.example.game.data

import android.content.Context
import android.content.SharedPreferences

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("duststrike_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): GameSettings {
        val diffName = prefs.getString("difficulty", BotDifficulty.MEDIUM.name)
        val diff = BotDifficulty.entries.firstOrNull { it.name == diffName } ?: BotDifficulty.MEDIUM
        return GameSettings(
            sensitivity = prefs.getFloat("sensitivity", 1.0f),
            autoFire = prefs.getBoolean("auto_fire", true),
            soundEnabled = prefs.getBoolean("sound_enabled", true),
            volume = prefs.getFloat("volume", 0.85f),
            difficulty = diff,
            crosshairColorIndex = prefs.getInt("crosshair_color", 0)
        )
    }

    fun saveSettings(settings: GameSettings) {
        prefs.edit()
            .putFloat("sensitivity", settings.sensitivity)
            .putBoolean("auto_fire", settings.autoFire)
            .putBoolean("sound_enabled", settings.soundEnabled)
            .putFloat("volume", settings.volume)
            .putString("difficulty", settings.difficulty.name)
            .putInt("crosshair_color", settings.crosshairColorIndex)
            .apply()
    }

    fun loadCareerStats(): CareerStats {
        return CareerStats(
            totalKills = prefs.getInt("total_kills", 0),
            totalHeadshots = prefs.getInt("total_headshots", 0),
            totalWins = prefs.getInt("total_wins", 0),
            totalMatches = prefs.getInt("total_matches", 0)
        )
    }

    fun recordKill(headshot: Boolean) {
        val kills = prefs.getInt("total_kills", 0) + 1
        val hs = prefs.getInt("total_headshots", 0) + if (headshot) 1 else 0
        prefs.edit()
            .putInt("total_kills", kills)
            .putInt("total_headshots", hs)
            .apply()
    }

    fun recordMatchEnd(won: Boolean) {
        val matches = prefs.getInt("total_matches", 0) + 1
        val wins = prefs.getInt("total_wins", 0) + if (won) 1 else 0
        prefs.edit()
            .putInt("total_matches", matches)
            .putInt("total_wins", wins)
            .apply()
    }
}
