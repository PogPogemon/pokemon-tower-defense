package com.pokemontd.domain.battle

import com.pokemontd.data.pokemon.*
import com.pokemontd.data.pokemon.Abilities
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

object DamageCalculator {
    private const val RAND_MIN = 0.85
    private const val CRIT_MULT = 1.5
    private const val STAB = 1.5
    private const val ADAPT_STAB = 2.0
    private const val BURN_PENALTY = 0.5

    fun calc(a: TowerInstance, d: EnemyInstance, m: Move, ctx: BattleContext = BattleContext()): DamageResult {
        if (m.category == MoveCategory.STATUS || m.power == null) return DamageResult(0, Effectiveness.NEUTRAL, false, DamageBreakdown(m.name))
        val pwr = m.power!!
        val lvl = a.lvl
        val (atk, def) = stats(a, d, m, ctx)
        
        // Prevent division by zero - minimum defense of 1
        val safeDef = max(1, def)
        var dmg = base(lvl, m.power!!, atk, safeDef)
        val bd = DamageBreakdown(m.name, dmg)

        val tm = if (ctx.multiTarget) 0.75 else 1.0
        dmg = floor(dmg * tm).toInt()
        bd.tm = tm
        
        val wm = weather(m, ctx.weather)
        dmg = floor(dmg * wm).toInt()
        bd.wm = wm
        
        val (crit, cm) = critical(a, d, m, ctx)
        dmg = floor(dmg * cm).toInt()
        bd.crit = crit
        bd.cm = cm
        
        // Honor randomize flag
        val rm = if (ctx.randomize) (0.85 + 0.15 * Math.random()) else 1.0
        dmg = floor(dmg * rm).toInt()
        bd.rm = rm
        
        val sm = stab(a, m)
        dmg = floor(dmg * sm).toInt()
        bd.sm = sm
        
        val te = TypeChart.getEffectiveness(m.type, d.ct)
        dmg = floor(dmg * te).toInt()
        bd.te = Effectiveness.fromMultiplier(te)
        bd.tm2 = te
        
        val bm = burn(a, m)
        dmg = floor(dmg * bm).toInt()
        bd.bm = bm
        
        val om = other(a, d, m, ctx)
        dmg = floor(dmg * om).toInt()
        bd.om = om

        // Immune matchups deal 0 damage, others deal at least 1
        if (bd.te == Effectiveness.IMMUNE) {
            dmg = 0
        } else {
            dmg = max(1, dmg)
        }
        return DamageResult(dmg, bd.te, crit, bd)
    }

    private fun base(l: Int, p: Int, a: Int, d: Int): Int {
        var dmg = (2 * l / 5.0 + 2).toInt()
        // Prevent division by zero
        val safeD = max(1, d)
        dmg = floor(dmg * p * a / safeD.toDouble()).toInt()
        dmg = floor(dmg / 50.0).toInt()
        return dmg + 2
    }

    private fun stats(a: TowerInstance, d: EnemyInstance, m: Move, c: BattleContext): Pair<Int, Int> {
        val phy = m.category == MoveCategory.PHYSICAL
        var atk = if (phy) a.atk else a.spa
        var def = if (phy) d.df else d.sd
        val attackStage = c.attackStages.getOrDefault(if (phy) Stat.ATTACK else Stat.SPECIAL_ATTACK, 0)
        val defenseStage = c.defenseStages.getOrDefault(if (phy) Stat.DEFENSE else Stat.SPECIAL_DEFENSE, 0)
        return Pair(stage(atk, attackStage), stage(def, defenseStage))
    }

    private fun stage(b: Int, s: Int): Int {
        val s2 = s.coerceIn(-6, 6)
        val (n, d) = when (s2) {
            -6 -> 2 to 8; -5 -> 2 to 7; -4 -> 2 to 6; -3 -> 2 to 5; -2 -> 2 to 4; -1 -> 2 to 3
            0 -> 2 to 2; 1 -> 3 to 2; 2 -> 4 to 2; 3 -> 5 to 2; 4 -> 6 to 2; 5 -> 7 to 2; 6 -> 8 to 2
            else -> 2 to 2
        }
        return floor(b * n / d.toDouble()).toInt()
    }

    private fun weather(m: Move, w: Weather): Double = when {
        w == Weather.RAIN -> when { m.type == PokemonType.WATER -> 1.5; m.type == PokemonType.FIRE -> 0.5; else -> 1.0 }
        w == Weather.HARSH_SUNLIGHT -> when { m.type == PokemonType.FIRE -> 1.5; m.type == PokemonType.WATER -> 0.5; else -> 1.0 }
        else -> 1.0
    }

