/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import chromahub.rhythm.app.util.LyricLine
import chromahub.rhythm.app.util.WordByWordLyricLine
import chromahub.rhythm.app.util.WordByWordLyricsPolicy
import chromahub.rhythm.app.util.WordByWordWord
import kotlin.math.max
import kotlin.math.roundToLong

internal enum class LyricsVoice {
    SOLO,
    DUET_SECOND,
    CHORUS,
    BACKING,
    DUET_SECOND_BACKING;

    val isOpposite: Boolean
        get() = this == DUET_SECOND || this == DUET_SECOND_BACKING

    val isCentered: Boolean
        get() = this == CHORUS

    val isBackground: Boolean
        get() = this == BACKING || this == DUET_SECOND_BACKING

    companion object {
        fun fromTag(tag: String?, background: Boolean): LyricsVoice {
            val normalized = tag?.trim()?.lowercase()
            val isSecond = normalized == "v2" || normalized == "voice2" || normalized == "2"
            val isChorus = normalized == "v3" || normalized == "voice3" ||
                normalized == "group" || normalized == "chorus"
            return when {
                isChorus -> CHORUS
                isSecond && background -> DUET_SECOND_BACKING
                isSecond -> DUET_SECOND
                background -> BACKING
                else -> SOLO
            }
        }
    }
}

internal enum class LyricAnchor { START, CENTER, END }

internal fun resolveLyricAnchor(
    voice: LyricsVoice,
    multiVoice: Boolean,
    userAnchor: LyricAnchor
): LyricAnchor = when {
    !multiVoice -> userAnchor
    voice.isOpposite -> LyricAnchor.END
    voice.isCentered -> LyricAnchor.CENTER
    else -> LyricAnchor.START
}

internal data class SyncWord(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val startChar: Int,
    val endChar: Int
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(1L)
}

internal data class SyncLine(
    val index: Int,
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val endIsImplicit: Boolean,
    val voice: LyricsVoice,
    val translation: String?,
    val romanization: String?,
    val words: List<SyncWord>,
    val autoAligned: Boolean
) {
    val effectiveEndMs: Long get() = max(endMs, words.maxOfOrNull { it.endMs } ?: startMs)
}

internal object LyricsSyncEngine {

    private const val DEFAULT_LINE_DURATION_MS = 4_000L
    private const val MIN_WORD_DURATION_MS = 40L
    private const val PUNCTUATION_PAUSE_SHARE = 0.12


    fun fromWordByWord(
        lines: List<WordByWordLyricLine>,
        autoAlign: Boolean = true
    ): List<SyncLine> =
        lines.mapIndexedNotNull { index, line ->
            val words = line.words
            val text = if (words.isEmpty()) "" else WordByWordLyricsPolicy.formatLineText(words)
            if (text.isBlank()) return@mapIndexedNotNull null

            val segments = WordByWordLyricsPolicy.buildWordRenderSegments(words)
            val timed = segments.mapNotNull { segment ->
                val word = words[segment.index]
                val start = word.timestamp.coerceAtLeast(0L)
                val end = max(word.endtime, start + MIN_WORD_DURATION_MS)
                SyncWord(
                    text = word.text,
                    startMs = start,
                    endMs = end,
                    startChar = segment.startCharIndex,
                    endChar = segment.endCharIndex
                )
            }.filter { it.endChar > it.startChar }

            val hasRealWordTiming = timed.size > 1 &&
                (timed.map { it.startMs }.distinct().size > 1 || words.any { it.isPart })

            val declaredEnd = max(line.lineEndtime, line.lineTimestamp)
            val wordMaxEnd = timed.maxOfOrNull { it.endMs } ?: line.lineTimestamp
            val estimatedEnd = line.lineTimestamp +
                (text.length * 110L).coerceIn(600L, 9_000L)
            val lineEnd = when {
                hasRealWordTiming && line.endIsImplicit ->
                    max(wordMaxEnd, line.lineTimestamp + MIN_WORD_DURATION_MS)
                hasRealWordTiming -> max(declaredEnd, wordMaxEnd)
                declaredEnd > line.lineTimestamp && !line.endIsImplicit -> declaredEnd
                declaredEnd > line.lineTimestamp -> minOf(declaredEnd, estimatedEnd)
                else -> estimatedEnd
            }

            val voice = LyricsVoice.fromTag(line.voiceTag, line.background)

            SyncLine(
                index = index,
                text = text,
                startMs = line.lineTimestamp,
                endMs = lineEnd,
                endIsImplicit = line.endIsImplicit,
                voice = voice,
                translation = line.translation,
                romanization = line.romanization,
                words = when {
                    hasRealWordTiming -> timed
                    autoAlign -> autoAlignWords(text, line.lineTimestamp, lineEnd)
                    else -> listOf(wholeLineWord(text, line.lineTimestamp, lineEnd))
                },
                autoAligned = !hasRealWordTiming
            )
        }.mapIndexed { position, line -> line.copy(index = position) }

