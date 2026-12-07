/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceIdlePolicyTest {

    @Test
    fun shouldRunPlaybackMonitor_onlyActiveWhilePlaying() {
        assertTrue(ServiceIdlePolicy.shouldRunPlaybackMonitor(isPlaying = true))
        assertFalse(ServiceIdlePolicy.shouldRunPlaybackMonitor(isPlaying = false))
    }

    @Test
    fun shouldEvaluateRhythmGuard_skipsWhenPausedOrDisabled() {
        assertTrue(
            ServiceIdlePolicy.shouldEvaluateRhythmGuard(
                isPlaying = true,
                rhythmGuardMode = "AUTO",
                offMode = "OFF"
            )
        )
        assertFalse(
            ServiceIdlePolicy.shouldEvaluateRhythmGuard(
                isPlaying = false,
                rhythmGuardMode = "AUTO",
                offMode = "OFF"
            )
        )
        assertFalse(
            ServiceIdlePolicy.shouldEvaluateRhythmGuard(
                isPlaying = true,
                rhythmGuardMode = "OFF",
                offMode = "OFF"
            )
        )
    }

    @Test
    fun idleShutdownRules_protectForegroundAndActivePlayback() {
        assertTrue(ServiceIdlePolicy.shouldScheduleIdleShutdown(isPlaying = false, playWhenReady = false))
        assertFalse(ServiceIdlePolicy.shouldScheduleIdleShutdown(isPlaying = true, playWhenReady = true))
        assertFalse(ServiceIdlePolicy.shouldScheduleIdleShutdown(isPlaying = false, playWhenReady = true))

        assertTrue(
            ServiceIdlePolicy.shouldExecuteIdleShutdown(
                isPlaying = false,
                playWhenReady = false,
                isUiInForeground = false
            )
        )
        assertFalse(
            ServiceIdlePolicy.shouldExecuteIdleShutdown(
                isPlaying = false,
                playWhenReady = false,
                isUiInForeground = true
            )
        )
        assertFalse(
            ServiceIdlePolicy.shouldExecuteIdleShutdown(
                isPlaying = true,
                playWhenReady = true,
                isUiInForeground = false
            )
        )
    }

    @Test
    fun shouldKeepServiceSticky_onlyWhenStartedWithActiveIntent() {
        assertTrue(
            ServiceIdlePolicy.shouldKeepServiceSticky(
                hasIntent = true,
                isPlaying = true,
                playWhenReady = true
            )
        )
        assertTrue(
            ServiceIdlePolicy.shouldKeepServiceSticky(
                hasIntent = true,
                isPlaying = false,
                playWhenReady = true
            )
        )
        assertFalse(
            ServiceIdlePolicy.shouldKeepServiceSticky(
                hasIntent = true,
                isPlaying = false,
                playWhenReady = false
            )
        )
        assertFalse(
            ServiceIdlePolicy.shouldKeepServiceSticky(
                hasIntent = false,
                isPlaying = false,
                playWhenReady = false
            )
        )
    }
}
