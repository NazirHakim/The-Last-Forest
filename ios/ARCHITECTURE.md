# iOS Port Architecture — The Last Forest

This document maps the actual Kotlin source files in this Android repository to a realistic **Kotlin Multiplatform (KMP) + native iOS (SwiftUI + Metal)** architecture. No fake Xcode project is committed here; this is an engineering blueprint derived directly from inspecting the current codebase.

## 1. File-by-File Portability Inventory

### A. Ready for `shared/src/commonMain` (100% Pure Kotlin)
These files contain zero Android or Compose imports and can move into a KMP shared module immediately:

- `app/src/main/java/com/example/game/engine/GameEngine.kt`
- `app/src/main/java/com/example/game/engine/PlayerController.kt`
- `app/src/main/java/com/example/game/engine/TreeGenerator.kt`
- `app/src/main/java/com/example/game/engine/DifficultyProgression.kt`
- `app/src/main/java/com/example/game/engine/CollisionDetector.kt`

### B. Nearly Portable (Minor Refactor Needed)
- `app/src/main/java/com/example/game/model/GameModels.kt`
  - Only non-stdlib dependency: `androidx.compose.ui.graphics.Color`, used solely by `composeAccent()` and `composeSurfaceTint()` extension helpers on `GameTheme`.
  - Refactor: move raw ARGB hex/long color values into `commonMain`, and keep `composeAccent()` / `composeSurfaceTint()` in Android (`androidApp/`) and SwiftUI `Color(argb:)` helpers in iOS (`iosApp/`).
- `app/src/main/java/com/example/game/renderer/YoungRunnerMeshFactory.kt`
  - The pure math class `YoungRunnerKinematics` (and `RunnerPoseAngles`) has zero Android/GL dependencies and should be split into its own `commonMain` file so both Android and iOS can share stride/blend math if needed.

### C. Android-Only Subsystems & iOS Equivalents

| Current Android File / Package | Android Dependency | Proposed iOS Equivalent |
| --- | --- | --- |
| `renderer/ForestGLRenderer.kt`, `ForestGLSurfaceView.kt`, `ShaderProgram.kt`, `PbrTextureFactory.kt`, `GltfAssetLoader.kt`, `MeshBuilder.kt`, `RoadSceneryFactory.kt`, `YoungRunnerMeshFactory.kt` (geometry) | OpenGL ES 2.0, `GLSurfaceView` / `TextureView`, `android.graphics.Bitmap` | **Metal (`MTKView`)** + custom shader pipeline (MSL), or SceneKit/RealityKit; load `explorer_male.glb` via `GLTFKit2` / custom parser + `MTKTextureLoader` for Poly Haven JPGs |
| `audio/ProceduralAudioEngine.kt` | `android.media.AudioTrack` | **`AVAudioEngine`** with `AVAudioSourceNode` driving the same procedural synthesis math |
| `sensor/GyroscopeController.kt` | `android.hardware.SensorManager` | **`CoreMotion`** (`CMMotionManager` device motion / roll attitude) |
| `data/LastForestDatabase.kt`, `LastForestDao.kt`, `GameEntities.kt`, `GameRepository.kt` | AndroidX Room (Android SQLite) | **Room KMP** or **SQLDelight** in `commonMain`, preserving identical schema and migrations (`1 -> 2 -> 3 -> 4`) |
| `review/PlayReviewHelper.kt` | Google Play In-App Review | **`StoreKit`** (`SKStoreReviewController` / `requestReview`) |
| `ui/*`, `MainActivity.kt` | Jetpack Compose / Android `ComponentActivity` | **SwiftUI** native UI shell (recommended) or Compose Multiplatform UI |

## 2. Proposed KMP Repository Layout

```text
The-Last-Forest/
├── shared/                     # Kotlin Multiplatform shared module
│   └── src/
│       └── commonMain/
│           └── kotlin/com/example/game/
│               ├── engine/     # GameEngine, PlayerController, TreeGenerator, DifficultyProgression, CollisionDetector
│               ├── model/      # GameModels (without Compose Color helpers)
│               ├── animation/  # Extracted YoungRunnerKinematics & RunnerPoseAngles
│               └── data/       # Optional shared repository contract / Room KMP or SQLDelight
├── androidApp/                 # Existing Android app (moved or kept at app/ via Gradle)
│   └── ...                     # Jetpack Compose UI, OpenGL ES 2.0 renderer, AudioTrack, SensorManager
└── iosApp/                     # Created on macOS in Xcode
    ├── TheLastForest.xcodeproj
    └── TheLastForest/
        ├── App.swift
        ├── GameView.swift      # SwiftUI HUD, Settings, Home, Shop, History, Game Over
        ├── MetalRenderer.swift # MTKView consuming GameEngine state snapshots
        ├── AudioBridge.swift   # AVAudioEngine procedural synth
        └── MotionBridge.swift  # CoreMotion gyroscope + recalibration
```

## 3. Shared Data Boundary

On every frame, iOS calls `GameEngine.stepGameplay(dt)` from the `MTKView` draw callback (or a `CADisplayLink` loop) and renders directly from:
- `PlayerRenderSnapshot` (lane X, height Y, jump/slide/landing/death states, speed, lateral velocity)
- Active `trees` / obstacles, `coins`, `roadSegments`, `coinBursts`, and weather particles
- Equipped `GameTheme`, `WeatherMode`, `TimeOfDayMode`, `CharacterCosmetic`, and `RunnerEffect`

## 4. Direct Asset Reuse

All bundled CC0 assets can be reused unchanged inside the iOS app bundle:
- `app/src/main/assets/models/explorer_male.glb` (Quaternius CC0 rigged character, 65 joints, 8 animations: `Idle_Loop`, `Jog_Fwd_Loop`, `Sprint_Loop`, `Jump_Start`, `Jump_Loop`, `Jump_Land`, `Crouch_Fwd_Loop`, `Death01`)
- `app/src/main/assets/textures/*.jpg` (10 Poly Haven CC0 512×512 PBR diffuse & normal maps)

Converting `explorer_male.glb` to `.usdz` is optional if you later choose RealityKit/SceneKit instead of a custom Metal GLB loader.
