package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.model.AudioMode
import com.example.game.model.GameTheme
import com.example.game.model.WeatherMode
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time procedural audio synthesizer designed for atmospheric mystery and calm bedtime comfort.
 *
 * - **Adventure Mode**: cinematic mysterious forest pads, warm low-passed cello/bass swell,
 *   delicate minor pentatonic harp/marimba, gentle pine breeze, and a soft distant heartbeat
 *   pulse during active runs. Zero harsh sawtooth, square, or shrill high-frequency noise.
 * - **Relax Mode**: serene sustained major-9th/pentatonic forest pads, sparse rounded harp chimes,
 *   soft multi-pole low-pass filtered woodland stream & breeze, and quiet dual-note natural birds.
 *   Zero percussion, horror cues, or sharp transients.
 *
 * Smoothly crossfades between modes on a single audio stream (never overlapping two music tracks)
 * and immediately pauses/flushes hardware audio output when the game is paused or backgrounded.
 */
class ProceduralAudioEngine {
    companion object {
        const val SAMPLE_RATE = 22050
        private const val MAX_CONCURRENT_SFX = 4
    }

    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicVolume: Float = 0.7f
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var activeTheme: GameTheme = GameTheme.DARK_SPOOKY
    @Volatile var audioMode: AudioMode = AudioMode.ADVENTURE
    @Volatile var weatherMode: WeatherMode = WeatherMode.SUNNY
    @Volatile var intensityLevel: Float = 0.1f

    private val lifecycleLock = Any()
    private var musicThread: Thread? = null
    @Volatile private var running = false
    @Volatile private var lifecyclePaused = false
    @Volatile private var gameplayPaused = false
    private val activeSfxCount = AtomicInteger(0)

