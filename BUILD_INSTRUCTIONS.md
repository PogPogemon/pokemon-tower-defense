# Build Instructions for Pokemon Tower Defense

## Prerequisites
- JDK 17+ (Microsoft Build of OpenJDK recommended)
- Gradle 8.5+ (or use wrapper)
- Android Studio (for APK build)

## Quick Start (Windows PowerShell)

```powershell
# 1. Set up environment
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot"
$env:PATH += ";C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot\bin;C:\Program Files\Gradle\gradle-8.5\bin"

# 2. Navigate to project
cd "C:\Users\pogpo\OneDrive\Documents\Default Project\pokemon-td"

# 3. Generate Gradle wrapper
gradle wrapper

# 4. Build core module
./gradlew :core:build

# 5. Run PokeAPI sync (generates JSON data to app/src/main/assets/data/)
./gradlew :sync:run

# 6. Generate sprite atlases (optional, for sprite rendering)
python tools/sprite_atlas.py --generations 1-3

# 7. Build Android debug APK
./gradlew :app:assembleDebug

# 8. Install on device/emulator
adb install app/build/outputs/apk/debug/app-debug.apk

# 9. Run on device/emulator
adb shell am start -n com.pokemontd.towerdefense/.MainActivity
```

## Running on Emulator
```powershell
# Create and start an emulator (if not already running)
# In Android Studio: Device Manager -> Create Device -> API 34 (Android 14)
# Or via command line:
emulator -avd <avd_name>

# Then install and run:
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.pokemontd.towerdefense/.MainActivity
```

## Project Structure
```
pokemon-td/
├── core/          # Shared Kotlin/JVM - game logic, data models, battle engine
├── sync/          # PokeAPI → JSON data generator (Ktor + kotlinx.serialization)
├── app/           # Android app (Compose + Hilt + DataStore)
├── tools/         # Python sprite atlas generator
└── build files    # Gradle (Kotlin DSL)
```

## Project Structure
```
pokemon-td/
├── core/          # Shared Kotlin/JVM - game logic, data models, battle engine
├── sync/          # PokeAPI → JSON data generator (Ktor + kotlinx.serialization)
├── app/           # Android app (Compose + Hilt + DataStore + Billing)
├── tools/         # Python sprite atlas generator
└── build files    # Gradle (Kotlin DSL)
```

## Key Features Implemented
- **Full Pokemon fidelity**: Types, moves, abilities, IVs/EVs, natures, evolutions
- **Gen 9 Damage Calculator**: Complete formula with STAB, crit, weather, terrain, abilities, items
- **Offline-first**: All data bundled in APK assets, no network required for gameplay
- **15 Campaign Levels**: Gym leaders as bosses, branching map, New Game+
- **Tower = Pokemon**: Level up, learn moves, evolve, hold items, set move priority
- **Cosmetic IAP**: Skins, themes, particles - no power purchases
- **60 FPS Canvas Renderer**: Touch controls, pan/zoom, damage numbers, particles

## Architecture Highlights

### Core Module (Pure Kotlin/JVM)
```
core/
├── data/pokemon/       # TypeChart, Stats, Abilities, Moves, Species, Evolution
├── domain/battle/      # StatCalculator, DamageCalculator (Gen 9 formulas)
└── domain/game/        # GameEngine, GameLoop, GameTypes (pure logic)
```

### Data Flow (Offline)
```
APK assets/data/*.json  →  GameDataRepository  →  Memory Cache  →  GameEngine
APK assets/sprites/*.webp  →  SpriteAtlasManifest  →  UV Coords  →  Canvas Renderer
DataStore Preferences  →  LocalDataStore  →  Campaign Progress, Cosmetics, Settings
```

### Android App (Compose)
```
app/
├── presentation/game/     # GameScreen, GameViewModel (Canvas renderer)
├── presentation/map/      # CampaignMapScreen, CampaignViewModel
├── presentation/shop/     # ShopScreen, ShopViewModel (Play Billing)
└── data/repository/       # GameDataRepository (assets), LocalDataStore (DataStore)
```

## Development Commands

```bash
# Run tests
./gradlew :core:test

# Clean build
./gradlew clean :core:build :app:assembleDebug

# Check dependencies
./gradlew :app:dependencies

# Generate wrapper with specific Gradle version
gradle wrapper --gradle-version 8.5
```

## Known Issues / TODO
- [ ] Sync script needs Kotlin 1.9 compatibility fixes
- [ ] Sprite atlas generator needs Pillow + rectpack installed
- [ ] Add more unit tests for DamageCalculator
- [ ] Implement cloud save backup
- [ ] Add analytics (optional, offline-first)

## Troubleshooting

**JAVA_HOME not set:**
```powershell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot"
$env:PATH += ";$env:JAVA_HOME\bin"
```

**Gradle version mismatch:**
Edit `gradle/wrapper/gradle-wrapper.properties`:
```properties
distributionUrl=https\://services.gradle.org/distributions/gradle-8.5-bin.zip
```

**Android SDK not found:**
Set `ANDROID_HOME` or install via Android Studio → SDK Manager

**Out of memory:**
```properties
# gradle.properties
org.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8
```

## License
Proprietary - All rights reserved. Pokemon IP not used (original "mon" creatures).