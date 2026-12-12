package com.pokemontd.data.pokemon

import kotlinx.serialization.Serializable

enum class Rarity(val color: Int, val displayName: String, val baseDropRate: Double) {
    COMMON(0xFF9E9E9E, "Common", 0.5),
    UNCOMMON(0xFF4CAF50, "Uncommon", 0.25),
    RARE(0xFF2196F3, "Rare", 0.15),
    EPIC(0xFF9C27B0, "Epic", 0.07),
    LEGENDARY(0xFFFF9800, "Legendary", 0.02),
    MYTHICAL(0xFFF44336, "Mythical", 0.01);

    companion object { fun fromWeight(weight: Int): Rarity = when { weight >= 600 -> LEGENDARY; weight >= 500 -> EPIC; weight >= 400 -> RARE; weight >= 300 -> UNCOMMON; else -> COMMON } }
}

enum class EvolutionTrigger(val description: String) {
    LEVEL_UP("Reach level {value}"), USE_ITEM("Use {item}"), TRADE("Trade"), FRIENDSHIP("High friendship ({value}+)"),
    FRIENDSHIP_DAY("High friendship, daytime"), FRIENDSHIP_NIGHT("High friendship, nighttime"),
    LEVEL_UP_ITEM("Level up holding {item}"), LEVEL_UP_MOVE("Level up knowing {move}"),
    LEVEL_UP_LOCATION("Level up at {location}"), LEVEL_UP_TIME_DAY("Level up during day"),
    LEVEL_UP_TIME_NIGHT("Level up during night"), BEAUTY("Beauty {value}+"),
    AFFECTION("High affection ({value}+)"), OTHER("Special condition"), NONE("Cannot evolve");
    companion object { fun parse(raw: String): EvolutionTrigger = when (raw.lowercase()) { "level up" -> LEVEL_UP; "use item" -> USE_ITEM; "trade" -> TRADE; "friendship" -> FRIENDSHIP; "friendship day" -> FRIENDSHIP_DAY; "friendship night" -> FRIENDSHIP_NIGHT; "level up item" -> LEVEL_UP_ITEM; "level up move" -> LEVEL_UP_MOVE; "level up location" -> LEVEL_UP_LOCATION; "level up time day" -> LEVEL_UP_TIME_DAY; "level up time night" -> LEVEL_UP_TIME_NIGHT; "beauty" -> BEAUTY; "affection" -> AFFECTION; "other" -> OTHER; "none" -> NONE; else -> OTHER } }
}

@Serializable
data class EvolutionLink(
    val fromSpeciesId: Int, val toSpeciesId: Int, val trigger: EvolutionTrigger,
    val triggerValue: String? = null, val minHappiness: Int? = null, val minBeauty: Int? = null,
    val minAffection: Int? = null, val requiredMoveId: Int? = null, val requiredItemId: Int? = null,
    val requiredGender: Int? = null, val timeOfDay: String? = null, val locationName: String? = null,
    val heldItemId: Int? = null, val knownMoveId: Int? = null, val knownMoveType: PokemonType? = null,
    val relativePhysicalStats: Int? = null, val partySpeciesId: Int? = null, val partyType: PokemonType? = null,
    val tradeSpeciesId: Int? = null
)

@Serializable
data class EvolutionChain(val baseSpeciesId: Int, val links: List<EvolutionLink>) {
    fun getEvolutionsFrom(speciesId: Int): List<EvolutionLink> = links.filter { it.fromSpeciesId == speciesId }
    fun getPreEvolution(speciesId: Int): EvolutionLink? = links.find { it.toSpeciesId == speciesId }
    fun isFinalEvolution(speciesId: Int): Boolean = !links.any { it.fromSpeciesId == speciesId }
    fun isBaseEvolution(speciesId: Int): Boolean = !links.any { it.toSpeciesId == speciesId }
    fun getAllSpeciesIds(): Set<Int> = (links.map { it.toSpeciesId } + baseSpeciesId).toSet()
}

@Serializable
data class AbilitySlot(val ability: Ability, val isHidden: Boolean = false, val slot: Int = 0)

