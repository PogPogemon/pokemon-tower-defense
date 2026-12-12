package com.pokemontd.domain.battle

import com.pokemontd.data.pokemon.*
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

object DamageCalculator {
    private const val RANDOM_MIN = 0.85
    private const val RANDOM_MAX = 1.0
    private const val CRIT_MULTIPLIER = 1.5
    private const val STAB_MULTIPLIER = 1.5
    private const val ADAPTABILITY_STAB_MULTIPLIER = 2.0
    private const val BURN_PHYSICAL_PENALTY = 0.5

    fun calculateDamage(attacker: TowerInstance, defender: EnemyInstance, move: Move, context: BattleContext = BattleContext.DEFAULT): DamageResult {
        if (move.category == MoveCategory.STATUS || move.power == null) {
            return DamageResult(damage = 0, effectiveness = Effectiveness.NEUTRAL, isCritical = false, breakdown = DamageBreakdown(moveName = move.name))
        }

        val power = move.power!!
        val level = attacker.level
        val (attackStat, defenseStat) = getAttackDefenseStats(attacker, defender, move, context)
        var damage = calculateBaseDamage(level, power, attackStat, defenseStat)
        val breakdown = DamageBreakdown(moveName = move.name, baseDamage = damage)

        val targetsMod = if (context.isMultiTarget) 0.75 else 1.0
        damage = floor(damage * targetsMod).toInt()
        breakdown.targetsModifier = targetsMod

        val weatherMod = calculateWeatherModifier(move, context.weather)
        damage = floor(damage * weatherMod).toInt()
        breakdown.weatherModifier = weatherMod

        val (isCritical, critMod) = calculateCriticalHit(attacker, defender, move, context)
        damage = floor(damage * critMod).toInt()
        breakdown.isCritical = isCritical
        breakdown.criticalModifier = critMod

        val randomMod = RANDOM_MIN + (RANDOM_MAX - RANDOM_MIN) * Math.random()
        damage = floor(damage * randomMod).toInt()
        breakdown.randomModifier = randomMod

        val stabMod = calculateSTAB(attacker, move)
        damage = floor(damage * stabMod).toInt()
        breakdown.stabModifier = stabMod

        val typeMod = TypeChart.getEffectiveness(move.type, defender.currentTypes)
        damage = floor(damage * typeMod).toInt()
        breakdown.typeEffectiveness = Effectiveness.fromMultiplier(typeMod)
        breakdown.typeModifier = typeMod

        val burnMod = calculateBurnModifier(attacker, move)
        damage = floor(damage * burnMod).toInt()
        breakdown.burnModifier = burnMod

        val otherMod = calculateOtherModifiers(attacker, defender, move, context)
        damage = floor(damage * otherMod).toInt()
        breakdown.otherModifier = otherMod

        damage = max(1, damage)

        return DamageResult(damage = damage, effectiveness = Effectiveness.fromMultiplier(typeMod), isCritical = isCritical, breakdown = breakdown)
    }

    private fun calculateBaseDamage(level: Int, power: Int, attack: Int, defense: Int): Int {
        var dmg = (2 * level / 5.0 + 2).toInt()
        dmg = floor(dmg * power * attack / defense).toInt()
        dmg = floor(dmg / 50.0).toInt()
        dmg += 2
        return dmg
    }

    private fun getAttackDefenseStats(attacker: TowerInstance, defender: EnemyInstance, move: Move, context: BattleContext): Pair<Int, Int> {
        val isPhysical = move.category == MoveCategory.PHYSICAL
        var attack = if (isPhysical) attacker.attack else attacker.specialAttack
        var defense = if (isPhysical) defender.defense else defender.specialDefense

        val attackStage = context.attackerStatStages[if (isPhysical) Stat.ATTACK else Stat.SPECIAL_ATTACK] ?: 0
        attack = applyStatStage(attack, attackStage)
        val defenseStage = context.defenderStatStages[if (isPhysical) Stat.DEFENSE else Stat.SPECIAL_DEFENSE] ?: 0
        defense = applyStatStage(defense, defenseStage)

        if (attacker.ability.id == 109) { defense = if (isPhysical) defender.defense else defender.specialDefense }
        return attack to defense
    }

    private fun applyStatStage(stat: Int, stage: Int): Int {
        val s = stage.coerceIn(-6, 6)
        val (num, den) = when (s) { -6 -> 2 to 8; -5 -> 2 to 7; -4 -> 2 to 6; -3 -> 2 to 5; -2 -> 2 to 4; -1 -> 2 to 3; 0 -> 2 to 2; 1 -> 3 to 2; 2 -> 4 to 2; 3 -> 5 to 2; 4 -> 6 to 2; 5 -> 7 to 2; 6 -> 8 to 2; else -> 2 to 2 }
        return floor(stat * num / den.toDouble()).toInt()
    }

