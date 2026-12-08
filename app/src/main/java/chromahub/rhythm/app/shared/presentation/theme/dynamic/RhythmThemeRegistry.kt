/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.theme.dynamic

import androidx.compose.ui.graphics.Color
import chromahub.rhythm.app.R
import java.time.LocalDate

/**
 * Central registry and date-window resolver for Rhythm Themes packs.
 * Additional seasonal or holiday themes plug into [packs] with zero core engine changes.
 */
object RhythmThemeRegistry {

    const val ID_DOOM = "doom"
    const val ID_WINTER = "winter"

    val DOOM = RhythmThemePack(
        id = ID_DOOM,
        titleRes = R.string.rhythm_theme_doom_title,
        priority = 20,
        schedule = RhythmThemeSchedule(
            start = RhythmMonthDay(12, 10),
            end = RhythmMonthDay(12, 22)
        ),
        seedColor = Color(0xFF00C853),
        paletteStyle = "VIBRANT",
        tintStrength = 0.50f,
        defaultBlendMode = RhythmThemeBlendMode.FULL_PALETTE,
        effectType = RhythmThemeEffectType.DOOM_GLITCH,
        isReactiveTakeover = true,
        scheduleLabel = "Dec 10 – Dec 22",
        launchDialogue = null
    )

    val WINTER = RhythmThemePack(
        id = ID_WINTER,
        titleRes = R.string.rhythm_theme_winter_title,
        priority = 10,
        schedule = RhythmThemeSchedule(
            start = RhythmMonthDay(12, 23),
            end = RhythmMonthDay(1, 5)
        ),
        sparkleWindow = RhythmThemeSchedule(
            start = RhythmMonthDay(12, 31),
            end = RhythmMonthDay(1, 2)
        ),
        seedColor = Color(0xFF38BDF8),
        paletteStyle = "VIBRANT",
        tintStrength = 0.42f,
        defaultBlendMode = RhythmThemeBlendMode.FULL_PALETTE,
        effectType = RhythmThemeEffectType.WINTER_SNOW_AND_SPARKLE,
        isReactiveTakeover = false,
        scheduleLabel = "Dec 23 – Jan 5",
        launchDialogue = null
    )

    val packs: List<RhythmThemePack> = listOf(
        DOOM,
        WINTER
    )

    fun findById(id: String?): RhythmThemePack? {
        if (id.isNullOrBlank()) return null
        return packs.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }

    /**
     * Resolves which pack (if any) is active for [today] under the configured [mode].
     */
    fun resolvePack(
        today: LocalDate,
        mode: RhythmThemeSelectionMode,
        manualPackId: String?
    ): RhythmThemePack? {
        return when (mode) {
            RhythmThemeSelectionMode.OFF -> null
            RhythmThemeSelectionMode.MANUAL -> findById(manualPackId) ?: packs.firstOrNull()
            RhythmThemeSelectionMode.AUTO -> {
                packs
                    .filter { it.schedule.matches(today) }
                    .maxByOrNull { it.priority }
            }
        }
    }

    /**
     * Resolves the complete active theme state including blend style, takeover activity, and overlay flags.
     */
    fun resolveActiveState(
        today: LocalDate = LocalDate.now(),
        mode: RhythmThemeSelectionMode,
        manualPackId: String?,
        blendMode: RhythmThemeBlendMode,
        effectsEnabled: Boolean,
        isReactiveTakeoverActive: Boolean = false
    ): ActiveRhythmTheme? {
        val pack = resolvePack(today = today, mode = mode, manualPackId = manualPackId) ?: return null
        val takeoverActive = if (pack.isReactiveTakeover) isReactiveTakeoverActive else true
        return ActiveRhythmTheme(
            pack = pack,
            blendMode = blendMode,
            effectsEnabled = effectsEnabled,
            isTakeoverActive = takeoverActive,
            isNewYearSparkleActive = pack.sparkleWindow?.matches(today) == true
        )
    }

    /**
     * Returns the next upcoming scheduled pack on or after [today] for status display.
     */
    fun findNextUpcomingPack(today: LocalDate): RhythmThemePack? {
        if (packs.isEmpty()) return null
        return packs.minByOrNull { pack ->
            daysUntilStart(today, pack.schedule.start)
        }
    }

    private fun daysUntilStart(today: LocalDate, start: RhythmMonthDay): Int {
        val thisYearTarget = safeDate(today.year, start.month, start.day)
        val candidate = if (!thisYearTarget.isBefore(today)) {
            thisYearTarget
        } else {
            safeDate(today.year + 1, start.month, start.day)
        }
        return java.time.temporal.ChronoUnit.DAYS.between(today, candidate).toInt().coerceAtLeast(0)
    }

    private fun safeDate(year: Int, month: Int, day: Int): LocalDate {
        val maxDay = java.time.YearMonth.of(year, month).lengthOfMonth()
        return LocalDate.of(year, month, day.coerceAtMost(maxDay))
    }
}
