package com.pokemontd.domain.game

import com.pokemontd.data.pokemon.*
import com.pokemontd.domain.battle.DamageCalculator
import com.pokemontd.domain.battle.BattleContext
import com.pokemontd.domain.battle.EnemyInstance
import com.pokemontd.domain.battle.StatCalculator
import com.pokemontd.domain.game.ProjectileType as GameProjectileType
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import java.util.UUID

object GameEngine {
    private const val TS = 64f
    private const val MAX_PT = 5f

    data class GameData(
        val species: Map<Int, PokemonSpecies>,
        val moves: Map<Int, Move>
    )

    fun update(s: GameState, dt: Float, inp: InputState, data: GameData): GameState {
        // dt is already scaled by speed in the game loop
        if (s.over && inp.ua != UiAction.RESTART) return s.copy(gt = s.gt + dt)
        val sdt = dt
        
        // Handle RESTART immediately to avoid pipeline modifying the restarted state
        if (inp.ua == UiAction.RESTART) {
            return restart(s).copy(gt = s.gt + dt)
        }
        
        return s.let { handleInput(it, inp, data) }
            .let { updateWave(it, sdt) }
            .let { spawn(it, sdt, data) }
            .let { moveEnemies(it, sdt) }
            .let { towers(it, sdt, data) }
            .let { projs(it, sdt, data) }
            .let { status(it, sdt) }
            .let { dmgNums(it, sdt) }
            .let { parts(it, sdt) }
            .let { winLose(it) }
            .copy(gt = s.gt + sdt)
    }

    private fun handleInput(s: GameState, i: InputState, data: GameData): GameState {
        var ns = s
        i.ua?.let { a ->
            ns = when (a) {
                UiAction.PLACE -> tryPlace(ns, i.tap, data)
                UiAction.UPGRADE -> upgrade(ns, i.tap, data)
                UiAction.SELL -> sell(ns, i.tap)
                UiAction.MENU_OPEN -> {
                    // Select tower at tap position
                    val towerId = i.tap?.toG(64f)?.let { gp -> s.tw.values.find { it.gp == gp }?.id }
                    if (towerId != null) ns else ns
                }
                UiAction.SPD1 -> ns // speed handled by game loop
                UiAction.SPD2 -> ns
                UiAction.SPD3 -> ns
                UiAction.PAUSE -> ns // handled by game loop
                UiAction.RESUME -> ns
                UiAction.NEXT -> nextWave(ns)
                UiAction.RESTART -> restart(ns)
                else -> ns
            }
        }
        return ns
    }

    private fun tryPlace(s: GameState, p: FloatPos?, data: GameData): GameState {
        p ?: return s
        val sid = s.pl.sel ?: return s
        val sp = data.species[sid] ?: return s
        val c = sp.cost
        if (s.pl.cur < c) return s
        val gp = p!!.toG(64f)
        if (gp !in s.map.bt) return s
        if (s.tw.values.any { it.gp == gp }) return s
        
        val species = data.species[sid]!!
        val firstAbility = species.abilities.firstOrNull()?.ability ?: Abilities.NO_ABILITY
        val levelUpMoves = species.learnset.levelUp(1)
        val initialMoves = levelUpMoves.map { entry ->
            data.moves[entry.moveId]?.let { mv ->
                MoveSlot(mv, mv.pp, mv.pp)
            }
        }.filterNotNull().take(4)
        
        val inst = TowerInstance(
            UUID.randomUUID().toString(),
            species,
            lvl = 1,
            ivs = IVs.random(),
            nat = Nature.values().random(),
            abil = firstAbility,
            moves = initialMoves
        )
        val tw = Tower(UUID.randomUUID().toString(), inst, p.toG(64f))
        return s.copy(pl = s.pl.copy(cur = s.pl.cur - c, placed = s.pl.placed + tw.id), tw = s.tw + (tw.id to tw))
    }