    private fun calculateWeatherModifier(move: Move, weather: Weather): Double = when {
        weather == Weather.RAIN -> when { move.type == PokemonType.WATER -> 1.5; move.type == PokemonType.FIRE -> 0.5; else -> 1.0 }
        weather == Weather.HARSH_SUNLIGHT -> when { move.type == PokemonType.FIRE -> 1.5; move.type == PokemonType.WATER -> 0.5; else -> 1.0 }
        else -> 1.0
    }

    private fun calculateCriticalHit(attacker: TowerInstance, defender: EnemyInstance, move: Move, context: BattleContext): Pair<Boolean, Double> {
        if (MoveFlag.ALWAYS_CRIT in move.flags) return true to CRIT_MULTIPLIER
        if (defender.ability.id in setOf(4, 73)) return false to 1.0
        if (context.defenderVolatileStatuses.contains(VolatileStatus.LUCKY_CHANT)) return false to 1.0

        var critStage = 0
        critStage += if (MoveFlag.HIGH_CRIT in move.flags) 1 else 0
        critStage += context.attackerCritStageBoost
        if (attacker.ability.id == 105) critStage += 1
        if (attacker.heldItem?.id == 232) critStage += 1
        if (attacker.heldItem?.id == 233) critStage += 1

        val critRate = when (critStage) { 0 -> 1.0 / 24.0; 1 -> 1.0 / 8.0; 2 -> 1.0 / 2.0; else -> 1.0 }
        val isCritical = Math.random() < critRate
        return isCritical to if (isCritical) CRIT_MULTIPLIER else 1.0
    }

    private fun calculateSTAB(attacker: TowerInstance, move: Move): Double {
        val hasType = attacker.currentTypes.contains(move.type)
        if (!hasType) return 1.0
        if (attacker.ability.id == 91) return ADAPTABILITY_STAB_MULTIPLIER
        return STAB_MULTIPLIER
    }

    private fun calculateBurnModifier(attacker: TowerInstance, move: Move): Double {
        if (move.category != MoveCategory.PHYSICAL) return 1.0
        val isBurned = attacker.hasStatus(StatusCondition.BURN)
        if (!isBurned) return 1.0
        if (attacker.ability.id == 62) return 1.0
        return BURN_PHYSICAL_PENALTY
    }

    private fun calculateOtherModifiers(attacker: TowerInstance, defender: EnemyInstance, move: Move, context: BattleContext): Double {
        var modifier = 1.0
        when (attacker.ability.id) {
            110 -> { val typeEff = TypeChart.getEffectiveness(move.type, defender.currentTypes); if (typeEff < 1.0 && typeEff > 0.0) modifier *= 2.0 }
            125 -> { if (move.effects.isNotEmpty()) modifier *= 1.3 }
            147 -> { if (context.attackerMovesLast) modifier *= 1.3 }
            181 -> { if (move.isContact) modifier *= 1.3 }
            94 -> { if (move.isPunch) modifier *= 1.2 }
            184 -> { if (move.isBite) modifier *= 1.5 }
            178 -> { if (move.isPulse) modifier *= 1.5 }
            252 -> { if (move.type == PokemonType.STEEL) modifier *= 1.5 }
            260 -> { if (move.type == PokemonType.ELECTRIC) modifier *= 1.5 }
            261 -> { if (move.type == PokemonType.DRAGON) modifier *= 1.5 }
        }
        attacker.heldItem?.let { item -> when (item.effect) { ItemEffect.TYPE_BOOST -> { if (item.parameters["boost_type"]?.toInt() == move.type.id) modifier *= 1.2 }; ItemEffect.STAT_BOOST -> { if (item.parameters["multiplier"] != null) modifier *= item.parameters["multiplier"]!! } } }
        when (defender.ability.id) {
            111, 116, 161 -> { val typeEff = TypeChart.getEffectiveness(move.type, defender.currentTypes); if (typeEff > 1.0) modifier *= 0.75 }
            136 -> { if (defender.currentHP == defender.maxHP) modifier *= 0.5 }
            235 -> { if (defender.currentHP == defender.maxHP) modifier *= 0.5 }
            218 -> { if (move.isContact) modifier *= 0.5; if (move.type == PokemonType.FIRE) modifier *= 2.0 }
            244 -> { if (move.isSound) modifier *= 0.5 }
            246 -> { if (move.category == MoveCategory.SPECIAL) modifier *= 0.5 }
            47 -> { if (move.type in setOf(PokemonType.FIRE, PokemonType.ICE)) modifier *= 0.5 }
            85 -> { if (move.type == PokemonType.FIRE) modifier *= 0.5 }
            87 -> { if (move.type == PokemonType.FIRE) modifier *= 1.25 }
        }
        defender.heldItem?.let { item -> if (item.effect == ItemEffect.TYPE_BOOST && item.parameters["reduce_super_effective"] == 1.0) { val berryType = item.parameters["berry_type"]?.toInt(); if (berryType == move.type.id && TypeChart.getEffectiveness(move.type, defender.currentTypes) > 1.0) modifier *= 0.5 } }
        modifier *= calculateTerrainModifier(move, context.terrain)
        return modifier
    }

