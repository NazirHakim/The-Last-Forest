package com.example.game.renderer

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class LitPropMesh(
    val body: GpuMesh,
    val lights: GpuMesh? = null
) {
    fun uploadToGpu() {
        body.uploadToGpu()
        lights?.uploadToGpu()
    }
}

/**
 * Multi-material Village Life architecture so walls, roofs, wood trim, stone plinths,
 * and vehicles each bind their own authentic PBR texture instead of flat untextured white.
 */
data class VillageHouseKit(
    val walls: GpuMesh,
    val roof: GpuMesh,
    val woodTrim: GpuMesh,
    val stoneBase: GpuMesh,
    val lights: GpuMesh? = null
) {
    fun uploadToGpu() {
        walls.uploadToGpu()
        roof.uploadToGpu()
        woodTrim.uploadToGpu()
        stoneBase.uploadToGpu()
        lights?.uploadToGpu()
    }
}

data class VillageShopKit(
    val walls: GpuMesh,
    val awning: GpuMesh,
    val wood: GpuMesh,
    val stone: GpuMesh,
    val lights: GpuMesh? = null
) {
    fun uploadToGpu() {
        walls.uploadToGpu()
        awning.uploadToGpu()
        wood.uploadToGpu()
        stone.uploadToGpu()
        lights?.uploadToGpu()
    }
}

data class CourtyardWallKit(
    val plaster: GpuMesh,
    val stoneCaps: GpuMesh,
    val woodGate: GpuMesh
) {
    fun uploadToGpu() {
        plaster.uploadToGpu()
        stoneCaps.uploadToGpu()
        woodGate.uploadToGpu()
    }
}

data class UtilityPoleKit(
    val pole: GpuMesh,
    val cables: GpuMesh
) {
    fun uploadToGpu() {
        pole.uploadToGpu()
        cables.uploadToGpu()
    }
}

data class DetailedVehicleKit(
    val paintBody: GpuMesh,
    val trimAndTires: GpuMesh,
    val lights: GpuMesh? = null
) {
    fun uploadToGpu() {
        paintBody.uploadToGpu()
        trimAndTires.uploadToGpu()
        lights?.uploadToGpu()
    }
}

data class RoadSceneryMeshes(
    val roadDeck: GpuMesh,
    val curbsAndShoulders: GpuMesh,
    val sedanCar: LitPropMesh,
    val motorcycle: LitPropMesh,
    val villageHouse: LitPropMesh,
    val cityBuilding: LitPropMesh,
    val streetLight: LitPropMesh,
    val guardrail: GpuMesh,
    val woodenFence: GpuMesh,
    val roadBarrier: LitPropMesh,
    val shippingContainer: GpuMesh,
    val tunnelArch: LitPropMesh,
    val stonePillar: LitPropMesh,
    // Upgraded multi-material Village Life & Vehicle kits
    val detailedSedan: DetailedVehicleKit,
    val detailedMotorcycle: DetailedVehicleKit,
    val cottageKit: VillageHouseKit,
    val tallHouseKit: VillageHouseKit,
    val villageShopKit: VillageShopKit,
    val courtyardWallKit: CourtyardWallKit,
    val utilityPoleKit: UtilityPoleKit,
    // 3-lane endless runner obstacles, collectible golden coin, and jungle undergrowth
    val lowLogObstacle: GpuMesh,
    val highBranchArch: LitPropMesh,
    val coinDisc: GpuMesh,
    val fernPatch: GpuMesh
) {
    fun uploadToGpu() {
        roadDeck.uploadToGpu()
        curbsAndShoulders.uploadToGpu()
        sedanCar.uploadToGpu()
        motorcycle.uploadToGpu()
        villageHouse.uploadToGpu()
        cityBuilding.uploadToGpu()
        streetLight.uploadToGpu()
        guardrail.uploadToGpu()
        woodenFence.uploadToGpu()
        roadBarrier.uploadToGpu()
        shippingContainer.uploadToGpu()
        tunnelArch.uploadToGpu()
        stonePillar.uploadToGpu()
        detailedSedan.uploadToGpu()
        detailedMotorcycle.uploadToGpu()
        cottageKit.uploadToGpu()
        tallHouseKit.uploadToGpu()
        villageShopKit.uploadToGpu()
        courtyardWallKit.uploadToGpu()
        utilityPoleKit.uploadToGpu()
        lowLogObstacle.uploadToGpu()
        highBranchArch.uploadToGpu()
        coinDisc.uploadToGpu()
        fernPatch.uploadToGpu()
    }
}

/**
 * Procedural 3D road corridor & roadside scenery kit.
 * - Clean asphalt road deck has ZERO painted center lines, ZERO white curb streaks, and
 *   exact world-locked UVs across 20m segments.
 * - Village Life benchmark ships multi-material cottages, two-story houses, roadside shopfronts,
 *   courtyard compound walls with gates, electric utility poles + drooping overhead cables,
 *   and contoured sedans & motorcycles.
 */
object RoadSceneryFactory {
    const val SEGMENT_LENGTH = 20f
    const val ROAD_HALF_WIDTH = 4.45f
    const val CURB_OUTER_X = 4.78f
    const val SHOULDER_OUTER_X = 95.0f

    private class Builder {
        private val data = ArrayList<Float>(4096)

        fun v(
            x: Float, y: Float, z: Float,
            nx: Float, ny: Float, nz: Float,
            cr: Float, cg: Float, cb: Float,
            u: Float, v: Float
        ) {
            data.add(x); data.add(y); data.add(z)
            data.add(nx); data.add(ny); data.add(nz)
            data.add(cr); data.add(cg); data.add(cb)
            data.add(u); data.add(v)
        }

        fun quad(
            x0: Float, y0: Float, z0: Float, u0: Float, v0: Float,
            x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
            x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
            x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
            nx: Float, ny: Float, nz: Float,
            cr: Float, cg: Float, cb: Float
        ) {
            v(x0, y0, z0, nx, ny, nz, cr, cg, cb, u0, v0)
            v(x1, y1, z1, nx, ny, nz, cr, cg, cb, u1, v1)
            v(x2, y2, z2, nx, ny, nz, cr, cg, cb, u2, v2)
            v(x0, y0, z0, nx, ny, nz, cr, cg, cb, u0, v0)
            v(x2, y2, z2, nx, ny, nz, cr, cg, cb, u2, v2)
            v(x3, y3, z3, nx, ny, nz, cr, cg, cb, u3, v3)
        }

