/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.library

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryScanPolicyTest {

    @Test
    fun shouldRunAutoStartupScan_skipsStaleStartupRefreshInManualModeAfterFirstScan() {
        assertTrue(
            LibraryScanPolicy.shouldRunAutoStartupScan(
                manualScanOnly = true,
                cachedSongCount = 0,
                lastScanTimestampMs = 0L,
                isStale = true
            )
        )

        assertFalse(
            LibraryScanPolicy.shouldRunAutoStartupScan(
                manualScanOnly = true,
                cachedSongCount = 1200,
                lastScanTimestampMs = 1_700_000_000_000L,
                isStale = true
            )
        )
        assertFalse(
            LibraryScanPolicy.shouldRunAutoStartupScan(
                manualScanOnly = true,
                cachedSongCount = 0,
                lastScanTimestampMs = 1_700_000_000_000L,
                isStale = true
            )
        )
    }

    @Test
    fun shouldRunAutoStartupScan_and_observer_followAutomaticBehaviorWhenEnabled() {
        assertTrue(
            LibraryScanPolicy.shouldRunAutoStartupScan(
                manualScanOnly = false,
                cachedSongCount = 500,
                lastScanTimestampMs = 1_700_000_000_000L,
                isStale = true
            )
        )
        assertFalse(
            LibraryScanPolicy.shouldRunAutoStartupScan(
                manualScanOnly = false,
                cachedSongCount = 500,
                lastScanTimestampMs = 1_700_000_000_000L,
                isStale = false
            )
        )

        assertFalse(
            LibraryScanPolicy.shouldHandleMediaStoreObserverChange(
                manualScanOnly = true,
                isStale = true
            )
        )
        assertTrue(
            LibraryScanPolicy.shouldHandleMediaStoreObserverChange(
                manualScanOnly = false,
                isStale = true
            )
        )
    }
}
