package com.pokemontd.presentation.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemontd.data.repository.GameDataRepository
import com.pokemontd.data.repository.LocalDataStore
import com.pokemontd.domain.game.MapData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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
        loadProgress()
        loadLevels()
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

    private fun loadLevels() {
        viewModelScope.launch {
            val levels = gameDataRepository.getCampaignLevels()
            _uiState.update { it.copy(levels = levels) }
        }
    }

    fun onLevelSelected(levelId: String) {
        if (isLevelUnlocked(levelId)) {
            _uiState.update { it.copy(selectedLevel = levelId, showLevelPreview = true) }
        }
    }

    fun onLevelPreviewConfirmed() {
        _uiState.update { it.copy(showLevelPreview = false) }
    }

    fun isLevelUnlocked(levelId: String): Boolean {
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
    val showLevelPreview: Boolean = false,
    val levels: List<MapData> = emptyList()
)