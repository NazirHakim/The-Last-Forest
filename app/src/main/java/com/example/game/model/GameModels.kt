package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class RenderStyle(val shaderStyleId: Int) {
    MOONLIT_CONIFER(0),
    DAYLIGHT_OLD_GROWTH(1),
    AUTUMN_WOODLANDS(2),
    WINTER_ALPINE(3),
    BIOLUMINESCENT_DEEPWOODS(4),
    REDWOOD_CANYON(5),
    TWILIGHT_GROVE(6),
    GOLDEN_HOUR_CINEMATIC(7)
}

/**
 * Architectural & roadside prop kit used for rendering each of the 24 road adventure worlds.
 * The three flagship stages (Dark Highway, Neon City, Village Life) ship with full custom
 * roadside scenery compositions, textures, lighting, and hero previews.
 */
enum class SceneryKit {
    DARK_HIGHWAY,
    NEON_CITY,
    VILLAGE_LIFE,
    CITY_URBAN,
    DESERT_CANYON,
    SNOW_ALPINE,
    COASTAL_BEACH,
    INDUSTRIAL_ZONE,
    ANCIENT_STONE,
    UNDERGROUND_TUNNEL
}

enum class WeatherMode(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val wetnessBoost: Float,
    val snowAmount: Float,
    val windStrength: Float,
    val fogDensityMult: Float,
    val skyDarken: Float,
    val sunBoost: Float
) {
    SUNNY(
        id = "sunny",
        displayName = "Sunny",
        subtitle = "Warm golden sunlight, dry trail & gentle breeze",
        wetnessBoost = 0f,
        snowAmount = 0f,
        windStrength = 0.25f,
        fogDensityMult = 0.85f,
        skyDarken = 0f,
        sunBoost = 1.15f
    ),
    RAIN(
        id = "rain",
        displayName = "Rain",
        subtitle = "Falling rain streaks, wet reflective ground & soft drizzle",
        wetnessBoost = 0.82f,
        snowAmount = 0f,
        windStrength = 0.55f,
        fogDensityMult = 1.35f,
        skyDarken = 0.34f,
        sunBoost = 0.72f
    ),
    SNOW(
        id = "snow",
        displayName = "Snow",
        subtitle = "Drifting snowflakes, frosted surfaces & cold alpine wind",
        wetnessBoost = 0.10f,
        snowAmount = 0.78f,
        windStrength = 0.40f,
        fogDensityMult = 1.28f,
        skyDarken = 0.12f,
        sunBoost = 0.90f
    ),
    WIND(
        id = "wind",
        displayName = "Wind",
        subtitle = "Strong foliage sway, blowing leaves & surging gusts",
        wetnessBoost = 0f,
        snowAmount = 0f,
        windStrength = 1.35f,
        fogDensityMult = 1.05f,
        skyDarken = 0.08f,
        sunBoost = 0.98f
    );

    companion object {
        fun fromId(id: String): WeatherMode = entries.find { it.id == id } ?: SUNNY
    }
}

enum class TimeOfDayMode(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    AUTO(
        id = "auto",
        displayName = "Auto",
        subtitle = "Follow each world's native dusk, day, or night mood"
    ),
    DAY(
        id = "day",
        displayName = "Day",
        subtitle = "Crisp natural daylight with elevated sun & warm sky bounce"
    ),
    NIGHT(
        id = "night",
        displayName = "Night",
        subtitle = "Deep slate-blue starry sky, cool moonlight & warm lamps"
    );

    companion object {
        fun fromId(id: String): TimeOfDayMode = entries.find { it.id == id } ?: AUTO
    }
}

enum class AudioMode(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val rawResName: String,
    val trackTitle: String,
    val composer: String,
    val isrc: String,
    val durationText: String,
    val sourceUrl: String,
    val downloadUrl: String,
    val licenseName: String,
    val licenseUrl: String,
    val attributionRequired: Boolean,
    val modifications: String,
    val accentHex: Long
) {
    ADVENTURE_ENERGY(
        id = "adventure",
        displayName = "Adventure / Energy",
        subtitle = "Cinematic orchestral adventure with strings, brass & percussion",
        rawResName = "music_adventure_energy",
        trackTitle = "Call to Adventure",
        composer = "Kevin MacLeod (incompetech.com)",
        isrc = "USUAN1300022",
        durationText = "04:07",
        sourceUrl = "https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1300022",
        downloadUrl = "https://incompetech.com/music/royalty-free/mp3-royaltyfree/Call%20to%20Adventure.mp3",
        licenseName = "Creative Commons: By Attribution 4.0 License (CC BY 4.0)",
        licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
        attributionRequired = true,
        modifications = "Transcoded from MP3 to stereo Ogg Vorbis (44.1 kHz, q1) and loudness-normalized to -16 LUFS for offline mobile playback.",
        accentHex = 0xFF52E0A2
    ),
    CHILL(
        id = "chill",
        displayName = "Chill",
        subtitle = "Relaxed lofi instrumental beats with soft keys, sax & warm groove",
        rawResName = "music_chill",
        trackTitle = "Study And Relax",
        composer = "Kevin MacLeod (incompetech.com)",
        isrc = "USUAN1900030",
        durationText = "03:43",
        sourceUrl = "https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1900030",
        downloadUrl = "https://incompetech.com/music/royalty-free/mp3-royaltyfree/Study%20And%20Relax.mp3",
        licenseName = "Creative Commons: By Attribution 4.0 License (CC BY 4.0)",
        licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
        attributionRequired = true,
        modifications = "Transcoded from MP3 to stereo Ogg Vorbis (44.1 kHz, q1) and loudness-normalized to -16 LUFS for offline mobile playback.",
        accentHex = 0xFF7BC8E8
    ),
    RELAXING_PIANO(
        id = "relax",
        displayName = "Relaxing Piano",
        subtitle = "Gentle, calm & emotional solo piano for quiet forest runs",
        rawResName = "music_relaxing_piano",
        trackTitle = "Danse Morialta",
        composer = "Kevin MacLeod (incompetech.com)",
        isrc = "USUAN1200026",
        durationText = "03:56",
        sourceUrl = "https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1200026",
        downloadUrl = "https://incompetech.com/music/royalty-free/mp3-royaltyfree/Danse%20Morialta.mp3",
        licenseName = "Creative Commons: By Attribution 4.0 License (CC BY 4.0)",
        licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
        attributionRequired = true,
        modifications = "Transcoded from MP3 to stereo Ogg Vorbis (44.1 kHz, q1) and loudness-normalized to -16 LUFS for offline mobile playback.",
        accentHex = 0xFFB8A9F5
    ),
    JAZZ(
        id = "jazz",
        displayName = "Jazz",
        subtitle = "Smooth lounge jazz with vibraphone, piano, upright bass & drums",
        rawResName = "music_jazz",
        trackTitle = "Lobby Time",
        composer = "Kevin MacLeod (incompetech.com)",
        isrc = "USUAN1600054",
        durationText = "03:13",
        sourceUrl = "https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1600054",
        downloadUrl = "https://incompetech.com/music/royalty-free/mp3-royaltyfree/Lobby%20Time.mp3",
        licenseName = "Creative Commons: By Attribution 4.0 License (CC BY 4.0)",
        licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
        attributionRequired = true,
        modifications = "Transcoded from MP3 to stereo Ogg Vorbis (44.1 kHz, q1) and loudness-normalized to -16 LUFS for offline mobile playback.",
        accentHex = 0xFFF2C94C
    ),
    GYM_MOTIVATION(
        id = "gym_motivation",
        displayName = "Gym Motivation",
        subtitle = "High-energy driving percussion, basses & horns for fast runs",
        rawResName = "music_gym_motivation",
        trackTitle = "Movement Proposition",
        composer = "Kevin MacLeod (incompetech.com)",
        isrc = "USUAN1100778",
        durationText = "02:21",
        sourceUrl = "https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1100778",
        downloadUrl = "https://incompetech.com/music/royalty-free/mp3-royaltyfree/Movement%20Proposition.mp3",
        licenseName = "Creative Commons: By Attribution 4.0 License (CC BY 4.0)",
        licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
        attributionRequired = true,
        modifications = "Transcoded from MP3 to stereo Ogg Vorbis (44.1 kHz, q1) and loudness-normalized to -16 LUFS for offline mobile playback.",
        accentHex = 0xFFFF8A5B
    );

    val attributionText: String
        get() = "\"$trackTitle\" Kevin MacLeod (incompetech.com)\nLicensed under $licenseName\n$licenseUrl"

    companion object {
        val ADVENTURE: AudioMode get() = ADVENTURE_ENERGY
        val RELAX: AudioMode get() = RELAXING_PIANO

        fun fromId(id: String): AudioMode = entries.find { it.id == id } ?: ADVENTURE_ENERGY
    }
}

