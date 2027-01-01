/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.performance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiteModePolicyTest {

    @Test
    fun resolveEffectiveState_whenDisabled_clearsAllOverrides() {
        val state = LiteModePolicy.resolveEffectiveState(
            enabled = false,
            mode = "auto",
            manualOverrides = LiteModePolicy.ManualOverrides(
                disableHaptics = true,
                enforceAudioOffload = true,
                disableMarquee = true,
                disableLosslessArtwork = true,
                disableAutoFetchArtwork = true,
                disableVisualEffects = true,
                limitBackgroundNetwork = true
            )
        )

        assertFalse(state.isActive)
        assertFalse(state.isAutoMode)
        assertFalse(state.disableHaptics)
        assertFalse(state.enforceAudioOffload)
        assertFalse(state.disableMarquee)
        assertFalse(state.disableLosslessArtwork)
        assertFalse(state.disableAutoFetchArtwork)
        assertFalse(state.disableVisualEffects)
        assertFalse(state.limitBackgroundNetwork)
        assertTrue(state.allowsHeavyVisuals)
        assertTrue(state.allowsBackgroundMediaNetwork)
        assertTrue(state.allowsDynamicThemeEffects)
    }

    @Test
    fun resolveEffectiveState_autoMode_enforcesEverySubsystemEvenIfManualTogglesAreFalse() {
        val state = LiteModePolicy.resolveEffectiveState(
            enabled = true,
            mode = "auto",
            manualOverrides = LiteModePolicy.ManualOverrides(
                disableHaptics = false,
                enforceAudioOffload = false,
                disableMarquee = false,
                disableLosslessArtwork = false,
                disableAutoFetchArtwork = false,
                disableVisualEffects = false,
                limitBackgroundNetwork = false
            )
        )

        assertTrue(state.isActive)
        assertTrue(state.isAutoMode)
        assertTrue(state.disableHaptics)
        assertTrue(state.enforceAudioOffload)
        assertTrue(state.disableMarquee)
        assertTrue(state.disableLosslessArtwork)
        assertTrue(state.disableAutoFetchArtwork)
        assertTrue(state.disableVisualEffects)
        assertTrue(state.limitBackgroundNetwork)
        assertFalse(state.allowsHeavyVisuals)
        assertFalse(state.allowsBackgroundMediaNetwork)
        assertFalse(state.allowsDynamicThemeEffects)
    }

    @Test
    fun resolveEffectiveState_manualMode_respectsSelectiveOverrides() {
        val state = LiteModePolicy.resolveEffectiveState(
            enabled = true,
            mode = "MANUAL",
            manualOverrides = LiteModePolicy.ManualOverrides(
                disableHaptics = false,
                enforceAudioOffload = true,
                disableMarquee = false,
                disableLosslessArtwork = false,
                disableAutoFetchArtwork = false,
                disableVisualEffects = true,
                limitBackgroundNetwork = false
            )
        )

        assertTrue(state.isActive)
        assertFalse(state.isAutoMode)
        assertFalse(state.disableHaptics)
        assertTrue(state.enforceAudioOffload)
        assertFalse(state.disableMarquee)
        assertFalse(state.disableLosslessArtwork)
        assertFalse(state.disableAutoFetchArtwork)
        assertTrue(state.disableVisualEffects)
        assertFalse(state.limitBackgroundNetwork)
        assertFalse(state.allowsDynamicThemeEffects)
    }

    @Test
    fun helpers_gateAudioOffloadHapticsVisualsAndBackgroundNetwork() {
        val autoState = LiteModePolicy.resolveEffectiveState(enabled = true, mode = "auto")
        val inactiveState = LiteModePolicy.resolveEffectiveState(enabled = false, mode = "auto")

        assertFalse(LiteModePolicy.resolveUiHapticsEnabled(true, autoState))
        assertTrue(LiteModePolicy.resolveUiHapticsEnabled(true, inactiveState))

        assertFalse(LiteModePolicy.resolveMusicHapticsActive(true, isBitPerfectRouting = false, state = autoState))
        assertFalse(LiteModePolicy.resolveMusicHapticsActive(true, isBitPerfectRouting = true, state = inactiveState))
        assertTrue(LiteModePolicy.resolveMusicHapticsActive(true, isBitPerfectRouting = false, state = inactiveState))

        assertTrue(LiteModePolicy.resolveAudioOffloadActive(false, isBitPerfectRouting = false, state = autoState))
        assertFalse(LiteModePolicy.resolveAudioOffloadActive(false, isBitPerfectRouting = true, state = autoState))
        assertTrue(LiteModePolicy.shouldBypassAudioProcessing(isBitPerfectRouting = false, state = autoState))
        assertFalse(LiteModePolicy.shouldBypassAudioProcessing(isBitPerfectRouting = false, state = inactiveState))

        assertFalse(
            LiteModePolicy.resolveAppleCanvasActive(
                integrationsEnabled = true,
                appleCanvasEnabled = true,
                state = autoState
            )
        )
        assertTrue(
            LiteModePolicy.resolveAppleCanvasActive(
                integrationsEnabled = true,
                appleCanvasEnabled = true,
                state = inactiveState
            )
        )

        assertFalse(LiteModePolicy.resolveStatusBarTickerEnabled(true, autoState))
        assertTrue(LiteModePolicy.resolveStatusBarTickerEnabled(true, inactiveState))

        assertEquals(0, LiteModePolicy.resolveEffectivePreloadLimit(4, autoState))
        assertEquals(4, LiteModePolicy.resolveEffectivePreloadLimit(4, inactiveState))
        assertEquals(5, LiteModePolicy.resolveEffectivePreloadLimit(12, inactiveState))
    }
}
