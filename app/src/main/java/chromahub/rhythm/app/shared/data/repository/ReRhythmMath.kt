/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.data.repository

import chromahub.rhythm.app.shared.data.model.Song
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class ReRhythmPersonality(val title: String, val subtitle: String) {
    EARLY_BIRD("Dawn DJ", "First to hit play while the rest of the world hits snooze."),
    DAYTIME("Midday Cruiser", "Peak sunshine, peak volume—you soundtrack every afternoon."),
    EVENING("Sunset Spinner", "When golden hour lands, your queue takes the wheel."),
    NIGHT_OWL("Night Owl", "Lights down, bass up—your headphones glow after dark.")
}

data class DecadeShare(
    val decade: Int,
    val share: Float
)

data class GenreShare(
    val name: String,
    val share: Float,
    val durationMs: Long
)

data class ReRhythmArtist(
    val name: String,
    val playCount: Int
)

data class ReRhythmAlbum(
    val name: String,
    val artist: String,
    val artworkUri: String?,
    val playCount: Int,
    val listenedMs: Long
)

data class ReRhythm(
    val year: Int,
    val isYearComplete: Boolean,
    val totalListenedMs: Long,
    val totalPlays: Int,
    val activeDays: Int,
    val daysInRange: Int,
    val uniqueArtists: Int,
    val uniqueAlbums: Int,
    val monthlyDurationsMs: List<Long>,
    val hourlyDurationsMs: List<Long>,
    val personality: ReRhythmPersonality,
    val favoriteDayOfWeek: DayOfWeek?,
    val biggestDay: LocalDate?,
    val biggestDayDurationMs: Long,
    val topArtist: String?,
    val topArtistPlayCount: Int,
    val topSongs: List<PlaybackStatsRepository.SongPlaybackSummary>,
    val topArtists: List<ReRhythmArtist>,
    val topAlbums: List<ReRhythmAlbum>,
    val topDecade: DecadeShare?,
    val topReleaseYear: Int? = null,
    val genreShares: List<GenreShare>,
    val longestStreakDays: Int,
    val longestSessionMs: Long,
    val sessionCount: Int,
    val uniqueSongs: Int
) {
    val averageDailyMs: Long
        get() = if (daysInRange > 0) totalListenedMs / daysInRange else 0L
}

/**
 * Pure calendar-year analytics & ReRhythm story math operating on Rhythm [PlaybackEvent] spans.
 */
object ReRhythmMath {

    private const val MIN_TAGGED_SHARE = 0.25f
    private const val MIN_DECADE_SHARE_OF_TAGGED = 0.25f
    private val PLAUSIBLE_YEARS = 1900..2100

    fun isReRhythmSeason(date: LocalDate = LocalDate.now()): Boolean =
        date.month == Month.DECEMBER

    fun shortYearNumber(year: Int): Int = ((year % 100) + 100) % 100

    data class YearBounds(
        val startMillis: Long,
        val endMillis: Long,
        val isYearComplete: Boolean,
        val daysInRange: Int
    )

    private data class AlbumAggregate(
        val name: String,
        val artist: String,
        var artworkUri: String?,
        var listenedMs: Long = 0L,
        var plays: Int = 0
    )

