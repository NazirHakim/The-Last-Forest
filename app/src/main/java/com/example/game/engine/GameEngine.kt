package com.example.game.engine

import com.example.game.model.CharacterCosmetic
import com.example.game.model.CoinBurstParticle
import com.example.game.model.CoinItem
import com.example.game.model.ControlMode
import com.example.game.model.DifficultyStage
import com.example.game.model.ForestParticle
import com.example.game.model.PlayerRenderSnapshot
import com.example.game.model.RoadSegment
import com.example.game.model.TreeObstacle
import com.example.game.model.WeatherMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

interface GameEngineListener {
    fun onTreePassed(newScore: Int)
    fun onFootstep()
    fun onPlayerCollided(finalScore: Int, survivalMs: Long)
    fun onDeathAnimationFinished(finalScore: Int, survivalMs: Long)
    fun onCoinCollected(newCoinCount: Int) {}
    fun onSpeedTierChanged(newStage: DifficultyStage) {}
}

/**
 * Core game simulation loop: coordinates 3-lane runner physics (jump, slide, dodge),
 * world-locked continuous road segments, pooled obstacles & coins, weather-reactive particles,
 * Speed 1..6 pacing, collision detection, scoring, and death transition.
 */
class GameEngine(
    private val treeGenerator: TreeGenerator = TreeGenerator(),
    private val playerController: PlayerController = PlayerController(),
    private val random: Random = Random.Default
) {
    companion object {
        const val DEATH_ANIMATION_DURATION = 0.85f
        const val ROAD_SEGMENT_LENGTH = 20f
        const val ROAD_SEGMENT_COUNT = 8
        const val ROAD_RECYCLE_Z = -24f
        private const val PASS_SCORE_Z = -0.60f
        private const val PARTICLE_POOL_SIZE = 160
        private const val COIN_BURST_POOL_SIZE = 24
    }

    val trees: List<TreeObstacle> get() = treeGenerator.pool
    val coins: List<CoinItem> get() = treeGenerator.coinPool
    val particles: List<ForestParticle> = List(PARTICLE_POOL_SIZE) { ForestParticle() }
    val coinBursts: List<CoinBurstParticle> = List(COIN_BURST_POOL_SIZE) { CoinBurstParticle() }
    private var nextCoinBurstIdx = 0
    val roadSegments: List<RoadSegment> = List(ROAD_SEGMENT_COUNT) { idx ->
        RoadSegment(z = -20f + idx * ROAD_SEGMENT_LENGTH, seedIndex = idx)
    }
    private var nextRoadSeedIndex = ROAD_SEGMENT_COUNT

    @Volatile var leftPressed: Boolean = false
    @Volatile var rightPressed: Boolean = false
    @Volatile var gyroTilt: Float = 0f
    @Volatile var controlMode: ControlMode = ControlMode.BUTTONS
    @Volatile var weatherMode: WeatherMode = WeatherMode.SUNNY
    @Volatile var particleDensity: Float = 0.85f
    var activeCosmetic: CharacterCosmetic
        get() = playerController.activeCosmetic
        set(value) {
            playerController.activeCosmetic = value
        }

    var score: Int = 0
        private set
    var coinsCollected: Int = 0
        private set
    var elapsedSeconds: Float = 0f
        private set
    var isRunning: Boolean = false
        private set
    var isDying: Boolean = false
        private set
    var deathTimer: Float = 0f
        private set
    var groundScrollZ: Float = 0f
        private set

    val distanceMeters: Int
        get() = groundScrollZ.toInt().coerceAtLeast(0)

    private var lastFootstepHalfCycle = 0
    private var lastSpeedStage: DifficultyStage = DifficultyStage.STAGE_1_ENTRANCE
    private var listener: GameEngineListener? = null

    fun setListener(engineListener: GameEngineListener?) {
        listener = engineListener
    }

    fun stepLaneLeft() {
        if (isRunning && !isDying) playerController.stepLaneLeft()
    }

    fun stepLaneRight() {
        if (isRunning && !isDying) playerController.stepLaneRight()
    }

    fun triggerJump(): Boolean {
        return if (isRunning && !isDying) playerController.triggerJump() else false
    }

    fun triggerSlide(): Boolean {
        return if (isRunning && !isDying) playerController.triggerSlide() else false
    }

    private fun resetRoadSegments() {
        for (i in roadSegments.indices) {
            roadSegments[i].z = -20f + i * ROAD_SEGMENT_LENGTH
            roadSegments[i].seedIndex = i
        }
        nextRoadSeedIndex = ROAD_SEGMENT_COUNT
    }

    private fun advanceRoadSegments(distanceAdvanced: Float) {
        for (seg in roadSegments) {
            seg.z -= distanceAdvanced
        }
        for (seg in roadSegments) {
            if (seg.z < ROAD_RECYCLE_Z) {
                var maxZ = roadSegments[0].z
                for (other in roadSegments) {
                    if (other.z > maxZ) maxZ = other.z
                }
                seg.z = maxZ + ROAD_SEGMENT_LENGTH
                seg.seedIndex = nextRoadSeedIndex++
            }
        }
    }

    fun startNewRun() {
        score = 0
        coinsCollected = 0
        elapsedSeconds = 0f
        isRunning = true
        isDying = false
        deathTimer = 0f
        groundScrollZ = 0f
        lastFootstepHalfCycle = 0
        lastSpeedStage = DifficultyStage.STAGE_1_ENTRANCE
        leftPressed = false
        rightPressed = false
        playerController.reset()
        resetRoadSegments()
        treeGenerator.resetAndSeedInitialForest()
        seedParticles()
        resetCoinBursts()
    }

    fun seedAmbientBackground() {
        isRunning = false
        isDying = false
        deathTimer = 0f
        playerController.reset()
        resetRoadSegments()
        treeGenerator.resetAndSeedInitialForest()
        seedParticles()
        resetCoinBursts()
    }

    fun stepAmbient(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        val ambientSpeed = 8.4f
        val distance = ambientSpeed * dt
        groundScrollZ += distance
        advanceRoadSegments(distance)
        playerController.update(
            dt = dt,
            forwardSpeed = ambientSpeed,
            controlMode = ControlMode.BUTTONS,
            leftHeld = false,
            rightHeld = false,
            gyroTiltNormalized = 0f
        )
        treeGenerator.update(distance, elapsedSeconds = 0f, borderDensityScale = 0.85f)
        updateParticles(dt, ambientSpeed)
        updateCoinBursts(dt)
    }

    fun stepGameplay(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        if (!isRunning) return

        if (isDying) {
            deathTimer += dt
            updateParticles(dt, 2f)
            if (deathTimer >= DEATH_ANIMATION_DURATION) {
                isRunning = false
                isDying = false
                listener?.onDeathAnimationFinished(score, (elapsedSeconds * 1000f).toLong())
            }
            return
        }

        elapsedSeconds += dt
        val speed = DifficultyProgression.forwardSpeed(elapsedSeconds, score)
        val stage = DifficultyProgression.stageFor(elapsedSeconds, score)
        if (stage != lastSpeedStage) {
            lastSpeedStage = stage
            listener?.onSpeedTierChanged(stage)
        }

        val distance = speed * dt
        groundScrollZ += distance
        advanceRoadSegments(distance)

        playerController.update(
            dt = dt,
            forwardSpeed = speed,
            controlMode = controlMode,
            leftHeld = leftPressed,
            rightHeld = rightPressed,
            gyroTiltNormalized = gyroTilt
        )

        // Emit rhythmic footstep cues only when grounded & not sliding
        if (!playerController.isJumping && !playerController.isSliding) {
            val halfCycle = (playerController.runCycle / Math.PI.toFloat()).toInt()
            if (halfCycle != lastFootstepHalfCycle) {
                lastFootstepHalfCycle = halfCycle
                listener?.onFootstep()
            }
        }

        treeGenerator.update(
            distanceAdvanced = distance,
            elapsedSeconds = elapsedSeconds,
            score = score,
            borderDensityScale = particleDensity.coerceAtLeast(0.55f)
        )
        updateParticles(dt, speed)
        updateCoinBursts(dt)

        // Score strictly once per playable obstacle passed behind player
        for (tree in trees) {
            if (tree.active && !tree.isDecorativeBorder && !tree.passed && tree.z < PASS_SCORE_Z) {
                tree.passed = true
                score += 1
                listener?.onTreePassed(score)
            }
        }

        // Collect golden coins & emit radial sparkle burst
        val picked = CollisionDetector.collectCoins(
            playerX = playerController.x,
            playerY = playerController.y,
            playerZ = PlayerController.PLAYER_Z,
            isSliding = playerController.isSliding,
            coins = coins,
            onCollected = { cx, cy, cz -> emitCoinBurst(cx, cy, cz) }
        )
        if (picked > 0) {
            coinsCollected += picked
            listener?.onCoinCollected(coinsCollected)
        }

        // Height-aware 3D collision check
        val hit = CollisionDetector.findCollision(
            playerX = playerController.x,
            playerY = playerController.y,
            playerZ = PlayerController.PLAYER_Z,
            isSliding = playerController.isSliding,
            trees = trees
        )
        if (hit != null) {
            isDying = true
            deathTimer = 0f
            listener?.onPlayerCollided(score, (elapsedSeconds * 1000f).toLong())
        }
    }

    fun snapshot(): PlayerRenderSnapshot {
        val speed = if (isRunning) DifficultyProgression.forwardSpeed(elapsedSeconds, score) else 8.4f
        val stage = if (isRunning) {
            DifficultyProgression.stageFor(elapsedSeconds, score)
        } else {
            DifficultyStage.STAGE_1_ENTRANCE
        }
        return PlayerRenderSnapshot(
            x = playerController.x,
            y = playerController.y,
            lateralVelocity = playerController.lateralVelocity,
            runCycle = playerController.runCycle,
            forwardSpeed = speed,
            deathProgress = if (isDying) (deathTimer / DEATH_ANIMATION_DURATION).coerceIn(0f, 1f) else 0f,
            isDying = isDying,
            isJumping = playerController.isJumping,
            isSliding = playerController.isSliding,
            slideProgress = playerController.slideProgress,
            landingProgress = playerController.landingProgress,
            isIdle = !isRunning,
            laneIndex = playerController.laneIndex,
            score = score,
            coinsCollected = coinsCollected,
            distanceMeters = distanceMeters,
            survivalMs = (elapsedSeconds * 1000f).toLong(),
            difficultyLevel = DifficultyProgression.difficultyNormalized(elapsedSeconds, score),
            stage = stage
        )
    }

    private fun seedParticles() {
        for (p in particles) {
            p.active = true
            p.x = (random.nextFloat() * 2f - 1f) * 16f
            p.y = 0.4f + random.nextFloat() * 9.5f
            p.z = random.nextFloat() * 68f
            p.vx = (random.nextFloat() - 0.5f) * 1.4f
            p.vy = -0.35f - random.nextFloat() * 0.8f
            p.vz = -1.2f
            p.size = 0.06f + random.nextFloat() * 0.09f
            p.alpha = 0.4f + random.nextFloat() * 0.5f
            p.phase = random.nextFloat() * 6.28f
        }
    }

    private fun updateParticles(dt: Float, forwardSpeed: Float) {
        val weather = weatherMode
        val weatherCapMult = when (weather) {
            WeatherMode.RAIN -> 1.0f
            WeatherMode.SNOW -> 0.92f
            WeatherMode.WIND -> 0.78f
            WeatherMode.SUNNY -> 0.45f
        }
        val activeLimit = (particles.size * particleDensity * weatherCapMult).toInt().coerceAtLeast(30)
        for (i in particles.indices) {
            val p = particles[i]
            if (i >= activeLimit) {
                p.active = false
                continue
            }
            p.active = true
            p.phase += dt * when (weather) {
                WeatherMode.RAIN -> 6.0f
                WeatherMode.WIND -> 5.2f
                WeatherMode.SNOW -> 2.1f
                WeatherMode.SUNNY -> 1.8f
            }
            when (weather) {
                WeatherMode.RAIN -> {
                    p.x += (-2.2f + kotlin.math.sin(p.phase) * 0.4f) * dt
                    p.y -= 17.5f * dt
                    p.z -= (forwardSpeed * 0.70f) * dt
                }
                WeatherMode.SNOW -> {
                    p.x += (kotlin.math.sin(p.phase) * 1.4f + 0.6f) * dt
                    p.y -= (2.0f + (i % 3) * 0.45f) * dt
                    p.z -= (forwardSpeed * 0.52f) * dt
                }
                WeatherMode.WIND -> {
                    p.x += (7.8f + kotlin.math.sin(p.phase) * 2.2f) * dt
                    p.y += (kotlin.math.cos(p.phase * 1.3f) * 0.9f - 0.8f) * dt
                    p.z -= (forwardSpeed * 0.95f) * dt
                }
                WeatherMode.SUNNY -> {
                    p.x += (p.vx + kotlin.math.sin(p.phase) * 0.55f) * dt
                    p.y += p.vy * 0.45f * dt
                    p.z -= (forwardSpeed * 0.65f) * dt
                }
            }
            if (p.z < -4f || p.y < 0.05f || abs(p.x) > 19f) {
                p.x = (random.nextFloat() * 2f - 1f) * 16f
                p.y = when (weather) {
                    WeatherMode.RAIN -> 7.5f + random.nextFloat() * 6.5f
                    WeatherMode.SNOW -> 6.0f + random.nextFloat() * 6.0f
                    else -> 1.0f + random.nextFloat() * 7.5f
                }
                p.z = when (weather) {
                    WeatherMode.RAIN, WeatherMode.SNOW -> 4f + random.nextFloat() * 44f
                    else -> 18f + random.nextFloat() * 42f
                }
                if (weather == WeatherMode.WIND) {
                    p.x = -16f + random.nextFloat() * 14f
                }
            }
        }
    }

    private fun resetCoinBursts() {
        for (b in coinBursts) {
            b.active = false
            b.age = 0f
        }
        nextCoinBurstIdx = 0
    }

    fun emitCoinBurst(x: Float, y: Float, z: Float) {
        val burstCount = 8
        for (k in 0 until burstCount) {
            val b = coinBursts[nextCoinBurstIdx % coinBursts.size]
            nextCoinBurstIdx++
            val ang = (k.toFloat() / burstCount) * (PI.toFloat() * 2f) + random.nextFloat() * 0.35f
            val speed = 1.6f + random.nextFloat() * 1.4f
            b.active = true
            b.x = x
            b.y = y
            b.z = z
            b.vx = cos(ang) * speed
            b.vy = sin(ang) * speed * 0.85f + 1.2f
            b.vz = (random.nextFloat() - 0.5f) * 0.9f
            b.age = 0f
            b.maxAge = 0.36f + random.nextFloat() * 0.16f
            b.size = 0.14f + random.nextFloat() * 0.12f
        }
    }

    private fun updateCoinBursts(dt: Float) {
        for (b in coinBursts) {
            if (!b.active) continue
            b.age += dt
            if (b.age >= b.maxAge) {
                b.active = false
                continue
            }
            b.x += b.vx * dt
            b.y += b.vy * dt
            b.z += b.vz * dt
            b.vy -= 3.8f * dt
        }
    }
}
