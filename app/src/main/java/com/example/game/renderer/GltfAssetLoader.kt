package com.example.game.renderer

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.Matrix
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Runtime binary glTF 2.0 (.glb) loader supporting:
 * - Static PBR meshes
 * - Rigged skeletal human characters (e.g. models/explorer_male.glb) with:
 *   - Multi-clip named keyframed animations + smooth crossfade pose blending
 *   - Indexed CPU vertex skinning (GL_UNSIGNED_SHORT IBO + dynamic VBO) for fast Android perf
 *   - World-space bone matrix queries (e.g. "spine_03" for backpack attachment)
 *   - Explicit error logging & diagnostic reporting (zero silent failure)
 */
object GltfAssetLoader {

    private const val TAG = "GltfAssetLoader"
    private const val GLB_MAGIC = 0x46546C67
    private const val CHUNK_JSON = 0x4E4F534A
    private const val CHUNK_BIN = 0x004E4942

    data class RiggedLoadResult(
        val character: LoadedRiggedGltf?,
        val error: String?
    )

    fun tryLoadStaticModel(
        context: Context?,
        assetFileName: String,
        fallbackTexSet: PbrTextureSet
    ): LoadedStaticGltf? {
        if (context == null) return null
        val bytes = readAssetBytes(context, "models/$assetFileName").first ?: return null
        return runCatching {
            val parsed = parseGlb(bytes)
            val json = parsed.json
            val bin = parsed.bin
            val parts = mutableListOf<LoadedStaticPrimitive>()

            val rootMeshes = json.optJSONArray("meshes") ?: return null
            val nodes = json.optJSONArray("nodes") ?: JSONArray()
            val scenes = json.optJSONArray("scenes") ?: JSONArray()
            val rootNodes = if (scenes.length() > 0) {
                scenes.getJSONObject(0).optJSONArray("nodes") ?: JSONArray()
            } else {
                JSONArray().apply { if (nodes.length() > 0) put(0) }
            }

            val textureCache = loadTextures(json, bin, fallbackTexSet).first
            val matList = json.optJSONArray("materials")

            fun visitNode(nodeIdx: Int, parentMat: FloatArray) {
                val node = nodes.getJSONObject(nodeIdx)
                val local = readNodeMatrix(node)
                val world = FloatArray(16)
                Matrix.multiplyMM(world, 0, parentMat, 0, local, 0)

                if (node.has("mesh")) {
                    val meshObj = rootMeshes.getJSONObject(node.getInt("mesh"))
                    val primitives = meshObj.getJSONArray("primitives")
                    for (p in 0 until primitives.length()) {
                        val prim = primitives.getJSONObject(p)
                        if (prim.optInt("mode", 4) != 4) continue
                        val built = buildStaticPrimitive(json, bin, prim, world, matList, textureCache, fallbackTexSet)
                        if (built != null) parts.add(built)
                    }
                }
                val children = node.optJSONArray("children")
                if (children != null) {
                    for (c in 0 until children.length()) {
                        visitNode(children.getInt(c), world)
                    }
                }
            }

            val identity = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
            if (rootNodes.length() > 0) {
                for (i in 0 until rootNodes.length()) visitNode(rootNodes.getInt(i), identity)
            } else {
                val meshObj = rootMeshes.getJSONObject(0)
                val primitives = meshObj.getJSONArray("primitives")
                for (p in 0 until primitives.length()) {
                    val prim = primitives.getJSONObject(p)
                    val built = buildStaticPrimitive(json, bin, prim, identity, matList, textureCache, fallbackTexSet)
                    if (built != null) parts.add(built)
                }
            }

            if (parts.isEmpty()) null else LoadedStaticGltf(parts)
        }.onFailure { err ->
            Log.e(TAG, "Failed to load static GLB models/$assetFileName: ${err.message}", err)
        }.getOrNull()
    }

