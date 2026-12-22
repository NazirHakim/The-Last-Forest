package com.example.game.engine

import com.example.game.model.CharacterCosmetic
import com.example.game.model.ControlMode
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Three-lane + continuous hybrid runner controller with responsive Jump & Slide physics.
 * Supports:
 * - Discrete lane stepping (swipes / tap Left & Right) with smooth spring interpolation
 * - Held Left / Right buttons & continuous gyroscope tilt
 * - Jump with gravity, jump buffer, and slide-cancel
 * - Slide/duck with airborne fast-fall
 */
class PlayerController {
    companion object {
        const val PLAYER_Z = 0f
        const val PLAYER_RADIUS = 0.30f
        const val LANE_WIDTH = 2.4f
        const val MIN_LANE = -1
        const val MAX_LANE = 1
        const val MAX_X = TreeGenerator.PLAYABLE_HALF_WIDTH - 0.30f
        const val MAX_LATERAL_SPEED = 12.8f
        const val ACCEL = 66f
        const val DAMPING = 16f

        // Tuned grounded athletic arc: apex = v^2 / (2g) = 1.125m, airtime = 0.50s
        const val JUMP_VELOCITY = 9.0f
        const val GRAVITY = 36.0f

        // Balanced tuning for Aria (FOREST_SURVIVOR): apex = 1.50m, airtime = 0.61s
        const val ARIA_JUMP_VELOCITY = 9.8f
        const val ARIA_GRAVITY = 32.0f

        const val FAST_FALL_VELOCITY = -19.0f
        const val SLIDE_DURATION = 0.66f
        const val LANDING_DURATION = 0.18f

        fun jumpVelocityFor(cosmetic: CharacterCosmetic): Float = when (cosmetic) {
            CharacterCosmetic.FOREST_SURVIVOR -> ARIA_JUMP_VELOCITY
            else -> JUMP_VELOCITY
        }

        fun gravityFor(cosmetic: CharacterCosmetic): Float = when (cosmetic) {
            CharacterCosmetic.FOREST_SURVIVOR -> ARIA_GRAVITY
            else -> GRAVITY
        }
    }

    @Volatile
    var activeCosmetic: CharacterCosmetic = CharacterCosmetic.FOREST_EXPLORER

    val effectiveJumpVelocity: Float
        get() = jumpVelocityFor(activeCosmetic)

    val effectiveGravity: Float
        get() = gravityFor(activeCosmetic)

    val expectedJumpApexMeters: Float
        get() = (effectiveJumpVelocity * effectiveJumpVelocity) / (2f * effectiveGravity)

    val expectedJumpAirtimeSeconds: Float
        get() = (2f * effectiveJumpVelocity) / effectiveGravity

    var x: Float = 0f
        private set
    var y: Float = 0f
        private set
    var vy: Float = 0f
        private set
    var lateralVelocity: Float = 0f
        private set
    var runCycle: Float = 0f
        private set
    var laneIndex: Int = 0
        private set

    var isJumping: Boolean = false
        private set
    var isSliding: Boolean = false
        private set
    var slideTimer: Float = 0f
        private set
    var landingTimer: Float = 0f
        private set

    private var laneTargetActive: Boolean = false
    private var pendingSlideOnLand: Boolean = false

    val slideProgress: Float
        get() = if (isSliding) (1f - slideTimer / SLIDE_DURATION).coerceIn(0f, 1f) else 0f

    val landingProgress: Float
        get() = if (landingTimer > 0f) (1f - landingTimer / LANDING_DURATION).coerceIn(0f, 1f) else 0f

    fun reset() {
        x = 0f
        y = 0f
        vy = 0f
        lateralVelocity = 0f
        runCycle = 0f
        laneIndex = 0
        isJumping = false
        isSliding = false
        slideTimer = 0f
        landingTimer = 0f
        laneTargetActive = false
        pendingSlideOnLand = false
    }

    fun stepLaneLeft() {
        laneIndex = (laneIndex - 1).coerceIn(MIN_LANE, MAX_LANE)
        laneTargetActive = true
    }

