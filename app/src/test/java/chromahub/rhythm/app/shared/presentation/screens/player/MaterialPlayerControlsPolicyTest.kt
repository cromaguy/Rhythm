/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaterialPlayerControlsPolicyTest {

    @Test
    fun resolveBarActionIds_defaultsToLyricsDeviceQueueAndMore() {
        val order = MaterialPlayerControlsPolicy.sanitizeCenterOrder(null)
        val hidden = MaterialPlayerControlsPolicy.resolveInitialHiddenCenterActions(
            rawHidden = null,
            rawOrder = null
        )

        assertEquals(
            listOf("LYRICS", "DEVICE", "QUEUE", "MORE"),
            MaterialPlayerControlsPolicy.resolveBarActionIds(order, hidden)
        )
    }

    @Test
    fun resolveBarActionIds_locksLyricsLeftAndMoreRightAndCapsCenterAtTwo() {
        val order = MaterialPlayerControlsPolicy.sanitizeCenterOrderList(
            listOf("MORE", "SPEED", "LYRICS", "SHUFFLE", "DEVICE", "QUEUE")
        )
        assertFalse(order.contains("LYRICS"))
        assertFalse(order.contains("MORE"))

        val bar = MaterialPlayerControlsPolicy.resolveBarActionIds(
            order = order,
            hidden = setOf("DEVICE", "QUEUE")
        )
        assertEquals("LYRICS", bar.first())
        assertEquals("MORE", bar.last())
        assertEquals(listOf("LYRICS", "SPEED", "SHUFFLE", "MORE"), bar)
    }

    @Test
    fun legacyTopOrderMigration_preservesCustomDeviceQueueSwap() {
        val order = MaterialPlayerControlsPolicy.sanitizeCenterOrder("QUEUE,DEVICE,MORE")
        val hidden = MaterialPlayerControlsPolicy.resolveInitialHiddenCenterActions(
            rawHidden = null,
            rawOrder = "QUEUE,DEVICE,MORE"
        )

        assertEquals(
            listOf("LYRICS", "QUEUE", "DEVICE", "MORE"),
            MaterialPlayerControlsPolicy.resolveBarActionIds(order, hidden)
        )
        assertTrue(hidden.contains("FAVORITE"))
        assertFalse(hidden.contains("QUEUE"))
        assertFalse(hidden.contains("DEVICE"))
    }

    @Test
    fun lyricsOptionsBar_matchesPlayerBarHeightAndPushesExtrasToOverflow() {
        val syncedBar = MaterialLyricsOptionsPolicy.resolveBarActionIds(hasSyncedLyrics = true)
        assertEquals(
            listOf(
                MaterialLyricsOptionsPolicy.ACTION_EXIT,
                MaterialLyricsOptionsPolicy.ACTION_SYNC_TUNER,
                MaterialLyricsOptionsPolicy.ACTION_EDIT,
                MaterialLyricsOptionsPolicy.ACTION_MORE
            ),
            syncedBar
        )
        assertEquals(MaterialLyricsOptionsPolicy.MAX_BAR_ACTIONS, syncedBar.size)

        val plainBar = MaterialLyricsOptionsPolicy.resolveBarActionIds(hasSyncedLyrics = false)
        assertEquals(
            listOf(
                MaterialLyricsOptionsPolicy.ACTION_EXIT,
                MaterialLyricsOptionsPolicy.ACTION_EDIT,
                MaterialLyricsOptionsPolicy.ACTION_MORE
            ),
            plainBar
        )
        assertTrue(plainBar.size <= MaterialLyricsOptionsPolicy.MAX_BAR_ACTIONS)

        val overflow = MaterialLyricsOptionsPolicy.resolveOverflowActionIds()
        assertFalse(overflow.contains(MaterialLyricsOptionsPolicy.ACTION_EDIT))
        assertFalse(overflow.contains(MaterialLyricsOptionsPolicy.ACTION_SYNC_TUNER))
        assertEquals(
            listOf(
                MaterialLyricsOptionsPolicy.ACTION_ROMANIZATION,
                MaterialLyricsOptionsPolicy.ACTION_TRANSLATION,
                MaterialLyricsOptionsPolicy.ACTION_SHARE_CARD,
                MaterialLyricsOptionsPolicy.ACTION_SETTINGS
            ),
            overflow
        )
    }

    @Test
    fun resolveQueueNavigationDirection_handlesForwardBackwardWrapAndExplicit() {
        assertEquals(
            1,
            MaterialPlayerControlsPolicy.resolveQueueNavigationDirection(
                currentPosition = 3,
                previousPosition = 2,
                queueTotal = 8
            )
        )
        assertEquals(
            -1,
            MaterialPlayerControlsPolicy.resolveQueueNavigationDirection(
                currentPosition = 1,
                previousPosition = 2,
                queueTotal = 8
            )
        )
        // Wrapping past the end of the queue (track 8 -> track 1) moves forward (+1).
        assertEquals(
            1,
            MaterialPlayerControlsPolicy.resolveQueueNavigationDirection(
                currentPosition = 1,
                previousPosition = 8,
                queueTotal = 8
            )
        )
        // Explicit previous button/swipe keeps backward (-1) direction even on 2-track queues.
        assertEquals(
            -1,
            MaterialPlayerControlsPolicy.resolveQueueNavigationDirection(
                currentPosition = 1,
                previousPosition = 2,
                queueTotal = 2,
                explicitDirection = -1
            )
        )
        assertEquals(
            1,
            MaterialPlayerControlsPolicy.resolveQueueNavigationDirection(
                currentPosition = 2,
                previousPosition = 9,
                queueTotal = 12,
                isShuffleEnabled = true
            )
        )
        assertEquals(
            1,
            MaterialPlayerControlsPolicy.resolveQueueNavigationDirection(
                currentPosition = 1,
                previousPosition = 5,
                queueTotal = 12,
                explicitDirection = 1,
                isShuffleEnabled = true
            )
        )
        assertEquals(
            -1,
            MaterialPlayerControlsPolicy.resolveQueueNavigationDirection(
                currentPosition = 10,
                previousPosition = 2,
                queueTotal = 12,
                explicitDirection = -1,
                isShuffleEnabled = true
            )
        )
        assertEquals(
            1,
            MaterialPlayerControlsPolicy.resolveQueueNavigationDirection(
                currentPosition = 1,
                previousPosition = 1,
                queueTotal = 1
            )
        )
        assertEquals(
            1,
            MaterialPlayerControlsPolicy.resolveQueueNavigationDirection(
                currentPosition = 4,
                previousPosition = 4,
                queueTotal = 10
            )
        )
    }
}
