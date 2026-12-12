package com.pokemontd.domain.game

import com.pokemontd.data.pokemon.*
import com.pokemontd.domain.battle.DamageCalculator
import com.pokemontd.domain.battle.BattleContext
import com.pokemontd.domain.battle.EnemyInstance
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import java.util.UUID

object GameEngine {
    private const val TILE_SIZE = 64f
    private const val MAX_PROJECTILE_TIME = 5f

    fun update(state: GameState, dt: Float, input: InputState): GameState {
        if (state.isGameOver || state.speed == GameSpeed.PAUSED) return state.copy(gameTime = state.gameTime + dt)
        val speedMult = state.speed.multiplier
        val scaledDt = dt * speedMult
        return state.let { handleInput(it, input) }.let { updateWave(it, scaledDt) }.let { spawnEnemies(it, scaledDt) }.let { updateEnemies(it, scaledDt) }.let { updateTowers(it, scaledDt) }.let { updateProjectiles(it, scaledDt) }.let { updateStatusEffects(it, scaledDt) }.let { updateDamageNumbers(it, scaledDt) }.let { updateParticles(it, scaledDt) }.let { checkWinLose(it) }.copy(gameTime = state.gameTime + scaledDt)
    }

    private fun handleInput(state: GameState, input: InputState): GameState {
        var s = state
        input.uiAction?.let { action -> s = when (action) {
            UiAction.PLACE_TOWER -> tryPlaceTower(s, input.tapPosition)
            UiAction.UPGRADE_TOWER -> upgradeTower(s, input.tapPosition)
            UiAction.SELL_TOWER -> sellTower(s, input.tapPosition)
            UiAction.SPEED_1X -> s.copy(speed = GameSpeed.NORMAL)
            UiAction.SPEED_2X -> s.copy(speed = GameSpeed.FAST)
            UiAction.SPEED_3X -> s.copy(speed = GameSpeed.FASTEST)
            UiAction.PAUSE -> s.copy(speed = GameSpeed.PAUSED)
            UiAction.RESUME -> s.copy(speed = GameSpeed.NORMAL)
            UiAction.NEXT_WAVE -> startNextWave(s)
            else -> s
        } }
        return s
    }

    private fun tryPlaceTower(state: GameState, worldPos: FloatPos?): GameState {
        worldPos ?: return state
        val speciesId = state.player.selectedTowerSpeciesId ?: return state
        val species = getSpeciesById(speciesId) ?: return state
        val cost = species.towerCost
        if (state.player.currency < cost) return state
        val gridPos = worldPos.toGrid(64f)
        if (gridPos !in state.map.buildableTiles) return state
        if (state.towers.values.any { it.gridPos == gridPos }) return state
        val towerInstance = TowerInstance(id = UUID.randomUUID().toString(), species = species, level = 1, ivs = IVs.random(), nature = Nature.random(), ability = species.abilities.first().ability, moves = species.learnset.getLevelUpMoves(1).map { MoveSlot(getMoveById(it.moveId)!!, it.moveId, 0) }.take(4))
        val towerState = TowerState(id = UUID.randomUUID().toString(), instance = towerInstance, gridPos = gridPos)
        return state.copy(player = state.player.copy(currency = state.player.currency - cost, placedTowerIds = state.player.placedTowerIds + towerState.id), towers = state.towers + (towerState.id to towerState))
    }

    private fun upgradeTower(state: GameState, worldPos: FloatPos?): GameState {
        worldPos ?: return state
        val gridPos = worldPos.toGrid(64f)
        val entry = state.towers.entries.find { it.value.gridPos == gridPos } ?: return state
        val tower = entry.value
        val nextLevel = tower.instance.level + 1
        if (nextLevel > 100) return state
        val cost = tower.instance.species.towerCost * nextLevel / 10
        if (state.player.currency < cost) return state
        val newInst = tower.instance.copy(level = nextLevel, experience = ExperienceCurve.getExpForLevel(tower.instance.species.growthRate, nextLevel))
        val evolved = checkEvolution(newInst)
        val moves = learnNewMoves(evolved, nextLevel)
        val newTower = tower.copy(instance = evolved.copy(moves = moves), attackCooldown = 0f)
        return state.copy(player = state.player.copy(currency = state.player.currency - cost), towers = state.towers + (entry.key to newTower))
    }

    private fun sellTower(state: GameState, worldPos: FloatPos?): GameState {
        worldPos ?: return state
        val gridPos = worldPos.toGrid(64f)
        val entry = state.towers.entries.find { it.value.gridPos == gridPos } ?: return state
        val refund = (entry.value.instance.species.towerCost * 0.7).toInt()
        return state.copy(player = state.player.copy(currency = state.player.currency + refund, placedTowerIds = state.player.placedTowerIds - entry.key), towers = state.towers - entry.key)
    }