        fun box(
            cx: Float, cy: Float, cz: Float,
            hx: Float, hy: Float, hz: Float,
            cr: Float, cg: Float, cb: Float,
            uvScale: Float = 0.45f
        ) {
            val x0 = cx - hx; val x1 = cx + hx
            val y0 = cy - hy; val y1 = cy + hy
            val z0 = cz - hz; val z1 = cz + hz
            val ux = (hx * 2f * uvScale).coerceAtLeast(0.5f)
            val uy = (hy * 2f * uvScale).coerceAtLeast(0.5f)
            val uz = (hz * 2f * uvScale).coerceAtLeast(0.5f)

            quad(x0, y0, z1, 0f, 0f, x1, y0, z1, ux, 0f, x1, y1, z1, ux, uy, x0, y1, z1, 0f, uy, 0f, 0f, 1f, cr, cg, cb)
            quad(x1, y0, z0, 0f, 0f, x0, y0, z0, ux, 0f, x0, y1, z0, ux, uy, x1, y1, z0, 0f, uy, 0f, 0f, -1f, cr, cg, cb)
            quad(x0, y0, z0, 0f, 0f, x0, y0, z1, uz, 0f, x0, y1, z1, uz, uy, x0, y1, z0, 0f, uy, -1f, 0f, 0f, cr, cg, cb)
            quad(x1, y0, z1, 0f, 0f, x1, y0, z0, uz, 0f, x1, y1, z0, uz, uy, x1, y1, z1, 0f, uy, 1f, 0f, 0f, cr, cg, cb)
            quad(x0, y1, z1, 0f, 0f, x1, y1, z1, ux, 0f, x1, y1, z0, ux, uz, x0, y1, z0, 0f, uz, 0f, 1f, 0f, cr, (cg * 1.05f).coerceAtMost(1f), cb)
            quad(x0, y0, z0, 0f, 0f, x1, y0, z0, ux, 0f, x1, y0, z1, ux, uz, x0, y0, z1, 0f, uz, 0f, -1f, 0f, cr, cg * 0.72f, cb)
        }

        fun slopedBox(
            cx: Float, y0: Float, y1: Float, cz: Float,
            hxBot: Float, hzBot: Float,
            hxTop: Float, hzTop: Float,
            zTopShift: Float,
            cr: Float, cg: Float, cb: Float,
            uvScale: Float = 0.45f
        ) {
            val xb0 = cx - hxBot; val xb1 = cx + hxBot
            val zb0 = cz - hzBot; val zb1 = cz + hzBot
            val xt0 = cx - hxTop; val xt1 = cx + hxTop
            val zt0 = cz + zTopShift - hzTop; val zt1 = cz + zTopShift + hzTop
            val u = (hxBot * 2f * uvScale).coerceAtLeast(0.5f)
            val vH = ((y1 - y0) * uvScale).coerceAtLeast(0.5f)
            // Front (+Z), Back (-Z), Left (-X), Right (+X), Top (+Y)
            quad(xb0, y0, zb1, 0f, 0f, xb1, y0, zb1, u, 0f, xt1, y1, zt1, u, vH, xt0, y1, zt1, 0f, vH, 0f, 0.45f, 0.89f, cr, cg, cb)
            quad(xb1, y0, zb0, 0f, 0f, xb0, y0, zb0, u, 0f, xt0, y1, zt0, u, vH, xt1, y1, zt0, 0f, vH, 0f, 0.45f, -0.89f, cr, cg, cb)
            quad(xb0, y0, zb0, 0f, 0f, xb0, y0, zb1, u, 0f, xt0, y1, zt1, u, vH, xt0, y1, zt0, 0f, vH, -0.96f, 0.28f, 0f, cr, cg, cb)
            quad(xb1, y0, zb1, 0f, 0f, xb1, y0, zb0, u, 0f, xt1, y1, zt0, u, vH, xt1, y1, zt1, 0f, vH, 0.96f, 0.28f, 0f, cr, cg, cb)
            quad(xt0, y1, zt1, 0f, 0f, xt1, y1, zt1, u, 0f, xt1, y1, zt0, u, u, xt0, y1, zt0, 0f, u, 0f, 1f, 0f, cr, (cg * 1.06f).coerceAtMost(1f), cb)
        }

        fun wheelCylinder(
            cx: Float, cy: Float, cz: Float,
            radius: Float, width: Float,
            cr: Float, cg: Float, cb: Float,
            segs: Int = 14
        ) {
            val x0 = cx - width * 0.5f
            val x1 = cx + width * 0.5f
            for (i in 0 until segs) {
                val a0 = (i.toFloat() / segs) * (PI.toFloat() * 2f)
                val a1 = ((i + 1).toFloat() / segs) * (PI.toFloat() * 2f)
                val y0 = cy + cos(a0) * radius; val z0 = cz + sin(a0) * radius
                val y1 = cy + cos(a1) * radius; val z1 = cz + sin(a1) * radius
                val ny = cos((a0 + a1) * 0.5f)
                val nz = sin((a0 + a1) * 0.5f)
                quad(x0, y0, z0, 0f, 0f, x1, y0, z0, 1f, 0f, x1, y1, z1, 1f, 1f, x0, y1, z1, 0f, 1f, 0f, ny, nz, cr, cg, cb)
                v(x0, cy, cz, -1f, 0f, 0f, cr, cg * 0.85f, cb, 0.5f, 0.5f)
                v(x0, y1, z1, -1f, 0f, 0f, cr, cg * 0.85f, cb, 1f, 0f)
                v(x0, y0, z0, -1f, 0f, 0f, cr, cg * 0.85f, cb, 0f, 0f)
                v(x1, cy, cz, 1f, 0f, 0f, cr, cg * 0.85f, cb, 0.5f, 0.5f)
                v(x1, y0, z0, 1f, 0f, 0f, cr, cg * 0.85f, cb, 0f, 0f)
                v(x1, y1, z1, 1f, 0f, 0f, cr, cg * 0.85f, cb, 1f, 0f)
            }
        }

        fun pitchedRoof(
            cx: Float, yBase: Float, cz: Float,
            hx: Float, height: Float, hz: Float,
            cr: Float, cg: Float, cb: Float,
            uvScale: Float = 0.42f
        ) {
            val x0 = cx - hx; val x1 = cx + hx
            val z0 = cz - hz; val z1 = cz + hz
            val topY = yBase + height
            val inv = 1f / sqrt(height * height + hx * hx)
            val snx = height * inv; val sny = hx * inv
            val uSpan = (sqrt(height * height + hx * hx) * uvScale).coerceAtLeast(1f)
            val vSpan = (hz * 2f * uvScale).coerceAtLeast(1f)
            quad(x0, yBase, z0, 0f, 0f, cx, topY, z0, 0f, uSpan, cx, topY, z1, vSpan, uSpan, x0, yBase, z1, vSpan, 0f, -snx, sny, 0f, cr, cg, cb)
            quad(cx, topY, z0, 0f, uSpan, x1, yBase, z0, 0f, 0f, x1, yBase, z1, vSpan, 0f, cx, topY, z1, vSpan, uSpan, snx, sny, 0f, cr, cg, cb)
            // Underside eaves closure
            quad(x0, yBase, z0, 0f, 0f, x1, yBase, z0, uSpan, 0f, x1, yBase, z1, uSpan, vSpan, x0, yBase, z1, 0f, vSpan, 0f, -1f, 0f, cr, cg * 0.55f, cb)
        }

