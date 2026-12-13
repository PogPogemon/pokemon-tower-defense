package com.pokemontd.presentation.game

import android.graphics.Color
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawCircle
import androidx.compose.ui.graphics.drawscope.drawLine
import androidx.compose.ui.graphics.drawscope.drawRect
import androidx.compose.ui.graphics.drawscope.drawText
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pokemontd.domain.game.DamageNumber
import com.pokemontd.domain.game.EnemyState
import com.pokemontd.domain.game.FloatPos
import com.pokemontd.domain.game.GameSpeed
import com.pokemontd.domain.game.GridPos
import com.pokemontd.domain.game.MapData
import com.pokemontd.domain.game.Particle
import com.pokemontd.domain.game.ProjectileState
import com.pokemontd.domain.game.TowerState
import com.pokemontd.domain.game.TILE_SIZE
import com.pokemontd.ui.theme.PokemonTDTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val gameState = uiState.gameState
    
    var cameraOffset by remember { mutableStateOf(FloatPos(0f, 0f)) }
    var cameraZoom by remember { mutableStateOf(1f) }
    
    val map = gameState.map
    val tileSize = TILE_SIZE * cameraZoom
    
    // World bounds
    val worldWidth = map.width * TILE_SIZE
    val worldHeight = map.height * TILE_SIZE
    
    Box(modifier = Modifier.fillMaxSize()) {
        // Game Canvas
        GameCanvas(
            modifier = Modifier.fillMaxSize(),
            gameState = gameState,
            cameraOffset = cameraOffset,
            cameraZoom = cameraZoom,
            onTap = { worldX, worldY ->
                viewModel.onTap(worldX, worldY)
            },
            onDragStart = { worldX, worldY ->
                viewModel.onDragStart(worldX, worldY)
            },
            onDragMove = { worldX, worldY ->
                viewModel.onDragMove(worldX, worldY)
            },
            onDragEnd = {
                viewModel.onDragEnd()
            },
            onPan = { dx, dy ->
                cameraOffset = FloatPos(
                    (cameraOffset.x - dx / cameraZoom).coerceIn(-worldWidth, worldWidth),
                    (cameraOffset.y - dy / cameraZoom).coerceIn(-worldHeight, worldHeight)
                )
            },
            onZoom = { zoomFactor, centerX, centerY ->
                val oldZoom = cameraZoom
                val newZoom = (cameraZoom * zoomFactor).coerceIn(0.5f, 2.5f)
                cameraZoom = newZoom
                // Adjust offset to zoom around center point - use OLD zoom for calculation
                cameraOffset = FloatPos(
                    cameraOffset.x + (centerX / oldZoom - centerX / newZoom),
                    cameraOffset.y + (centerY / oldZoom - centerY / newZoom)
                )
            }
        )
        
        // UI Overlay
        GameUIOverlay(
            uiState = uiState,
            onSpeedChanged = { speed -> viewModel.onSpeedChanged(speed) },
            onPause = { viewModel.onPause() },
            onResume = { viewModel.onResume() },
            onNextWave = { viewModel.onNextWave() },
            onExit = onExit
        )
        
        // Tower Placement Menu
        if (uiState.showTowerMenu) {
            TowerPlacementMenu(
                onTowerSelected = { speciesId ->
                    viewModel.onSelectTower(speciesId)
                },
                onDismiss = { /* handled by viewModel */ }
            )
        }
        
        // Tower Upgrade Menu
        uiState.showUpgradeMenu?.let { towerId ->
            TowerUpgradeMenu(
                towerId = towerId,
                onUpgrade = { /* viewModel.onUpgradeTower */ },
                onSell = { /* viewModel.onSellTower */ },
                onDismiss = { /* handled by viewModel */ }
            )
        }
        
        // Game Over / Victory Overlay
        if (uiState.isGameOver) {
            GameOverOverlay(
                isVictory = uiState.isVictory,
                onRestart = { /* viewModel.startLevel */ },
                onExit = onExit
            )
        }
    }
}

