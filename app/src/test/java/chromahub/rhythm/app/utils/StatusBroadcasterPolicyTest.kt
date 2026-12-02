/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.utils

import android.net.TestUri
import chromahub.rhythm.app.shared.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusBroadcasterPolicyTest {

    private fun sampleSong(id: String = "12345"): Song {
        return Song(
            id = id,
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up, We're Dreaming",
            duration = 243_000L,
            uri = TestUri("content", "media/external/audio/media/12345")
        )
    }

    @Test
    fun resolveTrackId_preservesPositiveNumericIdsAndMasksStringHashes() {
        assertEquals(12345L, StatusBroadcaster.resolveTrackId("12345"))
        val streamingId = StatusBroadcaster.resolveTrackId("SUBSONIC::negative-hash-test-string-id")
        assertTrue(streamingId >= 0L)
    }

    @Test
    fun buildBroadcastFields_populatesPlayingPackageAndQueueMetadata() {
        val fields = StatusBroadcaster.buildBroadcastFields(
            song = sampleSong("42"),
            position = 91_234L,
            isPlaying = true,
            packageName = "chromahub.rhythm.app",
            queueSize = 12,
            queuePosition = 4,
            bluetoothLyricsMode = false
        )

        assertEquals(42L, fields.trackId)
        assertEquals("Midnight City", fields.track)
        assertEquals("M83", fields.artist)
        assertEquals("Hurry Up, We're Dreaming", fields.album)
        assertEquals(243_000L, fields.durationMs)
        assertEquals(91_234L, fields.positionMs)
        assertTrue(fields.isPlaying)
        assertEquals("chromahub.rhythm.app", fields.packageName)
        assertEquals(12, fields.queueSize)
        assertEquals(4, fields.queuePosition)
    }

    @Test
    fun buildBroadcastFields_formatsBluetoothLyricsAndClampsNegativeTimings() {
        val withLyric = StatusBroadcaster.buildBroadcastFields(
            song = sampleSong(),
            position = -500L,
            isPlaying = false,
            packageName = "",
            queueSize = -1,
            queuePosition = -2,
            bluetoothLyricsMode = true,
            currentLyricLine = "Waiting in a car"
        )
        assertEquals("Waiting in a car", withLyric.track)
        assertEquals("Midnight City - M83", withLyric.artist)
        assertEquals(0L, withLyric.positionMs)
        assertFalse(withLyric.isPlaying)
        assertEquals("chromahub.rhythm.app", withLyric.packageName)
        assertEquals(0, withLyric.queueSize)
        assertEquals(0, withLyric.queuePosition)

        val blankLyric = StatusBroadcaster.buildBroadcastFields(
            song = sampleSong(),
            position = 1000L,
            isPlaying = true,
            packageName = "chromahub.rhythm.app",
            bluetoothLyricsMode = true,
            currentLyricLine = "   "
        )
        assertEquals("No lyrics", blankLyric.track)
    }

    @Test
    fun filterBroadcastTargetPackages_deduplicatesAndExcludesOwnPackage() {
        val filtered = StatusBroadcaster.filterBroadcastTargetPackages(
            discoveredPackages = listOf(
                "org.kustom.widget",
                "chromahub.rhythm.app",
                "  ",
                "net.dinglisch.android.taskerm",
                "org.kustom.widget",
                "com.arn.scrobble"
            ),
            ownPackageName = "chromahub.rhythm.app"
        )

        assertEquals(
            listOf("org.kustom.widget", "net.dinglisch.android.taskerm", "com.arn.scrobble"),
            filtered
        )
    }
}