        fun gableWallTriangles(
            cx: Float, yBase: Float, cz: Float,
            hx: Float, height: Float, hz: Float,
            cr: Float, cg: Float, cb: Float
        ) {
            val x0 = cx - hx; val x1 = cx + hx
            val z0 = cz - hz; val z1 = cz + hz
            val topY = yBase + height
            v(x0, yBase, z1, 0f, 0f, 1f, cr, cg * 0.90f, cb, 0f, 0f)
            v(x1, yBase, z1, 0f, 0f, 1f, cr, cg * 0.90f, cb, 2f, 0f)
            v(cx, topY, z1, 0f, 0f, 1f, cr, cg * 0.96f, cb, 1f, 1f)
            v(x1, yBase, z0, 0f, 0f, -1f, cr, cg * 0.90f, cb, 0f, 0f)
            v(x0, yBase, z0, 0f, 0f, -1f, cr, cg * 0.90f, cb, 2f, 0f)
            v(cx, topY, z0, 0f, 0f, -1f, cr, cg * 0.96f, cb, 1f, 1f)
        }

        fun catenaryCable(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            sag: Float, radius: Float, segs: Int,
            cr: Float, cg: Float, cb: Float
        ) {
            for (i in 0 until segs) {
                val t0 = i.toFloat() / segs
                val t1 = (i + 1).toFloat() / segs
                val ax = x0 + (x1 - x0) * t0
                val az = z0 + (z1 - z0) * t0
                val ay = y0 + (y1 - y0) * t0 - sag * 4f * t0 * (1f - t0)
                val bx = x0 + (x1 - x0) * t1
                val bz = z0 + (z1 - z0) * t1
                val by = y0 + (y1 - y0) * t1 - sag * 4f * t1 * (1f - t1)
                // Cross-ribbon cable visible from chase camera & slight angles
                quad(ax - radius, ay, az, 0f, 0f, ax + radius, ay, az, 1f, 0f, bx + radius, by, bz, 1f, 1f, bx - radius, by, bz, 0f, 1f, 0f, 1f, 0f, cr, cg, cb)
                quad(ax, ay - radius, az, 0f, 0f, ax, ay + radius, az, 1f, 0f, bx, by + radius, bz, 1f, 1f, bx, by - radius, bz, 0f, 1f, -1f, 0f, 0f, cr, cg, cb)
            }
        }

        fun build(): GpuMesh = GpuMesh(data.toFloatArray())
    }

    fun buildAll(): RoadSceneryMeshes = RoadSceneryMeshes(
        roadDeck = buildRoadDeck(),
        curbsAndShoulders = buildCurbsAndShoulders(),
        sedanCar = buildSedanCar(),
        motorcycle = buildMotorcycle(),
        villageHouse = buildVillageHouseLegacy(),
        cityBuilding = buildCityBuilding(),
        streetLight = buildStreetLight(),
        guardrail = buildGuardrail(),
        woodenFence = buildWoodenFence(),
        roadBarrier = buildRoadBarrier(),
        shippingContainer = buildShippingContainer(),
        tunnelArch = buildTunnelArch(),
        stonePillar = buildStonePillar(),
        detailedSedan = buildDetailedSedan(),
        detailedMotorcycle = buildDetailedMotorcycle(),
        cottageKit = buildCottageKit(),
        tallHouseKit = buildTallHouseKit(),
        villageShopKit = buildVillageShopKit(),
        courtyardWallKit = buildCourtyardWallKit(),
        utilityPoleKit = buildUtilityPoleKit(),
        lowLogObstacle = buildLowLogObstacle(),
        highBranchArch = buildHighBranchArch(),
        coinDisc = buildCoinDisc(),
        fernPatch = buildFernPatch()
    )

    private fun buildRoadDeck(): GpuMesh = Builder().apply {
        // Pure clean weathered dark asphalt — ZERO white lines, ZERO white curb streak bleed (cb = 0f everywhere)
        val half = ROAD_HALF_WIDTH
        val strips = 4
        val dz = SEGMENT_LENGTH / strips
        for (i in 0 until strips) {
            val z0 = i * dz
            val z1 = (i + 1) * dz
            val v0 = i.toFloat()
            val v1 = (i + 1).toFloat()
            quad(-half, 0f, z0, 0f, v0, -half + 0.85f, 0f, z0, 0.25f, v0, -half + 0.85f, 0f, z1, 0.25f, v1, -half, 0f, z1, 0f, v1, 0f, 1f, 0f, 1f, 0.78f, 0f)
            quad(-half + 0.85f, 0f, z0, 0.25f, v0, half - 0.85f, 0f, z0, 1.75f, v0, half - 0.85f, 0f, z1, 1.75f, v1, -half + 0.85f, 0f, z1, 0.25f, v1, 0f, 1f, 0f, 1f, 1.0f, 0f)
            quad(half - 0.85f, 0f, z0, 1.75f, v0, half, 0f, z0, 2.0f, v0, half, 0f, z1, 2.0f, v1, half - 0.85f, 0f, z1, 1.75f, v1, 0f, 1f, 0f, 1f, 0.78f, 0f)
        }
    }.build()

    private fun buildCurbsAndShoulders(): GpuMesh = Builder().apply {
        val len = SEGMENT_LENGTH
        for (side in intArrayOf(-1, 1)) {
            val curbIn = side * ROAD_HALF_WIDTH
            val curbOut = side * CURB_OUTER_X
            val curbCx = (curbIn + curbOut) * 0.5f
            val curbHx = (CURB_OUTER_X - ROAD_HALF_WIDTH) * 0.5f
            // Low, subtle weathered dark stone road edge (zero bright white edge strips!)
            box(curbCx, 0.032f, len * 0.5f, curbHx, 0.042f, len * 0.5f, 0.45f, 0.78f, 0.85f, uvScale = 0.28f)

            // Wide seamless roadside shoulder + gently rising jungle embankment (±95m eliminates all blue side gaps!)
            val bands = floatArrayOf(CURB_OUTER_X, 16.0f, 38.0f, SHOULDER_OUTER_X)
            val heights = floatArrayOf(0.015f, 0.08f, 1.35f, 4.40f)
            val uScale = floatArrayOf(0f, 2f, 5f, 11f)
            for (bi in 0 until bands.lastIndex) {
                val inner = side * bands[bi]
                val outer = side * bands[bi + 1]
                val xA = if (side < 0) outer else inner
                val xB = if (side < 0) inner else outer
                val yA = if (side < 0) heights[bi + 1] else heights[bi]
                val yB = if (side < 0) heights[bi] else heights[bi + 1]
                val uA = if (side < 0) uScale[bi + 1] else uScale[bi]
                val uB = if (side < 0) uScale[bi] else uScale[bi + 1]
                quad(xA, yA, 0f, uA, 0f, xB, yB, 0f, uB, 0f, xB, yB, len, uB, 4f, xA, yA, len, uA, 4f, 0f, 1f, 0f, 1f, 0.94f - bi * 0.05f, 0f)
            }
        }
    }.build()

