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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.util.LyricLine
import chromahub.rhythm.app.util.LyricsParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.math.abs

private sealed class SyncedLyricsItem {
    data class Line(val line: LyricLine, val index: Int) : SyncedLyricsItem()
    data class Gap(val duration: Long, val startTime: Long) : SyncedLyricsItem()
}

private const val MIN_VOCAL_GAP_MS = 5200L
private const val LARGE_SCROLL_CATCH_UP_DELTA = 8

private suspend fun LazyListState.animateToSyncedItemWithCatchUp(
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
        scrollToItem(safeTargetIndex, scrollOffset = scrollOffset)
        return
    }

    if (delta >= LARGE_SCROLL_CATCH_UP_DELTA) {
        val prePositionIndex = if (safeTargetIndex > currentIndex) {
            (safeTargetIndex - 1).coerceAtLeast(0)
        } else {
            (safeTargetIndex + 1).coerceAtMost(lastIndex)
        }

        if (prePositionIndex != safeTargetIndex) {
            scrollToItem(prePositionIndex, scrollOffset = scrollOffset)
        }
    }

    animateScrollToItem(safeTargetIndex, scrollOffset = scrollOffset)
}

private fun buildSyncedLyricsItems(lines: List<LyricLine>): List<SyncedLyricsItem> {
    val filtered = lines.mapIndexedNotNull { i, line ->
        if (line.text.isNotBlank()) i to line else null
    }
    if (filtered.isEmpty()) return emptyList()

    val intervals = filtered.zipWithNext { (_, a), (_, b) -> (b.timestamp - a.timestamp).coerceAtLeast(0L) }
        .filter { it > 0L }

    val medianInterval = if (intervals.isNotEmpty()) {
        val sorted = intervals.sorted()
        sorted[sorted.size / 2]
    } else {
        2000L
    }

    val vocalEstimate = (medianInterval * 0.9f).toLong().coerceIn(900L, 2600L)
    val longGapThreshold = maxOf(MIN_VOCAL_GAP_MS, (medianInterval * 2.4f).toLong())

    return buildList {
        filtered.forEachIndexed { idx, (origIdx, line) ->
            add(SyncedLyricsItem.Line(line, origIdx))

            if (idx < filtered.lastIndex) {
                val nextLine = filtered[idx + 1].second
                val intervalToNext = nextLine.timestamp - line.timestamp

                var explicitGapStart: Long? = line.endTime
                if (explicitGapStart == null) {
                    for (i in origIdx + 1 until filtered[idx + 1].first) {
                        if (lines[i].text.isBlank()) {
                            explicitGapStart = lines[i].timestamp
                            break
                        }
                    }
                }

                val hasExplicitGap = explicitGapStart != null
                val gapStart = explicitGapStart ?: (line.timestamp + vocalEstimate)
                val gapDuration = (nextLine.timestamp - gapStart).coerceAtLeast(0L)

                val shouldAddGap = if (hasExplicitGap) {
                    gapDuration >= 1800L
                } else {
                    intervalToNext >= longGapThreshold && gapDuration >= 1800L
                }

                if (shouldAddGap) {
                    add(
                        SyncedLyricsItem.Gap(
                            duration = gapDuration,
                            startTime = gapStart
                        )
                    )
                }
            }
        }
    }
}

