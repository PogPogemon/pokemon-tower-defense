package com.pokemontd.domain.game

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.locks.ReentrantLock
import kotlin.math.max
import kotlin.math.min

import com.pokemontd.domain.game.UiAction

inline fun <T> ReentrantLock.withLock(action: () -> T): T {
    lock()
    try {
        return action()
    } finally {
        unlock()
    }
}

class GameLoop(
    private val init: GameState,
    private val gameData: GameEngine.GameData,
    private val fps: Int = 60
) {
    @Volatile
    private var _st: GameState = init
    private var _run = false
    @Volatile
    private var _spd = GameSpd.NORMAL
    private var _prevSpd = GameSpd.NORMAL // remember speed before pause
    private var job: Job? = null
    private var last = 0L
    private var acc = 0.0
    private var pendInp = InputState()
    private var pendingInput: InputState? = null
    private val mutex = ReentrantLock()
    
    // StateFlow for state observation
    private val _stateFlow = MutableStateFlow(init)
    val stateFlow: kotlinx.coroutines.flow.StateFlow<GameState> = _stateFlow.asStateFlow()

    companion object {
        const val FIXED_DT = 1.0 / 60.0
        const val MAX_FT = 0.25
    }

    val state: GameState get() = _st
    
    fun start() { 
        mutex.lock()
        try {
            if (_run) return 
            _run = true
            last = System.nanoTime()
            acc = 0.0
            job = CoroutineScope(Dispatchers.Default).launch { 
                loop() 
            }
        } finally {
            mutex.unlock()
        }
    }
    
    fun stop() { 
        mutex.lock()
        try {
            _run = false
            job?.cancel()
            job = null
        } finally {
            mutex.unlock()
        }
    }
    
    fun pause() { 
        mutex.lock()
        try {
            _prevSpd = _spd
            _spd = GameSpd.PAUSED
            _st = _st.copy(spd = GameSpd.PAUSED)
            _stateFlow.value = _st
        } finally {
            mutex.unlock()
        }
    }
    
    fun resume() { 
        mutex.lock()
        try {
            _spd = _prevSpd
            _st = _st.copy(spd = _prevSpd)
            _stateFlow.value = _st
        } finally {
            mutex.unlock()
        }
    }
    
    fun setSpeed(s: GameSpd) { 
        mutex.lock()
        try {
            if (s != GameSpd.PAUSED) _prevSpd = s
            _spd = s
            _st = _st.copy(spd = s)
            _stateFlow.value = _st
        } finally {
            mutex.unlock()
        }
    }
    
    fun setInput(i: InputState) { 
        mutex.lock()
        try { 
            // Handle RESTART immediately if game is over, bypassing the loop
            if (i.ua == UiAction.RESTART && _st.over) {
                _st = GameEngine.restart(_st).copy(gt = _st.gt)
                _spd = GameSpd.NORMAL
                _stateFlow.value = _st
            } else {
                pendInp = i 
            }
        } finally { mutex.unlock() }
    }
    
    fun setSelectedSpecies(speciesId: Int?) { 
        mutex.lock()
        try {
            _st = _st.copy(pl = _st.pl.copy(sel = speciesId))
            _stateFlow.value = _st
        } finally {
            mutex.unlock()
        }
    }
    
    fun cur(): GameState {
        mutex.lock()
        try {
            return _st
        } finally {
            mutex.unlock()
        }
    }
    
    fun setState(s: GameState) { 
        mutex.lock()
        try {
            var newState = s
            // Auto-pause if game is over
            if (s.over) {
                newState = s.copy(spd = GameSpd.PAUSED)
            }
            _st = newState
            _spd = newState.spd
            _stateFlow.value = newState
        } finally {
            mutex.unlock()
        }
    }

    private suspend fun loop() {
        var pendingInput: InputState? = null
        var hasInputThisFrame = false
        
        while (true) {
            // Take snapshot under lock
            val snapshot = mutex.withLock {
                if (!_run) return@loop
                val inp = pendInp
                pendInp = InputState()
                // Merge with any pending input from previous pause
                val pending = pendingInput
                val mergedInp = if (pending != null && pending.ua != null && inp.ua == null) {
                    // Preserve pending action and its data (tap, etc.), but update other fields from current input
                    pending.copy(ds = inp.ds, dc = inp.dc, dd = inp.dd, drag = inp.drag, pz = inp.pz, cam = inp.cam)
                } else inp
                pendingInput = null
                val spd = _spd
                val st = _st
                Snapshot(_run, spd, mergedInp, st)
            }
            
            val run = snapshot.run
            val spd = snapshot.spd
            val inp = snapshot.inp
            var st = snapshot.st
            if (!run) return
            
            val n = System.nanoTime()
            val ft = min((n - last) / 1e9, MAX_FT)
            last = n
            val sft = ft * spd.m
            acc += sft
            
            // Process RESTART immediately, even when paused
            if (inp.ua == UiAction.RESTART) {
                mutex.withLock {
                    _st = GameEngine.restart(st).copy(gt = st.gt + ft.toFloat())
                    _stateFlow.value = _st
                    _spd = GameSpd.NORMAL
                }
                pendingInput = null
                acc = 0.0
                continue
            }
            
            // If paused, store input for later processing and wait
            if (spd == GameSpd.PAUSED) {
                pendingInput = inp
                delay(16) // ~60fps polling while paused
                acc = 0.0
                continue
            }
            
            var firstTick = true
            var tickRan = false
            var currentInput = inp
            while (acc >= FIXED_DT) {
                // Use current state for the tick, apply input only on first tick
                val ns = GameEngine.update(st, FIXED_DT.toFloat(), currentInput, gameData)
                currentInput = InputState() // Only apply input on first tick
                
                mutex.lock()
                try {
                    // If another mutation happened (setSelectedSpecies, setState, RESTART), 
                    // we need to rebase our computation on the latest state
                    if (ns !== st) {
                        st = ns
                    }
                    _st = ns
                    _stateFlow.value = ns
                    st = ns
                    
                    if (ns.over) {
                        // Don't stop the loop on game over - allow RESTART
                        // Just pause the simulation
                        _spd = GameSpd.PAUSED
                    }
                } finally {
                    mutex.unlock()
                }
                acc -= FIXED_DT
                tickRan = true
            }
            
            // If no tick ran this frame, preserve input for next frame
            if (!tickRan && inp.ua != null) {
                pendingInput = inp
            }
            
            if (acc < FIXED_DT) delay(1)
        }
    }
    
    private data class Snapshot(
        val run: Boolean,
        val spd: GameSpd,
        val inp: InputState,
        val st: GameState
    )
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