    private fun startNextWave(state: GameState): GameState {
        if (state.currentWave >= state.map.waves.size) return state
        if (state.spawnQueue.isNotEmpty()) return state
        val wave = state.map.waves[state.currentWave]
        return state.copy(currentWave = state.currentWave + 1, waveProgress = 0f, waveTimer = 0f, spawnQueue = buildSpawnQueue(wave, state.map))
    }

    private fun buildSpawnQueue(wave: WaveConfig, map: MapData): List<SpawnTask> {
        val tasks = mutableListOf<SpawnTask>()
        var delay = 0f
        for (g in wave.spawnGroups) {
            val spawnPt = map.spawnPoints.getOrElse(g.pathIndex) { map.spawnPoints.firstOrNull() ?: GridPos(0,0) }
            for (i in 0 until g.count) {
                tasks.add(SpawnTask(g.enemySpeciesId, g.level, g.pathIndex, g.ivs, g.nature, g.ability, g.moves, g.isBoss, delay + i * g.interval))
            }
            delay += g.count * g.interval
        }
        return tasks.sortedBy { it.delay }
    }

    private fun updateWave(state: GameState, dt: Float): GameState {
        if (state.currentWave == 0 && state.spawnQueue.isEmpty()) return startNextWave(state)
        var timer = state.waveTimer + dt
        val wave = state.map.waves.getOrNull(state.currentWave - 1)
        if (wave != null && timer >= wave.timeLimit && state.spawnQueue.isEmpty() && state.enemies.isEmpty()) return startNextWave(state.copy(waveTimer = 0f))
        return state.copy(waveTimer = timer)
    }

    private fun spawnEnemies(state: GameState, dt: Float): GameState {
        var q = state.spawnQueue.toMutableList()
        var enemies = state.enemies.toMutableMap()
        while (q.isNotEmpty() && q.first().delay <= 0) {
            val t = q.removeAt(0)
            val e = createEnemy(t, state.map)
            enemies[e.id] = e
        }
        q = q.map { it.copy(delay = it.delay - dt) }
        return state.copy(spawnQueue = q, enemies = enemies)
    }

    private fun createEnemy(task: SpawnTask, map: MapData): EnemyState {
        val spawnPt = map.spawnPoints.getOrElse(task.pathIndex) { map.spawnPoints.firstOrNull() ?: GridPos(0,0) }
        val sp = getSpeciesById(task.enemySpeciesId)!!
        val stats = StatCalculator.calculateStats(sp.baseStats, task.ivs, EVs.ZERO, task.level, task.nature)
        return EnemyState(id = UUID.randomUUID().toString(), speciesId = task.enemySpeciesId, level = task.level, currentHP = stats.hp, maxHP = stats.hp, position = spawnPt.toFloat() * 64f, pathIndex = 0, pathProgress = 0f, speed = 1.5f, isBoss = task.isBoss)
    }

    private fun updateEnemies(state: GameState, dt: Float): GameState {
        var enemies = state.enemies.toMutableMap()
        var player = state.player
        for ((id, e) in state.enemies) {
            var u = moveAlongPath(e, state.map, dt)
            if (hasReachedGoal(u, state.map)) { enemies.remove(id); player = player.copy(lives = max(0, player.lives - 1)); continue }
            if (u.isDead) { enemies.remove(id); val r = (u.level * 10 + if (u.isBoss) 500 else 0) * u.rewardMultiplier.toInt(); player = player.copy(currency = player.currency + r, score = player.score + (u.level * 10L)); continue }
            enemies[id] = u
        }
        return state.copy(enemies = enemies, player = player)
    }

    private fun moveAlongPath(e: EnemyState, map: MapData, dt: Float): EnemyState {
        val path = getPathForIndex(map, e.pathIndex)
        if (path.isEmpty()) return e
        var pos = e.position; var idx = e.pathIndex; var dist = e.speed * 64f * dt
        while (dist > 0 && idx < path.size) {
            val tp = path[idx].toFloat() * 64f
            val to = tp - pos; val d = to.distanceTo(FloatPos(0f,0f))
            if (d <= dist) { pos = tp; dist -= d; idx++ } else { pos += (to / d) * dist; dist = 0f }
        }
        return e.copy(position = pos, pathIndex = idx)
    }

