/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsClockCoreTest {

    private fun frameMs(ms: Long): Long = ms * 1_000_000L

    @Test
    fun clockTracksWallTimeAcrossIrregularSamples() {
        val core = LyricsClockCore(1_000L)
        core.onFrame(targetMs = 1_000L, frameNs = frameMs(0), playing = true)

        var realMs = 0L
        var lastValue = 0L
        while (realMs < 2_000L) {
            realMs += 16L
            val sample = 1_000L + realMs + if (realMs % 100L == 0L) 40L else 0L
            lastValue = core.onFrame(targetMs = sample, frameNs = frameMs(realMs), playing = true)
        }

        assertTrue("clock drifted: $lastValue", abs(lastValue - 3_000L) <= 80L)
    }

    @Test
    fun lateSampleNeverRewindsTheClock() {
        val core = LyricsClockCore(1_000L)
        core.onFrame(1_000L, frameMs(0), playing = true)
        val advanced = core.onFrame(1_000L, frameMs(500), playing = true)
        val afterLateSample = core.onFrame(1_480L, frameMs(516), playing = true)

        assertTrue(afterLateSample >= advanced)
    }

    @Test
    fun singleStaleBackwardSampleDoesNotRewind() {
        val core = LyricsClockCore(0L)
        core.onFrame(0L, frameMs(0), playing = true)

        var value = 0L
        var realMs = 0L
        while (realMs < 2_000L) {
            realMs += 16L
            value = core.onFrame(realMs, frameMs(realMs), playing = true)
        }
        val beforeStaleSample = value

        value = core.onFrame(realMs - 600L, frameMs(realMs + 16L), playing = true)
        assertTrue("clock rewound to a stale sample: $value", value >= beforeStaleSample)
        realMs += 16L
        value = core.onFrame(realMs, frameMs(realMs), playing = true)
        assertTrue("clock stayed behind a stale sample: $value", value >= beforeStaleSample)
    }

    @Test
    fun sustainedBackwardPositionIsTreatedAsASeek() {
        val core = LyricsClockCore(10_000L)
        core.onFrame(10_000L, frameMs(0), playing = true)
        core.onFrame(10_000L, frameMs(200), playing = true)

        var value = 0L
        for (step in 1..40) {
            value = core.onFrame(2_000L + step * 16L, frameMs(200L + step * 16L), playing = true)
        }

        assertTrue("seek did not land: $value", abs(value - 2_640L) <= 100L)
    }

    @Test
    fun staleSampleDoesNotFreezeThenSnap() {
        val core = LyricsClockCore(0L)
        core.onFrame(0L, frameMs(0), playing = true)

        var value = 0L
        var realMs = 0L
        while (realMs < 1_000L) {
            realMs += 16L
            value = core.onFrame(0L, frameMs(realMs), playing = true)
        }

        assertTrue("clock stalled on a stale sample: $value", value >= 900L)

        val caughtUp = core.onFrame(1_016L, frameMs(1_016L), playing = true)
        assertTrue("clock snapped on catch-up: $caughtUp", abs(caughtUp - 1_016L) <= 100L)
    }

    @Test
    fun coarseSamplesCatchUpWithoutSnapping() {
        val core = LyricsClockCore(0L)
        core.onFrame(0L, frameMs(0), playing = true)

        var value = 0L
        var sample = 0L
        var realMs = 0L
        while (realMs < 2_000L) {
            realMs += 16L
            if (realMs % 500L == 0L) sample = realMs + 20L
            value = core.onFrame(sample, frameMs(realMs), playing = true)
        }

        assertTrue("clock drifted from bursty samples: $value", abs(value - 2_004L) <= 100L)
    }

    @Test
    fun stalledPlayerDoesNotRunTheLyricsAhead() {
        val core = LyricsClockCore(5_000L)
        core.onFrame(5_000L, frameMs(0), playing = true)

        var value = 5_000L
        var realMs = 0L
        while (realMs < 4_000L) {
            realMs += 16L
            value = core.onFrame(5_000L, frameMs(realMs), playing = true)
        }

        assertTrue("clock ran away from a stalled player: $value", value in 7_000L..7_100L)
    }

    @Test
    fun pauseDoesNotRewindToACoarseSample() {
        val core = LyricsClockCore(3_000L)
        core.onFrame(3_000L, frameMs(0), playing = true)
        val beforePause = core.onFrame(3_000L, frameMs(400), playing = true)

        val paused = core.onFrame(3_200L, frameMs(416), playing = false)

        assertTrue("pause rewound $beforePause -> $paused", paused >= beforePause)
    }

    @Test
    fun pausedSeekBackwardsIsAppliedAfterConfirmation() {
        val core = LyricsClockCore(10_000L)
        core.onFrame(10_000L, frameMs(0), playing = true)
        core.onFrame(10_000L, frameMs(400), playing = true)

        var value = core.onFrame(9_900L, frameMs(416), playing = false)
        assertTrue("pause snapshot rewound: $value", value > 9_900L)

        var now = 416L
        value = core.onFrame(2_000L, frameMs(432), playing = false)
        assertTrue("first paused seek sample must not rewind: $value", value > 2_000L)

        now = 432L
        repeat(5) {
            now += 100L
            value = core.onFrame(2_000L, frameMs(now), playing = false)
        }

        assertEquals(2_000L, value)
    }

    @Test
    fun sawtoothSnapshotsNeverRewindWhilePlaying() {
        val core = LyricsClockCore(0L)
        core.onFrame(0L, frameMs(0), playing = true)

        var value = 0L
        var realMs = 0L
        while (realMs < 2_000L) {
            realMs += 16L
            value = core.onFrame(realMs, frameMs(realMs), playing = true)
        }

        var floor = value
        repeat(4) {
            var stale = realMs - 650L
            repeat(20) {
                realMs += 16L
                stale += 16L
                value = core.onFrame(stale, frameMs(realMs), playing = true)
                assertTrue("stale snapshot rewound: $value", value >= floor)
            }
            realMs += 16L
            value = core.onFrame(realMs, frameMs(realMs), playing = true)
            floor = value
        }

        assertTrue("clock fell behind after sawtooth: $value", abs(value - realMs) <= 200L)
    }

    @Test
    fun moderateBackwardOffsetHoldsAndNeverJumpsBack() {
        val core = LyricsClockCore(30_000L)
        core.onFrame(30_000L, frameMs(0), playing = true)
        core.onFrame(30_000L, frameMs(200), playing = true)

        var value = 0L
        var now = 200L
        var previous = 30_200L
        repeat(100) { // ~1.6 s
            now += 16L
            value = core.onFrame(28_800L + (now - 200L), frameMs(now), playing = true)
            assertTrue("clock stepped back: $value", value >= previous)
            previous = value
        }

        assertTrue("clock never caught up with the player: $value", value >= 30_300L)
    }
}
