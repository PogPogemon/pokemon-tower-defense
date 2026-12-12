package com.pokemontd.data.pokemon

import kotlinx.serialization.Serializable

sealed interface MoveEffect {
    val chance: Double

    @Serializable
    data class StatusEffect(override val chance: Double = 1.0, val status: StatusCondition) : MoveEffect
    @Serializable
    data class StatStageChange(override val chance: Double = 1.0, val target: StatStageTarget, val stat: Stat, val stages: Int) : MoveEffect
    @Serializable
    data class MultiHit(override val chance: Double = 1.0, val minHits: Int, val maxHits: Int) : MoveEffect
    @Serializable
    data class Recoil(override val chance: Double = 1.0, val fraction: Double) : MoveEffect
    @Serializable
    data class Drain(override val chance: Double = 1.0, val fraction: Double) : MoveEffect
    @Serializable
    data class Flinch(override val chance: Double) : MoveEffect
    @Serializable
    data class CriticalHit(override val chance: Double = 1.0, val stageBoost: Int = 1) : MoveEffect
    @Serializable
    data class Priority(override val chance: Double = 1.0, val priority: Int) : MoveEffect
    @Serializable
    data class ForceSwitch(override val chance: Double) : MoveEffect
    @Serializable
    data class Heal(override val chance: Double = 1.0, val fraction: Double) : MoveEffect
    @Serializable
    data class CureStatus(override val chance: Double = 1.0) : MoveEffect
    @Serializable
    data class Protect(override val chance: Double = 1.0) : MoveEffect
    @Serializable
    data class WeatherChange(override val chance: Double = 1.0, val weather: Weather, val duration: Int = 5) : MoveEffect
    @Serializable
    data class TerrainChange(override val chance: Double = 1.0, val terrain: Terrain, val duration: Int = 5) : MoveEffect
    @Serializable
    data class StatReset(override val chance: Double = 1.0, val target: StatStageTarget) : MoveEffect
    @Serializable
    data class Transform(override val chance: Double = 1.0) : MoveEffect
    @Serializable
    data class Ohko(override val chance: Double) : MoveEffect
    @Serializable
    data class Trap(override val chance: Double = 1.0, val turns: Int = 4) : MoveEffect
    @Serializable
    data class Confusion(override val chance: Double) : MoveEffect
    @Serializable
    data class Attraction(override val chance: Double) : MoveEffect
    @Serializable
    data class MirrorMove(override val chance: Double = 1.0) : MoveEffect
    @Serializable
    data class Metronome(override val chance: Double = 1.0) : MoveEffect
    @Serializable
    data class Custom(override val chance: Double = 1.0, val effectId: String, val parameters: Map<String, Double>) : MoveEffect
}

enum class StatusCondition(val shortName: String, val iconName: String) {
    NONE("—", "status_none"),
    BURN("BRN", "status_burn"),
    FREEZE("FRZ", "status_freeze"),
    PARALYSIS("PAR", "status_paralysis"),
    POISON("PSN", "status_poison"),
    BADLY_POISONED("TOX", "status_toxic"),
    SLEEP("SLP", "status_sleep"),
    FAINT("FNT", "status_faint");
}

enum class VolatileStatus { CONFUSION, ATTRACTION, TRAPPED, LEECH_SEED, NIGHTMARE, CURSE, TAUNT, ENCORE, DISABLE, SUBSTITUTE, PROTECT, REFLECT, LIGHT_SCREEN, SAFEGUARD, MIST, TAILWIND, LUCKY_CHANT, MAGIC_COAT, MAGIC_ROOM, WONDER_ROOM, TRICK_ROOM, GRAVITY, ION_DELUGE, FAIRY_LOCK }

enum class StatStageTarget { USER, TARGET, ALL_ALLIES, ALL_OPPONENTS, ALL }

enum class Weather(val name: String, val iconName: String) {
    NONE("None", "weather_none"),
    RAIN("Rain", "weather_rain"),
    HARSH_SUNLIGHT("Harsh Sunlight", "weather_sun"),
    SANDSTORM("Sandstorm", "weather_sand"),
    HAIL("Hail", "weather_hail"),
    STRONG_WINDS("Strong Winds", "weather_wind"),
    SHADOWY_AURA("Shadowy Aura", "weather_shadow");
}

