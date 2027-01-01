/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app

import android.content.ComponentCallbacks2
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RhythmTrimMemoryPolicyTest {

    @Test
    fun shouldReleaseArtworkCachesOnTrim_releasesOnForegroundAndBackgroundPressure() {
        assertFalse(RhythmApplication.shouldReleaseArtworkCachesOnTrim(0))
        assertTrue(RhythmApplication.shouldReleaseArtworkCachesOnTrim(RhythmApplication.TRIM_LEVEL_RUNNING_MODERATE))
        assertTrue(RhythmApplication.shouldReleaseArtworkCachesOnTrim(RhythmApplication.TRIM_LEVEL_RUNNING_LOW))
        assertTrue(RhythmApplication.shouldReleaseArtworkCachesOnTrim(RhythmApplication.TRIM_LEVEL_RUNNING_CRITICAL))
        assertTrue(RhythmApplication.shouldReleaseArtworkCachesOnTrim(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN))
        assertTrue(RhythmApplication.shouldReleaseArtworkCachesOnTrim(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND))
        assertTrue(RhythmApplication.shouldReleaseArtworkCachesOnTrim(60))
        assertTrue(RhythmApplication.shouldReleaseArtworkCachesOnTrim(80))
    }

    @Test
    fun shouldTrimDiskCacheOnTrim_triggersOnCriticalForegroundAndBackgroundLevels() {
        assertFalse(RhythmApplication.shouldTrimDiskCacheOnTrim(RhythmApplication.TRIM_LEVEL_RUNNING_MODERATE))
        assertFalse(RhythmApplication.shouldTrimDiskCacheOnTrim(RhythmApplication.TRIM_LEVEL_RUNNING_LOW))
        assertTrue(RhythmApplication.shouldTrimDiskCacheOnTrim(RhythmApplication.TRIM_LEVEL_RUNNING_CRITICAL))
        assertTrue(RhythmApplication.shouldTrimDiskCacheOnTrim(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN))
        assertTrue(RhythmApplication.shouldTrimDiskCacheOnTrim(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND))
    }
}
