package com.example.game.renderer

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

data class RunnerPoseAngles(
    val hipY: Float,
    val torsoLeanDeg: Float,
    val torsoTwistDeg: Float,
    val leftShoulderDeg: Float,
    val leftElbowDeg: Float,
    val rightShoulderDeg: Float,
    val rightElbowDeg: Float,
    val leftHipDeg: Float,
    val leftKneeDeg: Float,
    val rightHipDeg: Float,
    val rightKneeDeg: Float,
    val packBobY: Float,
    val packSwayDeg: Float
)

/**
 * Pure kinematics solver for the original small hooded runner moving AWAY from the camera
 * toward +Z with +Y up.
 *
 * OpenGL right-hand rotation around +X (which points screen-left from behind the runner):
 *   y' = y * cos(a) - z * sin(a)
 *   z' = y * sin(a) + z * cos(a)
 *
 * Enforcing:
 * - torsoLeanDeg > 0f  (subtle forward athletic lean into the run)
 * - elbowDeg     < 0f  (forearms bend forward toward +Z)
 * - kneeDeg     >= 0f  (shins bend backward so heels kick up toward the camera)
 */
object YoungRunnerKinematics {
    const val BASE_HIP_Y = 0.60f
    const val THIGH_LEN = 0.28f
    const val SHIN_LEN = 0.28f
    const val SOLE_OFFSET_Y = -0.04f

    fun solve(runCycle: Float, isDying: Boolean, deathProgress: Float): RunnerPoseAngles {
        return solve(
            runCycle = runCycle,
            isDying = isDying,
            deathProgress = deathProgress,
            isJumping = false,
            isSliding = false,
            slideProgress = 0f
        )
    }

    fun solve(
        runCycle: Float,
        isDying: Boolean,
        deathProgress: Float,
        isJumping: Boolean,
        isSliding: Boolean,
        slideProgress: Float
    ): RunnerPoseAngles {
        if (isDying) {
            val p = deathProgress.coerceIn(0f, 1f)
            return RunnerPoseAngles(
                hipY = (BASE_HIP_Y - p * 0.40f).coerceAtLeast(0.18f),
                torsoLeanDeg = 16f + p * 68f,
                torsoTwistDeg = p * 12f,
                leftShoulderDeg = -32f - p * 28f,
                leftElbowDeg = -45f,
                rightShoulderDeg = -20f - p * 35f,
                rightElbowDeg = -40f,
                leftHipDeg = 22f,
                leftKneeDeg = 32f,
                rightHipDeg = -18f,
                rightKneeDeg = 24f,
                packBobY = 0f,
                packSwayDeg = p * 2f
            )
        }

        if (isSliding) {
            // Low athletic slide/duck under overhanging vines & branches
            val wave = sin(slideProgress * PI.toFloat()).coerceIn(0f, 1f)
            return RunnerPoseAngles(
                hipY = BASE_HIP_Y - 0.28f * wave - 0.08f,
                torsoLeanDeg = -26f * wave + 12f * (1f - wave),
                torsoTwistDeg = 5f,
                leftShoulderDeg = 22f,
                leftElbowDeg = -70f,
                rightShoulderDeg = -18f,
                rightElbowDeg = -78f,
                leftHipDeg = -64f,
                leftKneeDeg = 18f,
                rightHipDeg = -22f,
                rightKneeDeg = 82f,
                packBobY = 0f,
                packSwayDeg = 0f
            )
        }

        if (isJumping) {
            // Dynamic tucked athletic jump with pumped arms
            return RunnerPoseAngles(
                hipY = BASE_HIP_Y + 0.08f,
                torsoLeanDeg = 22f,
                torsoTwistDeg = 4f,
                leftShoulderDeg = -54f,
                leftElbowDeg = -96f,
                rightShoulderDeg = 28f,
                rightElbowDeg = -92f,
                leftHipDeg = -52f,
                leftKneeDeg = 76f,
                rightHipDeg = 18f,
                rightKneeDeg = 48f,
                packBobY = 0.004f,
                packSwayDeg = 0f
            )
        }

        val stride = sin(runCycle)
        val oppStride = -stride
        val bounce = abs(cos(runCycle)) * 0.044f

        val rightHip = -stride * 38f
        val leftHip = -oppStride * 38f

        val rightBackDrive = max(0f, -cos(runCycle - 0.55f))
        val leftBackDrive = max(0f, -cos(runCycle + PI.toFloat() - 0.55f))
        val rightKnee = 12f + rightBackDrive * 68f
        val leftKnee = 12f + leftBackDrive * 68f

        val rightShoulder = stride * 32f - 6f
        val leftShoulder = oppStride * 32f - 6f

        val rightElbow = -84f - max(0f, -stride) * 18f
        val leftElbow = -84f - max(0f, -oppStride) * 18f

        return RunnerPoseAngles(
            hipY = BASE_HIP_Y + bounce,
            torsoLeanDeg = 15f + abs(stride) * 2.2f,
            torsoTwistDeg = stride * 5.2f,
            leftShoulderDeg = leftShoulder,
            leftElbowDeg = leftElbow,
            rightShoulderDeg = rightShoulder,
            rightElbowDeg = rightElbow,
            leftHipDeg = leftHip,
            leftKneeDeg = leftKnee,
            rightHipDeg = rightHip,
            rightKneeDeg = rightKnee,
            // Tightly torso-locked backpack (tiny realistic vertical cushion, ZERO clipping!)
            packBobY = sin(runCycle * 2f - 0.45f) * 0.005f,
            packSwayDeg = cos(runCycle) * 0.8f
        )
    }
}

