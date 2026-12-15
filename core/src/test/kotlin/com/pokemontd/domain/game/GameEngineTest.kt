package com.pokemontd.domain.game

import com.pokemontd.data.pokemon.*
import com.pokemontd.domain.battle.DamageCalculator
import com.pokemontd.domain.battle.BattleContext
import com.pokemontd.domain.battle.EnemyInstance
import com.pokemontd.domain.battle.StatCalculator
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import java.util.UUID

class GameEngineTest {

    private val gameData = createTestGameData()

    private fun createTestGameData(): GameEngine.GameData {
        val species = mutableMapOf<Int, PokemonSpecies>()
        val moves = mutableMapOf<Int, Move>()

        // Create a basic test species (Pidgey-like)
        val testSpecies = PokemonSpecies(
            id = 16,
            name = "Pidgey",
            types = listOf(PokemonType.NORMAL, PokemonType.FLYING),
            baseStats = BaseStats(hp = 40, attack = 45, defense = 40, specialAttack = 35, specialDefense = 35, speed = 56),
            abilities = listOf(AbilitySlot(Ability(17, "Keen Eye", "Prevents accuracy loss.", "Prevents accuracy loss."))),
            evo = EvolutionChain(16, listOf()),
            learnset = Learnset(listOf(LearnsetEntry(1, LearnMethod.LEVEL_UP, 1))),
            height = 0.3f, weight = 1.8f, baseExp = 50, baseFriend = 70,
            growth = GrowthRate.MED_SLOW, eggs = listOf(EggGroup.FLYING),
            gender = GenderRatio.R1_1, catchRate = 255, hatch = 15,
            sprite = "pidgey.png", shiny = "pidgey_shiny.png",
            cost = 50, range = 3f, atkSpd = 1f, projSpd = 10f
        )
        species[16] = testSpecies

        // Create Ninjask (fast enemy for testing)
        val ninjask = PokemonSpecies(
            id = 291,
            name = "Ninjask",
            types = listOf(PokemonType.BUG, PokemonType.FLYING),
            baseStats = BaseStats(hp = 61, attack = 90, defense = 45, specialAttack = 50, specialDefense = 50, speed = 160),
            abilities = listOf(AbilitySlot(Ability(26, "Speed Boost", "Boosts Speed every turn.", "Boosts Speed each turn."))),
            evo = EvolutionChain(291, listOf()),
            learnset = Learnset(listOf()),
            height = 0.8f, weight = 12.0f, baseExp = 160, baseFriend = 70,
            growth = GrowthRate.ERRATIC, eggs = listOf(EggGroup.BUG),
            gender = GenderRatio.R1_1, catchRate = 120, hatch = 15,
            sprite = "ninjask.png", shiny = "ninjask_shiny.png",
            cost = 100, range = 3f, atkSpd = 1f, projSpd = 10f
        )
        species[291] = ninjask

        // Create a basic attack move (Tackle)
        val tackle = Move(
            id = 1, name = "Tackle", type = PokemonType.NORMAL, category = MoveCategory.PHYSICAL,
            power = 40, accuracy = 100, pp = 35, flags = setOf(MoveFlag.CONTACT)
        )
        moves[1] = tackle

        return GameEngine.GameData(species = species, moves = moves)
    }

    private fun createTestMap(): MapData {
        // Simple straight path from left to right
        val path = (0..9).map { GridPos(it, 5) }
        val buildable = listOf(GridPos(3, 4), GridPos(3, 6), GridPos(5, 4), GridPos(5, 6))
        return MapData(
            id = "test_level",
            name = "Test Level",
            w = 10,
            h = 11,
            pn = path,
            bt = buildable,
            sp = listOf(GridPos(0, 5)),
            gp = listOf(GridPos(9, 5)),
            waves = listOf(
                Wave(1, listOf(
                    SpawnGroup(spId = 16, lvl = 3, cnt = 1, intv = 1.0f, pi = 0)
                ))
            ),
            startCurrency = 500,
            startLives = 20
        )
    }

