package com.example.game.renderer

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

class GpuMesh(
    private val vertices: FloatArray
) {
    companion object {
        const val FLOATS_PER_VERTEX = 11
        private const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4

        fun merge(vararg meshes: GpuMesh): GpuMesh {
            var total = 0
            for (m in meshes) total += m.vertices.size
            val out = FloatArray(total)
            var off = 0
            for (m in meshes) {
                System.arraycopy(m.vertices, 0, out, off, m.vertices.size)
                off += m.vertices.size
            }
            return GpuMesh(out)
        }
    }

    val vertexCount: Int = vertices.size / FLOATS_PER_VERTEX
    private var vboId: Int = 0

    fun uploadToGpu() {
        val buffer: FloatBuffer = ByteBuffer
            .allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
        buffer.position(0)

        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        vboId = ids[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, buffer, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun draw(shader: ShaderProgram) {
        if (vboId == 0 || vertexCount == 0 || shader.aPosition < 0) return
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)

        GLES20.glEnableVertexAttribArray(shader.aPosition)
        GLES20.glVertexAttribPointer(shader.aPosition, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 0)

        if (shader.aNormal >= 0) {
            GLES20.glEnableVertexAttribArray(shader.aNormal)
            GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 3 * 4)
        }
        if (shader.aColor >= 0) {
            GLES20.glEnableVertexAttribArray(shader.aColor)
            GLES20.glVertexAttribPointer(shader.aColor, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 6 * 4)
        }
        if (shader.aTexCoord >= 0) {
            GLES20.glEnableVertexAttribArray(shader.aTexCoord)
            GLES20.glVertexAttribPointer(shader.aTexCoord, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, 9 * 4)
        }

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(shader.aPosition)
        if (shader.aNormal >= 0) GLES20.glDisableVertexAttribArray(shader.aNormal)
        if (shader.aColor >= 0) GLES20.glDisableVertexAttribArray(shader.aColor)
        if (shader.aTexCoord >= 0) GLES20.glDisableVertexAttribArray(shader.aTexCoord)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }
}

class BotanicalTreeGpu(
    val barkMesh: GpuMesh,
    val canopyMesh: GpuMesh
) {
    fun uploadToGpu() {
        barkMesh.uploadToGpu()
        canopyMesh.uploadToGpu()
    }
}

object MeshFactory {

    private data class LoftRing(
        val cx: Float,
        val cy: Float,
        val cz: Float,
        val rx: Float,
        val rz: Float,
        val vCoord: Float,
        val shade: Float = 1f,
        val matChannelR: Float = 1f,
        val matChannelB: Float = 0f,
        val twistRad: Float = 0f,
        val furrowAmp: Float = 0f
    )

    private class Builder {
        private val list = ArrayList<Float>(4096)

        fun v(
            x: Float, y: Float, z: Float,
            nx: Float, ny: Float, nz: Float,
            cr: Float, cg: Float, cb: Float,
            u: Float, v: Float
        ) {
            list.add(x); list.add(y); list.add(z)
            list.add(nx); list.add(ny); list.add(nz)
            list.add(cr); list.add(cg); list.add(cb)
            list.add(u); list.add(v)
        }

        fun triSmooth(
            p1: FloatArray, n1: FloatArray, c1: FloatArray, uv1: Pair<Float, Float>,
            p2: FloatArray, n2: FloatArray, c2: FloatArray, uv2: Pair<Float, Float>,
            p3: FloatArray, n3: FloatArray, c3: FloatArray, uv3: Pair<Float, Float>
        ) {
            v(p1[0], p1[1], p1[2], n1[0], n1[1], n1[2], c1[0], c1[1], c1[2], uv1.first, uv1.second)
            v(p2[0], p2[1], p2[2], n2[0], n2[1], n2[2], c2[0], c2[1], c2[2], uv2.first, uv2.second)
            v(p3[0], p3[1], p3[2], n3[0], n3[1], n3[2], c3[0], c3[1], c3[2], uv3.first, uv3.second)
        }

        fun triFlat(
            p1: FloatArray, p2: FloatArray, p3: FloatArray,
            cr: Float, cg: Float, cb: Float,
            uv1: Pair<Float, Float> = 0f to 0f,
            uv2: Pair<Float, Float> = 1f to 0f,
            uv3: Pair<Float, Float> = 0f to 1f
        ) {
            val ux = p2[0] - p1[0]; val uy = p2[1] - p1[1]; val uz = p2[2] - p1[2]
            val vx = p3[0] - p1[0]; val vy = p3[1] - p1[1]; val vz = p3[2] - p1[2]
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            nx /= len; ny /= len; nz /= len
            v(p1[0], p1[1], p1[2], nx, ny, nz, cr, cg, cb, uv1.first, uv1.second)
            v(p2[0], p2[1], p2[2], nx, ny, nz, cr, cg, cb, uv2.first, uv2.second)
            v(p3[0], p3[1], p3[2], nx, ny, nz, cr, cg, cb, uv3.first, uv3.second)
        }