    private fun upgrade(s: GameState, p: FloatPos?, data: GameData): GameState {
        p ?: return s
        val gp = p.toG(64f)
        val e = s.tw.entries.find { it.value.gp == gp } ?: return s
        val t = e.value
        val nl = t.inst.lvl + 1
        if (nl > 100) return s
        val c = t.inst.sp.cost * nl / 10
        if (s.pl.cur < c) return s
        val ni = t.inst.withChanges(lvl = nl, exp = ExpCurve.forLvl(t.inst.sp.growth, nl))
        val ev = checkEvo(ni, data)
        val mv = learn(ev, nl, data)
        val nt = t.copy(inst = ev.copy(moves = mv), cd = 0f)
        return s.copy(pl = s.pl.copy(cur = s.pl.cur - c), tw = s.tw + (e.key to nt))
    }

    private fun sell(s: GameState, p: FloatPos?): GameState {
        p ?: return s
        val gp = p.toG(64f)
        val e = s.tw.entries.find { it.value.gp == gp } ?: return s
        val r = (e.value.inst.sp.cost * 0.7).toInt()
        return s.copy(pl = s.pl.copy(cur = s.pl.cur + r, placed = s.pl.placed - e.key), tw = s.tw - e.key)
    }

    private fun nextWave(s: GameState): GameState {
        if (s.cw >= s.map.waves.size) return s
        if (s.sq.isNotEmpty()) return s
        val w = s.map.waves[s.cw]
        return s.copy(cw = s.cw + 1, wp = 0f, wt = 0f, sq = buildQ(w, s.map))
    }

    internal fun restart(s: GameState): GameState {
        return GameState(
            map = s.map,
            pl = Player(cur = s.map.startCurrency, lives = s.map.startLives),
            spd = GameSpd.NORMAL
        )
    }

    private fun buildQ(w: Wave, m: MapData): List<SpawnTask> {
        val ts = mutableListOf<SpawnTask>()
        var d = 0f
        for (g in w.groups) {
            val sp = m.sp.getOrElse(g.pi) { m.sp.firstOrNull() ?: GridPos(0, 0) }
            for (i in 0 until g.cnt) {
                ts.add(SpawnTask(g.spId, g.lvl, g.pi, g.ivs, g.nat, g.abil, g.mvs, g.boss, d + i * g.intv))
            }
            d += g.cnt * g.intv
        }
        return ts.sortedBy { it.delay }
    }

    private fun updateWave(s: GameState, dt: Float): GameState {
        if (s.cw == 0 && s.sq.isEmpty()) return nextWave(s)
        var t = s.wt + dt
        val w = s.map.waves.getOrNull(s.cw - 1)
        // Advance wave early if queue is empty and no enemies remain
        if (w != null && s.sq.isEmpty() && s.en.isEmpty()) return nextWave(s.copy(wt = 0f))
        // Note: time-limit forced advance (t >= w.tl) removed as redundant;
        // wave only advances when queue and field are clear.
        return s.copy(wt = t)
    }

    private fun spawn(s: GameState, dt: Float, data: GameData): GameState {
        var q = s.sq.toMutableList()
        var es = s.en.toMutableMap()
        while (q.isNotEmpty() && q.first().delay <= 0) {
            val t = q.removeAt(0)
            val en = mkEn(t, s.map, data)
            en?.let { es[it.id] = it }
        }
        q = q.map { it.copy(delay = it.delay - dt) }.toMutableList()
        return s.copy(sq = q, en = es)
    }

