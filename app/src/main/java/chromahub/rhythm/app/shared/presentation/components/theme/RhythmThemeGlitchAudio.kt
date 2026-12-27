/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.theme

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import chromahub.rhythm.app.R

/**
 * Lightweight MediaPlayer-backed SFX player for Doom bursts, using [AudioAttributes.USAGE_MEDIA] so
 * SFX mix directly with the active music volume/output route without requesting audio focus.
 */
object RhythmThemeGlitchAudio {
    private const val TAG = "RhythmThemeGlitchAudio"
    private const val SFX_VOLUME = 1.0f

    private const val MAX_SFX_MS = 2_200L
    private const val FADE_OUT_MS = 250L
    private const val FADE_STEP_MS = 40L

    /** [durationMs] is the clip's audible length, excluding the trailing silence in the asset. */
    private data class GlitchClip(val resId: Int, val durationMs: Long)

    private val shortClips = listOf(
        GlitchClip(R.raw.glitch_7, 650L),
        GlitchClip(R.raw.glitch_8, 950L)
    )

    private val takeoverClips = listOf(
        GlitchClip(R.raw.glitch_1, 1_650L),
        GlitchClip(R.raw.glitch_2, 1_150L),
        GlitchClip(R.raw.glitch_3, 2_150L),
        GlitchClip(R.raw.glitch_4, 1_300L),
        GlitchClip(R.raw.glitch_5, 1_400L),
        GlitchClip(R.raw.glitch_6, 2_000L),
        GlitchClip(R.raw.glitch_9, 1_750L),
        GlitchClip(R.raw.glitch_10, 1_400L)
    )

    private val audioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activePlayer: MediaPlayer? = null
    private var nextTurnIndex = 0
    private var fadePlayer: MediaPlayer? = null
    private var fadeRunnable: Runnable? = null

    fun preload(@Suppress("UNUSED_PARAMETER") context: Context) = Unit

    /**
     * Starts the next sting and returns its audible length so callers can sync their animation.
     * With [soundEnabled] false nothing plays, but the length is still returned.
     */
    fun playNextTurn(context: Context, fullTakeover: Boolean, soundEnabled: Boolean): Long {
        val appContext = context.applicationContext
        val clip: GlitchClip
        val previousPlayer: MediaPlayer?

        synchronized(lock) {
            val pool = if (fullTakeover) takeoverClips else shortClips
            clip = pool[nextTurnIndex % pool.size]
            nextTurnIndex = (nextTurnIndex + 1) % pool.size
            previousPlayer = activePlayer
            activePlayer = null
        }

        releaseQuietly(previousPlayer)
        if (!soundEnabled) return minOf(clip.durationMs, MAX_SFX_MS)

        val player = MediaPlayer()
        runCatching {
            val afd = appContext.resources.openRawResourceFd(clip.resId)
                ?: error("Missing raw resource ${clip.resId}")
            afd.use {
                player.setAudioAttributes(audioAttributes)
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            player.setOnPreparedListener { prepared ->
                val isStillCurrent = synchronized(lock) { activePlayer === prepared }
                if (isStillCurrent) {
                    runCatching {
                        startCapped(prepared, clip.durationMs)
                    }.onFailure { err ->
                        Log.w(TAG, "Failed to start glitch SFX", err)
                        releaseIfCurrent(prepared)
                    }
                } else {
                    releaseQuietly(prepared)
                }
            }
            player.setOnCompletionListener { completed ->
                releaseIfCurrent(completed)
            }
            player.setOnErrorListener { errored, what, extra ->
                Log.w(TAG, "Glitch SFX MediaPlayer error what=$what extra=$extra")
                releaseIfCurrent(errored)
                true
            }
            synchronized(lock) {
                activePlayer = player
            }
            player.prepareAsync()
        }.onFailure { err ->
            Log.w(TAG, "Failed to play glitch SFX", err)
            releaseIfCurrent(player)
        }
        return minOf(clip.durationMs, MAX_SFX_MS)
    }

    fun release() {
        val current = synchronized(lock) {
            val prev = activePlayer
            activePlayer = null
            prev
        }
        releaseQuietly(current)
    }

    private fun releaseIfCurrent(player: MediaPlayer) {
        synchronized(lock) {
            if (activePlayer === player) {
                activePlayer = null
            }
        }
        releaseQuietly(player)
    }

    /** Starts [player], applying the cap and fade when [audibleMs] exceeds [MAX_SFX_MS]. */
    private fun startCapped(player: MediaPlayer, audibleMs: Long) {
        val playMs = minOf(audibleMs, MAX_SFX_MS)
        player.setVolume(SFX_VOLUME, SFX_VOLUME)
        player.start()
        if (playMs >= audibleMs) return

        val playedFrom = SystemClock.uptimeMillis()
        val fade = object : Runnable {
            override fun run() {
                val elapsed = SystemClock.uptimeMillis() - playedFrom
                if (elapsed >= playMs) {
                    releaseIfCurrent(player)
                    return
                }
                val remaining = playMs - elapsed
                val volume = (remaining.toFloat() / FADE_OUT_MS).coerceIn(0f, 1f) * SFX_VOLUME
                try {
                    player.setVolume(volume, volume)
                } catch (_: Throwable) {
                }
                mainHandler.postDelayed(this, FADE_STEP_MS)
            }
        }
        synchronized(lock) {
            fadePlayer = player
            fadeRunnable = fade
        }
        mainHandler.postDelayed(fade, (playMs - FADE_OUT_MS).coerceAtLeast(0L))
    }

    /** Cancels a pending fade only if it belongs to [player]. */
    private fun cancelFadeFor(player: MediaPlayer) {
        val pending: Runnable? = synchronized(lock) {
            if (fadePlayer === player) {
                fadePlayer = null
                fadeRunnable.also { fadeRunnable = null }
            } else {
                null
            }
        }
        if (pending != null) mainHandler.removeCallbacks(pending)
    }

    private fun releaseQuietly(player: MediaPlayer?) {
        if (player == null) return
        cancelFadeFor(player)
        try {
            if (player.isPlaying) {
                player.stop()
            }
        } catch (_: Throwable) {
        }
        try {
            player.release()
        } catch (_: Throwable) {
        }
    }
}