enum class ObstacleType {
    FULL_TRUNK,
    LOW_LOG,
    HIGH_BRANCH
}

enum class DifficultyStage(
    val stageNumber: Int,
    val title: String,
    val subtitle: String,
    val atmosphereLabel: String
) {
    STAGE_1_ENTRANCE(1, "Speed 1", "Warming up", "Jungle Breeze"),
    STAGE_2_DEEP_FOREST(2, "Speed 2", "Pick up the pace", "Rising Tempo"),
    STAGE_3_DARK_WOODS(3, "Speed 3", "Logs & vines ahead", "Dense Canopy"),
    STAGE_4_FORBIDDEN(4, "Speed 4", "Fast lane weaving", "Deep Contrast"),
    STAGE_5_NIGHTMARE(5, "Speed 5", "High-speed sprint", "Relentless Pace"),
    STAGE_6_OVERDRIVE(6, "Speed 6", "Peak endurance", "Maximum Rush");

    val speedLabel: String get() = "Speed $stageNumber"
}

/**
 * All 24 Road Adventure worlds. Legacy enum constant names (DARK_SPOOKY, CYBERPUNK,
 * GREEN_DAYLIGHT, etc.) and IDs are preserved so existing Room databases, unlocked
 * worlds, Coins, and history records migrate seamlessly with zero data loss.
 */
