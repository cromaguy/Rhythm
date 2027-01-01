/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.player

/**
 * Pure gating and sleep-interval rules for [TransitionController] so crossfade scheduling,
 * standby deck preparation, and polling only run while audio is actively playing.
 */
internal object TransitionSchedulingPolicy {
    const val PRE_BUFFER_LEAD_MS = 15_000L
    private const val MIN_COARSE_SLEEP_MS = 250L
    private const val MAX_COARSE_SLEEP_MS = 3_000L
    private const val MIN_SPEED = 0.25f
    const val MAX_PREBUFFER_FULL_QUEUE_SIZE = 50

    fun shouldPrebufferFullQueue(queueSize: Int): Boolean {
        return queueSize in 1..MAX_PREBUFFER_FULL_QUEUE_SIZE
    }

    fun shouldSchedule(
        isPlaying: Boolean,
        crossfadeEnabled: Boolean,
        isBitPerfect: Boolean = false,
        isOffloadEnforced: Boolean = false
    ): Boolean {
        return crossfadeEnabled && isPlaying && !isBitPerfect && !isOffloadEnforced
    }

    /**
     * Returns true when a position-wait loop should keep advancing toward [targetPositionMs].
     */
    fun shouldKeepPolling(
        isPlaying: Boolean,
        currentPositionMs: Long,
        targetPositionMs: Long
    ): Boolean {
        return isPlaying && currentPositionMs < targetPositionMs
    }

    /**
     * Computes when secondary deck (`playerB`) pre-buffering may start ahead of [transitionPointMs].
     */
    fun computePreBufferPointMs(
        transitionPointMs: Long,
        preBufferLeadMs: Long = PRE_BUFFER_LEAD_MS
    ): Long {
        return (transitionPointMs - preBufferLeadMs).coerceAtLeast(0L)
    }

    /**
     * Computes the sleep duration for either the coarse pre-buffer wait stage or the fine
     * transition-firing window, scaled cleanly by playback speed.
     */
    fun computeSleepMs(
        remainingToTargetMs: Long,
        speed: Float,
        inPreBufferWindow: Boolean
    ): Long {
        val safeRemaining = remainingToTargetMs.coerceAtLeast(0L)
        val wallMs = toWallClockMs(safeRemaining, speed)
        if (!inPreBufferWindow) {
            return wallMs.coerceIn(MIN_COARSE_SLEEP_MS, MAX_COARSE_SLEEP_MS)
        }
        return when {
            wallMs > 5_000L -> 1_000L
            wallMs > 2_000L -> 250L
            wallMs > 500L -> 50L
            else -> 20L
        }
    }

    fun toWallClockMs(mediaMs: Long, speed: Float): Long {
        val safeSpeed = speed.coerceAtLeast(MIN_SPEED)
        return (mediaMs.coerceAtLeast(0L) / safeSpeed).toLong()
    }

    fun computeFadeWallDurationMs(
        configuredMediaMs: Long,
        outgoingRemainingMediaMs: Long,
        incomingDurationMediaMs: Long,
        speed: Float,
        isManualSkip: Boolean
    ): Long {
        val safeSpeed = speed.coerceAtLeast(MIN_SPEED)
        fun mediaToWall(mediaMs: Long): Long =
            (mediaMs.coerceAtLeast(500L) / safeSpeed).toLong().coerceAtLeast(500L)

        var fadeMs = mediaToWall(configuredMediaMs)
        if (!isManualSkip) {
            fadeMs = fadeMs.coerceAtMost(mediaToWall(outgoingRemainingMediaMs))
        }
        if (incomingDurationMediaMs > 0L) {
            fadeMs = fadeMs.coerceAtMost(mediaToWall(incomingDurationMediaMs))
        }
        return fadeMs
    }
}