    private fun buildDetailedSedan(): DetailedVehicleKit {
        val paint = Builder().apply {
            // Lower contoured chassis
            box(0f, 0.48f, 0f, 0.92f, 0.22f, 2.04f, 1f, 0.96f, 0f, 0.35f)
            // Sloped hood deck (+Z) & rear trunk (-Z)
            slopedBox(0f, 0.68f, 0.80f, 1.46f, 0.88f, 0.58f, 0.82f, 0.46f, -0.08f, 1f, 1.0f, 0f, 0.35f)
            slopedBox(0f, 0.68f, 0.82f, -1.52f, 0.88f, 0.52f, 0.82f, 0.42f, 0.08f, 1f, 0.98f, 0f, 0.35f)
            // Sculpted roof cap & pillars
            box(0f, 1.32f, -0.16f, 0.72f, 0.045f, 0.78f, 1f, 1.02f, 0f, 0.4f)
            // Flared wheel fender lips
            for (sx in floatArrayOf(-0.90f, 0.90f)) {
                box(sx, 0.50f, 1.24f, 0.06f, 0.16f, 0.42f, 1f, 0.88f, 0f)
                box(sx, 0.50f, -1.24f, 0.06f, 0.16f, 0.42f, 1f, 0.88f, 0f)
                // Side wing mirrors
                box(sx * 1.06f, 0.86f, 0.56f, 0.10f, 0.06f, 0.07f, 1f, 0.94f, 0f)
            }
        }.build()
        val trim = Builder().apply {
            // Sloped dark tinted cabin greenhouse / windshield / rear glass
            slopedBox(0f, 0.74f, 1.30f, -0.16f, 0.80f, 1.14f, 0.70f, 0.74f, -0.06f, 0.35f, 0.58f, 0.45f, 0.4f)
            // Front & rear matte dark bumpers + grille
            box(0f, 0.34f, 2.08f, 0.91f, 0.13f, 0.09f, 0.28f, 0.62f, 0.15f)
            box(0f, 0.34f, -2.08f, 0.91f, 0.13f, 0.09f, 0.28f, 0.62f, 0.15f)
            // Recessed matte grille
            box(0f, 0.54f, 2.05f, 0.46f, 0.10f, 0.04f, 0.20f, 0.45f, 0.1f)
            // 4 rubber tires + dark alloy hubcaps
            for (sx in floatArrayOf(-0.86f, 0.86f)) {
                for (sz in floatArrayOf(-1.24f, 1.24f)) {
                    wheelCylinder(sx, 0.32f, sz, 0.32f, 0.22f, 0.20f, 0.42f, 0.1f)
                    wheelCylinder(sx + (if (sx > 0) 0.04f else -0.04f), 0.32f, sz, 0.17f, 0.18f, 0.45f, 0.82f, 0.82f, segs = 10)
                }
            }
        }.build()
        val lights = Builder().apply {
            box(-0.62f, 0.60f, 2.07f, 0.16f, 0.06f, 0.03f, 1f, 0.92f, 0f)
            box(0.62f, 0.60f, 2.07f, 0.16f, 0.06f, 0.03f, 1f, 0.92f, 0f)
            box(-0.62f, 0.64f, -2.06f, 0.18f, 0.06f, 0.03f, 1f, 0.92f, 1f)
            box(0.62f, 0.64f, -2.06f, 0.18f, 0.06f, 0.03f, 1f, 0.92f, 1f)
        }.build()
        return DetailedVehicleKit(paint, trim, lights)
    }

    private fun buildDetailedMotorcycle(): DetailedVehicleKit {
        val paint = Builder().apply {
            // Curved fuel tank & side body fairings
            slopedBox(0f, 0.66f, 0.92f, 0.16f, 0.20f, 0.30f, 0.14f, 0.22f, -0.04f, 1f, 0.98f, 0f)
            // Front & rear mudguards over tires
            box(0f, 0.62f, 0.72f, 0.09f, 0.04f, 0.24f, 1f, 0.92f, 0f)
            box(0f, 0.62f, -0.70f, 0.09f, 0.04f, 0.24f, 1f, 0.92f, 0f)
            // Rear tail cowl
            box(0f, 0.78f, -0.58f, 0.14f, 0.07f, 0.18f, 1f, 0.94f, 0f)
        }.build()
        val trim = Builder().apply {
            // Tires & dark alloy rims
            wheelCylinder(0f, 0.30f, 0.68f, 0.30f, 0.13f, 0.18f, 0.40f, 0.1f)
            wheelCylinder(0f, 0.30f, 0.68f, 0.16f, 0.15f, 0.42f, 0.78f, 0.75f, segs = 10)
            wheelCylinder(0f, 0.30f, -0.68f, 0.30f, 0.14f, 0.18f, 0.40f, 0.1f)
            wheelCylinder(0f, 0.30f, -0.68f, 0.16f, 0.16f, 0.42f, 0.78f, 0.75f, segs = 10)
            // Frame, engine block & exhaust muffler
            box(0f, 0.50f, 0.02f, 0.16f, 0.18f, 0.46f, 0.30f, 0.60f, 0.2f)
            box(0.20f, 0.40f, -0.34f, 0.055f, 0.055f, 0.44f, 0.42f, 0.78f, 0.8f)
            // Padded matte saddle seat
            box(0f, 0.74f, -0.26f, 0.16f, 0.065f, 0.32f, 0.25f, 0.52f, 0.15f)
            // Dual front forks, handlebar & mirrors
            box(-0.08f, 0.68f, 0.56f, 0.03f, 0.36f, 0.03f, 0.42f, 0.78f, 0.75f)
            box(0.08f, 0.68f, 0.56f, 0.03f, 0.36f, 0.03f, 0.42f, 0.78f, 0.75f)
            box(0f, 1.06f, 0.46f, 0.38f, 0.028f, 0.028f, 0.28f, 0.62f, 0.2f)
            box(-0.34f, 1.18f, 0.46f, 0.055f, 0.035f, 0.02f, 0.30f, 0.65f, 0.3f)
            box(0.34f, 1.18f, 0.46f, 0.055f, 0.035f, 0.02f, 0.30f, 0.65f, 0.3f)
        }.build()
        val lights = Builder().apply {
            box(0f, 0.90f, 0.64f, 0.09f, 0.07f, 0.04f, 1f, 0.88f, 0f)
            box(0f, 0.77f, -0.78f, 0.08f, 0.045f, 0.03f, 1f, 0.90f, 1f)
        }.build()
        return DetailedVehicleKit(paint, trim, lights)
    }

