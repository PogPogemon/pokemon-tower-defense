package com.pokemontd.sync

import com.pokemontd.data.pokemon.*
import com.pokemontd.domain.game.*
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.serialization.*
import kotlinx.serialization.json.*
import java.io.File
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

// ============================================================================
// POKEAPI RESPONSE MODELS
// ============================================================================

@Serializable
data class PokeApiResourceList(
    val count: Int,
    val next: String?,
    val previous: String?,
    val results: List<PokeApiNamedResource>
)

@Serializable
data class PokeApiNamedResource(
    val name: String,
    val url: String
)

@Serializable
data class PokeApiPokemonSpecies(
    val id: Int,
    val name: String,
    val order: Int,
    val gender_rate: Int,
    val capture_rate: Int,
    val base_happiness: Int,
    val is_baby: Boolean,
    val is_legendary: Boolean,
    val is_mythical: Boolean,
    val hatch_counter: Int,
    val has_gender_differences: Boolean,
    val forms_switchable: Boolean,
    val growth_rate: PokeApiNamedResource,
    val pokedex_numbers: List<PokeApiPokedexNumber>,
    val egg_groups: List<PokeApiNamedResource>,
    val color: PokeApiNamedResource,
    val shape: PokeApiNamedResource?,
    val evolves_from_species: PokeApiNamedResource?,
    val evolution_chain: PokeApiNamedResource,
    val habitat: PokeApiNamedResource?,
    val generation: PokeApiNamedResource,
    val names: List<PokeApiName>,
    val pal_park_encounters: List<Any>,
    val flavor_text_entries: List<PokeApiFlavorText>,
    val form_descriptions: List<Any>,
    val genera: List<PokeApiGenus>,
    val varieties: List<PokeApiVariety>
)

@Serializable
data class PokeApiPokedexNumber(
    val entry_number: Int,
    val pokedex: PokeApiNamedResource
)

@Serializable
data class PokeApiName(
    val name: String,
    val language: PokeApiNamedResource
)

@Serializable
data class PokeApiFlavorText(
    val flavor_text: String,
    val language: PokeApiNamedResource,
    val version: PokeApiNamedResource
)

@Serializable
data class PokeApiGenus(
    val genus: String,
    val language: PokeApiNamedResource
)

@Serializable
data class PokeApiVariety(
    val is_default: Boolean,
    val pokemon: PokeApiNamedResource
)

@Serializable
data class PokeApiPokemon(
    val id: Int,
    val name: String,
    val base_experience: Int,
    val height: Int,
    val weight: Int,
    val is_default: Boolean,
    val order: Int,
    val abilities: List<PokeApiAbilitySlot>,
    val forms: List<PokeApiNamedResource>,
    val game_indices: List<Any>,
    val held_items: List<Any>,
    val location_area_encounters: String,
    val moves: List<PokeApiMoveLearnsetEntry>,
    val species: PokeApiNamedResource,
    val sprites: PokeApiSprites,
    val cries: PokeApiCries?,
    val stats: List<PokeApiStat>,
    val types: List<PokeApiTypeSlot>,
    val past_types: List<Any>,
    val past_abilities: List<Any>
)

@Serializable
data class PokeApiAbilitySlot(
    val is_hidden: Boolean,
    val slot: Int,
    val ability: PokeApiNamedResource
)

@Serializable
data class PokeApiSprites(
    val front_default: String?,
    val front_shiny: String?,
    val front_female: String?,
    val front_shiny_female: String?,
    val back_default: String?,
    val back_shiny: String?,
    val back_female: String?,
    val back_shiny_female: String?,
    val other: PokeApiOtherSprites?
)

@Serializable
data class PokeApiOtherSprites(
    val official_artwork: PokeApiOfficialArtwork?,
    val dream_world: PokeApiDreamWorld?,
    val home: PokeApiHomeSprites?
)

@Serializable
data class PokeApiOfficialArtwork(
    val front_default: String?,
    val front_shiny: String?
)

@Serializable
data class PokeApiDreamWorld(
    val front_default: String?,
    val front_female: String?
)

@Serializable
data class PokeApiHomeSprites(
    val front_default: String?,
    val front_shiny: String?,
    val front_female: String?,
    val front_shiny_female: String?
)

@Serializable
data class PokeApiCries(
    val latest: String?,
    val legacy: String?
)

@Serializable
data class PokeApiStat(
    val base_stat: Int,
    val effort: Int,
    val stat: PokeApiNamedResource
)

@Serializable
data class PokeApiTypeSlot(
    val slot: Int,
    val type: PokeApiNamedResource
)

@Serializable
data class PokeApiMoveLearnsetEntry(
    val move: PokeApiNamedResource,
    val version_group_details: List<PokeApiVersionGroupDetail>
)

@Serializable
data class PokeApiVersionGroupDetail(
    val level_learned_at: Int,
    val move_learn_method: PokeApiNamedResource,
    val version_group: PokeApiNamedResource
)

@Serializable
data class PokeApiMove(
    val id: Int,
    val name: String,
    val accuracy: Int?,
    val effect_chance: Int?,
    val pp: Int,
    val priority: Int,
    val power: Int?,
    val damage_class: PokeApiNamedResource,
    val type: PokeApiNamedResource,
    val target: PokeApiNamedResource,
    val effect_entries: List<PokeApiEffect>,
    val effect_changes: List<Any>,
    val flavor_text_entries: List<PokeApiFlavorText>,
    val generation: PokeApiNamedResource,
    val meta: PokeApiMoveMeta?,
    val names: List<PokeApiName>,
    val past_values: List<Any>,
    val stat_changes: List<PokeApiStatChange>,
    val super_contest_effect: PokeApiNamedResource?,
    val contest_type: PokeApiNamedResource?,
    val contest_effect: PokeApiNamedResource?,
    val flags: Map<String, Boolean>
)

@Serializable
data class PokeApiEffect(
    val effect: String,
    val short_effect: String,
    val language: PokeApiNamedResource
)

@Serializable
data class PokeApiMoveMeta(
    val ailment: PokeApiNamedResource?,
    val category: PokeApiNamedResource?,
    val min_hits: Int?,
    val max_hits: Int?,
    val min_turns: Int?,
    val max_turns: Int?,
    val drain: Int?,
    val healing: Int?,
    val crit_rate: Int?,
    val ailment_chance: Int?,
    val flinch_chance: Int?,
    val stat_chance: Int?
)

@Serializable
data class PokeApiStatChange(
    val change: Int,
    val stat: PokeApiNamedResource
)

@Serializable
data class PokeApiAbility(
    val id: Int,
    val name: String,
    val is_main_series: Boolean,
    val generation: PokeApiNamedResource,
    val names: List<PokeApiName>,
    val effect_entries: List<PokeApiEffect>,
    val effect_changes: List<Any>,
    val flavor_text_entries: List<PokeApiFlavorText>,
    val pokemon: List<PokeApiAbilityPokemon>
)

@Serializable
data class PokeApiAbilityPokemon(
    val is_hidden: Boolean,
    val slot: Int,
    val pokemon: PokeApiNamedResource
)

@Serializable
data class PokeApiType(
    val id: Int,
    val name: String,
    val damage_relations: PokeApiDamageRelations,
    val past_damage_relations: List<Any>,
    val game_indices: List<Any>,
    val generation: PokeApiNamedResource,
    val move_damage_class: PokeApiNamedResource,
    val names: List<PokeApiName>,
    val pokemon: List<PokeApiTypePokemon>
)

@Serializable
data class PokeApiDamageRelations(
    val no_damage_to: List<PokeApiNamedResource>,
    val half_damage_to: List<PokeApiNamedResource>,
    val double_damage_to: List<PokeApiNamedResource>,
    val no_damage_from: List<PokeApiNamedResource>,
    val half_damage_from: List<PokeApiNamedResource>,
    val double_damage_from: List<PokeApiNamedResource>
)

@Serializable
data class PokeApiTypePokemon(
    val slot: Int,
    val pokemon: PokeApiNamedResource
)

@Serializable
data class PokeApiEvolutionChain(
    val id: Int,
    val baby_trigger_item: PokeApiNamedResource?,
    val chain: PokeApiChainLink
)

@Serializable
data class PokeApiChainLink(
    val is_baby: Boolean,
    val species: PokeApiNamedResource,
    val evolution_details: List<PokeApiEvolutionDetail>,
    val evolves_to: List<PokeApiChainLink>
)

@Serializable
data class PokeApiEvolutionDetail(
    val item: PokeApiNamedResource?,
    val trigger: PokeApiNamedResource,
    val gender: Int?,
    val held_item: PokeApiNamedResource?,
    val known_move: PokeApiNamedResource?,
    val known_move_type: PokeApiNamedResource?,
    val location: PokeApiNamedResource?,
    val min_level: Int?,
    val min_happiness: Int?,
    val min_beauty: Int?,
    val min_affection: Int?,
    val needs_overworld_rain: Boolean,
    val party_species: PokeApiNamedResource?,
    val party_type: PokeApiNamedResource?,
    val relative_physical_stats: Int?,
    val time_of_day: String,
    val trade_species: PokeApiNamedResource?,
    val turn_upside_down: Boolean
)

@Serializable
data class PokeApiGrowthRate(
    val id: Int,
    val name: String,
    val formula: String,
    val descriptions: List<Any>,
    val levels: List<Any>,
    val pokemon_species: List<PokeApiNamedResource>
)

// ============================================================================
// CACHE & RATE LIMITER
// ============================================================================

class CacheManager(private val cacheDir: File) {
    private val memoryCache = ConcurrentHashMap<String, String>()
    private val timestamps = ConcurrentHashMap<String, Long>()
    private val maxAgeMs = Duration.ofDays(7).toMillis()
    
    init {
        cacheDir.mkdirs()
        loadFromDisk()
    }
    
    private fun loadFromDisk() {
        cacheDir.listFiles()?.forEach { file ->
            try {
                val content = file.readText()
                val timestamp = file.lastModified()
                if (System.currentTimeMillis() - timestamp < maxAgeMs) {
                    memoryCache[file.nameWithoutExtension] = content
                    timestamps[file.nameWithoutExtension] = timestamp
                } else {
                    file.delete()
                }
            } catch (e: Exception) {
                file.delete()
            }
        }
    }
    
    fun get(key: String): String? {
        val timestamp = timestamps[key] ?: return null
        if (System.currentTimeMillis() - timestamp >= maxAgeMs) {
            remove(key)
            return null
        }
        return memoryCache[key]
    }
    
    fun put(key: String, value: String) {
        memoryCache[key] = value
        timestamps[key] = System.currentTimeMillis()
        File(cacheDir, "$key.json").writeText(value)
    }
    
    fun remove(key: String) {
        memoryCache.remove(key)
        timestamps.remove(key)
        File(cacheDir, "$key.json").delete()
    }
    