    private val isEffectivelyPaused: Boolean
        get() = lifecyclePaused || gameplayPaused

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
        synchronized(lifecycleLock) {
            if (running) return
            running = true
            musicThread = thread(start = true, isDaemon = true, name = "LastForestAudio") {
                runMusicLoop()
            }
        }
    }

    fun setLifecyclePaused(paused: Boolean) {
        lifecyclePaused = paused
    }

    fun setGameplayPaused(paused: Boolean) {
        gameplayPaused = paused
    }

    fun isAudioPaused(): Boolean = isEffectivelyPaused

    fun stop() {
        val toJoin: Thread?
        synchronized(lifecycleLock) {
            running = false
            toJoin = musicThread
            musicThread = null
        }
        toJoin?.interrupt()
    }

    fun playFootstep() {
        if (!sfxEnabled || isEffectivelyPaused || sfxVolume <= 0.01f) return
        playBufferAsync(footstepSamples, sfxVolume * 0.34f)
    }

    fun playCollision() {
        if (!sfxEnabled || lifecyclePaused || sfxVolume <= 0.01f) return
        playBufferAsync(collisionSamples, sfxVolume * 0.72f)
    }

    fun playGameOver() {
        if (!sfxEnabled || lifecyclePaused || sfxVolume <= 0.01f) return
        playBufferAsync(gameOverSamples, sfxVolume * 0.65f)
    }

    fun playAchievement() {
        if (!sfxEnabled || lifecyclePaused || sfxVolume <= 0.01f) return
        playBufferAsync(chimeSamples, sfxVolume * 0.62f)
    }

    fun playUiClick() {
        if (!sfxEnabled || lifecyclePaused || sfxVolume <= 0.01f) return
        playBufferAsync(clickSamples, sfxVolume * 0.38f)
    }

    fun playCoin() {
        if (!sfxEnabled || isEffectivelyPaused || sfxVolume <= 0.01f) return
        playBufferAsync(coinSamples, sfxVolume * 0.48f)
    }

    fun playJump() {
        if (!sfxEnabled || isEffectivelyPaused || sfxVolume <= 0.01f) return
        playBufferAsync(jumpSamples, sfxVolume * 0.42f)
    }

    fun playSlide() {
        if (!sfxEnabled || isEffectivelyPaused || sfxVolume <= 0.01f) return
        playBufferAsync(slideSamples, sfxVolume * 0.38f)
    }

    fun playSpeedUp() {
        if (!sfxEnabled || isEffectivelyPaused || sfxVolume <= 0.01f) return
        playBufferAsync(speedUpSamples, sfxVolume * 0.46f)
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
        val synth = ForestMusicSynthesizer(SAMPLE_RATE)
        var trackIsPlaying = false

        try {
            track.play()
            trackIsPlaying = true
            while (running) {
                val shouldSilence = isEffectivelyPaused || !musicEnabled || musicVolume <= 0.01f
                if (shouldSilence) {
                    if (trackIsPlaying) {
                        try {
                            track.pause()
                            track.flush()
                        } catch (_: Throwable) {
                        }
                        trackIsPlaying = false
                    }
                    Thread.sleep(50)
                    continue
                }

                if (!trackIsPlaying) {
                    try {
                        track.play()
                    } catch (_: Throwable) {
                    }
                    trackIsPlaying = true
                }

                synth.renderChunk(
                    out = chunk,
                    theme = activeTheme,
                    mode = audioMode,
                    weather = weatherMode,
                    targetIntensity = intensityLevel,
                    volume = musicVolume
                )
                track.write(chunk, 0, chunk.size)
            }
        } catch (_: Throwable) {
            // Audio stream gracefully closed on lifecycle exit
        } finally {
            try {
                track.pause()
                track.flush()
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun playBufferAsync(samples: ShortArray, volume: Float) {
        if (activeSfxCount.get() >= MAX_CONCURRENT_SFX) return
        activeSfxCount.incrementAndGet()
        thread(start = true, isDaemon = true, name = "LastForestSfx") {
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
                val durationMs = (samples.size * 1000L) / SAMPLE_RATE + 35L
                Thread.sleep(durationMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
            } finally {
                activeSfxCount.decrementAndGet()
            }
        }
    }

    private fun buildFootstepBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.065).toInt()
        val rng = Random(7)
        var lp1 = 0.0
        var lp2 = 0.0
        return ShortArray(len) { i ->
            val p = i.toDouble() / len
            val env = sin(p * PI).coerceIn(0.0, 1.0) * exp(-p * 5.2)
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp1 += (noise - lp1) * 0.16
            lp2 += (lp1 - lp2) * 0.12
            val thump = sin(2.0 * PI * 92.0 * (i.toDouble() / SAMPLE_RATE)) * 0.42
            ((lp2 * 0.58 + thump) * env * 0.45 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildCollisionBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.34).toInt()
        val rng = Random(13)
        var lp1 = 0.0
        var lp2 = 0.0
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t * 140.0).coerceAtMost(1.0)
            val env = attack * exp(-t * 7.8)
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp1 += (noise - lp1) * 0.14
            lp2 += (lp1 - lp2) * 0.10
            val freq = 112.0 * exp(-t * 5.2) + 42.0
            val thud = sin(2.0 * PI * freq * t)
            ((thud * 0.72 + lp2 * 0.32) * env * 0.78 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildGameOverBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.95).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t * 16.0).coerceAtMost(1.0)
            val env = attack * exp(-t * 2.4)
            val sig = sin(2.0 * PI * 196.0 * t) * 0.44 +
                sin(2.0 * PI * 146.83 * t) * 0.36 +
                sin(2.0 * PI * 220.0 * t) * 0.20 * exp(-t * 3.8)
            (sig * env * 0.60 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildAchievementBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.62).toInt()
        val notes = doubleArrayOf(392.0, 493.88, 587.33, 783.99)
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val idx = ((t / 0.13).toInt()).coerceIn(0, notes.lastIndex)
            val localT = t - idx * 0.13
            val env = (localT * 45.0).coerceAtMost(1.0) * exp(-localT * 5.2)
            val sig = sin(2.0 * PI * notes[idx] * t) * 0.8 +
                sin(2.0 * PI * notes[idx] * 2.0 * t) * 0.12 * exp(-localT * 9.0)
            (sig * env * 0.52 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildClickBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.04).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = (t * 320.0).coerceAtMost(1.0) * exp(-t * 78.0)
            (sin(2.0 * PI * 520.0 * t) * env * 0.38 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildCoinBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.18).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = (t * 220.0).coerceAtMost(1.0) * exp(-t * 14.0)
            val freq = if (t < 0.065) 880.0 else 1174.66 // Warm A5 -> D6 rounded bell
            val sig = sin(2.0 * PI * freq * t) * 0.78 + sin(2.0 * PI * freq * 2.0 * t) * 0.14
            (sig * env * 0.54 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildJumpBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.15).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = sin((t / 0.15).coerceIn(0.0, 1.0) * PI) * exp(-t * 5.2)
            val freq = 190.0 + t * 1450.0
            (sin(2.0 * PI * freq * t) * env * 0.45 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildSlideBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.22).toInt()
        val rng = Random(29)
        var lp1 = 0.0
        var lp2 = 0.0
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = sin((t / 0.22).coerceIn(0.0, 1.0) * PI) * exp(-t * 4.2)
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp1 += (noise - lp1) * (0.14 - t * 0.35).coerceAtLeast(0.05)
            lp2 += (lp1 - lp2) * 0.14
            val whoosh = lp2 * 0.80 + sin(2.0 * PI * (145.0 - t * 220.0) * t) * 0.20
            (whoosh * env * 0.48 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun buildSpeedUpBuffer(): ShortArray {
        val len = (SAMPLE_RATE * 0.38).toInt()
        val notes = doubleArrayOf(293.66, 349.23, 440.0) // Warm D minor-ish lift
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val idx = ((t / 0.11).toInt()).coerceIn(0, notes.lastIndex)
            val localT = t - idx * 0.11
            val env = (localT * 40.0).coerceAtMost(1.0) * exp(-localT * 6.5)
            val sig = sin(2.0 * PI * notes[idx] * t) * 0.80 + sin(2.0 * PI * notes[idx] * 1.5 * t) * 0.16
            (sig * env * 0.46 * Short.MAX_VALUE).toInt().toShort()
        }
    }
}

