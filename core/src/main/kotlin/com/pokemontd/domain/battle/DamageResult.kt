package com.pokemontd.domain.battle

import com.pokemontd.data.pokemon.*
import kotlinx.serialization.Serializable

@Serializable
data class DamageResult(
    val dmg: Int,
    val eff: Effectiveness,
    val crit: Boolean,
    val bd: DamageBreakdown
) {
    val se: Boolean get() = eff.multiplier > 1.0
    val nve: Boolean get() = eff.multiplier < 1.0 && eff.multiplier > 0.0
    val imm: Boolean get() = eff.multiplier == 0.0
}