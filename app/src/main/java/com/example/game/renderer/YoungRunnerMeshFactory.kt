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
    val packSwayDeg: Float,
    val torsoBankDeg: Float = 0f,
    val torsoYawDeg: Float = 0f,
    val headPitchCompDeg: Float = 0f,
    val headYawCompDeg: Float = 0f,
    val leftAnkleDeg: Float = 0f,
    val rightAnkleDeg: Float = 0f,
    val packLagPitchDeg: Float = 0f
)

/**
 * Pure kinematics solver for a natural athletic human runner moving AWAY from the camera
 * toward +Z with +Y up.
 *
 * OpenGL right-hand rotation around +X (which points screen-left from behind the runner):
 *   y' = y * cos(a) - z * sin(a)
 *   z' = y * sin(a) + z * cos(a)
 *
 * Key natural-motion properties:
 * - Subtle left/right human asymmetry (avoids mechanical mirroring)
 * - Rounded harmonic flight-to-stance vertical bounce (no sharp abs(cos) cusps)
 * - Phase-lagged elbow pump & knee recovery with heel-lift / toe-off ankle angles
 * - Head stabilization counter-pitch / counter-yaw toward the trail horizon
 * - Tightly coupled backpack inertia bounce & pitch lag
 */
object YoungRunnerKinematics {
    const val BASE_HIP_Y = 0.60f
    const val THIGH_LEN = 0.28f
    const val SHIN_LEN = 0.28f
    const val SOLE_OFFSET_Y = -0.04f

