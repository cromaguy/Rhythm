/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryGridScalePolicyTest {

    @Test
    fun sanitizeColumns_clampsOutOfRangeValuesBetweenOneAndThree() {
        assertEquals(1, LibraryGridScale.sanitizeColumns(0))
        assertEquals(1, LibraryGridScale.sanitizeColumns(-5))
        assertEquals(1, LibraryGridScale.sanitizeColumns(1))
        assertEquals(2, LibraryGridScale.sanitizeColumns(2))
        assertEquals(3, LibraryGridScale.sanitizeColumns(3))
        assertEquals(3, LibraryGridScale.sanitizeColumns(6))
    }

    @Test
    fun fromViewTypeAndColumns_and_next_cycleCleanly() {
        assertEquals(LibraryGridScale.LIST, LibraryGridScale.fromViewTypeAndColumns(isGrid = false, columns = 3))
        assertFalse(LibraryGridScale.LIST.isGrid)

        val one = LibraryGridScale.LIST.next()
        assertEquals(LibraryGridScale.ONE_BY_ONE, one)
        assertTrue(one.isGrid)

        assertEquals(LibraryGridScale.TWO_BY_TWO, one.next())
        assertEquals(LibraryGridScale.THREE_BY_THREE, one.next().next())
        assertEquals(LibraryGridScale.LIST, LibraryGridScale.THREE_BY_THREE.next())
    }
}