@Serializable
data class PokemonSpecies(
    val id: Int, val name: String, val types: List<PokemonType>, val baseStats: BaseStats,
    val abilities: List<AbilitySlot>, val evolutionChain: EvolutionChain, val learnset: Learnset,
    val height: Float, val weight: Float, val baseExperience: Int, val baseFriendship: Int,
    val growthRate: GrowthRate, val eggGroups: List<EggGroup>, val genderRatio: GenderRatio,
    val catchRate: Int, val hatchCycles: Int, val spriteAtlasKey: String,
    val shinySpriteAtlasKey: String? = null, val rarity: Rarity = Rarity.COMMON,
    val towerCost: Int = 100, val towerRange: Float = 3.0f, val attackSpeed: Float = 1.0f,
    val projectileSpeed: Float = 10.0f, val towerSize: TowerSize = TowerSize.MEDIUM,
    val preferredRole: TowerRole = TowerRole.DAMAGE, val unlockLevel: Int = 1,
    val isStarter: Boolean = false, val isPseudoLegendary: Boolean = false,
    val isLegendary: Boolean = false, val isMythical: Boolean = false,
    val isUltraBeast: Boolean = false, val forms: List<FormInfo> = emptyList()
)

enum class GrowthRate(val name: String) {
    FAST("Fast"), MEDIUM_FAST("Medium Fast"), MEDIUM_SLOW("Medium Slow"), SLOW("Slow"),
    ERRATIC("Erratic"), FLUCTUATING("Fluctuating");
    fun experienceForLevel(level: Int): Long = when (this) {
        FAST -> (4 * level * level * level / 5).toLong()
        MEDIUM_FAST -> (level * level * level).toLong()
        MEDIUM_SLOW -> (6 * level * level * level / 5 - 15 * level * level + 100 * level - 140).toLong().coerceAtLeast(0)
        SLOW -> (5 * level * level * level / 4).toLong()
        ERRATIC -> when { level < 50 -> (level * level * level * (100 - level) / 50).toLong(); level < 68 -> (level * level * level * (150 - level) / 100).toLong(); level < 98 -> (level * level * level * (1911 - 10 * level) / 3 / 500).toLong(); else -> (level * level * level * (160 - level) / 100).toLong() }
        FLUCTUATING -> when { level < 15 -> (level * level * level * (level + 1) / 3 / 50).toLong(); level < 36 -> (level * level * level * (level + 14) / 50).toLong(); else -> (level * level * level * (level / 2 + 32) / 50).toLong() }
    }
}

enum class EggGroup(val name: String) {
    MONSTER("Monster"), WATER_1("Water 1"), BUG("Bug"), FLYING("Flying"), FIELD("Field"),
    FAIRY("Fairy"), GRASS("Grass"), HUMAN_LIKE("Human-Like"), WATER_3("Water 3"),
    MINERAL("Mineral"), AMORPHOUS("Amorphous"), WATER_2("Water 2"), DITTO("Ditto"),
    DRAGON("Dragon"), NO_EGGS("No Eggs");
    companion object { fun fromName(name: String): EggGroup = values().find { it.name.lowercase() == name.lowercase() } ?: NO_EGGS }
}

enum class GenderRatio(val name: String, val femalePercent: Double) {
    GENDERLESS("Genderless", 0.0), MALE_ONLY("Male Only", 0.0), FEMALE_ONLY("Female Only", 100.0),
    RATIO_1_7("1:7", 12.5), RATIO_1_3("1:3", 25.0), RATIO_1_1("1:1", 50.0),
    RATIO_3_1("3:1", 75.0), RATIO_7_1("7:1", 87.5);
    companion object { fun fromRatio(femalePercent: Int): GenderRatio = when (femalePercent) { -1 -> GENDERLESS; 0 -> MALE_ONLY; 255 -> FEMALE_ONLY; 31 -> RATIO_1_7; 63 -> RATIO_1_3; 127 -> RATIO_1_1; 191 -> RATIO_3_1; 223 -> RATIO_7_1; else -> RATIO_1_1 } }
}

enum class TowerSize(val gridSize: Int, val footprint: String) { SMALL(1, "1x1"), MEDIUM(1, "1x1"), LARGE(2, "2x2"), HUGE(3, "3x3"); val pixelSize: Int get() = gridSize * 64 }

