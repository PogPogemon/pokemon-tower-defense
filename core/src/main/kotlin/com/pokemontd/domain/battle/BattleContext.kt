package com.pokemontd.domain.battle

import com.pokemontd.data.pokemon.*
import kotlinx.serialization.Serializable

@Serializable
data class BattleContext(
    val weather: Weather = Weather.NONE,
    val terrainState: Terrain = Terrain.NONE,
    val attackStages: Map<Stat, Int> = emptyMap(),
    val defenseStages: Map<Stat, Int> = emptyMap(),
    val critChance: Int = 0,
    val aerial: Boolean = false,
    val multiTarget: Boolean = false,
    val randomize: Boolean = true
) {
    companion object {
        val DEF = BattleContext()
    }
}