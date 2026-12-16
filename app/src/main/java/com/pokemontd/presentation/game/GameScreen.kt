package com.pokemontd.presentation.game

import android.graphics.Color
import android.view.MotionEvent
import androidx.compose.foundation.Canvas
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
// import androidx.compose.ui.graphics.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pokemontd.domain.game.DmgNum
import com.pokemontd.domain.game.Enemy
import com.pokemontd.domain.game.FloatPos
import com.pokemontd.domain.game.GameSpd
import com.pokemontd.domain.game.GridPos
import com.pokemontd.domain.game.MapData
import com.pokemontd.domain.game.Particle
import com.pokemontd.domain.game.Projectile
import com.pokemontd.domain.game.Tower
import com.pokemontd.domain.game.TILE_SIZE
import com.pokemontd.domain.game.UiAction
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
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    // Show error screen if data is missing
    uiState.dataError?.let { error ->
        ErrorScreen(
            title = "Game Data Missing",
            message = error,
            onExit = onExit
        )
        return
    }
    
    val gameState = uiState.gameState
    
    var cameraOffset by remember { mutableStateOf(FloatPos(0f, 0f)) }
    var cameraZoom by remember { mutableStateOf(1f) }
    
    val map = gameState.map
    val tileSize = TILE_SIZE * cameraZoom
    
    // World bounds
    val worldWidth = map.w * TILE_SIZE
    val worldHeight = map.h * TILE_SIZE
    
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
            onPan = { dx, dy ->
                // dx, dy are already in screen coordinates (not divided by zoom)
                cameraOffset = FloatPos(
                    (cameraOffset.x - dx).coerceIn(-worldWidth, worldWidth),
                    (cameraOffset.y - dy).coerceIn(-worldHeight, worldHeight)
                )
            },
            onZoom = { zoomFactor, centerX, centerY ->
                val oldZoom = cameraZoom
                val newZoom = (cameraZoom * zoomFactor).coerceIn(0.5f, 2.5f)
                cameraZoom = newZoom
                // Adjust offset to zoom around pinch center (centroid) - keep world point under fingers fixed
                // world = screen / zoom + cameraOffset
                // centroid is in screen coordinates
                cameraOffset = FloatPos(
                    cameraOffset.x + centerX * (1f / oldZoom - 1f / newZoom),
                    cameraOffset.y + centerY * (1f / oldZoom - 1f / newZoom)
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
            onExit = onExit,
            onTowerSelected = { speciesId -> viewModel.onSelectTower(speciesId) }
        )
        
        // Tower Upgrade Menu
        uiState.showUpgradeMenu?.let { towerId ->
            TowerUpgradeMenu(
                towerId = towerId,
                onUpgrade = { viewModel.onUpgradeTower(uiState, towerId) },
                onSell = { viewModel.onSellTower(uiState, towerId) },
                onDismiss = { viewModel.onDismissUpgradeMenu() }
            )
        }
        
        // Game Over / Victory Overlay
        if (uiState.isGameOver) {
            GameOverOverlay(
                isVictory = uiState.isVictory,
                onRestart = { viewModel.onRestart() },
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
    onPan: (Float, Float) -> Unit,
    onZoom: (Float, Float, Float) -> Unit
) {
    // Create TextMeasurer for drawing text in Canvas
    val textMeasurer = rememberTextMeasurer()
    
    // Use rememberUpdatedState to capture latest camera values without recomposing
    val cameraOffsetRef = rememberUpdatedState(cameraOffset)
    val cameraZoomRef = rememberUpdatedState(cameraZoom)
    
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(ComposeColor(0xFF0D1B2A)) // Dark background
            // Tap gestures
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        val zoom = cameraZoomRef.value
                        val cameraOffset = cameraOffsetRef.value
                        // Inverse transform: screen -> world
                        // Canvas applies: translate(-cameraOffset * cameraZoom) then scale(cameraZoom) with pivot at center
                        // With pivot at center: screen = (world - cameraOffset) * zoom + center
                        // With pivot at Offset.Zero: screen = (world - cameraOffset) * zoom
                        // Inverse: world = screen / zoom + cameraOffset
                        val worldX = tapOffset.x / zoom + cameraOffset.x
                        val worldY = tapOffset.y / zoom + cameraOffset.y
                        onTap(worldX, worldY)
                    }
                )
            }
            // Pan and zoom gestures
            .pointerInput(Unit) {
                detectTransformGestures(
                    onGesture = { centroid, pan, zoom, _ ->
                        // Pan: move camera (pan is in screen coordinates, already divided by zoom in detectTransformGestures)
                        onPan(pan.x, pan.y)
                        // Zoom around pinch center (centroid is in screen coordinates)
                        onZoom(zoom, centroid.x, centroid.y)
                    }
                )
            }
    ) {
        val width = size.width
        val height = size.height
        // Use TILE_SIZE only inside the scaled block (zoom is applied by scale())
        val tileSize = TILE_SIZE
        
        // Translate canvas for camera
        translate(left = -cameraOffset.x * cameraZoom, top = -cameraOffset.y * cameraZoom) {
            scale(scaleX = cameraZoom, scaleY = cameraZoom, pivot = Offset.Zero) {
                // Draw grid
                drawGrid(width, height, tileSize)
                
                // Draw path
                drawPath(gameState.map, tileSize)
                
                // Draw buildable tiles highlight
                drawBuildableTiles(gameState.map, tileSize)
                
                // Draw towers
                gameState.tw.values.forEach { tower ->
                    drawTower(tower, tileSize, gameState, textMeasurer)
                }
                
                // Draw enemies
                gameState.en.values.forEach { enemy ->
                    drawEnemy(enemy, tileSize, textMeasurer)
                }
                
                // Draw projectiles
                gameState.prj.values.forEach { projectile ->
                    drawProjectile(projectile)
                }
                
                // Draw damage numbers
                gameState.dmgNums.forEach { dmg ->
                    drawDamageNumber(dmg, textMeasurer)
                }
                
                // Draw particles
                gameState.parts.forEach { particle ->
                    drawParticle(particle)
                }
            }
        }
    }
}

