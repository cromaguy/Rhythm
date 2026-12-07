/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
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
}
