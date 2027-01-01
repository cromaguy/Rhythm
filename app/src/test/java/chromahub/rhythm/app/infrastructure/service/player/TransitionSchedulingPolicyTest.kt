/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransitionSchedulingPolicyTest {

    @Test
    fun shouldSchedule_requiresBothCrossfadeEnabledAndActivePlayback() {
        assertTrue(TransitionSchedulingPolicy.shouldSchedule(isPlaying = true, crossfadeEnabled = true))
        assertFalse(TransitionSchedulingPolicy.shouldSchedule(isPlaying = false, crossfadeEnabled = true))
        assertFalse(TransitionSchedulingPolicy.shouldSchedule(isPlaying = true, crossfadeEnabled = false))
        assertFalse(TransitionSchedulingPolicy.shouldSchedule(isPlaying = false, crossfadeEnabled = false))
    }

    @Test
    fun shouldSchedule_rejectsBitPerfectAndEnforcedOffload() {
        assertFalse(
            TransitionSchedulingPolicy.shouldSchedule(
                isPlaying = true,
                crossfadeEnabled = true,
                isBitPerfect = true
            )
        )
        assertFalse(
            TransitionSchedulingPolicy.shouldSchedule(
                isPlaying = true,
                crossfadeEnabled = true,
                isOffloadEnforced = true
            )
        )
        assertTrue(
            TransitionSchedulingPolicy.shouldSchedule(
                isPlaying = true,
                crossfadeEnabled = true,
                isBitPerfect = false,
                isOffloadEnforced = false
            )
        )
    }

    @Test
    fun shouldKeepPolling_exitsImmediatelyWhenPausedEvenBeforeTransitionPoint() {
        assertTrue(
            TransitionSchedulingPolicy.shouldKeepPolling(
                isPlaying = true,
                currentPositionMs = 10_000L,
                targetPositionMs = 15_000L
            )
        )
        assertFalse(
            TransitionSchedulingPolicy.shouldKeepPolling(
                isPlaying = false,
                currentPositionMs = 14_750L,
                targetPositionMs = 15_000L
            )
        )
        assertFalse(
            TransitionSchedulingPolicy.shouldKeepPolling(
                isPlaying = true,
                currentPositionMs = 15_000L,
                targetPositionMs = 15_000L
            )
        )
    }

    @Test
    fun computePreBufferPointMs_clampsShortTracksAndOffsetsLongTracks() {
        assertEquals(0L, TransitionSchedulingPolicy.computePreBufferPointMs(transitionPointMs = 8_000L))
        assertEquals(
            185_000L,
            TransitionSchedulingPolicy.computePreBufferPointMs(transitionPointMs = 200_000L)
        )
    }

    @Test
    fun computeSleepMs_usesBoundedCoarseSleepsBeforePreBufferWindow() {
        assertEquals(
            3_000L,
            TransitionSchedulingPolicy.computeSleepMs(
                remainingToTargetMs = 120_000L,
                speed = 1.0f,
                inPreBufferWindow = false
            )
        )
        assertEquals(
            1_000L,
            TransitionSchedulingPolicy.computeSleepMs(
                remainingToTargetMs = 2_000L,
                speed = 2.0f,
                inPreBufferWindow = false
            )
        )
        assertEquals(
            250L,
            TransitionSchedulingPolicy.computeSleepMs(
                remainingToTargetMs = 100L,
                speed = 1.0f,
                inPreBufferWindow = false
            )
        )
    }

    @Test
    fun computeSleepMs_scalesDownInsidePreBufferWindow() {
        assertEquals(1_000L, TransitionSchedulingPolicy.computeSleepMs(8_000L, 1.0f, inPreBufferWindow = true))
        assertEquals(250L, TransitionSchedulingPolicy.computeSleepMs(3_000L, 1.0f, inPreBufferWindow = true))
        assertEquals(50L, TransitionSchedulingPolicy.computeSleepMs(1_000L, 1.0f, inPreBufferWindow = true))
        assertEquals(20L, TransitionSchedulingPolicy.computeSleepMs(300L, 1.0f, inPreBufferWindow = true))
    }

    @Test
    fun computeSleepMs_scalesPreBufferWindowByPlaybackSpeed() {
        assertEquals(1_000L, TransitionSchedulingPolicy.computeSleepMs(12_000L, 2.0f, inPreBufferWindow = true))
        assertEquals(1_000L, TransitionSchedulingPolicy.computeSleepMs(3_000L, 0.5f, inPreBufferWindow = true))
        assertEquals(50L, TransitionSchedulingPolicy.computeSleepMs(3_000L, 2.0f, inPreBufferWindow = true))
        assertEquals(20L, TransitionSchedulingPolicy.computeSleepMs(100L, 1.5f, inPreBufferWindow = true))
    }

    @Test
    fun computeFadeWallDurationMs_scalesSpeedAndClampsBothTracks() {
        assertEquals(
            6_000L,
            TransitionSchedulingPolicy.computeFadeWallDurationMs(
                configuredMediaMs = 6_000L,
                outgoingRemainingMediaMs = 60_000L,
                incomingDurationMediaMs = 60_000L,
                speed = 1.0f,
                isManualSkip = false
            )
        )
        assertEquals(
            3_000L,
            TransitionSchedulingPolicy.computeFadeWallDurationMs(
                configuredMediaMs = 6_000L,
                outgoingRemainingMediaMs = 60_000L,
                incomingDurationMediaMs = 60_000L,
                speed = 2.0f,
                isManualSkip = false
            )
        )
        assertEquals(
            2_000L,
            TransitionSchedulingPolicy.computeFadeWallDurationMs(
                configuredMediaMs = 6_000L,
                outgoingRemainingMediaMs = 60_000L,
                incomingDurationMediaMs = 2_000L,
                speed = 1.0f,
                isManualSkip = false
            )
        )
        assertEquals(
            1_500L,
            TransitionSchedulingPolicy.computeFadeWallDurationMs(
                configuredMediaMs = 6_000L,
                outgoingRemainingMediaMs = 1_500L,
                incomingDurationMediaMs = 60_000L,
                speed = 1.0f,
                isManualSkip = false
            )
        )
        assertEquals(
            2_000L,
            TransitionSchedulingPolicy.computeFadeWallDurationMs(
                configuredMediaMs = 2_000L,
                outgoingRemainingMediaMs = 500L,
                incomingDurationMediaMs = 60_000L,
                speed = 1.0f,
                isManualSkip = true
            )
        )
        assertEquals(
            500L,
            TransitionSchedulingPolicy.computeFadeWallDurationMs(
                configuredMediaMs = 2_000L,
                outgoingRemainingMediaMs = 60_000L,
                incomingDurationMediaMs = 100L,
                speed = 1.0f,
                isManualSkip = false
            )
        )
    }

    @Test
    fun toWallClockMs_convertsMediaTimelineTimeAtSpeed() {
        assertEquals(1_000L, TransitionSchedulingPolicy.toWallClockMs(1_000L, 1.0f))
        assertEquals(500L, TransitionSchedulingPolicy.toWallClockMs(1_000L, 2.0f))
        assertEquals(2_000L, TransitionSchedulingPolicy.toWallClockMs(1_000L, 0.5f))
        assertEquals(4_000L, TransitionSchedulingPolicy.toWallClockMs(1_000L, 0.1f))
        assertEquals(0L, TransitionSchedulingPolicy.toWallClockMs(-50L, 1.0f))
    }

    @Test
    fun shouldPrebufferFullQueue_skipsCloningForLargeQueues() {
        assertFalse(TransitionSchedulingPolicy.shouldPrebufferFullQueue(0))
        assertTrue(TransitionSchedulingPolicy.shouldPrebufferFullQueue(1))
        assertTrue(TransitionSchedulingPolicy.shouldPrebufferFullQueue(50))
        assertFalse(TransitionSchedulingPolicy.shouldPrebufferFullQueue(51))
        assertFalse(TransitionSchedulingPolicy.shouldPrebufferFullQueue(5_000))
    }

    @Test
    fun preloadWindowPolicy_boundsWindowRegardlessOfQueueSize() {
        assertEquals(IntRange.EMPTY, PreloadWindowPolicy.computeWindowRange(0, 0, 3))
        assertEquals(0..4, PreloadWindowPolicy.computeWindowRange(5_000, -1, 3))
        assertEquals(99..104, PreloadWindowPolicy.computeWindowRange(5_000, 100, 3))
        assertEquals(494..499, PreloadWindowPolicy.computeWindowRange(500, 495, 20))
    }

    @Test
    fun deckTargetBufferBytes_isBoundedPerDeck() {
        assertTrue(RhythmPlayerEngine.DECK_TARGET_BUFFER_BYTES in (2 * 1024 * 1024)..(8 * 1024 * 1024))
    }
}
