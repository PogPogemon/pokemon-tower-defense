package com.pokemontd.data.pokemon

import kotlinx.serialization.Serializable

@Serializable
data class BaseStats(
    val hp: Int,
    val attack: Int,
    val defense: Int,
    val specialAttack: Int,
    val specialDefense: Int,
    val speed: Int
) {
    val total: Int get() = hp + attack + defense + specialAttack + specialDefense + speed

    operator fun get(stat: Stat): Int = when (stat) {
        Stat.HP -> hp
        Stat.ATTACK -> attack
        Stat.DEFENSE -> defense
        Stat.SPECIAL_ATTACK -> specialAttack
        Stat.SPECIAL_DEFENSE -> specialDefense
        Stat.SPEED -> speed
    }

    fun toMap(): Map<Stat, Int> = mapOf(
        Stat.HP to hp,
        Stat.ATTACK to attack,
        Stat.DEFENSE to defense,
        Stat.SPECIAL_ATTACK to specialAttack,
        Stat.SPECIAL_DEFENSE to specialDefense,
        Stat.SPEED to speed
    )
}

@Serializable
data class IVs(
    val hp: Int = 0,
    val attack: Int = 0,
    val defense: Int = 0,
    val specialAttack: Int = 0,
    val specialDefense: Int = 0,
    val speed: Int = 0
) {
    companion object {
        val ZERO = IVs(0, 0, 0, 0, 0, 0)
        val PERFECT = IVs(31, 31, 31, 31, 31, 31)
        
        fun random(): IVs = IVs(
            hp = (0..31).random(),
            attack = (0..31).random(),
            defense = (0..31).random(),
            specialAttack = (0..31).random(),
            specialDefense = (0..31).random(),
            speed = (0..31).random()
        )
    }

    operator fun get(stat: Stat): Int = when (stat) {
        Stat.HP -> hp
        Stat.ATTACK -> attack
        Stat.DEFENSE -> defense
        Stat.SPECIAL_ATTACK -> specialAttack
        Stat.SPECIAL_DEFENSE -> specialDefense
        Stat.SPEED -> speed
    }

    val total: Int get() = hp + attack + defense + specialAttack + specialDefense + speed
    val percentPerfect: Double get() = total / (31.0 * 6) * 100
}

@Serializable
data class EVs(
    val hp: Int = 0,
    val attack: Int = 0,
    val defense: Int = 0,
    val specialAttack: Int = 0,
    val specialDefense: Int = 0,
    val speed: Int = 0
) {
    companion object {
        val ZERO = EVs(0, 0, 0, 0, 0, 0)
        
        fun validate(evs: EVs): Boolean {
            return evs.allStats.all { it in 0..252 } && evs.total <= 510
        }
    }

    operator fun get(stat: Stat): Int = when (stat) {
        Stat.HP -> hp
        Stat.ATTACK -> attack
        Stat.DEFENSE -> defense
        Stat.SPECIAL_ATTACK -> specialAttack
        Stat.SPECIAL_DEFENSE -> specialDefense
        Stat.SPEED -> speed
    }

    val allStats: List<Int> get() = listOf(hp, attack, defense, specialAttack, specialDefense, speed)
    val total: Int get() = allStats.sum()
    val hasMaxedStat: Boolean get() = allStats.any { it == 252 }
    val isFullyInvested: Boolean get() = total == 510
}

enum class Stat {
    HP, ATTACK, DEFENSE, SPECIAL_ATTACK, SPECIAL_DEFENSE, SPEED;

    val isBattleStat: Boolean get() = this != HP
    val shortName: String get() = when (this) {
        HP -> "HP"
        ATTACK -> "Atk"
        DEFENSE -> "Def"
        SPECIAL_ATTACK -> "SpA"
        SPECIAL_DEFENSE -> "SpD"
        SPEED -> "Spe"
    }
}

enum class Nature(
    val increased: Stat?,
    val decreased: Stat?,
    val flavorLikes: String?,
    val flavorDislikes: String?
) {
    HARDY(null, null, null, null),
    LONELY(Stat.ATTACK, Stat.DEFENSE, "Spicy", "Sour"),
    BRAVE(Stat.ATTACK, Stat.SPEED, "Spicy", "Sweet"),
    ADAMANT(Stat.ATTACK, Stat.SPECIAL_ATTACK, "Spicy", "Dry"),
    NAUGHTY(Stat.ATTACK, Stat.SPECIAL_DEFENSE, "Spicy", "Bitter"),
    BOLD(Stat.DEFENSE, Stat.ATTACK, "Sour", "Spicy"),
    DOCILE(null, null, null, null),
    RELAXED(Stat.DEFENSE, Stat.SPEED, "Sour", "Sweet"),
    IMPISH(Stat.DEFENSE, Stat.SPECIAL_ATTACK, "Sour", "Dry"),
    LAX(Stat.DEFENSE, Stat.SPECIAL_DEFENSE, "Sour", "Bitter"),
    TIMID(Stat.SPEED, Stat.ATTACK, "Sweet", "Spicy"),
    HASTY(Stat.SPEED, Stat.DEFENSE, "Sweet", "Sour"),
    SERIOUS(null, null, null, null),
    JOLLY(Stat.SPEED, Stat.SPECIAL_ATTACK, "Sweet", "Dry"),
    NAIVE(Stat.SPEED, Stat.SPECIAL_DEFENSE, "Sweet", "Bitter"),
    MODEST(Stat.SPECIAL_ATTACK, Stat.ATTACK, "Dry", "Spicy"),
    MILD(Stat.SPECIAL_ATTACK, Stat.DEFENSE, "Dry", "Sour"),
    QUIET(Stat.SPECIAL_ATTACK, Stat.SPEED, "Dry", "Sweet"),
    BASHFUL(null, null, null, null),
    RASH(Stat.SPECIAL_ATTACK, Stat.SPECIAL_DEFENSE, "Dry", "Bitter"),
    CALM(Stat.SPECIAL_DEFENSE, Stat.ATTACK, "Bitter", "Spicy"),
    GENTLE(Stat.SPECIAL_DEFENSE, Stat.DEFENSE, "Bitter", "Sour"),
    SASSY(Stat.SPECIAL_DEFENSE, Stat.SPEED, "Bitter", "Sweet"),
    CAREFUL(Stat.SPECIAL_DEFENSE, Stat.SPECIAL_ATTACK, "Bitter", "Dry"),
    QUIRKY(null, null, null, null);

    companion object {
        val allNonNeutral = values().filter { it.increased != null }
        
        fun random(): Nature = allNonNeutral.random()
        fun randomIncludingNeutral(): Nature = values().random()
    }

    fun getStatMultiplier(stat: Stat): Double = when {
        stat == increased -> 1.1
        stat == decreased -> 0.9
        else -> 1.0
    }
}

@Serializable
data class CalculatedStats(
    val hp: Int,
    val attack: Int,
    val defense: Int,
    val specialAttack: Int,
    val specialDefense: Int,
    val speed: Int
) {
    operator fun get(stat: Stat): Int = when (stat) {
        Stat.HP -> hp
        Stat.ATTACK -> attack
        Stat.DEFENSE -> defense
        Stat.SPECIAL_ATTACK -> specialAttack
        Stat.SPECIAL_DEFENSE -> specialDefense
        Stat.SPEED -> speed
    }
}