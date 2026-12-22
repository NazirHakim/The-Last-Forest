package com.example.game.engine

import com.example.game.model.CoinItem
import com.example.game.model.ObstacleType
import com.example.game.model.TreeObstacle
import kotlin.math.abs

/**
 * 3D height-aware collision & coin pickup detector.
 * - FULL_TRUNK: dodge left/right around trunk cylinder
 * - LOW_LOG: jump over (playerY >= 0.54f clears!) or dodge lanes
 * - HIGH_BRANCH: slide under (isSliding clears!) or dodge lanes
 */
object CollisionDetector {
    private const val TRUNK_HITBOX_SCALE = 0.78f
    const val LOW_LOG_CLEAR_HEIGHT = 0.54f
    const val LOW_LOG_HALF_WIDTH = 0.94f
    const val HIGH_BRANCH_HALF_WIDTH = 0.98f
    const val COIN_PICKUP_RADIUS_XZ = 1.05f
    const val COIN_PICKUP_RADIUS_Y = 1.15f

    /** Legacy 2D ground check retained for compatibility. */
    fun findCollision(playerX: Float, playerZ: Float, trees: List<TreeObstacle>): TreeObstacle? {
        return findCollision(
            playerX = playerX,
            playerY = 0f,
            playerZ = playerZ,
            isSliding = false,
            trees = trees
        )
    }

    fun findCollision(
        playerX: Float,
        playerY: Float,
        playerZ: Float,
        isSliding: Boolean,
        trees: List<TreeObstacle>
    ): TreeObstacle? {
        for (tree in trees) {
            if (!tree.active || tree.isDecorativeBorder) continue
            val dz = tree.z - playerZ
            if (abs(dz) > 0.95f) continue
            val dx = tree.x - playerX

            when (tree.obstacleType) {
                ObstacleType.LOW_LOG -> {
                    if (playerY >= LOW_LOG_CLEAR_HEIGHT) continue
                    if (abs(dx) <= LOW_LOG_HALF_WIDTH && abs(dz) <= 0.52f) {
                        return tree
                    }
                }
                ObstacleType.HIGH_BRANCH -> {
                    if (isSliding) continue
                    if (abs(dx) <= HIGH_BRANCH_HALF_WIDTH && abs(dz) <= 0.55f) {
                        return tree
                    }
                }
                ObstacleType.FULL_TRUNK -> {
                    val hitRadius = PlayerController.PLAYER_RADIUS + (tree.trunkRadius * TRUNK_HITBOX_SCALE)
                    if (dx * dx + dz * dz <= hitRadius * hitRadius) {
                        return tree
                    }
                }
            }
        }
        return null
    }

    fun collectCoins(
        playerX: Float,
        playerY: Float,
        playerZ: Float,
        isSliding: Boolean,
        coins: List<CoinItem>,
        onCollected: ((x: Float, y: Float, z: Float) -> Unit)? = null
    ): Int {
        val centerY = if (isSliding) playerY + 0.30f else playerY + 0.60f
        var collectedNow = 0
        for (coin in coins) {
            if (!coin.active || coin.collected) continue
            val dz = coin.z - playerZ
            if (abs(dz) > COIN_PICKUP_RADIUS_XZ) continue
            val dx = coin.x - playerX
            if (abs(dx) > COIN_PICKUP_RADIUS_XZ) continue
            val dy = coin.y - centerY
            if (abs(dy) <= COIN_PICKUP_RADIUS_Y) {
                coin.collected = true
                coin.active = false
                onCollected?.invoke(coin.x, coin.y, coin.z)
                collectedNow++
            }
        }
        return collectedNow
    }
}
