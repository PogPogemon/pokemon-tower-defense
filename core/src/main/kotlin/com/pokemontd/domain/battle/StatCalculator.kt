package com.pokemontd.domain.battle

import com.pokemontd.data.pokemon.*

object StatCalculator {
    
    fun calculateStats(
        baseStats: BaseStats,
        ivs: IVs,
        evs: EVs,
        level: Int,
        nature: Nature
    ): CalculatedStats {
        val hp = calculateHP(baseStats.hp, ivs[Stat.HP], evs[Stat.HP], level)
        val finalHP = if (baseStats.hp == 1) 1 else hp
        
        return CalculatedStats(
            hp = finalHP,
            attack = calculateOtherStat(baseStats.attack, ivs[Stat.ATTACK], evs[Stat.ATTACK], level, nature.getStatMultiplier(Stat.ATTACK)),
            defense = calculateOtherStat(baseStats.defense, ivs[Stat.DEFENSE], evs[Stat.DEFENSE], level, nature.getStatMultiplier(Stat.DEFENSE)),
            specialAttack = calculateOtherStat(baseStats.specialAttack, ivs[Stat.SPECIAL_ATTACK], evs[Stat.SPECIAL_ATTACK], level, nature.getStatMultiplier(Stat.SPECIAL_ATTACK)),
            specialDefense = calculateOtherStat(baseStats.specialDefense, ivs[Stat.SPECIAL_DEFENSE], evs[Stat.SPECIAL_DEFENSE], level, nature.getStatMultiplier(Stat.SPECIAL_DEFENSE)),
            speed = calculateOtherStat(baseStats.speed, ivs[Stat.SPEED], evs[Stat.SPEED], level, nature.getStatMultiplier(Stat.SPEED))
        )
    }
    
    private fun calculateHP(base: Int, iv: Int, ev: Int, level: Int): Int {
        val evContribution = ev / 4
        val baseValue = 2 * base + iv + evContribution
        return (baseValue * level / 100) + level + 10
    }
    
    private fun calculateOtherStat(base: Int, iv: Int, ev: Int, level: Int, natureMultiplier: Double): Int {
        val evContribution = ev / 4
        val baseValue = 2 * base + iv + evContribution
        val beforeNature = (baseValue * level / 100) + 5
        return (beforeNature * natureMultiplier).toInt()
    }
    
    fun calculateSingleStat(
        base: Int,
        iv: Int,
        ev: Int,
        level: Int,
        natureMultiplier: Double,
        isHP: Boolean = false
    ): Int {
        if (isHP) {
            if (base == 1) return 1
            return calculateHP(base, iv, ev, level)
        }
        return calculateOtherStat(base, iv, ev, level, natureMultiplier)
    }
    
    fun recalculateAfterLevelUp(
        currentStats: CalculatedStats,
        baseStats: BaseStats,
        ivs: IVs,
        evs: EVs,
        oldLevel: Int,
        newLevel: Int,
        nature: Nature
    ): CalculatedStats {
        return calculateStats(baseStats, ivs, evs, newLevel, nature)
    }
}