    fun blend(from: RunnerPoseAngles, to: RunnerPoseAngles, alpha: Float): RunnerPoseAngles {
        val a = alpha.coerceIn(0f, 1f)
        val s = a * a * (3f - 2f * a)
        fun l(x: Float, y: Float): Float = x + (y - x) * s
        return RunnerPoseAngles(
            hipY = l(from.hipY, to.hipY),
            torsoLeanDeg = l(from.torsoLeanDeg, to.torsoLeanDeg),
            torsoTwistDeg = l(from.torsoTwistDeg, to.torsoTwistDeg),
            leftShoulderDeg = l(from.leftShoulderDeg, to.leftShoulderDeg),
            leftElbowDeg = l(from.leftElbowDeg, to.leftElbowDeg),
            rightShoulderDeg = l(from.rightShoulderDeg, to.rightShoulderDeg),
            rightElbowDeg = l(from.rightElbowDeg, to.rightElbowDeg),
            leftHipDeg = l(from.leftHipDeg, to.leftHipDeg),
            leftKneeDeg = l(from.leftKneeDeg, to.leftKneeDeg),
            rightHipDeg = l(from.rightHipDeg, to.rightHipDeg),
            rightKneeDeg = l(from.rightKneeDeg, to.rightKneeDeg),
            packBobY = l(from.packBobY, to.packBobY),
            packSwayDeg = l(from.packSwayDeg, to.packSwayDeg),
            torsoBankDeg = l(from.torsoBankDeg, to.torsoBankDeg),
            torsoYawDeg = l(from.torsoYawDeg, to.torsoYawDeg),
            headPitchCompDeg = l(from.headPitchCompDeg, to.headPitchCompDeg),
            headYawCompDeg = l(from.headYawCompDeg, to.headYawCompDeg),
            leftAnkleDeg = l(from.leftAnkleDeg, to.leftAnkleDeg),
            rightAnkleDeg = l(from.rightAnkleDeg, to.rightAnkleDeg),
            packLagPitchDeg = l(from.packLagPitchDeg, to.packLagPitchDeg)
        )
    }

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
        slideProgress: Float,
        forwardSpeed: Float = 14f,
        lateralVelocity: Float = 0f,
        landingProgress: Float = 0f,
        isIdle: Boolean = false
    ): RunnerPoseAngles {
        val turnNorm = (lateralVelocity / 12.8f).coerceIn(-1f, 1f)
        val torsoBank = turnNorm * 10.5f
        val torsoYaw = turnNorm * 8.5f

        if (isDying) {
            val p = deathProgress.coerceIn(0f, 1f)
            val ease = p * p * (3f - 2f * p)
            return RunnerPoseAngles(
                hipY = (BASE_HIP_Y - ease * 0.40f).coerceAtLeast(0.18f),
                torsoLeanDeg = 15f + ease * 68f,
                torsoTwistDeg = ease * 14f,
                leftShoulderDeg = -32f - ease * 28f,
                leftElbowDeg = -45f - ease * 10f,
                rightShoulderDeg = -18f - ease * 36f,
                rightElbowDeg = -38f - ease * 14f,
                leftHipDeg = 22f + ease * 8f,
                leftKneeDeg = 32f + ease * 12f,
                rightHipDeg = -18f - ease * 6f,
                rightKneeDeg = 24f + ease * 14f,
                packBobY = 0f,
                packSwayDeg = ease * 0.8f,
                torsoBankDeg = torsoBank * (1f - ease),
                torsoYawDeg = 0f,
                headPitchCompDeg = -ease * 12f,
                headYawCompDeg = -ease * 8f,
                leftAnkleDeg = 14f * ease,
                rightAnkleDeg = -10f * ease,
                packLagPitchDeg = ease * 4.5f
            )
        }

        if (isSliding) {
            // Low athletic slide/duck under overhanging vines & branches
            val wave = sin(slideProgress * PI.toFloat()).coerceIn(0f, 1f)
            val lean = -24f * wave + 11f * (1f - wave)
            return RunnerPoseAngles(
                hipY = BASE_HIP_Y - 0.28f * wave - 0.08f,
                torsoLeanDeg = lean,
                torsoTwistDeg = 5.5f * wave,
                leftShoulderDeg = 22f,
                leftElbowDeg = -70f,
                rightShoulderDeg = -18f,
                rightElbowDeg = -78f,
                leftHipDeg = -64f,
                leftKneeDeg = 20f,
                rightHipDeg = -22f,
                rightKneeDeg = 82f,
                packBobY = 0f,
                packSwayDeg = 0f,
                torsoBankDeg = torsoBank * 0.6f,
                torsoYawDeg = torsoYaw * 0.4f,
                headPitchCompDeg = -lean * 0.48f,
                headYawCompDeg = -torsoYaw * 0.4f,
                leftAnkleDeg = 18f * wave,
                rightAnkleDeg = -16f * wave,
                packLagPitchDeg = -2.2f * wave
            )
        }

        if (isJumping) {
            // Dynamic tucked athletic jump with pumped arms & slight airborne flutter
            val airWobble = sin(runCycle * 0.8f)
            return RunnerPoseAngles(
                hipY = BASE_HIP_Y + 0.07f + airWobble * 0.01f,
                torsoLeanDeg = 20f + airWobble * 1.5f,
                torsoTwistDeg = 4f + airWobble * 1.5f,
                leftShoulderDeg = -52f + airWobble * 5f,
                leftElbowDeg = -96f,
                rightShoulderDeg = 26f - airWobble * 5f,
                rightElbowDeg = -90f,
                leftHipDeg = -50f,
                leftKneeDeg = 76f,
                rightHipDeg = 16f,
                rightKneeDeg = 48f,
                packBobY = 0.004f,
                packSwayDeg = airWobble * 0.35f,
                torsoBankDeg = torsoBank * 0.85f,
                torsoYawDeg = torsoYaw * 0.7f,
                headPitchCompDeg = -11f,
                headYawCompDeg = -torsoYaw * 0.45f,
                leftAnkleDeg = 16f,
                rightAnkleDeg = -22f,
                packLagPitchDeg = 3.2f
            )
        }

        // Smooth landing knee-bend absorption pulse right after touchdown
        val landCurve = if (landingProgress > 0f && landingProgress < 1f) {
            sin(landingProgress * PI.toFloat()).coerceIn(0f, 1f)
        } else 0f

        // Idle gentle breathing cadence when on Home/Onboarding preview before starting run
        if (isIdle && abs(lateralVelocity) < 0.1f) {
            val breath = sin(runCycle * 0.65f)
            val sway = sin(runCycle * 0.42f)
            return RunnerPoseAngles(
                hipY = BASE_HIP_Y + (0.5f - 0.5f * cos(runCycle * 0.65f)) * 0.011f,
                torsoLeanDeg = 8.4f + breath * 1.1f,
                torsoTwistDeg = sway * 2.2f,
                leftShoulderDeg = -9f + breath * 5.5f,
                leftElbowDeg = -70f - breath * 3.5f,
                rightShoulderDeg = -11f - breath * 4.8f,
                rightElbowDeg = -73f + breath * 3.0f,
                leftHipDeg = -5f,
                leftKneeDeg = 15f,
                rightHipDeg = 5.5f,
                rightKneeDeg = 16f,
                packBobY = breath * 0.0018f,
                packSwayDeg = sway * 0.2f,
                torsoBankDeg = 0f,
                torsoYawDeg = 0f,
                headPitchCompDeg = -breath * 0.9f,
                headYawCompDeg = -sway * 1.8f,
                leftAnkleDeg = 2f,
                rightAnkleDeg = -2f,
                packLagPitchDeg = 0f
            )
        }

        // Sprint ratio smoothly increases forward lean, stride length, and arm pump from Speed 1..6
        val sprint = ((forwardSpeed - 12.8f) / 15.7f).coerceIn(0f, 1f)
        val strideAmp = 36f + sprint * 11.5f
        val armAmp = 32f + sprint * 13.5f

        // Slight human left/right asymmetry (prevents robotic mirror symmetry)
        val rPhase = runCycle
        val lPhase = runCycle + PI.toFloat() + 0.045f
        val rStride = sin(rPhase)
        val lStride = sin(lPhase)

        // Smooth rounded vertical flight-to-stance wave (no sharp abs(cos) cusp!)
        val flightWave = (0.5f - 0.5f * cos(runCycle * 2f - 0.35f))
        val bounce = flightWave * (0.036f + sprint * 0.011f) - landCurve * 0.105f

        // Natural hip swing with subtle drive/recovery asymmetry
        val rightHip = -(rStride * strideAmp + 0.12f * strideAmp * sin(rPhase * 2f)) - landCurve * 15f
        val leftHip = -(lStride * (strideAmp * 0.97f) + 0.11f * strideAmp * sin(lPhase * 2f)) - landCurve * 15f

        // Knee bends sharply during heel-lift recovery, straightens on reach/push-off
        val rRecovery = max(0f, -cos(rPhase - 0.58f))
        val lRecovery = max(0f, -cos(lPhase - 0.58f))
        val rightKnee = (10f + rRecovery * (68f + sprint * 13f) + landCurve * 34f).coerceAtMost(106f)
        val leftKnee = (11f + lRecovery * (65f + sprint * 13f) + landCurve * 34f).coerceAtMost(106f)

        // Ankle heel-strike dorsiflexion & toe-off plantarflexion
        val rightAnkle = cos(rPhase + 0.45f) * (16f + sprint * 6f)
        val leftAnkle = cos(lPhase + 0.45f) * (16f + sprint * 6f)

        // Opposite arm drive with slight elbow phase lag for fluid athletic swing
        val rightShoulder = rStride * armAmp - (6.5f + sprint * 4.5f)
        val leftShoulder = lStride * (armAmp * 0.96f) - (6.0f + sprint * 4.5f)
        val rightElbow = -82f - max(0f, -sin(rPhase - 0.36f)) * (20f + sprint * 11f)
        val leftElbow = -85f - max(0f, -sin(lPhase - 0.36f)) * (19f + sprint * 10f)

        val torsoLean = 13.8f + sprint * 9.2f + flightWave * 1.8f + landCurve * 8.5f
        val torsoTwist = rStride * (5.6f + sprint * 2.8f) + torsoYaw

        return RunnerPoseAngles(
            hipY = (BASE_HIP_Y + bounce).coerceAtLeast(0.46f),
            torsoLeanDeg = torsoLean,
            torsoTwistDeg = torsoTwist,
            leftShoulderDeg = leftShoulder,
            leftElbowDeg = leftElbow,
            rightShoulderDeg = rightShoulder,
            rightElbowDeg = rightElbow,
            leftHipDeg = leftHip,
            leftKneeDeg = leftKnee,
            rightHipDeg = rightHip,
            rightKneeDeg = rightKnee,
            // Tightly torso-locked backpack with slight vertical & pitch lag
            packBobY = sin(runCycle * 2f - 0.65f) * 0.0046f,
            packSwayDeg = cos(runCycle - 0.3f) * 0.72f,
            torsoBankDeg = torsoBank,
            torsoYawDeg = torsoYaw,
            // Stabilize head ~60% against torso twist/lean so gaze tracks cleanly forward
            headPitchCompDeg = -(torsoLean - 12f) * 0.55f,
            headYawCompDeg = -torsoTwist * 0.62f,
            leftAnkleDeg = leftAnkle,
            rightAnkleDeg = rightAnkle,
            packLagPitchDeg = cos(runCycle * 2f - 0.55f) * 2.2f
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
    val crest: GpuMesh,
    val hoodCap: GpuMesh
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
        hoodCap.uploadToGpu()
    }
}

/**
 * Procedural smooth-lofted meshes for a human-proportioned adventure runner (~1.52m youthful athletic
 * build running away from the chase camera toward +Z). ZERO primitive box meshes anywhere.
 *
 * Multi-material channel convention for uMode == 5 in ShaderProgram:
 *   b > 0.85          => metallic brass buckles / reflective sneaker tab / shoulder crest
 *   r in 0.72..1.00   => uPrimaryColor (jacket/hoodie, trousers, pack main canvas)
 *   r in 0.42..0.72   => uSecondaryColor (draped trim, leather straps, cuffs, sneaker midsole/outsole)
 *   r in 0.20..0.42   => natural warm skin (neck, head, ears, wrist, palm, thumb, fingers)
 *   r <= 0.20         => sculpted layered dark hair with soft specular highlight
 */
object YoungRunnerMeshFactory {

