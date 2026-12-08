/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.util.RhythmLyricsParser
import chromahub.rhythm.app.util.WordByWordDisplayStyle
import chromahub.rhythm.app.util.WordByWordLyricLine
import chromahub.rhythm.app.util.WordByWordLyricsPolicy
import chromahub.rhythm.app.util.WordByWordWord
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs

/**
 * Represents either a lyrics line or a gap indicator
 */
sealed class LyricsItem {
    data class LyricLine(
        val line: WordByWordLyricLine,
        val index: Int,
        val backgroundLines: List<Pair<Int, WordByWordLyricLine>> = emptyList()
    ) : LyricsItem()
    data class Gap(val duration: Long, val startTime: Long) : LyricsItem()
}

internal fun buildGroupedWordByWordItems(
    visibleLyricsLines: List<WordByWordLyricLine>
): List<LyricsItem> {
    val vocalLines = visibleLyricsLines.mapIndexedNotNull { i, line ->
        if (line.words.any { it.text.isNotBlank() }) i to line else null
    }
    if (vocalLines.isEmpty()) return emptyList()

    val intervals = vocalLines.zipWithNext { (_, a), (_, b) -> (b.lineTimestamp - a.lineTimestamp).coerceAtLeast(0L) }
        .filter { it > 0L }
    val medianInterval = if (intervals.isNotEmpty()) {
        val sorted = intervals.sorted()
        sorted[sorted.size / 2]
    } else {
        2000L
    }
    val longGapThreshold = maxOf(5200L, (medianInterval * 2.4f).toLong())

    // Nest backing vocal lines directly under their lead line so they do not hijack vertical scroll focus.
    val grouped = mutableListOf<LyricsItem.LyricLine>()
    vocalLines.forEach { (origIdx, line) ->
        if (line.background && grouped.isNotEmpty()) {
            val prev = grouped.removeAt(grouped.lastIndex)
            grouped.add(prev.copy(backgroundLines = prev.backgroundLines + (origIdx to line)))
        } else {
            grouped.add(LyricsItem.LyricLine(line = line, index = origIdx))
        }
    }

    val items = mutableListOf<LyricsItem>()
    grouped.forEachIndexed { idx, group ->
        items.add(group)
        if (idx < grouped.size - 1) {
            val nextGroup = grouped[idx + 1]
            val groupEndMs = maxOf(
                group.line.effectiveLineEndtime(),
                group.backgroundLines.maxOfOrNull { it.second.effectiveLineEndtime() } ?: 0L
            )
            val gapDuration = nextGroup.line.lineTimestamp - groupEndMs
            val isExplicit = !group.line.endIsImplicit
            val shouldAddGap = if (isExplicit) {
                gapDuration >= 4500L
            } else {
                val intervalToNext = nextGroup.line.lineTimestamp - group.line.lineTimestamp
                intervalToNext >= longGapThreshold && gapDuration >= 3500L
            }
            if (shouldAddGap) {
                items.add(LyricsItem.Gap(gapDuration, groupEndMs))
            }
        }
    }
    return items
}

private const val LARGE_SCROLL_CATCH_UP_DELTA = 8

private fun WordByWordLyricLine.effectiveLineEndtime(): Long {
    val maxWordEnd = words.maxOfOrNull { it.endtime } ?: lineEndtime
    return maxOf(lineEndtime, maxWordEnd, lineTimestamp)
}

private fun WordByWordLyricLine.timingRichnessScore(): Int {
    if (words.isEmpty()) return 0

    val distinctWordStarts = words.map { it.timestamp }.distinct().size
    val advancingStarts = words.zipWithNext().count { (first, second) ->
        second.timestamp > first.timestamp
    }
    val partWords = words.count { it.isPart }
    val positiveDurations = words.count { it.endtime > it.timestamp }

    return (distinctWordStarts * 32) + (advancingStarts * 24) + (partWords * 16) + (positiveDurations * 8)
}

