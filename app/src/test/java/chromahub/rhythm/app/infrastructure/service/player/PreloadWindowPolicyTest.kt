/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreloadWindowPolicyTest {

    @Test
    fun isRemoteCacheableScheme_acceptsOnlyRemoteAndStreamingSchemes() {
        assertTrue(PreloadWindowPolicy.isRemoteCacheableScheme("http"))
        assertTrue(PreloadWindowPolicy.isRemoteCacheableScheme("https"))
        assertTrue(PreloadWindowPolicy.isRemoteCacheableScheme("HTTPS"))
        assertTrue(PreloadWindowPolicy.isRemoteCacheableScheme("streaming"))
        assertFalse(PreloadWindowPolicy.isRemoteCacheableScheme("content"))
        assertFalse(PreloadWindowPolicy.isRemoteCacheableScheme("file"))
        assertFalse(PreloadWindowPolicy.isRemoteCacheableScheme("android.resource"))
        assertFalse(PreloadWindowPolicy.isRemoteCacheableScheme(""))
        assertFalse(PreloadWindowPolicy.isRemoteCacheableScheme(null))
    }

    @Test
    fun computeWindowRange_boundsSlidingWindowAroundCurrentTrack() {
        assertEquals(IntRange.EMPTY, PreloadWindowPolicy.computeWindowRange(0, 0, 3))
        assertEquals(0..4, PreloadWindowPolicy.computeWindowRange(219, 0, 3))
        assertEquals(4..9, PreloadWindowPolicy.computeWindowRange(219, 5, 3))
        assertEquals(216..218, PreloadWindowPolicy.computeWindowRange(219, 217, 5))
    }

    @Test
    fun resolveStreamingCacheKey_matchesResolvingDataSourceKey() {
        assertEquals(
            "streaming_abc123",
            PreloadWindowPolicy.resolveStreamingCacheKey("streaming", "abc123", null)
        )
        assertEquals(
            "custom_key",
            PreloadWindowPolicy.resolveStreamingCacheKey("streaming", "abc123", "custom_key")
        )
        assertEquals(
            null,
            PreloadWindowPolicy.resolveStreamingCacheKey("https", "song.flac", null)
        )
    }
}
