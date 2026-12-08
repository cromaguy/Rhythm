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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

internal fun lyricAlphaForDistance(distance: Int): Float = when (distance) {
    0 -> 1f
    1 -> 0.75f
    2 -> 0.55f
    3 -> 0.40f
    4 -> 0.30f
    else -> 0.20f
}

private const val CHORUS_MARKER = "\u201E"

internal fun sungRects(
    line: SyncLine,
    wordRectsByIndex: List<List<Rect>>,
    activeWordIndex: Int,
    wordFill: Float,
    sweepActiveWord: Boolean,
    highlightPassed: Boolean
): List<Rect> {
    if (line.text.isEmpty()) return emptyList()

    val rects = mutableListOf<Rect>()
    line.words.forEachIndexed { index, word ->
        val isActive = index == activeWordIndex
        val isPassed = index < activeWordIndex
        when {
            isActive && activeWordIndex >= 0 -> {
                val wordRects = wordRectsByIndex.getOrNull(index) ?: return@forEachIndexed
                if (wordRects.isEmpty()) return@forEachIndexed
                if (sweepActiveWord && wordFill < 1f) {
                    rects += wordRects.dropLast(1)
                    val last = wordRects.last()
                    val isRtl = word.isRtl()
                    val width = last.width * wordFill.coerceIn(0f, 1f)
                    rects += if (isRtl) {
                        Rect(last.right - width, last.top, last.right, last.bottom)
                    } else {
                        Rect(last.left, last.top, last.left + width, last.bottom)
                    }
                } else {
                    rects += wordRects
                }
            }
            isPassed && highlightPassed -> rects += wordRectsByIndex.getOrNull(index).orEmpty()
        }
    }
    return rects
}

private fun SyncWord.isRtl(): Boolean {
    if (text.isEmpty()) return false
    val directionality = Character.getDirectionality(text[0]).toInt()
    return directionality == Character.DIRECTIONALITY_RIGHT_TO_LEFT.toInt() ||
        directionality == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC.toInt()
}

private fun wordRects(
    layout: TextLayoutResult,
    word: SyncWord,
    charOffset: Int = 0
): List<Rect> {
    val textLength = layout.layoutInput.text.length
    if (textLength == 0) return emptyList()
    val start = (word.startChar + charOffset).coerceIn(0, textLength - 1)
    val endExclusive = (word.endChar + charOffset).coerceIn(start + 1, textLength)
    val firstLine = layout.getLineForOffset(start)
    val lastLine = layout.getLineForOffset(endExclusive - 1)

    val rects = mutableListOf<Rect>()
    for (lineIndex in firstLine..lastLine) {
        val lineStart = layout.getLineStart(lineIndex)
        val lineEnd = layout.getLineEnd(lineIndex)
        val from = max(start, lineStart)
        val to = min(endExclusive, lineEnd)
        if (to <= from) continue

        val startBox = layout.getBoundingBox(from)
        val endBox = layout.getBoundingBox(to - 1)
        val left = min(startBox.left, endBox.left)
        val right = max(startBox.right, endBox.right)
        val top = layout.getLineTop(lineIndex)
        val bottom = layout.getLineBottom(lineIndex)
        if (right > left) rects += Rect(left, top, right, bottom)
    }
    return rects
}

