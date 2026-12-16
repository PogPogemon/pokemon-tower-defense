#!/usr/bin/env python3
"""Generate all core module files for Pokemon Tower Defense - CLEAN VERSION"""

import os

CORE_DIR = r"C:\Users\pogpo\OneDrive\Documents\Default Project\pokemon-td\core\src\main\kotlin\com\pokemontd"

FILES = {
    "data/pokemon/PokemonType.kt": """package com.pokemontd.data.pokemon

import kotlinx.serialization.Serializable

@Serializable
enum class PokemonType(val id: Int, val displayName: String, val iconName: String) {
    NORMAL(1, "Normal", "type_normal"),
    FIGHTING(2, "Fighting", "type_fighting"),
    FLYING(3, "Flying", "type_flying"),
    POISON(4, "Poison", "type_poison"),
    GROUND(5, "Ground", "type_ground"),
    ROCK(6, "Rock", "type_rock"),
    BUG(7, "Bug", "type_bug"),
    GHOST(8, "Ghost", "type_ghost"),
    STEEL(9, "Steel", "type_steel"),
    FIRE(10, "Fire", "type_fire"),
    WATER(11, "Water", "type_water"),
    GRASS(12, "Grass", "type_grass"),
    ELECTRIC(13, "Electric", "type_electric"),
    PSYCHIC(14, "Psychic", "type_psychic"),
    ICE(15, "Ice", "type_ice"),
    DRAGON(16, "Dragon", "type_dragon"),
    DARK(17, "Dark", "type_dark"),
    FAIRY(18, "Fairy", "type_fairy");

    companion object {
        private val byId = values().associateBy { it.id }
        private val byName = values().associateBy { it.displayName.lowercase() }
        fun fromId(id: Int): PokemonType? = byId[id]
        fun fromName(name: String): PokemonType? = byName[name.lowercase()]
        val all: List<PokemonType> = values().toList()
    }
}

enum class MoveCategory { PHYSICAL, SPECIAL, STATUS }
enum class MoveTarget { SELECTED_POKEMON_ME_FIRST, ALL_OTHER_POKEMON, ALL_POKEMON, USER, USER_OR_ALLY, RANDOM_OPPONENT, ALL_ALLIES, ALLY }
enum class Effectiveness(val multiplier: Double) {
    IMMUNE(0.0), NOT_VERY_EFFECTIVE_4X(0.25), NOT_VERY_EFFECTIVE_2X(0.5), NEUTRAL(1.0), SUPER_EFFECTIVE_2X(2.0), SUPER_EFFECTIVE_4X(4.0);
    companion object { fun fromMultiplier(m: Double): Effectiveness = when { m == 0.0 -> IMMUNE; m == 0.25 -> NOT_VERY_EFFECTIVE_4X; m == 0.5 -> NOT_VERY_EFFECTIVE_2X; m == 1.0 -> NEUTRAL; m == 2.0 -> SUPER_EFFECTIVE_2X; m == 4.0 -> SUPER_EFFECTIVE_4X; else -> throw IllegalArgumentException("Unknown: $m") } }
}""",

    "data/pokemon/TypeChart.kt": """package com.pokemontd.data.pokemon

object TypeChart {
    private val CHART: Array<DoubleArray> = Array(18) { DoubleArray(18) { 1.0 } }.apply {
        this[0][7] = 0.0; this[0][8] = 0.5; this[0][16] = 0.5
        this[1][0] = 2.0; this[1][3] = 0.5; this[1][2] = 0.5; this[1][6] = 0.5; this[1][7] = 0.0; this[1][8] = 2.0; this[1][11] = 2.0; this[1][14] = 2.0; this[1][15] = 2.0; this[1][17] = 0.5
        this[2][1] = 2.0; this[2][6] = 2.0; this[2][11] = 2.0; this[2][5] = 0.5; this[2][4] = 0.0; this[2][8] = 0.5; this[2][13] = 0.5
        this[3][11] = 2.0; this[3][17] = 2.0; this[3][6] = 0.5; this[3][8] = 0.0; this[3][7] = 0.5; this[3][4] = 0.5; this[3][5] = 0.5; this[3][3] = 0.5
        this[4][8] = 2.0; this[4][10] = 2.0; this[4][13] = 2.0; this[4][11] = 0.5; this[4][6] = 0.5; this[4][2] = 0.0
        this[5][2] = 2.0; this[5][10] = 2.0; this[5][6] = 2.0; this[5][14] = 2.0; this[5][1] = 0.5; this[5][4] = 0.5; this[5][8] = 0.5
        this[6][11] = 2.0; this[6][14] = 2.0; this[6][16] = 2.0; this[6][1] = 0.5; this[6][2] = 0.5; this[6][10] = 0.5; this[6][7] = 0.5; this[6][8] = 0.5; this[6][3] = 0.5; this[6][17] = 0.5
        this[7][7] = 2.0; this[7][14] = 2.0; this[7][0] = 0.0; this[7][16] = 0.5
        this[8][14] = 2.0; this[8][11] = 2.0; this[8][17] = 2.0; this[8][8] = 0.5; this[8][10] = 0.5; this[8][4] = 0.5; this[8][13] = 0.5
        this[9][6] = 2.0; this[9][8] = 2.0; this[9][11] = 2.0; this[9][14] = 2.0; this[9][5] = 0.5; this[9][10] = 0.5; this[9][4] = 0.5; this[9][15] = 0.5
        this[10][10] = 2.0; this[10][4] = 2.0; this[10][5] = 2.0; this[10][11] = 0.5; this[10][13] = 0.5; this[10][15] = 0.5
        this[11][10] = 2.0; this[11][4] = 2.0; this[11][5] = 2.0; this[11][2] = 0.5; this[11][10] = 0.5; this[11][6] = 0.5; this[11][3] = 0.5; this[11][8] = 0.5; this[11][14] = 0.5; this[11][15] = 0.5
        this[12][10] = 2.0; this[12][2] = 2.0; this[12][11] = 0.5; this[12][13] = 0.0; this[12][15] = 0.5; this[12][8] = 0.5
        this[13][1] = 2.0; this[13][3] = 2.0; this[13][8] = 0.5; this[13][14] = 0.5; this[13][16] = 0.0
        this[14][2] = 2.0; this[14][4] = 2.0; this[14][11] = 2.0; this[14][15] = 2.0; this[14][8] = 0.5; this[14][10] = 0.5; this[14][14] = 0.5
        this[15][15] = 2.0; this[15][8] = 0.5; this[15][17] = 0.0
        this[16][7] = 2.0; this[16][14] = 2.0; this[16][1] = 0.5; this[16][16] = 0.5; this[16][17] = 0.5
        this[17][1] = 2.0; this[17][15] = 2.0; this[17][16] = 2.0; this[17][10] = 0.5; this[17][3] = 0.5; this[17][8] = 0.5
    }

    fun getEffectiveness(attacker: PokemonType, defenderTypes: List<PokemonType>): Double = defenderTypes.map { CHART[attacker.id - 1][it.id - 1] }.fold(1.0) { a, b -> a * b }
    fun getEffectiveness(attacker: PokemonType, defender: PokemonType): Double = CHART[attacker.id - 1][defender.id - 1]
    fun getEffectivenessEnum(attacker: PokemonType, defenderTypes: List<PokemonType>): Effectiveness = Effectiveness.fromMultiplier(getEffectiveness(attacker, defenderTypes))
    fun isSuperEffective(attacker: PokemonType, defenderTypes: List<PokemonType>): Boolean = getEffectiveness(attacker, defenderTypes) > 1.0
    fun isNotVeryEffective(attacker: PokemonType, defenderTypes: List<PokemonType>): Boolean = getEffectiveness(attacker, defenderTypes) in 0.0..1.0
    fun isImmune(attacker: PokemonType, defenderTypes: List<PokemonType>): Boolean = getEffectiveness(attacker, defenderTypes) == 0.0
}""",

    "data/pokemon/Stats.kt": """package com.pokemontd.data.pokemon

import kotlinx.serialization.Serializable

@Serializable
data class BaseStats(val hp: Int, val attack: Int, val defense: Int, val specialAttack: Int, val specialDefense: Int, val speed: Int) {
    val total: Int get() = hp + attack + defense + specialAttack + specialDefense + speed
    operator fun get(s: Stat): Int = when (s) {
        Stat.HP -> hp; Stat.ATTACK -> attack; Stat.DEFENSE -> defense
        Stat.SPECIAL_ATTACK -> specialAttack; Stat.SPECIAL_DEFENSE -> specialDefense; Stat.SPEED -> speed
    }
    fun toMap(): Map<Stat, Int> = mapOf(
        Stat.HP to hp, Stat.ATTACK to attack, Stat.DEFENSE to defense,
        Stat.SPECIAL_ATTACK to specialAttack, Stat.SPECIAL_DEFENSE to specialDefense, Stat.SPEED to speed
    )
}

@Serializable
data class IVs(val hp: Int = 0, val attack: Int = 0, val defense: Int = 0, val specialAttack: Int = 0, val specialDefense: Int = 0, val speed: Int = 0) {
    companion object { val ZERO = IVs(0,0,0,0,0,0); val PERFECT = IVs(31,31,31,31,31,31); fun random(): IVs = IVs((0..31).random(), (0..31).random(), (0..31).random(), (0..31).random(), (0..31).random(), (0..31).random()) }
    operator fun get(s: Stat): Int = when (s) { Stat.HP -> hp; Stat.ATTACK -> attack; Stat.DEFENSE -> defense; Stat.SPECIAL_ATTACK -> specialAttack; Stat.SPECIAL_DEFENSE -> specialDefense; Stat.SPEED -> speed }
    val total: Int get() = hp + attack + defense + specialAttack + specialDefense + speed
    val percentPerfect: Double get() = total / (31.0 * 6) * 100
}

@Serializable
data class EVs(val hp: Int = 0, val attack: Int = 0, val defense: Int = 0, val specialAttack: Int = 0, val specialDefense: Int = 0, val speed: Int = 0) {
    companion object { val ZERO = EVs(0,0,0,0,0,0) }
    operator fun get(s: Stat): Int = when (s) { Stat.HP -> hp; Stat.ATTACK -> attack; Stat.DEFENSE -> defense; Stat.SPECIAL_ATTACK -> specialAttack; Stat.SPECIAL_DEFENSE -> specialDefense; Stat.SPEED -> speed }
    val allStats: List<Int> get() = listOf(hp, attack, defense, specialAttack, specialDefense, speed)
    val total: Int get() = allStats.sum()
}

enum class Stat { HP, ATTACK, DEFENSE, SPECIAL_ATTACK, SPECIAL_DEFENSE, SPEED }

enum class Nature(val inc: Stat?, val dec: Stat?) {
    HARDY(null,null), LONELY(Stat.ATTACK,Stat.DEFENSE), BRAVE(Stat.ATTACK,Stat.SPEED), ADAMANT(Stat.ATTACK,Stat.SPECIAL_ATTACK), NAUGHTY(Stat.ATTACK,Stat.SPECIAL_DEFENSE),
    BOLD(Stat.DEFENSE,Stat.ATTACK), DOCILE(null,null), RELAXED(Stat.DEFENSE,Stat.SPEED), IMPISH(Stat.DEFENSE,Stat.SPECIAL_ATTACK), LAX(Stat.DEFENSE,Stat.SPECIAL_DEFENSE),
    TIMID(Stat.SPEED,Stat.ATTACK), HASTY(Stat.SPEED,Stat.DEFENSE), SERIOUS(null,null), JOLLY(Stat.SPEED,Stat.SPECIAL_ATTACK), NAIVE(Stat.SPEED,Stat.SPECIAL_DEFENSE),
    MODEST(Stat.SPECIAL_ATTACK,Stat.ATTACK), MILD(Stat.SPECIAL_ATTACK,Stat.DEFENSE), QUIET(Stat.SPECIAL_ATTACK,Stat.SPEED), BASHFUL(null,null),
    RASH(Stat.SPECIAL_ATTACK,Stat.SPECIAL_DEFENSE), CALM(Stat.SPECIAL_DEFENSE,Stat.ATTACK), GENTLE(Stat.SPECIAL_DEFENSE,Stat.DEFENSE), SASSY(Stat.SPECIAL_DEFENSE,Stat.SPEED),
    CAREFUL(Stat.SPECIAL_DEFENSE,Stat.SPECIAL_ATTACK), QUIRKY(null,null)
    { fun mult(s: Stat) = when { s == inc -> 1.1; s == dec -> 0.9; else -> 1.0 } }
    
    companion object {
        fun random(): Nature = values().random()
    }
}

@Serializable
data class CalculatedStats(val hp: Int, val attack: Int, val defense: Int, val specialAttack: Int, val specialDefense: Int, val speed: Int) {
    operator fun get(s: Stat): Int = when (s) {
        Stat.HP -> hp; Stat.ATTACK -> attack; Stat.DEFENSE -> defense
        Stat.SPECIAL_ATTACK -> specialAttack; Stat.SPECIAL_DEFENSE -> specialDefense; Stat.SPEED -> speed
    }
}""",

    "data/pokemon/Move.kt": """package com.pokemontd.data.pokemon

import kotlinx.serialization.Serializable

sealed interface MoveEffect { val chance: Double }
@Serializable data class StatusEffect(override val chance: Double = 1.0, val status: StatusCondition) : MoveEffect
@Serializable data class StatStageChange(override val chance: Double = 1.0, val target: StatStageTarget, val stat: Stat, val stages: Int) : MoveEffect
@Serializable data class MultiHit(override val chance: Double = 1.0, val minHits: Int, val maxHits: Int) : MoveEffect
@Serializable data class Recoil(override val chance: Double = 1.0, val fraction: Double) : MoveEffect
@Serializable data class Drain(override val chance: Double = 1.0, val fraction: Double) : MoveEffect
@Serializable data class Flinch(override val chance: Double) : MoveEffect
@Serializable data class CriticalHit(override val chance: Double = 1.0, val stageBoost: Int = 1) : MoveEffect
@Serializable data class Priority(override val chance: Double = 1.0, val priority: Int) : MoveEffect
@Serializable data class ForceSwitch(override val chance: Double) : MoveEffect
@Serializable data class Heal(override val chance: Double = 1.0, val fraction: Double) : MoveEffect
@Serializable data class CureStatus(override val chance: Double = 1.0) : MoveEffect
@Serializable data class Protect(override val chance: Double = 1.0) : MoveEffect
@Serializable data class WeatherChange(override val chance: Double = 1.0, val weather: Weather, val duration: Int = 5) : MoveEffect
@Serializable data class TerrainChange(override val chance: Double = 1.0, val terrain: Terrain, val duration: Int = 5) : MoveEffect
@Serializable data class StatReset(override val chance: Double = 1.0, val target: StatStageTarget) : MoveEffect
@Serializable data class Transform(override val chance: Double = 1.0) : MoveEffect
@Serializable data class Ohko(override val chance: Double) : MoveEffect
@Serializable data class Trap(override val chance: Double = 1.0, val turns: Int = 4) : MoveEffect
@Serializable data class Confusion(override val chance: Double) : MoveEffect
@Serializable data class Attraction(override val chance: Double) : MoveEffect
@Serializable data class MirrorMove(override val chance: Double = 1.0) : MoveEffect
@Serializable data class Metronome(override val chance: Double = 1.0) : MoveEffect
@Serializable data class Custom(override val chance: Double = 1.0, val effectId: String, val params: Map<String, Double>) : MoveEffect

enum class StatusCondition(val shortName: String, val icon: String) {
    NONE("—","none"), BURN("BRN","burn"), FREEZE("FRZ","freeze"), PARALYSIS("PAR","paralysis"),
    POISON("PSN","poison"), BADLY_POISONED("TOX","toxic"), SLEEP("SLP","sleep"), FAINT("FNT","faint")
}
enum class VolatileStatus { CONFUSION, ATTRACTION, TRAPPED, LEECH_SEED, NIGHTMARE, CURSE, TAUNT, ENCORE, DISABLE, SUBSTITUTE, PROTECT, REFLECT, LIGHT_SCREEN, SAFEGUARD, MIST, TAILWIND, LUCKY_CHANT, MAGIC_COAT, MAGIC_ROOM, WONDER_ROOM, TRICK_ROOM, GRAVITY, ION_DELUGE, FAIRY_LOCK }
enum class StatStageTarget { USER, TARGET, ALL_ALLIES, ALL_OPPONENTS, ALL }
enum class Weather(val displayName: String, val icon: String) { NONE("None","none"), RAIN("Rain","rain"), HARSH_SUNLIGHT("Harsh Sunlight","sun"), SANDSTORM("Sandstorm","sand"), HAIL("Hail","hail"), STRONG_WINDS("Strong Winds","wind"), SHADOWY_AURA("Shadowy Aura","shadow") }
enum class Terrain(val displayName: String, val icon: String) { NONE("None","none"), ELECTRIC("Electric Terrain","electric"), GRASSY("Grassy Terrain","grassy"), MISTY("Misty Terrain","misty"), PSYCHIC("Psychic Terrain","psychic") }

@Serializable
data class Move(
    val id: Int, val name: String, val type: PokemonType, val category: MoveCategory,
    val power: Int?, val accuracy: Int?, val pp: Int, val priority: Int = 0,
    val target: MoveTarget = MoveTarget.SELECTED_POKEMON_ME_FIRST,
    val effects: List<MoveEffect> = emptyList(), val flags: Set<MoveFlag> = emptySet(),
    val description: String = "", val shortDescription: String = "", val gen: Int = 1,
    val isContact: Boolean = false, val isPunch: Boolean = false, val isBite: Boolean = false,
    val isPulse: Boolean = false, val isSound: Boolean = false, val isWind: Boolean = false,
    val projectileType: ProjectileType = ProjectileType.BASIC, val projectileColor: Int = 0xFFFFFFFF.toInt(),
    val projectileSpeed: Float = 1.0f, val aiWeight: Double = 1.0, val aiRole: MoveAIRole = MoveAIRole.DAMAGE
)

enum class MoveFlag { CONTACT, CHARGE, RECHARGE, PROTECT_IGNORE, MIRROR_MOVE, SNATCH, KINGS_ROCK, PUNCH, BITE, SOUND, PULSE, BALL_BOMB, WIND, GRAVITY_BLOCKED, HEAL_BLOCKED, THAW_USER, HIGH_CRIT, ALWAYS_CRIT, OHKO, SELF_DESTRUCT, TARGET_ALL, TARGET_ALLY, TARGET_RANDOM }
enum class ProjectileType { BASIC, BEAM, BALL, BULLET, ARC, HOMING, WAVE, RAIN, BURST, LASER, MELEE }
enum class MoveAIRole { DAMAGE, COVERAGE, STATUS, STAT_BOOST, STAT_DROP, HEAL, PROTECT, PRIORITY, REVENGE, SETUP, UTILITY }

@Serializable
data class MoveSlot(val move: Move, var currentPP: Int, val maxPP: Int, var ppUps: Int = 0) {
    val ppWithUps: Int get() = maxPP + (maxPP / 5 * ppUps)
    fun canUse(): Boolean = currentPP > 0
    fun usePP(amount: Int = 1): Boolean { if (currentPP >= amount) { currentPP -= amount; return true } return false }
    fun restorePP(amount: Int) { currentPP = minOf(currentPP + amount, ppWithUps) }
    fun restoreAll() { currentPP = ppWithUps }
}

@Serializable
data class LearnsetEntry(val moveId: Int, val method: LearnMethod, val level: Int? = null, val tmNum: Int? = null, val egg: Boolean = false, val tutor: Boolean = false, val preEvo: Boolean = false)

enum class LearnMethod { LEVEL_UP, TM, EGG, TUTOR, EVOLUTION, EVENT, PRE_EVOLUTION }

@Serializable
data class Learnset(val entries: List<LearnsetEntry>) {
    fun levelUp(max: Int = 100): List<LearnsetEntry> = entries.filter { it.method == LearnMethod.LEVEL_UP && (it.level ?: 0) <= max }.sortedBy { it.level ?: 0 }
    fun tms() = entries.filter { it.method == LearnMethod.TM }
    fun eggs() = entries.filter { it.method == LearnMethod.EGG }
    fun tutors() = entries.filter { it.method == LearnMethod.TUTOR }
}""",

    "data/pokemon/Ability.kt": """package com.pokemontd.data.pokemon

import kotlinx.serialization.Serializable

@Serializable
data class Ability(
    val id: Int, val name: String, val description: String, val shortDescription: String,
    val isHidden: Boolean = false, val gen: Int = 1,
    val category: AbilityCategory = AbilityCategory.PASSIVE,
    val triggers: Set<AbilityTrigger> = emptySet(),
    val params: Map<String, Double> = emptyMap()
)

enum class AbilityCategory { PASSIVE, ON_HIT, ON_DAMAGED, ON_STATUS, ON_WEATHER, ON_TERRAIN, ON_STAT_CHANGE, ON_FAINT, ON_SWITCH, CONDITIONAL }
enum class AbilityTrigger { ON_ATTACK, ON_HIT, ON_DAMAGE_TAKEN, ON_KILL, ON_WAVE_START, ON_WAVE_END, ON_LOW_HP, ON_STATUS_INFLICTED, ON_STAT_BOOST, ON_STAT_DROP, ON_CRITICAL_HIT, ON_SUPER_EFFECTIVE, ON_NOT_VERY_EFFECTIVE }

object Abilities {
    val NO_ABILITY = Ability(0, "None", "No ability.", "No ability.")
    val INTIMIDATE = Ability(22, "Intimidate", "Lowers the Attack of all adjacent opponents by 1 stage on entry.", "Lowers foes' Attack on entry.", category = AbilityCategory.ON_SWITCH, triggers = setOf(AbilityTrigger.ON_WAVE_START), params = mapOf("stages" to -1.0, "target" to 1.0, "stat" to 1.0))
    val HUGE_POWER = Ability(37, "Huge Power", "Doubles the Pokemon's Attack stat.", "Doubles Attack.", category = AbilityCategory.PASSIVE, params = mapOf("attack_multiplier" to 2.0))
    val PURE_POWER = Ability(74, "Pure Power", "Doubles the Pokemon's Attack stat.", "Doubles Attack.", category = AbilityCategory.PASSIVE, params = mapOf("attack_multiplier" to 2.0))
    val LEVITATE = Ability(26, "Levitate", "Gives immunity to Ground-type moves.", "Ground immunity.", category = AbilityCategory.PASSIVE, params = mapOf("immune_type" to 5.0))
    val WONDER_GUARD = Ability(25, "Wonder Guard", "Only super-effective moves can damage this Pokemon.", "Only super-effective hits.", category = AbilityCategory.CONDITIONAL, params = mapOf("only_super_effective" to 1.0))
    val FLASH_FIRE = Ability(18, "Flash Fire", "Powers up Fire-type moves by 50% when hit by a Fire-type move. Fire immunity.", "Absorbs Fire, boosts Fire moves.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), params = mapOf("absorb_type" to 10.0, "boost_multiplier" to 1.5))
    val WATER_ABSORB = Ability(11, "Water Absorb", "Restores 1/4 max HP when hit by a Water-type move.", "Heals from Water moves.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), params = mapOf("absorb_type" to 11.0, "heal_fraction" to 0.25))
    val VOLT_ABSORB = Ability(10, "Volt Absorb", "Restores 1/4 max HP when hit by an Electric-type move.", "Heals from Electric moves.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), params = mapOf("absorb_type" to 13.0, "heal_fraction" to 0.25))
    val MOTOR_DRIVE = Ability(78, "Motor Drive", "Raises Speed by 1 stage when hit by an Electric-type move.", "Electric raises Speed.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), params = mapOf("absorb_type" to 13.0, "speed_stages" to 1.0))
    val LIGHTNING_ROD = Ability(32, "Lightning Rod", "Draws Electric-type moves to itself. Raises Sp. Atk by 1 stage when hit.", "Draws Electric, boosts Sp. Atk.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), params = mapOf("draw_type" to 13.0, "spatk_stages" to 1.0))
    val STORM_DRAIN = Ability(114, "Storm Drain", "Draws Water-type moves to itself. Raises Sp. Atk by 1 stage when hit.", "Draws Water, boosts Sp. Atk.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), params = mapOf("draw_type" to 11.0, "spatk_stages" to 1.0))
    val SAP_SIPPER = Ability(148, "Sap Sipper", "Draws Grass-type moves to itself. Raises Attack by 1 stage when hit.", "Draws Grass, boosts Attack.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), params = mapOf("draw_type" to 12.0, "attack_stages" to 1.0))
    val GUTS = Ability(62, "Guts", "Boosts Attack by 50% when statused. Ignores Attack drop from Burn.", "Status boosts Attack; ignores burn penalty.", category = AbilityCategory.ON_STATUS, triggers = setOf(AbilityTrigger.ON_STATUS_INFLICTED), params = mapOf("attack_multiplier_when_statused" to 1.5, "ignore_burn" to 1.0))
    val MARVEL_SCALE = Ability(63, "Marvel Scale", "Boosts Defense by 50% when statused.", "Status boosts Defense.", category = AbilityCategory.ON_STATUS, params = mapOf("defense_multiplier_when_statused" to 1.5))
    val QUICK_FEET = Ability(95, "Quick Feet", "Boosts Speed by 50% when statused. Ignores Speed drop from Paralysis.", "Status boosts Speed; ignores paralysis penalty.", category = AbilityCategory.ON_STATUS, params = mapOf("speed_multiplier_when_statused" to 1.5, "ignore_paralysis" to 1.0))
    val POISON_HEAL = Ability(90, "Poison Heal", "Restores 1/8 max HP each turn when poisoned instead of taking damage.", "Heals from poison.", category = AbilityCategory.ON_STATUS, params = mapOf("heal_fraction" to 0.125))
    val TOXIC_BOOST = Ability(137, "Toxic Boost", "Boosts Attack by 50% when poisoned.", "Poison boosts Attack.", category = AbilityCategory.ON_STATUS, params = mapOf("attack_multiplier_when_poisoned" to 1.5))
    val FLARE_BOOST = Ability(138, "Flare Boost", "Boosts Sp. Atk by 50% when burned.", "Burn boosts Sp. Atk.", category = AbilityCategory.ON_STATUS, params = mapOf("spatk_multiplier_when_burned" to 1.5))
    val SYNCHRONIZE = Ability(28, "Synchronize", "Passes burn, poison, or paralysis to the attacker.", "Passes status to attacker.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), params = mapOf("pass_burn" to 1.0, "pass_poison" to 1.0, "pass_paralysis" to 1.0))
    val NATURAL_CURE = Ability(30, "Natural Cure", "Heals all status conditions when switching out / wave ends.", "Cures status on wave end.", category = AbilityCategory.ON_SWITCH, triggers = setOf(AbilityTrigger.ON_WAVE_END), params = mapOf("cure_all" to 1.0))
    val SHED_SKIN = Ability(61, "Shed Skin", "33% chance to heal status at end of each turn.", "May cure status each turn.", category = AbilityCategory.CONDITIONAL, params = mapOf("cure_chance" to 0.33))
    val IMMUNITY = Ability(17, "Immunity", "Prevents poisoning.", "Cannot be poisoned.", category = AbilityCategory.PASSIVE, params = mapOf("prevent_poison" to 1.0))
    val LIMBER = Ability(7, "Limber", "Prevents paralysis.", "Cannot be paralyzed.", category = AbilityCategory.PASSIVE, params = mapOf("prevent_paralysis" to 1.0))
    val INSOMNIA = Ability(15, "Insomnia", "Prevents sleep.", "Cannot fall asleep.", category = AbilityCategory.PASSIVE, params = mapOf("prevent_sleep" to 1.0))
    val VITAL_SPIRIT = Ability(72, "Vital Spirit", "Prevents sleep.", "Cannot fall asleep.", category = AbilityCategory.PASSIVE, params = mapOf("prevent_sleep" to 1.0))
    val MAGMA_ARMOR = Ability(40, "Magma Armor", "Prevents freezing.", "Cannot be frozen.", category = AbilityCategory.PASSIVE, params = mapOf("prevent_freeze" to 1.0))
    val WATER_VEIL = Ability(41, "Water Veil", "Prevents burns.", "Cannot be burned.", category = AbilityCategory.PASSIVE, params = mapOf("prevent_burn" to 1.0))
    val TOUGH_CLAWS = Ability(181, "Tough Claws", "Boosts power of contact moves by 30%.", "Boosts contact moves.", category = AbilityCategory.PASSIVE, params = mapOf("contact_move_multiplier" to 1.3))
    val IRON_FIST = Ability(94, "Iron Fist", "Boosts power of punching moves by 20%.", "Boosts punch moves.", category = AbilityCategory.PASSIVE, params = mapOf("punch_move_multiplier" to 1.2))
    val STRONG_JAW = Ability(184, "Strong Jaw", "Boosts power of biting moves by 50%.", "Boosts bite moves.", category = AbilityCategory.PASSIVE, params = mapOf("bite_move_multiplier" to 1.5))
    val MEGA_LAUNCHER = Ability(178, "Mega Launcher", "Boosts power of aura and pulse moves by 50%.", "Boosts aura/pulse moves.", category = AbilityCategory.PASSIVE, params = mapOf("pulse_move_multiplier" to 1.5))
    val PIXILATE = Ability(182, "Pixilate", "Normal-type moves become Fairy-type and gain 20% power.", "Normal → Fairy, 1.2x power.", category = AbilityCategory.PASSIVE, params = mapOf("normalize_to" to 18.0, "power_multiplier" to 1.2))
    val REFRIGERATE = Ability(174, "Refrigerate", "Normal-type moves become Ice-type and gain 20% power.", "Normal → Ice, 1.2x power.", category = AbilityCategory.PASSIVE, params = mapOf("normalize_to" to 15.0, "power_multiplier" to 1.2))
    val AERILATE = Ability(185, "Aerilate", "Normal-type moves become Flying-type and gain 20% power.", "Normal → Flying, 1.2x power.", category = AbilityCategory.PASSIVE, params = mapOf("normalize_to" to 3.0, "power_multiplier" to 1.2))
    val GALVANIZE = Ability(206, "Galvanize", "Normal-type moves become Electric-type and gain 20% power.", "Normal → Electric, 1.2x power.", category = AbilityCategory.PASSIVE, params = mapOf("normalize_to" to 13.0, "power_multiplier" to 1.2))
    val POISON_POINT = Ability(38, "Poison Point", "30% chance to poison on contact.", "May poison on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), params = mapOf("poison_chance" to 0.3, "requires_contact" to 1.0))
    val STATIC = Ability(9, "Static", "30% chance to paralyze on contact.", "May paralyze on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), params = mapOf("paralyze_chance" to 0.3, "requires_contact" to 1.0))
    val FLAME_BODY = Ability(49, "Flame Body", "30% chance to burn on contact.", "May burn on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), params = mapOf("burn_chance" to 0.3, "requires_contact" to 1.0))
    val ROUGH_SKIN = Ability(24, "Rough Skin", "Damages attacker for 1/8 max HP on contact.", "Damages on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), params = mapOf("damage_fraction" to 0.125, "requires_contact" to 1.0))
    val IRON_BARBS = Ability(160, "Iron Barbs", "Damages attacker for 1/8 max HP on contact.", "Damages on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), params = mapOf("damage_fraction" to 0.125, "requires_contact" to 1.0))
    val EFFECT_SPORE = Ability(27, "Effect Spore", "30% chance to inflict sleep, poison, or paralysis on contact.", "Random status on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), params = mapOf("status_chance" to 0.3, "requires_contact" to 1.0))
    val CUTE_CHARM = Ability(56, "Cute Charm", "30% chance to infatuate on contact (opposite gender).", "May infatuate on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), params = mapOf("infatuate_chance" to 0.3, "requires_contact" to 1.0))
    val MOXIE = Ability(153, "Moxie", "Raises Attack by 1 stage after knocking out a Pokemon.", "Kills boost Attack.", category = AbilityCategory.ON_FAINT, triggers = setOf(AbilityTrigger.ON_KILL), params = mapOf("attack_stages" to 1.0))
    val BEAST_BOOST = Ability(224, "Beast Boost", "Raises highest stat by 1 stage after knocking out a Pokemon.", "Kills boost highest stat.", category = AbilityCategory.ON_FAINT, triggers = setOf(AbilityTrigger.ON_KILL), params = mapOf("boost_highest" to 1.0))
    val GRIM_NEIGH = Ability(277, "Grim Neigh", "Raises Sp. Atk by 1 stage after knocking out a Pokemon.", "Kills boost Sp. Atk.", category = AbilityCategory.ON_FAINT, triggers = setOf(AbilityTrigger.ON_KILL), params = mapOf("spatk_stages" to 1.0))
    val CHILLING_NEIGH = Ability(278, "Chilling Neigh", "Raises Attack by 1 stage after knocking out a Pokemon.", "Kills boost Attack.", category = AbilityCategory.ON_FAINT, triggers = setOf(AbilityTrigger.ON_KILL), params = mapOf("attack_stages" to 1.0))
    val SWIFT_SWIM = Ability(33, "Swift Swim", "Doubles Speed in rain.", "2x Speed in rain.", category = AbilityCategory.ON_WEATHER, params = mapOf("weather" to 1.0, "speed_multiplier" to 2.0))
    val CHLOROPHYLL = Ability(34, "Chlorophyll", "Doubles Speed in harsh sunlight.", "2x Speed in sun.", category = AbilityCategory.ON_WEATHER, params = mapOf("weather" to 2.0, "speed_multiplier" to 2.0))
    val SAND_RUSH = Ability(146, "Sand Rush", "Doubles Speed in sandstorm.", "2x Speed in sand.", category = AbilityCategory.ON_WEATHER, params = mapOf("weather" to 3.0, "speed_multiplier" to 2.0))
    val SLUSH_RUSH = Ability(202, "Slush Rush", "Doubles Speed in hail/snow.", "2x Speed in hail.", category = AbilityCategory.ON_WEATHER, params = mapOf("weather" to 4.0, "speed_multiplier" to 2.0))
    val DRIZZLE = Ability(2, "Drizzle", "Summons rain on entry.", "Summons rain.", category = AbilityCategory.ON_SWITCH, triggers = setOf(AbilityTrigger.ON_WAVE_START), params = mapOf("weather" to 1.0))
    val DROUGHT = Ability(70, "Drought", "Summons harsh sunlight on entry.", "Summons sun.", category = AbilityCategory.ON_SWITCH, triggers = setOf(AbilityTrigger.ON_WAVE_START), params = mapOf("weather" to 2.0))
    val SAND_STREAM = Ability(45, "Sand Stream", "Summons sandstorm on entry.", "Summons sand.", category = AbilityCategory.ON_SWITCH, triggers = setOf(AbilityTrigger.ON_WAVE_START), params = mapOf("weather" to 3.0))
    val SNOW_WARNING = Ability(117, "Snow Warning", "Summons hail on entry.", "Summons hail.", category = AbilityCategory.ON_SWITCH, triggers = setOf(AbilityTrigger.ON_WAVE_START), params = mapOf("weather" to 4.0))
    val ELECTRIC_SURGE = Ability(267, "Electric Surge", "Creates Electric Terrain on entry.", "Sets Electric Terrain.", category = AbilityCategory.ON_TERRAIN, triggers = setOf(AbilityTrigger.ON_WAVE_START), params = mapOf("terrain" to 1.0))
    val GRASSY_SURGE = Ability(268, "Grassy Surge", "Creates Grassy Terrain on entry.", "Sets Grassy Terrain.", category = AbilityCategory.ON_TERRAIN, triggers = setOf(AbilityTrigger.ON_WAVE_START), params = mapOf("terrain" to 2.0))
    val MISTY_SURGE = Ability(269, "Misty Surge", "Creates Misty Terrain on entry.", "Sets Misty Terrain.", category = AbilityCategory.ON_TERRAIN, triggers = setOf(AbilityTrigger.ON_WAVE_START), params = mapOf("terrain" to 3.0))
    val PSYCHIC_SURGE = Ability(270, "Psychic Surge", "Creates Psychic Terrain on entry.", "Sets Psychic Terrain.", category = AbilityCategory.ON_TERRAIN, triggers = setOf(AbilityTrigger.ON_WAVE_START), params = mapOf("terrain" to 4.0))
    val PICKUP = Ability(53, "Pickup", "May pick up items after battle / wave.", "May find items.", category = AbilityCategory.CONDITIONAL, params = mapOf("pickup_chance" to 0.1))
    val HONEY_GATHER = Ability(118, "Honey Gather", "May gather Honey after battle / wave.", "May gather Honey.", category = AbilityCategory.CONDITIONAL, params = mapOf("honey_chance" to 0.05))
    val RUN_AWAY = Ability(50, "Run Away", "Guarantees escape from wild battles. (TD: faster retreat/sell)", "Better retreat value.", category = AbilityCategory.PASSIVE, params = mapOf("sell_bonus" to 0.1))
    val TINTED_LENS = Ability(110, "Tinted Lens", "Doubles damage of not very effective moves.", "2x not very effective.", category = AbilityCategory.PASSIVE, params = mapOf("not_very_effective_multiplier" to 2.0))
    val SHEER_FORCE = Ability(125, "Sheer Force", "Boosts moves with secondary effects by 30% but removes them.", "1.3x moves with effects.", category = AbilityCategory.PASSIVE, params = mapOf("sheer_force_multiplier" to 1.3))
    val FILTER = Ability(111, "Filter", "Reduces super-effective damage by 25%.", "0.75x super effective.", category = AbilityCategory.PASSIVE, params = mapOf("filter_multiplier" to 0.75))
    val SOLID_ROCK = Ability(116, "Solid Rock", "Reduces super-effective damage by 25%.", "0.75x super effective.", category = AbilityCategory.PASSIVE, params = mapOf("filter_multiplier" to 0.75))
    val PRISM_ARMOR = Ability(161, "Prism Armor", "Reduces super-effective damage by 25%.", "0.75x super effective.", category = AbilityCategory.PASSIVE, params = mapOf("filter_multiplier" to 0.75))
    val MULTISCALE = Ability(136, "Multiscale", "Halves damage when at full HP.", "0.5x at full HP.", category = AbilityCategory.PASSIVE, params = mapOf("multiscale_multiplier" to 0.5))
    val SHADOW_SHIELD = Ability(235, "Shadow Shield", "Halves damage when at full HP.", "0.5x at full HP.", category = AbilityCategory.PASSIVE, params = mapOf("multiscale_multiplier" to 0.5))
    val FLUFFY = Ability(218, "Fluffy", "Halves contact damage, doubles Fire damage.", "Contact 0.5x, Fire 2x.", category = AbilityCategory.PASSIVE, params = mapOf("contact_multiplier" to 0.5, "fire_multiplier" to 2.0))
    val PUNK_ROCK = Ability(244, "Punk Rock", "Halves sound-based damage.", "0.5x sound moves.", category = AbilityCategory.PASSIVE, params = mapOf("sound_multiplier" to 0.5))
    val ICE_SCALES = Ability(246, "Ice Scales", "Halves special damage.", "0.5x special.", category = AbilityCategory.PASSIVE, params = mapOf("special_multiplier" to 0.5))
    val THICK_FAT = Ability(47, "Thick Fat", "Halves Fire and Ice damage.", "0.5x Fire/Ice.", category = AbilityCategory.PASSIVE, params = mapOf("fire_ice_multiplier" to 0.5))
    val HEATPROOF = Ability(85, "Heatproof", "Halves Fire damage.", "0.5x Fire.", category = AbilityCategory.PASSIVE, params = mapOf("fire_multiplier" to 0.5))
    val DRY_SKIN = Ability(87, "Dry Skin", "Takes 1.25x Fire damage.", "1.25x Fire weakness.", category = AbilityCategory.PASSIVE, params = mapOf("fire_multiplier" to 1.25))
    val ADAPTABILITY = Ability(91, "Adaptability", "STAB is 2x instead of 1.5x.", "2x STAB.", category = AbilityCategory.PASSIVE, params = mapOf("stab_multiplier" to 2.0))
    val UNAWARE = Ability(109, "Unaware", "Ignores opponent's stat changes.", "Ignores stat changes.", category = AbilityCategory.PASSIVE, params = mapOf("unaware" to 1.0))
    val SUPER_LUCK = Ability(105, "Super Luck", "Heightens critical-hit ratio.", "Heightens crit ratio.", category = AbilityCategory.PASSIVE, params = mapOf("crit_boost" to 1.0))
    val BATTLE_ARMOR = Ability(4, "Battle Armor", "Prevents critical hits.", "No critical hits.", category = AbilityCategory.PASSIVE, params = mapOf("prevent_crit" to 1.0))
    val SHELL_ARMOR = Ability(73, "Shell Armor", "Prevents critical hits.", "No critical hits.", category = AbilityCategory.PASSIVE, params = mapOf("prevent_crit" to 1.0))
    val STEELY_SPIRIT = Ability(252, "Steely Spirit", "Boosts Steel-type moves by 50%.", "1.5x Steel moves.", category = AbilityCategory.PASSIVE, params = mapOf("steel_multiplier" to 1.5))
    val TRANSISTOR = Ability(260, "Transistor", "Boosts Electric moves by 50%.", "1.5x Electric.", category = AbilityCategory.PASSIVE, params = mapOf("electric_multiplier" to 1.5))
    val DRAGONS_MAW = Ability(261, "Dragon's Maw", "Boosts Dragon moves by 50%.", "1.5x Dragon.", category = AbilityCategory.PASSIVE, params = mapOf("dragon_multiplier" to 1.5))

    private val ALL_MAP = mapOf(
        0 to NO_ABILITY,
        2 to DRIZZLE, 4 to BATTLE_ARMOR, 7 to LIMBER, 9 to STATIC,
        10 to VOLT_ABSORB, 11 to WATER_ABSORB, 15 to INSOMNIA, 17 to IMMUNITY, 18 to FLASH_FIRE,
        22 to INTIMIDATE, 24 to ROUGH_SKIN, 25 to WONDER_GUARD, 26 to LEVITATE, 27 to EFFECT_SPORE, 28 to SYNCHRONIZE, 30 to NATURAL_CURE, 32 to LIGHTNING_ROD,
        33 to SWIFT_SWIM, 34 to CHLOROPHYLL, 37 to HUGE_POWER, 38 to POISON_POINT,
        40 to MAGMA_ARMOR, 41 to WATER_VEIL, 45 to SAND_STREAM, 47 to THICK_FAT, 49 to FLAME_BODY,
        50 to RUN_AWAY, 53 to PICKUP, 56 to CUTE_CHARM, 61 to SHED_SKIN, 62 to GUTS, 63 to MARVEL_SCALE,
        70 to DROUGHT, 72 to VITAL_SPIRIT, 73 to SHELL_ARMOR, 74 to PURE_POWER, 78 to MOTOR_DRIVE,
        85 to HEATPROOF, 87 to DRY_SKIN, 90 to POISON_HEAL, 91 to ADAPTABILITY,
        94 to IRON_FIST, 95 to QUICK_FEET, 105 to SUPER_LUCK, 109 to UNAWARE,
        110 to TINTED_LENS, 111 to FILTER, 114 to STORM_DRAIN, 116 to SOLID_ROCK, 117 to SNOW_WARNING, 118 to HONEY_GATHER,
        125 to SHEER_FORCE, 136 to MULTISCALE, 137 to TOXIC_BOOST, 138 to FLARE_BOOST,
        146 to SAND_RUSH, 148 to SAP_SIPPER, 153 to MOXIE, 160 to IRON_BARBS, 161 to PRISM_ARMOR,
        174 to REFRIGERATE, 178 to MEGA_LAUNCHER, 181 to TOUGH_CLAWS, 182 to PIXILATE, 184 to STRONG_JAW, 185 to AERILATE,
        202 to SLUSH_RUSH, 206 to GALVANIZE, 218 to FLUFFY, 224 to BEAST_BOOST,
        235 to SHADOW_SHIELD, 244 to PUNK_ROCK, 246 to ICE_SCALES, 252 to STEELY_SPIRIT,
        260 to TRANSISTOR, 261 to DRAGONS_MAW, 267 to ELECTRIC_SURGE, 268 to GRASSY_SURGE,
        269 to MISTY_SURGE, 270 to PSYCHIC_SURGE, 277 to GRIM_NEIGH, 278 to CHILLING_NEIGH
    )

    fun get(id: Int): Ability = ALL_MAP[id] ?: NO_ABILITY
    fun get(name: String): Ability = ALL_MAP.values.find { it.name == name } ?: NO_ABILITY
}""",

    "data/pokemon/PokemonSpecies.kt": """package com.pokemontd.data.pokemon

import kotlinx.serialization.Serializable

enum class Rarity(val color: Int, val displayName: String, val drop: Double) {
    COMMON(0xFF9E9E9E.toInt(), "Common", 0.5), UNCOMMON(0xFF4CAF50.toInt(), "Uncommon", 0.25),
    RARE(0xFF2196F3.toInt(), "Rare", 0.15), EPIC(0xFF9C27B0.toInt(), "Epic", 0.07),
    LEGENDARY(0xFFFF9800.toInt(), "Legendary", 0.02), MYTHICAL(0xFFF44336.toInt(), "Mythical", 0.01);
    companion object { fun fromW(w: Int) = when { w>=600->LEGENDARY; w>=500->EPIC; w>=400->RARE; w>=300->UNCOMMON; else->COMMON } }
}

enum class EvolutionTrigger(val desc: String) {
    LEVEL_UP("Level {v}"), USE_ITEM("Use {item}"), TRADE("Trade"), FRIENDSHIP("Friendship {v}+"),
    FRIENDSHIP_DAY("Friendship day"), FRIENDSHIP_NIGHT("Friendship night"),
    LEVEL_UP_ITEM("Level up with {item}"), LEVEL_UP_MOVE("Level up with {move}"),
    LEVEL_UP_LOCATION("Level up at {loc}"), LEVEL_UP_TIME_DAY("Level up day"),
    LEVEL_UP_TIME_NIGHT("Level up night"), BEAUTY("Beauty {v}+"),
    AFFECTION("Affection {v}+"), OTHER("Special"), NONE("None");
    companion object { fun parse(s: String) = when(s.lowercase()){"level up"->LEVEL_UP; "use item"->USE_ITEM; "trade"->TRADE; "friendship"->FRIENDSHIP; "friendship day"->FRIENDSHIP_DAY; "friendship night"->FRIENDSHIP_NIGHT; "level up item"->LEVEL_UP_ITEM; "level up move"->LEVEL_UP_MOVE; "level up location"->LEVEL_UP_LOCATION; "level up time day"->LEVEL_UP_TIME_DAY; "level up time night"->LEVEL_UP_TIME_NIGHT; "beauty"->BEAUTY; "affection"->AFFECTION; "other"->OTHER; "none"->NONE; else->OTHER} }
}

@Serializable data class EvolutionLink(
    val from: Int, val to: Int, val trigger: EvolutionTrigger,
    val v: String? = null, val minH: Int? = null, val minB: Int? = null, val minA: Int? = null,
    val reqMove: Int? = null, val reqItem: Int? = null, val reqGender: Int? = null,
    val time: String? = null, val loc: String? = null, val held: Int? = null,
    val knownMove: Int? = null, val knownType: PokemonType? = null, val relPhys: Int? = null,
    val partySp: Int? = null, val partyT: PokemonType? = null, val tradeSp: Int? = null
)

@Serializable data class EvolutionChain(val base: Int, val links: List<EvolutionLink>) {
    fun from(s: Int) = links.filter { it.from == s }
    fun pre(s: Int) = links.find { it.to == s }
    fun isFinal(s: Int) = !links.any { it.from == s }
    fun isBase(s: Int) = !links.any { it.to == s }
    fun all(): Set<Int> = (links.map { it.to } + base).toSet()
}

@Serializable data class AbilitySlot(val ability: Ability, val hidden: Boolean = false, val slot: Int = 0)

@Serializable data class PokemonSpecies(
    val id: Int, val name: String, val types: List<PokemonType>, val baseStats: BaseStats,
    val abilities: List<AbilitySlot>, val evo: EvolutionChain, val learnset: Learnset,
    val height: Float, val weight: Float, val baseExp: Int, val baseFriend: Int,
    val growth: GrowthRate, val eggs: List<EggGroup>, val gender: GenderRatio,
    val catchRate: Int, val hatch: Int, val sprite: String, val shiny: String? = null,
    val rarity: Rarity = Rarity.COMMON, val cost: Int = 100, val range: Float = 3f,
    val atkSpd: Float = 1f, val projSpd: Float = 10f, val size: TowerSize = TowerSize.MEDIUM,
    val role: TowerRole = TowerRole.DAMAGE, val unlock: Int = 1,
    val starter: Boolean = false, val pseudo: Boolean = false, val leg: Boolean = false,
    val myth: Boolean = false, val ub: Boolean = false, val forms: List<FormInfo> = emptyList()
)

enum class GrowthRate(val n: String) {
    FAST("Fast"), MED_FAST("Med Fast"), MED_SLOW("Med Slow"), SLOW("Slow"),
    ERRATIC("Erratic"), FLUCT("Fluctuating");
    fun exp(l: Int): Long = when(this) {
        FAST -> (4 * l * l * l / 5).toLong()
        MED_FAST -> (l * l * l).toLong()
        MED_SLOW -> (6 * l * l * l / 5 - 15 * l * l + 100 * l - 140).toLong().coerceAtLeast(0)
        SLOW -> (5 * l * l * l / 4).toLong()
        ERRATIC -> when { l < 50 -> (l * l * l * (100 - l) / 50).toLong(); l < 68 -> (l * l * l * (150 - l) / 100).toLong(); l < 98 -> (l * l * l * (1911 - 10 * l) / 3 / 500).toLong(); else -> (l * l * l * (160 - l) / 100).toLong() }
        FLUCT -> when { l < 15 -> (l * l * l * (l + 1) / 3 / 50).toLong(); l < 36 -> (l * l * l * (l + 14) / 50).toLong(); else -> (l * l * l * (l / 2 + 32) / 50).toLong() }
    }
}

enum class EggGroup(val n: String) {
    MONSTER("Monster"), WATER1("Water 1"), BUG("Bug"), FLYING("Flying"), FIELD("Field"),
    FAIRY("Fairy"), GRASS("Grass"), HUMAN("Human-Like"), WATER3("Water 3"),
    MINERAL("Mineral"), AMORPHOUS("Amorphous"), WATER2("Water 2"), DITTO("Ditto"),
    DRAGON("Dragon"), NONE("No Eggs");
    companion object { fun parse(s: String) = values().find { it.n.lowercase() == s.lowercase() } ?: NONE }
}

enum class GenderRatio(val n: String, val f: Double) {
    NONE("Genderless", 0.0), MALE("Male", 0.0), FEMALE("Female", 100.0),
    R1_7("1:7", 12.5), R1_3("1:3", 25.0), R1_1("1:1", 50.0), R3_1("3:1", 75.0), R7_1("7:1", 87.5);
    companion object { fun parse(p: Int) = when(p) { -1 -> NONE; 0 -> MALE; 255 -> FEMALE; 31 -> R1_7; 63 -> R1_3; 127 -> R1_1; 191 -> R3_1; 223 -> R7_1; else -> R1_1 } }
}

enum class TowerSize(val g: Int, val f: String) { SMALL(1,"1x1"), MEDIUM(1,"1x1"), LARGE(2,"2x2"), HUGE(3,"3x3"); val px: Int get() = g * 64 }
enum class TowerRole(val d: String, val c: Int) { DAMAGE("DPS",0xFFF44336.toInt()), TANK("Tank",0xFF2196F3.toInt()), SUPPORT("Support",0xFF4CAF50.toInt()), CONTROL("Control",0xFF9C27B0.toInt()), SNIPER("Sniper",0xFFFF9800.toInt()), SPLASH("AoE",0xFF00BCD4.toInt()), HYBRID("Hybrid",0xFF795548.toInt()) }

@Serializable data class FormInfo(val fn: String, val spr: String, val shiny: String? = null, val ts: List<PokemonType>? = null, val bs: BaseStats? = null, val as: List<AbilitySlot>? = null, val bo: Boolean = false, val ri: Int? = null, val rm: Int? = null)
@Serializable data class GenderDiff(val m: String, val f: String)

@Serializable data class TowerInstance(
    val id: String, val sp: PokemonSpecies, val fi: Int = 0, val lvl: Int = 1,
    val ivs: IVs = IVs.ZERO, val evs: EVs = EVs.ZERO, val nat: Nature = Nature.HARDY,
    val abil: Ability = Abilities.NO_ABILITY, val aslot: Int = 0,
    val moves: List<MoveSlot> = emptyList(), val exp: Long = 0, val fr: Int = 0,
    val shiny: Boolean = false, val nick: String? = null, val item: HeldItem? = null,
    val dmg: Long = 0, val kills: Int = 0, val ws: Int = 0, val pt: Long = System.currentTimeMillis()
) {
    val calc: CalculatedStats get() = StatCalculator.calc(sp.baseStats, ivs, evs, lvl, nat)
    val hp: Int get() = calc[Stat.HP]; val atk: Int get() = calc[Stat.ATTACK]; val spa: Int get() = calc[Stat.SPECIAL_ATTACK]; val def: Int get() = calc[Stat.DEFENSE]; val spd: Int get() = calc[Stat.SPECIAL_DEFENSE]; val spe: Int get() = calc[Stat.SPEED]
    val atkSpd: Float get() = sp.atkSpd * (spe / 100f).coerceIn(0.5f, 3f); val rng: Float get() = sp.range
    val cTypes: List<PokemonType> get() = sp.types; val cAbils: List<AbilitySlot> get() = sp.abilities
    fun canEvo() = sp.evo.from(sp.id).isNotEmpty(); fun evos() = sp.evo.from(sp.id)
    val dn: String get() = nick ?: sp.name; val sk: String get() = if (shiny) sp.shiny ?: sp.sprite else sp.sprite
    fun hasBurn(): Boolean = false
}

@Serializable data class HeldItem(val id: Int, val n: String, val d: String, val eff: ItemEffect, val p: Map<String,Double> = emptyMap(), val cons: Boolean = false, val sk: String = "item_unk")
enum class ItemEffect { STAT, TYPE, STATUS_IMM, HEAL, PP, CRIT, SPEED, EVO, BERRY, OTHER }

object ExpCurve { fun forLvl(g: GrowthRate, l: Int): Long = g.exp(l); fun lvlFor(g: GrowthRate, e: Long): Int { var lo=1; var hi=100; while(lo<=hi){val m=(lo+hi)/2; if(g.exp(m)<=e) lo=m+1 else hi=m-1}; return hi.coerceAtMost(100) }; fun toNext(g: GrowthRate, l: Int): Long = g.exp(l+1)-g.exp(l) }""",

    "domain/battle/StatCalculator.kt": """package com.pokemontd.domain.battle

import com.pokemontd.data.pokemon.*

object StatCalculator {
    fun calc(base: BaseStats, ivs: IVs, evs: EVs, lvl: Int, nat: Nature): CalculatedStats {
        val hp = if (base.hp == 1) 1 else hpStat(base.hp, ivs[Stat.HP], evs[Stat.HP], lvl)
        return CalculatedStats(
            hp = hp,
            attack = otherStat(base.attack, ivs[Stat.ATTACK], evs[Stat.ATTACK], lvl, nat.mult(Stat.ATTACK)),
            defense = otherStat(base.defense, ivs[Stat.DEFENSE], evs[Stat.DEFENSE], lvl, nat.mult(Stat.DEFENSE)),
            specialAttack = otherStat(base.specialAttack, ivs[Stat.SPECIAL_ATTACK], evs[Stat.SPECIAL_ATTACK], lvl, nat.mult(Stat.SPECIAL_ATTACK)),
            specialDefense = otherStat(base.specialDefense, ivs[Stat.SPECIAL_DEFENSE], evs[Stat.SPECIAL_DEFENSE], lvl, nat.mult(Stat.SPECIAL_DEFENSE)),
            speed = otherStat(base.speed, ivs[Stat.SPEED], evs[Stat.SPEED], lvl, nat.mult(Stat.SPEED))
        )
    }
    private fun hpStat(b: Int, iv: Int, ev: Int, l: Int): Int = (2 * b + iv + ev / 4) * l / 100 + l + 10
    private fun otherStat(b: Int, iv: Int, ev: Int, l: Int, natM: Double): Int = (((2 * b + iv + ev / 4) * l / 100 + 5) * natM).toInt()
}""",

    "domain/battle/DamageCalculator.kt": """package com.pokemontd.domain.battle

import com.pokemontd.data.pokemon.*
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

object DamageCalculator {
    private const val RAND_MIN = 0.85
    private const val CRIT_MULT = 1.5
    private const val STAB = 1.5
    private const val ADAPT_STAB = 2.0
    private const val BURN_PENALTY = 0.5

    fun calc(a: TowerInstance, d: EnemyInstance, m: Move, ctx: BattleContext = BattleContext()): DamageResult {
        if (m.category == MoveCategory.STATUS || m.power == null) return DamageResult(0, Effectiveness.NEUTRAL, false, DamageBreakdown(m.name))
        val pwr = m.power!!
        val lvl = a.lvl
        val (atk, def) = stats(a, d, m, ctx)
        var dmg = base(lvl, m.power!!, atk, def)
        val bd = DamageBreakdown(m.name, dmg)

        val tm = if (ctx.multi) 0.75 else 1.0
        dmg = floor(dmg * tm).toInt()
        bd.tm = tm
        val wm = weather(m, ctx.weather)
        dmg = floor(dmg * wm).toInt()
        bd.wm = wm
        val (crit, cm) = critical(a, d, m, ctx)
        dmg = floor(dmg * cm).toInt()
        bd.crit = crit
        bd.cm = cm
        val rm = 0.85 + 0.15 * Math.random()
        dmg = floor(dmg * rm).toInt()
        bd.rm = rm
        val sm = stab(a, m)
        dmg = floor(dmg * sm).toInt()
        bd.sm = sm
        val te = TypeChart.getEffectiveness(m.type, d.ct)
        dmg = floor(dmg * te).toInt()
        bd.te = Effectiveness.fromMultiplier(te)
        bd.tm2 = te
        val bm = burn(a, m)
        dmg = floor(dmg * bm).toInt()
        bd.bm = bm
        val om = other(a, d, m, ctx)
        dmg = floor(dmg * om).toInt()
        bd.om = om

        dmg = max(1, dmg)
        return DamageResult(dmg, Effectiveness.fromMultiplier(TypeChart.getEffectiveness(m.type, d.ct)), crit, bd)
    }

    private fun base(l: Int, p: Int, a: Int, d: Int): Int {
        var dmg = (2 * l / 5.0 + 2).toInt()
        dmg = floor(dmg * p * a / d.toDouble()).toInt()
        dmg = floor(dmg / 50.0).toInt()
        return dmg + 2
    }

    private fun stats(a: TowerInstance, d: EnemyInstance, m: Move, c: BattleContext): Pair<Int, Int> {
        val phy = m.category == MoveCategory.PHYSICAL
        var atk = if (phy) a.atk else a.spa
        var def = if (phy) d.df else d.sd
        val as = c.as.getOrDefault(if (phy) Stat.ATTACK else Stat.SPECIAL_ATTACK, 0)
        val ds = c.ds.getOrDefault(if (phy) Stat.DEFENSE else Stat.SPECIAL_DEFENSE, 0)
        return Pair(stage(atk, as), stage(def, ds))
    }

    private fun stage(b: Int, s: Int): Int {
        val s2 = s.coerceIn(-6, 6)
        val (n, d) = when (s2) {
            -6 -> 2 to 8; -5 -> 2 to 7; -4 -> 2 to 6; -3 -> 2 to 5; -2 -> 2 to 4; -1 -> 2 to 3
            0 -> 2 to 2; 1 -> 3 to 2; 2 -> 4 to 2; 3 -> 5 to 2; 4 -> 6 to 2; 5 -> 7 to 2; 6 -> 8 to 2
            else -> 2 to 2
        }
        return floor(b * n / d.toDouble()).toInt()
    }

    private fun weather(m: Move, w: Weather): Double = when {
        w == Weather.RAIN -> when { m.type == PokemonType.WATER -> 1.5; m.type == PokemonType.FIRE -> 0.5; else -> 1.0 }
        w == Weather.HARSH_SUNLIGHT -> when { m.type == PokemonType.FIRE -> 1.5; m.type == PokemonType.WATER -> 0.5; else -> 1.0 }
        else -> 1.0
    }

    private fun critical(a: TowerInstance, d: EnemyInstance, m: Move, c: BattleContext): Pair<Boolean, Double> {
        if (MoveFlag.ALWAYS_CRIT in m.flags) return true to 1.5
        if (d.abil.id in setOf(4, 73)) return false to 1.0
        var cs = 0
        cs += if (MoveFlag.HIGH_CRIT in m.flags) 1 else 0
        cs += c.cc
        if (a.abil.id == 105) cs += 1
        if (a.item?.id == 232) cs += 1
        if (a.item?.id == 233) cs += 1
        val cr = when (cs) {
            0 -> 1.0 / 24.0; 1 -> 1.0 / 8.0; 2 -> 1.0 / 2.0; else -> 1.0
        }
        val crit = Math.random() < cr
        return crit to if (crit) 1.5 else 1.0
    }

    private fun stab(a: TowerInstance, m: Move): Double {
        if (!a.cTypes.contains(m.type)) return 1.0
        if (a.abil.id == 91) return 2.0
        return 1.5
    }

    private fun burn(a: TowerInstance, m: Move): Double = if (m.category != MoveCategory.PHYSICAL) 1.0 else if (a.hasBurn()) if (a.abil.id == 62) 1.0 else 0.5 else 1.0

    private fun other(a: TowerInstance, d: EnemyInstance, m: Move, c: BattleContext): Double {
        var mod = 1.0
        when (a.abil.id) {
            110 -> { val e = TypeChart.getEffectiveness(m.type, d.ct); if (e < 1.0 && e > 0.0) mod *= 2.0 }
            125 -> { if (m.effects.isNotEmpty()) mod *= 1.3 }
            147 -> { if (c.al) mod *= 1.3 }
            181 -> { if (m.isContact) mod *= 1.3 }
            94 -> { if (m.isPunch) mod *= 1.2 }
            184 -> { if (m.isBite) mod *= 1.5 }
            178 -> { if (m.isPulse) mod *= 1.5 }
            252 -> { if (m.type == PokemonType.STEEL) mod *= 1.5 }
            260 -> { if (m.type == PokemonType.ELECTRIC) mod *= 1.5 }
            261 -> { if (m.type == PokemonType.DRAGON) mod *= 1.5 }
        }
        a.item?.let { item ->
            when (item.eff) {
                ItemEffect.TYPE -> if (item.p["bt"]?.toInt() == m.type.id) mod *= 1.2
                ItemEffect.STAT -> if (item.p["mul"] != null) mod *= item.p["mul"]!!
            }
        }
        when (d.abil.id) {
            111, 116, 161 -> { val e = TypeChart.getEffectiveness(m.type, d.ct); if (e > 1.0) mod *= 0.75 }
            136 -> { if (d.hp == d.maxHp) mod *= 0.5 }
            235 -> { if (d.hp == d.maxHp) mod *= 0.5 }
            218 -> { if (m.isContact) mod *= 0.5; if (m.type == PokemonType.FIRE) mod *= 2.0 }
            244 -> { if (m.isSound) mod *= 0.5 }
            246 -> { if (m.category == MoveCategory.SPECIAL) mod *= 0.5 }
            47 -> { if (m.type in setOf(PokemonType.FIRE, PokemonType.ICE)) mod *= 0.5 }
            85 -> { if (m.type == PokemonType.FIRE) mod *= 0.5 }
            87 -> { if (m.type == PokemonType.FIRE) mod *= 1.25 }
        }
        d.item?.let { if (it.eff == ItemEffect.TYPE && it.p["rse"] == 1.0) { val bt = it.p["bt"]?.toInt(); if (bt == m.type.id && TypeChart.getEffectiveness(m.type, d.ct) > 1.0) mod *= 0.5 } }
        return mod * terrain(m.type)
    }

    private fun terrain(t: PokemonType): Double = 1.0

    fun est(a: TowerInstance, d: EnemyInstance, m: Move, c: BattleContext = BattleContext()): Int = calc(a, d, m, c.copy(rand = false)).dmg
    fun range(a: TowerInstance, d: EnemyInstance, m: Move, c: BattleContext = BattleContext()): IntRange {
        val r = calc(a, d, m, c.copy(rand = false))
        return (r.dmg * 0.85).toInt().coerceAtLeast(1) .. r.dmg.coerceAtLeast(1)
    }
}

data class BattleContext(val weather: Weather = Weather.NONE, val terrain: Terrain = Terrain.NONE, val as: Map<Stat, Int> = emptyMap(), val ds: Map<Stat, Int> = emptyMap(), val cc: Int = 0, val al: Boolean = false, val multi: Boolean = false, val rand: Boolean = true) { companion object { val DEF = BattleContext() } }
@Serializable data class EnemyInstance(val sp: PokemonSpecies, val lvl: Int, val ivs: IVs, val evs: EVs, val nat: Nature, val abil: Ability, val ct: List<PokemonType>, val hp: Int, val maxHp: Int, val df: Int, val sd: Int, val item: HeldItem? = null)
@Serializable data class DamageResult(val dmg: Int, val eff: Effectiveness, val crit: Boolean, val bd: DamageBreakdown) { val se: Boolean get() = eff.multiplier > 1.0; val nve: Boolean get() = eff.multiplier < 1.0 && eff.multiplier > 0.0; val imm: Boolean get() = eff.multiplier == 0.0 }
@Serializable data class DamageBreakdown(val mn: String, val bd: Int = 0, var tm: Double = 1.0, var wm: Double = 1.0, var crit: Boolean = false, var cm: Double = 1.0, var rm: Double = 1.0, var sm: Double = 1.0, var te: Effectiveness = Effectiveness.NEUTRAL, var tm2: Double = 1.0, var bm: Double = 1.0, var om: Double = 1.0) { val fin: Int get() = (((((((bd.toDouble() * tm).toInt() * wm).toInt() * cm).toInt() * rm).toInt() * sm).toInt() * tm2).toInt() * bm).toInt() * om).toInt() }""",

    "domain/game/GameTypes.kt": """package com.pokemontd.domain.game

import com.pokemontd.data.pokemon.*
import kotlinx.serialization.Serializable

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
    val col: Int, val dmg: Int, val mv: Move, var elapsed: Float = 0f, var hit: Boolean = false
) {
    val arrived: Boolean get() = pos.dist(target) < 8f || elapsed > 5f
}

@Serializable
data class Enemy(
    val id: String, val spId: Int, val lvl: Int, var hp: Int, val maxHp: Int,
    var pos: FloatPos, val pi: Int, var pp: Float, val spd: Float,
    val eff: List<StatusEffInst> = emptyList(), val ss: Map<Stat, Int> = emptyMap(),
    val boss: Boolean = false, val bp: Int = 0, val rm: Float = 1f
) {
    val hpPct: Float get() = if (maxHp > 0) hp.toFloat() / maxHp else 0f
    val dead: Boolean get() = hp <= 0
    val gp: GridPos get() = pos.toG()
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
data class MapData(
    val id: String, val name: String, val w: Int, val h: Int, val ts: Float = 64f,
    val sp: List<GridPos> = emptyList(), val gp: List<GridPos> = emptyList(),
    val pn: List<GridPos> = emptyList(), val bt: List<GridPos> = emptyList(),
    val ter: Map<GridPos, TerrainType> = emptyMap(), val bg: String = "",
    val waves: List<Wave> = emptyList()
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
data class DmgNum(val id: String, val pos: FloatPos, val amt: Int, val crit: Boolean, val eff: Effectiveness, var life: Float = 0f, val maxL: Float = 1.5f, val col: Int = 0xFFFFFFFF.toInt())

@Serializable
data class Particle(val id: String, val pos: FloatPos, val vel: FloatPos, val col: Int, val sz: Float, var life: Float = 0f, val maxL: Float = 0.5f, val type: ParticleType = ParticleType.SPARK)

enum class ParticleType { SPARK, SMOKE, EXPLOSION, HEAL, BUFF, DEBUFF, CRIT, MISS }""",

    "domain/game/GameEngine.kt": """package com.pokemontd.domain.game

import com.pokemontd.data.pokemon.*
import com.pokemontd.domain.battle.DamageCalculator
import com.pokemontd.domain.battle.BattleContext
import com.pokemontd.domain.battle.EnemyInstance
import com.pokemontd.domain.game.ProjectileType as GameProjectileType
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import java.util.UUID

object GameEngine {
    private const val TS = 64f
    private const val MAX_PT = 5f

    fun update(s: GameState, dt: Float, inp: InputState): GameState {
        if (s.over || s.spd == GameSpd.PAUSED) return s.copy(gt = s.gt + dt)
        val sm = s.spd.m
        val sdt = dt * sm
        return s.let { handleInput(it, inp) }
            .let { updateWave(it, sdt) }
            .let { spawn(it, sdt) }
            .let { moveEnemies(it, sdt) }
            .let { towers(it, sdt) }
            .let { projs(it, sdt) }
            .let { status(it, sdt) }
            .let { dmgNums(it, sdt) }
            .let { parts(it, sdt) }
            .let { winLose(it) }
            .copy(gt = s.gt + sdt)
    }

    private fun handleInput(s: GameState, i: InputState): GameState {
        var ns = s
        i.ua?.let { a ->
            ns = when (a) {
                UiAction.PLACE -> tryPlace(ns, i.tap)
                UiAction.UPGRADE -> upgrade(ns, i.tap)
                UiAction.SELL -> sell(ns, i.tap)
                UiAction.SPD1 -> ns.copy(spd = GameSpd.NORMAL)
                UiAction.SPD2 -> ns.copy(spd = GameSpd.FAST)
                UiAction.SPD3 -> ns.copy(spd = GameSpd.FASTEST)
                UiAction.PAUSE -> ns.copy(spd = GameSpd.PAUSED)
                UiAction.RESUME -> ns.copy(spd = GameSpd.NORMAL)
                UiAction.NEXT -> nextWave(ns)
                else -> ns
            }
        }
        return ns
    }

    private fun tryPlace(s: GameState, p: FloatPos?): GameState {
        p ?: return s
        val sid = s.pl.sel ?: return s
        val sp = getSp(sid) ?: return s
        val c = sp.cost
        if (s.pl.cur < c) return s
        val gp = p!!.toG(64f)
        if (gp !in s.map.bt) return s
        if (s.tw.values.any { it.gp == gp }) return s
        val inst = TowerInstance(
            UUID.randomUUID().toString(),
            getSp(sid)!!,
            lvl = 1,
            ivs = IVs.random(),
            nat = Nature.random(),
            abil = getSp(sid)!!.abilities.first().ability,
            moves = getSp(sid)!!.learnset.levelUp(1).map { MoveSlot(getMv(it.moveId)!!, it.moveId, 0) }.take(4)
        )
        val tw = Tower(UUID.randomUUID().toString(), inst, p.toG(64f))
        return s.copy(pl = s.pl.copy(cur = s.pl.cur - c, placed = s.pl.placed + tw.id), tw = s.tw + (tw.id to tw))
    }

    private fun upgrade(s: GameState, p: FloatPos?): GameState {
        p ?: return s
        val gp = p.toG(64f)
        val e = s.tw.entries.find { it.value.gp == gp } ?: return s
        val t = e.value
        val nl = t.inst.lvl + 1
        if (nl > 100) return s
        val c = t.inst.sp.cost * nl / 10
        if (s.pl.cur < c) return s
        val ni = t.inst.copy(lvl = nl, exp = ExpCurve.forLvl(t.inst.sp.growth, nl))
        val ev = checkEvo(ni)
        val mv = learn(ev, nl)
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

    private fun spawn(s: GameState, dt: Float): GameState {
        var q = s.sq.toMutableList()
        var es = s.en.toMutableMap()
        while (q.isNotEmpty() && q.first().delay <= 0) {
            val t = q.removeAt(0)
            val en = mkEn(t, s.map)
            es[en.id] = en
        }
        q = q.map { it.copy(delay = it.delay - dt) }
        return s.copy(sq = q, en = es)
    }

    private fun mkEn(t: SpawnTask, m: MapData): Enemy {
        val sp = m.sp.getOrElse(t.pi) { m.sp.firstOrNull() ?: GridPos(0, 0) }
        val spc = getSp(t.spId)!!
        val st = StatCalculator.calc(spc.baseStats, t.ivs, EVs.ZERO, t.lvl, t.nat)
        return Enemy(UUID.randomUUID().toString(), t.spId, t.lvl, st.hp, st.hp, sp.toF() * 64f, 0, 0f, 1.5f, boss = t.boss)
    }

    private fun moveEnemies(s: GameState, dt: Float): GameState {
        var es = s.en.toMutableMap()
        var pl = s.pl
        for ((id, e) in s.en) {
            var u = move(e, s.map, dt)
            if (reached(u, s.map)) {
                es.remove(id)
                pl = pl.copy(lives = max(0, pl.lives - 1))
                continue
            }
            if (u.dead) {
                es.remove(id)
                val r = (u.lvl * 10 + if (u.boss) 500 else 0) * u.rm.toInt()
                pl = pl.copy(cur = pl.cur + r, sc = pl.sc + (u.lvl * 10L))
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

    private fun towers(s: GameState, dt: Float): GameState {
        var tw = s.tw.toMutableMap()
        var prj = s.prj.toMutableMap()
        for ((id, t) in s.tw) {
            var nt = t.copy(cd = max(0f, t.cd - dt))
            val tgt = findT(nt, s.en)
            if (tgt != null && nt.ready) {
                val p = fire(nt, tgt, s)
                prj[p.id] = p
                nt = nt.copy(cd = nt.maxCd, tgt = tgt.id, totDmg = nt.totDmg + p.dmg)
            }
            tw[id] = nt
        }
        return s.copy(tw = tw, prj = prj)
    }

    private fun findT(t: Tower, es: Map<String, Enemy>): Enemy? {
        val inR = es.values.filter { t.pp.dist(it.pos) <= t.rng }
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

    private fun fire(t: Tower, tgt: Enemy, s: GameState): Projectile {
        val ins = t.inst
        val mv = pick(ins, tgt)
        val ei = EnemyInstance(getSp(tgt.spId)!!, tgt.lvl, IVs.ZERO, EVs.ZERO, Nature.HARDY, Abilities.NO_ABILITY, getSp(tgt.spId)!!.types, tgt.hp, tgt.maxHp, 0, 0)
        val res = DamageCalculator.calc(ins, ei, mv, BattleContext())
        val col = typeCol(mv.type)
        return Projectile(UUID.randomUUID().toString(), t.id, tgt.id, t.pp, t.pp, tgt.pos, ins.sp.projSpd * 64f, GameProjectileType.BASIC, col, res.dmg, mv)
    }

    private fun pick(ins: TowerInstance, tgt: Enemy): Move {
        val mvs = ins.moves.map { it.move }.filter { it.category != MoveCategory.STATUS }
        if (mvs.isEmpty()) return Move(id = 0, name = "Struggle", type = PokemonType.NORMAL, category = MoveCategory.PHYSICAL, power = 50, accuracy = 100, pp = 1, flags = setOf(MoveFlag.CONTACT))
        val tts = getSp(tgt.spId)?.types ?: listOf(PokemonType.NORMAL)
        val sc = mvs.map { m ->
            val te = TypeChart.getEffectiveness(m.type, tts)
            val bd = m.power ?: 0
            val sb = if (ins.cTypes.contains(m.type)) 1.5 else 1.0
            m to bd * te * sb
        }
        return sc.maxByOrNull { it.second }?.first ?: mvs.first()
    }

    private fun projs(s: GameState, dt: Float): GameState {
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
            } else if (np.elapsed > 5f) pr.remove(id) else pr[id] = np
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

    private fun checkEvo(i: TowerInstance): TowerInstance {
        for (e in i.sp.evo.from(i.sp.id)) if (can(i, e)) return i.copy(sp = getSp(e.to)!!)
        return i
    }

    private fun can(i: TowerInstance, e: EvolutionLink) = when (e.trigger) {
        EvolutionTrigger.LEVEL_UP -> i.lvl >= (e.v?.toIntOrNull() ?: 0)
        EvolutionTrigger.FRIENDSHIP -> i.fr >= (e.minH ?: 220)
        else -> false
    }

    private fun learn(i: TowerInstance, l: Int): List<MoveSlot> {
        val nm = i.sp.learnset.levelUp(l).filter { it.level == l }.map { MoveSlot(getMv(it.moveId)!!, it.moveId, 0) }
        var c = i.moves.toMutableList()
        for (m in nm) {
            if (c.size < 4) c.add(m) else c[0] = m
        }
        return c
    }

    private fun typeCol(t: PokemonType): Int = when (t) {
        PokemonType.NORMAL -> 0xFFA8A878.toInt()
        PokemonType.FIGHTING -> 0xFFC03028.toInt()
        PokemonType.FLYING -> 0xFFA890F0.toInt()
        PokemonType.POISON -> 0xFFA040A0.toInt()
        PokemonType.GROUND -> 0xFFE0C068.toInt()
        PokemonType.ROCK -> 0xFFB8A038.toInt()
        PokemonType.BUG -> 0xFFA8B820.toInt()
        PokemonType.GHOST -> 0xFF705898.toInt()
        PokemonType.STEEL -> 0xFFB8B8D0.toInt()
        PokemonType.FIRE -> 0xFFF08030.toInt()
        PokemonType.WATER -> 0xFF6890F0.toInt()
        PokemonType.GRASS -> 0xFF78C850.toInt()
        PokemonType.ELECTRIC -> 0xFFF8D030.toInt()
        PokemonType.PSYCHIC -> 0xFFF85888.toInt()
        PokemonType.ICE -> 0xFF98D8D8.toInt()
        PokemonType.DRAGON -> 0xFF7038F8.toInt()
        PokemonType.DARK -> 0xFF705848.toInt()
        PokemonType.FAIRY -> 0xFFEE99AC.toInt()
        else -> 0xFFFFFFFF.toInt()
    }

    private fun getSp(id: Int): PokemonSpecies? = null
    private fun getMv(id: Int): Move? = null
}""",

    "domain/game/GameLoop.kt": """package com.pokemontd.domain.game

import kotlinx.coroutines.*
import kotlin.math.min

class GameLoop(private val init: GameState, private val fps: Int = 60) {
    private var _st: GameState = init
    private var _run = false
    private var _spd = GameSpd.NORMAL
    private var job: Job? = null
    private var last = 0L
    private var acc = 0.0
    private var pendInp = InputState()
    var onUpdate: ((GameState) -> Unit)? = null

    companion object {
        const val FIXED_DT = 1.0 / 60.0
        const val MAX_FT = 0.25
    }

    val state: GameState get() = _st
    fun start() { if (_run) return; _run = true; last = System.nanoTime(); acc = 0.0; job = CoroutineScope(Dispatchers.Default).launch { loop() } }
    fun stop() { _run = false; job?.cancel(); job = null }
    fun pause() { _spd = GameSpd.PAUSED }
    fun resume() { _spd = GameSpd.NORMAL }
    fun setSpeed(s: GameSpd) { _spd = s }
    fun setInput(i: InputState) { pendInp = i }
    fun cur(): GameState = _st
    fun setState(s: GameState) { _st = s }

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
                val ns = GameEngine.update(_st, FIXED_DT.toFloat(), inp)
                _st = ns
                onUpdate?.invoke(ns)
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
    fun upd(dt: Double, ut: Double, rt: Double, e: Int) { fps = 1.0 / dt; ft = dt * 1000; this.ut = ut * 1000; rt = rt * 1000; ec = e }
}

object TestHarness {
    @JvmStatic fun run(map: MapData, ticks: Int = 10000): Result {
        var s = GameState(map = map, pl = Player(cur = 10000), spd = GameSpd.FASTEST)
        var t = 0
        var tot = 0L
        while (t < ticks && !s.over) {
            val st = System.nanoTime()
            s = GameEngine.update(s, 1f / 60f, InputState())
            tot += System.nanoTime() - st
            t++
        }
        return Result(t, s.win, s.pl.lives, s.pl.cur, s.pl.sc, tot / max(1, t) / 1e6)
    }
    data class Result(val ticks: Int, val win: Boolean, val lives: Int, val cur: Int, val sc: Long, val avgMs: Double)
}""",
}

def write_files():
    for rel_path, content in FILES.items():
        full_path = os.path.join(CORE_DIR, rel_path)
        os.makedirs(os.path.dirname(full_path), exist_ok=True)
        with open(full_path, 'w', encoding='utf-8') as f:
            f.write(content)
        print(f"Written: {rel_path}")

if __name__ == "__main__":
    write_files()
    print("All core files generated!")