    private fun calculateTerrainModifier(move: Move, terrain: Terrain): Double = when (terrain) {
        Terrain.ELECTRIC -> if (move.type == PokemonType.ELECTRIC) 1.3 else 1.0
        Terrain.GRASSY -> if (move.type == PokemonType.GRASS) 1.3 else 1.0
        Terrain.MISTY -> if (move.type == PokemonType.DRAGON) 0.5 else 1.0
        Terrain.PSYCHIC -> if (move.type == PokemonType.PSYCHIC) 1.3 else 1.0
        else -> 1.0
    }

    fun estimateDamage(attacker: TowerInstance, defender: EnemyInstance, move: Move, context: BattleContext = BattleContext.DEFAULT): Int {
        val result = calculateDamage(attacker, defender, move, context.copy(skipRandom = true))
        return result.damage
    }

    fun calculateDamageRange(attacker: TowerInstance, defender: EnemyInstance, move: Move, context: BattleContext = BattleContext.DEFAULT): IntRange {
        val baseResult = calculateDamage(attacker, defender, move, context.copy(skipRandom = true))
        val minDamage = (baseResult.damage * RANDOM_MIN).toInt().coerceAtLeast(1)
        val maxDamage = baseResult.damage.coerceAtLeast(1)
        return minDamage..maxDamage
    }
}

data class BattleContext(
    val weather: Weather = Weather.NONE, val terrain: Terrain = Terrain.NONE,
    val attackerStatStages: Map<Stat, Int> = emptyMap(), val defenderStatStages: Map<Stat, Int> = emptyMap(),
    val attackerCritStageBoost: Int = 0, val attackerMovesLast: Boolean = false,
    val isMultiTarget: Boolean = false, val skipRandom: Boolean = false,
    val defenderVolatileStatuses: Set<VolatileStatus> = emptySet(), val turnNumber: Int = 0
) { companion object { val DEFAULT = BattleContext() } }

@Serializable
data class EnemyInstance(
    val species: PokemonSpecies, val level: Int, val ivs: IVs, val evs: EVs,
    val nature: Nature, val ability: Ability, val currentTypes: List<PokemonType>,
    val currentHP: Int, val maxHP: Int, val defense: Int, val specialDefense: Int,
    val heldItem: HeldItem? = null, val volatileStatuses: Set<VolatileStatus> = emptySet()
) { val defenseStat: Int get() = defense; val specialDefenseStat: Int get() = specialDefense }

@Serializable
data class DamageResult(val damage: Int, val effectiveness: Effectiveness, val isCritical: Boolean, val breakdown: DamageBreakdown) {
    val isSuperEffective: Boolean get() = effectiveness.multiplier > 1.0
    val isNotVeryEffective: Boolean get() = effectiveness.multiplier < 1.0 && effectiveness.multiplier > 0.0
    val isImmune: Boolean get() = effectiveness.multiplier == 0.0
}

@Serializable
data class DamageBreakdown(
    val moveName: String, val baseDamage: Int = 0, val targetsModifier: Double = 1.0,
    val weatherModifier: Double = 1.0, val isCritical: Boolean = false, val criticalModifier: Double = 1.0,
    val randomModifier: Double = 1.0, val stabModifier: Double = 1.0,
    val typeEffectiveness: Effectiveness = Effectiveness.NEUTRAL, val typeModifier: Double = 1.0,
    val burnModifier: Double = 1.0, val otherModifier: Double = 1.0
) {
    val finalDamage: Int get() = (((((((baseDamage.toDouble() * targetsModifier).toInt() * weatherModifier).toInt() * criticalModifier).toInt() * randomModifier).toInt() * stabModifier).toInt() * typeModifier).toInt() * burnModifier).toInt() * otherModifier).toInt()
    fun toDebugString(): String = buildString { appendLine("$moveName Damage Breakdown:"); appendLine("  Base: $baseDamage"); appendLine("  Targets: ×$targetsModifier"); appendLine("  Weather: ×$weatherModifier"); appendLine("  Critical: ${if (isCritical) "YES (×$criticalModifier)" else "NO"}"); appendLine("  Random: ×${String.format("%.2f", randomModifier)}"); appendLine("  STAB: ×$stabModifier"); appendLine("  Type: ${typeEffectiveness.name} (×$typeModifier)"); appendLine("  Burn: ×$burnModifier"); appendLine("  Other: ×$otherModifier"); appendLine("  Final: $finalDamage") }
}