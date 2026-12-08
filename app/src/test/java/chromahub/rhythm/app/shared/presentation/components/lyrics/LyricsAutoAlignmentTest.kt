/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import chromahub.rhythm.app.util.LyricLine
import chromahub.rhythm.app.util.WordByWordLyricLine
import chromahub.rhythm.app.util.WordByWordWord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsAutoAlignmentTest {

    @Test
    fun autoAlignmentCoversTheWholeLine() {
        val words = LyricsSyncEngine.autoAlignWords("hello there friend", 1_000L, 4_000L)

        assertEquals(3, words.size)
        assertEquals("hello", words[0].text)
        assertEquals("friend", words[2].text)
        assertEquals(1_000L, words.first().startMs)
        assertEquals(4_000L, words.last().endMs)
        assertTrue(words.all { it.endMs > it.startMs })
        words.zipWithNext().forEach { (a, b) -> assertTrue(b.startMs >= a.endMs) }
    }

    @Test
    fun autoAlignmentWeightsLongerWordsWithMoreTime() {
        val words = LyricsSyncEngine.autoAlignWords("a extraordinary", 0L, 3_000L)

        val short = words[0]
        val long = words[1]
        assertTrue(long.duration() > short.duration() * 3)
    }

    @Test
    fun autoAlignmentLeavesRoomForPunctuationPauses() {
        val words = LyricsSyncEngine.autoAlignWords("Hello, world.", 0L, 2_000L)

        assertEquals(2, words.size)
        assertTrue(words[1].startMs > words[0].endMs)
    }

    @Test
    fun autoAlignmentGivesEachCjkCharacterItsOwnStep() {
        val text = "夜に駆ける"
        val words = LyricsSyncEngine.autoAlignWords(text, 0L, 2_000L)

        assertEquals(text.length, words.size)
        assertEquals(0, words.first().startChar)
        assertEquals(text.length, words.last().endChar)
        words.zipWithNext().forEach { (a, b) -> assertTrue(b.startMs > a.startMs) }
    }

    @Test
    fun autoAlignedWordsStayInsideAVeryShortLine() {
        val words = LyricsSyncEngine.autoAlignWords("one two three four", 500L, 520L)

        assertTrue(words.all { it.startMs in 500L..520L && it.endMs in 500L..520L })
        assertEquals(520L, words.last().endMs)
        words.zipWithNext().forEach { (a, b) -> assertTrue(b.startMs >= a.endMs) }
    }

    @Test
    fun autoAlignmentNeverSpillsPastTheLineEnd() {
        val words = LyricsSyncEngine.autoAlignWords(
            "one two three four five six seven eight nine ten",
            10_000L,
            10_060L
        )

        assertTrue(words.all { it.startMs in 10_000L..10_060L && it.endMs in 10_000L..10_060L })
        assertEquals(10_060L, words.last().endMs)
        words.zipWithNext().forEach { (a, b) -> assertTrue(b.startMs >= a.endMs) }
    }

    @Test
    fun wordByWordImplicitEndStopsWithTheVoice() {
        val lines = LyricsSyncEngine.fromWordByWord(
            listOf(
                WordByWordLyricLine(
                    words = listOf(WordByWordWord("hello", false, 1_000L, 1_000L)),
                    lineTimestamp = 1_000L,
                    lineEndtime = 30_000L,
                    endIsImplicit = true
                )
            )
        )

        assertEquals(1, lines.size)
        assertTrue(lines[0].endMs < 30_000L)
        assertTrue(lines[0].words.all { it.endMs <= lines[0].endMs })
        assertTrue(lines[0].words.all { it.startMs >= 1_000L })
    }

    @Test
    fun singleWordLineFillsTheWholeDuration() {
        val words = LyricsSyncEngine.autoAlignWords("forever", 1_000L, 6_000L)

        assertEquals(1, words.size)
        assertEquals(1_000L, words[0].startMs)
        assertEquals(6_000L, words[0].endMs)
    }

    @Test
    fun lineSyncedLyricsGetWordTimingAndImplicitEndIsCapped() {
        val lines = LyricsSyncEngine.fromSyncedLines(
            listOf(
                LyricLine(timestamp = 1_000L, text = "first line here"),
                LyricLine(timestamp = 20_000L, text = "much later")
            )
        )

        val first = lines[0]
        assertTrue(first.autoAligned)
        assertTrue(first.endIsImplicit)
        assertEquals(3, first.words.size)
        assertTrue(first.words.last().endMs < 20_000L)
        assertTrue(first.words.last().endMs <= first.effectiveEndMs)
    }

    @Test
    fun voicesMapToLayoutRoles() {
        assertEquals(LyricsVoice.SOLO, LyricsVoice.fromTag(null, background = false))
        assertEquals(LyricsVoice.DUET_SECOND, LyricsVoice.fromTag("v2", background = false))
        assertEquals(LyricsVoice.CHORUS, LyricsVoice.fromTag("v3", background = false))
        assertEquals(LyricsVoice.CHORUS, LyricsVoice.fromTag("group", background = false))
        assertEquals(LyricsVoice.BACKING, LyricsVoice.fromTag(null, background = true))
        assertEquals(LyricsVoice.DUET_SECOND_BACKING, LyricsVoice.fromTag("v2", background = true))

        assertTrue(LyricsVoice.DUET_SECOND.isOpposite)
        assertTrue(LyricsVoice.CHORUS.isCentered)
        assertTrue(LyricsVoice.BACKING.isBackground)
        assertFalse(LyricsVoice.SOLO.isOpposite)
    }

    @Test
    fun wordByWordVoiceTagsAndBackingReachTheTimeline() {
        val lines = LyricsSyncEngine.fromWordByWord(
            listOf(
                WordByWordLyricLine(
                    words = listOf(WordByWordWord("lead", false, 1_000L, 2_000L)),
                    lineTimestamp = 1_000L,
                    lineEndtime = 2_000L
                ),
                WordByWordLyricLine(
                    words = listOf(WordByWordWord("answer", false, 2_000L, 3_000L)),
                    lineTimestamp = 2_000L,
                    lineEndtime = 3_000L,
                    voiceTag = "v2"
                ),
                WordByWordLyricLine(
                    words = listOf(WordByWordWord("ooh", false, 3_000L, 4_000L)),
                    lineTimestamp = 3_000L,
                    lineEndtime = 4_000L,
                    background = true
                )
            )
        )

        assertEquals(LyricsVoice.SOLO, lines[0].voice)
        assertEquals(LyricsVoice.DUET_SECOND, lines[1].voice)
        assertEquals(LyricsVoice.BACKING, lines[2].voice)
    }

    @Test
    fun wordFillTracksTheClockInsideAWord() {
        val word = SyncWord("hello", startMs = 1_000L, endMs = 2_000L, startChar = 0, endChar = 5)

        assertEquals(0f, LyricsSyncEngine.wordFill(word, 1_000L), 0.001f)
        assertEquals(0.5f, LyricsSyncEngine.wordFill(word, 1_500L), 0.001f)
        assertEquals(1f, LyricsSyncEngine.wordFill(word, 2_400L), 0.001f)
        assertEquals(0f, LyricsSyncEngine.wordFill(null, 1_500L), 0.001f)
    }

    @Test
    fun lineResolutionPrefersTheTimedLineAtTheSameTimestamp() {
        val autoLine = SyncLine(
            index = 0,
            text = "plain",
            startMs = 5_000L,
            endMs = 6_000L,
            endIsImplicit = false,
            voice = LyricsVoice.SOLO,
            translation = null,
            romanization = null,
            words = LyricsSyncEngine.autoAlignWords("plain", 5_000L, 6_000L),
            autoAligned = true
        )
        val timedLine = autoLine.copy(
            index = 1,
            text = "rich",
            words = listOf(
                SyncWord("ri", 5_000L, 5_300L, 0, 2),
                SyncWord("ch", 5_300L, 5_600L, 2, 4)
            ),
            autoAligned = false
        )

        assertEquals(1, LyricsSyncEngine.resolveLineIndex(listOf(autoLine, timedLine), 5_500L))
        assertEquals(-1, LyricsSyncEngine.resolveLineIndex(emptyList(), 5_500L))
    }

    @Test
    fun aBackingLineNeverTakesTheHighlightFromItsLead() {
        val lead = SyncLine(
            index = 0,
            text = "lead",
            startMs = 1_000L,
            endMs = 3_000L,
            endIsImplicit = false,
            voice = LyricsVoice.SOLO,
            translation = null,
            romanization = null,
            words = LyricsSyncEngine.autoAlignWords("lead", 1_000L, 3_000L),
            autoAligned = true
        )
        val backingWithTiming = lead.copy(
            index = 1,
            text = "backing",
            endMs = 4_000L,
            voice = LyricsVoice.BACKING,
            words = listOf(
                SyncWord("ba", 1_000L, 1_500L, 0, 2),
                SyncWord("cking", 1_500L, 2_500L, 2, 7)
            ),
            autoAligned = false
        )

        assertEquals(0, LyricsSyncEngine.resolveLineIndex(listOf(lead, backingWithTiming), 2_000L))
    }

    @Test
    fun duetAlignsEachVoiceOppositeAndIgnoresTheUserCentre() {
        assertEquals(
            LyricAnchor.START,
            resolveLyricAnchor(LyricsVoice.SOLO, multiVoice = true, userAnchor = LyricAnchor.CENTER)
        )
        assertEquals(
            LyricAnchor.END,
            resolveLyricAnchor(LyricsVoice.DUET_SECOND, multiVoice = true, userAnchor = LyricAnchor.CENTER)
        )
        assertEquals(
            LyricAnchor.CENTER,
            resolveLyricAnchor(LyricsVoice.CHORUS, multiVoice = true, userAnchor = LyricAnchor.START)
        )
        assertEquals(
            LyricAnchor.END,
            resolveLyricAnchor(LyricsVoice.DUET_SECOND_BACKING, multiVoice = true, userAnchor = LyricAnchor.CENTER)
        )
    }

    @Test
    fun singleVoiceKeepsTheUsersAlignment() {
        assertEquals(
            LyricAnchor.CENTER,
            resolveLyricAnchor(LyricsVoice.SOLO, multiVoice = false, userAnchor = LyricAnchor.CENTER)
        )
        assertEquals(
            LyricAnchor.START,
            resolveLyricAnchor(LyricsVoice.SOLO, multiVoice = false, userAnchor = LyricAnchor.START)
        )
        assertEquals(
            LyricAnchor.END,
            resolveLyricAnchor(LyricsVoice.BACKING, multiVoice = false, userAnchor = LyricAnchor.END)
        )
    }

    private fun SyncWord.duration(): Long = endMs - startMs
}
