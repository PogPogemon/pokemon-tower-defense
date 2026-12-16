package com.pokemontd.presentation.map

import android.graphics.Color
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
// import androidx.compose.ui.graphics.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pokemontd.domain.game.MapData
import com.pokemontd.ui.theme.PokemonTDTheme
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.CardDefaults

@Composable
fun CampaignMapScreen(
    viewModel: CampaignViewModel,
    onLevelSelected: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    // Show error screen if data is missing
    uiState.dataError?.let { error ->
        ErrorScreen(
            title = "Campaign Data Missing",
            message = error,
            onExit = { /* handled by parent */ }
        )
        return
    }
    
    val levels = uiState.levels

    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
        // Background
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize().background(ComposeColor(0xFF0D1B2A))
        )

        // Map Canvas with level nodes
        CampaignMapCanvas(
            modifier = Modifier.fillMaxSize(),
            levels = levels,
            completedLevels = uiState.completedLevels,
            currentLevel = uiState.currentLevel,
            onLevelClick = { levelId ->
                viewModel.onLevelSelected(levelId)
            }
        )

        // Top bar
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top
        ) {
            androidx.compose.material3.TopAppBar(
                title = {
                    Text(
                        text = "Campaign",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineMedium
                    )
                },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                )
            )
        }

        // Bottom stats bar
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Bottom
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Progress", style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                        Text("${uiState.completedLevels.size} / ${levels.size}", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                    }
                    Column {
                        Text("Stars", style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                        Text("${uiState.totalStars}", style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = androidx.compose.material3.MaterialTheme.colorScheme.primary)
                    }
                    Column {
                        Text("Towers", style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                        Text("${uiState.unlockedTowers.size}", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        // Level preview dialog
        uiState.selectedLevel?.let { levelId ->
            val level = levels.find { it.id == levelId }
            level?.let { l ->
                LevelPreviewDialog(
                    level = l,
                    stars = viewModel.getLevelStars(levelId),
                    isUnlocked = viewModel.isLevelUnlocked(levelId),
                    onConfirm = {
                        onLevelSelected(levelId)
                    },
                    onDismiss = {
                        viewModel.onLevelPreviewConfirmed()
                    }
                )
            }
        }
    }
}

@Composable
fun CampaignMapCanvas(
    modifier: Modifier,
    levels: List<MapData>,
    completedLevels: Set<String>,
    currentLevel: String,
    onLevelClick: (String) -> Unit
) {
    // Create TextMeasurer for drawing text in Canvas
    val textMeasurer = rememberTextMeasurer()
    
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(levels, completedLevels) {
                detectTapGestures(
                    onTap = { offset ->
                        // Check if tap is on a level node
                        levels.forEach { level ->
                            val nodeX = level.x * size.width
                            val nodeY = level.y * size.height
                            val dx = offset.x - nodeX
                            val dy = offset.y - nodeY
                            if (dx * dx + dy * dy < 3600) { // 60px radius
                                if (isLevelUnlocked(level, completedLevels)) {
                                    onLevelClick(level.id)
                                }
                            }
                        }
                    }
                )
            }
    ) {
        val width = size.width
        val height = size.height

        // Draw connections between levels
        drawConnections(levels, completedLevels)

        // Draw level nodes
        levels.forEach { level ->
            val unlocked = isLevelUnlocked(level, completedLevels)
            val completed = completedLevels.contains(level.id)
            val isCurrent = level.id == currentLevel

            drawLevelNode(
                x = level.x * width,
                y = level.y * height,
                level = level,
                unlocked = unlocked,
                completed = completed,
                isCurrent = isCurrent,
                textMeasurer = textMeasurer
            )
        }
    }
}

private fun isLevelUnlocked(level: MapData, completedLevels: Set<String>): Boolean {
    if (level.id == "level_1") return true
    return level.requires.all { completedLevels.contains(it) }
}

private fun DrawScope.drawConnections(levels: List<MapData>, completedLevels: Set<String>) {
    val paintColor = ComposeColor(0xFF2A4A6A)
    val completedColor = ComposeColor(0xFF4CAF50)

    levels.forEach { level ->
        level.connections.forEach { targetId ->
            val target = levels.find { it.id == targetId } ?: return@forEach

            val x1 = (level.x * size.width).toFloat()
            val y1 = (level.y * size.height).toFloat()
            val x2 = (target.x * size.width).toFloat()
            val y2 = (target.y * size.height).toFloat()

            val isCompleted = completedLevels.contains(level.id) && completedLevels.contains(targetId)

            drawLine(
                color = if (isCompleted) completedColor else paintColor,
                start = Offset(x1, y1),
                end = Offset(x2, y2),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawLevelNode(
    x: Float,
    y: Float,
    level: MapData,
    unlocked: Boolean,
    completed: Boolean,
    isCurrent: Boolean,
    textMeasurer: TextMeasurer
) {
    val radius = 30f
    val center = Offset(x, y)

    // Node background
    val bgColor = when {
        !unlocked -> ComposeColor(0xFF333333.toInt())
        completed -> ComposeColor(0xFF4CAF50.toInt())
        isCurrent -> ComposeColor(0xFF2196F3.toInt())
        else -> ComposeColor(0xFF6890F0.toInt())
    }

    drawCircle(color = bgColor, center = center, radius = radius)

    // Node border
    val borderColor = when {
        isCurrent -> ComposeColor(0xFFFFD700.toInt())
        completed -> ComposeColor(0xFF81C784.toInt())
        unlocked -> ComposeColor(0xFF90CAF9.toInt())
        else -> ComposeColor(0xFF666666.toInt())
    }

    drawCircle(
        color = borderColor,
        center = center,
        radius = radius + 2,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = if (isCurrent) 4f else 2f)
    )

    // Level number
    val levelTextLayout = textMeasurer.measure(level.id.removePrefix("level_"), TextStyle(
        fontSize = 20.sp,
        color = ComposeColor(0xFFFFFFFF.toInt()),
        fontWeight = FontWeight.Bold
    ))
    drawText(levelTextLayout, topLeft = Offset(x - 8f, y + 6f))

    // Stars
    if (completed) {
        val stars = level.stars
        (0 until stars).forEach { i ->
            val starX = x - 15f + i * 10f
            val starY = y + radius + 10f
            drawStar(starX, starY, 8f, ComposeColor(0xFFFFD700.toInt()))
        }
    }

    // Lock icon for locked
    if (!unlocked) {
        val lockTextLayout = textMeasurer.measure("🔒", TextStyle(
            fontSize = 16.sp
        ))
        drawText(lockTextLayout, topLeft = Offset(x - 10f, y + radius + 20f))
    }
}

private fun DrawScope.drawStar(cx: Float, cy: Float, radius: Float, color: ComposeColor) {
    val path = Path()
    val points = 5
    val angleStep = 2 * PI / points

    for (i in 0..points * 2) {
        val angle = i * angleStep / 2 - PI / 2
        val r = if (i % 2 == 0) radius else radius * 0.4f
        val px = cx + (cos(angle) * r).toFloat()
        val py = cy + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(
        path = path,
        color = color,
        style = androidx.compose.ui.graphics.drawscope.Fill
    )
}

@Composable
fun LevelPreviewDialog(
    level: MapData,
    stars: Int,
    isUnlocked: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Dim background
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize()
                .background(ComposeColor(0xCC000000))
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { _ -> onDismiss() })
                }
        )

        Card(
            modifier = Modifier
                .width(320.dp)
                .padding(16.dp),
            elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = level.name,
                    style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = level.description,
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))

                // Stars earned
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    (1..3).forEach { i ->
                        Text(
                            text = if (i <= stars) "★" else "☆",
                            fontSize = 24.sp,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.primary
                        )
                    }
                }
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))

                // Rewards
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Rewards", style = androidx.compose.material3.MaterialTheme.typography.titleSmall)
                    Text("💰 ${level.rewardCurrency}  🏗️ ${level.unlockTower?.let { "#$it" } ?: "—"}",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
                }
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        enabled = isUnlocked,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = if (isUnlocked) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(if (isUnlocked) "Play" else "Locked")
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