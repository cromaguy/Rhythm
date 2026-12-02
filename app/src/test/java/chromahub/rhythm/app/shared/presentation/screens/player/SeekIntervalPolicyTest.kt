/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.player

import org.junit.Assert.assertEquals
import org.junit.Test

class SeekIntervalPolicyTest {

    @Test
    fun sanitizeIntervalSeconds_acceptsValidAndClampsArbitraryToNearestOption() {
        assertEquals(5, SeekIntervalPolicy.sanitizeIntervalSeconds(5))
        assertEquals(10, SeekIntervalPolicy.sanitizeIntervalSeconds(10))
        assertEquals(15, SeekIntervalPolicy.sanitizeIntervalSeconds(15))
        assertEquals(30, SeekIntervalPolicy.sanitizeIntervalSeconds(30))
        assertEquals(5, SeekIntervalPolicy.sanitizeIntervalSeconds(2))
        assertEquals(15, SeekIntervalPolicy.sanitizeIntervalSeconds(14))
        assertEquals(30, SeekIntervalPolicy.sanitizeIntervalSeconds(45))
    }

    @Test
    fun computeSeekFractions_applyConfigurableDeltaAndClampBounds() {
        assertEquals(
            0.35f,
            SeekIntervalPolicy.computeSeekBackFraction(0.5f, 100_000L, 15),
            0.0001f
        )
        assertEquals(
            0.80f,
            SeekIntervalPolicy.computeSeekForwardFraction(0.5f, 100_000L, 30),
            0.0001f
        )
        assertEquals(
            0f,
            SeekIntervalPolicy.computeSeekBackFraction(0.05f, 60_000L, 30),
            0.0001f
        )
        assertEquals(
            1f,
            SeekIntervalPolicy.computeSeekForwardFraction(0.9f, 60_000L, 30),
            0.0001f
        )
        assertEquals(
            0.4f,
            SeekIntervalPolicy.computeSeekBackFraction(0.4f, 0L, 10),
            0.0001f
        )
    }

    @Test
    fun symbolNames_mapConfiguredIntervalsCleanly() {
        assertEquals("replay_5", SeekIntervalPolicy.replaySymbolName(5))
        assertEquals("forward_5", SeekIntervalPolicy.forwardSymbolName(5))
        assertEquals("replay_10", SeekIntervalPolicy.replaySymbolName(10))
        assertEquals("forward_10", SeekIntervalPolicy.forwardSymbolName(10))
        assertEquals("fast_rewind", SeekIntervalPolicy.replaySymbolName(15))
        assertEquals("fast_forward", SeekIntervalPolicy.forwardSymbolName(15))
        assertEquals("replay_30", SeekIntervalPolicy.replaySymbolName(30))
        assertEquals("forward_30", SeekIntervalPolicy.forwardSymbolName(30))
    }
}
