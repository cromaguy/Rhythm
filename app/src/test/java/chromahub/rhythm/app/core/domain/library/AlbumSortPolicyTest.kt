/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.library

import chromahub.rhythm.app.shared.data.model.Album
import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumSortPolicyTest {

    private fun album(id: String, title: String, artist: String, year: Int) = Album(
        id = id,
        title = title,
        artist = artist,
        numberOfSongs = 10,
        year = year
    )

    @Test
    fun sortAlbumsByArtistThenYear_ordersArtistsAlphabeticallyThenChronologicallyWithUnknownYearsLast() {
        val albums = listOf(
            album("1", "Late", "Beta", 2022),
            album("2", "Unknown Year", "Alpha", 0),
            album("3", "Third", "Alpha", 2020),
            album("4", "First", "Alpha", 2012),
            album("5", "Early", "Beta", 2015)
        )

        val asc = AlbumSortPolicy.sortAlbumsByArtistThenYear(albums, ascending = true)
        assertEquals(
            listOf("First", "Third", "Unknown Year", "Early", "Late"),
            asc.map { it.title }
        )

        val desc = AlbumSortPolicy.sortAlbumsByArtistThenYear(albums, ascending = false)
        assertEquals(
            listOf("Late", "Early", "Third", "First", "Unknown Year"),
            desc.map { it.title }
        )
    }

    @Test
    fun sortArtistDiscography_sortsNewestAndOldestWithUnknownYearsLast() {
        val albums = listOf(
            album("1", "EP Unreleased", "Artist", 0),
            album("2", "Debut", "Artist", 2014),
            album("3", "Latest", "Artist", 2024),
            album("4", "Middle", "Artist", 2019)
        )

        val newestFirst = AlbumSortPolicy.sortArtistDiscography(albums, newestFirst = true)
        assertEquals(listOf("Latest", "Middle", "Debut", "EP Unreleased"), newestFirst.map { it.title })

        val oldestFirst = AlbumSortPolicy.sortArtistDiscography(albums, newestFirst = false)
        assertEquals(listOf("Debut", "Middle", "Latest", "EP Unreleased"), oldestFirst.map { it.title })
    }
}
