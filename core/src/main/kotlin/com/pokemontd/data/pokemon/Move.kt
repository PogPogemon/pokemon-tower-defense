package com.pokemontd.data.pokemon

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
    val projectileType: ProjectileType = ProjectileType.BASIC, val projectileColor: Int = -1,
    val projectileSpeed: Float = 1.0f, val aiWeight: Double = 1.0, val aiRole: MoveAIRole = MoveAIRole.DAMAGE
)

enum class MoveFlag { CONTACT, CHARGE, RECHARGE, PROTECT_IGNORE, MIRROR_MOVE, SNATCH, KINGS_ROCK, PUNCH, BITE, SOUND, PULSE, BALL_BOMB, WIND, GRAVITY_BLOCKED, HEAL_BLOCKED, THAW_USER, HIGH_CRIT, ALWAYS_CRIT, OHKO, SELF_DESTRUCT, TARGET_ALL, TARGET_ALLY, TARGET_RANDOM }
enum class ProjectileType { BASIC, BEAM, BALL, BULLET, ARC, HOMING, WAVE, RAIN, BURST, LASER, MELEE }
enum class MoveAIRole { DAMAGE, COVERAGE, STATUS, STAT_BOOST, STAT_DROP, HEAL, PROTECT, PRIORITY, REVENGE, SETUP, UTILITY }

@Serializable
data class MoveSlot(val move: Move, var currentPP: Int, val maxPP: Int, var ppUps: Int = 0) {
    val ppWithUps: Int get() = maxPP + (maxPP / 5 * ppUps)
    fun canUse(): Boolean = currentPP > 0
    fun usePP(amount: Int = 1): Boolean {
        if (currentPP >= amount) {
            currentPP -= amount
            return true
        }
        return false
    }
    fun restorePP(amount: Int) {
        currentPP = minOf(currentPP + amount, ppWithUps)
    }
    fun restoreAll() {
        currentPP = ppWithUps
    }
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
}