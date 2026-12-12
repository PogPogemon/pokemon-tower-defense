package com.pokemontd.data.repository

import android.content.Context
import androidx.datastore.preferences.DataStore
import androidx.datastore.preferences.Preferences
import androidx.datastore.preferences.edit
import androidx.datastore.preferences.preferencesKey
import androidx.datastore.preferences.preferencesKey
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.tasks.await
import com.google.protobuf.InvalidProtocolBufferException

class LocalDataStore(private val dataStore: DataStore<Preferences>) {

    companion object {
        private val CAMPAIGN_PROGRESS_KEY = preferencesKey<String>("campaign_progress")
        private val OWNED_COSMETICS_KEY = preferencesKey<String>("owned_cosmetics")
        private val SETTINGS_KEY = preferencesKey<String>("settings")
        private val PLAYER_STATS_KEY = preferencesKey<String>("player_stats")
    }

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    // Campaign Progress
    suspend fun getCampaignProgress(): CampaignProgress {
        val data = dataStore.data
            .catch { _ -> emit(emptyPreferences()) }
            .map { it[CAMPAIGN_PROGRESS_KEY] ?: "" }
            .firstOrNull() ?: ""
        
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
        dataStore.edit { prefs ->
            prefs[CAMPAIGN_PROGRESS_KEY] = json.encodeToString(progress)
        }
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
        return "level_${num + 1}"
    }

    // Owned Cosmetics
    suspend fun getOwnedCosmetics(): Set<String> {
        val data = dataStore.data
            .catch { _ -> emit(emptyPreferences()) }
            .map { it[OWNED_COSMETICS_KEY] ?: "" }
            .firstOrNull() ?: ""
        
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
        dataStore.edit { prefs ->
            prefs[OWNED_COSMETICS_KEY] = json.encodeToString(owned + productId)
        }
    }

    suspend fun removeOwnedCosmetic(productId: String) {
        val owned = getOwnedCosmetics()
        dataStore.edit { prefs ->
            prefs[OWNED_COSMETICS_KEY] = json.encodeToString(owned - productId)
        }
    }

    // Settings
    suspend fun getSettings(): GameSettings {
        val data = dataStore.data
            .catch { _ -> emit(emptyPreferences()) }
            .map { it[SETTINGS_KEY] ?: "" }
            .firstOrNull() ?: ""
        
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
        dataStore.edit { prefs ->
            prefs[SETTINGS_KEY] = json.encodeToString(settings)
        }
    }

    // Player Stats
    suspend fun getPlayerStats(): PlayerStats {
        val data = dataStore.data
            .catch { _ -> emit(emptyPreferences()) }
            .map { it[PLAYER_STATS_KEY] ?: "" }
            .firstOrNull() ?: ""
        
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
        dataStore.edit { prefs ->
            prefs[PLAYER_STATS_KEY] = json.encodeToString(updated)
        }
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
    totalEnemiesDefeated: Long = 0,
    totalTowersPlaced: Long = 0,
    totalCurrencyEarned: Long = 0,
    highestWaveReached: Int = 0,
    favoriteTower: Int? = null,
    achievementsUnlocked: Set<String> = emptySet()
)