    private fun mkEn(t: SpawnTask, m: MapData, data: GameData): Enemy? {
        val sp = m.sp.getOrElse(t.pi) { m.sp.firstOrNull() ?: GridPos(0, 0) }
        val spc = data.species[t.spId] ?: return null
        val st = StatCalculator.calc(spc.baseStats, t.ivs, EVs.ZERO, t.lvl, t.nat)
        // Speed: tiles per second, based on base Speed stat (0.5 - 3 tiles/sec)
        val speed = (st.speed / 100f).coerceIn(0.5f, 3.0f)
        return Enemy(
            UUID.randomUUID().toString(),
            t.spId, t.lvl, st.hp, st.hp,
            sp.toF() * 64f + FloatPos(32f, 32f), // start at tile center
            0, 0f, speed,
            boss = t.boss,
            ivs = t.ivs, nat = t.nat, abil = t.abil, mvs = t.mvs
        )
    }

    private fun moveEnemies(s: GameState, dt: Float): GameState {
        var es = s.en.toMutableMap()
        var pl = s.pl
        for ((id, e) in s.en) {
            var u = move(e, s.map, dt)
            // Check death first
            if (u.dead) {
                es.remove(id)
                val r = ((u.lvl * 10 + if (u.boss) 500 else 0) * u.rm).toInt()
                pl = pl.copy(cur = pl.cur + r, sc = pl.sc + (u.lvl * 10L))
                continue
            }
            // Then check goal
            if (reached(u, s.map)) {
                es.remove(id)
                pl = pl.copy(lives = max(0, pl.lives - 1))
                continue
            }
            es[id] = u
        }
        return s.copy(en = es, pl = pl)
    }

    private fun move(e: Enemy, m: MapData, dt: Float): Enemy {
        val p = getPath(m, e.pi)
        if (p.isEmpty()) return e
        var pos = e.pos
        var idx = e.pi
        var dist = e.spd * 64f * dt
        while (dist > 0 && idx < p.size) {
            val tp = p[idx].toF() * 64f + FloatPos(32f, 32f) // tile center offset
            val to = tp - pos
            val d = to.dist(FloatPos(0f, 0f))
            if (d <= dist) {
                pos = tp
                dist -= d
                idx++
            } else {
                pos += (to / d) * dist
                dist = 0f
            }
        }
        // Update pp with distance travelled this frame
        val movedDist = (pos - e.pos).dist(FloatPos(0f, 0f))
        return e.copy(pos = pos, pi = idx, pp = e.pp + movedDist)
    }

    private fun reached(e: Enemy, m: MapData): Boolean = e.pi >= getPath(m, e.pi).size

    private fun getPath(m: MapData, i: Int): List<GridPos> = m.pn

    private fun towers(s: GameState, dt: Float, data: GameData): GameState {
        var tw = s.tw.toMutableMap()
        var prj = s.prj.toMutableMap()
        for ((id, t) in s.tw) {
            var nt = t.copy(cd = max(0f, t.cd - dt))
            val tgt = findT(nt, s.en)
            if (tgt != null && nt.ready) {
                val p = fire(nt, tgt, s, data)
                p?.let {
                    prj[it.id] = it
                    nt = nt.copy(cd = nt.maxCd, tgt = tgt.id)
                }
            }
            tw[id] = nt
        }
        return s.copy(tw = tw, prj = prj)
    }

    private fun findT(t: Tower, es: Map<String, Enemy>): Enemy? {
        val inR = es.values.filter { it.hp > 0 && t.pp.dist(it.pos) <= t.rng }
        if (inR.isEmpty()) return null
        return when (t.tp) {
            TargetPriority.FIRST -> inR.maxByOrNull { it.pp + it.pi * 1000f }
            TargetPriority.LAST -> inR.minByOrNull { it.pp + it.pi * 1000f }
            TargetPriority.STRONGEST -> inR.maxByOrNull { it.hp }
            TargetPriority.WEAKEST -> inR.minByOrNull { it.hp }
            TargetPriority.CLOSEST -> inR.minByOrNull { t.pp.dist(it.pos) }
            TargetPriority.MOST_DANGEROUS -> inR.maxByOrNull { it.lvl * it.maxHp }
        }
    }

