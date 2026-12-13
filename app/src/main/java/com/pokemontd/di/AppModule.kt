package com.pokemontd.di

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.preferencesDataStore
import com.google.android.play.billingclient.BillingClient
import com.pokemontd.data.repository.LocalDataStore
import com.pokemontd.data.repository.GameDataRepository
import com.pokemontd.domain.game.GameEngine
import com.pokemontd.domain.game.GameLoop
import com.pokemontd.domain.game.GameState
import com.pokemontd.domain.game.MapData
import com.pokemontd.domain.game.Player
import com.pokemontd.presentation.game.GameViewModel
import com.pokemontd.presentation.map.CampaignViewModel
import com.pokemontd.presentation.shop.ShopViewModel
import dagger.Binds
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
    fun provideDataStore(@Suppress("UNUSED_PARAMETER") context: Context): androidx.datastore.preferences.DataStore<Preferences> =
        preferencesDataStore<Preferences>("pokemon_td_prefs")

    @Provides
    @Singleton
    fun provideLocalDataStore(dataStore: androidx.datastore.preferences.DataStore<Preferences>) =
        LocalDataStore(dataStore)

    @Provides
    @Singleton
    fun provideGameDataRepository(@Suppress("UNUSED_PARAMETER") context: Context): GameDataRepository =
        GameDataRepository(context)

    @Provides
    @Singleton
    fun provideBillingClient(context: Context): BillingClient =
        BillingClient.newBuilder(context)
            .enablePendingPurchases()
            .setListener(PurchasesUpdatedListener { _, _ -> })
            .build()

    @Provides
    @Singleton
    fun provideGameEngine(): GameEngine = GameEngine
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ViewModelModule {

    @Binds
    abstract fun bindGameViewModel(gameViewModel: GameViewModel): androidx.lifecycle.ViewModel

    @Binds
    abstract fun bindCampaignViewModel(campaignViewModel: CampaignViewModel): androidx.lifecycle.ViewModel

    @Binds
    abstract fun bindShopViewModel(shopViewModel: ShopViewModel): androidx.lifecycle.ViewModel
}