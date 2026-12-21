package com.example.game.renderer

import android.content.Context
import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.util.Log
import com.example.game.engine.GameEngine
import com.example.game.model.CharacterCosmetic
import com.example.game.model.GameTheme
import com.example.game.model.GraphicsQuality
import com.example.game.model.PlayerRenderSnapshot
import com.example.game.model.ObstacleType
import com.example.game.model.RoadSegment
import com.example.game.model.RunnerEffect
import com.example.game.model.SceneryKit
import com.example.game.model.TimeOfDayMode
import com.example.game.model.TreeVariant
import com.example.game.model.WeatherMode
import com.example.game.engine.TreeGenerator
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

class ForestGLRenderer(
    private val engine: GameEngine,
    private var appContext: Context? = null
) : GLSurfaceView.Renderer {

    companion object {
        /**
         * OpenGL lookAt from -Z toward +Z with +Y up places +X on screen-left
         * and -X on screen-right. Negating logical X keeps player/obstacle physics
         * intuitive (x < 0 left, x > 0 right) while rendering accurately on screen.
         */
        fun toWorldX(logicalX: Float): Float = -logicalX
    }

    fun attachContext(context: Context?) {
        if (appContext == null && context != null) {
            appContext = context.applicationContext
        }
    }

    @Volatile var activeTheme: GameTheme = GameTheme.DARK_SPOOKY
    @Volatile var activeCosmetic: CharacterCosmetic = CharacterCosmetic.FOREST_EXPLORER
    @Volatile var activeEffect: RunnerEffect = RunnerEffect.NONE
    @Volatile var weatherMode: WeatherMode = WeatherMode.SUNNY
    @Volatile var timeOfDayMode: TimeOfDayMode = TimeOfDayMode.AUTO
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.AUTO
    @Volatile var isGameplayActive: Boolean = false
    @Volatile var isSimulationPaused: Boolean = false
    @Volatile var isShowroomMode: Boolean = false
    @Volatile var showroomYawDeg: Float = 180f
    @Volatile var previewCosmetic: CharacterCosmetic? = null
    @Volatile var onFrameTick: (() -> Unit)? = null
    @Volatile var diagnosticMessage: String? = null
        private set
    @Volatile var renderedFrames: Long = 0L
        private set
    @Volatile var loadedCharacterAssets: Set<String> = emptySet()
        private set

    fun reportSurfaceDiagnostic(message: String) {
        if (diagnosticMessage == null) {
            diagnosticMessage = message
        }
    }

    private val shader = ShaderProgram()
    private lateinit var textures: PbrTextureSet
    private var isRendererReady = false
    private var lastAppliedQuality: GraphicsQuality? = null

    private lateinit var screenSkyQuad: GpuMesh
    private lateinit var unitQuad: GpuMesh
    private lateinit var verticalQuad: GpuMesh
    private lateinit var horizonRidge: GpuMesh
    private lateinit var boulderMesh: GpuMesh
    private lateinit var fallenLogMesh: GpuMesh
    private lateinit var roadMeshes: RoadSceneryMeshes
    private lateinit var runnerMeshes: YoungRunnerMeshes

    private lateinit var pineBotanical: BotanicalTreeGpu
    private lateinit var oakBotanical: BotanicalTreeGpu
    private lateinit var cypressBotanical: BotanicalTreeGpu
    private lateinit var twinBotanical: BotanicalTreeGpu
    private lateinit var deadwoodBotanical: BotanicalTreeGpu

    // Verified CC0 rigged human characters loaded from app/src/main/assets/models/
    private val characterModels = LinkedHashMap<String, LoadedRiggedGltf>()
    private var riggedWandererGlb: LoadedRiggedGltf? = null
    private var glbAssetError: String? = null
    private var loggedGlbFallback = false
    private val boneWorldMatrix = FloatArray(16)
    private val glbBodyTintScratch = floatArrayOf(1f, 1f, 1f)
    private val hoodColorScratch = floatArrayOf(0.15f, 0.17f, 0.19f)
    private var lastFrameDt = 0.016f
    private var locomotionClock = 0f
    private var deathAnimClock = 0f
    private var jumpAnimClock = 0f
    private var landAnimClock = 0f
    private var showroomIdleClock = 0f
    private var smoothTurnBank = 0f
    private var smoothTurnYaw = 0f
    private var smoothStrideRate = 1.0f
    private var smoothFallbackPose: RunnerPoseAngles? = null
    private var frozenNightFactor = 0.88f
    private var frozenWetness = 0.25f
    private var frozenSnow = 0f
    private var frozenCamX = 0f
    private var frozenCamY = 1.98f
    private var frozenSnap: PlayerRenderSnapshot = PlayerRenderSnapshot()
    private var hasFrozenSnap = false

    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    // Pre-allocated scratch matrices for zero per-frame heap churn
    private val runnerBaseMatrix = FloatArray(16)
    private val runnerUpperMatrix = FloatArray(16)
    private val armShoulderMatrix = FloatArray(16)
    private val legHipMatrix = FloatArray(16)
    private val rgbCache = HashMap<Long, FloatArray>(96)
    private val fogScratch = FloatArray(3)
    private val sunScratch = FloatArray(3)
    private val skyBotScratch = FloatArray(3)
    private val skyTopScratch = FloatArray(3)
    private val celestialScratch = FloatArray(3)
    private val lightDirScratch = FloatArray(3)
    private val leafVarScratch = FloatArray(3)

    // Reusable static PBR material tints (zero allocation inside draw loop)
    private val trouserRgb = floatArrayOf(0.14f, 0.16f, 0.19f)
    private val jacketTrimRgb = floatArrayOf(0.28f, 0.25f, 0.21f)
    private val shoeSoleRgb = floatArrayOf(0.52f, 0.50f, 0.47f)
    private val coinGoldPrimary = floatArrayOf(0.98f, 0.78f, 0.22f)
    private val coinGoldSecondary = floatArrayOf(0.76f, 0.52f, 0.12f)
    private val coinRimGold = floatArrayOf(1.0f, 0.88f, 0.46f)
    private val mossLogRgb = floatArrayOf(0.38f, 0.28f, 0.18f)
    private val mossCapRgb = floatArrayOf(0.24f, 0.44f, 0.22f)
    private val boulderRgb = floatArrayOf(0.42f, 0.43f, 0.41f)
    private val boulderMossRgb = floatArrayOf(0.26f, 0.42f, 0.24f)
    private val beaconTopRgb = floatArrayOf(0.92f, 0.28f, 0.18f)
    private val beaconDefaultRgb = floatArrayOf(0.92f, 0.56f, 0.16f)
    private val barrierBodyRgb = floatArrayOf(0.36f, 0.35f, 0.33f)
    private val barrierTrimRgb = floatArrayOf(0.24f, 0.23f, 0.22f)
    private val branchGlowPrimary = floatArrayOf(0.98f, 0.80f, 0.24f)
    private val branchGlowSecondary = floatArrayOf(0.98f, 0.52f, 0.18f)
    private val curbDefaultRgb = floatArrayOf(0.32f, 0.33f, 0.35f)
    private val curbVillageRgb = floatArrayOf(0.36f, 0.33f, 0.29f)
    private val curbDesertRgb = floatArrayOf(0.46f, 0.38f, 0.28f)
    private val curbSnowRgb = floatArrayOf(0.44f, 0.48f, 0.52f)

    private var viewportAspect = 16f / 9f
    private var lastFrameNanos = 0L
    private var animTime = 0f
    private var autoQualityScale = 0.85f
    private var slowFrameStreak = 0

    // Smoothed third-person chase camera state behind the explorer runner
    private var smoothCamX = 0f
    private var smoothCamY = 1.98f
    private var smoothDifficulty = 0f

    // Fixed-size runner trail history (zero allocation per frame)
    private val trailSampleCount = 10
    private val trailHistX = FloatArray(trailSampleCount)
    private val trailHistY = FloatArray(trailSampleCount)
    private val trailHistZ = FloatArray(trailSampleCount)
    private var trailSampleTimer = 0f
    private var trailInitialized = false
    private val trailStreakOffsets = floatArrayOf(-0.46f, 0.42f, -0.76f, 0.72f)
    private val trailStreakSeeds = floatArrayOf(0.08f, 0.37f, 0.64f, 0.89f)
    private val trailStreakLengths = floatArrayOf(1.9f, 1.55f, 2.35f, 1.75f)

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        isRendererReady = false
        diagnosticMessage = null
        renderedFrames = 0L

        GLES20.glColorMask(true, true, true, true)
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFuncSeparate(
            GLES20.GL_SRC_ALPHA,
            GLES20.GL_ONE_MINUS_SRC_ALPHA,
            GLES20.GL_ONE,
            GLES20.GL_ONE_MINUS_SRC_ALPHA
        )

        shader.compile()
        if (shader.programId == 0) {
            diagnosticMessage = "Shader failed: ${shader.compileError ?: "programId=0"}"
        } else if (shader.isUsingFallbackShader) {
            diagnosticMessage = "Using fallback shader (${shader.compileError ?: "driver warning"})"
        }

        textures = PbrTextureFactory.buildAll(appContext)

        screenSkyQuad = MeshFactory.buildScreenSkyQuad().apply { uploadToGpu() }
        unitQuad = MeshFactory.buildQuadUnit().apply { uploadToGpu() }
        verticalQuad = MeshFactory.buildVerticalQuad().apply { uploadToGpu() }
        horizonRidge = MeshFactory.buildHorizonRidge().apply { uploadToGpu() }
        boulderMesh = MeshFactory.buildBoulderMesh().apply { uploadToGpu() }
        fallenLogMesh = MeshFactory.buildFallenLogMesh().apply { uploadToGpu() }

        roadMeshes = RoadSceneryFactory.buildAll().apply { uploadToGpu() }
        runnerMeshes = YoungRunnerMeshFactory.buildAll().apply { uploadToGpu() }

        pineBotanical = MeshFactory.buildPineBotanicalTree().apply { uploadToGpu() }
        oakBotanical = MeshFactory.buildOakBotanicalTree().apply { uploadToGpu() }
        cypressBotanical = MeshFactory.buildCypressBotanicalTree().apply { uploadToGpu() }
        twinBotanical = MeshFactory.buildTwinTrunkBotanicalTree().apply { uploadToGpu() }
        deadwoodBotanical = MeshFactory.buildDeadwoodBotanicalTree().apply { uploadToGpu() }

        characterModels.values.forEach { it.release() }
        characterModels.clear()
        riggedWandererGlb = null
        glbAssetError = null
        loggedGlbFallback = false

        val distinctAssets = CharacterCosmetic.entries.map { it.modelAssetFile }.distinct()
        for (assetFile in distinctAssets) {
            val result = GltfAssetLoader.tryLoadRiggedCharacter(appContext, assetFile, textures)
            if (result.character != null) {
                characterModels[assetFile] = result.character
                Log.i(
                    "ForestGLRenderer",
                    "Rigged character ready: $assetFile, joints=${result.character.jointCount}, clips=${result.character.clipNames}"
                )
            } else {
                val err = result.error ?: "unknown error loading $assetFile"
                Log.e("ForestGLRenderer", "Failed to load character $assetFile: $err")
                if (assetFile == "explorer_male.glb") {
                    glbAssetError = err
                    reportSurfaceDiagnostic(err)
                }
            }
        }
        riggedWandererGlb = characterModels["explorer_male.glb"] ?: characterModels.values.firstOrNull()
        loadedCharacterAssets = characterModels.keys.toSet()

        lastAppliedQuality = null
        applyGraphicsQualityIfNeeded(graphicsQuality)

        isRendererReady = shader.programId != 0
        lastFrameNanos = System.nanoTime()
    }

    private fun applyGraphicsQualityIfNeeded(quality: GraphicsQuality) {
        if (lastAppliedQuality == quality || !::textures.isInitialized) return
        lastAppliedQuality = quality
        PbrTextureFactory.applyQualityFiltering(
            tex = textures,
            highQuality = quality.highQualityFiltering,
            mediumQuality = quality == GraphicsQuality.MEDIUM
        )
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        GLES20.glViewport(0, 0, width, height)
        viewportAspect = width.toFloat() / height.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 50f, viewportAspect, 0.35f, 175f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val rawDt = ((now - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
        lastFrameNanos = now

        val quality = graphicsQuality
        applyGraphicsQualityIfNeeded(quality)

        if (!isRendererReady) return

        // Dedicated 3D Character Showroom (no gameplay simulation, obstacles, coins, or score!)
        if (isShowroomMode) {
            showroomIdleClock += rawDt
            animTime += rawDt * 0.45f
            renderShowroomScene(rawDt)
            renderedFrames++
            return
        }

        val frozen = isSimulationPaused && hasFrozenSnap
        val simDt = if (frozen) 0f else rawDt
        lastFrameDt = simDt
        if (!frozen) {
            animTime += simDt
            if (quality == GraphicsQuality.AUTO) {
                if (rawDt > 0.024f) {
                    slowFrameStreak++
                    if (slowFrameStreak > 12) {
                        autoQualityScale = (autoQualityScale - 0.1f).coerceAtLeast(0.45f)
                        slowFrameStreak = 0
                    }
                } else {
                    slowFrameStreak = 0
                    autoQualityScale = (autoQualityScale + 0.02f).coerceAtMost(0.95f)
                }
                engine.particleDensity = autoQualityScale
            } else {
                engine.particleDensity = quality.particleScale
            }

            onFrameTick?.invoke()
            if (isGameplayActive) {
                engine.stepGameplay(simDt)
            } else {
                engine.stepAmbient(simDt)
            }
        }

        val snap = if (frozen) frozenSnap else engine.snapshot().also {
            frozenSnap = it
            hasFrozenSnap = true
        }
        val theme = activeTheme
        val weather = weatherMode
        val tod = timeOfDayMode
        val cosmetic = activeCosmetic
        val effectiveWetness = if (frozen) frozenWetness else maxOf(theme.wetRoadFactor, weather.wetnessBoost).also { frozenWetness = it }
        val effectiveSnow = if (frozen) frozenSnow else (if (theme.sceneryKit == SceneryKit.SNOW_ALPINE) {
            maxOf(weather.snowAmount, 0.45f)
        } else {
            weather.snowAmount
        }).also { frozenSnow = it }

        // Independent Day/Night factor (0 = daylight, 1 = full night)
        val autoNight = when (theme.renderStyle.shaderStyleId) {
            0, 4 -> 0.88f
            6 -> 0.55f
            else -> 0.0f
        }
        val nightFactor = if (frozen) frozenNightFactor else when (tod) {
            TimeOfDayMode.AUTO -> autoNight
            TimeOfDayMode.DAY -> 0.0f
            TimeOfDayMode.NIGHT -> 1.0f
        }.also { frozenNightFactor = it }

        if (!frozen) {
            val targetDiff = if (isGameplayActive) snap.difficultyLevel else 0.18f
            smoothDifficulty += (targetDiff - smoothDifficulty) * (1f - exp(-2.2f * simDt))
        }

        val baseFog = hexToRgb(theme.fogColor)
        val fogDarkScale = (1.0f - smoothDifficulty * 0.14f) * (1.0f - weather.skyDarken * 0.48f)
        when (weather) {
            WeatherMode.SNOW -> {
                // Controlled cool slate-blue winter fog — ZERO pure-white washout!
                fogScratch[0] = (baseFog[0] * 0.52f + 0.16f).coerceIn(0.16f, 0.54f)
                fogScratch[1] = (baseFog[1] * 0.56f + 0.19f).coerceIn(0.19f, 0.59f)
                fogScratch[2] = (baseFog[2] * 0.62f + 0.23f).coerceIn(0.24f, 0.65f)
            }
            WeatherMode.RAIN -> {
                fogScratch[0] = baseFog[0] * fogDarkScale * 0.86f
                fogScratch[1] = baseFog[1] * fogDarkScale * 0.92f
                fogScratch[2] = (baseFog[2] * fogDarkScale * 1.06f).coerceAtMost(0.84f)
            }
            else -> {
                fogScratch[0] = baseFog[0] * fogDarkScale
                fogScratch[1] = baseFog[1] * fogDarkScale
                fogScratch[2] = baseFog[2] * (1.0f - smoothDifficulty * 0.06f)
            }
        }
        // Apply independent Day / Night atmospheric shift cleanly on top of weather (calm muted blue-green bedtime mood)
        when (tod) {
            TimeOfDayMode.DAY -> {
                val r = if (weather == WeatherMode.SNOW) 0.46f else 0.58f
                val g = if (weather == WeatherMode.SNOW) 0.52f else 0.66f
                val b = if (weather == WeatherMode.SNOW) 0.60f else 0.72f
                fogScratch[0] = (fogScratch[0] * 0.55f + r * 0.45f).coerceIn(0.20f, 0.74f)
                fogScratch[1] = (fogScratch[1] * 0.55f + g * 0.45f).coerceIn(0.24f, 0.76f)
                fogScratch[2] = (fogScratch[2] * 0.55f + b * 0.45f).coerceIn(0.28f, 0.80f)
            }
            TimeOfDayMode.NIGHT -> {
                fogScratch[0] = (fogScratch[0] * 0.28f + 0.055f).coerceIn(0.055f, 0.16f)
                fogScratch[1] = (fogScratch[1] * 0.36f + 0.095f).coerceIn(0.095f, 0.23f)
                fogScratch[2] = (fogScratch[2] * 0.48f + 0.145f).coerceIn(0.145f, 0.32f)
            }
            TimeOfDayMode.AUTO -> Unit
        }
        val fogRgb = fogScratch
        GLES20.glClearColor(fogRgb[0], fogRgb[1], fogRgb[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val camX: Float
        val camY: Float
        if (frozen) {
            camX = frozenCamX
            camY = frozenCamY
        } else {
            val camLerp = 1f - exp(-11.0f * simDt)
            val targetCamX = toWorldX(snap.x) * 0.62f
            smoothCamX += (targetCamX - smoothCamX) * camLerp

            val speedRatio = ((snap.forwardSpeed - 12.8f) / 15.7f).coerceIn(0f, 1f)
            val speedShakeX = if (isGameplayActive && !snap.isDying) sin(animTime * 27f) * speedRatio * 0.015f else 0f
            val speedShakeY = if (isGameplayActive && !snap.isDying) cos(animTime * 34f) * speedRatio * 0.012f else 0f
            val impactShake = if (snap.isDying) sin(animTime * 58f) * (1f - snap.deathProgress) * 0.22f else 0f

            val slideCamOffset = if (snap.isSliding) -0.18f else 0f
            val targetCamY = 1.98f + snap.y * 0.42f + slideCamOffset + abs(sin(snap.runCycle)) * 0.016f
            smoothCamY += (targetCamY - smoothCamY) * camLerp

            camX = smoothCamX + speedShakeX + impactShake
            camY = smoothCamY + speedShakeY
            frozenCamX = camX
            frozenCamY = camY
        }
        val camZ = -4.22f

        Matrix.setLookAtM(
            viewMatrix, 0,
            camX, camY, camZ,
            smoothCamX * 0.72f, 0.96f + snap.y * 0.28f, 22f,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val sunRaw = hexToRgb(theme.celestialColor)
        when (tod) {
            TimeOfDayMode.DAY -> {
                celestialScratch[0] = 0.98f
                celestialScratch[1] = 0.92f
                celestialScratch[2] = 0.76f
                lightDirScratch[0] = 0.44f
                lightDirScratch[1] = 0.80f
                lightDirScratch[2] = -0.40f
            }
            TimeOfDayMode.NIGHT -> {
                celestialScratch[0] = 0.68f
                celestialScratch[1] = 0.78f
                celestialScratch[2] = 0.94f
                lightDirScratch[0] = -0.34f
                lightDirScratch[1] = 0.72f
                lightDirScratch[2] = -0.60f
            }
            TimeOfDayMode.AUTO -> {
                celestialScratch[0] = sunRaw[0]
                celestialScratch[1] = sunRaw[1]
                celestialScratch[2] = sunRaw[2]
                lightDirScratch[0] = theme.lightDirection[0]
                lightDirScratch[1] = theme.lightDirection[1]
                lightDirScratch[2] = theme.lightDirection[2]
            }
        }
        val todSunMult = when (tod) {
            TimeOfDayMode.DAY -> 1.06f
            TimeOfDayMode.NIGHT -> 0.54f
            TimeOfDayMode.AUTO -> 1.0f
        }
        sunScratch[0] = (celestialScratch[0] * weather.sunBoost * todSunMult).coerceIn(0.18f, 1f)
        sunScratch[1] = (celestialScratch[1] * weather.sunBoost * todSunMult).coerceIn(0.20f, 1f)
        sunScratch[2] = (celestialScratch[2] * weather.sunBoost * todSunMult).coerceIn(0.22f, 1f)
        val sunColor = sunScratch

        shader.use()
        bindPbrTextures(textures.whiteDefault, textures.flatNormalDefault)
        GLES20.glUniform3fv(shader.uLightDir, 1, lightDirScratch, 0)
        GLES20.glUniform3f(shader.uCamPos, camX, camY, camZ)
        GLES20.glUniform3fv(shader.uSunColor, 1, sunColor, 0)
        GLES20.glUniform3fv(shader.uFogColor, 1, fogRgb, 0)
        GLES20.glUniform1f(shader.uFogDensity, theme.fogDensity * weather.fogDensityMult * (0.88f + smoothDifficulty * 0.24f))
        GLES20.glUniform1f(shader.uTime, animTime)
        GLES20.glUniform1f(shader.uAspect, viewportAspect)
        GLES20.glUniform1f(shader.uProgressLevel, smoothDifficulty)
        GLES20.glUniform1i(shader.uStyleMode, theme.renderStyle.shaderStyleId)
        GLES20.glUniform1f(shader.uAlpha, 1f)
        GLES20.glUniform1f(shader.uMetallic, 0.04f)
        GLES20.glUniform1f(shader.uRoughnessScale, 1.0f)
        GLES20.glUniform1f(shader.uWetness, effectiveWetness)
        GLES20.glUniform1f(shader.uSnowAmount, effectiveSnow)
        GLES20.glUniform1f(shader.uWindStrength, weather.windStrength)
        GLES20.glUniform1f(shader.uNightFactor, nightFactor)

        // 1. Panoramic sky dome & distant horizon ridge
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        renderSkyAndHorizon(theme, weather, tod)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(true)

        // 2. World-locked seamless road segments (±95m embankments — ZERO blue side gaps!)
        renderWorldLockedRoadAndScenery(theme, effectiveWetness, quality)

        // 3. Soft environmental contact shadows for obstacles & trees (no oval beneath runner)
        if (quality.shadowsEnabled) {
            GLES20.glDepthMask(false)
            renderShadows()
            GLES20.glDepthMask(true)
        }

        // 4. Playable obstacles (FULL_TRUNK/bollards, LOW_LOG, HIGH_BRANCH) + botanical trees & ferns
        renderObstacles(theme, effectiveWetness, quality)

        // 5. Spinning metallic gold embossed coins
        renderCoins(theme)

        // 6. Selected rigged 3D character with optional draped hood, scarf & shoulder crest (no backpack)
        renderYoungHoodedRunner(snap, cosmetic, isFrozen = frozen)

        // 7. Golden coin pickup bursts & calm weather particles (no cosmetic orbit effects)
        GLES20.glDepthMask(false)
        renderCoinBursts()
        renderParticles(theme, weather, nightFactor)
        GLES20.glDepthMask(true)

        if (renderedFrames == 0L) {
            val err = GLES20.glGetError()
            if (err != GLES20.GL_NO_ERROR) {
                reportSurfaceDiagnostic("GL draw error 0x${err.toString(16)}")
            }
        }
        renderedFrames++
    }

    /**
     * Dedicated 3D Character Showroom clearing: moonlit misty forest background, mossy plinth,
     * framing pine silhouettes, soft contact shadow, 360-degree user rotation, gentle idle breathing.
     * ZERO gameplay simulation, road, obstacles, coins, or score run behind it.
     */
    private fun renderShowroomScene(dt: Float) {
        val cosmetic = previewCosmetic ?: activeCosmetic
        val fogR = 0.08f
        val fogG = 0.14f
        val fogB = 0.17f
        fogScratch[0] = fogR; fogScratch[1] = fogG; fogScratch[2] = fogB
        skyTopScratch[0] = 0.04f; skyTopScratch[1] = 0.08f; skyTopScratch[2] = 0.16f
        skyBotScratch[0] = 0.11f; skyBotScratch[1] = 0.21f; skyBotScratch[2] = 0.25f
        celestialScratch[0] = 0.78f; celestialScratch[1] = 0.87f; celestialScratch[2] = 0.96f
        lightDirScratch[0] = -0.38f; lightDirScratch[1] = 0.68f; lightDirScratch[2] = -0.62f
        sunScratch[0] = 0.86f; sunScratch[1] = 0.91f; sunScratch[2] = 0.98f

        GLES20.glClearColor(fogR, fogG, fogB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val camX = 0f
        val camY = 1.24f
        val camZ = -3.45f
        Matrix.setLookAtM(
            viewMatrix, 0,
            camX, camY, camZ,
            0f, 0.90f, 0f,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        shader.use()
        bindPbrTextures(textures.whiteDefault, textures.flatNormalDefault)
        GLES20.glUniform3fv(shader.uLightDir, 1, lightDirScratch, 0)
        GLES20.glUniform3f(shader.uCamPos, camX, camY, camZ)
        GLES20.glUniform3fv(shader.uSunColor, 1, sunScratch, 0)
        GLES20.glUniform3fv(shader.uFogColor, 1, fogScratch, 0)
        GLES20.glUniform1f(shader.uFogDensity, 0.032f)
        GLES20.glUniform1f(shader.uTime, animTime)
        GLES20.glUniform1f(shader.uAspect, viewportAspect)
        GLES20.glUniform1f(shader.uProgressLevel, 0.2f)
        GLES20.glUniform1i(shader.uStyleMode, 0)
        GLES20.glUniform1f(shader.uAlpha, 1f)
        GLES20.glUniform1f(shader.uMetallic, 0.04f)
        GLES20.glUniform1f(shader.uRoughnessScale, 0.85f)
        GLES20.glUniform1f(shader.uWetness, 0.08f)
        GLES20.glUniform1f(shader.uSnowAmount, 0f)
        GLES20.glUniform1f(shader.uWindStrength, 0.22f)
        GLES20.glUniform1f(shader.uNightFactor, 0.92f)

        // 1. Calm moonlit forest sky dome + distant ridges
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUniform1i(shader.uMode, 6)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, skyBotScratch, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, skyTopScratch, 0)
        GLES20.glUniform2f(shader.uCelestialPos, 0.72f, 0.76f)
        GLES20.glUniform3fv(shader.uCelestialColor, 1, celestialScratch, 0)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.setIdentityM(mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, modelMatrix, 0)
        screenSkyQuad.draw(shader)

        GLES20.glUniform1i(shader.uMode, 2)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, fogScratch, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, skyBotScratch, 0)
        GLES20.glUniform1f(shader.uAlpha, 0.92f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, -0.4f, 34f)
        Matrix.scaleM(modelMatrix, 0, 0.65f, 0.95f, 1f)
        drawWithModel(horizonRidge)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(true)

        // 2. Mossy forest clearing floor & subtle circular spotlight wash
        GLES20.glUniform1i(shader.uMode, 0)
        bindPbrTextures(textures.groundAlbedo, textures.groundNormalRough)
        GLES20.glUniform3f(shader.uPrimaryColor, 0.14f, 0.22f, 0.18f)
        GLES20.glUniform3f(shader.uSecondaryColor, 0.09f, 0.14f, 0.12f)
        GLES20.glUniform3f(shader.uRimColor, 0.48f, 0.78f, 0.68f)
        GLES20.glUniform1f(shader.uRoughnessScale, 0.94f)
        GLES20.glUniform1f(shader.uAlpha, 1f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0f, 4f)
        Matrix.scaleM(modelMatrix, 0, 26f, 1f, 26f)
        drawWithModel(unitQuad)

        // Flanking pine silhouettes framing the clearing
        val barkCol = floatArrayOf(0.18f, 0.15f, 0.13f)
        val canopyCol = floatArrayOf(0.10f, 0.22f, 0.16f)
        val treePositions = arrayOf(
            floatArrayOf(-3.4f, 6.2f, 1.05f),
            floatArrayOf(3.6f, 6.8f, 1.12f),
            floatArrayOf(-5.6f, 10.5f, 1.32f),
            floatArrayOf(5.8f, 11.2f, 1.26f),
            floatArrayOf(-1.6f, 14.0f, 1.35f),
            floatArrayOf(1.9f, 13.5f, 1.22f)
        )
        GLES20.glUniform1i(shader.uMode, 0)
        bindPbrTextures(textures.barkAlbedo, textures.barkNormalRough)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, barkCol, 0)
        for (tp in treePositions) {
            setTreeTransform(tp[0], tp[1], tp[0] * 35f, tp[1] * 0.4f, tp[2], tp[2])
            drawWithModel(pineBotanical.barkMesh)
        }
        GLES20.glUniform1i(shader.uMode, 7)
        bindPbrTextures(textures.foliageAlbedo, textures.foliageNormalRough)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, canopyCol, 0)
        for (tp in treePositions) {
            setTreeTransform(tp[0], tp[1], tp[0] * 35f, tp[1] * 0.4f, tp[2], tp[2])
            drawWithModel(pineBotanical.canopyMesh)
        }

        // Soft ambient moonlight glow ring on the clearing floor (no harsh dark shadow disc)
        GLES20.glDepthMask(false)
        GLES20.glUniform1i(shader.uMode, 4)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, hexToRgb(cosmetic.lanternHex), 0)
        GLES20.glUniform1f(shader.uAlpha, 0.16f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0.015f, 0f)
        Matrix.scaleM(modelMatrix, 0, 1.85f, 1f, 1.85f)
        drawWithModel(unitQuad)
        GLES20.glDepthMask(true)

        // 3. Draw centered 360-degree rotatable character with calm idle breathing
        val glbChar = characterModels[cosmetic.modelAssetFile] ?: riggedWandererGlb
        val hoodieRgb = hexToRgb(cosmetic.cloakHex)
        val packRgb = hexToRgb(cosmetic.scarfHex)
        val rimRgb = hexToRgb(cosmetic.lanternHex)
        if (glbChar != null) {
            val idleClip = glbChar.resolveClip("idle")
            glbChar.updatePose(
                clipName = idleClip,
                clipTimeSec = showroomIdleClock,
                loop = true,
                dt = dt,
                crossfadeSec = 0.20f,
                isGroundedClip = true,
                headStabilize = 0.25f
            )
            val charScale = glbChar.normalizedScaleForHeight(cosmetic.targetHeightMeters)
            Matrix.setIdentityM(runnerBaseMatrix, 0)
            val groundedY = glbChar.groundedOffsetY * charScale
            Matrix.translateM(runnerBaseMatrix, 0, 0f, groundedY, 0f)
            Matrix.rotateM(runnerBaseMatrix, 0, showroomYawDeg, 0f, 1f, 0f)
            Matrix.scaleM(runnerBaseMatrix, 0, charScale, charScale, charScale)

            val tintWeight = if (cosmetic == CharacterCosmetic.FOREST_EXPLORER) 0.0f else 0.14f
            glbBodyTintScratch[0] = 1f + (hoodieRgb[0] - 1f) * tintWeight
            glbBodyTintScratch[1] = 1f + (hoodieRgb[1] - 1f) * tintWeight
            glbBodyTintScratch[2] = 1f + (hoodieRgb[2] - 1f) * tintWeight

            GLES20.glUniform1i(shader.uMode, 9)
            GLES20.glUniform1f(shader.uAlpha, 1f)
            GLES20.glUniform3fv(shader.uSecondaryColor, 1, packRgb, 0)
            GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)
            System.arraycopy(runnerBaseMatrix, 0, modelMatrix, 0, 16)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(shader.uMVPMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, modelMatrix, 0)
            glbChar.draw(shader, glbBodyTintScratch)

            drawCharacterAttachments(
                glbChar = glbChar,
                cosmetic = cosmetic,
                hoodieRgb = hoodieRgb,
                packRgb = packRgb,
                rimRgb = rimRgb,
                packBobY = 0f,
                packLagPitchDeg = 0f,
                packSwayDeg = 0f,
                runCycle = 0f
            )
        } else {
            val idleSnap = PlayerRenderSnapshot(isIdle = true, runCycle = showroomIdleClock * 1.4f)
            renderProceduralFallbackRunner(idleSnap, cosmetic, hoodieRgb, packRgb, rimRgb)
        }
    }

    private fun bindPbrTextures(albedoTexId: Int, normalRoughTexId: Int) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, albedoTexId)
        GLES20.glUniform1i(shader.uAlbedoMap, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, normalRoughTexId)
        GLES20.glUniform1i(shader.uNormalRoughMap, 1)
    }

    private fun renderSkyAndHorizon(theme: GameTheme, weather: WeatherMode, tod: TimeOfDayMode) {
        val skyBot = hexToRgb(theme.skyBottomColor)
        val skyTop = hexToRgb(theme.skyTopColor)
        val darken = 1.0f - weather.skyDarken
        if (weather == WeatherMode.SNOW) {
            // Controlled overcast winter sky (cool slate-blue, NOT blinding white)
            skyBotScratch[0] = (skyBot[0] * 0.48f + 0.19f).coerceIn(0.22f, 0.56f)
            skyBotScratch[1] = (skyBot[1] * 0.52f + 0.22f).coerceIn(0.26f, 0.62f)
            skyBotScratch[2] = (skyBot[2] * 0.58f + 0.26f).coerceIn(0.32f, 0.68f)
            skyTopScratch[0] = (skyTop[0] * 0.48f + 0.11f).coerceIn(0.14f, 0.36f)
            skyTopScratch[1] = (skyTop[1] * 0.52f + 0.15f).coerceIn(0.18f, 0.44f)
            skyTopScratch[2] = (skyTop[2] * 0.58f + 0.19f).coerceIn(0.24f, 0.52f)
        } else {
            skyBotScratch[0] = skyBot[0] * darken
            skyBotScratch[1] = skyBot[1] * darken
            skyBotScratch[2] = skyBot[2] * darken
            skyTopScratch[0] = skyTop[0] * darken
            skyTopScratch[1] = skyTop[1] * darken
            skyTopScratch[2] = skyTop[2] * darken
        }
        when (tod) {
            TimeOfDayMode.DAY -> {
                val topR = if (weather == WeatherMode.SNOW) 0.26f else 0.22f
                val topG = if (weather == WeatherMode.SNOW) 0.36f else 0.46f
                val topB = if (weather == WeatherMode.SNOW) 0.48f else 0.68f
                val botR = if (weather == WeatherMode.SNOW) 0.48f else 0.64f
                val botG = if (weather == WeatherMode.SNOW) 0.55f else 0.76f
                val botB = if (weather == WeatherMode.SNOW) 0.64f else 0.80f
                skyTopScratch[0] = (skyTopScratch[0] * 0.40f + topR * 0.60f).coerceIn(0.18f, 0.62f)
                skyTopScratch[1] = (skyTopScratch[1] * 0.40f + topG * 0.60f).coerceIn(0.28f, 0.68f)
                skyTopScratch[2] = (skyTopScratch[2] * 0.40f + topB * 0.60f).coerceIn(0.40f, 0.78f)
                skyBotScratch[0] = (skyBotScratch[0] * 0.40f + botR * 0.60f).coerceIn(0.32f, 0.74f)
                skyBotScratch[1] = (skyBotScratch[1] * 0.40f + botG * 0.60f).coerceIn(0.38f, 0.80f)
                skyBotScratch[2] = (skyBotScratch[2] * 0.40f + botB * 0.60f).coerceIn(0.44f, 0.84f)
            }
            TimeOfDayMode.NIGHT -> {
                skyTopScratch[0] = (skyTopScratch[0] * 0.28f + 0.03f).coerceIn(0.03f, 0.14f)
                skyTopScratch[1] = (skyTopScratch[1] * 0.32f + 0.05f).coerceIn(0.05f, 0.18f)
                skyTopScratch[2] = (skyTopScratch[2] * 0.42f + 0.11f).coerceIn(0.10f, 0.30f)
                skyBotScratch[0] = (skyBotScratch[0] * 0.32f + 0.07f).coerceIn(0.07f, 0.24f)
                skyBotScratch[1] = (skyBotScratch[1] * 0.36f + 0.11f).coerceIn(0.11f, 0.30f)
                skyBotScratch[2] = (skyBotScratch[2] * 0.45f + 0.17f).coerceIn(0.16f, 0.42f)
            }
            TimeOfDayMode.AUTO -> Unit
        }
        GLES20.glUniform1i(shader.uMode, 6)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, skyBotScratch, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, skyTopScratch, 0)
        val orbNdcX = when (theme.sceneryKit) {
            SceneryKit.DARK_HIGHWAY, SceneryKit.SNOW_ALPINE -> 0.24f
            SceneryKit.NEON_CITY, SceneryKit.UNDERGROUND_TUNNEL -> 0.50f
            else -> 0.74f
        }
        val orbY = if (tod == TimeOfDayMode.DAY) 0.82f else 0.76f
        GLES20.glUniform2f(shader.uCelestialPos, orbNdcX, orbY)
        GLES20.glUniform3fv(shader.uCelestialColor, 1, celestialScratch, 0)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.setIdentityM(mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, modelMatrix, 0)
        screenSkyQuad.draw(shader)

        // Layered atmospheric mountain ridges for rich horizon depth
        GLES20.glUniform1i(shader.uMode, 2)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, fogScratch, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, skyBotScratch, 0)
        GLES20.glUniform1f(shader.uAlpha, 0.85f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, -14f, 1.5f, 134f)
        Matrix.scaleM(modelMatrix, 0, 1.15f, 1.55f, 1f)
        drawWithModel(horizonRidge)

        GLES20.glUniform3fv(shader.uPrimaryColor, 1, hexToRgb(theme.groundSecondaryColor), 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, fogScratch, 0)
        GLES20.glUniform1f(shader.uAlpha, 1f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, -0.5f, 108f)
        drawWithModel(horizonRidge)
    }

    /**
     * Draws each 20m world-locked road chunk and anchors every guardrail, fence, streetlight,
     * parked car, motorcycle, house, building, container, pillar, and tunnel rib to `seg.z`.
     * Because nothing wraps with `%`, textures and props travel smoothly without popping.
     */
    private fun renderWorldLockedRoadAndScenery(
        theme: GameTheme,
        effectiveWetness: Float,
        quality: GraphicsQuality
    ) {
        val roadRgb = hexToRgb(theme.pathColor)
        val curbRgb = when (theme.sceneryKit) {
            SceneryKit.VILLAGE_LIFE, SceneryKit.ANCIENT_STONE -> curbVillageRgb
            SceneryKit.DESERT_CANYON -> curbDesertRgb
            SceneryKit.SNOW_ALPINE -> curbSnowRgb
            else -> curbDefaultRgb
        }
        val shoulderRgb = hexToRgb(theme.groundPrimaryColor)
        val shoulderSecRgb = hexToRgb(theme.groundSecondaryColor)
        val rimRgb = hexToRgb(theme.accentGlowColor)
        val maxDist = quality.drawDistance
        val detailTier = quality.propDetailTier

        // Pass A: Clean asphalt road deck
        GLES20.glUniform1i(shader.uMode, 1)
        bindPbrTextures(textures.roadAlbedo, textures.roadNormalRough)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, roadRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, curbRgb, 0)
        GLES20.glUniform3fv(shader.uPathColor, 1, roadRgb, 0)
        GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)
        GLES20.glUniform1f(shader.uMetallic, 0.04f + effectiveWetness * 0.16f)
        GLES20.glUniform1f(shader.uRoughnessScale, 0.92f)
        GLES20.glUniform1f(shader.uWetness, effectiveWetness)
        GLES20.glUniform1f(shader.uAlpha, 1f)

        for (seg in engine.roadSegments) {
            if (seg.z > maxDist + 18f) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0f, 0f, seg.z)
            drawWithModel(roadMeshes.roadDeck)
        }

        // Pass B: Concrete curbs & wide ±95m embankments
        bindPbrTextures(textures.shoulderAlbedo, textures.shoulderNormalRough)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, shoulderRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, curbRgb, 0)
        GLES20.glUniform1f(shader.uMetallic, 0.0f)
        GLES20.glUniform1f(shader.uRoughnessScale, 1.0f)
        GLES20.glUniform1f(shader.uWetness, effectiveWetness * 0.42f)

        for (seg in engine.roadSegments) {
            if (seg.z > maxDist + 18f) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0f, 0f, seg.z)
            drawWithModel(roadMeshes.curbsAndShoulders)
        }

        // Pass C: Lush tropical green ferns, boulders & mossy fallen logs strictly outside vehicles (±9.2m+)
        val allowNaturalGroundProps = when (theme.sceneryKit) {
            SceneryKit.UNDERGROUND_TUNNEL,
            SceneryKit.VILLAGE_LIFE,
            SceneryKit.CITY_URBAN,
            SceneryKit.NEON_CITY,
            SceneryKit.INDUSTRIAL_ZONE -> false
            else -> true
        }
        if (allowNaturalGroundProps && detailTier >= 1) {
            // Opaque rocks & fallen timber first (writes depth cleanly before alpha-cutout ferns)
            GLES20.glUniform1i(shader.uMode, 0)
            bindPbrTextures(textures.stoneCurbAlbedo, textures.stoneCurbNormalRough)
            GLES20.glUniform3fv(shader.uPrimaryColor, 1, boulderRgb, 0)
            GLES20.glUniform3fv(shader.uSecondaryColor, 1, boulderMossRgb, 0)
            GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)
            GLES20.glUniform1f(shader.uMetallic, 0.02f)
            GLES20.glUniform1f(shader.uRoughnessScale, 0.92f)
            GLES20.glUniform1f(shader.uWetness, effectiveWetness * 0.45f)
            for (seg in engine.roadSegments) {
                if (seg.z > maxDist) continue
                val sideA = if (seg.seedIndex % 2 == 0) -1f else 1f
                preparePropTransform(sideA * 9.5f, -0.02f, seg.z + 2.8f, (seg.seedIndex * 71) % 360f, 1.05f + (seg.seedIndex % 3) * 0.22f)
                drawWithModel(boulderMesh)
                if (detailTier >= 2 && seg.seedIndex % 3 == 0) {
                    preparePropTransform(-sideA * 10.6f, -0.02f, seg.z + 15.2f, (seg.seedIndex * 113) % 360f, 1.25f)
                    drawWithModel(boulderMesh)
                }
            }

            if (detailTier >= 2) {
                bindPbrTextures(textures.barkAlbedo, textures.barkNormalRough)
                GLES20.glUniform3fv(shader.uPrimaryColor, 1, mossLogRgb, 0)
                GLES20.glUniform3fv(shader.uSecondaryColor, 1, mossCapRgb, 0)
                for (seg in engine.roadSegments) {
                    if (seg.z > maxDist - 8f || seg.seedIndex % 2 != 0) continue
                    val sideB = if (seg.seedIndex % 4 == 0) 1f else -1f
                    preparePropTransform(sideB * 10.9f, -0.02f, seg.z + 11.4f, (seg.seedIndex * 43) % 180f, 0.95f)
                    drawWithModel(fallenLogMesh)
                }
            }

            GLES20.glUniform1i(shader.uMode, 7)
            bindPbrTextures(textures.fernAlbedo, textures.foliageNormalRough)
            GLES20.glUniform3fv(shader.uSecondaryColor, 1, hexToRgb(theme.foliageSecondaryColor), 0)
            GLES20.glUniform1f(shader.uRoughnessScale, 0.56f)
            GLES20.glUniform1f(shader.uWetness, effectiveWetness * 0.5f)
            for (seg in engine.roadSegments) {
                if (seg.z > maxDist) continue
                val sideA = if (seg.seedIndex % 2 == 0) -1f else 1f
                preparePropTransform(sideA * 9.0f, 0f, seg.z + 4.5f, (seg.seedIndex * 53) % 360f, 1.22f)
                drawWithModel(roadMeshes.fernPatch)
                if (detailTier >= 2) {
                    preparePropTransform(-sideA * 9.8f, 0f, seg.z + 13.5f, (seg.seedIndex * 97) % 360f, 1.15f)
                    drawWithModel(roadMeshes.fernPatch)
                }
            }
        }

        // Pass D: 3D Roadside Architecture, Guardrails, Vehicles & Streetlights anchored to seg.z
        GLES20.glUniform1f(shader.uWetness, effectiveWetness * 0.3f)
        for (seg in engine.roadSegments) {
            if (seg.z > maxDist + 6f) continue
            renderSegmentProps(seg, theme, shoulderSecRgb, rimRgb)
        }
    }

    private fun renderSegmentProps(
        seg: RoadSegment,
        theme: GameTheme,
        secondaryGround: FloatArray,
        rimRgb: FloatArray
    ) {
        val seed = seg.seedIndex
        val kit = theme.sceneryKit
        val headlightRgb = floatArrayOf(0.95f, 0.84f, 0.58f)
        val taillightRgb = floatArrayOf(0.92f, 0.20f, 0.18f)
        val warmWindowRgb = floatArrayOf(0.96f, 0.72f, 0.38f)
        val neonSecondary = when (kit) {
            SceneryKit.NEON_CITY -> floatArrayOf(0.96f, 0.30f, 0.70f)
            else -> floatArrayOf(0.92f, 0.66f, 0.32f)
        }

        // Continuous roadside barrier rail / rural compound wall / timber fence strictly outside ±5.15f
        when (kit) {
            SceneryKit.VILLAGE_LIFE -> {
                val wallTint = if (seed % 2 == 0) floatArrayOf(0.68f, 0.61f, 0.50f) else floatArrayOf(0.62f, 0.55f, 0.46f)
                drawCourtyardWall(roadMeshes.courtyardWallKit, -5.28f, 0f, seg.z, wallTint, rimRgb)
                drawCourtyardWall(roadMeshes.courtyardWallKit, 5.28f, 0f, seg.z, wallTint, rimRgb)
                // Electric utility pole + drooping overhead cables running continuously down the left roadside
                drawUtilityPole(roadMeshes.utilityPoleKit, -5.85f, 0f, seg.z, rimRgb)
            }
            SceneryKit.COASTAL_BEACH, SceneryKit.DESERT_CANYON, SceneryKit.SNOW_ALPINE -> {
                drawTexturedProp(roadMeshes.woodenFence, -5.2f, 0f, seg.z, 0f, 1f, floatArrayOf(0.46f, 0.35f, 0.25f), secondaryGround, rimRgb, 0.0f, textures.woodPlankAlbedo, textures.woodPlankNormalRough, 0.90f)
                drawTexturedProp(roadMeshes.woodenFence, 5.2f, 0f, seg.z, 0f, 1f, floatArrayOf(0.46f, 0.35f, 0.25f), secondaryGround, rimRgb, 0.0f, textures.woodPlankAlbedo, textures.woodPlankNormalRough, 0.90f)
            }
            SceneryKit.DARK_HIGHWAY, SceneryKit.INDUSTRIAL_ZONE -> {
                drawTexturedProp(roadMeshes.guardrail, -5.15f, 0f, seg.z, 0f, 1f, floatArrayOf(0.42f, 0.44f, 0.46f), floatArrayOf(0.26f, 0.28f, 0.30f), rimRgb, 0.35f, textures.paintedMetalAlbedo, textures.paintedMetalNormalRough, 0.58f)
                drawTexturedProp(roadMeshes.guardrail, 5.15f, 0f, seg.z, 0f, 1f, floatArrayOf(0.42f, 0.44f, 0.46f), floatArrayOf(0.26f, 0.28f, 0.30f), rimRgb, 0.35f, textures.paintedMetalAlbedo, textures.paintedMetalNormalRough, 0.58f)
                if (kit == SceneryKit.DARK_HIGHWAY) {
                    drawUtilityPole(roadMeshes.utilityPoleKit, -5.85f, 0f, seg.z, rimRgb)
                }
            }
            SceneryKit.UNDERGROUND_TUNNEL -> {
                drawLitTexturedProp(roadMeshes.tunnelArch, 0f, 0f, seg.z + 4f, 0f, 1f, floatArrayOf(0.32f, 0.34f, 0.36f), floatArrayOf(0.22f, 0.24f, 0.26f), rimRgb, rimRgb, floatArrayOf(0.95f, 0.78f, 0.46f), 0.05f, textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.88f)
                drawLitTexturedProp(roadMeshes.tunnelArch, 0f, 0f, seg.z + 14f, 0f, 1f, floatArrayOf(0.32f, 0.34f, 0.36f), floatArrayOf(0.22f, 0.24f, 0.26f), rimRgb, rimRgb, floatArrayOf(0.95f, 0.78f, 0.46f), 0.05f, textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.88f)
            }
            else -> Unit
        }

        // Tall streetlights alternating sides every segment (except inside underground tunnel)
        if (kit != SceneryKit.UNDERGROUND_TUNNEL && kit != SceneryKit.ANCIENT_STONE) {
            val side = if (seed % 2 == 0) 1f else -1f
            val rotY = if (side < 0f) 0f else 180f
            val lampCol = if (kit == SceneryKit.NEON_CITY) rimRgb else floatArrayOf(0.96f, 0.78f, 0.44f)
            drawLitTexturedProp(
                roadMeshes.streetLight,
                side * 5.35f, 0f, seg.z + 10f, rotY, 1f,
                floatArrayOf(0.26f, 0.28f, 0.30f), floatArrayOf(0.18f, 0.20f, 0.22f), rimRgb,
                lampCol, lampCol, 0.42f,
                textures.paintedMetalAlbedo, textures.paintedMetalNormalRough, 0.56f
            )
        }

        // Kit-specific buildings, vehicles & props strictly outside ±5.8f
        when (kit) {
            SceneryKit.DARK_HIGHWAY -> {
                if (seed % 2 == 0) {
                    val carSide = if (seed % 4 == 0) -1f else 1f
                    val carColor = if (seed % 3 == 0) floatArrayOf(0.26f, 0.30f, 0.36f) else floatArrayOf(0.42f, 0.24f, 0.22f)
                    drawDetailedVehicle(
                        roadMeshes.detailedSedan,
                        carSide * 6.95f, 0f, seg.z + 6.5f, if (carSide > 0) 180f else 0f, 1.0f,
                        carColor, rimRgb, headlightRgb, taillightRgb
                    )
                } else {
                    drawDetailedVehicle(
                        roadMeshes.detailedMotorcycle,
                        -6.5f, 0f, seg.z + 14.5f, 165f, 1.0f,
                        floatArrayOf(0.48f, 0.22f, 0.18f), rimRgb, headlightRgb, taillightRgb
                    )
                }
                if (seed % 3 == 0) {
                    drawVillageHouse(
                        roadMeshes.cottageKit,
                        13.5f, 0f, seg.z + 10f, 180f, 1.1f,
                        floatArrayOf(0.40f, 0.39f, 0.37f), floatArrayOf(0.26f, 0.22f, 0.20f), rimRgb, warmWindowRgb
                    )
                }
            }

            SceneryKit.NEON_CITY -> {
                val leftCol = if (seed % 2 == 0) floatArrayOf(0.18f, 0.22f, 0.28f) else floatArrayOf(0.16f, 0.20f, 0.26f)
                val rightCol = if (seed % 2 == 0) floatArrayOf(0.16f, 0.21f, 0.27f) else floatArrayOf(0.20f, 0.23f, 0.30f)
                drawLitTexturedProp(
                    roadMeshes.cityBuilding,
                    -10.2f, 0f, seg.z + 10f, 180f, 1.0f + (seed % 3) * 0.12f,
                    leftCol, floatArrayOf(0.12f, 0.15f, 0.20f), rimRgb,
                    rimRgb, neonSecondary, 0.26f,
                    textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.72f
                )
                drawLitTexturedProp(
                    roadMeshes.cityBuilding,
                    10.2f, 0f, seg.z + 10f, 0f, 1.05f + ((seed + 1) % 3) * 0.12f,
                    rightCol, floatArrayOf(0.12f, 0.15f, 0.20f), rimRgb,
                    neonSecondary, rimRgb, 0.26f,
                    textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.72f
                )
                val carSide = if (seed % 2 == 0) -1f else 1f
                val carPaint = if (seed % 3 == 0) floatArrayOf(0.18f, 0.38f, 0.48f) else floatArrayOf(0.42f, 0.18f, 0.30f)
                drawDetailedVehicle(
                    roadMeshes.detailedSedan,
                    carSide * 6.3f, 0f, seg.z + 5.5f, 0f, 1.0f,
                    carPaint, rimRgb, rimRgb, taillightRgb
                )
            }

            SceneryKit.VILLAGE_LIFE -> {
                // Both sides of the road richly dressed with cottages, two-story houses, and roadside shops!
                val wallPaletteA = when (seed % 3) {
                    0 -> floatArrayOf(0.72f, 0.62f, 0.48f) // warm ochre plaster
                    1 -> floatArrayOf(0.64f, 0.56f, 0.45f) // aged sand stucco
                    else -> floatArrayOf(0.68f, 0.52f, 0.42f) // terracotta blush
                }
                val wallPaletteB = when ((seed + 1) % 3) {
                    0 -> floatArrayOf(0.66f, 0.60f, 0.50f)
                    1 -> floatArrayOf(0.62f, 0.50f, 0.40f)
                    else -> floatArrayOf(0.70f, 0.63f, 0.52f)
                }
                val roofA = if (seed % 2 == 0) floatArrayOf(0.56f, 0.26f, 0.18f) else floatArrayOf(0.36f, 0.31f, 0.27f)
                val roofB = if (seed % 2 == 0) floatArrayOf(0.42f, 0.28f, 0.21f) else floatArrayOf(0.54f, 0.24f, 0.17f)

                // Right side (+X)
                when (seed % 3) {
                    0 -> drawVillageHouse(roadMeshes.cottageKit, 10.6f, 0f, seg.z + 10f, 0f, 1.0f, wallPaletteA, roofA, rimRgb, warmWindowRgb)
                    1 -> drawVillageHouse(roadMeshes.tallHouseKit, 11.2f, 0f, seg.z + 10f, 0f, 0.96f, wallPaletteA, roofA, rimRgb, warmWindowRgb)
                    else -> drawVillageShop(roadMeshes.villageShopKit, 9.6f, 0f, seg.z + 10f, 0f, 1.0f, wallPaletteA, floatArrayOf(0.34f, 0.42f, 0.36f), rimRgb, warmWindowRgb)
                }

                // Left side (-X)
                when ((seed + 1) % 3) {
                    0 -> drawVillageShop(roadMeshes.villageShopKit, -9.6f, 0f, seg.z + 10f, 180f, 1.0f, wallPaletteB, floatArrayOf(0.52f, 0.26f, 0.20f), rimRgb, warmWindowRgb)
                    1 -> drawVillageHouse(roadMeshes.cottageKit, -10.8f, 0f, seg.z + 10f, 180f, 1.02f, wallPaletteB, roofB, rimRgb, warmWindowRgb)
                    else -> drawVillageHouse(roadMeshes.tallHouseKit, -11.4f, 0f, seg.z + 10f, 180f, 0.95f, wallPaletteB, roofB, rimRgb, warmWindowRgb)
                }

                // Parked motorcycles & realistic sedans tucked neatly beside village walls & shops
                if (seed % 2 == 0) {
                    drawDetailedVehicle(
                        roadMeshes.detailedMotorcycle,
                        6.45f, 0f, seg.z + 6.5f, 14f, 1.02f,
                        floatArrayOf(0.24f, 0.36f, 0.48f), rimRgb, headlightRgb, taillightRgb
                    )
                    if (seed % 4 == 0) {
                        drawDetailedVehicle(
                            roadMeshes.detailedSedan,
                            -6.95f, 0f, seg.z + 14.0f, 180f, 0.96f,
                            floatArrayOf(0.52f, 0.46f, 0.38f), rimRgb, headlightRgb, taillightRgb
                        )
                    }
                } else {
                    drawDetailedVehicle(
                        roadMeshes.detailedSedan,
                        6.95f, 0f, seg.z + 12.5f, 0f, 0.96f,
                        floatArrayOf(0.36f, 0.40f, 0.34f), rimRgb, headlightRgb, taillightRgb
                    )
                    drawDetailedVehicle(
                        roadMeshes.detailedMotorcycle,
                        -6.40f, 0f, seg.z + 7.2f, 168f, 1.02f,
                        floatArrayOf(0.52f, 0.24f, 0.20f), rimRgb, headlightRgb, taillightRgb
                    )
                }
            }

            SceneryKit.CITY_URBAN -> {
                val baseA = hexToRgb(theme.trunkColor)
                val baseB = secondaryGround
                drawLitTexturedProp(roadMeshes.cityBuilding, -10.5f, 0f, seg.z + 10f, 180f, 0.95f + (seed % 3) * 0.10f, baseA, baseB, rimRgb, warmWindowRgb, rimRgb, 0.18f, textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.78f)
                drawLitTexturedProp(roadMeshes.cityBuilding, 10.5f, 0f, seg.z + 10f, 0f, 1.0f + ((seed + 1) % 3) * 0.10f, baseB, baseA, rimRgb, rimRgb, warmWindowRgb, 0.18f, textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.78f)
                if (seed % 2 == 0) {
                    drawDetailedVehicle(
                        roadMeshes.detailedSedan, 6.45f, 0f, seg.z + 6f, 0f, 1.0f,
                        if (seed % 4 == 0) floatArrayOf(0.76f, 0.62f, 0.18f) else floatArrayOf(0.30f, 0.36f, 0.42f),
                        rimRgb, headlightRgb, taillightRgb
                    )
                }
            }

            SceneryKit.INDUSTRIAL_ZONE -> {
                val cSide = if (seed % 2 == 0) -1f else 1f
                val containerCol = when (seed % 3) {
                    0 -> floatArrayOf(0.56f, 0.26f, 0.18f)
                    1 -> floatArrayOf(0.22f, 0.36f, 0.46f)
                    else -> floatArrayOf(0.50f, 0.44f, 0.22f)
                }
                drawTexturedProp(roadMeshes.shippingContainer, cSide * 8.2f, 0f, seg.z + 10f, 0f, 1.0f, containerCol, floatArrayOf(0.28f, 0.30f, 0.32f), rimRgb, 0.34f, textures.paintedMetalAlbedo, textures.paintedMetalNormalRough, 0.64f)
                drawDetailedVehicle(roadMeshes.detailedSedan, -cSide * 6.8f, 0f, seg.z + 8f, 180f, 1.0f, floatArrayOf(0.38f, 0.40f, 0.42f), rimRgb, headlightRgb, taillightRgb)
            }

            SceneryKit.ANCIENT_STONE -> {
                drawLitTexturedProp(roadMeshes.stonePillar, -6.2f, 0f, seg.z + 5f, 0f, 1.0f, floatArrayOf(0.52f, 0.48f, 0.42f), floatArrayOf(0.32f, 0.29f, 0.26f), rimRgb, rimRgb, warmWindowRgb, 0.04f, textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.90f)
                drawLitTexturedProp(roadMeshes.stonePillar, 6.2f, 0f, seg.z + 5f, 0f, 1.0f, floatArrayOf(0.52f, 0.48f, 0.42f), floatArrayOf(0.32f, 0.29f, 0.26f), rimRgb, rimRgb, warmWindowRgb, 0.04f, textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.90f)
                drawLitTexturedProp(roadMeshes.stonePillar, -6.2f, 0f, seg.z + 15f, 0f, 1.0f, floatArrayOf(0.48f, 0.44f, 0.38f), floatArrayOf(0.32f, 0.29f, 0.26f), rimRgb, rimRgb, warmWindowRgb, 0.04f, textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.90f)
                drawLitTexturedProp(roadMeshes.stonePillar, 6.2f, 0f, seg.z + 15f, 0f, 1.0f, floatArrayOf(0.48f, 0.44f, 0.38f), floatArrayOf(0.32f, 0.29f, 0.26f), rimRgb, rimRgb, warmWindowRgb, 0.04f, textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.90f)
            }

            SceneryKit.DESERT_CANYON, SceneryKit.SNOW_ALPINE, SceneryKit.COASTAL_BEACH -> {
                val side = if (seed % 2 == 0) -1f else 1f
                if (kit == SceneryKit.SNOW_ALPINE && seed % 2 == 0) {
                    drawVillageHouse(roadMeshes.cottageKit, side * 11.2f, 0f, seg.z + 10f, if (side > 0) 0f else 180f, 1.0f, floatArrayOf(0.46f, 0.36f, 0.28f), floatArrayOf(0.68f, 0.72f, 0.76f), rimRgb, warmWindowRgb)
                } else {
                    drawDetailedVehicle(roadMeshes.detailedSedan, side * 6.85f, 0f, seg.z + 9f, 0f, 1.0f, floatArrayOf(0.50f, 0.44f, 0.34f), rimRgb, headlightRgb, taillightRgb)
                }
            }

            SceneryKit.UNDERGROUND_TUNNEL -> Unit
        }
    }

    private fun preparePropTransform(x: Float, y: Float, z: Float, rotY: Float, scale: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
        if (scale != 1f) Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
    }

    private fun drawTexturedSubMesh(
        mesh: GpuMesh,
        primaryRgb: FloatArray,
        secondaryRgb: FloatArray,
        rimRgb: FloatArray,
        metallic: Float,
        albedoTex: Int,
        normalRoughTex: Int,
        roughnessScale: Float
    ) {
        GLES20.glUniform1i(shader.uMode, 0)
        bindPbrTextures(albedoTex, normalRoughTex)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, primaryRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, secondaryRgb, 0)
        GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)
        GLES20.glUniform1f(shader.uMetallic, metallic)
        GLES20.glUniform1f(shader.uRoughnessScale, roughnessScale)
        GLES20.glUniform1f(shader.uAlpha, 1f)
        drawWithModel(mesh)
    }

    private fun drawTexturedProp(
        mesh: GpuMesh,
        x: Float, y: Float, z: Float, rotY: Float, scale: Float,
        primaryRgb: FloatArray, secondaryRgb: FloatArray, rimRgb: FloatArray,
        metallic: Float,
        albedoTex: Int,
        normalRoughTex: Int,
        roughnessScale: Float
    ) {
        preparePropTransform(x, y, z, rotY, scale)
        drawTexturedSubMesh(mesh, primaryRgb, secondaryRgb, rimRgb, metallic, albedoTex, normalRoughTex, roughnessScale)
    }

    private fun drawLitTexturedProp(
        prop: LitPropMesh,
        x: Float, y: Float, z: Float, rotY: Float, scale: Float,
        primaryRgb: FloatArray, secondaryRgb: FloatArray, rimRgb: FloatArray,
        lightPrimaryRgb: FloatArray, lightSecondaryRgb: FloatArray,
        metallic: Float,
        albedoTex: Int,
        normalRoughTex: Int,
        roughnessScale: Float
    ) {
        drawTexturedProp(prop.body, x, y, z, rotY, scale, primaryRgb, secondaryRgb, rimRgb, metallic, albedoTex, normalRoughTex, roughnessScale)
        val lightMesh = prop.lights ?: return
        GLES20.glUniform1i(shader.uMode, 8)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, lightPrimaryRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, lightSecondaryRgb, 0)
        GLES20.glUniform1f(shader.uAlpha, 1f)
        drawWithModel(lightMesh)
    }

    private fun drawVillageHouse(
        kit: VillageHouseKit,
        x: Float, y: Float, z: Float, rotY: Float, scale: Float,
        wallRgb: FloatArray, roofRgb: FloatArray, rimRgb: FloatArray, windowGlowRgb: FloatArray
    ) {
        preparePropTransform(x, y, z, rotY, scale)
        val woodRgb = floatArrayOf(0.38f, 0.27f, 0.18f)
        val stoneRgb = floatArrayOf(0.42f, 0.39f, 0.35f)
        drawTexturedSubMesh(kit.walls, wallRgb, wallRgb, rimRgb, 0.0f, textures.plasterWallAlbedo, textures.plasterWallNormalRough, 0.94f)
        drawTexturedSubMesh(kit.roof, roofRgb, roofRgb, rimRgb, 0.02f, textures.roofTileAlbedo, textures.roofTileNormalRough, 0.88f)
        drawTexturedSubMesh(kit.woodTrim, woodRgb, woodRgb, rimRgb, 0.0f, textures.woodPlankAlbedo, textures.woodPlankNormalRough, 0.90f)
        drawTexturedSubMesh(kit.stoneBase, stoneRgb, stoneRgb, rimRgb, 0.0f, textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.92f)
        val lights = kit.lights ?: return
        GLES20.glUniform1i(shader.uMode, 8)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, windowGlowRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, windowGlowRgb, 0)
        GLES20.glUniform1f(shader.uAlpha, 1f)
        drawWithModel(lights)
    }

    private fun drawVillageShop(
        kit: VillageShopKit,
        x: Float, y: Float, z: Float, rotY: Float, scale: Float,
        wallRgb: FloatArray, awningRgb: FloatArray, rimRgb: FloatArray, windowGlowRgb: FloatArray
    ) {
        preparePropTransform(x, y, z, rotY, scale)
        val woodRgb = floatArrayOf(0.42f, 0.30f, 0.20f)
        val stoneRgb = floatArrayOf(0.40f, 0.38f, 0.35f)
        drawTexturedSubMesh(kit.walls, wallRgb, wallRgb, rimRgb, 0.0f, textures.plasterWallAlbedo, textures.plasterWallNormalRough, 0.94f)
        drawTexturedSubMesh(kit.awning, awningRgb, awningRgb, rimRgb, 0.15f, textures.paintedMetalAlbedo, textures.paintedMetalNormalRough, 0.68f)
        drawTexturedSubMesh(kit.wood, woodRgb, woodRgb, rimRgb, 0.0f, textures.woodPlankAlbedo, textures.woodPlankNormalRough, 0.90f)
        drawTexturedSubMesh(kit.stone, stoneRgb, stoneRgb, rimRgb, 0.0f, textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.92f)
        val lights = kit.lights ?: return
        GLES20.glUniform1i(shader.uMode, 8)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, windowGlowRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, windowGlowRgb, 0)
        GLES20.glUniform1f(shader.uAlpha, 1f)
        drawWithModel(lights)
    }

    private fun drawCourtyardWall(
        kit: CourtyardWallKit,
        x: Float, y: Float, z: Float,
        wallRgb: FloatArray, rimRgb: FloatArray
    ) {
        preparePropTransform(x, y, z, 0f, 1f)
        val stoneRgb = floatArrayOf(0.40f, 0.37f, 0.33f)
        val woodRgb = floatArrayOf(0.36f, 0.26f, 0.18f)
        drawTexturedSubMesh(kit.plaster, wallRgb, wallRgb, rimRgb, 0.0f, textures.plasterWallAlbedo, textures.plasterWallNormalRough, 0.95f)
        drawTexturedSubMesh(kit.stoneCaps, stoneRgb, stoneRgb, rimRgb, 0.0f, textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.92f)
        drawTexturedSubMesh(kit.woodGate, woodRgb, woodRgb, rimRgb, 0.0f, textures.woodPlankAlbedo, textures.woodPlankNormalRough, 0.90f)
    }

    private fun drawUtilityPole(
        kit: UtilityPoleKit,
        x: Float, y: Float, z: Float,
        rimRgb: FloatArray
    ) {
        preparePropTransform(x, y, z, 0f, 1f)
        val woodRgb = floatArrayOf(0.34f, 0.26f, 0.19f)
        val wireRgb = floatArrayOf(0.10f, 0.11f, 0.12f)
        drawTexturedSubMesh(kit.pole, woodRgb, floatArrayOf(0.38f, 0.40f, 0.42f), rimRgb, 0.05f, textures.woodPlankAlbedo, textures.woodPlankNormalRough, 0.90f)
        drawTexturedSubMesh(kit.cables, wireRgb, wireRgb, rimRgb, 0.1f, textures.paintedMetalAlbedo, textures.paintedMetalNormalRough, 0.72f)
    }

    private fun drawDetailedVehicle(
        kit: DetailedVehicleKit,
        x: Float, y: Float, z: Float, rotY: Float, scale: Float,
        paintRgb: FloatArray, rimRgb: FloatArray,
        headlightRgb: FloatArray, taillightRgb: FloatArray
    ) {
        preparePropTransform(x, y, z, rotY, scale)
        drawTexturedSubMesh(kit.paintBody, paintRgb, paintRgb, rimRgb, 0.28f, textures.paintedMetalAlbedo, textures.paintedMetalNormalRough, 0.44f)
        drawTexturedSubMesh(kit.trimAndTires, floatArrayOf(0.14f, 0.15f, 0.16f), floatArrayOf(0.28f, 0.30f, 0.33f), rimRgb, 0.18f, textures.paintedMetalAlbedo, textures.paintedMetalNormalRough, 0.76f)
        val lights = kit.lights ?: return
        GLES20.glUniform1i(shader.uMode, 8)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, headlightRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, taillightRgb, 0)
        GLES20.glUniform1f(shader.uAlpha, 1f)
        drawWithModel(lights)
    }

    private fun renderShadows() {
        // Keep subtle environmental contact shadows for trees & obstacles only — never under the runner.
        GLES20.glUniform1i(shader.uMode, 3)
        val shadowAlpha = (0.48f + smoothDifficulty * 0.12f).coerceIn(0.32f, 0.62f)
        GLES20.glUniform1f(shader.uAlpha, shadowAlpha)

        for (tree in engine.trees) {
            if (!tree.active || tree.z > 82f) continue
            if (!tree.isDecorativeBorder) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, toWorldX(tree.x), 0.02f, tree.z)
                val sx = when (tree.obstacleType) {
                    ObstacleType.LOW_LOG, ObstacleType.HIGH_BRANCH -> 2.1f
                    ObstacleType.FULL_TRUNK -> 1.35f * (tree.trunkRadius / 0.45f).coerceIn(0.8f, 1.4f)
                }
                Matrix.scaleM(modelMatrix, 0, sx, 1f, 1.25f)
                drawWithModel(unitQuad)
            } else {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, toWorldX(tree.x) + 0.4f, 0.02f, tree.z - 0.2f)
                val s = 2.2f * tree.widthScale
                Matrix.scaleM(modelMatrix, 0, s, 1f, s * 1.25f)
                drawWithModel(unitQuad)
            }
        }
    }

    private fun renderObstacles(theme: GameTheme, effectiveWetness: Float, quality: GraphicsQuality) {
        val trunkRgb = hexToRgb(theme.trunkColor)
        val foliageRgb = hexToRgb(theme.foliagePrimaryColor)
        val foliageSecRgb = hexToRgb(theme.foliageSecondaryColor)
        val rimRgb = hexToRgb(theme.accentGlowColor)
        val maxDist = quality.drawDistance
        val maxBorderCount = quality.outerForestCount
        var borderDrawn = 0

        // 1. Playable lane obstacles: FULL_TRUNK (bollards or trees), LOW_LOG (jump!), HIGH_BRANCH (slide!)
        val beaconPrimary = if (theme.sceneryKit == SceneryKit.NEON_CITY) rimRgb else beaconDefaultRgb

        for (tree in engine.trees) {
            if (!tree.active || tree.isDecorativeBorder || tree.z > maxDist) continue
            when (tree.obstacleType) {
                ObstacleType.LOW_LOG -> {
                    drawTexturedProp(
                        roadMeshes.lowLogObstacle,
                        toWorldX(tree.x), 0f, tree.z, 0f, 1.0f,
                        mossLogRgb, mossCapRgb, rimRgb, 0.02f,
                        textures.barkAlbedo, textures.barkNormalRough, 0.90f
                    )
                }
                ObstacleType.HIGH_BRANCH -> {
                    drawLitTexturedProp(
                        roadMeshes.highBranchArch,
                        toWorldX(tree.x), 0f, tree.z, 0f, 1.0f,
                        mossLogRgb, mossCapRgb, rimRgb,
                        branchGlowPrimary, branchGlowSecondary, 0.04f,
                        textures.barkAlbedo, textures.barkNormalRough, 0.88f
                    )
                }
                ObstacleType.FULL_TRUNK -> {
                    if (theme.useRoadObstacles) {
                        val scale = (tree.trunkRadius / 0.46f).coerceIn(0.88f, 1.24f)
                        drawLitTexturedProp(
                            roadMeshes.roadBarrier,
                            toWorldX(tree.x), 0f, tree.z, 0f, scale,
                            barrierBodyRgb, barrierTrimRgb, rimRgb,
                            beaconPrimary, beaconTopRgb, 0.08f,
                            textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.90f
                        )
                    }
                }
            }
        }

        // 2. Botanical roadside & playable jungle trees — exact canopy-radius clearance so foliage NEVER overlaps cars/houses!
        val drawDecorativeTrees = theme.sceneryKit != SceneryKit.UNDERGROUND_TUNNEL && theme.sceneryKit != SceneryKit.NEON_CITY
        if (!drawDecorativeTrees && theme.useRoadObstacles) return

        val obstacleOuterX = when (theme.sceneryKit) {
            SceneryKit.VILLAGE_LIFE -> 14.8f
            SceneryKit.CITY_URBAN -> 14.0f
            SceneryKit.INDUSTRIAL_ZONE -> 9.6f
            else -> TreeGenerator.VEHICLE_OUTER_EDGE_X
        }

        GLES20.glUniform1i(shader.uMode, 0)
        bindPbrTextures(textures.barkAlbedo, textures.barkNormalRough)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, trunkRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, hexToRgb(theme.groundSecondaryColor), 0)
        GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)
        GLES20.glUniform1f(shader.uMetallic, 0.0f)
        GLES20.glUniform1f(shader.uRoughnessScale, 1.0f)
        GLES20.glUniform1f(shader.uWetness, effectiveWetness * 0.4f)
        GLES20.glUniform1f(shader.uAlpha, 1f)

        for (tree in engine.trees) {
            if (!tree.active || tree.z > maxDist) continue
            if (!tree.isDecorativeBorder && (theme.useRoadObstacles || tree.obstacleType != ObstacleType.FULL_TRUNK)) continue
            if (tree.isDecorativeBorder && (!drawDecorativeTrees || borderDrawn >= maxBorderCount)) continue
            if (tree.isDecorativeBorder) borderDrawn++
            val renderX = if (tree.isDecorativeBorder) {
                val safeMin = TreeGenerator.minBorderTrunkX(tree.variant, tree.widthScale, obstacleOuterX)
                if (abs(tree.x) < safeMin) {
                    if (tree.x < 0f) -safeMin else safeMin
                } else tree.x
            } else tree.x
            setTreeTransform(renderX, tree.z, tree.rotationDeg, tree.swayPhase, tree.widthScale, tree.heightScale)
            drawWithModel(botanicalForVariant(tree.variant).barkMesh)
        }

        GLES20.glUniform1i(shader.uMode, 7)
        bindPbrTextures(textures.foliageAlbedo, textures.foliageNormalRough)
        GLES20.glUniform1f(shader.uRoughnessScale, 0.55f)
        GLES20.glUniform1f(shader.uWetness, effectiveWetness * 0.6f)
        borderDrawn = 0

        for (tree in engine.trees) {
            if (!tree.active || tree.z > maxDist) continue
            if (!tree.isDecorativeBorder && (theme.useRoadObstacles || tree.obstacleType != ObstacleType.FULL_TRUNK)) continue
            if (tree.isDecorativeBorder && (!drawDecorativeTrees || borderDrawn >= maxBorderCount)) continue
            if (tree.isDecorativeBorder) borderDrawn++
            val renderX = if (tree.isDecorativeBorder) {
                val safeMin = TreeGenerator.minBorderTrunkX(tree.variant, tree.widthScale, obstacleOuterX)
                if (abs(tree.x) < safeMin) {
                    if (tree.x < 0f) -safeMin else safeMin
                } else tree.x
            } else tree.x
            val baseFol = if (tree.variant == TreeVariant.GNARLED_OAK || tree.variant == TreeVariant.TWIN_TRUNK) foliageSecRgb else foliageRgb
            // Organic per-tree foliage hue/brightness variation (zero allocation)
            val vHue = 0.84f + 0.30f * (sin(tree.swayPhase * 3.7f) * 0.5f + 0.5f)
            val vCool = 0.90f + 0.18f * (cos(tree.swayPhase * 2.3f) * 0.5f + 0.5f)
            leafVarScratch[0] = (baseFol[0] * vHue * 0.96f).coerceIn(0.05f, 0.95f)
            leafVarScratch[1] = (baseFol[1] * vHue * 1.04f).coerceIn(0.08f, 0.96f)
            leafVarScratch[2] = (baseFol[2] * vCool).coerceIn(0.05f, 0.92f)
            GLES20.glUniform3fv(shader.uSecondaryColor, 1, leafVarScratch, 0)
            setTreeTransform(renderX, tree.z, tree.rotationDeg, tree.swayPhase, tree.widthScale, tree.heightScale)
            drawWithModel(botanicalForVariant(tree.variant).canopyMesh)
        }
    }

    private fun renderCoins(theme: GameTheme) {
        // Real metallic gold PBR coin with beveled rim, recessed inner emblem & GGX specular reflection
        GLES20.glUniform1i(shader.uMode, 0)
        bindPbrTextures(textures.coinAlbedo, textures.coinNormalRough)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, coinGoldPrimary, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, coinGoldSecondary, 0)
        GLES20.glUniform3fv(shader.uRimColor, 1, coinRimGold, 0)
        GLES20.glUniform1f(shader.uMetallic, 0.94f)
        GLES20.glUniform1f(shader.uRoughnessScale, 0.24f)
        GLES20.glUniform1f(shader.uWetness, 0.0f)
        GLES20.glUniform1f(shader.uAlpha, 1f)

        for (coin in engine.coins) {
            if (!coin.active || coin.collected || coin.z > 88f || coin.z < -2f) continue
            val bob = sin(animTime * 4.4f + coin.spinPhase) * 0.07f
            val spinDeg = (animTime * 165f + coin.spinPhase * 57f) % 360f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, toWorldX(coin.x), coin.y + bob, coin.z)
            Matrix.rotateM(modelMatrix, 0, spinDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, 9f, 1f, 0f, 0f)
            drawWithModel(roadMeshes.coinDisc)
        }
        GLES20.glUniform1f(shader.uMetallic, 0.04f)
        GLES20.glUniform1f(shader.uRoughnessScale, 1.0f)
    }

    private fun setTreeTransform(
        logicalX: Float,
        z: Float,
        rotationDeg: Float,
        swayPhase: Float,
        widthScale: Float,
        heightScale: Float
    ) {
        val sway = sin(animTime * 1.45f + swayPhase) * 1.0f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, toWorldX(logicalX), 0f, z)
        Matrix.rotateM(modelMatrix, 0, rotationDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, sway, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, widthScale, heightScale, widthScale)
    }

    private fun botanicalForVariant(variant: TreeVariant): BotanicalTreeGpu = when (variant) {
        TreeVariant.PINE_CONIFER -> pineBotanical
        TreeVariant.GNARLED_OAK -> oakBotanical
        TreeVariant.TALL_CYPRESS -> cypressBotanical
        TreeVariant.TWIN_TRUNK -> twinBotanical
        TreeVariant.ANCIENT_DEADWOOD -> deadwoodBotanical
    }

    private fun renderYoungHoodedRunner(
        snap: PlayerRenderSnapshot,
        cosmetic: CharacterCosmetic,
        isFrozen: Boolean = false
    ) {
        GLES20.glUniform1i(shader.uMode, 5)
        GLES20.glUniform1f(shader.uAlpha, 1f)
        GLES20.glUniform1f(shader.uMetallic, 0.04f)
        GLES20.glUniform1f(shader.uRoughnessScale, 0.90f)

        val hoodieRgb = hexToRgb(cosmetic.cloakHex)
        val packRgb = hexToRgb(cosmetic.scarfHex)
        val rimRgb = hexToRgb(cosmetic.lanternHex)

        val pose: RunnerPoseAngles
        if (isFrozen && smoothFallbackPose != null) {
            pose = smoothFallbackPose!!
        } else {
            val rawPose = YoungRunnerKinematics.solve(
                runCycle = snap.runCycle,
                isDying = snap.isDying,
                deathProgress = snap.deathProgress,
                isJumping = snap.isJumping,
                isSliding = snap.isSliding,
                slideProgress = snap.slideProgress,
                forwardSpeed = snap.forwardSpeed,
                lateralVelocity = snap.lateralVelocity,
                landingProgress = snap.landingProgress,
                isIdle = snap.isIdle
            )
            val prevFallback = smoothFallbackPose
            val poseBlendAlpha = (1f - exp(-15f * lastFrameDt)).coerceIn(0f, 1f)
            pose = if (prevFallback == null || snap.isDying) {
                rawPose
            } else {
                YoungRunnerKinematics.blend(prevFallback, rawPose, poseBlendAlpha)
            }
            smoothFallbackPose = pose

            val turnLerp = (1f - exp(-12f * lastFrameDt)).coerceIn(0f, 1f)
            smoothTurnBank += (pose.torsoBankDeg.coerceIn(-12f, 12f) - smoothTurnBank) * turnLerp
            smoothTurnYaw += (pose.torsoYawDeg.coerceIn(-10f, 10f) - smoothTurnYaw) * turnLerp
        }

        // Select the genuine CC0 rigged GLB character matching the equipped cosmetic
        val glbChar = characterModels[cosmetic.modelAssetFile] ?: riggedWandererGlb
        if (glbChar != null) {
            if (!isFrozen) {
                val targetRate = when {
                    snap.isIdle -> 1.0f
                    snap.isSliding -> 1.15f
                    snap.forwardSpeed >= 10.5f -> (snap.forwardSpeed / 14.5f).coerceIn(0.95f, 1.52f)
                    else -> (snap.forwardSpeed / 9.2f).coerceIn(0.90f, 1.35f)
                }
                smoothStrideRate += (targetRate - smoothStrideRate) * (1f - exp(-8f * lastFrameDt)).coerceIn(0f, 1f)
                locomotionClock += lastFrameDt * smoothStrideRate
                if (snap.isDying) deathAnimClock += lastFrameDt else deathAnimClock = 0f
                if (snap.isJumping) jumpAnimClock += lastFrameDt else jumpAnimClock = 0f
                if (snap.landingProgress > 0.02f) landAnimClock += lastFrameDt else landAnimClock = 0f
            }

            val role: String
            val clipTime: Float
            val clipLoop: Boolean
            val crossfade: Float
            val isGroundedClip: Boolean
            val headStabilize: Float
            when {
                snap.isDying -> {
                    role = "death"
                    clipTime = deathAnimClock
                    clipLoop = false
                    crossfade = 0.14f
                    isGroundedClip = false
                    headStabilize = 0.0f
                }
                snap.isIdle -> {
                    role = "idle"
                    clipTime = locomotionClock
                    clipLoop = true
                    crossfade = 0.22f
                    isGroundedClip = true
                    headStabilize = 0.22f
                }
                snap.isSliding -> {
                    role = "slide"
                    clipTime = locomotionClock
                    clipLoop = true
                    crossfade = 0.14f
                    isGroundedClip = true
                    headStabilize = 0.28f
                }
                snap.isJumping -> {
                    if (jumpAnimClock < 0.24f) {
                        role = "jump_start"
                        clipTime = 0.26f + jumpAnimClock * 1.45f
                        clipLoop = false
                    } else {
                        role = "jump_loop"
                        clipTime = jumpAnimClock - 0.24f
                        clipLoop = true
                    }
                    crossfade = 0.11f
                    isGroundedClip = false
                    headStabilize = 0.30f
                }
                snap.landingProgress > 0.02f -> {
                    role = "jump_land"
                    clipTime = landAnimClock * 1.8f
                    clipLoop = false
                    crossfade = 0.09f
                    isGroundedClip = true
                    headStabilize = 0.35f
                }
                snap.forwardSpeed >= 10.5f -> {
                    role = "sprint"
                    clipTime = locomotionClock
                    clipLoop = true
                    crossfade = 0.18f
                    isGroundedClip = true
                    headStabilize = 0.38f
                }
                else -> {
                    role = "jog"
                    clipTime = locomotionClock
                    clipLoop = true
                    crossfade = 0.18f
                    isGroundedClip = true
                    headStabilize = 0.34f
                }
            }

            if (!isFrozen) {
                val clipName = glbChar.resolveClip(role)
                glbChar.updatePose(
                    clipName = clipName,
                    clipTimeSec = clipTime,
                    loop = clipLoop,
                    dt = lastFrameDt,
                    crossfadeSec = crossfade,
                    isGroundedClip = isGroundedClip,
                    headStabilize = headStabilize
                )
            }

            val charScale = glbChar.normalizedScaleForHeight(cosmetic.targetHeightMeters)
            Matrix.setIdentityM(runnerBaseMatrix, 0)
            val groundedY = snap.y + glbChar.groundedOffsetY * charScale
            Matrix.translateM(runnerBaseMatrix, 0, toWorldX(snap.x), groundedY, 0f)
            Matrix.rotateM(runnerBaseMatrix, 0, smoothTurnYaw * 0.75f, 0f, 1f, 0f)
            Matrix.rotateM(runnerBaseMatrix, 0, smoothTurnBank * 0.65f, 0f, 0f, 1f)
            Matrix.scaleM(runnerBaseMatrix, 0, charScale, charScale, charScale)

            val tintWeight = if (cosmetic == CharacterCosmetic.FOREST_EXPLORER) 0.0f else 0.16f
            glbBodyTintScratch[0] = 1f + (hoodieRgb[0] - 1f) * tintWeight
            glbBodyTintScratch[1] = 1f + (hoodieRgb[1] - 1f) * tintWeight
            glbBodyTintScratch[2] = 1f + (hoodieRgb[2] - 1f) * tintWeight

            GLES20.glUniform1i(shader.uMode, 9)
            GLES20.glUniform1f(shader.uAlpha, 1f)
            GLES20.glUniform3fv(shader.uSecondaryColor, 1, packRgb, 0)
            GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)
            System.arraycopy(runnerBaseMatrix, 0, modelMatrix, 0, 16)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(shader.uMVPMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, modelMatrix, 0)
            glbChar.draw(shader, glbBodyTintScratch)

            drawCharacterAttachments(
                glbChar = glbChar,
                cosmetic = cosmetic,
                hoodieRgb = hoodieRgb,
                packRgb = packRgb,
                rimRgb = rimRgb,
                packBobY = pose.packBobY,
                packLagPitchDeg = pose.packLagPitchDeg,
                packSwayDeg = pose.packSwayDeg - smoothTurnBank * 0.10f,
                runCycle = snap.runCycle
            )
            return
        }

        renderProceduralFallbackRunner(snap, cosmetic, hoodieRgb, packRgb, rimRgb)
    }

    private fun drawCharacterAttachments(
        glbChar: LoadedRiggedGltf,
        cosmetic: CharacterCosmetic,
        hoodieRgb: FloatArray,
        packRgb: FloatArray,
        rimRgb: FloatArray,
        packBobY: Float,
        packLagPitchDeg: Float,
        packSwayDeg: Float,
        runCycle: Float
    ) {
        GLES20.glUniform1i(shader.uMode, 5)
        GLES20.glUniform1f(shader.uAlpha, 1f)
        GLES20.glUniform1f(shader.uMetallic, 0.04f)
        GLES20.glUniform1f(shader.uRoughnessScale, 0.94f)
        bindPbrTextures(textures.fabricAlbedo, textures.fabricNormalRough)

        // Draped hood cowl attached to Head bone for original Young Hooded Runner & Forest Guardian
        if (cosmetic.hasHoodAttachment && glbChar.getHeadWorldMatrix(boneWorldMatrix)) {
            Matrix.multiplyMM(runnerUpperMatrix, 0, runnerBaseMatrix, 0, boneWorldMatrix, 0)
            hoodColorScratch[0] = hoodieRgb[0]
            hoodColorScratch[1] = hoodieRgb[1]
            hoodColorScratch[2] = hoodieRgb[2]
            GLES20.glUniform3fv(shader.uPrimaryColor, 1, hoodColorScratch, 0)
            GLES20.glUniform3fv(shader.uSecondaryColor, 1, jacketTrimRgb, 0)
            GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)
            System.arraycopy(runnerUpperMatrix, 0, modelMatrix, 0, 16)
            val headScale = if (glbChar.assetName == "explorer_male.glb") 1.04f else 1.08f
            Matrix.translateM(modelMatrix, 0, 0f, -0.02f, -0.01f)
            Matrix.scaleM(modelMatrix, 0, headScale, headScale, headScale)
            drawWithModel(runnerMeshes.hoodCap)
        }

        if (glbChar.getUpperSpineWorldMatrix(boneWorldMatrix)) {
            Matrix.multiplyMM(runnerUpperMatrix, 0, runnerBaseMatrix, 0, boneWorldMatrix, 0)
            GLES20.glUniform3fv(shader.uPrimaryColor, 1, packRgb, 0)
            GLES20.glUniform3fv(shader.uSecondaryColor, 1, jacketTrimRgb, 0)
            GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)

            if (cosmetic.hasScarfAttachment) {
                GLES20.glUniform3fv(shader.uRimColor, 1, packRgb, 0)
                System.arraycopy(runnerUpperMatrix, 0, modelMatrix, 0, 16)
                Matrix.translateM(modelMatrix, 0, 0f, -0.23f, -0.04f)
                val flutter = 4.0f + weatherMode.windStrength * 7.5f
                Matrix.rotateM(modelMatrix, 0, sin(animTime * (11f + weatherMode.windStrength * 4f) + runCycle) * flutter, 1f, 0f, 0f)
                Matrix.rotateM(modelMatrix, 0, -smoothTurnBank * 0.5f, 0f, 0f, 1f)
                drawWithModel(runnerMeshes.scarf)
                GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)
            }
            if (cosmetic.hasShoulderCrest) {
                GLES20.glUniform1f(shader.uMetallic, 0.45f)
                System.arraycopy(runnerUpperMatrix, 0, modelMatrix, 0, 16)
                Matrix.translateM(modelMatrix, 0, 0f, -0.24f, 0.01f)
                Matrix.scaleM(modelMatrix, 0, 1.18f, 1.0f, 1.0f)
                drawWithModel(runnerMeshes.crest)
                GLES20.glUniform1f(shader.uMetallic, 0.04f)
            }
        }
    }

    private fun renderProceduralFallbackRunner(
        snap: PlayerRenderSnapshot,
        cosmetic: CharacterCosmetic,
        hoodieRgb: FloatArray,
        packRgb: FloatArray,
        rimRgb: FloatArray
    ) {
        if (!loggedGlbFallback) {
            loggedGlbFallback = true
            Log.e(
                "ForestGLRenderer",
                "Emergency fallback to procedural runner because GLB models are unavailable: ${glbAssetError ?: "unknown error"}"
            )
        }
        val pose = smoothFallbackPose ?: YoungRunnerKinematics.solve(snap.runCycle, snap.isDying, snap.deathProgress)
        Matrix.setIdentityM(runnerBaseMatrix, 0)
        Matrix.translateM(runnerBaseMatrix, 0, toWorldX(snap.x), pose.hipY + snap.y, 0f)
        Matrix.rotateM(runnerBaseMatrix, 0, smoothTurnBank, 0f, 0f, 1f)

        bindPbrTextures(textures.fabricAlbedo, textures.fabricNormalRough)
        System.arraycopy(runnerBaseMatrix, 0, runnerUpperMatrix, 0, 16)
        Matrix.rotateM(runnerUpperMatrix, 0, pose.torsoLeanDeg, 1f, 0f, 0f)
        Matrix.rotateM(runnerUpperMatrix, 0, pose.torsoTwistDeg, 0f, 1f, 0f)

        GLES20.glUniform3fv(shader.uPrimaryColor, 1, hoodieRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, jacketTrimRgb, 0)
        GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)
        System.arraycopy(runnerUpperMatrix, 0, modelMatrix, 0, 16)
        drawWithModel(runnerMeshes.torso)

        System.arraycopy(runnerUpperMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0f, 0.47f, 0.01f)
        Matrix.rotateM(modelMatrix, 0, pose.headYawCompDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, pose.headPitchCompDeg, 1f, 0f, 0f)
        drawWithModel(runnerMeshes.hoodHead)

        if (cosmetic.hasScarfAttachment) {
            GLES20.glUniform3fv(shader.uRimColor, 1, packRgb, 0)
            System.arraycopy(runnerUpperMatrix, 0, modelMatrix, 0, 16)
            val flutter = (4.0f + weatherMode.windStrength * 7.5f)
            Matrix.rotateM(modelMatrix, 0, sin(animTime * (11f + weatherMode.windStrength * 4f) + snap.runCycle) * flutter, 1f, 0f, 0f)
            drawWithModel(runnerMeshes.scarf)
            GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)
        }
        if (cosmetic.hasShoulderCrest) {
            GLES20.glUniform1f(shader.uMetallic, 0.45f)
            System.arraycopy(runnerUpperMatrix, 0, modelMatrix, 0, 16)
            drawWithModel(runnerMeshes.crest)
            GLES20.glUniform1f(shader.uMetallic, 0.04f)
        }

        GLES20.glUniform1f(shader.uRoughnessScale, 0.90f)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, hoodieRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, jacketTrimRgb, 0)
        drawArm(runnerUpperMatrix, -0.205f, pose.rightShoulderDeg, pose.rightElbowDeg)
        drawArm(runnerUpperMatrix, 0.205f, pose.leftShoulderDeg, pose.leftElbowDeg)

        GLES20.glUniform3fv(shader.uPrimaryColor, 1, trouserRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, shoeSoleRgb, 0)
        drawLeg(runnerBaseMatrix, -0.098f, pose.rightHipDeg, pose.rightKneeDeg)
        drawLeg(runnerBaseMatrix, 0.098f, pose.leftHipDeg, pose.leftKneeDeg)
    }

    private fun drawJointOval(parentMatrix: FloatArray, ox: Float, oy: Float, oz: Float, rx: Float, ry: Float, rz: Float) {
        System.arraycopy(parentMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, ox, oy, oz)
        Matrix.scaleM(modelMatrix, 0, rx, ry, rz)
        drawWithModel(runnerMeshes.jointSphere)
    }

    private fun drawArm(upperMatrix: FloatArray, xOffset: Float, shoulderDeg: Float, elbowDeg: Float) {
        // Human-shaped oval shoulder joint bridging torso & upper arm seamlessly
        drawJointOval(upperMatrix, xOffset, 0.39f, 0f, 0.072f, 0.070f, 0.068f)

        System.arraycopy(upperMatrix, 0, armShoulderMatrix, 0, 16)
        Matrix.translateM(armShoulderMatrix, 0, xOffset, 0.39f, 0f)
        Matrix.rotateM(armShoulderMatrix, 0, shoulderDeg, 1f, 0f, 0f)
        System.arraycopy(armShoulderMatrix, 0, modelMatrix, 0, 16)
        drawWithModel(runnerMeshes.upperArm)

        // Human-shaped oval elbow joint preventing seam cracks at sharp arm bends
        drawJointOval(armShoulderMatrix, 0f, -0.19f, 0f, 0.056f, 0.058f, 0.056f)

        Matrix.translateM(armShoulderMatrix, 0, 0f, -0.19f, 0f)
        Matrix.rotateM(armShoulderMatrix, 0, elbowDeg, 1f, 0f, 0f)
        System.arraycopy(armShoulderMatrix, 0, modelMatrix, 0, 16)
        drawWithModel(runnerMeshes.forearmHand)

        // Smooth oval wrist joint anchoring hoodie cuff naturally into hand
        drawJointOval(armShoulderMatrix, 0f, -0.205f, 0.002f, 0.032f, 0.030f, 0.028f)
    }

    private fun drawLeg(baseMatrix: FloatArray, xOffset: Float, hipDeg: Float, kneeDeg: Float) {
        // Human-shaped oval hip joint connecting pelvis & thigh seamlessly
        drawJointOval(baseMatrix, xOffset, 0.0f, 0f, 0.082f, 0.080f, 0.080f)

        System.arraycopy(baseMatrix, 0, legHipMatrix, 0, 16)
        Matrix.translateM(legHipMatrix, 0, xOffset, 0.0f, 0f)
        Matrix.rotateM(legHipMatrix, 0, hipDeg, 1f, 0f, 0f)
        System.arraycopy(legHipMatrix, 0, modelMatrix, 0, 16)
        drawWithModel(runnerMeshes.thigh)

        // Human-shaped oval knee joint eliminating gaps on deep strides/slides/jumps
        drawJointOval(legHipMatrix, 0f, -YoungRunnerKinematics.THIGH_LEN, 0f, 0.055f, 0.058f, 0.058f)

        Matrix.translateM(legHipMatrix, 0, 0f, -YoungRunnerKinematics.THIGH_LEN, 0f)
        Matrix.rotateM(legHipMatrix, 0, kneeDeg, 1f, 0f, 0f)
        System.arraycopy(legHipMatrix, 0, modelMatrix, 0, 16)
        drawWithModel(runnerMeshes.shinShoe)

        // Smooth oval ankle joint connecting trouser cuff seamlessly into running shoe
        drawJointOval(legHipMatrix, 0f, -YoungRunnerKinematics.SHIN_LEN + 0.025f, 0.006f, 0.038f, 0.036f, 0.042f)
    }

    private fun renderRunnerEffects(
        snap: PlayerRenderSnapshot,
        cosmetic: CharacterCosmetic,
        effect: RunnerEffect
    ) {
        if (snap.isDying) {
            trailInitialized = false
            return
        }
        // Cosmetic trails and aura effects are intentionally disabled for clean, readable gameplay.
        val showEffect = false
        if (!showEffect) {
            trailInitialized = false
            return
        }

        val worldX = toWorldX(snap.x)
        val anchorY = if (snap.isSliding) 0.20f else (snap.y + 0.34f)
        val startZ = -0.24f
        val moveSpeed = if (snap.isIdle) 4.2f else snap.forwardSpeed.coerceAtLeast(6.5f)
        val dt = lastFrameDt.coerceIn(0f, 0.05f)

        // Reset history on first activation or sudden teleport/restart so no streak snaps across lanes
        if (!trailInitialized || abs(worldX - trailHistX[0]) > 2.4f) {
            for (i in 0 until trailSampleCount) {
                trailHistX[i] = worldX
                trailHistY[i] = anchorY
                trailHistZ[i] = startZ - i * 0.32f
            }
            trailSampleTimer = 0f
            trailInitialized = true
        } else {
            val dz = moveSpeed * dt
            for (i in 1 until trailSampleCount) {
                trailHistZ[i] -= dz
            }
            trailHistX[0] = worldX
            trailHistY[0] = anchorY
            trailHistZ[0] = startZ

            trailSampleTimer += dt
            if (trailSampleTimer >= 0.028f) {
                trailSampleTimer = 0f
                for (i in trailSampleCount - 1 downTo 1) {
                    trailHistX[i] = trailHistX[i - 1]
                    trailHistY[i] = trailHistY[i - 1]
                    trailHistZ[i] = trailHistZ[i - 1]
                }
            }
        }

        val primaryRgb = if (effect != RunnerEffect.NONE) hexToRgb(effect.primaryHex) else hexToRgb(cosmetic.lanternHex)
        val secondaryRgb = if (effect != RunnerEffect.NONE) hexToRgb(effect.secondaryHex) else hexToRgb(cosmetic.scarfHex)
        val ribbonWidth = when (effect) {
            RunnerEffect.SHADOW_TRAIL -> 0.62f
            RunnerEffect.CYBER_SPARKS -> 0.34f
            RunnerEffect.GUARDIAN_AURA -> 0.56f
            RunnerEffect.EMERALD_FIREFLIES -> 0.44f
            RunnerEffect.NONE -> 0.38f
        }
        val baseAlpha = when (effect) {
            RunnerEffect.SHADOW_TRAIL -> 0.28f
            RunnerEffect.CYBER_SPARKS -> 0.36f
            RunnerEffect.GUARDIAN_AURA -> 0.34f
            RunnerEffect.EMERALD_FIREFLIES -> 0.30f
            RunnerEffect.NONE -> 0.24f
        }

        // Additive blend gives a smooth luminous glow without harsh overlapping seams
        GLES20.glBlendFuncSeparate(
            GLES20.GL_SRC_ALPHA,
            GLES20.GL_ONE,
            GLES20.GL_ONE,
            GLES20.GL_ONE_MINUS_SRC_ALPHA
        )
        GLES20.glUniform1i(shader.uMode, 4)

        // 1. Subtle tapered glowing ribbon trailing behind the runner (follows jumps, slides & lane shifts)
        for (i in 1 until trailSampleCount) {
            val t = i.toFloat() / (trailSampleCount - 1).toFloat()
            val fade = (1f - t) * (1f - t)
            if (fade <= 0.02f) continue

            val x0 = trailHistX[i - 1]
            val y0 = trailHistY[i - 1]
            val z0 = trailHistZ[i - 1]
            val x1 = trailHistX[i]
            val y1 = trailHistY[i]
            val z1 = trailHistZ[i]

            val midX = (x0 + x1) * 0.5f
            val midY = (y0 + y1) * 0.5f
            val midZ = (z0 + z1) * 0.5f
            val dx = x0 - x1
            val dz = z0 - z1
            val segLen = kotlin.math.sqrt(dx * dx + dz * dz).coerceIn(0.32f, 1.35f) * 1.48f
            val yawDeg = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
            val taper = 1f - t * 0.62f

            // Outer soft glow ribbon in secondary color
            GLES20.glUniform3fv(shader.uPrimaryColor, 1, secondaryRgb, 0)
            GLES20.glUniform1f(shader.uAlpha, baseAlpha * 0.52f * fade)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, midX, midY, midZ)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, ribbonWidth * taper * 1.45f, 1f, segLen)
            drawWithModel(unitQuad)

            // Slim core ribbon in primary color
            GLES20.glUniform3fv(shader.uPrimaryColor, 1, primaryRgb, 0)
            GLES20.glUniform1f(shader.uAlpha, baseAlpha * fade)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, midX, midY + 0.01f, midZ)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, ribbonWidth * taper * 0.72f, 1f, segLen)
            drawWithModel(unitQuad)

            // Gentle ground-level glow wash beneath the trail so it grounds naturally on the road
            if (i <= 6) {
                GLES20.glUniform1f(shader.uAlpha, baseAlpha * 0.36f * fade)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, midX, 0.036f, midZ)
                Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, ribbonWidth * taper * 1.15f, 1f, segLen * 1.05f)
                drawWithModel(unitQuad)
            }
        }

        // 2. Occasional sleek ground-level speed streaks (active only during running/moving)
        if (!snap.isIdle) {
            val streakRate = (0.48f + (moveSpeed / 36f)).coerceIn(0.60f, 1.25f)
            val streakCount = if (effect == RunnerEffect.CYBER_SPARKS) 4 else 3
            for (s in 0 until streakCount) {
                val cycle = (animTime * streakRate + trailStreakSeeds[s]) % 1f
                if (cycle > 0.44f) continue
                val u = cycle / 0.44f
                val smoothAlpha = sin(u * Math.PI.toFloat())
                val streakX = worldX + trailStreakOffsets[s] - snap.lateralVelocity * 0.018f
                val streakZ = -0.55f - u * 4.8f
                val streakLen = trailStreakLengths[s] * (0.85f + 0.25f * smoothAlpha)
                val rgb = if (s % 2 == 0) primaryRgb else secondaryRgb

                GLES20.glUniform3fv(shader.uPrimaryColor, 1, rgb, 0)
                GLES20.glUniform1f(shader.uAlpha, 0.26f * smoothAlpha)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, streakX, 0.044f, streakZ)
                Matrix.scaleM(modelMatrix, 0, 0.075f, 1f, streakLen)
                drawWithModel(unitQuad)
            }
        }

        // Restore standard alpha blending for coin bursts and weather particles
        GLES20.glBlendFuncSeparate(
            GLES20.GL_SRC_ALPHA,
            GLES20.GL_ONE_MINUS_SRC_ALPHA,
            GLES20.GL_ONE,
            GLES20.GL_ONE_MINUS_SRC_ALPHA
        )
    }

    private fun renderCoinBursts() {
        GLES20.glUniform1i(shader.uMode, 4)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, coinRimGold, 0)
        for (b in engine.coinBursts) {
            if (!b.active) continue
            val life = (1f - b.age / b.maxAge).coerceIn(0f, 1f)
            GLES20.glUniform1f(shader.uAlpha, life * 0.88f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, toWorldX(b.x), b.y, b.z)
            val s = b.size * (0.65f + (1f - life) * 0.75f)
            Matrix.scaleM(modelMatrix, 0, s, s, 1f)
            drawWithModel(verticalQuad)
        }
    }

    private fun renderParticles(theme: GameTheme, weather: WeatherMode, nightFactor: Float) {
        GLES20.glUniform1i(shader.uMode, 4)
        when (weather) {
            WeatherMode.RAIN -> {
                val brightness = 0.72f - nightFactor * 0.18f
                GLES20.glUniform3f(shader.uPrimaryColor, brightness * 0.86f, brightness * 0.96f, brightness * 1.12f)
                for (p in engine.particles) {
                    if (!p.active) continue
                    GLES20.glUniform1f(shader.uAlpha, (p.alpha * 0.56f).coerceAtMost(0.48f))
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
                    Matrix.rotateM(modelMatrix, 0, -10f, 0f, 0f, 1f)
                    Matrix.scaleM(modelMatrix, 0, 0.028f, 0.84f, 1f)
                    drawWithModel(verticalQuad)
                }
            }
            WeatherMode.SNOW -> {
                // Crisp, moderate cool winter snowflakes — NEVER whitewashing the scene!
                val lum = 0.76f - nightFactor * 0.16f
                GLES20.glUniform3f(shader.uPrimaryColor, lum * 0.90f, lum * 0.95f, lum * 1.04f)
                for (p in engine.particles) {
                    if (!p.active) continue
                    GLES20.glUniform1f(shader.uAlpha, (p.alpha * 0.58f).coerceAtMost(0.52f))
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
                    val s = (p.size * 1.15f).coerceIn(0.065f, 0.145f)
                    Matrix.scaleM(modelMatrix, 0, s, s, 1f)
                    drawWithModel(verticalQuad)
                }
            }
            WeatherMode.WIND -> {
                GLES20.glUniform3f(shader.uPrimaryColor, 0.34f, 0.66f, 0.32f)
                for (p in engine.particles) {
                    if (!p.active) continue
                    GLES20.glUniform1f(shader.uAlpha, (p.alpha * 0.72f).coerceAtMost(0.62f))
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
                    Matrix.rotateM(modelMatrix, 0, p.phase * 110f, 0f, 0f, 1f)
                    Matrix.scaleM(modelMatrix, 0, 0.24f, 0.085f, 1f)
                    drawWithModel(verticalQuad)
                }
            }
            WeatherMode.SUNNY -> {
                // Keep bedtime Night mode calm and serene without bright floating square dust motes
                if (nightFactor >= 0.50f) return
                GLES20.glUniform3fv(shader.uPrimaryColor, 1, hexToRgb(theme.particleColor), 0)
                val alphaScale = (0.20f + smoothDifficulty * 0.05f) * (1f - nightFactor)
                for (p in engine.particles) {
                    if (!p.active) continue
                    GLES20.glUniform1f(shader.uAlpha, (p.alpha * alphaScale).coerceAtMost(0.20f))
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
                    Matrix.rotateM(modelMatrix, 0, p.phase * 40f, 0f, 0f, 1f)
                    val s = p.size * 0.52f
                    Matrix.scaleM(modelMatrix, 0, s, s, 1f)
                    drawWithModel(verticalQuad)
                }
            }
        }
    }

    private fun drawWithModel(mesh: GpuMesh) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, modelMatrix, 0)
        mesh.draw(shader)
    }

    private fun hexToRgb(colorHex: Long): FloatArray {
        val cached = rgbCache[colorHex]
        if (cached != null) return cached
        val c = colorHex.toInt()
        val arr = floatArrayOf(
            Color.red(c) / 255f,
            Color.green(c) / 255f,
            Color.blue(c) / 255f
        )
        rgbCache[colorHex] = arr
        return arr
    }
}
