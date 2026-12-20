# Resource Pack Audit — The Last Forest

Audit date: 2026-12-20

## What is currently included

- `app/src/main/assets/models/explorer_male.glb`: one bundled rigged character model.
- `app/src/main/assets/textures/`: shared PBR texture maps for bark, forest floor, leaves, mossy rock, and mud/leaves (albedo plus normal/roughness maps).
- `app/src/main/res/drawable/`: dedicated world preview artwork for Dark Highway, Neon City, and Village Life, plus the forest hero/loading artwork and shared road/environment textures.
- `GameTheme` / `SceneryKit`: 24 world configurations using procedural scenery, lighting, colour palettes, fog, and obstacle settings.

## What is not included yet

- There is no complete set of 24 independent world resource packs.
- Only three worlds have dedicated full preview images; the remaining world previews are drawn procedurally from theme colour and scenery settings.
- There is one bundled GLB character model, not separate GLB models for the girl, athletic male, and fantasy character concepts.
- This update does not add new third-party 3D models or world texture packs.

## Asset attribution recorded in the repository

- Quaternius Universal Base Characters — CC0 1.0 Public Domain.
- Poly Haven environment PBR textures — CC0 1.0 Public Domain.

Keep the original asset source and licence information with every future imported pack. Verify the licence of each individual download before including it in a commercial release. Do not treat a preview image or a procedural colour palette as a complete resource pack.

## Next asset work required

1. Import distinct, licensed environment sets for the remaining worlds (ground, bark/foliage/rock materials, props, and world-specific set dressing).
2. Add separate rigged character models and verify their running, jumping, and sliding animations against the existing player controller.
3. Add an asset manifest with source URL, creator, licence, and included file paths for each pack.
4. Test asset size, texture compression, memory use, and load time on representative Android devices.
