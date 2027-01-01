/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playlist

import chromahub.rhythm.app.shared.data.model.Playlist
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.util.StoragePathUtils
import java.util.concurrent.ConcurrentHashMap

/**
 * Tracks locally deleted songs in-memory so asynchronous refreshes, playlist saves,
 * and Room upserts never resurrect tracks removed from disk or MediaStore.
 */
class PlaylistDeletionTracker {
    private val deletedIds = ConcurrentHashMap.newKeySet<String>()
    private val deletedUris = ConcurrentHashMap.newKeySet<String>()
    private val deletedPaths = ConcurrentHashMap.newKeySet<String>()

    fun recordDeleted(song: Song) {
        if (song.id.isNotBlank()) {
            deletedIds.add(song.id)
        }
        val uriString = song.uri.toString()
        if (uriString.isNotBlank()) {
            deletedUris.add(uriString)
        }
        extractNormalizedPath(song)?.let { deletedPaths.add(it) }
    }

    fun matchesId(songId: String): Boolean = songId.isNotBlank() && deletedIds.contains(songId)

    fun matches(song: Song): Boolean {
        if (deletedIds.contains(song.id)) return true
        val uriString = song.uri.toString()
        if (uriString.isNotBlank() && deletedUris.contains(uriString)) return true
        val normPath = extractNormalizedPath(song)
        return normPath != null && deletedPaths.contains(normPath)
    }

    fun prunePlaylist(
        playlist: Playlist,
        isConfirmedDeleted: (Song) -> Boolean = { false }
    ): Playlist {
        val filtered = playlist.songs.filterNot { song ->
            matches(song) || isConfirmedDeleted(song)
        }
        return if (filtered.size == playlist.songs.size) {
            playlist
        } else {
            playlist.copy(songs = filtered, dateModified = System.currentTimeMillis())
        }
    }

    fun filterSongsForPersistence(
        playlists: List<Playlist>,
        activeLibrarySongIds: Set<String>,
        isSongPresentLocally: (Song) -> Boolean
    ): List<Song> {
        return playlists.asSequence()
            .flatMap { it.songs.asSequence() }
            .distinctBy { it.id }
            .filter { song ->
                !matches(song) && (
                    song.id in activeLibrarySongIds ||
                        isStreamingUri(song.uri.toString()) ||
                        isSongPresentLocally(song)
                    )
            }
            .toList()
    }

    companion object {
        fun isStreamingUri(uriString: String?): Boolean {
            if (uriString.isNullOrBlank()) return false
            return uriString.startsWith("http://", ignoreCase = true) ||
                uriString.startsWith("https://", ignoreCase = true) ||
                uriString.startsWith("streaming://", ignoreCase = true)
        }

        fun extractNormalizedPath(song: Song): String? {
            val rawPath = song.path?.takeIf { it.isNotBlank() }
                ?: runCatching {
                    if (song.uri.scheme == "file") song.uri.path else null
                }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: return null
            return StoragePathUtils.sanitizeAndNormalizePath(rawPath).takeIf { it.isNotEmpty() }
        }

        fun resolveStorageVolumeRoot(normalizedPath: String): String? {
            val clean = StoragePathUtils.sanitizeAndNormalizePath(normalizedPath)
            if (!clean.startsWith("/")) return null
            val parts = clean.split('/').filter { it.isNotEmpty() }
            return when {
                parts.size >= 3 && parts[0] == "storage" && parts[1] == "emulated" ->
                    "/storage/emulated/${parts[2]}"
                parts.size >= 2 && parts[0] == "storage" ->
                    "/storage/${parts[1]}"
                parts.size >= 3 && parts[0] == "mnt" && parts[1] == "media_rw" ->
                    "/mnt/media_rw/${parts[2]}"
                parts.size >= 2 && parts[0] == "mnt" ->
                    "/mnt/${parts[1]}"
                parts.isNotEmpty() -> "/${parts[0]}"
                else -> null
            }
        }

        fun isLocalSongConfirmedDeleted(
            isStreaming: Boolean,
            normalizedPath: String?,
            uriString: String?,
            fileExists: (String) -> Boolean,
            volumeRootExists: (String) -> Boolean,
            isContentUriPresent: (() -> Boolean)?
        ): Boolean {
            if (isStreaming) return false
            if (!normalizedPath.isNullOrBlank()) {
                val volumeRoot = resolveStorageVolumeRoot(normalizedPath)
                if (volumeRoot != null && !volumeRootExists(volumeRoot)) {
                    return false
                }
                return !fileExists(normalizedPath)
            }
            if (!uriString.isNullOrBlank() && uriString.startsWith("content://", ignoreCase = true)) {
                return isContentUriPresent?.invoke() == false
            }
            return uriString.isNullOrBlank()
        }
    }
}
