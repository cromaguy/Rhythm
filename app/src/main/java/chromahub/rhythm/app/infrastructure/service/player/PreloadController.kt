/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.player

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.preload.DefaultPreloadManager
import androidx.media3.exoplayer.source.preload.TargetPreloadStatusControl
import chromahub.rhythm.app.shared.data.model.AppSettings

internal object PreloadWindowPolicy {
    const val MAX_PRELOAD_LIMIT = 5
    private const val WINDOW_LOOKBEHIND = 1
    private const val WINDOW_LOOKAHEAD_PADDING = 1

    fun computeWindowRange(queueSize: Int, currentPlayingIndex: Int, preloadLimit: Int): IntRange {
        if (queueSize <= 0) return IntRange.EMPTY
        val cappedLimit = preloadLimit.coerceIn(0, MAX_PRELOAD_LIMIT)
        if (currentPlayingIndex !in 0 until queueSize) {
            val end = (cappedLimit + WINDOW_LOOKAHEAD_PADDING).coerceAtMost(queueSize - 1)
            return 0..end
        }
        val start = (currentPlayingIndex - WINDOW_LOOKBEHIND).coerceAtLeast(0)
        val end = (currentPlayingIndex + cappedLimit + WINDOW_LOOKAHEAD_PADDING)
            .coerceAtMost(queueSize - 1)
        return start..end
    }
}

@OptIn(UnstableApi::class)
class PreloadController(
    private val context: Context,
    private val appSettings: AppSettings
) {
    companion object {
        private const val TAG = "PreloadController"
    }

    private var preloadManager: DefaultPreloadManager? = null
    private val targetPreloadStatusControl = PlaylistTargetPreloadStatusControl()
    private var queueSnapshot: List<MediaItem> = emptyList()
    private val registeredItems = LinkedHashMap<Int, MediaItem>()

    init {
        initialize()
    }

    fun initialize() {
        try {
            val limit = appSettings.effectivePreloadLimit.value.coerceIn(0, PreloadWindowPolicy.MAX_PRELOAD_LIMIT)
            targetPreloadStatusControl.preloadLimit = limit

            val mediaSourceFactory = RhythmMediaDataSourceFactory.createMediaSourceFactory(context)

            @Suppress("DEPRECATION")
            val builder = DefaultPreloadManager.Builder(context, targetPreloadStatusControl as TargetPreloadStatusControl<Int, DefaultPreloadManager.PreloadStatus>)
                .setMediaSourceFactory(mediaSourceFactory)

            preloadManager = builder.build()
            Log.d(TAG, "PreloadController: DefaultPreloadManager initialized with limit: $limit")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize DefaultPreloadManager, using fallback precaching", e)
        }
    }

    fun setPlayingIndex(index: Int) {
        targetPreloadStatusControl.currentPlayingIndex = index
        val manager = preloadManager ?: return
        manager.setCurrentPlayingIndex(index)
        syncWindow(manager, index)
        manager.invalidate()
    }

    fun updatePreloadLimit(limit: Int) {
        val coerced = limit.coerceIn(0, PreloadWindowPolicy.MAX_PRELOAD_LIMIT)
        if (targetPreloadStatusControl.preloadLimit == coerced) return
        targetPreloadStatusControl.preloadLimit = coerced
        val manager = preloadManager ?: return
        val index = targetPreloadStatusControl.currentPlayingIndex
        if (queueSnapshot.isNotEmpty()) {
            syncWindow(manager, index)
        }
        manager.invalidate()
    }

    fun addOrUpdateQueue(
        mediaItems: List<MediaItem>,
        currentPlayingIndex: Int = targetPreloadStatusControl.currentPlayingIndex
    ) {
        val manager = preloadManager ?: return
        manager.reset()
        registeredItems.clear()
        queueSnapshot = mediaItems.toList()
        targetPreloadStatusControl.currentPlayingIndex = currentPlayingIndex
        val window = PreloadWindowPolicy.computeWindowRange(
            queueSize = queueSnapshot.size,
            currentPlayingIndex = currentPlayingIndex,
            preloadLimit = targetPreloadStatusControl.preloadLimit
        )
        for (index in window) {
            val item = queueSnapshot[index]
            manager.add(item, index)
            registeredItems[index] = item
        }
        manager.invalidate()
    }

    fun remove(mediaItem: MediaItem) {
        preloadManager?.remove(mediaItem)
        val iterator = registeredItems.entries.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().value == mediaItem) {
                iterator.remove()
            }
        }
    }

    fun getPreloadedMediaSource(mediaItem: MediaItem): androidx.media3.exoplayer.source.MediaSource? {
        return preloadManager?.getMediaSource(mediaItem)
    }

    fun clear() {
        preloadManager?.reset()
        registeredItems.clear()
        queueSnapshot = emptyList()
    }

    fun release() {
        registeredItems.clear()
        queueSnapshot = emptyList()
        preloadManager?.release()
        preloadManager = null
    }

    private fun syncWindow(manager: DefaultPreloadManager, currentPlayingIndex: Int) {
        if (queueSnapshot.isEmpty()) return
        val desiredWindow = PreloadWindowPolicy.computeWindowRange(
            queueSize = queueSnapshot.size,
            currentPlayingIndex = currentPlayingIndex,
            preloadLimit = targetPreloadStatusControl.preloadLimit
        )
        val staleIndices = registeredItems.keys.filter { it !in desiredWindow }
        for (staleIdx in staleIndices) {
            registeredItems.remove(staleIdx)?.let { manager.remove(it) }
        }
        for (idx in desiredWindow) {
            if (!registeredItems.containsKey(idx)) {
                val item = queueSnapshot[idx]
                manager.add(item, idx)
                registeredItems[idx] = item
            }
        }
    }

    private class PlaylistTargetPreloadStatusControl : TargetPreloadStatusControl<Int, DefaultPreloadManager.PreloadStatus> {
        var currentPlayingIndex: Int = C.INDEX_UNSET
        var preloadLimit: Int = 3

        override fun getTargetPreloadStatus(rankingData: Int): DefaultPreloadManager.PreloadStatus {
            if (currentPlayingIndex == C.INDEX_UNSET) {
                return DefaultPreloadManager.PreloadStatus.PRELOAD_STATUS_NOT_PRELOADED
            }
            
            val distance = rankingData - currentPlayingIndex
            return when {
                // Preload the next few songs
                distance in 1..preloadLimit -> {
                    // Stage: source prepared is excellent for warm caching and rapid starts
                    DefaultPreloadManager.PreloadStatus.PRELOAD_STATUS_SOURCE_PREPARED
                }
                // Everything else: still return a valid status but at minimum level
                else -> DefaultPreloadManager.PreloadStatus.PRELOAD_STATUS_NOT_PRELOADED
            }
        }
    }
}
