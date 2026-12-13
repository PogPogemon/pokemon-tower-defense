package com.pokemontd.presentation.game

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemontd.data.repository.GameDataRepository
import com.pokemontd.domain.game.GameEngine
import com.pokemontd.domain.game.GameLoop
import com.pokemontd.domain.game.GameState
import com.pokemontd.domain.game.InputState
import com.pokemontd.domain.game.MapData
import com.pokemontd.domain.game.UiAction
import com.pokemontd.domain.game.Wave
import com.pokemontd.domain.game.SpawnGroup
import com.pokemontd.domain.game.Formation
import com.pokemontd.domain.game.GridPos
import com.pokemontd.domain.game.TowerSize
import com.pokemontd.domain.game.TowerRole
import com.pokemontd.domain.game.GameSpd
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class GameViewModel @Inject constructor(
    private val gameLoop: GameLoop,
    private val gameDataRepository: GameDataRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState = _uiState.asStateFlow()

    private var currentMap: MapData? = null

    init {
        observeGameLoop()
    }

    private fun observeGameLoop() {
        viewModelScope.launch {
            gameLoop.stateFlow.collect { state ->
                _uiState.update { it.copy(
                    gameState = state,
                    isGameOver = state.over,
                    isVictory = state.win,
                    currentWave = state.cw,
                    totalWaves = currentMap?.waves.size ?: 0,
                    currency = state.pl.cur,
                    lives = state.pl.lives,
                    speed = state.spd
                ) }
            }
        }
    }

    fun startLevel(levelId: String) {
        viewModelScope.launch {
            currentMap = gameDataRepository.getLevel(levelId)
            currentMap?.let { map ->
                val initialState = GameState(
                    map = map,
                    pl = com.pokemontd.domain.game.Player(cur = 500, lives = 20),
                    spd = GameSpd.NORMAL
                )
                gameLoop.setState(initialState)
                gameLoop.start()
            }
        }
    }

    fun onTap(worldX: Float, worldY: Float) {
        val input = InputState(
            tap = com.pokemontd.domain.game.FloatPos(worldX, worldY),
            ua = UiAction.PLACE
        )
        gameLoop.setInput(input)
    }

    fun onDragStart(worldX: Float, worldY: Float) {
        val input = InputState(
            ds = com.pokemontd.domain.game.FloatPos(worldX, worldY),
            dc = com.pokemontd.domain.game.FloatPos(worldX, worldY),
            drag = true
        )
        gameLoop.setInput(input)
    }

    fun onDragMove(worldX: Float, worldY: Float) {
        val input = InputState(
            dc = com.pokemontd.domain.game.FloatPos(worldX, worldY),
            dd = com.pokemontd.domain.game.FloatPos(0f, 0f),
            drag = true
        )
        gameLoop.setInput(input)
    }

    fun onDragEnd() {
        gameLoop.setInput(InputState())
    }

    fun onSpeedChanged(speed: GameSpd) {
        gameLoop.setSpeed(speed)
        _uiState.update { it.copy(speed = speed) }
    }

    fun onPause() {
        gameLoop.pause()
    }

    fun onResume() {
        gameLoop.resume()
    }

    fun onNextWave() {
        gameLoop.setInput(InputState(ua = UiAction.NEXT))
    }

    fun onSelectTower(speciesId: Int) {
        _uiState.update { it.copy(selectedTowerSpeciesId = speciesId) }
    }

    fun onUpgradeTower(worldX: Float, worldY: Float) {
        val input = InputState(
            tap = com.pokemontd.domain.game.FloatPos(worldX, worldY),
            ua = UiAction.UPGRADE
        )
        gameLoop.setInput(input)
    }

    fun onSellTower(worldX: Float, worldY: Float) {
        val input = InputState(
            tap = com.pokemontd.domain.game.FloatPos(worldX, worldY),
            ua = UiAction.SELL
        )
        gameLoop.setInput(input)
    }

    fun onRestart() {
        gameLoop.setInput(InputState(ua = UiAction.RESTART))
    }

    private fun loadMap(levelId: String): MapData? {
        // Load from campaign levels JSON via repository
        return try {
            gameDataRepository.getLevel(levelId)
        } catch (e: Exception) {
            Log.e("GameViewModel", "Failed to load map $levelId", e)
            null
        }
    }

    override fun onCleared() {
        gameLoop.stop()
        super.onCleared()
    }
}

data class GameUiState(
    val gameState: GameState = GameState(
        map = MapData(id = "", name = "", w = 0, h = 0),
        pl = com.pokemontd.domain.game.Player(cur = 0, lives = 0)
    ),
    val isGameOver: Boolean = false,
    val isVictory: Boolean = false,
    val currentWave: Int = 0,
    val totalWaves: Int = 0,
    val currency: Int = 0,
    val lives: Int = 0,
    val speed: GameSpd = GameSpd.NORMAL,
    val selectedTowerSpeciesId: Int? = null,
    val showTowerMenu: Boolean = false,
    val showUpgradeMenu: String? = null
)