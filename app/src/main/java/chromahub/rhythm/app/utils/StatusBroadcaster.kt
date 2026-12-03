/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.utils

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import chromahub.rhythm.app.shared.data.model.Song

/**
 * StatusBroadcaster handles broadcasting playback status to third-party apps
 * like Tasker, KWGT (Kustom Widget), Zooper, Pano Scrobbler, and other automation tools.
 *
 * Implements the standard Android music player broadcast protocol (`com.android.music.metachanged`,
 * `com.android.music.playstatechanged`, and `com.android.music.queuechanged`) and targets both
 * dynamic receivers and explicit installed widget/automation packages for Android 8+ compatibility.
 */
class StatusBroadcaster(private val context: Context) {

    internal data class StatusBroadcastFields(
        val trackId: Long,
        val artist: String,
        val album: String,
        val track: String,
        val durationMs: Long,
        val positionMs: Long,
        val isPlaying: Boolean,
        val packageName: String,
        val queueSize: Int,
        val queuePosition: Int
    )

    companion object {
        private const val TAG = "StatusBroadcaster"

        // Standard Android music player broadcast actions
        const val ACTION_META_CHANGED = "com.android.music.metachanged"
        const val ACTION_PLAYSTATE_CHANGED = "com.android.music.playstatechanged"
        const val ACTION_QUEUE_CHANGED = "com.android.music.queuechanged"

        // Standard extras used by KWGT, Tasker, and scrobblers
        const val EXTRA_ID = "id"
        const val EXTRA_ARTIST = "artist"
        const val EXTRA_ALBUM = "album"
        const val EXTRA_TRACK = "track"
        const val EXTRA_DURATION = "duration"
        const val EXTRA_POSITION = "position"
        const val EXTRA_PLAYING = "playing"
        const val EXTRA_PACKAGE = "package"

        // Additional extras for enhanced compatibility
        const val EXTRA_LIST_SIZE = "ListSize"
        const val EXTRA_LIST_POSITION = "ListPosition"

        private const val DEFAULT_BLUETOOTH_LYRIC_LINE = "No lyrics"
        private const val DEFAULT_PACKAGE_NAME = "chromahub.rhythm.app"

        internal val KNOWN_COMPATIBLE_RECEIVER_PACKAGES = listOf(
            "org.kustom.widget",
            "org.kustom.widget.pro",
            "org.kustom.wallpaper",
            "org.kustom.wallpaper.pro",
            "org.kustom.lockscreen",
            "net.dinglisch.android.taskerm",
            "com.arlosoft.macrodroid",
            "com.arn.scrobble",
            "org.zooper.zwfree",
            "org.zooper.zwpro"
        )

        internal fun resolveTrackId(songId: String): Long {
            return songId.toLongOrNull()?.takeIf { it > 0L }
                ?: (songId.hashCode().toLong() and 0x7fffffffL)
        }

        internal fun buildBroadcastFields(
            song: Song,
            position: Long,
            isPlaying: Boolean,
            packageName: String,
            queueSize: Int = 0,
            queuePosition: Int = 0,
            bluetoothLyricsMode: Boolean = false,
            currentLyricLine: String? = null
        ): StatusBroadcastFields {
            val mergedTitleArtist = listOf(song.title, song.artist)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .joinToString(" - ")
                .ifBlank { song.title }
            val artistMetadata = if (bluetoothLyricsMode) mergedTitleArtist else song.artist
            val trackMetadata = if (bluetoothLyricsMode) {
                currentLyricLine?.takeIf { it.isNotBlank() } ?: DEFAULT_BLUETOOTH_LYRIC_LINE
            } else {
                song.title
            }
            return StatusBroadcastFields(
                trackId = resolveTrackId(song.id),
                artist = artistMetadata,
                album = song.album,
                track = trackMetadata,
                durationMs = song.duration.coerceAtLeast(0L),
                positionMs = position.coerceAtLeast(0L),
                isPlaying = isPlaying,
                packageName = packageName.ifBlank { DEFAULT_PACKAGE_NAME },
                queueSize = queueSize.coerceAtLeast(0),
                queuePosition = queuePosition.coerceAtLeast(0)
            )
        }

        internal fun filterBroadcastTargetPackages(
            discoveredPackages: Iterable<String>,
            ownPackageName: String
        ): List<String> {
            return discoveredPackages
                .asSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != ownPackageName }
                .distinct()
                .toList()
        }
    }

    private fun resolvedAppPackageName(): String {
        return runCatching { context.packageName }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: DEFAULT_PACKAGE_NAME
    }

    private fun applyTrackFields(intent: Intent, fields: StatusBroadcastFields) {
        intent.apply {
            putExtra(EXTRA_ID, fields.trackId)
            putExtra(EXTRA_ARTIST, fields.artist)
            putExtra(EXTRA_ALBUM, fields.album)
            putExtra(EXTRA_TRACK, fields.track)
            putExtra(EXTRA_DURATION, fields.durationMs)
            putExtra(EXTRA_POSITION, fields.positionMs)
            putExtra(EXTRA_PLAYING, fields.isPlaying)
            putExtra(EXTRA_PACKAGE, fields.packageName)

            if (fields.queueSize > 0) {
                putExtra(EXTRA_LIST_SIZE, fields.queueSize)
                putExtra(EXTRA_LIST_POSITION, fields.queuePosition)
            }
        }
    }

    private fun dispatchStatusBroadcast(baseIntent: Intent) {
        val ownPackage = resolvedAppPackageName()
        // Implicit broadcast for dynamically registered in-memory receivers (e.g. live KWGT service).
        context.sendBroadcast(Intent(baseIntent).apply { setPackage(null) })

        // Explicit package delivery guarantees manifest-registered receivers still wake on Android 8+.
        val action = baseIntent.action ?: return
        val targetPackages = collectTargetPackages(action, ownPackage)
        for (targetPackage in targetPackages) {
            runCatching {
                context.sendBroadcast(Intent(baseIntent).apply { setPackage(targetPackage) })
            }.onFailure { e ->
                Log.w(TAG, "Failed explicit broadcast to $targetPackage for $action", e)
            }
        }
    }

    private fun collectTargetPackages(action: String, ownPackage: String): List<String> {
        val pm = runCatching { context.packageManager }.getOrNull() ?: return emptyList()
        val candidates = ArrayList<String>()

        try {
            @Suppress("DEPRECATION")
            val resolved = pm.queryBroadcastReceivers(Intent(action), 0)
            resolved.forEach { info ->
                info.activityInfo?.packageName?.let { candidates.add(it) }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Unable to query broadcast receivers for $action", e)
        }

        for (knownPkg in KNOWN_COMPATIBLE_RECEIVER_PACKAGES) {
            val isInstalled = runCatching {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(knownPkg, 0)
                true
            }.getOrDefault(false)
            if (isInstalled) {
                candidates.add(knownPkg)
            }
        }

        return filterBroadcastTargetPackages(candidates, ownPackage)
    }

    /**
     * Broadcast track metadata change (including current play state and package identity).
     */
    fun broadcastMetadataChanged(
        song: Song,
        position: Long = 0L,
        queueSize: Int = 0,
        queuePosition: Int = 0,
        bluetoothLyricsMode: Boolean = false,
        currentLyricLine: String? = null,
        isPlaying: Boolean = true
    ) {
        try {
            val fields = buildBroadcastFields(
                song = song,
                position = position,
                isPlaying = isPlaying,
                packageName = resolvedAppPackageName(),
                queueSize = queueSize,
                queuePosition = queuePosition,
                bluetoothLyricsMode = bluetoothLyricsMode,
                currentLyricLine = currentLyricLine
            )
            val intent = Intent(ACTION_META_CHANGED).also { applyTrackFields(it, fields) }
            dispatchStatusBroadcast(intent)
            Log.d(
                TAG,
                "Broadcast metadata: artist='${fields.artist}', track='${fields.track}', playing=${fields.isPlaying}, mode=${if (bluetoothLyricsMode) "bluetooth_lyrics" else "standard"}"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error broadcasting metadata change", e)
        }
    }

    /**
     * Broadcast playback state change (and current track metadata when available).
     */
    fun broadcastPlaystateChanged(
        isPlaying: Boolean,
        position: Long = 0L,
        song: Song? = null,
        queueSize: Int = 0,
        queuePosition: Int = 0,
        bluetoothLyricsMode: Boolean = false,
        currentLyricLine: String? = null
    ) {
        try {
            val appPkg = resolvedAppPackageName()
            val intent = Intent(ACTION_PLAYSTATE_CHANGED).apply {
                if (song != null) {
                    val fields = buildBroadcastFields(
                        song = song,
                        position = position,
                        isPlaying = isPlaying,
                        packageName = appPkg,
                        queueSize = queueSize,
                        queuePosition = queuePosition,
                        bluetoothLyricsMode = bluetoothLyricsMode,
                        currentLyricLine = currentLyricLine
                    )
                    applyTrackFields(this, fields)
                } else {
                    putExtra(EXTRA_PLAYING, isPlaying)
                    putExtra(EXTRA_POSITION, position.coerceAtLeast(0L))
                    putExtra(EXTRA_PACKAGE, appPkg)
                }
            }

            dispatchStatusBroadcast(intent)
            Log.d(TAG, "Broadcast playstate: playing=$isPlaying, position=$position")
        } catch (e: Exception) {
            Log.e(TAG, "Error broadcasting playstate change", e)
        }
    }

    /**
     * Broadcast queue size/index changes for widgets and automation listeners.
     */
    fun broadcastQueueChanged(queueSize: Int, queuePosition: Int = 0) {
        if (queueSize <= 0) return
        try {
            val intent = Intent(ACTION_QUEUE_CHANGED).apply {
                putExtra(EXTRA_LIST_SIZE, queueSize)
                putExtra(EXTRA_LIST_POSITION, queuePosition.coerceAtLeast(0))
                putExtra(EXTRA_PACKAGE, resolvedAppPackageName())
            }
            dispatchStatusBroadcast(intent)
            Log.d(TAG, "Broadcast queue changed: size=$queueSize, pos=$queuePosition")
        } catch (e: Exception) {
            Log.e(TAG, "Error broadcasting queue change", e)
        }
    }

    /**
     * Broadcast complete status update (metadata + playstate).
     */
    fun broadcastNowPlaying(
        song: Song,
        isPlaying: Boolean,
        position: Long = 0L,
        queueSize: Int = 0,
        queuePosition: Int = 0,
        bluetoothLyricsMode: Boolean = false,
        currentLyricLine: String? = null
    ) {
        broadcastMetadataChanged(
            song = song,
            position = position,
            queueSize = queueSize,
            queuePosition = queuePosition,
            bluetoothLyricsMode = bluetoothLyricsMode,
            currentLyricLine = currentLyricLine,
            isPlaying = isPlaying
        )
        broadcastPlaystateChanged(
            isPlaying = isPlaying,
            position = position,
            song = song,
            queueSize = queueSize,
            queuePosition = queuePosition,
            bluetoothLyricsMode = bluetoothLyricsMode,
            currentLyricLine = currentLyricLine
        )
    }
}
