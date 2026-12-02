/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.library

/**
 * Pure policy deciding whether automatic background/startup MediaStore scans should run.
 */
object LibraryScanPolicy {

    /**
     * Returns `true` when startup background MediaStore staleness scanning should proceed.
     *
     * When [manualScanOnly] is enabled, automatic startup scanning is suppressed once an initial
     * library scan has completed ([lastScanTimestampMs] > 0 or [cachedSongCount] > 0).
     */
    fun shouldRunAutoStartupScan(
        manualScanOnly: Boolean,
        cachedSongCount: Int,
        lastScanTimestampMs: Long,
        isStale: Boolean
    ): Boolean {
        if (manualScanOnly) {
            return cachedSongCount == 0 && lastScanTimestampMs <= 0L
        }
        return cachedSongCount == 0 || isStale
    }

    /**
     * Returns `true` when a MediaStore ContentObserver notification should trigger a background
     * library refresh.
     */
    fun shouldHandleMediaStoreObserverChange(
        manualScanOnly: Boolean,
        isStale: Boolean
    ): Boolean {
        return !manualScanOnly && isStale
    }
}
