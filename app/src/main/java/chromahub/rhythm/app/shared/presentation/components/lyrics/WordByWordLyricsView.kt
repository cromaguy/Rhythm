/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.util.RhythmLyricsParser
import chromahub.rhythm.app.util.WordByWordDisplayStyle
import chromahub.rhythm.app.util.WordByWordLyricLine
import chromahub.rhythm.app.util.WordByWordWord
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs

sealed class LyricsItem {
    data class LyricLine(
        val line: WordByWordLyricLine,
        val index: Int,
        val backgroundLines: List<Pair<Int, WordByWordLyricLine>> = emptyList()
    ) : LyricsItem()

    data class Gap(val duration: Long, val startTime: Long) : LyricsItem()
}

internal sealed class TimelineItem {
    data class Line(
        val line: SyncLine,
        val index: Int,
        val backgroundLines: List<Pair<Int, SyncLine>> = emptyList()
    ) : TimelineItem()

    data class Gap(val duration: Long, val startTime: Long) : TimelineItem()
}

private const val LARGE_SCROLL_CATCH_UP_DELTA = 8
private const val MIN_VOCAL_GAP_MS = 5_200L

private fun WordByWordLyricLine.effectiveLineEndtime(): Long {
    val maxWordEnd = words.maxOfOrNull { it.endtime } ?: lineEndtime
    return maxOf(lineEndtime, maxWordEnd, lineTimestamp)
}

internal fun buildGroupedWordByWordItems(
    visibleLyricsLines: List<WordByWordLyricLine>
): List<LyricsItem> {
    val vocalLines = visibleLyricsLines.mapIndexedNotNull { i, line ->
        if (line.words.any { it.text.isNotBlank() }) i to line else null
    }
    if (vocalLines.isEmpty()) return emptyList()

    val intervals = vocalLines.zipWithNext { (_, a), (_, b) ->
        (b.lineTimestamp - a.lineTimestamp).coerceAtLeast(0L)
    }.filter { it > 0L }
    val medianInterval = if (intervals.isNotEmpty()) {
        intervals.sorted().let { it[it.size / 2] }
    } else {
        2_000L
    }
    val longGapThreshold = maxOf(MIN_VOCAL_GAP_MS, (medianInterval * 2.4f).toLong())

    val grouped = mutableListOf<LyricsItem.LyricLine>()
    vocalLines.forEach { (originalIndex, line) ->
        if (line.background && grouped.isNotEmpty()) {
            val previous = grouped.removeAt(grouped.lastIndex)
            grouped.add(previous.copy(backgroundLines = previous.backgroundLines + (originalIndex to line)))
        } else {
            grouped.add(LyricsItem.LyricLine(line = line, index = originalIndex))
        }
    }

    val items = mutableListOf<LyricsItem>()
    grouped.forEachIndexed { index, group ->
        items.add(group)
        if (index < grouped.lastIndex) {
            val nextGroup = grouped[index + 1]
            val groupEndMs = maxOf(
                group.line.effectiveLineEndtime(),
                group.backgroundLines.maxOfOrNull { it.second.effectiveLineEndtime() } ?: 0L
            )
            val gapDuration = nextGroup.line.lineTimestamp - groupEndMs
            val shouldAddGap = if (!group.line.endIsImplicit) {
                gapDuration >= 4_500L
            } else {
                val intervalToNext = nextGroup.line.lineTimestamp - group.line.lineTimestamp
                intervalToNext >= longGapThreshold && gapDuration >= 3_500L
            }
            if (shouldAddGap) {
                items.add(LyricsItem.Gap(duration = gapDuration, startTime = groupEndMs))
            }
        }
    }
    return items
}

