/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playback

import androidx.media3.common.C
import androidx.media3.common.Player

internal object PlaybackLoopStatsPolicy {
    const val MIN_MEANINGFUL_PLAY_MS = 3_000L
    const val AUTO_LOOP_RESTART_MAX_POSITION_MS = 2_500L
    const val CROSSFADE_LOOP_SWAP_MAX_POSITION_MS = 5_000L

    fun shouldRecordAutoLoopDiscontinuity(
        reason: Int,
        oldMediaItemIndex: Int,
        newMediaItemIndex: Int,
        oldMediaId: String?,
        newMediaId: String?,
        newPositionMs: Long,
        elapsedPlayTimeMs: Long
    ): Boolean {
        if (reason != Player.DISCONTINUITY_REASON_AUTO_TRANSITION) return false
        if (oldMediaItemIndex == C.INDEX_UNSET || newMediaItemIndex == C.INDEX_UNSET) return false
        if (oldMediaItemIndex != newMediaItemIndex) return false
        if (oldMediaId.isNullOrBlank() || oldMediaId != newMediaId) return false
        if (newPositionMs < 0L || newPositionMs > AUTO_LOOP_RESTART_MAX_POSITION_MS) return false
        return elapsedPlayTimeMs >= MIN_MEANINGFUL_PLAY_MS
    }

    fun shouldRecordPlaylistChangeAsLoopSwap(
        repeatMode: Int,
        queueSize: Int,
        currentMediaId: String?,
        newMediaId: String?,
        newPositionMs: Long,
        elapsedPlayTimeMs: Long
    ): Boolean {
        if (currentMediaId.isNullOrBlank() || currentMediaId != newMediaId) return false
        val isSingleTrackRepeatLoop = repeatMode == Player.REPEAT_MODE_ONE ||
            (repeatMode == Player.REPEAT_MODE_ALL && queueSize in 1..1)
        if (!isSingleTrackRepeatLoop) return false
        if (newPositionMs !in 0L until CROSSFADE_LOOP_SWAP_MAX_POSITION_MS) return false
        return elapsedPlayTimeMs >= MIN_MEANINGFUL_PLAY_MS
    }
}
