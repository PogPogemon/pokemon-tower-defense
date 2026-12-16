package com.pokemontd.data.pokemon

import com.pokemontd.domain.battle.StatCalculator
import kotlinx.serialization.Serializable

enum class Rarity(val color: Int, val displayName: String, val drop: Double) {
    COMMON(-657930, "Common", 0.5), UNCOMMON(-11777040, "Uncommon", 0.25),
    RARE(-14494165, "Rare", 0.15), EPIC(-6485840, "Epic", 0.07),
    LEGENDARY(-54016, "Legendary", 0.02), MYTHICAL(-1236906, "Mythical", 0.01);
    companion object { fun fromW(w: Int) = when { w>=600->LEGENDARY; w>=500->EPIC; w>=400->RARE; w>=300->UNCOMMON; else->COMMON } }
}

enum class EvolutionTrigger(val desc: String) {
    LEVEL_UP("Level {v}"), USE_ITEM("Use {item}"), TRADE("Trade"), FRIENDSHIP("Friendship {v}+"),
    FRIENDSHIP_DAY("Friendship day"), FRIENDSHIP_NIGHT("Friendship night"),
    LEVEL_UP_ITEM("Level up with {item}"), LEVEL_UP_MOVE("Level up with {move}"),
    LEVEL_UP_LOCATION("Level up at {loc}"), LEVEL_UP_TIME_DAY("Level up day"),
    LEVEL_UP_TIME_NIGHT("Level up night"), BEAUTY("Beauty {v}+"),
    AFFECTION("Affection {v}+"), USE_MOVE("Use {move}"), STRONG_STYLE_MOVE("Strong style {move}"), AGILE_STYLE_MOVE("Agile style {move}"),
    THREE_CRITICAL_HITS("Three critical hits"), SHED("Shed"),
    OTHER("Special"), NONE("None");
    companion object { fun parse(s: String) = when(s.lowercase().replace("-", " ")){"level up"->LEVEL_UP; "use item"->USE_ITEM; "trade"->TRADE; "friendship"->FRIENDSHIP; "friendship day"->FRIENDSHIP_DAY; "friendship night"->FRIENDSHIP_NIGHT; "level up item"->LEVEL_UP_ITEM; "level up move"->LEVEL_UP_MOVE; "level up location"->LEVEL_UP_LOCATION; "level up time day"->LEVEL_UP_TIME_DAY; "level up time night"->LEVEL_UP_TIME_NIGHT; "beauty"->BEAUTY; "affection"->AFFECTION; "use move"->USE_MOVE; "strong style move"->STRONG_STYLE_MOVE; "agile style move"->AGILE_STYLE_MOVE; "three critical hits"->THREE_CRITICAL_HITS; "shed"->SHED; "other"->OTHER; "none"->NONE; else->OTHER} }
}

@Serializable data class EvolutionLink(
    val from: Int, val to: Int, val trigger: EvolutionTrigger,
    val v: String? = null, val minH: Int? = null, val minB: Int? = null, val minA: Int? = null,
    val reqMove: Int? = null, val reqItem: Int? = null, val reqGender: Int? = null,
    val time: String? = null, val loc: String? = null, val held: Int? = null,
    val knownMove: Int? = null, val knownType: PokemonType? = null, val relPhys: Int? = null,
    val partySp: Int? = null, val partyT: PokemonType? = null, val tradeSp: Int? = null
)

@Serializable data class EvolutionChain(val base: Int, val links: List<EvolutionLink>) {
    fun from(s: Int) = links.filter { it.from == s }
    fun pre(s: Int) = links.find { it.to == s }
    fun isFinal(s: Int) = !links.any { it.from == s }
    fun isBase(s: Int) = !links.any { it.to == s }
    fun all(): Set<Int> = (links.map { it.to } + base).toSet()
}

@Serializable data class AbilitySlot(val ability: Ability, val hidden: Boolean = false, val slot: Int = 0)

@Serializable data class PokemonSpecies(
    val id: Int, val name: String, val types: List<PokemonType>, val baseStats: BaseStats,
    val abilities: List<AbilitySlot>, val evo: EvolutionChain, val learnset: Learnset,
    val height: Float, val weight: Float, val baseExp: Int, val baseFriend: Int,
    val growth: GrowthRate, val eggs: List<EggGroup>, val gender: GenderRatio,
    val catchRate: Int, val hatch: Int, val sprite: String, val shiny: String? = null,
    val rarity: Rarity = Rarity.COMMON, val cost: Int = 100, val range: Float = 3f,
    val atkSpd: Float = 1f, val projSpd: Float = 10f, val size: TowerSize = TowerSize.MEDIUM,
    val role: TowerRole = TowerRole.DAMAGE, val unlock: Int = 1,
    val starter: Boolean = false, val pseudo: Boolean = false, val leg: Boolean = false,
    val myth: Boolean = false, val ub: Boolean = false
)

enum class GrowthRate(val n: String) {
    FAST("Fast"), MED_FAST("Med Fast"), MED_SLOW("Med Slow"), SLOW("Slow"),
    ERRATIC("Erratic"), FLUCT("Fluctuating");
    fun exp(l: Int): Long = when(this) {
        FAST -> (4 * l * l * l / 5).toLong()
        MED_FAST -> (l * l * l).toLong()
        MED_SLOW -> (6 * l * l * l / 5 - 15 * l * l + 100 * l - 140).toLong().coerceAtLeast(0)
        SLOW -> (5 * l * l * l / 4).toLong()
        ERRATIC -> when { l < 50 -> (l * l * l * (100 - l) / 50).toLong(); l < 68 -> (l * l * l * (150 - l) / 100).toLong(); l < 98 -> (l * l * l * (1911 - 10 * l) / 3 / 500).toLong(); else -> (l * l * l * (160 - l) / 100).toLong() }
        FLUCT -> when { l < 15 -> (l * l * l * (l + 1) / 3 / 50).toLong(); l < 36 -> (l * l * l * (l + 14) / 50).toLong(); else -> (l * l * l * (l / 2 + 32) / 50).toLong() }
    }
}

