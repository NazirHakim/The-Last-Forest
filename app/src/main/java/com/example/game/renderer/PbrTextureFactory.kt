package com.example.game.renderer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.R
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class PbrTextureSet(
    val barkAlbedo: Int,
    val barkNormalRough: Int,
    val groundAlbedo: Int,
    val groundNormalRough: Int,
    val roadAlbedo: Int,
    val roadNormalRough: Int,
    val shoulderAlbedo: Int,
    val shoulderNormalRough: Int,
    val foliageAlbedo: Int,
    val foliageNormalRough: Int,
    val fernAlbedo: Int,
    val fabricAlbedo: Int,
    val fabricNormalRough: Int,
    val plasterWallAlbedo: Int,
    val plasterWallNormalRough: Int,
    val roofTileAlbedo: Int,
    val roofTileNormalRough: Int,
    val woodPlankAlbedo: Int,
    val woodPlankNormalRough: Int,
    val stoneCurbAlbedo: Int,
    val stoneCurbNormalRough: Int,
    val paintedMetalAlbedo: Int,
    val paintedMetalNormalRough: Int,
    val coinAlbedo: Int,
    val coinNormalRough: Int,
    val whiteDefault: Int,
    val flatNormalDefault: Int
)

object PbrTextureFactory {

    fun buildAll(context: Context?): PbrTextureSet {
        val whiteDefault = uploadSolidRgba(255, 255, 255, 255)
        val flatNormalDefault = uploadSolidRgba(128, 128, 255, 220)

        // Real Poly Haven CC0 photographic PBR textures bundled in app/src/main/assets/textures/
        val barkBmp = loadAssetBitmap(context, "textures/bark_brown_diff.jpg")
            ?: loadBitmapScaled(context, R.drawable.tex_forest_bark_1797607979059, 512)
            ?: synthesizeBarkFallback(256)
        val barkNorBmp = loadAssetBitmap(context, "textures/bark_brown_nor.jpg")
        val floorBmp = loadAssetBitmap(context, "textures/forest_floor_diff.jpg")
            ?: loadBitmapScaled(context, R.drawable.tex_forest_floor_1797607978395, 512)
            ?: synthesizeFloorFallback(256)
        val floorNorBmp = loadAssetBitmap(context, "textures/forest_floor_nor.jpg")
        val roadBmp = loadBitmapScaled(context, R.drawable.img_road_asphalt_1797694808635, 512)
            ?: synthesizeRoadAsphaltFallback(256)
        val shoulderBmp = loadAssetBitmap(context, "textures/mud_leaves_diff.jpg")
            ?: loadBitmapScaled(context, R.drawable.img_road_shoulder_1797694808603, 512)
            ?: synthesizeShoulderFallback(256)
        val shoulderNorBmp = loadAssetBitmap(context, "textures/mud_leaves_nor.jpg")
        val foliageRaw = loadBitmapScaled(context, R.drawable.tex_forest_foliage_1797607979788, 512)
            ?: synthesizeFoliageFallback(256)
        val fernRaw = loadBitmapScaled(context, R.drawable.tex_forest_fern_1797607991663, 512)
            ?: synthesizeFoliageFallback(256)

        val foliageCutout = applyBlackKeyCutout(foliageRaw, thresholdLow = 0.055f, thresholdHigh = 0.16f, purifyGreen = true)
        val fernCutout = applyBlackKeyCutout(fernRaw, thresholdLow = 0.055f, thresholdHigh = 0.16f, purifyGreen = true)

        val barkAlbedo = uploadBitmap(barkBmp, repeat = true)
        val barkNormalRough = if (barkNorBmp != null) {
            uploadNormalWithRough(barkNorBmp, defaultRough = 0.90f, repeat = true)
        } else {
            buildNormalRoughTexture(barkBmp, strength = 2.6f, baseRough = 0.92f, roughVariance = -0.14f, repeat = true)
        }

        val groundAlbedo = uploadBitmap(floorBmp, repeat = true)
        val groundNormalRough = if (floorNorBmp != null) {
            uploadNormalWithRough(floorNorBmp, defaultRough = 0.88f, repeat = true)
        } else {
            buildNormalRoughTexture(floorBmp, strength = 2.1f, baseRough = 0.88f, roughVariance = -0.18f, repeat = true)
        }

        val roadAlbedo = uploadBitmap(roadBmp, repeat = true)
        val roadNormalRough = buildNormalRoughTexture(roadBmp, strength = 1.85f, baseRough = 0.84f, roughVariance = -0.16f, repeat = true)

        val shoulderAlbedo = uploadBitmap(shoulderBmp, repeat = true)
        val shoulderNormalRough = if (shoulderNorBmp != null) {
            uploadNormalWithRough(shoulderNorBmp, defaultRough = 0.91f, repeat = true)
        } else {
            buildNormalRoughTexture(shoulderBmp, strength = 2.1f, baseRough = 0.91f, roughVariance = -0.12f, repeat = true)
        }

        val foliageAlbedo = uploadBitmap(foliageCutout, repeat = false)
        val foliageNormalRough = buildNormalRoughTexture(foliageCutout, strength = 1.5f, baseRough = 0.62f, roughVariance = 0.10f, repeat = false)

        val fernAlbedo = uploadBitmap(fernCutout, repeat = false)

        // Procedural tactile PBR material sets so ZERO props or buildings ever render untextured
        val fabricBmp = synthesizeCottonFleeceFabric(256)
        val fabricAlbedo = uploadBitmap(fabricBmp, repeat = true)
        val fabricNormalRough = buildNormalRoughTexture(fabricBmp, strength = 1.3f, baseRough = 0.92f, roughVariance = 0.06f, repeat = true)

        val plasterBmp = synthesizePlasterWall(256)
        val plasterWallAlbedo = uploadBitmap(plasterBmp, repeat = true)
        val plasterWallNormalRough = buildNormalRoughTexture(plasterBmp, strength = 1.9f, baseRough = 0.90f, roughVariance = -0.16f, repeat = true)

        val roofBmp = synthesizeRoofTile(256)
        val roofTileAlbedo = uploadBitmap(roofBmp, repeat = true)
        val roofTileNormalRough = buildNormalRoughTexture(roofBmp, strength = 2.9f, baseRough = 0.86f, roughVariance = -0.20f, repeat = true)

        val woodBmp = synthesizeWoodPlank(256)
        val woodPlankAlbedo = uploadBitmap(woodBmp, repeat = true)
        val woodPlankNormalRough = buildNormalRoughTexture(woodBmp, strength = 2.3f, baseRough = 0.88f, roughVariance = -0.16f, repeat = true)

        val stoneBmp = loadAssetBitmap(context, "textures/mossy_rock_diff.jpg")
            ?: synthesizeStoneBlock(256)
        val stoneNorBmp = loadAssetBitmap(context, "textures/mossy_rock_nor.jpg")
        val stoneCurbAlbedo = uploadBitmap(stoneBmp, repeat = true)
        val stoneCurbNormalRough = if (stoneNorBmp != null) {
            uploadNormalWithRough(stoneNorBmp, defaultRough = 0.88f, repeat = true)
        } else {
            buildNormalRoughTexture(stoneBmp, strength = 2.5f, baseRough = 0.90f, roughVariance = -0.16f, repeat = true)
        }

        val metalBmp = synthesizeBrushedMetal(256)
        val paintedMetalAlbedo = uploadBitmap(metalBmp, repeat = true)
        val paintedMetalNormalRough = buildNormalRoughTexture(metalBmp, strength = 1.1f, baseRough = 0.44f, roughVariance = 0.14f, repeat = true)

        val coinAlbedoBmp = synthesizeGoldCoinAlbedo(256)
        val coinHeightBmp = synthesizeGoldCoinHeight(256)
        val coinAlbedo = uploadBitmap(coinAlbedoBmp, repeat = false)
        val coinNormalRough = buildNormalRoughTexture(coinHeightBmp, strength = 3.2f, baseRough = 0.28f, roughVariance = 0.22f, repeat = false)

        barkBmp.recycle()
        barkNorBmp?.recycle()
        floorBmp.recycle()
        floorNorBmp?.recycle()
        roadBmp.recycle()
        shoulderBmp.recycle()
        shoulderNorBmp?.recycle()
        foliageRaw.recycle()
        fernRaw.recycle()
        foliageCutout.recycle()
        fernCutout.recycle()
        fabricBmp.recycle()
        plasterBmp.recycle()
        roofBmp.recycle()
        woodBmp.recycle()
        stoneBmp.recycle()
        stoneNorBmp?.recycle()
        metalBmp.recycle()
        coinAlbedoBmp.recycle()
        coinHeightBmp.recycle()

        return PbrTextureSet(
            barkAlbedo = barkAlbedo,
            barkNormalRough = barkNormalRough,
            groundAlbedo = groundAlbedo,
            groundNormalRough = groundNormalRough,
            roadAlbedo = roadAlbedo,
            roadNormalRough = roadNormalRough,
            shoulderAlbedo = shoulderAlbedo,
            shoulderNormalRough = shoulderNormalRough,
            foliageAlbedo = foliageAlbedo,
            foliageNormalRough = foliageNormalRough,
            fernAlbedo = fernAlbedo,
            fabricAlbedo = fabricAlbedo,
            fabricNormalRough = fabricNormalRough,
            plasterWallAlbedo = plasterWallAlbedo,
            plasterWallNormalRough = plasterWallNormalRough,
            roofTileAlbedo = roofTileAlbedo,
            roofTileNormalRough = roofTileNormalRough,
            woodPlankAlbedo = woodPlankAlbedo,
            woodPlankNormalRough = woodPlankNormalRough,
            stoneCurbAlbedo = stoneCurbAlbedo,
            stoneCurbNormalRough = stoneCurbNormalRough,
            paintedMetalAlbedo = paintedMetalAlbedo,
            paintedMetalNormalRough = paintedMetalNormalRough,
            coinAlbedo = coinAlbedo,
            coinNormalRough = coinNormalRough,
            whiteDefault = whiteDefault,
            flatNormalDefault = flatNormalDefault
        )
    }