private fun DrawScope.drawGrid(width: Float, height: Float, tileSize: Float) {
    val cols = (width / tileSize).toInt() + 2
    val rows = (height / tileSize).toInt() + 2
    
    val gridColor = ComposeColor(0xFF1A2A3A)
    
    for (x in 0..cols) {
        drawLine(
            color = gridColor,
            start = Offset(x * tileSize, 0f),
            end = Offset(x * tileSize, rows * tileSize),
            strokeWidth = 0.5f
        )
    }
    for (y in 0..rows) {
        drawLine(
            color = gridColor,
            start = Offset(0f, y * tileSize),
            end = Offset(cols * tileSize, y * tileSize),
            strokeWidth = 0.5f
        )
    }
}

private fun DrawScope.drawPath(map: MapData, tileSize: Float) {
    val pathNodes = map.pn
    if (pathNodes.size < 2) return
    
    val nodeColor = ComposeColor(0xFF3A5A7A)
    val pathColor = ComposeColor(0xFF2A4A6A)
    
    // Draw path as connected lines
    for (i in 0 until pathNodes.size - 1) {
        val start = pathNodes[i]
        val end = pathNodes[i + 1]
        
        val sx = start.x * tileSize
        val sy = start.y * tileSize
        val ex = end.x * tileSize
        val ey = end.y * tileSize
        
        // Draw line between centers
        drawLine(
            color = pathColor,
            start = Offset(sx + tileSize/2, sy + tileSize/2),
            end = Offset(ex + tileSize/2, ey + tileSize/2),
            strokeWidth = tileSize * 0.8f,
            cap = StrokeCap.Round
        )
    }
    
    // Draw nodes
    pathNodes.forEach { node ->
        val cx = node.x * tileSize + tileSize / 2
        val cy = node.y * tileSize + tileSize / 2
        drawCircle(
            color = nodeColor,
            center = Offset(cx, cy),
            radius = tileSize * 0.4f
        )
    }
}

