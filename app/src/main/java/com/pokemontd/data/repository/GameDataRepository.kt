package com.pokemontd.data.repository

import android.content.Context
import android.util.Log
import com.pokemontd.data.pokemon.*
import com.pokemontd.domain.game.MapData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.io.InputStreamReader

/**
 * Offline-first repository that loads all game data from bundled assets.
 * No network calls - all data is packaged with the APK.
 */
class GameDataRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    // Required data files - must exist for app to function
    private val requiredDataFiles = listOf(
        "data/pokemon_species.json",
        "data/moves.json",
        "data/abilities.json",
        "data/type_chart.json",
        "data/evolution_chains.json",
        "data/learnsets.json",
        "data/campaign_levels.json"
    )

    // Optional files
    private val optionalDataFiles = listOf(
        "sprites/manifest.json"
    )

    // ========================================================================
    // INITIALIZATION CHECK
    // ========================================================================

    /**
     * Checks if all required data files exist. Throws descriptive error if missing.
     * Call this early (e.g., in Application.onCreate) to fail fast with clear message.
     */
    suspend fun validateAssetsOrThrow(): Unit = withContext(Dispatchers.IO) {
        val missing = requiredDataFiles.filter { !assetExists(it) }
        if (missing.isNotEmpty()) {
            val msg = "Missing required data files in assets: ${missing.joinToString(", ")}. " +
                "Run ':sync:run' to generate them from PokeAPI, or ensure they are bundled in the APK."
            Log.e("GameDataRepository", msg)
            throw IllegalStateException(msg)
        }
        // Warn about optional missing files
        val optionalMissing = optionalDataFiles.filter { !assetExists(it) }
        if (optionalMissing.isNotEmpty()) {
            Log.w("GameDataRepository", "Optional data files missing (app will use defaults): ${optionalMissing.joinToString(", ")}")
        }
    }

    private fun assetExists(filename: String): Boolean {
        return try {
            context.assets.open(filename).use { it.close(); true }
        } catch (e: Exception) {
            false
        }
    }

    // ========================================================================
    // POKEMON SPECIES
    // ========================================================================

    private var _speciesCache: Map<Int, PokemonSpecies>? = null
    private var _speciesListCache: List<PokemonSpecies>? = null

    suspend fun getAllSpecies(): List<PokemonSpecies> {
        if (_speciesListCache != null) return _speciesListCache!!
        
        val list = loadJsonArrayOrThrow(PokemonSpecies.serializer(), "data/pokemon_species.json")
        _speciesListCache = list
        _speciesCache = list.associateBy { it.id }
        return list
    }

    suspend fun getSpecies(id: Int): PokemonSpecies? {
        if (_speciesCache != null) return _speciesCache!![id]
        val list = getAllSpecies()
        return _speciesCache!![id]
    }

    suspend fun getSpeciesByName(name: String): PokemonSpecies? {
        val list = getAllSpecies()
        return list.find { it.name.lowercase() == name.lowercase() }
    }

    suspend fun getStarterSpecies(): List<PokemonSpecies> {
        val list = getAllSpecies()
        return list.filter { it.starter }
    }

    suspend fun getSpeciesByRarity(rarity: Rarity): List<PokemonSpecies> {
        val list = getAllSpecies()
        return list.filter { it.rarity == rarity }
    }

    suspend fun getUnlockedSpecies(unlockedIds: Set<Int>): List<PokemonSpecies> {
        val list = getAllSpecies()
        return list.filter { it.id in unlockedIds }
    }

    // ========================================================================
    // MOVES
    // ========================================================================

    private var _movesCache: Map<Int, Move>? = null

    suspend fun getAllMoves(): List<Move> {
        if (_movesCache != null) return _movesCache!!.values.toList()
        val list = loadJsonArrayOrThrow(Move.serializer(), "data/moves.json")
        _movesCache = list.associateBy { it.id }
        return list
    }

    suspend fun getMove(id: Int): Move? {
        if (_movesCache != null) return _movesCache!![id]
        val list = getAllMoves()
        return _movesCache!![id]
    }

    suspend fun getMovesByType(type: PokemonType): List<Move> {
        val list = getAllMoves()
        return list.filter { it.type == type }
    }

    suspend fun getMovesByCategory(category: MoveCategory): List<Move> {
        val list = getAllMoves()
        return list.filter { it.category == category }
    }

    // ========================================================================
    // ABILITIES
    // ========================================================================

    private var _abilitiesCache: Map<Int, Ability>? = null

    suspend fun getAllAbilities(): List<Ability> {
        if (_abilitiesCache != null) return _abilitiesCache!!.values.toList()
        val list = loadJsonArrayOrThrow(Ability.serializer(), "data/abilities.json")
        _abilitiesCache = list.associateBy { it.id }
        return list
    }

    suspend fun getAbility(id: Int): Ability {
        if (_abilitiesCache != null) return _abilitiesCache!![id] ?: Abilities.NO_ABILITY
        val list = getAllAbilities()
        return _abilitiesCache!![id] ?: Abilities.NO_ABILITY
    }

    suspend fun getAbility(name: String): Ability {
        val list = getAllAbilities()
        return list.find { it.name == name } ?: Abilities.NO_ABILITY
    }

    // ========================================================================
    // TYPE CHART
    // ========================================================================

    suspend fun getTypeChart(): Map<String, Map<String, Double>> {
        return loadJsonMapStringOrThrow("data/type_chart.json")
    }

    // ========================================================================
    // EVOLUTION CHAINS
    // ========================================================================

    private var _evolutionChainsCache: Map<Int, EvolutionChain>? = null

    suspend fun getAllEvolutionChains(): List<EvolutionChain> {
        if (_evolutionChainsCache != null) return _evolutionChainsCache!!.values.toList()
        val list = loadJsonArrayOrThrow(EvolutionChain.serializer(), "data/evolution_chains.json")
        _evolutionChainsCache = list.associateBy { it.base }
        return list
    }

    suspend fun getEvolutionChain(baseSpeciesId: Int): EvolutionChain? {
        if (_evolutionChainsCache != null) return _evolutionChainsCache!![baseSpeciesId]
        val list = getAllEvolutionChains()
        return _evolutionChainsCache!![baseSpeciesId]
    }

    suspend fun getEvolutionsFrom(speciesId: Int): List<EvolutionLink> {
        val chains = getAllEvolutionChains()
        for (chain in chains) {
            val links = chain.from(speciesId)
            if (links.isNotEmpty()) return links
        }
        return emptyList()
    }

    // ========================================================================
    // LEARNSETS
    // ========================================================================

    private var _learnsetsCache: Map<Int, Learnset>? = null

    suspend fun getLearnset(speciesId: Int): Learnset? {
        if (_learnsetsCache != null) return _learnsetsCache!![speciesId]
        val map = loadJsonMapLearnsetOrThrow("data/learnsets.json")
        _learnsetsCache = map.mapKeys { it.key.toIntOrNull() ?: 0 }
        return _learnsetsCache!![speciesId]
    }

    // ========================================================================
    // CAMPAIGN LEVELS
    // ========================================================================

    private var _campaignLevelsCache: List<MapData>? = null

    suspend fun getCampaignLevels(): List<MapData> {
        if (_campaignLevelsCache != null) return _campaignLevelsCache!!
        _campaignLevelsCache = loadJsonArrayOrThrow(MapData.serializer(), "data/campaign_levels.json")
        return _campaignLevelsCache!!
    }

    suspend fun getLevel(levelId: String): MapData? {
        val levels = getCampaignLevels()
        return levels.find { it.id == levelId }
    }

    // ========================================================================
    // SPRITE ATLAS MANIFEST (OPTIONAL)
    // ========================================================================

    suspend fun getSpriteAtlasManifest(): SpriteAtlasManifest {
        return try {
            loadJsonOrDefault(SpriteAtlasManifest.serializer(), "sprites/manifest.json", SpriteAtlasManifest())
        } catch (e: Exception) {
            Log.w("GameDataRepository", "Sprite manifest not found, using empty default")
            SpriteAtlasManifest()
        }
    }

    // ========================================================================
    // HELPERS - THROW ON MISSING REQUIRED FILES
    // ========================================================================

    private suspend inline fun <reified T> loadJsonArrayOrThrow(serializer: kotlinx.serialization.KSerializer<T>, filename: String): List<T> {
        return withContext(Dispatchers.IO) {
            context.assets.open(filename).use { inputStream ->
                val reader = InputStreamReader(inputStream)
                val text = reader.readText()
                val element = json.parseToJsonElement(text)
                val array = element.jsonArray!!
                array.map { json.decodeFromJsonElement(serializer, it) }
            }
        }
    }

    private suspend inline fun <reified T> loadJsonOrDefault(serializer: kotlinx.serialization.KSerializer<T>, filename: String, default: T): T {
        return withContext(Dispatchers.IO) {
            try {
                context.assets.open(filename).use { inputStream ->
                    val reader = InputStreamReader(inputStream)
                    val text = reader.readText()
                    val element = json.parseToJsonElement(text)
                    json.decodeFromJsonElement(serializer, element)
                }
            } catch (e: Exception) {
                default
            }
        }
    }

    private suspend fun loadJsonMapStringOrThrow(filename: String): Map<String, Map<String, Double>> {
        return withContext(Dispatchers.IO) {
            context.assets.open(filename).use { inputStream ->
                val reader = InputStreamReader(inputStream)
                val text = reader.readText()
                val element = json.parseToJsonElement(text)
                val obj = element.jsonObject!!
                obj.mapValues { (_, element) ->
                    val innerObj = element.jsonObject!!
                    innerObj.mapValues { (_, v) -> (v as JsonPrimitive).content.toDouble() }
                }
            }
        }
    }

    private suspend fun loadJsonMapLearnsetOrThrow(filename: String): Map<String, Learnset> {
        return withContext(Dispatchers.IO) {
            context.assets.open(filename).use { inputStream ->
                val reader = InputStreamReader(inputStream)
                val text = reader.readText()
                val element = json.parseToJsonElement(text)
                val obj = element.jsonObject!!
                obj.mapValues { (_, element) -> json.decodeFromJsonElement(Learnset.serializer(), element) }
            }
        }
    }
}

/**
 * Sprite atlas manifest loaded from bundled assets.
 */
@kotlinx.serialization.Serializable
data class SpriteAtlasManifest(
    val version: Int = 1,
    val spriteSize: Int = 64,
    val atlases: Map<String, String> = emptyMap(),
    val sprites: Map<String, SpriteEntry> = emptyMap()
)

@kotlinx.serialization.Serializable
data class SpriteEntry(
    val speciesId: Int,
    val formName: String = "default",
    val isShiny: Boolean = false,
    val atlasName: String,
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int
)