    private fun hasReachedGoal(e: EnemyState, map: MapData): Boolean = e.pathIndex >= getPathForIndex(map, e.pathIndex).size
    private fun getPathForIndex(map: MapData, idx: Int): List<GridPos> = map.pathNodes

    private fun updateTowers(state: GameState, dt: Float): GameState {
        var towers = state.towers.toMutableMap()
        var projectiles = state.projectiles.toMutableMap()
        for ((id, t) in state.towers) {
            var tt = t.copy(attackCooldown = max(0f, t.attackCooldown - dt))
            val target = findTarget(tt, state.enemies)
            if (target != null && tt.isReadyToAttack) {
                val proj = fireProjectile(tt, target, state)
                projectiles[proj.id] = proj
                tt = tt.copy(attackCooldown = tt.maxCooldown, currentTargetId = target.id, totalDamageDealt = tt.totalDamageDealt + proj.damage)
            }
            towers[id] = tt
        }
        return state.copy(towers = towers, projectiles = projectiles)
    }

    private fun findTarget(t: TowerState, enemies: Map<String, EnemyState>): EnemyState? {
        val inRange = enemies.values.filter { t.pixelPos.distanceTo(it.position) <= t.range }
        if (inRange.isEmpty()) return null
        return when (t.targetPriority) {
            TargetPriority.FIRST -> inRange.maxByOrNull { it.pathProgress + it.pathIndex * 1000f }
            TargetPriority.LAST -> inRange.minByOrNull { it.pathProgress + it.pathIndex * 1000f }
            TargetPriority.STRONGEST -> inRange.maxByOrNull { it.currentHP }
            TargetPriority.WEAKEST -> inRange.minByOrNull { it.currentHP }
            TargetPriority.CLOSEST -> inRange.minByOrNull { t.pixelPos.distanceTo(it.position) }
            TargetPriority.MOST_DANGEROUS -> inRange.maxByOrNull { it.level * it.maxHP }
        }
    }

    private fun fireProjectile(t: TowerState, target: EnemyState, state: GameState): ProjectileState {
        val inst = t.instance
        val mv = selectMove(inst, target)
        val ei = createEnemyInstance(target, state)
        val ctx = BattleContext.DEFAULT
        val res = DamageCalculator.calculateDamage(inst, ei, mv, ctx)
        val col = getTypeColor(mv.type)
        return ProjectileState(id = UUID.randomUUID().toString(), sourceId = t.id, targetId = target.id, startPos = t.pixelPos, currentPos = t.pixelPos, targetPos = target.position, speed = inst.species.projectileSpeed * 64f, projectileType = mv.projectileType, color = col, damage = res.damage, move = mv)
    }

    private fun selectMove(inst: TowerInstance, target: EnemyState): Move {
        val moves = inst.moves.map { it.move }.filter { it.category != MoveCategory.STATUS }
        if (moves.isEmpty()) return Move(id = 0, name = "Struggle", type = PokemonType.NORMAL, category = MoveCategory.PHYSICAL, power = 50, accuracy = 100, pp = 1, flags = setOf(MoveFlag.CONTACT))
        val tTypes = getSpeciesById(target.speciesId)?.types ?: listOf(PokemonType.NORMAL)
        val scored = moves.map { m -> val te = TypeChart.getEffectiveness(m.type, tTypes); val bd = m.power ?: 0; val stab = if (inst.currentTypes.contains(m.type)) 1.5 else 1.0; m to bd * te * stab }
        return scored.maxByOrNull { it.second }?.first ?: moves.first()
    }

    private fun createEnemyInstance(e: EnemyState, state: GameState): EnemyInstance {
        val sp = getSpeciesById(e.speciesId)!!
        val st = StatCalculator.calculateStats(sp.baseStats, IVs.ZERO, EVs.ZERO, e.level, Nature.HARDY)
        return EnemyInstance(sp, e.level, IVs.ZERO, EVs.ZERO, Nature.HARDY, Abilities.NO_ABILITY, sp.types, e.currentHP, e.maxHP, st.defense, st.specialDefense)
    }

    private fun updateProjectiles(state: GameState, dt: Float): GameState {
        var projs = state.projectiles.toMutableMap()
        var enemies = state.enemies.toMutableMap()
        var dmgNums = state.damageNumbers.toMutableList()
        var parts = state.particles.toMutableList()
        for ((id, p) in state.projectiles) {
            var np = p.copy(elapsed = p.elapsed + dt, currentPos = moveProjectile(p, dt))
            val t = enemies[p.targetId]
            if (t != null && np.isArrived) {
                val nt = t.copy(currentHP = max(0, t.currentHP - p.damage))
                enemies[p.targetId] = nt
                dmgNums.add(DamageNumber(UUID.randomUUID().toString(), t.position, p.damage, false, Effectiveness.NEUTRAL))
                parts.addAll(spawnHitParticles(t.position, p.color, p.move.type))
                projs.remove(id)
            } else if (np.elapsed > 5f) projs.remove(id) else projs[id] = np
        }
        return state.copy(projectiles = projs, enemies = enemies, damageNumbers = dmgNums, particles = parts)
    }

