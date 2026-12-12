package com.pokemontd.domain.game

import kotlinx.coroutines.*
import kotlin.math.min

class GameLoop(private val initialState: GameState, private val targetFps: Int = 60) {
    private val fixedDt = 1.0 / targetFps
    private val maxFrameTime = 0.25
    private var _state: GameState = initialState
    private var _isRunning = false
    private var _speed = GameSpeed.NORMAL
    private var job: Job? = null
    private var lastTime = 0L
    private var accumulator = 0.0
    private var pendingInput = InputState()
    var onStateUpdate: ((GameState) -> Unit)? = null

    val state: GameState get() = _state

    fun start() {
        if (_isRunning) return
        _isRunning = true
        lastTime = System.nanoTime()
        accumulator = 0.0
        job = CoroutineScope(Dispatchers.Default).launch { gameLoop() }
    }
    fun stop() { _isRunning = false; job?.cancel(); job = null }
    fun pause() { _speed = GameSpeed.PAUSED }
    fun resume() { _speed = GameSpeed.NORMAL }
    fun setSpeed(s: GameSpeed) { _speed = s }
    fun setInput(input: InputState) { pendingInput = input }
    fun getCurrentState(): GameState = _state
    fun setState(newState: GameState) { _state = newState }

    private suspend fun gameLoop() {
        while (_isRunning) {
            val now = System.nanoTime()
            val ft = min((now - lastTime) / 1_000_000_000.0, maxFrameTime)
            lastTime = now
            val sft = ft * _speed.multiplier
            accumulator += sft
            while (accumulator >= fixedDt) {
                val input = pendingInput
                pendingInput = InputState()
                val ns = GameEngine.update(_state, fixedDt.toFloat(), input)
                _state = ns
                onStateUpdate?.invoke(ns)
                accumulator -= fixedDt
                if (ns.isGameOver) { _isRunning = false; break }
            }
            if (accumulator < fixedDt) delay(1)
        }
    }
}

object Interpolation {
    data class InterpolatedState(val previous: GameState, val current: GameState, val alpha: Float) {
        fun getEnemyPos(id: String): FloatPos? { val p = previous.enemies[id]?.position; val c = current.enemies[id]?.position; return when { p != null && c != null -> lerp(p, c, alpha); c != null -> c; p != null -> p; else -> null } }
        fun getProjectilePos(id: String): FloatPos? { val p = previous.projectiles[id]?.currentPos; val c = current.projectiles[id]?.currentPos; return when { p != null && c != null -> lerp(p, c, alpha); c != null -> c; p != null -> p; else -> null } }
        fun getTowerPos(id: String): FloatPos? { val p = previous.towers[id]?.pixelPos; val c = current.towers[id]?.pixelPos; return when { p != null && c != null -> lerp(p, c, alpha); c != null -> c; p != null -> p; else -> null } }
    }
    private fun lerp(a: FloatPos, b: FloatPos, t: Float) = FloatPos(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
    fun interpolate(p: GameState, c: GameState, acc: Double, fdt: Double): InterpolatedState { val a = (acc / fdt).coerceIn(0.0, 1.0).toFloat(); return InterpolatedState(p, c, a) }
}

data class FrameStats(var fps: Double=0.0, var frameTimeMs: Double=0.0, var updateTimeMs: Double=0.0, var renderTimeMs: Double=0.0, var entityCount: Int=0) {
    fun update(dt: Double, ut: Double, rt: Double, e: Int) { fps = 1.0/dt; frameTimeMs = dt*1000; updateTimeMs = ut*1000; renderTimeMs = rt*1000; entityCount = e }
}

object GameTestHarness {
    @JvmStatic fun runSimulation(map: MapData, maxTicks: Int = 10000): SimulationResult {
        var s = GameState(map = map, player = PlayerState(currency = 10000), speed = GameSpeed.FASTEST)
        var ticks = 0; var totalUt = 0L
        while (ticks < maxTicks && !s.isGameOver) { val st = System.nanoTime(); s = GameEngine.update(s, 1f/60f, InputState()); totalUt += System.nanoTime() - st; ticks++ }
        return SimulationResult(ticks, s.isVictory, s.player.lives, s.player.currency, s.player.score, totalUt / max(1, ticks) / 1_000_000.0)
    }
    data class SimulationResult(val ticks: Int, val victory: Boolean, val finalLives: Int, val finalCurrency: Int, val finalScore: Long, val avgUpdateTimeMs: Double)
}