package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.model.AudioMode
import com.example.game.model.GameTheme
import com.example.game.model.SceneryKit
import com.example.game.model.WeatherMode
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural audio synthesizer supporting continuous crossfading between Adventure Mode
 * (energetic speed-synchronized soundtrack) and Relax Mode (calm ambient forest pads,
 * gentle plucked harp/marimba, zero harsh percussion), plus live weather soundscapes
 * (Sunny birds, Rain + thunder, Snow wind, surging Wind gusts) and crisp SFX.
 */
class ProceduralAudioEngine {
    companion object {
        private const val SAMPLE_RATE = 22050
    }

    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicVolume: Float = 0.7f
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var activeTheme: GameTheme = GameTheme.DARK_SPOOKY
    @Volatile var audioMode: AudioMode = AudioMode.ADVENTURE
    @Volatile var weatherMode: WeatherMode = WeatherMode.SUNNY
    @Volatile var intensityLevel: Float = 0.1f

    private var musicThread: Thread? = null
    @Volatile private var running = false
    @Volatile private var isPaused = false

    private val footstepSamples = buildFootstepBuffer()
    private val collisionSamples = buildCollisionBuffer()
    private val gameOverSamples = buildGameOverBuffer()
    private val chimeSamples = buildAchievementBuffer()
    private val clickSamples = buildClickBuffer()
    private val coinSamples = buildCoinBuffer()
    private val jumpSamples = buildJumpBuffer()
    private val slideSamples = buildSlideBuffer()
    private val speedUpSamples = buildSpeedUpBuffer()

    fun start() {
        if (running) return
        running = true
        musicThread = thread(start = true, isDaemon = true, name = "LastForestAudio") {
            runMusicLoop()
        }
    }

    fun setLifecyclePaused(paused: Boolean) {
        isPaused = paused
    }

    fun stop() {
        running = false
        musicThread?.interrupt()
        musicThread = null
    }

    fun playFootstep() {
        if (!sfxEnabled || isPaused || sfxVolume <= 0.01f) return
        playBufferAsync(footstepSamples, sfxVolume * 0.42f)
    }

    fun playCollision() {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        playBufferAsync(collisionSamples, sfxVolume * 0.95f)
    }

    fun playGameOver() {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        playBufferAsync(gameOverSamples, sfxVolume * 0.82f)
    }

    fun playAchievement() {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        playBufferAsync(chimeSamples, sfxVolume * 0.75f)
    }

    fun playUiClick() {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        playBufferAsync(clickSamples, sfxVolume * 0.45f)
    }

    fun playCoin() {
        if (!sfxEnabled || isPaused || sfxVolume <= 0.01f) return
        playBufferAsync(coinSamples, sfxVolume * 0.58f)
    }

    fun playJump() {
        if (!sfxEnabled || isPaused || sfxVolume <= 0.01f) return
        playBufferAsync(jumpSamples, sfxVolume * 0.50f)
    }

    fun playSlide() {
        if (!sfxEnabled || isPaused || sfxVolume <= 0.01f) return
        playBufferAsync(slideSamples, sfxVolume * 0.46f)
    }

    fun playSpeedUp() {
        if (!sfxEnabled || isPaused || sfxVolume <= 0.01f) return
        playBufferAsync(speedUpSamples, sfxVolume * 0.62f)
    }

