import org.gradle.api.GradleException

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.dagger.hilt.android")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("kotlin-kapt")
}

// ========================================================================
// checkAssets task - fails build if required asset files are missing
// ========================================================================
tasks.register("checkAssets") {
    group = "Verification"
    description = "Verifies all required JSON data files exist in assets before packaging"
    doLast {
        val dataDir = file("src/main/assets/data")
        val requiredFiles = listOf(
            "pokemon_species.json",
            "moves.json",
            "abilities.json",
            "type_chart.json",
            "evolution_chains.json",
            "learnsets.json",
            "campaign_levels.json"
        )
        
        val missing = mutableListOf<String>()
        for (filename in requiredFiles) {
            val file = dataDir.resolve(filename)
            if (!file.exists()) {
                missing.add(filename)
            } else if (file.length() == 0L) {
                missing.add("$filename (empty)")
            }
        }
        
        if (missing.isNotEmpty()) {
            val errorMsg = "Missing or empty required asset files in $dataDir: ${missing.joinToString(", ")}. " +
                "Run ':sync:run' to generate them from PokeAPI."
            println("❌ $errorMsg")
            throw GradleException(errorMsg)
        }
        
        println("✅ checkAssets: All ${requiredFiles.size} required JSON files present and non-empty")
    }
}

// Make checkAssets run before packaging debug APK
tasks.named("preBuild") {
    dependsOn("checkAssets")
}

android {
    namespace = "com.pokemontd"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.pokemontd.towerdefense"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.4"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1,LICENSE,NOTICE}"
        }
        jniLibs {
            useLegacyPackaging = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            isDebuggable = true
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf(
            "-Xopt-in=kotlin.RequiresOptIn",
            "-Xopt-in=androidx.compose.foundation.ExperimentalFoundationApi",
            "-Xopt-in=androidx.compose.material3.ExperimentalMaterial3Api"
        )
    }
}

dependencies {
    // Core module (contains all game data, logic, battle engine)
    implementation(project(":core"))

    // Android Core
    implementation("androidx.core:core-ktx:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")

    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2024.02.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.runtime:runtime-livedata")
    implementation("com.google.android.material:material:1.12.0")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.48")
    kapt("com.google.dagger:hilt-compiler:2.48")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // DataStore (Preferences) - local persistence only
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Coil for image loading (local assets only)
    implementation("io.coil-kt:coil-compose:2.5.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.7.6")

    // Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")

    // Testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

kapt {
    correctErrorTypes = true
    javacOptions {
        option("-Xlint:unchecked")
    }
}