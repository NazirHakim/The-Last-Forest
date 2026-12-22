package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.example.R
import com.example.game.model.AudioMode
import kotlin.math.cos
import kotlin.math.sin

/**
 * Local offline background music manager for the five bundled CC BY 4.0 soundtrack styles.
 *
 * Guarantees:
 * - Plays only one primary music track at a time (a temporary outgoing player exists strictly
 *   during the 1.5-second equal-power crossfade and is immediately stopped & released after).
 * - Never restarts music unnecessarily when switching between screens with the same style.
 * - Supports non-destructive preview playback inside Settings and restores the saved style on exit.
 * - Respects musicEnabled, live musicVolume slider changes, gameplay pause/resume, and Activity lifecycle.
 * - Handles end-of-track looping gracefully and releases all native MediaPlayer resources on shutdown.
 */
class BackgroundMusicPlayer(
    private val context: Context
) {
    companion object {
        const val CROSSFADE_DURATION_MS = 1500L
        private const val FADE_TICK_MS = 40L
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activePlayer: MediaPlayer? = null
    private var fadingOutPlayer: MediaPlayer? = null

    private var savedStyle: AudioMode = AudioMode.ADVENTURE_ENERGY
    private var currentStyle: AudioMode? = null
    private var previewStyle: AudioMode? = null

    private var musicEnabled: Boolean = true
    private var musicVolume: Float = 0.7f
    private var gameplayPaused: Boolean = false
    private var lifecyclePaused: Boolean = false
    private var isReleased: Boolean = false

    private var fadeStartMs: Long = 0L
    private var fadeDurationMs: Long = CROSSFADE_DURATION_MS
    private var isFading: Boolean = false

    private val fadeRunnable = object : Runnable {
        override fun run() {
            if (isReleased) return
            val elapsed = (SystemClock.uptimeMillis() - fadeStartMs).coerceAtLeast(0L)
            val t = (elapsed.toFloat() / fadeDurationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
            // Equal-power crossfade curves avoid volume dips or sudden jumps
            val fadeInGain = sin(t * (Math.PI * 0.5)).toFloat()
            val fadeOutGain = cos(t * (Math.PI * 0.5)).toFloat()

            val targetVol = effectiveVolume()
            safeSetVolume(activePlayer, targetVol * fadeInGain)
            safeSetVolume(fadingOutPlayer, targetVol * fadeOutGain)

            if (t >= 1f) {
                isFading = false
                releasePlayer(fadingOutPlayer)
                fadingOutPlayer = null
                safeSetVolume(activePlayer, targetVol)
                if (!shouldPlayNow()) {
                    safePause(activePlayer)
                }
            } else {
                mainHandler.postDelayed(this, FADE_TICK_MS)
            }
        }
    }

    val activeStyle: AudioMode
        get() = currentStyle ?: savedStyle

    val currentlyPreviewing: AudioMode?
        get() = previewStyle

    val isMusicEnabled: Boolean
        get() = musicEnabled

    val currentVolume: Float
        get() = musicVolume

    val isEffectivelyPaused: Boolean
        get() = lifecyclePaused || (gameplayPaused && previewStyle == null)

    fun rawResFor(mode: AudioMode): Int = when (mode) {
        AudioMode.ADVENTURE_ENERGY -> R.raw.music_adventure_energy
        AudioMode.CHILL -> R.raw.music_chill
        AudioMode.RELAXING_PIANO -> R.raw.music_relaxing_piano
        AudioMode.JAZZ -> R.raw.music_jazz
        AudioMode.GYM_MOTIVATION -> R.raw.music_gym_motivation
    }

    fun applySettings(
        style: AudioMode,
        enabled: Boolean,
        volume: Float
    ) {
        if (isReleased) return
        val styleChanged = savedStyle != style
        savedStyle = style
        musicEnabled = enabled
        musicVolume = volume.coerceIn(0f, 1f)

        if (previewStyle == null) {
            if (styleChanged || currentStyle != style) {
                transitionTo(style)
            } else {
                refreshPlaybackState()
            }
        } else {
            refreshPlaybackState()
        }
    }

    fun setMusicEnabled(enabled: Boolean) {
        if (isReleased) return
        musicEnabled = enabled
        refreshPlaybackState()
    }

    fun setMusicVolume(volume: Float) {
        if (isReleased) return
        musicVolume = volume.coerceIn(0f, 1f)
        if (!isFading) {
            safeSetVolume(activePlayer, effectiveVolume())
        }
        refreshPlaybackState()
    }

    /**
     * Permanently switches the active soundtrack style (with smooth 1.5s crossfade)
     * and cancels any temporary preview. No-op restart if the track is already playing.
     */
    fun selectStyle(style: AudioMode) {
        if (isReleased) return
        savedStyle = style
        previewStyle = null
        transitionTo(style)
    }

    /**
     * Temporarily previews [style] inside Settings without changing the saved preference.
     * Calling again with the currently previewing style pauses/stops the preview and restores [savedStyle].
     */
    fun togglePreview(style: AudioMode): AudioMode? {
        if (isReleased) return null
        return if (previewStyle == style) {
            stopPreview()
            null
        } else {
            previewStyle = style
            transitionTo(style, ignoreDisabled = true)
            style
        }
    }

    fun stopPreview() {
        if (isReleased) return
        if (previewStyle == null) return
        previewStyle = null
        if (shouldPlayNow()) {
            transitionTo(savedStyle)
        } else {
            cancelFade()
            releasePlayer(fadingOutPlayer)
            fadingOutPlayer = null
            safePause(activePlayer)
            if (currentStyle != savedStyle) {
                releasePlayer(activePlayer)
                activePlayer = null
                currentStyle = savedStyle
            }
        }
    }

    fun setGameplayPaused(paused: Boolean) {
        if (isReleased) return
        if (gameplayPaused == paused) return
        gameplayPaused = paused
        refreshPlaybackState()
    }

    fun setLifecyclePaused(paused: Boolean) {
        if (isReleased) return
        if (lifecyclePaused == paused) return
        lifecyclePaused = paused
        refreshPlaybackState()
    }

    fun onEnterMainMenu() {
        if (isReleased) return
        gameplayPaused = false
        if (previewStyle != null) {
            previewStyle = null
        }
        if (currentStyle != savedStyle) {
            transitionTo(savedStyle)
        } else {
            refreshPlaybackState()
        }
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        cancelFade()
        releasePlayer(activePlayer)
        activePlayer = null
        releasePlayer(fadingOutPlayer)
        fadingOutPlayer = null
        currentStyle = null
        previewStyle = null
    }

    private fun shouldPlayNow(ignoreDisabled: Boolean = false): Boolean {
        if (isReleased) return false
        if (lifecyclePaused) return false
        if (gameplayPaused && previewStyle == null) return false
        if (!ignoreDisabled && !musicEnabled && previewStyle == null) return false
        if (musicVolume <= 0.01f) return false
        return true
    }

    private fun effectiveVolume(): Float {
        return if (shouldPlayNow()) musicVolume.coerceIn(0f, 1f) else 0f
    }

    private fun refreshPlaybackState() {
        val player = activePlayer
        if (!shouldPlayNow()) {
            cancelFade()
            releasePlayer(fadingOutPlayer)
            fadingOutPlayer = null
            safePause(player)
            return
        }
        if (player == null) {
            transitionTo(previewStyle ?: savedStyle)
            return
        }
        if (!isFading) {
            safeSetVolume(player, effectiveVolume())
        }
        if (!safeIsPlaying(player)) {
            safeStart(player)
        }
    }

    private fun transitionTo(target: AudioMode, ignoreDisabled: Boolean = false) {
        if (isReleased) return
        if (currentStyle == target && activePlayer != null) {
            refreshPlaybackState()
            return
        }

        if (!shouldPlayNow(ignoreDisabled = ignoreDisabled)) {
            cancelFade()
            releasePlayer(fadingOutPlayer)
            fadingOutPlayer = null
            releasePlayer(activePlayer)
            activePlayer = null
            currentStyle = target
            return
        }

        cancelFade()
        // Ensure no lingering 3rd player exists
        releasePlayer(fadingOutPlayer)
        fadingOutPlayer = activePlayer
        activePlayer = null
        currentStyle = target

        val newPlayer = createPlayerFor(target)
        activePlayer = newPlayer

        if (newPlayer == null) {
            // Device/test fallback: still release outgoing gracefully without hanging
            releasePlayer(fadingOutPlayer)
            fadingOutPlayer = null
            return
        }

        val hasOutgoing = fadingOutPlayer != null && safeIsPlaying(fadingOutPlayer)
        if (!hasOutgoing) {
            releasePlayer(fadingOutPlayer)
            fadingOutPlayer = null
            // Gentle 1.0s fade-in when starting from silence
            safeSetVolume(newPlayer, 0f)
            safeStart(newPlayer)
            fadeDurationMs = 1000L
            fadeStartMs = SystemClock.uptimeMillis()
            isFading = true
            mainHandler.post(fadeRunnable)
        } else {
            // Full smooth 1.5s equal-power crossfade between previous & next track
            safeSetVolume(newPlayer, 0f)
            safeStart(newPlayer)
            fadeDurationMs = CROSSFADE_DURATION_MS
            fadeStartMs = SystemClock.uptimeMillis()
            isFading = true
            mainHandler.post(fadeRunnable)
        }
    }

    private fun createPlayerFor(mode: AudioMode): MediaPlayer? {
        var player: MediaPlayer? = null
        return try {
            val resId = rawResFor(mode)
            val afd = context.resources.openRawResourceFd(resId) ?: return null
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val mp = MediaPlayer()
            player = mp
            mp.setAudioAttributes(attrs)
            mp.isLooping = true
            mp.setOnCompletionListener { completed ->
                // Defensive safeguard on OEM decoders where isLooping may still emit completion
                if (!isReleased && completed === activePlayer && shouldPlayNow()) {
                    try {
                        completed.seekTo(0)
                        completed.setVolume(0f, 0f)
                        completed.start()
                        fadeDurationMs = 1000L
                        fadeStartMs = SystemClock.uptimeMillis()
                        isFading = true
                        mainHandler.removeCallbacks(fadeRunnable)
                        mainHandler.post(fadeRunnable)
                    } catch (_: Throwable) {
                    }
                }
            }
            mp.setOnErrorListener { errored, _, _ ->
                // Release the broken player cleanly so it never lingers in Error state
                if (errored === fadingOutPlayer) {
                    releasePlayer(errored)
                    fadingOutPlayer = null
                } else if (errored === activePlayer) {
                    cancelFade()
                    releasePlayer(errored)
                    activePlayer = null
                    currentStyle = null
                } else {
                    releasePlayer(errored)
                }
                true
            }
            afd.use { descriptor ->
                mp.setDataSource(
                    descriptor.fileDescriptor,
                    descriptor.startOffset,
                    descriptor.length
                )
                mp.prepare()
            }
            mp
        } catch (_: Throwable) {
            releasePlayer(player)
            null
        }
    }

    private fun cancelFade() {
        isFading = false
        mainHandler.removeCallbacks(fadeRunnable)
    }

    private fun safeStart(player: MediaPlayer?) {
        if (player == null) return
        try {
            if (!player.isPlaying) player.start()
        } catch (_: Throwable) {
        }
    }

    private fun safePause(player: MediaPlayer?) {
        if (player == null) return
        try {
            if (player.isPlaying) player.pause()
        } catch (_: Throwable) {
        }
    }

    private fun safeIsPlaying(player: MediaPlayer?): Boolean {
        if (player == null) return false
        return try {
            player.isPlaying
        } catch (_: Throwable) {
            false
        }
    }

    private fun safeSetVolume(player: MediaPlayer?, vol: Float) {
        if (player == null) return
        val clamped = vol.coerceIn(0f, 1f)
        try {
            player.setVolume(clamped, clamped)
        } catch (_: Throwable) {
        }
    }

    private fun releasePlayer(player: MediaPlayer?) {
        if (player == null) return
        try {
            player.setOnCompletionListener(null)
            player.setOnErrorListener(null)
            if (player.isPlaying) player.stop()
        } catch (_: Throwable) {
        }
        try {
            player.release()
        } catch (_: Throwable) {
        }
    }
}
