package com.pokemontd.presentation.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemontd.data.repository.GameDataRepository
import com.pokemontd.data.repository.LocalDataStore
import com.pokemontd.domain.game.MapData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class CampaignViewModel @Inject constructor(
    private val localDataStore: LocalDataStore,
    private val gameDataRepository: GameDataRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CampaignUiState())
    val uiState = _uiState.asStateFlow()

    init {
        // Validate assets early - fail fast with clear error
        viewModelScope.launch {
            try {
                gameDataRepository.validateAssetsOrThrow()
            } catch (e: Exception) {
                _uiState.update { it.copy(dataError = e.message ?: "Missing game data") }
                return@launch
            }
            
            loadProgress()
            loadLevels()
            observeProgress()
        }
    }

    private fun loadProgress() {
        viewModelScope.launch {
            val progress = localDataStore.getCampaignProgress()
            _uiState.update { it.copy(
                completedLevels = progress.completedLevels,
                currentLevel = progress.currentLevel,
                totalStars = progress.totalStars,
                unlockedTowers = progress.unlockedTowers,
                levelStars = progress.levelStars
            ) }
        }
    }

    private fun loadLevels() {
        viewModelScope.launch {
            val levels = gameDataRepository.getCampaignLevels()
            _uiState.update { it.copy(levels = levels) }
        }
    }

    private fun observeProgress() {
        viewModelScope.launch {
            localDataStore.campaignProgressFlow.collect { progress ->
                _uiState.update { it.copy(
                    completedLevels = progress.completedLevels,
                    currentLevel = progress.currentLevel,
                    totalStars = progress.totalStars,
                    unlockedTowers = progress.unlockedTowers,
                    levelStars = progress.levelStars
                ) }
            }
        }
    }

    fun onLevelSelected(levelId: String) {
        if (isLevelUnlocked(levelId)) {
            _uiState.update { it.copy(selectedLevel = levelId, showLevelPreview = true) }
        }
    }

    fun onLevelPreviewConfirmed() {
        _uiState.update { it.copy(showLevelPreview = false, selectedLevel = null) }
    }

    fun onLevelPreviewDismissed() {
        _uiState.update { it.copy(showLevelPreview = false, selectedLevel = null) }
    }

    fun isLevelUnlocked(levelId: String): Boolean {
        if (levelId == "level_1") return true
        val levels = uiState.value.levels
        val level = levels.find { it.id == levelId } ?: return false
        // Check if all required levels are completed
        return level.requires.all { req -> uiState.value.completedLevels.contains(req) }
    }

    fun getLevelStars(levelId: String): Int {
        return uiState.value.levelStars[levelId] ?: 0
    }

    fun getUnlockedTowerSpecies(): Set<Int> {
        return uiState.value.unlockedTowers
    }
}

data class CampaignUiState(
    val completedLevels: Set<String> = emptySet(),
    val currentLevel: String = "level_1",
    val totalStars: Int = 0,
    val unlockedTowers: Set<Int> = emptySet(),
    val levelStars: Map<String, Int> = emptyMap(),
    val selectedLevel: String? = null,
    val showLevelPreview: Boolean = false,
    val levels: List<MapData> = emptyList(),
    val dataError: String? = null
)