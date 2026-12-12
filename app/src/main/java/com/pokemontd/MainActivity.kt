package com.pokemontd

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pokemontd.di.AppModule
import com.pokemontd.presentation.game.GameScreen
import com.pokemontd.presentation.map.CampaignMapScreen
import com.pokemontd.presentation.shop.ShopScreen
import com.pokemontd.ui.theme.PokemonTDTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var appModule: AppModule

    private val campaignViewModel by viewModel<com.pokemontd.presentation.map.CampaignViewModel>()
    private val gameViewModel by viewModel<com.pokemontd.presentation.game.GameViewModel>()
    private val shopViewModel by viewModel<com.pokemontd.presentation.shop.ShopViewModel>()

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
                                viewModel = shopViewModel,
                                onClose = { navController.navigateUp() }
                            )
                        }
                    }
                }
            }
        }
    }
}