enum class TowerRole(val description: String, val color: Int) {
    DAMAGE("High DPS", 0xFFF44336), TANK("High HP/Def", 0xFF2196F3),
    SUPPORT("Buffs/heals", 0xFF4CAF50), CONTROL("Status/slow", 0xFF9C27B0),
    SNIPER("Long range", 0xFFFF9800), SPLASH("AoE damage", 0xFF00BCD4), HYBRID("Mixed", 0xFF795548)
}

@Serializable
data class FormInfo(
    val formName: String, val spriteAtlasKey: String, val shinySpriteAtlasKey: String? = null,
    val types: List<PokemonType>? = null, val baseStats: BaseStats? = null,
    val abilities: List<AbilitySlot>? = null, val isBattleOnly: Boolean = false,
    val requiredItemId: Int? = null, val requiredMoveId: Int? = null
)

@Serializable
data class GenderDifference(val maleSpriteAtlasKey: String, val femaleSpriteAtlasKey: String)

@Serializable
data class TowerInstance(
    val id: String, val species: PokemonSpecies, val formIndex: Int = 0, val level: Int = 1,
    val ivs: IVs = IVs.ZERO, val evs: EVs = EVs.ZERO, val nature: Nature = Nature.HARDY,
    val ability: Ability = Abilities.NO_ABILITY, val abilitySlot: Int = 0,
    val moves: List<MoveSlot> = emptyList(), val experience: Long = 0, val friendship: Int = 0,
    val isShiny: Boolean = false, val nickname: String? = null, val heldItem: HeldItem? = null,
    val totalDamageDealt: Long = 0, val totalKills: Int = 0, val wavesSurvived: Int = 0,
    val placementTime: Long = System.currentTimeMillis()
) {
    val calculatedStats: CalculatedStats get() = StatCalculator.calculateStats(baseStats = species.baseStats, ivs = ivs, evs = evs, level = level, nature = nature)
    val maxHP: Int get() = calculatedStats[Stat.HP]
    val attack: Int get() = calculatedStats[Stat.ATTACK]
    val specialAttack: Int get() = calculatedStats[Stat.SPECIAL_ATTACK]
    val defense: Int get() = calculatedStats[Stat.DEFENSE]
    val specialDefense: Int get() = calculatedStats[Stat.SPECIAL_DEFENSE]
    val speed: Int get() = calculatedStats[Stat.SPEED]
    val effectiveAttackSpeed: Float get() = species.attackSpeed * (speed / 100f).coerceIn(0.5f, 3.0f)
    val effectiveRange: Float get() = species.towerRange
    val currentTypes: List<PokemonType> get() = species.types
    val currentAbilities: List<AbilitySlot> get() = species.abilities
    fun canEvolve(): Boolean = species.evolutionChain.getEvolutionsFrom(species.id).isNotEmpty()
    fun getPossibleEvolutions(): List<EvolutionLink> = species.evolutionChain.getEvolutionsFrom(species.id)
    val displayName: String get() = nickname ?: species.name
    val spriteKey: String get() = if (isShiny) species.shinySpriteAtlasKey ?: species.spriteAtlasKey else species.spriteAtlasKey
}

@Serializable
data class HeldItem(
    val id: Int, val name: String, val description: String, val effect: ItemEffect,
    val parameters: Map<String, Double> = emptyMap(), val isConsumable: Boolean = false, val spriteKey: String = "item_unknown"
)

enum class ItemEffect { STAT_BOOST, TYPE_BOOST, STATUS_IMMUNITY, HEALING, PP_RESTORE, CRIT_BOOST, SPEED_BOOST, EVOLUTION, BERRY, OTHER }

object ExperienceCurve {
    fun getExpForLevel(growthRate: GrowthRate, level: Int): Long = growthRate.experienceForLevel(level)
    fun getLevelForExp(growthRate: GrowthRate, exp: Long): Int { var low = 1; var high = 100; while (low <= high) { val mid = (low + high) / 2; val midExp = growthRate.experienceForLevel(mid); if (midExp <= exp) low = mid + 1 else high = mid - 1 }; return high.coerceAtMost(100) }
    fun getExpToNextLevel(growthRate: GrowthRate, currentLevel: Int): Long = growthRate.experienceForLevel(currentLevel + 1) - growthRate.experienceForLevel(currentLevel)
}