internal fun resolveWordByWordLineIndex(
    lines: List<WordByWordLyricLine>,
    timeMs: Long
): Int {
    if (lines.isEmpty()) return -1

    val lastIndexAtPlayback = lines.indexOfLast { line -> timeMs >= line.lineTimestamp }
    if (lastIndexAtPlayback < 0) return -1

    val activeTimestamp = lines[lastIndexAtPlayback].lineTimestamp
    var firstIndexAtTimestamp = lastIndexAtPlayback
    while (firstIndexAtTimestamp > 0 && lines[firstIndexAtTimestamp - 1].lineTimestamp == activeTimestamp) {
        firstIndexAtTimestamp--
    }

    var bestIndex = firstIndexAtTimestamp
    var bestScore = lines[firstIndexAtTimestamp].timingRichnessScore()

    for (index in (firstIndexAtTimestamp + 1)..lastIndexAtPlayback) {
        val candidate = lines[index]
        if (candidate.lineTimestamp != activeTimestamp) continue

        val candidateScore = candidate.timingRichnessScore()
        if (candidateScore > bestScore) {
            bestScore = candidateScore
            bestIndex = index
        }
    }

    return bestIndex
}

internal fun resolveActiveWordIndex(
    words: List<WordByWordWord>,
    timeMs: Long
): Int = words.indexOfLast { word -> timeMs >= word.timestamp }

private suspend fun LazyListState.animateToLyricItemWithCatchUp(
    targetIndex: Int,
    scrollOffset: Int,
    lastIndex: Int,
    noAnimation: Boolean = false
) {
    if (lastIndex < 0) return
    val safeTargetIndex = targetIndex.coerceIn(0, lastIndex)
    val currentIndex = firstVisibleItemIndex
    val delta = abs(currentIndex - safeTargetIndex)

    if (noAnimation) {
        scrollToItem(index = safeTargetIndex, scrollOffset = scrollOffset)
        return
    }

    if (delta >= LARGE_SCROLL_CATCH_UP_DELTA) {
        val prePositionIndex = if (safeTargetIndex > currentIndex) {
            (safeTargetIndex - 1).coerceAtLeast(0)
        } else {
            (safeTargetIndex + 1).coerceAtMost(lastIndex)
        }

        if (prePositionIndex != safeTargetIndex) {
            scrollToItem(index = prePositionIndex, scrollOffset = scrollOffset)
        }
    }

    animateScrollToItem(index = safeTargetIndex, scrollOffset = scrollOffset)
}

/**
 * Animation presets for word-by-word highlighting
 */
enum class WordAnimationPreset {
    DEFAULT,      // Standard fade and scale
    BOUNCE,       // Bouncy spring animation
    SLIDE,        // Slide-in from sides
    GLOW,         // Glowing highlight effect
    KARAOKE,      // Filling bar effect
    MINIMAL       // Subtle color change only
}

