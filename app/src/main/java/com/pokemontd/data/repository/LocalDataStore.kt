package com.pokemontd.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class LocalDataStore(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "pokemon_td_prefs"
        private const val CAMPAIGN_PROGRESS_KEY = "campaign_progress"
        private const val OWNED_COSMETICS_KEY = "owned_cosmetics"
        private const val SETTINGS_KEY = "settings"
        private const val PLAYER_STATS_KEY = "player_stats"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    // Campaign Progress
    suspend fun getCampaignProgress(): CampaignProgress {
        val data = prefs.getString(CAMPAIGN_PROGRESS_KEY, "") ?: ""
        return if (data.isNotBlank()) {
            try {
                json.decodeFromString<CampaignProgress>(data)
            } catch (e: Exception) {
                CampaignProgress()
            }
        } else {
            CampaignProgress()
        }
    }

    suspend fun saveCampaignProgress(progress: CampaignProgress) {
        prefs.edit().putString(CAMPAIGN_PROGRESS_KEY, json.encodeToString(progress)).apply()
    }

    suspend fun addCompletedLevel(levelId: String) {
        val progress = getCampaignProgress()
        val newProgress = progress.copy(
            completedLevels = progress.completedLevels + levelId,
            currentLevel = getNextLevel(levelId)
        )
        saveCampaignProgress(newProgress)
    }

    private fun getNextLevel(currentLevel: String): String {
        val num = currentLevel.removePrefix("level_").toIntOrNull() ?: 1
        val nextNum = num + 1
        if (nextNum > 15) return currentLevel // Cap at level 15
        return "level_$nextNum"
    }

    // Owned Cosmetics
    suspend fun getOwnedCosmetics(): Set<String> {
        val data = prefs.getString(OWNED_COSMETICS_KEY, "") ?: ""
        return if (data.isNotBlank()) {
            try {
                json.decodeFromString<Set<String>>(data)
            } catch (e: Exception) {
                emptySet()
            }
        } else {
            emptySet()
        }
    }

    suspend fun addOwnedCosmetic(productId: String) {
        val owned = getOwnedCosmetics()
        prefs.edit().putString(OWNED_COSMETICS_KEY, json.encodeToString(owned + productId)).apply()
    }

    suspend fun removeOwnedCosmetic(productId: String) {
        val owned = getOwnedCosmetics()
        prefs.edit().putString(OWNED_COSMETICS_KEY, json.encodeToString(owned - productId)).apply()
    }

    // Settings
    suspend fun getSettings(): GameSettings {
        val data = prefs.getString(SETTINGS_KEY, "") ?: ""
        return if (data.isNotBlank()) {
            try {
                json.decodeFromString<GameSettings>(data)
            } catch (e: Exception) {
                GameSettings()
            }
        } else {
            GameSettings()
        }
    }

    suspend fun saveSettings(settings: GameSettings) {
        prefs.edit().putString(SETTINGS_KEY, json.encodeToString(settings)).apply()
    }

    // Player Stats
    suspend fun getPlayerStats(): PlayerStats {
        val data = prefs.getString(PLAYER_STATS_KEY, "") ?: ""
        return if (data.isNotBlank()) {
            try {
                json.decodeFromString<PlayerStats>(data)
            } catch (e: Exception) {
                PlayerStats()
            }
        } else {
            PlayerStats()
        }
    }

    suspend fun updatePlayerStats(block: PlayerStats.() -> PlayerStats) {
        val current = getPlayerStats()
        val updated = current.block()
        prefs.edit().putString(PLAYER_STATS_KEY, json.encodeToString(updated)).apply()
    }
}

// Data classes
@kotlinx.serialization.Serializable
data class CampaignProgress(
    val completedLevels: Set<String> = emptySet(),
    val currentLevel: String = "level_1",
    val totalStars: Int = 0,
    val unlockedTowers: Set<Int> = emptySet()
)

@kotlinx.serialization.Serializable
data class GameSettings(
    val musicVolume: Float = 0.7f,
    val sfxVolume: Float = 1.0f,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val showDamageNumbers: Boolean = true,
    val showParticles: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val autoNextWave: Boolean = false,
    val language: String = "en"
)

enum class GraphicsQuality {
    LOW, MEDIUM, HIGH, ULTRA
}

@kotlinx.serialization.Serializable
data class PlayerStats(
    val totalPlayTime: Long = 0,
    val totalEnemiesDefeated: Long = 0,
    val totalTowersPlaced: Long = 0,
    val totalCurrencyEarned: Long = 0,
    val highestWaveReached: Int = 0,
    val favoriteTower: Int? = null,
    val achievementsUnlocked: Set<String> = emptySet()
)