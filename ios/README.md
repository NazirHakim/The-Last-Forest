# iOS Port — The Last Forest

This directory documents preparation for porting **The Last Forest** to iOS while keeping the existing Android app intact.

> **Status:** Architecture and portability documentation only. No Xcode project or iOS build exists yet because this repository is currently developed in a Linux environment without macOS or Xcode.

## What Is Already Prepared

- Exact portability audit of every Kotlin module in [ARCHITECTURE.md](ARCHITECTURE.md).
- Identification of 5 pure-Kotlin gameplay engine files ready for Kotlin Multiplatform (`commonMain`).
- Minimal refactor plan for `GameModels.kt` (removing the single `androidx.compose.ui.graphics.Color` dependency) and extracting `YoungRunnerKinematics` into shared code.
- Asset reuse strategy for the bundled Quaternius CC0 GLB character (`explorer_male.glb`) and 10 Poly Haven CC0 PBR textures.

## What Remains Android-Specific

- OpenGL ES 2.0 renderer (`ForestGLRenderer`, `ForestGLSurfaceView`, `ShaderProgram`, `GltfAssetLoader`, `PbrTextureFactory`, `RoadSceneryFactory`)
- Procedural `AudioTrack` sound engine
- `SensorManager` gyroscope steering
- AndroidX Room database setup and migrations
- Jetpack Compose UI screens and `MainActivity`
- Google Play In-App Review helper

## What Must Be Built on macOS for iOS

1. Extract the pure-Kotlin engine and models into a `shared/` KMP module producing an iOS XCFramework.
2. Create a real Xcode project (`iosApp/`) on macOS with:
   - **SwiftUI** screens matching Home, Onboarding, Gameplay HUD, Settings (with wrapping labels and Close button), Shop, History, and Game Over.
   - **Metal (`MTKView`)** renderer consuming `GameEngine` state snapshots and rendering `explorer_male.glb` + Poly Haven textures.
   - **`AVAudioEngine`** procedural audio bridge.
   - **`CoreMotion`** gyroscope controller with recalibration.
   - **SQLDelight or Room KMP** local offline persistence.
   - **`StoreKit`** review prompt (`SKStoreReviewController`).

## Required Apple Tools & Credentials

- macOS computer with **Xcode 15 or newer**
- **Kotlin/Native** toolchain (bundled via Gradle KMP plugin) + JDK 17
- **Apple Developer Program** membership (required for physical iPhone provisioning, TestFlight, and App Store submission; free Apple ID suffices for local Simulator builds)

## Build & Test Steps (Once Created on macOS)

1. From the repo root, build the shared framework:
   ```bash
   ./gradlew :shared:assembleXCFramework
   ```
2. Open `iosApp/TheLastForest.xcodeproj` in Xcode.
3. Select an iOS Simulator (e.g., iPhone 15 landscape) and press **Run** (`Cmd+R`).
4. Verify gameplay controls (touch swipes + CoreMotion tilt on physical device), offline persistence across restarts, audio toggles, weather/lighting modes, and Settings layout on narrow landscape screens.
