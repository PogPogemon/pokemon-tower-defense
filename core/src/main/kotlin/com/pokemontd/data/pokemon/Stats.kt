package com.pokemontd.data.pokemon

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
}

fun Nature.mult(s: Stat): Double = when {
    s == this.inc -> 1.1
    s == this.dec -> 0.9
    else -> 1.0
}

fun Nature.random(): Nature = Nature.values().random()

@Serializable
data class CalculatedStats(val hp: Int, val attack: Int, val defense: Int, val specialAttack: Int, val specialDefense: Int, val speed: Int) {
    operator fun get(s: Stat): Int = when (s) {
        Stat.HP -> hp; Stat.ATTACK -> attack; Stat.DEFENSE -> defense
        Stat.SPECIAL_ATTACK -> specialAttack; Stat.SPECIAL_DEFENSE -> specialDefense; Stat.SPEED -> speed
    }
}