        /**
         * Smoothly lofts elliptical organic cross-sections with continuous vertex normals and seamless UVs.
         */
        fun addLoftedProfile(
            rings: List<LoftRing>,
            segments: Int,
            closeBottom: Boolean = true,
            closeTop: Boolean = true,
            uScale: Float = 1f
        ) {
            if (rings.size < 2) return
            val ringPos = Array(rings.size) { Array(segments + 1) { FloatArray(3) } }
            val ringNorm = Array(rings.size) { Array(segments + 1) { FloatArray(3) } }

            for (r in rings.indices) {
                val rg = rings[r]
                for (s in 0..segments) {
                    val theta = (s.toFloat() / segments) * (PI.toFloat() * 2f) + rg.twistRad
                    val furrow = if (rg.furrowAmp > 0f) {
                        1f + rg.furrowAmp * sin(theta * 5f + r * 0.7f) + rg.furrowAmp * 0.5f * cos(theta * 3f)
                    } else 1f
                    val px = rg.cx + cos(theta) * rg.rx * furrow
                    val pz = rg.cz + sin(theta) * rg.rz * furrow
                    ringPos[r][s][0] = px
                    ringPos[r][s][1] = rg.cy
                    ringPos[r][s][2] = pz

                    // Compute smooth outward normal weighted by tangent & slope
                    val drx = if (r < rings.lastIndex) rings[r + 1].rx - rg.rx else rg.rx - rings[r - 1].rx
                    val dcy = if (r < rings.lastIndex) rings[r + 1].cy - rg.cy else rg.cy - rings[r - 1].cy
                    val nySlope = if (absVal(dcy) > 1e-4f) -drx / dcy else 0f
                    var nx = cos(theta) / max(rg.rx, 0.01f)
                    var nz = sin(theta) / max(rg.rz, 0.01f)
                    var ny = nySlope * max(rg.rx, 0.01f)
                    val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
                    ringNorm[r][s][0] = nx / len
                    ringNorm[r][s][1] = ny / len
                    ringNorm[r][s][2] = nz / len
                }
            }

            for (r in 0 until rings.lastIndex) {
                val rg0 = rings[r]
                val rg1 = rings[r + 1]
                val c0 = floatArrayOf(rg0.matChannelR, rg0.shade, rg0.matChannelB)
                val c1 = floatArrayOf(rg1.matChannelR, rg1.shade, rg1.matChannelB)
                for (s in 0 until segments) {
                    val u0 = (s.toFloat() / segments) * uScale
                    val u1 = ((s + 1).toFloat() / segments) * uScale
                    triSmooth(
                        ringPos[r][s], ringNorm[r][s], c0, u0 to rg0.vCoord,
                        ringPos[r + 1][s], ringNorm[r + 1][s], c1, u0 to rg1.vCoord,
                        ringPos[r + 1][s + 1], ringNorm[r + 1][s + 1], c1, u1 to rg1.vCoord
                    )
                    triSmooth(
                        ringPos[r][s], ringNorm[r][s], c0, u0 to rg0.vCoord,
                        ringPos[r + 1][s + 1], ringNorm[r + 1][s + 1], c1, u1 to rg1.vCoord,
                        ringPos[r][s + 1], ringNorm[r][s + 1], c0, u1 to rg0.vCoord
                    )
                }
            }

            if (closeBottom) {
                val b = rings.first()
                val center = floatArrayOf(b.cx, b.cy, b.cz)
                val down = floatArrayOf(0f, -1f, 0f)
                val col = floatArrayOf(b.matChannelR, b.shade * 0.7f, b.matChannelB)
                for (s in 0 until segments) {
                    triSmooth(center, down, col, 0.5f to b.vCoord, ringPos[0][s + 1], down, col, 1f to b.vCoord, ringPos[0][s], down, col, 0f to b.vCoord)
                }
            }

            if (closeTop) {
                val t = rings.last()
                val lastIdx = rings.lastIndex
                val center = floatArrayOf(t.cx, t.cy, t.cz)
                val up = floatArrayOf(0f, 1f, 0f)
                val col = floatArrayOf(t.matChannelR, t.shade * 1.04f, t.matChannelB)
                for (s in 0 until segments) {
                    triSmooth(center, up, col, 0.5f to t.vCoord, ringPos[lastIdx][s], up, col, 0f to t.vCoord, ringPos[lastIdx][s + 1], up, col, 1f to t.vCoord)
                }
            }
        }

        /**
         * Adds a curved swept tree branch with natural organic bend and taper.
         */
        fun addSweptBranch(
            sx: Float, sy: Float, sz: Float,
            dx: Float, dy: Float, dz: Float,
            rStart: Float, rEnd: Float,
            segments: Int = 7,
            steps: Int = 4,
            droopY: Float = -0.18f
        ) {
            val rings = ArrayList<LoftRing>(steps + 1)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val bend = sin(t * PI.toFloat()) * droopY
                val cx = sx + dx * t
                val cy = sy + dy * t + bend
                val cz = sz + dz * t
                val r = rStart + (rEnd - rStart) * t
                rings.add(
                    LoftRing(
                        cx = cx, cy = cy, cz = cz,
                        rx = r, rz = r,
                        vCoord = t * 1.6f,
                        shade = 0.80f + 0.22f * t,
                        furrowAmp = 0.06f
                    )
                )
            }
            addLoftedProfile(rings, segments, closeBottom = false, closeTop = true)
        }

        /**
         * Adds a botanical crossed-bough leaf/needle card cluster (3 intersecting arched planes)
         * sampled with alpha-cutout foliage textures.
         */
        fun addFoliageBoughCluster(
            cx: Float, cy: Float, cz: Float,
            width: Float, height: Float,
            seedAngle: Float,
            shade: Float = 0.95f
        ) {
            val planes = 3
            for (p in 0 until planes) {
                val ang = seedAngle + p * (PI.toFloat() / planes)
                val ca = cos(ang); val sa = sin(ang)
                val hw = width * 0.5f
                val hh = height * 0.5f
                val arch = width * 0.14f
                val droop = -height * 0.12f

                // Gently arched 2x2 patch so leaves drape naturally rather than crisp flat planes
                val p00 = floatArrayOf(cx - hw * ca, cy - hh + droop, cz - hw * sa)
                val p10 = floatArrayOf(cx + hw * ca, cy - hh + droop, cz + hw * sa)
                val pm0 = floatArrayOf(cx + arch * (-sa), cy - hh * 0.15f, cz + arch * ca)
                val p01 = floatArrayOf(cx - hw * 0.88f * ca, cy + hh, cz - hw * 0.88f * sa)
                val p11 = floatArrayOf(cx + hw * 0.88f * ca, cy + hh, cz + hw * 0.88f * sa)
                val pm1 = floatArrayOf(cx + arch * 0.8f * (-sa), cy + hh * 0.92f, cz + arch * 0.8f * ca)

                triFlat(p00, pm0, pm1, 0f, shade * 0.88f, 0f, 0f to 1f, 0.5f to 0.55f, 0.5f to 0.05f)
                triFlat(p00, pm1, p01, 0f, shade, 0f, 0f to 1f, 0.5f to 0.05f, 0f to 0f)
                triFlat(pm0, p10, p11, 0f, shade * 0.92f, 0f, 0.5f to 0.55f, 1f to 1f, 1f to 0f)
                triFlat(pm0, p11, pm1, 0f, shade * 1.05f, 0f, 0.5f to 0.55f, 1f to 0f, 0.5f to 0.05f)
            }
        }

