/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.library

import chromahub.rhythm.app.shared.data.model.Album
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.util.NaturalSortComparator

/**
 * Pure sorting helpers for albums ordered by artist then release year, and artist discographies
 * ordered chronologically by year.
 */
object AlbumSortPolicy {

    fun sortAlbumsByArtistThenYear(
        albums: List<Album>,
        ascending: Boolean
    ): List<Album> {
        if (albums.size <= 1) return albums
        val artistBase = NaturalSortComparator.comparator<Album> { it.artist }
        val artistComparator = if (ascending) artistBase else artistBase.reversed()
        val yearComparator = compareBy<Album> { it.year <= 0 }.let { base ->
            if (ascending) base.thenBy { it.year } else base.thenByDescending { it.year }
        }
        return albums.sortedWith(
            artistComparator
                .then(yearComparator)
                .then(NaturalSortComparator.comparator { it.title })
        )
    }

    fun sortSongsByArtistThenYear(
        songs: List<Song>,
        ascending: Boolean
    ): List<Song> {
        if (songs.size <= 1) return songs
        val artistBase = NaturalSortComparator.comparator<Song> { it.artist }
        val artistComparator = if (ascending) artistBase else artistBase.reversed()
        val yearComparator = compareBy<Song> { it.year <= 0 }.let { base ->
            if (ascending) base.thenBy { it.year } else base.thenByDescending { it.year }
        }
        return songs.sortedWith(
            artistComparator
                .then(yearComparator)
                .then(NaturalSortComparator.comparator { it.album })
                .thenBy { it.discNumber }
                .thenBy { it.trackNumber }
        )
    }

    fun sortArtistDiscography(
        albums: List<Album>,
        newestFirst: Boolean
    ): List<Album> {
        if (albums.size <= 1) return albums
        val yearComparator = compareBy<Album> { it.year <= 0 }.let { base ->
            if (newestFirst) base.thenByDescending { it.year } else base.thenBy { it.year }
        }
        return albums.sortedWith(
            yearComparator.then(NaturalSortComparator.comparator { it.title })
        )
    }
}