    private fun critical(a: TowerInstance, d: EnemyInstance, m: Move, c: BattleContext): Pair<Boolean, Double> {
        // Shell Armor and Battle Armor prevent crits (including ALWAYS_CRIT moves)
        if (d.abil.id in setOf(Abilities.BATTLE_ARMOR.id, Abilities.SHELL_ARMOR.id)) return false to 1.0
        if (MoveFlag.ALWAYS_CRIT in m.flags) return true to 1.5
        var cs = 0
        cs += if (MoveFlag.HIGH_CRIT in m.flags) 1 else 0
        cs += c.critChance
        if (a.abil.id == Abilities.SUPER_LUCK.id) cs += 1 // Super Luck
        if (a.item?.id == 232) cs += 1 // Scope Lens
        if (a.item?.id == 233) cs += 1 // Razor Claw
        val cr = when (cs) {
            0 -> 1.0 / 24.0; 1 -> 1.0 / 8.0; 2 -> 1.0 / 2.0; else -> 1.0
        }
        // Honor randomize flag - if false, don't crit randomly
        val crit = if (c.randomize) Math.random() < cr else false
        return crit to if (crit) 1.5 else 1.0
    }

    private fun stab(a: TowerInstance, m: Move): Double {
        if (!a.cTypes.contains(m.type)) return 1.0
        if (a.abil.id == Abilities.ADAPTABILITY.id) return 2.0 // Adaptability
        return 1.5
    }

    private fun burn(a: TowerInstance, m: Move): Double = if (m.category != MoveCategory.PHYSICAL) 1.0 else if (a.hasBurn()) if (a.abil.id == Abilities.GUTS.id) 1.0 else 0.5 else 1.0

    private fun other(a: TowerInstance, d: EnemyInstance, m: Move, c: BattleContext): Double {
        var mod = 1.0
        when (a.abil.id) {
            Abilities.TINTED_LENS.id -> { val e = TypeChart.getEffectiveness(m.type, d.ct); if (e < 1.0 && e > 0.0) mod *= 2.0 } // Tinted Lens
            Abilities.SHEER_FORCE.id -> { if (m.effects.isNotEmpty()) mod *= 1.3 } // Sheer Force
            Abilities.AERILATE.id -> { if (c.aerial) mod *= 1.3 } // Aerilate
            Abilities.TOUGH_CLAWS.id -> { if (m.isContact) mod *= 1.3 } // Tough Claws
            Abilities.IRON_FIST.id -> { if (m.isPunch) mod *= 1.2 } // Iron Fist
            Abilities.STRONG_JAW.id -> { if (m.isBite) mod *= 1.5 } // Strong Jaw
            Abilities.MEGA_LAUNCHER.id -> { if (m.isPulse) mod *= 1.5 } // Mega Launcher
            Abilities.STEELY_SPIRIT.id -> { if (m.type == PokemonType.STEEL) mod *= 1.5 } // Steely Spirit
            Abilities.TRANSISTOR.id -> { if (m.type == PokemonType.ELECTRIC) mod *= 1.5 } // Transistor
            Abilities.DRAGONS_MAW.id -> { if (m.type == PokemonType.DRAGON) mod *= 1.5 } // Dragon's Maw
        }
        a.item?.let { item ->
            when (item.eff) {
                ItemEffect.TYPE -> if (item.p["bt"]?.toInt() == m.type.id) mod *= 1.2
                ItemEffect.STAT -> if (item.p["mul"] != null) mod *= item.p["mul"]!!
                else -> {}
            }
        }
        when (d.abil.id) {
            Abilities.FILTER.id, Abilities.SOLID_ROCK.id, Abilities.PRISM_ARMOR.id -> { val e = TypeChart.getEffectiveness(m.type, d.ct); if (e > 1.0) mod *= 0.75 } // Filter/Solid Rock/Prism Armor
            Abilities.MULTISCALE.id -> { if (d.hp == d.maxHp) mod *= 0.5 } // Multiscale
            Abilities.SHADOW_SHIELD.id -> { if (d.hp == d.maxHp) mod *= 0.5 } // Shadow Shield
            Abilities.FLUFFY.id -> { if (m.isContact) mod *= 0.5; if (m.type == PokemonType.FIRE) mod *= 2.0 } // Fluffy
            Abilities.PUNK_ROCK.id -> { if (m.isSound) mod *= 0.5 } // Punk Rock
            Abilities.ICE_SCALES.id -> { if (m.category == MoveCategory.SPECIAL) mod *= 0.5 } // Ice Scales
            Abilities.THICK_FAT.id -> { if (m.type in setOf(PokemonType.FIRE, PokemonType.ICE)) mod *= 0.5 } // Thick Fat
            Abilities.HEATPROOF.id -> { if (m.type == PokemonType.FIRE) mod *= 0.5 } // Heatproof
            Abilities.DRY_SKIN.id -> { if (m.type == PokemonType.FIRE) mod *= 1.25 } // Dry Skin
        }
        d.item?.let { it ->
            if (it.eff == ItemEffect.TYPE && it.p["rse"] == 1.0) {
                val bt = it.p["bt"]?.toInt()
                if (bt == m.type.id && TypeChart.getEffectiveness(m.type, d.ct) > 1.0) mod *= 0.5
            }
        }
        return mod
    }

    fun est(a: TowerInstance, d: EnemyInstance, m: Move, c: BattleContext = BattleContext()): Int = calc(a, d, m, c.copy(randomize = false)).dmg
    fun range(a: TowerInstance, d: EnemyInstance, m: Move, c: BattleContext = BattleContext()): IntRange {
        val r = calc(a, d, m, c.copy(randomize = false))
        return (r.dmg * 0.85).toInt().coerceAtLeast(1) .. r.dmg.coerceAtLeast(1)
    }
}