    private fun moveProjectile(p: ProjectileState, dt: Float): FloatPos {
        val to = p.targetPos - p.currentPos
        val d = to.distanceTo(FloatPos(0f,0f))
        val md = p.speed * dt
        return if (d <= md) p.targetPos else p.currentPos + (to / d) * md
    }

    private fun updateStatusEffects(s: GameState, dt: Float): GameState = s
    private fun updateDamageNumbers(s: GameState, dt: Float): GameState = s.copy(damageNumbers = s.damageNumbers.filter { it.lifetime < it.maxLifetime }.map { it.copy(lifetime = it.lifetime + dt) })
    private fun updateParticles(s: GameState, dt: Float): GameState = s.copy(particles = s.particles.filter { it.lifetime < it.maxLifetime }.map { it.copy(lifetime = it.lifetime + dt, position = it.position + it.velocity * dt) })

    private fun spawnHitParticles(pos: FloatPos, color: Int, type: PokemonType): List<Particle> = (0..7).map { i -> val a = (2 * Math.PI * i / 8).toFloat(); val sp = 100f + Random.nextFloat() * 50f; Particle(UUID.randomUUID().toString(), pos, FloatPos(kotlin.math.cos(a) * sp, kotlin.math.sin(a) * sp), color, 4f + Random.nextFloat() * 4f, type = ParticleType.SPARK) }

    private fun checkWinLose(s: GameState): GameState {
        if (s.player.lives <= 0) return s.copy(isGameOver = true, isVictory = false)
        if (s.currentWave >= s.map.waves.size && s.enemies.isEmpty() && s.spawnQueue.isEmpty()) return s.copy(isGameOver = true, isVictory = true)
        return s
    }

    private fun checkEvolution(inst: TowerInstance): TowerInstance {
        for (evo in inst.species.evolutionChain.getEvolutionsFrom(inst.species.id)) {
            if (canEvolve(inst, evo)) return inst.copy(species = getSpeciesById(evo.toSpeciesId)!!)
        }
        return inst
    }
    private fun canEvolve(inst: TowerInstance, evo: EvolutionLink): Boolean = when (evo.trigger) { EvolutionTrigger.LEVEL_UP -> inst.level >= (evo.triggerValue?.toIntOrNull() ?: 0); EvolutionTrigger.FRIENDSHIP -> inst.friendship >= (evo.minHappiness ?: 220); else -> false }
    private fun learnNewMoves(inst: TowerInstance, lvl: Int): List<MoveSlot> { val nm = inst.species.learnset.getLevelUpMoves(lvl).filter { it.level == lvl }.map { MoveSlot(getMoveById(it.moveId)!!, it.moveId, 0) }; var cur = inst.moves.toMutableList(); for (m in nm) { if (cur.size < 4) cur.add(m) else cur[0] = m }; return cur }

    private fun getSpeciesById(id: Int): PokemonSpecies? = null
    private fun getMoveById(id: Int): Move? = null
    private fun getTypeColor(t: PokemonType): Int = when (t) { PokemonType.NORMAL -> 0xFFA8A878; PokemonType.FIGHTING -> 0xFFC03028; PokemonType.FLYING -> 0xFFA890F0; PokemonType.POISON -> 0xFFA040A0; PokemonType.GROUND -> 0xFFE0C068; PokemonType.ROCK -> 0xFFB8A038; PokemonType.BUG -> 0xFFA8B820; PokemonType.GHOST -> 0xFF705898; PokemonType.STEEL -> 0xFFB8B8D0; PokemonType.FIRE -> 0xFFF08030; PokemonType.WATER -> 0xFF6890F0; PokemonType.GRASS -> 0xFF78C850; PokemonType.ELECTRIC -> 0xFFF8D030; PokemonType.PSYCHIC -> 0xFFF85888; PokemonType.ICE -> 0xFF98D8D8; PokemonType.DRAGON -> 0xFF7038F8; PokemonType.DARK -> 0xFF705848; PokemonType.FAIRY -> 0xFFEE99AC; else -> 0xFFFFFFFF }
}