    private const val MAT_HAIR = 0.10f
    private const val MAT_SKIN = 0.30f
    private const val MAT_TRIM = 0.56f
    private const val MAT_FABRIC = 1.00f
    private const val METAL_ON = 0.94f

    private data class Ring(
        val cx: Float,
        val cy: Float,
        val cz: Float,
        val rx: Float,
        val rz: Float,
        val v: Float,
        val shade: Float = 1f,
        val r: Float = MAT_FABRIC,
        val b: Float = 0f,
        val crease: Float = 0f
    )

    private class Builder {
        private val data = ArrayList<Float>(6144)

        fun vert(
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
                        1f + rg.crease * sin(th * 6f + ri * 0.85f) + rg.crease * 0.45f * cos(th * 4f - ri * 0.6f)
                    } else 1f
                    pos[ri][si][0] = rg.cx + cos(th) * rg.rx * fold
                    pos[ri][si][1] = rg.cy
                    pos[ri][si][2] = rg.cz + sin(th) * rg.rz * fold

                    val nx = cos(th) / max(rg.rx, 0.008f)
                    val nz = sin(th) / max(rg.rz, 0.008f)
                    val ny = slope * 0.68f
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

        /**
         * Smoothly lofts an oriented tube along an arbitrary 3D polyline spine — ideal for
         * individual fingers, curved hair locks, backpack straps, drawstrings, and running shoes!
         */
        fun tubeAlong(
            points: Array<FloatArray>,
            radiiX: FloatArray,
            radiiY: FloatArray,
            segs: Int,
            rMat: Float,
            shades: FloatArray,
            bVal: Float = 0f
        ) {
            val n = points.size
            if (n < 2) return
            val ringsPos = Array(n) { Array(segs + 1) { FloatArray(3) } }
            val ringsNrm = Array(n) { Array(segs + 1) { FloatArray(3) } }

            for (i in 0 until n) {
                val pPrev = points[(i - 1).coerceAtLeast(0)]
                val pNext = points[(i + 1).coerceAtMost(n - 1)]
                var tx = pNext[0] - pPrev[0]
                var ty = pNext[1] - pPrev[1]
                var tz = pNext[2] - pPrev[2]
                val tLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-5f)
                tx /= tLen; ty /= tLen; tz /= tLen

                // Build stable orthonormal frame (side, up)
                val refX = if (abs(ty) > 0.90f) 1f else 0f
                val refY = if (abs(ty) > 0.90f) 0f else 1f
                var sx = ty * 0f - tz * refY
                var sy = tz * refX - tx * 0f
                var sz = tx * refY - ty * refX
                val sLen = sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(1e-5f)
                sx /= sLen; sy /= sLen; sz /= sLen

                val ux = ty * sz - tz * sy
                val uy = tz * sx - tx * sz
                val uz = tx * sy - ty * sx

                val p = points[i]
                val rx = radiiX[i]
                val ry = radiiY[i]
                for (si in 0..segs) {
                    val th = (si.toFloat() / segs) * (PI.toFloat() * 2f)
                    val ca = cos(th); val sa = sin(th)
                    val dx = sx * ca * rx + ux * sa * ry
                    val dy = sy * ca * rx + uy * sa * ry
                    val dz = sz * ca * rx + uz * sa * ry
                    ringsPos[i][si][0] = p[0] + dx
                    ringsPos[i][si][1] = p[1] + dy
                    ringsPos[i][si][2] = p[2] + dz

                    val nl = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-5f)
                    ringsNrm[i][si][0] = dx / nl
                    ringsNrm[i][si][1] = dy / nl
                    ringsNrm[i][si][2] = dz / nl
                }
            }

            for (i in 0 until n - 1) {
                val v0 = i.toFloat() / (n - 1)
                val v1 = (i + 1).toFloat() / (n - 1)
                val sh0 = shades[i]
                val sh1 = shades[i + 1]
                for (si in 0 until segs) {
                    val u0 = si.toFloat() / segs
                    val u1 = (si + 1).toFloat() / segs
                    vert(ringsPos[i][si][0], ringsPos[i][si][1], ringsPos[i][si][2], ringsNrm[i][si][0], ringsNrm[i][si][1], ringsNrm[i][si][2], rMat, sh0, bVal, u0, v0)
                    vert(ringsPos[i + 1][si][0], ringsPos[i + 1][si][1], ringsPos[i + 1][si][2], ringsNrm[i + 1][si][0], ringsNrm[i + 1][si][1], ringsNrm[i + 1][si][2], rMat, sh1, bVal, u0, v1)
                    vert(ringsPos[i + 1][si + 1][0], ringsPos[i + 1][si + 1][1], ringsPos[i + 1][si + 1][2], ringsNrm[i + 1][si + 1][0], ringsNrm[i + 1][si + 1][1], ringsNrm[i + 1][si + 1][2], rMat, sh1, bVal, u1, v1)

                    vert(ringsPos[i][si][0], ringsPos[i][si][1], ringsPos[i][si][2], ringsNrm[i][si][0], ringsNrm[i][si][1], ringsNrm[i][si][2], rMat, sh0, bVal, u0, v0)
                    vert(ringsPos[i + 1][si + 1][0], ringsPos[i + 1][si + 1][1], ringsPos[i + 1][si + 1][2], ringsNrm[i + 1][si + 1][0], ringsNrm[i + 1][si + 1][1], ringsNrm[i + 1][si + 1][2], rMat, sh1, bVal, u1, v1)
                    vert(ringsPos[i][si + 1][0], ringsPos[i][si + 1][1], ringsPos[i][si + 1][2], ringsNrm[i][si + 1][0], ringsNrm[i][si + 1][1], ringsNrm[i][si + 1][2], rMat, sh0, bVal, u1, v0)
                }
            }

