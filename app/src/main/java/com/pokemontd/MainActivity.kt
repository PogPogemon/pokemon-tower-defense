package com.pokemontd

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pokemontd.presentation.game.GameScreen
import com.pokemontd.presentation.map.CampaignMapScreen
import com.pokemontd.presentation.shop.ShopScreen
import com.pokemontd.ui.theme.PokemonTDTheme
import dagger.hilt.android.AndroidEntryPoint
import androidx.navigation.compose.currentBackStackEntryAsState

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val campaignViewModel: com.pokemontd.presentation.map.CampaignViewModel by hiltViewModel()
    private val gameViewModel: com.pokemontd.presentation.game.GameViewModel by hiltViewModel()
    private val shopViewModel: com.pokemontd.presentation.shop.ShopViewModel by hiltViewModel()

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
                                viewModel = campaignViewModel,
                                onLevelSelected = { levelId ->
                                    val gameViewModel: com.pokemontd.presentation.game.GameViewModel = hiltViewModel()
                                    gameViewModel.startLevel(levelId)
                                    navController.navigate("game")
                                }
                            )
                        }
                        composable("game") {
                            GameScreen(
                                viewModel = gameViewModel,
                                onExit = { navController.navigateUp() }
                            )
                        }
                        composable("shop") {
                            ShopScreen(
                                viewModel = hiltViewModel(),
                                onClose = { navController.navigateUp() }
                            )
                        }
                    }
                }
            }
        }
    }
}