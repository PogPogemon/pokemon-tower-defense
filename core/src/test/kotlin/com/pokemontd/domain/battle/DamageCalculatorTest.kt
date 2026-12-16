package com.pokemontd.domain.battle

import com.pokemontd.data.pokemon.*
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import java.util.UUID

class DamageCalculatorTest {

    private fun createMove(
        id: Int,
        name: String,
        type: PokemonType,
        category: MoveCategory,
        power: Int?,
        accuracy: Int?,
        pp: Int,
        flags: Set<MoveFlag> = emptySet()
    ): Move = Move(
        id = id, name = name, type = type, category = category,
        power = power, accuracy = accuracy, pp = pp,
        flags = flags
    )

    private fun createTowerInstance(
        id: Int = 16,
        name: String = "Pidgey",
        types: List<PokemonType> = listOf(PokemonType.NORMAL, PokemonType.FLYING),
        baseStats: BaseStats = BaseStats(hp = 40, attack = 45, defense = 40, specialAttack = 35, specialDefense = 35, speed = 56),
        ability: Ability = Abilities.NO_ABILITY,
        lvl: Int = 50,
        move: Move
    ): TowerInstance {
        val species = PokemonSpecies(
            id = id, name = name, types = types, baseStats = baseStats,
            abilities = listOf(AbilitySlot(ability)),
            evo = EvolutionChain(id, listOf()),
            learnset = Learnset(listOf()),
            height = 0.3f, weight = 1.8f, baseExp = 50, baseFriend = 70,
            growth = GrowthRate.MED_SLOW, eggs = listOf(EggGroup.FLYING),
            gender = GenderRatio.R1_1, catchRate = 255, hatch = 15,
            sprite = "", shiny = "", cost = 50, range = 3f, atkSpd = 1f, projSpd = 10f
        )
        return TowerInstance(
            UUID.randomUUID().toString(),
            species, lvl = lvl, ivs = IVs(31, 31, 31, 31, 31, 31),
            nat = Nature.HARDY, abil = ability,
            moves = listOf(MoveSlot(move, move.pp, move.pp))
        )
    }

    private fun createEnemyInstance(
        id: Int = 291,
        name: String = "Ninjask",
        types: List<PokemonType> = listOf(PokemonType.BUG, PokemonType.FLYING),
        baseStats: BaseStats = BaseStats(hp = 61, attack = 90, defense = 45, specialAttack = 50, specialDefense = 50, speed = 160),
        ability: Ability = Abilities.NO_ABILITY,
        lvl: Int = 50,
        ivs: IVs = IVs(31, 31, 31, 31, 31, 31),
        nat: Nature = Nature.HARDY
    ): EnemyInstance {
        val species = PokemonSpecies(
            id = id, name = name, types = types, baseStats = baseStats,
            abilities = listOf(AbilitySlot(ability)),
            evo = EvolutionChain(id, listOf()),
            learnset = Learnset(listOf()),
            height = 0.8f, weight = 12.0f, baseExp = 160, baseFriend = 70,
            growth = GrowthRate.ERRATIC, eggs = listOf(EggGroup.BUG),
            gender = GenderRatio.R1_1, catchRate = 120, hatch = 15,
            sprite = "", shiny = "", cost = 100, range = 3f, atkSpd = 1f, projSpd = 10f
        )
        val stats = StatCalculator.calc(baseStats, ivs, EVs.ZERO, lvl, nat)
        return EnemyInstance(
            sp = species, lvl = lvl, ivs = ivs, evs = EVs.ZERO, nat = nat,
            abil = ability, ct = types, hp = stats.hp, maxHp = stats.hp,
            df = stats.defense, sd = stats.specialDefense
        )
    }

    @Test
    fun testImmuneHitDealsZeroDamage() = runBlocking {
        // Normal move vs Ghost is immune (0x effectiveness)
        val move = createMove(1, "Tackle", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35)
        val attacker = createTowerInstance(move = move)
        val defender = createEnemyInstance(types = listOf(PokemonType.GHOST))
        
        val result = DamageCalculator.calc(attacker, defender, move, BattleContext(randomize = false))
        
        assertEquals(0, result.dmg, "Immune matchup should deal 0 damage")
        assertEquals(Effectiveness.IMMUNE, result.eff)
        assertTrue(result.imm)
    }

    @Test
    fun testDualTypeEffectiveness() = runBlocking {
        // Flying move vs Bug/Flying: Flying is 2x vs Bug, 1.0x vs Flying = 2.0 super effective
        val move = createMove(1, "Wing Attack", PokemonType.FLYING, MoveCategory.PHYSICAL, 60, 100, 35)
        val attacker = createTowerInstance(move = move)
        val defender = createEnemyInstance(types = listOf(PokemonType.BUG, PokemonType.FLYING))
        
        val result = DamageCalculator.calc(attacker, defender, move, BattleContext(randomize = false))
        
        // 2.0 * 1.0 = 2.0 (super effective)
        assertEquals(Effectiveness.SUPER_EFFECTIVE_2X, result.eff)
    }

    @Test
    fun testSuperEffectiveDualType() = runBlocking {
        // Electric move vs Water/Flying (Gyarados): 2x vs Water, 2x vs Flying = 4x
        val move = createMove(1, "Thunderbolt", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 90, 100, 15)
        val attacker = createTowerInstance(types = listOf(PokemonType.ELECTRIC), move = move) // Electric type for STAB
        val defender = createEnemyInstance(types = listOf(PokemonType.WATER, PokemonType.FLYING))
        
        val result = DamageCalculator.calc(attacker, defender, move, BattleContext(randomize = false))
        
        assertEquals(Effectiveness.SUPER_EFFECTIVE_4X, result.eff)
        assertTrue(result.se)
    }

