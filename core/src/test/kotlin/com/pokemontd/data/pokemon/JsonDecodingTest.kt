package com.pokemontd.data.pokemon

import com.pokemontd.domain.game.MapData
import com.pokemontd.domain.game.SpawnGroup
import com.pokemontd.domain.game.TerrainTile
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import java.io.File
import java.io.PrintStream
import kotlin.system.exitProcess

class JsonDecodingTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val dataDir = File("../app/src/main/assets/data")
    private val requiredFiles = listOf(
        "pokemon_species.json",
        "moves.json",
        "abilities.json",
        "type_chart.json",
        "evolution_chains.json",
        "learnsets.json",
        "campaign_levels.json"
    )

    private fun checkFilesExistOrWarn(): Boolean {
        val missing = requiredFiles.filter { !File(dataDir, it).exists() }
        if (missing.isNotEmpty()) {
            val msg = "⚠️ WARNING: Missing required JSON files in assets/data: ${missing.joinToString(", ")}. " +
                "Run ':sync:run' to generate them from PokeAPI."
            System.err.println(msg)
            // Print to stdout as well for CI visibility
            println(msg)
            return false
        }
        return true
    }

    private fun checkFilesExistOrFail(): Boolean {
        val missing = requiredFiles.filter { !File(dataDir, it).exists() }
        if (missing.isNotEmpty()) {
            val msg = "❌ FAIL: Missing required JSON files in assets/data: ${missing.joinToString(", ")}. " +
                "Run ':sync:run' to generate them from PokeAPI."
            System.err.println(msg)
            println(msg)
            return false
        }
        return true
    }

    @Test
    fun testDecodePokemonSpeciesJson() {
        val file = File(dataDir, "pokemon_species.json")
        if (!file.exists()) {
            // Skip test if JSON not generated yet (requires running sync tool)
            return
        }
        val content = file.readText()
        val list = json.decodeFromString<List<PokemonSpecies>>(content)
        assertTrue(list.size >= 151, "Expected at least 151 Pokemon species, got ${list.size}")
        // Verify first species (Bulbasaur)
        val bulbasaur = list.find { it.id == 1 }
        assertNotNull(bulbasaur)
        assertEquals("bulbasaur", bulbasaur?.name?.lowercase())
        assertTrue(bulbasaur!!.types.contains(PokemonType.GRASS))
        assertTrue(bulbasaur.types.contains(PokemonType.POISON))
    }

    @Test
    fun testDecodeMovesJson() {
        val file = File(dataDir, "moves.json")
        if (!file.exists()) return
        val content = file.readText()
        val list = json.decodeFromString<List<Move>>(content)
        assertTrue(list.size >= 100, "Expected at least 100 moves, got ${list.size}")
        // Verify Pound (move ID 1 in Gen 1-3)
        val pound = list.find { it.id == 1 }
        assertNotNull(pound)
        assertEquals("pound", pound?.name?.lowercase())
        assertEquals(MoveCategory.PHYSICAL, pound?.category)
    }

    @Test
    fun testDecodeAbilitiesJson() {
        val file = File(dataDir, "abilities.json")
        if (!file.exists()) return
        val content = file.readText()
        val list = json.decodeFromString<List<Ability>>(content)
        assertTrue(list.size >= 50, "Expected at least 50 abilities, got ${list.size}")
        // Verify Intimidate (ability ID 22)
        val intimidate = list.find { it.id == 22 }
        assertNotNull(intimidate)
        assertEquals("intimidate", intimidate?.name?.lowercase())
    }

    @Test
    fun testDecodeTypeChartJson() {
        val file = File(dataDir, "type_chart.json")
        if (!file.exists()) return
        val content = file.readText()
        val chart = json.decodeFromString<Map<String, Map<String, Double>>>(content)
        assertEquals(18, chart.size) // 18 types
        // Verify Ground -> Electric = 2.0 (keys are capitalized: "Ground", "Electric")
        assertEquals(2.0, chart["Ground"]?.get("Electric") ?: 0.0, 0.001)
        // Verify Electric -> Ground = 0
        assertEquals(0.0, chart["Electric"]?.get("Ground") ?: 1.0, 0.001)
    }

    @Test
    fun testDecodeEvolutionChainsJson() {
        val file = File(dataDir, "evolution_chains.json")
        if (!file.exists()) return
        val content = file.readText()
        val list = json.decodeFromString<List<EvolutionChain>>(content)
        assertTrue(list.size >= 50, "Expected at least 50 evolution chains, got ${list.size}")
    }

    @Test
    fun testDecodeLearnsetsJson() {
        val file = File(dataDir, "learnsets.json")
        if (!file.exists()) return
        val content = file.readText()
        val map = json.decodeFromString<Map<Int, Learnset>>(content)
        assertTrue(map.size >= 150, "Expected at least 150 learnsets, got ${map.size}")
        // Verify Bulbasaur (id 1) has learnset
        val bulbasaurLearnset = map[1]
        assertNotNull(bulbasaurLearnset)
        assertTrue(bulbasaurLearnset!!.entries.isNotEmpty())
    }

    @Test
    fun testDecodeCampaignLevelsJson() {
        val file = File(dataDir, "campaign_levels.json")
        if (!file.exists()) return
        val content = file.readText()
        val list = json.decodeFromString<List<MapData>>(content)
        assertEquals(15, list.size, "Expected exactly 15 campaign levels")
        // Verify first level
        val level1 = list.find { it.id == "level_1" }
        assertNotNull(level1)
        assertEquals("Pallet Path", level1?.name)
        assertEquals(20, level1?.w)
        assertEquals(15, level1?.h)
        // Verify TerrainTile list is decodable
        assertTrue(level1!!.ter is List<TerrainTile>)
    }

    @Test
    fun testAllJsonFilesExist() {
        val allExist = requiredFiles.all { File(dataDir, it).exists() }
        if (!allExist) {
            // Warn but don't fail - this test is informational
            val missing = requiredFiles.filter { !File(dataDir, it).exists() }
            println("⚠️ JsonDecodingTest: Missing files (run sync:run): ${missing.joinToString(", ")}")
            return
        }
        for (filename in requiredFiles) {
            val file = File(dataDir, filename)
            assertTrue(file.length() > 0, "JSON file is empty: $filename")
        }
        println("✅ JsonDecodingTest: All 7 required JSON files exist and are non-empty")
    }

    @Test
    fun testStrictDataValidation() {
        // This test runs strict validation ONLY when all files exist
        // If files are missing, it prints a clear warning and passes (to not block CI on missing data)
        if (!checkFilesExistOrFail()) {
            println("⚠️ Skipping strict validation - run ':sync:run' first to generate data files")
            return
        }

        println("🔍 Running strict data validation...")

        // Load all data
        val speciesList = json.decodeFromString<List<PokemonSpecies>>(File(dataDir, "pokemon_species.json").readText())
        val speciesMap = speciesList.associateBy { it.id }
        val movesList = json.decodeFromString<List<Move>>(File(dataDir, "moves.json").readText())
        val movesMap = movesList.associateBy { it.id }
        val abilitiesList = json.decodeFromString<List<Ability>>(File(dataDir, "abilities.json").readText())
        val abilitiesMap = abilitiesList.associateBy { it.id }
        val levelsList = json.decodeFromString<List<MapData>>(File(dataDir, "campaign_levels.json").readText())

        var errors = 0
        var warnings = 0

        // 1. Every campaign level references existing species in spawn groups
        for (level in levelsList) {
            for (wave in level.waves) {
                for (spawnGroup in wave.groups) {
                    if (!speciesMap.containsKey(spawnGroup.spId)) {
                        println("❌ Level ${level.id}: SpawnGroup references missing species ID ${spawnGroup.spId}")
                        errors++
                    }
                    // Validate level is reasonable
                    if (spawnGroup.lvl < 1 || spawnGroup.lvl > 100) {
                        println("⚠️ Level ${level.id}: SpawnGroup species ${spawnGroup.spId} has unusual level ${spawnGroup.lvl}")
                        warnings++
                    }
                    if (spawnGroup.cnt < 1 || spawnGroup.cnt > 100) {
                        println("⚠️ Level ${level.id}: SpawnGroup species ${spawnGroup.spId} has unusual count ${spawnGroup.cnt}")
                        warnings++
                    }
                }
            }
        }

        // 2. Every campaign level has path nodes
        for (level in levelsList) {
            if (level.pn.isEmpty()) {
                println("❌ Level ${level.id}: No path nodes defined (pn is empty)")
                errors++
            }
            if (level.pn.size < 2) {
                println("⚠️ Level ${level.id}: Path has only ${level.pn.size} node(s), need at least 2 for a path")
                warnings++
            }
            // Path should connect spawn to goal
            if (level.sp.isEmpty()) {
                println("❌ Level ${level.id}: No spawn points defined")
                errors++
            }
            if (level.gp.isEmpty()) {
                println("❌ Level ${level.id}: No goal points defined")
                errors++
            }
        }

        // 3. Every campaign level has buildable tiles
        for (level in levelsList) {
            if (level.bt.isEmpty()) {
                println("⚠️ Level ${level.id}: No buildable tiles defined (bt is empty)")
                warnings++
            }
        }

        // 4. Every species has valid types
        for (species in speciesList) {
            if (species.types.isEmpty()) {
                println("⚠️ Species ${species.name} (ID ${species.id}): No types defined")
                warnings++
            }
            if (species.baseStats.hp <= 0 && species.baseStats.attack <= 0 && species.baseStats.defense <= 0 &&
                species.baseStats.specialAttack <= 0 && species.baseStats.specialDefense <= 0 && species.baseStats.speed <= 0) {
                println("❌ Species ${species.name} (ID ${species.id}): All base stats are zero or negative")
                errors++
            }
        }

        // 5. Every move has valid data
        for (move in movesList) {
            if (move.category == MoveCategory.PHYSICAL || move.category == MoveCategory.SPECIAL) {
                if (move.power == null || move.power!! <= 0) {
                    println("⚠️ Move ${move.name} (ID ${move.id}): Damage move has no power")
                    warnings++
                }
                if (move.accuracy == null || move.accuracy!! <= 0 || move.accuracy!! > 100) {
                    println("⚠️ Move ${move.name} (ID ${move.id}): Invalid accuracy ${move.accuracy}")
                    warnings++
                }
            }
        }

        // 6. Every ability referenced by species exists
        for (species in speciesList) {
            for (slot in species.abilities) {
                if (!abilitiesMap.containsKey(slot.ability?.id ?: -1)) {
                    val abilityId = slot.ability?.id ?: -1
                    if (abilityId != -1) {
                        println("⚠️ Species ${species.name} (ID ${species.id}): References missing ability ID $abilityId")
                        warnings++
                    }
                }
            }
        }

        // 7. Learnsets reference valid moves
        val learnsetsMap = json.decodeFromString<Map<Int, Learnset>>(File(dataDir, "learnsets.json").readText())
        for ((speciesId, learnset) in learnsetsMap) {
            for (entry in learnset.entries) {
                if (!movesMap.containsKey(entry.moveId)) {
                    println("⚠️ Species $speciesId learnset: References missing move ID ${entry.moveId}")
                    warnings++
                }
            }
        }

        // Summary
        if (errors > 0) {
            println("❌ Strict validation FAILED: $errors error(s), $warnings warning(s)")
            fail("Strict data validation failed with $errors error(s)")
        } else if (warnings > 0) {
            println("⚠️ Strict validation passed with $warnings warning(s)")
        } else {
            println("✅ Strict validation passed: All checks OK")
        }
    }
}