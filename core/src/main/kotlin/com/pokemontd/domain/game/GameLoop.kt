package com.pokemontd.domain.game

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.math.min

class GameLoop(
    private val init: GameState,
    private val gameData: GameEngine.GameData,
    private val fps: Int = 60
) {
    private var _st: GameState = init
    private var _run = false
    private var _spd = GameSpd.NORMAL
    private var job: Job? = null
    private var last = 0L
    private var acc = 0.0
    private var pendInp = InputState()
    
    // StateFlow for state observation
    private val _stateFlow = MutableStateFlow(init)
    val stateFlow: kotlinx.coroutines.flow.StateFlow<GameState> = _stateFlow.asStateFlow()

    companion object {
        const val FIXED_DT = 1.0 / 60.0
        const val MAX_FT = 0.25
    }

    val state: GameState get() = _st
    
    fun start() { 
        if (_run) return 
        _run = true
        last = System.nanoTime()
        acc = 0.0
        job = CoroutineScope(Dispatchers.Default).launch { loop() }
    }
    
    fun stop() { 
        _run = false
        job?.cancel()
        job = null
    }
    
    fun pause() { _spd = GameSpd.PAUSED }
    fun resume() { _spd = GameSpd.NORMAL }
    fun setSpeed(s: GameSpd) { _spd = s }
    fun setInput(i: InputState) { pendInp = i }
    fun setSelectedSpecies(speciesId: Int?) { 
        _st = _st.copy(pl = _st.pl.copy(sel = speciesId))
        _stateFlow.value = _st
    }
    fun cur(): GameState = _st
    fun setState(s: GameState) { 
        _st = s
        _stateFlow.value = s
    }

    private suspend fun loop() {
        while (_run) {
            val n = System.nanoTime()
            val ft = min((n - last) / 1e9, MAX_FT)
            last = n
            val sft = ft * _spd.m
            acc += sft
            while (acc >= FIXED_DT) {
                val inp = pendInp
                pendInp = InputState()
                val ns = GameEngine.update(_st, FIXED_DT.toFloat(), inp, gameData)
                _st = ns
                _stateFlow.value = ns
                acc -= FIXED_DT
                if (ns.over) { _run = false; break }
            }
            if (acc < FIXED_DT) delay(1)
        }
    }
}

object Interp {
    data class IState(val p: GameState, val c: GameState, val a: Float) {
        fun en(id: String): FloatPos? {
            val pp = p.en[id]?.pos
            val cp = c.en[id]?.pos
            return when {
                pp != null && cp != null -> lerp(pp, cp, a)
                cp != null -> cp
                pp != null -> pp
                else -> null
            }
        }
        fun pr(id: String): FloatPos? {
            val pp = p.prj[id]?.pos
            val cp = c.prj[id]?.pos
            return when {
                pp != null && cp != null -> lerp(pp, cp, a)
                cp != null -> cp
                pp != null -> pp
                else -> null
            }
        }
        fun tw(id: String): FloatPos? {
            val pp = p.tw[id]?.pp
            val cp = c.tw[id]?.pp
            return when {
                pp != null && cp != null -> lerp(pp, cp, a)
                cp != null -> cp
                pp != null -> pp
                else -> null
            }
        }
    }
    private fun lerp(a: FloatPos, b: FloatPos, t: Float) = FloatPos(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
    fun interp(p: GameState, c: GameState, acc: Double, fdt: Double): IState {
        val a = (acc / GameLoop.FIXED_DT).coerceIn(0.0, 1.0).toFloat()
        return IState(p, c, a)
    }
}

data class FrameStats(var fps: Double = 0.0, var ft: Double = 0.0, var ut: Double = 0.0, var rt: Double = 0.0, var ec: Int = 0) {
    fun upd(dt: Double, utParam: Double, rtParam: Double, e: Int) { 
        fps = 1.0 / dt; 
        ft = dt * 1000; 
        this.ut = utParam * 1000; 
        rt = rtParam * 1000; 
        ec = e 
    }
}

object TestHarness {
    @JvmStatic fun run(map: MapData, gameData: GameEngine.GameData, ticks: Int = 10000): Result {
        var s = GameState(map = map, pl = Player(cur = 10000), spd = GameSpd.FASTEST)
        var t = 0
        var tot = 0L
        while (t < ticks && !s.over) {
            val st = System.nanoTime()
            s = GameEngine.update(s, 1f / 60f, InputState(), gameData)
            tot += System.nanoTime() - st
            t++
        }
        return Result(t, s.win, s.pl.lives, s.pl.cur, s.pl.sc, tot / max(1, t) / 1e6)
    }
    data class Result(val ticks: Int, val win: Boolean, val lives: Int, val cur: Int, val sc: Long, val avgMs: Double)
}