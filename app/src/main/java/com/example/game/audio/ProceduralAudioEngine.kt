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
    @Volatile var externalMusicActive: Boolean = false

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
                val shouldSilence = externalMusicActive || isEffectivelyPaused || !musicEnabled || musicVolume <= 0.01f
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
 * Pure Kotlin cinematic forest orchestra synthesizer used by [ProceduralAudioEngine] and testable
 * directly in JVM tests. Replaces repetitive short sine-pluck arpeggios with:
 * - Multi-voice detuned bowed string ensemble (cello, viola, violin choir) with warm 2-pole LPF
 * - Expressive legato French horn / woodwind melody phrases with portamento glide & natural rests
 * - Soft muffled forest frame-drum / timpani downbeat swells (scales gently with run intensity)
 * - Natural low-pass filtered woodland wind & stream ambience
 * Zero harsh electronic beeping, zero overlapping tracks, smooth fade-out/reset/fade-in on switch.
 */
class ForestMusicSynthesizer(
    private val sampleRate: Int = ProceduralAudioEngine.SAMPLE_RATE
) {
    private var t = 0.0
    private val dt = 1.0 / sampleRate
    private var padLp1 = 0.0
    private var padLp2 = 0.0
    private var bassLp1 = 0.0
    private var bassLp2 = 0.0
    private var leadLp1 = 0.0
    private var leadLp2 = 0.0
    private var leadFreqSmooth = 220.0
    private var leadPhase = 0.0
    private var drumLp = 0.0
    private var drumPhase = 0.0
    private var windLp1 = 0.0
    private var windLp2 = 0.0
    private var streamLp1 = 0.0
    private var streamLp2 = 0.0
    private var smoothIntensity = 0.10
    private var relaxMix = 0.0
    private var smoothVolume = 0.0
    private var birdCooldown = 6.0
    private var birdDuration = 0.0
    private var birdElapsed = 0.0
    private var birdBaseFreq = 860.0
    private var birdSecondFreq = 760.0
    private var rng = Random(108)
    private var currentTheme: GameTheme? = null
    private var pendingTheme: GameTheme? = null
    private var themeFadeGain = 1.0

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
        if (currentTheme == null) {
            currentTheme = theme
            pendingTheme = null
            themeFadeGain = 1.0
        } else if (theme != currentTheme && theme != pendingTheme) {
            pendingTheme = theme
        }

        for (i in out.indices) {
            // Smooth fade-out -> full filter/phrase reset -> fade-in on world switch (single track, zero pops)
            if (pendingTheme != null) {
                themeFadeGain = (themeFadeGain - dt * 8.5).coerceAtLeast(0.0)
                if (themeFadeGain <= 0.001) {
                    currentTheme = pendingTheme
                    pendingTheme = null
                    t = 0.0
                    padLp1 = 0.0
                    padLp2 = 0.0
                    bassLp1 = 0.0
                    bassLp2 = 0.0
                    leadLp1 = 0.0
                    leadLp2 = 0.0
                    leadPhase = 0.0
                    drumLp = 0.0
                    drumPhase = 0.0
                    birdDuration = 0.0
                    birdCooldown = 6.0
                }
            } else if (themeFadeGain < 1.0) {
                themeFadeGain = (themeFadeGain + dt * 5.0).coerceAtMost(1.0)
            }

            val activeWorld = currentTheme ?: theme
            val profile = worldMusicProfile(activeWorld)
            val chordRoots = forestChordRoots(profile, activeWorld.musicMinor)
            val relaxRoots = relaxChordRoots(profile)
            val melodyScale = if (activeWorld.musicMinor) {
                dorianScale(chordRoots[0] * 4.0)
            } else {
                pastoralScale(chordRoots[0] * 4.0)
            }
            val relaxNotes = peacefulPentatonic(relaxRoots[0] * 4.0)

            t += dt
            // Smooth ~0.55s crossfade between Adventure and Relax with zero clicks
            relaxMix += (targetRelax - relaxMix) * 0.00018
            val advMix = 1.0 - relaxMix
            smoothIntensity += (clampedIntensity - smoothIntensity) * 0.00020
            smoothVolume += (targetVol - smoothVolume) * 0.0012

            val advBarLen = profile.advBarSec
            val advBarPos = t / advBarLen
            val advBarIdx = advBarPos.toInt() % chordRoots.size
            val advNextIdx = (advBarIdx + 1) % chordRoots.size
            val barFrac = advBarPos % 1.0
            val advBarFade = ((barFrac - 0.72).coerceAtLeast(0.0) / 0.28).let { it * it * (3.0 - 2.0 * it) }
            val advRoot = chordRoots[advBarIdx] * (1.0 - advBarFade) + chordRoots[advNextIdx] * advBarFade

            val relBarLen = profile.relBarSec
            val relBarPos = t / relBarLen
            val relBarIdx = relBarPos.toInt() % relaxRoots.size
            val relNextIdx = (relBarIdx + 1) % relaxRoots.size
            val relBarFade = ((relBarPos % 1.0) - 0.68).coerceAtLeast(0.0) / 0.32
            val relRoot = relaxRoots[relBarIdx] * (1.0 - relBarFade) + relaxRoots[relNextIdx] * relBarFade

            val white = rng.nextDouble() * 2.0 - 1.0

            // 1. ADVENTURE — warm cinematic orchestral forest score (NO repetitive electronic beeping)
            var advSignal = 0.0
            if (advMix > 0.002) {
                val slowBreath = 0.5 + 0.5 * sin(t * (0.24 + profile.lfoRate))
                val archSwell = 0.72 + 0.28 * sin(barFrac * PI)

                // A. Bowed double-bass & warm cello foundation (rich low harmonics through warm 2-pole LPF)
                val celloBow = sin(2.0 * PI * advRoot * t) * 0.60 +
                    sin(2.0 * PI * (advRoot * 1.0025) * t) * 0.28 +
                    sin(2.0 * PI * (advRoot * 2.0) * t) * (0.22 + 0.08 * profile.brightness) * slowBreath +
                    sin(2.0 * PI * (advRoot * 3.0) * t) * 0.07 * archSwell
                val bassCutoff = 0.014 + 0.008 * slowBreath + 0.008 * smoothIntensity
                bassLp1 += (celloBow - bassLp1) * bassCutoff
                bassLp2 += (bassLp1 - bassLp2) * bassCutoff
                val advBass = bassLp2 * 0.38 * (0.78 + 0.22 * archSwell)

                // B. Lush detuned viola & violin string ensemble (minor/dorian or warm pastoral major)
                val thirdRatio = if (activeWorld.musicMinor) 1.1892 else 1.2599
                val fifthRatio = 1.4983
                val seventhRatio = if (activeWorld.musicMinor) 1.7818 else 1.8877
                val ninthRatio = 2.2449
                val vib = 1.0 + 0.0022 * sin(2.0 * PI * 4.8 * t) * slowBreath
                val sRoot = advRoot * 2.0
                val stringRaw =
                    sin(2.0 * PI * (sRoot * 0.9986 * vib) * t) * 0.26 +
                    sin(2.0 * PI * (sRoot * 1.0014 * vib) * t) * 0.24 +
                    sin(2.0 * PI * (sRoot * thirdRatio * 1.0018 * vib) * t) * 0.24 +
                    sin(2.0 * PI * (sRoot * fifthRatio * 0.9984) * t) * 0.25 +
                    sin(2.0 * PI * (sRoot * seventhRatio * 1.0010) * t) * (0.08 + 0.06 * slowBreath) +
                    sin(2.0 * PI * (sRoot * ninthRatio) * t) * (0.07 + 0.06 * profile.brightness) * archSwell +
                    // Gentle bowed upper-harmonic sheen for authentic orchestral string warmth
                    sin(2.0 * PI * (sRoot * 2.0 * thirdRatio) * t) * (0.045 * archSwell)
                val stringCutoff = 0.015 + 0.010 * profile.brightness + 0.012 * slowBreath + 0.010 * smoothIntensity
                padLp1 += (stringRaw - padLp1) * stringCutoff
                padLp2 += (padLp1 - padLp2) * stringCutoff
                val advStrings = padLp2 * 0.48

                // C. Expressive legato French horn / forest woodwind phrase across 8 slow bars (with natural rests)
                val phraseStepLen = advBarLen * 0.5 // ~2.2–2.9s per breathy sustained note — NEVER rapid beeping
                val phraseStep = (t / phraseStepLen).toInt() % 16
                val phrasePhase = (t % phraseStepLen) / phraseStepLen
                val motif = melodyMotifForWorld(activeWorld, profile.patternSeed)
                val scaleDegree = motif[phraseStep % motif.size]
                val leadSig = if (scaleDegree >= 0) {
                    val targetNoteFreq = melodyScale[scaleDegree % melodyScale.size]
                    // Smooth portamento glide between notes
                    leadFreqSmooth += (targetNoteFreq - leadFreqSmooth) * 0.00045
                    val leadVib = 1.0 + 0.0038 * sin(2.0 * PI * 5.2 * t) * (phrasePhase * 1.8).coerceAtMost(1.0)
                    leadPhase += (2.0 * PI * leadFreqSmooth * leadVib) * dt
                    if (leadPhase > 2.0 * PI) leadPhase -= 2.0 * PI
                    // Slow expressive breath envelope: gentle bow/horn attack + warm taper
                    val atk = sin((phrasePhase / 0.24).coerceIn(0.0, 1.0) * PI * 0.5)
                    val rel = (1.0 - ((phrasePhase - 0.62) / 0.38).coerceIn(0.0, 1.0)).let { it * it }
                    val env = atk * rel
                    val breathTexture = if (profile.isWinterOrPastoral) 0.025 else 0.012
                    val rawLead = (sin(leadPhase) * 0.72 +
                        sin(leadPhase * 2.0) * (0.18 + 0.08 * profile.brightness) +
                        sin(leadPhase * 3.0) * 0.07 +
                        white * breathTexture) * env
                    val leadCutoff = if (profile.isWinterOrPastoral) 0.042 else 0.028 + 0.012 * profile.brightness
                    leadLp1 += (rawLead - leadLp1) * leadCutoff
                    leadLp2 += (leadLp1 - leadLp2) * leadCutoff
                    leadLp2 * 0.36
                } else {
                    // Let filter ring out smoothly during natural phrase rests
                    leadLp1 *= 0.9994
                    leadLp2 *= 0.9994
                    leadLp2 * 0.36
                }

                // D. Warm distant alpine bell resonance ONLY softly on bar downbeats for Snowbound Road
                val winterChime = if (activeWorld == GameTheme.CHRISTMAS) {
                    val chimeT = t % (advBarLen * 2.0)
                    val chimeEnv = (chimeT * 6.0).coerceAtMost(1.0) * exp(-chimeT * 1.45)
                    val chimeFreq = chordRoots[advBarIdx] * 8.0 * if (advBarIdx % 2 == 0) 1.5 else 2.0
                    (sin(2.0 * PI * chimeFreq * t) * 0.65 + sin(2.0 * PI * chimeFreq * 2.0 * t) * 0.12) * chimeEnv * 0.045
                } else 0.0

                // E. Deep muffled cinematic forest frame-drum / timpani on slow bar downbeats
                val drumBeatLen = advBarLen * 0.5
                val drumBeatT = t % drumBeatLen
                val isDownbeat = ((t / drumBeatLen).toInt() % 2) == 0
                val drumGain = (0.10 + 0.22 * smoothIntensity) * if (isDownbeat) 1.0 else 0.42
                val drumEnv = if (isDownbeat || smoothIntensity > 0.25) {
                    (drumBeatT * 38.0).coerceAtMost(1.0) * exp(-drumBeatT * 5.2) * drumGain
                } else 0.0
                val drumFreq = 50.0 + 36.0 * exp(-drumBeatT * 14.0)
                drumPhase += 2.0 * PI * drumFreq * dt
                if (drumPhase > 2.0 * PI) drumPhase -= 2.0 * PI
                val rawDrum = (sin(drumPhase) * 0.85 + white * 0.18 * exp(-drumBeatT * 26.0)) * drumEnv
                drumLp += (rawDrum - drumLp) * 0.045

                advSignal = (advBass + advStrings + leadSig + winterChime + drumLp * 0.65) * advMix
            }

            // 2. RELAX — ultra-peaceful bedtime major-9th/suspended strings & sparse rounded chime.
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

                val lullStep = profile.relStepSec
                val stepIdx = (t / lullStep).toInt()
                val stepPhase = t % lullStep
                val lullNote = if ((stepIdx + profile.patternSeed) % 2 == 0 || (stepIdx + profile.patternSeed) % 5 == 3) {
                    val f = relaxNotes[(stepIdx * 2 + relBarIdx + profile.patternSeed) % relaxNotes.size]
                    val atk = (stepPhase * 8.5).coerceAtMost(1.0)
                    val env = atk * exp(-stepPhase * 1.75)
                    sin(2.0 * PI * f * t) * env * 0.11
                } else 0.0

                relSignal = (relaxPad + lullNote) * relaxMix * 0.78
            }

            // 3. Natural low-pass filtered woodland soundscape (soft wind through pines + gentle stream)
            windLp1 += (white - windLp1) * 0.016
            windLp2 += (windLp1 - windLp2) * 0.010
            val breezeMod = 0.65 + 0.35 * sin(t * 0.19 + sin(t * 0.08) * 0.5)
            val softBreeze = windLp2 * (0.16 - 0.03 * relaxMix) * breezeMod

            streamLp1 += (white - streamLp1) * 0.055
            streamLp2 += (streamLp1 - streamLp2) * 0.028
            val streamMod = 0.74 + 0.26 * sin(t * 0.54) * cosLike(t * 0.31)
            val streamBand = (streamLp1 - streamLp2) * 0.08 * streamMod

            // Rare distant woodland call in sunny adventure only (muted in Relax)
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
                        birdSignal = sin(2.0 * PI * freq * t) * env * softDip * 0.012 * (1.0 - relaxMix)
                    }
                } else {
                    birdCooldown -= dt
                    if (birdCooldown <= 0.0) {
                        birdCooldown = 11.0 + rng.nextDouble() * 7.0
                        birdDuration = 0.52 + rng.nextDouble() * 0.24
                        birdElapsed = 0.0
                        birdBaseFreq = 720.0 + rng.nextDouble() * 160.0
                        birdSecondFreq = birdBaseFreq * (if (rng.nextBoolean()) 0.88 else 1.12)
                    }
                }
            }

            val envBed = when (weather) {
                WeatherMode.RAIN -> streamBand * (0.95 - 0.25 * relaxMix) + softBreeze * (0.90 - 0.15 * relaxMix)
                WeatherMode.SNOW -> softBreeze * (1.20 - 0.25 * relaxMix) + streamBand * 0.10
                WeatherMode.WIND -> {
                    val gust = 0.72 + (0.42 - 0.22 * relaxMix) * (0.5 + 0.5 * sin(t * 0.30))
                    softBreeze * (1.35 - 0.40 * relaxMix) * gust + streamBand * 0.14
                }
                WeatherMode.SUNNY -> softBreeze * (0.85 + 0.10 * relaxMix) + streamBand * (0.40 + 0.36 * relaxMix) + birdSignal
            }

            val modeGain = 0.72 - 0.14 * relaxMix
            val mixed = (advSignal + relSignal + envBed) * smoothVolume * modeGain * themeFadeGain
            val limited = mixed / (1.0 + kotlin.math.abs(mixed) * 0.38)
            out[i] = (limited.coerceIn(-0.92, 0.92) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun cosLike(x: Double): Double = sin(x + PI * 0.5)

    private data class WorldMusicProfile(
        val semitoneShift: Double,
        val chordRotation: Int,
        val advBarSec: Double,
        val relBarSec: Double,
        val relStepSec: Double,
        val brightness: Double,
        val lfoRate: Double,
        val patternSeed: Int,
        val isWinterOrPastoral: Boolean
    )

    private fun worldMusicProfile(theme: GameTheme): WorldMusicProfile {
        val idx = (theme.worldNumber - 1).coerceAtLeast(0)
        val semitones = doubleArrayOf(
            0.0, 2.0, 3.0, 5.0, -2.0, 7.0, 1.0, -3.0,
            4.0, -5.0, 6.0, -1.0, 0.0, 2.0, -4.0, 5.0,
            -2.0, 4.0, 3.0, -1.0, 7.0, -3.0, 1.0, 6.0
        )
        val semi = semitones[idx % semitones.size]
        val tempoFactor = 0.90 + ((idx * 5) % 7) * 0.030
        val brightness = 0.25 + ((idx * 5) % 8) * 0.08
        val winterOrPastoral = theme == GameTheme.CHRISTMAS ||
            theme == GameTheme.GREEN_DAYLIGHT ||
            theme.sceneryKit == com.example.game.model.SceneryKit.SNOW_ALPINE ||
            theme.sceneryKit == com.example.game.model.SceneryKit.VILLAGE_LIFE
        return WorldMusicProfile(
            semitoneShift = semi,
            chordRotation = idx % 4,
            advBarSec = (5.2 / tempoFactor).coerceIn(4.4, 6.0),
            relBarSec = (8.6 / (0.94 + (idx % 4) * 0.03)).coerceIn(7.8, 9.8),
            relStepSec = (2.15 + (idx % 4) * 0.20).coerceIn(2.0, 2.8),
            brightness = brightness,
            lfoRate = (idx % 6) * 0.03,
            patternSeed = idx % 5,
            isWinterOrPastoral = winterOrPastoral
        )
    }

    private fun forestChordRoots(profile: WorldMusicProfile, isMinor: Boolean): DoubleArray {
        val base = if (isMinor) {
            doubleArrayOf(65.41, 51.91, 58.27, 49.00) // Cinematic Cm - Ab - Bb - Gm forest progression
        } else {
            doubleArrayOf(73.42, 55.00, 61.74, 49.00) // Warm pastoral D - A - Bm - G progression
        }
        val scale = Math.pow(2.0, profile.semitoneShift / 12.0)
        return DoubleArray(base.size) { i ->
            base[(i + profile.chordRotation) % base.size] * scale
        }
    }

    private fun relaxChordRoots(profile: WorldMusicProfile): DoubleArray {
        val base = doubleArrayOf(87.31, 73.42, 65.41, 82.41)
        val relaxSemi = kotlin.math.round(profile.semitoneShift * 0.5)
        val scale = Math.pow(2.0, relaxSemi / 12.0)
        return DoubleArray(base.size) { i ->
            base[(i + profile.chordRotation) % base.size] * scale
        }
    }

    private fun dorianScale(base: Double): DoubleArray = doubleArrayOf(
        base, base * 1.1225, base * 1.1892, base * 1.3348, base * 1.4983, base * 1.6818, base * 1.7818, base * 2.0
    )

    private fun pastoralScale(base: Double): DoubleArray = doubleArrayOf(
        base, base * 1.1225, base * 1.2599, base * 1.4983, base * 1.6818, base * 2.0
    )

    private fun peacefulPentatonic(base: Double): DoubleArray = doubleArrayOf(
        base, base * 1.1225, base * 1.2599, base * 1.4983, base * 1.6818, base * 2.0
    )

    // Slow, lyrical 16-step horn/woodwind motifs with intentional rests (-1)
    private fun melodyMotifForWorld(theme: GameTheme, seed: Int): IntArray = when {
        theme == GameTheme.DARK_SPOOKY -> intArrayOf(0, 2, 4, -1, 3, 2, 0, -1, 4, 6, 4, 3, 2, 0, -1, -1)
        theme == GameTheme.CHRISTMAS -> intArrayOf(4, 3, 2, 4, -1, 5, 4, 2, -1, 0, 2, 3, 2, -1, -1, -1)
        theme == GameTheme.GREEN_DAYLIGHT -> intArrayOf(0, 1, 2, 4, 3, -1, 2, 1, 0, -1, 3, 4, 5, 4, 2, -1)
        else -> when (seed) {
            0 -> intArrayOf(0, 2, 3, 4, -1, 2, 1, 0, -1, 3, 4, 5, 4, -1, 2, -1)
            1 -> intArrayOf(4, -1, 3, 2, 0, -1, 1, 2, 4, 5, 4, -1, 3, 2, -1, -1)
            2 -> intArrayOf(2, 3, 4, -1, 5, 4, 2, -1, 0, 2, 3, -1, 2, 0, -1, -1)
            3 -> intArrayOf(0, 4, 3, 2, -1, 1, 2, 3, -1, 4, 5, 3, 2, -1, 0, -1)
            else -> intArrayOf(3, 4, 5, -1, 4, 2, 0, -1, 2, 3, 4, 2, 1, -1, -1, -1)
        }
    }
}
