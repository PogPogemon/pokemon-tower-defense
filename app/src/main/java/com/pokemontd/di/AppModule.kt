package com.pokemontd.di

import android.content.Context
import com.pokemontd.data.repository.LocalDataStore
import com.pokemontd.data.repository.GameDataRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideLocalDataStore(@ApplicationContext context: Context): LocalDataStore =
        LocalDataStore(context)

    @Provides
    @Singleton
    fun provideGameDataRepository(@ApplicationContext context: Context): GameDataRepository =
        GameDataRepository(context)
}