# Resource Pack & Asset Audit — The Last Forest

Audit date: 2026-12-21
App version: `versionCode = 14`, `versionName = "14.0"`

## 1. Currently Bundled & Verified Assets

### Playable 3D Characters (CC0 1.0 Public Domain)
Source: Quaternius — Universal Base Characters [Standard] & Universal Animation Library [Standard] (`UAL1_Standard.glb`)
URLs: https://quaternius.com/packs/universalbasecharacters.html · https://quaternius.com/packs/universalanimationlibrary.html
License: CC0 1.0 Universal (Public Domain, commercial use allowed). See `THIRD_PARTY_ASSET_LICENSES.txt` for full details.

- `app/src/main/assets/models/explorer_male.glb` (1.2 MB) — Default Young Hooded Runner (paired with draped procedural hood attachment; NO backpack) & Forest Guardian variant.
- `app/src/main/assets/models/female_adventurer.glb` (1.05 MB) — Maya • Girl Adventure Runner (`Smooth_Female_Casual`).
- `app/src/main/assets/models/male_runner.glb` (1.15 MB) — Leo • Athletic Gym Boy (`Smooth_Male_LongSleeve`).
- `app/src/main/assets/models/female_alt.glb` (1.03 MB) — Aria • Fantasy Forest Explorer (`Smooth_Female_Alternative`).

### Shared Environment PBR Textures (CC0 1.0 Public Domain)
Source: Poly Haven (https://polyhaven.com/textures)
License: CC0 1.0 Universal (Public Domain, commercial use allowed).

- `app/src/main/assets/textures/bark_brown_diff.jpg` & `bark_brown_nor.jpg`
- `app/src/main/assets/textures/forest_floor_diff.jpg` & `forest_floor_nor.jpg`
- `app/src/main/assets/textures/forest_leaves_diff.jpg` & `forest_leaves_nor.jpg`
- `app/src/main/assets/textures/mossy_rock_diff.jpg` & `mossy_rock_nor.jpg`
- `app/src/main/assets/textures/mud_leaves_diff.jpg` & `mud_leaves_nor.jpg`

### Preview Artwork & World Configurations
- `app/src/main/res/drawable/`: Hero forest wallpaper (`img_realistic_forest_hero_1797607963186`) plus dedicated preview artwork for **Dark Highway** (`DARK_SPOOKY`), **Neon City** (`CYBERPUNK`), and **Village Life** (`GREEN_DAYLIGHT`).
- `GameTheme` / `SceneryKit`: 24 world configurations sharing the bundled environment textures above and applying procedural geometry, fog, sky, lighting, obstacle palettes, and per-world procedural music variations (unique key, chord rotation, tempo, brightness, and harp motif).

## 2. Missing / Incomplete Resource Packs (Honest Status)

- There are **not** 24 independent downloaded 3D world resource packs (unique buildings, props, ground/rock/tree texture sets per biome). Procedural colors, lighting, and preview images are not complete standalone world resource packs.
- Only **3 of 24** worlds have dedicated preview illustrations (`DARK_SPOOKY`, `CYBERPUNK`, `GREEN_DAYLIGHT`); the remaining 21 previews are rendered procedurally from theme colors and scenery silhouettes.
- **Forest Guardian** (Lv 5) reuses `explorer_male.glb` with cloak/crest styling rather than a 5th separate GLB mesh.

## 3. Recommended Next Asset Steps
1. Import commercially cleared (CC0/CC-BY) distinct biome texture & prop packs for Alpine Snow, Desert Canyon, Cyber/Urban City, Coastal, and Village worlds.
2. Add a 5th dedicated rigged GLB mesh for the Forest Guardian tier if desired.
3. Add dedicated preview renders for the remaining 21 worlds.
4. Profile APK size, texture compression (ETC2/ASTC), GPU memory, and thermal behavior on physical Android phones.
