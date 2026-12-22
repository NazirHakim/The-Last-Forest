package com.example.game.renderer

import android.opengl.GLES20
import android.util.Log

class ShaderProgram {
    var programId: Int = 0
        private set
    var isUsingFallbackShader: Boolean = false
        private set
    var compileError: String? = null
        private set

    var aPosition = -1
    var aNormal = -1
    var aColor = -1
    var aTexCoord = -1

    var uMVPMatrix = -1
    var uModelMatrix = -1
    var uLightDir = -1
    var uCamPos = -1
    var uSunColor = -1
    var uFogColor = -1
    var uFogDensity = -1
    var uPrimaryColor = -1
    var uSecondaryColor = -1
    var uPathColor = -1
    var uRimColor = -1
    var uMode = -1
    var uStyleMode = -1
    var uGroundScroll = -1
    var uTime = -1
    var uAlpha = -1
    var uAspect = -1
    var uProgressLevel = -1
    var uCelestialPos = -1
    var uCelestialColor = -1
    var uAlbedoMap = -1
    var uNormalRoughMap = -1
    var uMetallic = -1
    var uRoughnessScale = -1
    var uWetness = -1
    var uSnowAmount = -1
    var uWindStrength = -1
    var uNightFactor = -1

    fun compile() {
        compileError = null
        isUsingFallbackShader = false

        val primaryProg = buildAndLink(VERTEX_SHADER, FRAGMENT_SHADER)
        if (primaryProg != 0) {
            programId = primaryProg
        } else {
            val primaryErr = compileError ?: "Primary PBR shader failed to compile/link"
            Log.e("ShaderProgram", "Falling back to minimal GLES2 shader after error: $primaryErr")
            isUsingFallbackShader = true
            programId = buildAndLink(FALLBACK_VERTEX_SHADER, FALLBACK_FRAGMENT_SHADER)
            compileError = primaryErr
        }

        if (programId == 0) return

        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")
        aTexCoord = GLES20.glGetAttribLocation(programId, "aTexCoord")

        uMVPMatrix = GLES20.glGetUniformLocation(programId, "uMVPMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uCamPos = GLES20.glGetUniformLocation(programId, "uCamPos")
        uSunColor = GLES20.glGetUniformLocation(programId, "uSunColor")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uPrimaryColor = GLES20.glGetUniformLocation(programId, "uPrimaryColor")
        uSecondaryColor = GLES20.glGetUniformLocation(programId, "uSecondaryColor")
        uPathColor = GLES20.glGetUniformLocation(programId, "uPathColor")
        uRimColor = GLES20.glGetUniformLocation(programId, "uRimColor")
        uMode = GLES20.glGetUniformLocation(programId, "uMode")
        uStyleMode = GLES20.glGetUniformLocation(programId, "uStyleMode")
        uGroundScroll = GLES20.glGetUniformLocation(programId, "uGroundScroll")
        uTime = GLES20.glGetUniformLocation(programId, "uTime")
        uAlpha = GLES20.glGetUniformLocation(programId, "uAlpha")
        uAspect = GLES20.glGetUniformLocation(programId, "uAspect")
        uProgressLevel = GLES20.glGetUniformLocation(programId, "uProgressLevel")
        uCelestialPos = GLES20.glGetUniformLocation(programId, "uCelestialPos")
        uCelestialColor = GLES20.glGetUniformLocation(programId, "uCelestialColor")
        uAlbedoMap = GLES20.glGetUniformLocation(programId, "uAlbedoMap")
        uNormalRoughMap = GLES20.glGetUniformLocation(programId, "uNormalRoughMap")
        uMetallic = GLES20.glGetUniformLocation(programId, "uMetallic")
        uRoughnessScale = GLES20.glGetUniformLocation(programId, "uRoughnessScale")
        uWetness = GLES20.glGetUniformLocation(programId, "uWetness")
        uSnowAmount = GLES20.glGetUniformLocation(programId, "uSnowAmount")
        uWindStrength = GLES20.glGetUniformLocation(programId, "uWindStrength")
        uNightFactor = GLES20.glGetUniformLocation(programId, "uNightFactor")
    }

    fun use() {
        if (programId != 0) {
            GLES20.glUseProgram(programId)
        }
    }

    private fun buildAndLink(vsCode: String, fsCode: String): Int {
        val vs = loadShader(GLES20.GL_VERTEX_SHADER, vsCode)
        if (vs == 0) return 0
        val fs = loadShader(GLES20.GL_FRAGMENT_SHADER, fsCode)
        if (fs == 0) {
            GLES20.glDeleteShader(vs)
            return 0
        }

        val prog = GLES20.glCreateProgram()
        if (prog == 0) {
            GLES20.glDeleteShader(vs)
            GLES20.glDeleteShader(fs)
            compileError = "glCreateProgram returned 0"
            return 0
        }

        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)

        val linked = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linked, 0)
        if (linked[0] == 0) {
            val info = GLES20.glGetProgramInfoLog(prog)
            Log.e("ShaderProgram", "Program link error: $info")
            compileError = "Link error: $info"
            GLES20.glDeleteProgram(prog)
            return 0
        }
        return prog
    }

    private fun loadShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        if (shader == 0) {
            compileError = "glCreateShader($type) returned 0"
            return 0
        }
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val info = GLES20.glGetShaderInfoLog(shader)
            val stage = if (type == GLES20.GL_VERTEX_SHADER) "VS" else "FS"
            Log.e("ShaderProgram", "$stage compile error: $info")
            compileError = "$stage compile error: $info"
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    companion object {
        // uMode values:
        // 0 = PBR bark, exposed roots, fallen mossy logs, boulders
        // 1 = PBR textured forest soil, moss, fallen leaf litter & trail ruts
        // 2 = Atmospheric horizon ridge / distant forest canopy silhouette
        // 3 = Soft ambient occlusion ground contact shadow
        // 4 = Volumetric light rays, mist wisps & suspended forest spores
        // 5 = The Forest Wanderer PBR garments / rigged GLB character
        // 6 = Full-screen Rayleigh/Mie sky dome + celestial moon/sun
        // 7 = Alpha-cutout PBR botanical foliage & woodland ferns with subsurface translucency
        // 8 = Un-crushed emissive lights (headlights, taillights, neon signs, windows, beacons)
        private const val VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            uniform mediump int uMode;
            uniform float uTime;
            uniform float uWindStrength;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            attribute vec2 aTexCoord;

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec2 vTexCoord;
            varying float vDist;

            void main() {
                vColor = aColor;
                vTexCoord = aTexCoord;
                if (uMode == 6) {
                    vWorldPos = aPosition;
                    vNormal = vec3(0.0, 0.0, 1.0);
                    vDist = 140.0;
                    gl_Position = vec4(aPosition.xy, 0.999, 1.0);
                } else {
                    vec3 pos = aPosition;
                    if (uMode == 7 && uWindStrength > 0.01) {
                        float treePhase = uModelMatrix[3].x * 0.23 + uModelMatrix[3].z * 0.11;
                        float swayAmt = clamp(pos.y * 0.065, 0.0, 0.26) * uWindStrength;
                        pos.x += sin(uTime * 1.9 + treePhase + pos.y * 0.35) * swayAmt * 0.16;
                        pos.z += cos(uTime * 1.5 + treePhase) * swayAmt * 0.07;
                    }
                    vec4 worldPos = uModelMatrix * vec4(pos, 1.0);
                    vWorldPos = worldPos.xyz;
                    mat3 normMat = mat3(
                        uModelMatrix[0].xyz,
                        uModelMatrix[1].xyz,
                        uModelMatrix[2].xyz
                    );
                    vec3 rawN = normMat * aNormal;
                    float nLen = length(rawN);
                    vNormal = nLen > 0.0001 ? (rawN / nLen) : vec3(0.0, 1.0, 0.0);
                    vec4 clipPos = uMVPMatrix * vec4(pos, 1.0);
                    vDist = max(0.0, clipPos.w);
                    gl_Position = clipPos;
                }
            }
        """

        private const val FRAGMENT_SHADER = """
            #ifdef GL_FRAGMENT_PRECISION_HIGH
            precision highp float;
            #else
            precision mediump float;
            #endif

            uniform vec3 uLightDir;
            uniform vec3 uCamPos;
            uniform vec3 uSunColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uPrimaryColor;
            uniform vec3 uSecondaryColor;
            uniform vec3 uPathColor;
            uniform vec3 uRimColor;
            uniform mediump int uMode;
            uniform mediump int uStyleMode;
            uniform float uGroundScroll;
            uniform float uTime;
            uniform float uAlpha;
            uniform float uAspect;
            uniform float uProgressLevel;
            uniform vec2 uCelestialPos;
            uniform vec3 uCelestialColor;
            uniform sampler2D uAlbedoMap;
            uniform sampler2D uNormalRoughMap;
            uniform float uMetallic;
            uniform float uRoughnessScale;
            uniform float uWetness;
            uniform float uSnowAmount;
            uniform float uWindStrength;
            uniform float uNightFactor;

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec2 vTexCoord;
            varying float vDist;

            const float PI = 3.14159265;
            const float HDR_EXPOSURE = 1.05;

            vec3 safeNormalize(vec3 v, vec3 fallback) {
                float l = length(v);
                return l > 0.0001 ? (v / l) : fallback;
            }

            float hash21(vec2 p) {
                p = fract(p * vec2(123.34, 456.21));
                p += dot(p, p + 45.32);
                return fract(p.x * p.y);
            }

            vec3 toLinear(vec3 srgb) {
                return pow(max(srgb, vec3(0.001)), vec3(2.2));
            }

            vec3 toSrgb(vec3 lin) {
                return pow(max(lin, vec3(0.0001)), vec3(1.0 / 2.2));
            }

            vec3 acesToneMap(vec3 x) {
                float a = 2.51;
                float b = 0.03;
                float c = 2.43;
                float d = 0.59;
                float e = 0.14;
                return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
            }

            vec3 cinematicGrade(vec3 lin) {
                float luma = dot(lin, vec3(0.2126, 0.7152, 0.0722));
                // Subtle cool shadow tint + warm sunlit highlights for filmic depth
                vec3 shadowTint = vec3(0.95, 0.98, 1.04);
                vec3 highlightTint = vec3(1.04, 1.01, 0.96);
                vec3 graded = lin * mix(shadowTint, highlightTint, smoothstep(0.08, 0.72, luma));
                return clamp(mix(vec3(luma), graded, 1.08), 0.0, 1.0);
            }

            vec3 perturbWorldNormal(vec3 baseN, vec3 mapN, float strength) {
                vec3 N = safeNormalize(baseN, vec3(0.0, 1.0, 0.0));
                vec3 upRef = abs(N.y) < 0.98 ? vec3(0.0, 1.0, 0.0) : vec3(0.0, 0.0, 1.0);
                vec3 T = safeNormalize(cross(upRef, N), vec3(1.0, 0.0, 0.0));
                vec3 B = cross(N, T);
                vec3 scaled = safeNormalize(vec3(mapN.xy * strength, mapN.z), vec3(0.0, 0.0, 1.0));
                return safeNormalize(T * scaled.x + B * scaled.y + N * scaled.z, N);
            }

            vec3 computeCookTorrancePbr(
                vec3 albedo,
                vec3 N,
                vec3 V,
                vec3 L,
                float roughness,
                float metallic,
                float ao,
                float translucency
            ) {
                vec3 H = safeNormalize(V + L, N);
                float NdotL = max(dot(N, L), 0.0);
                float NdotV = max(dot(N, V), 0.001);
                float NdotH = max(dot(N, H), 0.0);
                float HdotV = max(dot(H, V), 0.0);

                // GGX Distribution
                float a = max(roughness * roughness, 0.055);
                float a2 = a * a;
                float denom = (NdotH * NdotH * (a2 - 1.0) + 1.0);
                float D = a2 / (PI * denom * denom + 0.0001);

                // Smith-Schlick Geometry
                float k = (roughness + 1.0);
                float kGeom = (k * k) * 0.125;
                float G = (NdotV / (NdotV * (1.0 - kGeom) + kGeom)) *
                          (NdotL / (NdotL * (1.0 - kGeom) + kGeom));

                // Fresnel-Schlick
                vec3 F0 = mix(vec3(0.04), albedo, metallic);
                vec3 F = F0 + (1.0 - F0) * pow(max(1.0 - HdotV, 0.0001), 5.0);

                vec3 spec = (D * G * F) / (4.0 * NdotV * NdotL + 0.001);
                vec3 kD = (vec3(1.0) - F) * (1.0 - metallic);
                vec3 sunLin = toLinear(uSunColor) * 1.48;
                vec3 directLight = (kD * albedo * 0.94 + spec * 0.65) * sunLin * NdotL;

                // Soft sky back-fill so shadowed sides retain sculptural 3D form without turning white
                vec3 fillL = safeNormalize(vec3(-L.x * 0.5, 0.65, -L.z * 0.7), vec3(0.0, 1.0, 0.0));
                float fillNdotL = max(dot(N, fillL), 0.0);
                vec3 fillCol = toLinear(uCelestialColor) * 0.28;
                vec3 fillLight = kD * albedo * fillCol * fillNdotL;

                // Hemisphere sky/ground ambient bounce
                vec3 fogLin = toLinear(uFogColor);
                vec3 skyBounce = mix(fogLin * 0.85, toLinear(uCelestialColor) * 0.44, 0.40);
                vec3 groundBounce = toLinear(uPathColor) * 0.36 + vec3(0.015);
                float hemiFactor = N.y * 0.5 + 0.5;
                vec3 envBounce = mix(groundBounce, skyBounce, hemiFactor);
                vec3 ambientIbl = envBounce * albedo * ao * mix(0.90, 0.66, uProgressLevel);

                // Crisp metallic reflection term so gold coins, brass buckles & alloy trim genuinely gleam
                if (metallic > 0.45) {
                    vec3 R = reflect(-V, N);
                    float refUp = clamp(R.y * 0.5 + 0.5, 0.0, 1.0);
                    float horizonGlint = pow(max(1.0 - abs(R.y), 0.0001), 3.0);
                    vec3 envCol = mix(groundBounce * 1.4, skyBounce * 1.7 + vec3(0.28, 0.24, 0.16), refUp);
                    envCol += toLinear(uSunColor) * pow(max(dot(R, L), 0.0001), 9.0) * 1.35;
                    envCol += vec3(0.35, 0.28, 0.14) * horizonGlint;
                    vec3 Fenv = F0 + (1.0 - F0) * pow(max(1.0 - NdotV, 0.0001), 4.0);
                    ambientIbl += envCol * Fenv * metallic * (1.0 - roughness * 0.65) * 1.15;
                }

                // Subtle backlit leaf translucency
                float backLit = pow(max(dot(V, -L), 0.0001), 3.0) * translucency;
                vec3 sss = albedo * sunLin * backLit * 0.42;

                // Restrained Fresnel rim for readable silhouettes in dusk/fog/night
                float fresnelRim = pow(max(1.0 - NdotV, 0.0001), mix(2.8, 2.0, max(uProgressLevel, uNightFactor)));
                vec3 rimLight = toLinear(uRimColor) * fresnelRim * (0.20 + max(uProgressLevel, uNightFactor) * 0.14) * (1.0 - roughness * 0.45);

                return directLight + fillLight + ambientIbl + sss + rimLight;
            }

            void main() {
                vec3 fogLinear = toLinear(uFogColor);

                if (uMode == 6) {
                    float y = clamp(vTexCoord.y, 0.0, 1.0);
                    float horizonMix = smoothstep(0.36, 0.58, y);
                    float zenithMix = smoothstep(0.46, 0.98, y);

                    vec3 skyBottomLin = toLinear(uPrimaryColor);
                    vec3 skyTopLin = toLinear(uSecondaryColor);
                    vec3 skyGrad = mix(skyBottomLin, skyTopLin, zenithMix);
                    vec3 colLin = mix(fogLinear, skyGrad, horizonMix);

                    // Smooth circular soft twilight/night stars above the canopy horizon (zero square pixels)
                    float showStars = smoothstep(0.28, 0.85, uNightFactor);
                    if (y > 0.50 && showStars > 0.01) {
                        vec2 starUv = vec2(vTexCoord.x * uAspect * 26.0, y * 26.0);
                        vec2 cellId = floor(starUv);
                        vec2 cellLocal = fract(starUv) - 0.5;
                        float seedA = hash21(cellId);
                        if (seedA > 0.90) {
                            vec2 jitter = vec2(hash21(cellId + 11.3) - 0.5, hash21(cellId + 27.1) - 0.5) * 0.55;
                            float d = length(cellLocal - jitter);
                            float radius = mix(0.06, 0.13, hash21(cellId + 41.7));
                            float pinpoint = 1.0 - smoothstep(0.0, radius, d);
                            pinpoint = pinpoint * pinpoint;
                            float twinkle = 0.65 + 0.35 * sin(uTime * 1.15 + seedA * 38.0);
                            float starFade = smoothstep(0.50, 0.78, y) * showStars;
                            colLin += toLinear(uCelestialColor) * pinpoint * twinkle * starFade * 0.52;
                        }
                    }

                    // Crisp natural moon / sun disc with gentle Mie atmospheric scatter (no blinding white wash)
                    vec2 aspectDelta = (vTexCoord - uCelestialPos) * vec2(uAspect, 1.0);
                    float distOrb = length(aspectDelta);
                    float mie = exp(-distOrb * 5.2) * (0.24 + uProgressLevel * 0.08);
                    float disc = 1.0 - smoothstep(0.036, 0.044, distOrb);
                    vec3 orbLin = toLinear(uCelestialColor);
                    colLin += orbLin * mie * 0.42;
                    colLin = mix(colLin, orbLin * 1.08, disc * 0.92);

                    gl_FragColor = vec4(toSrgb(cinematicGrade(acesToneMap(colLin * HDR_EXPOSURE))), 1.0);
                    return;
                }

                float fogArg = vDist * uFogDensity;
                float fogFactor = clamp(exp(-(fogArg * fogArg)), 0.0, 1.0);

                if (uMode == 2) {
                    vec3 ridgeLow = toLinear(uPrimaryColor);
                    vec3 ridgeHigh = toLinear(uSecondaryColor);
                    vec3 colLin = mix(ridgeLow, ridgeHigh, clamp(vTexCoord.y, 0.0, 1.0)) * vColor;
                    colLin = mix(fogLinear, colLin, 0.72);
                    gl_FragColor = vec4(toSrgb(cinematicGrade(acesToneMap(colLin * HDR_EXPOSURE))), uAlpha);
                    return;
                }

                if (uMode == 3) {
                    vec2 centered = (vTexCoord - 0.5) * 2.0;
                    float r = length(centered);
                    float a = smoothstep(1.0, 0.08, r) * uAlpha * fogFactor;
                    if (a < 0.01) discard;
                    gl_FragColor = vec4(0.01, 0.015, 0.015, a);
                    return;
                }

                if (uMode == 4) {
                    vec2 centered = (vTexCoord - 0.5) * 2.0;
                    float r = length(centered);
                    float glow = smoothstep(1.0, 0.0, r) * uAlpha;
                    if (glow < 0.01) discard;
                    vec3 colLin = mix(fogLinear, toLinear(uPrimaryColor) * 0.78, max(0.35, fogFactor));
                    gl_FragColor = vec4(toSrgb(acesToneMap(colLin)), glow);
                    return;
                }

                if (uMode == 8) {
                    vec3 emCol = toLinear(mix(uPrimaryColor, uSecondaryColor, vColor.b)) * (0.85 + 0.30 * vColor.g);
                    vec3 blended = mix(fogLinear, emCol, max(0.45, fogFactor));
                    gl_FragColor = vec4(toSrgb(acesToneMap(blended * 1.05)), uAlpha);
                    return;
                }

                vec3 V = safeNormalize(uCamPos - vWorldPos, vec3(0.0, 0.0, -1.0));
                vec3 L = safeNormalize(uLightDir, vec3(0.0, 1.0, 0.0));
                vec3 baseN = safeNormalize(vNormal, vec3(0.0, 1.0, 0.0));
                if (uMode == 7 && !gl_FrontFacing) {
                    baseN = -baseN;
                }

                vec3 albedo;
                vec3 worldN = baseN;
                float roughness = 0.85;
                float metallicVal = uMetallic;
                float ao = 1.0;
                float translucency = 0.0;

                if (uMode == 7) {
                    // Alpha-cutout lush tropical green botanical foliage & roadside ferns
                    vec4 texCol = texture2D(uAlbedoMap, vTexCoord);
                    if (texCol.a < 0.34) discard;
                    vec4 normRough = texture2D(uNormalRoughMap, vTexCoord);
                    vec3 tNorm = normRough.xyz * 2.0 - 1.0;
                    worldN = perturbWorldNormal(baseN, tNorm, 0.85);
                    roughness = clamp(normRough.a * uRoughnessScale * mix(1.0, 0.38, uWetness), 0.24, 0.92);
                    vec3 leafLin = toLinear(texCol.rgb);
                    vec3 biomeLeaf = toLinear(uSecondaryColor);
                    albedo = mix(leafLin, leafLin * biomeLeaf * 2.55, 0.56) * (0.86 + 0.24 * vColor.g);
                    if (uSnowAmount > 0.01) {
                        // Controlled cool slate-blue winter snow frosting (prevents sRGB pure-white washout)
                        float topMask = smoothstep(0.36, 0.86, vTexCoord.y) * uSnowAmount * 0.48;
                        albedo = mix(albedo, vec3(0.28, 0.35, 0.44), topMask);
                    }
                    ao = 0.74 + 0.26 * vColor.g;
                    translucency = 0.85;
                } else if (uMode == 1) {
                    // World-locked asphalt road & natural grass/gravel shoulders
                    vec2 uvA = vTexCoord;
                    vec2 uvB = vec2(vTexCoord.x * 0.37 + vTexCoord.y * 0.19, vTexCoord.y * 0.41 - vTexCoord.x * 0.13);

                    vec3 texA = toLinear(texture2D(uAlbedoMap, uvA).rgb);
                    vec3 texB = toLinear(texture2D(uAlbedoMap, uvB).rgb);
                    vec3 surfacePhoto = mix(texA, texB, 0.26);

                    vec4 normRough = texture2D(uNormalRoughMap, uvA);
                    worldN = perturbWorldNormal(baseN, normRough.xyz * 2.0 - 1.0, mix(1.15, 0.38, uWetness));

                    vec3 tintLin = toLinear(mix(uPrimaryColor, uSecondaryColor, vColor.b));
                    albedo = surfacePhoto * mix(vec3(1.0), tintLin / 0.22, 0.68) * (0.78 + 0.22 * vColor.g);
                    albedo *= mix(1.0, 0.76, uWetness);
                    if (uSnowAmount > 0.01) {
                        // Keep running asphalt lane center darker for crisp obstacle & coin contrast;
                        // frost accumulates naturally along curbs & shoulders
                        float snowNoise = 0.68 + 0.32 * hash21(floor(vWorldPos.xz * 1.4));
                        float edgeFrost = mix(0.14, 0.66, smoothstep(2.4, 5.1, abs(vWorldPos.x)));
                        albedo = mix(albedo, vec3(0.30, 0.37, 0.46), uSnowAmount * snowNoise * edgeFrost);
                    }
                    albedo = clamp(albedo, vec3(0.012), vec3(0.62));

                    roughness = clamp(normRough.a * uRoughnessScale * mix(1.0, 0.22, uWetness), 0.16, 0.96);
                    ao = 0.80 + 0.20 * vColor.g;
                } else if (uMode == 5) {
                    // Sculpted multi-material human runner:
                    //   b > 0.85 => brass buckles / metallic trim / reflective sneaker heel tab
                    //   r > 0.72 => outerwear fabric (hoodie / trousers / pack main canvas)
                    //   r > 0.42 => leather straps / trim / sneaker sole / cuff
                    //   r > 0.20 => warm natural human skin (neck / ears / head / hands / fingers)
                    //   r <= 0.20 => layered dark hair with soft specular sheen
                    vec2 fUv = vTexCoord * 2.6;
                    vec3 texCol = toLinear(texture2D(uAlbedoMap, fUv).rgb);
                    vec4 normRough = texture2D(uNormalRoughMap, fUv);
                    float normStr = vColor.r <= 0.42 ? 0.32 : 0.92;
                    worldN = perturbWorldNormal(baseN, normRough.xyz * 2.0 - 1.0, normStr);

                    if (vColor.b > 0.85) {
                        albedo = toLinear(uRimColor) * (0.95 + 0.20 * vColor.g);
                        metallicVal = 0.82;
                        roughness = 0.26;
                    } else if (vColor.r > 0.72) {
                        vec3 garmentLinear = toLinear(uPrimaryColor);
                        albedo = garmentLinear * mix(vec3(0.84), texCol * 1.48, 0.45) * (0.74 + 0.30 * vColor.g);
                        roughness = clamp(normRough.a * uRoughnessScale * mix(1.0, 0.62, uWetness), 0.42, 0.95);
                    } else if (vColor.r > 0.42) {
                        vec3 trimLinear = toLinear(uSecondaryColor);
                        albedo = trimLinear * mix(vec3(0.86), texCol * 1.32, 0.32) * (0.76 + 0.28 * vColor.g);
                        roughness = clamp(0.62 * uRoughnessScale * mix(1.0, 0.56, uWetness), 0.34, 0.86);
                    } else if (vColor.r > 0.20) {
                        // Natural warm skin tone with soft matte-satin sheen
                        albedo = vec3(0.46, 0.29, 0.19) * (0.78 + 0.26 * vColor.g);
                        roughness = 0.54;
                    } else {
                        // Espresso-charcoal sculpted layered hair catching sky highlights
                        albedo = vec3(0.036, 0.025, 0.019) * (0.72 + 0.36 * vColor.g);
                        roughness = 0.36;
                    }
                    ao = 0.82 + 0.18 * vColor.g;
                } else if (uMode == 9) {
                    // Direct-textured rigged glTF/GLB human character (true embedded PBR skin, eyes, hair & outfit)
                    vec3 texCol = toLinear(texture2D(uAlbedoMap, vTexCoord).rgb);
                    vec4 normSample = texture2D(uNormalRoughMap, vTexCoord);
                    worldN = perturbWorldNormal(baseN, normSample.xyz * 2.0 - 1.0, 0.85);
                    albedo = texCol * toLinear(uPrimaryColor);
                    if (uSnowAmount > 0.01 && worldN.y > 0.62) {
                        float frost = smoothstep(0.62, 0.94, worldN.y) * uSnowAmount * 0.18;
                        albedo = mix(albedo, vec3(0.32, 0.39, 0.48), frost);
                    }
                    roughness = clamp(uRoughnessScale * mix(1.0, 0.56, uWetness), 0.24, 0.94);
                    ao = 0.88 + 0.12 * clamp(worldN.y * 0.5 + 0.5, 0.0, 1.0);
                } else {
                    // Textured PBR architecture, bark, rocks, and embossed metallic gold coins
                    vec3 texCol = toLinear(texture2D(uAlbedoMap, vTexCoord).rgb);
                    vec4 normRough = texture2D(uNormalRoughMap, vTexCoord);
                    float nScale = uMetallic > 0.75 ? 1.65 : 1.35;
                    worldN = perturbWorldNormal(baseN, normRough.xyz * 2.0 - 1.0, nScale);

                    vec3 matTint = toLinear(mix(uPrimaryColor, uSecondaryColor, vColor.b));
                    if (uMetallic > 0.75) {
                        // Rich true-gold PBR shading keeping crisp embossed emblem contrast
                        albedo = mix(texCol, texCol * matTint * 1.55, 0.48) * (0.78 + 0.26 * vColor.g);
                        roughness = clamp(normRough.a * uRoughnessScale, 0.16, 0.52);
                    } else {
                        albedo = matTint * clamp(texCol * 1.80 + 0.26, 0.26, 1.42) * (0.76 + 0.26 * vColor.g);
                        if (uSnowAmount > 0.01 && worldN.y > 0.48) {
                            float cap = smoothstep(0.48, 0.88, worldN.y) * uSnowAmount * 0.56;
                            albedo = mix(albedo, vec3(0.32, 0.39, 0.48), cap);
                        }
                        roughness = clamp(normRough.a * uRoughnessScale * mix(1.0, 0.45, uWetness), 0.24, 0.96);
                    }
                    ao = 0.74 + 0.26 * vColor.g;
                }

                vec3 litLinear = computeCookTorrancePbr(
                    albedo,
                    worldN,
                    V,
                    L,
                    roughness,
                    metallicVal,
                    ao,
                    translucency
                );

                vec3 hdrCol = mix(fogLinear, litLinear, fogFactor);
                vec3 toneMapped = acesToneMap(hdrCol * HDR_EXPOSURE);
                vec3 finalSrgb = toSrgb(cinematicGrade(toneMapped));

                gl_FragColor = vec4(finalSrgb, uAlpha);
            }
        """

        // Minimal guaranteed-valid GLES 2.0 fallback shader if any quirky GPU rejects the PBR program
        private const val FALLBACK_VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            uniform mediump int uMode;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            attribute vec2 aTexCoord;

            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec2 vTexCoord;

            void main() {
                vColor = aColor;
                vTexCoord = aTexCoord;
                if (uMode == 6) {
                    vNormal = vec3(0.0, 0.0, 1.0);
                    gl_Position = vec4(aPosition.xy, 0.999, 1.0);
                } else {
                    vNormal = aNormal;
                    gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
                }
            }
        """

        private const val FALLBACK_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uPrimaryColor;
            uniform vec3 uSecondaryColor;
            uniform vec3 uFogColor;
            uniform float uAlpha;
            uniform mediump int uMode;
            uniform sampler2D uAlbedoMap;

            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec2 vTexCoord;

            void main() {
                if (uMode == 6) {
                    vec3 sky = mix(uPrimaryColor, uSecondaryColor, clamp(vTexCoord.y, 0.0, 1.0));
                    gl_FragColor = vec4(mix(uFogColor, sky, smoothstep(0.35, 0.65, vTexCoord.y)), 1.0);
                    return;
                }
                if (uMode == 7) {
                    vec4 texCol = texture2D(uAlbedoMap, vTexCoord);
                    if (texCol.a < 0.34) discard;
                    gl_FragColor = vec4(texCol.rgb * mix(vec3(1.0), uSecondaryColor, 0.4), 1.0);
                    return;
                }
                if (uMode == 8) {
                    gl_FragColor = vec4(mix(uPrimaryColor, uSecondaryColor, vColor.b), uAlpha);
                    return;
                }
                if (uMode == 1) {
                    vec3 tex = texture2D(uAlbedoMap, vTexCoord).rgb;
                    vec3 col = tex * mix(uPrimaryColor, uSecondaryColor, vColor.b) * 1.45;
                    gl_FragColor = vec4(col, uAlpha);
                    return;
                }
                float ndotl = max(dot(normalize(vNormal), normalize(vec3(-0.4, 0.8, -0.4))), 0.25);
                vec3 col = mix(uPrimaryColor, uSecondaryColor, 0.35) * (0.45 + 0.65 * ndotl);
                gl_FragColor = vec4(col, uAlpha);
            }
        """
    }
}
