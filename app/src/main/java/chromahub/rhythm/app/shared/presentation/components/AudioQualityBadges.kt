/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components

import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.Icon

import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import android.net.Uri
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.data.model.PlaybackQualityInfo
import chromahub.rhythm.app.features.streaming.domain.model.StreamingSong
import chromahub.rhythm.app.util.AudioQualityDetector
import chromahub.rhythm.app.util.AudioFormatDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import chromahub.rhythm.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource

import androidx.compose.ui.unit.Dp
import androidx.core.net.toUri

/**
 * Quality level for badge styling
 */
private enum class QualityLevel {
    EXCELLENT,  // Studio Master, Dolby Atmos/TrueHD, DTS-HD MA
    GOOD,       // Hi-Res Lossless, CD Quality Lossless
    STANDARD    // Dolby Digital, DTS, High-quality lossy
}

/**
 * Composable that displays audio quality badges (Lossless, Dolby, Hi-Res, etc.)
 * Updated to use the enhanced AudioQualityDetector for more accurate quality categorization
 * 
 * QUALITY BADGE LOGIC:
 * - Badges are based on codec, sample rate, bit depth, and bitrate analysis
 * - Lossless formats (ALAC, FLAC, WAV) preserve original audio bit-perfectly
 * - Lossy formats (MP3, AAC, OGG) are NEVER shown as lossless regardless of bitrate
 * - Standard Lossless (CD Quality): 16-bit/44.1kHz - shows "LOSSLESS" badge
 * - High-Resolution Lossless: 24-bit/96kHz+ - shows "HI-RES LOSSLESS" badge
 * - Bit depth is calculated from bitrate or explicitly provided by the codec
 */
