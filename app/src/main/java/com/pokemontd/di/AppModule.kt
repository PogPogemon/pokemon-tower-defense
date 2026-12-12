package com.pokemontd.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.play.billingclient.BillingClient
import com.pokemontd.data.repository.LocalDataStore
import com.pokemontd.domain.game.GameEngine
import com.pokemontd.domain.game.GameLoop
import com.pokemontd.domain.game.GameState
import com.pokemontd.domain.game.MapData
import com.pokemontd.presentation.game.GameViewModel
import com.pokemontd.presentation.map.CampaignViewModel
import com.pokemontd.presentation.shop.ShopViewModel
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDataStore(@Suppress("UNUSED_PARAMETER") context: Context) = context.preferencesDataStore("pokemon_td_prefs")

    @Provides
    @Singleton
    fun provideLocalDataStore(dataStore: androidx.datastore.preferences.DataStore<androidx.datastore.preferences.Preferences>) =
        LocalDataStore(dataStore)

    @Provides
    @Singleton
    fun provideBillingClient(context: Context): BillingClient = BillingClient.newBuilder(context).enablePendingPurchases().build()

    @Provides
    @Singleton
    fun provideGameLoop(): GameLoop {
        val initialState = GameState(
            map = MapData(id = "placeholder", name = "", width = 20, height = 15),
            player = com.pokemontd.domain.game.PlayerState()
        )
        return GameLoop(initialState)
    }

    @Provides
    @Singleton
    fun provideGameEngine(): GameEngine = GameEngine
}

@Module
@InstallIn(SingletonComponent::class)
object ViewModelModule {

    @Provides
    fun provideGameViewModel(gameLoop: GameLoop, localDataStore: LocalDataStore): GameViewModel =
        GameViewModel(gameLoop, localDataStore)

    @Provides
    fun provideCampaignViewModel(localDataStore: LocalDataStore): CampaignViewModel =
        CampaignViewModel(localDataStore)

    @Provides
    fun provideShopViewModel(billingClient: com.google.android.play.billingclient.BillingClient, localDataStore: LocalDataStore): ShopViewModel =
        ShopViewModel(billingClient, localDataStore)
}