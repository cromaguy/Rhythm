/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.data.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import chromahub.rhythm.app.features.local.data.database.entity.PlaylistEntity
import chromahub.rhythm.app.features.local.data.database.entity.PlaylistSongEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaylistDaoAndroidTest {

    @Test
    fun savingAPlaylistAgain_keepsItsSongs() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            RhythmDatabase::class.java
        ).build()
        try {
            val dao = db.playlistDao()
            val playlist = PlaylistEntity("p1", "Mine", dateCreated = 1L, dateModified = 1L, artworkUri = null)
            dao.insertPlaylist(playlist)
            dao.insertPlaylistSongs(listOf(PlaylistSongEntity("p1", "s1", 0), PlaylistSongEntity("p1", "s2", 1)))

            dao.insertPlaylist(playlist.copy(name = "Renamed", dateModified = 2L))

            assertEquals("Renamed", dao.getPlaylistById("p1")?.name)
            assertEquals(listOf("s1", "s2"), dao.getSongIdsForPlaylist("p1"))
        } finally {
            db.close()
        }
    }
}