    fun tryLoadRiggedCharacter(
        context: Context?,
        assetFileName: String,
        fallbackTexSet: PbrTextureSet
    ): RiggedLoadResult {
        if (context == null) {
            return RiggedLoadResult(null, "Context is null; cannot open models/$assetFileName")
        }
        val (bytes, readErr) = readAssetBytes(context, "models/$assetFileName")
        if (bytes == null) {
            val msg = "Missing GLB asset models/$assetFileName (${readErr ?: "not found"})"
            Log.e(TAG, msg)
            return RiggedLoadResult(null, msg)
        }
        return try {
            val parsed = parseGlb(bytes)
            val json = parsed.json
            val bin = parsed.bin
            val nodesArr = json.optJSONArray("nodes")
                ?: return RiggedLoadResult(null, "GLB $assetFileName has no 'nodes'")
            val meshesArr = json.optJSONArray("meshes")
                ?: return RiggedLoadResult(null, "GLB $assetFileName has no 'meshes'")
            val skinsArr = json.optJSONArray("skins")
            val animsArr = json.optJSONArray("animations")
            val matList = json.optJSONArray("materials")
            val (textureCache, ownedTexIds) = loadTextures(json, bin, fallbackTexSet)

            val nodeCount = nodesArr.length()
            val glNodes = Array(nodeCount) { idx -> parseGlNode(nodesArr.getJSONObject(idx)) }
            val parents = IntArray(nodeCount) { -1 }
            val nameToNodeIdx = HashMap<String, Int>(nodeCount)
            for (i in 0 until nodeCount) {
                val nm = glNodes[i].name
                if (nm.isNotEmpty()) nameToNodeIdx[nm] = i
                for (ch in glNodes[i].children) {
                    if (ch in 0 until nodeCount) parents[ch] = i
                }
            }

            // Pick skin 0 if present
            val skinObj = if (skinsArr != null && skinsArr.length() > 0) skinsArr.getJSONObject(0) else null
            val jointIndices: IntArray = if (skinObj != null) {
                val arr = skinObj.getJSONArray("joints")
                IntArray(arr.length()) { arr.getInt(it) }
            } else {
                IntArray(0)
            }
            val invBindMatrices: FloatArray = if (skinObj != null && skinObj.has("inverseBindMatrices")) {
                readFloatAccessor(json, bin, skinObj.getInt("inverseBindMatrices"))
            } else {
                FloatArray(jointIndices.size * 16).apply {
                    for (j in jointIndices.indices) Matrix.setIdentityM(this, j * 16)
                }
            }

            // Parse ALL named animation clips
            val animClips = LinkedHashMap<String, GltfAnimClip>()
            if (animsArr != null) {
                for (a in 0 until animsArr.length()) {
                    val animObj = animsArr.getJSONObject(a)
                    val clipName = animObj.optString("name", "clip_$a")
                    val samplers = animObj.getJSONArray("samplers")
                    val channels = animObj.getJSONArray("channels")
                    val animChannels = mutableListOf<GltfAnimChannel>()
                    var maxT = 0.05f
                    for (c in 0 until channels.length()) {
                        val ch = channels.getJSONObject(c)
                        val target = ch.getJSONObject("target")
                        if (!target.has("node")) continue
                        val targetNode = target.getInt("node")
                        val path = target.getString("path")
                        val sampler = samplers.getJSONObject(ch.getInt("sampler"))
                        val inputTimes = readFloatAccessor(json, bin, sampler.getInt("input"))
                        val outputVals = readFloatAccessor(json, bin, sampler.getInt("output"))
                        if (inputTimes.isNotEmpty()) {
                            maxT = max(maxT, inputTimes.last())
                            animChannels.add(GltfAnimChannel(targetNode, path, inputTimes, outputVals))
                        }
                    }
                    animClips[clipName] = GltfAnimClip(clipName, maxT, animChannels)
                }
            }

            // Collect indexed skinned primitives (much faster on Android!)
            val primitives = mutableListOf<LoadedRiggedPrimitive>()
            for (nIdx in 0 until nodeCount) {
                val nObj = nodesArr.getJSONObject(nIdx)
                if (!nObj.has("mesh")) continue
                val meshObj = meshesArr.getJSONObject(nObj.getInt("mesh"))
                val prims = meshObj.getJSONArray("primitives")
                for (p in 0 until prims.length()) {
                    val prim = prims.getJSONObject(p)
                    if (prim.optInt("mode", 4) != 4) continue
                    val riggedPrim = buildRiggedPrimitive(json, bin, prim, nIdx, matList, textureCache, fallbackTexSet)
                    if (riggedPrim != null) primitives.add(riggedPrim)
                }
            }
            if (primitives.isEmpty()) {
                return RiggedLoadResult(null, "GLB $assetFileName contained zero renderable triangle primitives")
            }

            Log.i(
                TAG,
                "Loaded GLB models/$assetFileName: ${primitives.size} prims, ${jointIndices.size} joints, " +
                    "${ownedTexIds.size} textures, ${animClips.size} clips=${animClips.keys}"
            )

            val loaded = LoadedRiggedGltf(
                assetName = assetFileName,
                nodes = glNodes,
                parents = parents,
                nameToNodeIdx = nameToNodeIdx,
                jointIndices = jointIndices,
                inverseBindMatrices = invBindMatrices,
                clips = animClips,
                primitives = primitives,
                ownedTextureIds = ownedTexIds
            )
            RiggedLoadResult(loaded, null)
        } catch (t: Throwable) {
            val msg = "Error parsing GLB models/$assetFileName: ${t.javaClass.simpleName}: ${t.message}"
            Log.e(TAG, msg, t)
            RiggedLoadResult(null, msg)
        }
    }

    private fun readAssetBytes(context: Context, path: String): Pair<ByteArray?, String?> = try {
        context.assets.open(path).use { it.readBytes() } to null
    } catch (t: Throwable) {
        null to (t.message ?: t.javaClass.simpleName)
    }

    private data class ParsedGlb(val json: JSONObject, val bin: ByteArray)

    private fun parseGlb(bytes: ByteArray): ParsedGlb {
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = bb.int
        val version = bb.int
        bb.int // total length
        require(magic == GLB_MAGIC && version == 2) { "Unsupported GLB header (magic=$magic, ver=$version)" }

        var jsonStr: String? = null
        var binChunk = ByteArray(0)
        while (bb.remaining() >= 8) {
            val chunkLen = bb.int
            val chunkType = bb.int
            val data = ByteArray(chunkLen)
            bb.get(data)
            when (chunkType) {
                CHUNK_JSON -> jsonStr = String(data, Charsets.UTF_8)
                CHUNK_BIN -> binChunk = data
            }
        }
        return ParsedGlb(JSONObject(jsonStr ?: "{}"), binChunk)
    }

    private fun loadTextures(json: JSONObject, bin: ByteArray, fallback: PbrTextureSet): Pair<IntArray, IntArray> {
        val textures = json.optJSONArray("textures") ?: return IntArray(0) to IntArray(0)
        val images = json.optJSONArray("images") ?: return IntArray(0) to IntArray(0)
        val bufferViews = json.optJSONArray("bufferViews") ?: return IntArray(0) to IntArray(0)
        val out = IntArray(textures.length()) { fallback.whiteDefault }
        val owned = mutableListOf<Int>()

        for (i in 0 until textures.length()) {
            val texObj = textures.getJSONObject(i)
            val srcIdx = texObj.optInt("source", -1)
            if (srcIdx !in 0 until images.length()) continue
            val imgObj = images.getJSONObject(srcIdx)
            val bvIdx = imgObj.optInt("bufferView", -1)
            if (bvIdx !in 0 until bufferViews.length()) continue
            val bv = bufferViews.getJSONObject(bvIdx)
            val offset = bv.optInt("byteOffset", 0)
            val len = bv.getInt("byteLength")
            if (offset + len > bin.size) continue
            val bmp = BitmapFactory.decodeByteArray(bin, offset, len)
            if (bmp != null) {
                val texId = PbrTextureFactory.uploadBitmap(bmp, repeat = false)
                out[i] = texId
                owned.add(texId)
                bmp.recycle()
            } else {
                Log.w(TAG, "Failed to decode embedded texture #$i (offset=$offset, len=$len)")
            }
        }
        return out to owned.toIntArray()
    }

