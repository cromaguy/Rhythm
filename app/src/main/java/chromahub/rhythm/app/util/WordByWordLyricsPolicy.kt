/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.util

/**
 * Display modes for word-by-word synced lyrics rendering.
 */
enum class WordByWordDisplayStyle(val key: String) {
    /**
     * Current word fills progressively left-to-right while previously sung words remain lit.
     */
    SWEPT_FILL("swept_fill"),

    /**
     * Highlights only the currently active word, keeping passed and upcoming words subdued.
     */
    CURRENT_WORD_ONLY("current_only"),

    /**
     * Snaps full word highlight cleanly onto each word as it activates without gradient sweep.
     */
    WORD_STEP("word_step");

    companion object {
        fun fromKey(raw: String?): WordByWordDisplayStyle {
            return entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: SWEPT_FILL
        }
    }
}

/**
 * Character span & spacing metadata for rendering a [WordByWordWord] sequence cleanly without
 * injecting synthetic spaces inside CJK syllable runs or before closing punctuation.
 */
data class WordRenderSegment(
    val index: Int,
    val leadingSpace: Boolean,
    val startCharIndex: Int,
    val endCharIndex: Int
)

data class WordVisualState(
    val useSweepGradient: Boolean,
    val isHighlighted: Boolean,
    val isEmphasized: Boolean
)

/**
 * Pure formatting and highlight-resolution helpers shared by word-by-word lyric renderers and parser.
 */
object WordByWordLyricsPolicy {

    private val NON_SPACING_PREFIX_PUNCTUATION = setOf(
        ',', '.', '!', '?', ':', ';', ')', ']', '}', '’', '\'', '”',
        '、', '。', '，', '．', '！', '？', '：', '；', '）', '」', '』', '】', '》', '…'
    )

    private val NON_SPACING_SUFFIX_PUNCTUATION = setOf('(', '[', '{', '「', '『', '【', '《')

    fun isCjkOrKanaCodePoint(codePoint: Int): Boolean {
        return when (Character.UnicodeScript.of(codePoint)) {
            Character.UnicodeScript.HAN,
            Character.UnicodeScript.HIRAGANA,
            Character.UnicodeScript.KATAKANA,
            Character.UnicodeScript.BOPOMOFO -> true
            else -> false
        }
    }

    /**
     * Determines whether a synthetic ASCII space should be inserted before [currentWordText]
     * following [previousWordText]. Suppresses spurious spaces between CJK syllable tokens and
     * before attaching punctuation while keeping spacing between space-delimited words intact.
     */
    fun shouldInsertLeadingSpace(
        previousWordText: String,
        currentWordText: String,
        isPart: Boolean
    ): Boolean {
        if (isPart || previousWordText.isEmpty() || currentWordText.isEmpty()) return false
        val prevLast = previousWordText.last()
        val currFirst = currentWordText.first()
        if (prevLast.isWhitespace() || currFirst.isWhitespace()) return false
        if (currFirst in NON_SPACING_PREFIX_PUNCTUATION || prevLast in NON_SPACING_SUFFIX_PUNCTUATION) {
            return false
        }
        val prevCp = Character.codePointBefore(previousWordText, previousWordText.length)
        val currCp = Character.codePointAt(currentWordText, 0)
        if (isCjkOrKanaCodePoint(prevCp) && isCjkOrKanaCodePoint(currCp)) {
            return false
        }
        return true
    }

    /**
     * Builds aligned [WordRenderSegment] character spans for both AnnotatedString text building
     * and gradient sweep bounding-box lookups.
     */
    fun buildWordRenderSegments(words: List<WordByWordWord>): List<WordRenderSegment> {
        if (words.isEmpty()) return emptyList()
        val result = ArrayList<WordRenderSegment>(words.size)
        var cursor = 0
        for (i in words.indices) {
            val word = words[i]
            val leadingSpace = if (i == 0) {
                false
            } else {
                shouldInsertLeadingSpace(words[i - 1].text, word.text, word.isPart)
            }
            if (leadingSpace) {
                cursor += 1
            }
            val start = cursor
            val end = start + word.text.length
            result += WordRenderSegment(
                index = i,
                leadingSpace = leadingSpace,
                startCharIndex = start,
                endCharIndex = end
            )
            cursor = end
        }
        return result
    }

    fun formatLineText(words: List<WordByWordWord>): String {
        if (words.isEmpty()) return ""
        val segments = buildWordRenderSegments(words)
        return buildString {
            for (segment in segments) {
                if (segment.leadingSpace) append(' ')
                append(words[segment.index].text)
            }
        }
    }

    fun resolveWordVisualState(
        style: WordByWordDisplayStyle,
        isCurrentLine: Boolean,
        isWordActive: Boolean,
        isWordPassed: Boolean,
        isLineWordTimed: Boolean
    ): WordVisualState {
        return when (style) {
            WordByWordDisplayStyle.SWEPT_FILL -> WordVisualState(
                useSweepGradient = isWordActive && isLineWordTimed,
                isHighlighted = isWordActive || isWordPassed || (!isLineWordTimed && isCurrentLine),
                isEmphasized = isWordActive
            )
            WordByWordDisplayStyle.CURRENT_WORD_ONLY -> WordVisualState(
                useSweepGradient = false,
                isHighlighted = isWordActive || (!isLineWordTimed && isCurrentLine),
                isEmphasized = isWordActive
            )
            WordByWordDisplayStyle.WORD_STEP -> WordVisualState(
                useSweepGradient = false,
                isHighlighted = isWordActive || isWordPassed || (!isLineWordTimed && isCurrentLine),
                isEmphasized = isWordActive
            )
        }
    }
}