data class YoungRunnerMeshes(
    val torso: GpuMesh,
    val hoodHead: GpuMesh,
    val backpack: GpuMesh,
    val upperArm: GpuMesh,
    val forearmHand: GpuMesh,
    val thigh: GpuMesh,
    val shinShoe: GpuMesh,
    val jointSphere: GpuMesh,
    val scarf: GpuMesh,
    val crest: GpuMesh
) {
    fun uploadToGpu() {
        torso.uploadToGpu()
        hoodHead.uploadToGpu()
        backpack.uploadToGpu()
        upperArm.uploadToGpu()
        forearmHand.uploadToGpu()
        thigh.uploadToGpu()
        shinShoe.uploadToGpu()
        jointSphere.uploadToGpu()
        scarf.uploadToGpu()
        crest.uploadToGpu()
    }
}

/**
 * Procedural smooth-lofted meshes for an original small hooded traveller (~1.40m compact youthful
 * proportions: oversized draped hood, slouchy hoodie folds & cuffs, compact rounded canvas pack,
 * dark trousers, grounded running sneakers).
 *
 * Color channel convention for uMode == 5 in ShaderProgram:
 *   r > 0.55 => uPrimaryColor (hoodie jacket / trousers / pack body)
 *   r <= 0.55 => uSecondaryColor (hood lining / trim / backpack leather straps / hands / shoe midsole)
 *   b > 0.85 => uRimColor (subtle brass buckle / crest)
 */
object YoungRunnerMeshFactory {

    private data class Ring(
        val cx: Float,
        val cy: Float,
        val cz: Float,
        val rx: Float,
        val rz: Float,
        val v: Float,
        val shade: Float = 1f,
        val r: Float = 1f,
        val b: Float = 0f,
        val crease: Float = 0f
    )

    private class Builder {
        private val data = ArrayList<Float>(3584)

