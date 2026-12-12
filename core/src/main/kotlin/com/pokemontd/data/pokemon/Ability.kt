package com.pokemontd.data.pokemon

import kotlinx.serialization.Serializable

@Serializable
data class Ability(
    val id: Int,
    val name: String,
    val description: String,
    val shortDescription: String,
    val isHidden: Boolean = false,
    val generationIntroduced: Int = 1,
    val category: AbilityCategory = AbilityCategory.PASSIVE,
    val triggers: Set<AbilityTrigger> = emptySet(),
    val parameters: Map<String, Double> = emptyMap()
)

enum class AbilityCategory { PASSIVE, ON_HIT, ON_DAMAGED, ON_STATUS, ON_WEATHER, ON_TERRAIN, ON_STAT_CHANGE, ON_FAINT, ON_SWITCH, CONDITIONAL }
enum class AbilityTrigger { ON_ATTACK, ON_HIT, ON_DAMAGE_TAKEN, ON_KILL, ON_WAVE_START, ON_WAVE_END, ON_LOW_HP, ON_STATUS_INFLICTED, ON_STAT_BOOST, ON_STAT_DROP, ON_CRITICAL_HIT, ON_SUPER_EFFECTIVE, ON_NOT_VERY_EFFECTIVE }

object Abilities {
    val NO_ABILITY = Ability(0, "None", "No ability.", "No ability.")
    val INTIMIDATE = Ability(22, "Intimidate", "Lowers the Attack of all adjacent opponents by 1 stage on entry.", "Lowers foes' Attack on entry.", category = AbilityCategory.ON_SWITCH, triggers = setOf(AbilityTrigger.ON_WAVE_START), parameters = mapOf("stages" to -1.0, "target" to 1.0, "stat" to 1.0))
    val HUGE_POWER = Ability(37, "Huge Power", "Doubles the Pokemon's Attack stat.", "Doubles Attack.", category = AbilityCategory.PASSIVE, parameters = mapOf("attack_multiplier" to 2.0))
    val PURE_POWER = Ability(74, "Pure Power", "Doubles the Pokemon's Attack stat.", "Doubles Attack.", category = AbilityCategory.PASSIVE, parameters = mapOf("attack_multiplier" to 2.0))
    val LEVITATE = Ability(26, "Levitate", "Gives immunity to Ground-type moves.", "Ground immunity.", category = AbilityCategory.PASSIVE, parameters = mapOf("immune_type" to 5.0))
    val WONDER_GUARD = Ability(25, "Wonder Guard", "Only super-effective moves can damage this Pokemon.", "Only super-effective hits.", category = AbilityCategory.CONDITIONAL, parameters = mapOf("only_super_effective" to 1.0))
    val FLASH_FIRE = Ability(18, "Flash Fire", "Powers up Fire-type moves by 50% when hit by a Fire-type move. Fire immunity.", "Absorbs Fire, boosts Fire moves.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), parameters = mapOf("absorb_type" to 10.0, "boost_multiplier" to 1.5))
    val WATER_ABSORB = Ability(11, "Water Absorb", "Restores 1/4 max HP when hit by a Water-type move.", "Heals from Water moves.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), parameters = mapOf("absorb_type" to 11.0, "heal_fraction" to 0.25))
    val VOLT_ABSORB = Ability(10, "Volt Absorb", "Restores 1/4 max HP when hit by an Electric-type move.", "Heals from Electric moves.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), parameters = mapOf("absorb_type" to 13.0, "heal_fraction" to 0.25))
    val MOTOR_DRIVE = Ability(78, "Motor Drive", "Raises Speed by 1 stage when hit by an Electric-type move.", "Electric raises Speed.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), parameters = mapOf("absorb_type" to 13.0, "speed_stages" to 1.0))
    val LIGHTNING_ROD = Ability(32, "Lightning Rod", "Draws Electric-type moves to itself. Raises Sp. Atk by 1 stage when hit.", "Draws Electric, boosts Sp. Atk.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), parameters = mapOf("draw_type" to 13.0, "spatk_stages" to 1.0))
    val STORM_DRAIN = Ability(114, "Storm Drain", "Draws Water-type moves to itself. Raises Sp. Atk by 1 stage when hit.", "Draws Water, boosts Sp. Atk.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), parameters = mapOf("draw_type" to 11.0, "spatk_stages" to 1.0))
    val SAP_SIPPER = Ability(148, "Sap Sipper", "Draws Grass-type moves to itself. Raises Attack by 1 stage when hit.", "Draws Grass, boosts Attack.", category = AbilityCategory.ON_DAMAGED, triggers = setOf(AbilityTrigger.ON_DAMAGE_TAKEN), parameters = mapOf("draw_type" to 12.0, "attack_stages" to 1.0))
    val GUTS = Ability(62, "Guts", "Boosts Attack by 50% when statused. Ignores Attack drop from Burn.", "Status boosts Attack; ignores burn penalty.", category = AbilityCategory.ON_STATUS, triggers = setOf(AbilityTrigger.ON_STATUS_INFLICTED), parameters = mapOf("attack_multiplier_when_statused" to 1.5, "ignore_burn" to 1.0))
    val MARVEL_SCALE = Ability(63, "Marvel Scale", "Boosts Defense by 50% when statused.", "Status boosts Defense.", category = AbilityCategory.ON_STATUS, parameters = mapOf("defense_multiplier_when_statused" to 1.5))
    val QUICK_FEET = Ability(95, "Quick Feet", "Boosts Speed by 50% when statused. Ignores Speed drop from Paralysis.", "Status boosts Speed; ignores paralysis penalty.", category = AbilityCategory.ON_STATUS, parameters = mapOf("speed_multiplier_when_statused" to 1.5, "ignore_paralysis" to 1.0))
    val POISON_HEAL = Ability(90, "Poison Heal", "Restores 1/8 max HP each turn when poisoned instead of taking damage.", "Heals from poison.", category = AbilityCategory.ON_STATUS, parameters = mapOf("heal_fraction" to 0.125))
    val TOXIC_BOOST = Ability(137, "Toxic Boost", "Boosts Attack by 50% when poisoned.", "Poison boosts Attack.", category = AbilityCategory.ON_STATUS, parameters = mapOf("attack_multiplier_when_poisoned" to 1.5))
    val FLARE_BOOST = Ability(138, "Flare Boost", "Boosts Sp. Atk by 50% when burned.", "Burn boosts Sp. Atk.", category = AbilityCategory.ON_STATUS, parameters = mapOf("spatk_multiplier_when_burned" to 1.5))
    val SYNCHRONIZE = Ability(28, "Synchronize", "Passes burn, poison, or paralysis to the attacker.", "Passes status to attacker.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), parameters = mapOf("pass_burn" to 1.0, "pass_poison" to 1.0, "pass_paralysis" to 1.0))
    val NATURAL_CURE = Ability(30, "Natural Cure", "Heals all status conditions when switching out / wave ends.", "Cures status on wave end.", category = AbilityCategory.ON_WAVE_END, triggers = setOf(AbilityTrigger.ON_WAVE_END), parameters = mapOf("cure_all" to 1.0))
    val SHED_SKIN = Ability(61, "Shed Skin", "33% chance to heal status at end of each turn.", "May cure status each turn.", category = AbilityCategory.CONDITIONAL, parameters = mapOf("cure_chance" to 0.33))
    val IMMUNITY = Ability(17, "Immunity", "Prevents poisoning.", "Cannot be poisoned.", category = AbilityCategory.PASSIVE, parameters = mapOf("prevent_poison" to 1.0))
    val LIMBER = Ability(7, "Limber", "Prevents paralysis.", "Cannot be paralyzed.", category = AbilityCategory.PASSIVE, parameters = mapOf("prevent_paralysis" to 1.0))
    val INSOMNIA = Ability(15, "Insomnia", "Prevents sleep.", "Cannot fall asleep.", category = AbilityCategory.PASSIVE, parameters = mapOf("prevent_sleep" to 1.0))
    val VITAL_SPIRIT = Ability(72, "Vital Spirit", "Prevents sleep.", "Cannot fall asleep.", category = AbilityCategory.PASSIVE, parameters = mapOf("prevent_sleep" to 1.0))
    val MAGMA_ARMOR = Ability(40, "Magma Armor", "Prevents freezing.", "Cannot be frozen.", category = AbilityCategory.PASSIVE, parameters = mapOf("prevent_freeze" to 1.0))
    val WATER_VEIL = Ability(41, "Water Veil", "Prevents burns.", "Cannot be burned.", category = AbilityCategory.PASSIVE, parameters = mapOf("prevent_burn" to 1.0))
    val TOUGH_CLAWS = Ability(181, "Tough Claws", "Boosts power of contact moves by 30%.", "Boosts contact moves.", category = AbilityCategory.PASSIVE, parameters = mapOf("contact_move_multiplier" to 1.3))
    val IRON_FIST = Ability(94, "Iron Fist", "Boosts power of punching moves by 20%.", "Boosts punch moves.", category = AbilityCategory.PASSIVE, parameters = mapOf("punch_move_multiplier" to 1.2))
    val STRONG_JAW = Ability(184, "Strong Jaw", "Boosts power of biting moves by 50%.", "Boosts bite moves.", category = AbilityCategory.PASSIVE, parameters = mapOf("bite_move_multiplier" to 1.5))
    val MEGA_LAUNCHER = Ability(178, "Mega Launcher", "Boosts power of aura and pulse moves by 50%.", "Boosts aura/pulse moves.", category = AbilityCategory.PASSIVE, parameters = mapOf("pulse_move_multiplier" to 1.5))
    val PIXILATE = Ability(182, "Pixilate", "Normal-type moves become Fairy-type and gain 20% power.", "Normal → Fairy, 1.2x power.", category = AbilityCategory.PASSIVE, parameters = mapOf("normalize_to" to 18.0, "power_multiplier" to 1.2))
    val REFRIGERATE = Ability(174, "Refrigerate", "Normal-type moves become Ice-type and gain 20% power.", "Normal → Ice, 1.2x power.", category = AbilityCategory.PASSIVE, parameters = mapOf("normalize_to" to 15.0, "power_multiplier" to 1.2))
    val AERILATE = Ability(185, "Aerilate", "Normal-type moves become Flying-type and gain 20% power.", "Normal → Flying, 1.2x power.", category = AbilityCategory.PASSIVE, parameters = mapOf("normalize_to" to 3.0, "power_multiplier" to 1.2))
    val GALVANIZE = Ability(206, "Galvanize", "Normal-type moves become Electric-type and gain 20% power.", "Normal → Electric, 1.2x power.", category = AbilityCategory.PASSIVE, parameters = mapOf("normalize_to" to 13.0, "power_multiplier" to 1.2))
    val POISON_POINT = Ability(38, "Poison Point", "30% chance to poison on contact.", "May poison on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), parameters = mapOf("poison_chance" to 0.3, "requires_contact" to 1.0))
    val STATIC = Ability(9, "Static", "30% chance to paralyze on contact.", "May paralyze on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), parameters = mapOf("paralyze_chance" to 0.3, "requires_contact" to 1.0))
    val FLAME_BODY = Ability(49, "Flame Body", "30% chance to burn on contact.", "May burn on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), parameters = mapOf("burn_chance" to 0.3, "requires_contact" to 1.0))
    val ROUGH_SKIN = Ability(24, "Rough Skin", "Damages attacker for 1/8 max HP on contact.", "Damages on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), parameters = mapOf("damage_fraction" to 0.125, "requires_contact" to 1.0))
    val IRON_BARBS = Ability(160, "Iron Barbs", "Damages attacker for 1/8 max HP on contact.", "Damages on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), parameters = mapOf("damage_fraction" to 0.125, "requires_contact" to 1.0))
    val EFFECT_SPORE = Ability(27, "Effect Spore", "30% chance to inflict sleep, poison, or paralysis on contact.", "Random status on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), parameters = mapOf("status_chance" to 0.3, "requires_contact" to 1.0))
    val CUTE_CHARM = Ability(56, "Cute Charm", "30% chance to infatuate on contact (opposite gender).", "May infatuate on contact.", category = AbilityCategory.ON_HIT, triggers = setOf(AbilityTrigger.ON_HIT), parameters = mapOf("infatuate_chance" to 0.3, "requires_contact" to 1.0))
    val MOXIE = Ability(153, "Moxie", "Raises Attack by 1 stage after knocking out a Pokemon.", "Kills boost Attack.", category = AbilityCategory.ON_FAINT, triggers = setOf(AbilityTrigger.ON_KILL), parameters = mapOf("attack_stages" to 1.0))
    val BEAST_BOOST = Ability(224, "Beast Boost", "Raises highest stat by 1 stage after knocking out a Pokemon.", "Kills boost highest stat.", category = AbilityCategory.ON_FAINT, triggers = setOf(AbilityTrigger.ON_KILL), parameters = mapOf("boost_highest" to 1.0))
    val GRIM_NEIGH = Ability(277, "Grim Neigh", "Raises Sp. Atk by 1 stage after knocking out a Pokemon.", "Kills boost Sp. Atk.", category = AbilityCategory.ON_FAINT, triggers = setOf(AbilityTrigger.ON_KILL), parameters = mapOf("spatk_stages" to 1.0))
    val CHILLING_NEIGH = Ability(278, "Chilling Neigh", "Raises Attack by 1 stage after knocking out a Pokemon.", "Kills boost Attack.", category = AbilityCategory.ON_FAINT, triggers = setOf(AbilityTrigger.ON_KILL), parameters = mapOf("attack_stages" to 1.0))
    val SWIFT_SWIM = Ability(33, "Swift Swim", "Doubles Speed in rain.", "2x Speed in rain.", category = AbilityCategory.ON_WEATHER, parameters = mapOf("weather" to 1.0, "speed_multiplier" to 2.0))
    val CHLOROPHYLL = Ability(34, "Chlorophyll", "Doubles Speed in harsh sunlight.", "2x Speed in sun.", category = AbilityCategory.ON_WEATHER, parameters = mapOf("weather" to 2.0, "speed_multiplier" to 2.0))
    val SAND_RUSH = Ability(146, "Sand Rush", "Doubles Speed in sandstorm.", "2x Speed in sand.", category = AbilityCategory.ON_WEATHER, parameters = mapOf("weather" to 3.0, "speed_multiplier" to 2.0))
    val SLUSH_RUSH = Ability(202, "Slush Rush", "Doubles Speed in hail/snow.", "2x Speed in hail.", category = AbilityCategory.ON_WEATHER, parameters = mapOf("weather" to 4.0, "speed_multiplier" to 2.0))
    val DRIZZLE = Ability(2, "Drizzle", "Summons rain on entry.", "Summons rain.", category = AbilityCategory.ON_SWITCH, triggers = setOf(AbilityTrigger.ON_WAVE_START), parameters = mapOf("weather" to 1.0))
    val DROUGHT = Ability(70, "Drought", "Summons harsh sunlight on entry.", "Summons sun.", category = AbilityCategory.ON_SWITCH, triggers = setOf(AbilityTrigger.ON_WAVE_START), parameters = mapOf("weather" to 2.0))
    val SAND_STREAM = Ability(45, "Sand Stream", "Summons sandstorm on entry.", "Summons sand.", category = AbilityCategory.ON_SWITCH, triggers = setOf(AbilityTrigger.ON_WAVE_START), parameters = mapOf("weather" to 3.0))
    val SNOW_WARNING = Ability(117, "Snow Warning", "Summons hail on entry.", "Summons hail.", category = AbilityCategory.ON_SWITCH, triggers = setOf(AbilityTrigger.ON_WAVE_START), parameters = mapOf("weather" to 4.0))
    val ELECTRIC_SURGE = Ability(267, "Electric Surge", "Creates Electric Terrain on entry.", "Sets Electric Terrain.", category = AbilityCategory.ON_TERRAIN, triggers = setOf(AbilityTrigger.ON_WAVE_START), parameters = mapOf("terrain" to 1.0))
    val GRASSY_SURGE = Ability(268, "Grassy Surge", "Creates Grassy Terrain on entry.", "Sets Grassy Terrain.", category = AbilityCategory.ON_TERRAIN, triggers = setOf(AbilityTrigger.ON_WAVE_START), parameters = mapOf("terrain" to 2.0))
    val MISTY_SURGE = Ability(269, "Misty Surge", "Creates Misty Terrain on entry.", "Sets Misty Terrain.", category = AbilityCategory.ON_TERRAIN, triggers = setOf(AbilityTrigger.ON_WAVE_START), parameters = mapOf("terrain" to 3.0))
    val PSYCHIC_SURGE = Ability(270, "Psychic Surge", "Creates Psychic Terrain on entry.", "Sets Psychic Terrain.", category = AbilityCategory.ON_TERRAIN, triggers = setOf(AbilityTrigger.ON_WAVE_START), parameters = mapOf("terrain" to 4.0))
    val PICKUP = Ability(53, "Pickup", "May pick up items after battle / wave.", "May find items.", category = AbilityCategory.CONDITIONAL, parameters = mapOf("pickup_chance" to 0.1))
    val HONEY_GATHER = Ability(118, "Honey Gather", "May gather Honey after battle / wave.", "May gather Honey.", category = AbilityCategory.CONDITIONAL, parameters = mapOf("honey_chance" to 0.05))
    val RUN_AWAY = Ability(50, "Run Away", "Guarantees escape from wild battles. (TD: faster retreat/sell)", "Better retreat value.", category = AbilityCategory.PASSIVE, parameters = mapOf("sell_bonus" to 0.1))
    val TINTED_LENS = Ability(110, "Tinted Lens", "Doubles damage of not very effective moves.", "2x not very effective.", category = AbilityCategory.PASSIVE, parameters = mapOf("not_very_effective_multiplier" to 2.0))
    val SHEER_FORCE = Ability(125, "Sheer Force", "Boosts moves with secondary effects by 30% but removes them.", "1.3x moves with effects.", category = AbilityCategory.PASSIVE, parameters = mapOf("sheer_force_multiplier" to 1.3))
    val FILTER = Ability(111, "Filter", "Reduces super-effective damage by 25%.", "0.75x super effective.", category = AbilityCategory.PASSIVE, parameters = mapOf("filter_multiplier" to 0.75))
    val SOLID_ROCK = Ability(116, "Solid Rock", "Reduces super-effective damage by 25%.", "0.75x super effective.", category = AbilityCategory.PASSIVE, parameters = mapOf("filter_multiplier" to 0.75))
    val PRISM_ARMOR = Ability(161, "Prism Armor", "Reduces super-effective damage by 25%.", "0.75x super effective.", category = AbilityCategory.PASSIVE, parameters = mapOf("filter_multiplier" to 0.75))
    val MULTISCALE = Ability(136, "Multiscale", "Halves damage when at full HP.", "0.5x at full HP.", category = AbilityCategory.PASSIVE, parameters = mapOf("multiscale_multiplier" to 0.5))
    val SHADOW_SHIELD = Ability(235, "Shadow Shield", "Halves damage when at full HP.", "0.5x at full HP.", category = AbilityCategory.PASSIVE, parameters = mapOf("multiscale_multiplier" to 0.5))
    val FLUFFY = Ability(218, "Fluffy", "Halves contact damage, doubles Fire damage.", "Contact 0.5x, Fire 2x.", category = AbilityCategory.PASSIVE, parameters = mapOf("contact_multiplier" to 0.5, "fire_multiplier" to 2.0))
    val PUNK_ROCK = Ability(244, "Punk Rock", "Halves sound-based damage.", "0.5x sound moves.", category = AbilityCategory.PASSIVE, parameters = mapOf("sound_multiplier" to 0.5))
    val ICE_SCALES = Ability(246, "Ice Scales", "Halves special damage.", "0.5x special.", category = AbilityCategory.PASSIVE, parameters = mapOf("special_multiplier" to 0.5))
    val THICK_FAT = Ability(47, "Thick Fat", "Halves Fire and Ice damage.", "0.5x Fire/Ice.", category = AbilityCategory.PASSIVE, parameters = mapOf("fire_ice_multiplier" to 0.5))
    val HEATPROOF = Ability(85, "Heatproof", "Halves Fire damage.", "0.5x Fire.", category = AbilityCategory.PASSIVE, parameters = mapOf("fire_multiplier" to 0.5))
    val DRY_SKIN = Ability(87, "Dry Skin", "Takes 1.25x Fire damage.", "1.25x Fire weakness.", category = AbilityCategory.PASSIVE, parameters = mapOf("fire_multiplier" to 1.25))
    val ADAPTABILITY = Ability(91, "Adaptability", "STAB is 2x instead of 1.5x.", "2x STAB.", category = AbilityCategory.PASSIVE, parameters = mapOf("stab_multiplier" to 2.0))
    val UNAWARE = Ability(109, "Unaware", "Ignores opponent's stat changes.", "Ignores stat changes.", category = AbilityCategory.PASSIVE, parameters = mapOf("unaware" to 1.0))
    val SUPER_LUCK = Ability(105, "Super Luck", "Heightens critical-hit ratio.", "Heightens crit ratio.", category = AbilityCategory.PASSIVE, parameters = mapOf("crit_boost" to 1.0))
    val BATTLE_ARMOR = Ability(4, "Battle Armor", "Prevents critical hits.", "No critical hits.", category = AbilityCategory.PASSIVE, parameters = mapOf("prevent_crit" to 1.0))
    val SHELL_ARMOR = Ability(73, "Shell Armor", "Prevents critical hits.", "No critical hits.", category = AbilityCategory.PASSIVE, parameters = mapOf("prevent_crit" to 1.0))
    val STEELY_SPIRIT = Ability(252, "Steely Spirit", "Boosts Steel-type moves by 50%.", "1.5x Steel moves.", category = AbilityCategory.PASSIVE, parameters = mapOf("steel_multiplier" to 1.5))
    val TRANSISTOR = Ability(260, "Transistor", "Boosts Electric moves by 50%.", "1.5x Electric.", category = AbilityCategory.PASSIVE, parameters = mapOf("electric_multiplier" to 1.5))
    val DRAGONS_MAW = Ability(261, "Dragon's Maw", "Boosts Dragon moves by 50%.", "1.5x Dragon.", category = AbilityCategory.PASSIVE, parameters = mapOf("dragon_multiplier" to 1.5))

    private val ALL_MAP = mapOf(
        0 to NO_ABILITY,
        2 to DRIZZLE,
        4 to BATTLE_ARMOR,
        7 to LIMBER,
        9 to STATIC,
        10 to VOLT_ABSORB,
        11 to WATER_ABSORB,
        15 to INSOMNIA,
        17 to IMMUNITY,
        18 to FLASH_FIRE,
        22 to INTIMIDATE,
        24 to ROUGH_SKIN,
        25 to WONDER_GUARD,
        26 to LEVITATE,
        27 to EFFECT_SPORE,
        28 to SYNCHRONIZE,
        30 to NATURAL_CURE,
        32 to LIGHTNING_ROD,
        33 to SWIFT_SWIM,
        34 to CHLOROPHYLL,
        37 to HUGE_POWER,
        38 to POISON_POINT,
        40 to MAGMA_ARMOR,
        41 to WATER_VEIL,
        45 to SAND_STREAM,
        47 to THICK_FAT,
        49 to FLAME_BODY,
        50 to RUN_AWAY,
        53 to PICKUP,
        56 to CUTE_CHARM,
        61 to SHED_SKIN,
        62 to GUTS,
        63 to MARVEL_SCALE,
        70 to DROUGHT,
        72 to VITAL_SPIRIT,
        73 to SHELL_ARMOR,
        74 to PURE_POWER,
        78 to MOTOR_DRIVE,
        85 to HEATPROOF,
        87 to DRY_SKIN,
        90 to POISON_HEAL,
        91 to ADAPTABILITY,
        94 to IRON_FIST,
        95 to QUICK_FEET,
        105 to SUPER_LUCK,
        109 to UNAWARE,
        110 to TINTED_LENS,
        111 to FILTER,
        114 to STORM_DRAIN,
        116 to SOLID_ROCK,
        117 to SNOW_WARNING,
        118 to HONEY_GATHER,
        125 to SHEER_FORCE,
        136 to MULTISCALE,
        137 to TOXIC_BOOST,
        138 to FLARE_BOOST,
        146 to SAND_RUSH,
        148 to SAP_SIPPER,
        153 to MOXIE,
        160 to IRON_BARBS,
        161 to PRISM_ARMOR,
        174 to REFRIGERATE,
        178 to MEGA_LAUNCHER,
        181 to TOUGH_CLAWS,
        182 to PIXILATE,
        184 to STRONG_JAW,
        185 to AERILATE,
        202 to SLUSH_RUSH,
        206 to GALVANIZE,
        218 to FLUFFY,
        224 to BEAST_BOOST,
        235 to SHADOW_SHIELD,
        244 to PUNK_ROCK,
        246 to ICE_SCALES,
        252 to STEELY_SPIRIT,
        260 to TRANSISTOR,
        261 to DRAGONS_MAW,
        267 to ELECTRIC_SURGE,
        268 to GRASSY_SURGE,
        269 to MISTY_SURGE,
        270 to PSYCHIC_SURGE,
        277 to GRIM_NEIGH,
        278 to CHILLING_NEIGH
    )

    fun get(id: Int): Ability = ALL_MAP[id] ?: NO_ABILITY
    fun get(name: String): Ability = ALL_MAP.values.find { it.name == name } ?: NO_ABILITY
}