@Composable
fun GameCanvas(
    modifier: Modifier,
    gameState: com.pokemontd.domain.game.GameState,
    cameraOffset: FloatPos,
    cameraZoom: Float,
    onTap: (Float, Float) -> Unit,
    onDragStart: (Float, Float) -> Unit,
    onDragMove: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onPan: (Float, Float) -> Unit,
    onZoom: (Float, Float, Float) -> Unit
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { offset ->
                        val worldX = (offset.x - cameraOffset.x * cameraZoom) / cameraZoom
                        val worldY = (offset.y - cameraOffset.y * cameraZoom) / cameraZoom
                        onTap(worldX, worldY)
                    },
                    onDoubleTap = { offset ->
                        // Double tap to zoom
                    }
                )
                detectDragGestures(
                    onDragStart = { offset ->
                        onDragStart(offset.x, offset.y)
                    },
                    onDrag = { change ->
                        val dx = change.positionChange().x
                        val dy = change.positionChange().y
                        onPan(dx, dy)
                    },
                    onDragEnd = {
                        onDragEnd()
                    }
                )
                detectTransformGestures(
                    onGesture = { _, _, zoom, _ ->
                        onZoom(zoom, 0f, 0f) // Simplified
                    }
                )
            }
            .background(ComposeColor(0xFF0D1B2A)) // Dark background
    ) {
        val width = size.width
        val height = size.height
        val tileSize = TILE_SIZE * cameraZoom
        
        // Translate canvas for camera
        translate(-cameraOffset.x * cameraZoom, -cameraOffset.y * cameraZoom)
        scale(cameraZoom, cameraZoom)
        
        // Draw grid
        drawGrid(width, height, tileSize)
        
        // Draw path
        drawPath(gameState.map, tileSize)
        
        // Draw buildable tiles highlight
        drawBuildableTiles(gameState.map, tileSize)
        
        // Draw towers
        gameState.towers.values.forEach { tower ->
            drawTower(tower, tileSize, gameState)
        }
        
        // Draw enemies
        gameState.enemies.values.forEach { enemy ->
            drawEnemy(enemy, tileSize)
        }
        
        // Draw projectiles
        gameState.projectiles.values.forEach { projectile ->
            drawProjectile(projectile)
        }
        
        // Draw damage numbers
        gameState.damageNumbers.forEach { dmg ->
            drawDamageNumber(dmg)
        }
        
        // Draw particles
        gameState.particles.forEach { particle ->
            drawParticle(particle)
        }
    }
}

private fun DrawScope.drawGrid(width: Float, height: Float, tileSize: Float) {
    val cols = (width / tileSize).toInt() + 2
    val rows = (height / tileSize).toInt() + 2
    
    val paint = Paint().apply {
        color = ComposeColor(0xFF1A2A3A)
        style = androidx.compose.ui.graphics.Paint.Style.Stroke
        strokeWidth = 0.5f
    }
    
    for (x in 0..cols) {
        drawLine(paint, Offset(x * tileSize, 0f), Offset(x * tileSize, rows * tileSize))
    }
    for (y in 0..rows) {
        drawLine(paint, Offset(0f, y * tileSize), Offset(cols * tileSize, y * tileSize))
    }
}

private fun DrawScope.drawPath(map: MapData, tileSize: Float) {
    val pathNodes = map.pathNodes
    if (pathNodes.size < 2) return
    
    val paint = Paint().apply {
        color = ComposeColor(0xFF3A5A7A)
        style = androidx.compose.ui.graphics.Paint.Style.Fill
    }
    
    val pathPaint = Paint().apply {
        color = ComposeColor(0xFF2A4A6A)
        style = androidx.compose.ui.graphics.Paint.Style.Stroke
        strokeWidth = tileSize * 0.8f
        strokeCap = androidx.compose.ui.graphics.Paint.Cap.Round
    }
    
    // Draw path as connected rectangles
    for (i in 0 until pathNodes.size - 1) {
        val start = pathNodes[i]
        val end = pathNodes[i + 1]
        
        val sx = start.x * tileSize
        val sy = start.y * tileSize
        val ex = end.x * tileSize
        val ey = end.y * tileSize
        
        // Draw line between centers
        drawLine(pathPaint, Offset(sx + tileSize/2, sy + tileSize/2), Offset(ex + tileSize/2, ey + tileSize/2))
    }
    
    // Draw nodes
    pathNodes.forEach { node ->
        val cx = node.x * tileSize + tileSize / 2
        val cy = node.y * tileSize + tileSize / 2
        drawCircle(paint, Offset(cx, cy), tileSize * 0.4f)
    }
}

private fun DrawScope.drawBuildableTiles(map: MapData, tileSize: Float) {
    // Subtle highlight for buildable tiles
    val paint = Paint().apply {
        color = ComposeColor(0x1AFFFFFF)
        style = androidx.compose.ui.graphics.Paint.Style.Fill
    }
    
    map.buildableTiles.forEach { tile ->
        val x = tile.x * tileSize
        val y = tile.y * tileSize
        drawRect(paint, Rect(x + 2, y + 2, x + tileSize - 2, y + tileSize - 2))
    }
}