    private fun resolveMaterial(
        matIdx: Int,
        matList: JSONArray?,
        textures: IntArray,
        fallback: PbrTextureSet
    ): MaterialInfo {
        var albedoTex = fallback.whiteDefault
        var normalTex = fallback.flatNormalDefault
        val tint = floatArrayOf(1f, 1f, 1f)
        var roughness = 0.68f
        var metallic = 0.0f
        var name = ""
        if (matList != null && matIdx in 0 until matList.length()) {
            val mat = matList.getJSONObject(matIdx)
            name = mat.optString("name", "")
            val pbr = mat.optJSONObject("pbrMetallicRoughness")
            if (pbr != null) {
                val factor = pbr.optJSONArray("baseColorFactor")
                if (factor != null && factor.length() >= 3) {
                    tint[0] = factor.getDouble(0).toFloat()
                    tint[1] = factor.getDouble(1).toFloat()
                    tint[2] = factor.getDouble(2).toFloat()
                }
                roughness = pbr.optDouble("roughnessFactor", 0.68).toFloat()
                metallic = pbr.optDouble("metallicFactor", 0.0).toFloat()
                val baseTex = pbr.optJSONObject("baseColorTexture")
                if (baseTex != null) {
                    val idx = baseTex.optInt("index", -1)
                    if (idx in textures.indices) albedoTex = textures[idx]
                } else {
                    // glTF baseColorFactor is linear; shader converts uPrimaryColor via toLinear(),
                    // so encode to sRGB once here to preserve accurate natural skin, hair & outfit hues.
                    for (c in 0..2) {
                        tint[c] = Math.pow(tint[c].coerceIn(0f, 1f).toDouble(), 1.0 / 2.2).toFloat()
                    }
                }
            }
            val nTex = mat.optJSONObject("normalTexture")
            if (nTex != null) {
                val idx = nTex.optInt("index", -1)
                if (idx in textures.indices) normalTex = textures[idx]
            }
        }
        return MaterialInfo(name, albedoTex, normalTex, tint, roughness, metallic)
    }

    private data class MaterialInfo(
        val name: String,
        val albedoTex: Int,
        val normalTex: Int,
        val tint: FloatArray,
        val roughness: Float,
        val metallic: Float
    )

