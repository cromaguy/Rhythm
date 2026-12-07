/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.player

import android.net.TestUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueTimelinePolicyTest {

    @Test
    fun hasQueueStructureChanged_returnsFalse_forMetadataOnlyUpdateAtNonZeroIndex() {
        val initial = QueueTimelinePolicy.QueueStructureSnapshot(
            items = listOf(
                QueueTimelinePolicy.QueueItemIdentity("song-0", "content://media/0"),
                QueueTimelinePolicy.QueueItemIdentity("song-1", "content://media/1"),
                QueueTimelinePolicy.QueueItemIdentity("song-2", "content://media/2")
            ),
            currentIndex = 2
        )
        val afterMetadataEdit = QueueTimelinePolicy.QueueStructureSnapshot(
            items = listOf(
                QueueTimelinePolicy.QueueItemIdentity("song-0", "content://media/0"),
                QueueTimelinePolicy.QueueItemIdentity("song-1", "content://media/1"),
                QueueTimelinePolicy.QueueItemIdentity("song-2", "content://media/2")
            ),
            currentIndex = 2
        )

        assertTrue(QueueTimelinePolicy.hasQueueStructureChanged(null, initial))
        assertFalse(QueueTimelinePolicy.hasQueueStructureChanged(initial, afterMetadataEdit))
    }

    @Test
    fun hasQueueStructureChanged_detectsIndexAddRemoveReorderAndUriChange() {
        val base = QueueTimelinePolicy.QueueStructureSnapshot(
            items = listOf(
                QueueTimelinePolicy.QueueItemIdentity("song-0", "content://media/0"),
                QueueTimelinePolicy.QueueItemIdentity("song-1", "content://media/1")
            ),
            currentIndex = 1
        )

        val indexChanged = base.copy(currentIndex = 0)
        assertTrue(QueueTimelinePolicy.hasQueueStructureChanged(base, indexChanged, requireSameCurrentIndex = true))
        assertFalse(QueueTimelinePolicy.hasQueueStructureChanged(base, indexChanged, requireSameCurrentIndex = false))

        val itemAdded = base.copy(
            items = base.items + QueueTimelinePolicy.QueueItemIdentity("song-2", "content://media/2")
        )
        assertTrue(QueueTimelinePolicy.hasQueueStructureChanged(base, itemAdded))

        val reordered = base.copy(items = base.items.reversed())
        assertTrue(QueueTimelinePolicy.hasQueueStructureChanged(base, reordered))

        val uriReplaced = base.copy(
            items = listOf(
                QueueTimelinePolicy.QueueItemIdentity("song-0", "content://media/0"),
                QueueTimelinePolicy.QueueItemIdentity("song-1", "content://media/99")
            )
        )
        assertTrue(QueueTimelinePolicy.hasQueueStructureChanged(base, uriReplaced))
    }

    @Test
    fun hasQueueStructureChanged_detectsShuffleRepeatAndNextIndexChanges() {
        val base = QueueTimelinePolicy.QueueStructureSnapshot(
            items = listOf(
                QueueTimelinePolicy.QueueItemIdentity("song-0", "content://media/0"),
                QueueTimelinePolicy.QueueItemIdentity("song-1", "content://media/1")
            ),
            currentIndex = 0,
            shuffleModeEnabled = false,
            repeatMode = Player.REPEAT_MODE_OFF,
            nextMediaItemIndex = 1
        )

        assertTrue(
            QueueTimelinePolicy.hasQueueStructureChanged(base, base.copy(shuffleModeEnabled = true))
        )
        assertTrue(
            QueueTimelinePolicy.hasQueueStructureChanged(base, base.copy(repeatMode = Player.REPEAT_MODE_ONE))
        )
        assertTrue(
            QueueTimelinePolicy.hasQueueStructureChanged(
                base.copy(currentIndex = 1, nextMediaItemIndex = 1),
                base.copy(currentIndex = 1, nextMediaItemIndex = 0)
            )
        )
        assertFalse(
            QueueTimelinePolicy.hasQueueStructureChanged(
                base,
                QueueTimelinePolicy.QueueStructureSnapshot(
                    items = base.items,
                    currentIndex = base.currentIndex,
                    shuffleModeEnabled = base.shuffleModeEnabled,
                    repeatMode = base.repeatMode,
                    nextMediaItemIndex = base.nextMediaItemIndex
                )
            )
        )
    }

    @Test
    fun shouldIgnoreMetadataOnlyTransition_onlyIgnoresSameIdPlaylistChanged() {
        assertTrue(
            QueueTimelinePolicy.shouldIgnoreMetadataOnlyTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED,
                currentMediaId = "song-42",
                lastHandledMediaId = "song-42"
            )
        )
        assertFalse(
            QueueTimelinePolicy.shouldIgnoreMetadataOnlyTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_AUTO,
                currentMediaId = "song-42",
                lastHandledMediaId = "song-42"
            )
        )
        assertFalse(
            QueueTimelinePolicy.shouldIgnoreMetadataOnlyTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_SEEK,
                currentMediaId = "song-42",
                lastHandledMediaId = "song-42"
            )
        )
        assertFalse(
            QueueTimelinePolicy.shouldIgnoreMetadataOnlyTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED,
                currentMediaId = "song-99",
                lastHandledMediaId = "song-42"
            )
        )
        assertFalse(
            QueueTimelinePolicy.shouldIgnoreMetadataOnlyTransition(
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED,
                currentMediaId = null,
                lastHandledMediaId = "song-42"
            )
        )
    }

    @Test
    fun applyMetadataUpdateToMediaItem_preservesMediaIdAndUriWhileUpdatingMetadata() {
        val sourceUri = TestUri("content", "media/external/audio/media/42")
        val artUri = TestUri("content", "media/external/images/media/100")
        val updatedArtUri = TestUri("content", "media/external/images/media/200")
        val originalItem = MediaItem.Builder()
            .setMediaId("42")
            .setUri(sourceUri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle("Original Title")
                    .setArtist("Original Artist")
                    .setAlbumTitle("Original Album")
                    .setArtworkUri(artUri)
                    .build()
            )
            .build()

        val lyricUpdated = QueueTimelinePolicy.applyMetadataUpdateToMediaItem(
            currentItem = originalItem,
            payload = QueueTimelinePolicy.MetadataUpdatePayload(
                expectedMediaId = "42",
                title = "Current lyric line",
                artist = "Original Title - Original Artist"
            )
        )

        assertEquals("42", lyricUpdated.mediaId)
        assertEquals(sourceUri.toString(), lyricUpdated.localConfiguration?.uri?.toString())
        assertEquals("Current lyric line", lyricUpdated.mediaMetadata.title?.toString())
        assertEquals("Original Title - Original Artist", lyricUpdated.mediaMetadata.artist?.toString())
        assertEquals("Original Album", lyricUpdated.mediaMetadata.albumTitle?.toString())
        assertEquals(artUri.toString(), lyricUpdated.mediaMetadata.artworkUri?.toString())

        val clearedArt = QueueTimelinePolicy.applyMetadataUpdateToMediaItem(
            currentItem = lyricUpdated,
            payload = QueueTimelinePolicy.MetadataUpdatePayload(
                expectedMediaId = "42",
                artworkUri = null,
                updateArtwork = true
            )
        )
        assertNull(clearedArt.mediaMetadata.artworkUri)

        val updatedArt = QueueTimelinePolicy.applyMetadataUpdateToMediaItem(
            currentItem = clearedArt,
            payload = QueueTimelinePolicy.MetadataUpdatePayload(
                expectedMediaId = "42",
                artworkUri = updatedArtUri,
                updateArtwork = true
            )
        )
        assertEquals(updatedArtUri.toString(), updatedArt.mediaMetadata.artworkUri?.toString())
    }
}