private fun DrawScope.drawBuildableTiles(map: MapData, tileSize: Float) {
    // Subtle highlight for buildable tiles
    val paintColor = ComposeColor(0x1AFFFFFF)
    
    map.bt.forEach { tile ->
        val x = tile.x * tileSize
        val y = tile.y * tileSize
        drawRect(
            color = paintColor,
            topLeft = Offset(x + 2, y + 2),
            size = Size(tileSize - 4, tileSize - 4)
        )
    }
}

private fun DrawScope.drawTower(tower: Tower, tileSize: Float, gameState: com.pokemontd.domain.game.GameState, textMeasurer: TextMeasurer) {
    val pos = tower.pp
    val cx = pos.x
    val cy = pos.y
    val range = tower.rng
    
    // Range indicator
    drawCircle(
        color = ComposeColor(0x22FFFFFF.toInt()),
        center = Offset(cx, cy),
        radius = range
    )
    
    // Range outline
    drawCircle(
        color = ComposeColor(0x88FFFFFF.toInt()),
        center = Offset(cx, cy),
        radius = range,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f)
    )
    
    // Tower base
    drawCircle(
        color = ComposeColor(0xFF4A4A6A.toInt()),
        center = Offset(cx, cy),
        radius = tileSize * 0.4f
    )
    
    // Tower sprite placeholder (colored circle based on type)
    val typeColor = getPrimaryTypeColor(tower.inst.cTypes)
    drawCircle(
        color = ComposeColor(typeColor),
        center = Offset(cx, cy),
        radius = tileSize * 0.35f
    )
    
    // Tower border
    drawCircle(
        color = ComposeColor(0xFFFFFFFF.toInt()),
        center = Offset(cx, cy),
        radius = tileSize * 0.35f,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
    )
    
    // Level indicator
    val levelTextLayout = textMeasurer.measure("L${tower.inst.lvl}", TextStyle(
        fontSize = 12.sp,
        color = ComposeColor(0xFFFFFFFF.toInt()),
        fontWeight = FontWeight.Bold
    ))
    drawText(levelTextLayout, topLeft = Offset(cx - tileSize * 0.1f, cy + tileSize * 0.15f))
    
    // Attack cooldown indicator
    if (tower.cd > 0) {
        val progress = 1f - tower.cd / tower.maxCd
        val sweep = 360f * progress
        drawArc(
            brush = androidx.compose.ui.graphics.SolidColor(ComposeColor(0x88FF4444.toInt())),
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(cx - tileSize * 0.45f, cy - tileSize * 0.45f),
            size = Size(tileSize * 0.9f, tileSize * 0.9f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
        )
    }
}

private fun DrawScope.drawEnemy(enemy: Enemy, tileSize: Float, textMeasurer: TextMeasurer) {
    val pos = enemy.pos
    val cx = pos.x
    val cy = pos.y
    val size = tileSize * 0.6f
    
    // Enemy body - use species ID for color since types not available in Enemy model
    val typeColor = getEnemyTypeColor(enemy.spId)
    drawCircle(
        color = ComposeColor(typeColor),
        center = Offset(cx, cy),
        radius = size * 0.5f
    )
    
    // Border
    val borderColor = if (enemy.boss) ComposeColor(0xFFFFD700.toInt()) else ComposeColor(0xFFFFFFFF.toInt())
    drawCircle(
        color = borderColor,
        center = Offset(cx, cy),
        radius = size * 0.5f,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = if (enemy.boss) 3f else 2f)
    )
    
    // HP bar
    val hpPercent = enemy.hpPct
    val barWidth = size * 1.2f
    val barHeight = 4f
    val barX = cx - barWidth / 2
    val barY = cy - size * 0.7f
    
    // Background
    drawRect(
        color = ComposeColor(0xFF333333.toInt()),
        topLeft = Offset(barX, barY),
        size = Size(barWidth, barHeight)
    )
    
    // Foreground
    val hpColor = when {
        hpPercent > 0.6 -> ComposeColor(0xFF4CAF50.toInt())
        hpPercent > 0.3 -> ComposeColor(0xFFFF9800.toInt())
        else -> ComposeColor(0xFFF44336.toInt())
    }
    drawRect(
        color = hpColor,
        topLeft = Offset(barX, barY),
        size = Size(barWidth * hpPercent, barHeight)
    )
    
    // Boss indicator
    if (enemy.boss) {
        val bossTextLayout = textMeasurer.measure("BOSS", TextStyle(
            fontSize = 10.sp,
            color = ComposeColor(0xFFFFD700.toInt()),
            fontWeight = FontWeight.Bold
        ))
        drawText(bossTextLayout, topLeft = Offset(cx - 20f, barY - 16f))
    }
}