enum class Terrain(val name: String, val iconName: String) {
    NONE("None", "terrain_none"),
    ELECTRIC("Electric Terrain", "terrain_electric"),
    GRASSY("Grassy Terrain", "terrain_grassy"),
    MISTY("Misty Terrain", "terrain_misty"),
    PSYCHIC("Psychic Terrain", "terrain_psychic");
}

@Serializable
data class Move(
    val id: Int,
    val name: String,
    val type: PokemonType,
    val category: MoveCategory,
    val power: Int?,
    val accuracy: Int?,
    val pp: Int,
    val priority: Int = 0,
    val target: MoveTarget = MoveTarget.SELECTED_POKEMON_ME_FIRST,
    val effects: List<MoveEffect> = emptyList(),
    val flags: Set<MoveFlag> = emptySet(),
    val description: String = "",
    val shortDescription: String = "",
    val generationIntroduced: Int = 1,
    val isContact: Boolean = false,
    val isPunch: Boolean = false,
    val isBite: Boolean = false,
    val isPulse: Boolean = false,
    val isSound: Boolean = false,
    val isWind: Boolean = false,
    val projectileType: ProjectileType = ProjectileType.BASIC,
    val projectileColor: Int = 0xFFFFFFFF,
    val projectileSpeed: Float = 1.0f,
    val aiWeight: Double = 1.0,
    val aiRole: MoveAIRole = MoveAIRole.DAMAGE
)

enum class MoveFlag { CONTACT, CHARGE, RECHARGE, PROTECT_IGNORE, MIRROR_MOVE, SNATCH, KINGS_ROCK, PUNCH, BITE, SOUND, PULSE, BALL_BOMB, WIND, GRAVITY_BLOCKED, HEAL_BLOCKED, THAW_USER, HIGH_CRIT, ALWAYS_CRIT, OHKO, SELF_DESTRUCT, TARGET_ALL, TARGET_ALLY, TARGET_RANDOM }

enum class ProjectileType { BASIC, BEAM, BALL, BULLET, ARC, HOMING, WAVE, RAIN, BURST, LASER, MELEE }

enum class MoveAIRole { DAMAGE, COVERAGE, STATUS, STAT_BOOST, STAT_DROP, HEAL, PROTECT, PRIORITY, REVENGE, SETUP, UTILITY }

@Serializable
data class MoveSlot(
    val move: Move,
    var currentPP: Int,
    val maxPP: Int,
    var ppUps: Int = 0
) {
    val ppWithUps: Int get() = maxPP + (maxPP / 5 * ppUps)
    fun canUse(): Boolean = currentPP > 0
    fun usePP(amount: Int = 1): Boolean { if (currentPP >= amount) { currentPP -= amount; return true } return false }
    fun restorePP(amount: Int) { currentPP = minOf(currentPP + amount, ppWithUps) }
    fun restoreAllPP() { currentPP = ppWithUps }
}

@Serializable
data class LearnsetEntry(
    val moveId: Int,
    val method: LearnMethod,
    val level: Int? = null,
    val tmNumber: Int? = null,
    val isEggMove: Boolean = false,
    val isTutorMove: Boolean = false,
    val preEvolutionOnly: Boolean = false
)

enum class LearnMethod { LEVEL_UP, TM, EGG, TUTOR, EVOLUTION, EVENT, PRE_EVOLUTION }

@Serializable
data class Learnset(val entries: List<LearnsetEntry>) {
    fun getLevelUpMoves(maxLevel: Int = 100): List<LearnsetEntry> = entries.filter { it.method == LearnMethod.LEVEL_UP && (it.level ?: 0) <= maxLevel }.sortedBy { it.level ?: 0 }
    fun getTMs(): List<LearnsetEntry> = entries.filter { it.method == LearnMethod.TM }
    fun getEggMoves(): List<LearnsetEntry> = entries.filter { it.method == LearnMethod.EGG }
    fun getTutorMoves(): List<LearnsetEntry> = entries.filter { it.method == LearnMethod.TUTOR }
}