package com.pokemontd

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PokemonTDApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // No Firebase initialization - fully offline
        // Crash reporting handled by Play Console + local logs if needed
    }
}