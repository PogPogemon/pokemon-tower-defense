package com.pokemontd.sync

import com.pokemontd.data.pokemon.*
import com.pokemontd.domain.game.*
import com.pokemontd.domain.game.ProjectileType as DataProjectileType
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.observer.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.util.date.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.serialization.*
import kotlinx.serialization.json.*
import java.io.File
import java.time.Duration
import java.net.SocketTimeoutException
import java.net.ConnectException

@OptIn(ExperimentalCoroutinesApi::class)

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
    val name: String? = null,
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
    val flavor_text_entries: List<PokeApiFlavorText>,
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
    val version: PokeApiNamedResource? = null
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
    val location_area_encounters: String,
    val moves: List<PokeApiMoveLearnsetEntry>,
    val species: PokeApiNamedResource,
    val sprites: PokeApiSprites,
    val cries: PokeApiCries?,
    val stats: List<PokeApiStat>,
    val types: List<PokeApiTypeSlot>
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
    val official_artwork: PokeApiOfficialArtwork? = null,
    val dream_world: PokeApiDreamWorld? = null,
    val home: PokeApiHomeSprites? = null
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
    val flavor_text_entries: List<PokeApiFlavorText>,
    val generation: PokeApiNamedResource,
    val meta: PokeApiMoveMeta?,
    val names: List<PokeApiName>,
    val stat_changes: List<PokeApiStatChange>,
    val super_contest_effect: PokeApiNamedResource?,
    val contest_type: PokeApiNamedResource?,
    val contest_effect: PokeApiNamedResource?,
    val flags: Map<String, Boolean> = emptyMap()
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
    val generation: PokeApiNamedResource,
    val move_damage_class: PokeApiNamedResource?,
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
    val pokemon_species: List<PokeApiNamedResource>
)

// ============================================================================
// CACHE & RATE LIMITER
// ============================================================================

class CacheManager(private val cacheDir: File) {
    private val memoryCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val timestamps = java.util.concurrent.ConcurrentHashMap<String, Long>()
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
        while (true) {
            val waitTime = mutex.withLock {
                val now = System.currentTimeMillis()
                val cutoff = now - 60_000
                requestTimes.removeAll { it < cutoff }
                
                if (requestTimes.size >= maxRequestsPerMinute) {
                    val oldest = requestTimes.first()
                    (oldest + 60_000) - now
                } else {
                    requestTimes.add(now)
                    0L
                }
            }
            
            if (waitTime <= 0) {
                return
            }
            
            if (waitTime > 0) {
                delay(waitTime)
            }
            // Loop continues and recalculates window after wait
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
        install(HttpTimeout) {
            requestTimeoutMillis = 20_000
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 20_000
        }
        expectSuccess = false
    }
    
    private val baseUrl = "https://pokeapi.co/api/v2"
    
    suspend fun <T : Any> get(endpoint: String, serializer: KSerializer<T>): T {
        val cacheKey = endpoint.replace("/", "_").replace("?", "_")
        println("  [CACHE] Checking cache for key: $cacheKey (endpoint: $endpoint)")
        
        // Check cache first
        cache.get(cacheKey)?.let { cached ->
            println("  [CACHE] HIT for $cacheKey, length: ${cached.length}")
            return try {
                Json { ignoreUnknownKeys = true }.decodeFromString(serializer, cached)
            } catch (e: Exception) {
                println("  ⚠️ Cache decode failed for $cacheKey, refetching: ${e.message}")
                println("  [CACHE] Cached content preview: ${cached.take(200).replace("\n", " ")}")
                cache.remove(cacheKey)
                getFresh(endpoint, serializer, cacheKey)
            }
        }
        
        println("  [CACHE] MISS for $cacheKey, fetching fresh")
        return getFresh(endpoint, serializer, cacheKey)
    }
    
    private suspend fun <T : Any> getFresh(endpoint: String, serializer: KSerializer<T>, cacheKey: String): T {
        rateLimiter.acquire()
        
        println("    [getFresh] endpoint='$endpoint', baseUrl='$baseUrl', cacheKey='$cacheKey'")
        val url = "$baseUrl$endpoint"
        println("    [getFresh] Full URL: $url")
        val response: HttpResponse
        try {
            response = client.get(url)
        } catch (e: Exception) {
            println("    [getFresh] EXCEPTION for $url: ${e.message}")
            when (e) {
                is SocketTimeoutException -> throw RuntimeException("Socket timeout (20s) for $url", e)
                is ConnectException -> throw RuntimeException("Connection timeout (10s) for $url", e)
                is kotlinx.coroutines.TimeoutCancellationException -> throw RuntimeException("Request timeout (20s) for $url", e)
                else -> throw RuntimeException("Network error for $url: ${e.message}", e)
            }
        }
        
        val statusCode = response.status.value
        println("    ← HTTP $statusCode for $url")
        if (statusCode != HttpStatusCode.OK.value) {
            val errorBody = try { response.bodyAsText() } catch (e: Exception) { "N/A" }
            throw RuntimeException("HTTP $statusCode for $url: $errorBody")
        }
        
        val body = response.bodyAsText()
        val bodyPreview = body.take(300).replace("\n", " ")
        println("    ← Body preview: $bodyPreview")
        
        // Parse JSON first, then cache only on success
        val parsed = try {
            Json { ignoreUnknownKeys = true }.decodeFromString(serializer, body)
        } catch (e: Exception) {
            // Log the first 200 chars of body for debugging
            val preview = body.take(200).replace("\n", " ")
            println("    [getFresh] JSON PARSE ERROR for url=$url, bodyPreview=$preview")
            throw RuntimeException("JSON parsing error for $url: ${e.message} | Body preview: $preview", e)
        }
        
        // Only cache successfully parsed responses
        cache.put(cacheKey, body)
        return parsed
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
        val lower = name.lowercase()
        val result = typeMap[lower]
        if (result == null) {
            println("⚠️ Unknown PokemonType: '$name' (lowercase: '$lower'), returning null")
        }
        return result
    }
    
    fun fromPokeApiUrl(url: String): PokemonType? {
        if (url.isBlank()) {
            println("⚠️ Empty URL passed to fromPokeApiUrl, returning null")
            return null
        }
        val name = url.substringAfterLast("/").removeSuffix("/")
        if (name.isBlank()) {
            println("⚠️ Extracted empty name from URL: '$url', returning null")
            return null
        }
        return fromPokeApiName(name)
    }
}

object GrowthRateMapper {
    private val map = mapOf(
        "fast" to GrowthRate.FAST,
        "medium-fast" to GrowthRate.MED_FAST,
        "medium" to GrowthRate.MED_FAST,  // Alias for medium-fast
        "medium-slow" to GrowthRate.MED_SLOW,
        "slow" to GrowthRate.SLOW,
        "erratic" to GrowthRate.ERRATIC,
        "fluctuating" to GrowthRate.FLUCT,
        "slow-then-very-fast" to GrowthRate.FLUCT,  // Gen 7+ growth rate
        "fast-then-very-slow" to GrowthRate.ERRATIC  // Gen 8+ growth rate
    )
    
    fun fromPokeApiName(name: String): GrowthRate {
        val lower = name.lowercase()
        return map[lower] ?: run {
            println("⚠️ Unknown GrowthRate: '$name' (lowercase: '$lower'), defaulting to MED_FAST")
            GrowthRate.MED_FAST
        }
    }
}

