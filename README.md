# The Last Forest

A 3D landscape endless runner for Android built with Kotlin, Jetpack Compose, and OpenGL ES 2.0. Play offline as a hooded explorer sprinting along scenic woodland and road environments, dodging obstacles, collecting coins, unlocking worlds, and chasing high scores.

> **Development Status:** Testing / Beta

## Features

- **3D Endless Runner Gameplay**: Behind-the-runner perspective featuring a rigged 3D character (`explorer_male.glb`) with smooth animated idle, sprint, jump, land, crouch/slide, and collision transitions.
- **PBR Environment Textures**: Poly Haven CC0 material textures for road, dirt, rock, grass, snow, bark, leaves, and terrain detail.
- **Weather & Lighting Modes**: Switch between Clear, Rain, Snow, and Day / Night lighting right from Settings.
- **Controls**: Supports both **Touch Controls** and **Gyroscope Controls** with one-tap recalibration.
- **Progression & Offline Persistence**: Coins, high scores, unlocked worlds/themes, player name, stats history, and settings are saved locally offline via Room.
- **Procedural Audio**: Built-in synthesized audio effects and toggleable sound settings with no external audio files required.
- **Responsive Settings UI**: Scrollable single-column Settings layout with wrapping labels, accessible touch targets (`>= 48.dp`), and an explicit Close button.

## Downloads

- **Latest Release (recommended for permanent downloads):**  
  [GitHub Releases — Latest](https://github.com/NazirHakim/The-Last-Forest/releases/latest)
- **Automated Build Artifacts (short-term, expire after 30 days for debug / 90 days for release):**  
  [GitHub Actions — Android Build & Release](https://github.com/NazirHakim/The-Last-Forest/actions/workflows/android-build.yml)
- **Source Code:**  
  [https://github.com/NazirHakim/The-Last-Forest](https://github.com/NazirHakim/The-Last-Forest)

> **Note:** GitHub Actions artifacts are temporary and require a GitHub account to download. Permanent downloadable APKs are attached to GitHub Releases whenever a `v*` tag is pushed. If release signing secrets (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`) are not configured, tag releases fall back to a **debug-signed testing prerelease**.

## Android Compatibility & Tech Stack

- **Minimum Android Version:** Android 7.0 (API 24)
- **Target / Compile SDK:** API 37
- **Current App Version:** `15.0` (`versionCode 15`)
- **Language & UI:** Kotlin, Jetpack Compose (Material 3)
- **3D Rendering:** OpenGL ES 2.0 + custom GLB/glTF skeletal loader
- **Local Storage:** AndroidX Room (offline SQLite, schema migrations preserved)
- **Audio & Sensors:** Android `AudioTrack` procedural synth + `SensorManager` gyroscope

## Controls & Gameplay

- **Lane Shifting:** Swipe left/right (Touch mode) or tilt device (Gyroscope mode).
- **Jump:** Swipe up to vault over obstacles.
- **Slide / Crouch:** Swipe down to slide under overhead barriers.
- **Settings:** Adjust Weather, Lighting (Day/Night), Audio, Controls & Gyroscope recalibration, Graphics quality, Worlds/Themes, Player Name, Stats & History, Credits, and Reset options.

## Build from Source

Prerequisites: JDK 17, Android SDK matching `compileSdk = 37` / `minSdk = 24`.

```bash
# Run unit and Robolectric tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

The debug APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

For signed release builds and Google Play submission, configure the following GitHub Actions repository secrets (never commit keystores or passwords):
- `KEYSTORE_BASE64` (base64-encoded `.jks` upload keystore with key alias `upload`)
- `STORE_PASSWORD`
- `KEY_PASSWORD`

```bash
./gradlew :app:assembleRelease :app:bundleRelease
```

The signed Play Store upload bundle is generated at `app/build/outputs/bundle/release/app-release.aab` when a version tag (for example `v1.0.0`) is pushed and all signing secrets are configured. For local release builds, set `KEYSTORE_PATH` to your keystore file path as well as the store/key passwords. The debug APK is for testing only and must not be submitted to Google Play.

## Screenshots

Real gameplay screenshots have not been uploaded yet. See [docs/screenshots/README.md](docs/screenshots/README.md) for the exact target filenames (`gameplay-jungle.png`, `gameplay-snow.png`, `gameplay-character.png`, `game-settings.png`, `game-over.png`) and capture tips.

Store listing draft copy and asset checklists are in [docs/STORE_LISTING.md](docs/STORE_LISTING.md).

## Bug Reporting & Contributing

- Found a visual glitch, clipping issue, crash, or gameplay bug? Open an issue on GitHub with your Android version, device model, screen resolution, and steps to reproduce.
- Pull requests are welcome. Please keep existing gameplay, saved progress, Room migrations, and unit tests passing (`./gradlew :app:testDebugUnitTest`).
- Never commit API keys, keystores, passwords, or private credentials.

## Asset Credits

- **3D Character Model:** Quaternius — Universal Base Characters (CC0 1.0 Public Domain)
- **Environment PBR Textures:** Poly Haven (CC0 1.0 Public Domain)

## License

**Pending selection** — No open-source license file has been added yet. Until the repository owner selects and commits a license (e.g., MIT, Apache-2.0, GPL-3.0), standard copyright applies to original source code. Third-party CC0 assets remain under their original CC0 1.0 terms.

## Suggested GitHub Topics

`android-game` `kotlin` `endless-runner` `3d-game` `open-source-game` `opengl-es` `mobile-game` `jungle-game` `offline-game`