@Composable
fun WordByWordLyricsView(
    wordByWordLyrics: String,
    currentPlaybackTime: Long,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onSeek: ((Long) -> Unit)? = null,
    syncOffset: Long = 0L,
    animationPreset: WordAnimationPreset = WordAnimationPreset.DEFAULT,
    lyricsSource: String? = null,
    textSizeMultiplier: Float = 1.0f,
    textAlignment: TextAlign = TextAlign.Center,
    showTranslation: Boolean = true,
    showRomanization: Boolean = true,
    onTapLyricsView: (() -> Unit)? = null,
    textColor: Color? = null,
    activeColor: Color? = null,
    subtitleColor: Color? = null,
    isPlaying: Boolean = true
) {
    val context = LocalContext.current

    val appSettings = remember(context) { AppSettings.getInstance(context) }
    val lyricBoldVal by appSettings.lyricBold.collectAsState()
    val lyricNoAnimationVal by appSettings.lyricNoAnimation.collectAsState()
    val tapLyricsToSeek by appSettings.tapLyricsToSeek.collectAsState()
    val wordDisplayStyleRaw by appSettings.lyricsWordDisplayStyle.collectAsState()
    val wordDisplayStyle = remember(wordDisplayStyleRaw) {
        WordByWordDisplayStyle.fromKey(wordDisplayStyleRaw)
    }

    val parsedLyrics = remember(wordByWordLyrics) {
        RhythmLyricsParser.parseWordByWordLyrics(wordByWordLyrics)
    }

    // Create items list with nested backing vocals and gaps for instrumental sections
    val lyricsItems = remember(parsedLyrics) {
        buildGroupedWordByWordItems(parsedLyrics)
    }

    val clock = rememberLyricsPlaybackClock(
        positionMs = currentPlaybackTime,
        isPlaying = isPlaying,
        syncOffsetMs = syncOffset,
        resetKey = wordByWordLyrics
    )

    var currentLineIndex by remember(wordByWordLyrics) { mutableIntStateOf(-1) }
    var activeBackgroundIndices by remember(wordByWordLyrics) { mutableStateOf(emptySet<Int>()) }

    LaunchedEffect(clock, parsedLyrics) {
        while (true) {
            withFrameNanos { }
            val time = clock.value
            val nextLine = resolveWordByWordLineIndex(parsedLyrics, time)
            if (nextLine != currentLineIndex) {
                currentLineIndex = nextLine
            }
            val nextBackground = parsedLyrics.mapIndexedNotNull { index, line ->
                if (line.background && time >= line.lineTimestamp && time < line.effectiveLineEndtime()) index else null
            }.toSet()
            if (nextBackground != activeBackgroundIndices) {
                activeBackgroundIndices = nextBackground
            }
        }
    }

    // Pause auto-scrolling when user manually scrolls
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    var userScrolledRecently by remember { mutableStateOf(false) }
    var previousLineIndex by remember { mutableIntStateOf(-1) }

    LaunchedEffect(isDragged) {
        if (isDragged) {
            userScrolledRecently = true
        } else if (userScrolledRecently) {
            // Wait for any active fling deceleration to complete
            snapshotFlow { listState.isScrollInProgress }
                .first { !it }
            delay(3500L)
            userScrolledRecently = false
        }
    }

    // Reset user scroll lock and tracked line index on lyrics or song change
    LaunchedEffect(wordByWordLyrics) {
        previousLineIndex = -1
        userScrolledRecently = false
    }

    LaunchedEffect(currentLineIndex, userScrolledRecently, lyricsItems, lyricNoAnimationVal) {
        if (currentLineIndex >= 0 && parsedLyrics.isNotEmpty()) {
            val isIndexChange = currentLineIndex != previousLineIndex
            if (isIndexChange && abs(currentLineIndex - previousLineIndex) > 1) {
                userScrolledRecently = false
            }

            if (!userScrolledRecently) {
                previousLineIndex = currentLineIndex
                // Find the corresponding lead item index (including nested backing harmonies)
                val targetItemIndex = lyricsItems.indexOfFirst { item ->
                    item is LyricsItem.LyricLine && (
                        item.index == currentLineIndex ||
                            item.backgroundLines.any { it.first == currentLineIndex }
                        )
                }

                if (targetItemIndex >= 0 && lyricsItems.isNotEmpty()) {
                    val offset = listState.layoutInfo.viewportSize.height / 3
                    listState.animateToLyricItemWithCatchUp(
                        targetIndex = targetItemIndex.coerceIn(0, lyricsItems.lastIndex),
                        scrollOffset = -offset,
                        lastIndex = lyricsItems.lastIndex,
                        noAnimation = lyricNoAnimationVal
                    )
                }
            }
        }
    }

    val handleSeek: ((Long) -> Unit)? = remember(onSeek, tapLyricsToSeek) {
        if (onSeek != null && tapLyricsToSeek) {
            { timestamp ->
                userScrolledRecently = false
                previousLineIndex = -1
                onSeek.invoke(timestamp)
            }
        } else {
            null
        }
    }

    val isInstrumental = remember(parsedLyrics, wordByWordLyrics) {
        isWordByWordInstrumental(parsedLyrics, wordByWordLyrics)
    }

    if (isInstrumental) {
        LyricsInstrumentalPlaceholder(
            modifier = modifier,
            titleText = "Instrumental",
            subtitleText = "No vocals detected in this song",
            textColor = textColor,
            activeColor = activeColor
        )
    } else if (parsedLyrics.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = context.getString(R.string.word_by_word_unavailable),
                style = MaterialTheme.typography.bodyLarge,
                color = (textColor ?: MaterialTheme.colorScheme.onSurface).copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            horizontalAlignment = when (textAlignment) {
                TextAlign.Start -> Alignment.Start
                TextAlign.End -> Alignment.End
                else -> Alignment.CenterHorizontally
            },
            contentPadding = PaddingValues(vertical = 30.dp)
        ) {
            itemsIndexed(
                items = lyricsItems,
                key = { index, item ->
                    when (item) {
                        is LyricsItem.LyricLine -> "lyric_line_${item.line.lineTimestamp}_${item.index}"
                        is LyricsItem.Gap -> "lyric_gap_${item.startTime}_${item.duration}_$index"
                    }
                },
                contentType = { _, item ->
                    when (item) {
                        is LyricsItem.LyricLine -> "lyric_line"
                        is LyricsItem.Gap -> "lyric_gap"
                    }
                }
            ) { _, item ->
                when (item) {
                    is LyricsItem.LyricLine -> {
                        val line = item.line
                        val index = item.index
                        val isLeadActive = currentLineIndex == index
                        val isBackgroundActive = index in activeBackgroundIndices
                        val isCurrentLine = isLeadActive || isBackgroundActive
                        val isUpcomingLine = index > currentLineIndex
                        val linesAhead = index - currentLineIndex
                        val distanceFromCurrent = abs(index - currentLineIndex)

                        Column(modifier = Modifier.fillMaxWidth()) {
                            WordByWordLyricLineItem(
                                line = line,
                                isCurrentLine = isCurrentLine,
                                isUpcomingLine = isUpcomingLine,
                                linesAhead = linesAhead,
                                distanceFromCurrent = if (isCurrentLine) 0 else distanceFromCurrent,
                                clock = if (isCurrentLine) clock else null,
                                textSizeMultiplier = textSizeMultiplier,
                                textAlignment = textAlignment,
                                showTranslation = showTranslation,
                                showRomanization = showRomanization,
                                onSeek = handleSeek,
                                onTapLyricsView = onTapLyricsView,
                                lyricBold = lyricBoldVal,
                                noAnimation = lyricNoAnimationVal,
                                wordDisplayStyle = wordDisplayStyle,
                                textColor = textColor,
                                activeColor = activeColor,
                                subtitleColor = subtitleColor
                            )
                            item.backgroundLines.forEach { (bgIdx, bgLine) ->
                                WordByWordLyricLineItem(
                                    line = bgLine,
                                    isCurrentLine = bgIdx in activeBackgroundIndices,
                                    isUpcomingLine = bgIdx > currentLineIndex,
                                    linesAhead = bgIdx - currentLineIndex,
                                    distanceFromCurrent = if (bgIdx in activeBackgroundIndices) 0 else abs(bgIdx - currentLineIndex),
                                    clock = if (bgIdx in activeBackgroundIndices) clock else null,
                                    textSizeMultiplier = textSizeMultiplier,
                                    textAlignment = textAlignment,
                                    showTranslation = showTranslation,
                                    showRomanization = showRomanization,
                                    onSeek = handleSeek,
                                    onTapLyricsView = onTapLyricsView,
                                    lyricBold = lyricBoldVal,
                                    noAnimation = lyricNoAnimationVal,
                                    wordDisplayStyle = wordDisplayStyle,
                                    textColor = textColor,
                                    activeColor = activeColor,
                                    subtitleColor = subtitleColor
                                )
                            }
                        }
                    }

                    is LyricsItem.Gap -> {
                        GapIndicatorItem(
                            item = item,
                            clock = clock,
                            noAnimation = lyricNoAnimationVal,
                            textColor = textColor,
                            activeColor = activeColor,
                            onSeek = handleSeek
                        )
                    }
                }
            }

            // Display lyrics source at the bottom
            if (!lyricsSource.isNullOrBlank()) {
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = stringResource(R.string.lyrics_source_attribution, lyricsSource),
                        style = MaterialTheme.typography.labelSmall,
                        color = (textColor ?: MaterialTheme.colorScheme.onSurface).copy(alpha = 0.5f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GapIndicatorItem(
    item: LyricsItem.Gap,
    clock: LyricsPlaybackClock,
    noAnimation: Boolean,
    textColor: Color?,
    activeColor: Color?,
    onSeek: ((Long) -> Unit)?
) {
    var time by remember(item) { mutableLongStateOf(item.startTime) }
    LaunchedEffect(clock, item) {
        while (true) {
            withFrameNanos { }
            val now = clock.value
            if (now != time) time = now
        }
    }

    InstrumentalBreakIndicator(
        startTimeMs = item.startTime,
        durationMs = item.duration,
        currentPlaybackTime = time,
        textColor = textColor,
        activeColor = activeColor,
        noAnimation = noAnimation,
        onSeek = onSeek
    )
}

@Composable
private fun WordByWordLyricLineItem(
    line: WordByWordLyricLine,
    isCurrentLine: Boolean,
    isUpcomingLine: Boolean,
    linesAhead: Int,
    distanceFromCurrent: Int,
    clock: LyricsPlaybackClock?,
    textSizeMultiplier: Float,
    textAlignment: TextAlign,
    showTranslation: Boolean,
    showRomanization: Boolean,
    onSeek: ((Long) -> Unit)?,
    onTapLyricsView: (() -> Unit)?,
    lyricBold: Boolean,
    noAnimation: Boolean,
    wordDisplayStyle: WordByWordDisplayStyle = WordByWordDisplayStyle.SWEPT_FILL,
    textColor: Color? = null,
    activeColor: Color? = null,
    subtitleColor: Color? = null
) {
    val scale by animateFloatAsState(
        targetValue = when {
            isCurrentLine -> 1.08f
            isUpcomingLine && linesAhead == 1 -> 1.02f
            else -> 1f
        },
        animationSpec = if (noAnimation) snap() else spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "lineScale"
    )

    val opacity by animateFloatAsState(
        targetValue = when {
            isCurrentLine -> 1f
            distanceFromCurrent == 1 -> 0.75f
            distanceFromCurrent == 2 -> 0.55f
            distanceFromCurrent == 3 -> 0.40f
            distanceFromCurrent == 4 -> 0.30f
            else -> 0.22f
        },
        animationSpec = if (noAnimation) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "lineOpacity"
    )

    val animatedTranslationY by animateFloatAsState(
        targetValue = when {
            isUpcomingLine && linesAhead <= 3 -> (linesAhead * 6f)
            else -> 0f
        },
        animationSpec = if (noAnimation) snap() else spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "lineTranslation"
    )

    val translationAlpha by animateFloatAsState(
        targetValue = if (isCurrentLine) 0.95f else 0.72f,
        animationSpec = if (noAnimation) snap() else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "translationAlpha"
    )

    val isWordTimed = remember(line) {
        RhythmLyricsParser.isLineWordTimed(line)
    }

    var activeWordIndex by remember(line) { mutableIntStateOf(-1) }
    var wordFill by remember(line) { mutableFloatStateOf(0f) }
    LaunchedEffect(clock, line) {
        if (clock == null) {
            if (activeWordIndex != -1) activeWordIndex = -1
            if (wordFill != 0f) wordFill = 0f
            return@LaunchedEffect
        }
        while (true) {
            withFrameNanos { }
            val time = clock.value
            val nextIndex = resolveActiveWordIndex(line.words, time)
            val word = line.words.getOrNull(nextIndex)
            val fill = when {
                word == null -> 0f
                word.endtime > word.timestamp ->
                    ((time - word.timestamp).toFloat() / (word.endtime - word.timestamp).toFloat()).coerceIn(0f, 1f)
                else -> 1f
            }
            if (nextIndex != activeWordIndex) {
                activeWordIndex = nextIndex
            }
            if (abs(fill - wordFill) >= 0.004f) {
                wordFill = fill
            }
        }
    }

    val isVoice2 = line.voiceTag in listOf("v2", "voice2")
    val isVoice3 = line.voiceTag in listOf("v3", "voice3", "group")
    val highlightInk = when {
        isVoice2 -> activeColor ?: MaterialTheme.colorScheme.secondary
        isVoice3 -> activeColor ?: MaterialTheme.colorScheme.tertiary
        else -> activeColor ?: MaterialTheme.colorScheme.primary
    }
    val unlitInk = when {
        isVoice2 || isVoice3 -> if (isCurrentLine) highlightInk.copy(alpha = 0.5f) else highlightInk
        isCurrentLine -> highlightInk.copy(alpha = 0.5f)
        else -> textColor ?: MaterialTheme.colorScheme.onSurface
    }

    var textLayoutResult by remember(line) { mutableStateOf<TextLayoutResult?>(null) }
    val wordSegments = remember(line.words) {
        WordByWordLyricsPolicy.buildWordRenderSegments(line.words)
    }

    val annotatedText = buildAnnotatedString {
        wordSegments.forEach { segment ->
            val word = line.words[segment.index]
            val isWordActive = isCurrentLine && segment.index == activeWordIndex
            val isWordPassed = isCurrentLine && segment.index < activeWordIndex
            val visualState = WordByWordLyricsPolicy.resolveWordVisualState(
                style = wordDisplayStyle,
                isCurrentLine = isCurrentLine,
                isWordActive = isWordActive,
                isWordPassed = isWordPassed,
                isLineWordTimed = isWordTimed
            )
            val activeGlow = if (!noAnimation && visualState.isEmphasized) {
                Shadow(
                    color = highlightInk.copy(alpha = 0.55f),
                    blurRadius = 14f
                )
            } else null

            val emphasisWeight = if (lyricBold) FontWeight.Black else FontWeight.Bold

            val style = if (visualState.useSweepGradient) {
                val layout = textLayoutResult
                val textLen = layout?.layoutInput?.text?.length ?: 0
                val startChar = segment.startCharIndex.coerceIn(0, (textLen - 1).coerceAtLeast(0))
                val endChar = (segment.endCharIndex - 1).coerceIn(startChar, (textLen - 1).coerceAtLeast(0))
                val startRect = layout?.getBoundingBox(startChar)
                val endRect = layout?.getBoundingBox(endChar)
                val canSweep = layout != null && textLen > 0 && !noAnimation &&
                    startRect != null && endRect != null &&
                    abs(startRect.top - endRect.top) < 2f &&
                    abs(endRect.right - startRect.left) > 0.5f

                if (canSweep && startRect != null && endRect != null) {
                    val activeBrush = Brush.linearGradient(
                        colorStops = arrayOf(
                            (wordFill - 0.15f).coerceIn(0f, 1f) to highlightInk,
                            (wordFill + 0.15f).coerceIn(0f, 1f) to unlitInk
                        ),
                        start = Offset(startRect.left, 0f),
                        end = Offset(endRect.right, 0f)
                    )
                    SpanStyle(
                        brush = activeBrush,
                        fontWeight = emphasisWeight,
                        shadow = activeGlow
                    )
                } else {
                    SpanStyle(
                        color = highlightInk,
                        fontWeight = emphasisWeight,
                        shadow = activeGlow
                    )
                }
            } else {
                SpanStyle(
                    color = if (visualState.isHighlighted) highlightInk else unlitInk,
                    fontWeight = when {
                        visualState.isEmphasized -> emphasisWeight
                        isCurrentLine -> if (lyricBold) FontWeight.ExtraBold else FontWeight.SemiBold
                        else -> if (lyricBold) FontWeight.Bold else FontWeight.Normal
                    },
                    shadow = when {
                        visualState.isEmphasized -> activeGlow
                        visualState.isHighlighted && !noAnimation -> Shadow(
                            color = highlightInk.copy(alpha = 0.25f),
                            blurRadius = 8f
                        )
                        else -> null
                    }
                )
            }

            if (segment.leadingSpace) {
                append(" ")
            }
            withStyle(style) {
                append(word.text)
            }
        }
    }

    val lineTextAlignment = if (textAlignment == TextAlign.Start && isVoice2) {
        TextAlign.End
    } else {
        textAlignment
    }
    val columnAlignment = when (lineTextAlignment) {
        TextAlign.Start -> Alignment.Start
        TextAlign.End -> Alignment.End
        else -> Alignment.CenterHorizontally
    }
    val backingScale = if (line.background) 0.84f else 1.0f

    val canHandleRowTap = LyricsInteractionPolicy.shouldAttachRowClick(
        hasSeekCallback = onSeek != null,
        tapToSeekEnabled = true,
        hasOverlayTapCallback = onTapLyricsView != null
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (canHandleRowTap) {
                    Modifier.clickable {
                        onSeek?.invoke(line.lineTimestamp)
                        onTapLyricsView?.invoke()
                    }
                } else {
                    Modifier
                }
            )
            .padding(
                vertical = if (line.background) 6.dp else 12.dp,
                horizontal = if (line.background) 24.dp else 16.dp
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (line.background && !isCurrentLine) opacity * 0.82f else opacity
                translationY = animatedTranslationY
            },
        horizontalAlignment = columnAlignment
    ) {
        SpeakerBadgeRow(
            voiceTag = line.voiceTag,
            isBackground = line.background,
            isCurrentLine = isCurrentLine,
            accentColor = highlightInk,
            horizontalAlignment = columnAlignment
        )

        Text(
            text = annotatedText,
            onTextLayout = { textLayoutResult = it },
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = MaterialTheme.typography.headlineSmall.fontSize * textSizeMultiplier * backingScale,
                lineHeight = MaterialTheme.typography.headlineSmall.lineHeight * 1.4f * textSizeMultiplier * backingScale
            ),
            textAlign = lineTextAlignment,
            modifier = Modifier.fillMaxWidth()
        )

        if (showTranslation && !line.translation.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = line.translation,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = FontStyle.Italic,
                    fontWeight = if (isCurrentLine) {
                        if (lyricBold) FontWeight.Bold else FontWeight.SemiBold
                    } else FontWeight.Normal,
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize * (0.92f * textSizeMultiplier),
                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.32f * textSizeMultiplier
                ),
                color = (subtitleColor ?: MaterialTheme.colorScheme.tertiary).copy(
                    alpha = if (isCurrentLine) 0.86f else 0.62f
                ),
                textAlign = lineTextAlignment,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(translationAlpha)
            )
        }

        val hasDistinctRomanization = showRomanization &&
            !line.romanization.isNullOrBlank() &&
            (line.translation.isNullOrBlank() || line.romanization.trim().lowercase() != line.translation.trim().lowercase())

        if (hasDistinctRomanization) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = line.romanization,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (lyricBold) FontWeight.Medium else FontWeight.Normal,
                    fontSize = MaterialTheme.typography.bodySmall.fontSize * (0.9f * textSizeMultiplier),
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight * 1.3f * textSizeMultiplier,
                    letterSpacing = 0.02.sp
                ),
                color = (textColor ?: MaterialTheme.colorScheme.onSurface).copy(
                    alpha = if (isCurrentLine) 0.68f else 0.5f
                ),
                textAlign = lineTextAlignment,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun isWordByWordInstrumental(lines: List<WordByWordLyricLine>, rawLyrics: String): Boolean {
    val canonical = rawLyrics.trim().lowercase().removeSurrounding("[", "]").removeSurrounding("(", ")").trim()
    if (lines.isEmpty()) {
        return canonical.isNotEmpty() && (
            canonical == "instrumental" ||
                canonical == "no vocals" ||
                canonical == "music" ||
                canonical == "instrumental track" ||
                canonical == "pure instrumental" ||
                canonical == "no lyrics"
            )
    }

    if (lines.size <= 2) {
        return lines.all { line ->
            val text = line.words.joinToString(" ") { it.text }
            val textCanonical = text.trim().lowercase().removeSurrounding("[", "]").removeSurrounding("(", ")").trim()
            textCanonical.isEmpty() ||
                textCanonical == "instrumental" ||
                textCanonical == "no vocals" ||
                textCanonical == "music" ||
                textCanonical == "instrumental break" ||
                textCanonical == "instrumental track" ||
                textCanonical == "pure instrumental" ||
                textCanonical == "no lyrics" ||
                textCanonical == "♪" ||
                textCanonical == "♫"
        }
    }
    return false
}
