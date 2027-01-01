/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playlist

import android.net.TestUri
import chromahub.rhythm.app.shared.data.model.Playlist
import chromahub.rhythm.app.shared.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PlaylistDeletionTrackerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun song(
        id: String,
        path: String? = null,
        uri: TestUri = TestUri("content", "/media/external/audio/media/$id")
    ): Song = Song(
        id = id,
        title = "Track $id",
        artist = "Artist",
        album = "Album",
        duration = 180_000L,
        uri = uri,
        path = path
    )

    @Test
    fun tombstoneMatchesByIdUriAndNormalizedPathAndPrunesPlaylist() {
        val tracker = PlaylistDeletionTracker()
        val target = song(id = "42", path = "/storage/emulated/0/Music//deleted.mp3")
        val siblingSamePathNewId = song(
            id = "99",
            path = "/storage/emulated/0/Music/deleted.mp3",
            uri = TestUri("content", "/media/external/audio/media/99")
        )
        val survivor = song(id = "43", path = "/storage/emulated/0/Music/kept.mp3")

        tracker.recordDeleted(target)
        assertTrue(tracker.matches(target))
        assertTrue(tracker.matches(siblingSamePathNewId))
        assertFalse(tracker.matches(survivor))

        val playlist = Playlist(id = "pl-1", name = "Favorites", songs = listOf(target, siblingSamePathNewId, survivor))
        val pruned = tracker.prunePlaylist(playlist)
        assertEquals(listOf("43"), pruned.songs.map { it.id })
    }

    @Test
    fun filterSongsForPersistenceNeverReupsertsDeletedLocalSong() {
        val tracker = PlaylistDeletionTracker()
        val deleted = song(id = "10", path = "/storage/emulated/0/Music/gone.flac")
        val streaming = song(id = "subsonic::1", uri = TestUri("https", "//stream.example/1"))
        val kept = song(id = "11", path = "/storage/emulated/0/Music/stay.flac")

        tracker.recordDeleted(deleted)
        val playlist = Playlist(id = "pl-1", name = "Mix", songs = listOf(deleted, streaming, kept))

        val persisted = tracker.filterSongsForPersistence(
            playlists = listOf(playlist),
            activeLibrarySongIds = setOf("10", "11"), // stale scan ID still present
            isSongPresentLocally = { false }
        )

        assertEquals(setOf("subsonic::1", "11"), persisted.map { it.id }.toSet())
    }

    @Test
    fun confirmedDeletedCheckDeletesMissingMountedFileWhilePreservingUnmountedVolumeAndStreaming() {
        val existingFile = File(tempFolder.root, "present.flac").apply { writeText("fLaC") }
        val deletedPath = File(tempFolder.root, "deleted.flac").absolutePath

        assertTrue(
            PlaylistDeletionTracker.isLocalSongConfirmedDeleted(
                isStreaming = false,
                normalizedPath = deletedPath,
                uriString = "file://$deletedPath",
                fileExists = { File(it).exists() },
                volumeRootExists = { true },
                isContentUriPresent = null
            )
        )

        assertFalse(
            PlaylistDeletionTracker.isLocalSongConfirmedDeleted(
                isStreaming = false,
                normalizedPath = existingFile.absolutePath,
                uriString = "file://${existingFile.absolutePath}",
                fileExists = { File(it).exists() },
                volumeRootExists = { true },
                isContentUriPresent = null
            )
        )

        assertFalse(
            PlaylistDeletionTracker.isLocalSongConfirmedDeleted(
                isStreaming = false,
                normalizedPath = "/storage/ABCD-1234/Music/album.flac",
                uriString = "content://media/external/audio/media/5",
                fileExists = { false },
                volumeRootExists = { false },
                isContentUriPresent = { false }
            )
        )

        assertFalse(
            PlaylistDeletionTracker.isLocalSongConfirmedDeleted(
                isStreaming = true,
                normalizedPath = null,
                uriString = "https://example.org/song.mp3",
                fileExists = { false },
                volumeRootExists = { true },
                isContentUriPresent = { false }
            )
        )
    }
}