enum class EggGroup(val n: String) {
    MONSTER("Monster"), WATER1("Water 1"), BUG("Bug"), FLYING("Flying"), FIELD("Field"),
    FAIRY("Fairy"), GRASS("Grass"), HUMAN("Human-Like"), WATER3("Water 3"),
    MINERAL("Mineral"), AMORPHOUS("Amorphous"), WATER2("Water 2"), DITTO("Ditto"),
    DRAGON("Dragon"), NO_EGGS("No Eggs"), NONE("No Eggs");
    companion object { fun parse(s: String) = values().find { it.n.lowercase() == s.lowercase() } ?: NONE }
}

enum class GenderRatio(val n: String, val f: Double) {
    NONE("Genderless", 0.0), MALE("Male", 0.0), FEMALE("Female", 100.0),
    R1_7("1:7", 12.5), R1_3("1:3", 25.0), R1_1("1:1", 50.0), R3_1("3:1", 75.0), R7_1("7:1", 87.5);
    companion object { fun parse(p: Int) = when(p) { -1 -> NONE; 0 -> MALE; 255 -> FEMALE; 31 -> R1_7; 63 -> R1_3; 127 -> R1_1; 191 -> R3_1; 223 -> R7_1; else -> R1_1 } }
}

enum class TowerSize(val g: Int, val f: String) { SMALL(1,"1x1"), MEDIUM(1,"1x1"), LARGE(2,"2x2"), HUGE(3,"3x3"); val px: Int get() = g * 64 }
enum class TowerRole(val d: String, val c: Int) { DAMAGE("DPS",-883722), TANK("Tank",-14677309), SUPPORT("Support",-11829840), CONTROL("Control",-6522448), SNIPER("Sniper",-655360), SPLASH("AoE",-16744364), HYBRID("Hybrid",-8884664) }



@Serializable data class TowerInstance(
    val id: String, val sp: PokemonSpecies, val fi: Int = 0, val lvl: Int = 1,
    val ivs: IVs = IVs.ZERO, val evs: EVs = EVs.ZERO, val nat: Nature = Nature.HARDY,
    val abil: Ability = Abilities.NO_ABILITY, val aslot: Int = 0,
    val moves: List<MoveSlot> = emptyList(), val exp: Long = 0, val fr: Int = 0,
    val shiny: Boolean = false, val nick: String? = null, val item: HeldItem? = null,
    val dmg: Long = 0, val kills: Int = 0, val ws: Int = 0, val pt: Long = System.currentTimeMillis()
) {
    // Cached stats - computed once when accessed
    private var _calc: CalculatedStats? = null
    val calc: CalculatedStats get() = _calc ?: StatCalculator.calc(sp.baseStats, ivs, evs, lvl, nat).also { _calc = it }
    
    val hp: Int get() = calc[Stat.HP]; val atk: Int get() = calc[Stat.ATTACK]; val spa: Int get() = calc[Stat.SPECIAL_ATTACK]; val def: Int get() = calc[Stat.DEFENSE]; val spd: Int get() = calc[Stat.SPECIAL_DEFENSE]; val spe: Int get() = calc[Stat.SPEED]
    val atkSpd: Float get() = sp.atkSpd * (spe / 100f).coerceIn(0.5f, 3f); val rng: Float get() = sp.range
    val cTypes: List<PokemonType> get() = sp.types; val cAbils: List<AbilitySlot> get() = sp.abilities
    fun canEvo() = sp.evo.from(sp.id).isNotEmpty(); fun evos() = sp.evo.from(sp.id)
    val dn: String get() = nick ?: sp.name; val sk: String get() = if (shiny) sp.shiny ?: sp.sprite else sp.sprite
    fun hasBurn(): Boolean = false
    
    // Clear cache when level/ivs/evs/nat/abil change
    fun withChanges(
        id: String = this.id, sp: PokemonSpecies = this.sp, fi: Int = this.fi, lvl: Int = this.lvl,
        ivs: IVs = this.ivs, evs: EVs = this.evs, nat: Nature = this.nat,
        abil: Ability = this.abil, aslot: Int = this.aslot,
        moves: List<MoveSlot> = this.moves, exp: Long = this.exp, fr: Int = this.fr,
        shiny: Boolean = this.shiny, nick: String? = this.nick, item: HeldItem? = this.item,
        dmg: Long = this.dmg, kills: Int = this.kills, ws: Int = this.ws, pt: Long = this.pt
    ): TowerInstance = TowerInstance(id, sp, fi, lvl, ivs, evs, nat, abil, aslot, moves, exp, fr, shiny, nick, item, dmg, kills, ws, pt)
}

@Serializable data class HeldItem(val id: Int, val n: String, val d: String, val eff: ItemEffect, val p: Map<String,Double> = emptyMap(), val cons: Boolean = false, val sk: String = "item_unk")
enum class ItemEffect { STAT, TYPE, STATUS_IMM, HEAL, PP, CRIT, SPEED, EVO, BERRY, OTHER }

object ExpCurve { fun forLvl(g: GrowthRate, l: Int): Long = g.exp(l); fun lvlFor(g: GrowthRate, e: Long): Int { var lo=1; var hi=100; while(lo<=hi){val m=(lo+hi)/2; if(g.exp(m)<=e) lo=m+1 else hi=m-1}; return hi.coerceAtMost(100) }; fun toNext(g: GrowthRate, l: Int): Long = g.exp(l+1)-g.exp(l) }