        private fun vert(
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

        fun loft(rings: List<Ring>, segs: Int, closeBottom: Boolean = true, closeTop: Boolean = true) {
            if (rings.size < 2) return
            val pos = Array(rings.size) { Array(segs + 1) { FloatArray(3) } }
            val nrm = Array(rings.size) { Array(segs + 1) { FloatArray(3) } }

            for (ri in rings.indices) {
                val rg = rings[ri]
                val next = rings[(ri + 1).coerceAtMost(rings.lastIndex)]
                val prev = rings[(ri - 1).coerceAtLeast(0)]
                val dy = (next.cy - prev.cy).takeIf { abs(it) > 1e-4f } ?: 0.1f
                val dr = ((next.rx - prev.rx) + (next.rz - prev.rz)) * 0.5f
                val slope = -dr / dy
                for (si in 0..segs) {
                    val th = (si.toFloat() / segs) * (PI.toFloat() * 2f)
                    val fold = if (rg.crease > 0f) {
                        1f + rg.crease * sin(th * 6f + ri * 0.85f) + rg.crease * 0.48f * cos(th * 4f - ri * 0.6f)
                    } else 1f
                    pos[ri][si][0] = rg.cx + cos(th) * rg.rx * fold
                    pos[ri][si][1] = rg.cy
                    pos[ri][si][2] = rg.cz + sin(th) * rg.rz * fold

                    var nx = cos(th) / max(rg.rx, 0.01f)
                    var nz = sin(th) / max(rg.rz, 0.01f)
                    var ny = slope * 0.68f
                    val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
                    nrm[ri][si][0] = nx / len
                    nrm[ri][si][1] = ny / len
                    nrm[ri][si][2] = nz / len
                }
            }

            for (ri in 0 until rings.lastIndex) {
                val r0 = rings[ri]
                val r1 = rings[ri + 1]
                for (si in 0 until segs) {
                    val u0 = si.toFloat() / segs
                    val u1 = (si + 1).toFloat() / segs
                    tri(pos[ri][si], nrm[ri][si], r0, u0, r0.v, pos[ri + 1][si], nrm[ri + 1][si], r1, u0, r1.v, pos[ri + 1][si + 1], nrm[ri + 1][si + 1], r1, u1, r1.v)
                    tri(pos[ri][si], nrm[ri][si], r0, u0, r0.v, pos[ri + 1][si + 1], nrm[ri + 1][si + 1], r1, u1, r1.v, pos[ri][si + 1], nrm[ri][si + 1], r0, u1, r0.v)
                }
            }

            if (closeBottom) {
                val r0 = rings.first()
                val c = floatArrayOf(r0.cx, r0.cy, r0.cz)
                val dn = floatArrayOf(0f, -1f, 0f)
                for (si in 0 until segs) {
                    tri(c, dn, r0, 0.5f, r0.v, pos[0][si + 1], dn, r0, 1f, r0.v, pos[0][si], dn, r0, 0f, r0.v)
                }
            }
            if (closeTop) {
                val r1 = rings.last()
                val li = rings.lastIndex
                val c = floatArrayOf(r1.cx, r1.cy, r1.cz)
                val up = floatArrayOf(0f, 1f, 0f)
                for (si in 0 until segs) {
                    tri(c, up, r1, 0.5f, r1.v, pos[li][si], up, r1, 0f, r1.v, pos[li][si + 1], up, r1, 1f, r1.v)
                }
            }
        }

        private fun tri(
            p1: FloatArray, n1: FloatArray, r1: Ring, u1: Float, v1: Float,
            p2: FloatArray, n2: FloatArray, r2: Ring, u2: Float, v2: Float,
            p3: FloatArray, n3: FloatArray, r3: Ring, u3: Float, v3: Float
        ) {
            vert(p1[0], p1[1], p1[2], n1[0], n1[1], n1[2], r1.r, r1.shade, r1.b, u1, v1)
            vert(p2[0], p2[1], p2[2], n2[0], n2[1], n2[2], r2.r, r2.shade, r2.b, u2, v2)
            vert(p3[0], p3[1], p3[2], n3[0], n3[1], n3[2], r3.r, r3.shade, r3.b, u3, v3)
        }

        fun box(
            cx: Float, cy: Float, cz: Float,
            hx: Float, hy: Float, hz: Float,
            cr: Float, cg: Float, cb: Float
        ) {
            val x0 = cx - hx; val x1 = cx + hx
            val y0 = cy - hy; val y1 = cy + hy
            val z0 = cz - hz; val z1 = cz + hz
            fun face(
                ax: Float, ay: Float, az: Float,
                bx: Float, by: Float, bz: Float,
                cxp: Float, cyp: Float, czp: Float,
                dx: Float, dy: Float, dz: Float,
                nx: Float, ny: Float, nz: Float
            ) {
                vert(ax, ay, az, nx, ny, nz, cr, cg, cb, 0f, 0f)
                vert(bx, by, bz, nx, ny, nz, cr, cg, cb, 1f, 0f)
                vert(cxp, cyp, czp, nx, ny, nz, cr, cg, cb, 1f, 1f)
                vert(ax, ay, az, nx, ny, nz, cr, cg, cb, 0f, 0f)
                vert(cxp, cyp, czp, nx, ny, nz, cr, cg, cb, 1f, 1f)
                vert(dx, dy, dz, nx, ny, nz, cr, cg, cb, 0f, 1f)
            }
            face(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f)
            face(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f)
            face(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f)
            face(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f)
            face(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f)
            face(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f)
        }

        fun build(): GpuMesh = GpuMesh(data.toFloatArray())
    }

    fun buildAll(): YoungRunnerMeshes = YoungRunnerMeshes(
        torso = buildHoodieTorso(),
        hoodHead = buildOversizedHood(),
        backpack = buildCompactBackpack(),
        upperArm = buildUpperArm(),
        forearmHand = buildForearmAndHand(),
        thigh = buildThigh(),
        shinShoe = buildShinAndRunningShoe(),
        jointSphere = buildOvalJointSphere(),
        scarf = buildScarf(),
        crest = buildCrest()
    )