private fun getEnemyTypeColor(spId: Int): Int {
    // Simple color mapping based on species ID
    return when (spId % 18) {
        0 -> 0xFFA8A878.toInt()  // Normal
        1 -> 0xFFC03028.toInt()  // Fighting
        2 -> 0xFFA890F0.toInt()  // Flying
        3 -> 0xFFA040A0.toInt()  // Poison
        4 -> 0xFFE0C068.toInt()  // Ground
        5 -> 0xFFB8A038.toInt()  // Rock
        6 -> 0xFFA8B820.toInt()  // Bug
        7 -> 0xFF705898.toInt()  // Ghost
        8 -> 0xFFB8B8D0.toInt()  // Steel
        9 -> 0xFFF08030.toInt()  // Fire
        10 -> 0xFF6890F0.toInt() // Water
        11 -> 0xFF78C850.toInt() // Grass
        12 -> 0xFFF8D030.toInt() // Electric
        13 -> 0xFFF85888.toInt() // Psychic
        14 -> 0xFF98D8D8.toInt() // Ice
        15 -> 0xFF7038F8.toInt() // Dragon
        16 -> 0xFF705848.toInt() // Dark
        17 -> 0xFFEE99AC.toInt() // Fairy
        else -> 0xFFFFFFFF.toInt()
    }
}

private fun DrawScope.drawProjectile(projectile: Projectile) {
    val pos = projectile.pos
    val cx = pos.x
    val cy = pos.y
    
    val color = ComposeColor(projectile.col)
    
    when (projectile.type) {
        com.pokemontd.domain.game.ProjectileType.BASIC, 
        com.pokemontd.domain.game.ProjectileType.BALL,
        com.pokemontd.domain.game.ProjectileType.BULLET -> {
            drawCircle(color = color, center = Offset(cx, cy), radius = 6f)
        }
        com.pokemontd.domain.game.ProjectileType.BEAM -> {
            // Draw line from start to current
            drawLine(
                color = color.copy(alpha = 0.5f),
                start = Offset(projectile.start.x, projectile.start.y),
                end = Offset(cx, cy),
                strokeWidth = 4f
            )
        }
        com.pokemontd.domain.game.ProjectileType.ARC -> {
            drawCircle(color = color, center = Offset(cx, cy), radius = 5f)
        }
        else -> {
            drawCircle(color = color, center = Offset(cx, cy), radius = 5f)
        }
    }
    
    // Trail effect
    drawCircle(
        color = color.copy(alpha = 0.3f),
        center = Offset(cx, cy),
        radius = 3f
    )
}

private fun DrawScope.drawDamageNumber(dmg: DmgNum, textMeasurer: TextMeasurer) {
    val pos = dmg.pos
    val alpha = (1f - dmg.life / dmg.maxL).coerceIn(0f, 1f)
    val yOffset = -dmg.life * 30f
    
    val baseColor = when (dmg.eff) {
        com.pokemontd.data.pokemon.Effectiveness.SUPER_EFFECTIVE_2X,
        com.pokemontd.data.pokemon.Effectiveness.SUPER_EFFECTIVE_4X -> 0xFFFF4444
        com.pokemontd.data.pokemon.Effectiveness.NOT_VERY_EFFECTIVE_2X,
        com.pokemontd.data.pokemon.Effectiveness.NOT_VERY_EFFECTIVE_4X -> 0xFF888888
        com.pokemontd.data.pokemon.Effectiveness.IMMUNE -> 0xFF888888
        else -> 0xFFFFFFFF
    }
    val color = ComposeColor(baseColor).copy(alpha = alpha)
    
    val text = if (dmg.crit) "CRIT ${dmg.amt}!" else dmg.amt.toString()
    
    val textLayout = textMeasurer.measure(text, TextStyle(
        fontSize = if (dmg.crit) 18.sp else 14.sp,
        color = color,
        fontWeight = FontWeight.Bold
    ))
    drawText(textLayout, topLeft = Offset(pos.x, pos.y + yOffset))
}

