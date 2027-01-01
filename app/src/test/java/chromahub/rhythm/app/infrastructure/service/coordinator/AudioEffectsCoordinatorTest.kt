/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.coordinator

import chromahub.rhythm.app.infrastructure.service.coordinator.AudioEffectsCoordinator.PlatformEqualizerAction
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioEffectsCoordinatorTest {

    @Test
    fun shouldAttachPlatformEqualizer_onlyWhenStandardHardwareEqEnabled() {
        // Default state: EQ disabled, 64-bit PEQ enabled -> never attach platform Equalizer
        assertFalse(
            AudioEffectsCoordinator.shouldAttachPlatformEqualizer(
                audioRoutingMode = "default",
                doublePrecisionPeqEnabled = true,
                equalizerEnabled = false
            )
        )
        // EQ disabled in Hardware EQ mode -> do not keep an idle Equalizer attached
        assertFalse(
            AudioEffectsCoordinator.shouldAttachPlatformEqualizer(
                audioRoutingMode = "default",
                doublePrecisionPeqEnabled = false,
                equalizerEnabled = false
            )
        )
        // EQ enabled, handled by in-process 64-bit PEQ -> do not attach platform Equalizer
        assertFalse(
            AudioEffectsCoordinator.shouldAttachPlatformEqualizer(
                audioRoutingMode = "default",
                doublePrecisionPeqEnabled = true,
                equalizerEnabled = true
            )
        )
        // Bit-Perfect ("app") routing disables hardware Equalizer even if EQ & Hardware EQ flags are set
        assertFalse(
            AudioEffectsCoordinator.shouldAttachPlatformEqualizer(
                audioRoutingMode = "app",
                doublePrecisionPeqEnabled = false,
                equalizerEnabled = true
            )
        )
        // Standard and System routing with EQ enabled and 64-bit PEQ disabled -> attach platform Equalizer
        assertTrue(
            AudioEffectsCoordinator.shouldAttachPlatformEqualizer(
                audioRoutingMode = "default",
                doublePrecisionPeqEnabled = false,
                equalizerEnabled = true
            )
        )
        assertTrue(
            AudioEffectsCoordinator.shouldAttachPlatformEqualizer(
                audioRoutingMode = "system",
                doublePrecisionPeqEnabled = false,
                equalizerEnabled = true
            )
        )
        assertFalse(
            AudioEffectsCoordinator.shouldAttachPlatformEqualizer(
                audioRoutingMode = "default",
                doublePrecisionPeqEnabled = false,
                equalizerEnabled = true,
                isOffloadEnforced = true
            )
        )
    }

    @Test
    fun resolvePlatformEqualizerAction_handlesAttachKeepDetachAndSessionChanges() {
        // Switching to Bit-Perfect / 64-bit PEQ / EQ off detaches existing effect
        assertEquals(
            PlatformEqualizerAction.DETACH,
            AudioEffectsCoordinator.resolvePlatformEqualizerAction(
                shouldAttach = false,
                targetSessionId = 42,
                attachedSessionId = 42,
                hasAttachedEffect = true
            )
        )
        // Invalid session ID must not attach
        assertEquals(
            PlatformEqualizerAction.DETACH,
            AudioEffectsCoordinator.resolvePlatformEqualizerAction(
                shouldAttach = true,
                targetSessionId = 0,
                attachedSessionId = 0,
                hasAttachedEffect = false
            )
        )
        // Re-attaching on return from Bit-Perfect or switching from 64-bit PEQ to Hardware EQ
        assertEquals(
            PlatformEqualizerAction.ATTACH_AND_ENABLE,
            AudioEffectsCoordinator.resolvePlatformEqualizerAction(
                shouldAttach = true,
                targetSessionId = 42,
                attachedSessionId = 0,
                hasAttachedEffect = false
            )
        )
        // Crossfade or sink rebuild changing session ID while Hardware EQ is active triggers re-attach
        assertEquals(
            PlatformEqualizerAction.ATTACH_AND_ENABLE,
            AudioEffectsCoordinator.resolvePlatformEqualizerAction(
                shouldAttach = true,
                targetSessionId = 99,
                attachedSessionId = 42,
                hasAttachedEffect = true
            )
        )
        // Same session with effect already attached keeps it active
        assertEquals(
            PlatformEqualizerAction.KEEP_ENABLED,
            AudioEffectsCoordinator.resolvePlatformEqualizerAction(
                shouldAttach = true,
                targetSessionId = 42,
                attachedSessionId = 42,
                hasAttachedEffect = true
            )
        )
        assertEquals(
            PlatformEqualizerAction.ATTACH_AND_ENABLE,
            AudioEffectsCoordinator.resolvePlatformEqualizerAction(
                shouldAttach = true,
                targetSessionId = 42,
                attachedSessionId = 42,
                hasAttachedEffect = true,
                forceReattach = true
            )
        )
    }

    @Test
    fun resolveVolumeGuardRestoreTarget_recoversUserVolumeWhenLivePlayerIsDucked() {
        assertEquals(
            0.75f,
            AudioEffectsCoordinator.resolveVolumeGuardRestoreTarget(
                pendingRestoreTarget = 0.75f,
                engineUserVolume = 0.5f,
                livePlayerVolume = 0f
            ),
            0.0001f
        )
        // Overlapping guard run after pending target cleared must fall back to positive engine user volume
        assertEquals(
            0.85f,
            AudioEffectsCoordinator.resolveVolumeGuardRestoreTarget(
                pendingRestoreTarget = null,
                engineUserVolume = 0.85f,
                livePlayerVolume = 0f
            ),
            0.0001f
        )
        // Falls back to live volume when engine volume is not set
        assertEquals(
            0.6f,
            AudioEffectsCoordinator.resolveVolumeGuardRestoreTarget(
                pendingRestoreTarget = 0f,
                engineUserVolume = 0f,
                livePlayerVolume = 0.6f
            ),
            0.0001f
        )
        // Stays 0f when user genuinely muted playback
        assertEquals(
            0f,
            AudioEffectsCoordinator.resolveVolumeGuardRestoreTarget(
                pendingRestoreTarget = null,
                engineUserVolume = 0f,
                livePlayerVolume = 0f
            ),
            0.0001f
        )
    }

    @Test
    fun parseBandLevels_parsesValidFloatsAndRejectsBlank() {
        assertNull(AudioEffectsCoordinator.parseBandLevels(""))
        assertNull(AudioEffectsCoordinator.parseBandLevels("   "))
        assertNull(AudioEffectsCoordinator.parseBandLevels("bad,values"))
        assertArrayEquals(
            floatArrayOf(3.5f, 0f, -1.5f),
            AudioEffectsCoordinator.parseBandLevels("3.5, 0, -1.5")!!,
            0.0001f
        )
    }
}
