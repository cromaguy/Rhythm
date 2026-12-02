/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.worker

import chromahub.rhythm.app.R

/**
 * Pure selection logic for time-of-day greeting resource IDs and non-repeating pulse tip indices.
 */
object RhythmPulseMessagePolicy {

    val LISTENING_TIP_RES_IDS: List<Int> = listOf(
        R.string.rhythm_pulse_tip_full_song,
        R.string.rhythm_pulse_tip_lower_volume,
        R.string.rhythm_pulse_tip_breaks,
        R.string.rhythm_pulse_tip_album_play,
        R.string.rhythm_pulse_tip_shuffle,
        R.string.rhythm_pulse_tip_queue
    )

    fun greetingResIdForHour(hourOfDay: Int): Int = when (hourOfDay) {
        in 5..11 -> R.string.rhythm_pulse_greeting_morning
        in 12..16 -> R.string.rhythm_pulse_greeting_afternoon
        in 17..21 -> R.string.rhythm_pulse_greeting_evening
        else -> R.string.rhythm_pulse_greeting_night
    }

    fun messageCandidateResIds(hourOfDay: Int): List<Int> =
        listOf(greetingResIdForHour(hourOfDay)) + LISTENING_TIP_RES_IDS

    fun selectNextIndex(candidateCount: Int, lastIndex: Int, randomIndex: Int): Int {
        if (candidateCount <= 1) return 0
        val bounded = randomIndex.coerceIn(0, candidateCount - 1)
        return if (bounded == lastIndex) (bounded + 1) % candidateCount else bounded
    }
}
