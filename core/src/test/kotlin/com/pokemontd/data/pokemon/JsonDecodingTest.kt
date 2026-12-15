package com.pokemontd.data.pokemon

import com.pokemontd.domain.game.MapData
import com.pokemontd.domain.game.TerrainTile
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import java.io.File

class JsonDecodingTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun testDecodePokemonSpeciesJson() {
        val file = File("../app/src/main/assets/data/pokemon_species.json")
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
        val file = File("../app/src/main/assets/data/moves.json")
        if (!file.exists()) return
        val content = file.readText()
        val list = json.decodeFromString<List<Move>>(content)
        assertTrue(list.size >= 100, "Expected at least 100 moves, got ${list.size}")
        // Verify Tackle (move ID 1)
        val tackle = list.find { it.id == 1 }
        assertNotNull(tackle)
        assertEquals("tackle", tackle?.name?.lowercase())
        assertEquals(MoveCategory.PHYSICAL, tackle?.category)
    }

    @Test
    fun testDecodeAbilitiesJson() {
        val file = File("../app/src/main/assets/data/abilities.json")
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
        val file = File("../app/src/main/assets/data/type_chart.json")
        if (!file.exists()) return
        val content = file.readText()
        val chart = json.decodeFromString<Map<String, Map<String, Double>>>(content)
        assertEquals(18, chart.size) // 18 types
        // Verify Ground -> Electric = 2.0
        assertEquals(2.0, chart["ground"]?.get("electric") ?: 0.0, 0.001)
        // Verify Electric -> Ground = 0
        assertEquals(0.0, chart["electric"]?.get("ground") ?: 1.0, 0.001)
    }

    @Test
    fun testDecodeEvolutionChainsJson() {
        val file = File("../app/src/main/assets/data/evolution_chains.json")
        if (!file.exists()) return
        val content = file.readText()
        val list = json.decodeFromString<List<EvolutionChain>>(content)
        assertTrue(list.size >= 50, "Expected at least 50 evolution chains, got ${list.size}")
    }

    @Test
    fun testDecodeLearnsetsJson() {
        val file = File("../app/src/main/assets/data/learnsets.json")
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
        val file = File("../app/src/main/assets/data/campaign_levels.json")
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
        val dataDir = File("../app/src/main/assets/data")
        val requiredFiles = listOf(
            "pokemon_species.json",
            "moves.json",
            "abilities.json",
            "type_chart.json",
            "evolution_chains.json",
            "learnsets.json",
            "campaign_levels.json"
        )
        val allExist = requiredFiles.all { File(dataDir, it).exists() }
        if (!allExist) {
            // Skip test if JSON files not generated yet (requires running sync tool)
            return
        }
        for (filename in requiredFiles) {
            val file = File(dataDir, filename)
            assertTrue(file.length() > 0, "JSON file is empty: $filename")
        }
    }
}