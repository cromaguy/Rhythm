/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.audio.viper.dsp

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max

/**
 * Keeps both channels at or below a ceiling by turning them down together. The gain drops at once, stays down
 * for a full bass wave and then recovers slowly, so loud bass keeps its shape instead of being bent every wave.
 * Sound below the ceiling passes unchanged. No delay.
 */
class PeakLimiter {
    private var gain = 1.0f
    private var holdLeft = 0
    private var holdFrames = 0
    private var recover = 0.0f

    fun configure(sampleRate: Int) {
        holdFrames = (sampleRate * HOLD_SECONDS).toInt()
        recover = 1.0f - exp(-1.0f / (sampleRate * RELEASE_SECONDS))
    }

    /** The gain for this frame. */
    fun next(left: Float, right: Float, ceiling: Float): Float {
        val peak = max(abs(left), abs(right))
        val needed = if (peak > ceiling) ceiling / peak else 1.0f
        if (needed < 1.0f && needed <= gain * SAME_PEAK) {
            // Crests of one tone differ slightly from wave to wave; all of them keep the gain held.
            // Sound that needs no turning down must not: the gain would stay just short of where it started.
            gain = minOf(gain, needed)
            holdLeft = holdFrames
        } else if (holdLeft > 0) {
            holdLeft--
        } else {
            gain = minOf(needed, gain + max((1.0f - gain) * recover, SMALLEST_STEP))
        }
        return gain
    }

    fun reset() {
        gain = 1.0f
        holdLeft = 0
    }

    private companion object {
        const val SAME_PEAK = 1.02f
        const val HOLD_SECONDS = 0.025f
        const val RELEASE_SECONDS = 0.15f
        const val SMALLEST_STEP = 1e-7f // so that the gain gets back to exactly 1
    }
}
