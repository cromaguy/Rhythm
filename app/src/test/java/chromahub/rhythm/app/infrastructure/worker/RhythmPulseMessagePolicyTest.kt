/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.worker

import chromahub.rhythm.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class RhythmPulseMessagePolicyTest {

    @Test
    fun greetingResIdForHour_mapsTimeBandsAccurately() {
        assertEquals(R.string.rhythm_pulse_greeting_morning, RhythmPulseMessagePolicy.greetingResIdForHour(8))
        assertEquals(R.string.rhythm_pulse_greeting_afternoon, RhythmPulseMessagePolicy.greetingResIdForHour(14))
        assertEquals(R.string.rhythm_pulse_greeting_evening, RhythmPulseMessagePolicy.greetingResIdForHour(19))
        assertEquals(R.string.rhythm_pulse_greeting_night, RhythmPulseMessagePolicy.greetingResIdForHour(2))
        assertEquals(R.string.rhythm_pulse_greeting_night, RhythmPulseMessagePolicy.greetingResIdForHour(23))
    }

    @Test
    fun selectNextIndex_avoidsImmediateRepeat() {
        val count = RhythmPulseMessagePolicy.messageCandidateResIds(10).size
        assertEquals(7, count)
        for (last in 0 until count) {
            val next = RhythmPulseMessagePolicy.selectNextIndex(count, lastIndex = last, randomIndex = last)
            assertNotEquals(last, next)
        }
    }
}