    private fun buildCottageKit(): VillageHouseKit {
        val walls = Builder().apply {
            box(0f, 1.92f, 0f, 3.05f, 1.62f, 2.68f, 1f, 0.96f, 0.1f, 0.28f)
            gableWallTriangles(0f, 3.54f, 0f, 3.05f, 1.92f, 2.68f, 1f, 0.96f, 0.1f)
        }.build()
        val roof = Builder().apply {
            // Generous overhanging tiled pitched roof
            pitchedRoof(0f, 3.46f, 0f, 3.62f, 2.15f, 3.22f, 1f, 0.94f, 0.1f, uvScale = 0.45f)
            // Sloped wooden/tile porch awning facing road (-X)
            pitchedRoof(-3.55f, 2.28f, 0f, 0.75f, 0.45f, 1.38f, 1f, 0.88f, 0.2f, uvScale = 0.6f)
        }.build()
        val wood = Builder().apply {
            // Recessed timber front door & shutters
            box(-3.08f, 1.12f, 0f, 0.06f, 0.96f, 0.50f, 1f, 0.82f, 0.1f, 0.6f)
            // Window frames on road & camera sides
            for (wz in floatArrayOf(-1.45f, 1.45f)) {
                box(-3.08f, 1.90f, wz, 0.06f, 0.58f, 0.56f, 1f, 0.86f, 0.1f)
            }
            for (wx in floatArrayOf(-1.25f, 1.25f)) {
                box(wx, 1.90f, -2.72f, 0.58f, 0.58f, 0.06f, 1f, 0.86f, 0.1f)
            }
            // Porch support timber posts & vertical corner beams
            box(-3.98f, 1.18f, -1.10f, 0.09f, 1.14f, 0.09f, 1f, 0.84f, 0.1f)
            box(-3.98f, 1.18f, 1.10f, 0.09f, 1.14f, 0.09f, 1f, 0.84f, 0.1f)
            box(-3.04f, 1.92f, -2.66f, 0.12f, 1.62f, 0.12f, 1f, 0.80f, 0.1f)
            box(-3.04f, 1.92f, 2.66f, 0.12f, 1.62f, 0.12f, 1f, 0.80f, 0.1f)
            box(3.04f, 1.92f, -2.66f, 0.12f, 1.62f, 0.12f, 1f, 0.80f, 0.1f)
            box(3.04f, 1.92f, 2.66f, 0.12f, 1.62f, 0.12f, 1f, 0.80f, 0.1f)
            // Horizontal eave fascia beam
            box(0f, 3.48f, -2.70f, 3.12f, 0.11f, 0.10f, 1f, 0.82f, 0.1f)
        }.build()
        val stone = Builder().apply {
            // Heavy weathered stone foundation plinth + front doorstep
            box(0f, 0.24f, 0f, 3.22f, 0.24f, 2.86f, 1f, 0.88f, 0.1f, 0.35f)
            box(-3.55f, 0.12f, 0f, 0.65f, 0.12f, 1.32f, 1f, 0.82f, 0.1f, 0.45f)
            // Stone chimney with cap
            box(1.45f, 4.95f, -0.95f, 0.38f, 1.05f, 0.38f, 1f, 0.86f, 0.2f, 0.45f)
            box(1.45f, 6.04f, -0.95f, 0.46f, 0.10f, 0.46f, 1f, 0.76f, 0.2f)
        }.build()
        val lights = Builder().apply {
            box(-3.13f, 1.90f, -1.45f, 0.03f, 0.46f, 0.44f, 1f, 0.75f, 0f)
            box(-3.13f, 1.90f, 1.45f, 0.03f, 0.46f, 0.44f, 1f, 0.75f, 0f)
            box(-1.25f, 1.90f, -2.76f, 0.44f, 0.46f, 0.03f, 1f, 0.75f, 0f)
            box(1.25f, 1.90f, -2.76f, 0.44f, 0.46f, 0.03f, 1f, 0.75f, 0f)
        }.build()
        return VillageHouseKit(walls, roof, wood, stone, lights)
    }

    private fun buildTallHouseKit(): VillageHouseKit {
        val walls = Builder().apply {
            box(0f, 3.10f, 0f, 3.35f, 2.75f, 3.10f, 1f, 0.96f, 0.1f, 0.24f)
            gableWallTriangles(0f, 5.85f, 0f, 3.35f, 2.0f, 3.10f, 1f, 0.96f, 0.1f)
        }.build()
        val roof = Builder().apply {
            pitchedRoof(0f, 5.75f, 0f, 3.92f, 2.25f, 3.68f, 1f, 0.94f, 0.1f, uvScale = 0.42f)
            // Small balcony overhang roof
            pitchedRoof(-3.88f, 3.32f, 0f, 0.72f, 0.42f, 2.15f, 1f, 0.90f, 0.2f, uvScale = 0.55f)
        }.build()
        val wood = Builder().apply {
            // Balcony floor & railing facing road (-X)
            box(-3.85f, 3.15f, 0f, 0.58f, 0.10f, 2.05f, 1f, 0.84f, 0.1f)
            box(-4.36f, 3.65f, 0f, 0.06f, 0.42f, 2.05f, 1f, 0.86f, 0.1f)
            // Ground door + window frames across both floors
            box(-3.38f, 1.25f, 0f, 0.06f, 1.02f, 0.56f, 1f, 0.80f, 0.1f)
            for (fy in floatArrayOf(1.95f, 4.45f)) {
                for (wz in floatArrayOf(-1.60f, 1.60f)) {
                    box(-3.38f, fy, wz, 0.06f, 0.58f, 0.58f, 1f, 0.86f, 0.1f)
                }
                for (wx in floatArrayOf(-1.35f, 1.35f)) {
                    box(wx, fy, -3.14f, 0.58f, 0.58f, 0.06f, 1f, 0.86f, 0.1f)
                }
            }
        }.build()
        val stone = Builder().apply {
            box(0f, 0.26f, 0f, 3.52f, 0.26f, 3.28f, 1f, 0.88f, 0.1f, 0.35f)
            box(-1.5f, 7.25f, 1.1f, 0.40f, 1.05f, 0.40f, 1f, 0.85f, 0.2f)
        }.build()
        val lights = Builder().apply {
            box(-3.43f, 1.95f, -1.60f, 0.03f, 0.44f, 0.44f, 1f, 0.72f, 0f)
            box(-3.43f, 4.45f, 1.60f, 0.03f, 0.44f, 0.44f, 1f, 0.72f, 0f)
            box(-1.35f, 4.45f, -3.18f, 0.44f, 0.44f, 0.03f, 1f, 0.72f, 0f)
        }.build()
        return VillageHouseKit(walls, roof, wood, stone, lights)
    }

    private fun buildVillageShopKit(): VillageShopKit {
        val walls = Builder().apply {
            box(0f, 1.70f, 0f, 2.35f, 1.50f, 3.25f, 1f, 0.96f, 0.1f, 0.28f)
        }.build()
        val awning = Builder().apply {
            // Sloped corrugated awning canopy jutting toward the road (-X)
            slopedBox(-3.05f, 2.28f, 2.86f, 0f, 0.95f, 3.38f, 0.75f, 3.38f, 0f, 1f, 0.92f, 0.2f, 0.55f)
            // Flat rooftop overhang lip
            box(0f, 3.32f, 0f, 2.58f, 0.14f, 3.48f, 1f, 0.86f, 0.1f, 0.45f)
        }.build()
        val wood = Builder().apply {
            // Front counter ledge + awning posts + stacked market crates
            box(-2.62f, 0.96f, 0f, 0.36f, 0.08f, 2.65f, 1f, 0.88f, 0.1f)
            box(-3.65f, 1.24f, -2.95f, 0.08f, 1.16f, 0.08f, 1f, 0.82f, 0.1f)
            box(-3.65f, 1.24f, 2.95f, 0.08f, 1.16f, 0.08f, 1f, 0.82f, 0.1f)
            // Stacked wooden supply crates outside the shop
            box(-3.12f, 0.30f, -2.15f, 0.30f, 0.30f, 0.34f, 1f, 0.86f, 0.2f, 0.8f)
            box(-3.18f, 0.30f, -1.42f, 0.26f, 0.26f, 0.28f, 1f, 0.80f, 0.2f, 0.8f)
            box(-3.12f, 0.78f, -2.12f, 0.24f, 0.22f, 0.26f, 1f, 0.90f, 0.2f, 0.8f)
            // Small wooden signboard hanging under eaves
            box(-3.72f, 2.38f, 0f, 0.05f, 0.26f, 1.25f, 1f, 0.84f, 0.1f)
        }.build()
        val stone = Builder().apply {
            box(0f, 0.14f, 0f, 2.55f, 0.14f, 3.45f, 1f, 0.86f, 0.1f, 0.4f)
            box(-3.10f, 0.08f, 0f, 0.80f, 0.08f, 3.45f, 1f, 0.80f, 0.1f, 0.4f)
        }.build()
        val lights = Builder().apply {
            // Soft warm interior shop window glow & hanging porch bulb
            box(-2.38f, 1.68f, -1.1f, 0.03f, 0.56f, 0.88f, 1f, 0.65f, 0f)
            box(-2.38f, 1.68f, 1.1f, 0.03f, 0.56f, 0.88f, 1f, 0.65f, 0f)
            box(-3.35f, 2.26f, 0f, 0.08f, 0.08f, 0.08f, 1f, 0.85f, 0f)
        }.build()
        return VillageShopKit(walls, awning, wood, stone, lights)
    }