    fun uploadBitmap(bitmap: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        safeGenerateMipmaps(minFilterFallback = GLES20.GL_LINEAR)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        return id
    }

    /** Adjusts minification filtering across environment textures when graphics quality changes. */
    fun applyQualityFiltering(tex: PbrTextureSet, highQuality: Boolean, mediumQuality: Boolean) {
        val minFilter = when {
            highQuality -> GLES20.GL_LINEAR_MIPMAP_LINEAR
            mediumQuality -> GLES20.GL_LINEAR_MIPMAP_NEAREST
            else -> GLES20.GL_LINEAR
        }
        val ids = intArrayOf(
            tex.barkAlbedo, tex.barkNormalRough,
            tex.groundAlbedo, tex.groundNormalRough,
            tex.roadAlbedo, tex.roadNormalRough,
            tex.shoulderAlbedo, tex.shoulderNormalRough,
            tex.foliageAlbedo, tex.foliageNormalRough,
            tex.fernAlbedo,
            tex.fabricAlbedo, tex.fabricNormalRough,
            tex.plasterWallAlbedo, tex.plasterWallNormalRough,
            tex.roofTileAlbedo, tex.roofTileNormalRough,
            tex.woodPlankAlbedo, tex.woodPlankNormalRough,
            tex.stoneCurbAlbedo, tex.stoneCurbNormalRough,
            tex.paintedMetalAlbedo, tex.paintedMetalNormalRough,
            tex.coinAlbedo, tex.coinNormalRough
        )
        for (id in ids) {
            if (id == 0) continue
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, minFilter)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
    }

