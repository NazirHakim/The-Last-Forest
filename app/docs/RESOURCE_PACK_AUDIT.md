# Resource Pack & Asset Audit — The Last Forest

Audit date: 2026-12-22
App version: `versionCode = 21`, `versionName = "21.0"`
Package: `com.aistudio.lastforest.kxmpzq`

## 1. Currently Bundled & Verified Assets

### Playable 3D Characters (CC0 1.0 Public Domain)
Source: Quaternius — Universal Base Characters [Standard] & Universal Animation Library [Standard] (`UAL1_Standard.glb`)
URLs: https://quaternius.com/packs/universalbasecharacters.html · https://quaternius.com/packs/universalanimationlibrary.html
License: CC0 1.0 Universal (Public Domain, commercial use allowed). See `THIRD_PARTY_ASSET_LICENSES.txt` for full details.

- `app/src/main/assets/models/explorer_male.glb` (1.2 MB) — Forest Explorer (default runner; **no extra hood attachment, no backpack, no cosmetic trail, no artificial ground shadow**) & Forest Guardian variant.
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

### Preview Artwork (`app/src/main/res/drawable/`)
- Home screen forest showcase scenes:
  - `img_home_hero_left_runner.jpg` (default left-framed adventurer trail scene)
  - `img_home_forest_clearing.jpg` (misty mossy forest clearing)
  - `img_home_forest_ridge.jpg` (blue-hour dawn forest ridge)
- Legacy hero wallpaper retained on disk: `img_realistic_forest_hero_1797607963186.jpg`
- Dedicated world previews (**4 of 24 worlds**):
  1. World 1 (`DARK_SPOOKY` — Dark Highway)
  2. World 2 (`CYBERPUNK` — Neon City)
  3. World 3 (`GREEN_DAYLIGHT` — Village Life)
  4. World 8 (`CHRISTMAS` — Snowbound Road — `img_world_snowbound_road.jpg`)
- The remaining **20 worlds** render procedural previews from biome palettes and `SceneryKit` silhouettes.

## 2. All 24 Worlds Status Table

All 24 worlds share the 5 Poly Haven PBR texture pairs above and generate distinct sky/fog/lighting/obstacle palettes plus unique procedural music parameters (key semitone shift, chord rotation, tempo, brightness, pattern seed). **None** of the 24 worlds has a separate standalone downloaded 3D world prop/building pack per world.

| # | Enum Key | Display Name | `SceneryKit` | Dedicated Preview | Custom Stage Flag | Music Profile |
|---|----------|--------------|--------------|-------------------|-------------------|---------------|
| 1 | `DARK_SPOOKY` | Dark Highway | `DARK_HIGHWAY` | Yes (`drawable/`) | `true` | Unique synthesized (single-track, smooth switch) |
| 2 | `CYBERPUNK` | Neon City | `NEON_CITY` | Yes (`drawable/`) | `true` | Unique synthesized (single-track, smooth switch) |
| 3 | `GREEN_DAYLIGHT` | Village Life | `VILLAGE_LIFE` | Yes (`drawable/`) | `true` | Unique synthesized (single-track, smooth switch) |
| 4 | `FUTURE_WORLD` | Future World | `NEON_CITY` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 5 | `CARTOON` | Vintage Streets | `VILLAGE_LIFE` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 6 | `RAINFALL_BOULEVARD` | Rainfall Boulevard | `CITY_URBAN` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 7 | `RETRO_8BIT` | Desert Run | `DESERT_CANYON` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 8 | `CHRISTMAS` | Snowbound Road | `SNOW_ALPINE` | Yes (`drawable/`) | `false` | Upgraded cinematic orchestral synth (winter chime + strings) |
| 9 | `COASTAL_DRIVE` | Coastal Drive | `COASTAL_BEACH` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 10 | `INDUSTRIAL_ZONE` | Industrial Zone | `INDUSTRIAL_ZONE` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 11 | `MIDNIGHT_EXPRESS` | Midnight Express | `DARK_HIGHWAY` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 12 | `ANIME` | Japanese Streets | `CITY_URBAN` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 13 | `DOWNTOWN_RUSH` | Downtown Rush | `CITY_URBAN` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 14 | `GHOST_TOWN` | Ghost Town | `DESERT_CANYON` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 15 | `REALISTIC` | Golden Sunset | `VILLAGE_LIFE` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 16 | `MOUNTAIN_PASS` | Mountain Pass | `SNOW_ALPINE` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 17 | `CARNIVAL_AVENUE` | Carnival Avenue | `CITY_URBAN` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 18 | `AIRPORT_RUNWAY` | Airport Runway | `INDUSTRIAL_ZONE` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 19 | `HIGHWAY_2050` | Highway 2050 | `NEON_CITY` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 20 | `ANCIENT_KINGDOM` | Ancient Kingdom | `ANCIENT_STONE` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 21 | `APOCALYPSE_ROAD` | Apocalypse Road | `DARK_HIGHWAY` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 22 | `TROPICAL_PARADISE` | Tropical Paradise | `COASTAL_BEACH` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 23 | `UNDERGROUND_ESCAPE` | Underground Escape | `UNDERGROUND_TUNNEL` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |
| 24 | `THE_FINAL_JOURNEY` | The Final Journey | `ANCIENT_STONE` | Procedural | `false` | Unique synthesized (single-track, smooth switch) |

## 3. Missing / Incomplete Resource Packs (Honest Status)
- **0 of 24** worlds have standalone downloaded per-biome 3D prop/building/material packs.
- **4 of 24** worlds (`DARK_SPOOKY`, `CYBERPUNK`, `GREEN_DAYLIGHT`, `CHRISTMAS`) have dedicated bundled preview illustrations; **3 of 24** have `isFullCustomStage = true`.
- **20 of 24** worlds rely on procedural previews and shared Poly Haven PBR textures paired with 10 reusable `SceneryKit` layouts.
- **Forest Guardian** (Lv 5) reuses `explorer_male.glb` with distinct emerald-gold ranger tinting, crest/scarf styling, and short male ranger preview (no separate 5th GLB file bundled).
- **Audio**: No pre-recorded `.ogg`/`.mp3` soundtrack files are bundled; `ForestMusicSynthesizer` renders real-time warm multi-voice orchestral strings, legato woodwind/horn motifs, deep frame-drum swells, and woodland ambience.

## 4. Character & Rendering Cleanup (Completed)
- `hasScarfAttachment = false` across all 5 characters (`FOREST_EXPLORER`, `NIGHT_WANDERER`, `SHADOW_RUNNER`, `FOREST_SURVIVOR`, `GUARDIAN_OF_THE_FOREST`).
- `hasShoulderCrest = false` on `FOREST_EXPLORER`, `NIGHT_WANDERER` (Maya), `SHADOW_RUNNER` (Leo), and `FOREST_SURVIVOR` (Aria).
- `hasHoodAttachment = false`, `hasBackpack = false`, and `hasGuardianHalo = false` across all 5 characters.
- Artificial runner ground shadow omitted in `ForestGLRenderer.renderShadows()`.

## 5. Recommended Next Asset Steps
1. Import commercially cleared (CC0/CC-BY) distinct biome texture & prop packs for Alpine Snow, Desert Canyon, Cyber/Urban City, Coastal, Industrial, Ancient Stone, Underground Tunnel, and Village worlds.
2. Add a 5th dedicated rigged GLB mesh for the Forest Guardian tier if desired.
3. Add dedicated preview renders for Worlds 4–24.
4. Profile APK size, texture compression (ETC2/ASTC), GPU memory, and thermal behavior on physical Android phones.
