package com.pokemontd.domain.battle

import com.pokemontd.data.pokemon.*
import kotlinx.serialization.Serializable

@Serializable
data class EnemyInstance(
    val sp: PokemonSpecies,
    val lvl: Int,
    val ivs: IVs,
    val evs: EVs,
    val nat: Nature,
    val abil: Ability,
    val ct: List<PokemonType>,
    val hp: Int,
    val maxHp: Int,
    val df: Int,
    val sd: Int,
    val item: HeldItem? = null
)