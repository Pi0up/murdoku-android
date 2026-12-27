package com.murdoku.game.data

import android.content.Context
import com.murdoku.game.engine.Difficulty

data class DifficultyStats(
    val solvedCount: Int = 0,
    val bestTimeSeconds: Int? = null,
    val currentStreak: Int = 0,
)

class StatsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("murdoku_stats", Context.MODE_PRIVATE)

    fun getStats(difficulty: Difficulty): DifficultyStats {
        val key = difficulty.name.lowercase()
        val solved = prefs.getInt("${key}_solved", 0)
        val best = prefs.getInt("${key}_best_time", -1).takeIf { it >= 0 }
        val streak = prefs.getInt("${key}_streak", 0)
        return DifficultyStats(
            solvedCount = solved,
            bestTimeSeconds = best,
            currentStreak = streak,
        )
    }

    fun getAllStats(): Map<Difficulty, DifficultyStats> =
        Difficulty.entries.associateWith { getStats(it) }

    fun recordWin(difficulty: Difficulty, elapsedSeconds: Int) {
        val key = difficulty.name.lowercase()
        val prev = getStats(difficulty)
        val newBest = when (val b = prev.bestTimeSeconds) {
            null -> elapsedSeconds
            else -> minOf(b, elapsedSeconds)
        }
        prefs.edit()
            .putInt("${key}_solved", prev.solvedCount + 1)
            .putInt("${key}_best_time", newBest)
            .putInt("${key}_streak", prev.currentStreak + 1)
            .apply()
    }

    fun getAutoCross(): Boolean = prefs.getBoolean("pref_auto_cross", true)

    fun setAutoCross(enabled: Boolean) {
        prefs.edit().putBoolean("pref_auto_cross", enabled).apply()
    }
}
