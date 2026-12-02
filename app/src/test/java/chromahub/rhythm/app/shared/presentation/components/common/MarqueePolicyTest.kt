/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarqueePolicyTest {

    @Test
    fun shouldAnimateMarquee_requiresBoundedOverflowAndEnabledState() {
        assertTrue(MarqueePolicy.shouldAnimateMarquee(textWidthPx = 620, maxWidthPx = 480, effectivelyEnabled = true))
        assertFalse(MarqueePolicy.shouldAnimateMarquee(textWidthPx = 480, maxWidthPx = 480, effectivelyEnabled = true))
        assertFalse(MarqueePolicy.shouldAnimateMarquee(textWidthPx = 300, maxWidthPx = 480, effectivelyEnabled = true))
        assertFalse(MarqueePolicy.shouldAnimateMarquee(textWidthPx = 620, maxWidthPx = Int.MAX_VALUE, effectivelyEnabled = true))
        assertFalse(MarqueePolicy.shouldAnimateMarquee(textWidthPx = 620, maxWidthPx = 0, effectivelyEnabled = true))
        assertFalse(MarqueePolicy.shouldAnimateMarquee(textWidthPx = 620, maxWidthPx = 480, effectivelyEnabled = false))
    }

    @Test
    fun computeSafeFadeEdgeWidthPx_preventsOverlappingMasksOnNarrowContainers() {
        assertEquals(24f, MarqueePolicy.computeSafeFadeEdgeWidthPx(24f, 300f), 0.001f)
        assertEquals(15f, MarqueePolicy.computeSafeFadeEdgeWidthPx(24f, 45f), 0.001f)
        assertEquals(0f, MarqueePolicy.computeSafeFadeEdgeWidthPx(Float.NaN, 100f), 0.001f)
        assertEquals(0f, MarqueePolicy.computeSafeFadeEdgeWidthPx(24f, 0f), 0.001f)
    }

    @Test
    fun computeLeftMaskAlpha_keepsFirstGlyphSharpUntilScrollStarts() {
        assertEquals(1f, MarqueePolicy.computeLeftMaskAlpha(isScrolling = false), 0.001f)
        assertEquals(0f, MarqueePolicy.computeLeftMaskAlpha(isScrolling = true), 0.001f)
    }
}
