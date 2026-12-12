package com.pokemontd.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pokemontd.data.repository.LocalDataStore
import com.pokemontd.domain.game.GameLoop
import com.pokemontd.domain.game.GameState
import com.pokemontd.domain.game.InputState
import com.pokemontd.domain.game.MapData
import com.pokemontd.domain.game.UiAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class GameViewModel(
    private val gameLoop: GameLoop,
    private val localDataStore: LocalDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState = _uiState.asStateFlow()

    private var currentMap: MapData? = null

    init {
        observeGameLoop()
    }

    private fun observeGameLoop() {
        viewModelScope.launch {
            gameLoop.state.collect { state ->
                _uiState.update { it.copy(
                    gameState = state,
                    isGameOver = state.isGameOver,
                    isVictory = state.isVictory,
                    currentWave = state.currentWave,
                    totalWaves = currentMap?.waves.size ?: 0,
                    currency = state.player.currency,
                    lives = state.player.lives,
                    speed = state.speed
                ) }
            }
        }
    }

    fun startLevel(levelId: String) {
        // Load map data (in real app, from repository)
        currentMap = loadMap(levelId)
        currentMap?.let { map ->
            val initialState = GameState(
                map = map,
                player = com.pokemontd.domain.game.PlayerState(currency = 500, lives = 20),
                speed = com.pokemontd.domain.game.GameSpeed.NORMAL
            )
            gameLoop.setState(initialState)
            gameLoop.start()
        }
    }

    fun onTap(worldX: Float, worldY: Float) {
        val input = InputState(
            tapPosition = com.pokemontd.domain.game.FloatPos(worldX, worldY),
            uiAction = UiAction.PLACE_TOWER
        )
        gameLoop.setInput(input)
    }

    fun onDragStart(worldX: Float, worldY: Float) {
        val input = InputState(
            dragStart = com.pokemontd.domain.game.FloatPos(worldX, worldY),
            dragCurrent = com.pokemontd.domain.game.FloatPos(worldX, worldY),
            isDragging = true
        )
        gameLoop.setInput(input)
    }

    fun onDragMove(worldX: Float, worldY: Float) {
        val input = InputState(
            dragCurrent = com.pokemontd.domain.game.FloatPos(worldX, worldY),
            dragDelta = com.pokemontd.domain.game.FloatPos(worldX, worldY), // Simplified
            isDragging = true
        )
        gameLoop.setInput(input)
    }

    fun onDragEnd() {
        gameLoop.setInput(InputState())
    }

    fun onSpeedChanged(speed: com.pokemontd.domain.game.GameSpeed) {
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
        gameLoop.setInput(InputState(uiAction = UiAction.NEXT_WAVE))
    }

    fun onSelectTower(speciesId: Int) {
        _uiState.update { it.copy(selectedTowerSpeciesId = speciesId) }
    }

    fun onUpgradeTower(worldX: Float, worldY: Float) {
        val input = InputState(
            tapPosition = com.pokemontd.domain.game.FloatPos(worldX, worldY),
            uiAction = UiAction.UPGRADE_TOWER
        )
        gameLoop.setInput(input)
    }

    fun onSellTower(worldX: Float, worldY: Float) {
        val input = InputState(
            tapPosition = com.pokemontd.domain.game.FloatPos(worldX, worldY),
            uiAction = UiAction.SELL_TOWER
        )
        gameLoop.setInput(input)
    }

    private fun loadMap(levelId: String): MapData {
        // Placeholder - in real app, load from repository/assets
        return MapData(
            id = levelId,
            name = "Level $levelId",
            width = 20,
            height = 15,
            spawnPoints = listOf(com.pokemontd.domain.game.GridPos(0, 7)),
            goalPoints = listOf(com.pokemontd.domain.game.GridPos(19, 7)),
            pathNodes = generateStraightPath(20, 7),
            buildableTiles = generateBuildableTiles(20, 15, listOf(com.pokemontd.domain.game.GridPos(0, 7)), listOf(com.pokemontd.domain.game.GridPos(19, 7)), generateStraightPath(20, 7)),
            waves = generateTestWaves()
        )
    }

    private fun generateStraightPath(width: Int, y: Int): List<com.pokemontd.domain.game.GridPos> {
        return (0 until width).map { com.pokemontd.domain.game.GridPos(it, y) }
    }

    private fun generateBuildableTiles(
        width: Int, height: Int,
        spawnPoints: List<com.pokemontd.domain.game.GridPos>,
        goalPoints: List<com.pokemontd.domain.game.GridPos>,
        path: List<com.pokemontd.domain.game.GridPos>
    ): List<com.pokemontd.domain.game.GridPos> {
        val blocked = (spawnPoints + goalPoints + path).toSet()
        return (0 until width).flatMap { x ->
            (0 until height).map { y -> com.pokemontd.domain.game.GridPos(x, y) }
        }.filter { it !in blocked }
    }

    private fun generateTestWaves(): List<com.pokemontd.domain.game.WaveConfig> {
        return (1..5).map { wave ->
            com.pokemontd.domain.game.WaveConfig(
                waveNumber = wave,
                spawnGroups = listOf(
                    com.pokemontd.domain.game.SpawnGroup(
                        enemySpeciesId = 16, // Pidgey
                        level = 5 + wave * 2,
                        count = 5 + wave * 2,
                        interval = 1.5f,
                        pathIndex = 0
                    )
                ),
                timeLimit = 60
            )
        }
    }

    override fun onCleared() {
        gameLoop.stop()
        super.onCleared()
    }
}

data class GameUiState(
    val gameState: GameState = GameState(
        map = com.pokemontd.domain.game.MapData(id = "", name = "", width = 0, height = 0),
        player = com.pokemontd.domain.game.PlayerState()
    ),
    val isGameOver: Boolean = false,
    val isVictory: Boolean = false,
    val currentWave: Int = 0,
    val totalWaves: Int = 0,
    val currency: Int = 0,
    val lives: Int = 0,
    val speed: com.pokemontd.domain.game.GameSpeed = com.pokemontd.domain.game.GameSpeed.NORMAL,
    val selectedTowerSpeciesId: Int? = null,
    val showTowerMenu: Boolean = false,
    val showUpgradeMenu: String? = null
)