package com.pokemontd.presentation.map

import android.graphics.Color
import androidx.compose.foundation.background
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
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawCircle
import androidx.compose.ui.graphics.drawscope.drawLine
import androidx.compose.ui.graphics.drawscope.drawPath
import androidx.compose.ui.graphics.drawscope.drawRect
import androidx.compose.ui.graphics.drawscope.drawText
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pokemontd.ui.theme.PokemonTDTheme

@Composable
fun CampaignMapScreen(
    viewModel: CampaignViewModel,
    onLevelSelected: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    val levels = generateLevels()
    
    Box(modifier = Modifier.fillMaxSize()) {
        // Background
        androidx.compose.foundation.Box(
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
                elevation = 8.dp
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
    levels: List<CampaignLevel>,
    completedLevels: Set<String>,
    currentLevel: String,
    onLevelClick: (String) -> Unit
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                androidx.compose.foundation.gestures.detectTapGestures(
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
                isCurrent = isCurrent
            )
        }
    }
}

private fun isLevelUnlocked(level: CampaignLevel, completedLevels: Set<String>): Boolean {
    if (level.id == "level_1") return true
    return level.requires.all { completedLevels.contains(it) }
}

private fun DrawScope.drawConnections(levels: List<CampaignLevel>, completedLevels: Set<String>) {
    val paint = Paint().apply {
        color = ComposeColor(0xFF2A4A6A)
        style = androidx.compose.ui.graphics.Paint.Style.Stroke
        strokeWidth = 3f
        strokeCap = androidx.compose.ui.graphics.Paint.Cap.Round
    }
    
    val completedPaint = Paint().apply {
        color = ComposeColor(0xFF4CAF50)
        style = androidx.compose.ui.graphics.Paint.Style.Stroke
        strokeWidth = 3f
        strokeCap = androidx.compose.ui.graphics.Paint.Cap.Round
    }
    
    levels.forEach { level ->
        level.connections.forEach { targetId ->
            val target = levels.find { it.id == targetId } ?: return@forEach
            
            val x1 = level.x * size.width
            val y1 = level.y * size.height
            val x2 = target.x * size.width
            val y2 = target.y * size.height
            
            val isCompleted = completedLevels.contains(level.id) && completedLevels.contains(targetId)
            
            drawLine(
                paint = if (isCompleted) completedPaint else paint,
                start = Offset(x1, y1),
                end = Offset(x2, y2)
            )
        }
    }
}

private fun DrawScope.drawLevelNode(
    x: Float,
    y: Float,
    level: CampaignLevel,
    unlocked: Boolean,
    completed: Boolean,
    isCurrent: Boolean
) {
    val radius = 30f
    val center = Offset(x, y)
    
    // Node background
    val bgColor = when {
        !unlocked -> ComposeColor(0xFF333333)
        completed -> ComposeColor(0xFF4CAF50)
        isCurrent -> ComposeColor(0xFF2196F3)
        else -> ComposeColor(0xFF6890F0)
    }
    
    val bgPaint = Paint().apply {
        color = bgColor
        style = androidx.compose.ui.graphics.Paint.Style.Fill
    }
    drawCircle(bgPaint, center, radius)
    
    // Node border
    val borderPaint = Paint().apply {
        color = when {
            isCurrent -> ComposeColor(0xFFFFD700)
            completed -> ComposeColor(0xFF81C784)
            unlocked -> ComposeColor(0xFF90CAF9)
            else -> ComposeColor(0xFF666666)
        }
        style = androidx.compose.ui.graphics.Paint.Style.Stroke
        strokeWidth = if (isCurrent) 4f else 2f
    }
    drawCircle(borderPaint, center, radius + 2)
    
    // Level number
    val levelNum = level.id.removePrefix("level_")
    drawText(
        text = levelNum,
        x = x - 8f,
        y = y + 6f,
        fontSize = 20f,
        color = ComposeColor(0xFFFFFFFF),
        style = androidx.compose.ui.text.TextStyle(fontWeight = FontWeight.Bold)
    )
    
    // Stars
    if (completed) {
        val stars = level.stars
        (0 until stars).forEach { i ->
            val starX = x - 15f + i * 10f
            val starY = y + radius + 10f
            drawStar(starX, starY, 8f, ComposeColor(0xFFFFD700))
        }
    }
    
    // Lock icon for locked
    if (!unlocked) {
        drawText(
            text = "🔒",
            x = x - 10f,
            y = y + radius + 20f,
            fontSize = 16f
        )
    }
}

private fun DrawScope.drawStar(cx: Float, cy: Float, radius: Float, color: ComposeColor) {
    val paint = Paint().apply {
        color = color
        style = androidx.compose.ui.graphics.Paint.Style.Fill
    }
    
    val path = Path()
    val points = 5
    val angleStep = 2 * PI / points
    
    for (i in 0..points * 2) {
        val angle = i * angleStep / 2 - PI / 2
        val r = if (i % 2 == 0) radius else radius * 0.4f
        val px = cx + cos(angle) * r
        val py = cy + sin(angle) * r
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, paint)
}