    private fun buildStaticPrimitive(
        json: JSONObject,
        bin: ByteArray,
        prim: JSONObject,
        worldMat: FloatArray,
        matList: JSONArray?,
        textures: IntArray,
        fallback: PbrTextureSet
    ): LoadedStaticPrimitive? {
        val attrs = prim.getJSONObject("attributes")
        if (!attrs.has("POSITION")) return null
        val positions = readFloatAccessor(json, bin, attrs.getInt("POSITION"))
        val normals = if (attrs.has("NORMAL")) readFloatAccessor(json, bin, attrs.getInt("NORMAL")) else FloatArray(positions.size)
        val uvs = if (attrs.has("TEXCOORD_0")) readFloatAccessor(json, bin, attrs.getInt("TEXCOORD_0")) else FloatArray((positions.size / 3) * 2)
        val indices = if (prim.has("indices")) readIndicesAccessor(json, bin, prim.getInt("indices")) else IntArray(positions.size / 3) { it }

        val mat = resolveMaterial(prim.optInt("material", -1), matList, textures, fallback)
        val interleaved = FloatArray(indices.size * GpuMesh.FLOATS_PER_VERTEX)
        val posIn = FloatArray(4)
        val posOut = FloatArray(4)

        var ptr = 0
        for (idx in indices) {
            val v3 = idx * 3
            val v2 = idx * 2
            posIn[0] = positions[v3]; posIn[1] = positions[v3 + 1]; posIn[2] = positions[v3 + 2]; posIn[3] = 1f
            Matrix.multiplyMV(posOut, 0, worldMat, 0, posIn, 0)

            var nx = if (v3 + 2 < normals.size) normals[v3] else 0f
            var ny = if (v3 + 2 < normals.size) normals[v3 + 1] else 1f
            var nz = if (v3 + 2 < normals.size) normals[v3 + 2] else 0f
            val tx = worldMat[0] * nx + worldMat[4] * ny + worldMat[8] * nz
            val ty = worldMat[1] * nx + worldMat[5] * ny + worldMat[9] * nz
            val tz = worldMat[2] * nx + worldMat[6] * ny + worldMat[10] * nz
            val nLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-5f)
            nx = tx / nLen; ny = ty / nLen; nz = tz / nLen

            interleaved[ptr++] = posOut[0]
            interleaved[ptr++] = posOut[1]
            interleaved[ptr++] = posOut[2]
            interleaved[ptr++] = nx
            interleaved[ptr++] = ny
            interleaved[ptr++] = nz
            interleaved[ptr++] = mat.tint[0]
            interleaved[ptr++] = mat.tint[1]
            interleaved[ptr++] = mat.tint[2]
            interleaved[ptr++] = if (v2 + 1 < uvs.size) uvs[v2] else 0f
            interleaved[ptr++] = if (v2 + 1 < uvs.size) uvs[v2 + 1] else 0f
        }
        val gpu = GpuMesh(interleaved).apply { uploadToGpu() }
        return LoadedStaticPrimitive(gpu, mat.albedoTex, mat.normalTex)
    }

    private fun buildRiggedPrimitive(
        json: JSONObject,
        bin: ByteArray,
        prim: JSONObject,
        nodeIdx: Int,
        matList: JSONArray?,
        textures: IntArray,
        fallback: PbrTextureSet
    ): LoadedRiggedPrimitive? {
        val attrs = prim.getJSONObject("attributes")
        if (!attrs.has("POSITION")) return null
        val pos = readFloatAccessor(json, bin, attrs.getInt("POSITION"))
        val norm = if (attrs.has("NORMAL")) readFloatAccessor(json, bin, attrs.getInt("NORMAL")) else FloatArray(pos.size)
        val uv = if (attrs.has("TEXCOORD_0")) readFloatAccessor(json, bin, attrs.getInt("TEXCOORD_0")) else FloatArray((pos.size / 3) * 2)
        val joints = if (attrs.has("JOINTS_0")) readJointsAccessor(json, bin, attrs.getInt("JOINTS_0")) else null
        val weights = if (attrs.has("WEIGHTS_0")) readWeightsAccessor(json, bin, attrs.getInt("WEIGHTS_0")) else null
        val indices = if (prim.has("indices")) readIndicesAccessor(json, bin, prim.getInt("indices")) else IntArray(pos.size / 3) { it }
        val mat = resolveMaterial(prim.optInt("material", -1), matList, textures, fallback)

        val vertexCount = pos.size / 3
        val vboBuffer = ByteBuffer.allocateDirect(vertexCount * GpuMesh.FLOATS_PER_VERTEX * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()

        val shortIndices = ShortArray(indices.size) { indices[it].toShort() }
        val iboBuffer: ShortBuffer = ByteBuffer.allocateDirect(shortIndices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .put(shortIndices)
        iboBuffer.position(0)

        val bufIds = IntArray(2)
        GLES20.glGenBuffers(2, bufIds, 0)
        val vboId = bufIds[0]
        val iboId = bufIds[1]

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            vertexCount * GpuMesh.FLOATS_PER_VERTEX * 4,
            null,
            GLES20.GL_DYNAMIC_DRAW
        )
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glBufferData(
            GLES20.GL_ELEMENT_ARRAY_BUFFER,
            shortIndices.size * 2,
            iboBuffer,
            GLES20.GL_STATIC_DRAW
        )
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)

        return LoadedRiggedPrimitive(
            nodeIndex = nodeIdx,
            materialName = mat.name,
            positions = pos,
            normals = norm,
            uvs = uv,
            joints = joints,
            weights = weights,
            vertexCount = vertexCount,
            indexCount = shortIndices.size,
            tint = mat.tint,
            roughness = mat.roughness,
            metallic = mat.metallic,
            albedoTex = mat.albedoTex,
            normalTex = mat.normalTex,
            vboId = vboId,
            iboId = iboId,
            staging = FloatArray(vertexCount * GpuMesh.FLOATS_PER_VERTEX),
            buffer = vboBuffer
        )
    }

    private fun readNodeMatrix(node: JSONObject): FloatArray {
        val m = FloatArray(16)
        if (node.has("matrix")) {
            val arr = node.getJSONArray("matrix")
            for (i in 0 until 16) m[i] = arr.getDouble(i).toFloat()
            return m
        }
        Matrix.setIdentityM(m, 0)
        val t = node.optJSONArray("translation")
        val r = node.optJSONArray("rotation")
        val s = node.optJSONArray("scale")
        if (t != null && t.length() >= 3) {
            Matrix.translateM(m, 0, t.getDouble(0).toFloat(), t.getDouble(1).toFloat(), t.getDouble(2).toFloat())
        }
        if (r != null && r.length() >= 4) {
            val rotMat = FloatArray(16)
            quatToMatrixInto(r.getDouble(0).toFloat(), r.getDouble(1).toFloat(), r.getDouble(2).toFloat(), r.getDouble(3).toFloat(), rotMat)
            val tmp = FloatArray(16)
            Matrix.multiplyMM(tmp, 0, m, 0, rotMat, 0)
            System.arraycopy(tmp, 0, m, 0, 16)
        }
        if (s != null && s.length() >= 3) {
            Matrix.scaleM(m, 0, s.getDouble(0).toFloat(), s.getDouble(1).toFloat(), s.getDouble(2).toFloat())
        }
        return m
    }

    private fun parseGlNode(node: JSONObject): GlNodeData {
        val name = node.optString("name", "")
        val t = floatArrayOf(0f, 0f, 0f)
        val r = floatArrayOf(0f, 0f, 0f, 1f)
        val s = floatArrayOf(1f, 1f, 1f)
        node.optJSONArray("translation")?.let {
            t[0] = it.getDouble(0).toFloat(); t[1] = it.getDouble(1).toFloat(); t[2] = it.getDouble(2).toFloat()
        }
        node.optJSONArray("rotation")?.let {
            r[0] = it.getDouble(0).toFloat(); r[1] = it.getDouble(1).toFloat(); r[2] = it.getDouble(2).toFloat(); r[3] = it.getDouble(3).toFloat()
        }
        node.optJSONArray("scale")?.let {
            s[0] = it.getDouble(0).toFloat(); s[1] = it.getDouble(1).toFloat(); s[2] = it.getDouble(2).toFloat()
        }
        val chArr = node.optJSONArray("children")
        val children = if (chArr != null) IntArray(chArr.length()) { chArr.getInt(it) } else IntArray(0)
        return GlNodeData(name, t, r, s, children)
    }

    private fun readFloatAccessor(json: JSONObject, bin: ByteArray, accIdx: Int): FloatArray {
        val acc = json.getJSONArray("accessors").getJSONObject(accIdx)
        val bv = json.getJSONArray("bufferViews").getJSONObject(acc.getInt("bufferView"))
        val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val count = acc.getInt("count")
        val comps = when (acc.getString("type")) {
            "SCALAR" -> 1; "VEC2" -> 2; "VEC3" -> 3; "VEC4" -> 4; "MAT4" -> 16; else -> 1
        }
        val stride = bv.optInt("byteStride", comps * 4).coerceAtLeast(comps * 4)
        val out = FloatArray(count * comps)
        val bb = ByteBuffer.wrap(bin).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until count) {
            val rowOff = baseOffset + i * stride
            for (c in 0 until comps) {
                out[i * comps + c] = bb.getFloat(rowOff + c * 4)
            }
        }
        return out
    }

    private fun readIndicesAccessor(json: JSONObject, bin: ByteArray, accIdx: Int): IntArray {
        val acc = json.getJSONArray("accessors").getJSONObject(accIdx)
        val bv = json.getJSONArray("bufferViews").getJSONObject(acc.getInt("bufferView"))
        val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val count = acc.getInt("count")
        val compType = acc.getInt("componentType")
        val bb = ByteBuffer.wrap(bin).order(ByteOrder.LITTLE_ENDIAN)
        return IntArray(count) { i ->
            when (compType) {
                5121 -> bin[baseOffset + i].toInt() and 0xFF
                5123 -> bb.getShort(baseOffset + i * 2).toInt() and 0xFFFF
                5125 -> bb.getInt(baseOffset + i * 4)
                else -> i
            }
        }
    }

    private fun readJointsAccessor(json: JSONObject, bin: ByteArray, accIdx: Int): IntArray {
        val acc = json.getJSONArray("accessors").getJSONObject(accIdx)
        val bv = json.getJSONArray("bufferViews").getJSONObject(acc.getInt("bufferView"))
        val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val count = acc.getInt("count")
        val compType = acc.getInt("componentType")
        val compBytes = if (compType == 5123) 2 else 1
        val stride = bv.optInt("byteStride", 4 * compBytes).coerceAtLeast(4 * compBytes)
        val bb = ByteBuffer.wrap(bin).order(ByteOrder.LITTLE_ENDIAN)
        val out = IntArray(count * 4)
        for (i in 0 until count) {
            val row = baseOffset + i * stride
            for (c in 0 until 4) {
                out[i * 4 + c] = if (compType == 5123) {
                    bb.getShort(row + c * 2).toInt() and 0xFFFF
                } else {
                    bin[row + c].toInt() and 0xFF
                }
            }
        }
        return out
    }

    private fun readWeightsAccessor(json: JSONObject, bin: ByteArray, accIdx: Int): FloatArray {
        val acc = json.getJSONArray("accessors").getJSONObject(accIdx)
        val bv = json.getJSONArray("bufferViews").getJSONObject(acc.getInt("bufferView"))
        val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val count = acc.getInt("count")
        val compType = acc.getInt("componentType")
        val compBytes = when (compType) { 5126 -> 4; 5123 -> 2; else -> 1 }
        val stride = bv.optInt("byteStride", 4 * compBytes).coerceAtLeast(4 * compBytes)
        val bb = ByteBuffer.wrap(bin).order(ByteOrder.LITTLE_ENDIAN)
        val out = FloatArray(count * 4)
        for (i in 0 until count) {
            val row = baseOffset + i * stride
            for (c in 0 until 4) {
                out[i * 4 + c] = when (compType) {
                    5126 -> bb.getFloat(row + c * 4)
                    5123 -> (bb.getShort(row + c * 2).toInt() and 0xFFFF) / 65535f
                    else -> (bin[row + c].toInt() and 0xFF) / 255f
                }
            }
        }
        return out
    }

    internal fun quatToMatrixInto(qx: Float, qy: Float, qz: Float, qw: Float, out: FloatArray) {
        val xx = qx * qx; val yy = qy * qy; val zz = qz * qz
        val xy = qx * qy; val xz = qx * qz; val yz = qy * qz
        val wx = qw * qx; val wy = qw * qy; val wz = qw * qz
        out[0] = 1f - 2f * (yy + zz); out[1] = 2f * (xy + wz);       out[2] = 2f * (xz - wy);       out[3] = 0f
        out[4] = 2f * (xy - wz);       out[5] = 1f - 2f * (xx + zz); out[6] = 2f * (yz + wx);       out[7] = 0f
        out[8] = 2f * (xz + wy);       out[9] = 2f * (yz - wx);       out[10] = 1f - 2f * (xx + yy); out[11] = 0f
        out[12] = 0f;                  out[13] = 0f;                  out[14] = 0f;                  out[15] = 1f
    }
}