internal fun buildTimelineItems(lines: List<SyncLine>): List<TimelineItem> {
    if (lines.isEmpty()) return emptyList()

    val intervals = lines.zipWithNext { a, b -> (b.startMs - a.startMs).coerceAtLeast(0L) }
        .filter { it > 0L }
    val medianInterval = intervals.sorted().let { if (it.isEmpty()) 2_000L else it[it.size / 2] }
    val longGapThreshold = maxOf(MIN_VOCAL_GAP_MS, (medianInterval * 2.4f).toLong())

    val grouped = mutableListOf<TimelineItem.Line>()
    lines.forEach { line ->
        if (line.voice.isBackground && grouped.isNotEmpty()) {
            val previous = grouped.removeAt(grouped.lastIndex)
            grouped.add(previous.copy(backgroundLines = previous.backgroundLines + (line.index to line)))
        } else {
            grouped.add(TimelineItem.Line(line = line, index = line.index))
        }
    }

    val items = mutableListOf<TimelineItem>()
    grouped.forEachIndexed { index, group ->
        items.add(group)
        if (index < grouped.lastIndex) {
            val nextGroup = grouped[index + 1]
            val groupEnd = maxOf(
                group.line.effectiveEndMs,
                group.backgroundLines.maxOfOrNull { it.second.effectiveEndMs } ?: 0L
            )
            val gapDuration = nextGroup.line.startMs - groupEnd
            val shouldAddGap = if (!group.line.endIsImplicit) {
                gapDuration >= 4_500L
            } else {
                val intervalToNext = nextGroup.line.startMs - group.line.startMs
                intervalToNext >= longGapThreshold && gapDuration >= 3_500L
            }
            if (shouldAddGap) {
                items.add(TimelineItem.Gap(duration = gapDuration, startTime = groupEnd))
            }
        }
    }
    return items
}

internal fun isInstrumentalGapAt(items: List<TimelineItem>, timeMs: Long): Boolean =
    items.any { item ->
        item is TimelineItem.Gap &&
            timeMs >= item.startTime &&
            timeMs < item.startTime + item.duration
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
    var bestScore = timingRichnessScore(lines[firstIndexAtTimestamp])
    for (index in (firstIndexAtTimestamp + 1)..lastIndexAtPlayback) {
        val candidate = lines[index]
        if (candidate.lineTimestamp != activeTimestamp) continue
        val candidateScore = timingRichnessScore(candidate)
        if (candidateScore > bestScore) {
            bestScore = candidateScore
            bestIndex = index
        }
    }
    return bestIndex
}

private fun timingRichnessScore(line: WordByWordLyricLine): Int {
    if (line.words.isEmpty()) return 0
    val distinctWordStarts = line.words.map { it.timestamp }.distinct().size
    val advancingStarts = line.words.zipWithNext().count { (first, second) ->
        second.timestamp > first.timestamp
    }
    val partWords = line.words.count { it.isPart }
    val positiveDurations = line.words.count { it.endtime > it.timestamp }
    return (distinctWordStarts * 32) + (advancingStarts * 24) + (partWords * 16) + (positiveDurations * 8)
}

internal fun resolveActiveWordIndex(
    words: List<WordByWordWord>,
    timeMs: Long
): Int = words.indexOfLast { word -> timeMs >= word.timestamp }

