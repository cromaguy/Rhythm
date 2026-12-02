/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playback

import chromahub.rhythm.app.shared.data.model.Song
import kotlin.random.Random

/**
 * Pure policy governing endless random shuffle queue extension when playback reaches the final
 * track with repeat disabled.
 */
object InfiniteShufflePolicy {

    const val DEFAULT_BATCH_SIZE: Int = 20
    private const val REPEAT_MODE_OFF: Int = 0

    fun shouldExtendQueue(
        infiniteShuffleEnabled: Boolean,
        isShuffleEnabled: Boolean,
        repeatMode: Int,
        hasNextMediaItem: Boolean,
        hasMediaItems: Boolean,
        isRhythmGuardBlocked: Boolean,
        isAlreadyExtending: Boolean
    ): Boolean {
        return infiniteShuffleEnabled &&
            isShuffleEnabled &&
            repeatMode == REPEAT_MODE_OFF &&
            !hasNextMediaItem &&
            hasMediaItems &&
            !isRhythmGuardBlocked &&
            !isAlreadyExtending
    }

    /**
     * Picks up to [batchSize] randomly shuffled songs to extend the queue.
     *
     * Prefers library songs that are not yet in [currentQueueSongs] so tracks do not repeat until
     * the library has been cycled through; once exhausted, reshuffles from the full pool while
     * avoiding an immediate repeat of [currentSongId] whenever alternatives exist.
     */
    fun selectNextBatch(
        librarySongs: List<Song>,
        currentQueueSongs: List<Song>,
        currentSongId: String?,
        batchSize: Int = DEFAULT_BATCH_SIZE,
        random: Random = Random.Default
    ): List<Song> {
        if (batchSize <= 0) return emptyList()
        val distinctLibrary = librarySongs.distinctBy { it.id }
        val pool = distinctLibrary.ifEmpty { currentQueueSongs.distinctBy { it.id } }
        if (pool.isEmpty()) return emptyList()

        val queuedIds = currentQueueSongs.mapTo(HashSet(currentQueueSongs.size)) { it.id }
        val unqueued = distinctLibrary.filter { it.id !in queuedIds && it.id != currentSongId }
        if (unqueued.isNotEmpty()) {
            return unqueued.shuffled(random).take(batchSize)
        }

        val candidates = pool.filter { it.id != currentSongId }.ifEmpty { pool }
        return candidates.shuffled(random).take(batchSize)
    }
}