object EggGroupMapper {
    private val map = EggGroup.values().associateBy { it.n.lowercase().replace("_", "-") } + 
        mapOf(
            "no-eggs" to EggGroup.NO_EGGS,
            "ground" to EggGroup.FIELD,  // 'ground' maps to Field egg group
            "water1" to EggGroup.WATER1,
            "water2" to EggGroup.WATER2,
            "water3" to EggGroup.WATER3,
            "indeterminate" to EggGroup.AMORPHOUS,  // 'indeterminate' is same as Amorphous
            "plant" to EggGroup.GRASS,  // 'plant' is same as Grass
            "humanshape" to EggGroup.HUMAN  // 'humanshape' is same as Human-Like
        )
    
    fun fromPokeApiName(name: String): EggGroup {
        val lower = name.lowercase()
        return map[lower] ?: run {
            println("⚠️ Unknown EggGroup: '$name' (lowercase: '$lower'), defaulting to NONE")
            EggGroup.NONE
        }
    }
}

object GenderRatioMapper {
    fun fromPokeApiGenderRate(rate: Int): GenderRatio {
        return when (rate) {
            -1 -> GenderRatio.NONE
            0 -> GenderRatio.MALE
            255 -> GenderRatio.FEMALE
            31 -> GenderRatio.R1_7
            63 -> GenderRatio.R1_3
            127 -> GenderRatio.R1_1
            191 -> GenderRatio.R3_1
            223 -> GenderRatio.R7_1
            else -> GenderRatio.R1_1
        }
    }
}

object MoveCategoryMapper {
    fun fromPokeApiName(name: String): MoveCategory {
        return when (name.lowercase()) {
            "physical" -> MoveCategory.PHYSICAL
            "special" -> MoveCategory.SPECIAL
            "status" -> MoveCategory.STATUS
            else -> {
                println("⚠️ Unknown MoveCategory: '$name', defaulting to STATUS")
                MoveCategory.STATUS
            }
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
            else -> {
                println("⚠️ Unknown MoveTarget: '$name', defaulting to SELECTED_POKEMON_ME_FIRST")
                MoveTarget.SELECTED_POKEMON_ME_FIRST
            }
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
            else -> {
                println("⚠️ Unknown LearnMethod: '$name', defaulting to LEVEL_UP")
                LearnMethod.LEVEL_UP
            }
        }
    }
}

object EvolutionTriggerMapper {
    fun fromPokeApiName(name: String): EvolutionTrigger {
        val parsed = EvolutionTrigger.parse(name)
        if (parsed == EvolutionTrigger.OTHER && name != "other") {
            println("⚠️ Unknown EvolutionTrigger: '$name', parsed as OTHER")
        }
        return parsed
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
        val bstFactor = (baseStats.total / 100.0).coerceIn(0.5, 2.0)
        return (baseCost * bstFactor).toInt()
    }
    
    fun calculateTowerRange(types: List<PokemonType>, baseStats: BaseStats): Float {
        val speedFactor = (baseStats.speed / 100.0f).coerceIn(0.5f, 2.0f)
        val typeBonus = if (types.contains(PokemonType.FLYING) || types.contains(PokemonType.PSYCHIC) || types.contains(PokemonType.FAIRY)) 0.5f else 0f
        return (3.0f * speedFactor + typeBonus).coerceIn(2.0f, 6.0f)
    }
    