data class LoadedStaticPrimitive(
    val mesh: GpuMesh,
    val albedoTex: Int,
    val normalTex: Int
)

class LoadedStaticGltf(val primitives: List<LoadedStaticPrimitive>) {
    fun draw(shader: ShaderProgram) {
        for (p in primitives) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, p.albedoTex)
            GLES20.glUniform1i(shader.uAlbedoMap, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, p.normalTex)
            GLES20.glUniform1i(shader.uNormalRoughMap, 1)
            p.mesh.draw(shader)
        }
    }
}

data class GlNodeData(
    val name: String,
    val baseTranslation: FloatArray,
    val baseRotation: FloatArray,
    val baseScale: FloatArray,
    val children: IntArray
)

data class GltfAnimChannel(
    val targetNode: Int,
    val path: String,
    val times: FloatArray,
    val values: FloatArray
)

data class GltfAnimClip(
    val name: String,
    val duration: Float,
    val channels: List<GltfAnimChannel>
)

class LoadedRiggedPrimitive(
    val nodeIndex: Int,
    val materialName: String,
    val positions: FloatArray,
    val normals: FloatArray,
    val uvs: FloatArray,
    val joints: IntArray?,
    val weights: FloatArray?,
    val vertexCount: Int,
    val indexCount: Int,
    val tint: FloatArray,
    val roughness: Float,
    val metallic: Float,
    val albedoTex: Int,
    val normalTex: Int,
    val vboId: Int,
    val iboId: Int,
    val staging: FloatArray,
    val buffer: FloatBuffer
)