        /**
         * Adds a smooth anatomical ellipsoid via latitude/longitude rings (for cranium, shoulder, boulder).
         */
        fun addSculptedEllipsoid(
            cx: Float, cy: Float, cz: Float,
            rx: Float, ry: Float, rz: Float,
            latSteps: Int = 6,
            lonSteps: Int = 12,
            cr: Float = 1f,
            shade: Float = 1f,
            cb: Float = 0f,
            cragAmp: Float = 0f
        ) {
            val rings = ArrayList<LoftRing>(latSteps + 1)
            for (i in 0..latSteps) {
                val phi = -PI.toFloat() * 0.5f + (i.toFloat() / latSteps) * PI.toFloat()
                val ringRScale = cos(phi).coerceAtLeast(0.04f)
                val y = cy + sin(phi) * ry
                val noiseMod = if (cragAmp > 0f) 1f + cragAmp * sin(i * 2.4f) else 1f
                rings.add(
                    LoftRing(
                        cx = cx, cy = y, cz = cz,
                        rx = rx * ringRScale * noiseMod,
                        rz = rz * ringRScale * noiseMod,
                        vCoord = i.toFloat() / latSteps,
                        shade = shade * (0.85f + 0.15f * sin(phi)),
                        matChannelR = cr,
                        matChannelB = cb,
                        furrowAmp = cragAmp * 0.7f
                    )
                )
            }
            addLoftedProfile(rings, lonSteps, closeBottom = false, closeTop = false)
        }

