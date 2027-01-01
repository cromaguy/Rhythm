/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerSheetPerformancePoliciesTest {

    @Test
    fun compositionPolicy_staysIdleWhenNeverExpandedAndCollapsed() {
        assertFalse(
            FullPlayerCompositionPolicy.shouldComposeExpandedContent(
                expansionFraction = 0f,
                isExpanded = false,
                wasPreviouslyExpanded = false
            )
        )
        assertTrue(
            FullPlayerCompositionPolicy.shouldComposeExpandedContent(
                expansionFraction = 0.05f,
                isExpanded = false,
                wasPreviouslyExpanded = false
            )
        )
        assertTrue(
            FullPlayerCompositionPolicy.shouldComposeExpandedContent(
                expansionFraction = 0f,
                isExpanded = true,
                wasPreviouslyExpanded = false
            )
        )
    }

    @Test
    fun runtimePolicy_disablesAmbientBackdropEffectsWhileCollapsed() {
        assertFalse(
            FullPlayerRuntimePolicy.shouldRunAmbientEffects(
                backdropEnabled = true,
                isSheetVisible = false,
                swipeToDismissEnabled = false
            )
        )
        assertTrue(
            FullPlayerRuntimePolicy.shouldRunAmbientEffects(
                backdropEnabled = true,
                isSheetVisible = true,
                swipeToDismissEnabled = false
            )
        )
    }

    @Test
    fun sheetAlphaAndStaggerCurves_remainMonotonicWithinUnitInterval() {
        assertEquals(1f, FullPlayerCompositionPolicy.miniPlayerAlpha(0f), 0.0001f)
        assertEquals(0f, FullPlayerCompositionPolicy.miniPlayerAlpha(0.25f), 0.0001f)
        assertEquals(0f, FullPlayerCompositionPolicy.expandedPlayerAlpha(0.20f), 0.0001f)
        assertEquals(1f, FullPlayerCompositionPolicy.expandedPlayerAlpha(1f), 0.0001f)
        assertEquals(0f, FullPlayerCompositionPolicy.staggeredFraction(0.1f, startOffset = 0.2f), 0.0001f)
        assertEquals(1f, FullPlayerCompositionPolicy.staggeredFraction(1f, startOffset = 0.5f), 0.0001f)
    }

    @Test
    fun backdropBlurPolicy_clampsExcessiveBlurRadiusAndArtworkSize() {
        assertEquals(0f, BackdropBlurPolicy.clampBlurRadiusDp(-4f), 0.0001f)
        assertEquals(28f, BackdropBlurPolicy.clampBlurRadiusDp(28f), 0.0001f)
        assertEquals(BackdropBlurPolicy.MAX_BACKDROP_BLUR_DP, BackdropBlurPolicy.clampBlurRadiusDp(80f), 0.0001f)
        assertEquals(32, BackdropBlurPolicy.resolveSampleSizePx(16))
        assertEquals(64, BackdropBlurPolicy.resolveSampleSizePx(64))
        assertEquals(BackdropBlurPolicy.MAX_BACKDROP_ARTWORK_SIZE_PX, BackdropBlurPolicy.resolveSampleSizePx(512))
    }
}