    private fun buildCourtyardWallKit(): CourtyardWallKit {
        // Low rural compound wall spanning 20m along a property line with a slatted gate opening
        val plaster = Builder().apply {
            box(0f, 0.68f, 4.0f, 0.18f, 0.62f, 3.9f, 1f, 0.92f, 0.1f, 0.35f)
            box(0f, 0.68f, 15.6f, 0.18f, 0.62f, 4.2f, 1f, 0.92f, 0.1f, 0.35f)
        }.build()
        val stoneCaps = Builder().apply {
            // Coping stones + solid gate pillars framing the wooden entrance gate (z in 8.1..11.2)
            box(0f, 1.35f, 4.0f, 0.24f, 0.07f, 3.95f, 1f, 0.84f, 0.1f, 0.4f)
            box(0f, 1.35f, 15.6f, 0.24f, 0.07f, 4.25f, 1f, 0.84f, 0.1f, 0.4f)
            for (pz in floatArrayOf(0.2f, 8.15f, 11.25f, 19.8f)) {
                box(0f, 0.92f, pz, 0.30f, 0.92f, 0.30f, 1f, 0.86f, 0.1f, 0.45f)
                box(0f, 1.89f, pz, 0.36f, 0.08f, 0.36f, 1f, 0.78f, 0.1f)
            }
        }.build()
        val woodGate = Builder().apply {
            // Slatted rustic timber courtyard gate
            for (k in 0..4) {
                val gz = 8.65f + k * 0.52f
                box(0f, 0.76f, gz, 0.045f, 0.62f, 0.16f, 1f, 0.86f, 0.1f)
            }
            box(0f, 0.46f, 9.70f, 0.07f, 0.07f, 1.32f, 1f, 0.78f, 0.1f)
            box(0f, 1.08f, 9.70f, 0.07f, 0.07f, 1.32f, 1f, 0.78f, 0.1f)
        }.build()
        return CourtyardWallKit(plaster, stoneCaps, woodGate)
    }

    private fun buildUtilityPoleKit(): UtilityPoleKit {
        // Wooden rural electric utility pole with ceramic cross-arm + sagging catenary power cables spanning 20m
        val pole = Builder().apply {
            box(0f, 3.85f, 0f, 0.12f, 3.85f, 0.12f, 1f, 0.86f, 0.1f, 0.35f)
            box(0f, 7.15f, 0f, 1.12f, 0.08f, 0.08f, 1f, 0.82f, 0.1f, 0.45f)
            box(0f, 6.55f, 0f, 0.86f, 0.07f, 0.07f, 1f, 0.78f, 0.1f, 0.45f)
            // Small transformer drum
            wheelCylinder(0.28f, 6.10f, 0f, 0.20f, 0.42f, 0.55f, 0.62f, 0.4f, segs = 10)
            // Insulator pegs
            for (ix in floatArrayOf(-0.92f, 0f, 0.92f)) {
                box(ix, 7.30f, 0f, 0.045f, 0.11f, 0.045f, 0.7f, 0.8f, 0.8f)
            }
        }.build()
        val cables = Builder().apply {
            for (ix in floatArrayOf(-0.92f, 0f, 0.92f)) {
                catenaryCable(ix, 7.36f, 0f, ix, 7.36f, SEGMENT_LENGTH, sag = 0.78f, radius = 0.022f, segs = 10, cr = 0.12f, cg = 0.25f, cb = 0.1f)
            }
            catenaryCable(-0.68f, 6.62f, 0f, -0.68f, 6.62f, SEGMENT_LENGTH, sag = 0.92f, radius = 0.018f, segs = 10, cr = 0.12f, cg = 0.22f, cb = 0.1f)
            catenaryCable(0.68f, 6.62f, 0f, 0.68f, 6.62f, SEGMENT_LENGTH, sag = 0.92f, radius = 0.018f, segs = 10, cr = 0.12f, cg = 0.22f, cb = 0.1f)
        }.build()
        return UtilityPoleKit(pole, cables)
    }

    private fun buildSedanCar(): LitPropMesh {
        val kit = buildDetailedSedan()
        return LitPropMesh(kit.paintBody, kit.lights)
    }

    private fun buildMotorcycle(): LitPropMesh {
        val kit = buildDetailedMotorcycle()
        return LitPropMesh(kit.paintBody, kit.lights)
    }

    private fun buildVillageHouseLegacy(): LitPropMesh {
        val kit = buildCottageKit()
        return LitPropMesh(
            GpuMesh.merge(kit.walls, kit.roof, kit.woodTrim, kit.stoneBase),
            kit.lights
        )
    }

    private fun buildCityBuilding(): LitPropMesh {
        val body = Builder().apply {
            box(0f, 7.5f, 0f, 3.2f, 7.5f, 3.2f, 1f, 0.94f, 0.25f, 0.22f)
            box(0f, 3.2f, 0f, 3.55f, 0.22f, 3.55f, 0.35f, 0.80f, 0.7f, 0.3f)
            box(0f, 15.2f, 0f, 3.35f, 0.35f, 3.35f, 0.35f, 0.78f, 0.6f)
            box(0.8f, 16.0f, -0.6f, 1.0f, 0.85f, 1.1f, 0.3f, 0.75f, 0.4f)
        }.build()
        val lights = Builder().apply {
            val floors = floatArrayOf(5.0f, 7.2f, 9.4f, 11.6f, 13.6f)
            for ((fi, fy) in floors.withIndex()) {
                val colorFlag = if (fi % 2 == 0) 0f else 1f
                box(-3.24f, fy, -1.6f, 0.04f, 0.42f, 0.78f, 1f, 0.88f, colorFlag)
                box(-3.24f, fy, 1.4f, 0.04f, 0.42f, 0.78f, 1f, 0.88f, 1f - colorFlag)
                box(-1.35f, fy, -3.24f, 0.82f, 0.42f, 0.04f, 1f, 0.88f, colorFlag)
                box(1.35f, fy, -3.24f, 0.82f, 0.42f, 0.04f, 1f, 0.88f, 1f - colorFlag)
            }
            box(-3.65f, 8.2f, 0f, 0.14f, 3.4f, 0.34f, 1f, 0.90f, 1f)
            box(-3.25f, 1.6f, 0f, 0.04f, 1.15f, 2.3f, 1f, 0.82f, 0f)
        }.build()
        return LitPropMesh(body, lights)
    }

