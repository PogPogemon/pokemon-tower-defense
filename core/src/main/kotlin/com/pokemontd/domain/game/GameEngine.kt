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
        if (s.over || s.spd == GameSpd.PAUSED) return s.copy(gt = s.gt + dt)
        val sm = s.spd.m
        val sdt = dt * sm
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
                    if (towerId != null) ns else ns  // For now just acknowledge, selection stored in UI layer
                }
                UiAction.SPD1 -> ns.copy(spd = GameSpd.NORMAL)
                UiAction.SPD2 -> ns.copy(spd = GameSpd.FAST)
                UiAction.SPD3 -> ns.copy(spd = GameSpd.FASTEST)
                UiAction.PAUSE -> ns.copy(spd = GameSpd.PAUSED)
                UiAction.RESUME -> ns.copy(spd = GameSpd.NORMAL)
                UiAction.NEXT -> nextWave(ns)
                UiAction.RESTART -> restart(s)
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
        val ni = t.inst.copy(lvl = nl, exp = ExpCurve.forLvl(t.inst.sp.growth, nl))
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

    private fun restart(s: GameState): GameState {
        return GameState(
            map = s.map,
            pl = Player(cur = s.map.waves.firstOrNull()?.groups?.sumOf { it.spId * 10 } ?: 1000),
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
        if (w != null && t >= w.tl && s.sq.isEmpty() && s.en.isEmpty()) return nextWave(s.copy(wt = 0f))
        return s.copy(wt = t)
    }

    private fun spawn(s: GameState, dt: Float, data: GameData): GameState {
        var q = s.sq.toMutableList()
        var es = s.en.toMutableMap()
        while (q.isNotEmpty() && q.first().delay <= 0) {
            val t = q.removeAt(0)
            val en = mkEn(t, s.map, data)
            es[en.id] = en
        }
        q = q.map { it.copy(delay = it.delay - dt) }.toMutableList()
        return s.copy(sq = q, en = es)
    }

    private fun mkEn(t: SpawnTask, m: MapData, data: GameData): Enemy {
        val sp = m.sp.getOrElse(t.pi) { m.sp.firstOrNull() ?: GridPos(0, 0) }
        val spc = data.species[t.spId]!!
        val st = StatCalculator.calc(spc.baseStats, t.ivs, EVs.ZERO, t.lvl, t.nat)
        val defenseStats = StatCalculator.calc(spc.baseStats, t.ivs, EVs.ZERO, t.lvl, t.nat)
        return Enemy(
            UUID.randomUUID().toString(),
            t.spId, t.lvl, st.hp, st.hp,
            sp.toF() * 64f, 0, 0f, 1.5f,
            boss = t.boss
        ).copy(
            // We'll compute defense on the fly in DamageCalculator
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
                val r = (u.lvl * 10 + if (u.boss) 500 else 0) * u.rm.toInt()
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
            val tp = p[idx].toF() * 64f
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
        return e.copy(pos = pos, pi = idx)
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
                prj[p.id] = p
                nt = nt.copy(cd = nt.maxCd, tgt = tgt.id, totDmg = nt.totDmg + p.dmg)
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

    private fun fire(t: Tower, tgt: Enemy, s: GameState, data: GameData): Projectile {
        val ins = t.inst
        val mv = pick(ins, tgt, data)
        val spc = data.species[tgt.spId]!!
        val enemyStats = StatCalculator.calc(spc.baseStats, IVs.ZERO, EVs.ZERO, tgt.lvl, Nature.HARDY)
        val ei = EnemyInstance(
            spc, tgt.lvl, IVs.ZERO, EVs.ZERO, Nature.HARDY, Abilities.NO_ABILITY,
            spc.types, tgt.hp, tgt.maxHp, enemyStats.defense, enemyStats.specialDefense
        )
        val res = DamageCalculator.calc(ins, ei, mv, BattleContext())
        val col = typeCol(mv.type)
        return Projectile(UUID.randomUUID().toString(), t.id, tgt.id, t.pp, t.pp, tgt.pos, ins.sp.projSpd * 64f, GameProjectileType.BASIC, col, res.dmg, mv)
    }

    private fun pick(ins: TowerInstance, tgt: Enemy, data: GameData): Move {
        val mvs = ins.moves.map { it.move }.filter { it.category != MoveCategory.STATUS }
        if (mvs.isEmpty()) return Move(id = 0, name = "Struggle", type = PokemonType.NORMAL, category = MoveCategory.PHYSICAL, power = 50, accuracy = 100, pp = 1, flags = setOf(MoveFlag.CONTACT))
        val spc = data.species[tgt.spId]!!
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
        for ((id, p) in s.prj) {
            var np = p.copy(elapsed = p.elapsed + dt, pos = mvProj(p, dt))
            val t = en[p.tgt]
            if (t != null && np.arrived) {
                val nt = t.copy(hp = max(0, t.hp - p.dmg))
                en[p.tgt] = nt
                dn.add(DmgNum(UUID.randomUUID().toString(), t.pos, p.dmg, false, Effectiveness.NEUTRAL))
                pt.addAll(hitParts(t.pos, p.col, p.mv.type))
                pr.remove(id)
            } else if (np.elapsed > 5f || t == null) pr.remove(id) else pr[id] = np
        }
        return s.copy(prj = pr, en = en, dmgNums = dn, parts = pt)
    }

    private fun mvProj(p: Projectile, dt: Float): FloatPos {
        val to = p.target - p.pos
        val d = to.dist(FloatPos(0f, 0f))
        val md = p.spd * dt
        return if (d <= md) p.target else p.pos + (to / d) * md
    }

    private fun status(s: GameState, dt: Float): GameState = s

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
        for (e in i.sp.evo.from(i.sp.id)) if (can(i, e)) return i.copy(sp = data.species[e.to]!!)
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