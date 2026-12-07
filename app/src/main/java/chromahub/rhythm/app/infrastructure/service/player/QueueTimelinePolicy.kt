/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.player

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player

/**
 * Pure helper utilities for distinguishing structural queue mutations from metadata-only
 * current-item updates, avoiding redundant preload/crossfade resets and Media3 client masking bugs.
 */
internal object QueueTimelinePolicy {

    const val CMD_UPDATE_CURRENT_ITEM_METADATA = "UPDATE_CURRENT_ITEM_METADATA"

    const val EXTRA_ORIGINAL_TITLE = "chromahub.rhythm.app.extra.original_title"
    const val EXTRA_ORIGINAL_ARTIST = "chromahub.rhythm.app.extra.original_artist"
    const val EXTRA_ORIGINAL_ALBUM = "chromahub.rhythm.app.extra.original_album"

    private const val ARG_EXPECTED_MEDIA_ID = "expected_media_id"
    private const val ARG_TITLE = "title"
    private const val ARG_HAS_TITLE = "has_title"
    private const val ARG_ARTIST = "artist"
    private const val ARG_HAS_ARTIST = "has_artist"
    private const val ARG_ALBUM_TITLE = "album_title"
    private const val ARG_HAS_ALBUM_TITLE = "has_album_title"
    private const val ARG_ARTWORK_URI = "artwork_uri"
    private const val ARG_UPDATE_ARTWORK = "update_artwork"
    private const val ARG_ORIGINAL_TITLE = "original_title"
    private const val ARG_ORIGINAL_ARTIST = "original_artist"
    private const val ARG_ORIGINAL_ALBUM = "original_album"
    private const val ARG_FORCE_PREPARE = "force_prepare"
    private const val ARG_SEEK_POSITION_MS = "seek_position_ms"
    private const val ARG_SHOULD_PLAY = "should_play"

    data class QueueItemIdentity(
        val mediaId: String,
        val uriString: String?
    )

    data class QueueStructureSnapshot(
        val items: List<QueueItemIdentity>,
        val currentIndex: Int,
        val shuffleModeEnabled: Boolean = false,
        val repeatMode: Int = Player.REPEAT_MODE_OFF,
        val nextMediaItemIndex: Int = C.INDEX_UNSET
    )

    data class MetadataUpdatePayload(
        val expectedMediaId: String,
        val title: String? = null,
        val artist: String? = null,
        val albumTitle: String? = null,
        val artworkUri: Uri? = null,
        val updateArtwork: Boolean = false,
        val originalTitle: String? = null,
        val originalArtist: String? = null,
        val originalAlbum: String? = null,
        val forcePrepare: Boolean = false,
        val seekPositionMs: Long = -1L,
        val shouldPlay: Boolean = false
    ) {
        fun writeToBundle(target: Bundle): Bundle = target.apply {
            putString(ARG_EXPECTED_MEDIA_ID, expectedMediaId)
            putBoolean(ARG_HAS_TITLE, title != null)
            putString(ARG_TITLE, title)
            putBoolean(ARG_HAS_ARTIST, artist != null)
            putString(ARG_ARTIST, artist)
            putBoolean(ARG_HAS_ALBUM_TITLE, albumTitle != null)
            putString(ARG_ALBUM_TITLE, albumTitle)
            putBoolean(ARG_UPDATE_ARTWORK, updateArtwork)
            putString(ARG_ARTWORK_URI, artworkUri?.toString())
            putString(ARG_ORIGINAL_TITLE, originalTitle)
            putString(ARG_ORIGINAL_ARTIST, originalArtist)
            putString(ARG_ORIGINAL_ALBUM, originalAlbum)
            putBoolean(ARG_FORCE_PREPARE, forcePrepare)
            putLong(ARG_SEEK_POSITION_MS, seekPositionMs)
            putBoolean(ARG_SHOULD_PLAY, shouldPlay)
        }

        companion object {
            fun fromBundle(args: Bundle): MetadataUpdatePayload? {
                val expectedMediaId = args.getString(ARG_EXPECTED_MEDIA_ID)?.takeIf { it.isNotEmpty() }
                    ?: return null
                val title = if (args.getBoolean(ARG_HAS_TITLE, false)) args.getString(ARG_TITLE) else null
                val artist = if (args.getBoolean(ARG_HAS_ARTIST, false)) args.getString(ARG_ARTIST) else null
                val albumTitle = if (args.getBoolean(ARG_HAS_ALBUM_TITLE, false)) args.getString(ARG_ALBUM_TITLE) else null
                val updateArtwork = args.getBoolean(ARG_UPDATE_ARTWORK, false)
                val artworkUri = if (updateArtwork) {
                    args.getString(ARG_ARTWORK_URI)?.takeIf { it.isNotEmpty() }?.let(Uri::parse)
                } else {
                    null
                }
                return MetadataUpdatePayload(
                    expectedMediaId = expectedMediaId,
                    title = title,
                    artist = artist,
                    albumTitle = albumTitle,
                    artworkUri = artworkUri,
                    updateArtwork = updateArtwork,
                    originalTitle = args.getString(ARG_ORIGINAL_TITLE),
                    originalArtist = args.getString(ARG_ORIGINAL_ARTIST),
                    originalAlbum = args.getString(ARG_ORIGINAL_ALBUM),
                    forcePrepare = args.getBoolean(ARG_FORCE_PREPARE, false),
                    seekPositionMs = args.getLong(ARG_SEEK_POSITION_MS, -1L),
                    shouldPlay = args.getBoolean(ARG_SHOULD_PLAY, false)
                )
            }
        }
    }