    private fun buildStreetLight(): LitPropMesh {
        val body = Builder().apply {
            box(0f, 3.4f, 0f, 0.085f, 3.4f, 0.085f, 0.45f, 0.85f, 0.6f)
            box(0.88f, 6.72f, 0f, 0.92f, 0.065f, 0.065f, 0.45f, 0.88f, 0.6f)
            box(1.66f, 6.62f, 0f, 0.26f, 0.09f, 0.16f, 0.35f, 0.80f, 0.5f)
        }.build()
        val lights = Builder().apply {
            box(1.66f, 6.48f, 0f, 0.22f, 0.045f, 0.13f, 1f, 0.85f, 0f)
        }.build()
        return LitPropMesh(body, lights)
    }

    private fun buildGuardrail(): GpuMesh = Builder().apply {
        box(0f, 0.62f, SEGMENT_LENGTH * 0.5f, 0.07f, 0.15f, SEGMENT_LENGTH * 0.5f, 0.42f, 0.86f, 0.65f, 0.3f)
        var z = 2f
        while (z < SEGMENT_LENGTH) {
            box(0.06f, 0.38f, z, 0.06f, 0.38f, 0.07f, 0.35f, 0.72f, 0.6f)
            z += 4f
        }
    }.build()

    private fun buildWoodenFence(): GpuMesh = Builder().apply {
        box(0f, 0.42f, SEGMENT_LENGTH * 0.5f, 0.045f, 0.055f, SEGMENT_LENGTH * 0.5f, 1f, 0.86f, 0.1f, 0.45f)
        box(0f, 0.86f, SEGMENT_LENGTH * 0.5f, 0.045f, 0.055f, SEGMENT_LENGTH * 0.5f, 1f, 0.92f, 0.1f, 0.45f)
        var z = 1.5f
        while (z < SEGMENT_LENGTH) {
            box(0f, 0.52f, z, 0.075f, 0.52f, 0.075f, 1f, 0.82f, 0.1f)
            z += 3.33f
        }
    }.build()

    private fun buildRoadBarrier(): LitPropMesh {
        // Grounded dark weathered stone/concrete highway bollard (NO glaring white block!)
        val body = Builder().apply {
            box(0f, 0.18f, 0f, 0.46f, 0.18f, 0.42f, 0.48f, 0.80f, 0.65f, 0.55f)
            slopedBox(0f, 0.36f, 0.92f, 0f, 0.36f, 0.34f, 0.24f, 0.24f, 0f, 0.55f, 0.86f, 0.45f, 0.6f)
            box(0f, 1.06f, 0f, 0.18f, 0.14f, 0.18f, 0.40f, 0.78f, 0.65f, 0.6f)
        }.build()
        val lights = Builder().apply {
            // Restrained amber reflector band facing oncoming runner (-Z)
            box(0f, 0.72f, -0.31f, 0.22f, 0.055f, 0.02f, 1f, 0.72f, 0f)
        }.build()
        return LitPropMesh(body, lights)
    }

    private fun buildShippingContainer(): GpuMesh = Builder().apply {
        box(0f, 1.38f, 0f, 1.25f, 1.38f, 3.05f, 1f, 0.92f, 0.35f, 0.35f)
    }.build()

    private fun buildTunnelArch(): LitPropMesh {
        val body = Builder().apply {
            box(-5.3f, 3.8f, 0f, 0.55f, 3.8f, 0.75f, 0.5f, 0.84f, 0.6f)
            box(5.3f, 3.8f, 0f, 0.55f, 3.8f, 0.75f, 0.5f, 0.84f, 0.6f)
            box(0f, 7.6f, 0f, 5.85f, 0.55f, 0.82f, 0.45f, 0.88f, 0.65f)
        }.build()
        val lights = Builder().apply {
            box(0f, 7.0f, 0f, 2.2f, 0.07f, 0.20f, 1f, 0.78f, 0f)
            box(-4.72f, 3.6f, 0f, 0.05f, 0.48f, 0.18f, 1f, 0.78f, 1f)
            box(4.72f, 3.6f, 0f, 0.05f, 0.48f, 0.18f, 1f, 0.78f, 1f)
        }.build()
        return LitPropMesh(body, lights)
    }

    private fun buildStonePillar(): LitPropMesh {
        val body = Builder().apply {
            box(0f, 0.42f, 0f, 0.78f, 0.42f, 0.78f, 0.55f, 0.84f, 0.6f)
            box(0f, 2.65f, 0f, 0.52f, 1.95f, 0.52f, 0.65f, 0.90f, 0.5f)
            box(0f, 4.78f, 0f, 0.74f, 0.26f, 0.74f, 0.55f, 0.94f, 0.65f)
        }.build()
        val lights = Builder().apply {
            box(0f, 5.20f, 0f, 0.18f, 0.18f, 0.18f, 1f, 0.78f, 0f)
        }.build()
        return LitPropMesh(body, lights)
    }

    private fun buildLowLogObstacle(): GpuMesh = Builder().apply {
        // Thick fallen mossy jungle log spanning one lane (height ~0.58m, jumpable!)
        wheelCylinder(0f, 0.28f, 0f, radius = 0.28f, width = 1.92f, cr = 1f, cg = 0.92f, cb = 0.1f, segs = 12)
        // Mossy end caps / support root wedges
        box(-0.88f, 0.14f, -0.06f, 0.14f, 0.14f, 0.30f, 0.72f, 0.80f, 0.35f)
        box(0.88f, 0.14f, 0.06f, 0.14f, 0.14f, 0.30f, 0.72f, 0.80f, 0.35f)
    }.build()

    private fun buildHighBranchArch(): LitPropMesh {
        // Twin timber posts + overhanging beam at y = 1.15m..1.85m (clearly SLIDE under!)
        val body = Builder().apply {
            box(-1.02f, 1.05f, 0f, 0.12f, 1.05f, 0.12f, 1f, 0.88f, 0.1f, 0.4f)
            box(1.02f, 1.05f, 0f, 0.12f, 1.05f, 0.12f, 1f, 0.88f, 0.1f, 0.4f)
            // Heavy overhanging timber branch crossbeam leaving generous 1.08m clearance below
            box(0f, 1.46f, 0f, 1.16f, 0.34f, 0.22f, 1f, 0.94f, 0.1f, 0.45f)
        }.build()
        val lights = Builder().apply {
            // Warm subtle chevron warning marker along lower edge so players read "SLIDE!" instantly
            box(-0.62f, 1.16f, -0.23f, 0.18f, 0.055f, 0.02f, 1f, 0.85f, 0f)
            box(0f, 1.16f, -0.23f, 0.18f, 0.055f, 0.02f, 1f, 0.85f, 0f)
            box(0.62f, 1.16f, -0.23f, 0.18f, 0.055f, 0.02f, 1f, 0.85f, 0f)
        }.build()
        return LitPropMesh(body, lights)
    }

