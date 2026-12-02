/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.presentation.screens

import android.net.TestUri
import chromahub.rhythm.app.shared.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Test

class ExplorerSortPolicyTest {

    private fun song(
        id: String,
        title: String,
        trackNumber: Int,
        dateAdded: Long,
        dateModified: Long,
        discNumber: Int = 1
    ) = Song(
        id = id,
        title = title,
        artist = "Artist",
        album = "Album",
        duration = 180_000L,
        uri = TestUri("file", "/storage/emulated/0/Music/$id.flac"),
        trackNumber = trackNumber,
        dateAdded = dateAdded,
        dateModified = dateModified,
        discNumber = discNumber
    )

    private fun fileItem(
        fileName: String,
        song: Song,
        lastModifiedMs: Long = song.dateModified
    ) = ExplorerItem(
        name = song.title,
        path = "/storage/emulated/0/Music/$fileName",
        isDirectory = false,
        itemCount = 1,
        type = ExplorerItemType.FILE,
        song = song,
        lastModifiedMs = lastModifiedMs
    )

    private val folderB = ExplorerItem(
        name = "Beta",
        path = "/storage/emulated/0/Music/Beta",
        isDirectory = true,
        itemCount = 4,
        type = ExplorerItemType.FOLDER
    )

    private val folderA = ExplorerItem(
        name = "Alpha",
        path = "/storage/emulated/0/Music/Alpha",
        isDirectory = true,
        itemCount = 2,
        type = ExplorerItemType.FOLDER
    )

    private val track2 = fileItem(
        fileName = "01_zeta_filename.flac",
        song = song(id = "2", title = "Bravo Song", trackNumber = 2, dateAdded = 200L, dateModified = 100L),
        lastModifiedMs = 100L
    )

    private val track1 = fileItem(
        fileName = "09_alpha_filename.flac",
        song = song(id = "1", title = "Charlie Song", trackNumber = 1, dateAdded = 300L, dateModified = 300L),
        lastModifiedMs = 300L
    )

    private val track3 = fileItem(
        fileName = "05_mid_filename.flac",
        song = song(id = "3", title = "Aaron Song", trackNumber = 3, dateAdded = 100L, dateModified = 200L),
        lastModifiedMs = 200L
    )

    private val sample = listOf(track2, folderB, track1, folderA, track3)

    @Test
    fun sortItems_keepsDirectoriesFirstAndSortsByFilenameAndTitle() {
        val byFilename = ExplorerSortPolicy.sortItems(sample, ExplorerSortOrder.FILENAME_ASC)
        assertEquals(
            listOf("Alpha", "Beta", "Bravo Song", "Aaron Song", "Charlie Song"),
            byFilename.map { it.name }
        )

        val byTitleDesc = ExplorerSortPolicy.sortItems(sample, ExplorerSortOrder.TITLE_DESC)
        assertEquals(
            listOf("Alpha", "Beta", "Charlie Song", "Bravo Song", "Aaron Song"),
            byTitleDesc.map { it.name }
        )
    }

    @Test
    fun sortItems_sortsByDatesAndTrackNumberAccurately() {
        val byDateModifiedDesc = ExplorerSortPolicy.sortItems(sample, ExplorerSortOrder.DATE_MODIFIED_DESC)
        assertEquals(
            listOf("Alpha", "Beta", "Charlie Song", "Aaron Song", "Bravo Song"),
            byDateModifiedDesc.map { it.name }
        )

        val byDateAddedAsc = ExplorerSortPolicy.sortItems(sample, ExplorerSortOrder.DATE_ADDED_ASC)
        assertEquals(
            listOf("Alpha", "Beta", "Aaron Song", "Bravo Song", "Charlie Song"),
            byDateAddedAsc.map { it.name }
        )

        val byTrackAsc = ExplorerSortPolicy.sortItems(sample, ExplorerSortOrder.TRACK_NUMBER_ASC)
        assertEquals(
            listOf("Alpha", "Beta", "Charlie Song", "Bravo Song", "Aaron Song"),
            byTrackAsc.map { it.name }
        )
    }

    @Test
    fun fromStorage_and_fromKey_resolveAndFallbackSafely() {
        assertEquals(ExplorerSortOrder.TRACK_NUMBER_DESC, ExplorerSortOrder.fromStorage("track_number_desc"))
        assertEquals(ExplorerSortOrder.FILENAME_ASC, ExplorerSortOrder.fromStorage("INVALID"))
        assertEquals(ExplorerSortOrder.DATE_ADDED_DESC, ExplorerSortOrder.fromKey("DATE_ADDED", ascending = false))
    }
}