@Composable
fun LevelPreviewDialog(
    level: CampaignLevel,
    stars: Int,
    isUnlocked: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Dim background
        androidx.compose.foundation.Box(
            modifier = Modifier.fillMaxSize()
                .background(ComposeColor(0xCC000000))
                .pointerInput(Unit) {
                    androidx.compose.foundation.gestures.detectTapGestures(onTap = onDismiss)
                }
        )
        
        Card(
            modifier = Modifier
                .width(320.dp)
                .padding(16.dp),
            elevation = 24.dp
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
                        Icon(
                            imageVector = if (i <= stars) androidx.compose.material.icons.Icons.Default.Star else androidx.compose.material.icons.Icons.Default.StarBorder,
                            contentDescription = "Star $i",
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.primary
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

data class CampaignLevel(
    val id: String,
    val name: String,
    val description: String,
    val x: Float, // 0-1 normalized
    val y: Float, // 0-1 normalized
    val connections: List<String>,
    val requires: List<String>,
    val rewardCurrency: Int,
    val unlockTower: Int?,
    val stars: Int,
    val enemyTypes: List<Int>,
    val bossId: Int?
)

private fun generateLevels(): List<CampaignLevel> {
    return listOf(
        CampaignLevel("level_1", "Pallet Path", "Your journey begins...", 0.1f, 0.5f, listOf("level_2"), listOf(), 100, 25, 0, listOf(16), null), // Pidgey
        CampaignLevel("level_2", "Viridian Forest", "Bug types ahead!", 0.2f, 0.3f, listOf("level_3"), listOf("level_1"), 150, 10, 0, listOf(13, 14), null), // Weedle, Kakuna
        CampaignLevel("level_3", "Pewter Pass", "Rock solid defense needed.", 0.3f, 0.5f, listOf("level_4"), listOf("level_2"), 200, 16, 0, listOf(74, 95), 74), // Geodude, Onix (Brock)
        CampaignLevel("level_4", "Mt. Moon", "Flying and Fairy types.", 0.4f, 0.3f, listOf("level_5"), listOf("level_3"), 250, 35, 0, listOf(16, 35, 39), null), // Pidgey, Clefairy, Jigglypuff
        CampaignLevel("level_5", "Cerulean Cape", "Water waves incoming.", 0.5f, 0.5f, listOf("level_6"), listOf("level_4"), 300, 54, 0, listOf(54, 60, 63), 121), // Psyduck, Poliwag, Abra (Misty - Starmie)
        CampaignLevel("level_6", "Vermilion Docks", "Electric shocks!", 0.6f, 0.4f, listOf("level_7"), listOf("level_5"), 350, 25, 0, listOf(25, 26, 81), 26), // Pikachu, Raichu (Surge)
        CampaignLevel("level_7", "Lavender Tower", "Ghostly encounters.", 0.7f, 0.5f, listOf("level_8"), listOf("level_6"), 400, 92, 0, listOf(92, 93, 94), null), // Gastly, Haunter
        CampaignLevel("level_8", "Celadon Gardens", "Grass maze.", 0.8f, 0.3f, listOf("level_9"), listOf("level_7"), 450, 71, 0, listOf(43, 69, 70), 71), // Oddish, Bellsprout, Weepinbell (Erika)
        CampaignLevel("level_9", "Fuchsia Safari", "Poison and Ground.", 0.9f, 0.5f, listOf("level_10"), listOf("level_8"), 500, 31, 0, listOf(29, 30, 31), 31), // Nidoran, Nidorina (Koga)
        CampaignLevel("level_10", "Saffron City", "Psychic split paths.", 0.8f, 0.7f, listOf("level_11"), listOf("level_9"), 550, 63, 0, listOf(63, 64, 65), 65), // Abra, Kadabra, Alakazam (Sabrina)
        CampaignLevel("level_11", "Cinnabar Lab", "Fire and revival.", 0.7f, 0.7f, listOf("level_12"), listOf("level_10"), 600, 37, 0, listOf(37, 38, 58), 58), // Vulpix, Growlithe (Blaine)
        CampaignLevel("level_12", "Viridian Gym", "Ground shake.", 0.6f, 0.7f, listOf("level_13"), listOf("level_11"), 650, 111, 0, listOf(27, 28, 29), 111), // Sandshrew, Sandslash (Giovanni - Rhydon)
        CampaignLevel("level_13", "Elite Path", "All types challenge.", 0.5f, 0.7f, listOf("level_14"), listOf("level_12"), 700, 131, 0, listOf(131, 132, 133), 131), // Lapras, Ditto (Lorelei)
        CampaignLevel("level_14", "Champion Road", "Three mini-bosses.", 0.4f, 0.7f, listOf("level_15"), listOf("level_13"), 800, 106, 0, listOf(56, 68, 106), 106), // Mankey, Machop, Hitmonlee (Bruno)
        CampaignLevel("level_15", "Hall of Fame", "Final showdown!", 0.3f, 0.5f, listOf(), listOf("level_14"), 1000, 150, 0, listOf(150, 149, 146), 150) // Mewtwo, Mew, Moltres (Champion)
    )
}