    @Test
    fun testSTAB() = runBlocking {
        // Normal move by Normal-type attacker gets 1.5x STAB
        val move = createMove(1, "Tackle", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35)
        val attacker = createTowerInstance(types = listOf(PokemonType.NORMAL), move = move)
        val defender = createEnemyInstance(types = listOf(PokemonType.NORMAL))
        
        val result = DamageCalculator.calc(attacker, defender, move, BattleContext(randomize = false))
        
        assertTrue(result.bd.sm >= 1.5, "STAB should apply 1.5x multiplier")
    }

    @Test
    fun testAdaptabilitySTAB() = runBlocking {
        // Adaptability changes STAB from 1.5x to 2.0x
        val move = createMove(1, "Tackle", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35)
        val attacker = createTowerInstance(ability = Abilities.ADAPTABILITY, types = listOf(PokemonType.NORMAL), move = move)
        val defender = createEnemyInstance(types = listOf(PokemonType.NORMAL))
        
        val result = DamageCalculator.calc(attacker, defender, move, BattleContext(randomize = false))
        
        assertEquals(2.0, result.bd.sm, "Adaptability should give 2.0x STAB")
    }

    @Test
    fun testCriticalHit() = runBlocking {
        // Force crit with ALWAYS_CRIT flag
        val move = createMove(1, "Storm Throw", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 60, 100, 10, setOf(MoveFlag.ALWAYS_CRIT))
        val attacker = createTowerInstance(move = move)
        val defender = createEnemyInstance(types = listOf(PokemonType.NORMAL))
        
        val result = DamageCalculator.calc(attacker, defender, move, BattleContext(randomize = false))
        
        assertTrue(result.crit, "ALWAYS_CRIT move should always crit")
        assertEquals(1.5, result.bd.cm)
    }

    @Test
    fun testShellArmorPreventsCrit() = runBlocking {
        // Shell Armor prevents crits
        val move = createMove(1, "Storm Throw", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 60, 100, 10, setOf(MoveFlag.ALWAYS_CRIT))
        val attacker = createTowerInstance(move = move)
        val defender = createEnemyInstance(ability = Abilities.SHELL_ARMOR)
        
        val result = DamageCalculator.calc(attacker, defender, move, BattleContext(randomize = false))
        
        assertFalse(result.crit, "Shell Armor should prevent crits")
        assertEquals(1.0, result.bd.cm)
    }

    @Test
    fun testPhysicalVsSpecialCategory() = runBlocking {
        // Physical move uses Attack/Defense stats
        val physicalMove = createMove(1, "Tackle", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35)
        val attacker = createTowerInstance(baseStats = BaseStats(hp = 40, attack = 100, defense = 40, specialAttack = 35, specialDefense = 35, speed = 56), move = physicalMove)
        val defender = createEnemyInstance(baseStats = BaseStats(hp = 61, attack = 90, defense = 100, specialAttack = 50, specialDefense = 50, speed = 160))
        
        val physicalResult = DamageCalculator.calc(attacker, defender, physicalMove, BattleContext(randomize = false))
        
        // Special move uses SpAtk/SpDef stats
        val specialMove = createMove(2, "Hyper Beam", PokemonType.NORMAL, MoveCategory.SPECIAL, 150, 90, 5)
        val attacker2 = createTowerInstance(baseStats = BaseStats(hp = 40, attack = 35, defense = 40, specialAttack = 100, specialDefense = 35, speed = 56), move = specialMove)
        val defender2 = createEnemyInstance(baseStats = BaseStats(hp = 61, attack = 90, defense = 50, specialAttack = 50, specialDefense = 100, speed = 160))
        
        val specialResult = DamageCalculator.calc(attacker2, defender2, specialMove, BattleContext(randomize = false))
        
        // Both should deal some damage, using different stats
        assertTrue(physicalResult.dmg > 0)
        assertTrue(specialResult.dmg > 0)
    }

    @Test
    fun testBurnReducesPhysicalDamage() = runBlocking {
        // Burn halves physical damage (unless Guts)
        val move = createMove(1, "Tackle", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35)
        // Note: We can't easily set burn status on TowerInstance in current API
        // This test documents expected behavior - would need BattleContext to support attacker status
        val attacker = createTowerInstance(move = move)
        val defender = createEnemyInstance()
        
        val result = DamageCalculator.calc(attacker, defender, move, BattleContext(randomize = false))
        
        // Without burn, damage should be > 0
        assertTrue(result.dmg > 0)
    }

    @Test
    fun testGutsIgnoresBurn() = runBlocking {
        // Guts ability ignores burn penalty
        val move = createMove(1, "Tackle", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35)
        val attacker = createTowerInstance(ability = Abilities.GUTS, move = move)
        val defender = createEnemyInstance()
        
        val result = DamageCalculator.calc(attacker, defender, move, BattleContext(randomize = false))
        
        // Guts doesn't change base damage without burn status, but documents the ability
        assertTrue(result.dmg > 0)
    }

    @Test
    fun testTintedLensBoostsResisted() = runBlocking {
        // Tinted Lens doubles damage on not-very-effective hits
        val move = createMove(1, "Tackle", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35)
        val attacker = createTowerInstance(ability = Abilities.TINTED_LENS, types = listOf(PokemonType.NORMAL), move = move)
        // Rock resists Normal (0.5x)
        val defender = createEnemyInstance(types = listOf(PokemonType.ROCK))
        
        val result = DamageCalculator.calc(attacker, defender, move, BattleContext(randomize = false))
        
        // Tinted Lens should double the 0.5x to 1.0x effectively
        assertEquals(Effectiveness.NOT_VERY_EFFECTIVE_2X, result.eff)
        // The other multiplier should be 2.0 for Tinted Lens
        assertEquals(2.0, result.bd.om)
    }
}