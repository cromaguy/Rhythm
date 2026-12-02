/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playback

import android.net.TestUri
import chromahub.rhythm.app.shared.data.model.Song
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InfiniteShufflePolicyTest {

    private fun song(id: String) = Song(
        id = id,
        title = "Song $id",
        artist = "Artist $id",
        album = "Album",
        duration = 180_000L,
        uri = TestUri("content", "/media/$id")
    )

    @Test
    fun shouldExtendQueue_onlyTriggersWhenInfiniteShuffleAtEndOfQueueAndSafe() {
        assertTrue(
            InfiniteShufflePolicy.shouldExtendQueue(
                infiniteShuffleEnabled = true,
                isShuffleEnabled = true,
                repeatMode = 0,
                hasNextMediaItem = false,
                hasMediaItems = true,
                isRhythmGuardBlocked = false,
                isAlreadyExtending = false
            )
        )

        assertFalse(
            InfiniteShufflePolicy.shouldExtendQueue(
                infiniteShuffleEnabled = false,
                isShuffleEnabled = true,
                repeatMode = 0,
                hasNextMediaItem = false,
                hasMediaItems = true,
                isRhythmGuardBlocked = false,
                isAlreadyExtending = false
            )
        )
        assertFalse(
            InfiniteShufflePolicy.shouldExtendQueue(
                infiniteShuffleEnabled = true,
                isShuffleEnabled = false,
                repeatMode = 0,
                hasNextMediaItem = false,
                hasMediaItems = true,
                isRhythmGuardBlocked = false,
                isAlreadyExtending = false
            )
        )
        assertFalse(
            InfiniteShufflePolicy.shouldExtendQueue(
                infiniteShuffleEnabled = true,
                isShuffleEnabled = true,
                repeatMode = 2,
                hasNextMediaItem = false,
                hasMediaItems = true,
                isRhythmGuardBlocked = false,
                isAlreadyExtending = false
            )
        )
        assertFalse(
            InfiniteShufflePolicy.shouldExtendQueue(
                infiniteShuffleEnabled = true,
                isShuffleEnabled = true,
                repeatMode = 0,
                hasNextMediaItem = true,
                hasMediaItems = true,
                isRhythmGuardBlocked = false,
                isAlreadyExtending = false
            )
        )
        assertFalse(
            InfiniteShufflePolicy.shouldExtendQueue(
                infiniteShuffleEnabled = true,
                isShuffleEnabled = true,
                repeatMode = 0,
                hasNextMediaItem = false,
                hasMediaItems = true,
                isRhythmGuardBlocked = true,
                isAlreadyExtending = false
            )
        )
        assertFalse(
            InfiniteShufflePolicy.shouldExtendQueue(
                infiniteShuffleEnabled = true,
                isShuffleEnabled = true,
                repeatMode = 0,
                hasNextMediaItem = false,
                hasMediaItems = true,
                isRhythmGuardBlocked = false,
                isAlreadyExtending = true
            )
        )
    }

    @Test
    fun selectNextBatch_prefersUnqueuedLibrarySongsBeforeRecyclingAndAvoidsCurrentSong() {
        val library = (1..6).map { song(it.toString()) }
        val queue = listOf(song("1"), song("2"))

        val unqueuedBatch = InfiniteShufflePolicy.selectNextBatch(
            librarySongs = library,
            currentQueueSongs = queue,
            currentSongId = "2",
            batchSize = 4,
            random = Random(42)
        )
        assertEquals(setOf("3", "4", "5", "6"), unqueuedBatch.map { it.id }.toSet())

        val recycledBatch = InfiniteShufflePolicy.selectNextBatch(
            librarySongs = library,
            currentQueueSongs = library,
            currentSongId = "6",
            batchSize = 5,
            random = Random(42)
        )
        assertEquals(5, recycledBatch.size)
        assertFalse(recycledBatch.any { it.id == "6" })
    }

    @Test
    fun selectNextBatch_fallsBackToQueueForSingleOrStreamedLibraryAndEmptyForNoSongs() {
        assertTrue(
            InfiniteShufflePolicy.selectNextBatch(
                librarySongs = emptyList(),
                currentQueueSongs = emptyList(),
                currentSongId = null
            ).isEmpty()
        )

        val single = listOf(song("only"))
        val repeated = InfiniteShufflePolicy.selectNextBatch(
            librarySongs = single,
            currentQueueSongs = single,
            currentSongId = "only",
            batchSize = 10,
            random = Random(1)
        )
        assertEquals(listOf("only"), repeated.map { it.id })
    }
}