            // Smooth tip cap on end & base
            val pEnd = points.last()
            val shEnd = shades.last()
            val eIdx = n - 1
            for (si in 0 until segs) {
                vert(pEnd[0], pEnd[1], pEnd[2], ringsNrm[eIdx][si][0], ringsNrm[eIdx][si][1], ringsNrm[eIdx][si][2], rMat, shEnd, bVal, 0.5f, 1f)
                vert(ringsPos[eIdx][si][0], ringsPos[eIdx][si][1], ringsPos[eIdx][si][2], ringsNrm[eIdx][si][0], ringsNrm[eIdx][si][1], ringsNrm[eIdx][si][2], rMat, shEnd, bVal, 0f, 1f)
                vert(ringsPos[eIdx][si + 1][0], ringsPos[eIdx][si + 1][1], ringsPos[eIdx][si + 1][2], ringsNrm[eIdx][si + 1][0], ringsNrm[eIdx][si + 1][1], ringsNrm[eIdx][si + 1][2], rMat, shEnd, bVal, 1f, 1f)
            }
            val pStart = points.first()
            val shStart = shades.first()
            for (si in 0 until segs) {
                vert(pStart[0], pStart[1], pStart[2], ringsNrm[0][si][0], ringsNrm[0][si][1], ringsNrm[0][si][2], rMat, shStart, bVal, 0.5f, 0f)
                vert(ringsPos[0][si + 1][0], ringsPos[0][si + 1][1], ringsPos[0][si + 1][2], ringsNrm[0][si + 1][0], ringsNrm[0][si + 1][1], ringsNrm[0][si + 1][2], rMat, shStart, bVal, 1f, 0f)
                vert(ringsPos[0][si][0], ringsPos[0][si][1], ringsPos[0][si][2], ringsNrm[0][si][0], ringsNrm[0][si][1], ringsNrm[0][si][2], rMat, shStart, bVal, 0f, 0f)
            }
        }

        fun ellipsoid(
            cx: Float, cy: Float, cz: Float,
            rx: Float, ry: Float, rz: Float,
            rMat: Float, shadeBase: Float,
            bVal: Float = 0f,
            latSteps: Int = 6,
            segs: Int = 10
        ) {
            val rings = ArrayList<Ring>(latSteps + 1)
            for (i in 0..latSteps) {
                val phi = -PI.toFloat() * 0.5f + (i.toFloat() / latSteps) * PI.toFloat()
                val cr = cos(phi).coerceAtLeast(0.06f)
                rings.add(
                    Ring(
                        cx, cy + sin(phi) * ry, cz,
                        rx * cr, rz * cr,
                        i.toFloat() / latSteps,
                        shade = (shadeBase + 0.10f * sin(phi)).coerceIn(0.4f, 1.08f),
                        r = rMat,
                        b = bVal
                    )
                )
            }
            loft(rings, segs = segs, closeBottom = false, closeTop = false)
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

        fun build(): GpuMesh = GpuMesh(data.toFloatArray())
    }

    fun buildAll(): YoungRunnerMeshes = YoungRunnerMeshes(
        torso = buildTailoredTorso(),
        hoodHead = buildHeadNeckAndLayeredHair(),
        backpack = buildErgonomicBackpack(),
        upperArm = buildUpperArm(),
        forearmHand = buildForearmAndSculptedHand(),
        thigh = buildThigh(),
        shinShoe = buildShinAndLoftedShoe(),
        jointSphere = buildOvalJointSphere(),
        scarf = buildFlowingScarf(),
        crest = buildShoulderCrest(),
        hoodCap = buildDrapedHoodCap()
    )

    private fun buildTailoredTorso(): GpuMesh = Builder().apply {
        // Athletic tailored outdoor trail jacket / hoodie with waist taper & broad sculpted shoulders
        loft(
            listOf(
                Ring(0f, -0.075f, -0.008f, 0.148f, 0.106f, 0.0f, shade = 0.66f, r = MAT_TRIM, crease = 0.025f), // ribbed hem cuff
                Ring(0f, -0.025f, -0.004f, 0.156f, 0.112f, 0.12f, shade = 0.78f, r = MAT_FABRIC, crease = 0.042f),
                Ring(0f, 0.095f, 0.006f, 0.146f, 0.110f, 0.34f, shade = 0.90f, r = MAT_FABRIC, crease = 0.045f), // athletic waist taper
                Ring(0f, 0.235f, 0.012f, 0.168f, 0.122f, 0.60f, shade = 1.00f, r = MAT_FABRIC, crease = 0.036f), // ribcage / mid back
                Ring(0f, 0.355f, 0.010f, 0.194f, 0.122f, 0.80f, shade = 1.06f, r = MAT_FABRIC, crease = 0.028f), // lats & chest
                Ring(0f, 0.435f, 0.002f, 0.168f, 0.106f, 0.92f, shade = 0.96f, r = MAT_FABRIC, crease = 0.020f), // trapezius slope
                Ring(0f, 0.478f, -0.002f, 0.094f, 0.086f, 1.0f, shade = 0.76f, r = MAT_FABRIC)
            ),
            segs = 22
        )
        // Raised tailored collar ribbing hugging the base of the neck
        loft(
            listOf(
                Ring(0f, 0.435f, 0.000f, 0.106f, 0.094f, 0.0f, shade = 0.82f, r = MAT_FABRIC, crease = 0.030f),
                Ring(0f, 0.485f, -0.002f, 0.092f, 0.084f, 0.7f, shade = 0.88f, r = MAT_TRIM, crease = 0.020f),
                Ring(0f, 0.506f, -0.002f, 0.072f, 0.068f, 1.0f, shade = 0.68f, r = MAT_SKIN)
            ),
            segs = 18,
            closeTop = false
        )
        // Draped folded-back trail hood resting naturally across upper shoulders (leaves hair & neck visible!)
        tubeAlong(
            points = arrayOf(
                floatArrayOf(-0.108f, 0.445f, 0.038f),
                floatArrayOf(-0.118f, 0.452f, -0.045f),
                floatArrayOf(-0.078f, 0.432f, -0.108f),
                floatArrayOf(0.0f, 0.414f, -0.128f),
                floatArrayOf(0.078f, 0.432f, -0.108f),
                floatArrayOf(0.118f, 0.452f, -0.045f),
                floatArrayOf(0.108f, 0.445f, 0.038f)
            ),
            radiiX = floatArrayOf(0.028f, 0.048f, 0.062f, 0.068f, 0.062f, 0.048f, 0.028f),
            radiiY = floatArrayOf(0.022f, 0.036f, 0.044f, 0.048f, 0.044f, 0.036f, 0.022f),
            segs = 12,
            rMat = MAT_FABRIC,
            shades = floatArrayOf(0.76f, 0.88f, 0.96f, 1.02f, 0.96f, 0.88f, 0.76f)
        )
        // Subtle stitched yoke / reflective trim piping across upper shoulder blades
        tubeAlong(
            points = arrayOf(
                floatArrayOf(-0.165f, 0.375f, -0.055f),
                floatArrayOf(-0.088f, 0.392f, -0.102f),
                floatArrayOf(0.0f, 0.398f, -0.114f),
                floatArrayOf(0.088f, 0.392f, -0.102f),
                floatArrayOf(0.165f, 0.375f, -0.055f)
            ),
            radiiX = floatArrayOf(0.008f, 0.009f, 0.009f, 0.009f, 0.008f),
            radiiY = floatArrayOf(0.006f, 0.007f, 0.007f, 0.007f, 0.006f),
            segs = 6,
            rMat = MAT_TRIM,
            shades = floatArrayOf(0.9f, 0.98f, 1.0f, 0.98f, 0.9f),
            bVal = METAL_ON
        )
    }.build()

    private fun buildHeadNeckAndLayeredHair(): GpuMesh = Builder().apply {
        // 1. Anatomical neck rising cleanly out of jacket collar
        loft(
            listOf(
                Ring(0f, -0.025f, 0.000f, 0.060f, 0.058f, 0.0f, shade = 0.74f, r = MAT_SKIN),
                Ring(0f, 0.042f, 0.004f, 0.053f, 0.052f, 0.5f, shade = 0.86f, r = MAT_SKIN),
                Ring(0f, 0.098f, 0.010f, 0.056f, 0.056f, 1.0f, shade = 0.82f, r = MAT_SKIN)
            ),
            segs = 14
        )
        // 2. Sculpted human cranium, jawline & facial contour (natural human proportions)
        loft(
            listOf(
                Ring(0f, 0.075f, 0.040f, 0.052f, 0.062f, 0.0f, shade = 0.72f, r = MAT_SKIN), // chin / jaw base
                Ring(0f, 0.118f, 0.022f, 0.076f, 0.088f, 0.22f, shade = 0.86f, r = MAT_SKIN), // jawline
                Ring(0f, 0.172f, 0.012f, 0.092f, 0.104f, 0.48f, shade = 0.94f, r = MAT_SKIN), // cheek / ear line
                Ring(0f, 0.228f, 0.006f, 0.094f, 0.106f, 0.74f, shade = 0.96f, r = MAT_SKIN), // temples
                Ring(0f, 0.274f, 0.000f, 0.078f, 0.088f, 0.92f, shade = 0.90f, r = MAT_HAIR),
                Ring(0f, 0.296f, -0.004f, 0.038f, 0.044f, 1.0f, shade = 0.82f, r = MAT_HAIR)
            ),
            segs = 20
        )
        // 3. Sculpted left & right ears peeking naturally beneath hair locks
        for (side in floatArrayOf(-1f, 1f)) {
            ellipsoid(
                cx = side * 0.094f, cy = 0.174f, cz = 0.002f,
                rx = 0.018f, ry = 0.030f, rz = 0.020f,
                rMat = MAT_SKIN, shadeBase = 0.90f, latSteps = 5, segs = 8
            )
        }
        // 4. Layered sculpted dark hair crown volume wrapping back & sides naturally above the nape
        loft(
            listOf(
                Ring(0f, 0.112f, -0.038f, 0.080f, 0.072f, 0.0f, shade = 0.68f, r = MAT_HAIR, crease = 0.055f),
                Ring(0f, 0.155f, -0.022f, 0.098f, 0.098f, 0.24f, shade = 0.84f, r = MAT_HAIR, crease = 0.060f),
                Ring(0f, 0.212f, -0.008f, 0.106f, 0.112f, 0.56f, shade = 0.96f, r = MAT_HAIR, crease = 0.052f),
                Ring(0f, 0.268f, -0.004f, 0.096f, 0.104f, 0.82f, shade = 1.04f, r = MAT_HAIR, crease = 0.048f),
                Ring(0f, 0.304f, 0.004f, 0.064f, 0.072f, 0.95f, shade = 1.00f, r = MAT_HAIR, crease = 0.035f),
                Ring(0f, 0.314f, 0.008f, 0.024f, 0.028f, 1.0f, shade = 0.90f, r = MAT_HAIR)
            ),
            segs = 20
        )
        // 5. Individual sculpted swept hair locks across the back crown & nape for organic silhouette
        val lockAngles = floatArrayOf(-1.05f, -0.70f, -0.35f, 0.0f, 0.35f, 0.70f, 1.05f)
        for ((idx, ang) in lockAngles.withIndex()) {
            val sx = sin(ang)
            val cz = -cos(ang)
            val drop = if (idx % 2 == 0) 0.088f else 0.102f
            val flare = if (idx % 2 == 0) 0.014f else 0.008f
            tubeAlong(
                points = arrayOf(
                    floatArrayOf(sx * 0.042f, 0.285f, cz * 0.056f),
                    floatArrayOf(sx * 0.086f, 0.215f, cz * 0.106f),
                    floatArrayOf(sx * 0.092f, 0.148f, cz * (0.102f + flare)),
                    floatArrayOf(sx * 0.072f, drop, cz * (0.082f + flare * 0.6f))
                ),
                radiiX = floatArrayOf(0.024f, 0.032f, 0.024f, 0.009f),
                radiiY = floatArrayOf(0.018f, 0.022f, 0.016f, 0.007f),
                segs = 7,
                rMat = MAT_HAIR,
                shades = floatArrayOf(1.04f, 0.96f, 0.84f, 0.70f)
            )
        }
        // Subtle swept upper crest locks for natural volume when running in the wind
        for (side in floatArrayOf(-0.045f, 0.0f, 0.048f)) {
            tubeAlong(
                points = arrayOf(
                    floatArrayOf(side, 0.282f, 0.068f),
                    floatArrayOf(side * 1.15f, 0.312f, 0.002f),
                    floatArrayOf(side * 0.9f, 0.296f, -0.076f),
                    floatArrayOf(side * 0.65f, 0.252f, -0.118f)
                ),
                radiiX = floatArrayOf(0.022f, 0.032f, 0.028f, 0.012f),
                radiiY = floatArrayOf(0.016f, 0.022f, 0.018f, 0.008f),
                segs = 7,
                rMat = MAT_HAIR,
                shades = floatArrayOf(0.94f, 1.06f, 0.98f, 0.82f)
            )
        }
    }.build()

    private fun buildErgonomicBackpack(): GpuMesh = Builder().apply {
        // Ergonomic curved hiking daypack anchored snugly to the upper back
        loft(
            listOf(
                Ring(0f, -0.135f, -0.032f, 0.104f, 0.056f, 0.0f, shade = 0.70f, r = MAT_FABRIC, crease = 0.028f),
                Ring(0f, -0.055f, -0.050f, 0.118f, 0.068f, 0.28f, shade = 0.88f, r = MAT_FABRIC, crease = 0.024f),
                Ring(0f, 0.048f, -0.052f, 0.116f, 0.066f, 0.62f, shade = 0.98f, r = MAT_FABRIC, crease = 0.020f),
                Ring(0f, 0.125f, -0.040f, 0.098f, 0.056f, 0.86f, shade = 1.02f, r = MAT_FABRIC),
                Ring(0f, 0.155f, -0.022f, 0.066f, 0.038f, 1.0f, shade = 0.90f, r = MAT_TRIM)
            ),
            segs = 18
        )
        // Sculpted overlapping top storm flap (leather/accent tone)
        loft(
            listOf(
                Ring(0f, 0.045f, -0.066f, 0.104f, 0.058f, 0.0f, shade = 0.82f, r = MAT_TRIM),
                Ring(0f, 0.112f, -0.056f, 0.108f, 0.062f, 0.55f, shade = 0.96f, r = MAT_TRIM),
                Ring(0f, 0.160f, -0.030f, 0.078f, 0.048f, 1.0f, shade = 1.00f, r = MAT_TRIM)
            ),
            segs = 16
        )
        // Curved rear stash pocket
        loft(
            listOf(
                Ring(0f, -0.105f, -0.096f, 0.078f, 0.024f, 0.0f, shade = 0.78f, r = MAT_FABRIC),
                Ring(0f, -0.025f, -0.104f, 0.084f, 0.028f, 0.55f, shade = 0.92f, r = MAT_FABRIC),
                Ring(0f, 0.028f, -0.094f, 0.068f, 0.020f, 1.0f, shade = 0.84f, r = MAT_TRIM)
            ),
            segs = 14
        )
        // Twin curved vertical leather straps & lofted brass buckles (ZERO boxes!)
        for (side in floatArrayOf(-0.056f, 0.056f)) {
            tubeAlong(
                points = arrayOf(
                    floatArrayOf(side, 0.132f, -0.084f),
                    floatArrayOf(side, 0.065f, -0.116f),
                    floatArrayOf(side, -0.045f, -0.122f),
                    floatArrayOf(side, -0.125f, -0.098f)
                ),
                radiiX = floatArrayOf(0.012f, 0.012f, 0.012f, 0.012f),
                radiiY = floatArrayOf(0.006f, 0.006f, 0.006f, 0.006f),
                segs = 6,
                rMat = MAT_TRIM,
                shades = floatArrayOf(0.84f, 0.92f, 0.86f, 0.76f)
            )
            ellipsoid(
                cx = side, cy = 0.042f, cz = -0.122f,
                rx = 0.017f, ry = 0.015f, rz = 0.009f,
                rMat = MAT_TRIM, shadeBase = 0.95f, bVal = METAL_ON, latSteps = 4, segs = 8
            )
        }
        // Left & right side bottle pouches + metallic flask cap on right side
        for (side in floatArrayOf(-1f, 1f)) {
            loft(
                listOf(
                    Ring(side * 0.122f, -0.115f, -0.054f, 0.024f, 0.032f, 0.0f, shade = 0.72f, r = MAT_TRIM),
                    Ring(side * 0.128f, -0.038f, -0.054f, 0.028f, 0.035f, 0.65f, shade = 0.88f, r = MAT_TRIM),
                    Ring(side * 0.124f, -0.008f, -0.054f, 0.024f, 0.030f, 1.0f, shade = 0.90f, r = MAT_TRIM)
                ),
                segs = 10
            )
        }
        ellipsoid(
            cx = 0.124f, cy = 0.014f, cz = -0.054f,
            rx = 0.021f, ry = 0.022f, rz = 0.021f,
            rMat = MAT_TRIM, shadeBase = 0.92f, bVal = METAL_ON, latSteps = 4, segs = 8
        )
        // Anatomical curved padded shoulder straps wrapping seamlessly around deltoids
        for (side in floatArrayOf(-1f, 1f)) {
            tubeAlong(
                points = arrayOf(
                    floatArrayOf(side * 0.094f, -0.105f, 0.022f),
                    floatArrayOf(side * 0.118f, 0.018f, 0.082f),
                    floatArrayOf(side * 0.116f, 0.148f, 0.062f),
                    floatArrayOf(side * 0.092f, 0.165f, -0.012f),
                    floatArrayOf(side * 0.080f, 0.135f, -0.048f)
                ),
                radiiX = floatArrayOf(0.024f, 0.028f, 0.029f, 0.027f, 0.022f),
                radiiY = floatArrayOf(0.010f, 0.013f, 0.013f, 0.012f, 0.010f),
                segs = 8,
                rMat = MAT_TRIM,
                shades = floatArrayOf(0.74f, 0.84f, 0.92f, 0.88f, 0.78f)
            )
        }
        // Snug rolled sleeping mat tucked cleanly under pack base with twin tie loops
        tubeAlong(
            points = arrayOf(
                floatArrayOf(-0.104f, -0.158f, -0.052f),
                floatArrayOf(0.0f, -0.162f, -0.056f),
                floatArrayOf(0.104f, -0.158f, -0.052f)
            ),
            radiiX = floatArrayOf(0.032f, 0.037f, 0.032f),
            radiiY = floatArrayOf(0.032f, 0.037f, 0.032f),
            segs = 12,
            rMat = MAT_TRIM,
            shades = floatArrayOf(0.72f, 0.84f, 0.72f)
        )
    }.build()

    private fun buildOvalJointSphere(): GpuMesh = Builder().apply {
        val latSteps = 8
        val rings = ArrayList<Ring>(latSteps + 1)
        for (i in 0..latSteps) {
            val phi = -PI.toFloat() * 0.5f + (i.toFloat() / latSteps) * PI.toFloat()
            val r = cos(phi).coerceAtLeast(0.08f)
            val y = sin(phi)
            rings.add(Ring(0f, y, 0f, r, r, i.toFloat() / latSteps, shade = 0.90f + 0.12f * sin(phi), r = MAT_FABRIC))
        }
        loft(rings, segs = 14, closeBottom = false, closeTop = false)
    }.build()

    private fun buildUpperArm(): GpuMesh = Builder().apply {
        // Tailored athletic jacket sleeve with natural deltoid shoulder volume
        loft(
            listOf(
                Ring(0f, 0.032f, 0f, 0.062f, 0.064f, 0.0f, shade = 0.92f, r = MAT_FABRIC, crease = 0.024f),
                Ring(0f, -0.075f, 0f, 0.055f, 0.056f, 0.42f, shade = 0.98f, r = MAT_FABRIC, crease = 0.038f),
                Ring(0f, -0.195f, 0f, 0.048f, 0.049f, 1.0f, shade = 0.86f, r = MAT_FABRIC, crease = 0.044f)
            ),
            segs = 14
        )
    }.build()

    private fun buildForearmAndSculptedHand(): GpuMesh = Builder().apply {
        // Tapered forearm sleeve ending in ribbed cuff
        loft(
            listOf(
                Ring(0f, 0.022f, 0f, 0.049f, 0.050f, 0.0f, shade = 0.92f, r = MAT_FABRIC, crease = 0.030f),
                Ring(0f, -0.095f, 0f, 0.043f, 0.044f, 0.48f, shade = 0.98f, r = MAT_FABRIC, crease = 0.042f),
                Ring(0f, -0.172f, 0f, 0.038f, 0.038f, 0.82f, shade = 0.88f, r = MAT_FABRIC, crease = 0.040f),
                Ring(0f, -0.198f, 0f, 0.031f, 0.030f, 0.92f, shade = 0.78f, r = MAT_TRIM)
            ),
            segs = 14
        )
        // Anatomical wrist + arched palm (natural warm skin)
        loft(
            listOf(
                Ring(0f, -0.195f, 0.002f, 0.024f, 0.020f, 0.0f, shade = 0.84f, r = MAT_SKIN),
                Ring(0f, -0.222f, 0.004f, 0.027f, 0.016f, 0.45f, shade = 0.94f, r = MAT_SKIN),
                Ring(0f, -0.246f, 0.008f, 0.026f, 0.014f, 1.0f, shade = 0.92f, r = MAT_SKIN)
            ),
            segs = 12
        )
        // Opposable angled thumb
        tubeAlong(
            points = arrayOf(
                floatArrayOf(0.019f, -0.220f, 0.008f),
                floatArrayOf(0.031f, -0.236f, 0.018f),
                floatArrayOf(0.029f, -0.252f, 0.026f)
            ),
            radiiX = floatArrayOf(0.009f, 0.008f, 0.006f),
            radiiY = floatArrayOf(0.008f, 0.007f, 0.005f),
            segs = 6,
            rMat = MAT_SKIN,
            shades = floatArrayOf(0.86f, 0.94f, 0.90f)
        )
        // 4 softly curved individual running fingers (relaxed athletic curl)
        val fOffsets = floatArrayOf(-0.018f, -0.006f, 0.006f, 0.018f)
        val fLengths = floatArrayOf(0.034f, 0.042f, 0.044f, 0.038f)
        for (i in 0..3) {
            val fx = fOffsets[i]
            val fl = fLengths[i]
            tubeAlong(
                points = arrayOf(
                    floatArrayOf(fx, -0.244f, 0.008f),
                    floatArrayOf(fx, -0.244f - fl * 0.55f, 0.016f),
                    floatArrayOf(fx * 0.92f, -0.244f - fl, 0.026f)
                ),
                radiiX = floatArrayOf(0.0062f, 0.0054f, 0.0040f),
                radiiY = floatArrayOf(0.0060f, 0.0052f, 0.0038f),
                segs = 6,
                rMat = MAT_SKIN,
                shades = floatArrayOf(0.92f, 0.94f, 0.84f)
            )
        }
    }.build()

    private fun buildThigh(): GpuMesh = Builder().apply {
        // Tapered athletic trousers with subtle quadriceps & knee articulation
        loft(
            listOf(
                Ring(0f, 0.04f, 0f, 0.075f, 0.078f, 0.0f, shade = 0.84f, r = MAT_FABRIC),
                Ring(0f, -0.10f, 0.004f, 0.068f, 0.071f, 0.38f, shade = 0.96f, r = MAT_FABRIC, crease = 0.028f),
                Ring(0f, -0.21f, 0.002f, 0.055f, 0.057f, 0.80f, shade = 0.92f, r = MAT_FABRIC, crease = 0.032f),
                Ring(0f, -YoungRunnerKinematics.THIGH_LEN, 0f, 0.049f, 0.051f, 1.0f, shade = 0.82f, r = MAT_FABRIC)
            ),
            segs = 14
        )
    }.build()

    private fun buildShinAndLoftedShoe(): GpuMesh = Builder().apply {
        // Tapered lower leg with subtle calf curve & ankle jogger cuff
        loft(
            listOf(
                Ring(0f, 0.02f, 0f, 0.050f, 0.052f, 0.0f, shade = 0.90f, r = MAT_FABRIC),
                Ring(0f, -0.09f, -0.008f, 0.047f, 0.050f, 0.36f, shade = 0.96f, r = MAT_FABRIC, crease = 0.026f),
                Ring(0f, -0.205f, -0.003f, 0.036f, 0.038f, 0.78f, shade = 0.84f, r = MAT_FABRIC, crease = 0.036f),
                Ring(0f, -YoungRunnerKinematics.SHIN_LEN + 0.032f, 0f, 0.033f, 0.035f, 1.0f, shade = 0.76f, r = MAT_TRIM)
            ),
            segs = 14
        )
        val ay = -YoungRunnerKinematics.SHIN_LEN
        // 100% sculpted lofted running sneaker pointing forward (+Z) — ZERO boxes!
        // Sculpted cushioned midsole & outsole rocker profile
        tubeAlong(
            points = arrayOf(
                floatArrayOf(0f, ay - 0.018f, -0.042f),
                floatArrayOf(0f, ay - 0.018f, 0.018f),
                floatArrayOf(0f, ay - 0.016f, 0.088f),
                floatArrayOf(0f, ay - 0.010f, 0.146f),
                floatArrayOf(0f, ay - 0.003f, 0.168f)
            ),
            radiiX = floatArrayOf(0.041f, 0.044f, 0.045f, 0.040f, 0.022f),
            radiiY = floatArrayOf(0.016f, 0.015f, 0.013f, 0.011f, 0.008f),
            segs = 12,
            rMat = MAT_TRIM,
            shades = floatArrayOf(0.86f, 0.92f, 0.94f, 0.92f, 0.82f)
        )
        // Sculpted upper sneaker vamp, heel counter & rounded toe box
        tubeAlong(
            points = arrayOf(
                floatArrayOf(0f, ay + 0.012f, -0.038f),
                floatArrayOf(0f, ay + 0.016f, 0.012f),
                floatArrayOf(0f, ay + 0.009f, 0.072f),
                floatArrayOf(0f, ay + 0.005f, 0.130f),
                floatArrayOf(0f, ay + 0.003f, 0.158f)
            ),
            radiiX = floatArrayOf(0.038f, 0.041f, 0.041f, 0.035f, 0.018f),
            radiiY = floatArrayOf(0.032f, 0.030f, 0.026f, 0.020f, 0.012f),
            segs = 12,
            rMat = MAT_FABRIC,
            shades = floatArrayOf(0.84f, 0.94f, 1.00f, 0.98f, 0.88f)
        )
        // Subtle raised heel collar tab with metallic reflective accent for clear chase-cam readability
        ellipsoid(
            cx = 0f, cy = ay + 0.026f, cz = -0.048f,
            rx = 0.024f, ry = 0.012f, rz = 0.010f,
            rMat = MAT_TRIM, shadeBase = 0.96f, bVal = METAL_ON, latSteps = 4, segs = 8
        )
    }.build()

    private fun buildFlowingScarf(): GpuMesh = Builder().apply {
        // Curved neck wrap hugging shoulders smoothly
        tubeAlong(
            points = arrayOf(
                floatArrayOf(-0.105f, 0.435f, 0.018f),
                floatArrayOf(-0.088f, 0.422f, -0.095f),
                floatArrayOf(0.0f, 0.415f, -0.128f),
                floatArrayOf(0.088f, 0.422f, -0.095f),
                floatArrayOf(0.105f, 0.435f, 0.018f)
            ),
            radiiX = floatArrayOf(0.024f, 0.028f, 0.032f, 0.028f, 0.024f),
            radiiY = floatArrayOf(0.018f, 0.022f, 0.024f, 0.022f, 0.018f),
            segs = 8,
            rMat = MAT_TRIM,
            shades = floatArrayOf(0.86f, 0.94f, 1.0f, 0.94f, 0.86f),
            bVal = METAL_ON
        )
        // Twin softly rippling windswept cloth scarf tails
        tubeAlong(
            points = arrayOf(
                floatArrayOf(-0.042f, 0.412f, -0.145f),
                floatArrayOf(-0.062f, 0.340f, -0.225f),
                floatArrayOf(-0.048f, 0.258f, -0.285f),
                floatArrayOf(-0.068f, 0.188f, -0.340f)
            ),
            radiiX = floatArrayOf(0.032f, 0.036f, 0.030f, 0.016f),
            radiiY = floatArrayOf(0.010f, 0.011f, 0.009f, 0.006f),
            segs = 8,
            rMat = MAT_TRIM,
            shades = floatArrayOf(0.96f, 0.92f, 0.88f, 0.80f),
            bVal = METAL_ON
        )
        tubeAlong(
            points = arrayOf(
                floatArrayOf(0.048f, 0.412f, -0.142f),
                floatArrayOf(0.068f, 0.352f, -0.212f),
                floatArrayOf(0.056f, 0.285f, -0.268f),
                floatArrayOf(0.072f, 0.224f, -0.315f)
            ),
            radiiX = floatArrayOf(0.028f, 0.032f, 0.026f, 0.014f),
            radiiY = floatArrayOf(0.009f, 0.010f, 0.008f, 0.005f),
            segs = 8,
            rMat = MAT_TRIM,
            shades = floatArrayOf(0.96f, 0.92f, 0.88f, 0.80f),
            bVal = METAL_ON
        )
    }.build()

    private fun buildShoulderCrest(): GpuMesh = Builder().apply {
        // Curved sculpted shoulder epaulets hugging deltoid contour (ZERO boxes!)
        for (side in floatArrayOf(-1f, 1f)) {
            tubeAlong(
                points = arrayOf(
                    floatArrayOf(side * 0.132f, 0.435f, -0.028f),
                    floatArrayOf(side * 0.184f, 0.418f, -0.010f),
                    floatArrayOf(side * 0.214f, 0.382f, 0.008f)
                ),
                radiiX = floatArrayOf(0.032f, 0.044f, 0.034f),
                radiiY = floatArrayOf(0.016f, 0.020f, 0.015f),
                segs = 8,
                rMat = MAT_TRIM,
                shades = floatArrayOf(0.92f, 1.02f, 0.90f),
                bVal = METAL_ON
            )
        }
    }.build()

    /**
     * Sculpted draped fabric hood cowl that sits cleanly over the back, crown, and sides
     * of a rigged character's Head bone while leaving the front face naturally open.
     */
    private fun buildDrapedHoodCap(): GpuMesh = Builder().apply {
        // Outer rounded hood shell shifted slightly backward (-Z) so the face (+Z) stays visible in Showroom
        val segs = 14
        val rings = listOf(
            // Base neck collar drape hugging shoulders behind neck
            Triple(0.00f, -0.028f, floatArrayOf(0.128f, 0.145f, 0.72f)),
            Triple(0.055f, -0.036f, floatArrayOf(0.142f, 0.158f, 0.84f)),
            Triple(0.135f, -0.032f, floatArrayOf(0.148f, 0.162f, 0.96f)),
            Triple(0.215f, -0.024f, floatArrayOf(0.140f, 0.150f, 1.02f)),
            Triple(0.275f, -0.018f, floatArrayOf(0.112f, 0.122f, 0.98f)),
            Triple(0.305f, -0.026f, floatArrayOf(0.055f, 0.068f, 0.92f))
        )
        // Build back/sides/top cowl arc from ~30 deg to ~330 deg (leaving front +Z opening clear)
        val startAngle = 0.72f // radians from +X toward +Z (leaves front cone open)
        val endAngle = (PI * 2.0).toFloat() - 0.72f
        val pos = Array(rings.size) { Array(segs + 1) { FloatArray(3) } }
        val nrm = Array(rings.size) { Array(segs + 1) { FloatArray(3) } }
        for (ri in rings.indices) {
            val cy = rings[ri].first
            val cz = rings[ri].second
            val rx = rings[ri].third[0]
            val rz = rings[ri].third[1]
            for (si in 0..segs) {
                val u = si.toFloat() / segs
                val th = startAngle + (endAngle - startAngle) * u
                val fold = 1f + 0.028f * sin(u * PI.toFloat() * 5f + ri * 0.6f)
                // glTF character faces +Z, so theta=PI/2 points forward (+Z). Shift angle by +PI/2 so open gap sits at +Z.
                val worldTh = th + PI.toFloat() * 0.5f
                val cx = cos(worldTh) * rx * fold
                val pz = cz + sin(worldTh) * rz * fold
                pos[ri][si][0] = cx
                pos[ri][si][1] = cy
                pos[ri][si][2] = pz
                val nx = cos(worldTh)
                val nz = sin(worldTh)
                val ny = if (ri >= rings.size - 2) 0.55f else 0.12f
                val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-4f)
                nrm[ri][si][0] = nx / len
                nrm[ri][si][1] = ny / len
                nrm[ri][si][2] = nz / len
            }
        }
        for (ri in 0 until rings.lastIndex) {
            val sh0 = rings[ri].third[2]
            val sh1 = rings[ri + 1].third[2]
            val v0 = ri.toFloat() / rings.lastIndex
            val v1 = (ri + 1).toFloat() / rings.lastIndex
            for (si in 0 until segs) {
                val u0 = si.toFloat() / segs
                val u1 = (si + 1).toFloat() / segs
                val p00 = pos[ri][si]; val n00 = nrm[ri][si]
                val p10 = pos[ri + 1][si]; val n10 = nrm[ri + 1][si]
                val p11 = pos[ri + 1][si + 1]; val n11 = nrm[ri + 1][si + 1]
                val p01 = pos[ri][si + 1]; val n01 = nrm[ri][si + 1]
                // Outer surface
                vert(p00[0], p00[1], p00[2], n00[0], n00[1], n00[2], MAT_FABRIC, sh0, 0f, u0, v0)
                vert(p10[0], p10[1], p10[2], n10[0], n10[1], n10[2], MAT_FABRIC, sh1, 0f, u0, v1)
                vert(p11[0], p11[1], p11[2], n11[0], n11[1], n11[2], MAT_FABRIC, sh1, 0f, u1, v1)
                vert(p00[0], p00[1], p00[2], n00[0], n00[1], n00[2], MAT_FABRIC, sh0, 0f, u0, v0)
                vert(p11[0], p11[1], p11[2], n11[0], n11[1], n11[2], MAT_FABRIC, sh1, 0f, u1, v1)
                vert(p01[0], p01[1], p01[2], n01[0], n01[1], n01[2], MAT_FABRIC, sh0, 0f, u1, v0)
            }
        }
        // Soft curved crown cap closing the top of the hood cleanly
        val topIdx = rings.lastIndex
        for (si in 0 until segs) {
            val a = pos[topIdx][si]; val b = pos[topIdx][si + 1]
            vert(0f, 0.312f, -0.022f, 0f, 1f, 0f, MAT_FABRIC, 0.96f, 0f, 0.5f, 1f)
            vert(a[0], a[1], a[2], 0f, 0.85f, -0.25f, MAT_FABRIC, 0.90f, 0f, 0.2f, 0.9f)
            vert(b[0], b[1], b[2], 0f, 0.85f, -0.25f, MAT_FABRIC, 0.90f, 0f, 0.8f, 0.9f)
        }
        // Soft draped point/fold at the back of the hood for unmistakable mysterious silhouette
        tubeAlong(
            points = arrayOf(
                floatArrayOf(0f, 0.26f, -0.115f),
                floatArrayOf(0f, 0.19f, -0.165f),
                floatArrayOf(0f, 0.09f, -0.160f),
                floatArrayOf(0f, 0.01f, -0.130f)
            ),
            radiiX = floatArrayOf(0.068f, 0.056f, 0.062f, 0.088f),
            radiiY = floatArrayOf(0.036f, 0.038f, 0.032f, 0.022f),
            segs = 10,
            rMat = MAT_FABRIC,
            shades = floatArrayOf(0.95f, 0.88f, 0.78f, 0.70f)
        )
    }.build()
}
