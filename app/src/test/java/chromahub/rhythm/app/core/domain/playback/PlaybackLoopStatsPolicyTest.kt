/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playback

import androidx.media3.common.Player
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackLoopStatsPolicyTest {

    @Test
    fun shouldRecordAutoLoopDiscontinuity_countsRepeatRestartAfterMeaningfulPlay() {
        assertTrue(
            PlaybackLoopStatsPolicy.shouldRecordAutoLoopDiscontinuity(
                reason = Player.DISCONTINUITY_REASON_AUTO_TRANSITION,
                oldMediaItemIndex = 2,
                newMediaItemIndex = 2,
                oldMediaId = "song_1",
                newMediaId = "song_1",
                newPositionMs = 0L,
                elapsedPlayTimeMs = 180_000L
            )
        )
    }

    @Test
    fun shouldRecordAutoLoopDiscontinuity_ignoresManualSeekOrShortPlayOrDifferentTrack() {
        assertFalse(
            PlaybackLoopStatsPolicy.shouldRecordAutoLoopDiscontinuity(
                reason = Player.DISCONTINUITY_REASON_SEEK,
                oldMediaItemIndex = 2,
                newMediaItemIndex = 2,
                oldMediaId = "song_1",
                newMediaId = "song_1",
                newPositionMs = 0L,
                elapsedPlayTimeMs = 180_000L
            )
        )
        assertFalse(
            PlaybackLoopStatsPolicy.shouldRecordAutoLoopDiscontinuity(
                reason = Player.DISCONTINUITY_REASON_AUTO_TRANSITION,
                oldMediaItemIndex = 2,
                newMediaItemIndex = 3,
                oldMediaId = "song_1",
                newMediaId = "song_1",
                newPositionMs = 0L,
                elapsedPlayTimeMs = 180_000L
            )
        )
        assertFalse(
            PlaybackLoopStatsPolicy.shouldRecordAutoLoopDiscontinuity(
                reason = Player.DISCONTINUITY_REASON_AUTO_TRANSITION,
                oldMediaItemIndex = 2,
                newMediaItemIndex = 2,
                oldMediaId = "song_1",
                newMediaId = "song_1",
                newPositionMs = 0L,
                elapsedPlayTimeMs = 1_500L
            )
        )
    }

    @Test
    fun shouldRecordPlaylistChangeAsLoopSwap_allowsRepeatOneAndSingleTrackRepeatAllCrossfade() {
        assertTrue(
            PlaybackLoopStatsPolicy.shouldRecordPlaylistChangeAsLoopSwap(
                repeatMode = Player.REPEAT_MODE_ONE,
                queueSize = 10,
                currentMediaId = "song_1",
                newMediaId = "song_1",
                newPositionMs = 500L,
                elapsedPlayTimeMs = 180_000L
            )
        )
        assertTrue(
            PlaybackLoopStatsPolicy.shouldRecordPlaylistChangeAsLoopSwap(
                repeatMode = Player.REPEAT_MODE_ALL,
                queueSize = 1,
                currentMediaId = "song_1",
                newMediaId = "song_1",
                newPositionMs = 0L,
                elapsedPlayTimeMs = 45_000L
            )
        )
    }

    @Test
    fun shouldRecordPlaylistChangeAsLoopSwap_ignoresQueueRebuildWithoutRepeatLoop() {
        assertFalse(
            PlaybackLoopStatsPolicy.shouldRecordPlaylistChangeAsLoopSwap(
                repeatMode = Player.REPEAT_MODE_ALL,
                queueSize = 5,
                currentMediaId = "song_1",
                newMediaId = "song_1",
                newPositionMs = 0L,
                elapsedPlayTimeMs = 45_000L
            )
        )
        assertFalse(
            PlaybackLoopStatsPolicy.shouldRecordPlaylistChangeAsLoopSwap(
                repeatMode = Player.REPEAT_MODE_OFF,
                queueSize = 1,
                currentMediaId = "song_1",
                newMediaId = "song_1",
                newPositionMs = 0L,
                elapsedPlayTimeMs = 45_000L
            )
        )
        assertFalse(
            PlaybackLoopStatsPolicy.shouldRecordPlaylistChangeAsLoopSwap(
                repeatMode = Player.REPEAT_MODE_ONE,
                queueSize = 10,
                currentMediaId = "song_1",
                newMediaId = "song_1",
                newPositionMs = 30_000L,
                elapsedPlayTimeMs = 45_000L
            )
        )
    }
}