    fun fromSyncedLines(
        lines: List<LyricLine>,
        autoAlign: Boolean = true
    ): List<SyncLine> {
        val ordered = lines.sortedBy { it.timestamp }
        return ordered.mapIndexedNotNull { index, line ->
            if (line.text.isBlank()) return@mapIndexedNotNull null
            val nextStart = ordered.getOrNull(index + 1)?.timestamp
            val explicitEnd = line.endTime?.takeIf { it > line.timestamp }
            val rawEnd = explicitEnd
                ?: nextStart?.takeIf { it > line.timestamp }
                ?: (line.timestamp + DEFAULT_LINE_DURATION_MS)
            val endIsImplicit = explicitEnd == null

            val singEnd = if (endIsImplicit) {
                val estimated = line.timestamp + (line.text.length * 110L).coerceIn(600L, 9_000L)
                minOf(rawEnd, estimated)
            } else {
                rawEnd
            }

            SyncLine(
                index = index,
                text = line.text,
                startMs = line.timestamp,
                endMs = max(singEnd, line.timestamp + MIN_WORD_DURATION_MS),
                endIsImplicit = endIsImplicit,
                voice = LyricsVoice.fromTag(line.voiceTag, background = false),
                translation = line.translation,
                romanization = line.romanization,
                words = if (autoAlign) {
                    autoAlignWords(line.text, line.timestamp, max(singEnd, line.timestamp + MIN_WORD_DURATION_MS))
                } else {
                    listOf(wholeLineWord(line.text, line.timestamp, max(singEnd, line.timestamp + MIN_WORD_DURATION_MS)))
                },
                autoAligned = true
            )
        }.mapIndexed { position, line -> line.copy(index = position) }
    }

    private fun wholeLineWord(text: String, startMs: Long, endMs: Long): SyncWord = SyncWord(
        text = text,
        startMs = startMs,
        endMs = max(endMs, startMs + MIN_WORD_DURATION_MS),
        startChar = 0,
        endChar = text.length
    )


    fun autoAlignWords(text: String, startMs: Long, endMs: Long): List<SyncWord> {
        val tokens = tokenize(text)
        if (tokens.isEmpty()) return emptyList()

        val lineStart = startMs.coerceAtLeast(0L)
        val lineEnd = max(endMs, lineStart + 1L)
        val totalMs = (lineEnd - lineStart).toDouble()

        if (tokens.size == 1) {
            val range = tokens.first()
            return listOf(
                SyncWord(
                    text = text.substring(range.first, range.last + 1),
                    startMs = lineStart,
                    endMs = lineEnd,
                    startChar = range.first,
                    endChar = range.last + 1
                )
            )
        }

        val weights = tokens.map { weightOf(text.substring(it.first, it.last + 1)) }
        val totalWeight = weights.sum().takeIf { it > 0.0 } ?: tokens.size.toDouble()

        val pauseWeights = tokens.map { pauseWeight(text[it.last]) }
        val pauseTotal = pauseWeights.sum()
        val hasPauses = pauseTotal > 0.0
        val pauseMs = if (hasPauses) totalMs * PUNCTUATION_PAUSE_SHARE else 0.0
        val speakMs = totalMs - pauseMs

        var cursor = lineStart.toDouble()
        val result = ArrayList<SyncWord>(tokens.size)
        tokens.forEachIndexed { i, range ->
            val weight = if (totalWeight == 0.0) 1.0 else weights[i] / totalWeight
            val speakDuration = speakMs * weight
            val start = cursor.roundToLong().coerceIn(lineStart, lineEnd)
            val end = if (i == tokens.lastIndex) {
                lineEnd
            } else {
                (cursor + speakDuration).roundToLong().coerceIn(start, lineEnd)
            }
            result += SyncWord(
                text = text.substring(range.first, range.last + 1),
                startMs = start,
                endMs = end,
                startChar = range.first,
                endChar = range.last + 1
            )
            cursor += speakDuration
            if (hasPauses) {
                cursor += pauseMs * (pauseWeights[i] / pauseTotal)
                if (i < tokens.lastIndex) {
                    val nextStart = cursor.roundToLong().coerceAtMost(lineEnd)
                    if (nextStart > result.last().endMs) {
                        result[result.lastIndex] = result.last().copy(endMs = nextStart)
                    }
                }
            }
        }

        var previousEnd = lineStart - 1L
        return result.map { word ->
            val start = max(word.startMs, previousEnd + 1L).coerceIn(lineStart, lineEnd)
            val end = max(word.endMs, start).coerceAtMost(lineEnd)
            previousEnd = end
            word.copy(startMs = start, endMs = end)
        }
    }

