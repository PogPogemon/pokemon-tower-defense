package com.pokemontd.data.pokemon

object TypeChart {
    // Type effectiveness chart based on Gen 9 data (verified against PokeAPI)
    // Index: 0=Normal, 1=Fighting, 2=Flying, 3=Poison, 4=Ground, 5=Rock, 6=Bug, 7=Ghost,
    //        8=Steel, 9=Fire, 10=Water, 11=Grass, 12=Electric, 13=Psychic, 14=Ice,
    //        15=Dragon, 16=Dark, 17=Fairy
    // Everything not listed is 1.0
    
    private val CHART: Array<DoubleArray> = Array(18) { DoubleArray(18) { 1.0 } }.apply {
        // NORMAL (0): rock=0.5, ghost=0, steel=0.5
        this[0][5] = 0.5; this[0][7] = 0.0; this[0][8] = 0.5
        
        // FIGHTING (1): normal=2, flying=0.5, poison=0.5, rock=2, bug=0.5, ghost=0, steel=2, psychic=0.5, ice=2, dark=2, fairy=0.5
        this[1][0] = 2.0; this[1][2] = 0.5; this[1][3] = 0.5; this[1][5] = 2.0; this[1][6] = 0.5; 
        this[1][7] = 0.0; this[1][8] = 2.0; this[1][13] = 0.5; this[1][14] = 2.0; this[1][16] = 2.0; this[1][17] = 0.5
        
        // FLYING (2): fighting=2, rock=0.5, bug=2, steel=0.5, grass=2, electric=0.5, ground=0
        this[2][1] = 2.0; this[2][4] = 0.0; this[2][5] = 0.5; this[2][6] = 2.0; this[2][8] = 0.5; this[2][11] = 2.0; this[2][12] = 0.5
        
        // POISON (3): poison=0.5, ground=0.5, rock=0.5, ghost=0.5, steel=0, grass=2, fairy=2
        this[3][3] = 0.5; this[3][4] = 0.5; this[3][5] = 0.5; this[3][7] = 0.5; this[3][8] = 0.0; 
        this[3][11] = 2.0; this[3][17] = 2.0
        
        // GROUND (4): flying=0, poison=2, rock=2, bug=0.5, steel=2, fire=2, grass=0.5, electric=2
        this[4][2] = 0.0; this[4][3] = 2.0; this[4][5] = 2.0; this[4][6] = 0.5; this[4][8] = 2.0; 
        this[4][9] = 2.0; this[4][11] = 0.5; this[4][12] = 2.0
        
        // ROCK (5): fighting=0.5, flying=2, ground=0.5, bug=2, steel=0.5, fire=2, ice=2
        this[5][1] = 0.5; this[5][2] = 2.0; this[5][4] = 0.5; this[5][6] = 2.0; this[5][8] = 0.5; 
        this[5][9] = 2.0; this[5][14] = 2.0
        
        // BUG (6): fighting=0.5, flying=0.5, poison=0.5, ghost=0.5, steel=0.5, fire=0.5, grass=2, psychic=2, dark=2, fairy=0.5
        this[6][1] = 0.5; this[6][2] = 0.5; this[6][3] = 0.5; this[6][7] = 0.5; this[6][8] = 0.5; 
        this[6][9] = 0.5; this[6][11] = 2.0; this[6][13] = 2.0; this[6][16] = 2.0; this[6][17] = 0.5
        
        // GHOST (7): normal=0, ghost=2, psychic=2, dark=0.5
        this[7][0] = 0.0; this[7][7] = 2.0; this[7][13] = 2.0; this[7][16] = 0.5
        
        // STEEL (8): rock=2, steel=0.5, fire=0.5, water=0.5, electric=0.5, ice=2, fairy=2, poison=0
        this[8][3] = 0.0; this[8][5] = 2.0; this[8][8] = 0.5; this[8][9] = 0.5; this[8][10] = 0.5; this[8][12] = 0.5; 
        this[8][14] = 2.0; this[8][17] = 2.0
        
        // FIRE (9): rock=0.5, bug=2, steel=2, fire=0.5, water=0.5, grass=2, ice=2, dragon=0.5
        this[9][5] = 0.5; this[9][6] = 2.0; this[9][8] = 2.0; this[9][9] = 0.5; this[9][10] = 0.5; 
        this[9][11] = 2.0; this[9][14] = 2.0; this[9][15] = 0.5
        
        // WATER (10): ground=2, rock=2, fire=2, water=0.5, grass=0.5, dragon=0.5
        this[10][4] = 2.0; this[10][5] = 2.0; this[10][9] = 2.0; this[10][10] = 0.5; this[10][11] = 0.5; this[10][15] = 0.5
        
        // GRASS (11): flying=0.5, poison=0.5, ground=2, rock=2, bug=0.5, steel=0.5, fire=0.5, water=2, grass=0.5, dragon=0.5
        this[11][2] = 0.5; this[11][3] = 0.5; this[11][4] = 2.0; this[11][5] = 2.0; this[11][6] = 0.5; 
        this[11][8] = 0.5; this[11][9] = 0.5; this[11][10] = 2.0; this[11][11] = 0.5; this[11][15] = 0.5
        
        // ELECTRIC (12): flying=2, ground=0, water=2, grass=0.5, electric=0.5, dragon=0.5
        this[12][2] = 2.0; this[12][4] = 0.0; this[12][10] = 2.0; this[12][11] = 0.5; this[12][12] = 0.5; this[12][15] = 0.5
        
        // PSYCHIC (13): fighting=2, poison=2, steel=0.5, psychic=0.5, dark=0
        this[13][1] = 2.0; this[13][3] = 2.0; this[13][8] = 0.5; this[13][13] = 0.5; this[13][16] = 0.0
        
        // ICE (14): flying=2, ground=2, steel=0.5, fire=0.5, water=0.5, grass=2, ice=0.5, dragon=2
        this[14][2] = 2.0; this[14][4] = 2.0; this[14][8] = 0.5; this[14][9] = 0.5; this[14][10] = 0.5; 
        this[14][11] = 2.0; this[14][14] = 0.5; this[14][15] = 2.0
        
        // DRAGON (15): steel=0.5, dragon=2, fairy=0
        this[15][8] = 0.5; this[15][15] = 2.0; this[15][17] = 0.0
        
        // DARK (16): fighting=0.5, ghost=2, psychic=2, dark=0.5, fairy=0.5
        this[16][1] = 0.5; this[16][7] = 2.0; this[16][13] = 2.0; this[16][16] = 0.5; this[16][17] = 0.5
        
        // FAIRY (17): fighting=2, poison=0.5, steel=0.5, fire=0.5, dragon=2, dark=2
        this[17][1] = 2.0; this[17][3] = 0.5; this[17][8] = 0.5; this[17][9] = 0.5; this[17][15] = 2.0; this[17][16] = 2.0
    }

    fun getEffectiveness(attacker: PokemonType, defenderTypes: List<PokemonType>): Double = defenderTypes.map { CHART[attacker.id - 1][it.id - 1] }.fold(1.0) { a, b -> a * b }
    fun getEffectiveness(attacker: PokemonType, defender: PokemonType): Double = CHART[attacker.id - 1][defender.id - 1]
    fun getEffectivenessEnum(attacker: PokemonType, defenderTypes: List<PokemonType>): Effectiveness = Effectiveness.fromMultiplier(getEffectiveness(attacker, defenderTypes))
    fun isSuperEffective(attacker: PokemonType, defenderTypes: List<PokemonType>): Boolean = getEffectiveness(attacker, defenderTypes) > 1.0
    fun isNotVeryEffective(attacker: PokemonType, defenderTypes: List<PokemonType>): Boolean {
        val e = getEffectiveness(attacker, defenderTypes)
        return e > 0.0 && e < 1.0
    }
    fun isImmune(attacker: PokemonType, defenderTypes: List<PokemonType>): Boolean = getEffectiveness(attacker, defenderTypes) == 0.0
}