    private fun loadAssetBitmap(context: Context?, assetPath: String): Bitmap? {
        if (context == null) return null
        return try {
            context.assets.open(assetPath).use { stream ->
                val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                BitmapFactory.decodeStream(stream, null, opts)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun uploadNormalWithRough(src: Bitmap, defaultRough: Float, repeat: Boolean): Int {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val alphaByte = (defaultRough.coerceIn(0.15f, 0.98f) * 255f).toInt().toByte()
        val out = ByteArray(w * h * 4)
        for (i in pixels.indices) {
            val c = pixels[i]
            val o = i * 4
            out[o] = ((c ushr 16) and 0xFF).toByte()
            out[o + 1] = ((c ushr 8) and 0xFF).toByte()
            out[o + 2] = (c and 0xFF).toByte()
            out[o + 3] = alphaByte
        }
        val buf = ByteBuffer.allocateDirect(out.size).order(ByteOrder.nativeOrder()).put(out)
        buf.position(0)
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf)
        safeGenerateMipmaps(minFilterFallback = GLES20.GL_LINEAR)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        return id
    }

    private fun safeGenerateMipmaps(minFilterFallback: Int) {
        while (GLES20.glGetError() != GLES20.GL_NO_ERROR) {
            // Drain prior state errors
        }
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        if (GLES20.glGetError() != GLES20.GL_NO_ERROR) {
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, minFilterFallback)
        }
    }

    fun buildNormalRoughTexture(
        src: Bitmap,
        strength: Float,
        baseRough: Float,
        roughVariance: Float,
        repeat: Boolean
    ): Int {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val lum = FloatArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = ((c ushr 16) and 0xFF) / 255f
            val g = ((c ushr 8) and 0xFF) / 255f
            val b = (c and 0xFF) / 255f
            lum[i] = r * 0.299f + g * 0.587f + b * 0.114f
        }

        val out = ByteArray(w * h * 4)
        for (y in 0 until h) {
            val ym = if (repeat) (y - 1 + h) % h else max(0, y - 1)
            val yp = if (repeat) (y + 1) % h else min(h - 1, y + 1)
            for (x in 0 until w) {
                val xm = if (repeat) (x - 1 + w) % w else max(0, x - 1)
                val xp = if (repeat) (x + 1) % w else min(w - 1, x + 1)

                val tl = lum[ym * w + xm]
                val t = lum[ym * w + x]
                val tr = lum[ym * w + xp]
                val l = lum[y * w + xm]
                val c = lum[y * w + x]
                val r = lum[y * w + xp]
                val bl = lum[yp * w + xm]
                val b = lum[yp * w + x]
                val br = lum[yp * w + xp]

                val dx = (tr + 2f * r + br) - (tl + 2f * l + bl)
                val dy = (bl + 2f * b + br) - (tl + 2f * t + tr)

                var nx = -dx * strength
                var ny = -dy * strength
                var nz = 1.0f
                val invLen = 1f / sqrt(nx * nx + ny * ny + nz * nz)
                nx *= invLen; ny *= invLen; nz *= invLen

                val rough = (baseRough + (0.5f - c) * roughVariance).coerceIn(0.22f, 0.98f)
                val idx = (y * w + x) * 4
                out[idx] = ((nx * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255).toByte()
                out[idx + 1] = ((ny * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255).toByte()
                out[idx + 2] = ((nz * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255).toByte()
                out[idx + 3] = (rough * 255f).toInt().coerceIn(0, 255).toByte()
            }
        }

        val buffer = ByteBuffer.allocateDirect(out.size).order(ByteOrder.nativeOrder())
        buffer.put(out)
        buffer.position(0)

        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buffer)
        safeGenerateMipmaps(minFilterFallback = GLES20.GL_LINEAR)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        return id
    }

    private fun uploadSolidRgba(r: Int, g: Int, b: Int, a: Int): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        val buf = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder())
        buf.put(r.toByte()); buf.put(g.toByte()); buf.put(b.toByte()); buf.put(a.toByte())
        buf.position(0)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, 1, 1, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        return id
    }