private fun DrawScope.drawTower(tower: TowerState, tileSize: Float, gameState: com.pokemontd.domain.game.GameState) {
    val pos = tower.pixelPos
    val cx = pos.x
    val cy = pos.y
    val range = tower.range
    
    // Range indicator (when selected or placing)
    val rangePaint = Paint().apply {
        color = ComposeColor(0x22FFFFFF)
        style = androidx.compose.ui.graphics.Paint.Style.Fill
    }
    drawCircle(rangePaint, Offset(cx, cy), range)
    
    // Range outline
    val rangeOutlinePaint = Paint().apply {
        color = ComposeColor(0x88FFFFFF)
        style = androidx.compose.ui.graphics.Paint.Style.Stroke
        strokeWidth = 1f
    }
    drawCircle(rangeOutlinePaint, Offset(cx, cy), range)
    
    // Tower base
    val basePaint = Paint().apply {
        color = ComposeColor(0xFF4A4A6A)
        style = androidx.compose.ui.graphics.Paint.Style.Fill
    }
    drawCircle(basePaint, Offset(cx, cy), tileSize * 0.4f)
    
    // Tower sprite placeholder (colored circle based on type)
    val typeColor = getPrimaryTypeColor(tower.instance.currentTypes)
    val spritePaint = Paint().apply {
        color = ComposeColor(typeColor)
        style = androidx.compose.ui.graphics.Paint.Style.Fill
    }
    drawCircle(spritePaint, Offset(cx, cy), tileSize * 0.35f)
    
    // Tower border
    val borderPaint = Paint().apply {
        color = ComposeColor(0xFFFFFFFF)
        style = androidx.compose.ui.graphics.Paint.Style.Stroke
        strokeWidth = 2f
    }
    drawCircle(borderPaint, Offset(cx, cy), tileSize * 0.35f)
    
    // Level indicator
    drawText(
        text = "L${tower.instance.level}",
        x = cx - tileSize * 0.1f,
        y = cy + tileSize * 0.15f,
        fontSize = 12f,
        color = ComposeColor(0xFFFFFFFF),
        style = androidx.compose.ui.text.TextStyle(fontWeight = FontWeight.Bold)
    )
    
    // Attack cooldown indicator
    if (tower.attackCooldown > 0) {
        val cooldownPaint = Paint().apply {
            color = ComposeColor(0x88FF4444)
            style = androidx.compose.ui.graphics.Paint.Style.Stroke
            strokeWidth = 3f
            strokeCap = androidx.compose.ui.graphics.Paint.Cap.Round
        }
        val progress = 1f - tower.attackCooldown / tower.maxCooldown
        val sweep = 360f * progress
        drawArc(
            brush = androidx.compose.ui.graphics.SolidColor(ComposeColor(0x88FF4444)),
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(cx - tileSize * 0.45f, cy - tileSize * 0.45f),
            size = Size(tileSize * 0.9f, tileSize * 0.9f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
        )
    }
}

private fun DrawScope.drawEnemy(enemy: EnemyState, tileSize: Float) {
    val pos = enemy.position
    val cx = pos.x
    val cy = pos.y
    val size = tileSize * 0.6f
    
    // Enemy body
    val typeColor = getPrimaryTypeColor(getEnemyTypes(enemy.speciesId))
    val bodyPaint = Paint().apply {
        color = ComposeColor(typeColor)
        style = androidx.compose.ui.graphics.Paint.Style.Fill
    }
    drawCircle(bodyPaint, Offset(cx, cy), size * 0.5f)
    
    // Border
    val borderPaint = Paint().apply {
        color = if (enemy.isBoss) ComposeColor(0xFFFFD700) else ComposeColor(0xFFFFFFFF)
        style = androidx.compose.ui.graphics.Paint.Style.Stroke
        strokeWidth = if (enemy.isBoss) 3f else 2f
    }
    drawCircle(borderPaint, Offset(cx, cy), size * 0.5f)
    
    // HP bar
    val hpPercent = enemy.hpPercent
    val barWidth = size * 1.2f
    val barHeight = 4f
    val barX = cx - barWidth / 2
    val barY = cy - size * 0.7f
    
    // Background
    val bgPaint = Paint().apply {
        color = ComposeColor(0xFF333333)
        style = androidx.compose.ui.graphics.Paint.Style.Fill
    }
    drawRect(bgPaint, Rect(barX, barY, barX + barWidth, barY + barHeight))
    
    // Foreground
    val hpColor = when {
        hpPercent > 0.6 -> ComposeColor(0xFF4CAF50)
        hpPercent > 0.3 -> ComposeColor(0xFFFF9800)
        else -> ComposeColor(0xFFF44336)
    }
    val fgPaint = Paint().apply {
        color = hpColor
        style = androidx.compose.ui.graphics.Paint.Style.Fill
    }
    drawRect(fgPaint, Rect(barX, barY, barX + barWidth * hpPercent, barY + barHeight))
    
    // Boss indicator
    if (enemy.isBoss) {
        drawText(
            text = "BOSS",
            x = cx - 20f,
            y = barY - 16f,
            fontSize = 10f,
            color = ComposeColor(0xFFFFD700),
            style = androidx.compose.ui.text.TextStyle(fontWeight = FontWeight.Bold)
        )
    }
}

private fun DrawScope.drawProjectile(projectile: ProjectileState) {
    val pos = projectile.currentPos
    val cx = pos.x
    val cy = pos.y
    
    val color = ComposeColor(projectile.color)
    val paint = Paint().apply {
        color = color
        style = androidx.compose.ui.graphics.Paint.Style.Fill
    }
    
    when (projectile.projectileType) {
        com.pokemontd.domain.game.ProjectileType.BASIC, 
        com.pokemontd.domain.game.ProjectileType.BALL,
        com.pokemontd.domain.game.ProjectileType.BULLET -> {
            drawCircle(paint, Offset(cx, cy), 6f)
        }
        com.pokemontd.domain.game.ProjectileType.BEAM -> {
            // Draw line from start to current
            val startPaint = Paint().apply {
                color = color.copy(alpha = 0.5f)
                style = androidx.compose.ui.graphics.Paint.Style.Stroke
                strokeWidth = 4f
            }
            drawLine(startPaint, Offset(projectile.startPos.x, projectile.startPos.y), Offset(cx, cy))
        }
        com.pokemontd.domain.game.ProjectileType.ARC -> {
            drawCircle(paint, Offset(cx, cy), 5f)
        }
        else -> {
            drawCircle(paint, Offset(cx, cy), 5f)
        }
    }
    
    // Trail effect
    val trailPaint = Paint().apply {
        color = color.copy(alpha = 0.3f)
        style = androidx.compose.ui.graphics.Paint.Style.Fill
    }
    drawCircle(trailPaint, Offset(cx, cy), 3f)
}

private fun DrawScope.drawDamageNumber(dmg: DamageNumber) {
    val pos = dmg.position
    val alpha = (1f - dmg.lifetime / dmg.maxLifetime).coerceIn(0f, 1f)
    val yOffset = -dmg.lifetime * 30f
    
    val color = when (dmg.effectiveness) {
        com.pokemontd.data.pokemon.Effectiveness.SUPER_EFFECTIVE_2X,
        com.pokemontd.data.pokemon.Effectiveness.SUPER_EFFECTIVE_4X -> ComposeColor(0xFFFF4444)
        com.pokemontd.data.pokemon.Effectiveness.NOT_VERY_EFFECTIVE_2X,
        com.pokemontd.data.pokemon.Effectiveness.NOT_VERY_EFFECTIVE_4X -> ComposeColor(0xFF888888)
        com.pokemontd.data.pokemon.Effectiveness.IMMUNE -> ComposeColor(0xFF888888)
        else -> ComposeColor(0xFFFFFFFF)
    }.copy(alpha = alpha)
    
    val text = if (dmg.isCritical) "CRIT ${dmg.amount}!" else dmg.amount.toString()
    
    drawText(
        text = text,
        x = pos.x - text.length * 4f,
        y = pos.y + yOffset,
        fontSize = if (dmg.isCritical) 18f else 14f,
        color = color,
        style = androidx.compose.ui.text.TextStyle(fontWeight = FontWeight.Bold)
    )
}

private fun DrawScope.drawParticle(particle: Particle) {
    val pos = particle.position
    val alpha = (1f - particle.lifetime / particle.maxLifetime).coerceIn(0f, 1f)
    val color = ComposeColor(particle.color).copy(alpha = alpha)
    
    val paint = Paint().apply {
        color = color
        style = androidx.compose.ui.graphics.Paint.Style.Fill
    }
    
    val size = particle.size * alpha
    drawCircle(paint, Offset(pos.x, pos.y), size)
}

private fun getPrimaryTypeColor(types: List<com.pokemontd.data.pokemon.PokemonType>): Int {
    return when (types.firstOrNull()) {
        com.pokemontd.data.pokemon.PokemonType.NORMAL -> 0xFFA8A878
        com.pokemontd.data.pokemon.PokemonType.FIGHTING -> 0xFFC03028
        com.pokemontd.data.pokemon.PokemonType.FLYING -> 0xFFA890F0
        com.pokemontd.data.pokemon.PokemonType.POISON -> 0xFFA040A0
        com.pokemontd.data.pokemon.PokemonType.GROUND -> 0xFFE0C068
        com.pokemontd.data.pokemon.PokemonType.ROCK -> 0xFFB8A038
        com.pokemontd.data.pokemon.PokemonType.BUG -> 0xFFA8B820
        com.pokemontd.data.pokemon.PokemonType.GHOST -> 0xFF705898
        com.pokemontd.data.pokemon.PokemonType.STEEL -> 0xFFB8B8D0
        com.pokemontd.data.pokemon.PokemonType.FIRE -> 0xFFF08030
        com.pokemontd.data.pokemon.PokemonType.WATER -> 0xFF6890F0
        com.pokemontd.data.pokemon.PokemonType.GRASS -> 0xFF78C850
        com.pokemontd.data.pokemon.PokemonType.ELECTRIC -> 0xFFF8D030
        com.pokemontd.data.pokemon.PokemonType.PSYCHIC -> 0xFFF85888
        com.pokemontd.data.pokemon.PokemonType.ICE -> 0xFF98D8D8
        com.pokemontd.data.pokemon.PokemonType.DRAGON -> 0xFF7038F8
        com.pokemontd.data.pokemon.PokemonType.DARK -> 0xFF705848
        com.pokemontd.data.pokemon.PokemonType.FAIRY -> 0xFFEE99AC
        else -> 0xFFFFFFFF
    }
}

private fun getEnemyTypes(speciesId: Int): List<com.pokemontd.data.pokemon.PokemonType> {
    // Placeholder - would come from repository
    return listOf(com.pokemontd.data.pokemon.PokemonType.NORMAL)
}

// ========================================================================
// UI OVERLAY COMPONENTS
// ========================================================================

@Composable
fun GameUIOverlay(
    uiState: GameUiState,
    onSpeedChanged: (GameSpeed) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onNextWave: () -> Unit,
    onExit: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Bar
        TopBar(
            wave = uiState.currentWave,
            totalWaves = uiState.totalWaves,
            currency = uiState.currency,
            lives = uiState.lives,
            speed = uiState.speed,
            onSpeedChanged = onSpeedChanged,
            onPause = onPause,
            onResume = onResume,
            onNextWave = onNextWave,
            onExit = onExit
        )
        
        // Bottom Bar
        BottomBar(
            selectedTower = uiState.selectedTowerSpeciesId,
            onTowerSelected = { /* Show tower menu */ }
        )
    }
}

