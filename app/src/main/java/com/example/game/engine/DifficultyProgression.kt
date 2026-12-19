package com.example.game.engine

import com.example.game.model.DifficultyStage
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/**
 * Balanced Speed 1..6 progression driven by elapsed time and obstacles cleared.
 * Starts crisp and engaging (12.8 m/s) and ramps smoothly up to 28.5 m/s without sudden spikes.
 */
object DifficultyProgression {

    fun effectiveProgressSeconds(elapsedSeconds: Float, score: Int = 0): Float {
        val t = elapsedSeconds.coerceAtLeast(0f)
        val scorePace = score.coerceAtLeast(0) * 0.55f
        return max(t, scorePace)
    }

    fun stageFor(elapsedSeconds: Float, score: Int = 0): DifficultyStage {
        val p = effectiveProgressSeconds(elapsedSeconds, score)
        return when {
            p < 45f -> DifficultyStage.STAGE_1_ENTRANCE     // Speed 1: 0–45s
            p < 100f -> DifficultyStage.STAGE_2_DEEP_FOREST // Speed 2: 45–100s
            p < 165f -> DifficultyStage.STAGE_3_DARK_WOODS  // Speed 3: 100–165s
            p < 240f -> DifficultyStage.STAGE_4_FORBIDDEN   // Speed 4: 165–240s
            p < 330f -> DifficultyStage.STAGE_5_NIGHTMARE   // Speed 5: 240–330s
            else -> DifficultyStage.STAGE_6_OVERDRIVE       // Speed 6: 330s+
        }
    }

    fun forwardSpeed(elapsedSeconds: Float, score: Int = 0): Float {
        val p = effectiveProgressSeconds(elapsedSeconds, score)
        // Lively 12.8 m/s start (~46 km/h) ramping smoothly through Speed 1..6 up to 28.5 m/s
        val baseCurve = 12.2f * (1f - exp(-p / 245f))
        val enduranceBoost = min(p / 720f, 1f) * 3.5f
        return (12.8f + baseCurve + enduranceBoost).coerceAtMost(28.5f)
    }

    fun spawnDistanceInterval(elapsedSeconds: Float, score: Int = 0): Float {
        val p = effectiveProgressSeconds(elapsedSeconds, score)
        // Crisp 22.5m opening wave (~1.76s reaction), tightening smoothly to 11.8m late game
        val reduction = 10.7f * (1f - exp(-p / 270f))
        return (22.5f - reduction).coerceAtLeast(11.8f)
    }

    fun maxTreesPerWave(elapsedSeconds: Float, score: Int = 0): Int {
        return when (stageFor(elapsedSeconds, score)) {
            DifficultyStage.STAGE_1_ENTRANCE -> 1
            DifficultyStage.STAGE_2_DEEP_FOREST -> 2
            DifficultyStage.STAGE_3_DARK_WOODS -> 2
            DifficultyStage.STAGE_4_FORBIDDEN -> 2
            DifficultyStage.STAGE_5_NIGHTMARE -> 2
            DifficultyStage.STAGE_6_OVERDRIVE -> 2
        }
    }

    fun minTreesPerWave(elapsedSeconds: Float, score: Int = 0): Int {
        return when (stageFor(elapsedSeconds, score)) {
            DifficultyStage.STAGE_1_ENTRANCE -> 1
            DifficultyStage.STAGE_2_DEEP_FOREST -> 1
            DifficultyStage.STAGE_3_DARK_WOODS -> 1
            DifficultyStage.STAGE_4_FORBIDDEN -> 2
            DifficultyStage.STAGE_5_NIGHTMARE -> 2
            DifficultyStage.STAGE_6_OVERDRIVE -> 2
        }
    }

    fun safeCorridorHalfWidth(elapsedSeconds: Float, score: Int = 0): Float {
        val p = effectiveProgressSeconds(elapsedSeconds, score)
        return (2.20f - 0.82f * (1f - exp(-p / 280f))).coerceAtLeast(1.38f)
    }

    fun difficultyNormalized(elapsedSeconds: Float, score: Int = 0): Float {
        val p = effectiveProgressSeconds(elapsedSeconds, score)
        return (1f - exp(-p / 300f)).coerceIn(0f, 1f)
    }
}