    private fun tokenize(text: String): List<IntRange> {
        val chunks = ArrayList<IntRange>()
        var i = 0
        while (i < text.length) {
            val codePoint = text.codePointAt(i)
            val width = Character.charCount(codePoint)
            if (Character.isWhitespace(codePoint)) {
                i += width
                continue
            }
            if (WordByWordLyricsPolicy.isCjkOrKanaCodePoint(codePoint)) {
                chunks += i until (i + width)
                i += width
                continue
            }
            var j = i
            while (j < text.length) {
                val cp = text.codePointAt(j)
                if (Character.isWhitespace(cp) || WordByWordLyricsPolicy.isCjkOrKanaCodePoint(cp)) break
                j += Character.charCount(cp)
            }
            chunks += i until j
            i = j
        }

        val merged = ArrayList<IntRange>(chunks.size)
        for (range in chunks) {
            val chunk = text.substring(range.first, range.last + 1)
            val punctuationOnly = chunk.all { !it.isLetterOrDigit() && !it.isWhitespace() }
            if (punctuationOnly && merged.isNotEmpty()) {
                val last = merged.removeAt(merged.lastIndex)
                merged += last.first..range.last
            } else {
                merged += range
            }
        }
        return merged
    }

    private fun weightOf(token: String): Double {
        var weight = 0.0
        var inVowelRun = false
        var i = 0
        while (i < token.length) {
            val codePoint = token.codePointAt(i)
            val width = Character.charCount(codePoint)
            if (WordByWordLyricsPolicy.isCjkOrKanaCodePoint(codePoint)) {
                weight += 1.0
                inVowelRun = false
            } else if (Character.isDigit(codePoint)) {
                weight += 0.8
                inVowelRun = false
            } else if (Character.isLetter(codePoint)) {
                val lower = Character.toLowerCase(codePoint)
                val isVowel = lower in VOWEL_CODES
                if (isVowel && !inVowelRun) {
                    weight += 1.0
                    inVowelRun = true
                } else if (!isVowel) {
                    inVowelRun = false
                }
            } else {
                inVowelRun = false
            }
            i += width
        }
        return max(weight, 0.6)
    }

    private fun pauseWeight(lastChar: Char): Double = when (lastChar) {
        ',', ';', ':', '、', '，', '；', '：' -> 0.5
        '.', '!', '?', '。', '！', '？', '…' -> 1.0
        else -> 0.0
    }

    private val VOWEL_CODES = "aeiouyàáâäãåèéêëìíîïòóôöõùúûüøœæ".map { it.code }.toSet()


    fun resolveLineIndex(lines: List<SyncLine>, timeMs: Long): Int {
        if (lines.isEmpty()) return -1
        var low = 0
        var high = lines.size - 1
        var lastStarted = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].startMs <= timeMs) {
                lastStarted = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        if (lastStarted < 0) return -1

        val activeStart = lines[lastStarted].startMs
        var first = lastStarted
        while (first > 0 && lines[first - 1].startMs == activeStart) first--

        var best = first
        var bestScore = timingScore(lines[first])
        for (i in (first + 1)..lastStarted) {
            if (lines[i].startMs != activeStart) continue
            val candidate = lines[i]
            val candidateIsBackground = candidate.voice.isBackground
            val bestIsBackground = lines[best].voice.isBackground
            val better = when {
                candidateIsBackground != bestIsBackground -> !candidateIsBackground
                else -> timingScore(candidate) > bestScore
            }
            if (better) {
                best = i
                bestScore = timingScore(candidate)
            }
        }
        return best
    }

    private fun timingScore(line: SyncLine): Int {
        if (line.autoAligned) return 0
        if (line.words.size <= 1) return 1
        val advancing = line.words.zipWithNext().count { (a, b) -> b.startMs > a.startMs }
        return line.words.size * 4 + advancing * 8
    }

    fun resolveWordIndex(words: List<SyncWord>, timeMs: Long): Int =
        words.indexOfLast { timeMs >= it.startMs }

    fun wordFill(word: SyncWord?, timeMs: Long): Float {
        if (word == null) return 0f
        val span = word.endMs - word.startMs
        if (span <= 0L) return 1f
        return ((timeMs - word.startMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
}