    fun stepLaneRight() {
        laneIndex = (laneIndex + 1).coerceIn(MIN_LANE, MAX_LANE)
        laneTargetActive = true
    }

    fun setTargetLane(index: Int) {
        laneIndex = index.coerceIn(MIN_LANE, MAX_LANE)
        laneTargetActive = true
    }

    fun triggerJump(): Boolean {
        if (isJumping && y > 0.14f) return false
        isSliding = false
        slideTimer = 0f
        pendingSlideOnLand = false
        isJumping = true
        vy = effectiveJumpVelocity
        return true
    }

    fun triggerSlide(): Boolean {
        if (isJumping) {
            vy = vy.coerceAtMost(FAST_FALL_VELOCITY)
            pendingSlideOnLand = true
            return true
        }
        isSliding = true
        slideTimer = SLIDE_DURATION
        return true
    }

    fun update(
        dt: Float,
        forwardSpeed: Float,
        controlMode: ControlMode,
        leftHeld: Boolean,
        rightHeld: Boolean,
        gyroTiltNormalized: Float
    ) {
        // Horizontal movement (supports both discrete 3-lane steps and continuous hold/gyro)
        val inputAxis = when (controlMode) {
            ControlMode.BUTTONS -> when {
                leftHeld && !rightHeld -> -1f
                rightHeld && !leftHeld -> 1f
                else -> 0f
            }
            ControlMode.GYROSCOPE -> gyroTiltNormalized.coerceIn(-1f, 1f)
        }

        if (abs(inputAxis) > 0.01f) {
            laneTargetActive = false
            val targetVelocity = inputAxis * MAX_LATERAL_SPEED
            val diff = targetVelocity - lateralVelocity
            val maxDelta = ACCEL * dt
            lateralVelocity += diff.coerceIn(-maxDelta, maxDelta)
            x += lateralVelocity * dt
            laneIndex = (x / LANE_WIDTH).roundToInt().coerceIn(MIN_LANE, MAX_LANE)
        } else if (laneTargetActive) {
            val targetX = laneIndex * LANE_WIDTH
            val diff = targetX - x
            val stepSpeed = (diff * 15f).coerceIn(-MAX_LATERAL_SPEED, MAX_LATERAL_SPEED)
            val maxStep = MAX_LATERAL_SPEED * dt
            val move = (stepSpeed * dt).coerceIn(-maxStep, maxStep)
            if (abs(diff) <= 0.02f) {
                x = targetX
                lateralVelocity = 0f
                laneTargetActive = false
            } else {
                x += move
                lateralVelocity = if (dt > 0.0001f) move / dt else 0f
            }
        } else {
            val decay = (1f - DAMPING * dt).coerceAtLeast(0f)
            lateralVelocity *= decay
            if (abs(lateralVelocity) < 0.03f) lateralVelocity = 0f
            x += lateralVelocity * dt
        }

        if (x < -MAX_X) {
            x = -MAX_X
            if (lateralVelocity < 0f) lateralVelocity = 0f
        } else if (x > MAX_X) {
            x = MAX_X
            if (lateralVelocity > 0f) lateralVelocity = 0f
        }

        // Vertical jump physics
        if (isJumping) {
            vy -= effectiveGravity * dt
            y += vy * dt
            if (y <= 0f) {
                y = 0f
                vy = 0f
                isJumping = false
                if (pendingSlideOnLand) {
                    pendingSlideOnLand = false
                    isSliding = true
                    slideTimer = SLIDE_DURATION
                    landingTimer = 0f
                } else {
                    landingTimer = LANDING_DURATION
                }
            }
        } else if (landingTimer > 0f) {
            landingTimer = (landingTimer - dt).coerceAtLeast(0f)
        }

        // Slide timer
        if (isSliding) {
            slideTimer -= dt
            if (slideTimer <= 0f) {
                slideTimer = 0f
                isSliding = false
            }
        }

        // Slightly slower stride cadence when airborne or sliding so animations read naturally
        val cycleScale = when {
            isJumping -> 0.25f
            isSliding -> 0.15f
            else -> 0.62f
        }
        runCycle = (runCycle + dt * (forwardSpeed * cycleScale)) % (Math.PI.toFloat() * 2f)
    }
}
