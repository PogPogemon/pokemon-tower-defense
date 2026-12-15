plugins {
    kotlin("jvm")
    kotlin("plugin.serialization")
    application
}

group = "com.pokemontd"
version = "1.0.0"

repositories {
    mavenCentral()
}

dependencies {
    // Core module
    implementation(project(":core"))
    
    // Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
    
    // Ktor HTTP Client (compatible with Kotlin 1.9)
    implementation("io.ktor:ktor-client-core:2.3.8")
    implementation("io.ktor:ktor-client-cio:2.3.8")
    implementation("io.ktor:ktor-client-content-negotiation:2.3.8")
    implementation("io.ktor:ktor-serialization-kotlinx-json:2.3.8")
    implementation("io.ktor:ktor-client-logging:2.3.8")
    // ktor-client-timeout and ktor-client-retry require JetBrains Space repo; use built-in config instead
    // implementation("io.ktor:ktor-client-timeout:2.3.8")
    // implementation("io.ktor:ktor-client-retry:2.3.8")
    
    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-jdk8:1.8.0")
    
    // Logging
    implementation("ch.qos.logback:logback-classic:1.5.6")
    implementation("org.slf4j:slf4j-api:2.0.13")
    
    // Testing
    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5:1.9.20")
    testImplementation("io.ktor:ktor-client-mock:2.3.8")
}

application {
    mainClass.set("com.pokemontd.sync.PokeApiSyncKt")
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile> {
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf(
            "-Xopt-in=kotlin.RequiresOptIn"
        )
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}