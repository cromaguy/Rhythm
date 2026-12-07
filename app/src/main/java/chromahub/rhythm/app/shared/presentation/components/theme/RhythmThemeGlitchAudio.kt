/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.theme

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import chromahub.rhythm.app.R

/**
 * Lightweight MediaPlayer-backed SFX player that alternates between [R.raw.glitch_1] and
 * [R.raw.glitch_2] on each glitch burst using [AudioAttributes.USAGE_MEDIA] so SFX mix directly
 * with the active music volume/output route without requesting audio focus or interrupting playback.
 */
object RhythmThemeGlitchAudio {
    private const val TAG = "RhythmThemeGlitchAudio"
    private const val SFX_VOLUME = 1.0f

    private val soundResources = intArrayOf(
        R.raw.glitch_1,
        R.raw.glitch_2
    )

    private val audioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }

    private val lock = Any()
    private var activePlayer: MediaPlayer? = null
    private var nextTurnIndex = 0

    fun preload(@Suppress("UNUSED_PARAMETER") context: Context) = Unit

    fun playNextTurn(context: Context) {
        val appContext = context.applicationContext
        val rawResId: Int
        val previousPlayer: MediaPlayer?

        synchronized(lock) {
            rawResId = soundResources[nextTurnIndex]
            nextTurnIndex = (nextTurnIndex + 1) % soundResources.size
            previousPlayer = activePlayer
            activePlayer = null
        }

        releaseQuietly(previousPlayer)

        val player = MediaPlayer()
        runCatching {
            val afd = appContext.resources.openRawResourceFd(rawResId)
                ?: error("Missing raw resource $rawResId")
            afd.use {
                player.setAudioAttributes(audioAttributes)
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            player.setOnPreparedListener { prepared ->
                val isStillCurrent = synchronized(lock) { activePlayer === prepared }
                if (isStillCurrent) {
                    runCatching {
                        prepared.setVolume(SFX_VOLUME, SFX_VOLUME)
                        prepared.start()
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

    private fun releaseQuietly(player: MediaPlayer?) {
        if (player == null) return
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
