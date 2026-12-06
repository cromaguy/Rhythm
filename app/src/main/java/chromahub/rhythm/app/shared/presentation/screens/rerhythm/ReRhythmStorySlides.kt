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
import chromahub.rhythm.app.shared.data.repository.ReRhythmPersonality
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

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = StoryGutter)
                .padding(top = StoryChromeHeight + 24.dp, bottom = 44.dp)
        ) {
            Text(
                text = numberText(counter),
                style = StoryStyles.number(86, accent)
            )
            Text(
                text = stringResource(R.string.recap_minutes_unit),
                style = StoryStyles.title(30, palette.secondaryText)
            )

            Spacer(Modifier.height(20.dp))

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

            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth().height(144.dp),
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
                    val barHeight = (144.dp * fraction * progress).coerceAtLeast(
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

    Box(Modifier.fillMaxSize()) {
        StoryPage(
            alignment = Alignment.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StoryReveal(paused, delayMs = 150, popFrom = 0.55f) {
                if (song != null) {
                    StoryArtwork(
                        uri = song.albumArtUri,
                        shape = coverShape,
                        modifier = Modifier.size(224.dp),
                        fallbackColor = ink,
                        contentDescription = song.title
                    )
                } else {
                    Box(
                        Modifier.size(224.dp).background(palette.container, coverShape),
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

            Spacer(Modifier.height(28.dp))

            StoryReveal(paused, delayMs = 320) {
                Text(
                    text = song?.title ?: stringResource(R.string.recap_empty),
                    style = StoryStyles.headline(32, palette.foreground, centered = true),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(8.dp))

            StoryReveal(paused, delayMs = 360) {
                Text(
                    text = song?.artist.orEmpty(),
                    style = StoryStyles.label(16, secondaryText, FontWeight.Medium),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(20.dp))

            StoryReveal(paused, delayMs = 480) {
                Text(
                    text = stringResource(R.string.recap_plays, song?.playCount ?: 0) + "  ·  " +
                        stringResource(
                            R.string.recap_story_minutes_short,
                            shortDuration(song?.totalDurationMs ?: 0L)
                        ),
                    style = StoryStyles.label(14, secondaryInk, FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
internal fun ReRhythmTopSongsSlide(reRhythm: ReRhythm, palette: StoryPalette, paused: Boolean) {
    val primaryText = palette.foreground
    val secondaryText = palette.secondaryText
    val songs = reRhythm.topSongs.take(5)

    Box(Modifier.fillMaxSize()) {
        StoryPage(extraTopPadding = 24.dp) {
            StoryReveal(paused, delayMs = 60) {
                Text(
                    text = stringResource(R.string.recap_top_songs_headline),
                    style = StoryStyles.headline(34, primaryText)
                )
            }

            Spacer(Modifier.height(28.dp))

            if (songs.isEmpty()) {
                StoryEmpty(stringResource(R.string.recap_empty), secondaryText)
            } else {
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

    Box(Modifier.fillMaxSize()) {
        StoryPage(alignment = Alignment.CenterStart) {
            if (hero == null) {
                StoryEmpty(stringResource(R.string.recap_empty), secondaryText)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StoryReveal(paused, delayMs = 140, popFrom = 0.6f) {
                        StoryArtwork(
                            uri = artistArtworkUri,
                            shape = heroShape,
                            modifier = Modifier.size(132.dp),
                            fallbackColor = ink,
                            icon = MaterialSymbolIcon("artist")
                        )
                    }
                    Spacer(Modifier.width(20.dp))
                    Column(Modifier.weight(1f)) {
                        StoryReveal(paused, delayMs = 220) {
                            Text(
                                text = hero.name,
                                style = StoryStyles.headline(30, ink),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        StoryReveal(paused, delayMs = 280) {
                            Text(
                                text = stringResource(R.string.recap_artist_stats, hero.playCount),
                                style = StoryStyles.label(15, secondaryText, FontWeight.Medium)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(36.dp))

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                                text = stringResource(R.string.recap_plays, artist.playCount),
                                style = StoryStyles.label(14, secondaryText, FontWeight.Medium)
                            )
                        }
                    }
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

    Box(Modifier.fillMaxSize()) {
        StoryPage(extraTopPadding = 24.dp) {
            StoryReveal(paused, delayMs = 60) {
                Text(
                    text = stringResource(R.string.recap_albums_headline),
                    style = StoryStyles.headline(34, headline)
                )
            }

            Spacer(Modifier.height(24.dp))

            if (hero == null) {
                StoryEmpty(stringResource(R.string.recap_empty), headline)
            } else {
                StoryReveal(paused, delayMs = 200, popFrom = 0.88f) {
                    AlbumHero(album = hero, rankShape = rankShape, palette = palette)
                }

                Spacer(Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    albums.drop(1).take(3).forEachIndexed { index, album ->
                        StoryReveal(paused, delayMs = 360 + index * 90, popFrom = 0.6f) {
                            AlbumThumbnail(album, palette)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumHero(album: ReRhythmAlbum, rankShape: Shape, palette: StoryPalette) {
    val albumShape = rememberExpressiveShapeFor(
        ExpressiveShapeTarget.ALBUM_ART,
        RoundedCornerShape(28.dp)
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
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
private fun AlbumThumbnail(album: ReRhythmAlbum, palette: StoryPalette) {
    StoryArtwork(
        uri = album.artworkUri,
        shape = rememberExpressiveShapeFor(
            ExpressiveShapeTarget.ALBUM_ART,
            RoundedCornerShape(18.dp)
        ),
        modifier = Modifier.size(72.dp),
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

    Box(Modifier.fillMaxSize()) {
        StoryPage(extraTopPadding = 24.dp) {
            StoryReveal(paused, delayMs = 60) {
                Text(
                    text = stringResource(R.string.recap_story_genres_prefix) + "\n" + genre,
                    style = StoryStyles.headline(34, headlineInk)
                )
            }

            Spacer(Modifier.height(28.dp))

            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val available = maxWidth - 52.dp
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    bars.forEachIndexed { index, share ->
                        val progress = rememberStoryProgress(
                            paused = paused,
                            delayMs = 200 + index * 110,
                            durationMs = 500
                        )
                        if (index == 0) {
                            Surface(
                                modifier = Modifier.fillMaxWidth().height(58.dp),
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
                                        .height(58.dp)
                                        .clip(CircleShape)
                                        .background(secondaryBar)
                                ) {
                                    Box(
                                        Modifier.fillMaxSize().padding(start = 20.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = share.name,
                                            style = StoryStyles.label(16, onSecondary, FontWeight.SemiBold),
                                            maxLines = 1,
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

    Box(Modifier.fillMaxSize()) {
        StoryPage(
            alignment = Alignment.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StoryReveal(paused, delayMs = 100) {
                Text(
                    text = stringResource(R.string.recap_story_clock_headline, reRhythm.personality.title),
                    style = StoryStyles.headline(32, headlineInk, centered = true)
                )
            }

            Spacer(Modifier.height(36.dp))

            Box(Modifier.size(264.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val inner = 58.dp.toPx()
                    val maxLength = 66.dp.toPx()
                    val loudest = hourly.maxOrNull()?.coerceAtLeast(1L) ?: 1L

                    hourly.forEachIndexed { hour, value ->
                        val isPeak = hour == peak
                        val length = if (value <= 0L) {
                            1.5.dp.toPx()
                        } else {
                            (maxLength * (value.toFloat() / loudest)).coerceAtLeast(10.dp.toPx()) *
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
                    modifier = Modifier.size(96.dp),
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
                            style = StoryStyles.label(22, palette.onContainer, FontWeight.Black)
                        )
                        Text(
                            text = stringResource(R.string.recap_clock_peak),
                            style = StoryStyles.label(
                                12,
                                palette.onContainer,
                                FontWeight.Medium
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(36.dp))

            StoryReveal(paused, delayMs = 520) {
                Text(
                    text = if (day != null) {
                        stringResource(R.string.recap_clock_footer, day)
                    } else {
                        stringResource(R.string.recap_clock_footer_fallback)
                    },
                    style = StoryStyles.label(15, captionInk, FontWeight.Medium).copy(
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center
                    )
                )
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

    Box(Modifier.fillMaxSize()) {
        StoryPage(extraTopPadding = 24.dp) {
            StoryReveal(paused, delayMs = 60) {
                Text(
                    text = stringResource(R.string.recap_habits_headline),
                    style = StoryStyles.headline(34, headlineInk)
                )
            }

            Spacer(Modifier.height(24.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(148.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StoryReveal(paused, delayMs = 180, popFrom = 0.55f, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        HabitTile(
                            value = numberText(reRhythm.activeDays.toLong()),
                            label = stringResource(R.string.recap_story_habit_active, reRhythm.daysInRange),
                            container = highlight,
                            content = onHighlight,
                            labelColor = palette.onAccent,
                            valueSize = 48,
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
                            valueSize = 48,
                            shape = connectedTileShape(0, 1, 2, outer = 24.dp, inner = 8.dp),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().height(148.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StoryReveal(paused, delayMs = 380, popFrom = 0.55f, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        HabitTile(
                            value = shortDuration(reRhythm.longestSessionMs),
                            label = stringResource(R.string.recap_habits_longest_label),
                            container = tile,
                            content = onTile,
                            labelColor = palette.onContainerMuted,
                            valueSize = 42,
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
                            valueSize = 42,
                            shape = connectedTileShape(1, 1, 2, outer = 24.dp, inner = 8.dp),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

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
                                ).copy(
                                    lineHeight = 19.sp
                                )
                            )
                        }
                    }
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
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = value, style = StoryStyles.number(valueSize, content))
            Text(
                text = label,
                style = StoryStyles.label(14, labelColor, FontWeight.Medium).copy(lineHeight = 18.sp)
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

    val traits = buildList {
        add(PersonalityTrait(reRhythm.personality.icon(), stringResource(reRhythm.personality.traitRes())))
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

    Box(Modifier.fillMaxSize()) {
        StoryPage(
            alignment = Alignment.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StoryReveal(paused, delayMs = 140, popFrom = 0.5f) {
                Box(
                    modifier = Modifier.size(196.dp).background(accent, heroShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = reRhythm.personality.icon(),
                        contentDescription = null,
                        tint = palette.onContainer,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            StoryReveal(paused, delayMs = 320) {
                Text(
                    text = reRhythm.personality.title,
                    style = StoryStyles.headline(38, palette.foreground, centered = true)
                )
            }

            Spacer(Modifier.height(14.dp))

            StoryReveal(paused, delayMs = 440) {
                Text(
                    text = reRhythm.personality.subtitle,
                    style = StoryStyles.label(15, body, FontWeight.Medium).copy(
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            StoryReveal(paused, delayMs = 560) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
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

private fun ReRhythmPersonality.icon(): MaterialSymbolIcon = when (this) {
    ReRhythmPersonality.EARLY_BIRD -> MaterialSymbolIcon("wb_sunny", filled = true)
    ReRhythmPersonality.DAYTIME -> MaterialSymbolIcon("light_mode", filled = true)
    ReRhythmPersonality.EVENING -> MaterialSymbolIcon("wb_twilight", filled = true)
    ReRhythmPersonality.NIGHT_OWL -> MaterialSymbolIcon("bedtime", filled = true)
}

private fun ReRhythmPersonality.traitRes(): Int = when (this) {
    ReRhythmPersonality.EARLY_BIRD -> R.string.recap_story_trait_morning
    ReRhythmPersonality.DAYTIME -> R.string.recap_story_trait_day
    ReRhythmPersonality.EVENING -> R.string.recap_story_trait_evening
    ReRhythmPersonality.NIGHT_OWL -> R.string.recap_story_trait_night
}

@Composable
internal fun ReRhythmSummarySlide(
    reRhythm: ReRhythm,
    palette: StoryPalette,
    paused: Boolean,
    onReplay: () -> Unit,
    onShare: () -> Unit
) {
    val primary = palette.accent
    val onPrimary = palette.onAccent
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

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = StoryGutter)
                    .padding(top = StoryChromeHeight + 12.dp, bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(Modifier.fillMaxWidth()) {
                    SummaryBody(reRhythm = reRhythm, paused = paused, palette = summaryPalette)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                RhythmGroupedButton(
                    modifier = Modifier.fillMaxWidth(),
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
                        height = 56.dp,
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
                        height = 56.dp,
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
    palette: ShareCardPalette = rememberSummaryPalette()
) {
    val ink = palette.ink
    val label = palette.muted
    val card = palette.panel
    val topSong = reRhythm.topSongs.firstOrNull()

    Box(modifier) {
        if (forExport) {
            ShareCardShapes(palette)
        }

        Column(Modifier.fillMaxWidth()) {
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

            Spacer(Modifier.height(24.dp))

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

            Spacer(Modifier.height(20.dp))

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
                        value = reRhythm.personality.title,
                        container = card,
                        labelColor = palette.panelMuted,
                        valueColor = palette.panelInk,
                        shape = connectedTileShape(0, 1, 1, outer = 20.dp, inner = 6.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }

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

@Composable
private fun androidx.compose.foundation.layout.BoxScope.ShareCardShapes(
    palette: ShareCardPalette
) {
    val cookie = rememberExpressiveShape("COOKIE_9")
    val burst = rememberExpressiveShape("SOFT_BURST")
    Box(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 74.dp, y = (-66).dp)
            .size(210.dp)
            .background(palette.shapeTint, cookie)
    )
    Box(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .offset(x = (-58).dp, y = 64.dp)
            .size(170.dp)
            .background(palette.shapeTint, burst)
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
