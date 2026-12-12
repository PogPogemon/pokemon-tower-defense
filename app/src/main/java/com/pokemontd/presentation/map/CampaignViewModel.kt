package com.pokemontd.presentation.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemontd.data.repository.LocalDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CampaignViewModel(
    private val localDataStore: LocalDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(CampaignUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadProgress()
    }

    private fun loadProgress() {
        viewModelScope.launch {
            val progress = localDataStore.getCampaignProgress()
            _uiState.update { it.copy(
                completedLevels = progress.completedLevels,
                currentLevel = progress.currentLevel,
                totalStars = progress.totalStars,
                unlockedTowers = progress.unlockedTowers
            ) }
        }
    }

    fun onLevelSelected(levelId: String) {
        // Check if level is unlocked
        if (isLevelUnlocked(levelId)) {
            _uiState.update { it.copy(selectedLevel = levelId, showLevelPreview = true) }
        }
    }

    fun onLevelPreviewConfirmed() {
        _uiState.update { it.copy(showLevelPreview = false) }
        // Navigation handled by Activity
    }

    fun isLevelUnlocked(levelId: String): Boolean {
        // Level 1 always unlocked, others need previous completed
        if (levelId == "level_1") return true
        val levelNum = levelId.removePrefix("level_").toIntOrNull() ?: 1
        return uiState.value.completedLevels.contains("level_${levelNum - 1}")
    }

    fun getLevelStars(levelId: String): Int {
        return uiState.value.levelStars[levelId] ?: 0
    }
}

data class CampaignUiState(
    val completedLevels: Set<String> = emptySet(),
    val currentLevel: String = "level_1",
    val totalStars: Int = 0,
    val unlockedTowers: Set<Int> = emptySet(),
    val levelStars: Map<String, Int> = emptyMap(),
    val selectedLevel: String? = null,
    val showLevelPreview: Boolean = false
)

data class CampaignProgress(
    val completedLevels: Set<String> = emptySet(),
    val currentLevel: String = "level_1",
    val totalStars: Int = 0,
    val unlockedTowers: Set<Int> = emptySet()
)