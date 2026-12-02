/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.bottomsheets

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongOverflowActionPolicyTest {

    @Test
    fun resolveVisibility_respectsHidePreferencesForLocalSongs() {
        val defaultVis = SongOverflowActionPolicy.resolveVisibility(
            isStreamingSong = false,
            hideDelete = false,
            hideBlacklist = false
        )
        assertTrue(defaultVis.showDelete)
        assertTrue(defaultVis.showBlacklist)

        val deleteHidden = SongOverflowActionPolicy.resolveVisibility(
            isStreamingSong = false,
            hideDelete = true,
            hideBlacklist = false
        )
        assertFalse(deleteHidden.showDelete)
        assertTrue(deleteHidden.showBlacklist)

        val bothHidden = SongOverflowActionPolicy.resolveVisibility(
            isStreamingSong = false,
            hideDelete = true,
            hideBlacklist = true
        )
        assertFalse(bothHidden.showDelete)
        assertFalse(bothHidden.showBlacklist)
    }

    @Test
    fun resolveVisibility_alwaysHidesDestructiveLocalActionsForStreamingSongs() {
        val streamingVis = SongOverflowActionPolicy.resolveVisibility(
            isStreamingSong = true,
            hideDelete = false,
            hideBlacklist = false
        )
        assertFalse(streamingVis.showDelete)
        assertFalse(streamingVis.showBlacklist)
    }
}
