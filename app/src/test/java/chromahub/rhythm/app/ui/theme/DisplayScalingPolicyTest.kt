/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayScalingPolicyTest {

    @Test
    fun resolveBottomNavigationHeightDp_staysConsistentAcrossHighDpiDevices() {
        assertEquals(
            64f,
            DisplayScalingPolicy.resolveBottomNavigationHeightDp(
                windowWidthDp = 412,
                windowHeightDp = 915,
                fontScale = 1.0f
            ),
            0.001f
        )

        assertEquals(
            64f,
            DisplayScalingPolicy.resolveBottomNavigationHeightDp(
                windowWidthDp = 840,
                windowHeightDp = 900,
                fontScale = 1.0f
            ),
            0.001f
        )
    }

    @Test
    fun resolveNavBarDimensions_adaptsSmoothlyOnCompactWidthsAndLargeFonts() {
        val compact = DisplayScalingPolicy.resolveNavBarDimensions(
            windowWidthDp = 320,
            windowHeightDp = 680,
            fontScale = 1.0f
        )
        assertEquals(60f, compact.heightDp, 0.001f)
        assertEquals(96f, compact.selectedPillMinWidthDp, 0.001f)
        assertEquals(44f, compact.pillInnerHeightDp, 0.001f)
        assertEquals(14f, compact.pillHorizontalPaddingDp, 0.001f)

        val largeFont = DisplayScalingPolicy.resolveNavBarDimensions(
            windowWidthDp = 412,
            windowHeightDp = 915,
            fontScale = 2.0f
        )
        assertTrue(largeFont.heightDp > 64f)
        assertTrue(largeFont.heightDp <= DisplayScalingPolicy.MAX_NAV_HEIGHT_DP)
        assertTrue(largeFont.pillInnerHeightDp > 44f)
    }

    @Test
    fun clampFontScale_guardsOutOfRangeAndInvalidValues() {
        assertEquals(1f, DisplayScalingPolicy.clampFontScale(Float.NaN), 0.001f)
        assertEquals(1f, DisplayScalingPolicy.clampFontScale(-1f), 0.001f)
        assertEquals(0.85f, DisplayScalingPolicy.clampFontScale(0.5f), 0.001f)
        assertEquals(1.35f, DisplayScalingPolicy.clampFontScale(2.5f), 0.001f)
        assertEquals(1.15f, DisplayScalingPolicy.clampFontScale(1.15f), 0.001f)
    }
}