    private fun fire(t: Tower, tgt: Enemy, s: GameState, data: GameData): Projectile? {
        val ins = t.inst
        val mv = pick(ins, tgt, data)
        val spc = data.species[tgt.spId] ?: return null
        // Use enemy's actual IVs, nature, ability for accurate damage calculation
        val ei = tgt.toEnemyInstance(spc)
        val res = DamageCalculator.calc(ins, ei, mv, BattleContext())
        val col = typeCol(mv.type)
        // Projectile follows target's current position
        // Store damage but don't add to tower.totDmg here - only count on hit in projs()
        return Projectile(UUID.randomUUID().toString(), t.id, tgt.id, t.pp, t.pp, tgt.pos, ins.sp.projSpd * 64f, GameProjectileType.BASIC, col, res.dmg, mv, eff = res.eff, crit = res.crit)
    }

    private fun pick(ins: TowerInstance, tgt: Enemy, data: GameData): Move {
        val mvs = ins.moves.map { it.move }.filter { it.category != MoveCategory.STATUS }
        if (mvs.isEmpty()) return Move(id = 0, name = "Struggle", type = PokemonType.NORMAL, category = MoveCategory.PHYSICAL, power = 50, accuracy = 100, pp = 1, flags = setOf(MoveFlag.CONTACT))
        val spc = data.species[tgt.spId] ?: return mvs.first()
        val tts = spc.types
        val sc = mvs.map { m ->
            val te = TypeChart.getEffectiveness(m.type, tts)
            val bd = m.power ?: 0
            val sb = if (ins.cTypes.contains(m.type)) 1.5 else 1.0
            m to bd * te * sb
        }
        return sc.maxByOrNull { it.second }?.first ?: mvs.first()
    }

    private fun projs(s: GameState, dt: Float, data: GameData): GameState {
        var pr = s.prj.toMutableMap()
        var en = s.en.toMutableMap()
        var dn = s.dmgNums.toMutableList()
        var pt = s.parts.toMutableList()
        var tw = s.tw.toMutableMap()
        
        // Track enemies that die this tick to avoid double-counting kills
        val killedThisTick = mutableSetOf<String>()
        
        for ((id, p) in s.prj) {
            val t = en[p.tgt]
            // Follow target's current position
            var np = if (t != null) {
                val to = t.pos - p.pos
                val d = to.dist(FloatPos(0f, 0f))
                val md = p.spd * dt
                val newPos = if (d <= md) t.pos else p.pos + (to / d) * md
                p.copy(elapsed = p.elapsed + dt, pos = newPos, target = t.pos)
            } else {
                p.copy(elapsed = p.elapsed + dt)
            }
            val target = en[np.tgt]
            // Skip projectiles aimed at enemies that are already dead (0 HP) or killed this tick
            if (target == null || target.dead || killedThisTick.contains(np.tgt)) {
                pr.remove(id)
                continue
            }
            if (np.arrived) {
                val dmg = np.dmg
                val nt = target.copy(hp = max(0, target.hp - dmg))
                en[np.tgt] = nt
                // Use actual crit and effectiveness from projectile
                dn.add(DmgNum(UUID.randomUUID().toString(), target.pos, dmg, np.crit, np.eff))
                pt.addAll(hitParts(target.pos, np.col, np.mv.type))
                // Increment tower totDmg on hit (not on fire)
                val tower = tw[np.src]
                tower?.let { towerCopy ->
                    tw[np.src] = towerCopy.copy(totDmg = towerCopy.totDmg + dmg)
                }
                // Count kill only once per enemy
                if (nt.dead && !killedThisTick.contains(np.tgt)) {
                    killedThisTick.add(np.tgt)
                    tower?.let { towerCopy ->
                        tw[np.src] = towerCopy.copy(kills = towerCopy.kills + 1)
                    }
                }
                pr.remove(id)
            } else if (np.elapsed > 5f || target == null) pr.remove(id) else pr[id] = np
        }
        return s.copy(prj = pr, en = en, dmgNums = dn, parts = pt, tw = tw)
    }