enum class GameTheme(
    val id: String,
    val worldNumber: Int,
    val displayName: String,
    val subtitle: String,
    val unlockPointsCost: Int,
    val renderStyle: RenderStyle,
    val sceneryKit: SceneryKit,
    val isFullCustomStage: Boolean,
    val useRoadObstacles: Boolean,
    val wetRoadFactor: Float,
    val skyTopColor: Long,
    val skyBottomColor: Long,
    val fogColor: Long,
    val fogDensity: Float,
    val groundPrimaryColor: Long,
    val groundSecondaryColor: Long,
    val pathColor: Long,
    val trunkColor: Long,
    val foliagePrimaryColor: Long,
    val foliageSecondaryColor: Long,
    val accentGlowColor: Long,
    val celestialColor: Long,
    val particleColor: Long,
    val lightDirection: FloatArray,
    val musicBpm: Double = 118.0,
    val musicMinor: Boolean = true
) {
    DARK_SPOOKY(
        id = "dark_spooky",
        worldNumber = 1,
        displayName = "Dark Highway",
        subtitle = "Abandoned road, twilight fog, weathered parked cars & warm streetlights",
        unlockPointsCost = 0,
        renderStyle = RenderStyle.MOONLIT_CONIFER,
        sceneryKit = SceneryKit.DARK_HIGHWAY,
        isFullCustomStage = true,
        useRoadObstacles = true,
        wetRoadFactor = 0.25f,
        skyTopColor = 0xFF172634,
        skyBottomColor = 0xFF425967,
        fogColor = 0xFF334752,
        fogDensity = 0.0115f,
        groundPrimaryColor = 0xFF2E3C30,
        groundSecondaryColor = 0xFF212C23,
        pathColor = 0xFF45484C,
        trunkColor = 0xFF52493F,
        foliagePrimaryColor = 0xFF2A422E,
        foliageSecondaryColor = 0xFF3A573D,
        accentGlowColor = 0xFFE5A454,
        celestialColor = 0xFFC8D7E4,
        particleColor = 0xFF8EA5B2,
        lightDirection = floatArrayOf(-0.46f, 0.72f, -0.52f),
        musicBpm = 118.0,
        musicMinor = true
    ),
    CYBERPUNK(
        id = "cyberpunk",
        worldNumber = 2,
        displayName = "Neon City",
        subtitle = "Rain-damp futuristic boulevard, glowing neon signs & sleek parked cars",
        unlockPointsCost = 140,
        renderStyle = RenderStyle.BIOLUMINESCENT_DEEPWOODS,
        sceneryKit = SceneryKit.NEON_CITY,
        isFullCustomStage = true,
        useRoadObstacles = true,
        wetRoadFactor = 0.78f,
        skyTopColor = 0xFF0A1424,
        skyBottomColor = 0xFF23395A,
        fogColor = 0xFF1D3048,
        fogDensity = 0.013f,
        groundPrimaryColor = 0xFF242D38,
        groundSecondaryColor = 0xFF192029,
        pathColor = 0xFF3A414B,
        trunkColor = 0xFF38424F,
        foliagePrimaryColor = 0xFF1E565E,
        foliageSecondaryColor = 0xFF2C7F8C,
        accentGlowColor = 0xFF4AE8FF,
        celestialColor = 0xFFD9F6FF,
        particleColor = 0xFF69F0FF,
        lightDirection = floatArrayOf(-0.22f, 0.76f, -0.60f),
        musicBpm = 128.0,
        musicMinor = true
    ),
    GREEN_DAYLIGHT(
        id = "green_daylight",
        worldNumber = 3,
        displayName = "Village Life",
        subtitle = "Quiet rural road, tiled cottages, wooden fences, motorcycles & fields",
        unlockPointsCost = 80,
        renderStyle = RenderStyle.DAYLIGHT_OLD_GROWTH,
        sceneryKit = SceneryKit.VILLAGE_LIFE,
        isFullCustomStage = true,
        useRoadObstacles = false,
        wetRoadFactor = 0.08f,
        skyTopColor = 0xFF3C6890,
        skyBottomColor = 0xFFC2CEBF,
        fogColor = 0xFF93A195,
        fogDensity = 0.0085f,
        groundPrimaryColor = 0xFF4A6338,
        groundSecondaryColor = 0xFF354928,
        pathColor = 0xFF3E4042,
        trunkColor = 0xFF594330,
        foliagePrimaryColor = 0xFF375C2B,
        foliageSecondaryColor = 0xFF4E7538,
        accentGlowColor = 0xFFEBB862,
        celestialColor = 0xFFF2DFB4,
        particleColor = 0xFFD9CBA4,
        lightDirection = floatArrayOf(0.54f, 0.74f, -0.40f),
        musicBpm = 112.0,
        musicMinor = false
    ),
    FUTURE_WORLD(
        id = "future_world",
        worldNumber = 4,
        displayName = "Future World",
        subtitle = "Clean glass towers, minimalist skybridges & electric roadside vehicles",
        unlockPointsCost = 200,
        renderStyle = RenderStyle.DAYLIGHT_OLD_GROWTH,
        sceneryKit = SceneryKit.NEON_CITY,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.35f,
        skyTopColor = 0xFF284F78,
        skyBottomColor = 0xFFA8D4E6,
        fogColor = 0xFF8BB7CC,
        fogDensity = 0.0095f,
        groundPrimaryColor = 0xFF5B6975,
        groundSecondaryColor = 0xFF46535E,
        pathColor = 0xFF5E656E,
        trunkColor = 0xFF6E7B88,
        foliagePrimaryColor = 0xFF39767A,
        foliageSecondaryColor = 0xFF53A1A6,
        accentGlowColor = 0xFF7CF7E8,
        celestialColor = 0xFFF2FBFF,
        particleColor = 0xFFB8F8FF,
        lightDirection = floatArrayOf(0.35f, 0.85f, -0.38f),
        musicBpm = 124.0,
        musicMinor = false
    ),
    CARTOON(
        id = "cartoon",
        worldNumber = 5,
        displayName = "Vintage Streets",
        subtitle = "Old brick townhouses, classic parked sedans & warm amber street lamps",
        unlockPointsCost = 260,
        renderStyle = RenderStyle.AUTUMN_WOODLANDS,
        sceneryKit = SceneryKit.VILLAGE_LIFE,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.14f,
        skyTopColor = 0xFF3D4E61,
        skyBottomColor = 0xFFC79F78,
        fogColor = 0xFF9E8064,
        fogDensity = 0.011f,
        groundPrimaryColor = 0xFF685947,
        groundSecondaryColor = 0xFF4E4032,
        pathColor = 0xFF61584F,
        trunkColor = 0xFF634634,
        foliagePrimaryColor = 0xFF8E552E,
        foliageSecondaryColor = 0xFFB8793E,
        accentGlowColor = 0xFFF2BA68,
        celestialColor = 0xFFFFE1AB,
        particleColor = 0xFFE6BE8A,
        lightDirection = floatArrayOf(0.45f, 0.68f, -0.58f),
        musicBpm = 114.0,
        musicMinor = false
    ),
    RAINFALL_BOULEVARD(
        id = "rainfall_boulevard",
        worldNumber = 6,
        displayName = "Rainfall Boulevard",
        subtitle = "Storm-lit avenue, wet asphalt reflections & misty evening traffic",
        unlockPointsCost = 320,
        renderStyle = RenderStyle.MOONLIT_CONIFER,
        sceneryKit = SceneryKit.CITY_URBAN,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.88f,
        skyTopColor = 0xFF182430,
        skyBottomColor = 0xFF4A6073,
        fogColor = 0xFF3A4E5E,
        fogDensity = 0.014f,
        groundPrimaryColor = 0xFF363F47,
        groundSecondaryColor = 0xFF282F36,
        pathColor = 0xFF3D454D,
        trunkColor = 0xFF454E56,
        foliagePrimaryColor = 0xFF2B463F,
        foliageSecondaryColor = 0xFF3D5E55,
        accentGlowColor = 0xFF9AC8EE,
        celestialColor = 0xFFD9ECFA,
        particleColor = 0xFFC5DFF2,
        lightDirection = floatArrayOf(-0.30f, 0.80f, -0.50f),
        musicBpm = 116.0,
        musicMinor = true
    ),
    RETRO_8BIT(
        id = "retro_8bit",
        worldNumber = 7,
        displayName = "Desert Run",
        subtitle = "Sun-bleached highway, arid sand dunes & dusty abandoned vehicles",
        unlockPointsCost = 380,
        renderStyle = RenderStyle.REDWOOD_CANYON,
        sceneryKit = SceneryKit.DESERT_CANYON,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.02f,
        skyTopColor = 0xFF3A6A94,
        skyBottomColor = 0xFFE6BE8A,
        fogColor = 0xFFC9A06F,
        fogDensity = 0.0095f,
        groundPrimaryColor = 0xFFB88D5B,
        groundSecondaryColor = 0xFF966D42,
        pathColor = 0xFF6B6258,
        trunkColor = 0xFF7E5838,
        foliagePrimaryColor = 0xFF667346,
        foliageSecondaryColor = 0xFF83915B,
        accentGlowColor = 0xFFFFC978,
        celestialColor = 0xFFFFF0C8,
        particleColor = 0xFFF0D2A2,
        lightDirection = floatArrayOf(0.55f, 0.72f, -0.42f),
        musicBpm = 120.0,
        musicMinor = true
    ),
    CHRISTMAS(
        id = "christmas",
        worldNumber = 8,
        displayName = "Snowbound Road",
        subtitle = "Icy mountain road, snow-draped pines, cabins & crisp winter haze",
        unlockPointsCost = 440,
        renderStyle = RenderStyle.WINTER_ALPINE,
        sceneryKit = SceneryKit.SNOW_ALPINE,
        isFullCustomStage = false,
        useRoadObstacles = false,
        wetRoadFactor = 0.42f,
        skyTopColor = 0xFF28415C,
        skyBottomColor = 0xFFAABFCF,
        fogColor = 0xFF8BA2B5,
        fogDensity = 0.011f,
        groundPrimaryColor = 0xFFB8C7D4,
        groundSecondaryColor = 0xFF8EA1B3,
        pathColor = 0xFF69727B,
        trunkColor = 0xFF52443B,
        foliagePrimaryColor = 0xFF2E4D42,
        foliageSecondaryColor = 0xFFA3BAC9,
        accentGlowColor = 0xFFB8E2FF,
        celestialColor = 0xFFF5FAFF,
        particleColor = 0xFFF2F7FC,
        lightDirection = floatArrayOf(-0.35f, 0.76f, -0.52f),
        musicBpm = 110.0,
        musicMinor = false
    ),
    COASTAL_DRIVE(
        id = "coastal_drive",
        worldNumber = 9,
        displayName = "Coastal Drive",
        subtitle = "Breezy seaside asphalt, sandy banks, palms & bright ocean horizon",
        unlockPointsCost = 500,
        renderStyle = RenderStyle.DAYLIGHT_OLD_GROWTH,
        sceneryKit = SceneryKit.COASTAL_BEACH,
        isFullCustomStage = false,
        useRoadObstacles = false,
        wetRoadFactor = 0.16f,
        skyTopColor = 0xFF2271AD,
        skyBottomColor = 0xFFB8E3F2,
        fogColor = 0xFF9ACCE0,
        fogDensity = 0.008f,
        groundPrimaryColor = 0xFFCDB484,
        groundSecondaryColor = 0xFF3E8AA6,
        pathColor = 0xFF6A6F73,
        trunkColor = 0xFF6B533E,
        foliagePrimaryColor = 0xFF3E783D,
        foliageSecondaryColor = 0xFF58994E,
        accentGlowColor = 0xFF6AE8FF,
        celestialColor = 0xFFFFF8DC,
        particleColor = 0xFFEAF7FF,
        lightDirection = floatArrayOf(0.58f, 0.74f, -0.35f),
        musicBpm = 116.0,
        musicMinor = false
    ),
    INDUSTRIAL_ZONE(
        id = "industrial_zone",
        worldNumber = 10,
        displayName = "Industrial Zone",
        subtitle = "Concrete freight corridor, shipping containers, warehouses & floodlights",
        unlockPointsCost = 560,
        renderStyle = RenderStyle.AUTUMN_WOODLANDS,
        sceneryKit = SceneryKit.INDUSTRIAL_ZONE,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.22f,
        skyTopColor = 0xFF29323B,
        skyBottomColor = 0xFF6B655D,
        fogColor = 0xFF524F4A,
        fogDensity = 0.012f,
        groundPrimaryColor = 0xFF4F5252,
        groundSecondaryColor = 0xFF3B3E3F,
        pathColor = 0xFF545658,
        trunkColor = 0xFF6E4B3A,
        foliagePrimaryColor = 0xFF4A5459,
        foliageSecondaryColor = 0xFF7D563B,
        accentGlowColor = 0xFFFFA94D,
        celestialColor = 0xFFFFE0B2,
        particleColor = 0xFFCFC6B8,
        lightDirection = floatArrayOf(-0.42f, 0.68f, -0.60f),
        musicBpm = 122.0,
        musicMinor = true
    ),
    MIDNIGHT_EXPRESS(
        id = "midnight_express",
        worldNumber = 11,
        displayName = "Midnight Express",
        subtitle = "High-contrast night expressway lined with glowing amber lamps",
        unlockPointsCost = 620,
        renderStyle = RenderStyle.MOONLIT_CONIFER,
        sceneryKit = SceneryKit.DARK_HIGHWAY,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.50f,
        skyTopColor = 0xFF0E1826,
        skyBottomColor = 0xFF2F425E,
        fogColor = 0xFF24344A,
        fogDensity = 0.013f,
        groundPrimaryColor = 0xFF263038,
        groundSecondaryColor = 0xFF1A2229,
        pathColor = 0xFF3C4147,
        trunkColor = 0xFF484E57,
        foliagePrimaryColor = 0xFF23363C,
        foliageSecondaryColor = 0xFF354F56,
        accentGlowColor = 0xFFFFC15E,
        celestialColor = 0xFFEAF1FA,
        particleColor = 0xFFFFD89B,
        lightDirection = floatArrayOf(0.0f, 0.72f, -0.68f),
        musicBpm = 130.0,
        musicMinor = true
    ),
    ANIME(
        id = "anime",
        worldNumber = 12,
        displayName = "Japanese Streets",
        subtitle = "Evening alley boulevard, warm paper lanterns, shops & scooters",
        unlockPointsCost = 700,
        renderStyle = RenderStyle.TWILIGHT_GROVE,
        sceneryKit = SceneryKit.CITY_URBAN,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.45f,
        skyTopColor = 0xFF2A2644,
        skyBottomColor = 0xFFAD7480,
        fogColor = 0xFF705262,
        fogDensity = 0.011f,
        groundPrimaryColor = 0xFF433C42,
        groundSecondaryColor = 0xFF312B30,
        pathColor = 0xFF4F4B52,
        trunkColor = 0xFF543C38,
        foliagePrimaryColor = 0xFF6B4E5C,
        foliageSecondaryColor = 0xFFD995A3,
        accentGlowColor = 0xFFFFB7C5,
        celestialColor = 0xFFFFE4E9,
        particleColor = 0xFFFFCDD8,
        lightDirection = floatArrayOf(0.42f, 0.68f, -0.60f),
        musicBpm = 122.0,
        musicMinor = true
    ),
    DOWNTOWN_RUSH(
        id = "downtown_rush",
        worldNumber = 13,
        displayName = "Downtown Rush",
        subtitle = "Bustling midtown skyscrapers, parked yellow taxis & wide avenues",
        unlockPointsCost = 780,
        renderStyle = RenderStyle.DAYLIGHT_OLD_GROWTH,
        sceneryKit = SceneryKit.CITY_URBAN,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.18f,
        skyTopColor = 0xFF305C8C,
        skyBottomColor = 0xFFB8C9D9,
        fogColor = 0xFF8FA4B8,
        fogDensity = 0.010f,
        groundPrimaryColor = 0xFF666A6E,
        groundSecondaryColor = 0xFF4D5156,
        pathColor = 0xFF52565C,
        trunkColor = 0xFF5E666E,
        foliagePrimaryColor = 0xFF3D6143,
        foliageSecondaryColor = 0xFF557F5C,
        accentGlowColor = 0xFFFFD54F,
        celestialColor = 0xFFFFF8E1,
        particleColor = 0xFFE5EEF5,
        lightDirection = floatArrayOf(0.48f, 0.78f, -0.40f),
        musicBpm = 126.0,
        musicMinor = false
    ),
    GHOST_TOWN(
        id = "ghost_town",
        worldNumber = 14,
        displayName = "Ghost Town",
        subtitle = "Deserted wooden facades, blowing dust & silent sun-faded streets",
        unlockPointsCost = 860,
        renderStyle = RenderStyle.AUTUMN_WOODLANDS,
        sceneryKit = SceneryKit.DESERT_CANYON,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.03f,
        skyTopColor = 0xFF38444A,
        skyBottomColor = 0xFF9E9480,
        fogColor = 0xFF7D7466,
        fogDensity = 0.013f,
        groundPrimaryColor = 0xFF7A6B56,
        groundSecondaryColor = 0xFF5D5040,
        pathColor = 0xFF635A4F,
        trunkColor = 0xFF5C4B3B,
        foliagePrimaryColor = 0xFF5A5644,
        foliageSecondaryColor = 0xFF746E58,
        accentGlowColor = 0xFFD9C098,
        celestialColor = 0xFFF2E6CE,
        particleColor = 0xFFD9CCB8,
        lightDirection = floatArrayOf(-0.50f, 0.65f, -0.57f),
        musicBpm = 104.0,
        musicMinor = true
    ),
    REALISTIC(
        id = "realistic",
        worldNumber = 15,
        displayName = "Golden Sunset",
        subtitle = "Open countryside road bathed in low amber sunset & long shadows",
        unlockPointsCost = 940,
        renderStyle = RenderStyle.GOLDEN_HOUR_CINEMATIC,
        sceneryKit = SceneryKit.VILLAGE_LIFE,
        isFullCustomStage = false,
        useRoadObstacles = false,
        wetRoadFactor = 0.16f,
        skyTopColor = 0xFF283750,
        skyBottomColor = 0xFFCF8A52,
        fogColor = 0xFF8C6B54,
        fogDensity = 0.010f,
        groundPrimaryColor = 0xFF595E38,
        groundSecondaryColor = 0xFF404426,
        pathColor = 0xFF615548,
        trunkColor = 0xFF59402E,
        foliagePrimaryColor = 0xFF3F592E,
        foliageSecondaryColor = 0xFF687A38,
        accentGlowColor = 0xFFFFC978,
        celestialColor = 0xFFFFE1AD,
        particleColor = 0xFFFFD699,
        lightDirection = floatArrayOf(0.66f, 0.44f, -0.60f),
        musicBpm = 110.0,
        musicMinor = false
    ),
    MOUNTAIN_PASS(
        id = "mountain_pass",
        worldNumber = 16,
        displayName = "Mountain Pass",
        subtitle = "High-altitude cliffside road, crisp alpine air & granite overlooks",
        unlockPointsCost = 1040,
        renderStyle = RenderStyle.WINTER_ALPINE,
        sceneryKit = SceneryKit.SNOW_ALPINE,
        isFullCustomStage = false,
        useRoadObstacles = false,
        wetRoadFactor = 0.12f,
        skyTopColor = 0xFF26496E,
        skyBottomColor = 0xFF9FB8C9,
        fogColor = 0xFF7B94A6,
        fogDensity = 0.010f,
        groundPrimaryColor = 0xFF61686B,
        groundSecondaryColor = 0xFF484E52,
        pathColor = 0xFF5B6166,
        trunkColor = 0xFF5A4E44,
        foliagePrimaryColor = 0xFF35543B,
        foliageSecondaryColor = 0xFF4C7354,
        accentGlowColor = 0xFF9EE0F5,
        celestialColor = 0xFFF4FAFF,
        particleColor = 0xFFDCEBF2,
        lightDirection = floatArrayOf(0.50f, 0.72f, -0.48f),
        musicBpm = 114.0,
        musicMinor = false
    ),
    CARNIVAL_AVENUE(
        id = "carnival_avenue",
        worldNumber = 17,
        displayName = "Carnival Avenue",
        subtitle = "Festive evening promenade lined with colorful awnings & warm bulbs",
        unlockPointsCost = 1140,
        renderStyle = RenderStyle.TWILIGHT_GROVE,
        sceneryKit = SceneryKit.CITY_URBAN,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.30f,
        skyTopColor = 0xFF1F2248,
        skyBottomColor = 0xFF8C4C6E,
        fogColor = 0xFF593852,
        fogDensity = 0.011f,
        groundPrimaryColor = 0xFF42364A,
        groundSecondaryColor = 0xFF2E2636,
        pathColor = 0xFF4F4854,
        trunkColor = 0xFF6E4752,
        foliagePrimaryColor = 0xFF6E3C66,
        foliageSecondaryColor = 0xFFB55C7A,
        accentGlowColor = 0xFFFFD166,
        celestialColor = 0xFFFFF0C2,
        particleColor = 0xFFFFB4D9,
        lightDirection = floatArrayOf(-0.25f, 0.75f, -0.60f),
        musicBpm = 126.0,
        musicMinor = false
    ),
    AIRPORT_RUNWAY(
        id = "airport_runway",
        worldNumber = 18,
        displayName = "Airport Runway",
        subtitle = "Expansive tarmac apron, hangars, service towers & guiding beacons",
        unlockPointsCost = 1250,
        renderStyle = RenderStyle.DAYLIGHT_OLD_GROWTH,
        sceneryKit = SceneryKit.INDUSTRIAL_ZONE,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.24f,
        skyTopColor = 0xFF274A75,
        skyBottomColor = 0xFFAEBFD1,
        fogColor = 0xFF8B9FB3,
        fogDensity = 0.0085f,
        groundPrimaryColor = 0xFF636B5E,
        groundSecondaryColor = 0xFF4C5248,
        pathColor = 0xFF54585E,
        trunkColor = 0xFF687078,
        foliagePrimaryColor = 0xFF4F5C66,
        foliageSecondaryColor = 0xFF70808C,
        accentGlowColor = 0xFF7CE8FF,
        celestialColor = 0xFFF5FAFF,
        particleColor = 0xFFD9EEFF,
        lightDirection = floatArrayOf(0.42f, 0.80f, -0.42f),
        musicBpm = 122.0,
        musicMinor = false
    ),
    HIGHWAY_2050(
        id = "highway_2050",
        worldNumber = 19,
        displayName = "Highway 2050",
        subtitle = "Elevated next-gen transit deck with glowing arches & electric cruisers",
        unlockPointsCost = 1380,
        renderStyle = RenderStyle.BIOLUMINESCENT_DEEPWOODS,
        sceneryKit = SceneryKit.NEON_CITY,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.56f,
        skyTopColor = 0xFF0E2133,
        skyBottomColor = 0xFF2E6A7D,
        fogColor = 0xFF234D5E,
        fogDensity = 0.011f,
        groundPrimaryColor = 0xFF283A44,
        groundSecondaryColor = 0xFF1B2830,
        pathColor = 0xFF3F4B54,
        trunkColor = 0xFF465C69,
        foliagePrimaryColor = 0xFF24606E,
        foliageSecondaryColor = 0xFF3CA0B5,
        accentGlowColor = 0xFF66FFE0,
        celestialColor = 0xFFD9FFF8,
        particleColor = 0xFF8CFFEB,
        lightDirection = floatArrayOf(-0.20f, 0.80f, -0.56f),
        musicBpm = 132.0,
        musicMinor = true
    ),
    ANCIENT_KINGDOM(
        id = "ancient_kingdom",
        worldNumber = 20,
        displayName = "Ancient Kingdom",
        subtitle = "Historic cobblestone causeway flanked by castle walls & torchlight",
        unlockPointsCost = 1520,
        renderStyle = RenderStyle.GOLDEN_HOUR_CINEMATIC,
        sceneryKit = SceneryKit.ANCIENT_STONE,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.08f,
        skyTopColor = 0xFF2C3E57,
        skyBottomColor = 0xFFB0936E,
        fogColor = 0xFF826F58,
        fogDensity = 0.011f,
        groundPrimaryColor = 0xFF615C46,
        groundSecondaryColor = 0xFF484434,
        pathColor = 0xFF706658,
        trunkColor = 0xFF706354,
        foliagePrimaryColor = 0xFF435933,
        foliageSecondaryColor = 0xFF5D7544,
        accentGlowColor = 0xFFFFBA63,
        celestialColor = 0xFFFFE5B8,
        particleColor = 0xFFF2CF94,
        lightDirection = floatArrayOf(0.50f, 0.65f, -0.56f),
        musicBpm = 108.0,
        musicMinor = true
    ),
    APOCALYPSE_ROAD(
        id = "apocalypse_road",
        worldNumber = 21,
        displayName = "Apocalypse Road",
        subtitle = "Ash-swept ruined highway, drifting smoke & rusted roadside wreckage",
        unlockPointsCost = 1680,
        renderStyle = RenderStyle.REDWOOD_CANYON,
        sceneryKit = SceneryKit.DARK_HIGHWAY,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.08f,
        skyTopColor = 0xFF2C2220,
        skyBottomColor = 0xFF8A5B44,
        fogColor = 0xFF634638,
        fogDensity = 0.014f,
        groundPrimaryColor = 0xFF4A423B,
        groundSecondaryColor = 0xFF36302B,
        pathColor = 0xFF4A4644,
        trunkColor = 0xFF5C4234,
        foliagePrimaryColor = 0xFF4A3D32,
        foliageSecondaryColor = 0xFF635040,
        accentGlowColor = 0xFFFF7A45,
        celestialColor = 0xFFFFC299,
        particleColor = 0xFFE6A27A,
        lightDirection = floatArrayOf(-0.48f, 0.58f, -0.66f),
        musicBpm = 124.0,
        musicMinor = true
    ),
    TROPICAL_PARADISE(
        id = "tropical_paradise",
        worldNumber = 22,
        displayName = "Tropical Paradise",
        subtitle = "Warm sunlit island lane bordered by swaying palms & turquoise sky",
        unlockPointsCost = 1850,
        renderStyle = RenderStyle.DAYLIGHT_OLD_GROWTH,
        sceneryKit = SceneryKit.COASTAL_BEACH,
        isFullCustomStage = false,
        useRoadObstacles = false,
        wetRoadFactor = 0.14f,
        skyTopColor = 0xFF1A84B8,
        skyBottomColor = 0xFFA6F0DE,
        fogColor = 0xFF85CFC4,
        fogDensity = 0.008f,
        groundPrimaryColor = 0xFFDEC490,
        groundSecondaryColor = 0xFF389C8C,
        pathColor = 0xFF706D65,
        trunkColor = 0xFF73573E,
        foliagePrimaryColor = 0xFF38823D,
        foliageSecondaryColor = 0xFF55B052,
        accentGlowColor = 0xFF63FFD6,
        celestialColor = 0xFFFFFCE0,
        particleColor = 0xFFE0FFF5,
        lightDirection = floatArrayOf(0.50f, 0.82f, -0.28f),
        musicBpm = 118.0,
        musicMinor = false
    ),
    UNDERGROUND_ESCAPE(
        id = "underground_escape",
        worldNumber = 23,
        displayName = "Underground Escape",
        subtitle = "Subway tunnel concourse with ribbed concrete arches & guide lights",
        unlockPointsCost = 2050,
        renderStyle = RenderStyle.MOONLIT_CONIFER,
        sceneryKit = SceneryKit.UNDERGROUND_TUNNEL,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.62f,
        skyTopColor = 0xFF121820,
        skyBottomColor = 0xFF2B3842,
        fogColor = 0xFF222E36,
        fogDensity = 0.015f,
        groundPrimaryColor = 0xFF343B40,
        groundSecondaryColor = 0xFF24292E,
        pathColor = 0xFF45494D,
        trunkColor = 0xFF596066,
        foliagePrimaryColor = 0xFF3B4D54,
        foliageSecondaryColor = 0xFF536B75,
        accentGlowColor = 0xFFFFD07A,
        celestialColor = 0xFFFFF0C8,
        particleColor = 0xFFC2D4E0,
        lightDirection = floatArrayOf(0.0f, 0.90f, -0.44f),
        musicBpm = 130.0,
        musicMinor = true
    ),
    THE_FINAL_JOURNEY(
        id = "the_final_journey",
        worldNumber = 24,
        displayName = "The Final Journey",
        subtitle = "Luminous twilight horizon road lined with silent monoliths & stardust",
        unlockPointsCost = 2300,
        renderStyle = RenderStyle.TWILIGHT_GROVE,
        sceneryKit = SceneryKit.ANCIENT_STONE,
        isFullCustomStage = false,
        useRoadObstacles = true,
        wetRoadFactor = 0.45f,
        skyTopColor = 0xFF141830,
        skyBottomColor = 0xFF5D769C,
        fogColor = 0xFF3D506E,
        fogDensity = 0.011f,
        groundPrimaryColor = 0xFF333D4F,
        groundSecondaryColor = 0xFF222836,
        pathColor = 0xFF474E5C,
        trunkColor = 0xFF69748A,
        foliagePrimaryColor = 0xFF465E8A,
        foliageSecondaryColor = 0xFF7094CC,
        accentGlowColor = 0xFFFFE59E,
        celestialColor = 0xFFFFF6DE,
        particleColor = 0xFFFFEBB8,
        lightDirection = floatArrayOf(0.18f, 0.62f, -0.76f),
        musicBpm = 115.0,
        musicMinor = true
    );

    fun composeAccent(): Color = Color(accentGlowColor)
    fun composeSurfaceTint(): Color = Color(skyBottomColor)

    companion object {
        fun fromId(id: String): GameTheme = entries.find { it.id == id } ?: DARK_SPOOKY
    }
}

