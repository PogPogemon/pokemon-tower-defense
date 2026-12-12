# Offline-First Architecture

This document describes how **Mon Tower Defense** works completely offline with all data and assets bundled in the APK.

## Data Flow (Offline)

```
┌─────────────────────────────────────────────────────────────────┐
│                      APK CONTENTS                               │
├─────────────────────────────────────────────────────────────────┤
│  app/src/main/assets/                                           │
│  ├── data/                    ← Bundled JSON (from sync script) │
│  │   ├── pokemon_species.json    (386 species, Gen 1-3)         │
│  │   ├── moves.json              (~500 moves)                   │
│  │   ├── abilities.json          (~150 abilities)               │
│  │   ├── type_chart.json         (18×18 matrix)                 │
│  │   ├── evolution_chains.json   (evolution trees)              │
│  │   ├── learnsets.json          (per-species learnsets)        │
│  │   └── campaign_levels.json    (15 hand-crafted levels)       │
│  │                                                                │
│  └── sprites/                 ← WebP Texture Atlases            │
│      ├── gen1.webp            (Gen 1 sprites @ 64×64)           │
│      ├── gen2.webp            (Gen 2 sprites @ 64×64)           │
│      ├── gen3.webp            (Gen 3 sprites @ 64×64)           │
│      └── manifest.json        (atlas metadata + UV coords)      │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                     RUNTIME (NO NETWORK)                        │
├─────────────────────────────────────────────────────────────────┤
│  GameDataRepository                                             │
│  ├── Loads JSON from assets on first access (coroutine + IO)   │
│  ├── Caches in memory (Map<Int, PokemonSpecies>, etc.)         │
│  ├── Provides synchronous-like API via suspend functions       │
│  └── Zero network calls                                         │
│                                                                 │
│  GameEngine (core)                                              │
│  ├── Pure Kotlin - no Android deps                             │
│  ├── Fixed 60Hz timestep                                        │
│  ├── Uses DamageCalculator (Gen 9 formulas)                    │
│  └── All battle logic self-contained                            │
│                                                                 │
│  LocalDataStore (DataStore Preferences)                         │
│  ├── Campaign progress (completed levels, stars, unlocks)      │
│  ├── Owned cosmetics (skin_*, theme_*, particle_*, bundle_*)   │
│  ├── Player settings (volume, graphics, vibration)             │
│  └── Player stats (playtime, defeats, currency earned)         │
└─────────────────────────────────────────────────────────────────┘
```

## Network Usage

| Feature | Network Required? | Notes |
|---------|-------------------|-------|
| **Gameplay** | ❌ No | All data local |
| **Campaign progress** | ❌ No | DataStore local |
| **Cosmetic ownership** | ❌ No | DataStore local |
| **Settings** | ❌ No | DataStore local |
| **Purchase new cosmetics** | ✅ Yes | Play Billing flow only |
| **Restore purchases** | ✅ Yes | Play Billing query |
| **Leaderboards** | ✅ Optional | Not implemented (offline-first) |
| **Analytics/Crashlytics** | ❌ Removed | Fully offline |

## Asset Pipeline (Build-Time Only)

### 1. PokeAPI Sync (Development Only)
```bash
cd pokemon-td/sync
./gradlew run
```
- Downloads Gen 1-3 data from PokeAPI (cached locally)
- Transforms to domain models with TD-specific fields
- Outputs JSON to `core/src/main/resources/data/` AND `app/src/main/assets/data/`

### 2. Sprite Atlas Generation (Development Only)
```bash
cd pokemon-td
python tools/sprite_atlas.py --generations 1-3
```
- Downloads official artwork sprites
- Resizes to 64×64 (nearest neighbor)
- Packs into WebP atlases (gen1.webp, gen2.webp, gen3.webp)
- Generates manifest.json + SpriteAtlasManifest.kt

### 3. APK Build
```bash
./gradlew :app:assembleRelease
```
- Bundles all JSON + WebP atlases into APK assets
- ProGuard keeps serialization classes
- Result: ~50-80 MB APK (mostly sprites)

## Key Classes

### GameDataRepository (app/src/main/java/.../data/repository/GameDataRepository.kt)
```kotlin
class GameDataRepository(private val context: Context) {
    // Loads from assets, caches in memory
    suspend fun getAllSpecies(): List<PokemonSpecies>
    suspend fun getSpecies(id: Int): PokemonSpecies?
    suspend fun getMove(id: Int): Move?
    suspend fun getAbility(id: Int): Ability
    suspend fun getCampaignLevels(): List<MapData>
    suspend fun getSpriteAtlasManifest(): SpriteAtlasManifest
}
```

### LocalDataStore (app/src/main/java/.../data/repository/LocalDataStore.kt)
```kotlin
class LocalDataStore(private val dataStore: DataStore<Preferences>) {
    // Persistent local storage (no network)
    suspend fun getCampaignProgress(): CampaignProgress
    suspend fun addCompletedLevel(levelId: String)
    suspend fun getOwnedCosmetics(): Set<String>
    suspend fun addOwnedCosmetic(productId: String)
    suspend fun getSettings(): GameSettings
    suspend fun getPlayerStats(): PlayerStats
}
```

### ShopViewModel (Offline-Aware)
```kotlin
class ShopViewModel(...) {
    // Caches products from Play Console on first load
    // Purchase flow requires network (shows error if offline)
    // Owned items work fully offline
}
```

## Testing Offline

1. **Enable Airplane Mode** on device/emulator
2. **Launch app** - should work immediately
3. **Play campaign** - all 15 levels load from assets
4. **Open shop** - shows cached products, owned items visible
5. **Attempt purchase** - shows "requires internet" error gracefully
6. **Restart app** - progress saved in DataStore

## APK Size Breakdown (Estimated)

| Component | Size |
|-----------|------|
| Code (classes.dex) | ~5 MB |
| JSON data (15 files) | ~2 MB |
| Sprite atlases (3 × WebP) | ~15-25 MB |
| Compose runtime | ~3 MB |
| Kotlin stdlib | ~1 MB |
| **Total** | **~30-40 MB** |

## Future: DLC/Updates

For post-launch content without full app update:
1. **Remote Config** (optional, requires network) - feature flags
2. **Asset Delivery** (Play Asset Delivery) - download new sprite atlases/levels on demand
3. **Current approach**: Full APK update for new content

---

**Bottom line**: The game is 100% playable offline. Network is only used for purchasing new cosmetics (optional).