@Composable
fun TopBar(
    wave: Int,
    totalWaves: Int,
    currency: Int,
    lives: Int,
    speed: GameSpeed,
    onSpeedChanged: (GameSpeed) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onNextWave: () -> Unit,
    onExit: () -> Unit
) {
    androidx.compose.material3.TopAppBar(
        modifier = Modifier.fillMaxWidth(),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Wave $wave / $totalWaves",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                )
                
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Currency
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.layout.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.AttachMoney,
                            contentDescription = "Currency"
                        )
                        Text(
                            text = "$currency",
                            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.primary
                        )
                    }
                    
                    // Lives
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.layout.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Favorite,
                            contentDescription = "Lives",
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "$lives",
                            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.tertiary
                        )
                    }
                    
                    // Speed control
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { onSpeedChanged(GameSpeed.NORMAL) }) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.Speed,
                                contentDescription = "1x",
                                tint = if (speed == GameSpeed.NORMAL) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onSpeedChanged(GameSpeed.FAST) }) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.Forward10,
                                contentDescription = "2x",
                                tint = if (speed == GameSpeed.FAST) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onSpeedChanged(GameSpeed.FASTEST) }) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.FastForward,
                                contentDescription = "3x",
                                tint = if (speed == GameSpeed.FASTEST) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        actions = {
            IconButton(onClick = onExit) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Close,
                    contentDescription = "Exit"
                )
            }
        },
        colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
        )
    )
}

