/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.player

/**
 * Shared rules for configurable quick-seek intervals (`5s / 10s / 15s / 30s`), progress fraction
 * math, and Material Symbols icon resolution across Expressive and Material players.
 */
object SeekIntervalPolicy {
    val VALID_INTERVALS_SECONDS: List<Int> = listOf(5, 10, 15, 30)
    const val DEFAULT_INTERVAL_SECONDS: Int = 10

    fun sanitizeIntervalSeconds(seconds: Int): Int {
        if (seconds in VALID_INTERVALS_SECONDS) return seconds
        return VALID_INTERVALS_SECONDS.minByOrNull { kotlin.math.abs(it - seconds) }
            ?: DEFAULT_INTERVAL_SECONDS
    }

    fun computeSeekBackFraction(
        currentFraction: Float,
        totalDurationMs: Long,
        intervalSeconds: Int
    ): Float {
        if (totalDurationMs <= 0L) return currentFraction.coerceIn(0f, 1f)
        val deltaMs = sanitizeIntervalSeconds(intervalSeconds) * 1000L
        val currentMs = (currentFraction.coerceIn(0f, 1f) * totalDurationMs).toLong()
        return ((currentMs - deltaMs).coerceAtLeast(0L)).toFloat() / totalDurationMs.toFloat()
    }

    fun computeSeekForwardFraction(
        currentFraction: Float,
        totalDurationMs: Long,
        intervalSeconds: Int
    ): Float {
        if (totalDurationMs <= 0L) return currentFraction.coerceIn(0f, 1f)
        val deltaMs = sanitizeIntervalSeconds(intervalSeconds) * 1000L
        val currentMs = (currentFraction.coerceIn(0f, 1f) * totalDurationMs).toLong()
        return ((currentMs + deltaMs).coerceAtMost(totalDurationMs)).toFloat() / totalDurationMs.toFloat()
    }

    fun replaySymbolName(intervalSeconds: Int): String = when (sanitizeIntervalSeconds(intervalSeconds)) {
        5 -> "replay_5"
        30 -> "replay_30"
        15 -> "fast_rewind"
        else -> "replay_10"
    }

    fun forwardSymbolName(intervalSeconds: Int): String = when (sanitizeIntervalSeconds(intervalSeconds)) {
        5 -> "forward_5"
        30 -> "forward_30"
        15 -> "fast_forward"
        else -> "forward_10"
    }
}
