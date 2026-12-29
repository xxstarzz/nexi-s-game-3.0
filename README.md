# Nexi's Playground

Fast-paced 3D-styled top-down roguelite arena survivor built with **Kotlin + Jetpack Compose / Compose Multiplatform**.
The Android app (`:app`) and the PC Desktop app (`pc-desktop/`) share the **exact same game engine, combat simulation, 2.5D renderer, procedural chiptune audio engine, and dark-glass UI**. The arena uses an oblique camera, extruded geometry, depth sorting, and cast shadows to create its 3D look.

## Features

- **5 Playable Heroes** with unique stats, starting weapons, and signature abilities.
- **8 Weapons** with Lv 1 → Lv 5 scaling and **Weapon Evolutions (EVO / Lv 6)** unlocked via paired passive synergy tomes.
- **Vampire Survivors-style Progression**: smooth XP curve, tiered XP gems, smart 3-card level-up drafts (`NEW`, `LV X → Y`, `★ EVOLUTION ★`), draft rerolls, and Wave Shop.
- **Expanding Multi-Biome Arena** with campfires, jump pads, teleporters, shrines, breakable crates, elites, bosses (Wave 5 & Wave 10), and optional Endless mode.
- **Perspective arena view** with near/far world scaling, trapezoid floor tiles, a velocity-led follow camera, and elevation-aware character shadows across Android and PC.
- **Wave-clear shop breaks**, a one-second Hex Reaver stun, boss-range player warps, a five-second berserk shield, and empowered boss minions.
- **Floor scaling and tactics**: enemy damage rises by 20% per floor, the exit portal waits for the floor boss, and ranged enemies seek clear firing angles around walls.
- **Animated RPG enemy silhouettes** with articulated legs and arms, attack poses, hit reactions, and distinct elite and boss effects.
- **Procedural Audio Engine**: 5 battle tracks, Boss Overdrive, Cozy Shop Jam, and 18 arcade SFX synthesized in real time (zero external audio files).
- **Persistent Meta-Progression**: best wave/kills/combo, silver bank, armory upgrades, and trophies saved via DataStore on Android and `~/.nexisplayground/records.properties` on PC.

---

## Play on PC (Windows / Linux / macOS)

### Requirements (Zero-Install — Everything Pre-Bundled)
- **Nothing to install, no Java required, no terminal window.** Download **`NexisPlayground-Windows-x64.zip`** from **GitHub Releases**, unzip it anywhere, and double-click **`NexisPlayground.exe`** (the full Java runtime, artwork, audio, and game files are all pre-bundled inside).
- Developers building from source can run `run.bat` once, which builds the standalone `NexisPlayground.exe` bundle and creates a **`Nexi's Playground`** shortcut.

### One-Click Launch (Windows)
Run from the repo root:
```bat
run.bat
```
(or `play-pc.bat`)
- On first run (or with `run.bat --build`), it builds the standalone runnable distribution (`packageUberJarForCurrentOS`).
- Subsequent launches start immediately.

### Build / Run via Gradle
```bat
cd pc-desktop
gradlew.bat run
```
To build a standalone runnable uber-JAR:
```bat
cd pc-desktop
gradlew.bat packageUberJarForCurrentOS
```
To package a native desktop app bundle (`.exe` / `.msi` / `.dmg` / `.deb`):
```bat
cd pc-desktop
gradlew.bat createDistributable
```

### PC Controls

| Input | Action |
|---|---|
| `WASD` / `Arrow Keys` | Move (8-directional, diagonal-normalized) |
| `Mouse Move` | Optional subtle aim indicator |
| `Mouse Click` | Click menus, draft cards, and shop offers |
| `Space` / `Left Shift` | Dash |
| `E` / `Q` / `Right-Click` | Hero Signature Ability |
| `1` / `2` / `3` | Pick Level-Up or Shrine Draft Card |
| `R` | Reroll Draft or Shop |
| `Enter` | Start Run (Title Screen) / Next Wave (Shop) |
| `Tab` | Toggle Minimap |
| `Esc` / `P` | Pause / Resume |
| `M` | Toggle Music |
| `N` | Next Music Track |
| `F11` | Toggle Fullscreen |

Save file location: `%USERPROFILE%\.nexisplayground\records.properties` (Windows) or `~/.nexisplayground/records.properties` (Linux/macOS).

---

## Build Android APK

The root Android project uses AGP `9.1.1` / Kotlin `2.4.21` / Gradle `9.3.1` and remains untouched by the desktop subproject:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

Android also supports connected hardware keyboards (`WASD`, Arrow Keys, `Space`, `E`/`Q`, `1`-`3`, `Esc`/`P`, `R`, `Enter`, `M`/`N`, `Tab`).

---

## Project Layout

- `app/` — Android app module (`:app`) and shared core Kotlin sources:
  - `game/` — `GameModels.kt`, `GameCatalog.kt`, `GameEngine.kt`, `GameCombat.kt`, `PlaygroundWorld.kt`, cross-platform `ArenaCanvas.kt` & `Arena*Draw*.kt`
  - `audio/` — Pure-Kotlin `SoundEngine.kt` (`PcmAudioSink` interface) + `MusicTracks.kt`
  - `ui/` — Platform-agnostic dark-glass Compose UI (zero `com.example.R` coupling)
  - `data/GamePrefs.kt` — Android DataStore records persistence
  - `MainActivity.kt` — Android host, `AudioTrack` sink, font/banner injection, touch & hardware keyboard input
- `pc-desktop/` — Standalone Compose Multiplatform Desktop Gradle project sharing `app/src/main/java` directly (excluding `MainActivity.kt`, `GamePrefs.kt`, `GameViewModel.kt`):
  - `src/main/kotlin/com/example/desktop/DesktopMain.kt` — 1280×720 resizable window, `F11` fullscreen, 60 FPS loop, full PC controls
  - `src/main/kotlin/com/example/desktop/DesktopResources.kt` — Classpath font & artwork loader
  - `src/main/kotlin/com/example/audio/DesktopPcmAudioSink.kt` — `javax.sound.sampled.SourceDataLine` audio sink
  - `src/main/kotlin/com/example/data/DesktopRecordsStore.kt` — Properties file records persistence
- `play-pc.bat` — One-click Windows launcher