    fun calculateAttackSpeed(baseStats: BaseStats): Float {
        val speedFactor = (baseStats.speed / 100.0f).coerceIn(0.5f, 2.5f)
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
    
    // Track failed requests for reporting
    private val failedSpecies = mutableMapOf<Int, String>()
    private val failedPokemon = mutableMapOf<Int, String>()
    private val failedMoves = mutableMapOf<Int, String>()
    private val failedAbilities = mutableMapOf<Int, String>()
    private val failedEvolutionChains = mutableMapOf<Int, String>()
    
    suspend fun run() {
        println("=== Starting PokeAPI Sync (Gen 1-3) ===")
        
        outputDir.mkdirs()
        
        // Fetch reference data
        fetchTypes()
        fetchAbilities()
        
        // Fetch Pokemon species (Gen 1-3: IDs 1-386)
        fetchPokemonSpecies()
        
        // Fetch Pokemon details
        fetchPokemonDetails()
        
        // Fetch moves used by Gen 1-3 Pokemon
        fetchMoves()
        
        // Fetch evolution chains
        fetchEvolutionChains()
        
        // Report failures
        reportFailures()
        
        // Transform and output (only if we have sufficient data)
        if (allSpecies.size >= 380 && allPokemon.size >= 380) {
            transformAndOutput()
            println("=== Sync Complete ===")
        } else {
            println("=== Sync Incomplete - Insufficient Data ===")
            println("  Species: ${allSpecies.size}/386")
            println("  Pokemon: ${allPokemon.size}/386")
            println("  Run sync again to retry failed requests using cached responses.")
            throw RuntimeException("Insufficient data fetched: ${allSpecies.size} species, ${allPokemon.size} pokemon")
        }
    }
    
    private suspend fun fetchTypes() {
        println("Fetching types...")
        val typeList = client.getList("/type/")
        var fetched = 0
        for (typeRef in typeList) {
            if (allTypes.size >= 18) break
            try {
                println("  [TYPE] Fetching ${typeRef.name}...")
                val type = client.get(typeRef.url.removePrefix("https://pokeapi.co/api/v2"), PokeApiType.serializer())
                allTypes[type.id] = type
                fetched++
                println("  ✓ Fetched type ${type.name} (ID: ${type.id})")
            } catch (e: Exception) {
                val errorMsg = classifyError(e)
                println("  ✗ Failed to fetch type ${typeRef.name}: $errorMsg")
            }
        }
        println("Fetched ${allTypes.size} types")
    }
    
    private suspend fun fetchAbilities() {
        println("Fetching abilities...")
        var consecutiveFailures = 0
        val maxConsecutiveFailures = 50
        var id = 1
        while (consecutiveFailures < maxConsecutiveFailures) {
            try {
                println("  [ABILITY] Fetching ID $id...")
                val ability = client.get("/ability/$id/", PokeApiAbility.serializer())
                val genId = extractIdFromUrl(ability.generation.url) ?: 1
                if (genId <= 3 || ability.is_main_series) {
                    allAbilities[id] = ability
                }
                consecutiveFailures = 0
                println("  ✓ Fetched ability ${ability.name} (ID: $id)")
            } catch (e: Exception) {
                val errorMsg = classifyError(e)
                println("  ✗ Failed to fetch ability $id: $errorMsg")
                failedAbilities[id] = errorMsg
                consecutiveFailures++
                if (consecutiveFailures >= maxConsecutiveFailures) {
                    println("  Stopping after $maxConsecutiveFailures consecutive failures (last ID: ${id - 1})")
                    break
                }
            }
            if (id % 100 == 0) println("  Progress: checked $id abilities, fetched ${allAbilities.size}")
            id++
        }
        println("Fetched ${allAbilities.size} abilities (${failedAbilities.size} failed)")
    }
    
    private suspend fun fetchPokemonSpecies() {
        println("Fetching Pokemon species (Gen 1-3)...")
        for (id in 1..386) {
            try {
                println("  [SPECIES] Fetching ID $id...")
                val species = client.get("/pokemon-species/$id/", PokeApiPokemonSpecies.serializer())
                allSpecies[id] = species
                println("  ✓ Fetched species ${species.name} (ID: $id)")
            } catch (e: Exception) {
                val errorMsg = classifyError(e)
                println("  ✗ Failed to fetch species $id: $errorMsg")
                failedSpecies[id] = errorMsg
            }
            if (id % 50 == 0) println("  Progress: $id/386 species, ${allSpecies.size} fetched, ${failedSpecies.size} failed")
        }
        println("Fetched ${allSpecies.size} species (${failedSpecies.size} failed)")
    }
    
    private suspend fun fetchPokemonDetails() {
        println("Fetching Pokemon details...")
        for (id in 1..386) {
            try {
                println("  [POKEMON] Fetching ID $id...")
                val pokemon = client.get("/pokemon/$id/", PokeApiPokemon.serializer())
                allPokemon[id] = pokemon
                println("  ✓ Fetched pokemon ${pokemon.name} (ID: $id)")
            } catch (e: Exception) {
                val errorMsg = classifyError(e)
                println("  ✗ Failed to fetch pokemon $id: $errorMsg")
                failedPokemon[id] = errorMsg
            }
            if (id % 50 == 0) println("  Progress: $id/386 pokemon, ${allPokemon.size} fetched, ${failedPokemon.size} failed")
        }
        println("Fetched ${allPokemon.size} pokemon (${failedPokemon.size} failed)")
    }
    
    /**
     * Classify error type for better diagnostics
     */
    private fun classifyError(e: Exception): String {
        val msg = e.message ?: "Unknown error"
        val cause = e.cause?.message ?: ""
        val fullMsg = "$msg${if (cause.isNotBlank()) " | Cause: $cause" else ""}"
        
        return when {
            e is SocketTimeoutException || msg.contains("Socket timeout") || msg.contains("socket timeout") ->
                "TIMEOUT (socket): $fullMsg"
            e is ConnectException || msg.contains("Connection timeout") || msg.contains("connect timeout") ->
                "TIMEOUT (connect): $fullMsg"
            e is kotlinx.coroutines.TimeoutCancellationException || msg.contains("Request timeout") ->
                "TIMEOUT (request): $fullMsg"
            msg.startsWith("HTTP ") ->
                "HTTP_ERROR: $fullMsg"
            msg.contains("JSON parsing error") || msg.contains("JsonDecodingException") || msg.contains("SerializationException") ->
                "JSON_PARSE_ERROR: $fullMsg"
            msg.contains("Network error") ->
                "NETWORK_ERROR: $fullMsg"
            else ->
                "OTHER_ERROR: $fullMsg"
        }
    }
    
    private fun reportFailures() {
        val totalFailed = failedSpecies.size + failedPokemon.size + failedMoves.size + failedAbilities.size + failedEvolutionChains.size
        if (totalFailed > 0) {
            println("\n=== FAILURE SUMMARY ===")
            if (failedSpecies.isNotEmpty()) println("  Species (${failedSpecies.size}): ${failedSpecies.entries.sortedBy { it.key }.map { "${it.key}=${it.value.take(60)}" }.joinToString(", ")}")
            if (failedPokemon.isNotEmpty()) println("  Pokemon (${failedPokemon.size}): ${failedPokemon.entries.sortedBy { it.key }.map { "${it.key}=${it.value.take(60)}" }.joinToString(", ")}")
            if (failedMoves.isNotEmpty()) println("  Moves (${failedMoves.size}): ${failedMoves.entries.sortedBy { it.key }.map { "${it.key}=${it.value.take(60)}" }.joinToString(", ")}")
            if (failedAbilities.isNotEmpty()) println("  Abilities (${failedAbilities.size}): ${failedAbilities.entries.sortedBy { it.key }.map { "${it.key}=${it.value.take(60)}" }.joinToString(", ")}")
            if (failedEvolutionChains.isNotEmpty()) println("  Evolution Chains (${failedEvolutionChains.size}): ${failedEvolutionChains.entries.sortedBy { it.key }.map { "${it.key}=${it.value.take(60)}" }.joinToString(", ")}")
            println("=======================\n")
        }
    }
    
    private suspend fun fetchMoves() {
        println("Fetching moves...")
        val moveIds = mutableSetOf<Int>()
        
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
                println("  [MOVE] Fetching ID $moveId...")
                val move = client.get("/move/$moveId/", PokeApiMove.serializer())
                val genId = extractIdFromUrl(move.generation.url) ?: 1
                if (genId <= 3) {
                    allMoves[moveId] = move
                }
                fetched++
                println("  ✓ Fetched move ${move.name} (ID: $moveId)")
            } catch (e: Exception) {
                val errorMsg = classifyError(e)
                println("  ✗ Failed to fetch move $moveId: $errorMsg")
                failedMoves[moveId] = errorMsg
            }
            if (fetched % 100 == 0) println("  Progress: $fetched/${moveIds.size} moves fetched, ${failedMoves.size} failed")
        }
        println("Fetched ${allMoves.size} moves (Gen 1-3) (${failedMoves.size} failed)")
    }
    
    private suspend fun fetchEvolutionChains() {
        println("Fetching evolution chains...")
        val chainIds = mutableSetOf<Int>()
        
        for (species in allSpecies.values) {
            val chainId = extractIdFromUrl(species.evolution_chain.url)
            if (chainId != null) chainIds.add(chainId)
        }
        
        println("  Found ${chainIds.size} unique evolution chains")
        
        var fetched = 0
        for (chainId in chainIds.sorted()) {
            try {
                println("  [EVOLUTION_CHAIN] Fetching ID $chainId...")
                val chain = client.get("/evolution-chain/$chainId/", PokeApiEvolutionChain.serializer())
                allEvolutionChains[chainId] = chain
                fetched++
                println("  ✓ Fetched evolution chain $chainId")
            } catch (e: Exception) {
                val errorMsg = classifyError(e)
                println("  ✗ Failed to fetch evolution chain $chainId: $errorMsg")
                failedEvolutionChains[chainId] = errorMsg
            }
            if (fetched % 20 == 0) println("  Progress: $fetched/${chainIds.size} chains fetched, ${failedEvolutionChains.size} failed")
        }
        println("Fetched ${allEvolutionChains.size} evolution chains (${failedEvolutionChains.size} failed)")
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
        
        val category = categorizeAbility(api.name, description)
        val triggers = extractTriggers(api.name, description, category)
        val parameters = extractParameters(api.name, description)
        
        return Ability(
            id = api.id,
            name = api.name.replace("-", " ").split(" ").joinToString(" ") { it.replaceFirstChar { it.uppercase() } },
            description = description,
            shortDescription = shortDescription,
            isHidden = api.pokemon.any { it.is_hidden },
            gen = extractIdFromUrl(api.generation.url) ?: 1,
            category = category,
            triggers = triggers,
            params = parameters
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
            AbilityCategory.ON_WEATHER -> triggers += AbilityTrigger.ON_WAVE_START
            AbilityCategory.ON_FAINT -> triggers += AbilityTrigger.ON_KILL
            AbilityCategory.ON_STAT_CHANGE -> triggers += AbilityTrigger.ON_STAT_BOOST
            else -> {}
        }
        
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
        val category = MoveCategoryMapper.fromPokeApiName(api.damage_class.name ?: "")
        val target = MoveTargetMapper.fromPokeApiName(api.target.name ?: "")
        
        val flags = parseMoveFlags(api)
        val effects = parseMoveEffects(api, description, flags)
        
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
            gen = extractIdFromUrl(api.generation.url) ?: 1,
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
    
    private fun parseMoveEffects(api: PokeApiMove, description: String, flags: Set<MoveFlag>): List<MoveEffect> {
        val effects = mutableListOf<MoveEffect>()
        val lowerDesc = description.lowercase()
        val chance = (api.effect_chance ?: 100) / 100.0
        
        // Status effects
        if (lowerDesc.contains("burn")) effects += StatusEffect(chance, StatusCondition.BURN)
        if (lowerDesc.contains("paralyze")) effects += StatusEffect(chance, StatusCondition.PARALYSIS)
        if (lowerDesc.contains("poison") && !lowerDesc.contains("badly")) effects += StatusEffect(chance, StatusCondition.POISON)
        if (lowerDesc.contains("badly poison") || lowerDesc.contains("toxic")) effects += StatusEffect(chance, StatusCondition.BADLY_POISONED)
        if (lowerDesc.contains("freeze")) effects += StatusEffect(chance, StatusCondition.FREEZE)
        if (lowerDesc.contains("sleep")) effects += StatusEffect(chance, StatusCondition.SLEEP)
        if (lowerDesc.contains("flinch")) effects += Flinch(chance)
        if (lowerDesc.contains("confus")) effects += Confusion(chance)
        if (lowerDesc.contains("attract") || lowerDesc.contains("infatuate")) effects += Attraction(chance)
        
        // Stat changes from meta
        if (api.meta != null) {
            api.stat_changes.forEach { change ->
                val stat = mapStatName(change.stat.name ?: "")
                val target = if (change.change > 0) StatStageTarget.USER else StatStageTarget.TARGET
                effects += StatStageChange(chance, target, stat, change.change)
            }
        }
        
        // Multi-hit
        if (api.meta?.min_hits != null && api.meta?.max_hits != null) {
            effects += MultiHit(chance, api.meta.min_hits!!, api.meta.max_hits!!)
        }
        
        // Recoil/Drain
        if (api.meta?.drain != null && api.meta.drain!! > 0) {
            effects += Drain(chance, api.meta.drain!! / 100.0)
        }
        if (lowerDesc.contains("recoil") && api.meta?.drain == null) {
            val recoil = when {
                lowerDesc.contains("1/2") || lowerDesc.contains("half") -> 0.5
                lowerDesc.contains("1/3") || lowerDesc.contains("third") -> 0.33
                lowerDesc.contains("1/4") -> 0.25
                else -> 0.33
            }
            effects += Recoil(chance, recoil)
        }
        
        // Healing
        if (api.meta?.healing != null && api.meta.healing!! > 0) {
            effects += Heal(chance, api.meta.healing!! / 100.0)
        }
        
        // Crit
        if (flags.contains(MoveFlag.ALWAYS_CRIT)) {
            effects += CriticalHit(1.0, 2)
        } else if (flags.contains(MoveFlag.HIGH_CRIT) || lowerDesc.contains("high critical")) {
            effects += CriticalHit(chance, 1)
        }
        
        // Priority
        if (api.priority != 0) {
            effects += Priority(1.0, api.priority)
        }
        
        // OHKO
        if (flags.contains(MoveFlag.OHKO) || lowerDesc.contains("one-hit") || lowerDesc.contains("ohko")) {
            effects += Ohko(chance)
        }
        
        // Weather/Terrain
        if (lowerDesc.contains("rain")) effects += WeatherChange(chance, Weather.RAIN, 5)
        if (lowerDesc.contains("sun") || lowerDesc.contains("sunlight")) effects += WeatherChange(chance, Weather.HARSH_SUNLIGHT, 5)
        if (lowerDesc.contains("sandstorm")) effects += WeatherChange(chance, Weather.SANDSTORM, 5)
        if (lowerDesc.contains("hail") || lowerDesc.contains("snow")) effects += WeatherChange(chance, Weather.HAIL, 5)
        if (lowerDesc.contains("electric terrain")) effects += TerrainChange(chance, Terrain.ELECTRIC, 5)
        if (lowerDesc.contains("grassy terrain")) effects += TerrainChange(chance, Terrain.GRASSY, 5)
        if (lowerDesc.contains("misty terrain")) effects += TerrainChange(chance, Terrain.MISTY, 5)
        if (lowerDesc.contains("psychic terrain")) effects += TerrainChange(chance, Terrain.PSYCHIC, 5)
        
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
        
        return flags
    }
    
    private fun determineProjectileType(type: PokemonType, category: MoveCategory, flags: Set<MoveFlag>): DataProjectileType {
        if (category == MoveCategory.STATUS) return DataProjectileType.MELEE
        if (flags.contains(MoveFlag.SOUND)) return DataProjectileType.WAVE
        if (flags.contains(MoveFlag.PULSE)) return DataProjectileType.BALL
        if (flags.contains(MoveFlag.WIND)) return DataProjectileType.WAVE
        
        return when (type) {
            PokemonType.FIRE -> DataProjectileType.BALL
            PokemonType.WATER -> DataProjectileType.ARC
            PokemonType.ELECTRIC -> DataProjectileType.BEAM
            PokemonType.GRASS -> DataProjectileType.ARC
            PokemonType.ICE -> DataProjectileType.BULLET
            PokemonType.PSYCHIC -> DataProjectileType.BEAM
            PokemonType.DRAGON -> DataProjectileType.BEAM
            PokemonType.DARK -> DataProjectileType.BALL
            PokemonType.FAIRY -> DataProjectileType.BALL
            PokemonType.ROCK -> DataProjectileType.BULLET
            PokemonType.GROUND -> DataProjectileType.WAVE
            PokemonType.FLYING -> DataProjectileType.ARC
            PokemonType.POISON -> DataProjectileType.BALL
            PokemonType.BUG -> DataProjectileType.BULLET
            PokemonType.GHOST -> DataProjectileType.BALL
            PokemonType.STEEL -> DataProjectileType.BULLET
            PokemonType.FIGHTING -> DataProjectileType.MELEE
            else -> DataProjectileType.BASIC
        }
    }
    
    private fun determineProjectileColor(type: PokemonType): Int {
        return when (type) {
            PokemonType.NORMAL -> -5744520
            PokemonType.FIGHTING -> -4161496
            PokemonType.FLYING -> -5771280
            PokemonType.POISON -> -6283104
            PokemonType.GROUND -> -2000792
            PokemonType.ROCK -> -4710344
            PokemonType.BUG -> -5763040
            PokemonType.GHOST -> -9402216
            PokemonType.STEEL -> -4720432
            PokemonType.FIRE -> -1032144
            PokemonType.WATER -> -9971728
            PokemonType.GRASS -> -8890288
            PokemonType.ELECTRIC -> -121136
            PokemonType.PSYCHIC -> -626008
            PokemonType.ICE -> -655024
            PokemonType.DRAGON -> -9443080
            PokemonType.DARK -> -9402216
            PokemonType.FAIRY -> -1120852
        }
    }
    
    private fun calculateAiWeight(api: PokeApiMove, category: MoveCategory, effects: List<MoveEffect>): Double {
        var weight = 1.0
        
        weight += (api.power ?: 0) / 100.0
        weight += (api.accuracy ?: 100) / 200.0
        if (api.priority > 0) weight += 0.5
        
        for (effect in effects) {
            when (effect) {
                is StatusEffect -> weight += 0.3
                is StatStageChange -> weight += 0.2
                is Flinch -> weight += 0.2
                is Drain -> weight += 0.3
                is Heal -> weight += 0.4
                is CriticalHit -> weight += 0.2
                is Ohko -> weight += 0.5
                is WeatherChange -> weight += 0.3
                is TerrainChange -> weight += 0.3
                is Protect -> weight += 0.2
                else -> {}
            }
        }
        
        if (category == MoveCategory.STATUS) weight *= 0.7
        
        return weight.coerceIn(0.1, 5.0)
    }
    
    private fun determineAiRole(api: PokeApiMove, category: MoveCategory, effects: List<MoveEffect>, flags: Set<MoveFlag>): MoveAIRole {
        if (category == MoveCategory.STATUS) {
            val hasStatBoost = effects.any { it is StatStageChange && it.stages > 0 && it.target == StatStageTarget.USER }
            val hasStatDrop = effects.any { it is StatStageChange && it.stages < 0 && it.target == StatStageTarget.TARGET }
            val hasStatus = effects.any { it is StatusEffect }
            val hasHeal = effects.any { it is Heal }
            val hasProtect = effects.any { it is Protect }
            val hasWeather = effects.any { it is WeatherChange }
            val hasTerrain = effects.any { it is TerrainChange }
            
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
            flags.contains(MoveFlag.TARGET_ALL) -> MoveAIRole.DAMAGE
            (api.power ?: 0) >= 120 -> MoveAIRole.DAMAGE
            effects.any { it is StatusEffect } -> MoveAIRole.COVERAGE
            else -> MoveAIRole.DAMAGE
        }
    }
    
    private fun transformSpecies(
        species: PokeApiPokemonSpecies,
        pokemon: PokeApiPokemon,
        moveLookup: Map<Int, Move>
    ): PokemonSpecies {
        val types = pokemon.types.mapNotNull { it.type.name?.let { TypeMapper.fromPokeApiName(it) } }.distinct()
        if (types.isEmpty()) {
            println("⚠️ Pokemon ${pokemon.name} (ID: ${pokemon.id}) has no valid types, defaulting to NORMAL")
        }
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
                hidden = slot.is_hidden,
                slot = slot.slot
            )
        }
        
        // Evolution chain
        val chainId = extractIdFromUrl(species.evolution_chain.url) ?: 1
        val evolutionChain = allEvolutionChains[chainId]?.let { transformEvolutionChain(it, emptyMap()) } 
            ?: EvolutionChain(base = species.id, links = emptyList())
        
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
            evo = evolutionChain,
            learnset = learnset,
            height = pokemon.height / 10.0f,
            weight = pokemon.weight / 10.0f,
            baseExp = pokemon.base_experience,
            baseFriend = species.base_happiness,
            growth = GrowthRateMapper.fromPokeApiName(species.growth_rate.name ?: ""),
            eggs = species.egg_groups.map { EggGroupMapper.fromPokeApiName(it.name ?: "") }.distinct(),
            gender = GenderRatioMapper.fromPokeApiGenderRate(species.gender_rate),
            catchRate = species.capture_rate,
            hatch = species.hatch_counter,
            sprite = spriteKey,
            shiny = shinySpriteKey,
            rarity = rarity,
            cost = towerCost,
            range = towerRange,
            atkSpd = attackSpeed,
            projSpd = 10.0f,
            size = towerSize,
            role = preferredRole,
            unlock = unlockLevel,
            starter = isStarter(species.id),
            pseudo = isPseudoLegendary,
            leg = species.is_legendary,
            myth = species.is_mythical,
            ub = false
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
                if (genId > 3) continue
                
                val method = LearnMethodMapper.fromPokeApiName(detail.move_learn_method.name ?: "")
                val level = if (method == LearnMethod.LEVEL_UP) detail.level_learned_at else null
                
                entries += LearnsetEntry(
                    moveId = moveId,
                    method = method,
                    level = level,
                    tmNum = null,
                    egg = method == LearnMethod.EGG,
                    tutor = method == LearnMethod.TUTOR,
                    preEvo = method == LearnMethod.PRE_EVOLUTION
                )
            }
        }
        
        return Learnset(entries.distinctBy { it.moveId to it.method to it.level })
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
                    val trigger = EvolutionTriggerMapper.fromPokeApiName(detail.trigger.name ?: "")
                    val triggerValue: String? = detail.min_level?.toString() 
                        ?: detail.item?.name?.replace("-", "_")
                        ?: detail.held_item?.name?.replace("-", "_")
                        ?: detail.known_move?.name?.replace("-", "_")
                        ?: detail.known_move_type?.name
                        ?: detail.location?.name
                        ?: detail.party_species?.name
                        ?: detail.party_type?.name
                        ?: detail.trade_species?.name
                        ?: detail.time_of_day.ifBlank { null }
                    
                    links += EvolutionLink(
                        from = fromId,
                        to = toId,
                        trigger = trigger,
                        v = triggerValue,
                        minH = detail.min_happiness,
                        minB = detail.min_beauty,
                        minA = detail.min_affection,
                        reqMove = detail.known_move?.let { extractIdFromUrl(it.url) },
                        reqItem = detail.item?.let { extractIdFromUrl(it.url) } ?: detail.held_item?.let { extractIdFromUrl(it.url) },
                        reqGender = detail.gender,
                        time = detail.time_of_day.ifBlank { null },
                        loc = detail.location?.name,
                        held = detail.held_item?.let { extractIdFromUrl(it.url) },
                        knownMove = detail.known_move?.let { extractIdFromUrl(it.url) },
                        knownType = detail.known_move_type?.let { TypeMapper.fromPokeApiUrl(it.url) },
                        relPhys = detail.relative_physical_stats,
                        partySp = detail.party_species?.let { extractIdFromUrl(it.url) },
                        partyT = detail.party_type?.let { TypeMapper.fromPokeApiUrl(it.url) },
                        tradeSp = detail.trade_species?.let { extractIdFromUrl(it.url) }
                    )
                }
            }
            
            for (next in link.evolves_to) {
                processChain(next, toId)
            }
        }
        
        val baseId = extractIdFromUrl(chain.chain.species.url) ?: chain.id
        processChain(chain.chain, null)
        
        return EvolutionChain(base = baseId, links = links)
    }
    
    private fun generateTypeChart(): Map<String, Map<String, Double>> {
        val chart = mutableMapOf<String, MutableMap<String, Double>>()
        
        for (attacker in PokemonType.all) {
            val row = mutableMapOf<String, Double>()
            for (defender in PokemonType.all) {
                row[defender.displayName] = TypeChart.getEffectiveness(attacker, defender)
            }
            chart[attacker.displayName] = row
        }
        
        return chart.mapValues { it.value.toMap() }.toMap()
    }
    
    private inline fun <reified T> writeJson(filename: String, data: T) {
        val json = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
            encodeDefaults = false
        }
        val output = json.encodeToString(serializer<T>(), data)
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
                w = 20,
                h = 15,
                sp = listOf(GridPos(0, 7)),
                gp = listOf(GridPos(19, 7)),
                pn = (0..19).map { GridPos(it, 7) },
                bt = generateBuildableTiles(20, 15, listOf(GridPos(0, 7)), listOf(GridPos(19, 7)), (0..19).map { GridPos(it, 7) }),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 16, lvl = 3, cnt = 5, intv = 2.0f), // Pidgey
                        SpawnGroup(spId = 19, lvl = 3, cnt = 3, intv = 2.5f)  // Rattata
                    ))
                ),
                x = 0.1f, y = 0.5f,
                connections = listOf("level_2"),
                requires = emptyList(),
                stars = 0,
                rewardCurrency = 100,
                unlockTower = 25,
                description = "Your journey begins...",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_2",
                name = "Viridian Forest",
                w = 20,
                h = 15,
                sp = listOf(GridPos(0, 7), GridPos(10, 0)),
                gp = listOf(GridPos(19, 7)),
                pn = listOf(
                    GridPos(0, 7), GridPos(5, 7), GridPos(5, 3), GridPos(10, 3), GridPos(10, 11), GridPos(15, 11), GridPos(15, 7), GridPos(19, 7)
                ),
                bt = generateBuildableTiles(20, 15, listOf(GridPos(0, 7), GridPos(10, 0)), listOf(GridPos(19, 7)), 
                    listOf(GridPos(0, 7), GridPos(5, 7), GridPos(5, 3), GridPos(10, 3), GridPos(10, 11), GridPos(15, 11), GridPos(15, 7), GridPos(19, 7))),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 10, lvl = 4, cnt = 4, intv = 2.0f), // Caterpie
                        SpawnGroup(spId = 13, lvl = 4, cnt = 4, intv = 2.0f)  // Weedle
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 10, lvl = 5, cnt = 6, intv = 1.5f),
                        SpawnGroup(spId = 13, lvl = 5, cnt = 6, intv = 1.5f)
                    ))
                ),
                x = 0.2f, y = 0.3f,
                connections = listOf("level_3"),
                requires = listOf("level_1"),
                stars = 0,
                rewardCurrency = 150,
                unlockTower = 10,
                description = "Bug types ahead!",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_3",
                name = "Pewter Pass",
                w = 22,
                h = 14,
                sp = listOf(GridPos(0, 6)),
                gp = listOf(GridPos(21, 6)),
                pn = listOf(
                    GridPos(0, 6), GridPos(4, 6), GridPos(4, 2), GridPos(8, 2), GridPos(8, 10), GridPos(12, 10), GridPos(12, 6), GridPos(16, 6), GridPos(16, 2), GridPos(21, 2)
                ),
                bt = generateBuildableTiles(22, 14, listOf(GridPos(0, 6)), listOf(GridPos(21, 6)),
                    listOf(GridPos(0, 6), GridPos(4, 6), GridPos(4, 2), GridPos(8, 2), GridPos(8, 10), GridPos(12, 10), GridPos(12, 6), GridPos(16, 6), GridPos(16, 2), GridPos(21, 2))),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 74, lvl = 5, cnt = 5, intv = 2.0f), // Geodude
                        SpawnGroup(spId = 16, lvl = 5, cnt = 3, intv = 2.5f)  // Pidgey
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 95, lvl = 6, cnt = 4, intv = 2.0f), // Onix (mini-boss)
                        SpawnGroup(spId = 74, lvl = 6, cnt = 4, intv = 1.5f)
                    )),
                    Wave(3, listOf(
                        SpawnGroup(spId = 95, lvl = 8, cnt = 1, intv = 0f, boss = true) // Brock's Onix
                    ))
                ),
                x = 0.3f, y = 0.5f,
                connections = listOf("level_4"),
                requires = listOf("level_2"),
                stars = 0,
                rewardCurrency = 200,
                unlockTower = 16,
                description = "Rock solid defense needed.",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_4",
                name = "Mt. Moon",
                w = 24,
                h = 16,
                sp = listOf(GridPos(0, 8), GridPos(12, 0)),
                gp = listOf(GridPos(23, 8)),
                pn = listOf(
                    GridPos(0, 8), GridPos(6, 8), GridPos(6, 4), GridPos(12, 4), GridPos(12, 12), GridPos(18, 12), GridPos(18, 8), GridPos(23, 8)
                ),
                bt = generateBuildableTiles(24, 16, listOf(GridPos(0, 8), GridPos(12, 0)), listOf(GridPos(23, 8)),
                    listOf(GridPos(0, 8), GridPos(6, 8), GridPos(6, 4), GridPos(12, 4), GridPos(12, 12), GridPos(18, 12), GridPos(18, 8), GridPos(23, 8))),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 35, lvl = 6, cnt = 5, intv = 2.0f), // Clefairy
                        SpawnGroup(spId = 41, lvl = 6, cnt = 5, intv = 2.0f), // Zubat
                        SpawnGroup(spId = 46, lvl = 6, cnt = 4, intv = 2.5f)  // Paras
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 35, lvl = 7, cnt = 6, intv = 1.5f),
                        SpawnGroup(spId = 41, lvl = 7, cnt = 6, intv = 1.5f)
                    )),
                    Wave(3, listOf(
                        SpawnGroup(spId = 42, lvl = 8, cnt = 4, intv = 2.0f) // Golbat
                    ))
                ),
                x = 0.4f, y = 0.3f,
                connections = listOf("level_5"),
                requires = listOf("level_3"),
                stars = 0,
                rewardCurrency = 250,
                unlockTower = 35,
                description = "Flying and Fairy types.",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_5",
                name = "Cerulean Cape",
                w = 20,
                h = 15,
                sp = listOf(GridPos(0, 7)),
                gp = listOf(GridPos(19, 7)),
                pn = (0..19).map { GridPos(it, 7) },
                bt = generateBuildableTiles(20, 15, listOf(GridPos(0, 7)), listOf(GridPos(19, 7)), (0..19).map { GridPos(it, 7) }),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 54, lvl = 7, cnt = 6, intv = 1.5f), // Psyduck
                        SpawnGroup(spId = 60, lvl = 7, cnt = 5, intv = 2.0f), // Poliwag
                        SpawnGroup(spId = 63, lvl = 7, cnt = 4, intv = 2.5f)  // Abra
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 54, lvl = 8, cnt = 7, intv = 1.5f),
                        SpawnGroup(spId = 60, lvl = 8, cnt = 6, intv = 1.5f)
                    )),
                    Wave(3, listOf(
                        SpawnGroup(spId = 121, lvl = 10, cnt = 1, intv = 0f, boss = true) // Misty's Starmie
                    ))
                ),
                x = 0.5f, y = 0.5f,
                connections = listOf("level_6"),
                requires = listOf("level_4"),
                stars = 0,
                rewardCurrency = 300,
                unlockTower = 54,
                description = "Water waves incoming.",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_6",
                name = "Vermilion Docks",
                w = 22,
                h = 14,
                sp = listOf(GridPos(0, 6), GridPos(11, 13)),
                gp = listOf(GridPos(21, 6)),
                pn = listOf(
                    GridPos(0, 6), GridPos(5, 6), GridPos(5, 10), GridPos(11, 10), GridPos(11, 6), GridPos(16, 6), GridPos(16, 10), GridPos(21, 10)
                ),
                bt = generateBuildableTiles(22, 14, listOf(GridPos(0, 6), GridPos(11, 13)), listOf(GridPos(21, 6)),
                    listOf(GridPos(0, 6), GridPos(5, 6), GridPos(5, 10), GridPos(11, 10), GridPos(11, 6), GridPos(16, 6), GridPos(16, 10), GridPos(21, 10))),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 25, lvl = 8, cnt = 5, intv = 2.0f), // Pikachu
                        SpawnGroup(spId = 81, lvl = 8, cnt = 4, intv = 2.0f), // Magnemite
                        SpawnGroup(spId = 100, lvl = 8, cnt = 4, intv = 2.5f) // Voltorb
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 26, lvl = 9, cnt = 4, intv = 2.0f), // Raichu
                        SpawnGroup(spId = 82, lvl = 9, cnt = 3, intv = 2.0f)  // Magneton
                    )),
                    Wave(3, listOf(
                        SpawnGroup(spId = 26, lvl = 12, cnt = 1, intv = 0f, boss = true) // Lt. Surge's Raichu
                    ))
                ),
                x = 0.6f, y = 0.4f,
                connections = listOf("level_7"),
                requires = listOf("level_5"),
                stars = 0,
                rewardCurrency = 350,
                unlockTower = 25,
                description = "Electric shocks!",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_7",
                name = "Lavender Tower",
                w = 18,
                h = 16,
                sp = listOf(GridPos(0, 8)),
                gp = listOf(GridPos(17, 8)),
                pn = listOf(
                    GridPos(0, 8), GridPos(4, 8), GridPos(4, 4), GridPos(8, 4), GridPos(8, 12), GridPos(12, 12), GridPos(12, 8), GridPos(17, 8)
                ),
                bt = generateBuildableTiles(18, 16, listOf(GridPos(0, 8)), listOf(GridPos(17, 8)),
                    listOf(GridPos(0, 8), GridPos(4, 8), GridPos(4, 4), GridPos(8, 4), GridPos(8, 12), GridPos(12, 12), GridPos(12, 8), GridPos(17, 8))),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 92, lvl = 9, cnt = 6, intv = 1.5f), // Gastly
                        SpawnGroup(spId = 93, lvl = 9, cnt = 4, intv = 2.0f), // Haunter
                        SpawnGroup(spId = 104, lvl = 9, cnt = 4, intv = 2.0f) // Cubone
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 92, lvl = 10, cnt = 7, intv = 1.5f),
                        SpawnGroup(spId = 93, lvl = 10, cnt = 5, intv = 1.5f)
                    )),
                    Wave(3, listOf(
                        SpawnGroup(spId = 94, lvl = 11, cnt = 3, intv = 2.0f) // Gengar
                    ))
                ),
                x = 0.7f, y = 0.5f,
                connections = listOf("level_8"),
                requires = listOf("level_6"),
                stars = 0,
                rewardCurrency = 400,
                unlockTower = 92,
                description = "Ghostly encounters.",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_8",
                name = "Celadon Gardens",
                w = 24,
                h = 14,
                sp = listOf(GridPos(0, 6), GridPos(0, 13)),
                gp = listOf(GridPos(23, 6), GridPos(23, 13)),
                pn = listOf(
                    GridPos(0, 6), GridPos(6, 6), GridPos(6, 13), GridPos(12, 13), GridPos(12, 6), GridPos(18, 6), GridPos(18, 13), GridPos(23, 13)
                ),
                bt = generateBuildableTiles(24, 14, listOf(GridPos(0, 6), GridPos(0, 13)), listOf(GridPos(23, 6), GridPos(23, 13)),
                    listOf(GridPos(0, 6), GridPos(6, 6), GridPos(6, 13), GridPos(12, 13), GridPos(12, 6), GridPos(18, 6), GridPos(18, 13), GridPos(23, 13))),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 43, lvl = 10, cnt = 5, intv = 2.0f), // Oddish
                        SpawnGroup(spId = 69, lvl = 10, cnt = 5, intv = 2.0f), // Bellsprout
                        SpawnGroup(spId = 70, lvl = 10, cnt = 4, intv = 2.5f)  // Weepinbell
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 43, lvl = 11, cnt = 6, intv = 1.5f),
                        SpawnGroup(spId = 69, lvl = 11, cnt = 6, intv = 1.5f)
                    )),
                    Wave(3, listOf(
                        SpawnGroup(spId = 71, lvl = 13, cnt = 1, intv = 0f, boss = true) // Erika's Victreebel
                    ))
                ),
                x = 0.8f, y = 0.3f,
                connections = listOf("level_9"),
                requires = listOf("level_7"),
                stars = 0,
                rewardCurrency = 450,
                unlockTower = 43,
                description = "Grass maze.",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_9",
                name = "Fuchsia Safari",
                w = 20,
                h = 15,
                sp = listOf(GridPos(0, 7)),
                gp = listOf(GridPos(19, 7)),
                pn = (0..19).map { GridPos(it, 7) },
                bt = generateBuildableTiles(20, 15, listOf(GridPos(0, 7)), listOf(GridPos(19, 7)), (0..19).map { GridPos(it, 7) }),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 29, lvl = 11, cnt = 6, intv = 1.5f), // Nidoran♀
                        SpawnGroup(spId = 32, lvl = 11, cnt = 6, intv = 1.5f), // Nidoran♂
                        SpawnGroup(spId = 31, lvl = 11, cnt = 4, intv = 2.0f)  // Nidorina
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 31, lvl = 12, cnt = 6, intv = 1.5f),
                        SpawnGroup(spId = 34, lvl = 12, cnt = 5, intv = 2.0f)  // Nidoking
                    )),
                    Wave(3, listOf(
                        SpawnGroup(spId = 34, lvl = 14, cnt = 1, intv = 0f, boss = true) // Koga's Nidoking
                    ))
                ),
                x = 0.9f, y = 0.5f,
                connections = listOf("level_10"),
                requires = listOf("level_8"),
                stars = 0,
                rewardCurrency = 500,
                unlockTower = 29,
                description = "Poison and Ground.",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_10",
                name = "Saffron City",
                w = 22,
                h = 14,
                sp = listOf(GridPos(0, 6), GridPos(11, 0)),
                gp = listOf(GridPos(21, 6)),
                pn = listOf(
                    GridPos(0, 6), GridPos(5, 6), GridPos(5, 10), GridPos(11, 10), GridPos(11, 6), GridPos(16, 6), GridPos(16, 10), GridPos(21, 10)
                ),
                bt = generateBuildableTiles(22, 14, listOf(GridPos(0, 6), GridPos(11, 0)), listOf(GridPos(21, 6)),
                    listOf(GridPos(0, 6), GridPos(5, 6), GridPos(5, 10), GridPos(11, 10), GridPos(11, 6), GridPos(16, 6), GridPos(16, 10), GridPos(21, 10))),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 63, lvl = 12, cnt = 5, intv = 2.0f), // Abra
                        SpawnGroup(spId = 64, lvl = 12, cnt = 4, intv = 2.0f), // Kadabra
                        SpawnGroup(spId = 122, lvl = 12, cnt = 4, intv = 2.0f) // Mr. Mime
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 64, lvl = 13, cnt = 6, intv = 1.5f),
                        SpawnGroup(spId = 65, lvl = 13, cnt = 4, intv = 2.0f)  // Alakazam
                    )),
                    Wave(3, listOf(
                        SpawnGroup(spId = 65, lvl = 15, cnt = 1, intv = 0f, boss = true) // Sabrina's Alakazam
                    ))
                ),
                x = 0.8f, y = 0.7f,
                connections = listOf("level_11"),
                requires = listOf("level_9"),
                stars = 0,
                rewardCurrency = 550,
                unlockTower = 63,
                description = "Psychic split paths.",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_11",
                name = "Cinnabar Lab",
                w = 24,
                h = 16,
                sp = listOf(GridPos(0, 8)),
                gp = listOf(GridPos(23, 8)),
                pn = listOf(
                    GridPos(0, 8), GridPos(6, 8), GridPos(6, 4), GridPos(12, 4), GridPos(12, 12), GridPos(18, 12), GridPos(18, 8), GridPos(23, 8)
                ),
                bt = generateBuildableTiles(24, 16, listOf(GridPos(0, 8)), listOf(GridPos(23, 8)),
                    listOf(GridPos(0, 8), GridPos(6, 8), GridPos(6, 4), GridPos(12, 4), GridPos(12, 12), GridPos(18, 12), GridPos(18, 8), GridPos(23, 8))),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 37, lvl = 13, cnt = 5, intv = 2.0f), // Vulpix
                        SpawnGroup(spId = 58, lvl = 13, cnt = 5, intv = 2.0f), // Growlithe
                        SpawnGroup(spId = 59, lvl = 13, cnt = 4, intv = 2.5f)  // Arcanine
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 37, lvl = 14, cnt = 6, intv = 1.5f),
                        SpawnGroup(spId = 58, lvl = 14, cnt = 6, intv = 1.5f)
                    )),
                    Wave(3, listOf(
                        SpawnGroup(spId = 59, lvl = 16, cnt = 1, intv = 0f, boss = true) // Blaine's Arcanine
                    ))
                ),
                x = 0.7f, y = 0.7f,
                connections = listOf("level_12"),
                requires = listOf("level_10"),
                stars = 0,
                rewardCurrency = 600,
                unlockTower = 37,
                description = "Fire and revival.",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_12",
                name = "Viridian Gym",
                w = 22,
                h = 14,
                sp = listOf(GridPos(0, 6)),
                gp = listOf(GridPos(21, 6)),
                pn = listOf(
                    GridPos(0, 6), GridPos(4, 6), GridPos(4, 2), GridPos(8, 2), GridPos(8, 10), GridPos(12, 10), GridPos(12, 6), GridPos(16, 6), GridPos(16, 2), GridPos(21, 2)
                ),
                bt = generateBuildableTiles(22, 14, listOf(GridPos(0, 6)), listOf(GridPos(21, 6)),
                    listOf(GridPos(0, 6), GridPos(4, 6), GridPos(4, 2), GridPos(8, 2), GridPos(8, 10), GridPos(12, 10), GridPos(12, 6), GridPos(16, 6), GridPos(16, 2), GridPos(21, 2))),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 27, lvl = 14, cnt = 5, intv = 2.0f), // Sandshrew
                        SpawnGroup(spId = 28, lvl = 14, cnt = 5, intv = 2.0f), // Sandslash
                        SpawnGroup(spId = 111, lvl = 14, cnt = 4, intv = 2.0f) // Rhyhorn
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 28, lvl = 15, cnt = 6, intv = 1.5f),
                        SpawnGroup(spId = 111, lvl = 15, cnt = 5, intv = 1.5f)
                    )),
                    Wave(3, listOf(
                        SpawnGroup(spId = 112, lvl = 17, cnt = 1, intv = 0f, boss = true) // Giovanni's Rhydon
                    ))
                ),
                x = 0.6f, y = 0.7f,
                connections = listOf("level_13"),
                requires = listOf("level_11"),
                stars = 0,
                rewardCurrency = 650,
                unlockTower = 111,
                description = "Ground shake.",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_13",
                name = "Elite Path",
                w = 24,
                h = 16,
                sp = listOf(GridPos(0, 8)),
                gp = listOf(GridPos(23, 8)),
                pn = (0..23).map { GridPos(it, 8) },
                bt = generateBuildableTiles(24, 16, listOf(GridPos(0, 8)), listOf(GridPos(23, 8)), (0..23).map { GridPos(it, 8) }),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 131, lvl = 15, cnt = 4, intv = 2.5f), // Lapras
                        SpawnGroup(spId = 132, lvl = 15, cnt = 4, intv = 2.5f), // Ditto
                        SpawnGroup(spId = 144, lvl = 15, cnt = 3, intv = 3.0f)  // Articuno
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 145, lvl = 16, cnt = 3, intv = 3.0f), // Zapdos
                        SpawnGroup(spId = 146, lvl = 16, cnt = 3, intv = 3.0f)  // Moltres
                    )),
                    Wave(3, listOf(
                        SpawnGroup(spId = 131, lvl = 18, cnt = 1, intv = 0f, boss = true) // Lorelei's Lapras
                    ))
                ),
                x = 0.5f, y = 0.7f,
                connections = listOf("level_14"),
                requires = listOf("level_12"),
                stars = 0,
                rewardCurrency = 700,
                unlockTower = 131,
                description = "All types challenge.",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_14",
                name = "Champion Road",
                w = 24,
                h = 16,
                sp = listOf(GridPos(0, 8), GridPos(12, 0), GridPos(12, 15)),
                gp = listOf(GridPos(23, 8)),
                pn = listOf(
                    GridPos(0, 8), GridPos(6, 8), GridPos(6, 4), GridPos(12, 4), GridPos(12, 12), GridPos(18, 12), GridPos(18, 8), GridPos(23, 8)
                ),
                bt = generateBuildableTiles(24, 16, listOf(GridPos(0, 8), GridPos(12, 0), GridPos(12, 15)), listOf(GridPos(23, 8)),
                    listOf(GridPos(0, 8), GridPos(6, 8), GridPos(6, 4), GridPos(12, 4), GridPos(12, 12), GridPos(18, 12), GridPos(18, 8), GridPos(23, 8))),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 56, lvl = 16, cnt = 5, intv = 2.0f), // Mankey
                        SpawnGroup(spId = 68, lvl = 16, cnt = 5, intv = 2.0f), // Machop
                        SpawnGroup(spId = 106, lvl = 16, cnt = 4, intv = 2.5f) // Hitmonlee
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 57, lvl = 17, cnt = 4, intv = 2.0f), // Primeape
                        SpawnGroup(spId = 68, lvl = 17, cnt = 5, intv = 1.5f)
                    )),
                    Wave(3, listOf(
                        SpawnGroup(spId = 106, lvl = 19, cnt = 1, intv = 0f, boss = true), // Bruno's Hitmonlee
                        SpawnGroup(spId = 107, lvl = 19, cnt = 1, intv = 5.0f, boss = true)  // Bruno's Hitmonchan
                    ))
                ),
                x = 0.4f, y = 0.7f,
                connections = listOf("level_15"),
                requires = listOf("level_13"),
                stars = 0,
                rewardCurrency = 800,
                unlockTower = 106,
                description = "Three mini-bosses.",
                startCurrency = 500,
                startLives = 20
            ),
            MapData(
                id = "level_15",
                name = "Hall of Fame",
                w = 24,
                h = 16,
                sp = listOf(GridPos(0, 8)),
                gp = listOf(GridPos(23, 8)),
                pn = (0..23).map { GridPos(it, 8) },
                bt = generateBuildableTiles(24, 16, listOf(GridPos(0, 8)), listOf(GridPos(23, 8)), (0..23).map { GridPos(it, 8) }),
                waves = listOf(
                    Wave(1, listOf(
                        SpawnGroup(spId = 150, lvl = 18, cnt = 3, intv = 3.0f), // Mewtwo
                        SpawnGroup(spId = 151, lvl = 18, cnt = 3, intv = 3.0f), // Mew
                        SpawnGroup(spId = 146, lvl = 18, cnt = 2, intv = 4.0f)  // Moltres
                    )),
                    Wave(2, listOf(
                        SpawnGroup(spId = 144, lvl = 19, cnt = 2, intv = 4.0f), // Articuno
                        SpawnGroup(spId = 145, lvl = 19, cnt = 2, intv = 4.0f)  // Zapdos
                    )),
                    Wave(3, listOf(
                        SpawnGroup(spId = 150, lvl = 22, cnt = 1, intv = 0f, boss = true) // Champion's Mewtwo
                    ))
                ),
                x = 0.3f, y = 0.5f,
                connections = emptyList(),
                requires = listOf("level_14"),
                stars = 0,
                rewardCurrency = 1000,
                unlockTower = 150,
                description = "Final showdown!",
                startCurrency = 500,
                startLives = 20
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

@OptIn(ExperimentalCoroutinesApi::class)
fun main(args: Array<String>) = runBlocking {
    val cacheDir = File("cache/pokeapi")
    val outputDir = File("../app/src/main/assets/data")
    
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