    private fun buildHoodieTorso(): GpuMesh = Builder().apply {
        // Slightly boxy/oversized heavy fleece hoodie draping softly over the waist
        loft(
            listOf(
                Ring(0f, -0.08f, -0.015f, 0.168f, 0.125f, 0.0f, shade = 0.68f, r = 1f, crease = 0.07f),
                Ring(0f, -0.01f, -0.006f, 0.165f, 0.126f, 0.16f, shade = 0.80f, r = 1f, crease = 0.065f),
                Ring(0f, 0.10f, 0.008f, 0.158f, 0.124f, 0.36f, shade = 0.94f, r = 1f, crease = 0.055f),
                Ring(0f, 0.24f, 0.012f, 0.172f, 0.132f, 0.60f, shade = 1.00f, r = 1f, crease = 0.044f),
                Ring(0f, 0.36f, 0.008f, 0.194f, 0.132f, 0.82f, shade = 1.04f, r = 1f, crease = 0.036f),
                Ring(0f, 0.44f, 0.000f, 0.166f, 0.114f, 0.94f, shade = 0.92f, r = 1f, crease = 0.028f),
                Ring(0f, 0.48f, -0.005f, 0.108f, 0.095f, 1.0f, shade = 0.72f, r = 0.35f)
            ),
            segs = 20
        )
        // Thick bunching cowl / collar seam at the base of the oversized hood
        loft(
            listOf(
                Ring(0f, 0.41f, -0.012f, 0.145f, 0.126f, 0.0f, shade = 0.78f, r = 1f, crease = 0.055f),
                Ring(0f, 0.47f, -0.026f, 0.148f, 0.138f, 0.5f, shade = 0.86f, r = 1f, crease = 0.060f),
                Ring(0f, 0.51f, -0.018f, 0.128f, 0.126f, 1.0f, shade = 0.70f, r = 0.35f, crease = 0.045f)
            ),
            segs = 18,
            closeTop = false
        )
    }.build()

    private fun buildOversizedHood(): GpuMesh = Builder().apply {
        // Distinct oversized atmospheric draped hood (back faces camera) with gentle rear peak fold
        loft(
            listOf(
                Ring(0f, -0.03f, -0.028f, 0.128f, 0.144f, 0.0f, shade = 0.64f, r = 1f, crease = 0.062f),
                Ring(0f, 0.03f, -0.035f, 0.148f, 0.162f, 0.22f, shade = 0.82f, r = 1f, crease = 0.055f),
                Ring(0f, 0.11f, -0.025f, 0.156f, 0.172f, 0.50f, shade = 0.96f, r = 1f, crease = 0.045f),
                Ring(0f, 0.19f, -0.004f, 0.146f, 0.166f, 0.76f, shade = 1.04f, r = 1f, crease = 0.038f),
                Ring(0f, 0.25f, 0.018f, 0.112f, 0.132f, 0.90f, shade = 1.02f, r = 1f, crease = 0.028f),
                Ring(0f, 0.285f, 0.042f, 0.058f, 0.068f, 0.97f, shade = 0.92f, r = 1f, crease = 0.02f),
                Ring(0f, 0.295f, 0.055f, 0.024f, 0.028f, 1.0f, shade = 0.84f, r = 1f)
            ),
            segs = 20
        )
        // Soft drooping back hood tip/seam silhouette
        loft(
            listOf(
                Ring(0f, 0.12f, -0.155f, 0.058f, 0.032f, 0.0f, shade = 0.74f, r = 1f),
                Ring(0f, 0.18f, -0.132f, 0.072f, 0.036f, 0.6f, shade = 0.86f, r = 1f),
                Ring(0f, 0.23f, -0.095f, 0.042f, 0.024f, 1.0f, shade = 0.80f, r = 1f)
            ),
            segs = 12
        )
        // Deep recessed dark hood interior facing forward (+Z, hidden from rear camera)
        loft(
            listOf(
                Ring(0f, 0.02f, 0.072f, 0.094f, 0.082f, 0.0f, shade = 0.25f, r = 0.3f),
                Ring(0f, 0.17f, 0.074f, 0.096f, 0.084f, 1.0f, shade = 0.28f, r = 0.3f)
            ),
            segs = 12,
            closeBottom = false,
            closeTop = false
        )
    }.build()

