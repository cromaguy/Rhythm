/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchNormalizationTest {

    @Test
    fun foldForSearch_stripsLatinDiacriticsAndLowercases() {
        assertEquals("dario gomez", "Darío Gómez".foldForSearch())
        assertEquals("cafe resume naive", "Café Résumé Naïve".foldForSearch())
        assertEquals("sao paulo", "São Paulo".foldForSearch())
    }

    @Test
    fun containsIgnoreAccents_matchesWithOrWithoutAccents() {
        assertTrue("Darío Gómez".containsIgnoreAccents("dario gomez"))
        assertTrue("Darío Gómez".containsIgnoreAccents("Darío"))
        assertTrue("Café del Mar".containsIgnoreAccents("cafe"))
        assertFalse("Darío Gómez".containsIgnoreAccents("shakira"))
    }

    @Test
    fun foldForSearch_preservesNonLatinScripts() {
        assertEquals("夜に駆ける", "夜に駆ける".foldForSearch())
        assertTrue("오솔길 Path".containsIgnoreAccents("path"))
    }
}
