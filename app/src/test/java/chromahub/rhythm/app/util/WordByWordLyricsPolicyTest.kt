/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WordByWordLyricsPolicyTest {

    @Test
    fun formatLineText_suppressesSyntheticSpacesInsideCjkRunsButPreservesLatinAndMixed() {
        val cjkSyllables = listOf(
            WordByWordWord("夜", isPart = false, timestamp = 100L, endtime = 200L),
            WordByWordWord("に", isPart = false, timestamp = 200L, endtime = 300L),
            WordByWordWord("駆", isPart = false, timestamp = 300L, endtime = 400L),
            WordByWordWord("け", isPart = false, timestamp = 400L, endtime = 500L),
            WordByWordWord("る", isPart = false, timestamp = 500L, endtime = 600L)
        )
        assertEquals("夜に駆ける", WordByWordLyricsPolicy.formatLineText(cjkSyllables))

        val englishWithPart = listOf(
            WordByWordWord("Hel", isPart = false, timestamp = 100L, endtime = 200L),
            WordByWordWord("lo", isPart = true, timestamp = 200L, endtime = 300L),
            WordByWordWord("world", isPart = false, timestamp = 300L, endtime = 450L),
            WordByWordWord("!", isPart = false, timestamp = 450L, endtime = 500L)
        )
        assertEquals("Hello world!", WordByWordLyricsPolicy.formatLineText(englishWithPart))

        val mixedCjkLatin = listOf(
            WordByWordWord("Hello", isPart = false, timestamp = 100L, endtime = 200L),
            WordByWordWord("世", isPart = false, timestamp = 200L, endtime = 300L),
            WordByWordWord("界", isPart = false, timestamp = 300L, endtime = 400L)
        )
        assertEquals("Hello 世界", WordByWordLyricsPolicy.formatLineText(mixedCjkLatin))
    }

    @Test
    fun buildWordRenderSegments_mapsExactCharSpansAfterCjkCollapse() {
        val words = listOf(
            WordByWordWord("你", isPart = false, timestamp = 0L, endtime = 100L),
            WordByWordWord("好", isPart = false, timestamp = 100L, endtime = 200L),
            WordByWordWord("world", isPart = false, timestamp = 200L, endtime = 400L)
        )
        val formatted = WordByWordLyricsPolicy.formatLineText(words)
        assertEquals("你好 world", formatted)
        val segments = WordByWordLyricsPolicy.buildWordRenderSegments(words)
        assertEquals(0 until 1, segments[0].startCharIndex until segments[0].endCharIndex)
        assertEquals(1 until 2, segments[1].startCharIndex until segments[1].endCharIndex)
        assertEquals(3 until 8, segments[2].startCharIndex until segments[2].endCharIndex)
        assertEquals("world", formatted.substring(segments[2].startCharIndex, segments[2].endCharIndex))
    }

    @Test
    fun resolveWordVisualState_distinguishesSweepCurrentOnlyAndStepStyles() {
        val sweptPassed = WordByWordLyricsPolicy.resolveWordVisualState(
            style = WordByWordDisplayStyle.SWEPT_FILL,
            isCurrentLine = true,
            isWordActive = false,
            isWordPassed = true,
            isLineWordTimed = true
        )
        assertTrue(sweptPassed.isHighlighted)
        assertFalse(sweptPassed.useSweepGradient)

        val currentOnlyPassed = WordByWordLyricsPolicy.resolveWordVisualState(
            style = WordByWordDisplayStyle.CURRENT_WORD_ONLY,
            isCurrentLine = true,
            isWordActive = false,
            isWordPassed = true,
            isLineWordTimed = true
        )
        assertFalse("Current-word-only mode should unlight passed words", currentOnlyPassed.isHighlighted)
        assertFalse(currentOnlyPassed.useSweepGradient)

        val currentOnlyActive = WordByWordLyricsPolicy.resolveWordVisualState(
            style = WordByWordDisplayStyle.CURRENT_WORD_ONLY,
            isCurrentLine = true,
            isWordActive = true,
            isWordPassed = false,
            isLineWordTimed = true
        )
        assertTrue(currentOnlyActive.isHighlighted)
        assertTrue(currentOnlyActive.isEmphasized)
        assertFalse(currentOnlyActive.useSweepGradient)

        val stepActive = WordByWordLyricsPolicy.resolveWordVisualState(
            style = WordByWordDisplayStyle.WORD_STEP,
            isCurrentLine = true,
            isWordActive = true,
            isWordPassed = false,
            isLineWordTimed = true
        )
        assertTrue(stepActive.isHighlighted)
        assertFalse(stepActive.useSweepGradient)
    }
}
