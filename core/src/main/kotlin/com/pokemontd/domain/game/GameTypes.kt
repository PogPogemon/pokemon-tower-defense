package com.pokemontd.domain.game

import com.pokemontd.data.pokemon.*
import com.pokemontd.domain.battle.EnemyInstance
import com.pokemontd.domain.battle.StatCalculator
import kotlinx.serialization.Serializable
import kotlin.math.max

const val TILE_SIZE = 64f

@Serializable
data class GridPos(val x: Int, val y: Int) {
    operator fun plus(o: GridPos) = GridPos(x + o.x, y + o.y)
    operator fun minus(o: GridPos) = GridPos(x - o.x, y - o.y)
    fun dist(o: GridPos): Float = Math.hypot((x - o.x).toDouble(), (y - o.y).toDouble()).toFloat()
    fun toF() = FloatPos(x.toFloat(), y.toFloat())
}

@Serializable
data class FloatPos(val x: Float, val y: Float) {
    operator fun plus(o: FloatPos) = FloatPos(x + o.x, y + o.y)
    operator fun minus(o: FloatPos) = FloatPos(x - o.x, y - o.y)
    operator fun times(s: Float) = FloatPos(x * s, y * s)
    operator fun div(s: Float) = FloatPos(x / s, y / s)
    fun dist(o: FloatPos): Float = Math.hypot((x - o.x).toDouble(), (y - o.y).toDouble()).toFloat()
    fun toG(ts: Float = 64f): GridPos = GridPos((x / ts).toInt(), (y / ts).toInt())
}

@Serializable
data class Rect(val x: Float, val y: Float, val w: Float, val h: Float) {
    val l: Float get() = x
    val r: Float get() = x + w
    val t: Float get() = y
    val b: Float get() = y + h
    val c: FloatPos get() = FloatPos(x + w / 2, y + h / 2)
    fun has(p: FloatPos) = p.x in l..r && p.y in t..b
    fun hits(o: Rect) = l < o.r && r > o.l && t < o.b && b > o.t
}

enum class TargetPriority { FIRST, LAST, STRONGEST, WEAKEST, CLOSEST, MOST_DANGEROUS }
enum class ProjectileType { BASIC, BEAM, BALL, BULLET, ARC, HOMING, WAVE, RAIN, BURST, LASER, MELEE }

@Serializable
data class StatusEffInst(val cond: StatusCondition, var rem: Int, val src: String? = null, var st: Int = 1)

@Serializable
data class Projectile(
    val id: String, val src: String, val tgt: String, val start: FloatPos,
    var pos: FloatPos, val target: FloatPos, val spd: Float, val type: ProjectileType,
    val col: Int, val dmg: Int, val mv: Move, val eff: Effectiveness = Effectiveness.NEUTRAL,
    val crit: Boolean = false,
    var elapsed: Float = 0f, var hit: Boolean = false
) {
    val arrived: Boolean get() = pos.dist(target) < 8f || elapsed > 5f
}

@Serializable
data class Enemy(
    val id: String, val spId: Int, val lvl: Int, var hp: Int, val maxHp: Int,
    var pos: FloatPos, val pi: Int, var pp: Float, val spd: Float,
    val eff: List<StatusEffInst> = emptyList(), val ss: Map<Stat, Int> = emptyMap(),
    val boss: Boolean = false, val bp: Int = 0, val rm: Float = 1f,
    val ivs: IVs = IVs.ZERO, val nat: Nature = Nature.HARDY,
    val abil: Ability = Abilities.NO_ABILITY, val mvs: List<Move> = emptyList()
) {
    val hpPct: Float get() = if (maxHp > 0) hp.toFloat() / maxHp else 0f
    val dead: Boolean get() = hp <= 0
    val gp: GridPos get() = pos.toG()
    
    fun toEnemyInstance(spc: PokemonSpecies): EnemyInstance {
        val st = StatCalculator.calc(spc.baseStats, ivs, EVs.ZERO, lvl, nat)
        return EnemyInstance(
            sp = spc, lvl = lvl, ivs = ivs, evs = EVs.ZERO, nat = nat,
            abil = abil, ct = spc.types, hp = hp, maxHp = maxHp,
            df = st.defense, sd = st.specialDefense
        )
    }
}

@Serializable
data class Tower(
    val id: String, val inst: TowerInstance, val gp: GridPos,
    val tp: TargetPriority = TargetPriority.FIRST, var cd: Float = 0f,
    var tgt: String? = null, var totDmg: Long = 0, var kills: Int = 0
) {
    val pp: FloatPos get() = gp.toF() * 64f + FloatPos(32f, 32f)
    val rng: Float get() = inst.rng * 64f
    val atkSpd: Float get() = inst.atkSpd
    val maxCd: Float get() = 1f / atkSpd
    val ready: Boolean get() = cd <= 0f
    fun reset() { cd = maxCd }
    fun tick(dt: Float) { cd = max(0f, cd - dt) }
}