private fun DrawScope.drawParticle(particle: Particle) {
    val pos = particle.pos
    val alpha = (1f - particle.life / particle.maxL).coerceIn(0f, 1f)
    val color = ComposeColor(particle.col).copy(alpha = alpha)
    
    val size = particle.sz * alpha
    drawCircle(color = color, center = Offset(pos.x, pos.y), radius = size)
}

private fun getPrimaryTypeColor(types: List<com.pokemontd.data.pokemon.PokemonType>): Int {
    return when (types.firstOrNull()) {
        com.pokemontd.data.pokemon.PokemonType.NORMAL -> 0xFFA8A878.toInt()
        com.pokemontd.data.pokemon.PokemonType.FIGHTING -> 0xFFC03028.toInt()
        com.pokemontd.data.pokemon.PokemonType.FLYING -> 0xFFA890F0.toInt()
        com.pokemontd.data.pokemon.PokemonType.POISON -> 0xFFA040A0.toInt()
        com.pokemontd.data.pokemon.PokemonType.GROUND -> 0xFFE0C068.toInt()
        com.pokemontd.data.pokemon.PokemonType.ROCK -> 0xFFB8A038.toInt()
        com.pokemontd.data.pokemon.PokemonType.BUG -> 0xFFA8B820.toInt()
        com.pokemontd.data.pokemon.PokemonType.GHOST -> 0xFF705898.toInt()
        com.pokemontd.data.pokemon.PokemonType.STEEL -> 0xFFB8B8D0.toInt()
        com.pokemontd.data.pokemon.PokemonType.FIRE -> 0xFFF08030.toInt()
        com.pokemontd.data.pokemon.PokemonType.WATER -> 0xFF6890F0.toInt()
        com.pokemontd.data.pokemon.PokemonType.GRASS -> 0xFF78C850.toInt()
        com.pokemontd.data.pokemon.PokemonType.ELECTRIC -> 0xFFF8D030.toInt()
        com.pokemontd.data.pokemon.PokemonType.PSYCHIC -> 0xFFF85888.toInt()
        com.pokemontd.data.pokemon.PokemonType.ICE -> 0xFF98D8D8.toInt()
        com.pokemontd.data.pokemon.PokemonType.DRAGON -> 0xFF7038F8.toInt()
        com.pokemontd.data.pokemon.PokemonType.DARK -> 0xFF705848.toInt()
        com.pokemontd.data.pokemon.PokemonType.FAIRY -> 0xFFEE99AC.toInt()
        else -> 0xFFFFFFFF.toInt()
    }
}

// ========================================================================
// UI OVERLAY COMPONENTS
// ========================================================================

@Composable
fun GameUIOverlay(
    uiState: GameUiState,
    onSpeedChanged: (GameSpd) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onNextWave: () -> Unit,
    onExit: () -> Unit,
    onTowerSelected: (Int) -> Unit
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
            unlockedSpecies = uiState.unlockedTowerSpecies,
            onTowerSelected = onTowerSelected
        )
    }
}

