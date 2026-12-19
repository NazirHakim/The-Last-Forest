package com.example.game.renderer

import android.content.Context
import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.engine.GameEngine
import com.example.game.model.CharacterCosmetic
import com.example.game.model.GameTheme
import com.example.game.model.GraphicsQuality
import com.example.game.model.PlayerRenderSnapshot
import com.example.game.model.ObstacleType
import com.example.game.model.RoadSegment
import com.example.game.model.RunnerEffect
import com.example.game.model.SceneryKit
import com.example.game.model.TreeVariant
import com.example.game.model.WeatherMode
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
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.AUTO
    @Volatile var isGameplayActive: Boolean = false
    @Volatile var onFrameTick: (() -> Unit)? = null
    @Volatile var diagnosticMessage: String? = null
        private set
    @Volatile var renderedFrames: Long = 0L
        private set

    fun reportSurfaceDiagnostic(message: String) {
        if (diagnosticMessage == null) {
            diagnosticMessage = message
        }
    }

    private val shader = ShaderProgram()
    private lateinit var textures: PbrTextureSet
    private var isRendererReady = false

    private lateinit var screenSkyQuad: GpuMesh
    private lateinit var unitQuad: GpuMesh
    private lateinit var verticalQuad: GpuMesh
    private lateinit var horizonRidge: GpuMesh
    private lateinit var roadMeshes: RoadSceneryMeshes
    private lateinit var runnerMeshes: YoungRunnerMeshes

    private lateinit var pineBotanical: BotanicalTreeGpu
    private lateinit var oakBotanical: BotanicalTreeGpu
    private lateinit var cypressBotanical: BotanicalTreeGpu
    private lateinit var twinBotanical: BotanicalTreeGpu
    private lateinit var deadwoodBotanical: BotanicalTreeGpu

    // Optional studio-authored .glb models loaded from assets/models/ if bundled later
    private var riggedWandererGlb: LoadedRiggedGltf? = null

    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var viewportAspect = 16f / 9f
    private var lastFrameNanos = 0L
    private var animTime = 0f
    private var autoQualityScale = 0.85f
    private var slowFrameStreak = 0

    // Smoothed third-person chase camera state behind the small hooded runner
    private var smoothCamX = 0f
    private var smoothCamY = 1.98f
    private var smoothDifficulty = 0f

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

        roadMeshes = RoadSceneryFactory.buildAll().apply { uploadToGpu() }
        runnerMeshes = YoungRunnerMeshFactory.buildAll().apply { uploadToGpu() }

        pineBotanical = MeshFactory.buildPineBotanicalTree().apply { uploadToGpu() }
        oakBotanical = MeshFactory.buildOakBotanicalTree().apply { uploadToGpu() }
        cypressBotanical = MeshFactory.buildCypressBotanicalTree().apply { uploadToGpu() }
        twinBotanical = MeshFactory.buildTwinTrunkBotanicalTree().apply { uploadToGpu() }
        deadwoodBotanical = MeshFactory.buildDeadwoodBotanicalTree().apply { uploadToGpu() }

        riggedWandererGlb = GltfAssetLoader.tryLoadRiggedCharacter(appContext, "forest_wanderer.glb", textures)

        isRendererReady = shader.programId != 0
        lastFrameNanos = System.nanoTime()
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
        animTime += rawDt

        if (graphicsQuality == GraphicsQuality.AUTO) {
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
            engine.particleDensity = graphicsQuality.particleScale
        }

        onFrameTick?.invoke()
        if (isGameplayActive) {
            engine.stepGameplay(rawDt)
        } else {
            engine.stepAmbient(rawDt)
        }

        val snap = engine.snapshot()
        val theme = activeTheme
        val weather = weatherMode
        val cosmetic = activeCosmetic
        val effect = activeEffect
        val effectiveWetness = maxOf(theme.wetRoadFactor, weather.wetnessBoost)
        val effectiveSnow = if (theme.sceneryKit == SceneryKit.SNOW_ALPINE) {
            maxOf(weather.snowAmount, 0.55f)
        } else {
            weather.snowAmount
        }

        val targetDiff = if (isGameplayActive) snap.difficultyLevel else 0.18f
        smoothDifficulty += (targetDiff - smoothDifficulty) * (1f - exp(-2.2f * rawDt))

        val baseFog = hexToRgb(theme.fogColor)
        val fogDarkScale = (1.0f - smoothDifficulty * 0.16f) * (1.0f - weather.skyDarken * 0.55f)
        val fogRgb = when (weather) {
            WeatherMode.SNOW -> floatArrayOf(
                (baseFog[0] * 0.65f + 0.30f).coerceAtMost(0.86f),
                (baseFog[1] * 0.68f + 0.30f).coerceAtMost(0.88f),
                (baseFog[2] * 0.72f + 0.32f).coerceAtMost(0.92f)
            )
            WeatherMode.RAIN -> floatArrayOf(
                baseFog[0] * fogDarkScale * 0.90f,
                baseFog[1] * fogDarkScale * 0.94f,
                (baseFog[2] * fogDarkScale * 1.06f).coerceAtMost(0.90f)
            )
            else -> floatArrayOf(
                baseFog[0] * fogDarkScale,
                baseFog[1] * fogDarkScale,
                baseFog[2] * (1.0f - smoothDifficulty * 0.08f)
            )
        }
        GLES20.glClearColor(fogRgb[0], fogRgb[1], fogRgb[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (!isRendererReady) return

        val camLerp = 1f - exp(-11.0f * rawDt)
        val targetCamX = toWorldX(snap.x) * 0.62f
        smoothCamX += (targetCamX - smoothCamX) * camLerp

        val speedRatio = ((snap.forwardSpeed - 12.8f) / 15.7f).coerceIn(0f, 1f)
        val speedShakeX = if (isGameplayActive && !snap.isDying) sin(animTime * 27f) * speedRatio * 0.015f else 0f
        val speedShakeY = if (isGameplayActive && !snap.isDying) cos(animTime * 34f) * speedRatio * 0.012f else 0f
        val impactShake = if (snap.isDying) sin(animTime * 58f) * (1f - snap.deathProgress) * 0.22f else 0f

        val slideCamOffset = if (snap.isSliding) -0.18f else 0f
        val targetCamY = 1.98f + snap.y * 0.42f + slideCamOffset + abs(sin(snap.runCycle)) * 0.016f
        smoothCamY += (targetCamY - smoothCamY) * camLerp

        val camX = smoothCamX + speedShakeX + impactShake
        val camY = smoothCamY + speedShakeY
        val camZ = -4.22f

        Matrix.setLookAtM(
            viewMatrix, 0,
            camX, camY, camZ,
            smoothCamX * 0.72f, 0.96f + snap.y * 0.28f, 22f,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val sunRaw = hexToRgb(theme.celestialColor)
        val sunColor = floatArrayOf(
            (sunRaw[0] * weather.sunBoost).coerceIn(0.15f, 1f),
            (sunRaw[1] * weather.sunBoost).coerceIn(0.15f, 1f),
            (sunRaw[2] * weather.sunBoost).coerceIn(0.15f, 1f)
        )

        shader.use()
        bindPbrTextures(textures.whiteDefault, textures.flatNormalDefault)
        GLES20.glUniform3fv(shader.uLightDir, 1, theme.lightDirection, 0)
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

        // 1. Panoramic sky dome & distant horizon ridge
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        renderSkyAndHorizon(theme, weather)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(true)

        // 2. World-locked seamless road segments (±95m embankments — ZERO blue side gaps!)
        renderWorldLockedRoadAndScenery(theme, effectiveWetness)

        // 3. Soft contact shadows for runner, obstacles, and coins
        if (graphicsQuality != GraphicsQuality.LOW) {
            GLES20.glDepthMask(false)
            renderShadows(snap, cosmetic, effect)
            GLES20.glDepthMask(true)
        }

        // 4. Playable obstacles (FULL_TRUNK/bollards, LOW_LOG, HIGH_BRANCH) + botanical trees & ferns
        renderObstacles(theme, effectiveWetness)

        // 5. Spinning golden collectible coins
        renderCoins(theme)

        // 6. Jointed Young Hooded Runner (seamless oval joints, contoured torso-locked backpack, jump/slide poses)
        renderYoungHoodedRunner(snap, cosmetic)

        // 7. Runner effects & real Weather particles (Rain streaks, Snow flakes, Wind leaves, Sunny dust)
        GLES20.glDepthMask(false)
        renderRunnerEffects(snap, cosmetic, effect)
        renderParticles(theme, weather)
        GLES20.glDepthMask(true)

        if (renderedFrames == 0L) {
            val err = GLES20.glGetError()
            if (err != GLES20.GL_NO_ERROR) {
                reportSurfaceDiagnostic("GL draw error 0x${err.toString(16)}")
            }
        }
        renderedFrames++
    }

    private fun bindPbrTextures(albedoTexId: Int, normalRoughTexId: Int) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, albedoTexId)
        GLES20.glUniform1i(shader.uAlbedoMap, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, normalRoughTexId)
        GLES20.glUniform1i(shader.uNormalRoughMap, 1)
    }

    private fun renderSkyAndHorizon(theme: GameTheme, weather: WeatherMode) {
        val skyBot = hexToRgb(theme.skyBottomColor)
        val skyTop = hexToRgb(theme.skyTopColor)
        val darken = 1.0f - weather.skyDarken
        val botAdj = when (weather) {
            WeatherMode.SNOW -> floatArrayOf(skyBot[0] * 0.72f + 0.25f, skyBot[1] * 0.75f + 0.25f, skyBot[2] * 0.80f + 0.22f)
            else -> floatArrayOf(skyBot[0] * darken, skyBot[1] * darken, skyBot[2] * darken)
        }
        val topAdj = when (weather) {
            WeatherMode.SNOW -> floatArrayOf(skyTop[0] * 0.72f + 0.20f, skyTop[1] * 0.74f + 0.22f, skyTop[2] * 0.78f + 0.24f)
            else -> floatArrayOf(skyTop[0] * darken, skyTop[1] * darken, skyTop[2] * darken)
        }
        GLES20.glUniform1i(shader.uMode, 6)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, botAdj, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, topAdj, 0)
        val orbNdcX = when (theme.sceneryKit) {
            SceneryKit.DARK_HIGHWAY, SceneryKit.SNOW_ALPINE -> 0.24f
            SceneryKit.NEON_CITY, SceneryKit.UNDERGROUND_TUNNEL -> 0.50f
            else -> 0.74f
        }
        GLES20.glUniform2f(shader.uCelestialPos, orbNdcX, 0.77f)
        GLES20.glUniform3fv(shader.uCelestialColor, 1, hexToRgb(theme.celestialColor), 0)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.setIdentityM(mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, modelMatrix, 0)
        screenSkyQuad.draw(shader)

        GLES20.glUniform1i(shader.uMode, 2)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, hexToRgb(theme.groundSecondaryColor), 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, hexToRgb(theme.fogColor), 0)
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
    private fun renderWorldLockedRoadAndScenery(theme: GameTheme, effectiveWetness: Float) {
        val roadRgb = hexToRgb(theme.pathColor)
        val curbRgb = when (theme.sceneryKit) {
            SceneryKit.VILLAGE_LIFE, SceneryKit.ANCIENT_STONE -> floatArrayOf(0.36f, 0.33f, 0.29f)
            SceneryKit.DESERT_CANYON -> floatArrayOf(0.46f, 0.38f, 0.28f)
            SceneryKit.SNOW_ALPINE -> floatArrayOf(0.44f, 0.48f, 0.52f)
            else -> floatArrayOf(0.32f, 0.33f, 0.35f)
        }
        val shoulderRgb = hexToRgb(theme.groundPrimaryColor)
        val shoulderSecRgb = hexToRgb(theme.groundSecondaryColor)
        val rimRgb = hexToRgb(theme.accentGlowColor)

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
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0f, 0f, seg.z)
            drawWithModel(roadMeshes.curbsAndShoulders)
        }

        // Pass C: Lush tropical green ferns lining outer shoulders (outside ±5.5m)
        if (theme.sceneryKit != SceneryKit.UNDERGROUND_TUNNEL) {
            GLES20.glUniform1i(shader.uMode, 7)
            bindPbrTextures(textures.fernAlbedo, textures.foliageNormalRough)
            GLES20.glUniform3fv(shader.uSecondaryColor, 1, hexToRgb(theme.foliageSecondaryColor), 0)
            GLES20.glUniform1f(shader.uRoughnessScale, 0.56f)
            GLES20.glUniform1f(shader.uWetness, effectiveWetness * 0.5f)
            for (seg in engine.roadSegments) {
                if (seg.z > 120f) continue
                val sideA = if (seg.seedIndex % 2 == 0) -1f else 1f
                preparePropTransform(sideA * 8.4f, 0f, seg.z + 4.5f, (seg.seedIndex * 53) % 360f, 1.25f)
                drawWithModel(roadMeshes.fernPatch)
                preparePropTransform(-sideA * 8.8f, 0f, seg.z + 13.5f, (seg.seedIndex * 97) % 360f, 1.15f)
                drawWithModel(roadMeshes.fernPatch)
            }
        }

        // Pass D: 3D Roadside Architecture, Guardrails, Vehicles & Streetlights anchored to seg.z
        GLES20.glUniform1f(shader.uWetness, effectiveWetness * 0.3f)
        for (seg in engine.roadSegments) {
            if (seg.z > 132f) continue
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

    private fun renderShadows(
        snap: PlayerRenderSnapshot,
        cosmetic: CharacterCosmetic,
        effect: RunnerEffect
    ) {
        GLES20.glUniform1i(shader.uMode, 3)
        val shadowAlpha = (0.56f + smoothDifficulty * 0.14f) * (1.0f - snap.y * 0.25f).coerceIn(0.28f, 1f)
        GLES20.glUniform1f(shader.uAlpha, shadowAlpha)

        val worldPlayerX = toWorldX(snap.x)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, worldPlayerX, 0.02f, 0f)
        val sScale = (1f - snap.y * 0.18f).coerceIn(0.55f, 1f)
        Matrix.scaleM(modelMatrix, 0, 0.90f * sScale, 1f, (if (snap.isSliding) 1.55f else 1.15f) * sScale)
        drawWithModel(unitQuad)

        if (cosmetic.hasGuardianHalo || effect == RunnerEffect.GUARDIAN_AURA) {
            GLES20.glUniform1i(shader.uMode, 4)
            val auraRgb = if (effect == RunnerEffect.NONE) hexToRgb(cosmetic.lanternHex) else hexToRgb(effect.primaryHex)
            GLES20.glUniform3fv(shader.uPrimaryColor, 1, auraRgb, 0)
            GLES20.glUniform1f(shader.uAlpha, 0.34f + 0.10f * sin(animTime * 4f))
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, worldPlayerX, 0.04f, 0f)
            Matrix.rotateM(modelMatrix, 0, 90f, 1f, 0f, 0f)
            val pulse = 1.45f + 0.14f * sin(animTime * 3.5f)
            Matrix.scaleM(modelMatrix, 0, pulse, pulse, 1f)
            drawWithModel(verticalQuad)
            GLES20.glUniform1i(shader.uMode, 3)
            GLES20.glUniform1f(shader.uAlpha, shadowAlpha)
        }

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

    private fun renderObstacles(theme: GameTheme, effectiveWetness: Float) {
        val trunkRgb = hexToRgb(theme.trunkColor)
        val foliageRgb = hexToRgb(theme.foliagePrimaryColor)
        val foliageSecRgb = hexToRgb(theme.foliageSecondaryColor)
        val rimRgb = hexToRgb(theme.accentGlowColor)

        // 1. Playable lane obstacles: FULL_TRUNK (bollards or trees), LOW_LOG (jump!), HIGH_BRANCH (slide!)
        val beaconPrimary = if (theme.sceneryKit == SceneryKit.NEON_CITY) rimRgb else floatArrayOf(0.92f, 0.56f, 0.16f)
        val beaconTop = floatArrayOf(0.92f, 0.28f, 0.18f)
        val mossLogRgb = floatArrayOf(0.38f, 0.28f, 0.18f)
        val mossCapRgb = floatArrayOf(0.24f, 0.44f, 0.22f)

        for (tree in engine.trees) {
            if (!tree.active || tree.isDecorativeBorder) continue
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
                        floatArrayOf(0.98f, 0.80f, 0.24f), floatArrayOf(0.98f, 0.52f, 0.18f), 0.04f,
                        textures.barkAlbedo, textures.barkNormalRough, 0.88f
                    )
                }
                ObstacleType.FULL_TRUNK -> {
                    if (theme.useRoadObstacles) {
                        val scale = (tree.trunkRadius / 0.46f).coerceIn(0.88f, 1.24f)
                        drawLitTexturedProp(
                            roadMeshes.roadBarrier,
                            toWorldX(tree.x), 0f, tree.z, 0f, scale,
                            floatArrayOf(0.36f, 0.35f, 0.33f), floatArrayOf(0.24f, 0.23f, 0.22f), rimRgb,
                            beaconPrimary, beaconTop, 0.08f,
                            textures.stoneCurbAlbedo, textures.stoneCurbNormalRough, 0.90f
                        )
                    }
                }
            }
        }

        // 2. Botanical roadside & playable jungle trees (strictly >= 9.4m away from road so NEVER overlapping parked cars!)
        val drawDecorativeTrees = theme.sceneryKit != SceneryKit.UNDERGROUND_TUNNEL && theme.sceneryKit != SceneryKit.NEON_CITY
        if (!drawDecorativeTrees && theme.useRoadObstacles) return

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
            if (!tree.active) continue
            if (!tree.isDecorativeBorder && (theme.useRoadObstacles || tree.obstacleType != ObstacleType.FULL_TRUNK)) continue
            if (tree.isDecorativeBorder && !drawDecorativeTrees) continue
            val renderX = if (tree.isDecorativeBorder && abs(tree.x) < 9.4f) {
                if (tree.x < 0f) -9.8f else 9.8f
            } else tree.x
            setTreeTransform(renderX, tree.z, tree.rotationDeg, tree.swayPhase, tree.widthScale, tree.heightScale)
            drawWithModel(botanicalForVariant(tree.variant).barkMesh)
        }

        GLES20.glUniform1i(shader.uMode, 7)
        bindPbrTextures(textures.foliageAlbedo, textures.foliageNormalRough)
        GLES20.glUniform1f(shader.uRoughnessScale, 0.55f)
        GLES20.glUniform1f(shader.uWetness, effectiveWetness * 0.6f)

        for (tree in engine.trees) {
            if (!tree.active) continue
            if (!tree.isDecorativeBorder && (theme.useRoadObstacles || tree.obstacleType != ObstacleType.FULL_TRUNK)) continue
            if (tree.isDecorativeBorder && !drawDecorativeTrees) continue
            val renderX = if (tree.isDecorativeBorder && abs(tree.x) < 9.4f) {
                if (tree.x < 0f) -9.8f else 9.8f
            } else tree.x
            // Keep a coherent natural-green canopy tint across species; texture + lighting provide variation.
            val foliageCol = foliageRgb
            GLES20.glUniform3fv(shader.uSecondaryColor, 1, foliageCol, 0)
            setTreeTransform(renderX, tree.z, tree.rotationDeg, tree.swayPhase, tree.widthScale, tree.heightScale)
            drawWithModel(botanicalForVariant(tree.variant).canopyMesh)
        }
    }

    private fun renderCoins(theme: GameTheme) {
        GLES20.glUniform1i(shader.uMode, 8)
        GLES20.glUniform3f(shader.uPrimaryColor, 1.0f, 0.80f, 0.16f)
        GLES20.glUniform3f(shader.uSecondaryColor, 1.0f, 0.94f, 0.45f)
        GLES20.glUniform1f(shader.uAlpha, 1f)

        for (coin in engine.coins) {
            if (!coin.active || coin.collected || coin.z > 88f || coin.z < -2f) continue
            val bob = sin(animTime * 4.8f + coin.spinPhase) * 0.08f
            val spinDeg = (animTime * 190f + coin.spinPhase * 57f) % 360f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, toWorldX(coin.x), coin.y + bob, coin.z)
            Matrix.rotateM(modelMatrix, 0, spinDeg, 0f, 1f, 0f)
            drawWithModel(roadMeshes.coinDisc)
        }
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
        cosmetic: CharacterCosmetic
    ) {
        GLES20.glUniform1i(shader.uMode, 5)
        GLES20.glUniform1f(shader.uAlpha, 1f)
        GLES20.glUniform1f(shader.uMetallic, 0.04f)
        GLES20.glUniform1f(shader.uRoughnessScale, 0.90f)

        val hoodieRgb = hexToRgb(cosmetic.cloakHex)
        val packRgb = hexToRgb(cosmetic.scarfHex)
        val rimRgb = hexToRgb(cosmetic.lanternHex)
        val trouserRgb = floatArrayOf(0.14f, 0.15f, 0.17f)
        val handSkinRgb = floatArrayOf(0.58f, 0.46f, 0.38f)
        val shoeSoleRgb = floatArrayOf(0.46f, 0.44f, 0.42f)

        val pose = YoungRunnerKinematics.solve(
            runCycle = snap.runCycle,
            isDying = snap.isDying,
            deathProgress = snap.deathProgress,
            isJumping = snap.isJumping,
            isSliding = snap.isSliding,
            slideProgress = snap.slideProgress
        )
        val leanZ = (snap.lateralVelocity * 1.4f).coerceIn(-14f, 14f)

        val baseMatrix = FloatArray(16)
        Matrix.setIdentityM(baseMatrix, 0)
        Matrix.translateM(baseMatrix, 0, toWorldX(snap.x), pose.hipY + snap.y, 0f)
        Matrix.rotateM(baseMatrix, 0, leanZ, 0f, 0f, 1f)

        // Optional external rigged GLB if bundled later
        val glbChar = riggedWandererGlb
        if (glbChar != null) {
            GLES20.glUniform3fv(shader.uPrimaryColor, 1, hoodieRgb, 0)
            GLES20.glUniform3fv(shader.uSecondaryColor, 1, packRgb, 0)
            GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)
            System.arraycopy(baseMatrix, 0, modelMatrix, 0, 16)
            Matrix.translateM(modelMatrix, 0, 0f, -YoungRunnerKinematics.BASE_HIP_Y, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(shader.uMVPMatrix, 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, modelMatrix, 0)
            glbChar.updateAndDraw(shader, snap.runCycle * 0.14f, floatArrayOf(1f, 1f, 1f))
            return
        }

        bindPbrTextures(textures.fabricAlbedo, textures.fabricNormalRough)

        val upperMatrix = FloatArray(16)
        System.arraycopy(baseMatrix, 0, upperMatrix, 0, 16)
        Matrix.rotateM(upperMatrix, 0, pose.torsoLeanDeg, 1f, 0f, 0f)
        Matrix.rotateM(upperMatrix, 0, pose.torsoTwistDeg, 0f, 1f, 0f)

        // 1. Hoodie Torso
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, hoodieRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, packRgb, 0)
        GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)
        System.arraycopy(upperMatrix, 0, modelMatrix, 0, 16)
        drawWithModel(runnerMeshes.torso)

        // 2. Oversized draped hood (back facing camera)
        System.arraycopy(upperMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0f, 0.47f, 0.01f)
        Matrix.rotateM(modelMatrix, 0, -pose.torsoTwistDeg * 0.55f, 0f, 1f, 0f)
        drawWithModel(runnerMeshes.hoodHead)

        // 3. Contoured canvas backpack tightly anchored inside upperMatrix (consistent across all 5 characters!)
        GLES20.glUniform1f(shader.uRoughnessScale, 0.96f)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, packRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, hoodieRgb, 0)
        System.arraycopy(upperMatrix, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0f, 0.25f + pose.packBobY, -0.125f)
        Matrix.rotateM(modelMatrix, 0, pose.packSwayDeg, 0f, 0f, 1f)
        drawWithModel(runnerMeshes.backpack)

        if (cosmetic.hasScarfAttachment) {
            GLES20.glUniform3fv(shader.uRimColor, 1, packRgb, 0)
            System.arraycopy(upperMatrix, 0, modelMatrix, 0, 16)
            val flutter = (4.5f + weatherMode.windStrength * 8.5f)
            Matrix.rotateM(modelMatrix, 0, sin(animTime * (11f + weatherMode.windStrength * 4f) + snap.runCycle) * flutter, 1f, 0f, 0f)
            drawWithModel(runnerMeshes.scarf)
            GLES20.glUniform3fv(shader.uRimColor, 1, rimRgb, 0)
        }
        if (cosmetic.hasShoulderCrest) {
            GLES20.glUniform1f(shader.uMetallic, 0.35f)
            System.arraycopy(upperMatrix, 0, modelMatrix, 0, 16)
            drawWithModel(runnerMeshes.crest)
            GLES20.glUniform1f(shader.uMetallic, 0.04f)
        }

        // 4. Articulated arms with smooth OVAL shoulder & elbow joints (ZERO gaps!)
        GLES20.glUniform1f(shader.uRoughnessScale, 0.92f)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, hoodieRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, handSkinRgb, 0)
        drawArm(upperMatrix, -0.210f, pose.rightShoulderDeg, pose.rightElbowDeg)
        drawArm(upperMatrix, 0.210f, pose.leftShoulderDeg, pose.leftElbowDeg)

        // 5. Articulated legs with smooth OVAL hip & knee joints (ZERO gaps!)
        GLES20.glUniform3fv(shader.uPrimaryColor, 1, trouserRgb, 0)
        GLES20.glUniform3fv(shader.uSecondaryColor, 1, shoeSoleRgb, 0)
        drawLeg(baseMatrix, -0.100f, pose.rightHipDeg, pose.rightKneeDeg)
        drawLeg(baseMatrix, 0.100f, pose.leftHipDeg, pose.leftKneeDeg)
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

        val shoulder = FloatArray(16)
        System.arraycopy(upperMatrix, 0, shoulder, 0, 16)
        Matrix.translateM(shoulder, 0, xOffset, 0.39f, 0f)
        Matrix.rotateM(shoulder, 0, shoulderDeg, 1f, 0f, 0f)
        System.arraycopy(shoulder, 0, modelMatrix, 0, 16)
        drawWithModel(runnerMeshes.upperArm)

        // Human-shaped oval elbow joint preventing seam cracks at sharp arm bends
        drawJointOval(shoulder, 0f, -0.19f, 0f, 0.056f, 0.058f, 0.056f)

        System.arraycopy(shoulder, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0f, -0.19f, 0f)
        Matrix.rotateM(modelMatrix, 0, elbowDeg, 1f, 0f, 0f)
        drawWithModel(runnerMeshes.forearmHand)
    }

    private fun drawLeg(baseMatrix: FloatArray, xOffset: Float, hipDeg: Float, kneeDeg: Float) {
        // Human-shaped oval hip joint connecting pelvis & thigh seamlessly
        drawJointOval(baseMatrix, xOffset, 0.0f, 0f, 0.082f, 0.080f, 0.080f)

        val hip = FloatArray(16)
        System.arraycopy(baseMatrix, 0, hip, 0, 16)
        Matrix.translateM(hip, 0, xOffset, 0.0f, 0f)
        Matrix.rotateM(hip, 0, hipDeg, 1f, 0f, 0f)
        System.arraycopy(hip, 0, modelMatrix, 0, 16)
        drawWithModel(runnerMeshes.thigh)

        // Human-shaped oval knee joint eliminating gaps on deep strides/slides/jumps
        drawJointOval(hip, 0f, -YoungRunnerKinematics.THIGH_LEN, 0f, 0.055f, 0.058f, 0.058f)

        System.arraycopy(hip, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, 0f, -YoungRunnerKinematics.THIGH_LEN, 0f)
        Matrix.rotateM(modelMatrix, 0, kneeDeg, 1f, 0f, 0f)
        drawWithModel(runnerMeshes.shinShoe)
    }

    private fun renderRunnerEffects(
        snap: PlayerRenderSnapshot,
        cosmetic: CharacterCosmetic,
        effect: RunnerEffect
    ) {
        if (snap.isDying) return
        val showEffect = effect != RunnerEffect.NONE || cosmetic.level >= 5
        if (!showEffect) return

        val primaryRgb = if (effect != RunnerEffect.NONE) hexToRgb(effect.primaryHex) else hexToRgb(cosmetic.lanternHex)
        val secondaryRgb = if (effect != RunnerEffect.NONE) hexToRgb(effect.secondaryHex) else hexToRgb(cosmetic.scarfHex)
        val worldX = toWorldX(snap.x)

        GLES20.glUniform1i(shader.uMode, 4)
        val moteCount = when (effect) {
            RunnerEffect.NONE -> 4
            RunnerEffect.EMERALD_FIREFLIES -> 6
            RunnerEffect.SHADOW_TRAIL -> 7
            RunnerEffect.CYBER_SPARKS -> 8
            RunnerEffect.GUARDIAN_AURA -> 9
        }
        for (i in 0 until moteCount) {
            val phase = animTime * 5.2f + i * 0.9f
            val trailZ = -0.35f - (i * 0.34f)
            val trailX = worldX + sin(phase) * (0.24f + 0.05f * i) - (snap.lateralVelocity * 0.02f * i)
            val trailY = when (effect) {
                RunnerEffect.SHADOW_TRAIL -> 0.14f + abs(sin(phase * 1.4f)) * 0.22f
                RunnerEffect.CYBER_SPARKS -> 0.20f + ((i % 3) * 0.20f) + sin(phase * 2f) * 0.10f
                else -> 0.30f + (i % 4) * 0.22f + cos(phase) * 0.16f
            }
            val rgb = if (i % 2 == 0) primaryRgb else secondaryRgb
            GLES20.glUniform3fv(shader.uPrimaryColor, 1, rgb, 0)
            GLES20.glUniform1f(shader.uAlpha, (0.70f - i * 0.06f).coerceAtLeast(0.14f))
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, trailX, trailY, trailZ)
            val sz = (0.30f - i * 0.022f).coerceAtLeast(0.10f)
            Matrix.scaleM(modelMatrix, 0, sz, sz, 1f)
            drawWithModel(verticalQuad)
        }
    }

    private fun renderParticles(theme: GameTheme, weather: WeatherMode) {
        GLES20.glUniform1i(shader.uMode, 4)
        when (weather) {
            WeatherMode.RAIN -> {
                GLES20.glUniform3f(shader.uPrimaryColor, 0.72f, 0.84f, 0.96f)
                for (p in engine.particles) {
                    if (!p.active) continue
                    GLES20.glUniform1f(shader.uAlpha, (p.alpha * 0.62f).coerceAtMost(0.55f))
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
                    Matrix.rotateM(modelMatrix, 0, -10f, 0f, 0f, 1f)
                    Matrix.scaleM(modelMatrix, 0, 0.032f, 0.82f, 1f)
                    drawWithModel(verticalQuad)
                }
            }
            WeatherMode.SNOW -> {
                GLES20.glUniform3f(shader.uPrimaryColor, 0.96f, 0.98f, 1.0f)
                for (p in engine.particles) {
                    if (!p.active) continue
                    GLES20.glUniform1f(shader.uAlpha, (p.alpha * 0.82f).coerceAtMost(0.75f))
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
                    val s = (p.size * 1.6f).coerceIn(0.10f, 0.24f)
                    Matrix.scaleM(modelMatrix, 0, s, s, 1f)
                    drawWithModel(verticalQuad)
                }
            }
            WeatherMode.WIND -> {
                GLES20.glUniform3f(shader.uPrimaryColor, 0.36f, 0.70f, 0.34f)
                for (p in engine.particles) {
                    if (!p.active) continue
                    GLES20.glUniform1f(shader.uAlpha, (p.alpha * 0.76f).coerceAtMost(0.68f))
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
                    Matrix.rotateM(modelMatrix, 0, p.phase * 110f, 0f, 0f, 1f)
                    Matrix.scaleM(modelMatrix, 0, 0.26f, 0.09f, 1f)
                    drawWithModel(verticalQuad)
                }
            }
            WeatherMode.SUNNY -> {
                GLES20.glUniform3fv(shader.uPrimaryColor, 1, hexToRgb(theme.particleColor), 0)
                val alphaScale = 0.26f + smoothDifficulty * 0.08f
                for (p in engine.particles) {
                    if (!p.active) continue
                    GLES20.glUniform1f(shader.uAlpha, (p.alpha * alphaScale).coerceAtMost(0.28f))
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
                    Matrix.rotateM(modelMatrix, 0, p.phase * 40f, 0f, 0f, 1f)
                    val s = p.size * 0.65f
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
        val c = colorHex.toInt()
        return floatArrayOf(
            Color.red(c) / 255f,
            Color.green(c) / 255f,
            Color.blue(c) / 255f
        )
    }
}
