package com.pokemontd

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pokemontd.presentation.game.GameScreen
import com.pokemontd.presentation.game.GameViewModel
import com.pokemontd.presentation.map.CampaignMapScreen
import com.pokemontd.ui.theme.PokemonTDTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PokemonTDTheme {
                Surface(
                    modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    NavHost(navController, "campaign") {
                        composable("campaign") {
                            CampaignMapScreen(
                                viewModel = hiltViewModel(),
                                onLevelSelected = { levelId ->
                                    navController.navigate("game/$levelId")
                                }
                            )
                        }
                        composable(
                            route = "game/{levelId}",
                            arguments = listOf(androidx.navigation.navArgument("levelId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val levelId = backStackEntry.arguments?.getString("levelId") ?: ""
                            val viewModel = hiltViewModel<GameViewModel>()
                            androidx.compose.runtime.LaunchedEffect(levelId) {
                                viewModel.startLevel(levelId)
                            }
                            GameScreen(
                                viewModel = viewModel,
                                onExit = { navController.navigateUp() }
                            )
                        }
                    }
                }
            }
        }
    }
}