@Composable
fun AudioQualityIcon(
    song: StreamingSong,
    modifier: Modifier = Modifier,
    iconSize: Dp = 32.dp,
    padding: Dp = 8.dp
) {
    val context = LocalContext.current
    var audioQuality by remember(song.id) { mutableStateOf<AudioQualityDetector.AudioQuality?>(null) }

    LaunchedEffect(song.id) {
        val playbackUri = song.getPlaybackUri()
        if (playbackUri.isEmpty()) return@LaunchedEffect

        withContext(Dispatchers.IO) {
            try {
                val uri = (playbackUri).toUri()
                val tempSong = Song(
                    id = song.id,
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    albumId = song.albumId.orEmpty(),
                    duration = song.duration,
                    uri = uri,
                    artworkUri = song.artworkUri?.takeIf { it.isNotBlank() }?.let(Uri::parse),
                    albumArtist = song.albumArtist,
                    trackNumber = song.trackNumber ?: 0,
                    year = song.year ?: 0,
                    genre = song.genre,
                    bitrate = song.bitrate,
                    sampleRate = song.sampleRate,
                    channels = song.channels,
                    codec = song.codec
                )
                val formatInfo = AudioFormatDetector.detectFormat(context, uri, tempSong)

                val bitrateKbps = if (formatInfo.bitrateKbps > 0) formatInfo.bitrateKbps else 0
                val sampleRateHz = if (formatInfo.sampleRateHz > 0) formatInfo.sampleRateHz else 0
                val channelCount = if (formatInfo.channelCount > 0) formatInfo.channelCount else 2

                audioQuality = AudioQualityDetector.detectQuality(
                    codec = formatInfo.codec,
                    sampleRateHz = sampleRateHz,
                    bitrateKbps = bitrateKbps,
                    bitDepth = formatInfo.bitDepth,
                    channelCount = channelCount
                )
            } catch (e: Exception) {
                Log.e("AudioQualityIcon", "Failed to detect audio quality for streaming song", e)
            }
        }
    }

    audioQuality?.let { quality ->
        val shouldShowIcon = quality.isLossless || quality.isDolby || quality.isDTS || quality.isHiRes ||
                           quality.qualityType != AudioQualityDetector.QualityType.LOSSY_COMPRESSED

        if (shouldShowIcon) {
            val iconRes = when (quality.qualityType) {
                AudioQualityDetector.QualityType.DSD_HIGH_RES -> R.drawable.ic_high_res
                AudioQualityDetector.QualityType.HI_RES_STUDIO_MASTER -> R.drawable.ic_high_res
                AudioQualityDetector.QualityType.HI_RES_LOSSLESS -> R.drawable.ic_high_res
                AudioQualityDetector.QualityType.DOLBY_ATMOS -> R.drawable.ic_dolby
                AudioQualityDetector.QualityType.DOLBY_LOSSLESS -> R.drawable.ic_dolby
                AudioQualityDetector.QualityType.DOLBY_LOSSY_SURROUND -> R.drawable.ic_dolby
                AudioQualityDetector.QualityType.DTS_SURROUND -> R.drawable.ic_dts
                AudioQualityDetector.QualityType.MPEG_H_3D -> R.drawable.ic_surround_sound
                AudioQualityDetector.QualityType.LOSSLESS_SURROUND -> R.drawable.ic_surround_sound
                AudioQualityDetector.QualityType.CD_QUALITY_LOSSLESS -> R.drawable.ic_hd
                AudioQualityDetector.QualityType.LOSSY_COMPRESSED -> if (quality.qualityDescription.contains("320")) R.drawable.ic_hq else R.drawable.ic_sq
                else -> null
            }

            iconRes?.let { res ->
                Icon(
                    painter = painterResource(id = res),
                    contentDescription = quality.qualityLabel,
                    modifier = modifier
                        .padding(padding)
                        .size(iconSize),
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun AudioQualityIcon(
    song: Song,
    modifier: Modifier = Modifier,
    playbackQuality: PlaybackQualityInfo? = null,
    onClick: (() -> Unit)? = null,
    iconSize: Dp = 32.dp,
    padding: Dp = 8.dp,
    tint: Color? = null,
    // When > 0, the icon fades in once quality is detected, stays visible for this long, then fades out.
    // Default 0 keeps the icon visible persistently (existing behavior for other screens).
    autoHideAfterMs: Long = 0L,
    revealTrigger: Int = 0
) {
    val context = LocalContext.current
    var audioQuality by remember(song.id) { mutableStateOf<AudioQualityDetector.AudioQuality?>(null) }

    LaunchedEffect(song.id, playbackQuality) {
        if (playbackQuality != null) {
            audioQuality = AudioQualityDetector.AudioQuality(
                qualityType = playbackQuality.qualityType,
                qualityLabel = playbackQuality.qualityLabel,
                qualityDescription = playbackQuality.qualityDescription,
                isLossless = playbackQuality.isLossless,
                isHiRes = playbackQuality.isHiRes,
                isDolby = playbackQuality.isDolby,
                isDTS = playbackQuality.isDTS,
                bitDepthEstimate = playbackQuality.decodedBitDepth,
                category = playbackQuality.qualityCategory.ifBlank {
                    if (playbackQuality.qualityType == AudioQualityDetector.QualityType.LOSSY_COMPRESSED) "Lossy" else "Lossless"
                }
            )
            return@LaunchedEffect
        }

        withContext(Dispatchers.IO) {
            try {
                val formatInfo = AudioFormatDetector.detectFormat(context, song.uri, song)
                val songBitrate = song.bitrate ?: 0
                val songSampleRate = song.sampleRate ?: 0
                val songChannels = song.channels ?: 0

                val bitrateKbps = if (songBitrate > 0) songBitrate / 1000 else if (formatInfo.bitrateKbps > 0) formatInfo.bitrateKbps else 0
                val sampleRateHz = if (songSampleRate > 0) songSampleRate else if (formatInfo.sampleRateHz > 0) formatInfo.sampleRateHz else 0
                val channelCount = if (songChannels > 0) songChannels else if (formatInfo.channelCount > 0) formatInfo.channelCount else 2

                audioQuality = AudioQualityDetector.detectQuality(
                    codec = formatInfo.codec,
                    sampleRateHz = sampleRateHz,
                    bitrateKbps = bitrateKbps,
                    bitDepth = formatInfo.bitDepth,
                    channelCount = channelCount
                )
            } catch (e: Exception) {
                Log.e("AudioQualityIcon", "Failed to detect audio quality", e)
            }
        }
    }

    val autoHideVisible = rememberAutoHideQualityVisible(
        songId = song.id,
        hasQuality = audioQuality != null,
        autoHideAfterMs = autoHideAfterMs,
        revealTrigger = revealTrigger
    )

    audioQuality?.let { quality ->
        val shouldShowIcon = quality.isLossless || quality.isDolby || quality.isDTS || quality.isHiRes ||
                           quality.qualityType != AudioQualityDetector.QualityType.UNKNOWN

        if (shouldShowIcon) {
            val iconRes = playbackQuality?.iconResId?.takeIf { it != 0 } ?: when (quality.qualityType) {
                AudioQualityDetector.QualityType.DSD_HIGH_RES -> R.drawable.ic_high_res
                AudioQualityDetector.QualityType.HI_RES_STUDIO_MASTER -> R.drawable.ic_high_res
                AudioQualityDetector.QualityType.HI_RES_LOSSLESS -> R.drawable.ic_high_res
                AudioQualityDetector.QualityType.DOLBY_ATMOS -> R.drawable.ic_dolby
                AudioQualityDetector.QualityType.DOLBY_LOSSLESS -> R.drawable.ic_dolby
                AudioQualityDetector.QualityType.DOLBY_LOSSY_SURROUND -> R.drawable.ic_dolby
                AudioQualityDetector.QualityType.DTS_SURROUND -> R.drawable.ic_dts
                AudioQualityDetector.QualityType.MPEG_H_3D -> R.drawable.ic_surround_sound
                AudioQualityDetector.QualityType.LOSSLESS_SURROUND -> R.drawable.ic_surround_sound
                AudioQualityDetector.QualityType.CD_QUALITY_LOSSLESS -> R.drawable.ic_hd
                AudioQualityDetector.QualityType.LOSSY_COMPRESSED -> if (quality.qualityDescription.contains("320")) R.drawable.ic_hq else R.drawable.ic_sq
                else -> null
            }

            iconRes?.let { res ->
                val qualityIcon = @Composable {
                    Icon(
                        painter = painterResource(id = res),
                        contentDescription = quality.qualityLabel,
                        modifier = Modifier
                            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                            .padding(padding)
                            .size(iconSize),
                        tint = tint ?: MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
                if (autoHideAfterMs > 0L) {
                    AnimatedVisibility(
                        visible = autoHideVisible,
                        enter = fadeIn(animationSpec = tween(400)),
                        exit = fadeOut(animationSpec = tween(600)),
                        modifier = modifier
                    ) {
                        qualityIcon()
                    }
                } else {
                    Box(modifier = modifier) { qualityIcon() }
                }
            }
        }
    }
}

@Composable
fun AudioQualityInline(
    song: Song,
    modifier: Modifier = Modifier,
    iconSize: Dp = 16.dp,
    tint: Color? = null,
    textColor: Color? = null,
    topSpacing: Dp = 0.dp
) {
    val context = LocalContext.current
    var audioQuality by remember(song.id) { mutableStateOf<AudioQualityDetector.AudioQuality?>(null) }

    LaunchedEffect(song.id) {
        withContext(Dispatchers.IO) {
            try {
                val formatInfo = AudioFormatDetector.detectFormat(context, song.uri, song)
                val songBitrate = song.bitrate ?: 0
                val songSampleRate = song.sampleRate ?: 0
                val songChannels = song.channels ?: 0

                audioQuality = AudioQualityDetector.detectQuality(
                    codec = formatInfo.codec,
                    sampleRateHz = if (songSampleRate > 0) songSampleRate else formatInfo.sampleRateHz,
                    bitrateKbps = if (songBitrate > 0) songBitrate / 1000 else formatInfo.bitrateKbps,
                    bitDepth = formatInfo.bitDepth,
                    channelCount = if (songChannels > 0) songChannels else formatInfo.channelCount
                )
            } catch (e: Exception) {
                Log.e("AudioQualityInline", "Failed to detect audio quality", e)
            }
        }
    }

    audioQuality?.let { quality ->
        if (quality.qualityType != AudioQualityDetector.QualityType.UNKNOWN) {
            val iconRes = qualityBadgeIconRes(quality)
            val label = qualityBadgeText(quality)
            if (iconRes != null && label.isNotBlank()) {
                Column(modifier = modifier) {
                    if (topSpacing > 0.dp) {
                        Spacer(modifier = Modifier.height(topSpacing))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = label,
                            modifier = Modifier.size(iconSize),
                            tint = tint ?: MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberAutoHideQualityVisible(
    songId: String,
    hasQuality: Boolean,
    autoHideAfterMs: Long,
    revealTrigger: Int
): Boolean {
    if (autoHideAfterMs <= 0L) return true
    var visible by remember(songId) { mutableStateOf(false) }
    LaunchedEffect(songId, hasQuality, autoHideAfterMs, revealTrigger) {
        if (hasQuality) {
            visible = true
            delay(autoHideAfterMs)
            visible = false
        }
    }
    return visible
}

@Composable
internal fun qualityBadgeText(quality: AudioQualityDetector.AudioQuality): String {
    return when (quality.qualityType) {
        AudioQualityDetector.QualityType.DSD_HIGH_RES -> quality.qualityLabel
        AudioQualityDetector.QualityType.HI_RES_STUDIO_MASTER -> stringResource(R.string.audioquality_studio_master)
        AudioQualityDetector.QualityType.DOLBY_ATMOS -> "DOLBY ATMOS"
        AudioQualityDetector.QualityType.DOLBY_LOSSLESS -> "DOLBY TRUEHD"
        AudioQualityDetector.QualityType.DOLBY_LOSSY_SURROUND -> when {
            quality.qualityLabel.contains("Plus", ignoreCase = true) -> "DOLBY DIGITAL+"
            quality.qualityLabel.contains("AC-4", ignoreCase = true) -> "DOLBY AC-4"
            else -> "DOLBY D"
        }
        AudioQualityDetector.QualityType.MPEG_H_3D -> "MPEG-H 3D"
        AudioQualityDetector.QualityType.DTS_SURROUND -> when {
            quality.qualityLabel.contains("X", ignoreCase = true) -> "DTS:X"
            quality.isLossless -> "DTS-HD MA"
            else -> "DTS"
        }
        AudioQualityDetector.QualityType.LOSSLESS_SURROUND -> quality.qualityLabel.uppercase()
        AudioQualityDetector.QualityType.HI_RES_LOSSLESS -> stringResource(R.string.audioquality_hi_res_lossless)
        AudioQualityDetector.QualityType.CD_QUALITY_LOSSLESS -> stringResource(R.string.audioquality_lossless)
        AudioQualityDetector.QualityType.LOSSY_COMPRESSED ->
            if (quality.qualityDescription.contains("320")) "320 KBPS"
            else quality.qualityLabel.ifBlank { "SQ" }
        AudioQualityDetector.QualityType.UNKNOWN -> ""
    }
}

internal fun qualityBadgeIconRes(quality: AudioQualityDetector.AudioQuality): Int? {
    return when (quality.qualityType) {
        AudioQualityDetector.QualityType.DSD_HIGH_RES,
        AudioQualityDetector.QualityType.HI_RES_STUDIO_MASTER,
        AudioQualityDetector.QualityType.HI_RES_LOSSLESS -> R.drawable.ic_high_res
        AudioQualityDetector.QualityType.DOLBY_ATMOS,
        AudioQualityDetector.QualityType.DOLBY_LOSSLESS,
        AudioQualityDetector.QualityType.DOLBY_LOSSY_SURROUND -> R.drawable.ic_dolby
        AudioQualityDetector.QualityType.DTS_SURROUND -> R.drawable.ic_dts
        AudioQualityDetector.QualityType.MPEG_H_3D,
        AudioQualityDetector.QualityType.LOSSLESS_SURROUND -> R.drawable.ic_surround_sound
        AudioQualityDetector.QualityType.CD_QUALITY_LOSSLESS -> R.drawable.ic_hd
        AudioQualityDetector.QualityType.LOSSY_COMPRESSED ->
            if (quality.qualityDescription.contains("320")) R.drawable.ic_hq else R.drawable.ic_sq
        AudioQualityDetector.QualityType.UNKNOWN -> null
    }
}

private fun qualityBadgeLevel(quality: AudioQualityDetector.AudioQuality): QualityLevel {
    return when (quality.qualityType) {
        AudioQualityDetector.QualityType.DSD_HIGH_RES,
        AudioQualityDetector.QualityType.HI_RES_STUDIO_MASTER,
        AudioQualityDetector.QualityType.DOLBY_ATMOS,
        AudioQualityDetector.QualityType.DOLBY_LOSSLESS,
        AudioQualityDetector.QualityType.MPEG_H_3D,
        AudioQualityDetector.QualityType.LOSSLESS_SURROUND -> QualityLevel.EXCELLENT
        AudioQualityDetector.QualityType.DTS_SURROUND ->
            if (quality.isLossless) QualityLevel.EXCELLENT else QualityLevel.STANDARD
        AudioQualityDetector.QualityType.DOLBY_LOSSY_SURROUND,
        AudioQualityDetector.QualityType.LOSSY_COMPRESSED,
        AudioQualityDetector.QualityType.UNKNOWN -> QualityLevel.STANDARD
        AudioQualityDetector.QualityType.HI_RES_LOSSLESS,
        AudioQualityDetector.QualityType.CD_QUALITY_LOSSLESS -> QualityLevel.GOOD
    }
}

@Composable
fun AudioQualityBadges(
    song: Song,
    modifier: Modifier = Modifier,
    playbackQuality: PlaybackQualityInfo? = null,
    onClick: (() -> Unit)? = null,
    autoHideAfterMs: Long = 0L,
    revealTrigger: Int = 0,
    topSpacing: Dp = 0.dp
) {
    val context = LocalContext.current

    // Get enhanced audio quality information
    var audioQuality by remember(song.id) { mutableStateOf<AudioQualityDetector.AudioQuality?>(null) }

    LaunchedEffect(song.id, playbackQuality) {
        if (playbackQuality != null) {
            audioQuality = AudioQualityDetector.AudioQuality(
                qualityType = playbackQuality.qualityType,
                qualityLabel = playbackQuality.qualityLabel,
                qualityDescription = playbackQuality.qualityDescription,
                isLossless = playbackQuality.isLossless,
                isHiRes = playbackQuality.isHiRes,
                isDolby = playbackQuality.isDolby,
                isDTS = playbackQuality.isDTS,
                bitDepthEstimate = playbackQuality.decodedBitDepth,
                category = playbackQuality.qualityCategory.ifBlank {
                    if (playbackQuality.qualityType == AudioQualityDetector.QualityType.LOSSY_COMPRESSED) "Lossy" else "Lossless"
                }
            )
            return@LaunchedEffect
        }

        withContext(Dispatchers.IO) {
            try {
                val formatInfo = AudioFormatDetector.detectFormat(context, song.uri, song)
                val songBitrate = song.bitrate ?: 0
                val songSampleRate = song.sampleRate ?: 0
                val songChannels = song.channels ?: 0

                val bitrateKbps = if (songBitrate > 0) {
                    songBitrate / 1000
                } else if (formatInfo.bitrateKbps > 0) {
                    formatInfo.bitrateKbps
                } else {
                    0
                }
                
                val sampleRateHz = if (songSampleRate > 0) {
                    songSampleRate
                } else if (formatInfo.sampleRateHz > 0) {
                    formatInfo.sampleRateHz
                } else {
                    0
                }
                
                val channelCount = if (songChannels > 0) {
                    songChannels
                } else if (formatInfo.channelCount > 0) {
                    formatInfo.channelCount
                } else {
                    2
                }
                
                audioQuality = AudioQualityDetector.detectQuality(
                    codec = formatInfo.codec,
                    sampleRateHz = sampleRateHz,
                    bitrateKbps = bitrateKbps,
                    bitDepth = formatInfo.bitDepth,
                    channelCount = channelCount
                )
            } catch (e: Exception) {
                Log.e("AudioQualityBadges", "Failed to detect audio quality", e)
            }
        }
    }

    val autoHideVisible = rememberAutoHideQualityVisible(
        songId = song.id,
        hasQuality = audioQuality != null,
        autoHideAfterMs = autoHideAfterMs,
        revealTrigger = revealTrigger
    )

    audioQuality?.let { quality ->
        // Only show badges for meaningful quality indicators
        val shouldShowBadges = quality.isLossless || quality.isDolby || quality.isDTS || quality.isHiRes ||
                              quality.qualityType != AudioQualityDetector.QualityType.UNKNOWN

        if (shouldShowBadges) {
            AnimatedVisibility(
                visible = autoHideAfterMs <= 0L || autoHideVisible,
                enter = fadeIn(animationSpec = tween(400)) + expandVertically(animationSpec = tween(320)),
                exit = fadeOut(animationSpec = tween(500)) + shrinkVertically(animationSpec = tween(320)),
                modifier = modifier
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (topSpacing > 0.dp) {
                        Spacer(modifier = Modifier.height(topSpacing))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                val badgeIconRes = qualityBadgeIconRes(quality)
                if (badgeIconRes != null) {
                    QualityBadge(
                        text = qualityBadgeText(quality),
                        icon = badgeIconRes,
                        qualityLevel = qualityBadgeLevel(quality),
                        onClick = onClick
                    )
                }
                }
                }
            }
        }
    }
}

/**
 * Material 3 Expressive Badge with flat container colors and no visual chrome
 */
@Composable
private fun QualityBadge(
    text: String,
    icon: Any,
    qualityLevel: QualityLevel,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visible = true
    }
    val (containerColor, contentColor) = when (qualityLevel) {
        QualityLevel.EXCELLENT -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        QualityLevel.GOOD -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        QualityLevel.STANDARD -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    val badgeShape = RoundedCornerShape(10.dp)
    
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(220)) + scaleIn(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            initialScale = 0.94f
        ),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .clip(badgeShape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            shape = badgeShape,
            color = containerColor,
            contentColor = contentColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (icon) {
                    is MaterialSymbolIcon -> {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = contentColor
                        )
                    }
                    is Int -> {
                        Icon(
                            painter = painterResource(id = icon),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = contentColor
                        )
                    }
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    ),
                    color = contentColor
                )
            }
        }
    }
}

/**
 * Legacy badge composable for backwards compatibility
 */
@Composable
private fun LegacyQualityBadge(
    text: String,
    icon: chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon,
    qualityLevel: QualityLevel,
    modifier: Modifier = Modifier
) {
    val (containerColor, contentColor) = when (qualityLevel) {
        QualityLevel.EXCELLENT -> 
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        QualityLevel.GOOD -> 
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        QualityLevel.STANDARD -> 
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
    
    AssistChip(
        onClick = { },
        label = {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = containerColor,
            labelColor = contentColor,
            leadingIconContentColor = contentColor
        ),
        border = null,
        modifier = modifier.height(28.dp)
    )
}
