/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.player

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.preload.DefaultPreloadManager
import androidx.media3.exoplayer.source.preload.MediaSourceFactorySupplier
import androidx.media3.exoplayer.source.preload.TargetPreloadStatusControl
import chromahub.rhythm.app.shared.data.model.AppSettings
import java.util.Locale

internal object PreloadWindowPolicy {
    const val MAX_PRELOAD_LIMIT = 5
    const val PRECACHE_DURATION_MS = 15_000L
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

    fun isRemoteCacheableScheme(scheme: String?): Boolean {
        return when (scheme?.lowercase(Locale.ROOT)) {
            "http", "https", "streaming" -> true
            else -> false
        }
    }

    fun resolveStreamingCacheKey(scheme: String?, lastPathSegment: String?, existingCustomKey: String?): String? {
        if (!existingCustomKey.isNullOrBlank()) return existingCustomKey
        if (scheme?.equals("streaming", ignoreCase = true) == true && !lastPathSegment.isNullOrBlank()) {
            return "streaming_$lastPathSegment"
        }
        return null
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

            val appContext = context.applicationContext
            val cache = AudioCacheManager.getCache(appContext)
            val upstreamFactory = RhythmMediaDataSourceFactory.createResolvingUpstreamDataSourceFactory(appContext)
            val factorySupplier = RhythmMediaSourceFactorySupplier(appContext)

            preloadManager = DefaultPreloadManager.Builder(appContext, targetPreloadStatusControl)
                .setCache(cache)
                .setDataSourceFactory(upstreamFactory)
                .setMediaSourceFactorySupplier(factorySupplier)
                .build()
            Log.d(TAG, "PreloadController: DefaultPreloadManager initialized (cache-range mode, limit: $limit)")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize DefaultPreloadManager", e)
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
            if (isRemoteCacheable(item)) {
                val cacheItem = withConsistentCacheKey(item)
                manager.add(cacheItem, index)
                registeredItems[index] = cacheItem
            }
        }
        manager.invalidate()
    }

    fun remove(mediaItem: MediaItem) {
        val manager = preloadManager
        val iterator = registeredItems.entries.iterator()
        while (iterator.hasNext()) {
            val stored = iterator.next().value
            if (stored == mediaItem || stored.mediaId == mediaItem.mediaId) {
                manager?.remove(stored)
                iterator.remove()
            }
        }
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
                if (isRemoteCacheable(item)) {
                    val cacheItem = withConsistentCacheKey(item)
                    manager.add(cacheItem, idx)
                    registeredItems[idx] = cacheItem
                }
            }
        }
    }

    private fun isRemoteCacheable(item: MediaItem): Boolean {
        return PreloadWindowPolicy.isRemoteCacheableScheme(item.localConfiguration?.uri?.scheme)
    }

    private fun withConsistentCacheKey(item: MediaItem): MediaItem {
        val local = item.localConfiguration ?: return item
        val resolvedKey = PreloadWindowPolicy.resolveStreamingCacheKey(
            scheme = local.uri.scheme,
            lastPathSegment = local.uri.lastPathSegment,
            existingCustomKey = local.customCacheKey
        ) ?: return item
        if (local.customCacheKey == resolvedKey) return item
        return item.buildUpon()
            .setUri(local.uri)
            .setCustomCacheKey(resolvedKey)
            .build()
    }

    private class RhythmMediaSourceFactorySupplier(
        private val appContext: Context
    ) : MediaSourceFactorySupplier {
        private var cache: Cache? = null
        private var dataSourceFactory: DataSource.Factory? = null

        override fun setCache(cache: Cache?): MediaSourceFactorySupplier {
            this.cache = cache
            return this
        }

        override fun setDataSourceFactory(dataSourceFactory: DataSource.Factory?): MediaSourceFactorySupplier {
            this.dataSourceFactory = dataSourceFactory
            return this
        }

        override fun get(): MediaSource.Factory {
            val upstream = dataSourceFactory
                ?: RhythmMediaDataSourceFactory.createResolvingUpstreamDataSourceFactory(appContext)
            val resolvedFactory = cache?.let { activeCache ->
                CacheDataSource.Factory()
                    .setCache(activeCache)
                    .setUpstreamDataSourceFactory(upstream)
                    .setCacheWriteDataSinkFactory(null)
            } ?: upstream
            return DefaultMediaSourceFactory(appContext, RhythmMediaDataSourceFactory.createExtractorsFactory())
                .setDataSourceFactory(resolvedFactory)
        }
    }

    private class PlaylistTargetPreloadStatusControl : TargetPreloadStatusControl<Int, DefaultPreloadManager.PreloadStatus> {
        var currentPlayingIndex: Int = C.INDEX_UNSET
        var preloadLimit: Int = 3

        override fun getTargetPreloadStatus(rankingData: Int): DefaultPreloadManager.PreloadStatus {
            if (currentPlayingIndex == C.INDEX_UNSET || preloadLimit <= 0) {
                return DefaultPreloadManager.PreloadStatus.PRELOAD_STATUS_NOT_PRELOADED
            }

            val distance = rankingData - currentPlayingIndex
            return if (distance in 1..preloadLimit) {
                DefaultPreloadManager.PreloadStatus.specifiedRangeCached(
                    0L,
                    PreloadWindowPolicy.PRECACHE_DURATION_MS
                )
            } else {
                DefaultPreloadManager.PreloadStatus.PRELOAD_STATUS_NOT_PRELOADED
            }
        }
    }
}
