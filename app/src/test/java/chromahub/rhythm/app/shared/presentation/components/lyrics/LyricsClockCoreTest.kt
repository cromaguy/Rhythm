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
    fun realSeekMovesTheClockBackwards() {
        val core = LyricsClockCore(10_000L)
        core.onFrame(10_000L, frameMs(0), playing = true)
        core.onFrame(10_000L, frameMs(200), playing = true)

        val afterSeek = core.onFrame(2_000L, frameMs(216), playing = true)

        assertTrue("seek did not land: $afterSeek", abs(afterSeek - 2_000L) <= 60L)
    }

    @Test
    fun stalledPlayerDoesNotRunTheLyricsAhead() {
        val core = LyricsClockCore(5_000L)
        core.onFrame(5_000L, frameMs(0), playing = true)

        var value = 5_000L
        var realMs = 0L
        while (realMs < 1_000L) {
            realMs += 16L
            value = core.onFrame(5_000L, frameMs(realMs), playing = true)
        }

        assertTrue("clock ran ahead of a stalled player: $value", value <= 5_250L)
    }

    @Test
    fun pauseFreezesTheClockOnThePlayerPosition() {
        val core = LyricsClockCore(3_000L)
        core.onFrame(3_000L, frameMs(0), playing = true)
        core.onFrame(3_000L, frameMs(400), playing = true)

        val paused = core.onFrame(3_200L, frameMs(416), playing = false)

        assertEquals(3_200L, paused)
    }
}
