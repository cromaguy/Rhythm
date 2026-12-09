/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import chromahub.rhythm.app.util.LyricLine
import chromahub.rhythm.app.util.LyricsParser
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
    fun droppingBlankTimedLinesDoesNotShiftActiveLineIndex() {
        val lines = LyricsSyncEngine.fromSyncedLines(
            listOf(
                LyricLine(timestamp = 50_840L, text = "first"),
                LyricLine(timestamp = 91_220L, text = " "),
                LyricLine(timestamp = 104_610L, text = "second")
            ),
            autoAlign = false
        )

        assertEquals(listOf(0, 1), lines.map { it.index })
        assertEquals(1, LyricsSyncEngine.resolveLineIndex(lines, 104_610L))
        assertEquals("second", lines[1].text)
    }

    @Test
    fun longInstrumentalBreakInsertsAGapInLineSyncedTimeline() {
        val lines = LyricsSyncEngine.fromSyncedLines(
            listOf(
                LyricLine(timestamp = 0L, text = "one"),
                LyricLine(timestamp = 5_000L, text = "two"),
                LyricLine(timestamp = 10_000L, text = "three"),
                LyricLine(timestamp = 15_000L, text = "four"),
                LyricLine(timestamp = 60_000L, text = "after break")
            ),
            autoAlign = false
        )

        val gap = buildTimelineItems(lines).filterIsInstance<TimelineItem.Gap>().single()
        assertTrue(gap.startTime in 15_000L until 60_000L)
        assertEquals(60_000L - gap.startTime, gap.duration)
    }

    @Test
    fun translationsAndRomanizationsSurviveBothTimelines() {
        val lrc = """
            [00:01.00]Hello world
            [00:01.00](नमस्ते दुनिया)
            [00:05.00]夜に駆ける
            [00:05.00]Yoru ni kakeru
        """.trimIndent()
        val parsed = LyricsParser.parseLyrics(lrc)

        val synced = LyricsSyncEngine.fromSyncedLines(parsed, autoAlign = false)
        assertEquals("नमस्ते दुनिया", synced.first { it.text == "Hello world" }.translation)
        assertEquals("Yoru ni kakeru", synced.first { it.text == "夜に駆ける" }.romanization)

        val wordByWord = LyricsSyncEngine.fromWordByWord(
            listOf(
                WordByWordLyricLine(
                    words = listOf(WordByWordWord("Hello", false, 1_000L, 2_000L)),
                    lineTimestamp = 1_000L,
                    lineEndtime = 2_000L,
                    translation = "नमस्ते",
                    romanization = "Halo"
                )
            )
        )
        assertEquals("नमस्ते", wordByWord.single().translation)
        assertEquals("Halo", wordByWord.single().romanization)
    }

    @Test
    fun lineSyncedLyricsStayWholeLineWhenAutoWordSyncIsOff() {
        val lines = LyricsSyncEngine.fromSyncedLines(
            listOf(
                LyricLine(timestamp = 1_000L, text = "first line here"),
                LyricLine(timestamp = 20_000L, text = "much later")
            ),
            autoAlign = false
        )

        val first = lines[0]
        assertEquals(1, first.words.size)
        assertEquals("first line here", first.words[0].text)
        assertEquals(1_000L, first.words[0].startMs)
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

    @Test
    fun embeddedEnhancedLrcPrefersWordTimedOriginalOverLeadingTranslation() {
        val lrc = """
            [00:21.14]I remember that winding path
            [00:21.14]<00:21.14>생<00:21.89>각<00:23.77>난<00:24.79>다 <00:27.85>그 <00:29.20>오<00:29.75>솔<00:30.35>길<00:32.27>
            [01:03.87]A heartbreaking memory
            [01:03.87]<01:03.87>가<01:04.80>슴 <01:05.34>아<01:05.91>픈 <01:08.04>추<01:08.79>억<01:11.29>
            [02:16.90]I remember those eyes
            [02:16.90]<02:16.90>생<02:17.65>각<02:19.24>난<02:20.40>다 <02:23.42>그 <02:24.96>눈<02:25.51>동<02:26.11>자<02:27.55>
        """.trimIndent()

        val enhanced = LyricsParser.parseEnhancedLRC(lrc)
        assertEquals(3, enhanced.size)
        val first = enhanced.first()
        assertEquals("생", first.words.first().text)
        assertTrue(first.words.size > 1)
        assertEquals("I remember that winding path", first.translation)
        assertEquals(32_269L, first.lineEndtime)

        val beforeBreak = enhanced.first { it.lineTimestamp == 63_870L }
        assertEquals("A heartbreaking memory", beforeBreak.translation)
        assertEquals(71_289L, beforeBreak.lineEndtime)

        val synced = LyricsParser.parseLyrics(lrc)
        val syncedBeforeBreak = synced.first { it.timestamp == 63_870L }
        assertEquals("가슴 아픈 추억", syncedBeforeBreak.text)
        assertEquals("A heartbreaking memory", syncedBeforeBreak.translation)
        assertEquals(71_289L, syncedBeforeBreak.endTime)

        val json = chromahub.rhythm.app.util.MetadataHeuristics.convertEnhancedLRCToWordByWord(enhanced)
        val wordByWord = chromahub.rhythm.app.util.RhythmLyricsParser.parseWordByWordLyrics(json)
        val wordBeforeBreak = wordByWord.first { it.lineTimestamp == 63_870L }
        assertEquals("A heartbreaking memory", wordBeforeBreak.translation)
        assertTrue(wordBeforeBreak.words.size > 1)
        assertEquals(71_289L, wordBeforeBreak.lineEndtime)
        assertFalse(wordBeforeBreak.endIsImplicit)

        val gap = buildGroupedWordByWordItems(wordByWord)
            .filterIsInstance<LyricsItem.Gap>()
            .first { it.startTime == 71_289L }
        assertEquals(136_900L - 71_289L, gap.duration)
    }

    private fun SyncWord.duration(): Long = endMs - startMs
}