    private fun runMusicLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            return
        }

        val chunk = ShortArray(1024)
        var t = 0.0
        val dt = 1.0 / SAMPLE_RATE
        var padLp = 0.0
        var bassLp = 0.0
        var hatLp = 0.0
        var ambientLp1 = 0.0
        var ambientLp2 = 0.0
        var smoothIntensity = 0.10
        var relaxMix = if (audioMode == AudioMode.RELAX) 1.0 else 0.0
        var thunderTimer = 7.5
        var birdTimer = 3.2
        val rng = Random(42)

        try {
            track.play()
            while (running) {
                if (isPaused || !musicEnabled || musicVolume <= 0.01f) {
                    chunk.fill(0)
                    track.write(chunk, 0, chunk.size)
                    Thread.sleep(60)
                    continue
                }

                val theme = activeTheme
                val weather = weatherMode
                val targetRelax = if (audioMode == AudioMode.RELAX) 1.0 else 0.0
                val vol = musicVolume
                val targetIntensity = intensityLevel.coerceIn(0f, 1f).toDouble()
                val spec = themeSynthSpec(theme)
                val sixteenthPeriod = 60.0 / (spec.bpm * 4.0)
                val barDuration = sixteenthPeriod * 16.0
                val harpStepPeriod = if (targetRelax > 0.5) 0.92 else 0.62

                for (i in chunk.indices) {
                    t += dt
                    // Smooth intensity & Adventure/Relax crossfade (no clicks or thread restarts)
                    smoothIntensity += (targetIntensity - smoothIntensity) * 0.00025
                    relaxMix += (targetRelax - relaxMix) * 0.00045
                    val advMix = 1.0 - relaxMix

                    val barIndex = ((t / barDuration).toInt()) % spec.bassRoots.size
                    val sixteenthIdx = ((t / sixteenthPeriod).toInt()) % 16
                    val sixteenthPhase = (t % sixteenthPeriod) / sixteenthPeriod
                    val beatPhase = ((t % (sixteenthPeriod * 4.0)) / (sixteenthPeriod * 4.0))

                    val rootFreq = spec.bassRoots[barIndex]

                    // 1. Adventure bass (faded smoothly out in Relax mode)
                    val sawBass = ((t * rootFreq) % 1.0) * 2.0 - 1.0
                    val bassCutoff = 0.08 + 0.14 * smoothIntensity
                    bassLp += (sawBass - bassLp) * bassCutoff
                    val subPulse = 0.55 + 0.45 * sin(2.0 * PI * (sixteenthIdx % 2) * 0.5 + (1.0 - sixteenthPhase) * 1.4)
                    val bassSignal = (sin(2.0 * PI * rootFreq * t) * 0.28 + bassLp * 0.24) * subPulse * advMix

                    // 2. Shared lush pad (warmer, fuller and gentler in Relax mode)
                    val chordThird = rootFreq * spec.thirdRatio * 2.0
                    val chordFifth = rootFreq * 3.0
                    val padRaw = sin(2.0 * PI * (rootFreq * 2.0) * t) * 0.36 +
                        sin(2.0 * PI * (chordThird * 1.003) * t) * 0.26 +
                        sin(2.0 * PI * (chordFifth * 0.997) * t) * 0.24 +
                        sin(2.0 * PI * (rootFreq * 4.0) * t) * 0.14
                    val padSweep = (0.04 + 0.06 * (0.5 + 0.5 * sin(t * 0.35))) * advMix +
                        (0.028 + 0.025 * (0.5 + 0.5 * sin(t * 0.18))) * relaxMix
                    padLp += (padRaw - padLp) * padSweep
                    val padGain = (0.34 - smoothIntensity * 0.05) * advMix + 0.34 * relaxMix
                    val padSignal = padLp * padGain

                    // 3. Adventure arpeggio texture (scales density & shimmer with Speed 1..6)
                    val arpActive = when {
                        smoothIntensity < 0.22 -> (sixteenthIdx % 4 == 0)
                        smoothIntensity < 0.55 -> (sixteenthIdx % 2 == 0)
                        else -> (sixteenthIdx % 2 == 0 || sixteenthIdx == 7 || sixteenthIdx == 15)
                    }
                    var arpSignal = 0.0
                    if (arpActive && advMix > 0.01) {
                        val arpFreq = spec.arpNotes[(sixteenthIdx + barIndex * 2) % spec.arpNotes.size]
                        val arpEnv = exp(-sixteenthPhase * (3.5 + smoothIntensity * 1.5)) *
                            (sixteenthPhase * 18.0).coerceAtMost(1.0)
                        val arpOsc = when {
                            theme.sceneryKit == SceneryKit.DESERT_CANYON -> if (sin(2.0 * PI * arpFreq * t) >= 0.0) 0.18 else -0.18
                            theme.sceneryKit == SceneryKit.NEON_CITY || theme.sceneryKit == SceneryKit.UNDERGROUND_TUNNEL ->
                                (((t * arpFreq) % 1.0) * 2.0 - 1.0) * 0.20
                            else -> {
                                sin(2.0 * PI * arpFreq * t) * 0.22 +
                                    sin(2.0 * PI * (arpFreq * 2.0) * t) * (0.05 + smoothIntensity * 0.08)
                            }
                        }
                        arpSignal = arpOsc * arpEnv * (0.55 + 0.45 * smoothIntensity) * advMix
                    }

                    // 3b. Relax mode gentle pentatonic plucked harp / marimba (zero harsh edges)
                    var relaxMelody = 0.0
                    if (relaxMix > 0.01) {
                        val stepIdx = (t / harpStepPeriod).toInt()
                        val stepPhase = (t % harpStepPeriod)
                        val patternHit = (stepIdx % 4 == 0 || stepIdx % 6 == 2 || stepIdx % 8 == 5)
                        if (patternHit) {
                            val noteIdx = (stepIdx * 3 + barIndex * 2) % spec.arpNotes.size
                            val hFreq = spec.arpNotes[noteIdx]
                            val hAttack = (stepPhase * 38.0).coerceAtMost(1.0)
                            val hEnv = exp(-stepPhase * 3.1) * hAttack
                            val harp = sin(2.0 * PI * hFreq * t) * 0.18 +
                                sin(2.0 * PI * (hFreq * 2.0) * t) * 0.025 * exp(-stepPhase * 7.0)
                            relaxMelody = harp * hEnv * relaxMix
                        }
                    }

                    // 4. Layered percussion — strictly Adventure mode (zero kick/snare/hi-hat in Relax)
                    val white = rng.nextDouble() * 2.0 - 1.0
                    hatLp += (white - hatLp) * 0.45
                    val highCrisp = white - hatLp

                    var beatSignal = 0.0
                    if (advMix > 0.01) {
                        val kickStrength = ((smoothIntensity - 0.10) / 0.35).coerceIn(0.24, 1.0)
                        if (beatPhase < 0.26) {
                            val kTime = beatPhase * (sixteenthPeriod * 4.0)
                            val kFreq = 128.0 * exp(-kTime * 28.0) + 42.0
                            val kEnv = exp(-kTime * 16.0)
                            beatSignal += sin(2.0 * PI * kFreq * kTime) * kEnv * 0.34 * kickStrength
                        }
                        if (smoothIntensity > 0.18 && (sixteenthIdx % 4 == 2 || (smoothIntensity > 0.65 && sixteenthIdx % 2 == 1))) {
                            val hatLevel = ((smoothIntensity - 0.18) / 0.45).coerceIn(0.0, 1.0)
                            val hatEnv = exp(-sixteenthPhase * 18.0)
                            beatSignal += highCrisp * hatEnv * 0.11 * hatLevel
                        }
                        if (smoothIntensity > 0.38 && (sixteenthIdx == 4 || sixteenthIdx == 12)) {
                            val snareLevel = ((smoothIntensity - 0.38) / 0.40).coerceIn(0.0, 1.0)
                            val snareEnv = exp(-sixteenthPhase * 11.0)
                            val snareTone = sin(2.0 * PI * 190.0 * t) * 0.45 + highCrisp * 0.55
                            beatSignal += snareTone * snareEnv * 0.18 * snareLevel
                        }
                        beatSignal *= advMix
                    }

                    // 5. Live weather-driven ambient sound bed (amplified gently in Relax mode)
                    ambientLp1 += (white - ambientLp1) * 0.12
                    ambientLp2 += (ambientLp1 - ambientLp2) * 0.035
                    val ambientGain = (1.0 - smoothIntensity * 0.30) * advMix + 0.55 * relaxMix
                    var envAmbient = 0.0

                    when (weather) {
                        WeatherMode.RAIN -> {
                            // Steady filtered rain hiss + periodic distant rolling thunder
                            val rain = (highCrisp * 0.58 * advMix + (ambientLp1 - ambientLp2) * 0.42) * 0.085
                            thunderTimer -= dt
                            if (thunderTimer < 0.0) {
                                thunderTimer = 8.5 + rng.nextDouble() * 7.5
                            }
                            val thunderEnv = if (thunderTimer < 2.2) {
                                val phase = (2.2 - thunderTimer) / 2.2
                                sin(phase * PI) * exp(-phase * 1.35)
                            } else 0.0
                            val thunderRumble = ambientLp2 * thunderEnv * 0.30 * advMix
                            envAmbient = (rain + thunderRumble) * ambientGain
                        }
                        WeatherMode.SNOW -> {
                            // Crisp high-altitude cold whistling wind + soft air hush
                            val whistleMod = 0.5 + 0.5 * sin(t * 0.58)
                            val coldWind = (ambientLp1 - ambientLp2) * (0.045 + 0.025 * whistleMod) +
                                sin(2.0 * PI * (540.0 + whistleMod * 195.0) * t) * 0.015 * whistleMod * advMix +
                                ambientLp2 * 0.038
                            envAmbient = coldWind * ambientGain
                        }
                        WeatherMode.WIND -> {
                            // Surging sweeping wind gusts through jungle canopy
                            val gust = 0.5 + 0.5 * sin(t * 0.44 + sin(t * 0.19) * 0.8)
                            val sweeping = (ambientLp1 - ambientLp2) * (0.085 * advMix + 0.115 * gust * advMix + 0.035 * relaxMix) +
                                ambientLp2 * (0.095 * advMix + 0.045 * relaxMix)
                            envAmbient = sweeping * ambientGain
                        }
                        WeatherMode.SUNNY -> {
                            // Soft warm jungle breeze + gentle distant songbirds
                            val breeze = ambientLp2 * (0.048 * advMix + 0.030 * relaxMix + 0.012 * sin(t * 0.28))
                            birdTimer -= dt
                            if (birdTimer < 0.0) {
                                birdTimer = (if (relaxMix > 0.5) 2.8 else 4.2) + rng.nextDouble() * 4.5
                            }
                            val chirp = if (birdTimer < 0.24) {
                                val ct = (0.24 - birdTimer) / 0.24
                                val chirpFreq = 2150.0 + sin(ct * PI * 3.0) * 320.0
                                sin(2.0 * PI * chirpFreq * t) * sin(ct * PI) * 0.038 * advMix
                            } else 0.0
                            envAmbient = (breeze + chirp) * ambientGain
                        }
                    }

                    val mixed = (bassSignal + padSignal + arpSignal + relaxMelody + beatSignal + envAmbient) * vol * 0.55
                    val clamped = mixed.coerceIn(-0.98, 0.98)
                    chunk[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                }
                track.write(chunk, 0, chunk.size)
            }
        } catch (_: Throwable) {
            // Audio stream gracefully closed on lifecycle exit
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
        }
    }

    private data class ThemeSynthSpec(
        val bpm: Double,
        val bassRoots: DoubleArray,
        val thirdRatio: Double,
        val arpNotes: DoubleArray
    )

    private fun themeSynthSpec(theme: GameTheme): ThemeSynthSpec {
        val minorRoots = arrayOf(
            doubleArrayOf(73.42, 58.27, 65.41, 55.00), // D minor (Dark Highway)
            doubleArrayOf(55.00, 65.41, 73.42, 61.74), // A minor (Neon City)
            doubleArrayOf(65.41, 58.27, 73.42, 49.00), // C minor
            doubleArrayOf(82.41, 65.41, 73.42, 61.74)  // E minor
        )
        val majorRoots = arrayOf(
            doubleArrayOf(98.00, 73.42, 82.41, 65.41), // G major (Village Life)
            doubleArrayOf(130.81, 98.00, 110.00, 87.31), // C major
            doubleArrayOf(110.00, 82.41, 98.00, 73.42), // A major
            doubleArrayOf(87.31, 65.41, 73.42, 58.27)  // F major
        )
        val worldIndex = (theme.worldNumber - 1).coerceAtLeast(0)
        val baseRoots = if (theme.musicMinor) {
            minorRoots[worldIndex % minorRoots.size]
        } else {
            majorRoots[worldIndex % majorRoots.size]
        }
        // Give every world its own key centre and progression rotation instead of reusing
        // the same four root patterns unchanged across all 24 environments.
        val semitoneShift = ((worldIndex * 5) % 13) - 6
        val transposeRatio = exp(kotlin.math.ln(2.0) * semitoneShift / 12.0)
        val roots = DoubleArray(baseRoots.size) { i ->
            baseRoots[(i + worldIndex % baseRoots.size) % baseRoots.size] * transposeRatio
        }
        val thirdRatio = if (theme.musicMinor) 1.1892 else 1.2599
        val base = roots[0] * 4.0
        val fifth = base * 1.4983
        val third = base * thirdRatio
        val seventh = base * if (theme.musicMinor) 1.7818 else 1.8877
        val octave = base * 2.0
        val ninth = base * 2.2449
        val baseArpNotes = when (theme.sceneryKit) {
            SceneryKit.NEON_CITY, SceneryKit.UNDERGROUND_TUNNEL ->
                doubleArrayOf(base, fifth, octave, seventh, fifth, third, base, ninth * 0.5)
            SceneryKit.VILLAGE_LIFE, SceneryKit.COASTAL_BEACH ->
                doubleArrayOf(base, third, fifth, octave, fifth, third, ninth * 0.5, third)
            else ->
                doubleArrayOf(base, third, fifth, seventh, fifth, third, base * 1.1225, fifth)
        }
        val patternRotation = (worldIndex * 3) % baseArpNotes.size
        val arpNotes = DoubleArray(baseArpNotes.size) { i ->
            baseArpNotes[(i + patternRotation) % baseArpNotes.size]
        }
        return ThemeSynthSpec(
            bpm = theme.musicBpm + (worldIndex % 5) * 1.25,
            bassRoots = roots,
            thirdRatio = thirdRatio,
            arpNotes = arpNotes
        )
    }

    private fun playBufferAsync(samples: ShortArray, volume: Float) {
        thread(start = true, isDaemon = true) {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.setVolume(volume.coerceIn(0f, 1f))
                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L) / SAMPLE_RATE + 40L
                Thread.sleep(durationMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun buildFootstepBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.065).toInt()
        val rng = Random(7)
        var lp = 0.0
        return ShortArray(len) { i ->
            val p = i.toDouble() / len
            val env = exp(-p * 7.5)
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp += (noise - lp) * 0.35
            val thump = sin(2.0 * PI * 115.0 * (i.toDouble() / SAMPLE_RATE)) * 0.45
            ((lp * 0.55 + thump) * env * 0.5 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildCollisionBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.36).toInt()
        val rng = Random(13)
        var lp = 0.0
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 9.0)
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp += (noise - lp) * 0.25
            val freq = 135.0 * exp(-t * 6.0) + 42.0
            val boom = sin(2.0 * PI * freq * t)
            ((boom * 0.72 + lp * 0.38) * env * 0.9 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildGameOverBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.85).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 2.8)
            val f1 = 220.0 * exp(-t * 0.55)
            val f2 = 164.81 * exp(-t * 0.45)
            val sig = sin(2.0 * PI * f1 * t) * 0.5 + sin(2.0 * PI * f2 * t) * 0.5
            (sig * env * 0.7 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildAchievementBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.55).toInt()
        val notes = doubleArrayOf(392.0, 493.88, 587.33, 783.99)
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val idx = ((t / 0.12).toInt()).coerceIn(0, notes.lastIndex)
            val localT = t - idx * 0.12
            val env = exp(-localT * 6.0)
            val sig = sin(2.0 * PI * notes[idx] * t)
            (sig * env * 0.65 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildClickBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.035).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 95.0)
            (sin(2.0 * PI * 680.0 * t) * env * 0.45 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildCoinBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.16).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 16.0)
            val freq = if (t < 0.06) 987.77 else 1318.51 // B5 -> E6 sparkling chime
            val sig = sin(2.0 * PI * freq * t) * 0.72 + sin(2.0 * PI * freq * 2.0 * t) * 0.22
            (sig * env * 0.65 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildJumpBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.14).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = sin((t / 0.14).coerceIn(0.0, 1.0) * PI) * exp(-t * 6.0)
            val freq = 220.0 + t * 2400.0
            (sin(2.0 * PI * freq * t) * env * 0.55 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildSlideBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.20).toInt()
        val rng = Random(29)
        var lp = 0.0
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = sin((t / 0.20).coerceIn(0.0, 1.0) * PI) * exp(-t * 4.5)
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp += (noise - lp) * (0.28 - t * 0.7).coerceAtLeast(0.08)
            val whoosh = lp * 0.78 + sin(2.0 * PI * (180.0 - t * 320.0) * t) * 0.22
            (whoosh * env * 0.60 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildSpeedUpBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.34).toInt()
        val notes = doubleArrayOf(329.63, 440.0, 587.33)
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val idx = ((t / 0.095).toInt()).coerceIn(0, notes.lastIndex)
            val localT = t - idx * 0.095
            val env = exp(-localT * 8.0)
            val sig = sin(2.0 * PI * notes[idx] * t) * 0.75 + sin(2.0 * PI * notes[idx] * 1.5 * t) * 0.2
            (sig * env * 0.58 * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