enum class CharacterCosmetic(
    val id: String,
    val level: Int,
    val displayName: String,
    val rankTitle: String,
    val description: String,
    val unlockPointsCost: Int,
    val modelAssetFile: String,
    val targetHeightMeters: Float,
    val widthScaleX: Float = 1.0f,
    val depthScaleZ: Float = 1.0f,
    val cloakHex: Long,
    val scarfHex: Long,
    val lanternHex: Long,
    val hasHoodAttachment: Boolean,
    val hasBackpack: Boolean,
    val hasScarfAttachment: Boolean,
    val hasShoulderCrest: Boolean,
    val hasGuardianHalo: Boolean
) {
    FOREST_EXPLORER(
        id = "forest_emerald",
        level = 1,
        displayName = "Forest Explorer",
        rankTitle = "Forest Explorer",
        description = "Original rigged forest runner with clean silhouette and smooth movement animations.",
        unlockPointsCost = 0,
        modelAssetFile = "explorer_male.glb",
        targetHeightMeters = 1.42f,
        widthScaleX = 1.00f,
        depthScaleZ = 1.00f,
        cloakHex = 0xFF25292E,
        scarfHex = 0xFF4D5840,
        lanternHex = 0xFFAEC0B8,
        hasHoodAttachment = false,
        hasBackpack = false,
        hasScarfAttachment = false,
        hasShoulderCrest = false,
        hasGuardianHalo = false
    ),
    NIGHT_WANDERER(
        id = "night_wanderer",
        level = 2,
        displayName = "Maya • Girl Adventure Runner",
        rankTitle = "Girl Adventurer",
        description = "Athletic female adventure runner with balanced proportions and clean forest trail gear.",
        unlockPointsCost = 120,
        modelAssetFile = "female_adventurer.glb",
        targetHeightMeters = 1.39f,
        widthScaleX = 1.14f,
        depthScaleZ = 1.10f,
        cloakHex = 0xFF3E5640,
        scarfHex = 0xFF7BC8E8,
        lanternHex = 0xFFBDE6FA,
        hasHoodAttachment = false,
        hasBackpack = false,
        hasScarfAttachment = false,
        hasShoulderCrest = false,
        hasGuardianHalo = false
    ),
    SHADOW_RUNNER(
        id = "shadow_runner",
        level = 3,
        displayName = "Leo • Athletic Gym Boy",
        rankTitle = "Athletic Runner",
        description = "Athletic male runner in long-sleeve training gear with a clean aerodynamic silhouette.",
        unlockPointsCost = 240,
        modelAssetFile = "male_runner.glb",
        targetHeightMeters = 1.46f,
        widthScaleX = 1.00f,
        depthScaleZ = 1.00f,
        cloakHex = 0xFF243447,
        scarfHex = 0xFF52E0A2,
        lanternHex = 0xFF9DF7CC,
        hasHoodAttachment = false,
        hasBackpack = false,
        hasScarfAttachment = false,
        hasShoulderCrest = false,
        hasGuardianHalo = false
    ),
    FOREST_SURVIVOR(
        id = "forest_survivor",
        level = 4,
        displayName = "Aria • Fantasy Forest Explorer",
        rankTitle = "Fantasy Explorer",
        description = "Agile fantasy forest explorer in a crimson jacket with balanced jump clearance.",
        unlockPointsCost = 420,
        modelAssetFile = "female_alt.glb",
        targetHeightMeters = 1.40f,
        widthScaleX = 1.07f,
        depthScaleZ = 1.05f,
        cloakHex = 0xFF6B2430,
        scarfHex = 0xFFFF9654,
        lanternHex = 0xFFFFD194,
        hasHoodAttachment = false,
        hasBackpack = false,
        hasScarfAttachment = false,
        hasShoulderCrest = false,
        hasGuardianHalo = false
    ),
    GUARDIAN_OF_THE_FOREST(
        id = "guardian_forest",
        level = 5,
        displayName = "Forest Guardian",
        rankTitle = "Forest Guardian",
        description = "Veteran male ranger with broad emerald-gold mantle and clean shoulder crest.",
        unlockPointsCost = 750,
        modelAssetFile = "explorer_male.glb",
        targetHeightMeters = 1.45f,
        widthScaleX = 1.08f,
        depthScaleZ = 1.06f,
        cloakHex = 0xFF1A4230,
        scarfHex = 0xFFFFCA28,
        lanternHex = 0xFFFFF59D,
        hasHoodAttachment = false,
        hasBackpack = false,
        hasScarfAttachment = false,
        hasShoulderCrest = true,
        hasGuardianHalo = false
    );

    companion object {
        fun fromId(id: String): CharacterCosmetic = when (id) {
            "moonlight_silver" -> NIGHT_WANDERER
            "crimson_ember" -> FOREST_SURVIVOR
            "cyber_prism" -> SHADOW_RUNNER
            "golden_warden", "frost_spirit" -> GUARDIAN_OF_THE_FOREST
            else -> entries.find { it.id == id } ?: FOREST_EXPLORER
        }
    }
}