    private fun mvProj(p: Projectile, dt: Float): FloatPos {
        val to = p.target - p.pos
        val d = to.dist(FloatPos(0f, 0f))
        val md = p.spd * dt
        return if (d <= md) p.target else p.pos + (to / d) * md
    }

    private fun status(s: GameState, dt: Float): GameState {
        // TODO: Implement status effects (burn, poison, paralysis, etc.)
        // - Process StatusEffInst on enemies/towers
        // - Apply damage over time
        // - Handle status removal/decay
        return s
    }

    private fun dmgNums(s: GameState, dt: Float): GameState = s.copy(dmgNums = s.dmgNums.filter { it.life < it.maxL }.map { it.copy(life = it.life + dt) })

    private fun parts(s: GameState, dt: Float): GameState = s.copy(parts = s.parts.filter { it.life < it.maxL }.map { it.copy(life = it.life + dt, pos = it.pos + it.vel * dt) })

    private fun hitParts(pos: FloatPos, col: Int, tp: PokemonType): List<Particle> = (0..7).map { i ->
        val a = (2 * Math.PI * i / 8).toFloat()
        val sp = 100f + Random.nextFloat() * 50f
        Particle(UUID.randomUUID().toString(), pos, FloatPos(kotlin.math.cos(a) * sp, kotlin.math.sin(a) * sp), col, 4f + Random.nextFloat() * 4f, type = ParticleType.SPARK)
    }

    private fun winLose(s: GameState): GameState {
        if (s.pl.lives <= 0) return s.copy(over = true, win = false)
        if (s.cw >= s.map.waves.size && s.en.isEmpty() && s.sq.isEmpty()) return s.copy(over = true, win = true)
        return s
    }

    private fun checkEvo(i: TowerInstance, data: GameData): TowerInstance {
        for (e in i.sp.evo.from(i.sp.id)) if (can(i, e)) {
            val evolved = data.species[e.to] ?: continue
            return i.copy(sp = evolved)
        }
        return i
    }

    private fun can(i: TowerInstance, e: EvolutionLink) = when (e.trigger) {
        EvolutionTrigger.LEVEL_UP -> {
            val minLevel = e.v?.toIntOrNull() ?: 1
            i.lvl >= minLevel
        }
        EvolutionTrigger.FRIENDSHIP -> i.fr >= (e.minH ?: 220)
        else -> false
    }

    private fun learn(i: TowerInstance, l: Int, data: GameData): List<MoveSlot> {
        val nm = i.sp.learnset.levelUp(l).filter { it.level == l }.map { entry ->
            data.moves[entry.moveId]?.let { mv ->
                MoveSlot(mv, mv.pp, mv.pp)
            }
        }.filterNotNull()
        var c = i.moves.toMutableList()
        for (m in nm) {
            if (c.size < 4) c.add(m) else c[0] = m
        }
        return c
    }

    private fun typeCol(t: PokemonType): Int = when (t) {
        PokemonType.NORMAL -> -5744520
        PokemonType.FIGHTING -> -4161496
        PokemonType.FLYING -> -5771280
        PokemonType.POISON -> -6283104
        PokemonType.GROUND -> -2000792
        PokemonType.ROCK -> -4710344
        PokemonType.BUG -> -5763040
        PokemonType.GHOST -> -9402216
        PokemonType.STEEL -> -4720432
        PokemonType.FIRE -> -1032144
        PokemonType.WATER -> -9971728
        PokemonType.GRASS -> -8890288
        PokemonType.ELECTRIC -> -121136
        PokemonType.PSYCHIC -> -626008
        PokemonType.ICE -> -655024
        PokemonType.DRAGON -> -9443080
        PokemonType.DARK -> -9402216
        PokemonType.FAIRY -> -1120852
        else -> -1
    }
}