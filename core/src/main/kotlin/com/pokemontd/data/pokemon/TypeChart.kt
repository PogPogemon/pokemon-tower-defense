package com.pokemontd.data.pokemon

/**
 * Gen 9 Type Effectiveness Chart (18x18).
 * 
 * Rows = Attacking Type, Columns = Defending Type
 * Values: 0.0 (immune), 0.25, 0.5, 1.0, 2.0, 4.0
 * 
 * Source: PokeAPI / official game data
 * Order: Normal, Fighting, Flying, Poison, Ground, Rock, Bug, Ghost, Steel, Fire, Water, Grass, Electric, Psychic, Ice, Dragon, Dark, Fairy
 */
object TypeChart {
    
    // Type order indices (must match PokemonType.id - 1)
    private val TYPE_COUNT = 18
    
    // Effectiveness matrix [attacker][defender]
    private val CHART: Array<DoubleArray> = Array(TYPE_COUNT) { DoubleArray(TYPE_COUNT) { 1.0 } }.apply {
        // NORMAL (0)
        this[0][7] = 0.0      // Ghost
        this[0][8] = 0.5      // Steel
        this[0][16] = 0.5     // Rock
        
        // FIGHTING (1)
        this[1][0] = 2.0      // Normal
        this[1][3] = 0.5      // Poison
        this[1][2] = 0.5      // Flying
        this[1][6] = 0.5      // Bug
        this[1][7] = 0.0      // Ghost
        this[1][8] = 2.0      // Steel
        this[1][11] = 2.0     // Rock
        this[1][14] = 2.0     // Ice
        this[1][15] = 2.0     // Dark
        this[1][17] = 0.5     // Fairy
        
        // FLYING (2)
        this[2][1] = 2.0      // Fighting
        this[2][6] = 2.0      // Bug
        this[2][11] = 2.0     // Grass
        this[2][5] = 0.5      // Rock
        this[2][4] = 0.0      // Ground
        this[2][8] = 0.5      // Steel
        this[2][13] = 0.5     // Electric
        
        // POISON (3)
        this[3][11] = 2.0     // Grass
        this[3][17] = 2.0     // Fairy
        this[3][6] = 0.5      // Bug
        this[3][8] = 0.0      // Steel
        this[3][7] = 0.5      // Ghost
        this[3][4] = 0.5      // Ground
        this[3][5] = 0.5      // Rock
        this[3][3] = 0.5      // Poison
        
        // GROUND (4)
        this[4][8] = 2.0      // Steel
        this[4][10] = 2.0     // Fire
        this[4][13] = 2.0     // Electric
        this[4][11] = 0.5     // Grass
        this[4][6] = 0.5      // Bug
        this[4][2] = 0.0      // Flying
        
        // ROCK (5)
        this[5][2] = 2.0      // Flying
        this[5][10] = 2.0     // Fire
        this[5][6] = 2.0      // Bug
        this[5][14] = 2.0     // Ice
        this[5][1] = 0.5      // Fighting
        this[5][4] = 0.5      // Ground
        this[5][8] = 0.5      // Steel
        
        // BUG (6)
        this[6][11] = 2.0     // Grass
        this[6][14] = 2.0     // Psychic
        this[6][16] = 2.0     // Dark
        this[6][1] = 0.5      // Fighting
        this[6][2] = 0.5      // Flying
        this[6][10] = 0.5     // Fire
        this[6][7] = 0.5      // Ghost
        this[6][8] = 0.5      // Steel
        this[6][3] = 0.5      // Poison
        this[6][17] = 0.5     // Fairy
        
        // GHOST (7)
        this[7][7] = 2.0      // Ghost
        this[7][14] = 2.0     // Psychic
        this[7][0] = 0.0      // Normal
        this[7][16] = 0.5     // Dark
        
        // STEEL (8)
        this[8][14] = 2.0     // Ice
        this[8][11] = 2.0     // Rock
        this[8][17] = 2.0     // Fairy
        this[8][8] = 0.5      // Steel
        this[8][10] = 0.5     // Fire
        this[8][4] = 0.5      // Ground
        this[8][13] = 0.5     // Electric
        
        // FIRE (9)
        this[9][6] = 2.0      // Bug
        this[9][8] = 2.0      // Steel
        this[9][11] = 2.0     // Grass
        this[9][14] = 2.0     // Ice
        this[9][5] = 0.5      // Rock
        this[9][10] = 0.5     // Water
        this[9][4] = 0.5      // Ground
        this[9][15] = 0.5     // Dragon
        
        // WATER (10)
        this[10][10] = 2.0    // Fire
        this[10][4] = 2.0     // Ground
        this[10][5] = 2.0     // Rock
        this[10][11] = 0.5    // Grass
        this[10][13] = 0.5    // Electric
        this[10][15] = 0.5    // Dragon
        
        // GRASS (11)
        this[11][10] = 2.0    // Water
        this[11][4] = 2.0     // Ground
        this[11][5] = 2.0     // Rock
        this[11][2] = 0.5     // Flying
        this[11][10] = 0.5    // Fire
        this[11][6] = 0.5     // Bug
        this[11][3] = 0.5     // Poison
        this[11][8] = 0.5     // Steel
        this[11][14] = 0.5    // Ice
        this[11][15] = 0.5    // Dragon
        
        // ELECTRIC (12)
        this[12][10] = 2.0    // Water
        this[12][2] = 2.0     // Flying
        this[12][11] = 0.5    // Grass
        this[12][13] = 0.0    // Ground
        this[12][15] = 0.5    // Dragon
        this[12][8] = 0.5     // Steel
        
        // PSYCHIC (13)
        this[13][1] = 2.0     // Fighting
        this[13][3] = 2.0     // Poison
        this[13][8] = 0.5     // Steel
        this[13][14] = 0.5    // Psychic
        this[13][16] = 0.0    // Dark
        
        // ICE (14)
        this[14][2] = 2.0     // Flying
        this[14][4] = 2.0     // Ground
        this[14][11] = 2.0    // Grass
        this[14][15] = 2.0    // Dragon
        this[14][8] = 0.5     // Steel
        this[14][10] = 0.5    // Fire
        this[14][14] = 0.5    // Ice
        
        // DRAGON (15)
        this[15][15] = 2.0    // Dragon
        this[15][8] = 0.5     // Steel
        this[15][17] = 0.0    // Fairy
        
        // DARK (16)
        this[16][7] = 2.0     // Ghost
        this[16][14] = 2.0    // Psychic
        this[16][1] = 0.5     // Fighting
        this[16][16] = 0.5    // Dark
        this[16][17] = 0.5    // Fairy
        
        // FAIRY (17)
        this[17][1] = 2.0     // Fighting
        this[17][15] = 2.0    // Dragon
        this[17][16] = 2.0    // Dark
        this[17][10] = 0.5    // Fire
        this[17][3] = 0.5     // Poison
        this[17][8] = 0.5     // Steel
    }