@Composable
fun BottomBar(
    selectedTower: Int?,
    onTowerSelected: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        elevation = 8.dp,
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Towers",
                style = androidx.compose.material3.MaterialTheme.typography.titleMedium
            )
            
            // Quick tower slots (would be populated from unlocked towers)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(25, 4, 7, 1, 133).forEach { speciesId -> // Pikachu, Charmander, Squirtle, Bulbasaur, Eevee
                    TowerQuickSlot(
                        speciesId = speciesId,
                        isSelected = selectedTower == speciesId,
                        onClick = { onTowerSelected(speciesId) }
                    )
                }
            }
        }
    }
}

@Composable
fun TowerQuickSlot(
    speciesId: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val color = getSpeciesColor(speciesId)
    
    androidx.compose.material3.Surface(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                color = if (isSelected) color.copy(alpha = 0.3f) else color.copy(alpha = 0.1f),
                shape = RoundedCornerShape(12.dp)
            )
            .border(if (isSelected) 3.dp else 1.dp, if (isSelected) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                androidx.compose.foundation.gestures.detectTapGestures(onTap = onClick)
            }
    ) {
        // Placeholder for sprite
        androidx.compose.foundation.Box(
            modifier = Modifier
                .fillMaxSize()
                .background(color.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
        ) {
            Text(
                text = "#$speciesId",
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.TextAlign.Center
            )
        }
    }
}