@Composable
internal fun SyncLyricLineItem(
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
    sweepActiveWord: Boolean = true,
    highlightPassed: Boolean = true,
    multiVoiceLayout: Boolean = false,
    voiceAwareAlignment: Boolean = false,
    oppositeVoiceColor: Color? = null,
    chorusVoiceColor: Color? = null,
    textColor: Color? = null,
    activeColor: Color? = null,
    subtitleColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.06f else 1f,
        animationSpec = if (noAnimation) snap() else spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "lyric_scale"
    )

    val alpha by animateFloatAsState(
        targetValue = lyricAlphaForDistance(distance),
        animationSpec = if (noAnimation) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "lyric_alpha"
    )

    val voice = line.voice
    val highlightInk = when {
        multiVoiceLayout && voice.isOpposite ->
            oppositeVoiceColor ?: MaterialTheme.colorScheme.secondary
        multiVoiceLayout && voice == LyricsVoice.CHORUS ->
            chorusVoiceColor ?: MaterialTheme.colorScheme.tertiary
        else -> activeColor ?: MaterialTheme.colorScheme.primary
    }
    val unlitInk = when {
        isActive && voice == LyricsVoice.SOLO -> highlightInk.copy(alpha = 0.5f)
        voice == LyricsVoice.SOLO -> textColor ?: MaterialTheme.colorScheme.onSurface
        else -> highlightInk.copy(alpha = if (isActive) 0.5f else 0.82f)
    }

    val chorusMarker = multiVoiceLayout && voice == LyricsVoice.CHORUS && line.text.isNotEmpty()
    val displayText = if (chorusMarker) "$CHORUS_MARKER ${line.text}" else line.text
    val charOffset = if (chorusMarker) displayText.length - line.text.length else 0

    val fontWeight = when {
        isActive -> if (lyricBold) FontWeight.Black else FontWeight.ExtraBold
        distance <= 1 -> if (lyricBold) FontWeight.ExtraBold else FontWeight.SemiBold
        distance <= 2 -> if (lyricBold) FontWeight.Bold else FontWeight.Medium
        else -> if (lyricBold) FontWeight.SemiBold else FontWeight.Normal
    }

    val sizeScale = when {
        voice.isBackground -> 0.86f
        voice == LyricsVoice.CHORUS -> 0.95f
        else -> 1f
    }

    val userAnchor = when (textAlignment) {
        TextAlign.Start -> LyricAnchor.START
        TextAlign.End -> LyricAnchor.END
        else -> LyricAnchor.CENTER
    }
    val effectiveAlignment = when (
        resolveLyricAnchor(voice, multiVoiceLayout && voiceAwareAlignment, userAnchor)
    ) {
        LyricAnchor.START -> TextAlign.Start
        LyricAnchor.END -> TextAlign.End
        LyricAnchor.CENTER -> TextAlign.Center
    }
    val columnAlignment = when (effectiveAlignment) {
        TextAlign.Start -> Alignment.Start
        TextAlign.End -> Alignment.End
        else -> Alignment.CenterHorizontally
    }

    val lineStyle = MaterialTheme.typography.headlineSmall.copy(
        fontWeight = fontWeight,
        fontSize = MaterialTheme.typography.headlineSmall.fontSize * textSizeMultiplier * sizeScale,
        lineHeight = MaterialTheme.typography.headlineSmall.lineHeight * 1.45f * textSizeMultiplier * sizeScale,
        letterSpacing = if (isActive) 0.04.sp else 0.sp
    )

    var layout by remember(displayText) { mutableStateOf<TextLayoutResult?>(null) }
    val wordRectsByIndex = remember(layout, line, charOffset) {
        val result = layout ?: return@remember emptyList()
        if (line.text.isEmpty() || result.layoutInput.text.isEmpty()) return@remember emptyList()
        line.words.map { word -> wordRects(result, word, charOffset) }
    }
    val liveClock = if (isActive) clock else null

    val canHandleRowTap = LyricsInteractionPolicy.shouldAttachRowClick(
        hasSeekCallback = onSeek != null,
        tapToSeekEnabled = true,
        hasOverlayTapCallback = onTapLyricsView != null
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (canHandleRowTap) {
                    Modifier.clickable {
                        onSeek?.invoke(line.startMs)
                        onTapLyricsView?.invoke()
                    }
                } else {
                    Modifier
                }
            )
            .padding(
                vertical = if (voice.isBackground) 6.dp else 12.dp,
                horizontal = if (voice.isBackground) 24.dp else 16.dp
            )
            .graphicsLayer {
                transformOrigin = when (effectiveAlignment) {
                    TextAlign.Start -> TransformOrigin(0f, 0.5f)
                    TextAlign.End -> TransformOrigin(1f, 0.5f)
                    else -> TransformOrigin.Center
                }
                scaleX = scale
                scaleY = scale
            }
            .alpha(alpha),
        horizontalAlignment = columnAlignment
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = displayText,
                style = lineStyle,
                color = unlitInk,
                textAlign = effectiveAlignment,
                onTextLayout = { layout = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (liveClock != null) {
                            Modifier.drawWithContent {
                                drawContent()
                                val result = layout ?: return@drawWithContent
                                val now = liveClock.value
                                val activeWordIndex =
                                    LyricsSyncEngine.resolveWordIndex(line.words, now)
                                val wordFill = LyricsSyncEngine.wordFill(
                                    line.words.getOrNull(activeWordIndex),
                                    now
                                )
                                val litRects = sungRects(
                                    line = line,
                                    wordRectsByIndex = wordRectsByIndex,
                                    activeWordIndex = activeWordIndex,
                                    wordFill = wordFill,
                                    sweepActiveWord = sweepActiveWord,
                                    highlightPassed = highlightPassed
                                )
                                if (litRects.isEmpty()) return@drawWithContent
                                val path = Path()
                                litRects.forEach { path.addRect(it) }
                                clipPath(path) {
                                    drawText(result, color = highlightInk)
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
            )
        }

        if (showTranslation && !line.translation.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = line.translation,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontStyle = FontStyle.Italic,
                    fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize * (0.92f * textSizeMultiplier),
                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.3f * textSizeMultiplier
                ),
                color = (subtitleColor ?: MaterialTheme.colorScheme.tertiary).copy(
                    alpha = if (isActive) 0.86f else 0.62f
                ),
                textAlign = effectiveAlignment,
                modifier = Modifier.fillMaxWidth()
            )
        }

        val hasDistinctRomanization = showRomanization &&
            !line.romanization.isNullOrBlank() &&
            (line.translation.isNullOrBlank() ||
                line.romanization.trim().lowercase() != line.translation.trim().lowercase())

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
                    alpha = if (isActive) 0.68f else 0.5f
                ),
                textAlign = effectiveAlignment,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
