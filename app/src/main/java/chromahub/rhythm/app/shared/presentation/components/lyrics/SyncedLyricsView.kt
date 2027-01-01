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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import chromahub.rhythm.app.util.LyricLine
import chromahub.rhythm.app.util.LyricsParser
import chromahub.rhythm.app.util.WordByWordDisplayStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.math.abs

internal fun resolveSyncedLineIndex(lines: List<LyricLine>, timeMs: Long): Int =
    lines.indexOfLast { timeMs >= it.timestamp }

@Composable
fun SyncedLyricsView(
    lyrics: String,
    currentPlaybackTime: Long,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    parsedLyricsInput: List<LyricLine>? = null,
    onSeek: ((Long) -> Unit)? = null,
    syncOffset: Long = 0L,
    showTranslation: Boolean = true,
    showRomanization: Boolean = true,
    lyricsSource: String? = null,
    textSizeMultiplier: Float = 1.0f,
    textAlignment: TextAlign = TextAlign.Center,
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

    val parsedLyrics by produceState(
        initialValue = parsedLyricsInput ?: emptyList(),
        key1 = lyrics,
        key2 = parsedLyricsInput
    ) {
        value = if (parsedLyricsInput != null) {
            parsedLyricsInput
        } else {
            withContext(Dispatchers.Default) { LyricsParser.parseLyrics(lyrics) }
        }
    }

    val appSettings = remember(context) { AppSettings.getInstance(context) }
    val lyricBoldVal by appSettings.lyricBold.collectAsState()
    val rawLyricNoAnimationVal by appSettings.lyricNoAnimation.collectAsState()
    val isHeavyVisualsAllowed by appSettings.isHeavyVisualsAllowed.collectAsState()
    val lyricNoAnimationVal = rawLyricNoAnimationVal || !isHeavyVisualsAllowed
    val tapLyricsToSeek by appSettings.tapLyricsToSeek.collectAsState()

    val lyricsAlignment by appSettings.playerLyricsAlignment.collectAsState()
    val voiceAwareAlignment = lyricsAlignment == "AUTO"
    val autoWordSync by appSettings.translationAutoWord.collectAsState()
    val timeline = remember(parsedLyrics, autoWordSync) {
        LyricsSyncEngine.fromSyncedLines(parsedLyrics, autoWordSync)
    }
    val lineWordDisplayStyle = if (autoWordSync) {
        WordByWordDisplayStyle.SWEPT_FILL
    } else {
        WordByWordDisplayStyle.WORD_STEP
    }
    val lyricsItems = remember(timeline) { buildTimelineItems(timeline) }
    val multiVoiceLayout = remember(timeline) {
        timeline.any { it.voice != LyricsVoice.SOLO }
    }

    val itemIndexOfLine = remember(lyricsItems) {
        buildMap {
            lyricsItems.forEachIndexed { itemIndex, item ->
                if (item is TimelineItem.Line) {
                    put(item.index, itemIndex)
                    item.backgroundLines.forEach { (backgroundIndex, _) ->
                        put(backgroundIndex, itemIndex)
                    }
                }
            }
        }
    }

    val clock = rememberLyricsPlaybackClock(
        positionMs = currentPlaybackTime,
        isPlaying = isPlaying,
        syncOffsetMs = syncOffset,
        resetKey = lyrics,
        positionProvider = positionProvider
    )

    var currentLineIndex by remember(lyrics) { mutableIntStateOf(-1) }
    var instrumentalGapActive by remember(lyrics) { mutableStateOf(false) }
    LaunchedEffect(clock, timeline, lyricsItems) {
        snapshotFlow { clock.value }.collect { time ->
            val next = LyricsSyncEngine.resolveLineIndex(timeline, time)
            if (next != currentLineIndex) currentLineIndex = next
            val inGap = isInstrumentalGapAt(lyricsItems, time)
            if (inGap != instrumentalGapActive) instrumentalGapActive = inGap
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

    LaunchedEffect(lyrics, parsedLyricsInput) {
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

    val anchorTarget = remember(lyricsItems, itemIndexOfLine, currentLineIndex) {
        if (currentLineIndex < 0) -1 else itemIndexOfLine[currentLineIndex] ?: -1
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

    LaunchedEffect(lyrics, parsedLyricsInput) {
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

    val isInstrumental = remember(parsedLyrics, lyrics) {
        isInstrumentalOrNoVocals(parsedLyrics, lyrics)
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
                text = context.getString(R.string.synced_lyrics_unavailable),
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
                items = lyricsItems,
                key = { index, item ->
                    when (item) {
                        is TimelineItem.Line -> "synced_line_${item.line.startMs}_${item.index}"
                        is TimelineItem.Gap -> "synced_gap_${item.startTime}_${item.duration}_$index"
                    }
                },
                contentType = { _, item ->
                    when (item) {
                        is TimelineItem.Line -> "synced_line"
                        is TimelineItem.Gap -> "synced_gap"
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
                                wordDisplayStyle = lineWordDisplayStyle,
                                multiVoiceLayout = multiVoiceLayout,
                                voiceAwareAlignment = voiceAwareAlignment,
                                oppositeVoiceColor = oppositeVoiceColor,
                                chorusVoiceColor = chorusVoiceColor,
                                textColor = textColor,
                                activeColor = activeColor,
                                subtitleColor = subtitleColor
                            )
                            item.backgroundLines.forEach { (backgroundIndex, backgroundLine) ->
                                val isBackgroundActive = !instrumentalGapActive && backgroundIndex == currentLineIndex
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
                                    wordDisplayStyle = lineWordDisplayStyle,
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
                        SyncedVocalGapItem(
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
private fun SyncedVocalGapItem(
    item: TimelineItem.Gap,
    clock: LyricsPlaybackClock,
    noAnimation: Boolean,
    textColor: Color? = null,
    activeColor: Color? = null,
    onSeek: ((Long) -> Unit)? = null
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

private fun isInstrumentalOrNoVocals(lines: List<LyricLine>, rawLyrics: String): Boolean {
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