private fun getSpeciesColor(speciesId: Int): Int {
    // Simplified - would map to actual type color
    return when (speciesId % 18) {
        0 -> 0xFFA8A878 // Normal
        1 -> 0xFFC03028 // Fighting
        2 -> 0xFFA890F0 // Flying
        3 -> 0xFFA040A0 // Poison
        4 -> 0xFFE0C068 // Ground
        5 -> 0xFFB8A038 // Rock
        6 -> 0xFFA8B820 // Bug
        7 -> 0xFF705898 // Ghost
        8 -> 0xFFB8B8D0 // Steel
        9 -> 0xFFF08030 // Fire
        10 -> 0xFF6890F0 // Water
        11 -> 0xFF78C850 // Grass
        12 -> 0xFFF8D030 // Electric
        13 -> 0xFFF85888 // Psychic
        14 -> 0xFF98D8D8 // Ice
        15 -> 0xFF7038F8 // Dragon
        16 -> 0xFF705848 // Dark
        17 -> 0xFFEE99AC // Fairy
        else -> 0xFFFFFFFF
    }
}

@Composable
fun TowerPlacementMenu(
    onTowerSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        elevation = 16.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Select Tower",
                style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
            
            // Grid of available towers
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(listOf(25, 4, 7, 1, 133, 16, 19, 21)) { speciesId ->
                    TowerQuickSlot(
                        speciesId = speciesId,
                        isSelected = false,
                        onClick = { onTowerSelected(speciesId) }
                    )
                }
            }
        }
    }
}

@Composable
fun TowerUpgradeMenu(
    towerId: String,
    onUpgrade: () -> Unit,
    onSell: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        elevation = 16.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Tower Options",
                style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onUpgrade, modifier = Modifier.weight(1f)) {
                    Text("Upgrade")
                }
                Button(onClick = onSell, modifier = Modifier.weight(1f), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.tertiaryContainer)) {
                    Text("Sell")
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    isVictory: Boolean,
    onRestart: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Dim background
        androidx.compose.foundation.Box(
            modifier = Modifier.fillMaxSize().background(ComposeColor(0xCC000000))
        )
        
        Card(
            modifier = Modifier.padding(32.dp).width(300.dp),
            elevation = 24.dp
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val textColor = if (isVictory) ComposeColor(0xFFFFFFFF) else ComposeColor(0xFF888888)
                val textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                )
                val text = if (isVictory) "VICTORY!" else "DEFEAT"
                Text(
                    text = text,
                    style = textStyle,
                    color = textColor
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(24.dp))
                
                // Button(
                //     onClick = onRestart,
                //     modifier = Modifier.fillMaxWidth(),
                //     content = { Text(if (isVictory) "Next Level" : "Retry") }
                // )
                // androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
                // 
                // OutlinedButton(
                //     onClick = onExit,
                //     modifier = Modifier.fillMaxWidth(),
                //     content = { Text("Main Menu") }
                // )
            }
        }
    }
}