    private fun buildCoinDisc(): GpuMesh = Builder().apply {
        // High-craft beveled metallic gold coin with recessed faces, raised outer rim,
        // milled edge ridges, and exact circular UVs centered on the embossed forest emblem.
        val segs = 28
        val rOuter = 0.30f
        val rInner = 0.235f
        val rBevel = 0.278f
        val halfT = 0.052f
        val faceZ = 0.036f
        val rimPeakZ = 0.058f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (PI.toFloat() * 2f)
            val a1 = ((i + 1).toFloat() / segs) * (PI.toFloat() * 2f)
            val ca0 = cos(a0); val sa0 = sin(a0)
            val ca1 = cos(a1); val sa1 = sin(a1)
            val midA = (a0 + a1) * 0.5f
            val nmx = cos(midA); val nmy = sin(midA)

            // Normalized circular UVs (0..1) so embossed emblem centers perfectly
            val uIn0 = 0.5f + ca0 * 0.38f; val vIn0 = 0.5f - sa0 * 0.38f
            val uIn1 = 0.5f + ca1 * 0.38f; val vIn1 = 0.5f - sa1 * 0.38f
            val uBev0 = 0.5f + ca0 * 0.46f; val vBev0 = 0.5f - sa0 * 0.46f
            val uBev1 = 0.5f + ca1 * 0.46f; val vBev1 = 0.5f - sa1 * 0.46f
            val uOut0 = 0.5f + ca0 * 0.50f; val vOut0 = 0.5f - sa0 * 0.50f
            val uOut1 = 0.5f + ca1 * 0.50f; val vOut1 = 0.5f - sa1 * 0.50f

            // Subtle milled coin flute modulation on the outer cylindrical edge
            val flute = if (i % 2 == 0) 1.015f else 0.985f
            val rRim = rOuter * flute

            // Front (+Z) recessed inner emblem face
            v(0f, 0f, faceZ, 0f, 0f, 1f, 1f, 1.0f, 0.0f, 0.5f, 0.5f)
            v(ca0 * rInner, sa0 * rInner, faceZ, 0f, 0f, 1f, 1f, 0.92f, 0.0f, uIn0, vIn0)
            v(ca1 * rInner, sa1 * rInner, faceZ, 0f, 0f, 1f, 1f, 0.92f, 0.0f, uIn1, vIn1)

            // Front inner bevel step climbing to raised rim lip
            quad(
                ca0 * rInner, sa0 * rInner, faceZ, uIn0, vIn0,
                ca0 * rBevel, sa0 * rBevel, rimPeakZ, uBev0, vBev0,
                ca1 * rBevel, sa1 * rBevel, rimPeakZ, uBev1, vBev1,
                ca1 * rInner, sa1 * rInner, faceZ, uIn1, vIn1,
                -nmx * 0.48f, -nmy * 0.48f, 0.88f, 1f, 0.94f, 0.08f
            )
            // Front outer bevel tapering smoothly into cylindrical milled edge
            quad(
                ca0 * rBevel, sa0 * rBevel, rimPeakZ, uBev0, vBev0,
                ca0 * rRim, sa0 * rRim, halfT * 0.82f, uOut0, vOut0,
                ca1 * rRim, sa1 * rRim, halfT * 0.82f, uOut1, vOut1,
                ca1 * rBevel, sa1 * rBevel, rimPeakZ, uBev1, vBev1,
                nmx * 0.46f, nmy * 0.46f, 0.89f, 1f, 1.0f, 0.14f
            )

            // Back (-Z) recessed inner emblem face (mirrored U so emblem reads correctly from behind too)
            v(0f, 0f, -faceZ, 0f, 0f, -1f, 1f, 1.0f, 0.0f, 0.5f, 0.5f)
            v(ca1 * rInner, sa1 * rInner, -faceZ, 0f, 0f, -1f, 1f, 0.92f, 0.0f, 1f - uIn1, vIn1)
            v(ca0 * rInner, sa0 * rInner, -faceZ, 0f, 0f, -1f, 1f, 0.92f, 0.0f, 1f - uIn0, vIn0)

            // Back inner bevel step
            quad(
                ca1 * rInner, sa1 * rInner, -faceZ, 1f - uIn1, vIn1,
                ca1 * rBevel, sa1 * rBevel, -rimPeakZ, 1f - uBev1, vBev1,
                ca0 * rBevel, sa0 * rBevel, -rimPeakZ, 1f - uBev0, vBev0,
                ca0 * rInner, sa0 * rInner, -faceZ, 1f - uIn0, vIn0,
                -nmx * 0.48f, -nmy * 0.48f, -0.88f, 1f, 0.94f, 0.08f
            )
            // Back outer bevel
            quad(
                ca1 * rBevel, sa1 * rBevel, -rimPeakZ, 1f - uBev1, vBev1,
                ca1 * rRim, sa1 * rRim, -halfT * 0.82f, 1f - uOut1, vOut1,
                ca0 * rRim, sa0 * rRim, -halfT * 0.82f, 1f - uOut0, vOut0,
                ca0 * rBevel, sa0 * rBevel, -rimPeakZ, 1f - uBev0, vBev0,
                nmx * 0.46f, nmy * 0.46f, -0.89f, 1f, 1.0f, 0.14f
            )

            // Thick milled outer coin rim band catching gold specular highlights as it spins
            val uEdge0 = (0.5f + ca0 * 0.44f).coerceIn(0f, 1f)
            val vEdge0 = (0.5f - sa0 * 0.44f).coerceIn(0f, 1f)
            val uEdge1 = (0.5f + ca1 * 0.44f).coerceIn(0f, 1f)
            val vEdge1 = (0.5f - sa1 * 0.44f).coerceIn(0f, 1f)
            quad(
                ca0 * rRim, sa0 * rRim, -halfT * 0.82f, uEdge0, vEdge0,
                ca0 * rRim, sa0 * rRim, halfT * 0.82f, uEdge0, vEdge0,
                ca1 * rRim, sa1 * rRim, halfT * 0.82f, uEdge1, vEdge1,
                ca1 * rRim, sa1 * rRim, -halfT * 0.82f, uEdge1, vEdge1,
                nmx, nmy, 0f, 1f, 0.92f, 0.22f
            )
        }
    }.build()

    private fun buildFernPatch(): GpuMesh = Builder().apply {
        // Crossed arching jungle fern cards rendered with alpha-cutout pure green fern texture
        for (k in 0 until 3) {
            val ang = k * (PI.toFloat() / 3f) + 0.2f
            val ca = cos(ang); val sa = sin(ang)
            val hw = 0.85f
            val h = 1.25f
            quad(
                -hw * ca, 0f, -hw * sa, 0f, 1f,
                hw * ca, 0f, hw * sa, 1f, 1f,
                hw * 0.9f * ca + 0.24f * (-sa), h, hw * 0.9f * sa + 0.24f * ca, 1f, 0f,
                -hw * 0.9f * ca + 0.24f * (-sa), h, -hw * 0.9f * sa + 0.24f * ca, 0f, 0f,
                0f, 1f, 0f, 1f, 0.96f, 0f
            )
        }
    }.build()
}