enum class RunnerEffect(
    val id: String,
    val displayName: String,
    val description: String,
    val unlockPointsCost: Int,
    val primaryHex: Long,
    val secondaryHex: Long
) {
    NONE(
        id = "effect_none",
        displayName = "Natural Stride",
        description = "Clean footsteps & subtle atmospheric forest mist.",
        unlockPointsCost = 0,
        primaryHex = 0xFF56E39F,
        secondaryHex = 0xFF225438
    ),
    EMERALD_FIREFLIES(
        id = "effect_fireflies",
        displayName = "Amber Trail",
        description = "Warm amber ribbon gliding softly behind your stride.",
        unlockPointsCost = 90,
        primaryHex = 0xFFFFC163,
        secondaryHex = 0xFFFFE59E
    ),
    SHADOW_TRAIL(
        id = "effect_shadow_trail",
        displayName = "Mist Slipstream",
        description = "Cool moonlit teal slipstream flowing through every lane shift.",
        unlockPointsCost = 180,
        primaryHex = 0xFF80DEEA,
        secondaryHex = 0xFF26A69A
    ),
    CYBER_SPARKS(
        id = "effect_cyber_sparks",
        displayName = "Neon Velocity Trail",
        description = "Crisp electric dual-tone ribbon & sleek speed streaks.",
        unlockPointsCost = 320,
        primaryHex = 0xFF4AE8FF,
        secondaryHex = 0xFFFF66B8
    ),
    GUARDIAN_AURA(
        id = "effect_guardian_aura",
        displayName = "Horizon Aura Ring",
        description = "Radiant golden-emerald ribbon paired with a calm ground glow.",
        unlockPointsCost = 550,
        primaryHex = 0xFFFFD54F,
        secondaryHex = 0xFF56E39F
    );

    companion object {
        fun fromId(id: String): RunnerEffect = entries.find { it.id == id } ?: NONE
    }
}

