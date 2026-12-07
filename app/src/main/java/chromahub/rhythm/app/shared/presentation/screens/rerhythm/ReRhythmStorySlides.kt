/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(
    androidx.compose.animation.ExperimentalSharedTransitionApi::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package chromahub.rhythm.app.shared.presentation.screens.rerhythm

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.repository.PlaybackStatsRepository
import chromahub.rhythm.app.shared.data.repository.ReRhythm
import chromahub.rhythm.app.shared.data.repository.ReRhythmAlbum
import chromahub.rhythm.app.shared.data.repository.ReRhythmMath
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapeTarget
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonType
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonWeighted
import chromahub.rhythm.app.shared.presentation.components.common.RhythmCardGroup
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShape
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShapeFor
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.lyrics.LyricsShareCardRenderer
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun ReRhythmIntroSlide(
    reRhythm: ReRhythm,
    palette: StoryPalette,
    paused: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    reducedMotion: Boolean
) {
    val ink = palette.foreground
    val secondary = palette.secondaryText

    Box(Modifier.fillMaxSize()) {
        StoryPage(
            alignment = Alignment.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StoryReveal(paused, delayMs = 140, popFrom = 0.65f) {
                with(sharedTransitionScope) {
                    Row(
                        modifier = Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "rerhythm_brand"),
                            animatedVisibilityScope = animatedVisibilityScope,
                            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.Center
                            ),
                            boundsTransform = { _, _ ->
                                tween(
                                    durationMillis = if (reducedMotion) 0 else 480,
                                    easing = FastOutSlowInEasing
                                )
                            }
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        RhythmAppMark(size = 58.dp)
                        Text(
                            text = stringResource(R.string.recap_brand_name),
                            style = StoryStyles.headline(30, ink),
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = shortYearText(reRhythm.year),
                            style = StoryStyles.headline(30, secondary),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            StoryReveal(paused, delayMs = 340) {
                Text(
                    text = stringResource(
                        if (reRhythm.isYearComplete) R.string.recap_intro_subtitle_complete
                        else R.string.recap_intro_subtitle
                    ),
                    style = StoryStyles.label(15, secondary, FontWeight.Medium).copy(lineHeight = 21.sp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
internal fun ReRhythmMinutesSlide(reRhythm: ReRhythm, palette: StoryPalette, paused: Boolean) {
    val accent = palette.accent
    val chipInk = palette.foreground
    val muted = palette.secondaryText
    val emptyBar = palette.container
    val footerInk = palette.secondaryText

    val totalMinutes = reRhythmMinutes(reRhythm.totalListenedMs)
    val counter = rememberStoryCountUp(totalMinutes, paused, delayMs = 120)
    val monthly = reRhythm.monthlyDurationsMs.take(12).let {
        if (it.size < 12) it + List(12 - it.size) { 0L } else it
    }
    val peak = monthly.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val peakIndex = monthly.indices.maxByOrNull { monthly[it] } ?: 0

    StoryViewport { metrics ->
        val headerBlock: @Composable (Int) -> Unit = { numberSize ->
            Column {
                Text(
                    text = numberText(counter),
                    style = StoryStyles.number(numberSize, accent)
                )
                Text(
                    text = stringResource(R.string.recap_minutes_unit),
                    style = StoryStyles.title(if (metrics.isCompactHeight) 24 else 30, palette.secondaryText)
                )
                Spacer(Modifier.height(if (metrics.isCompactHeight) 12.dp else 20.dp))
                StoryReveal(paused, delayMs = 440) {
                    Text(
                        text = stringResource(
                            R.string.recap_minutes_days,
                            daysOfMusic(reRhythm.totalListenedMs)
                        ) + "  ·  " + stringResource(
                            R.string.recap_minutes_avg,
                            reRhythmMinutes(reRhythm.averageDailyMs)
                        ),
                        style = StoryStyles.label(13, chipInk, FontWeight.SemiBold)
                    )
                }
            }
        }

        val chartBlock: @Composable (Dp) -> Unit = { chartHeight ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(chartHeight),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    monthly.forEachIndexed { index, value ->
                        val progress = rememberStoryProgress(
                            paused = paused,
                            delayMs = 320 + index * 35,
                            bouncy = true
                        )
                        val fraction = if (value <= 0L) 0f else (value.toFloat() / peak).coerceIn(0.08f, 1f)
                        val barColor = when {
                            index == peakIndex -> accent
                            value <= 0L -> emptyBar
                            else -> muted
                        }
                        val barHeight = (chartHeight * fraction * progress).coerceAtLeast(
                            if (value <= 0L) 4.dp else 0.dp
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(barHeight)
                                .clip(CircleShape)
                                .background(barColor)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Jan", style = StoryStyles.label(12, footerInk))
                    Text(
                        text = stringResource(R.string.recap_minutes_peak, monthShortName(peakIndex)),
                        style = StoryStyles.label(12, accent, FontWeight.SemiBold)
                    )
                    Text("Dec", style = StoryStyles.label(12, footerInk))
                }
            }
        }

        if (metrics.useTwoColumn) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalGutter)
                    .padding(top = metrics.chromeTopPadding + 12.dp, bottom = metrics.bottomPadding),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 980.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(0.9f)) {
                        headerBlock(if (metrics.isCompactHeight) 64 else 84)
                    }
                    Box(modifier = Modifier.weight(1.1f)) {
                        chartBlock(if (metrics.isCompactHeight) 132.dp else 176.dp)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 580.dp)
                    .fillMaxSize()
                    .padding(horizontal = metrics.horizontalGutter)
                    .padding(top = metrics.chromeTopPadding + 24.dp, bottom = metrics.bottomPadding)
            ) {
                headerBlock(86)
                Spacer(Modifier.weight(1f))
                chartBlock(144.dp)
            }
        }
    }
}

@Composable
internal fun ReRhythmTopSongSlide(reRhythm: ReRhythm, palette: StoryPalette, paused: Boolean) {
    val ink = palette.foreground
    val secondaryInk = palette.secondaryText
    val secondaryText = palette.secondaryText
    val coverShape = rememberExpressiveShapeFor(
        ExpressiveShapeTarget.SONG_ART,
        RoundedCornerShape(28.dp)
    )
    val song = reRhythm.topSongs.firstOrNull()

    StoryAdaptivePage(maxTwoColumnWidth = 860.dp) { metrics, twoColumns ->
        val artSize = when {
            twoColumns && metrics.isCompactHeight -> 184.dp
            twoColumns -> 240.dp
            metrics.isWideWidth -> 256.dp
            else -> 224.dp
        }
        val centered = !twoColumns

        val artBlock: @Composable () -> Unit = {
            StoryReveal(paused, delayMs = 150, popFrom = 0.55f) {
                if (song != null) {
                    StoryArtwork(
                        uri = song.albumArtUri,
                        shape = coverShape,
                        modifier = Modifier.size(artSize),
                        fallbackColor = ink,
                        contentDescription = song.title
                    )
                } else {
                    Box(
                        Modifier.size(artSize).background(palette.container, coverShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.recap_empty),
                            style = StoryStyles.label(14, palette.onContainer),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            }
        }

        val infoBlock: @Composable (Alignment.Horizontal) -> Unit = { horizontalAlign ->
            Column(horizontalAlignment = horizontalAlign) {
                StoryReveal(paused, delayMs = 320) {
                    Text(
                        text = song?.title ?: stringResource(R.string.recap_empty),
                        style = StoryStyles.headline(
                            if (metrics.isCompactHeight) 28 else 32,
                            palette.foreground,
                            centered = centered
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(8.dp))

                StoryReveal(paused, delayMs = 360) {
                    Text(
                        text = song?.artist.orEmpty(),
                        style = StoryStyles.label(16, secondaryText, FontWeight.Medium),
                        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(if (metrics.isCompactHeight) 14.dp else 20.dp))

                StoryReveal(paused, delayMs = 480) {
                    val playCount = song?.playCount ?: 0
                    Text(
                        text = pluralStringResource(R.plurals.recap_plays, playCount, playCount) + "  ·  " +
                            stringResource(
                                R.string.recap_story_minutes_short,
                                shortDuration(song?.totalDurationMs ?: 0L)
                            ),
                        style = StoryStyles.label(14, secondaryInk, FontWeight.SemiBold)
                    )
                }
            }
        }

        if (twoColumns) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(36.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                artBlock()
                Box(modifier = Modifier.weight(1f)) {
                    infoBlock(Alignment.Start)
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                artBlock()
                Spacer(Modifier.height(28.dp))
                infoBlock(Alignment.CenterHorizontally)
            }
        }
    }
}

@Composable
internal fun ReRhythmTopSongsSlide(reRhythm: ReRhythm, palette: StoryPalette, paused: Boolean) {
    val primaryText = palette.foreground
    val secondaryText = palette.secondaryText
    val songs = reRhythm.topSongs.take(5)

    StoryAdaptivePage(extraTopPadding = 24.dp, maxTwoColumnWidth = 960.dp) { metrics, twoColumns ->
        if (songs.isEmpty()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                StoryReveal(paused, delayMs = 60) {
                    Text(
                        text = stringResource(R.string.recap_top_songs_headline),
                        style = StoryStyles.headline(34, primaryText)
                    )
                }
                Spacer(Modifier.height(28.dp))
                StoryEmpty(stringResource(R.string.recap_empty), secondaryText)
            }
        } else if (twoColumns) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(0.95f)) {
                    StoryReveal(paused, delayMs = 60) {
                        Text(
                            text = stringResource(R.string.recap_top_songs_headline),
                            style = StoryStyles.headline(if (metrics.isCompactHeight) 28 else 34, primaryText)
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    StoryReveal(paused, delayMs = 200) {
                        TopSongHeroCard(songs.first(), palette)
                    }
                }
                Column(
                    modifier = Modifier.weight(1.05f),
                    verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 10.dp else 14.dp)
                ) {
                    songs.drop(1).forEachIndexed { index, song ->
                        StoryReveal(paused, delayMs = 290 + index * 90) {
                            TopSongRankRow(
                                rank = index + 2,
                                song = song,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                accent = primaryText
                            )
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                StoryReveal(paused, delayMs = 60) {
                    Text(
                        text = stringResource(R.string.recap_top_songs_headline),
                        style = StoryStyles.headline(34, primaryText)
                    )
                }
                Spacer(Modifier.height(28.dp))
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    songs.forEachIndexed { index, song ->
                        StoryReveal(paused, delayMs = 200 + index * 90) {
                            if (index == 0) {
                                TopSongHeroCard(song, palette)
                            } else {
                                TopSongRankRow(
                                    rank = index + 1,
                                    song = song,
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    accent = primaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopSongHeroCard(
    song: PlaybackStatsRepository.SongPlaybackSummary,
    palette: StoryPalette
) {
    val ink = palette.onContainer
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.container,
        contentColor = ink
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "1",
                style = StoryStyles.number(24, ink),
                modifier = Modifier.width(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            StoryArtwork(
                uri = song.albumArtUri,
                shape = rememberExpressiveShapeFor(
                    ExpressiveShapeTarget.SONG_ART,
                    RoundedCornerShape(14.dp)
                ),
                modifier = Modifier.size(52.dp),
                fallbackColor = ink
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = StoryStyles.label(16, ink, FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = song.artist,
                    style = StoryStyles.label(13, ink, FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.recap_play_short, song.playCount),
                style = StoryStyles.label(14, ink, FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun TopSongRankRow(
    rank: Int,
    song: PlaybackStatsRepository.SongPlaybackSummary,
    primaryText: Color,
    secondaryText: Color,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = rank.toString(),
            style = StoryStyles.number(22, accent),
            modifier = Modifier.width(28.dp)
        )
        Spacer(Modifier.width(12.dp))
        StoryArtwork(
            uri = song.albumArtUri,
            shape = rememberExpressiveShapeFor(
                ExpressiveShapeTarget.SONG_ART,
                RoundedCornerShape(12.dp)
            ),
            modifier = Modifier.size(48.dp),
            fallbackColor = primaryText
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = StoryStyles.label(16, primaryText, FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = song.artist,
                style = StoryStyles.label(13, secondaryText),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.recap_play_short, song.playCount),
            style = StoryStyles.label(14, accent, FontWeight.SemiBold)
        )
    }
}

@Composable
internal fun ReRhythmTopArtistsSlide(
    reRhythm: ReRhythm,
    artistArtworkUri: String?,
    palette: StoryPalette,
    paused: Boolean
) {
    val ink = palette.foreground
    val rankCircle = palette.container
    val secondaryText = palette.secondaryText
    val heroShape = rememberExpressiveShapeFor(
        ExpressiveShapeTarget.ARTIST_ART,
        MaterialShapes.Cookie9Sided.toShape()
    )
    val hero = reRhythm.topArtists.firstOrNull()

    StoryAdaptivePage(maxTwoColumnWidth = 960.dp) { metrics, twoColumns ->
        val heroBlock: @Composable () -> Unit = {
            if (hero != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StoryReveal(paused, delayMs = 140, popFrom = 0.6f) {
                        StoryArtwork(
                            uri = artistArtworkUri,
                            shape = heroShape,
                            modifier = Modifier.size(if (metrics.isCompactHeight) 112.dp else 132.dp),
                            fallbackColor = ink,
                            icon = MaterialSymbolIcon("artist")
                        )
                    }
                    Spacer(Modifier.width(20.dp))
                    Column(Modifier.weight(1f)) {
                        StoryReveal(paused, delayMs = 220) {
                            Text(
                                text = hero.name,
                                style = StoryStyles.headline(if (metrics.isCompactHeight) 26 else 30, ink),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        StoryReveal(paused, delayMs = 280) {
                            Text(
                                text = pluralStringResource(R.plurals.recap_artist_stats, hero.playCount, hero.playCount),
                                style = StoryStyles.label(15, secondaryText, FontWeight.Medium)
                            )
                        }
                    }
                }
            }
        }

        val listBlock: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 12.dp else 16.dp)) {
                reRhythm.topArtists.drop(1).take(4).forEachIndexed { index, artist ->
                    StoryReveal(paused, delayMs = 320 + index * 80) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(rankCircle, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (index + 2).toString(),
                                    style = StoryStyles.label(14, palette.onContainer, FontWeight.Bold)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(rankCircle),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = artist.name.trim().take(1).uppercase(Locale.getDefault()),
                                    style = StoryStyles.label(16, palette.onContainer, FontWeight.Black)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = artist.name,
                                style = StoryStyles.label(16, ink, FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = pluralStringResource(R.plurals.recap_plays, artist.playCount, artist.playCount),
                                style = StoryStyles.label(14, secondaryText, FontWeight.Medium)
                            )
                        }
                    }
                }
            }
        }

        when {
            hero == null -> StoryEmpty(stringResource(R.string.recap_empty), secondaryText)
            twoColumns -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(0.9f)) { heroBlock() }
                    Box(modifier = Modifier.weight(1.1f)) { listBlock() }
                }
            }
            else -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    heroBlock()
                    Spacer(Modifier.height(36.dp))
                    listBlock()
                }
            }
        }
    }
}

@Composable
internal fun ReRhythmTopAlbumsSlide(reRhythm: ReRhythm, palette: StoryPalette, paused: Boolean) {
    val headline = palette.foreground
    val albums = reRhythm.topAlbums
    val hero = albums.firstOrNull()
    val rankShape = MaterialShapes.Cookie9Sided.toShape()

    StoryAdaptivePage(extraTopPadding = 24.dp, maxTwoColumnWidth = 920.dp) { metrics, twoColumns ->
        val heroCap = when {
            twoColumns && metrics.isCompactHeight -> minOf(metrics.height * 0.56f, 212.dp)
            twoColumns -> 276.dp
            metrics.isWideWidth -> 312.dp
            else -> 340.dp
        }
        val thumbSize = if (metrics.isWideWidth && !metrics.isCompactHeight) 82.dp else 72.dp

        val headlineView: @Composable () -> Unit = {
            StoryReveal(paused, delayMs = 60) {
                Text(
                    text = stringResource(R.string.recap_albums_headline),
                    style = StoryStyles.headline(if (metrics.isCompactHeight) 28 else 34, headline)
                )
            }
        }

        val thumbnailsRow: @Composable () -> Unit = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                albums.drop(1).take(3).forEachIndexed { index, album ->
                    StoryReveal(paused, delayMs = 360 + index * 90, popFrom = 0.6f) {
                        AlbumThumbnail(album, palette, thumbSize)
                    }
                }
            }
        }

        when {
            hero == null -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    headlineView()
                    Spacer(Modifier.height(24.dp))
                    StoryEmpty(stringResource(R.string.recap_empty), headline)
                }
            }
            twoColumns -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(0.95f)) {
                        headlineView()
                        if (albums.size > 1) {
                            Spacer(Modifier.height(20.dp))
                            thumbnailsRow()
                        }
                    }
                    Box(
                        modifier = Modifier.weight(1.05f),
                        contentAlignment = Alignment.Center
                    ) {
                        StoryReveal(paused, delayMs = 200, popFrom = 0.88f) {
                            AlbumHero(
                                album = hero,
                                rankShape = rankShape,
                                palette = palette,
                                modifier = Modifier.size(heroCap)
                            )
                        }
                    }
                }
            }
            else -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) { headlineView() }
                    Spacer(Modifier.height(24.dp))
                    StoryReveal(paused, delayMs = 200, popFrom = 0.88f) {
                        AlbumHero(
                            album = hero,
                            rankShape = rankShape,
                            palette = palette,
                            modifier = Modifier
                                .widthIn(max = heroCap)
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Box(modifier = Modifier.fillMaxWidth()) { thumbnailsRow() }
                }
            }
        }
    }
}

@Composable
private fun AlbumHero(
    album: ReRhythmAlbum,
    rankShape: Shape,
    palette: StoryPalette,
    modifier: Modifier = Modifier
) {
    val albumShape = rememberExpressiveShapeFor(
        ExpressiveShapeTarget.ALBUM_ART,
        RoundedCornerShape(28.dp)
    )
    Box(
        modifier = modifier
            .clip(albumShape)
            .background(palette.container)
    ) {
        StoryArtwork(
            uri = album.artworkUri,
            shape = albumShape,
            modifier = Modifier.matchParentSize(),
            fallbackColor = palette.container,
            icon = MaterialSymbolIcon("album")
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(64.dp)
                .background(palette.container)
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(palette.accent, rankShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "1",
                    style = StoryStyles.label(15, palette.onAccent, FontWeight.Black)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = album.name,
                style = StoryStyles.label(16, palette.onContainer, FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AlbumThumbnail(
    album: ReRhythmAlbum,
    palette: StoryPalette,
    size: Dp = 72.dp
) {
    StoryArtwork(
        uri = album.artworkUri,
        shape = rememberExpressiveShapeFor(
            ExpressiveShapeTarget.ALBUM_ART,
            RoundedCornerShape(18.dp)
        ),
        modifier = Modifier.size(size),
        fallbackColor = palette.container,
        icon = MaterialSymbolIcon("album")
    )
}

@Composable
internal fun ReRhythmGenresSlide(reRhythm: ReRhythm, palette: StoryPalette, paused: Boolean) {
    val ink = palette.container
    val onInk = palette.onContainer
    val headlineInk = palette.foreground
    val secondaryBar = palette.accent
    val onSecondary = palette.onAccent
    val bars = reRhythm.genreShares.take(4)
    val genre = topGenreName(reRhythm) ?: stringResource(R.string.recap_genres_fallback)

    StoryAdaptivePage(extraTopPadding = 24.dp, maxTwoColumnWidth = 940.dp) { metrics, twoColumns ->
        val barHeight = if (metrics.isCompactHeight) 46.dp else 58.dp
        val headlineView: @Composable () -> Unit = {
            StoryReveal(paused, delayMs = 60) {
                Text(
                    text = stringResource(R.string.recap_story_genres_prefix) + "\n" + genre,
                    style = StoryStyles.headline(if (metrics.isCompactHeight) 28 else 34, headlineInk)
                )
            }
        }
        val barsView: @Composable () -> Unit = {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val available = (maxWidth - 52.dp).coerceAtLeast(120.dp)
                Column(verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 10.dp else 12.dp)) {
                    bars.forEachIndexed { index, share ->
                        val progress = rememberStoryProgress(
                            paused = paused,
                            delayMs = 200 + index * 110,
                            durationMs = 500
                        )
                        if (index == 0) {
                            Surface(
                                modifier = Modifier.fillMaxWidth().height(barHeight),
                                shape = CircleShape,
                                color = ink,
                                contentColor = onInk
                            ) {
                                Box(
                                    Modifier.fillMaxSize().padding(start = 22.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = share.name,
                                        style = StoryStyles.label(17, onInk, FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            val target = (available * share.share.coerceIn(0f, 1f))
                                .coerceAtLeast(available * 0.34f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(target * progress)
                                        .height(barHeight)
                                        .clip(CircleShape)
                                        .background(secondaryBar)
                                ) {
                                    Box(
                                        Modifier.fillMaxSize().padding(start = 20.dp, end = 12.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = share.name,
                                            style = StoryStyles.label(16, onSecondary, FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false
                                        )
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = "${(share.share * 100).roundToInt()}%",
                                    style = StoryStyles.label(14, headlineInk, FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (twoColumns) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(0.85f)) { headlineView() }
                Box(modifier = Modifier.weight(1.15f)) { barsView() }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                headlineView()
                Spacer(Modifier.height(28.dp))
                barsView()
            }
        }
    }
}

@Composable
internal fun ReRhythmClockSlide(reRhythm: ReRhythm, palette: StoryPalette, paused: Boolean) {
    val accent = palette.accent
    val ring = palette.secondaryText
    val disk = palette.container
    val headlineInk = palette.foreground
    val captionInk = palette.secondaryText

    val hourly = reRhythm.hourlyDurationsMs.take(24).let {
        if (it.size < 24) it + List(24 - it.size) { 0L } else it
    }
    val peak = peakHourOf(hourly)
    val rayProgress = rememberStoryProgress(paused, delayMs = 280, durationMs = 650, bouncy = true)

    val day = reRhythm.favoriteDayOfWeek?.getDisplayName(JavaTextStyle.FULL, Locale.getDefault())

    StoryAdaptivePage(maxTwoColumnWidth = 900.dp) { metrics, twoColumns ->
        val dialSize = when {
            metrics.isCompactHeight -> 208.dp
            metrics.isWideWidth -> 276.dp
            else -> 264.dp
        }
        val dialScale = dialSize / 264.dp
        val centered = !twoColumns

        val headlineView: @Composable () -> Unit = {
            StoryReveal(paused, delayMs = 100) {
                Text(
                    text = stringResource(R.string.recap_story_clock_headline, reRhythm.personality.title),
                    style = StoryStyles.headline(
                        if (metrics.isCompactHeight) 28 else 32,
                        headlineInk,
                        centered = centered
                    )
                )
            }
        }

        val clockDial: @Composable () -> Unit = {
            Box(Modifier.size(dialSize), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val inner = (58.dp * dialScale).toPx()
                    val maxLength = (66.dp * dialScale).toPx()
                    val loudest = hourly.maxOrNull()?.coerceAtLeast(1L) ?: 1L

                    hourly.forEachIndexed { hour, value ->
                        val isPeak = hour == peak
                        val length = if (value <= 0L) {
                            1.5.dp.toPx()
                        } else {
                            (maxLength * (value.toFloat() / loudest)).coerceAtLeast((10.dp * dialScale).toPx()) *
                                if (isPeak) 1f else rayProgress
                        }
                        rotate(degrees = -90f + hour * 15f, pivot = center) {
                            drawLine(
                                color = if (isPeak) accent else ring,
                                start = Offset(center.x, center.y - inner),
                                end = Offset(center.x, center.y - inner - length),
                                strokeWidth = (if (isPeak) 8.dp else 6.5.dp).toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.size(96.dp * dialScale),
                    shape = CircleShape,
                    color = disk
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = hourLabel(peak),
                            style = StoryStyles.label(
                                if (metrics.isCompactHeight) 18 else 22,
                                palette.onContainer,
                                FontWeight.Black
                            )
                        )
                        Text(
                            text = stringResource(R.string.recap_clock_peak),
                            style = StoryStyles.label(
                                if (metrics.isCompactHeight) 11 else 12,
                                palette.onContainer,
                                FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }

        val footerView: @Composable () -> Unit = {
            StoryReveal(paused, delayMs = 520) {
                Text(
                    text = if (day != null) {
                        stringResource(R.string.recap_clock_footer, day)
                    } else {
                        stringResource(R.string.recap_clock_footer_fallback)
                    },
                    style = StoryStyles.label(15, captionInk, FontWeight.Medium).copy(
                        lineHeight = 21.sp,
                        textAlign = if (centered) TextAlign.Center else TextAlign.Start
                    )
                )
            }
        }

        if (twoColumns) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(0.95f)) {
                    headlineView()
                    Spacer(Modifier.height(18.dp))
                    footerView()
                }
                Box(
                    modifier = Modifier.weight(1.05f),
                    contentAlignment = Alignment.Center
                ) {
                    clockDial()
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                headlineView()
                Spacer(Modifier.height(36.dp))
                clockDial()
                Spacer(Modifier.height(36.dp))
                footerView()
            }
        }
    }
}

@Composable
internal fun ReRhythmHabitsSlide(reRhythm: ReRhythm, palette: StoryPalette, paused: Boolean) {
    val highlight = palette.accent
    val onHighlight = palette.onAccent
    val tile = palette.container
    val onTile = palette.onContainer
    val headlineInk = palette.foreground

    StoryAdaptivePage(extraTopPadding = 24.dp, maxTwoColumnWidth = 960.dp) { metrics, twoColumns ->
        val tileHeight = if (metrics.isCompactHeight) 112.dp else 148.dp
        val statSize = if (metrics.isCompactHeight) 36 else 48
        val smallStatSize = if (metrics.isCompactHeight) 32 else 42

        val headlineView: @Composable () -> Unit = {
            StoryReveal(paused, delayMs = 60) {
                Text(
                    text = stringResource(R.string.recap_habits_headline),
                    style = StoryStyles.headline(if (metrics.isCompactHeight) 28 else 34, headlineInk)
                )
            }
        }

        val summaryPill: @Composable () -> Unit = {
            StoryReveal(paused, delayMs = 580, popFrom = 0.55f) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = tile,
                    contentColor = onTile
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = numberText(reRhythm.uniqueSongs.toLong()),
                            style = StoryStyles.number(34, onTile)
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = stringResource(
                                R.string.recap_story_habit_library,
                                reRhythm.uniqueArtists
                            ),
                            style = StoryStyles.label(
                                14,
                                onTile,
                                FontWeight.Medium
                            ).copy(lineHeight = 19.sp)
                        )
                    }
                }
            }
        }

        val gridBlock: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(tileHeight),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StoryReveal(paused, delayMs = 180, popFrom = 0.55f, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        HabitTile(
                            value = numberText(reRhythm.activeDays.toLong()),
                            label = stringResource(R.string.recap_story_habit_active, reRhythm.daysInRange),
                            container = highlight,
                            content = onHighlight,
                            labelColor = palette.onAccent,
                            valueSize = statSize,
                            shape = connectedTileShape(0, 0, 2, outer = 24.dp, inner = 8.dp),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    StoryReveal(paused, delayMs = 280, popFrom = 0.55f, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        HabitTile(
                            value = numberText(reRhythm.longestStreakDays.toLong()),
                            label = stringResource(R.string.recap_story_habit_streak),
                            container = tile,
                            content = onTile,
                            labelColor = palette.onContainerMuted,
                            valueSize = statSize,
                            shape = connectedTileShape(0, 1, 2, outer = 24.dp, inner = 8.dp),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().height(tileHeight),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StoryReveal(paused, delayMs = 380, popFrom = 0.55f, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        HabitTile(
                            value = shortDuration(reRhythm.longestSessionMs),
                            label = stringResource(R.string.recap_habits_longest_label),
                            container = tile,
                            content = onTile,
                            labelColor = palette.onContainerMuted,
                            valueSize = smallStatSize,
                            shape = connectedTileShape(1, 0, 2, outer = 24.dp, inner = 8.dp),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    StoryReveal(paused, delayMs = 480, popFrom = 0.55f, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        HabitTile(
                            value = numberText(reRhythm.sessionCount.toLong()),
                            label = stringResource(R.string.recap_story_habit_sessions),
                            container = tile,
                            content = onTile,
                            labelColor = palette.onContainerMuted,
                            valueSize = smallStatSize,
                            shape = connectedTileShape(1, 1, 2, outer = 24.dp, inner = 8.dp),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        if (twoColumns) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(0.85f)) {
                    headlineView()
                    Spacer(Modifier.height(20.dp))
                    summaryPill()
                }
                Box(modifier = Modifier.weight(1.15f)) {
                    gridBlock()
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                headlineView()
                Spacer(Modifier.height(24.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    gridBlock()
                    summaryPill()
                }
            }
        }
    }
}

@Composable
private fun HabitTile(
    value: String,
    label: String,
    container: Color,
    content: Color,
    labelColor: Color,
    valueSize: Int,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    RhythmCardGroup(modifier = modifier, shape = shape, containerColor = container) {
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = value, style = StoryStyles.number(valueSize, content))
            Text(
                text = label,
                style = StoryStyles.label(14, labelColor, FontWeight.Medium).copy(lineHeight = 18.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class PersonalityTrait(
    val icon: MaterialSymbolIcon,
    val label: String
)

@Composable
internal fun ReRhythmPersonalitySlide(reRhythm: ReRhythm, palette: StoryPalette, paused: Boolean) {
    val accent = palette.container
    val chipInk = palette.foreground
    val body = palette.secondaryText
    val heroShape = MaterialShapes.Cookie9Sided.toShape()
    val focusYear = reRhythm.topReleaseYear
    val displayYear = focusYear ?: reRhythm.year
    val decade = reRhythm.topDecade?.decade ?: focusYear?.let { (it / 10) * 10 }

    val headline = if (focusYear != null) {
        stringResource(R.string.recap_age_headline, ReRhythmMath.listeningAge(reRhythm.year, focusYear))
    } else {
        stringResource(R.string.recap_age_timeless_headline)
    }

    val subtitle = if (focusYear != null) {
        val gap = (reRhythm.year - focusYear).coerceAtLeast(0)
        val descRes = when {
            gap <= 2 -> R.string.recap_age_desc_fresh
            gap <= 9 -> R.string.recap_age_desc_recent
            gap <= 19 -> R.string.recap_age_desc_throwback
            gap <= 34 -> R.string.recap_age_desc_vintage
            else -> R.string.recap_age_desc_classic
        }
        stringResource(descRes, focusYear.toString())
    } else {
        stringResource(R.string.recap_age_timeless_desc)
    }

    val traits = buildList {
        if (decade != null) {
            add(
                PersonalityTrait(
                    MaterialSymbolIcon("history", filled = true),
                    stringResource(R.string.recap_story_trait_decade, decade)
                )
            )
        }
        topGenreName(reRhythm)?.let {
            add(PersonalityTrait(MaterialSymbolIcon("graphic_eq", filled = true), it))
        }
        if (reRhythm.longestStreakDays > 0) {
            add(
                PersonalityTrait(
                    MaterialSymbolIcon("local_fire_department", filled = true),
                    stringResource(R.string.recap_story_trait_streak, reRhythm.longestStreakDays)
                )
            )
        }
    }

    StoryAdaptivePage(maxTwoColumnWidth = 880.dp) { metrics, twoColumns ->
        val badgeSize = if (metrics.isCompactHeight) 168.dp else 196.dp
        val centered = !twoColumns

        val yearBadge: @Composable () -> Unit = {
            StoryReveal(paused, delayMs = 140, popFrom = 0.5f) {
                Box(
                    modifier = Modifier.size(badgeSize).background(accent, heroShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayYear.toString(),
                        style = StoryStyles.number(if (metrics.isCompactHeight) 46 else 54, palette.onContainer)
                    )
                }
            }
        }

        val detailsBlock: @Composable (Alignment.Horizontal) -> Unit = { horizontalAlign ->
            Column(horizontalAlignment = horizontalAlign) {
                StoryReveal(paused, delayMs = 320) {
                    Text(
                        text = headline,
                        style = StoryStyles.headline(
                            if (metrics.isCompactHeight) 28 else 34,
                            palette.foreground,
                            centered = centered
                        )
                    )
                }

                Spacer(Modifier.height(if (metrics.isCompactHeight) 10.dp else 14.dp))

                StoryReveal(paused, delayMs = 440) {
                    Text(
                        text = subtitle,
                        style = StoryStyles.label(15, body, FontWeight.Medium).copy(
                            lineHeight = 22.sp,
                            textAlign = if (centered) TextAlign.Center else TextAlign.Start
                        ),
                        modifier = if (centered) Modifier.padding(horizontal = 12.dp) else Modifier
                    )
                }

                if (traits.isNotEmpty()) {
                    Spacer(Modifier.height(if (metrics.isCompactHeight) 16.dp else 24.dp))

                    StoryReveal(paused, delayMs = 560) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(
                                14.dp,
                                if (centered) Alignment.CenterHorizontally else Alignment.Start
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            traits.forEach { trait ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = trait.icon,
                                        contentDescription = null,
                                        tint = chipInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = trait.label,
                                        style = StoryStyles.chip(14, chipInk)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (twoColumns) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                yearBadge()
                Box(modifier = Modifier.weight(1f)) {
                    detailsBlock(Alignment.Start)
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                yearBadge()
                Spacer(Modifier.height(32.dp))
                detailsBlock(Alignment.CenterHorizontally)
            }
        }
    }
}

@Composable
internal fun ReRhythmSummarySlide(
    reRhythm: ReRhythm,
    palette: StoryPalette,
    paused: Boolean,
    onReplay: () -> Unit,
    onShare: () -> Unit
) {
    val primary = palette.foreground
    val onPrimary = palette.background
    val tonal = lerp(palette.foreground, palette.background, 0.78f)
    val onTonal = palette.foreground
    val summaryPalette = ShareCardPalette(
        background = palette.background,
        ink = palette.foreground,
        muted = palette.secondaryText,
        accent = palette.accent,
        shapeTint = lerp(palette.foreground, palette.background, 0.9f),
        hero = palette.container,
        onHero = palette.onContainer,
        panel = lerp(palette.foreground, palette.background, 0.80f),
        panelInk = palette.foreground,
        panelMuted = palette.secondaryText
    )

    StoryViewport { metrics ->
        val actionHeight = if (metrics.isCompactHeight) 48.dp else 56.dp
        val actionPadding = if (metrics.isCompactHeight) 14.dp else 24.dp
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalGutter)
                    .padding(
                        top = metrics.chromeTopPadding + if (metrics.isCompactHeight) 4.dp else 12.dp,
                        bottom = 12.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = if (metrics.useTwoColumn) 940.dp else 560.dp)
                        .fillMaxWidth()
                ) {
                    SummaryBody(
                        reRhythm = reRhythm,
                        paused = paused,
                        useTwoColumns = metrics.useTwoColumn,
                        palette = summaryPalette
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = metrics.horizontalGutter, vertical = actionPadding),
                contentAlignment = Alignment.Center
            ) {
                RhythmGroupedButton(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth(),
                    size = RhythmButtonSize.Large
                ) {
                    RhythmButtonWeighted(
                        onClick = onReplay,
                        weight = 0.42f,
                        type = RhythmButtonType.Tonal,
                        size = RhythmButtonSize.Large,
                        text = stringResource(R.string.recap_summary_replay),
                        icon = MaterialSymbolIcon("replay"),
                        isFirst = true,
                        isLast = false,
                        height = actionHeight,
                        containerColor = tonal,
                        contentColor = onTonal
                    )
                    RhythmButtonWeighted(
                        onClick = onShare,
                        weight = 0.58f,
                        type = RhythmButtonType.Filled,
                        size = RhythmButtonSize.Large,
                        text = stringResource(R.string.recap_summary_share),
                        icon = MaterialSymbolIcon("share"),
                        isFirst = false,
                        isLast = true,
                        height = actionHeight,
                        containerColor = primary,
                        contentColor = onPrimary
                    )
                }
            }
        }
    }
}

/**
 * Summary content shared by the final story slide and the exportable share card.
 * [animated] is off for export so capture never catches a half-played entrance.
 */
@Composable
internal fun SummaryBody(
    reRhythm: ReRhythm,
    modifier: Modifier = Modifier,
    paused: Boolean = false,
    animated: Boolean = true,
    forExport: Boolean = false,
    useTwoColumns: Boolean = false,
    innerShapeId: String = "COOKIE_9",
    palette: ShareCardPalette = rememberSummaryPalette()
) {
    val ink = palette.ink
    val label = palette.muted
    val card = palette.panel
    val topSong = reRhythm.topSongs.firstOrNull()

    val heroMinutesRow: @Composable () -> Unit = {
        SummaryReveal(animated, paused, 120, popFrom = 0.65f) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StoryArtwork(
                    uri = topSong?.albumArtUri,
                    shape = rememberExpressiveShapeFor(
                        ExpressiveShapeTarget.SONG_ART,
                        RoundedCornerShape(20.dp)
                    ),
                    modifier = Modifier.size(92.dp),
                    fallbackColor = palette.hero,
                    iconTint = palette.onHero
                )
                Spacer(Modifier.width(20.dp))
                Column {
                    Text(
                        text = compactNumberText(reRhythmMinutes(reRhythm.totalListenedMs)),
                        style = StoryStyles.number(48, ink)
                    )
                    Text(
                        text = stringResource(R.string.recap_summary_minutes),
                        style = StoryStyles.label(16, label, FontWeight.Medium)
                    )
                }
            }
        }
    }

    val ranksSection: @Composable () -> Unit = {
        SummaryReveal(animated, paused, 280) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                SummaryRankColumn(
                    title = stringResource(R.string.recap_summary_top_artists),
                    items = reRhythm.topArtists.take(5).map { it.name },
                    labelColor = label,
                    ink = ink,
                    modifier = Modifier.weight(1f)
                )
                SummaryRankColumn(
                    title = stringResource(R.string.recap_summary_top_songs),
                    items = reRhythm.topSongs.take(5).map { it.title },
                    labelColor = label,
                    ink = ink,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    val statTilesRow: @Composable () -> Unit = {
        SummaryReveal(animated, paused, 420) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SummaryStatCard(
                    label = stringResource(R.string.recap_summary_genre),
                    value = topGenreName(reRhythm) ?: stringResource(R.string.recap_genres_fallback),
                    container = card,
                    labelColor = palette.panelMuted,
                    valueColor = palette.panelInk,
                    shape = connectedTileShape(0, 0, 1, outer = 20.dp, inner = 6.dp),
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                SummaryStatCard(
                    label = stringResource(R.string.recap_summary_personality),
                    value = listeningAgeSummary(reRhythm),
                    container = card,
                    labelColor = palette.panelMuted,
                    valueColor = palette.panelInk,
                    shape = connectedTileShape(0, 1, 1, outer = 20.dp, inner = 6.dp),
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }
    }

    Box(modifier) {
        if (forExport) {
            ShareCardShapes(palette, innerShapeId)
        }

        if (!forExport && useTwoColumns) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(0.92f)) {
                    heroMinutesRow()
                    Spacer(Modifier.height(20.dp))
                    statTilesRow()
                }
                Box(modifier = Modifier.weight(1.08f)) {
                    ranksSection()
                }
            }
        } else {
            Column(Modifier.fillMaxWidth()) {
                heroMinutesRow()
                Spacer(Modifier.height(24.dp))
                ranksSection()
                Spacer(Modifier.height(20.dp))
                statTilesRow()

                if (forExport) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(0.6f),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RhythmAppMark(size = 20.dp)
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = stringResource(R.string.recap_brand_short, shortYearNumber(reRhythm.year)),
                            style = StoryStyles.label(10, ink, FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.ShareCardShapes(
    palette: ShareCardPalette,
    innerShapeId: String
) {
    val primaryShape = rememberExpressiveShape(innerShapeId)
    val secondaryShape = rememberExpressiveShape(LyricsShareCardRenderer.secondaryInnerShapeId(innerShapeId))
    Box(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 74.dp, y = (-66).dp)
            .size(210.dp)
            .background(palette.shapeTint, primaryShape)
    )
    Box(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .offset(x = (-58).dp, y = 64.dp)
            .size(170.dp)
            .background(palette.shapeTint, secondaryShape)
    )
}

@Composable
private fun SummaryRankColumn(
    title: String,
    items: List<String>,
    labelColor: Color,
    ink: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(text = title, style = StoryStyles.label(13, labelColor, FontWeight.SemiBold))
        Spacer(Modifier.height(10.dp))
        if (items.isEmpty()) {
            Text(text = "—", style = StoryStyles.label(14, labelColor))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEachIndexed { index, item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = (index + 1).toString(),
                            style = StoryStyles.label(15, ink, FontWeight.Black),
                            modifier = Modifier.width(16.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = item,
                            style = StoryStyles.label(14, ink, FontWeight.SemiBold),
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
private fun SummaryStatCard(
    label: String,
    value: String,
    container: Color,
    labelColor: Color,
    valueColor: Color,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    RhythmCardGroup(
        modifier = modifier,
        shape = shape,
        containerColor = container
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(text = label, style = StoryStyles.label(12, labelColor))
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = StoryStyles.label(17, valueColor, FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SummaryReveal(
    animated: Boolean,
    paused: Boolean,
    delayMs: Int,
    popFrom: Float = 1f,
    content: @Composable () -> Unit
) {
    if (animated) {
        StoryReveal(paused = paused, delayMs = delayMs, popFrom = popFrom) { content() }
    } else {
        content()
    }
}

private fun connectedTileShape(
    row: Int,
    col: Int,
    totalRows: Int,
    outer: Dp,
    inner: Dp
): RoundedCornerShape {
    val firstRow = row == 0
    val lastRow = row == totalRows - 1
    return if (col == 0) {
        RoundedCornerShape(
            topStart = if (firstRow) outer else inner,
            topEnd = inner,
            bottomStart = if (lastRow) outer else inner,
            bottomEnd = inner
        )
    } else {
        RoundedCornerShape(
            topStart = inner,
            topEnd = if (firstRow) outer else inner,
            bottomStart = inner,
            bottomEnd = if (lastRow) outer else inner
        )
    }
}

@Composable
private fun StoryEmpty(text: String, color: Color) {
    Text(
        text = text,
        style = StoryStyles.label(15, color, FontWeight.Medium),
        modifier = Modifier.padding(vertical = 24.dp)
    )
}