/**
 * Pure Kotlin warm forest synthesizer used by [ProceduralAudioEngine] and testable directly in JVM tests.
 * Uses exclusively smooth sine/triangle harmonics and multi-pole low-pass filtered nature beds
 * so there are zero harsh sawtooth, square, or shrill high-frequency artifacts.
 */
class ForestMusicSynthesizer(
    private val sampleRate: Int = ProceduralAudioEngine.SAMPLE_RATE
) {
    private var t = 0.0
    private val dt = 1.0 / sampleRate
    private var padLp1 = 0.0
    private var padLp2 = 0.0
    private var bassLp = 0.0
    private var windLp1 = 0.0
    private var windLp2 = 0.0
    private var streamLp1 = 0.0
    private var streamLp2 = 0.0
    private var smoothIntensity = 0.10
    private var relaxMix = 0.0
    private var smoothVolume = 0.0
    private var birdCooldown = 3.8
    private var birdDuration = 0.0
    private var birdElapsed = 0.0
    private var birdBaseFreq = 1120.0
    private var birdSecondFreq = 980.0
    private var rng = Random(108)

    fun renderChunk(
        out: ShortArray,
        theme: GameTheme,
        mode: AudioMode,
        weather: WeatherMode,
        targetIntensity: Float,
        volume: Float
    ) {
        val targetRelax = if (mode == AudioMode.RELAX) 1.0 else 0.0
        val clampedIntensity = targetIntensity.coerceIn(0f, 1f).toDouble()
        val targetVol = volume.coerceIn(0f, 1f).toDouble()
        val profile = worldMusicProfile(theme)
        val chordRoots = forestChordRoots(profile)
        val relaxRoots = relaxChordRoots(profile)
        val advNotes = mysteriousPentatonic(chordRoots[0] * 4.0)
        val relaxNotes = peacefulPentatonic(relaxRoots[0] * 4.0)

        for (i in out.indices) {
            t += dt
            // Smooth ~0.55s crossfade between Adventure and Relax with zero clicks
            relaxMix += (targetRelax - relaxMix) * 0.00018
            val advMix = 1.0 - relaxMix
            smoothIntensity += (clampedIntensity - smoothIntensity) * 0.00020
            smoothVolume += (targetVol - smoothVolume) * 0.0012

            // Distinct tempo per world AND noticeably slower/calmer in Relax than Adventure
            val advBarLen = profile.advBarSec
            val advBarPos = t / advBarLen
            val advBarIdx = advBarPos.toInt() % chordRoots.size
            val advNextIdx = (advBarIdx + 1) % chordRoots.size
            val advBarFade = ((advBarPos % 1.0) - 0.74).coerceAtLeast(0.0) / 0.26
            val advRoot = chordRoots[advBarIdx] * (1.0 - advBarFade) + chordRoots[advNextIdx] * advBarFade

            val relBarLen = profile.relBarSec
            val relBarPos = t / relBarLen
            val relBarIdx = relBarPos.toInt() % relaxRoots.size
            val relNextIdx = (relBarIdx + 1) % relaxRoots.size
            val relBarFade = ((relBarPos % 1.0) - 0.68).coerceAtLeast(0.0) / 0.32
            val relRoot = relaxRoots[relBarIdx] * (1.0 - relBarFade) + relaxRoots[relNextIdx] * relBarFade

            // 1. ADVENTURE — cinematic mysterious forest escape: rhythmic cello/bass swell,
            // minor/dorian string pad, active pentatonic harp arpeggio & soft heartbeat pulse
            var advSignal = 0.0
            if (advMix > 0.002) {
                val slowBreath = 0.5 + 0.5 * sin(t * (0.31 + profile.lfoRate))
                val pulseFreq = 1.0 / (advBarLen / 4.0)
                val rhythmicSwell = 0.55 + 0.45 * sin(2.0 * PI * pulseFreq * t * 0.5)
                val bassWave = sin(2.0 * PI * advRoot * t) * 0.74 +
                    sin(2.0 * PI * advRoot * 2.0 * t) * (0.14 + 0.08 * profile.brightness) * slowBreath
                bassLp += (bassWave - bassLp) * 0.028
                val advBass = bassLp * 0.29 * rhythmicSwell

                val minorThird = advRoot * 2.0 * 1.1892
                val fifth = advRoot * 2.0 * 1.4983
                val ninth = advRoot * 2.0 * 2.2449
                val padRaw = sin(2.0 * PI * (advRoot * 2.0) * t) * 0.36 +
                    sin(2.0 * PI * (minorThird * 1.002) * t) * 0.25 +
                    sin(2.0 * PI * (fifth * 0.998) * t) * 0.26 +
                    sin(2.0 * PI * ninth * t) * (0.09 + 0.07 * profile.brightness) * slowBreath
                val advPadCutoff = 0.017 + 0.013 * profile.brightness + 0.012 * slowBreath + 0.011 * smoothIntensity
                padLp1 += (padRaw - padLp1) * advPadCutoff
                padLp2 += (padLp1 - padLp2) * advPadCutoff
                val advPad = padLp2 * 0.40

                // Active world-varied plucked motif clearly distinct from Relax mode
                val stepSec = (profile.advStepSec - smoothIntensity * 0.09).coerceIn(0.38, 0.72)
                val stepIdx = (t / stepSec).toInt()
                val stepPhase = t % stepSec
                val pat = (stepIdx + profile.patternSeed) % 8
                val playsNote = pat == 0 || pat == 2 || pat == 3 || pat == 5 || (smoothIntensity > 0.32 && pat == 6)
                val harpSig = if (playsNote) {
                    val noteFreq = advNotes[(stepIdx * 3 + advBarIdx * 2 + profile.patternSeed) % advNotes.size]
                    val atk = (stepPhase * 28.0).coerceAtMost(1.0)
                    val env = atk * exp(-stepPhase * 3.4)
                    (sin(2.0 * PI * noteFreq * t) * 0.76 +
                        sin(2.0 * PI * noteFreq * 2.0 * t) * 0.14 * exp(-stepPhase * 6.5)) * env * 0.22
                } else 0.0

                // Gentle suspense sub-sine heartbeat during active running
                val pulsePeriod = (1.12 - smoothIntensity * 0.26).coerceIn(0.78, 1.12)
                val pulsePhase = t % pulsePeriod
                val pulseEnv = if (smoothIntensity > 0.18) {
                    val beat1 = exp(-((pulsePhase - 0.04) * 14.0).let { it * it })
                    val beat2 = exp(-((pulsePhase - 0.22) * 16.0).let { it * it }) * 0.55
                    (beat1 + beat2) * ((smoothIntensity - 0.18) / 0.82).coerceIn(0.0, 0.72)
                } else 0.0
                val heartbeat = sin(2.0 * PI * 54.0 * t) * pulseEnv * 0.16

                advSignal = (advBass + advPad + harpSig + heartbeat) * advMix
            }

            // 2. RELAX — ultra-peaceful bedtime major-9th/suspended pads & sparse rounded harp chimes.
            // Zero percussion, zero thunder, zero sharp bird noises, noticeably softer and slower.
            var relSignal = 0.0
            if (relaxMix > 0.002) {
                val slowLull = 0.5 + 0.5 * sin(t * 0.13)
                val third = relRoot * 2.0 * 1.2599
                val fifth = relRoot * 2.0 * 1.4983
                val ninth = relRoot * 2.0 * 1.1225
                val padRaw = sin(2.0 * PI * (relRoot * 2.0) * t) * 0.42 +
                    sin(2.0 * PI * (third * 1.0008) * t) * 0.22 +
                    sin(2.0 * PI * (fifth * 0.9992) * t) * 0.24 +
                    sin(2.0 * PI * (ninth * 2.0) * t) * 0.10 * slowLull
                val relCutoff = 0.010 + 0.004 * profile.brightness
                padLp1 += (padRaw - padLp1) * relCutoff
                padLp2 += (padLp1 - padLp2) * relCutoff
                val relaxPad = padLp2 * 0.44

                // Sparse warm bedtime harp notes (slow rounded attack, gentle lullaby decay)
                val lullStep = profile.relStepSec
                val stepIdx = (t / lullStep).toInt()
                val stepPhase = t % lullStep
                val lullNote = if ((stepIdx + profile.patternSeed) % 2 == 0 || (stepIdx + profile.patternSeed) % 5 == 3) {
                    val f = relaxNotes[(stepIdx * 2 + relBarIdx + profile.patternSeed) % relaxNotes.size]
                    val atk = (stepPhase * 8.5).coerceAtMost(1.0)
                    val env = atk * exp(-stepPhase * 1.75)
                    sin(2.0 * PI * f * t) * env * 0.13
                } else 0.0

                relSignal = (relaxPad + lullNote) * relaxMix * 0.78
            }

            // 3. Natural low-pass filtered woodland soundscape (soft wind + gentle stream only in Relax)
            val white = rng.nextDouble() * 2.0 - 1.0
            windLp1 += (white - windLp1) * 0.016
            windLp2 += (windLp1 - windLp2) * 0.010
            val breezeMod = 0.65 + 0.35 * sin(t * 0.19 + sin(t * 0.08) * 0.5)
            val softBreeze = windLp2 * (0.14 - 0.03 * relaxMix) * breezeMod

            streamLp1 += (white - streamLp1) * 0.055
            streamLp2 += (streamLp1 - streamLp2) * 0.028
            val streamMod = 0.74 + 0.26 * sin(t * 0.54) * cosLike(t * 0.31)
            val streamBand = (streamLp1 - streamLp2) * 0.09 * streamMod

            // Soft distant woodland tone allowed ONLY in Adventure Sunny; completely muted in Relax
            // so bedtime playback never contains sharp bird noises or startling chirps.
            var birdSignal = 0.0
            val allowSoftBird = relaxMix < 0.08 && weather == WeatherMode.SUNNY
            if (allowSoftBird) {
                if (birdDuration > 0.0) {
                    birdElapsed += dt
                    val p = birdElapsed / birdDuration
                    if (p >= 1.0) {
                        birdDuration = 0.0
                    } else {
                        val env = sin(p * PI) * sin(p * PI)
                        val freq = if (p < 0.45) birdBaseFreq else birdSecondFreq
                        val softDip = if (p in 0.42..0.52) 0.15 else 1.0
                        birdSignal = sin(2.0 * PI * freq * t) * env * softDip * 0.014 * (1.0 - relaxMix)
                    }
                } else {
                    birdCooldown -= dt
                    if (birdCooldown <= 0.0) {
                        birdCooldown = 9.0 + rng.nextDouble() * 6.0
                        birdDuration = 0.52 + rng.nextDouble() * 0.22
                        birdElapsed = 0.0
                        birdBaseFreq = 760.0 + rng.nextDouble() * 180.0
                        birdSecondFreq = birdBaseFreq * (if (rng.nextBoolean()) 0.88 else 1.12)
                    }
                }
            }

            val envBed = when (weather) {
                WeatherMode.RAIN -> {
                    // Calm soft drizzle (no thunder, no static hiss)
                    streamBand * (0.95 - 0.25 * relaxMix) + softBreeze * (0.90 - 0.15 * relaxMix)
                }
                WeatherMode.SNOW -> {
                    softBreeze * (1.15 - 0.25 * relaxMix) + streamBand * 0.12
                }
                WeatherMode.WIND -> {
                    val gust = 0.72 + (0.42 - 0.22 * relaxMix) * (0.5 + 0.5 * sin(t * 0.30))
                    softBreeze * (1.35 - 0.40 * relaxMix) * gust + streamBand * 0.16
                }
                WeatherMode.SUNNY -> {
                    softBreeze * (0.80 + 0.10 * relaxMix) + streamBand * (0.42 + 0.38 * relaxMix) + birdSignal
                }
            }

            val modeGain = 0.70 - 0.14 * relaxMix
            val mixed = (advSignal + relSignal + envBed) * smoothVolume * modeGain
            val limited = mixed / (1.0 + kotlin.math.abs(mixed) * 0.35)
            out[i] = (limited.coerceIn(-0.92, 0.92) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun cosLike(x: Double): Double = sin(x + PI * 0.5)

    private data class WorldMusicProfile(
        val semitoneShift: Double,
        val chordRotation: Int,
        val advBarSec: Double,
        val relBarSec: Double,
        val advStepSec: Double,
        val relStepSec: Double,
        val brightness: Double,
        val lfoRate: Double,
        val patternSeed: Int
    )

    private fun worldMusicProfile(theme: GameTheme): WorldMusicProfile {
        val idx = (theme.worldNumber - 1).coerceAtLeast(0)
        // Clean whole-semitone musical keys combined with unique rotation/tempo/brightness/pattern
        val semitones = doubleArrayOf(
            0.0, 2.0, 3.0, 5.0, -2.0, 7.0, 1.0, -3.0,
            4.0, -5.0, 6.0, -1.0, 0.0, 2.0, -4.0, 5.0,
            -2.0, 4.0, 3.0, -1.0, 7.0, -3.0, 1.0, 6.0
        )
        val semi = semitones[idx % semitones.size]
        val tempoFactor = 0.88 + ((idx * 7) % 9) * 0.032 // 0.88 .. 1.136
        val brightness = 0.25 + ((idx * 5) % 8) * 0.09   // 0.25 .. 0.88
        return WorldMusicProfile(
            semitoneShift = semi,
            chordRotation = idx % 4,
            advBarSec = (4.6 / tempoFactor).coerceIn(3.8, 5.4),
            relBarSec = (8.4 / (0.94 + (idx % 4) * 0.03)).coerceIn(7.6, 9.6),
            advStepSec = (0.56 / tempoFactor).coerceIn(0.42, 0.68),
            relStepSec = (2.05 + (idx % 4) * 0.18).coerceIn(1.90, 2.65),
            brightness = brightness,
            lfoRate = (idx % 6) * 0.035,
            patternSeed = idx % 7
        )
    }

    private fun forestChordRoots(profile: WorldMusicProfile): DoubleArray {
        val base = doubleArrayOf(65.41, 58.27, 49.00, 55.00) // C minor forest cycle
        val scale = Math.pow(2.0, profile.semitoneShift / 12.0)
        return DoubleArray(base.size) { i ->
            base[(i + profile.chordRotation) % base.size] * scale
        }
    }

    private fun relaxChordRoots(profile: WorldMusicProfile): DoubleArray {
        val base = doubleArrayOf(87.31, 73.42, 65.41, 82.41) // F major lullaby cycle
        val relaxSemi = kotlin.math.round(profile.semitoneShift * 0.5)
        val scale = Math.pow(2.0, relaxSemi / 12.0)
        return DoubleArray(base.size) { i ->
            base[(i + profile.chordRotation) % base.size] * scale
        }
    }

    private fun mysteriousPentatonic(base: Double): DoubleArray = doubleArrayOf(
        base, base * 1.1892, base * 1.3348, base * 1.4983, base * 1.7818, base * 2.0
    )

    private fun peacefulPentatonic(base: Double): DoubleArray = doubleArrayOf(
        base, base * 1.1225, base * 1.2599, base * 1.4983, base * 1.6818, base * 2.0
    )
}