enum class ControlMode(val id: String, val label: String) {
    BUTTONS("buttons", "Touch Controls"),
    GYROSCOPE("gyroscope", "Gyroscope Controls");

    companion object {
        fun fromId(id: String): ControlMode = entries.find { it.id == id } ?: BUTTONS
    }
}

enum class GraphicsQuality(
    val id: String,
    val label: String,
    val summary: String,
    val particleScale: Float,
    val outerForestCount: Int,
    val shadowsEnabled: Boolean,
    val drawDistance: Float,
    val propDetailTier: Int,
    val highQualityFiltering: Boolean
) {
    LOW(
        id = "low",
        label = "Low",
        summary = "Smooth battery-saving mode: no contact shadows, simpler scenery & bilinear filtering",
        particleScale = 0.25f,
        outerForestCount = 16,
        shadowsEnabled = false,
        drawDistance = 88f,
        propDetailTier = 0,
        highQualityFiltering = false
    ),
    MEDIUM(
        id = "medium",
        label = "Medium",
        summary = "Balanced visuals: soft shadows, standard foliage & mipmap filtering",
        particleScale = 0.62f,
        outerForestCount = 30,
        shadowsEnabled = true,
        drawDistance = 116f,
        propDetailTier = 1,
        highQualityFiltering = false
    ),
    HIGH(
        id = "high",
        label = "High",
        summary = "Maximum detail: full shadows, dense foliage, distant horizon & trilinear filtering",
        particleScale = 1.0f,
        outerForestCount = 48,
        shadowsEnabled = true,
        drawDistance = 142f,
        propDetailTier = 2,
        highQualityFiltering = true
    ),
    AUTO(
        id = "auto",
        label = "Auto",
        summary = "Adapts particle & scenery density automatically for steady frame pacing",
        particleScale = 0.85f,
        outerForestCount = 38,
        shadowsEnabled = true,
        drawDistance = 128f,
        propDetailTier = 2,
        highQualityFiltering = true
    );

    companion object {
        fun fromId(id: String): GraphicsQuality = entries.find { it.id == id } ?: AUTO
    }
}