    fun clear() {
        memoryCache.clear()
        timestamps.clear()
        cacheDir.listFiles()?.forEach { it.delete() }
    }
}

class RateLimiter(private val maxRequestsPerMinute: Int = 100) {
    private val requestTimes = mutableListOf<Long>()
    private val mutex = Mutex()
    
    suspend fun acquire() {
        mutex.withLock {
            val now = System.currentTimeMillis()
            val cutoff = now - 60_000
            requestTimes.removeAll { it < cutoff }
            
            if (requestTimes.size >= maxRequestsPerMinute) {
                val oldest = requestTimes.first()
                val waitTime = (oldest + 60_000) - now
                if (waitTime > 0) {
                    delay(waitTime)
                }
                // Recursively call after delay
                acquire()
                return@withLock
            }
            
            requestTimes.add(now)
        }
    }
}

// ============================================================================
// HTTP CLIENT
// ============================================================================

class PokeApiClient(
    private val cache: CacheManager,
    private val rateLimiter: RateLimiter
) {
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
                coerceInputValues = true
            })
        }
        install(Logging) {
            level = LogLevel.INFO
        }
        expectSuccess = false
    }
    
    private val baseUrl = "https://pokeapi.co/api/v2"
    
    suspend fun <T : Any> get(endpoint: String, serializer: KSerializer<T>): T {
        val cacheKey = endpoint.replace("/", "_").replace("?", "_")
        
        // Check cache first
        cache.get(cacheKey)?.let { cached ->
            return try {
                Json { ignoreUnknownKeys = true }.decodeFromString(serializer, cached)
            } catch (e: Exception) {
                // Cache corrupted, fetch fresh
                cache.remove(cacheKey)
                getFresh(endpoint, serializer, cacheKey)
            }
        }
        
        return getFresh(endpoint, serializer, cacheKey)
    }
    
    private suspend fun <T : Any> getFresh(endpoint: String, serializer: KSerializer<T>, cacheKey: String): T {
        rateLimiter.acquire()
        
        val url = "$baseUrl$endpoint"
        val response = client.get<String>(url)
        
        val statusCode = response.status?.value ?: 0
        if (statusCode != 200) {
            throw RuntimeException("HTTP $statusCode for $url: ${response.body}")
        }
        
        val body = response.body()
        cache.put(cacheKey, body)
        return Json { ignoreUnknownKeys = true }.decodeFromString(serializer, body)
    }
    
    suspend fun getList(endpoint: String): List<PokeApiNamedResource> {
        val list = get(endpoint, PokeApiResourceList.serializer())
        return list.results
    }
    
    fun close() {
        client.close()
    }
}

// ============================================================================
// DATA TRANSFORMERS
// ============================================================================

object TypeMapper {
    private val typeMap = PokemonType.values().associateBy { it.name.lowercase() }
    
    fun fromPokeApiName(name: String): PokemonType? {
        return typeMap[name.lowercase()]
    }
    
    fun fromPokeApiUrl(url: String): PokemonType? {
        val name = url.substringAfterLast("/").removeSuffix("/")
        return fromPokeApiName(name)
    }
}

object GrowthRateMapper {
    private val map = mapOf(
        "fast" to GrowthRate.FAST,
        "medium-fast" to GrowthRate.MEDIUM_FAST,
        "medium-slow" to GrowthRate.MEDIUM_SLOW,
        "slow" to GrowthRate.SLOW,
        "erratic" to GrowthRate.ERRATIC,
        "fluctuating" to GrowthRate.FLUCTUATING
    )
    
    fun fromPokeApiName(name: String): GrowthRate {
        return map[name.lowercase()] ?: GrowthRate.MEDIUM_FAST
    }
}

object EggGroupMapper {
    private val map = EggGroup.values().associateBy { it.name.lowercase().replace("_", "-") }
    
    fun fromPokeApiName(name: String): EggGroup {
        return map[name.lowercase()] ?: EggGroup.NO_EGGS
    }
}

object GenderRatioMapper {
    fun fromPokeApiGenderRate(rate: Int): GenderRatio {
        return when (rate) {
            -1 -> GenderRatio.GENDERLESS
            0 -> GenderRatio.MALE_ONLY
            255 -> GenderRatio.FEMALE_ONLY
            31 -> GenderRatio.RATIO_1_7
            63 -> GenderRatio.RATIO_1_3
            127 -> GenderRatio.RATIO_1_1
            191 -> GenderRatio.RATIO_3_1
            223 -> GenderRatio.RATIO_7_1
            else -> GenderRatio.RATIO_1_1
        }
    }
}

object MoveCategoryMapper {
    fun fromPokeApiName(name: String): MoveCategory {
        return when (name.lowercase()) {
            "physical" -> MoveCategory.PHYSICAL
            "special" -> MoveCategory.SPECIAL
            "status" -> MoveCategory.STATUS
            else -> MoveCategory.STATUS
        }
    }
}

object MoveTargetMapper {
    fun fromPokeApiName(name: String): MoveTarget {
        return when (name.lowercase()) {
            "selected-pokemon-me-first" -> MoveTarget.SELECTED_POKEMON_ME_FIRST
            "all-other-pokemon" -> MoveTarget.ALL_OTHER_POKEMON
            "all-pokemon" -> MoveTarget.ALL_POKEMON
            "user" -> MoveTarget.USER
            "user-or-ally" -> MoveTarget.USER_OR_ALLY
            "random-opponent" -> MoveTarget.RANDOM_OPPONENT
            "all-allies" -> MoveTarget.ALL_ALLIES
            "ally" -> MoveTarget.ALLY
            else -> MoveTarget.SELECTED_POKEMON_ME_FIRST
        }
    }
}

object LearnMethodMapper {
    fun fromPokeApiName(name: String): LearnMethod {
        return when (name.lowercase()) {
            "level-up" -> LearnMethod.LEVEL_UP
            "machine" -> LearnMethod.TM
            "egg" -> LearnMethod.EGG
            "tutor" -> LearnMethod.TUTOR
            "evolution" -> LearnMethod.EVOLUTION
            "event" -> LearnMethod.EVENT
            "pre-evolution" -> LearnMethod.PRE_EVOLUTION
            else -> LearnMethod.LEVEL_UP
        }
    }
}

object EvolutionTriggerMapper {
    fun fromPokeApiName(name: String): EvolutionTrigger {
        return EvolutionTrigger.parse(name)
    }
}

// ============================================================================
// TD-SPECIFIC CALCULATIONS
// ============================================================================

object TdCalculator {
    
    fun calculateRarity(species: PokeApiPokemonSpecies, baseStats: BaseStats, isLegendary: Boolean, isMythical: Boolean): Rarity {
        if (isMythical) return Rarity.MYTHICAL
        if (isLegendary) return Rarity.LEGENDARY
        if (baseStats.total >= 600) return Rarity.LEGENDARY
        if (baseStats.total >= 500) return Rarity.EPIC
        if (baseStats.total >= 400) return Rarity.RARE
        if (baseStats.total >= 300) return Rarity.UNCOMMON
        return Rarity.COMMON
    }
    
    fun calculateTowerCost(rarity: Rarity, baseStats: BaseStats): Int {
        val baseCost = when (rarity) {
            Rarity.COMMON -> 50
            Rarity.UNCOMMON -> 100
            Rarity.RARE -> 200
            Rarity.EPIC -> 400
            Rarity.LEGENDARY -> 800
            Rarity.MYTHICAL -> 1500
        }
        // Adjust by BST
        val bstFactor = (baseStats.total / 100.0).coerceIn(0.5, 2.0)
        return (baseCost * bstFactor).toInt()
    }
    
    fun calculateTowerRange(types: List<PokemonType>, baseStats: BaseStats): Float {
        // Base range on Speed and type
        val speedFactor = (baseStats.speed / 100.0).coerceIn(0.5, 2.0)
        val typeBonus = if (types.contains(PokemonType.FLYING) || types.contains(PokemonType.PSYCHIC) || types.contains(PokemonType.FAIRY)) 0.5f else 0f
        return (3.0f * speedFactor + typeBonus).coerceIn(2.0f, 6.0f)
    }
    
    fun calculateAttackSpeed(baseStats: BaseStats): Float {
        // Base attack speed on Speed stat
        val speedFactor = (baseStats.speed / 100.0).coerceIn(0.5, 2.5)
        return (1.0f * speedFactor).coerceIn(0.5f, 2.5f)
    }
    
    fun calculateProjectileSpeed(moveType: PokemonType, power: Int?): Float {
        val baseSpeed = 10.0f
        val powerFactor = (power ?: 50) / 100.0f
        return (baseSpeed * (0.5f + powerFactor)).coerceIn(5.0f, 25.0f)
    }
    
    fun calculateTowerSize(baseStats: BaseStats): TowerSize {
        return when {
            baseStats.total >= 600 -> TowerSize.HUGE
            baseStats.total >= 500 -> TowerSize.LARGE
            baseStats.total >= 350 -> TowerSize.MEDIUM
            else -> TowerSize.SMALL
        }
    }
    
    fun calculatePreferredRole(types: List<PokemonType>, baseStats: BaseStats, moveCategories: List<MoveCategory>): TowerRole {
        val hasPhysical = moveCategories.contains(MoveCategory.PHYSICAL)
        val hasSpecial = moveCategories.contains(MoveCategory.SPECIAL)
        val hasStatus = moveCategories.contains(MoveCategory.STATUS)
        
        val isTanky = baseStats.defense + baseStats.specialDefense + baseStats.hp > 300
        val isFast = baseStats.speed > 100
        val isStrongAttacker = maxOf(baseStats.attack, baseStats.specialAttack) > 120
        
        return when {
            hasStatus && !hasPhysical && !hasSpecial -> TowerRole.SUPPORT
            types.contains(PokemonType.ICE) && hasSpecial -> TowerRole.CONTROL
            types.contains(PokemonType.GROUND) || types.contains(PokemonType.ROCK) -> TowerRole.SPLASH
            isFast && isStrongAttacker -> TowerRole.SNIPER
            isTanky && !isStrongAttacker -> TowerRole.TANK
            hasPhysical && hasSpecial -> TowerRole.HYBRID
            isStrongAttacker -> TowerRole.DAMAGE
            else -> TowerRole.DAMAGE
        }
    }
    
    fun calculateUnlockLevel(id: Int, rarity: Rarity, isStarter: Boolean): Int {
        if (isStarter) return 1
        return when (rarity) {
            Rarity.COMMON -> (id / 20).coerceAtMost(10) + 1
            Rarity.UNCOMMON -> (id / 15).coerceAtMost(15) + 5
            Rarity.RARE -> (id / 10).coerceAtMost(20) + 10
            Rarity.EPIC -> (id / 8).coerceAtMost(25) + 15
            Rarity.LEGENDARY -> 30
            Rarity.MYTHICAL -> 40
        }
    }
    