    private fun buildCompactBackpack(): GpuMesh = Builder().apply {
        // Compact rounded weathered canvas daypack sitting snugly between shoulder blades
        loft(
            listOf(
                Ring(0f, -0.14f, -0.038f, 0.112f, 0.064f, 0.0f, shade = 0.72f, r = 1f, crease = 0.035f),
                Ring(0f, -0.06f, -0.056f, 0.126f, 0.078f, 0.28f, shade = 0.88f, r = 1f, crease = 0.028f),
                Ring(0f, 0.05f, -0.058f, 0.122f, 0.076f, 0.65f, shade = 0.98f, r = 1f, crease = 0.024f),
                Ring(0f, 0.14f, -0.042f, 0.102f, 0.062f, 0.88f, shade = 1.02f, r = 1f),
                Ring(0f, 0.175f, -0.020f, 0.066f, 0.040f, 1.0f, shade = 0.88f, r = 0.4f)
            ),
            segs = 16
        )
        // Outer rounded canvas pouch
        loft(
            listOf(
                Ring(0f, -0.11f, -0.106f, 0.082f, 0.024f, 0.0f, shade = 0.78f, r = 0.4f),
                Ring(0f, -0.02f, -0.112f, 0.088f, 0.028f, 0.6f, shade = 0.90f, r = 0.4f),
                Ring(0f, 0.035f, -0.098f, 0.066f, 0.020f, 1.0f, shade = 0.80f, r = 0.4f)
            ),
            segs = 12
        )
        // Subtle antique brass flap buckle
        box(0f, 0.078f, -0.118f, 0.018f, 0.014f, 0.008f, 0.4f, 0.86f, 0.92f)
        // Contoured curved shoulder straps hugging over the deltoid caps into torso sides
        for (side in floatArrayOf(-1f, 1f)) {
            val sx = side * 0.110f
            loft(
                listOf(
                    Ring(sx * 0.88f, -0.11f, 0.02f, 0.024f, 0.018f, 0.0f, shade = 0.70f, r = 0.35f),
                    Ring(sx * 1.06f, 0.02f, 0.08f, 0.026f, 0.022f, 0.33f, shade = 0.78f, r = 0.35f),
                    Ring(sx * 1.08f, 0.155f, 0.06f, 0.027f, 0.024f, 0.66f, shade = 0.84f, r = 0.35f),
                    Ring(sx * 0.92f, 0.165f, -0.02f, 0.026f, 0.020f, 1.0f, shade = 0.76f, r = 0.35f)
                ),
                segs = 10
            )
        }
        // Small rolled bedroll tied snugly under pack base
        loft(
            listOf(
                Ring(-0.095f, -0.165f, -0.055f, 0.028f, 0.036f, 0.0f, shade = 0.66f, r = 0.35f),
                Ring(0.0f, -0.165f, -0.060f, 0.036f, 0.040f, 0.5f, shade = 0.78f, r = 0.35f),
                Ring(0.095f, -0.165f, -0.055f, 0.028f, 0.036f, 1.0f, shade = 0.66f, r = 0.35f)
            ),
            segs = 10
        )
    }.build()

    private fun buildOvalJointSphere(): GpuMesh = Builder().apply {
        // Smooth unit-diameter anatomical oval joint connecting shoulders, elbows, hips & knees seamlessly
        val latSteps = 8
        val rings = ArrayList<Ring>(latSteps + 1)
        for (i in 0..latSteps) {
            val phi = -PI.toFloat() * 0.5f + (i.toFloat() / latSteps) * PI.toFloat()
            val r = cos(phi).coerceAtLeast(0.08f)
            val y = sin(phi)
            rings.add(Ring(0f, y, 0f, r, r, i.toFloat() / latSteps, shade = 0.90f + 0.12f * sin(phi), r = 1f))
        }
        loft(rings, segs = 14, closeBottom = false, closeTop = false)
    }.build()

    private fun buildUpperArm(): GpuMesh = Builder().apply {
        // Slightly slouchy oversized hoodie sleeve
        loft(
            listOf(
                Ring(0f, 0.03f, 0f, 0.064f, 0.064f, 0.0f, shade = 0.92f, r = 1f, crease = 0.03f),
                Ring(0f, -0.08f, 0f, 0.060f, 0.060f, 0.4f, shade = 0.98f, r = 1f, crease = 0.045f),
                Ring(0f, -0.20f, 0f, 0.054f, 0.054f, 1.0f, shade = 0.86f, r = 1f, crease = 0.055f)
            ),
            segs = 14
        )
    }.build()