enum class GamePhase {
    LOADING,
    ONBOARDING,
    HOME,
    PLAYING,
    PAUSED,
    DYING,
    GAME_OVER
}

enum class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val targetValue: Int,
    val metricType: MetricType
) {
    FIRST_100_TREES(
        id = "first_100_trees",
        title = "First 100 Cleared",
        description = "Clear 100 road obstacles across your runs.",
        targetValue = 100,
        metricType = MetricType.TOTAL_TREES
    ),
    FOREST_EXPLORER(
        id = "forest_explorer",
        title = "Road Runner",
        description = "Complete 5 endless road runs.",
        targetValue = 5,
        metricType = MetricType.TOTAL_GAMES
    ),
    TREES_500(
        id = "trees_500",
        title = "500 Cleared",
        description = "Pass 500 obstacles across all journeys.",
        targetValue = 500,
        metricType = MetricType.TOTAL_TREES
    ),
    TREES_1000(
        id = "trees_1000",
        title = "1,000 Cleared",
        description = "Reach 1,000 cumulative run score.",
        targetValue = 1000,
        metricType = MetricType.TOTAL_TREES
    ),
    SURVIVAL_EXPERT(
        id = "survival_expert",
        title = "Survival Expert",
        description = "Survive for at least 90 seconds in a single run.",
        targetValue = 90,
        metricType = MetricType.BEST_SURVIVAL_SECONDS
    ),
    MASTER_OF_THE_FOREST(
        id = "master_of_the_forest",
        title = "Master of the Road",
        description = "Score 150 in a single unbroken run.",
        targetValue = 150,
        metricType = MetricType.BEST_RUN_SCORE
    ),
    NIGHT_RUNNER(
        id = "night_runner",
        title = "Seasoned Wayfarer",
        description = "Accumulate 5 minutes of total survival time.",
        targetValue = 300,
        metricType = MetricType.TOTAL_SURVIVAL_SECONDS
    ),
    THEME_COLLECTOR(
        id = "theme_collector",
        title = "World Explorer",
        description = "Unlock at least 4 road worlds.",
        targetValue = 4,
        metricType = MetricType.UNLOCKED_THEMES
    );

    enum class MetricType {
        TOTAL_TREES,
        TOTAL_GAMES,
        BEST_RUN_SCORE,
        BEST_SURVIVAL_SECONDS,
        TOTAL_SURVIVAL_SECONDS,
        UNLOCKED_THEMES
    }
}

