package com.pokemontd.domain.battle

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
}