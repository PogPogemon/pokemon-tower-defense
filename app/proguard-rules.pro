# ProGuard rules for Mon Tower Defense (Offline)

# Keep Hilt generated classes
-keep class dagger.hilt.** { *; }
-keep class com.pokemontd.di.** { *; }

# Keep Kotlinx Serialization
-keep class kotlinx.serialization.** { *; }
-keep class com.pokemontd.data.** { *; }
-keep class com.pokemontd.domain.** { *; }

# Keep Game Engine classes
-keep class com.pokemontd.domain.game.** { *; }
-keep class com.pokemontd.domain.battle.** { *; }

# Keep Compose
-keep class androidx.compose.** { *; }

# Keep Billing
-keep class com.android.billingclient.** { *; }

# Keep DataStore
-keep class androidx.datastore.** { *; }

# Keep Coroutines
-keep class kotlinx.coroutines.** { *; }

# Keep Navigation
-keep class androidx.navigation.** { *; }

# Keep Coil
-keep class io.coil.** { *; }

# Keep Protobuf
-keep class com.google.protobuf.** { *; }

# Optimizations
-dontoptimize
-dontobfuscate

# Keep model classes for serialization
-keepclassmembers class com.pokemontd.data.pokemon.** {
    *;
}

# Keep enum values
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}