        fun build(): GpuMesh = GpuMesh(list.toFloatArray())
        private fun absVal(x: Float): Float = if (x < 0f) -x else x
    }

    // =========================================================================
    // CONT0URED FOREST FLOOR, HORIZON & REALISTIC BOTANICAL PROPS
    // =========================================================================

    fun buildGroundMesh(): GpuMesh {
        val b = Builder()
        val xBands = floatArrayOf(-58f, -28f, -15f, -7.8f, -4.7f, -2.5f, -1.2f, 0f, 1.2f, 2.5f, 4.7f, 7.8f, 15f, 28f, 58f)
        val yHeights = floatArrayOf(3.1f, 2.1f, 1.15f, 0.42f, 0.16f, 0.03f, -0.02f, 0.01f, -0.02f, 0.03f, 0.16f, 0.42f, 1.15f, 2.1f, 3.1f)
        val zMin = -12f
        val zMax = 114f
        val zSteps = 22
        val dz = (zMax - zMin) / zSteps

        for (iz in 0 until zSteps) {
            val z0 = zMin + iz * dz
            val z1 = z0 + dz
            for (ix in 0 until xBands.size - 1) {
                val x0 = xBands[ix]
                val x1 = xBands[ix + 1]
                // Gentle natural ground undulation away from the worn trail center
                val bump00 = yHeights[ix] + (if (kotlin.math.abs(x0) > 4f) sin(z0 * 0.16f + x0 * 0.3f) * 0.08f else 0f)
                val bump10 = yHeights[ix + 1] + (if (kotlin.math.abs(x1) > 4f) sin(z0 * 0.16f + x1 * 0.3f) * 0.08f else 0f)
                val bump01 = yHeights[ix] + (if (kotlin.math.abs(x0) > 4f) sin(z1 * 0.16f + x0 * 0.3f) * 0.08f else 0f)
                val bump11 = yHeights[ix + 1] + (if (kotlin.math.abs(x1) > 4f) sin(z1 * 0.16f + x1 * 0.3f) * 0.08f else 0f)

                val p00 = floatArrayOf(x0, bump00, z0)
                val p10 = floatArrayOf(x1, bump10, z0)
                val p01 = floatArrayOf(x0, bump01, z1)
                val p11 = floatArrayOf(x1, bump11, z1)
                val up = floatArrayOf(0f, 1f, 0f)
                val col = floatArrayOf(1f, 1f, 0f)
                b.triSmooth(p00, up, col, 0f to 0f, p01, up, col, 0f to 1f, p11, up, col, 1f to 1f)
                b.triSmooth(p00, up, col, 0f to 0f, p11, up, col, 1f to 1f, p10, up, col, 1f to 0f)
            }
        }
        return b.build()
    }

    fun buildScreenSkyQuad(): GpuMesh {
        val b = Builder()
        val p0 = floatArrayOf(-1f, -1f, 0.999f)
        val p1 = floatArrayOf(1f, -1f, 0.999f)
        val p2 = floatArrayOf(1f, 1f, 0.999f)
        val p3 = floatArrayOf(-1f, 1f, 0.999f)
        b.triFlat(p0, p1, p2, 1f, 1f, 0f, 0f to 0f, 1f to 0f, 1f to 1f)
        b.triFlat(p0, p2, p3, 1f, 1f, 0f, 0f to 0f, 1f to 1f, 0f to 1f)
        return b.build()
    }

    fun buildQuadUnit(): GpuMesh {
        val b = Builder()
        val p0 = floatArrayOf(-0.5f, 0f, -0.5f)
        val p1 = floatArrayOf(0.5f, 0f, -0.5f)
        val p2 = floatArrayOf(0.5f, 0f, 0.5f)
        val p3 = floatArrayOf(-0.5f, 0f, 0.5f)
        b.triFlat(p0, p3, p2, 1f, 1f, 0f, 0f to 0f, 0f to 1f, 1f to 1f)
        b.triFlat(p0, p2, p1, 1f, 1f, 0f, 0f to 0f, 1f to 1f, 1f to 0f)
        return b.build()
    }

    fun buildVerticalQuad(): GpuMesh {
        val b = Builder()
        val p0 = floatArrayOf(-0.5f, -0.5f, 0f)
        val p1 = floatArrayOf(0.5f, -0.5f, 0f)
        val p2 = floatArrayOf(0.5f, 0.5f, 0f)
        val p3 = floatArrayOf(-0.5f, 0.5f, 0f)
        b.triFlat(p0, p1, p2, 1f, 1f, 0f, 0f to 0f, 1f to 0f, 1f to 1f)
        b.triFlat(p0, p2, p3, 1f, 1f, 0f, 0f to 0f, 1f to 1f, 0f to 1f)
        return b.build()
    }

    fun buildHorizonRidge(): GpuMesh {
        val b = Builder()
        val peaks = 88
        val startX = -225f
        val endX = 225f
        val step = (endX - startX) / peaks
        for (i in 0 until peaks) {
            val x0 = startX + i * step
            val x1 = x0 + step
            val h0 = 7.2f + 4.8f * sin(i * 0.65f) + 2.6f * cos(i * 1.4f)
            val h1 = 7.2f + 4.8f * sin((i + 1) * 0.65f) + 2.6f * cos((i + 1) * 1.4f)
            val xm = (x0 + x1) * 0.5f
            val hm = max(h0, h1) + 2.2f * ((sin(i * 2.1f) + 1f) * 0.5f)
            b.triFlat(floatArrayOf(x0, -2f, 0f), floatArrayOf(x1, -2f, 0f), floatArrayOf(xm, hm.coerceAtLeast(4.5f), 0f), 1f, 0.72f, 0f, 0f to 0f, 1f to 0f, 0.5f to 1f)
        }
        return b.build()
    }

    /**
     * Multi-plane curved woodland fern & bracken cluster (rendered with alpha-cutout fern texture).
     */
    fun buildFernClusterMesh(): GpuMesh {
        val b = Builder()
        for (k in 0 until 4) {
            val ang = k * (PI.toFloat() / 4f) + 0.18f
            val ca = cos(ang); val sa = sin(ang)
            val hw = 0.72f
            val midH = 0.68f
            val topH = 1.24f
            val tiltMid = 0.14f
            val tiltTop = 0.42f
            val p0 = floatArrayOf(-hw * ca, 0f, -hw * sa)
            val p1 = floatArrayOf(hw * ca, 0f, hw * sa)
            val pm1 = floatArrayOf(hw * 1.1f * ca + tiltMid * (-sa), midH, hw * 1.1f * sa + tiltMid * ca)
            val pm0 = floatArrayOf(-hw * 1.1f * ca + tiltMid * (-sa), midH, -hw * 1.1f * sa + tiltMid * ca)
            val pt1 = floatArrayOf(hw * 0.92f * ca + tiltTop * (-sa), topH, hw * 0.92f * sa + tiltTop * ca)
            val pt0 = floatArrayOf(-hw * 0.92f * ca + tiltTop * (-sa), topH, -hw * 0.92f * sa + tiltTop * ca)
            b.triFlat(p0, p1, pm1, 0f, 0.85f, 0f, 0f to 1f, 1f to 1f, 1f to 0.5f)
            b.triFlat(p0, pm1, pm0, 0f, 0.85f, 0f, 0f to 1f, 1f to 0.5f, 0f to 0.5f)
            b.triFlat(pm0, pm1, pt1, 0f, 1f, 0f, 0f to 0.5f, 1f to 0.5f, 1f to 0f)
            b.triFlat(pm0, pt1, pt0, 0f, 1f, 0f, 0f to 0.5f, 1f to 0f, 0f to 0f)
        }
        return b.build()
    }

    /**
     * Sprawling mossy fallen timber & surface root ridge flanking the forest trail.
     */
    fun buildFallenLogMesh(): GpuMesh {
        val b = Builder()
        val rings = listOf(
            LoftRing(-0.95f, 0.16f, -0.15f, 0.24f, 0.22f, 0f, 0.82f, furrowAmp = 0.10f),
            LoftRing(-0.30f, 0.21f, 0.04f, 0.22f, 0.21f, 0.7f, 0.95f, furrowAmp = 0.09f),
            LoftRing(0.35f, 0.19f, 0.12f, 0.19f, 0.18f, 1.4f, 0.92f, furrowAmp = 0.10f),
            LoftRing(0.95f, 0.12f, -0.05f, 0.15f, 0.14f, 2.1f, 0.80f, furrowAmp = 0.08f)
        )
        b.addLoftedProfile(rings, segments = 9, closeBottom = true, closeTop = true)
        return b.build()
    }

    /**
     * Weathered natural forest boulder / mossy rock outcrop.
     */
    fun buildBoulderMesh(): GpuMesh {
        val b = Builder()
        b.addSculptedEllipsoid(
            cx = 0f, cy = 0.26f, cz = 0f,
            rx = 0.52f, ry = 0.34f, rz = 0.45f,
            latSteps = 5, lonSteps = 9,
            cr = 1f, shade = 0.75f, cb = 0.65f, cragAmp = 0.14f
        )
        return b.build()
    }

    // =========================================================================
    // REALISTIC MULTI-SPECIES BOTANICAL 3D TREES (ROOTS + BRANCHES + FOLIAGE CARDS)
    // Zero cones, zero cylinders-on-cones, zero boxes, zero octahedrons.
    // =========================================================================

    private fun Builder.addRootButtresses(baseRadius: Float, rootCount: Int) {
        val step = (PI.toFloat() * 2f) / rootCount
        for (i in 0 until rootCount) {
            val ang = i * step + 0.3f * sin(i * 1.7f)
            val ca = cos(ang); val sa = sin(ang)
            val reach = baseRadius * (1.85f + 0.45f * cos(i * 2.3f))
            val rings = listOf(
                LoftRing(ca * baseRadius * 0.45f, 0.85f, sa * baseRadius * 0.45f, baseRadius * 0.34f, baseRadius * 0.34f, 0f, 0.86f, furrowAmp = 0.08f),
                LoftRing(ca * reach * 0.55f, 0.24f, sa * reach * 0.55f, baseRadius * 0.26f, baseRadius * 0.24f, 0.7f, 0.80f, furrowAmp = 0.09f),
                LoftRing(ca * reach, -0.04f, sa * reach, baseRadius * 0.10f, baseRadius * 0.10f, 1.4f, 0.70f, furrowAmp = 0.05f)
            )
            addLoftedProfile(rings, segments = 6, closeBottom = false, closeTop = true)
        }
    }

    fun buildPineBotanicalTree(): BotanicalTreeGpu {
        val bark = Builder()
        val canopy = Builder()

        bark.addRootButtresses(baseRadius = 0.50f, rootCount = 5)
        bark.addLoftedProfile(
            listOf(
                LoftRing(0f, -0.05f, 0f, 0.56f, 0.54f, 0.0f, 0.82f, furrowAmp = 0.10f),
                LoftRing(0.03f, 1.1f, -0.02f, 0.40f, 0.39f, 1.0f, 0.90f, twistRad = 0.08f, furrowAmp = 0.08f),
                LoftRing(0.07f, 2.8f, 0.03f, 0.31f, 0.30f, 2.4f, 0.95f, twistRad = 0.16f, furrowAmp = 0.07f),
                LoftRing(0.02f, 4.7f, 0.05f, 0.20f, 0.20f, 3.9f, 1.0f, twistRad = 0.24f, furrowAmp = 0.06f),
                LoftRing(-0.04f, 6.8f, 0.02f, 0.11f, 0.11f, 5.4f, 1.04f, twistRad = 0.32f, furrowAmp = 0.04f),
                LoftRing(-0.02f, 8.2f, 0f, 0.04f, 0.04f, 6.6f, 1.08f)
            ),
            segments = 11, closeBottom = false, closeTop = true
        )

        val tiers = listOf(2.5f to 1.65f, 3.8f to 1.48f, 5.1f to 1.25f, 6.3f to 0.98f, 7.4f to 0.72f)
        for ((tierIdx, tier) in tiers.withIndex()) {
            val (by, span) = tier
            val bCount = if (tierIdx < 3) 5 else 4
            for (b in 0 until bCount) {
                val ang = b * (PI.toFloat() * 2f / bCount) + tierIdx * 0.65f
                val dx = cos(ang) * span
                val dz = sin(ang) * span
                bark.addSweptBranch(0f, by, 0f, dx * 0.78f, 0.22f, dz * 0.78f, rStart = 0.085f, rEnd = 0.024f, droopY = -0.20f)
                canopy.addFoliageBoughCluster(
                    cx = dx * 0.72f,
                    cy = by + 0.16f,
                    cz = dz * 0.72f,
                    width = span * 1.38f,
                    height = 1.45f,
                    seedAngle = ang,
                    shade = 0.85f + 0.06f * tierIdx
                )
            }
        }
        canopy.addFoliageBoughCluster(0f, 8.15f, 0f, width = 1.35f, height = 1.45f, seedAngle = 0.5f, shade = 1.08f)
        return BotanicalTreeGpu(bark.build(), canopy.build())
    }

    fun buildOakBotanicalTree(): BotanicalTreeGpu {
        val bark = Builder()
        val canopy = Builder()

        bark.addRootButtresses(baseRadius = 0.60f, rootCount = 5)
        bark.addLoftedProfile(
            listOf(
                LoftRing(0f, -0.05f, 0f, 0.64f, 0.60f, 0f, 0.80f, furrowAmp = 0.12f),
                LoftRing(-0.06f, 1.2f, 0.04f, 0.44f, 0.42f, 1.1f, 0.90f, twistRad = 0.12f, furrowAmp = 0.10f),
                LoftRing(0.08f, 2.5f, -0.03f, 0.36f, 0.34f, 2.2f, 0.96f, twistRad = 0.24f, furrowAmp = 0.09f),
                LoftRing(0.04f, 3.6f, 0.02f, 0.26f, 0.25f, 3.1f, 1.02f, twistRad = 0.35f, furrowAmp = 0.07f)
            ),
            segments = 12, closeBottom = false, closeTop = true
        )

        val limbAngles = floatArrayOf(0.2f, 1.75f, 3.15f, 4.7f, 5.5f)
        for ((idx, ang) in limbAngles.withIndex()) {
            val len = 1.55f + (idx % 2) * 0.38f
            val sy = 2.2f + (idx % 3) * 0.42f
            val dx = cos(ang) * len
            val dz = sin(ang) * len
            val dy = 1.55f + (idx % 2) * 0.35f
            bark.addSweptBranch(0f, sy, 0f, dx, dy, dz, rStart = 0.16f, rEnd = 0.045f, droopY = 0.24f)
            canopy.addFoliageBoughCluster(
                cx = dx * 0.96f,
                cy = sy + dy + 0.18f,
                cz = dz * 0.96f,
                width = 2.25f,
                height = 1.85f,
                seedAngle = ang,
                shade = 0.90f + (idx % 2) * 0.12f
            )
            // Secondary inner bough
            canopy.addFoliageBoughCluster(
                cx = dx * 0.55f,
                cy = sy + dy * 0.72f,
                cz = dz * 0.55f,
                width = 1.75f,
                height = 1.50f,
                seedAngle = ang + 1.1f,
                shade = 0.84f
            )
        }
        canopy.addFoliageBoughCluster(0f, 5.15f, 0f, width = 2.4f, height = 1.95f, seedAngle = 0.9f, shade = 1.05f)
        return BotanicalTreeGpu(bark.build(), canopy.build())
    }

    fun buildCypressBotanicalTree(): BotanicalTreeGpu {
        val bark = Builder()
        val canopy = Builder()

        bark.addRootButtresses(baseRadius = 0.46f, rootCount = 4)
        bark.addLoftedProfile(
            listOf(
                LoftRing(0f, -0.05f, 0f, 0.50f, 0.48f, 0f, 0.82f, furrowAmp = 0.11f),
                LoftRing(0.02f, 1.8f, 0.02f, 0.35f, 0.35f, 1.5f, 0.92f, twistRad = 0.1f, furrowAmp = 0.09f),
                LoftRing(-0.02f, 4.2f, -0.02f, 0.25f, 0.25f, 3.4f, 0.98f, twistRad = 0.2f, furrowAmp = 0.07f),
                LoftRing(0.01f, 6.8f, 0f, 0.14f, 0.14f, 5.5f, 1.04f, furrowAmp = 0.05f),
                LoftRing(0f, 8.6f, 0f, 0.04f, 0.04f, 7.0f, 1.08f)
            ),
            segments = 10, closeBottom = false, closeTop = true
        )

        val heights = floatArrayOf(2.8f, 3.9f, 5.0f, 6.1f, 7.2f, 8.0f)
        for ((i, y) in heights.withIndex()) {
            val radius = (1.35f - i * 0.16f).coerceAtLeast(0.55f)
            val limbs = 4
            for (k in 0 until limbs) {
                val ang = k * (PI.toFloat() * 0.5f) + i * 0.45f
                val dx = cos(ang) * radius
                val dz = sin(ang) * radius
                bark.addSweptBranch(0f, y, 0f, dx * 0.72f, 0.48f, dz * 0.72f, rStart = 0.075f, rEnd = 0.02f, droopY = 0.10f)
                canopy.addFoliageBoughCluster(dx * 0.65f, y + 0.42f, dz * 0.65f, width = radius * 1.45f, height = 1.55f, seedAngle = ang, shade = 0.90f + i * 0.03f)
            }
        }
        return BotanicalTreeGpu(bark.build(), canopy.build())
    }

    fun buildTwinTrunkBotanicalTree(): BotanicalTreeGpu {
        val bark = Builder()
        val canopy = Builder()

        bark.addRootButtresses(baseRadius = 0.54f, rootCount = 5)
        bark.addLoftedProfile(
            listOf(
                LoftRing(0f, -0.05f, 0f, 0.56f, 0.50f, 0f, 0.82f, furrowAmp = 0.10f),
                LoftRing(0f, 0.9f, 0f, 0.42f, 0.36f, 0.9f, 0.90f, furrowAmp = 0.08f)
            ),
            segments = 10, closeBottom = false, closeTop = false
        )

        // Left & right forked stems
        for (side in floatArrayOf(-1f, 1f)) {
            val hTop = if (side < 0f) 4.4f else 4.9f
            bark.addLoftedProfile(
                listOf(
                    LoftRing(side * 0.18f, 0.75f, 0f, 0.25f, 0.24f, 0.7f, 0.88f, furrowAmp = 0.07f),
                    LoftRing(side * 0.42f, 2.2f, side * 0.08f, 0.20f, 0.19f, 2.0f, 0.95f, furrowAmp = 0.06f),
                    LoftRing(side * 0.64f, hTop, side * 0.04f, 0.11f, 0.11f, 3.8f, 1.02f, furrowAmp = 0.04f)
                ),
                segments = 8, closeBottom = false, closeTop = true
            )
            for (k in 0 until 3) {
                val ang = k * 2.1f + (if (side > 0f) 0.4f else 1.4f)
                val bx = side * 0.56f + cos(ang) * 0.95f
                val bz = sin(ang) * 0.95f
                bark.addSweptBranch(side * 0.52f, hTop - 1.1f, 0f, cos(ang) * 0.85f, 0.75f, sin(ang) * 0.85f, 0.09f, 0.025f, droopY = 0.12f)
                canopy.addFoliageBoughCluster(bx, hTop + 0.1f, bz, width = 1.9f, height = 1.65f, seedAngle = ang, shade = 0.92f)
            }
        }
        return BotanicalTreeGpu(bark.build(), canopy.build())
    }

    fun buildDeadwoodBotanicalTree(): BotanicalTreeGpu {
        val bark = Builder()
        val canopy = Builder()

        bark.addRootButtresses(baseRadius = 0.56f, rootCount = 5)
        bark.addLoftedProfile(
            listOf(
                LoftRing(0f, -0.05f, 0f, 0.58f, 0.54f, 0f, 0.78f, furrowAmp = 0.13f),
                LoftRing(0.14f, 1.4f, 0.05f, 0.40f, 0.37f, 1.2f, 0.85f, twistRad = 0.25f, furrowAmp = 0.12f),
                LoftRing(0.05f, 3.1f, -0.06f, 0.28f, 0.26f, 2.6f, 0.92f, twistRad = 0.45f, furrowAmp = 0.10f),
                LoftRing(-0.18f, 5.2f, 0.04f, 0.15f, 0.14f, 4.4f, 0.98f, twistRad = 0.65f, furrowAmp = 0.08f),
                LoftRing(-0.28f, 6.2f, 0.08f, 0.06f, 0.06f, 5.4f, 1.0f)
            ),
            segments = 10, closeBottom = false, closeTop = true
        )

        bark.addSweptBranch(0.08f, 2.4f, 0.02f, 1.35f, 1.45f, 0.35f, 0.15f, 0.03f, droopY = 0.18f)
        bark.addSweptBranch(-0.02f, 3.2f, -0.04f, -1.25f, 1.35f, -0.30f, 0.13f, 0.03f, droopY = 0.22f)
        bark.addSweptBranch(-0.10f, 4.1f, 0.02f, 0.55f, 1.15f, -0.85f, 0.10f, 0.02f, droopY = 0.14f)

        // Sparse hanging moss / dry remnant foliage wisps
        canopy.addFoliageBoughCluster(1.22f, 3.85f, 0.32f, width = 1.05f, height = 0.85f, seedAngle = 0.4f, shade = 0.62f)
        canopy.addFoliageBoughCluster(-1.15f, 4.55f, -0.25f, width = 0.95f, height = 0.80f, seedAngle = 1.9f, shade = 0.60f)
        return BotanicalTreeGpu(bark.build(), canopy.build())
    }

    // =========================================================================
    // ANATOMICAL LOFTED FALLBACK FOR "THE FOREST WANDERER"
    // Zero boxes, zero cones, zero octahedrons. Multi-ring elliptical anatomical lofting.
    // Note: Automatically bypassed whenever models/forest_wanderer.glb is bundled.
    // =========================================================================

    fun buildWandererJacketTorso(): GpuMesh {
        val b = Builder()
        // Organic adult torso: contoured pelvis hem -> natural waist -> ribcage -> broad adult deltoid shoulders -> folded collar
        val rings = listOf(
            LoftRing(0f, -0.11f, -0.01f, 0.215f, 0.135f, 0.0f, 0.78f, furrowAmp = 0.035f),
            LoftRing(0f, 0.02f, 0.00f, 0.195f, 0.125f, 0.25f, 0.86f, furrowAmp = 0.030f),
            LoftRing(0f, 0.20f, 0.01f, 0.185f, 0.122f, 0.55f, 0.92f, furrowAmp = 0.028f),
            LoftRing(0f, 0.42f, 0.015f, 0.225f, 0.142f, 0.85f, 0.98f, furrowAmp = 0.032f),
            LoftRing(0f, 0.58f, 0.01f, 0.268f, 0.148f, 1.15f, 1.04f, furrowAmp = 0.025f),
            LoftRing(0f, 0.66f, 0.005f, 0.225f, 0.132f, 1.32f, 1.00f, furrowAmp = 0.020f),
            LoftRing(0f, 0.71f, 0.01f, 0.135f, 0.120f, 1.45f, 0.92f)
        )
        b.addLoftedProfile(rings, segments = 16, closeBottom = true, closeTop = true)
        return b.build()
    }

    fun buildWandererHoodHead(): GpuMesh {
        val b = Builder()
        // Realistic anatomical adult cranium & neck proportion wrapped in soft draped outdoor hood folds
        b.addSculptedEllipsoid(
            cx = 0f, cy = 0.08f, cz = 0f,
            rx = 0.078f, ry = 0.085f, rz = 0.078f,
            latSteps = 4, lonSteps = 12,
            cr = 1f, shade = 0.75f
        )
        b.addLoftedProfile(
            listOf(
                LoftRing(0f, 0.05f, -0.02f, 0.155f, 0.158f, 0.0f, 0.86f, furrowAmp = 0.03f),
                LoftRing(0f, 0.15f, -0.03f, 0.168f, 0.178f, 0.4f, 0.95f, furrowAmp = 0.035f),
                LoftRing(0f, 0.26f, -0.025f, 0.154f, 0.168f, 0.8f, 1.02f, furrowAmp = 0.025f),
                LoftRing(0f, 0.34f, -0.01f, 0.105f, 0.120f, 1.1f, 0.96f),
                LoftRing(0f, 0.37f, 0.01f, 0.042f, 0.050f, 1.3f, 0.90f)
            ),
            segments = 16, closeBottom = false, closeTop = true
        )
        return b.build()
    }

    fun buildWandererBackpack(): GpuMesh {
        val b = Builder()
        // Contoured soft-shell expedition pack hugging upper spine (curved back panel + rounded dome top)
        b.addLoftedProfile(
            listOf(
                LoftRing(0f, -0.20f, -0.02f, 0.150f, 0.085f, 0.0f, 0.84f, furrowAmp = 0.025f),
                LoftRing(0f, -0.08f, -0.04f, 0.168f, 0.102f, 0.35f, 0.94f, furrowAmp = 0.02f),
                LoftRing(0f, 0.10f, -0.045f, 0.162f, 0.100f, 0.70f, 1.00f, furrowAmp = 0.02f),
                LoftRing(0f, 0.22f, -0.03f, 0.138f, 0.082f, 1.00f, 0.96f),
                LoftRing(0f, 0.26f, -0.01f, 0.075f, 0.050f, 1.15f, 0.88f)
            ),
            segments = 14, closeBottom = true, closeTop = true
        )
        // Top storm pocket
        b.addSculptedEllipsoid(0f, 0.20f, -0.07f, 0.135f, 0.055f, 0.068f, latSteps = 4, lonSteps = 10, cr = 1f, shade = 0.92f)
        // Curved shoulder straps wrapping forward around chest
        for (side in floatArrayOf(-1f, 1f)) {
            b.addSweptBranch(side * 0.11f, 0.21f, 0.02f, side * 0.02f, -0.26f, 0.14f, 0.032f, 0.024f, segments = 6, steps = 3, droopY = 0.05f)
        }
        return b.build()
    }

    fun buildWandererUpperArm(): GpuMesh {
        val b = Builder()
        b.addLoftedProfile(
            listOf(
                LoftRing(0f, 0.02f, 0f, 0.074f, 0.076f, 0.0f, 1.0f),
                LoftRing(0f, -0.08f, 0f, 0.068f, 0.070f, 0.4f, 0.96f, furrowAmp = 0.03f),
                LoftRing(0f, -0.20f, 0f, 0.060f, 0.062f, 0.8f, 0.92f, furrowAmp = 0.03f),
                LoftRing(0f, -0.28f, 0f, 0.054f, 0.056f, 1.1f, 0.88f)
            ),
            segments = 12, closeBottom = true, closeTop = true
        )
        return b.build()
    }

    fun buildWandererForearm(): GpuMesh {
        val b = Builder()
        b.addLoftedProfile(
            listOf(
                LoftRing(0f, 0.01f, 0f, 0.056f, 0.058f, 0.0f, 0.96f),
                LoftRing(0f, -0.10f, 0f, 0.050f, 0.052f, 0.5f, 0.92f, furrowAmp = 0.025f),
                LoftRing(0f, -0.22f, 0.01f, 0.042f, 0.044f, 1.0f, 0.86f)
            ),
            segments = 12, closeBottom = true, closeTop = true
        )
        // Natural sculpted gloved/cupped hand at end of sleeve
        b.addSculptedEllipsoid(0f, -0.27f, 0.02f, 0.038f, 0.052f, 0.046f, latSteps = 4, lonSteps = 10, cr = 0f, shade = 0.78f)
        return b.build()
    }

    fun buildWandererThigh(): GpuMesh {
        val b = Builder()
        b.addLoftedProfile(
            listOf(
                LoftRing(0f, 0.02f, 0f, 0.102f, 0.108f, 0.0f, 0.98f),
                LoftRing(0f, -0.12f, 0.01f, 0.095f, 0.102f, 0.45f, 0.94f, furrowAmp = 0.025f),
                LoftRing(0f, -0.26f, 0.005f, 0.080f, 0.085f, 0.90f, 0.90f, furrowAmp = 0.025f),
                LoftRing(0f, -0.35f, 0f, 0.072f, 0.076f, 1.20f, 0.86f)
            ),
            segments = 12, closeBottom = true, closeTop = true
        )
        return b.build()
    }

    fun buildWandererShinAndShoe(): GpuMesh {
        val b = Builder()
        // Muscular calf & slim ankle trouser taper
        b.addLoftedProfile(
            listOf(
                LoftRing(0f, 0.01f, 0f, 0.072f, 0.076f, 0.0f, 0.94f),
                LoftRing(0f, -0.11f, -0.012f, 0.075f, 0.082f, 0.45f, 0.92f, furrowAmp = 0.02f),
                LoftRing(0f, -0.26f, 0f, 0.056f, 0.060f, 0.95f, 0.86f),
                LoftRing(0f, -0.33f, 0.01f, 0.054f, 0.062f, 1.15f, 0.84f)
            ),
            segments = 12, closeBottom = true, closeTop = true
        )
        // Contoured trail running shoe upper & sculpted cushioned sole
        b.addSculptedEllipsoid(0f, -0.355f, 0.065f, 0.062f, 0.044f, 0.135f, latSteps = 5, lonSteps = 12, cr = 0f, shade = 0.92f)
        b.addSculptedEllipsoid(0f, -0.392f, 0.068f, 0.068f, 0.022f, 0.145f, latSteps = 4, lonSteps = 12, cr = 0f, shade = 1.15f)
        return b.build()
    }

    fun buildWandererScarf(): GpuMesh {
        val b = Builder()
        b.addLoftedProfile(
            listOf(
                LoftRing(0f, 0.65f, 0.01f, 0.155f, 0.140f, 0.0f, 1.0f, matChannelR = 0f, matChannelB = 1f),
                LoftRing(0f, 0.72f, 0.00f, 0.148f, 0.135f, 0.5f, 0.94f, matChannelR = 0f, matChannelB = 1f)
            ),
            segments = 14, closeBottom = true, closeTop = true
        )
        // Flowing curved neck scarf tail
        b.addLoftedProfile(
            listOf(
                LoftRing(-0.04f, 0.66f, -0.10f, 0.055f, 0.022f, 0.0f, 1.0f, matChannelR = 0f, matChannelB = 1f),
                LoftRing(-0.07f, 0.58f, -0.28f, 0.062f, 0.018f, 0.5f, 0.96f, matChannelR = 0f, matChannelB = 1f),
                LoftRing(-0.05f, 0.52f, -0.46f, 0.048f, 0.014f, 1.0f, 0.90f, matChannelR = 0f, matChannelB = 1f)
            ),
            segments = 8, closeBottom = true, closeTop = true
        )
        return b.build()
    }

    fun buildWandererCrest(): GpuMesh {
        val b = Builder()
        for (side in floatArrayOf(-1f, 1f)) {
            b.addSculptedEllipsoid(side * 0.25f, 0.59f, 0f, 0.088f, 0.045f, 0.115f, latSteps = 4, lonSteps = 10, cr = 0f, shade = 1.0f, cb = 1f)
        }
        b.addSculptedEllipsoid(0f, 0.54f, -0.26f, 0.065f, 0.065f, 0.032f, latSteps = 4, lonSteps = 10, cr = 0f, shade = 1.05f, cb = 1f)
        return b.build()
    }
}
