package com.pokemontd.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
        private const val TAG = "LocalDataStore"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val progressMutex = Mutex()
    private val cosmeticsMutex = Mutex()
    private val settingsMutex = Mutex()
    private val statsMutex = Mutex()

    // Campaign Progress - exposed as StateFlow for reactive updates
    private val _campaignProgress = MutableStateFlow<CampaignProgress?>(null)
    val campaignProgressFlow: kotlinx.coroutines.flow.StateFlow<CampaignProgress> = _campaignProgress
        .map { it ?: CampaignProgress() }
        .distinctUntilChanged()
        .stateIn(
            scope = CoroutineScope(Dispatchers.IO),
            started = SharingStarted.WhileSubscribed(),
            initialValue = CampaignProgress()
        )

    private fun loadProgressLocked(): CampaignProgress {
        val data = prefs.getString(CAMPAIGN_PROGRESS_KEY, "") ?: ""
        return if (data.isNotBlank()) {
            try {
                json.decodeFromString<CampaignProgress>(data)
            } catch (e: Exception) {
                Log.w(TAG, "Corrupted campaign progress JSON, keeping defaults", e)
                CampaignProgress()
            }
        } else {
            CampaignProgress()
        }
    }

    suspend fun getCampaignProgress(): CampaignProgress = progressMutex.withLock {
        _campaignProgress.value?.let { return@withLock it }
        val progress = loadProgressLocked()
        _campaignProgress.value = progress
        progress
    }

    suspend fun saveCampaignProgress(progress: CampaignProgress) = progressMutex.withLock {
        prefs.edit().putString(CAMPAIGN_PROGRESS_KEY, json.encodeToString(progress)).apply()
        _campaignProgress.value = progress
    }

    // Non-suspend version for internal use within mutex
    private fun getCampaignProgressLocked(): CampaignProgress {
        _campaignProgress.value?.let { return it }
        val progress = loadProgressLocked()
        _campaignProgress.value = progress
        return progress
    }

    private fun saveCampaignProgressLocked(progress: CampaignProgress) {
        prefs.edit().putString(CAMPAIGN_PROGRESS_KEY, json.encodeToString(progress)).apply()
        _campaignProgress.value = progress
    }

    suspend fun addCompletedLevel(levelId: String, stars: Int, rewardCurrency: Int, unlockTower: Int?, levels: List<com.pokemontd.domain.game.MapData>) = progressMutex.withLock {
        val progress = getCampaignProgressLocked()
        
        // Check if level was already completed with better or equal stars
        val existingStars = progress.levelStars[levelId] ?: 0
        if (existingStars >= stars) {
            // Already completed with better/equal stars - no duplicate rewards
            return@withLock
        }
        
        var newProgress = progress.copy(
            completedLevels = progress.completedLevels + levelId,
            totalStars = progress.totalStars - existingStars + stars,
            levelStars = progress.levelStars + (levelId to stars),
            currentLevel = getNextLevel(levelId)
        )
        
        // Award currency reward only on first completion
        if (existingStars == 0) {
            newProgress = newProgress.copy(
                totalCurrencyEarned = progress.totalCurrencyEarned + rewardCurrency
            )
        }
        
        // Unlock tower if this level provides one
        unlockTower?.let { towerId ->
            newProgress = newProgress.copy(
                unlockedTowers = progress.unlockedTowers + towerId
            )
        }
        
        // Unlock connected levels based on requires
        levels.forEach { level ->
            if (level.requires.all { req -> newProgress.completedLevels.contains(req) }) {
                // Level is unlocked - no extra action needed, isLevelUnlocked will check requires
            }
        }
        
        saveCampaignProgressLocked(newProgress)
    }

    private fun getNextLevel(currentLevel: String): String {
        val num = currentLevel.removePrefix("level_").toIntOrNull() ?: 1
        val nextNum = num + 1
        if (nextNum > 15) return currentLevel // Cap at level 15
        return "level_$nextNum"
    }

    // Owned Cosmetics
    suspend fun getOwnedCosmetics(): Set<String> = cosmeticsMutex.withLock {
        getOwnedCosmeticsLocked()
    }

    private fun getOwnedCosmeticsLocked(): Set<String> {
        val data = prefs.getString(OWNED_COSMETICS_KEY, "") ?: ""
        return if (data.isNotBlank()) {
            try {
                json.decodeFromString<Set<String>>(data)
            } catch (e: Exception) {
                Log.w(TAG, "Corrupted cosmetics JSON, returning empty", e)
                emptySet()
            }
        } else {
            emptySet()
        }
    }

    suspend fun addOwnedCosmetic(productId: String) = cosmeticsMutex.withLock {
        val owned = getOwnedCosmeticsLocked()
        prefs.edit().putString(OWNED_COSMETICS_KEY, json.encodeToString(owned + productId)).apply()
    }

    suspend fun removeOwnedCosmetic(productId: String) = cosmeticsMutex.withLock {
        val owned = getOwnedCosmeticsLocked()
        prefs.edit().putString(OWNED_COSMETICS_KEY, json.encodeToString(owned - productId)).apply()
    }

    // Settings
    suspend fun getSettings(): GameSettings = settingsMutex.withLock {
        getSettingsLocked()
    }

    private fun getSettingsLocked(): GameSettings {
        val data = prefs.getString(SETTINGS_KEY, "") ?: ""
        return if (data.isNotBlank()) {
            try {
                json.decodeFromString<GameSettings>(data)
            } catch (e: Exception) {
                Log.w(TAG, "Corrupted settings JSON, returning defaults", e)
                GameSettings()
            }
        } else {
            GameSettings()
        }
    }

    suspend fun saveSettings(settings: GameSettings) = settingsMutex.withLock {
        prefs.edit().putString(SETTINGS_KEY, json.encodeToString(settings)).apply()
    }

    // Player Stats
    suspend fun getPlayerStats(): PlayerStats = statsMutex.withLock {
        getPlayerStatsLocked()
    }

    private fun getPlayerStatsLocked(): PlayerStats {
        val data = prefs.getString(PLAYER_STATS_KEY, "") ?: ""
        return if (data.isNotBlank()) {
            try {
                json.decodeFromString<PlayerStats>(data)
            } catch (e: Exception) {
                Log.w(TAG, "Corrupted player stats JSON, returning defaults", e)
                PlayerStats()
            }
        } else {
            PlayerStats()
        }
    }

    suspend fun updatePlayerStats(block: PlayerStats.() -> PlayerStats) = statsMutex.withLock {
        val current = getPlayerStatsLocked()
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
    val unlockedTowers: Set<Int> = emptySet(),
    val levelStars: Map<String, Int> = emptyMap(),
    val totalCurrencyEarned: Long = 0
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