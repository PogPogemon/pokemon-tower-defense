package com.pokemontd.domain.battle

import com.pokemontd.data.pokemon.*
import kotlinx.serialization.Serializable

@Serializable
data class DamageBreakdown(
    val mn: String,
    val bd: Int = 0,
    var tm: Double = 1.0,
    var wm: Double = 1.0,
    var crit: Boolean = false,
    var cm: Double = 1.0,
    var rm: Double = 1.0,
    var sm: Double = 1.0,
    var te: Effectiveness = Effectiveness.NEUTRAL,
    var tm2: Double = 1.0,
    var bm: Double = 1.0,
    var om: Double = 1.0
) {
    val fin: Int
        get() = calculateFinal()

    private fun calculateFinal(): Int {
        var result: Double = bd.toDouble()
        result = (result * tm).toInt().toDouble()
        result = (result * wm).toInt().toDouble()
        result = (result * cm).toInt().toDouble()
        result = (result * rm).toInt().toDouble()
        result = (result * sm).toInt().toDouble()
        result = (result * tm2).toInt().toDouble()
        result = (result * bm).toInt().toDouble()
        result = (result * om).toInt().toDouble()
        return result.toInt()
    }
}