    private fun buildForearmAndHand(): GpuMesh = Builder().apply {
        // Baggy forearm sleeve tapering into gathered wrist cuff
        loft(
            listOf(
                Ring(0f, 0.02f, 0f, 0.054f, 0.054f, 0.0f, shade = 0.92f, r = 1f, crease = 0.035f),
                Ring(0f, -0.10f, 0f, 0.048f, 0.048f, 0.50f, shade = 0.98f, r = 1f, crease = 0.05f),
                Ring(0f, -0.175f, 0f, 0.046f, 0.046f, 0.80f, shade = 0.88f, r = 1f, crease = 0.06f),
                Ring(0f, -0.205f, 0f, 0.034f, 0.033f, 0.90f, shade = 0.78f, r = 1f)
            ),
            segs = 12
        )
        // Small natural hand peeking past the hoodie cuff
        loft(
            listOf(
                Ring(0f, -0.20f, 0f, 0.026f, 0.021f, 0.88f, shade = 0.86f, r = 0.35f),
                Ring(0f, -0.238f, 0.008f, 0.027f, 0.022f, 0.96f, shade = 0.92f, r = 0.35f),
                Ring(0f, -0.264f, 0.014f, 0.017f, 0.013f, 1.0f, shade = 0.82f, r = 0.35f)
            ),
            segs = 10
        )
    }.build()

    private fun buildThigh(): GpuMesh = Builder().apply {
        loft(
            listOf(
                Ring(0f, 0.04f, 0f, 0.076f, 0.078f, 0.0f, shade = 0.84f, r = 1f),
                Ring(0f, -0.10f, 0f, 0.069f, 0.071f, 0.38f, shade = 0.96f, r = 1f, crease = 0.035f),
                Ring(0f, -0.21f, 0f, 0.056f, 0.058f, 0.80f, shade = 0.92f, r = 1f, crease = 0.04f),
                Ring(0f, -YoungRunnerKinematics.THIGH_LEN, 0f, 0.050f, 0.052f, 1.0f, shade = 0.82f, r = 1f)
            ),
            segs = 14
        )
    }.build()

    private fun buildShinAndRunningShoe(): GpuMesh = Builder().apply {
        loft(
            listOf(
                Ring(0f, 0.02f, 0f, 0.051f, 0.053f, 0.0f, shade = 0.90f, r = 1f),
                Ring(0f, -0.09f, -0.006f, 0.047f, 0.049f, 0.36f, shade = 0.94f, r = 1f, crease = 0.035f),
                Ring(0f, -0.21f, -0.003f, 0.037f, 0.039f, 0.80f, shade = 0.84f, r = 1f, crease = 0.045f),
                Ring(0f, -YoungRunnerKinematics.SHIN_LEN + 0.03f, 0f, 0.034f, 0.036f, 1.0f, shade = 0.76f, r = 1f)
            ),
            segs = 12
        )
        // Grounded dark sneakers pointing strictly FORWARD (+Z) with muted warm-grey sole
        val ankleY = -YoungRunnerKinematics.SHIN_LEN
        box(0f, ankleY + 0.015f, 0.040f, 0.045f, 0.032f, 0.092f, 1f, 0.90f, 0f)
        box(0f, ankleY + 0.007f, 0.125f, 0.039f, 0.022f, 0.032f, 1f, 0.94f, 0f)
        box(0f, ankleY - 0.020f, 0.048f, 0.047f, 0.015f, 0.108f, 0.30f, 0.86f, 0f)
    }.build()

    private fun buildScarf(): GpuMesh = Builder().apply {
        box(0f, 0.42f, -0.17f, 0.095f, 0.022f, 0.06f, 0.35f, 0.96f, 0.92f)
        box(-0.045f, 0.29f, -0.25f, 0.038f, 0.14f, 0.016f, 0.35f, 0.92f, 0.92f)
        box(0.055f, 0.32f, -0.24f, 0.036f, 0.11f, 0.016f, 0.35f, 0.92f, 0.92f)
    }.build()

    private fun buildCrest(): GpuMesh = Builder().apply {
        box(-0.18f, 0.40f, -0.02f, 0.048f, 0.042f, 0.068f, 0.4f, 0.96f, 0.96f)
        box(0.18f, 0.40f, -0.02f, 0.048f, 0.042f, 0.068f, 0.4f, 0.96f, 0.96f)
    }.build()
}