internal suspend fun LazyListState.animateToLyricItemWithCatchUp(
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

enum class WordAnimationPreset {
    DEFAULT,
    BOUNCE,
    SLIDE,
    GLOW,
    KARAOKE,
    MINIMAL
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
    oppositeVoiceColor: Color? = null,
    chorusVoiceColor: Color? = null,
    isPlaying: Boolean = true,
    positionProvider: (() -> Long)? = null
) {
    val context = LocalContext.current

    val appSettings = remember(context) { AppSettings.getInstance(context) }
    val lyricBoldVal by appSettings.lyricBold.collectAsState()
    val rawLyricNoAnimationVal by appSettings.lyricNoAnimation.collectAsState()
    val isHeavyVisualsAllowed by appSettings.isHeavyVisualsAllowed.collectAsState()
    val lyricNoAnimationVal = rawLyricNoAnimationVal || !isHeavyVisualsAllowed
    val tapLyricsToSeek by appSettings.tapLyricsToSeek.collectAsState()
    val wordDisplayStyleRaw by appSettings.lyricsWordDisplayStyle.collectAsState()
    val wordDisplayStyle = remember(wordDisplayStyleRaw) {
        WordByWordDisplayStyle.fromKey(wordDisplayStyleRaw)
    }

    val parsedLyrics = remember(wordByWordLyrics) {
        RhythmLyricsParser.parseWordByWordLyrics(wordByWordLyrics)
    }

    val lyricsAlignment by appSettings.playerLyricsAlignment.collectAsState()
    val voiceAwareAlignment = lyricsAlignment == "AUTO"
    val autoWordSync by appSettings.translationAutoWord.collectAsState()
    val timeline = remember(parsedLyrics, autoWordSync) {
        LyricsSyncEngine.fromWordByWord(parsedLyrics, autoWordSync)
    }
    val timelineItems = remember(timeline) { buildTimelineItems(timeline) }
    val multiVoiceLayout = remember(timeline) {
        timeline.any { it.voice != LyricsVoice.SOLO }
    }

    val clock = rememberLyricsPlaybackClock(
        positionMs = currentPlaybackTime,
        isPlaying = isPlaying,
        syncOffsetMs = syncOffset,
        resetKey = wordByWordLyrics,
        positionProvider = positionProvider
    )

    var currentLineIndex by remember(wordByWordLyrics) { mutableIntStateOf(-1) }
    var activeBackgroundIndices by remember(wordByWordLyrics) { mutableStateOf(emptySet<Int>()) }
    var instrumentalGapActive by remember(wordByWordLyrics) { mutableStateOf(false) }

    LaunchedEffect(clock, timeline, timelineItems) {
        var lastBackgroundCheckMs = Long.MIN_VALUE
        snapshotFlow { clock.value }.collect { time ->
            val nextLine = LyricsSyncEngine.resolveLineIndex(timeline, time)
            val lineChanged = nextLine != currentLineIndex
            if (lineChanged) currentLineIndex = nextLine
            val inGap = isInstrumentalGapAt(timelineItems, time)
            if (inGap != instrumentalGapActive) instrumentalGapActive = inGap
            val checkBackground = lineChanged ||
                lastBackgroundCheckMs == Long.MIN_VALUE ||
                time < lastBackgroundCheckMs ||
                time - lastBackgroundCheckMs >= 120L
            if (checkBackground) {
                lastBackgroundCheckMs = time
                val nextBackground = timeline.mapNotNull { line ->
                    if (line.voice.isBackground && time >= line.startMs && time < line.effectiveEndMs) {
                        line.index
                    } else {
                        null
                    }
                }.toSet()
                if (nextBackground != activeBackgroundIndices) activeBackgroundIndices = nextBackground
            }
        }
    }

    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    var userScrolledRecently by remember { mutableStateOf(false) }
    var previousLineIndex by remember { mutableIntStateOf(-1) }

    LaunchedEffect(isDragged) {
        if (isDragged) {
            userScrolledRecently = true
        } else if (userScrolledRecently) {
            snapshotFlow { listState.isScrollInProgress }.first { !it }
            delay(3_500L)
            userScrolledRecently = false
        }
    }

    LaunchedEffect(wordByWordLyrics) {
        previousLineIndex = -1
        userScrolledRecently = false
    }

    LaunchedEffect(currentLineIndex) {
        val index = currentLineIndex
        if (index >= 0 && previousLineIndex >= 0 && abs(index - previousLineIndex) > 1) {
            userScrolledRecently = false
        }
        if (index >= 0) previousLineIndex = index
    }

    val anchorTarget = remember(timelineItems, currentLineIndex) {
        val index = currentLineIndex
        if (index < 0) -1
        else timelineItems.indexOfFirst { item ->
            item is TimelineItem.Line && (
                item.index == index ||
                    item.backgroundLines.any { it.first == index }
                )
        }
    }
    val nextLineStartMs = remember(timeline, currentLineIndex) {
        timeline.getOrNull(currentLineIndex + 1)?.startMs ?: Long.MAX_VALUE
    }
    val latestAnchorTarget = rememberUpdatedState(anchorTarget)
    val latestNextLineStart = rememberUpdatedState(nextLineStartMs)

    LaunchedEffect(userScrolledRecently, anchorTarget) {
        if (!userScrolledRecently || anchorTarget < 0) return@LaunchedEffect
        snapshotFlow {
            val visible = listState.layoutInfo.visibleItemsInfo
            visible.isNotEmpty() && visible.none { it.index == anchorTarget }
        }.first { it }
        userScrolledRecently = false
    }

    LaunchedEffect(wordByWordLyrics) {
        listState.followLyricsAnchor(
            targetIndex = { latestAnchorTarget.value },
            timeToNextLineMs = {
                val next = latestNextLineStart.value
                if (next == Long.MAX_VALUE) 1_000L
                else (next - clock.value).coerceAtLeast(60L)
            },
            shouldFollow = {
                !userScrolledRecently && !isDragged && !listState.isScrollInProgress
            },
            noAnimation = { lyricNoAnimationVal }
        )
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

    val isInstrumental = remember(timeline, wordByWordLyrics) {
        isWordByWordInstrumental(timeline, wordByWordLyrics)
    }

    if (isInstrumental) {
        LyricsInstrumentalPlaceholder(
            modifier = modifier,
            titleText = "Instrumental",
            subtitleText = "No vocals detected in this song",
            textColor = textColor,
            activeColor = activeColor
        )
    } else if (timeline.isEmpty()) {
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
        val screenHeightDp = LocalConfiguration.current.screenHeightDp
        val lyricBottomPadding = 30.dp + (screenHeightDp * 0.65f).dp
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            horizontalAlignment = when (textAlignment) {
                TextAlign.Start -> Alignment.Start
                TextAlign.End -> Alignment.End
                else -> Alignment.CenterHorizontally
            },
            contentPadding = PaddingValues(top = 30.dp, bottom = lyricBottomPadding)
        ) {
            itemsIndexed(
                items = timelineItems,
                key = { index, item ->
                    when (item) {
                        is TimelineItem.Line -> "lyric_line_${item.line.startMs}_${item.index}"
                        is TimelineItem.Gap -> "lyric_gap_${item.startTime}_${item.duration}_$index"
                    }
                },
                contentType = { _, item ->
                    when (item) {
                        is TimelineItem.Line -> "lyric_line"
                        is TimelineItem.Gap -> "lyric_gap"
                    }
                }
            ) { _, item ->
                when (item) {
                    is TimelineItem.Line -> {
                        val isLeadActive = !instrumentalGapActive && currentLineIndex == item.index
                        val leadDistance = when {
                            isLeadActive -> 0
                            instrumentalGapActive && item.index == currentLineIndex -> 2
                            else -> abs(item.index - currentLineIndex)
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SyncLyricItem(
                                line = item.line,
                                isActive = isLeadActive,
                                distance = leadDistance,
                                clock = if (isLeadActive) clock else null,
                                textSizeMultiplier = textSizeMultiplier,
                                textAlignment = textAlignment,
                                showTranslation = showTranslation,
                                showRomanization = showRomanization,
                                onSeek = handleSeek,
                                onTapLyricsView = onTapLyricsView,
                                lyricBold = lyricBoldVal,
                                noAnimation = lyricNoAnimationVal,
                                wordDisplayStyle = wordDisplayStyle,
                                multiVoiceLayout = multiVoiceLayout,
                                voiceAwareAlignment = voiceAwareAlignment,
                                oppositeVoiceColor = oppositeVoiceColor,
                                chorusVoiceColor = chorusVoiceColor,
                                textColor = textColor,
                                activeColor = activeColor,
                                subtitleColor = subtitleColor
                            )
                            item.backgroundLines.forEach { (backgroundIndex, backgroundLine) ->
                                val isBackgroundActive = !instrumentalGapActive && backgroundIndex in activeBackgroundIndices
                                val backgroundDistance = when {
                                    isBackgroundActive -> 0
                                    instrumentalGapActive && backgroundIndex == currentLineIndex -> 2
                                    else -> abs(backgroundIndex - currentLineIndex)
                                }
                                SyncLyricItem(
                                    line = backgroundLine,
                                    isActive = isBackgroundActive,
                                    distance = backgroundDistance,
                                    clock = if (isBackgroundActive) clock else null,
                                    textSizeMultiplier = textSizeMultiplier,
                                    textAlignment = textAlignment,
                                    showTranslation = showTranslation,
                                    showRomanization = showRomanization,
                                    onSeek = handleSeek,
                                    onTapLyricsView = onTapLyricsView,
                                    lyricBold = lyricBoldVal,
                                    noAnimation = lyricNoAnimationVal,
                                    wordDisplayStyle = wordDisplayStyle,
                                    multiVoiceLayout = multiVoiceLayout,
                                    voiceAwareAlignment = voiceAwareAlignment,
                                    oppositeVoiceColor = oppositeVoiceColor,
                                    chorusVoiceColor = chorusVoiceColor,
                                    textColor = textColor,
                                    activeColor = activeColor,
                                    subtitleColor = subtitleColor
                                )
                            }
                        }
                    }

                    is TimelineItem.Gap -> {
                        VocalGapItem(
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
internal fun SyncLyricItem(
    line: SyncLine,
    isActive: Boolean,
    distance: Int,
    clock: LyricsPlaybackClock?,
    textSizeMultiplier: Float,
    textAlignment: TextAlign,
    showTranslation: Boolean,
    showRomanization: Boolean,
    onSeek: ((Long) -> Unit)?,
    onTapLyricsView: (() -> Unit)?,
    lyricBold: Boolean,
    noAnimation: Boolean,
    wordDisplayStyle: WordByWordDisplayStyle,
    multiVoiceLayout: Boolean,
    voiceAwareAlignment: Boolean,
    oppositeVoiceColor: Color?,
    chorusVoiceColor: Color?,
    textColor: Color?,
    activeColor: Color?,
    subtitleColor: Color?
) {
    SyncLyricLineItem(
        line = line,
        isActive = isActive,
        distance = distance,
        clock = if (isActive) clock else null,
        textSizeMultiplier = textSizeMultiplier,
        textAlignment = textAlignment,
        showTranslation = showTranslation,
        showRomanization = showRomanization,
        onSeek = onSeek,
        onTapLyricsView = onTapLyricsView,
        lyricBold = lyricBold,
        noAnimation = noAnimation,
        sweepActiveWord = wordDisplayStyle == WordByWordDisplayStyle.SWEPT_FILL,
        highlightPassed = wordDisplayStyle != WordByWordDisplayStyle.CURRENT_WORD_ONLY,
        multiVoiceLayout = multiVoiceLayout,
        voiceAwareAlignment = voiceAwareAlignment,
        oppositeVoiceColor = oppositeVoiceColor,
        chorusVoiceColor = chorusVoiceColor,
        textColor = textColor,
        activeColor = activeColor,
        subtitleColor = subtitleColor
    )
}

@Composable
private fun VocalGapItem(
    item: TimelineItem.Gap,
    clock: LyricsPlaybackClock,
    noAnimation: Boolean,
    textColor: Color?,
    activeColor: Color?,
    onSeek: ((Long) -> Unit)?
) {
    var time by remember(item) { mutableLongStateOf(item.startTime) }
    LaunchedEffect(clock, item) {
        snapshotFlow { clock.value }.collect { now ->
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

private fun isWordByWordInstrumental(lines: List<SyncLine>, rawLyrics: String): Boolean {
    val canonical = rawLyrics.trim().lowercase()
        .removeSurrounding("[", "]")
        .removeSurrounding("(", ")")
        .trim()
    if (lines.isEmpty()) {
        return canonical.isNotEmpty() && canonical in INSTRUMENTAL_MARKERS
    }
    if (lines.size <= 2) {
        return lines.all { line ->
            val textCanonical = line.text.trim().lowercase()
                .removeSurrounding("[", "]")
                .removeSurrounding("(", ")")
                .trim()
            textCanonical.isEmpty() || textCanonical in INSTRUMENTAL_MARKERS
        }
    }
    return false
}

internal val INSTRUMENTAL_MARKERS = setOf(
    "instrumental",
    "no vocals",
    "music",
    "instrumental break",
    "instrumental track",
    "pure instrumental",
    "no lyrics",
    "♪",
    "♫"
)
