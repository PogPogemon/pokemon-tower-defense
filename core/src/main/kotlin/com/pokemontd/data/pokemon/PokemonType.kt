package com.pokemontd.data.pokemon

import kotlinx.serialization.Serializable

@Serializable
enum class PokemonType(val id: Int, val displayName: String, val iconName: String) {
    NORMAL(1, "Normal", "type_normal"),
    FIGHTING(2, "Fighting", "type_fighting"),
    FLYING(3, "Flying", "type_flying"),
    POISON(4, "Poison", "type_poison"),
    GROUND(5, "Ground", "type_ground"),
    ROCK(6, "Rock", "type_rock"),
    BUG(7, "Bug", "type_bug"),
    GHOST(8, "Ghost", "type_ghost"),
    STEEL(9, "Steel", "type_steel"),
    FIRE(10, "Fire", "type_fire"),
    WATER(11, "Water", "type_water"),
    GRASS(12, "Grass", "type_grass"),
    ELECTRIC(13, "Electric", "type_electric"),
    PSYCHIC(14, "Psychic", "type_psychic"),
    ICE(15, "Ice", "type_ice"),
    DRAGON(16, "Dragon", "type_dragon"),
    DARK(17, "Dark", "type_dark"),
    FAIRY(18, "Fairy", "type_fairy");

    companion object {
        private val byId = values().associateBy { it.id }
        private val byName = values().associateBy { it.displayName.lowercase() }
        fun fromId(id: Int): PokemonType? = byId[id]
        fun fromName(name: String): PokemonType? = byName[name.lowercase()]
        val all: List<PokemonType> = values().toList()
    }
}

enum class MoveCategory { PHYSICAL, SPECIAL, STATUS }
enum class MoveTarget { SELECTED_POKEMON_ME_FIRST, ALL_OTHER_POKEMON, ALL_POKEMON, USER, USER_OR_ALLY, RANDOM_OPPONENT, ALL_ALLIES, ALLY }
enum class Effectiveness(val multiplier: Double) {
    IMMUNE(0.0), NOT_VERY_EFFECTIVE_4X(0.25), NOT_VERY_EFFECTIVE_2X(0.5), NEUTRAL(1.0), SUPER_EFFECTIVE_2X(2.0), SUPER_EFFECTIVE_4X(4.0);
    companion object { fun fromMultiplier(m: Double): Effectiveness = when { m == 0.0 -> IMMUNE; m == 0.25 -> NOT_VERY_EFFECTIVE_4X; m == 0.5 -> NOT_VERY_EFFECTIVE_2X; m == 1.0 -> NEUTRAL; m == 2.0 -> SUPER_EFFECTIVE_2X; m == 4.0 -> SUPER_EFFECTIVE_4X; else -> throw IllegalArgumentException("Unknown: $m") } }
}