    fun isPseudoLegendary(baseStats: BaseStats, species: PokeApiPokemonSpecies): Boolean {
        return baseStats.total == 600 && !species.is_legendary && !species.is_mythical && species.evolves_from_species != null
    }
    
    fun getSpriteAtlasKey(id: Int, name: String, generation: Int): String {
        val genFolder = when {
            id <= 151 -> "gen1"
            id <= 251 -> "gen2"
            else -> "gen3"
        }
        return "$genFolder/${"%03d".format(id)}_$name"
    }
}

// ============================================================================
// MAIN SYNC LOGIC
// ============================================================================

class PokeApiSync(
    private val client: PokeApiClient,
    private val outputDir: File
) {
    
    private val allSpecies = mutableMapOf<Int, PokeApiPokemonSpecies>()
    private val allPokemon = mutableMapOf<Int, PokeApiPokemon>()
    private val allMoves = mutableMapOf<Int, PokeApiMove>()
    private val allAbilities = mutableMapOf<Int, PokeApiAbility>()
    private val allTypes = mutableMapOf<Int, PokeApiType>()
    private val allEvolutionChains = mutableMapOf<Int, PokeApiEvolutionChain>()
    
    suspend fun run() {
        println("=== Starting PokeAPI Sync (Gen 1-3) ===")
        
        // Create output directory
        outputDir.mkdirs()
        
        // Fetch reference data
        await fetchTypes()
        await fetchAbilities()
        
        // Fetch Pokemon species (Gen 1-3: IDs 1-386)
        await fetchPokemonSpecies()
        
        // Fetch Pokemon details
        await fetchPokemonDetails()
        
        // Fetch moves used by Gen 1-3 Pokemon
        await fetchMoves()
        
        // Fetch evolution chains
        await fetchEvolutionChains()
        
        // Transform and output
        transformAndOutput()
        
        println("=== Sync Complete ===")
    }
    
    private suspend fun fetchTypes() {
        println("Fetching types...")
        val typeList = client.getList("/type/")
        for (typeRef in typeList) {
            if (allTypes.size >= 18) break
            val type = client.get(typeRef.url.removePrefix("https://pokeapi.co/api/v2"), PokeApiType.serializer())
            allTypes[type.id] = type
        }
        println("Fetched ${allTypes.size} types")
    }
    
    private suspend fun fetchAbilities() {
        println("Fetching abilities...")
        // Fetch abilities relevant to Gen 1-3 (roughly IDs 1-123)
        for (id in 1..200) {
            try {
                val ability = client.get("/ability/$id/", PokeApiAbility.serializer())
                val genId = extractIdFromUrl(ability.generation.url) ?: 1
                if (genId <= 3 || ability.is_main_series) {
                    allAbilities[id] = ability
                }
            } catch (e: Exception) {
                // Ignore missing abilities
            }
        }
        println("Fetched ${allAbilities.size} abilities")
    }
    
    private suspend fun fetchPokemonSpecies() {
        println("Fetching Pokemon species (Gen 1-3)...")
        for (id in 1..386) {
            try {
                val species = client.get("/pokemon-species/$id/", PokeApiPokemonSpecies.serializer())
                allSpecies[id] = species
                if (id % 50 == 0) println("  Fetched $id species...")
            } catch (e: Exception) {
                println("  Failed to fetch species $id: ${e.message}")
            }
        }
        println("Fetched ${allSpecies.size} species")
    }
    
    private suspend fun fetchPokemonDetails() {
        println("Fetching Pokemon details...")
        for (id in 1..386) {
            try {
                val pokemon = client.get("/pokemon/$id/", PokeApiPokemon.serializer())
                allPokemon[id] = pokemon
                if (id % 50 == 0) println("  Fetched $id pokemon...")
            } catch (e: Exception) {
                println("  Failed to fetch pokemon $id: ${e.message}")
            }
        }
        println("Fetched ${allPokemon.size} pokemon")
    }
    
    private suspend fun fetchMoves() {
        println("Fetching moves...")
        val moveIds = mutableSetOf<Int>()
        
        // Collect move IDs from all Pokemon learnsets
        for (pokemon in allPokemon.values) {
            for (moveEntry in pokemon.moves) {
                val moveId = extractIdFromUrl(moveEntry.move.url)
                if (moveId != null) moveIds.add(moveId)
            }
        }
        
        println("  Found ${moveIds.size} unique moves to fetch")
        
        var fetched = 0
        for (moveId in moveIds.sorted()) {
            try {
                val move = client.get("/move/$moveId/", PokeApiMove.serializer())
                // Only keep moves introduced in Gen 1-3
                val genId = extractIdFromUrl(move.generation.url) ?: 1
                if (genId <= 3) {
                    allMoves[moveId] = move
                }
                fetched++
                if (fetched % 100 == 0) println("  Fetched $fetched moves...")
            } catch (e: Exception) {
                println("  Failed to fetch move $moveId: ${e.message}")
            }
        }
        println("Fetched ${allMoves.size} moves (Gen 1-3)")
    }
    
    private suspend fun fetchEvolutionChains() {
        println("Fetching evolution chains...")
        val chainIds = mutableSetOf<Int>()
        
        for (species in allSpecies.values) {
            val chainId = extractIdFromUrl(species.evolution_chain.url)
            if (chainId != null) chainIds.add(chainId)
        }
        
        println("  Found ${chainIds.size} unique evolution chains")
        
        for (chainId in chainIds.sorted()) {
            try {
                val chain = client.get("/evolution-chain/$chainId/", PokeApiEvolutionChain.serializer())
                allEvolutionChains[chainId] = chain
            } catch (e: Exception) {
                println("  Failed to fetch evolution chain $chainId: ${e.message}")
            }
        }
        println("Fetched ${allEvolutionChains.size} evolution chains")
    }
    
    private fun transformAndOutput() {
        println("Transforming data...")
        
        val speciesList = mutableListOf<PokemonSpecies>()
        val movesList = mutableListOf<Move>()
        val abilitiesList = mutableListOf<Ability>()
        val evolutionChainsList = mutableListOf<EvolutionChain>()
        val learnsetsMap = mutableMapOf<Int, Learnset>()
        
        // Transform abilities first (referenced by species)
        println("  Transforming abilities...")
        for (ability in allAbilities.values) {
            val transformed = transformAbility(ability)
            abilitiesList.add(transformed)
        }
        
        // Transform moves
        println("  Transforming moves...")
        for (move in allMoves.values) {
            val transformed = transformMove(move)
            movesList.add(transformed)
        }
        
        // Create move lookup
        val moveLookup = movesList.associateBy { it.id }
        
        // Transform species
        println("  Transforming species...")
        for (id in 1..386) {
            val species = allSpecies[id] ?: continue
            val pokemon = allPokemon[id] ?: continue
            
            val transformed = transformSpecies(species, pokemon, moveLookup)
            speciesList.add(transformed)
            
            // Extract learnset
            val learnset = transformLearnset(pokemon, moveLookup)
            learnsetsMap[id] = learnset
        }
        
        // Transform evolution chains
        println("  Transforming evolution chains...")
        for (chain in allEvolutionChains.values) {
            val transformed = transformEvolutionChain(chain, speciesList.associateBy { it.id })
            evolutionChainsList.add(transformed)
        }
        
        // Generate type chart
        println("  Generating type chart...")
        val typeChart = generateTypeChart()
        
        // Generate campaign levels
        println("  Generating campaign levels...")
        val campaignLevels = generateCampaignLevels(speciesList.associateBy { it.id })
        
        // Output JSON files
        println("Writing JSON files...")
        writeJson("pokemon_species.json", speciesList)
        writeJson("moves.json", movesList)
        writeJson("abilities.json", abilitiesList)
        writeJson("type_chart.json", typeChart)
        writeJson("evolution_chains.json", evolutionChainsList)
        writeJson("learnsets.json", learnsetsMap.map { it.key to it.value }.toMap())
        writeJson("campaign_levels.json", campaignLevels)
        
        println("Done! Output to: ${outputDir.absolutePath}")
        println("  pokemon_species.json: ${speciesList.size} entries")
        println("  moves.json: ${movesList.size} entries")
        println("  abilities.json: ${abilitiesList.size} entries")
        println("  type_chart.json: 18x18 matrix")
        println("  evolution_chains.json: ${evolutionChainsList.size} entries")
        println("  learnsets.json: ${learnsetsMap.size} entries")
    }
    
    private fun transformAbility(api: PokeApiAbility): Ability {
        val effectEntry = api.effect_entries.firstOrNull { it.language.name == "en" }
        val flavorEntry = api.flavor_text_entries.firstOrNull { it.language.name == "en" }
        
        val description = effectEntry?.effect ?: flavorEntry?.flavor_text ?: ""
        val shortDescription = effectEntry?.short_effect ?: flavorEntry?.flavor_text?.take(100) ?: ""
        
        // Categorize ability based on name/effects
        val category = categorizeAbility(api.name, description)
        val triggers = extractTriggers(api.name, description, category)
        val parameters = extractParameters(api.name, description)
        
        return Ability(
            id = api.id,
            name = api.name.replace("-", " ").split(" ").joinToString(" ") { it.replaceFirstChar { it.uppercase() } },
            description = description,
            shortDescription = shortDescription,
            isHidden = api.pokemon.any { it.is_hidden },
            generationIntroduced = extractIdFromUrl(api.generation.url) ?: 1,
            category = category,
            triggers = triggers,
            parameters = parameters
        )
    }
    
    private fun categorizeAbility(name: String, description: String): AbilityCategory {
        val lowerName = name.lowercase()
        val lowerDesc = description.lowercase()
        
        return when {
            lowerName in setOf("intimidate", "drizzle", "drought", "sand-stream", "snow-warning",
                "electric-surge", "grassy-surge", "misty-surge", "psychic-surge") -> AbilityCategory.ON_SWITCH
            lowerName in setOf("poison-point", "static", "flame-body", "rough-skin", "iron-barbs",
                "effect-spore", "cute-charm", "synchronize") -> AbilityCategory.ON_HIT
            lowerName in setOf("water-absorb", "volt-absorb", "motor-drive", "lightning-rod",
                "storm-drain", "sap-sipper", "flash-fire") -> AbilityCategory.ON_DAMAGED
            lowerName in setOf("guts", "marvel-scale", "quick-feet", "poison-heal", "toxic-boost",
                "flare-boost", "immunity", "limber", "insomnia", "vital-spirit", "magma-armor",
                "water-veil", "natural-cure", "shed-skin") -> AbilityCategory.ON_STATUS
            lowerName in setOf("swift-swim", "chlorophyll", "sand-rush", "slush-rush",
                "solar-power", "rain-dish", "ice-body", "dry-skin") -> AbilityCategory.ON_WEATHER
            lowerName in setOf("moxie", "beast-boost", "grim-neigh", "chilling-neigh", "soul-heart") -> AbilityCategory.ON_FAINT
            lowerName in setOf("defiant", "competitive", "simple", "contrary") -> AbilityCategory.ON_STAT_CHANGE
            lowerName in setOf("huge-power", "pure-power", "levitate", "wonder-guard", "tough-claws",
                "iron-fist", "strong-jaw", "mega-launcher", "pixilate", "refrigerate", "aerilate",
                "galvanize", "normalize", "liquid-voice", "protean", "libero", "battle-bond",
                "schooling", "shields-down", "zen-mode", "power-construct", "multitype", "rk-system") -> AbilityCategory.PASSIVE
            else -> AbilityCategory.PASSIVE
        }
    }
    
    private fun extractTriggers(name: String, description: String, category: AbilityCategory): Set<AbilityTrigger> {
        val triggers = mutableSetOf<AbilityTrigger>()
        val lowerDesc = description.lowercase()
        
        when (category) {
            AbilityCategory.ON_SWITCH -> triggers += AbilityTrigger.ON_WAVE_START
            AbilityCategory.ON_HIT -> triggers += AbilityTrigger.ON_HIT
            AbilityCategory.ON_DAMAGED -> triggers += AbilityTrigger.ON_DAMAGE_TAKEN
            AbilityCategory.ON_STATUS -> triggers += AbilityTrigger.ON_STATUS_INFLICTED
            AbilityCategory.ON_WEATHER -> triggers += AbilityTrigger.ON_WAVE_START // Weather typically starts wave
            AbilityCategory.ON_FAINT -> triggers += AbilityTrigger.ON_KILL
            AbilityCategory.ON_STAT_CHANGE -> triggers += AbilityTrigger.ON_STAT_BOOST
            else -> {}
        }
        
        // Additional triggers from description
        if (lowerDesc.contains("low hp") || lowerDesc.contains("low health")) {
            triggers += AbilityTrigger.ON_LOW_HP
        }
        if (lowerDesc.contains("super effective") || lowerDesc.contains("super-effective")) {
            triggers += AbilityTrigger.ON_SUPER_EFFECTIVE
        }
        if (lowerDesc.contains("not very effective")) {
            triggers += AbilityTrigger.ON_NOT_VERY_EFFECTIVE
        }
        if (lowerDesc.contains("critical hit") || lowerDesc.contains("crit")) {
            triggers += AbilityTrigger.ON_CRITICAL_HIT
        }
        
        return triggers
    }
    
    private fun extractParameters(name: String, description: String): Map<String, Double> {
        val params = mutableMapOf<String, Double>()
        val lowerDesc = description.lowercase()
        val lowerName = name.lowercase()
        
        // Extract numeric values from description using simple heuristics
        // This is a simplified version - in production you'd want more robust parsing
        when (lowerName) {
            "intimidate" -> params["stages"] = -1.0
            "huge-power", "pure-power" -> params["attack_multiplier"] = 2.0
            "levitate" -> params["immune_type"] = PokemonType.GROUND.id.toDouble()
            "wonder-guard" -> params["only_super_effective"] = 1.0
            "flash-fire" -> { params["absorb_type"] = PokemonType.FIRE.id.toDouble(); params["boost_multiplier"] = 1.5 }
            "water-absorb" -> { params["absorb_type"] = PokemonType.WATER.id.toDouble(); params["heal_fraction"] = 0.25 }
            "volt-absorb" -> { params["absorb_type"] = PokemonType.ELECTRIC.id.toDouble(); params["heal_fraction"] = 0.25 }
            "motor-drive" -> { params["absorb_type"] = PokemonType.ELECTRIC.id.toDouble(); params["speed_stages"] = 1.0 }
            "lightning-rod" -> { params["draw_type"] = PokemonType.ELECTRIC.id.toDouble(); params["spatk_stages"] = 1.0 }
            "storm-drain" -> { params["draw_type"] = PokemonType.WATER.id.toDouble(); params["spatk_stages"] = 1.0 }
            "sap-sipper" -> { params["draw_type"] = PokemonType.GRASS.id.toDouble(); params["attack_stages"] = 1.0 }
            "guts" -> { params["attack_multiplier_when_statused"] = 1.5; params["ignore_burn"] = 1.0 }
            "marvel-scale" -> params["defense_multiplier_when_statused"] = 1.5
            "quick-feet" -> { params["speed_multiplier_when_statused"] = 1.5; params["ignore_paralysis"] = 1.0 }
            "poison-heal" -> params["heal_fraction"] = 0.125
            "toxic-boost" -> params["attack_multiplier_when_poisoned"] = 1.5
            "flare-boost" -> params["spatk_multiplier_when_burned"] = 1.5
            "synchronize" -> { params["pass_burn"] = 1.0; params["pass_poison"] = 1.0; params["pass_paralysis"] = 1.0 }
            "natural-cure" -> params["cure_all"] = 1.0
            "shed-skin" -> params["cure_chance"] = 0.33
            "immunity" -> params["prevent_poison"] = 1.0
            "limber" -> params["prevent_paralysis"] = 1.0
            "insomnia", "vital-spirit" -> params["prevent_sleep"] = 1.0
            "magma-armor" -> params["prevent_freeze"] = 1.0
            "water-veil" -> params["prevent_burn"] = 1.0
            "tough-claws" -> params["contact_move_multiplier"] = 1.3
            "iron-fist" -> params["punch_move_multiplier"] = 1.2
            "strong-jaw" -> params["bite_move_multiplier"] = 1.5
            "mega-launcher" -> params["pulse_move_multiplier"] = 1.5
            "pixilate" -> { params["normalize_to"] = PokemonType.FAIRY.id.toDouble(); params["power_multiplier"] = 1.2 }
            "refrigerate" -> { params["normalize_to"] = PokemonType.ICE.id.toDouble(); params["power_multiplier"] = 1.2 }
            "aerilate" -> { params["normalize_to"] = PokemonType.FLYING.id.toDouble(); params["power_multiplier"] = 1.2 }
            "galvanize" -> { params["normalize_to"] = PokemonType.ELECTRIC.id.toDouble(); params["power_multiplier"] = 1.2 }
            "poison-point" -> { params["poison_chance"] = 0.3; params["requires_contact"] = 1.0 }
            "static" -> { params["paralyze_chance"] = 0.3; params["requires_contact"] = 1.0 }
            "flame-body" -> { params["burn_chance"] = 0.3; params["requires_contact"] = 1.0 }
            "rough-skin", "iron-barbs" -> { params["damage_fraction"] = 0.125; params["requires_contact"] = 1.0 }
            "effect-spore" -> { params["status_chance"] = 0.3; params["requires_contact"] = 1.0 }
            "cute-charm" -> { params["infatuate_chance"] = 0.3; params["requires_contact"] = 1.0 }
            "moxie" -> params["attack_stages"] = 1.0
            "beast-boost" -> params["boost_highest"] = 1.0
            "grim-neigh" -> params["spatk_stages"] = 1.0
            "chilling-neigh" -> params["attack_stages"] = 1.0
            "swift-swim" -> { params["weather"] = 1.0; params["speed_multiplier"] = 2.0 }
            "chlorophyll" -> { params["weather"] = 2.0; params["speed_multiplier"] = 2.0 }
            "sand-rush" -> { params["weather"] = 3.0; params["speed_multiplier"] = 2.0 }
            "slush-rush" -> { params["weather"] = 4.0; params["speed_multiplier"] = 2.0 }
            "drizzle" -> params["weather"] = 1.0
            "drought" -> params["weather"] = 2.0
            "sand-stream" -> params["weather"] = 3.0
            "snow-warning" -> params["weather"] = 4.0
            "electric-surge" -> params["terrain"] = 1.0
            "grassy-surge" -> params["terrain"] = 2.0
            "misty-surge" -> params["terrain"] = 3.0
            "psychic-surge" -> params["terrain"] = 4.0
            "pickup" -> params["pickup_chance"] = 0.1
            "honey-gather" -> params["honey_chance"] = 0.05
            "run-away" -> params["sell_bonus"] = 0.1
            else -> {}
        }
        
        return params
    }
    
    private fun transformMove(api: PokeApiMove): Move {
        val effectEntry = api.effect_entries.firstOrNull { it.language.name == "en" }
        val flavorEntry = api.flavor_text_entries.firstOrNull { it.language.name == "en" }
        
        val description = effectEntry?.effect ?: flavorEntry?.flavor_text ?: ""
        val shortDescription = effectEntry?.short_effect ?: flavorEntry?.flavor_text?.take(100) ?: ""
        
        val type = TypeMapper.fromPokeApiUrl(api.type.url) ?: PokemonType.NORMAL
        val category = MoveCategoryMapper.fromPokeApiName(api.damage_class.name)
        val target = MoveTargetMapper.fromPokeApiName(api.target.name)
        
        // Parse effects
        val effects = parseMoveEffects(api, description)
        val flags = parseMoveFlags(api)
        
        // TD-specific fields
        val isContact = flags.contains(MoveFlag.CONTACT)
        val isPunch = flags.contains(MoveFlag.PUNCH)
        val isBite = flags.contains(MoveFlag.BITE)
        val isPulse = flags.contains(MoveFlag.PULSE)
        val isSound = flags.contains(MoveFlag.SOUND)
        val isWind = flags.contains(MoveFlag.WIND)
        
        val projectileType = determineProjectileType(type, category, flags)
        val projectileColor = determineProjectileColor(type)
        val projectileSpeed = TdCalculator.calculateProjectileSpeed(type, api.power)
        
        val aiWeight = calculateAiWeight(api, category, effects)
        val aiRole = determineAiRole(api, category, effects, flags)
        
        return Move(
            id = api.id,
            name = api.name.replace("-", " ").split(" ").joinToString(" ") { it.replaceFirstChar { it.uppercase() } },
            type = type,
            category = category,
            power = api.power,
            accuracy = api.accuracy,
            pp = api.pp,
            priority = api.priority,
            target = target,
            effects = effects,
            flags = flags,
            description = description,
            shortDescription = shortDescription,
            generationIntroduced = extractIdFromUrl(api.generation.url) ?: 1,
            isContact = isContact,
            isPunch = isPunch,
            isBite = isBite,
            isPulse = isPulse,
            isSound = isSound,
            isWind = isWind,
            projectileType = projectileType,
            projectileColor = projectileColor,
            projectileSpeed = projectileSpeed,
            aiWeight = aiWeight,
            aiRole = aiRole
        )
    }
    
    private fun parseMoveEffects(api: PokeApiMove, description: String): List<MoveEffect> {
        val effects = mutableListOf<MoveEffect>()
        val lowerDesc = description.lowercase()
        val chance = (api.effect_chance ?: 100) / 100.0
        
        // Status effects
        if (lowerDesc.contains("burn")) effects += MoveEffect.StatusEffect(StatusCondition.BURN, chance)
        if (lowerDesc.contains("paralyze")) effects += MoveEffect.StatusEffect(StatusCondition.PARALYSIS, chance)
        if (lowerDesc.contains("poison") && !lowerDesc.contains("badly")) effects += MoveEffect.StatusEffect(StatusCondition.POISON, chance)
        if (lowerDesc.contains("badly poison") || lowerDesc.contains("toxic")) effects += MoveEffect.StatusEffect(StatusCondition.BADLY_POISONED, chance)
        if (lowerDesc.contains("freeze")) effects += MoveEffect.StatusEffect(StatusCondition.FREEZE, chance)
        if (lowerDesc.contains("sleep")) effects += MoveEffect.StatusEffect(StatusCondition.SLEEP, chance)
        if (lowerDesc.contains("flinch")) effects += MoveEffect.Flinch(chance)
        if (lowerDesc.contains("confus")) effects += MoveEffect.Confusion(chance)
        if (lowerDesc.contains("attract") || lowerDesc.contains("infatuate")) effects += MoveEffect.Attraction(chance)
        
        // Stat changes from meta
        if (api.meta != null) {
            api.stat_changes.forEach { change ->
                val stat = mapStatName(change.stat.name)
                val target = if (change.change > 0) StatStageTarget.USER else StatStageTarget.TARGET
                effects += MoveEffect.StatStageChange(target, stat, change.change, chance)
            }
        }
        
        // Multi-hit
        if (api.meta?.min_hits != null && api.meta?.max_hits != null) {
            effects += MoveEffect.MultiHit(api.meta.min_hits!!, api.meta.max_hits!!, chance)
        }
        
        // Recoil/Drain
        if (api.meta?.drain != null && api.meta.drain!! > 0) {
            effects += MoveEffect.Drain(api.meta.drain!! / 100.0, chance)
        }
        if (lowerDesc.contains("recoil") && api.meta?.drain == null) {
            // Common recoil fractions
            val recoil = when {
                lowerDesc.contains("1/2") || lowerDesc.contains("half") -> 0.5
                lowerDesc.contains("1/3") || lowerDesc.contains("third") -> 0.33
                lowerDesc.contains("1/4") -> 0.25
                else -> 0.33
            }
            effects += MoveEffect.Recoil(recoil, chance)
        }
        
        // Healing
        if (api.meta?.healing != null && api.meta.healing!! > 0) {
            effects += MoveEffect.Heal(api.meta.healing!! / 100.0, chance)
        }
        
        // Crit
        if (flags.contains(MoveFlag.ALWAYS_CRIT)) {
            effects += MoveEffect.CriticalHit(2, 1.0)
        } else if (flags.contains(MoveFlag.HIGH_CRIT) || lowerDesc.contains("high critical")) {
            effects += MoveEffect.CriticalHit(1, chance)
        }
        
        // Priority
        if (api.priority != 0) {
            effects += MoveEffect.Priority(api.priority, 1.0)
        }
        
        // OHKO
        if (flags.contains(MoveFlag.OHKO) || lowerDesc.contains("one-hit") || lowerDesc.contains("ohko")) {
            effects += MoveEffect.Ohko(chance)
        }
        
        // Weather/Terrain
        if (lowerDesc.contains("rain")) effects += MoveEffect.WeatherChange(Weather.RAIN, 5, chance)
        if (lowerDesc.contains("sun") || lowerDesc.contains("sunlight")) effects += MoveEffect.WeatherChange(Weather.HARSH_SUNLIGHT, 5, chance)
        if (lowerDesc.contains("sandstorm")) effects += MoveEffect.WeatherChange(Weather.SANDSTORM, 5, chance)
        if (lowerDesc.contains("hail") || lowerDesc.contains("snow")) effects += MoveEffect.WeatherChange(Weather.HAIL, 5, chance)
        if (lowerDesc.contains("electric terrain")) effects += MoveEffect.TerrainChange(Terrain.ELECTRIC, 5, chance)
        if (lowerDesc.contains("grassy terrain")) effects += MoveEffect.TerrainChange(Terrain.GRASSY, 5, chance)
        if (lowerDesc.contains("misty terrain")) effects += MoveEffect.TerrainChange(Terrain.MISTY, 5, chance)
        if (lowerDesc.contains("psychic terrain")) effects += MoveEffect.TerrainChange(Terrain.PSYCHIC, 5, chance)
        
        return effects.distinctBy { it.toString() }
    }
    
    private fun mapStatName(name: String): Stat {
        return when (name.lowercase()) {
            "hp" -> Stat.HP
            "attack" -> Stat.ATTACK
            "defense" -> Stat.DEFENSE
            "special-attack", "sp. atk", "special attack" -> Stat.SPECIAL_ATTACK
            "special-defense", "sp. def", "special defense" -> Stat.SPECIAL_DEFENSE
            "speed" -> Stat.SPEED
            else -> Stat.ATTACK
        }
    }
    
    private fun parseMoveFlags(api: PokeApiMove): Set<MoveFlag> {
        val flags = mutableSetOf<MoveFlag>()
        val apiFlags = api.flags
        
        apiFlags.forEach { (key, value) ->
            if (!value) return@forEach
            val flag = when (key.lowercase()) {
                "contact" -> MoveFlag.CONTACT
                "charge" -> MoveFlag.CHARGE
                "recharge" -> MoveFlag.RECHARGE
                "protect" -> MoveFlag.PROTECT_IGNORE
                "mirror" -> MoveFlag.MIRROR_MOVE
                "snatch" -> MoveFlag.SNATCH
                "kings-rock", "king's-rock" -> MoveFlag.KINGS_ROCK
                "punch" -> MoveFlag.PUNCH
                "bite" -> MoveFlag.BITE
                "sound" -> MoveFlag.SOUND
                "pulse" -> MoveFlag.PULSE
                "ball-bomb", "ball_bomb" -> MoveFlag.BALL_BOMB
                "wind" -> MoveFlag.WIND
                "gravity" -> MoveFlag.GRAVITY_BLOCKED
                "heal-block", "heal_block" -> MoveFlag.HEAL_BLOCKED
                "thaw" -> MoveFlag.THAW_USER
                "high-crit", "high_crit" -> MoveFlag.HIGH_CRIT
                "always-crit", "always_crit" -> MoveFlag.ALWAYS_CRIT
                "ohko" -> MoveFlag.OHKO
                "self-destruct", "self_destruct" -> MoveFlag.SELF_DESTRUCT
                "target-all", "target_all" -> MoveFlag.TARGET_ALL
                "target-ally", "target_ally" -> MoveFlag.TARGET_ALLY
                "random-target", "random_target" -> MoveFlag.TARGET_RANDOM
                else -> null
            }
            flag?.let { flags += it }
        }
        
        // Additional flags from meta/description
        if (api.meta?.ailment?.name == "confusion") flags += MoveFlag.CONTACT
        if (api.meta?.category?.name == "net-good") flags += MoveFlag.TARGET_ALL
        
        return flags
    }
    
    private fun determineProjectileType(type: PokemonType, category: MoveCategory, flags: Set<MoveFlag>): ProjectileType {
        if (category == MoveCategory.STATUS) return ProjectileType.MELEE
        if (flags.contains(MoveFlag.SOUND)) return ProjectileType.WAVE
        if (flags.contains(MoveFlag.PULSE)) return ProjectileType.BALL
        if (flags.contains(MoveFlag.WIND)) return ProjectileType.WAVE
        
        return when (type) {
            PokemonType.FIRE -> ProjectileType.BALL
            PokemonType.WATER -> ProjectileType.ARC
            PokemonType.ELECTRIC -> ProjectileType.BEAM
            PokemonType.GRASS -> ProjectileType.ARC
            PokemonType.ICE -> ProjectileType.BULLET
            PokemonType.PSYCHIC -> ProjectileType.BEAM
            PokemonType.DRAGON -> ProjectileType.BEAM
            PokemonType.DARK -> ProjectileType.BALL
            PokemonType.FAIRY -> ProjectileType.BALL
            PokemonType.ROCK -> ProjectileType.BULLET
            PokemonType.GROUND -> ProjectileType.WAVE
            PokemonType.FLYING -> ProjectileType.ARC
            PokemonType.POISON -> ProjectileType.BALL
            PokemonType.BUG -> ProjectileType.BULLET
            PokemonType.GHOST -> ProjectileType.BALL
            PokemonType.STEEL -> ProjectileType.BULLET
            PokemonType.FIGHTING -> ProjectileType.MELEE
            else -> ProjectileType.BASIC
        }
    }
    
    private fun determineProjectileColor(type: PokemonType): Int {
        return when (type) {
            PokemonType.NORMAL -> 0xFFA8A878
            PokemonType.FIGHTING -> 0xFFC03028
            PokemonType.FLYING -> 0xFFA890F0
            PokemonType.POISON -> 0xFFA040A0
            PokemonType.GROUND -> 0xFFE0C068
            PokemonType.ROCK -> 0xFFB8A038
            PokemonType.BUG -> 0xFFA8B820
            PokemonType.GHOST -> 0xFF705898
            PokemonType.STEEL -> 0xFFB8B8D0
            PokemonType.FIRE -> 0xFFF08030
            PokemonType.WATER -> 0xFF6890F0
            PokemonType.GRASS -> 0xFF78C850
            PokemonType.ELECTRIC -> 0xFFF8D030
            PokemonType.PSYCHIC -> 0xFFF85888
            PokemonType.ICE -> 0xFF98D8D8
            PokemonType.DRAGON -> 0xFF7038F8
            PokemonType.DARK -> 0xFF705848
            PokemonType.FAIRY -> 0xFFEE99AC
        }
    }
    
    private fun calculateAiWeight(api: PokeApiMove, category: MoveCategory, effects: List<MoveEffect>): Double {
        var weight = 1.0
        
        // Base weight from power
        weight += (api.power ?: 0) / 100.0
        
        // Accuracy bonus
        weight += (api.accuracy ?: 100) / 200.0
        
        // Priority bonus
        if (api.priority > 0) weight += 0.5
        
        // Effect bonuses
        for (effect in effects) {
            when (effect) {
                is MoveEffect.StatusEffect -> weight += 0.3
                is MoveEffect.StatStageChange -> weight += 0.2
                is MoveEffect.Flinch -> weight += 0.2
                is MoveEffect.Drain -> weight += 0.3
                is MoveEffect.Heal -> weight += 0.4
                is MoveEffect.CriticalHit -> weight += 0.2
                is MoveEffect.Ohko -> weight += 0.5
                is MoveEffect.WeatherChange -> weight += 0.3
                is MoveEffect.TerrainChange -> weight += 0.3
                is MoveEffect.Protect -> weight += 0.2
                else -> {}
            }
        }
        
        // Category adjustments
        if (category == MoveCategory.STATUS) weight *= 0.7
        
        return weight.coerceIn(0.1, 5.0)
    }
    
    private fun determineAiRole(api: PokeApiMove, category: MoveCategory, effects: List<MoveEffect>, flags: Set<MoveFlag>): MoveAIRole {
        if (category == MoveCategory.STATUS) {
            val hasStatBoost = effects.any { it is MoveEffect.StatStageChange && it.stages > 0 && it.target == StatStageTarget.USER }
            val hasStatDrop = effects.any { it is MoveEffect.StatStageChange && it.stages < 0 && it.target == StatStageTarget.TARGET }
            val hasStatus = effects.any { it is MoveEffect.StatusEffect }
            val hasHeal = effects.any { it is MoveEffect.Heal }
            val hasProtect = effects.any { it is MoveEffect.Protect }
            val hasWeather = effects.any { it is MoveEffect.WeatherChange }
            val hasTerrain = effects.any { it is MoveEffect.TerrainChange }
            
            return when {
                hasStatBoost -> MoveAIRole.SETUP
                hasStatDrop -> MoveAIRole.STAT_DROP
                hasStatus -> MoveAIRole.STATUS
                hasHeal -> MoveAIRole.HEAL
                hasProtect -> MoveAIRole.PROTECT
                hasWeather || hasTerrain -> MoveAIRole.SETUP
                api.priority > 0 -> MoveAIRole.PRIORITY
                else -> MoveAIRole.UTILITY
            }
        }
        
        // Damage moves
        val hasPriority = api.priority > 0
        val isContact = flags.contains(MoveFlag.CONTACT)
        val isRevenge = api.name.lowercase().contains("revenge") || api.name.lowercase().contains("counter") || api.name.lowercase().contains("mirror") || api.name.lowercase().contains("avalanche")
        
        return when {
            hasPriority -> MoveAIRole.PRIORITY
            isRevenge -> MoveAIRole.REVENGE
            flags.contains(MoveFlag.TARGET_ALL) -> MoveAIRole.SPLASH
            (api.power ?: 0) >= 120 -> MoveAIRole.DAMAGE
            effects.any { it is MoveEffect.StatusEffect } -> MoveAIRole.COVERAGE
            else -> MoveAIRole.DAMAGE
        }
    }
    
    private fun transformSpecies(
        species: PokeApiPokemonSpecies,
        pokemon: PokeApiPokemon,
        moveLookup: Map<Int, Move>
    ): PokemonSpecies {
        val types = pokemon.types.map { TypeMapper.fromPokeApiUrl(it.type.url)!! }.distinct()
        val baseStats = BaseStats(
            hp = pokemon.stats.find { it.stat.name == "hp" }?.base_stat ?: 0,
            attack = pokemon.stats.find { it.stat.name == "attack" }?.base_stat ?: 0,
            defense = pokemon.stats.find { it.stat.name == "defense" }?.base_stat ?: 0,
            specialAttack = pokemon.stats.find { it.stat.name == "special-attack" }?.base_stat ?: 0,
            specialDefense = pokemon.stats.find { it.stat.name == "special-defense" }?.base_stat ?: 0,
            speed = pokemon.stats.find { it.stat.name == "speed" }?.base_stat ?: 0
        )
        
        // Abilities
        val abilitySlots = pokemon.abilities.map { slot ->
            val abilityId = extractIdFromUrl(slot.ability.url) ?: 0
            val ability = Abilities.get(abilityId)
            AbilitySlot(
                ability = ability,
                isHidden = slot.is_hidden,
                slot = slot.slot
            )
        }
        
        // Evolution chain
        val chainId = extractIdFromUrl(species.evolution_chain.url) ?: 1
        val evolutionChain = allEvolutionChains[chainId]?.let { transformEvolutionChain(it, emptyMap()) } 
            ?: EvolutionChain(baseSpeciesId = species.id, links = emptyList())
        
        // Learnset
        val learnset = transformLearnset(pokemon, moveLookup)
        
        // TD fields
        val rarity = TdCalculator.calculateRarity(species, baseStats, species.is_legendary, species.is_mythical)
        val towerCost = TdCalculator.calculateTowerCost(rarity, baseStats)
        val towerRange = TdCalculator.calculateTowerRange(types, baseStats)
        val attackSpeed = TdCalculator.calculateAttackSpeed(baseStats)
        val towerSize = TdCalculator.calculateTowerSize(baseStats)
        val preferredRole = TdCalculator.calculatePreferredRole(types, baseStats, learnset.entries.mapNotNull { moveLookup[it.moveId]?.category }.distinct())
        val unlockLevel = TdCalculator.calculateUnlockLevel(species.id, rarity, isStarter(species.id))
        val isPseudoLegendary = TdCalculator.isPseudoLegendary(baseStats, species)
        
        // Forms
        val forms = pokemon.forms.filter { it.name != pokemon.name }.map { form ->
            FormInfo(
                formName = form.name.replace(pokemon.name + "-", ""),
                spriteAtlasKey = TdCalculator.getSpriteAtlasKey(species.id, form.name, extractIdFromUrl(species.generation.url) ?: 1),
                isBattleOnly = false // No mega/gigantamax in Gen 1-3
            )
        }
        
        // Sprite URLs
        val spriteKey = TdCalculator.getSpriteAtlasKey(species.id, pokemon.name, extractIdFromUrl(species.generation.url) ?: 1)
        val shinySpriteKey = pokemon.sprites.other?.official_artwork?.front_shiny
            ?.let { "shiny_$spriteKey" }
        
        return PokemonSpecies(
            id = species.id,
            name = species.name.replace("-", " ").split(" ").joinToString(" ") { it.replaceFirstChar { it.uppercase() } },
            types = types,
            baseStats = baseStats,
            abilities = abilitySlots,
            evolutionChain = evolutionChain,
            learnset = learnset,
            height = pokemon.height / 10.0f, // decimeters to meters
            weight = pokemon.weight / 10.0f, // hectograms to kg
            baseExperience = pokemon.base_experience,
            baseFriendship = species.base_happiness,
            growthRate = GrowthRateMapper.fromPokeApiName(species.growth_rate.name),
            eggGroups = species.egg_groups.map { EggGroupMapper.fromPokeApiName(it.name) }.distinct(),
            genderRatio = GenderRatioMapper.fromPokeApiGenderRate(species.gender_rate),
            catchRate = species.capture_rate,
            hatchCycles = species.hatch_counter,
            spriteAtlasKey = spriteKey,
            shinySpriteAtlasKey = shinySpriteKey,
            rarity = rarity,
            towerCost = towerCost,
            towerRange = towerRange,
            attackSpeed = attackSpeed,
            projectileSpeed = 10.0f,
            towerSize = towerSize,
            preferredRole = preferredRole,
            unlockLevel = unlockLevel,
            isStarter = isStarter(species.id),
            isPseudoLegendary = isPseudoLegendary,
            isLegendary = species.is_legendary,
            isMythical = species.is_mythical,
            isUltraBeast = false,
            forms = forms
        )
    }
    
    private fun isStarter(id: Int): Boolean {
        return id in setOf(1, 4, 7, 152, 155, 158, 252, 255, 258)
    }
    
    private fun transformLearnset(pokemon: PokeApiPokemon, moveLookup: Map<Int, Move>): Learnset {
        val entries = mutableListOf<LearnsetEntry>()
        
        for (moveEntry in pokemon.moves) {
            val moveId = extractIdFromUrl(moveEntry.move.url) ?: continue
            if (!moveLookup.containsKey(moveId)) continue
            
            for (detail in moveEntry.version_group_details) {
                val genId = extractIdFromUrl(detail.version_group.url) ?: 1
                if (genId > 3) continue // Only Gen 1-3 learnsets
                
                val method = LearnMethodMapper.fromPokeApiName(detail.move_learn_method.name)
                val level = if (method == LearnMethod.LEVEL_UP) detail.level_learned_at else null
                val tmNumber = if (method == LearnMethod.TM) extractTmNumber(detail.version_group.name) else null
                
                entries += LearnsetEntry(
                    moveId = moveId,
                    method = method,
                    level = level,
                    tmNumber = tmNumber,
                    isEggMove = method == LearnMethod.EGG,
                    isTutorMove = method == LearnMethod.TUTOR,
                    preEvolutionOnly = method == LearnMethod.PRE_EVOLUTION
                )
            }
        }
        
        return Learnset(entries.distinctBy { it.moveId to it.method to it.level })
    }
    
    private fun extractTmNumber(versionGroup: String): Int? {
        // version_group format: "red-blue", "yellow", "gold-silver", "crystal", "ruby-sapphire", etc.
        // TM numbering changed across generations, simplified here
        return when (versionGroup) {
            "red-blue", "yellow" -> null // Gen 1 TMs handled separately
            "gold-silver", "crystal" -> null // Gen 2
            "ruby-sapphire", "emerald", "firered-leafgreen" -> null // Gen 3
            else -> null
        }
    }
    
    private fun transformEvolutionChain(
        chain: PokeApiEvolutionChain,
        speciesLookup: Map<Int, PokemonSpecies>
    ): EvolutionChain {
        val links = mutableListOf<EvolutionLink>()
        
        fun processChain(link: PokeApiChainLink, fromId: Int?) {
            val toId = extractIdFromUrl(link.species.url) ?: return
            
            if (fromId != null) {
                for (detail in link.evolution_details) {
                    val trigger = EvolutionTriggerMapper.fromPokeApiName(detail.trigger.name)
                    val triggerValue = detail.min_level?.toString() 
                        ?? detail.item?.name?.replace("-", "_")
                        ?? detail.held_item?.name?.replace("-", "_")
                        ?? detail.known_move?.name?.replace("-", "_")
                        ?? detail.known_move_type?.name
                        ?? detail.location?.name
                        ?? detail.party_species?.name
                        ?? detail.party_type?.name
                        ?? detail.trade_species?.name
                        ?? detail.time_of_day
                    
                    links += EvolutionLink(
                        fromSpeciesId = fromId,
                        toSpeciesId = toId,
                        trigger = trigger,
                        triggerValue = triggerValue,
                        minHappiness = detail.min_happiness,
                        minBeauty = detail.min_beauty,
                        minAffection = detail.min_affection,
                        requiredMoveId = detail.known_move?.let { extractIdFromUrl(it.url) },
                        requiredItemId = detail.item?.let { extractIdFromUrl(it.url) } ?: detail.held_item?.let { extractIdFromUrl(it.url) },
                        requiredGender = detail.gender,
                        timeOfDay = detail.time_of_day.ifBlank { null },
                        locationName = detail.location?.name,
                        heldItemId = detail.held_item?.let { extractIdFromUrl(it.url) },
                        knownMoveId = detail.known_move?.let { extractIdFromUrl(it.url) },
                        knownMoveType = detail.known_move_type?.let { TypeMapper.fromPokeApiUrl(it.url) },
                        relativePhysicalStats = detail.relative_physical_stats,
                        partySpeciesId = detail.party_species?.let { extractIdFromUrl(it.url) },
                        partyType = detail.party_type?.let { TypeMapper.fromPokeApiUrl(it.url) },
                        tradeSpeciesId = detail.trade_species?.let { extractIdFromUrl(it.url) }
                    )
                }
            }
            
            for (next in link.evolves_to) {
                processChain(next, toId)
            }
        }
        
        val baseId = extractIdFromUrl(chain.chain.species.url) ?: chain.id
        processChain(chain.chain, null)
        
        return EvolutionChain(baseSpeciesId = baseId, links = links)
    }
    
    private fun generateTypeChart(): Map<String, Map<String, Double>> {
        val chart = mutableMapOf<String, MutableMap<String, Double>>()
        
        for (attacker in PokemonType.all) {
            val row = mutableMapOf<String, Double>()
            for (defender in PokemonType.all) {
                row[defender.name] = TypeChart.getEffectiveness(attacker, defender)
            }
            chart[attacker.name] = row
        }
        
        return chart.mapValues { it.value.toMap() }.toMap()
    }
    
    private fun writeJson(filename: String, data: Any) {
        val json = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
            encodeDefaults = false
        }
        val output = json.encodeToString(data as Any?)
        File(outputDir, filename).writeText(output)
    }

    /**
     * Generate campaign levels for MVP (15 levels).
     * Maps to the plan's level design.
     */
    private fun generateCampaignLevels(speciesLookup: Map<Int, PokemonSpecies>): List<MapData> {
        return listOf(
            MapData(
                id = "level_1",
                name = "Pallet Path",
                width = 20,
                height = 15,
                spawnPoints = listOf(GridPos(0, 7)),
                goalPoints = listOf(GridPos(19, 7)),
                pathNodes = (0..19).map { GridPos(it, 7) },
                buildableTiles = generateBuildableTiles(20, 15, listOf(GridPos(0, 7)), listOf(GridPos(19, 7)), (0..19).map { GridPos(it, 7) }),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(16, 3, 5, 2.0f), // Pidgey
                        SpawnGroup(19, 3, 3, 2.5f)  // Rattata
                    ))
                )
            ),
            MapData(
                id = "level_2",
                name = "Viridian Forest",
                width = 20,
                height = 15,
                spawnPoints = listOf(GridPos(0, 7), GridPos(10, 0)),
                goalPoints = listOf(GridPos(19, 7)),
                pathNodes = listOf(
                    GridPos(0, 7), GridPos(5, 7), GridPos(5, 3), GridPos(10, 3), GridPos(10, 11), GridPos(15, 11), GridPos(15, 7), GridPos(19, 7)
                ),
                buildableTiles = generateBuildableTiles(20, 15, listOf(GridPos(0, 7), GridPos(10, 0)), listOf(GridPos(19, 7)), 
                    listOf(GridPos(0, 7), GridPos(5, 7), GridPos(5, 3), GridPos(10, 3), GridPos(10, 11), GridPos(15, 11), GridPos(15, 7), GridPos(19, 7))),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(10, 4, 4, 2.0f), // Caterpie
                        SpawnGroup(13, 4, 4, 2.0f)  // Weedle
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(10, 5, 6, 1.5f),
                        SpawnGroup(13, 5, 6, 1.5f)
                    ))
                )
            ),
            MapData(
                id = "level_3",
                name = "Pewter Pass",
                width = 22,
                height = 14,
                spawnPoints = listOf(GridPos(0, 6)),
                goalPoints = listOf(GridPos(21, 6)),
                pathNodes = listOf(
                    GridPos(0, 6), GridPos(4, 6), GridPos(4, 2), GridPos(8, 2), GridPos(8, 10), GridPos(12, 10), GridPos(12, 6), GridPos(16, 6), GridPos(16, 2), GridPos(21, 2)
                ),
                buildableTiles = generateBuildableTiles(22, 14, listOf(GridPos(0, 6)), listOf(GridPos(21, 6)),
                    listOf(GridPos(0, 6), GridPos(4, 6), GridPos(4, 2), GridPos(8, 2), GridPos(8, 10), GridPos(12, 10), GridPos(12, 6), GridPos(16, 6), GridPos(16, 2), GridPos(21, 2))),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(74, 5, 5, 2.0f), // Geodude
                        SpawnGroup(16, 5, 3, 2.5f)  // Pidgey
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(95, 6, 4, 2.0f), // Onix (mini-boss)
                        SpawnGroup(74, 6, 4, 1.5f)
                    )),
                    WaveConfig(3, listOf(
                        SpawnGroup(95, 8, 1, 0f, isBoss = true) // Brock's Onix
                    ))
                )
            ),
            MapData(
                id = "level_4",
                name = "Mt. Moon",
                width = 24,
                height = 16,
                spawnPoints = listOf(GridPos(0, 8), GridPos(12, 0)),
                goalPoints = listOf(GridPos(23, 8)),
                pathNodes = listOf(
                    GridPos(0, 8), GridPos(6, 8), GridPos(6, 4), GridPos(12, 4), GridPos(12, 12), GridPos(18, 12), GridPos(18, 8), GridPos(23, 8)
                ),
                buildableTiles = generateBuildableTiles(24, 16, listOf(GridPos(0, 8), GridPos(12, 0)), listOf(GridPos(23, 8)),
                    listOf(GridPos(0, 8), GridPos(6, 8), GridPos(6, 4), GridPos(12, 4), GridPos(12, 12), GridPos(18, 12), GridPos(18, 8), GridPos(23, 8))),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(35, 6, 5, 2.0f), // Clefairy
                        SpawnGroup(41, 6, 5, 2.0f), // Zubat
                        SpawnGroup(46, 6, 4, 2.5f)  // Paras
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(35, 7, 6, 1.5f),
                        SpawnGroup(41, 7, 6, 1.5f)
                    )),
                    WaveConfig(3, listOf(
                        SpawnGroup(42, 8, 4, 2.0f) // Golbat
                    ))
                )
            ),
            MapData(
                id = "level_5",
                name = "Cerulean Cape",
                width = 20,
                height = 15,
                spawnPoints = listOf(GridPos(0, 7)),
                goalPoints = listOf(GridPos(19, 7)),
                pathNodes = (0..19).map { GridPos(it, 7) },
                buildableTiles = generateBuildableTiles(20, 15, listOf(GridPos(0, 7)), listOf(GridPos(19, 7)), (0..19).map { GridPos(it, 7) }),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(54, 7, 6, 1.5f), // Psyduck
                        SpawnGroup(60, 7, 5, 2.0f), // Poliwag
                        SpawnGroup(63, 7, 4, 2.5f)  // Abra
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(54, 8, 7, 1.5f),
                        SpawnGroup(60, 8, 6, 1.5f)
                    )),
                    WaveConfig(3, listOf(
                        SpawnGroup(121, 10, 1, 0f, isBoss = true) // Misty's Starmie
                    ))
                )
            ),
            MapData(
                id = "level_6",
                name = "Vermilion Docks",
                width = 22,
                height = 14,
                spawnPoints = listOf(GridPos(0, 6), GridPos(11, 13)),
                goalPoints = listOf(GridPos(21, 6)),
                pathNodes = listOf(
                    GridPos(0, 6), GridPos(5, 6), GridPos(5, 10), GridPos(11, 10), GridPos(11, 6), GridPos(16, 6), GridPos(16, 10), GridPos(21, 10)
                ),
                buildableTiles = generateBuildableTiles(22, 14, listOf(GridPos(0, 6), GridPos(11, 13)), listOf(GridPos(21, 6)),
                    listOf(GridPos(0, 6), GridPos(5, 6), GridPos(5, 10), GridPos(11, 10), GridPos(11, 6), GridPos(16, 6), GridPos(16, 10), GridPos(21, 10))),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(25, 8, 5, 2.0f), // Pikachu
                        SpawnGroup(81, 8, 4, 2.0f), // Magnemite
                        SpawnGroup(100, 8, 4, 2.5f) // Voltorb
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(26, 9, 4, 2.0f), // Raichu
                        SpawnGroup(82, 9, 3, 2.0f)  // Magneton
                    )),
                    WaveConfig(3, listOf(
                        SpawnGroup(26, 12, 1, 0f, isBoss = true) // Lt. Surge's Raichu
                    ))
                )
            ),
            MapData(
                id = "level_7",
                name = "Lavender Tower",
                width = 18,
                height = 16,
                spawnPoints = listOf(GridPos(0, 8)),
                goalPoints = listOf(GridPos(17, 8)),
                pathNodes = listOf(
                    GridPos(0, 8), GridPos(4, 8), GridPos(4, 4), GridPos(8, 4), GridPos(8, 12), GridPos(12, 12), GridPos(12, 8), GridPos(17, 8)
                ),
                buildableTiles = generateBuildableTiles(18, 16, listOf(GridPos(0, 8)), listOf(GridPos(17, 8)),
                    listOf(GridPos(0, 8), GridPos(4, 8), GridPos(4, 4), GridPos(8, 4), GridPos(8, 12), GridPos(12, 12), GridPos(12, 8), GridPos(17, 8))),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(92, 9, 6, 1.5f), // Gastly
                        SpawnGroup(93, 9, 4, 2.0f), // Haunter
                        SpawnGroup(104, 9, 4, 2.0f) // Cubone
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(92, 10, 7, 1.5f),
                        SpawnGroup(93, 10, 5, 1.5f)
                    )),
                    WaveConfig(3, listOf(
                        SpawnGroup(94, 11, 3, 2.0f) // Gengar
                    ))
                )
            ),
            MapData(
                id = "level_8",
                name = "Celadon Gardens",
                width = 24,
                height = 14,
                spawnPoints = listOf(GridPos(0, 6), GridPos(0, 13)),
                goalPoints = listOf(GridPos(23, 6), GridPos(23, 13)),
                pathNodes = listOf(
                    GridPos(0, 6), GridPos(6, 6), GridPos(6, 13), GridPos(12, 13), GridPos(12, 6), GridPos(18, 6), GridPos(18, 13), GridPos(23, 13)
                ),
                buildableTiles = generateBuildableTiles(24, 14, listOf(GridPos(0, 6), GridPos(0, 13)), listOf(GridPos(23, 6), GridPos(23, 13)),
                    listOf(GridPos(0, 6), GridPos(6, 6), GridPos(6, 13), GridPos(12, 13), GridPos(12, 6), GridPos(18, 6), GridPos(18, 13), GridPos(23, 13))),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(43, 10, 5, 2.0f), // Oddish
                        SpawnGroup(69, 10, 5, 2.0f), // Bellsprout
                        SpawnGroup(70, 10, 4, 2.5f)  // Weepinbell
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(43, 11, 6, 1.5f),
                        SpawnGroup(69, 11, 6, 1.5f)
                    )),
                    WaveConfig(3, listOf(
                        SpawnGroup(71, 13, 1, 0f, isBoss = true) // Erika's Victreebel
                    ))
                )
            ),
            MapData(
                id = "level_9",
                name = "Fuchsia Safari",
                width = 20,
                height = 15,
                spawnPoints = listOf(GridPos(0, 7)),
                goalPoints = listOf(GridPos(19, 7)),
                pathNodes = (0..19).map { GridPos(it, 7) },
                buildableTiles = generateBuildableTiles(20, 15, listOf(GridPos(0, 7)), listOf(GridPos(19, 7)), (0..19).map { GridPos(it, 7) }),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(29, 11, 6, 1.5f), // Nidoran♀
                        SpawnGroup(32, 11, 6, 1.5f), // Nidoran♂
                        SpawnGroup(31, 11, 4, 2.0f)  // Nidorina
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(31, 12, 6, 1.5f),
                        SpawnGroup(34, 12, 5, 2.0f)  // Nidoking
                    )),
                    WaveConfig(3, listOf(
                        SpawnGroup(34, 14, 1, 0f, isBoss = true) // Koga's Nidoking
                    ))
                )
            ),
            MapData(
                id = "level_10",
                name = "Saffron City",
                width = 22,
                height = 14,
                spawnPoints = listOf(GridPos(0, 6), GridPos(11, 0)),
                goalPoints = listOf(GridPos(21, 6)),
                pathNodes = listOf(
                    GridPos(0, 6), GridPos(5, 6), GridPos(5, 10), GridPos(11, 10), GridPos(11, 6), GridPos(16, 6), GridPos(16, 10), GridPos(21, 10)
                ),
                buildableTiles = generateBuildableTiles(22, 14, listOf(GridPos(0, 6), GridPos(11, 0)), listOf(GridPos(21, 6)),
                    listOf(GridPos(0, 6), GridPos(5, 6), GridPos(5, 10), GridPos(11, 10), GridPos(11, 6), GridPos(16, 6), GridPos(16, 10), GridPos(21, 10))),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(63, 12, 5, 2.0f), // Abra
                        SpawnGroup(64, 12, 4, 2.0f), // Kadabra
                        SpawnGroup(122, 12, 4, 2.0f) // Mr. Mime
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(64, 13, 6, 1.5f),
                        SpawnGroup(65, 13, 4, 2.0f)  // Alakazam
                    )),
                    WaveConfig(3, listOf(
                        SpawnGroup(65, 15, 1, 0f, isBoss = true) // Sabrina's Alakazam
                    ))
                )
            ),
            MapData(
                id = "level_11",
                name = "Cinnabar Lab",
                width = 24,
                height = 16,
                spawnPoints = listOf(GridPos(0, 8)),
                goalPoints = listOf(GridPos(23, 8)),
                pathNodes = listOf(
                    GridPos(0, 8), GridPos(6, 8), GridPos(6, 4), GridPos(12, 4), GridPos(12, 12), GridPos(18, 12), GridPos(18, 8), GridPos(23, 8)
                ),
                buildableTiles = generateBuildableTiles(24, 16, listOf(GridPos(0, 8)), listOf(GridPos(23, 8)),
                    listOf(GridPos(0, 8), GridPos(6, 8), GridPos(6, 4), GridPos(12, 4), GridPos(12, 12), GridPos(18, 12), GridPos(18, 8), GridPos(23, 8))),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(37, 13, 5, 2.0f), // Vulpix
                        SpawnGroup(58, 13, 5, 2.0f), // Growlithe
                        SpawnGroup(59, 13, 4, 2.5f)  // Arcanine
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(37, 14, 6, 1.5f),
                        SpawnGroup(58, 14, 6, 1.5f)
                    )),
                    WaveConfig(3, listOf(
                        SpawnGroup(59, 16, 1, 0f, isBoss = true) // Blaine's Arcanine
                    ))
                )
            ),
            MapData(
                id = "level_12",
                name = "Viridian Gym",
                width = 22,
                height = 14,
                spawnPoints = listOf(GridPos(0, 6)),
                goalPoints = listOf(GridPos(21, 6)),
                pathNodes = listOf(
                    GridPos(0, 6), GridPos(4, 6), GridPos(4, 2), GridPos(8, 2), GridPos(8, 10), GridPos(12, 10), GridPos(12, 6), GridPos(16, 6), GridPos(16, 2), GridPos(21, 2)
                ),
                buildableTiles = generateBuildableTiles(22, 14, listOf(GridPos(0, 6)), listOf(GridPos(21, 6)),
                    listOf(GridPos(0, 6), GridPos(4, 6), GridPos(4, 2), GridPos(8, 2), GridPos(8, 10), GridPos(12, 10), GridPos(12, 6), GridPos(16, 6), GridPos(16, 2), GridPos(21, 2))),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(27, 14, 5, 2.0f), // Sandshrew
                        SpawnGroup(28, 14, 5, 2.0f), // Sandslash
                        SpawnGroup(111, 14, 4, 2.0f) // Rhyhorn
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(28, 15, 6, 1.5f),
                        SpawnGroup(111, 15, 5, 1.5f)
                    )),
                    WaveConfig(3, listOf(
                        SpawnGroup(112, 17, 1, 0f, isBoss = true) // Giovanni's Rhydon
                    ))
                )
            ),
            MapData(
                id = "level_13",
                name = "Elite Path",
                width = 24,
                height = 16,
                spawnPoints = listOf(GridPos(0, 8)),
                goalPoints = listOf(GridPos(23, 8)),
                pathNodes = (0..23).map { GridPos(it, 8) },
                buildableTiles = generateBuildableTiles(24, 16, listOf(GridPos(0, 8)), listOf(GridPos(23, 8)), (0..23).map { GridPos(it, 8) }),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(131, 15, 4, 2.5f), // Lapras
                        SpawnGroup(132, 15, 4, 2.5f), // Ditto
                        SpawnGroup(144, 15, 3, 3.0f)  // Articuno
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(145, 16, 3, 3.0f), // Zapdos
                        SpawnGroup(146, 16, 3, 3.0f)  // Moltres
                    )),
                    WaveConfig(3, listOf(
                        SpawnGroup(131, 18, 1, 0f, isBoss = true) // Lorelei's Lapras
                    ))
                )
            ),
            MapData(
                id = "level_14",
                name = "Champion Road",
                width = 24,
                height = 16,
                spawnPoints = listOf(GridPos(0, 8), GridPos(12, 0), GridPos(12, 15)),
                goalPoints = listOf(GridPos(23, 8)),
                pathNodes = listOf(
                    GridPos(0, 8), GridPos(6, 8), GridPos(6, 4), GridPos(12, 4), GridPos(12, 12), GridPos(18, 12), GridPos(18, 8), GridPos(23, 8)
                ),
                buildableTiles = generateBuildableTiles(24, 16, listOf(GridPos(0, 8), GridPos(12, 0), GridPos(12, 15)), listOf(GridPos(23, 8)),
                    listOf(GridPos(0, 8), GridPos(6, 8), GridPos(6, 4), GridPos(12, 4), GridPos(12, 12), GridPos(18, 12), GridPos(18, 8), GridPos(23, 8))),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(56, 16, 5, 2.0f), // Mankey
                        SpawnGroup(68, 16, 5, 2.0f), // Machop
                        SpawnGroup(106, 16, 4, 2.5f) // Hitmonlee
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(57, 17, 4, 2.0f), // Primeape
                        SpawnGroup(68, 17, 5, 1.5f)
                    )),
                    WaveConfig(3, listOf(
                        SpawnGroup(106, 19, 1, 0f, isBoss = true), // Bruno's Hitmonlee
                        SpawnGroup(107, 19, 1, 5.0f, isBoss = true)  // Bruno's Hitmonchan
                    ))
                )
            ),
            MapData(
                id = "level_15",
                name = "Hall of Fame",
                width = 24,
                height = 16,
                spawnPoints = listOf(GridPos(0, 8)),
                goalPoints = listOf(GridPos(23, 8)),
                pathNodes = (0..23).map { GridPos(it, 8) },
                buildableTiles = generateBuildableTiles(24, 16, listOf(GridPos(0, 8)), listOf(GridPos(23, 8)), (0..23).map { GridPos(it, 8) }),
                waves = listOf(
                    WaveConfig(1, listOf(
                        SpawnGroup(150, 18, 3, 3.0f), // Mewtwo
                        SpawnGroup(151, 18, 3, 3.0f), // Mew
                        SpawnGroup(146, 18, 2, 4.0f)  // Moltres
                    )),
                    WaveConfig(2, listOf(
                        SpawnGroup(144, 19, 2, 4.0f), // Articuno
                        SpawnGroup(145, 19, 2, 4.0f)  // Zapdos
                    )),
                    WaveConfig(3, listOf(
                        SpawnGroup(150, 22, 1, 0f, isBoss = true) // Champion's Mewtwo
                    ))
                )
            )
        )
    }

    private fun generateBuildableTiles(
        width: Int, height: Int,
        spawnPoints: List<GridPos>,
        goalPoints: List<GridPos>,
        pathNodes: List<GridPos>
    ): List<GridPos> {
        val blocked = (spawnPoints + goalPoints + pathNodes).toSet()
        return (0 until width).flatMap { x ->
            (0 until height).map { y -> GridPos(x, y) }
        }.filter { it !in blocked }
    }
    
    private fun extractIdFromUrl(url: String): Int? {
        return url.split("/").filter { it.isNotBlank() }.lastOrNull()?.toIntOrNull()
    }
}

// ============================================================================
// MAIN ENTRY POINT
// ============================================================================

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
fun main(args: Array<String>) = runBlocking {
    val cacheDir = File("cache/pokeapi")
    val outputDir = File("../core/src/main/resources/data")
    
    val cache = CacheManager(cacheDir)
    val rateLimiter = RateLimiter(100)
    val client = PokeApiClient(cache, rateLimiter)
    val sync = PokeApiSync(client, outputDir)
    
    try {
        val startTime = System.currentTimeMillis()
        sync.run()
        println("Total time: ${(System.currentTimeMillis() - startTime) / 1000}s")
    } catch (e: Exception) {
        println("ERROR: ${e.message}")
        e.printStackTrace()
        System.exit(1)
    } finally {
        client.close()
    }
}