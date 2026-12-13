package com.pokemontd.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import com.pokemontd.data.repository.LocalDataStore
import com.pokemontd.data.repository.GameDataRepository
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
    fun provideDataStore(@Suppress("UNUSED_PARAMETER") context: Context): DataStore<Preferences> =
        DataStoreFactory.create(
            context = context,
            name = "pokemon_td_prefs",
            serializer = PreferencesSerializer
        )

    @Provides
    @Singleton
    fun provideLocalDataStore(dataStore: DataStore<Preferences>) =
        LocalDataStore(dataStore)

    @Provides
    @Singleton
    fun provideGameDataRepository(@Suppress("UNUSED_PARAMETER") context: Context): GameDataRepository =
        GameDataRepository(context)
}