@Composable
fun TopBar(
    wave: Int,
    totalWaves: Int,
    currency: Int,
    lives: Int,
    speed: GameSpd,
    onSpeedChanged: (GameSpd) -> Unit,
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
                        Icon(
                            imageVector = Icons.Filled.AttachMoney,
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
                        Icon(
                            imageVector = Icons.Filled.Favorite,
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
                        IconButton(onClick = { onSpeedChanged(GameSpd.NORMAL) }) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = "1x",
                                tint = if (speed == GameSpd.NORMAL) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onSpeedChanged(GameSpd.FAST) }) {
                            Icon(
                                imageVector = Icons.Filled.Forward10,
                                contentDescription = "2x",
                                tint = if (speed == GameSpd.FAST) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onSpeedChanged(GameSpd.FASTEST) }) {
                            Icon(
                                imageVector = Icons.Filled.FastForward,
                                contentDescription = "3x",
                                tint = if (speed == GameSpd.FASTEST) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        actions = {
            IconButton(onClick = onExit) {
                Icon(
                    imageVector = Icons.Filled.Close,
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
    unlockedSpecies: List<Int>,
    onTowerSelected: (Int) -> Unit
) {
    // Use unlocked species from ViewModel (campaign progress + placed towers + level starter)
    val speciesToShow = unlockedSpecies
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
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
            
            // Quick tower slots
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                speciesToShow.forEach { speciesId ->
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
    val colorInt = getSpeciesColor(speciesId)
    val color = ComposeColor(colorInt)
    val backgroundColor = if (isSelected) color.copy(alpha = 0.3f) else color.copy(alpha = 0.1f)
    val contentColor = color.copy(alpha = 0.8f)
    
    androidx.compose.material3.Card(
        modifier = Modifier
            .size(56.dp)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { _ -> onClick() })
            },
        shape = RoundedCornerShape(12.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = backgroundColor,
            contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
        ),
        elevation = if (isSelected) androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 8.dp) else androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        // Placeholder for sprite
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .background(contentColor, RoundedCornerShape(12.dp))
        ) {
            Text(
                text = "#$speciesId",
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun getSpeciesColor(speciesId: Int): Int {
    return when (speciesId % 18) {
        0 -> 0xFFA8A878.toInt()
        1 -> 0xFFC03028.toInt()
        2 -> 0xFFA890F0.toInt()
        3 -> 0xFFA040A0.toInt()
        4 -> 0xFFE0C068.toInt()
        5 -> 0xFFB8A038.toInt()
        6 -> 0xFFA8B820.toInt()
        7 -> 0xFF705898.toInt()
        8 -> 0xFFB8B8D0.toInt()
        9 -> 0xFFF08030.toInt()
        10 -> 0xFF6890F0.toInt()
        11 -> 0xFF78C850.toInt()
        12 -> 0xFFF8D030.toInt()
        13 -> 0xFFF85888.toInt()
        14 -> 0xFF98D8D8.toInt()
        15 -> 0xFF7038F8.toInt()
        16 -> 0xFF705848.toInt()
        17 -> 0xFFEE99AC.toInt()
        else -> 0xFFFFFFFF.toInt()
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
        elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Select Tower",
                style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
            
            // Grid of available towers
            val speciesList = listOf(25, 4, 7, 1, 133, 16, 19, 21)
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(speciesList.size) { index ->
                    val speciesId = speciesList[index]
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
        elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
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
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Dim background
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize().background(ComposeColor(0xCC000000))
        )
        
        Card(
            modifier = Modifier.padding(32.dp).width(300.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 24.dp)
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
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(onClick = onRestart, modifier = Modifier.weight(1f)) {
                        Text("Restart")
                    }
                    Button(onClick = onExit, modifier = Modifier.weight(1f), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.tertiaryContainer)) {
                        Text("Exit")
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorScreen(
    title: String,
    message: String,
    onExit: () -> Unit
) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize().background(ComposeColor(0xCC000000))
        )
        
        Card(
            modifier = Modifier.padding(32.dp).width(320.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 24.dp)
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Filled.Error,
                    contentDescription = "Error",
                    tint = androidx.compose.material3.MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(48.dp)
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = title,
                    style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
                
                Text(
                    text = message,
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    text = "Run './gradlew :sync:run' to generate game data from PokeAPI,\nor ensure assets are bundled in the APK.",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(24.dp))
                
                Button(onClick = onExit, modifier = Modifier.fillMaxWidth()) {
                    Text("Exit")
                }
            }
        }
    }
}