    fun captureQueueStructure(player: Player): QueueStructureSnapshot {
        val count = player.mediaItemCount.coerceAtLeast(0)
        val items = ArrayList<QueueItemIdentity>(count)
        for (i in 0 until count) {
            val item = player.getMediaItemAt(i)
            items.add(
                QueueItemIdentity(
                    mediaId = item.mediaId,
                    uriString = item.localConfiguration?.uri?.toString()
                )
            )
        }
        val currentIdx = player.currentMediaItemIndex.takeIf { it in 0 until count } ?: C.INDEX_UNSET
        val nextIdx = player.nextMediaItemIndex.takeIf { it in 0 until count } ?: C.INDEX_UNSET
        return QueueStructureSnapshot(
            items = items,
            currentIndex = currentIdx,
            shuffleModeEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            nextMediaItemIndex = nextIdx
        )
    }

    fun hasQueueStructureChanged(
        previous: QueueStructureSnapshot?,
        current: QueueStructureSnapshot,
        requireSameCurrentIndex: Boolean = true
    ): Boolean {
        if (previous == null) return true
        if (previous.items != current.items) return true
        if (previous.shuffleModeEnabled != current.shuffleModeEnabled) return true
        if (previous.repeatMode != current.repeatMode) return true
        if (previous.nextMediaItemIndex != current.nextMediaItemIndex) return true
        return requireSameCurrentIndex && previous.currentIndex != current.currentIndex
    }

    fun shouldIgnoreMetadataOnlyTransition(
        reason: Int,
        currentMediaId: String?,
        lastHandledMediaId: String?
    ): Boolean {
        return reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED &&
            !currentMediaId.isNullOrEmpty() &&
            currentMediaId == lastHandledMediaId
    }

    fun applyMetadataUpdateToMediaItem(
        currentItem: MediaItem,
        payload: MetadataUpdatePayload,
        originalTitleExtraKey: String = EXTRA_ORIGINAL_TITLE,
        originalArtistExtraKey: String = EXTRA_ORIGINAL_ARTIST,
        originalAlbumExtraKey: String = EXTRA_ORIGINAL_ALBUM
    ): MediaItem {
        val existingMeta = currentItem.mediaMetadata
        val metaBuilder = existingMeta.buildUpon()
        if (payload.title != null) {
            metaBuilder.setTitle(payload.title)
        }
        if (payload.artist != null) {
            metaBuilder.setArtist(payload.artist)
        }
        if (payload.albumTitle != null) {
            metaBuilder.setAlbumTitle(payload.albumTitle)
        }
        if (payload.updateArtwork) {
            metaBuilder.setArtworkUri(payload.artworkUri)
        }
        if (
            payload.originalTitle != null ||
            payload.originalArtist != null ||
            payload.originalAlbum != null
        ) {
            val extras = Bundle(existingMeta.extras ?: Bundle()).apply {
                payload.originalTitle?.let { putString(originalTitleExtraKey, it) }
                payload.originalArtist?.let { putString(originalArtistExtraKey, it) }
                payload.originalAlbum?.let { putString(originalAlbumExtraKey, it) }
            }
            metaBuilder.setExtras(extras)
        }
        return currentItem.buildUpon()
            .setMediaMetadata(metaBuilder.build())
            .build()
    }
}