    /**
     * Get effectiveness multiplier for attacker vs defender.
     * Handles dual-type defenders by multiplying both type effectivenesses.
     */
    fun getEffectiveness(attacker: PokemonType, defenderTypes: List<PokemonType>): Double {
        return defenderTypes
            .map { defender -> CHART[attacker.id - 1][defender.id - 1] }
            .fold(1.0) { acc, mult -> acc * mult }
    }

    /**
     * Get effectiveness for single-type defender.
     */
    fun getEffectiveness(attacker: PokemonType, defender: PokemonType): Double {
        return CHART[attacker.id - 1][defender.id - 1]
    }

    /**
     * Get effectiveness as enum.
     */
    fun getEffectivenessEnum(attacker: PokemonType, defenderTypes: List<PokemonType>): Effectiveness {
        return Effectiveness.fromMultiplier(getEffectiveness(attacker, defenderTypes))
    }

    /**
     * Check if attacker is super effective against defender.
     */
    fun isSuperEffective(attacker: PokemonType, defenderTypes: List<PokemonType>): Boolean {
        return getEffectiveness(attacker, defenderTypes) > 1.0
    }

    /**
     * Check if attacker is not very effective against defender.
     */
    fun isNotVeryEffective(attacker: PokemonType, defenderTypes: List<PokemonType>): Boolean {
        val mult = getEffectiveness(attacker, defenderTypes)
        return mult < 1.0 && mult > 0.0
    }

    /**
     * Check if attacker has no effect on defender.
     */
    fun isImmune(attacker: PokemonType, defenderTypes: List<PokemonType>): Boolean {
        return getEffectiveness(attacker, defenderTypes) == 0.0
    }

    /**
     * Get all types that are super effective against the given defender types.
     */
    fun getSuperEffectiveTypes(defenderTypes: List<PokemonType>): List<PokemonType> {
        return PokemonType.all.filter { attacker ->
            isSuperEffective(attacker, defenderTypes)
        }
    }

    /**
     * Get all types that are not very effective against the given defender types.
     */
    fun getNotVeryEffectiveTypes(defenderTypes: List<PokemonType>): List<PokemonType> {
        return PokemonType.all.filter { attacker ->
            isNotVeryEffective(attacker, defenderTypes)
        }
    }

    /**
     * Get all types that have no effect on the given defender types.
     */
    fun getImmuneTypes(defenderTypes: List<PokemonType>): List<PokemonType> {
        return PokemonType.all.filter { attacker ->
            isImmune(attacker, defenderTypes)
        }
    }

    /**
     * Get defensive profile for a type combination.
     * Returns map of attacking type -> effectiveness.
     */
    fun getDefensiveProfile(defenderTypes: List<PokemonType>): Map<PokemonType, Double> {
        return PokemonType.all.associateWith { attacker ->
            getEffectiveness(attacker, defenderTypes)
        }
    }
}