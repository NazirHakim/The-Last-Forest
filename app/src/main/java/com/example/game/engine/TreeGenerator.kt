package com.example.game.engine

import com.example.game.model.CoinItem
import com.example.game.model.ObstacleType
import com.example.game.model.TreeObstacle
import com.example.game.model.TreeVariant
import kotlin.math.abs
import kotlin.random.Random

/**
 * Pooled 3-lane procedural obstacle & golden coin generator.
 * - Guarantees at least 1 open safe lane on EVERY wave (zero impossible walls!)
 * - Mixes FULL_TRUNK (lane dodge), LOW_LOG (jumpable!), and HIGH_BRANCH (slidable!) obstacles
 * - Spawns collectible coin lines & jump arcs along safe lanes and over low logs
 * - Places decorative border jungle trees strictly outside vehicle/building corridors (>= 9.4m)
 */
class TreeGenerator(
    private val random: Random = Random.Default,
    poolCapacity: Int = 160,
    coinPoolCapacity: Int = 80
) {
    companion object {
        const val PLAYABLE_HALF_WIDTH = 4.3f
        const val LANE_WIDTH = PlayerController.LANE_WIDTH
        val LANE_XS = floatArrayOf(-LANE_WIDTH, 0f, LANE_WIDTH)
        const val HORIZON_SPAWN_Z = 96f
        const val RECYCLE_Z = -10f
        // Strictly outside parked vehicles (outer edge ~8.05m) so trunks AND canopies never overlap cars/motorcycles
        const val VEHICLE_OUTER_EDGE_X = 8.10f
        const val CANOPY_CLEARANCE_MARGIN = 0.65f
        const val BORDER_FOREST_MIN_X = 9.4f
        const val BORDER_FOREST_MAX_X = 28.0f

        /**
         * Conservative local-space horizontal canopy radius matching MeshFactory geometry
         * before multiplying by tree.widthScale.
         */
        fun canopyRadiusLocal(variant: TreeVariant): Float = when (variant) {
            TreeVariant.PINE_CONIFER -> 2.35f
            TreeVariant.GNARLED_OAK -> 3.05f
            TreeVariant.TALL_CYPRESS -> 1.88f
            TreeVariant.TWIN_TRUNK -> 2.50f
            TreeVariant.ANCIENT_DEADWOOD -> 1.85f
        }

        /**
         * Exact minimum |x| for a border tree trunk so even its widest scaled foliage edge
         * stays safely outside roadside vehicles and structures.
         */
        fun minBorderTrunkX(
            variant: TreeVariant,
            widthScale: Float,
            obstacleOuterX: Float = VEHICLE_OUTER_EDGE_X
        ): Float {
            return (obstacleOuterX + CANOPY_CLEARANCE_MARGIN + canopyRadiusLocal(variant) * widthScale)
                .coerceAtLeast(BORDER_FOREST_MIN_X)
        }
    }

    val pool: List<TreeObstacle> = List(poolCapacity) { TreeObstacle() }
    val coinPool: List<CoinItem> = List(coinPoolCapacity) { CoinItem() }

    private var distanceUntilNextWave = 16f
    private var distanceUntilNextBorderWave = 5.8f
    private var safeLaneIndex = 1 // index into LANE_XS: 0=-2.4, 1=0, 2=+2.4
    private var waveCounter = 0

    fun resetAndSeedInitialForest() {
        for (tree in pool) tree.reset()
        for (coin in coinPool) coin.reset()

        safeLaneIndex = 1
        distanceUntilNextWave = 18f
        distanceUntilNextBorderWave = 4.0f
        waveCounter = 0

        var z = 8f
        while (z <= HORIZON_SPAWN_Z) {
            spawnBorderTreesAt(z)
            z += 7.2f
        }

        // Inviting starter coin trail straight down center lane
        spawnCoinLine(LANE_XS[1], startZ = 18f, count = 5, spacing = 2.6f, baseY = 0.72f)
        // Friendly first waves
        spawnPlayableWaveAt(z = 48f, elapsedSeconds = 0f, score = 0)
        spawnPlayableWaveAt(z = 74f, elapsedSeconds = 0f, score = 0)
    }

    fun update(
        distanceAdvanced: Float,
        elapsedSeconds: Float,
        score: Int = 0,
        borderDensityScale: Float = 1f
    ) {
        for (tree in pool) {
            if (!tree.active) continue
            tree.z -= distanceAdvanced
            if (tree.z < RECYCLE_Z) tree.reset()
        }
        for (coin in coinPool) {
            if (!coin.active) continue
            coin.z -= distanceAdvanced
            coin.spinPhase += distanceAdvanced * 0.42f
            if (coin.z < RECYCLE_Z || coin.collected) coin.reset()
        }

        distanceUntilNextWave -= distanceAdvanced
        while (distanceUntilNextWave <= 0f) {
            val interval = DifficultyProgression.spawnDistanceInterval(elapsedSeconds, score)
            val jitter = random.nextFloat() * 1.4f - 0.5f
            val spawnZ = (HORIZON_SPAWN_Z + distanceUntilNextWave).coerceAtLeast(HORIZON_SPAWN_Z - 6f)
            shiftSafeLane()
            spawnPlayableWaveAt(spawnZ, elapsedSeconds, score)
            distanceUntilNextWave += (interval + jitter).coerceAtLeast(10.8f)
        }

        val borderInterval = (7.2f / borderDensityScale.coerceIn(0.45f, 1.25f))
        distanceUntilNextBorderWave -= distanceAdvanced
        while (distanceUntilNextBorderWave <= 0f) {
            val spawnZ = (HORIZON_SPAWN_Z + distanceUntilNextBorderWave).coerceAtLeast(HORIZON_SPAWN_Z - 4f)
            spawnBorderTreesAt(spawnZ)
            distanceUntilNextBorderWave += borderInterval
        }
    }

    private fun shiftSafeLane() {
        val options = when (safeLaneIndex) {
            0 -> intArrayOf(0, 1)
            2 -> intArrayOf(1, 2)
            else -> intArrayOf(0, 1, 2)
        }
        safeLaneIndex = options[random.nextInt(options.size)]
    }

    private fun spawnPlayableWaveAt(z: Float, elapsedSeconds: Float, score: Int) {
        waveCounter++
        val stage = DifficultyProgression.stageFor(elapsedSeconds, score)
        val minCount = DifficultyProgression.minTreesPerWave(elapsedSeconds, score).coerceAtMost(2)
        val maxCount = DifficultyProgression.maxTreesPerWave(elapsedSeconds, score).coerceAtMost(2)
        val targetCount = if (maxCount <= minCount) minCount else random.nextInt(minCount, maxCount + 1)
        val diff = DifficultyProgression.difficultyNormalized(elapsedSeconds, score)

        // Candidate obstacle lanes strictly exclude safeLaneIndex so every wave is ALWAYS passable!
        val blockedCandidates = mutableListOf(0, 1, 2).apply { remove(safeLaneIndex) }
        blockedCandidates.shuffle(random)

        val chosen = blockedCandidates.take(targetCount)
        for ((idx, laneIdx) in chosen.withIndex()) {
            val laneX = LANE_XS[laneIdx]
            val zOffset = if (idx == 1 && stage.stageNumber >= 4 && random.nextFloat() < 0.35f) {
                (random.nextFloat() - 0.5f) * 2.4f
            } else 0f

            val typeRoll = random.nextFloat()
            val obstacleType = when {
                // Speed 1 keeps obstacles super intuitive, introducing one low log early
                stage.stageNumber == 1 -> if (waveCounter % 3 == 0) ObstacleType.LOW_LOG else ObstacleType.FULL_TRUNK
                // Speed 2+ mixes lane-dodge trunks, jumpable low logs, and slidable high branches
                typeRoll < 0.44f -> ObstacleType.FULL_TRUNK
                typeRoll < 0.74f -> ObstacleType.LOW_LOG
                else -> ObstacleType.HIGH_BRANCH
            }

            placePlayableObstacle(laneX, z + zOffset, diff, obstacleType)

            // Reward jumpable low logs with a coin arc overhead and high branches with low ground coins
            if (obstacleType == ObstacleType.LOW_LOG && random.nextFloat() < 0.72f) {
                spawnCoinArcOverLog(laneX, z + zOffset)
            } else if (obstacleType == ObstacleType.HIGH_BRANCH && random.nextFloat() < 0.65f) {
                spawnCoinLine(laneX, startZ = z + zOffset - 2.2f, count = 3, spacing = 2.2f, baseY = 0.42f)
            }
        }

        // Inviting coin ribbon down the safe open lane on most waves
        if (random.nextFloat() < 0.78f) {
            spawnCoinLine(
                LANE_XS[safeLaneIndex],
                startZ = z - 4.0f,
                count = 4,
                spacing = 2.5f,
                baseY = 0.72f
            )
        }
    }

    private fun placePlayableObstacle(x: Float, z: Float, diff: Float, type: ObstacleType): Boolean {
        val slot = acquireFreeSlot() ?: return false
        val variant = pickVariant(diff)
        val trunkRadius = when (type) {
            ObstacleType.LOW_LOG -> 0.56f
            ObstacleType.HIGH_BRANCH -> 0.58f
            ObstacleType.FULL_TRUNK -> when (variant) {
                TreeVariant.PINE_CONIFER -> 0.42f + random.nextFloat() * 0.08f
                TreeVariant.GNARLED_OAK -> 0.46f + random.nextFloat() * 0.10f
                TreeVariant.TALL_CYPRESS -> 0.38f + random.nextFloat() * 0.08f
                TreeVariant.TWIN_TRUNK -> 0.48f + random.nextFloat() * 0.08f
                TreeVariant.ANCIENT_DEADWOOD -> 0.44f + random.nextFloat() * 0.08f
            }
        }
        slot.active = true
        slot.isDecorativeBorder = false
        slot.obstacleType = type
        slot.x = x
        slot.z = z
        slot.trunkRadius = trunkRadius
        slot.heightScale = 0.88f + random.nextFloat() * 0.42f
        slot.widthScale = 0.88f + random.nextFloat() * 0.30f
        slot.rotationDeg = random.nextFloat() * 360f
        slot.swayPhase = random.nextFloat() * 6.283f
        slot.variant = variant
        slot.passed = false
        return true
    }

    private fun spawnCoinLine(x: Float, startZ: Float, count: Int, spacing: Float, baseY: Float) {
        for (i in 0 until count) {
            val coin = acquireFreeCoin() ?: return
            coin.active = true
            coin.collected = false
            coin.x = x
            coin.y = baseY
            coin.z = startZ + i * spacing
            coin.spinPhase = i * 0.45f
        }
    }

    private fun spawnCoinArcOverLog(x: Float, centerZ: Float) {
        val offsetsZ = floatArrayOf(-3.2f, -1.6f, 0f, 1.6f, 3.2f)
        val heightsY = floatArrayOf(0.85f, 1.48f, 1.85f, 1.48f, 0.85f)
        for (i in offsetsZ.indices) {
            val coin = acquireFreeCoin() ?: return
            coin.active = true
            coin.collected = false
            coin.x = x
            coin.y = heightsY[i]
            coin.z = centerZ + offsetsZ[i]
            coin.spinPhase = i * 0.4f
        }
    }

    private fun spawnBorderTreesAt(z: Float) {
        for (side in intArrayOf(-1, 1)) {
            val treesOnSide = if (random.nextFloat() < 0.72f) 2 else 1
            for (i in 0 until treesOnSide) {
                val slot = acquireFreeSlot() ?: return
                val variant = when (random.nextInt(10)) {
                    0, 1, 2 -> TreeVariant.PINE_CONIFER
                    3, 4 -> TreeVariant.GNARLED_OAK
                    5, 6 -> TreeVariant.TALL_CYPRESS
                    7, 8 -> TreeVariant.TWIN_TRUNK
                    else -> TreeVariant.ANCIENT_DEADWOOD
                }
                val widthScale = 0.92f + random.nextFloat() * 0.42f
                val safeMinX = minBorderTrunkX(variant, widthScale)
                val distFromEdge = if (i == 0) {
                    safeMinX + random.nextFloat() * 4.8f
                } else {
                    (safeMinX + 5.2f) + random.nextFloat() * (BORDER_FOREST_MAX_X - safeMinX).coerceAtLeast(5.5f)
                }
                slot.active = true
                slot.isDecorativeBorder = true
                slot.obstacleType = ObstacleType.FULL_TRUNK
                slot.x = side * distFromEdge
                slot.z = z + (random.nextFloat() - 0.5f) * 4.8f
                slot.trunkRadius = 0.55f
                slot.heightScale = 0.98f + random.nextFloat() * 0.76f
                slot.widthScale = widthScale
                slot.rotationDeg = random.nextFloat() * 360f
                slot.swayPhase = random.nextFloat() * 6.283f
                slot.variant = variant
                slot.passed = true
            }
        }
    }

    private fun pickVariant(difficulty: Float): TreeVariant {
        val roll = random.nextFloat()
        return when {
            difficulty < 0.14f -> if (roll < 0.65f) TreeVariant.PINE_CONIFER else TreeVariant.GNARLED_OAK
            difficulty < 0.35f -> when {
                roll < 0.45f -> TreeVariant.PINE_CONIFER
                roll < 0.78f -> TreeVariant.GNARLED_OAK
                else -> TreeVariant.TALL_CYPRESS
            }
            else -> when {
                roll < 0.34f -> TreeVariant.PINE_CONIFER
                roll < 0.58f -> TreeVariant.GNARLED_OAK
                roll < 0.74f -> TreeVariant.TALL_CYPRESS
                roll < 0.88f -> TreeVariant.TWIN_TRUNK
                else -> TreeVariant.ANCIENT_DEADWOOD
            }
        }
    }

    private fun acquireFreeSlot(): TreeObstacle? {
        for (tree in pool) {
            if (!tree.active) return tree
        }
        return null
    }

    private fun acquireFreeCoin(): CoinItem? {
        for (coin in coinPool) {
            if (!coin.active) return coin
        }
        return null
    }
}
