package com.pokemontd.data.pokemon

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*

class TypeChartTest {

    @Test
    fun testGroundSuperEffectiveOnElectric() {
        // Ground -> Electric = 2.0 (super effective)
        assertEquals(2.0, TypeChart.getEffectiveness(PokemonType.GROUND, PokemonType.ELECTRIC))
    }

    @Test
    fun testElectricImmuneToGround() {
        // Electric -> Ground = 0 (immune)
        assertEquals(0.0, TypeChart.getEffectiveness(PokemonType.ELECTRIC, PokemonType.GROUND))
    }

    @Test
    fun testFireResistsWater() {
        // Fire -> Water = 0.5 (not very effective)
        assertEquals(0.5, TypeChart.getEffectiveness(PokemonType.FIRE, PokemonType.WATER))
    }

    @Test
    fun testGrassSuperEffectiveOnWater() {
        // Grass -> Water = 2.0 (super effective)
        assertEquals(2.0, TypeChart.getEffectiveness(PokemonType.GRASS, PokemonType.WATER))
    }

    @Test
    fun testFightingSuperEffectiveOnDark() {
        // Fighting -> Dark = 2.0 (super effective)
        assertEquals(2.0, TypeChart.getEffectiveness(PokemonType.FIGHTING, PokemonType.DARK))
    }

    @Test
    fun testNormalImmuneToGhost() {
        // Normal -> Ghost = 0 (immune)
        assertEquals(0.0, TypeChart.getEffectiveness(PokemonType.NORMAL, PokemonType.GHOST))
    }

    @Test
    fun testGhostImmuneToNormal() {
        // Ghost -> Normal = 0 (immune)
        assertEquals(0.0, TypeChart.getEffectiveness(PokemonType.GHOST, PokemonType.NORMAL))
    }

    @Test
    fun testPsychicImmuneToDark() {
        // Psychic -> Dark = 0 (immune)
        assertEquals(0.0, TypeChart.getEffectiveness(PokemonType.PSYCHIC, PokemonType.DARK))
    }

    @Test
    fun testFlyingImmuneToGround() {
        // Flying -> Ground = 0 (immune)
        assertEquals(0.0, TypeChart.getEffectiveness(PokemonType.FLYING, PokemonType.GROUND))
    }

    @Test
    fun testSteelImmuneToPoison() {
        // Steel -> Poison = 0 (immune)
        assertEquals(0.0, TypeChart.getEffectiveness(PokemonType.STEEL, PokemonType.POISON))
    }

    @Test
    fun testFairySuperEffectiveOnDragon() {
        // Fairy -> Dragon = 2.0 (super effective)
        assertEquals(2.0, TypeChart.getEffectiveness(PokemonType.FAIRY, PokemonType.DRAGON))
    }

    @Test
    fun testDragonImmuneToFairy() {
        // Dragon -> Fairy = 0 (immune)
        assertEquals(0.0, TypeChart.getEffectiveness(PokemonType.DRAGON, PokemonType.FAIRY))
    }

    @Test
    fun testIceSuperEffectiveOnDragon() {
        // Ice -> Dragon = 2.0 (super effective)
        assertEquals(2.0, TypeChart.getEffectiveness(PokemonType.ICE, PokemonType.DRAGON))
    }

    @Test
    fun testRockSuperEffectiveOnFire() {
        // Rock -> Fire = 2.0 (super effective)
        assertEquals(2.0, TypeChart.getEffectiveness(PokemonType.ROCK, PokemonType.FIRE))
    }

    @Test
    fun testWaterSuperEffectiveOnFire() {
        // Water -> Fire = 2.0 (super effective)
        assertEquals(2.0, TypeChart.getEffectiveness(PokemonType.WATER, PokemonType.FIRE))
    }

    @Test
    fun testWaterNotVeryEffectiveOnGrass() {
        // Water -> Grass = 0.5 (not very effective)
        assertEquals(0.5, TypeChart.getEffectiveness(PokemonType.WATER, PokemonType.GRASS))
    }

    @Test
    fun testBugNotVeryEffectiveOnFighting() {
        // Bug -> Fighting = 0.5 (not very effective)
        assertEquals(0.5, TypeChart.getEffectiveness(PokemonType.BUG, PokemonType.FIGHTING))
    }

    @Test
    fun testPoisonSuperEffectiveOnFairy() {
        // Poison -> Fairy = 2.0 (super effective)
        assertEquals(2.0, TypeChart.getEffectiveness(PokemonType.POISON, PokemonType.FAIRY))
    }

    @Test
    fun testDarkSuperEffectiveOnPsychic() {
        // Dark -> Psychic = 2.0 (super effective)
        assertEquals(2.0, TypeChart.getEffectiveness(PokemonType.DARK, PokemonType.PSYCHIC))
    }

    @Test
    fun testGhostSuperEffectiveOnPsychic() {
        // Ghost -> Psychic = 2.0 (super effective)
        assertEquals(2.0, TypeChart.getEffectiveness(PokemonType.GHOST, PokemonType.PSYCHIC))
    }

    @Test
    fun testFairySuperEffectiveOnFighting() {
        // Fairy -> Fighting = 2.0 (super effective)
        assertEquals(2.0, TypeChart.getEffectiveness(PokemonType.FAIRY, PokemonType.FIGHTING))
    }

    @Test
    fun testSteelSuperEffectiveOnFairy() {
        // Steel -> Fairy = 2.0 (super effective)
        assertEquals(2.0, TypeChart.getEffectiveness(PokemonType.STEEL, PokemonType.FAIRY))
    }

    @Test
    fun testGroundSuperEffectiveOnElectric2() {
        // Ground -> Electric = 2.0 (super effective) - duplicate test with different name
        assertEquals(2.0, TypeChart.getEffectiveness(PokemonType.GROUND, PokemonType.ELECTRIC))
    }
}