@Serializable
data class Wave(val num: Int, val groups: List<SpawnGroup>, val tl: Int = 60, val tm: Map<TerrainType, Float> = emptyMap())

@Serializable
data class SpawnGroup(
    val spId: Int, val lvl: Int, val cnt: Int, val intv: Float,
    val form: Formation = Formation.SINGLE, val pi: Int = 0,
    val ivs: IVs = IVs.ZERO, val nat: Nature = Nature.HARDY,
    val abil: Ability = Abilities.NO_ABILITY, val mvs: List<Move> = emptyList(),
    val boss: Boolean = false
)

enum class Formation { SINGLE, LINE, CLUSTER, SPLIT, V }

@Serializable
data class TerrainTile(
    val x: Int,
    val y: Int,
    val type: TerrainType
)

@Serializable
data class MapData(
    val id: String, val name: String, val w: Int, val h: Int, val ts: Float = 64f,
    val sp: List<GridPos> = emptyList(), val gp: List<GridPos> = emptyList(),
    val pn: List<GridPos> = emptyList(), val bt: List<GridPos> = emptyList(),
    val ter: List<TerrainTile> = emptyList(), val bg: String = "",
    val waves: List<Wave> = emptyList(),
    // Campaign map fields
    val x: Float = 0f, val y: Float = 0f,
    val connections: List<String> = emptyList(),
    val requires: List<String> = emptyList(),
    val stars: Int = 0,
    val rewardCurrency: Int = 0,
    val unlockTower: Int? = null,
    val description: String = "",
    val startCurrency: Int = 500,
    val startLives: Int = 20
)

enum class TerrainType(val n: String, val msm: Float = 1f, val db: Float = 1f, val tb: PokemonType? = null) {
    NORMAL("Normal"),
    GRASS("Grass", tb = PokemonType.GRASS),
    WATER("Water", msm = 0.7f, tb = PokemonType.WATER),
    ROCK("Rock", db = 1.2f, tb = PokemonType.ROCK),
    SAND("Sand", msm = 0.8f, tb = PokemonType.GROUND),
    LAVA("Lava", msm = 0.5f, tb = PokemonType.FIRE),
    ICE("Ice", msm = 1.2f, tb = PokemonType.ICE),
    ELECTRIC("Electric", tb = PokemonType.ELECTRIC),
    PSYCHIC("Psychic", tb = PokemonType.PSYCHIC),
    FAIRY("Fairy", tb = PokemonType.FAIRY),
    HOLY("Holy", db = 1.1f, tb = PokemonType.FAIRY),
    DARK("Dark", tb = PokemonType.DARK),
    VOID("Void", msm = 1.5f)
}

@Serializable
data class Player(val cur: Int = 1000, val lives: Int = 20, val maxL: Int = 20, val sc: Long = 0, val sel: Int? = null, val placed: List<String> = emptyList())

@Serializable
data class InputState(
    val tap: FloatPos? = null, val ds: FloatPos? = null, val dc: FloatPos? = null,
    val dd: FloatPos? = null, val drag: Boolean = false, val pz: Float = 1f,
    val ua: UiAction? = null, val cam: FloatPos = FloatPos(0f, 0f)
)

enum class UiAction { PLACE, UPGRADE, SELL, SPD1, SPD2, SPD3, PAUSE, RESUME, RESTART, NEXT, MENU_OPEN, MENU_CLOSE }
enum class GameSpd(val m: Float) { PAUSED(0f), NORMAL(1f), FAST(2f), FASTEST(3f) }

@Serializable
data class GameState(
    val map: MapData, val pl: Player, val tw: Map<String, Tower> = emptyMap(),
    val en: Map<String, Enemy> = emptyMap(), val prj: Map<String, Projectile> = emptyMap(),
    val cw: Int = 0, val wp: Float = 0f, val wt: Float = 0f,
    val sq: List<SpawnTask> = emptyList(), val spd: GameSpd = GameSpd.NORMAL,
    val over: Boolean = false, val win: Boolean = false, val gt: Float = 0f,
    val dmgNums: List<DmgNum> = emptyList(), val parts: List<Particle> = emptyList()
)

@Serializable
data class SpawnTask(
    val spId: Int, val lvl: Int, val pi: Int, val ivs: IVs, val nat: Nature,
    val abil: Ability, val mvs: List<Move>, val boss: Boolean, val delay: Float
)

@Serializable
data class DmgNum(val id: String, val pos: FloatPos, val amt: Int, val crit: Boolean, val eff: Effectiveness, var life: Float = 0f, val maxL: Float = 1.5f, val col: Int = -1)

@Serializable
data class Particle(val id: String, val pos: FloatPos, val vel: FloatPos, val col: Int, val sz: Float, var life: Float = 0f, val maxL: Float = 0.5f, val type: ParticleType = ParticleType.SPARK)

enum class ParticleType { SPARK, SMOKE, EXPLOSION, HEAL, BUFF, DEBUFF, CRIT, MISS }