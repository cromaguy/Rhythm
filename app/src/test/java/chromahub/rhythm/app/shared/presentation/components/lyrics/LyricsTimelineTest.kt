/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import chromahub.rhythm.app.util.WordByWordLyricLine
import chromahub.rhythm.app.util.WordByWordWord
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsTimelineTest {

    private fun word(text: String, start: Long, end: Long) =
        WordByWordWord(text = text, isPart = false, timestamp = start, endtime = end)

    private fun line(start: Long, end: Long, words: List<WordByWordWord>) =
        WordByWordLyricLine(words = words, lineTimestamp = start, lineEndtime = end)

    private val firstLine = line(
        1_000,
        3_000,
        listOf(
            word("hello", 1_000, 2_000),
            word("there", 2_000, 3_000)
        )
    )

    private val secondLine = line(
        4_000,
        6_000,
        listOf(
            word("second", 4_000, 5_000),
            word("line", 5_000, 6_000)
        )
    )

    private val lines = listOf(firstLine, secondLine)

    @Test
    fun beforeTheFirstLineNothingIsActive() {
        assertEquals(-1, resolveWordByWordLineIndex(lines, 0))
        assertEquals(-1, resolveWordByWordLineIndex(lines, 999))
        assertEquals(-1, resolveWordByWordLineIndex(emptyList(), 5_000))
    }

    @Test
    fun lineSwitchesExactlyOnItsTimestamp() {
        assertEquals(0, resolveWordByWordLineIndex(lines, 1_000))
        assertEquals(0, resolveWordByWordLineIndex(lines, 3_999))
        assertEquals(1, resolveWordByWordLineIndex(lines, 4_000))
        assertEquals(1, resolveWordByWordLineIndex(lines, 60_000))
    }

    @Test
    fun duplicateTimestampsPreferTheLineWithWordTiming() {
        val plain = line(5_000, 6_000, listOf(word("plain", 5_000, 6_000)))
        val rich = line(
            5_000,
            6_000,
            listOf(
                word("a", 5_000, 5_200),
                word("b", 5_200, 5_400),
                word("c", 5_400, 5_600)
            )
        )
        assertEquals(1, resolveWordByWordLineIndex(listOf(plain, rich), 5_500))
    }

    @Test
    fun equallyTimedLinesKeepTheFirstSelection() {
        val a = line(1_000, 2_000, listOf(word("same", 1_000, 2_000)))
        val b = line(1_000, 2_000, listOf(word("same", 1_000, 2_000)))
        assertEquals(0, resolveWordByWordLineIndex(listOf(a, b), 1_500))
    }

    @Test
    fun activeWordStepsOnWordTimestamps() {
        assertEquals(-1, resolveActiveWordIndex(firstLine.words, 900))
        assertEquals(0, resolveActiveWordIndex(firstLine.words, 1_000))
        assertEquals(0, resolveActiveWordIndex(firstLine.words, 1_999))
        assertEquals(1, resolveActiveWordIndex(firstLine.words, 2_000))
        assertEquals(1, resolveActiveWordIndex(firstLine.words, 9_000))
        assertEquals(-1, resolveActiveWordIndex(emptyList(), 1_000))
    }
}