    private fun loadBitmapScaled(context: Context?, resId: Int, targetSize: Int): Bitmap? {
        if (context == null) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            var sample = 1
            while (bounds.outWidth / sample > targetSize * 2 || bounds.outHeight / sample > targetSize * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
            if (raw.width == targetSize && raw.height == targetSize) {
                raw
            } else {
                val scaled = Bitmap.createScaledBitmap(raw, targetSize, targetSize, true)
                if (scaled != raw) raw.recycle()
                scaled
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun applyBlackKeyCutout(
        src: Bitmap,
        thresholdLow: Float,
        thresholdHigh: Float,
        purifyGreen: Boolean = false
    ): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            var r = ((c ushr 16) and 0xFF) / 255f
            var g = ((c ushr 8) and 0xFF) / 255f
            var b = (c and 0xFF) / 255f
            val keyVal = max(r, max(g, b))
            val alpha = ((keyVal - thresholdLow) / (thresholdHigh - thresholdLow)).coerceIn(0f, 1f)
            if (purifyGreen && alpha > 0.04f) {
                // Eliminate brown twigs/pinecone hues while preserving natural leaf luminance & shading variation
                val lum = r * 0.299f + g * 0.587f + b * 0.114f
                val isBrownish = (r > g * 0.88f) && (r > b * 1.15f)
                if (isBrownish || g < max(r, b)) {
                    r = (lum * 0.42f).coerceIn(0f, 1f)
                    g = (lum * 1.18f + 0.03f).coerceIn(0f, 1f)
                    b = (lum * 0.40f).coerceIn(0f, 1f)
                } else {
                    // Enhance natural tropical green cohesion across highlights & shadows
                    r = (r * 0.82f + lum * 0.06f).coerceIn(0f, 1f)
                    g = (g * 1.08f).coerceIn(0f, 1f)
                    b = (b * 0.78f).coerceIn(0f, 1f)
                }
            }
            val lift = if (alpha > 0.05f && alpha < 0.85f) 1.15f else 1.0f
            val nr = (r * lift * 255f).toInt().coerceIn(0, 255)
            val ng = (g * lift * 255f).toInt().coerceIn(0, 255)
            val nb = (b * lift * 255f).toInt().coerceIn(0, 255)
            val na = (alpha * 255f).toInt().coerceIn(0, 255)
            pixels[i] = (na shl 24) or (nr shl 16) or (ng shl 8) or nb
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun hash2(ix: Int, iy: Int): Float {
        var n = ix * 374761393 + iy * 668265263
        n = (n xor (n ushr 13)) * 1274126177
        return ((n xor (n ushr 16)) and 0x7FFFFFFF) / 2147483647f
    }

    private fun tileFbm(u: Float, v: Float, period: Int): Float {
        var amp = 0.5f
        var freq = period
        var sum = 0f
        var norm = 0f
        for (o in 0 until 3) {
            val fx = u * freq
            val fy = v * freq
            val x0 = fx.toInt().mod(freq)
            val y0 = fy.toInt().mod(freq)
            val x1 = (x0 + 1) % freq
            val y1 = (y0 + 1) % freq
            val tx = fx - fx.toInt()
            val ty = fy - fy.toInt()
            val sx = tx * tx * (3f - 2f * tx)
            val sy = ty * ty * (3f - 2f * ty)
            val n00 = hash2(x0 + o * 19, y0 + o * 31)
            val n10 = hash2(x1 + o * 19, y0 + o * 31)
            val n01 = hash2(x0 + o * 19, y1 + o * 31)
            val n11 = hash2(x1 + o * 19, y1 + o * 31)
            val nx0 = n00 + (n10 - n00) * sx
            val nx1 = n01 + (n11 - n01) * sx
            sum += (nx0 + (nx1 - nx0) * sy) * amp
            norm += amp
            amp *= 0.5f
            freq *= 2
        }
        return (sum / norm).coerceIn(0f, 1f)
    }

    private fun synthesizeCottonFleeceFabric(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val v = y.toFloat() / size
                // Fine diagonal twill weave + organic technical heather fiber variation
                val twill = 0.91f + 0.06f * sin((x * 1.45f + y * 1.45f))
                val cross = 0.97f + 0.03f * cos((x * 2.1f - y * 1.8f))
                val fuzz = tileFbm(u, v, 10)
                val micro = hash2(x, y)
                val seam = if (abs(u - 0.5f) < 0.008f) 0.78f else 1.0f
                val lum = (198f * twill * cross * seam * (0.84f + fuzz * 0.22f) * (0.94f + micro * 0.10f))
                    .toInt().coerceIn(112, 228)
                pixels[y * size + x] = Color.argb(255, lum, lum, lum)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    /**
     * Original procedural gold coin relief heightfield (0 = recessed field, 1 = raised rim & pine emblem).
     */
    private fun evalCoinRelief(dx: Float, dy: Float): Float {
        val r = sqrt(dx * dx + dy * dy)
        if (r > 1.0f) return 0.55f
        val angle = kotlin.math.atan2(dy.toDouble(), dx.toDouble()).toFloat()

        // Outer beveled milled rim + fine concentric inner collar ring
        val outerRim = if (r > 0.80f) {
            val reeded = 0.90f + 0.10f * sin(angle * 48f)
            val bevel = 1.0f - abs((r - 0.89f) / 0.11f).coerceIn(0f, 1f) * 0.35f
            (bevel * reeded).coerceIn(0f, 1f)
        } else if (r in 0.70f..0.77f) {
            0.78f - abs((r - 0.735f) / 0.035f) * 0.26f
        } else {
            0.26f
        }

        // Subtle laurel / notched compass ticks around inner bezel
        val tickMask = if (r in 0.62f..0.68f) {
            val t = abs(sin(angle * 12f))
            if (t > 0.84f) 0.64f else 0.26f
        } else 0.26f

        // Original stylized evergreen conifer / forest crest centered inside coin face
        // (y points down in bitmap, so -dy is up toward tree tip)
        val ty = -dy
        var emblem = 0.26f
        // Trunk
        if (ty in -0.44f..-0.18f && abs(dx) < 0.065f) {
            emblem = 0.82f - (abs(dx) / 0.065f) * 0.18f
        }
        // Three layered pine bough tiers with graceful curved flare
        val tier1 = if (ty in -0.22f..0.10f) (0.34f * (1f - (ty + 0.22f) / 0.32f) + 0.02f) else -1f
        val tier2 = if (ty in -0.02f..0.28f) (0.28f * (1f - (ty + 0.02f) / 0.30f) + 0.015f) else -1f
        val tier3 = if (ty in 0.18f..0.46f) (0.20f * (1f - (ty - 0.18f) / 0.28f)) else -1f
        val maxHalf = max(tier1, max(tier2, tier3))
        if (maxHalf > 0f && abs(dx) <= maxHalf) {
            val edge = 1f - (abs(dx) / max(maxHalf, 0.001f))
            val rib = 0.90f + 0.10f * cos(dx * 32f)
            emblem = max(emblem, 0.66f + 0.28f * sqrt(edge.coerceIn(0f, 1f)) * rib)
        }
        // Subtle twin ground-hill arc beneath trunk
        if (ty in -0.50f..-0.36f && abs(dx) < 0.34f) {
            val hill = -0.41f + cos(dx * 4.5f) * 0.045f
            if (abs(ty - hill) < 0.04f) {
                emblem = max(emblem, 0.72f)
            }
        }
        return max(outerRim, max(tickMask, emblem)).coerceIn(0f, 1f)
    }

    private fun synthesizeGoldCoinAlbedo(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        val half = size * 0.5f
        for (y in 0 until size) {
            val dy = (y + 0.5f - half) / half
            for (x in 0 until size) {
                val dx = (x + 0.5f - half) / half
                val h = evalCoinRelief(dx, dy)
                val micro = 0.94f + 0.06f * hash2(x, y)
                val radialBrush = 0.96f + 0.04f * sin(sqrt(dx * dx + dy * dy) * 85f)
                // Darker warm bronze-gold inside recessed field, gleaming bright gold on raised emblem & rim
                val r = ((126f + h * 124f) * micro * radialBrush).toInt().coerceIn(85, 252)
                val g = ((84f + h * 120f) * micro * radialBrush).toInt().coerceIn(55, 212)
                val b = ((18f + h * 54f) * micro * radialBrush).toInt().coerceIn(12, 82)
                pixels[y * size + x] = Color.argb(255, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun synthesizeGoldCoinHeight(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        val half = size * 0.5f
        for (y in 0 until size) {
            val dy = (y + 0.5f - half) / half
            for (x in 0 until size) {
                val dx = (x + 0.5f - half) / half
                val h = evalCoinRelief(dx, dy)
                val v = (h * 255f).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(255, v, v, v)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun synthesizePlasterWall(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            // Subtle weathered darkening near the bottom edge
            val dampBand = 0.78f + 0.22f * ((v * 2.2f).coerceIn(0f, 1f))
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val macro = tileFbm(u, v, 4)
                val micro = tileFbm(u, v, 16)
                val grain = 0.88f + hash2(x, y) * 0.14f
                val crackWave = abs(sin((u * 6f + macro * 1.6f) * Math.PI)).toFloat()
                val crack = if (crackWave < 0.025f && macro > 0.56f) 0.55f else 1.0f
                val lum = (198f * (0.72f + macro * 0.28f) * (0.84f + micro * 0.24f) * grain * dampBand * crack)
                    .toInt().coerceIn(72, 226)
                val r = lum.coerceIn(0, 255)
                val g = (lum * 0.97f).toInt().coerceIn(0, 255)
                val b = (lum * 0.92f).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(255, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun synthesizeRoofTile(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        val rows = 8f
        val cols = 10f
        for (y in 0 until size) {
            val v = y.toFloat() / size
            val rowF = v * rows
            val rowIdx = rowF.toInt()
            val ry = rowF - rowIdx
            // Horizontal overlap shadow at lower edge of each clay tile row
            val rowShade = if (ry < 0.12f) 0.42f + ry * 3.8f else 0.94f - ry * 0.12f
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val stagger = if (rowIdx % 2 == 0) 0f else 0.5f
                val colF = u * cols + stagger
                val colIdx = colF.toInt()
                val rx = colF - colIdx
                // Curved barrel tile profile
                val barrel = sin(rx * Math.PI).toFloat().coerceIn(0f, 1f)
                val gap = if (rx < 0.06f || rx > 0.94f) 0.48f else 1.0f
                val tileVar = 0.80f + hash2(colIdx % 10, rowIdx % 8) * 0.34f
                val moss = tileFbm(u, v, 6)
                val lum = (196f * rowShade * (0.62f + barrel * 0.42f) * gap * tileVar * (0.82f + moss * 0.24f))
                    .toInt().coerceIn(48, 224)
                pixels[y * size + x] = Color.argb(255, lum, (lum * 0.94f).toInt(), (lum * 0.88f).toInt())
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun synthesizeWoodPlank(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        val planks = 6f
        for (y in 0 until size) {
            val v = y.toFloat() / size
            val pF = v * planks
            val pIdx = pF.toInt()
            val py = pF - pIdx
            val seam = if (py < 0.055f || py > 0.945f) 0.40f else 1.0f
            val plankVar = 0.78f + hash2(pIdx, 7) * 0.32f
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val warp = tileFbm(u, v, 4) * 0.35f
                val grain = 0.5f + 0.5f * sin((py * 18f + warp * 9f + u * 2f) * Math.PI).toFloat()
                val lum = (186f * seam * plankVar * (0.68f + grain * 0.38f)).toInt().coerceIn(44, 218)
                pixels[y * size + x] = Color.argb(255, lum, (lum * 0.92f).toInt(), (lum * 0.82f).toInt())
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun synthesizeStoneBlock(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        val rows = 6f
        val cols = 4f
        for (y in 0 until size) {
            val v = y.toFloat() / size
            val rF = v * rows
            val rIdx = rF.toInt()
            val ry = rF - rIdx
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val stagger = if (rIdx % 2 == 0) 0f else 0.5f
                val cF = u * cols + stagger
                val cIdx = cF.toInt()
                val rx = cF - cIdx
                val mortar = (ry < 0.07f || ry > 0.93f || rx < 0.045f || rx > 0.955f)
                val stoneNoise = tileFbm(u, v, 8)
                val speck = 0.86f + hash2(x, y) * 0.22f
                val blockVar = 0.78f + hash2(cIdx % 4, rIdx % 6) * 0.34f
                val lum = if (mortar) {
                    (86f * (0.85f + stoneNoise * 0.25f)).toInt().coerceIn(48, 128)
                } else {
                    (182f * blockVar * (0.76f + stoneNoise * 0.34f) * speck).toInt().coerceIn(70, 218)
                }
                pixels[y * size + x] = Color.argb(255, lum, (lum * 0.98f).toInt(), (lum * 0.95f).toInt())
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun synthesizeBrushedMetal(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            val streak = 0.94f + 0.06f * sin(y * 0.9f)
            val seamY = if (abs(v - 0.5f) < 0.01f) 0.62f else 1.0f
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val sheen = 0.92f + 0.08f * tileFbm(u, v, 4)
                val lum = (204f * streak * sheen * seamY).toInt().coerceIn(105, 224)
                pixels[y * size + x] = Color.argb(255, lum, lum, lum)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun synthesizeBarkFallback(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val fx = x.toFloat() / size * 24f
                val fy = y.toFloat() / size * 6f
                val ridge = (0.5f + 0.5f * sin(fx + sin(fy * 2.2f) * 1.3f))
                val r = (48 + ridge * 58).toInt().coerceIn(0, 255)
                val g = (38 + ridge * 46).toInt().coerceIn(0, 255)
                val b = (28 + ridge * 34).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(255, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun synthesizeFloorFallback(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val n = 0.5f + 0.5f * sin(x * 0.25f) * cos(y * 0.25f)
                val r = (46 + n * 38).toInt().coerceIn(0, 255)
                val g = (56 + n * 48).toInt().coerceIn(0, 255)
                val b = (34 + n * 28).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(255, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun synthesizeRoadAsphaltFallback(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val fx = x.toFloat() / size
                val fy = y.toFloat() / size
                val grain = ((sin(fx * 213.0f) * cos(fy * 197.0f) + sin((fx + fy) * 91.0f)) * 0.5f + 0.5f)
                val patch = 0.5f + 0.5f * sin(fx * 12.56f) * cos(fy * 12.56f)
                val v = (58 + grain * 18 + patch * 10).toInt().coerceIn(42, 92)
                pixels[y * size + x] = Color.argb(255, v, v + 1, v + 3)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun synthesizeShoulderFallback(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val n = 0.5f + 0.5f * sin(x * 0.31f + cos(y * 0.17f)) * cos(y * 0.27f)
                val r = (62 + n * 34).toInt().coerceIn(0, 255)
                val g = (76 + n * 44).toInt().coerceIn(0, 255)
                val b = (48 + n * 24).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(255, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun synthesizeFoliageFallback(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        val cx = size * 0.5f
        val cy = size * 0.5f
        for (y in 0 until size) {
            for (x in 0 until size) {
                val dx = (x - cx) / cx
                val dy = (y - cy) / cy
                val d = sqrt(dx * dx + dy * dy)
                val inside = d < 0.85f + 0.12f * sin(dx * 12f + dy * 12f)
                pixels[y * size + x] = if (inside) Color.argb(255, 42, 82, 46) else Color.argb(255, 0, 0, 0)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }
}
