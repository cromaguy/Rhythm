/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryTabPolicyTest {

    @Test
    fun normalizeTabOrder_handlesDefaultLegacyAndDuplicates() {
        assertEquals(LibraryTabPolicy.DEFAULT_TAB_ORDER, LibraryTabPolicy.normalizeTabOrder(null))
        assertEquals(LibraryTabPolicy.DEFAULT_TAB_ORDER, LibraryTabPolicy.normalizeTabOrder(" , "))

        val legacy = "PLAYLISTS,SONGS,ARTISTS,ALBUMS,EXPLORER,ARTISTS"
        assertEquals(
            listOf("PLAYLISTS", "SONGS", "LIKED", "ARTISTS", "ALBUM_ARTISTS", "ALBUMS", "EXPLORER"),
            LibraryTabPolicy.normalizeTabOrder(legacy)
        )
    }

    @Test
    fun computeInitialHiddenTabs_preservesExplicitEmptyStringAfterReset() {
        assertEquals(
            emptySet<String>(),
            LibraryTabPolicy.computeInitialHiddenTabs(rawHiddenTabs = "", rawTabOrder = null)
        )
        assertEquals(
            setOf("ALBUM_ARTISTS", "EXPLORER"),
            LibraryTabPolicy.computeInitialHiddenTabs(
                rawHiddenTabs = "ALBUM_ARTISTS, EXPLORER ",
                rawTabOrder = null
            )
        )
        assertEquals(
            setOf("ALBUM_ARTISTS"),
            LibraryTabPolicy.computeInitialHiddenTabs(rawHiddenTabs = null, rawTabOrder = null)
        )
        assertEquals(
            emptySet<String>(),
            LibraryTabPolicy.computeInitialHiddenTabs(
                rawHiddenTabs = null,
                rawTabOrder = "SONGS,ALBUM_ARTISTS,ALBUMS"
            )
        )
    }

    @Test
    fun resolveVisibleTabIds_respectsHiddenTabsInStreamingAndUnifiedModes() {
        val customOrder = listOf("ALBUMS", "SONGS", "ALBUM_ARTISTS", "LIKED", "EXPLORER", "ARTISTS", "PLAYLISTS")
        val hidden = setOf("ALBUM_ARTISTS", "SONGS")

        assertEquals(
            listOf("ALBUMS", "LIKED", "EXPLORER", "ARTISTS", "PLAYLISTS"),
            LibraryTabPolicy.resolveVisibleTabIds(
                tabOrder = customOrder,
                hiddenTabs = hidden,
                isStreamingMode = true,
                unifiedLibraryEnabled = false
            )
        )

        assertEquals(
            listOf("ALBUMS", "LIKED", "EXPLORER", "ARTISTS", "PLAYLISTS"),
            LibraryTabPolicy.resolveVisibleTabIds(
                tabOrder = customOrder,
                hiddenTabs = hidden,
                isStreamingMode = false,
                unifiedLibraryEnabled = true
            )
        )

        assertEquals(
            listOf("ALBUMS", "LIKED", "EXPLORER", "ARTISTS", "PLAYLISTS"),
            LibraryTabPolicy.resolveVisibleTabIds(
                tabOrder = customOrder,
                hiddenTabs = hidden,
                isStreamingMode = true,
                unifiedLibraryEnabled = true
            )
        )
    }

    @Test
    fun resolveVisibleTabIds_guaranteesNonEmptyFallbackWhenAllAllowedTabsHidden() {
        val order = listOf("EXPLORER", "ALBUMS", "SONGS")
        val hiddenAll = setOf("EXPLORER", "ALBUMS", "SONGS")

        val streamingFallback = LibraryTabPolicy.resolveVisibleTabIds(
            tabOrder = order,
            hiddenTabs = hiddenAll,
            isStreamingMode = true,
            unifiedLibraryEnabled = false
        )
        assertEquals(1, streamingFallback.size)
        assertTrue(streamingFallback.first() in LibraryTabPolicy.STREAMING_ALLOWED_TABS)
        assertTrue(LibraryTabPolicy.STREAMING_ALLOWED_TABS.contains("EXPLORER"))
    }

    @Test
    fun resolveActiveTabIndexAfterChange_preservesActiveTabOnReorderOrOtherHide() {
        val before = listOf("SONGS", "LIKED", "PLAYLISTS", "ALBUMS")
        val reordered = listOf("ALBUMS", "LIKED", "PLAYLISTS")

        assertEquals(
            0,
            LibraryTabPolicy.resolveActiveTabIndexAfterChange(
                previousVisibleTabIds = before,
                newVisibleTabIds = reordered,
                currentIndex = 3
            )
        )

        assertEquals(
            0,
            LibraryTabPolicy.resolveActiveTabIndexAfterChange(
                previousVisibleTabIds = before,
                newVisibleTabIds = reordered,
                currentIndex = 0
            )
        )
    }

    @Test
    fun resolveTabIdFromRouteArg_mapsAllTabsAndFallsBack() {
        assertEquals("LIKED", LibraryTabPolicy.resolveTabIdFromRouteArg("liked"))
        assertEquals("ALBUM_ARTISTS", LibraryTabPolicy.resolveTabIdFromRouteArg("album_artists"))
        assertEquals("EXPLORER", LibraryTabPolicy.resolveTabIdFromRouteArg("EXPLORER"))
        assertEquals("DATES", LibraryTabPolicy.resolveTabIdFromRouteArg("dates"))
        assertEquals("SONGS", LibraryTabPolicy.resolveTabIdFromRouteArg("unknown"))
        assertEquals("SONGS", LibraryTabPolicy.resolveTabIdFromRouteArg(null))
    }

    @Test
    fun resolveLandingTabId_honorsPreferredTabWhenVisibleAndFallsBackWhenHidden() {
        val visible = listOf("SONGS", "LIKED", "ALBUMS", "EXPLORER")

        assertEquals("SONGS", LibraryTabPolicy.resolveLandingTabId("AUTO", visible))
        assertEquals("SONGS", LibraryTabPolicy.resolveLandingTabId(null, visible))
        assertEquals("ALBUMS", LibraryTabPolicy.resolveLandingTabId("albums", visible))
        assertEquals("SONGS", LibraryTabPolicy.resolveLandingTabId("ARTISTS", visible))
        assertEquals(LibraryTabPolicy.DEFAULT_LANDING_TAB_AUTO, LibraryTabPolicy.sanitizeDefaultLandingTab("bogus"))
    }
}