    fun yearBounds(year: Int, zoneId: ZoneId, nowMillis: Long): YearBounds? {
        if (year !in 1970..9999) return null
        val firstDay = LocalDate.of(year, 1, 1)
        val start = firstDay.atStartOfDay(zoneId).toInstant().toEpochMilli()
        if (start > nowMillis) return null
        val nextYearStart = firstDay.plusYears(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val isComplete = nowMillis >= nextYearStart
        val end = if (isComplete) nextYearStart - 1L else nowMillis
        val lastDay = Instant.ofEpochMilli(end).atZone(zoneId).toLocalDate()
        return YearBounds(
            startMillis = start,
            endMillis = end,
            isYearComplete = isComplete,
            daysInRange = (ChronoUnit.DAYS.between(firstDay, lastDay) + 1L).toInt()
        )
    }

    /** Slices [events] into 24 local hour buckets, respecting DST transitions cleanly. */
    fun hourlyDurations(
        events: List<PlaybackStatsRepository.PlaybackEvent>,
        zoneId: ZoneId
    ): LongArray {
        val totals = LongArray(24)
        val rules = zoneId.rules
        for (event in events) {
            var cursor = event.startMillis()
            val end = maxOf(cursor, event.endMillis())
            while (cursor < end) {
                val instant = Instant.ofEpochMilli(cursor)
                val zoned = instant.atZone(zoneId)
                val nextHour = zoned.toLocalDateTime()
                    .truncatedTo(ChronoUnit.HOURS)
                    .plusHours(1)
                    .toInstant(zoned.offset)
                    .toEpochMilli()
                val nextTransition = rules.nextTransition(instant)?.instant?.toEpochMilli() ?: Long.MAX_VALUE
                val sliceEnd = minOf(end, nextHour, nextTransition)
                if (sliceEnd <= cursor) break
                totals[zoned.hour] += (sliceEnd - cursor)
                cursor = sliceEnd
            }
        }
        return totals
    }

    fun classifyPersonality(hourly: LongArray): ReRhythmPersonality {
        require(hourly.size == 24) { "Expected 24 hourly buckets, got ${hourly.size}" }
        fun avg(hours: List<Int>): Double = hours.sumOf { hourly[it] }.toDouble() / hours.size
        val windows = listOf(
            ReRhythmPersonality.EARLY_BIRD to (5..10).toList(),
            ReRhythmPersonality.DAYTIME to (11..16).toList(),
            ReRhythmPersonality.EVENING to (17..21).toList(),
            ReRhythmPersonality.NIGHT_OWL to listOf(22, 23, 0, 1, 2, 3, 4)
        )
        return windows.maxBy { avg(it.second) }.first
    }

    fun dominantDecade(
        listenedMsByReleaseYear: Map<Int, Long>,
        totalMs: Long,
        maxYear: Int = PLAUSIBLE_YEARS.last
    ): DecadeShare? {
        if (totalMs <= 0L) return null
        val upperYear = maxYear.coerceIn(PLAUSIBLE_YEARS.first, PLAUSIBLE_YEARS.last)
        val byDecade = listenedMsByReleaseYear
            .filterKeys { it in PLAUSIBLE_YEARS.first..upperYear }
            .entries
            .groupBy({ (it.key / 10) * 10 }, { it.value })
            .mapValues { (_, list) -> list.sum() }
        val taggedMs = byDecade.values.sum()
        if (taggedMs <= 0L || taggedMs < totalMs * MIN_TAGGED_SHARE) return null
        val best = byDecade.entries.maxWithOrNull(
            compareBy<Map.Entry<Int, Long>> { it.value }.thenBy { it.key }
        ) ?: return null
        if (best.value < taggedMs * MIN_DECADE_SHARE_OF_TAGGED) return null
        return DecadeShare(
            decade = best.key,
            share = (best.value.toDouble() / totalMs).toFloat().coerceIn(0f, 1f)
        )
    }

    fun dominantReleaseYear(
        listenedMsByReleaseYear: Map<Int, Long>,
        recapYear: Int,
        preferredDecade: Int? = null
    ): Int? {
        val valid = listenedMsByReleaseYear.filterKeys { it in 1900..recapYear }
            .filterValues { it > 0L }
        if (valid.isEmpty()) return null
        val scoped = preferredDecade?.let { decade ->
            valid.filterKeys { it in decade..(decade + 9) }.ifEmpty { valid }
        } ?: valid
        return scoped.entries.maxWithOrNull(
            compareBy<Map.Entry<Int, Long>> { it.value }.thenBy { it.key }
        )?.key
    }

    fun listeningAge(recapYear: Int, releaseYear: Int): Int {
        val focusYear = releaseYear.coerceIn(1900, recapYear.coerceAtLeast(1900))
        return (18 + (recapYear - focusYear)).coerceAtLeast(18)
    }

    fun buildReRhythm(
        year: Int,
        events: List<PlaybackStatsRepository.PlaybackEvent>,
        songs: List<Song>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): ReRhythm? {
        val bounds = yearBounds(year, zoneId, nowMillis) ?: return null
        val scoped = events.mapNotNull { ev ->
            val s = maxOf(ev.startMillis(), bounds.startMillis)
            val e = minOf(ev.endMillis(), bounds.endMillis)
            if (e <= s) null else ev.copy(startTimestamp = s, endTimestamp = e, durationMs = e - s)
        }
        if (scoped.isEmpty()) return null

        val songById = songs.associateBy { it.id }
        val monthly = LongArray(12)
        val byDate = HashMap<LocalDate, Long>()
        val byDayOfWeek = HashMap<DayOfWeek, Long>()
        val byYear = HashMap<Int, Long>()
        val byArtistCount = HashMap<String, Int>()
        val albums = HashSet<String>()
        val albumAggregates = HashMap<String, AlbumAggregate>()
        val songAggregates = HashMap<String, Pair<Long, Int>>()
        val genreDurations = HashMap<String, Long>()

        var totalMs = 0L
        for (ev in scoped) {
            totalMs += ev.durationMs
            val date = Instant.ofEpochMilli(ev.startMillis()).atZone(zoneId).toLocalDate()
            monthly[(date.monthValue - 1).coerceIn(0, 11)] += ev.durationMs
            byDate[date] = (byDate[date] ?: 0L) + ev.durationMs
            byDayOfWeek[date.dayOfWeek] = (byDayOfWeek[date.dayOfWeek] ?: 0L) + ev.durationMs

            val catalogSong = songById[ev.songId]
            val artist = ev.artistName?.takeIf { it.isNotBlank() } ?: catalogSong?.artist.orEmpty()
            val album = ev.albumName?.takeIf { it.isNotBlank() } ?: catalogSong?.album.orEmpty()
            val yearTag = catalogSong?.year ?: 0
            if (yearTag in PLAUSIBLE_YEARS) {
                byYear[yearTag] = (byYear[yearTag] ?: 0L) + ev.durationMs
            }
            if (artist.isNotBlank()) byArtistCount[artist] = (byArtistCount[artist] ?: 0) + 1
            if (album.isNotBlank()) {
                albums.add("$artist|$album")
                val key = "$artist\u0000$album"
                val aggregate = albumAggregates[key]
                if (aggregate == null) {
                    albumAggregates[key] = AlbumAggregate(
                        name = album,
                        artist = artist,
                        artworkUri = catalogSong?.artworkUri?.toString(),
                        listenedMs = ev.durationMs,
                        plays = 1
                    )
                } else {
                    aggregate.listenedMs += ev.durationMs
                    aggregate.plays += 1
                    if (aggregate.artworkUri == null) {
                        aggregate.artworkUri = catalogSong?.artworkUri?.toString()
                    }
                }
            }

            val prev = songAggregates[ev.songId] ?: (0L to 0)
            songAggregates[ev.songId] = (prev.first + ev.durationMs) to (prev.second + 1)

            val genre = catalogSong?.genre?.trim().orEmpty()
            if (genre.isNotEmpty()) {
                genreDurations[genre] = (genreDurations[genre] ?: 0L) + ev.durationMs
            }
        }

        val hourly = hourlyDurations(scoped, zoneId)
        val personality = classifyPersonality(hourly)
        val favDow = byDayOfWeek.maxByOrNull { it.value }?.key
        val peakDate = byDate.maxByOrNull { it.value }
        val topArtistEntry = byArtistCount.maxByOrNull { it.value }

        val topSongs = songAggregates.entries
            .sortedByDescending { it.value.first }
            .take(5)
            .map { (songId, agg) ->
                val match = songById[songId]
                val latestEvent = scoped.lastOrNull { it.songId == songId }
                PlaybackStatsRepository.SongPlaybackSummary(
                    songId = songId,
                    title = match?.title ?: latestEvent?.songTitle ?: "Unknown",
                    artist = match?.artist ?: latestEvent?.artistName ?: "Unknown",
                    albumArtUri = match?.artworkUri?.toString(),
                    totalDurationMs = agg.first,
                    playCount = agg.second
                )
            }

        val topArtists = byArtistCount.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { (name, plays) -> ReRhythmArtist(name = name, playCount = plays) }

        val topAlbums = albumAggregates.values
            .sortedByDescending { it.listenedMs }
            .take(5)
            .map { album ->
                ReRhythmAlbum(
                    name = album.name,
                    artist = album.artist,
                    artworkUri = album.artworkUri,
                    playCount = album.plays,
                    listenedMs = album.listenedMs
                )
            }

        val genreTotal = genreDurations.values.sum().coerceAtLeast(1L)
        val genreShares = genreDurations.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { entry ->
                GenreShare(
                    name = entry.key,
                    share = (entry.value.toDouble() / genreTotal).toFloat(),
                    durationMs = entry.value
                )
            }

        val sortedDates = byDate.keys.sorted()
        var longestStreak = 0
        var currentStreak = 0
        var previousDate: LocalDate? = null
        for (date in sortedDates) {
            currentStreak = if (previousDate != null && previousDate.plusDays(1) == date) {
                currentStreak + 1
            } else {
                1
            }
            longestStreak = maxOf(longestStreak, currentStreak)
            previousDate = date
        }

        val computedDecade = dominantDecade(byYear, totalMs, maxYear = year)
        return ReRhythm(
            year = year,
            isYearComplete = bounds.isYearComplete,
            totalListenedMs = totalMs,
            totalPlays = scoped.size,
            activeDays = byDate.size,
            daysInRange = bounds.daysInRange,
            uniqueArtists = byArtistCount.size,
            uniqueAlbums = albums.size,
            monthlyDurationsMs = monthly.toList(),
            hourlyDurationsMs = hourly.toList(),
            personality = personality,
            favoriteDayOfWeek = favDow,
            biggestDay = peakDate?.key,
            biggestDayDurationMs = peakDate?.value ?: 0L,
            topArtist = topArtistEntry?.key,
            topArtistPlayCount = topArtistEntry?.value ?: 0,
            topSongs = topSongs,
            topArtists = topArtists,
            topAlbums = topAlbums,
            topDecade = computedDecade,
            topReleaseYear = dominantReleaseYear(byYear, year, computedDecade?.decade),
            genreShares = genreShares,
            longestStreakDays = longestStreak,
            longestSessionMs = scoped.maxOfOrNull { it.durationMs } ?: 0L,
            sessionCount = scoped.size,
            uniqueSongs = songAggregates.size
        )
    }
}