internal fun resolveSyncedLineIndex(lines: List<LyricLine>, timeMs: Long): Int =
    lines.indexOfLast { it.timestamp <= timeMs }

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
    isPlaying: Boolean = true
) {
    val context = LocalContext.current

    val parsedLyrics by produceState(
        initialValue = parsedLyricsInput ?: emptyList(),
        key1 = lyrics,
        key2 = parsedLyricsInput
    ) {
        value = parsedLyricsInput ?: emptyList()
        value = if (parsedLyricsInput != null) {
            parsedLyricsInput
        } else {
            withContext(Dispatchers.Default) {
                LyricsParser.parseLyrics(lyrics)
            }
        }
    }

    val appSettings = remember(context) { AppSettings.getInstance(context) }
    val lyricBoldVal by appSettings.lyricBold.collectAsState()
    val lyricNoAnimationVal by appSettings.lyricNoAnimation.collectAsState()
    val tapLyricsToSeek by appSettings.tapLyricsToSeek.collectAsState()

    val lyricsItems = remember(parsedLyrics) {
        buildSyncedLyricsItems(parsedLyrics)
    }

    val lineToItemIndex = remember(lyricsItems) {
        buildMap {
            lyricsItems.forEachIndexed { itemIndex, item ->
                if (item is SyncedLyricsItem.Line) {
                    put(item.index, itemIndex)
                }
            }
        }
    }

    val clock = rememberLyricsPlaybackClock(
        positionMs = currentPlaybackTime,
        isPlaying = isPlaying,
        syncOffsetMs = syncOffset,
        resetKey = lyrics
    )

    var currentLineIndex by remember(lyrics) { mutableIntStateOf(-1) }
    LaunchedEffect(clock, parsedLyrics) {
        while (true) {
            withFrameNanos { }
            val next = resolveSyncedLineIndex(parsedLyrics, clock.value)
            if (next != currentLineIndex) {
                currentLineIndex = next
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
    LaunchedEffect(lyrics, parsedLyricsInput) {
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
                val offset = listState.layoutInfo.viewportSize.height / 3
                val targetItemIndex = (lineToItemIndex[currentLineIndex] ?: currentLineIndex)
                    .coerceIn(0, lyricsItems.lastIndex.coerceAtLeast(0))
                if (lyricsItems.isNotEmpty()) {
                    listState.animateToSyncedItemWithCatchUp(
                        targetIndex = targetItemIndex,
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
    } else if (parsedLyrics.isEmpty()) {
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
                        is SyncedLyricsItem.Line -> "synced_line_${item.line.timestamp}_${item.index}"
                        is SyncedLyricsItem.Gap -> "synced_gap_${item.startTime}_${item.duration}_$index"
                    }
                },
                contentType = { _, item ->
                    when (item) {
                        is SyncedLyricsItem.Line -> "synced_line"
                        is SyncedLyricsItem.Gap -> "synced_gap"
                    }
                }
            ) { _, item ->
                when (item) {
                    is SyncedLyricsItem.Line -> {
                        SyncedLyricItem(
                            line = item.line,
                            index = item.index,
                            currentLineIndex = currentLineIndex,
                            onSeek = handleSeek,
                            showTranslation = showTranslation,
                            showRomanization = showRomanization,
                            textSizeMultiplier = textSizeMultiplier,
                            textAlignment = textAlignment,
                            onTapLyricsView = onTapLyricsView,
                            lyricBold = lyricBoldVal,
                            noAnimation = lyricNoAnimationVal,
                            textColor = textColor,
                            activeColor = activeColor,
                            subtitleColor = subtitleColor
                        )
                    }

                    is SyncedLyricsItem.Gap -> {
                        SyncedVocalGapItem(
                            item = item,
                            clock = clock,
                            noAnimation = lyricNoAnimationVal,
                            textColor = textColor,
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
private fun SyncedVocalGapItem(
    item: SyncedLyricsItem.Gap,
    clock: LyricsPlaybackClock,
    noAnimation: Boolean,
    textColor: Color? = null,
    onSeek: ((Long) -> Unit)? = null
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
        activeColor = null,
        noAnimation = noAnimation,
        onSeek = onSeek
    )
}

@Composable
private fun SyncedLyricItem(
    line: LyricLine,
    index: Int,
    currentLineIndex: Int,
    onSeek: ((Long) -> Unit)?,
    showTranslation: Boolean,
    showRomanization: Boolean,
    textSizeMultiplier: Float = 1.0f,
    textAlignment: TextAlign = TextAlign.Center,
    onTapLyricsView: (() -> Unit)? = null,
    lyricBold: Boolean = false,
    noAnimation: Boolean = false,
    textColor: Color? = null,
    activeColor: Color? = null,
    subtitleColor: Color? = null
) {
    val isCurrentLine = currentLineIndex == index
    val distanceFromCurrent = abs(index - currentLineIndex)

    val scale by animateFloatAsState(
        targetValue = if (isCurrentLine) 1.10f else 1f,
        animationSpec = if (noAnimation) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "lineScale_$index"
    )

    val alpha by animateFloatAsState(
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
            stiffness = Spring.StiffnessMedium
        ),
        label = "lineAlpha_$index"
    )

    val isVoice2 = line.voiceTag in listOf("v2", "voice2")
    val isVoice3 = line.voiceTag in listOf("v3", "voice3", "group")

    val lineColor = when {
        isCurrentLine -> {
            when {
                isVoice2 -> activeColor ?: MaterialTheme.colorScheme.secondary
                isVoice3 -> activeColor ?: MaterialTheme.colorScheme.tertiary
                else -> activeColor ?: MaterialTheme.colorScheme.primary
            }
        }
        else -> {
            when {
                isVoice2 -> activeColor ?: MaterialTheme.colorScheme.secondary
                isVoice3 -> activeColor ?: MaterialTheme.colorScheme.tertiary
                else -> textColor ?: MaterialTheme.colorScheme.onSurface
            }
        }
    }

    val fontWeight = when {
        isCurrentLine -> if (lyricBold) FontWeight.Black else FontWeight.ExtraBold
        distanceFromCurrent <= 1 -> if (lyricBold) FontWeight.ExtraBold else FontWeight.SemiBold
        distanceFromCurrent <= 2 -> if (lyricBold) FontWeight.Bold else FontWeight.Medium
        else -> if (lyricBold) FontWeight.SemiBold else FontWeight.Normal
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
                        onSeek?.invoke(line.timestamp)
                        onTapLyricsView?.invoke()
                    }
                } else {
                    Modifier
                }
            )
            .padding(vertical = 14.dp, horizontal = 20.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(alpha),
        horizontalAlignment = columnAlignment
    ) {
        SpeakerBadgeRow(
            voiceTag = line.voiceTag,
            isBackground = false,
            isCurrentLine = isCurrentLine,
            accentColor = lineColor,
            horizontalAlignment = columnAlignment
        )

        Text(
            text = line.text,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = fontWeight,
                fontSize = MaterialTheme.typography.headlineSmall.fontSize * textSizeMultiplier,
                lineHeight = MaterialTheme.typography.headlineSmall.lineHeight * 1.5f * textSizeMultiplier,
                letterSpacing = if (isCurrentLine) 0.05.sp else 0.sp
            ),
            color = lineColor,
            textAlign = lineTextAlignment,
            modifier = Modifier.fillMaxWidth()
        )

        if (showTranslation && !line.translation.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = line.translation,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = FontStyle.Italic,
                    fontWeight = if (isCurrentLine) FontWeight.Medium else FontWeight.Normal,
                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.4f
                ),
                color = (subtitleColor ?: MaterialTheme.colorScheme.tertiary).copy(alpha = if (isCurrentLine) 0.84f else 0.62f),
                textAlign = lineTextAlignment,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isCurrentLine) 0.9f else 0.7f)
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
                    fontWeight = if (isCurrentLine) FontWeight.Normal else FontWeight.Light,
                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight * 1.3f,
                    letterSpacing = 0.02.sp
                ),
                color = (textColor ?: MaterialTheme.colorScheme.onSurface).copy(
                    alpha = if (isCurrentLine) 0.65f else 0.5f
                ),
                textAlign = lineTextAlignment,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isCurrentLine) 0.9f else 0.7f)
            )
        }
    }
}

private fun isInstrumentalOrNoVocals(lines: List<LyricLine>, rawLyrics: String): Boolean {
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
            val textCanonical = line.text.trim().lowercase().removeSurrounding("[", "]").removeSurrounding("(", ")").trim()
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
