package com.pokemontd.domain.game

import com.pokemontd.data.pokemon.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.delay
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import java.util.UUID

class GameLoopTest {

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
    fun testPlaceInputBetweenTicksIsApplied() = runBlocking {
        val map = createTestMap()
        val initialState = GameState(
            map = map,
            pl = Player(cur = 500, lives = 20, sel = 16)
        )
        
        val gameLoop = GameLoop(initialState, gameData)
        gameLoop.start()
        
        try {
            // Send PLACE input between ticks (simulate user tapping between ticks)
            val tapPos = FloatPos(3 * 64f + 32f, 4 * 64f + 32f) // center of tile (3,4)
            val placeInput = InputState(
                tap = tapPos,
                ua = UiAction.PLACE
            )
            gameLoop.setInput(placeInput)
            
            // Wait for a few ticks to process - give more time for worker thread
            delay(500)
            
            val state = gameLoop.cur()
            
            // Verify tower was placed
            assertEquals(1, state.tw.size)
            val tower = state.tw.values.first()
            assertEquals(GridPos(3, 4), tower.gp)
            assertEquals(16, tower.inst.sp.id)
        } finally {
            gameLoop.stop()
        }
    }

    @Test
    fun testRestartWorksAfterGameOver() = runBlocking {
        val map = createTestMap()
        val initialState = GameState(
            map = map,
            pl = Player(cur = 100, lives = 5, sel = 16),
            spd = GameSpd.NORMAL
        )
        
        val gameLoop = GameLoop(initialState, gameData)
        gameLoop.start()
        
        try {
            // Add a tower
            val towerId = UUID.randomUUID().toString()
            val tower = Tower(
                towerId,
                TowerInstance(UUID.randomUUID().toString(), createTestGameData().species[16]!!),
                GridPos(3, 4)
            )
            
            var state = initialState.copy(tw = mapOf(towerId to tower))
            gameLoop.setState(state)
            
            // Simulate game over by setting lives to 0
            state = state.copy(pl = state.pl.copy(lives = 0), over = true, win = false)
            gameLoop.setState(state)
            
            // Verify state immediately after setState
            var stateAfterSet = gameLoop.cur()
            assertTrue(stateAfterSet.over)
            assertEquals(GameSpd.PAUSED, stateAfterSet.spd)
            
            // Send RESTART input
            gameLoop.setInput(InputState(ua = UiAction.RESTART))
            
            // Wait for restart to process - poll until state changes
            var restartedState = gameLoop.cur()
            var attempts = 0
            while (restartedState.over || restartedState.tw.isNotEmpty() || restartedState.cw != 0) {
                delay(50)
                restartedState = gameLoop.cur()
                attempts++
                if (attempts > 20) break
            }
            
            // Verify state was reset
            assertEquals(map.startCurrency, restartedState.pl.cur)
            assertEquals(map.startLives, restartedState.pl.lives)
            assertEquals(GameSpd.NORMAL, restartedState.spd)
            assertFalse(restartedState.over)
            assertTrue(restartedState.tw.isEmpty())
            assertEquals(0, restartedState.cw)
        } finally {
            gameLoop.stop()
        }
    }

    @Test
    fun testPauseResumeKeepsSpeed() = runBlocking {
        val map = createTestMap()
        val initialState = GameState(
            map = map,
            pl = Player(cur = 500, lives = 20, sel = 16)
        )
        
        val gameLoop = GameLoop(initialState, gameData)
        gameLoop.start()
        
        try {
            // Set speed to FAST
            gameLoop.setSpeed(GameSpd.FAST)
            assertEquals(GameSpd.FAST, gameLoop.cur().spd)
            
            // Pause
            gameLoop.pause()
            assertEquals(GameSpd.PAUSED, gameLoop.cur().spd)
            
            // Resume - should return to FAST
            gameLoop.resume()
            assertEquals(GameSpd.FAST, gameLoop.cur().spd)
        } finally {
            gameLoop.stop()
        }
    }

    @Test
    fun testInputWhilePausedIsProcessed() = runBlocking {
        val map = createTestMap()
        val initialState = GameState(
            map = map,
            pl = Player(cur = 500, lives = 20, sel = 16)
        )
        
        val gameLoop = GameLoop(initialState, gameData)
        gameLoop.start()
        
        try {
            // Pause the game
            gameLoop.pause()
            assertEquals(GameSpd.PAUSED, gameLoop.cur().spd)
            
            // Send PLACE input while paused
            val towerPos = FloatPos(3 * 64f + 32f, 4 * 64f + 32f)
            val placeInput = InputState(
                tap = towerPos,
                ua = UiAction.PLACE
            )
            gameLoop.setInput(placeInput)
            
            // Resume - input should be processed
            gameLoop.resume()
            
            // Wait for tick to process - give more time for worker thread
            delay(500)
            
            val state = gameLoop.cur()
            // Tower should have been placed
            assertEquals(1, state.tw.size)
        } finally {
            gameLoop.stop()
        }
    }
}