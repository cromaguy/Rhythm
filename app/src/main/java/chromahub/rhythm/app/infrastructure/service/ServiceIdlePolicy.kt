/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service

/**
 * Pure lifecycle and monitor-gating rules for [MediaPlaybackService] so background work,
 * sticky restarts, and idle service retention stop cleanly when playback is inactive.
 */
internal object ServiceIdlePolicy {
    const val IDLE_SHUTDOWN_DELAY_MS = 5 * 60_000L
    const val PLAYBACK_MONITOR_INTERVAL_MS = 10_000L

    fun shouldRunPlaybackMonitor(isPlaying: Boolean): Boolean = isPlaying

    fun shouldEvaluateRhythmGuard(
        isPlaying: Boolean,
        rhythmGuardMode: String,
        offMode: String
    ): Boolean = isPlaying && rhythmGuardMode != offMode

    fun shouldScheduleIdleShutdown(
        isPlaying: Boolean,
        playWhenReady: Boolean
    ): Boolean = !isPlaying && !playWhenReady

    fun shouldExecuteIdleShutdown(
        isPlaying: Boolean,
        playWhenReady: Boolean,
        isUiInForeground: Boolean
    ): Boolean = !isPlaying && !playWhenReady && !isUiInForeground

    fun shouldKeepServiceSticky(
        hasIntent: Boolean,
        isPlaying: Boolean,
        playWhenReady: Boolean
    ): Boolean = hasIntent && (isPlaying || playWhenReady)
}
