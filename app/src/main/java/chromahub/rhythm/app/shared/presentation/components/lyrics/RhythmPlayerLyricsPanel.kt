/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.LyricsData
import chromahub.rhythm.app.shared.presentation.components.common.M3CircularLoader
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonWeighted
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.LrcUtils
import chromahub.rhythm.app.util.LyricLine
import chromahub.rhythm.app.util.LyricsParser
import chromahub.rhythm.app.util.SemanticLyrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Unified inline lyrics panel shared across player themes.
 *
 * Handles loading, empty-state actions (Retry / Editor / Settings), word-by-word lyrics,
 * synchronized LRC lyrics, and plain-text lyrics with soft top/bottom edge fading.
 */
@Composable
internal fun RhythmPlayerLyricsPanel(
    lyrics: LyricsData?,
    isLoadingLyrics: Boolean,
    onlineOnlyLyrics: Boolean,
    currentTimeMs: Long,
    onLyricsSeek: ((Long) -> Unit)?,
    isPlaying: Boolean = true,
    positionProvider: (() -> Long)? = null,
    syncOffset: Long = 0L,
    textSizeMultiplier: Float,
    onRetryLyrics: () -> Unit,
    onShowLyricsEditor: () -> Unit,
    showTranslation: Boolean,
    showRomanization: Boolean,
    textAlignment: TextAlign,
    modifier: Modifier = Modifier,
    onTapLyricsView: (() -> Unit)? = null,
    onNavigateToLyricsSettings: (() -> Unit)? = null,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    oppositeVoiceColor: Color? = null,
    chorusVoiceColor: Color? = null,
    buttonContainerColor: Color? = null,
    buttonContentColor: Color? = null,
    plainLyricsPadding: PaddingValues = PaddingValues(24.dp)
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val hasLyrics = lyrics?.hasLyrics() == true && lyrics.isErrorMessage().not()

    val verticalFadeModifier = Modifier
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.08f to Color.Black,
                    0.92f to Color.Black,
                    1f to Color.Transparent
                ),
                blendMode = BlendMode.DstIn
            )
        }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoadingLyrics -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp)
                ) {
                    M3CircularLoader(
                        modifier = Modifier.size(48.dp),
                        color = activeColor,
                        trackColor = activeColor.copy(alpha = 0.15f),
                        strokeWidth = 4f
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = context.getString(R.string.player_loading_lyrics),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            !hasLyrics -> {
                val message = if (onlineOnlyLyrics) {
                    stringResource(R.string.lyrics_currently_no_lyrics)
                } else {
                    stringResource(R.string.lyrics_no_lyrics)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = RhythmIcons.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = textColor.copy(alpha = 0.8f)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    RhythmGroupedButton(
                        size = RhythmButtonSize.Small
                    ) {
                        RhythmButtonWeighted(
                            onClick = {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                onRetryLyrics()
                            },
                            weight = 1f,
                            isFirst = true,
                            isLast = false,
                            icon = RhythmIcons.Refresh,
                            text = stringResource(R.string.updates_retry),
                            containerColor = buttonContainerColor,
                            contentColor = buttonContentColor
                        )
                        RhythmButtonWeighted(
                            onClick = {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                onShowLyricsEditor()
                            },
                            weight = 1f,
                            isFirst = false,
                            isLast = onNavigateToLyricsSettings == null,
                            icon = RhythmIcons.Player.Lyrics,
                            text = stringResource(R.string.lyrics_editor_short),
                            containerColor = buttonContainerColor,
                            contentColor = buttonContentColor
                        )
                        if (onNavigateToLyricsSettings != null) {
                            RhythmButtonWeighted(
                                onClick = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                    onNavigateToLyricsSettings()
                                },
                                weight = 1f,
                                isFirst = false,
                                isLast = true,
                                icon = MaterialSymbolIcon("settings", filled = true),
                                text = stringResource(R.string.lyrics_settings_short),
                                containerColor = buttonContainerColor,
                                contentColor = buttonContentColor
                            )
                        }
                    }
                }
            }

            else -> {
                val localAppSettings = remember(context) { AppSettings.getInstance(context) }
                val autoWordSync by localAppSettings.translationAutoWord.collectAsState()
                val wordByWordLyrics = remember(lyrics, autoWordSync) {
                    lyrics.getWordByWordLyricsOrNull() ?: run {
                        if (autoWordSync && lyrics.syncedLyrics != null) {
                            try {
                                val options = LrcUtils.LrcParserOptions(
                                    trim = true,
                                    multiLine = true,
                                    errorText = null,
                                    autoWordSync = true
                                )
                                val parsed = LrcUtils.parseLyrics(
                                    lyrics.syncedLyrics,
                                    null,
                                    options,
                                    LrcUtils.LyricFormat.LRC
                                )
                                if (parsed is SemanticLyrics.SyncedLyrics) {
                                    LrcUtils.convertSemanticLyricsToWordByWord(parsed)
                                } else null
                            } catch (_: Exception) {
                                null
                            }
                        } else null
                    }
                }

                Box(modifier = Modifier.fillMaxSize().then(verticalFadeModifier)) {
                    if (wordByWordLyrics != null) {
                        WordByWordLyricsView(
                            wordByWordLyrics = wordByWordLyrics,
                            currentPlaybackTime = currentTimeMs,
                            isPlaying = isPlaying,
                            positionProvider = positionProvider,
                            modifier = Modifier.fillMaxSize(),
                            onSeek = onLyricsSeek,
                            syncOffset = syncOffset,
                            onTapLyricsView = onTapLyricsView,
                            lyricsSource = lyrics.source,
                            textSizeMultiplier = textSizeMultiplier,
                            textAlignment = textAlignment,
                            showTranslation = showTranslation,
                            showRomanization = showRomanization,
                            textColor = textColor,
                            activeColor = activeColor,
                            subtitleColor = subtitleColor,
                            oppositeVoiceColor = oppositeVoiceColor,
                            chorusVoiceColor = chorusVoiceColor
                        )
                    } else {
                        val lyricsText = remember(lyrics) { lyrics.getBestLyrics() ?: "" }
                        val filteredText = remember(lyricsText, showTranslation, showRomanization) {
                            filterPlainLyricsByPreference(lyricsText, showTranslation, showRomanization)
                        }
                        val likelySynced = remember(lyricsText) {
                            Regex("\\[\\d{1,3}:\\d{2}(?:[.:]\\d{0,3})?]").containsMatchIn(lyricsText)
                        }
                        val parsedLyrics by produceState<List<LyricLine>?>(
                            initialValue = if (likelySynced) null else emptyList(),
                            key1 = lyricsText,
                            key2 = likelySynced
                        ) {
                            value = if (likelySynced) null else emptyList()
                            value = if (!likelySynced) {
                                emptyList()
                            } else {
                                withContext(Dispatchers.Default) {
                                    LyricsParser.parseLyrics(lyricsText)
                                }
                            }
                        }

                        if (parsedLyrics == null) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                M3CircularLoader(
                                    modifier = Modifier.size(28.dp),
                                    color = activeColor,
                                    trackColor = activeColor.copy(alpha = 0.2f),
                                    strokeWidth = 2f
                                )
                            }
                        } else if (parsedLyrics?.isNotEmpty() == true) {
                            SyncedLyricsView(
                                lyrics = lyricsText,
                                currentPlaybackTime = currentTimeMs,
                                isPlaying = isPlaying,
                                positionProvider = positionProvider,
                                modifier = Modifier.fillMaxSize(),
                                parsedLyricsInput = parsedLyrics,
                                onSeek = onLyricsSeek,
                                syncOffset = syncOffset,
                                onTapLyricsView = onTapLyricsView,
                                showTranslation = showTranslation,
                                showRomanization = showRomanization,
                                lyricsSource = lyrics.source,
                                textSizeMultiplier = textSizeMultiplier,
                                textAlignment = textAlignment,
                                textColor = textColor,
                                activeColor = activeColor,
                                subtitleColor = subtitleColor,
                                oppositeVoiceColor = oppositeVoiceColor,
                                chorusVoiceColor = chorusVoiceColor
                            )
                        } else {
                            val tapModifier = if (onTapLyricsView != null) {
                                val interactionSource = remember { MutableInteractionSource() }
                                Modifier.clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = onTapLyricsView
                                )
                            } else {
                                Modifier
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(tapModifier)
                                    .verticalScroll(rememberScrollState())
                                    .padding(plainLyricsPadding),
                                horizontalAlignment = when (textAlignment) {
                                    TextAlign.Start -> Alignment.Start
                                    TextAlign.End -> Alignment.End
                                    else -> Alignment.CenterHorizontally
                                }
                            ) {
                                Text(
                                    text = filteredText,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = MaterialTheme.typography.bodyLarge.fontSize * textSizeMultiplier,
                                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.6f * textSizeMultiplier,
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = textColor,
                                    textAlign = textAlignment,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (!lyrics.source.isNullOrBlank()) {
                                    Spacer(Modifier.height(24.dp))
                                    Text(
                                        text = stringResource(R.string.lyrics_source_attribution, lyrics.source),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Normal,
                                            letterSpacing = 0.5.sp
                                        ),
                                        color = subtitleColor.copy(alpha = 0.6f),
                                        textAlign = textAlignment,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 32.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Filters bracketed translations and romanizations from plain lyrics according to user preferences.
 */
internal fun filterPlainLyricsByPreference(
    rawLyrics: String,
    showTranslation: Boolean,
    showRomanization: Boolean
): String {
    if (rawLyrics.isBlank() || (showTranslation && showRomanization)) return rawLyrics
    val filteredLines = mutableListOf<String>()
    var prevNonLatin = false
    rawLyrics.lineSequence().forEach { line ->
        val t = line.trim()
        if (t.isEmpty()) {
            filteredLines += line
            return@forEach
        }
        val isBracketTrans = t.startsWith("(") && t.endsWith(")") && t.length > 2
        val isBracketRoman = t.startsWith("[") && t.endsWith("]") && t.length > 2
        val hasLetters = t.any { it.isLetter() }
        val isLatin = LyricsParser.isLatinBased(t)
        val inferredRoman = hasLetters && isLatin && prevNonLatin
        if ((!showTranslation && isBracketTrans) || (!showRomanization && (isBracketRoman || inferredRoman))) {
            return@forEach
        }
        filteredLines += line
        if (!isBracketTrans && !isBracketRoman && !inferredRoman) {
            prevNonLatin = LyricsParser.hasNonLatinScript(t)
        }
    }
    return filteredLines.joinToString("\n")
}
