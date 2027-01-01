/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryGridScalePolicyTest {

    @Test
    fun sanitizeColumns_clampsOutOfRangeValuesBetweenOneAndSix() {
        assertEquals(1, LibraryGridScale.sanitizeColumns(0))
        assertEquals(1, LibraryGridScale.sanitizeColumns(-5))
        assertEquals(1, LibraryGridScale.sanitizeColumns(1))
        assertEquals(2, LibraryGridScale.sanitizeColumns(2))
        assertEquals(3, LibraryGridScale.sanitizeColumns(3))
        assertEquals(4, LibraryGridScale.sanitizeColumns(4))
        assertEquals(5, LibraryGridScale.sanitizeColumns(5))
        assertEquals(6, LibraryGridScale.sanitizeColumns(6))
        assertEquals(6, LibraryGridScale.sanitizeColumns(12))
    }

    @Test
    fun fromViewTypeAndColumns_and_next_cycleCleanly() {
        assertEquals(LibraryGridScale.LIST, LibraryGridScale.fromViewTypeAndColumns(isGrid = false, columns = 6))
        assertFalse(LibraryGridScale.LIST.isGrid)

        val one = LibraryGridScale.LIST.next()
        assertEquals(LibraryGridScale.ONE_BY_ONE, one)
        assertTrue(one.isGrid)

        assertEquals(LibraryGridScale.TWO_BY_TWO, one.next())
        assertEquals(LibraryGridScale.THREE_BY_THREE, one.next().next())
        assertEquals(LibraryGridScale.FOUR_BY_FOUR, LibraryGridScale.THREE_BY_THREE.next())
        assertEquals(LibraryGridScale.FIVE_BY_FIVE, LibraryGridScale.FOUR_BY_FOUR.next())
        assertEquals(LibraryGridScale.SIX_BY_SIX, LibraryGridScale.FIVE_BY_FIVE.next())
        assertEquals(LibraryGridScale.LIST, LibraryGridScale.SIX_BY_SIX.next())
        assertEquals(LibraryGridScale.FIVE_BY_FIVE, LibraryGridScale.fromViewTypeAndColumns(isGrid = true, columns = 5))
    }
}