enum class TreeVariant {
    PINE_CONIFER,
    GNARLED_OAK,
    TALL_CYPRESS,
    TWIN_TRUNK,
    ANCIENT_DEADWOOD
}

class RoadSegment(
    var z: Float = 0f,
    var seedIndex: Int = 0
)

class TreeObstacle {
    var active: Boolean = false
    var x: Float = 0f
    var z: Float = 0f
    var trunkRadius: Float = 0.45f
    var heightScale: Float = 1f
    var widthScale: Float = 1f
    var rotationDeg: Float = 0f
    var swayPhase: Float = 0f
    var variant: TreeVariant = TreeVariant.PINE_CONIFER
    var obstacleType: ObstacleType = ObstacleType.FULL_TRUNK
    var passed: Boolean = false
    var isDecorativeBorder: Boolean = false

    fun reset() {
        active = false
        x = 0f
        z = 0f
        trunkRadius = 0.45f
        heightScale = 1f
        widthScale = 1f
        rotationDeg = 0f
        swayPhase = 0f
        variant = TreeVariant.PINE_CONIFER
        obstacleType = ObstacleType.FULL_TRUNK
        passed = false
        isDecorativeBorder = false
    }
}

class CoinItem {
    var active: Boolean = false
    var collected: Boolean = false
    var x: Float = 0f
    var y: Float = 0.72f
    var z: Float = 0f
    var spinPhase: Float = 0f

    fun reset() {
        active = false
        collected = false
        x = 0f
        y = 0.72f
        z = 0f
        spinPhase = 0f
    }
}

class ForestParticle {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var z: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var vz: Float = 0f
    var size: Float = 0.1f
    var alpha: Float = 0.8f
    var phase: Float = 0f
}

class CoinBurstParticle {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var z: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var vz: Float = 0f
    var age: Float = 0f
    var maxAge: Float = 0.45f
    var size: Float = 0.18f
}

data class PlayerRenderSnapshot(
    val x: Float = 0f,
    val y: Float = 0f,
    val lateralVelocity: Float = 0f,
    val runCycle: Float = 0f,
    val forwardSpeed: Float = 12.8f,
    val deathProgress: Float = 0f,
    val isDying: Boolean = false,
    val isJumping: Boolean = false,
    val isSliding: Boolean = false,
    val slideProgress: Float = 0f,
    val landingProgress: Float = 0f,
    val isIdle: Boolean = false,
    val laneIndex: Int = 0,
    val score: Int = 0,
    val coinsCollected: Int = 0,
    val distanceMeters: Int = 0,
    val survivalMs: Long = 0L,
    val difficultyLevel: Float = 0f,
    val stage: DifficultyStage = DifficultyStage.STAGE_1_ENTRANCE
)

data class RunEndSummary(
    val score: Int,
    val previousBest: Int,
    val isNewRecord: Boolean,
    val survivalMs: Long,
    val themeUsed: GameTheme,
    val forestPointsEarned: Int = score,
    val totalForestPoints: Int = score,
    val coinsEarned: Int = 0,
    val totalCoins: Int = 0,
    val distanceMeters: Int = 0,
    val stageReached: DifficultyStage = DifficultyStage.STAGE_1_ENTRANCE,
    val newlyUnlockedAchievements: List<Achievement> = emptyList(),
    val newlyUnlockedThemes: List<GameTheme> = emptyList(),
    val newlyUnlockedCosmetics: List<CharacterCosmetic> = emptyList()
) {
    val scoreImprovement: Int get() = (score - previousBest).coerceAtLeast(0)
}