class LoadedRiggedGltf(
    val assetName: String,
    private val nodes: Array<GlNodeData>,
    private val parents: IntArray,
    private val nameToNodeIdx: Map<String, Int>,
    private val jointIndices: IntArray,
    private val inverseBindMatrices: FloatArray,
    val clips: Map<String, GltfAnimClip>,
    private val primitives: List<LoadedRiggedPrimitive>,
    private val ownedTextureIds: IntArray
) {
    val clipNames: Set<String> get() = clips.keys
    val jointCount: Int get() = jointIndices.size

    private val nodeT = Array(nodes.size) { FloatArray(3) }
    private val nodeR = Array(nodes.size) { FloatArray(4) }
    private val nodeS = Array(nodes.size) { FloatArray(3) }
    private val prevT = Array(nodes.size) { FloatArray(3) }
    private val prevR = Array(nodes.size) { FloatArray(4) }
    private val prevS = Array(nodes.size) { FloatArray(3) }
    private val computed = BooleanArray(nodes.size)
    private val worldMats = Array(nodes.size) { FloatArray(16) }
    private val jointMats = Array(jointIndices.size.coerceAtLeast(1)) { FloatArray(16) }
    private val localTmp = FloatArray(16)
    private val rotMatTmp = FloatArray(16)
    private val trsTmp = FloatArray(16)
    private val tintTmp = floatArrayOf(1f, 1f, 1f)

    private var activeClipName: String = clips.keys.firstOrNull() ?: ""
    private var prevClipName: String = activeClipName
    private var activeTime: Float = 0f
    private var prevTime: Float = 0f
    private var blendElapsed: Float = 1f
    private var blendDuration: Float = 0.16f

    private val footLeftIdx: Int = nameToNodeIdx["foot_l"] ?: nameToNodeIdx["Foot.L"] ?: -1
    private val footRightIdx: Int = nameToNodeIdx["foot_r"] ?: nameToNodeIdx["Foot.R"] ?: -1
    private val headIdx: Int = nameToNodeIdx["Head"] ?: -1
    private val spineAttachIdx: Int = nameToNodeIdx["spine_03"] ?: nameToNodeIdx["Torso"] ?: -1
    private val restMinY: Float
    private val restHeight: Float
    private val restFootBaselineY: Float
    private var smoothGroundOffsetY: Float = 0f

    init {
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (prim in primitives) {
            val pos = prim.positions
            var i = 1
            while (i < pos.size) {
                val y = pos[i]
                if (y < minY) minY = y
                if (y > maxY) maxY = y
                i += 3
            }
        }
        restMinY = if (minY.isFinite()) minY else 0f
        restHeight = if (minY.isFinite() && maxY.isFinite() && (maxY - minY) > 0.1f) maxY - minY else 1.82f
        restFootBaselineY = if (nameToNodeIdx.containsKey("foot_l")) 0.084f else (restHeight * 0.046f)
    }

    /** Normalized uniform scale factor so every rigged character stands at consistent game height. */
    fun normalizedScaleForHeight(targetHeightMeters: Float = 1.70f): Float {
        return (targetHeightMeters / restHeight.coerceAtLeast(0.5f)).coerceIn(0.25f, 1.4f)
    }

    val rawHeight: Float get() = restHeight
    val rawMinY: Float get() = restMinY

    /**
     * Smoothly damped vertical offset aligning the lowest planted foot bone onto Y=0 during
     * grounded locomotion (Idle, Jog, Sprint, Crouch), eliminating subtle floating/sinking.
     */
    val groundedOffsetY: Float get() = smoothGroundOffsetY

    fun hasClip(name: String): Boolean = clips.containsKey(name)

    /** Resolves a logical animation role across UAL and Quaternius Animated Men/Women clip sets. */
    fun resolveClip(role: String): String {
        val candidates = when (role) {
            "idle" -> listOf("Idle_Loop", "Female_Idle", "Man_Idle", "Idle", "Female_Standing", "Man_Standing")
            "jog" -> listOf("Jog_Fwd_Loop", "Female_Run", "Man_Run", "Run", "Female_Walk", "Man_Walk", "Walk")
            "sprint" -> listOf("Sprint_Loop", "Female_Run", "Man_Run", "Run")
            "jump_start" -> listOf("Jump_Start", "Female_RunningJump", "Man_RunningJump", "Female_Jump", "Man_Jump")
            "jump_loop" -> listOf("Jump_Loop", "Female_RunningJump", "Man_RunningJump", "Female_Jump", "Man_Jump")
            "jump_land" -> listOf("Jump_Land", "Female_Idle", "Man_Idle", "Idle_Loop")
            "slide" -> listOf("Crouch_Fwd_Loop", "Female_Roll", "Man_Roll", "Roll")
            "death" -> listOf("Death01", "Female_Death", "Man_Death", "Death")
            else -> listOf(role)
        }
        return candidates.firstOrNull { clips.containsKey(it) } ?: clips.keys.firstOrNull().orEmpty()
    }

    fun getUpperSpineWorldMatrix(out: FloatArray): Boolean {
        if (spineAttachIdx !in nodes.indices) return false
        System.arraycopy(worldMats[spineAttachIdx], 0, out, 0, 16)
        return true
    }

    fun getHeadWorldMatrix(out: FloatArray): Boolean {
        if (headIdx !in nodes.indices) return false
        System.arraycopy(worldMats[headIdx], 0, out, 0, 16)
        return true
    }

    /**
     * Evaluates the requested animation clip with smooth crossfade pose blending whenever the clip changes,
     * plus optional head stabilization and grounded foot-contact tracking.
     * Must be called before [getBoneWorldMatrix] and [draw].
     */
    fun updatePose(
        clipName: String,
        clipTimeSec: Float,
        loop: Boolean,
        dt: Float,
        crossfadeSec: Float = 0.16f,
        isGroundedClip: Boolean = true,
        headStabilize: Float = 0.32f
    ) {
        val resolved = if (clips.containsKey(clipName)) clipName else clips.keys.firstOrNull().orEmpty()
        if (resolved != activeClipName && resolved.isNotEmpty()) {
            prevClipName = activeClipName
            prevTime = activeTime
            activeClipName = resolved
            blendElapsed = 0f
            blendDuration = crossfadeSec.coerceAtLeast(0.02f)
        }
        val activeClip = clips[activeClipName]
        activeTime = if (activeClip != null && activeClip.duration > 0.001f) {
            if (loop) {
                val m = clipTimeSec % activeClip.duration
                if (m < 0f) m + activeClip.duration else m
            } else {
                clipTimeSec.coerceIn(0f, activeClip.duration)
            }
        } else {
            0f
        }
        blendElapsed = (blendElapsed + dt.coerceAtLeast(0f)).coerceAtMost(blendDuration)
        val rawAlpha = (blendElapsed / blendDuration).coerceIn(0f, 1f)
        // Smoothstep easing avoids linear pop at the start/end of crossfades
        val blendAlpha = rawAlpha * rawAlpha * (3f - 2f * rawAlpha)

        // Load base rest pose
        for (i in nodes.indices) {
            System.arraycopy(nodes[i].baseTranslation, 0, nodeT[i], 0, 3)
            System.arraycopy(nodes[i].baseRotation, 0, nodeR[i], 0, 4)
            System.arraycopy(nodes[i].baseScale, 0, nodeS[i], 0, 3)
        }

        // Sample active clip
        if (activeClip != null) {
            for (ch in activeClip.channels) {
                val n = ch.targetNode
                if (n in nodes.indices) sampleChannel(ch, activeTime, nodeT[n], nodeR[n], nodeS[n])
            }
        }

        // Crossfade smoothly from previous clip if transitioning
        val prevClip = if (blendAlpha < 0.999f) clips[prevClipName] else null
        if (prevClip != null && prevClip !== activeClip) {
            for (i in nodes.indices) {
                System.arraycopy(nodes[i].baseTranslation, 0, prevT[i], 0, 3)
                System.arraycopy(nodes[i].baseRotation, 0, prevR[i], 0, 4)
                System.arraycopy(nodes[i].baseScale, 0, prevS[i], 0, 3)
            }
            for (ch in prevClip.channels) {
                val n = ch.targetNode
                if (n in nodes.indices) sampleChannel(ch, prevTime, prevT[n], prevR[n], prevS[n])
            }
            val a = blendAlpha
            for (i in nodes.indices) {
                for (c in 0 until 3) {
                    nodeT[i][c] = prevT[i][c] + (nodeT[i][c] - prevT[i][c]) * a
                    nodeS[i][c] = prevS[i][c] + (nodeS[i][c] - prevS[i][c]) * a
                }
                var ax = prevR[i][0]; var ay = prevR[i][1]; var az = prevR[i][2]; var aw = prevR[i][3]
                var bx = nodeR[i][0]; var by = nodeR[i][1]; var bz = nodeR[i][2]; var bw = nodeR[i][3]
                if (ax * bx + ay * by + az * bz + aw * bw < 0f) {
                    bx = -bx; by = -by; bz = -bz; bw = -bw
                }
                val rx = ax + (bx - ax) * a
                val ry = ay + (by - ay) * a
                val rz = az + (bz - az) * a
                val rw = aw + (bw - aw) * a
                val len = sqrt(rx * rx + ry * ry + rz * rz + rw * rw).coerceAtLeast(1e-5f)
                nodeR[i][0] = rx / len; nodeR[i][1] = ry / len; nodeR[i][2] = rz / len; nodeR[i][3] = rw / len
            }
        }

        // Subtle head stabilization: blend Head slightly toward its calm rest rotation so the
        // runner keeps a steady athletic focus down the trail rather than bobbing mechanically.
        if (headStabilize > 0.01f && headIdx in nodes.indices && spineAttachIdx in nodes.indices) {
            val restR = nodes[headIdx].baseRotation
            var cx = nodeR[headIdx][0]; var cy = nodeR[headIdx][1]; var cz = nodeR[headIdx][2]; var cw = nodeR[headIdx][3]
            var rx = restR[0]; var ry = restR[1]; var rz = restR[2]; var rw = restR[3]
            if (cx * rx + cy * ry + cz * rz + cw * rw < 0f) {
                rx = -rx; ry = -ry; rz = -rz; rw = -rw
            }
            val w = headStabilize.coerceIn(0f, 0.55f)
            val mx = cx + (rx - cx) * w
            val my = cy + (ry - cy) * w
            val mz = cz + (rz - cz) * w
            val mw = cw + (rw - cw) * w
            val len = sqrt(mx * mx + my * my + mz * mz + mw * mw).coerceAtLeast(1e-5f)
            nodeR[headIdx][0] = mx / len; nodeR[headIdx][1] = my / len; nodeR[headIdx][2] = mz / len; nodeR[headIdx][3] = mw / len
        }

        // Compute world matrices for the full hierarchy (safe for any glTF node order)
        for (i in computed.indices) computed[i] = false
        for (i in nodes.indices) evalWorld(i)

        // Smooth grounded-foot compensation so planted shoes touch the road instead of hovering
        val targetOffset = if (isGroundedClip && footLeftIdx in nodes.indices && footRightIdx in nodes.indices) {
            val minFootY = kotlin.math.min(worldMats[footLeftIdx][13], worldMats[footRightIdx][13])
            (restFootBaselineY - minFootY).coerceIn(-0.10f, 0.06f)
        } else {
            0f
        }
        val lerpRate = (dt.coerceAtLeast(0f) * 14f).coerceIn(0f, 1f)
        smoothGroundOffsetY += (targetOffset - smoothGroundOffsetY) * lerpRate

        // Compute final skinning palette
        for (j in jointIndices.indices) {
            val nIdx = jointIndices[j]
            Matrix.multiplyMM(jointMats[j], 0, worldMats[nIdx], 0, inverseBindMatrices, j * 16)
        }
    }

    private fun evalWorld(idx: Int) {
        if (computed[idx]) return
        val p = parents[idx]
        if (p in nodes.indices) evalWorld(p)
        Matrix.setIdentityM(localTmp, 0)
        Matrix.translateM(localTmp, 0, nodeT[idx][0], nodeT[idx][1], nodeT[idx][2])
        val r = nodeR[idx]
        GltfAssetLoader.quatToMatrixInto(r[0], r[1], r[2], r[3], rotMatTmp)
        Matrix.multiplyMM(trsTmp, 0, localTmp, 0, rotMatTmp, 0)
        Matrix.scaleM(trsTmp, 0, nodeS[idx][0], nodeS[idx][1], nodeS[idx][2])
        if (p in nodes.indices) {
            Matrix.multiplyMM(worldMats[idx], 0, worldMats[p], 0, trsTmp, 0)
        } else {
            System.arraycopy(trsTmp, 0, worldMats[idx], 0, 16)
        }
        computed[idx] = true
    }

    /**
     * Copies the animated local-to-character-root world matrix of the named bone (e.g. "spine_03").
     * Returns true if the bone exists on this skeleton.
     */
    fun getBoneWorldMatrix(boneName: String, out: FloatArray): Boolean {
        val idx = nameToNodeIdx[boneName] ?: return false
        System.arraycopy(worldMats[idx], 0, out, 0, 16)
        return true
    }

    /**
     * Draws all skinned sub-meshes using their embedded albedo/normal PBR textures.
     */
    fun draw(shader: ShaderProgram, bodyTint: FloatArray) {
        val stride = GpuMesh.FLOATS_PER_VERTEX * 4
        for (prim in primitives) {
            // Multiply embedded glTF baseColorFactor tint cleanly, and apply cosmetic outfit tint
            // only to Body / Shirt / Jacket materials so skin, hair & eyes always stay natural!
            val isOutfit = prim.materialName.contains("Body", ignoreCase = true) ||
                prim.materialName.contains("Shirt", ignoreCase = true) ||
                prim.materialName.contains("Jacket", ignoreCase = true)
            if (isOutfit) {
                tintTmp[0] = (prim.tint[0] * bodyTint[0]).coerceIn(0f, 1f)
                tintTmp[1] = (prim.tint[1] * bodyTint[1]).coerceIn(0f, 1f)
                tintTmp[2] = (prim.tint[2] * bodyTint[2]).coerceIn(0f, 1f)
            } else {
                tintTmp[0] = prim.tint[0]
                tintTmp[1] = prim.tint[1]
                tintTmp[2] = prim.tint[2]
            }

            GLES20.glUniform3fv(shader.uPrimaryColor, 1, tintTmp, 0)
            GLES20.glUniform1f(shader.uRoughnessScale, prim.roughness)
            GLES20.glUniform1f(shader.uMetallic, prim.metallic)

            skinAndUploadIndexed(prim)

            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, prim.albedoTex)
            GLES20.glUniform1i(shader.uAlbedoMap, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, prim.normalTex)
            GLES20.glUniform1i(shader.uNormalRoughMap, 1)

            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, prim.vboId)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, prim.iboId)

            GLES20.glEnableVertexAttribArray(shader.aPosition)
            GLES20.glVertexAttribPointer(shader.aPosition, 3, GLES20.GL_FLOAT, false, stride, 0)
            GLES20.glEnableVertexAttribArray(shader.aNormal)
            GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)
            GLES20.glEnableVertexAttribArray(shader.aColor)
            GLES20.glVertexAttribPointer(shader.aColor, 3, GLES20.GL_FLOAT, false, stride, 6 * 4)
            GLES20.glEnableVertexAttribArray(shader.aTexCoord)
            GLES20.glVertexAttribPointer(shader.aTexCoord, 2, GLES20.GL_FLOAT, false, stride, 9 * 4)

            GLES20.glDrawElements(GLES20.GL_TRIANGLES, prim.indexCount, GLES20.GL_UNSIGNED_SHORT, 0)

            GLES20.glDisableVertexAttribArray(shader.aPosition)
            GLES20.glDisableVertexAttribArray(shader.aNormal)
            GLES20.glDisableVertexAttribArray(shader.aColor)
            GLES20.glDisableVertexAttribArray(shader.aTexCoord)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        }
    }

    private fun skinAndUploadIndexed(prim: LoadedRiggedPrimitive) {
        val jArr = prim.joints
        val wArr = prim.weights
        val fallbackMat = worldMats[prim.nodeIndex]
        val pos = prim.positions
        val norm = prim.normals
        val uv = prim.uvs
        val st = prim.staging
        val hasSkin = wArr != null && jArr != null && jointIndices.isNotEmpty()
        var ptr = 0

        for (v in 0 until prim.vertexCount) {
            val v3 = v * 3
            val v2 = v * 2
            val px = pos[v3]; val py = pos[v3 + 1]; val pz = pos[v3 + 2]
            val nx = if (v3 + 2 < norm.size) norm[v3] else 0f
            val ny = if (v3 + 2 < norm.size) norm[v3 + 1] else 1f
            val nz = if (v3 + 2 < norm.size) norm[v3 + 2] else 0f

            var sx = 0f; var sy = 0f; var sz = 0f
            var snx = 0f; var sny = 0f; var snz = 0f

            if (hasSkin) {
                val j4 = v * 4
                for (k in 0 until 4) {
                    val w = wArr!![j4 + k]
                    if (w <= 0.0001f) continue
                    val ji = jArr!![j4 + k].coerceIn(0, jointMats.size - 1)
                    val m = jointMats[ji]
                    sx += w * (m[0] * px + m[4] * py + m[8] * pz + m[12])
                    sy += w * (m[1] * px + m[5] * py + m[9] * pz + m[13])
                    sz += w * (m[2] * px + m[6] * py + m[10] * pz + m[14])
                    snx += w * (m[0] * nx + m[4] * ny + m[8] * nz)
                    sny += w * (m[1] * nx + m[5] * ny + m[9] * nz)
                    snz += w * (m[2] * nx + m[6] * ny + m[10] * nz)
                }
            } else {
                sx = fallbackMat[0] * px + fallbackMat[4] * py + fallbackMat[8] * pz + fallbackMat[12]
                sy = fallbackMat[1] * px + fallbackMat[5] * py + fallbackMat[9] * pz + fallbackMat[13]
                sz = fallbackMat[2] * px + fallbackMat[6] * py + fallbackMat[10] * pz + fallbackMat[14]
                snx = fallbackMat[0] * nx + fallbackMat[4] * ny + fallbackMat[8] * nz
                sny = fallbackMat[1] * nx + fallbackMat[5] * ny + fallbackMat[9] * nz
                snz = fallbackMat[2] * nx + fallbackMat[6] * ny + fallbackMat[10] * nz
            }

            val nLen = sqrt(snx * snx + sny * sny + snz * snz).coerceAtLeast(1e-5f)
            st[ptr++] = sx
            st[ptr++] = sy
            st[ptr++] = sz
            st[ptr++] = snx / nLen
            st[ptr++] = sny / nLen
            st[ptr++] = snz / nLen
            st[ptr++] = 1f
            st[ptr++] = 1f
            st[ptr++] = 1f
            st[ptr++] = if (v2 + 1 < uv.size) uv[v2] else 0f
            st[ptr++] = if (v2 + 1 < uv.size) uv[v2 + 1] else 0f
        }

        prim.buffer.position(0)
        prim.buffer.put(st, 0, ptr)
        prim.buffer.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, prim.vboId)
        GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, ptr * 4, prim.buffer)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun sampleChannel(
        ch: GltfAnimChannel,
        t: Float,
        outT: FloatArray,
        outR: FloatArray,
        outS: FloatArray
    ) {
        val times = ch.times
        if (times.isEmpty()) return
        var i0 = 0
        var i1 = 0
        var alpha = 0f
        if (t <= times[0]) {
            i0 = 0; i1 = 0
        } else if (t >= times.last()) {
            i0 = times.lastIndex; i1 = i0
        } else {
            // Fast binary search on sorted keyframe timestamps
            var lo = 0
            var hi = times.lastIndex - 1
            while (lo <= hi) {
                val mid = (lo + hi) ushr 1
                if (t < times[mid]) {
                    hi = mid - 1
                } else if (t > times[mid + 1]) {
                    lo = mid + 1
                } else {
                    i0 = mid
                    i1 = mid + 1
                    val span = (times[mid + 1] - times[mid]).coerceAtLeast(1e-5f)
                    alpha = ((t - times[mid]) / span).coerceIn(0f, 1f)
                    break
                }
            }
        }
        when (ch.path) {
            "translation" -> {
                for (c in 0 until 3) {
                    val a = ch.values[i0 * 3 + c]
                    val b = ch.values[i1 * 3 + c]
                    outT[c] = a + (b - a) * alpha
                }
            }
            "scale" -> {
                for (c in 0 until 3) {
                    val a = ch.values[i0 * 3 + c]
                    val b = ch.values[i1 * 3 + c]
                    outS[c] = a + (b - a) * alpha
                }
            }
            "rotation" -> {
                val ax = ch.values[i0 * 4]; val ay = ch.values[i0 * 4 + 1]
                val az = ch.values[i0 * 4 + 2]; val aw = ch.values[i0 * 4 + 3]
                var bx = ch.values[i1 * 4]; var by = ch.values[i1 * 4 + 1]
                var bz = ch.values[i1 * 4 + 2]; var bw = ch.values[i1 * 4 + 3]
                if (ax * bx + ay * by + az * bz + aw * bw < 0f) {
                    bx = -bx; by = -by; bz = -bz; bw = -bw
                }
                val rx = ax + (bx - ax) * alpha
                val ry = ay + (by - ay) * alpha
                val rz = az + (bz - az) * alpha
                val rw = aw + (bw - aw) * alpha
                val len = sqrt(rx * rx + ry * ry + rz * rz + rw * rw).coerceAtLeast(1e-5f)
                outR[0] = rx / len; outR[1] = ry / len; outR[2] = rz / len; outR[3] = rw / len
            }
        }
    }

    fun release() {
        val bufIds = IntArray(primitives.size * 2)
        for (i in primitives.indices) {
            bufIds[i * 2] = primitives[i].vboId
            bufIds[i * 2 + 1] = primitives[i].iboId
        }
        if (bufIds.isNotEmpty()) GLES20.glDeleteBuffers(bufIds.size, bufIds, 0)
        if (ownedTextureIds.isNotEmpty()) GLES20.glDeleteTextures(ownedTextureIds.size, ownedTextureIds, 0)
    }
}