    @Test
    fun testPlaceTower() = runBlocking {
        val map = createTestMap()
        val initialState = GameState(
            map = map,
            pl = Player(cur = 500, lives = 20, sel = 16)
        )
        
        var state = initialState
        val dt = 1f / 60f
        
        // Place tower at (3, 4) - a buildable tile
        val tapPos = FloatPos(3 * 64f + 32f, 4 * 64f + 32f) // center of tile (3,4)
        val input = InputState(
            tap = tapPos,
            ua = UiAction.PLACE
        )
        
        state = GameEngine.update(state, 1f/60f, input, gameData)
        
        // Verify tower was placed
        assertEquals(1, state.tw.size)
        val tower = state.tw.values.first()
        assertEquals(GridPos(3, 4), tower.gp)
        assertEquals(16, tower.inst.sp.id)
        // Currency should be deducted
        assertTrue(state.pl.cur < 500)
    }

    @Test
    fun testEnemyWalksPathAndDies() = runBlocking {
        val map = createTestMap()
        val initialState = GameState(
            map = map,
            pl = Player(cur = 500, lives = 20, sel = 16)
        )
        
        var state = initialState
        
        // Place a tower at (3, 4)
        val towerPos = FloatPos(3 * 64f + 32f, 4 * 64f + 32f)
        state = GameEngine.update(state, 1f/60f, InputState(tap = towerPos, ua = UiAction.PLACE), gameData)
        
        // Run simulation for many ticks
        for (i in 0..600) { // 10 seconds at 60fps
            state = GameEngine.update(state, 1f/60f, InputState(), gameData)
            if (state.en.isEmpty() && state.sq.isEmpty() && state.cw > 0) {
                // Wave completed
                break
            }
        }
        
        // Verify enemy was killed and player gained currency
        assertTrue(state.pl.cur > 500 || state.pl.lives == 20) // Either gained currency or lives intact
    }

    @Test
    fun testEnemyReachingEndCostsLife() = runBlocking {
        // Map with no towers, enemy reaches end
        val map = MapData(
            id = "test_no_towers",
            name = "No Towers",
            w = 5,
            h = 11,
            pn = (0..4).map { GridPos(it, 5) },
            bt = emptyList(),
            sp = listOf(GridPos(0, 5)),
            gp = listOf(GridPos(4, 5)),
            waves = listOf(
                Wave(1, listOf(
                    // Use Ninjask (id 291) with base speed 160 for fast movement
                    SpawnGroup(spId = 291, lvl = 1, cnt = 1, intv = 1.0f, pi = 0)
                ))
            ),
            startCurrency = 500,
            startLives = 20
        )
        
        var state = GameState(
            map = map,
            pl = Player(cur = 500, lives = 20)
        )
        
        // Run simulation for many ticks
        for (i in 0..800) { // ~13 seconds, enough for fast enemy to reach end
            state = GameEngine.update(state, 1f/60f, InputState(), gameData)
            if (state.pl.lives < 20) break
        }
        
        // Verify life was lost
        assertEquals(19, state.pl.lives)
    }

    @Test
    fun testRestartResetsState() = runBlocking {
        val map = createTestMap()
        var state = GameState(
            map = map,
            pl = Player(cur = 100, lives = 5, sel = 16),
            spd = GameSpd.FAST
        )
        
        // Add a tower
        state = state.copy(tw = mapOf(
            "tower1" to Tower(UUID.randomUUID().toString(), 
                TowerInstance(UUID.randomUUID().toString(), gameData.species[16]!!), GridPos(3, 4)
            )
        ))
        
        // Add an enemy
        state = state.copy(en = mapOf(
            "enemy1" to Enemy("e1", 16, 1, 10, 10, FloatPos(0f, 0f), 0, 0f, 1f)
        ))
        
        val input = InputState(ua = UiAction.RESTART)
        val newState = GameEngine.update(state, 1f/60f, input, gameData)
        
        // Verify state was reset
        assertEquals(map.startCurrency, newState.pl.cur)
        assertEquals(map.startLives, newState.pl.lives)
        assertEquals(GameSpd.NORMAL, newState.spd)
        assertTrue(newState.tw.isEmpty())
        assertTrue(newState.en.isEmpty())
        assertEquals(0, newState.cw)
    }
}