/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.audio.viper.dsp

/**
 * Splits stereo sound into [bands] bands whose sum has the same level as the input at every frequency:
 * Linkwitz-Riley 4th-order splits, and each lower band also gets the phase turn of the splits above it.
 */
class Crossover(private val bands: Int) {
    private val splits = bands - 1
    private val low = Array(splits) { Array(2) { BiquadFilter() } }
    private val high = Array(splits) { Array(2) { BiquadFilter() } }
    // turn[band][split]: only used where split > band
    private val turn = Array(splits) { Array(splits) { BiquadFilter() } }

    /** The bands of the last frame, lowest first. */
    val left = FloatArray(bands)
    val right = FloatArray(bands)

    fun configure(sampleRate: Int, vararg frequencies: Int) {
        require(frequencies.size == splits)
        for (s in 0 until splits) {
            val f = frequencies[s].toFloat()
            for (k in 0 until 2) {
                low[s][k].configure(BiquadFilter.Type.LOW_PASS, sampleRate, f, BUTTERWORTH)
                high[s][k].configure(BiquadFilter.Type.HIGH_PASS, sampleRate, f, BUTTERWORTH)
            }
            for (b in 0 until s) turn[b][s].configure(BiquadFilter.Type.ALL_PASS, sampleRate, f, BUTTERWORTH)
        }
    }

    fun process(inLeft: Float, inRight: Float) {
        var restL = inLeft
        var restR = inRight
        for (s in 0 until splits) {
            var l = low[s][1].processLeft(low[s][0].processLeft(restL))
            var r = low[s][1].processRight(low[s][0].processRight(restR))
            for (above in s + 1 until splits) {
                l = turn[s][above].processLeft(l)
                r = turn[s][above].processRight(r)
            }
            left[s] = l
            right[s] = r
            restL = high[s][1].processLeft(high[s][0].processLeft(restL))
            restR = high[s][1].processRight(high[s][0].processRight(restR))
        }
        left[splits] = restL
        right[splits] = restR
    }

    fun reset() {
        for (pair in low) for (f in pair) f.reset()
        for (pair in high) for (f in pair) f.reset()
        for (row in turn) for (f in row) f.reset()
    }

    private companion object {
        const val BUTTERWORTH = 0.70710678f
    }
}
