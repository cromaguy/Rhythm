/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.player

import chromahub.rhythm.app.shared.presentation.components.lyrics.LyricsInteractionPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressivePlayerAndLyricsPolicyTest {

    @Test
    fun resolveTitleLetterSpacingSp_relaxesOverlyTightNegativeTracking() {
        val standard = ExpressivePlayerPolicy.resolveTitleLetterSpacingSp(
            isCompactWidth = false,
            titleLength = 12
        )
        val medium = ExpressivePlayerPolicy.resolveTitleLetterSpacingSp(
            isCompactWidth = false,
            titleLength = 28
        )
        val longOrCompact = ExpressivePlayerPolicy.resolveTitleLetterSpacingSp(
            isCompactWidth = true,
            titleLength = 12
        )
        assertTrue("Standard title letter spacing should avoid heavy compression", standard >= -0.5f)
        assertTrue(medium >= -0.35f)
        assertTrue(longOrCompact >= -0.2f)
    }

    @Test
    fun shouldMountArtworkGestureSurface_staysMountedWheneverLyricsAreClosed() {
        assertTrue(ExpressivePlayerPolicy.shouldMountArtworkGestureSurface(lyricsVisible = false))
        assertFalse(ExpressivePlayerPolicy.shouldMountArtworkGestureSurface(lyricsVisible = true))
    }

    @Test
    fun lyricsInteractionPolicy_separatesLineSeekingFromBackgroundControlToggle() {
        assertFalse(
            LyricsInteractionPolicy.shouldAttachRowClick(
                hasSeekCallback = true,
                tapToSeekEnabled = false,
                hasOverlayTapCallback = false
            )
        )
        assertTrue(
            LyricsInteractionPolicy.shouldAttachRowClick(
                hasSeekCallback = true,
                tapToSeekEnabled = true,
                hasOverlayTapCallback = false
            )
        )
        assertTrue(
            LyricsInteractionPolicy.shouldAttachRowClick(
                hasSeekCallback = false,
                tapToSeekEnabled = false,
                hasOverlayTapCallback = true
            )
        )

        assertFalse(
            LyricsInteractionPolicy.toggleControlsVisibilityOnBackgroundTap(
                autoHideEnabled = true,
                controlsVisible = true
            )
        )
        assertTrue(
            LyricsInteractionPolicy.toggleControlsVisibilityOnBackgroundTap(
                autoHideEnabled = true,
                controlsVisible = false
            )
        )
        assertTrue(
            LyricsInteractionPolicy.toggleControlsVisibilityOnBackgroundTap(
                autoHideEnabled = false,
                controlsVisible = false
            )
        )
    }

    @Test
    fun lyricsInteractionPolicy_nudgesAndFormatsSyncOffsetCleanly() {
        assertEquals(-500L, LyricsInteractionPolicy.nudgeSyncOffsetMs(0L, -500L))
        assertEquals(500L, LyricsInteractionPolicy.nudgeSyncOffsetMs(0L, 500L))
        assertEquals(
            LyricsInteractionPolicy.MIN_SYNC_OFFSET_MS,
            LyricsInteractionPolicy.nudgeSyncOffsetMs(-9_800L, -500L)
        )
        assertEquals(
            LyricsInteractionPolicy.MAX_SYNC_OFFSET_MS,
            LyricsInteractionPolicy.nudgeSyncOffsetMs(9_800L, 500L)
        )
        assertEquals("+0.0s", LyricsInteractionPolicy.formatSyncOffsetSeconds(0L))
        assertEquals("-0.5s", LyricsInteractionPolicy.formatSyncOffsetSeconds(-500L))
        assertEquals("+1.5s", LyricsInteractionPolicy.formatSyncOffsetSeconds(1_500L))
    }
}
