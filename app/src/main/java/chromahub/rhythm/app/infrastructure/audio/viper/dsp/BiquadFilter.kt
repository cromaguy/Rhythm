/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.audio.viper.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Direct Form II Transposed Biquad Filter.
 * High numerical stability, zero-latency sample-by-sample or buffer processing.
 */
class BiquadFilter {
    enum class Type {
        LOW_PASS,
        HIGH_PASS,
        BAND_PASS,
        PEAKING,
        LOW_SHELF,
        HIGH_SHELF,
        NOTCH,
        ALL_PASS
    }

    private class Coefficients(
        val b0: Double,
        val b1: Double,
        val b2: Double,
        val a1: Double,
        val a2: Double
    )

    @Volatile
    private var coeffs: Coefficients = Coefficients(1.0, 0.0, 0.0, 0.0, 0.0)

    // Double precision: at 96 kHz and above the coefficients of a bass filter differ from 1 by so little
    // that single precision bends the curve and adds audible noise.
    // State memory for Stereo channels
    private var z1L = 0.0
    private var z2L = 0.0
    private var z1R = 0.0
    private var z2R = 0.0

    fun reset() {
        z1L = 0.0
        z2L = 0.0
        z1R = 0.0
        z2R = 0.0
    }

    fun configure(type: Type, sampleRate: Int, frequency: Float, q: Float = 0.707f, gainDb: Float = 0.0f) {
        val safeFs = sampleRate.coerceAtLeast(8000).toDouble()
        val nyquist = safeFs * 0.499
        val safeFc = frequency.toDouble().coerceIn(10.0, nyquist)
        val safeQ = q.toDouble().coerceAtLeast(0.01)

        val w0 = 2.0 * PI * safeFc / safeFs
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * safeQ)
        val aLinear = 10.0.pow(gainDb / 40.0) // sqrt of 10^(gainDb/20)

        var b0 = 1.0
        var b1 = 0.0
        var b2 = 0.0
        var a0 = 1.0
        var a1 = 0.0
        var a2 = 0.0

        when (type) {
            Type.LOW_PASS -> {
                b0 = (1.0 - cosW0) * 0.5
                b1 = 1.0 - cosW0
                b2 = (1.0 - cosW0) * 0.5
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
            Type.HIGH_PASS -> {
                b0 = (1.0 + cosW0) * 0.5
                b1 = -(1.0 + cosW0)
                b2 = (1.0 + cosW0) * 0.5
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
            Type.BAND_PASS -> {
                b0 = alpha
                b1 = 0.0
                b2 = -alpha
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
            Type.PEAKING -> {
                b0 = 1.0 + alpha * aLinear
                b1 = -2.0 * cosW0
                b2 = 1.0 - alpha * aLinear
                a0 = 1.0 + alpha / aLinear
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha / aLinear
            }
            Type.LOW_SHELF -> {
                val sqrtA = sqrt(aLinear)
                val twoSqrtAAlpha = 2.0 * sqrtA * alpha
                b0 = aLinear * ((aLinear + 1.0) - (aLinear - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = 2.0 * aLinear * ((aLinear - 1.0) - (aLinear + 1.0) * cosW0)
                b2 = aLinear * ((aLinear + 1.0) - (aLinear - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (aLinear + 1.0) + (aLinear - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = -2.0 * ((aLinear - 1.0) + (aLinear + 1.0) * cosW0)
                a2 = (aLinear + 1.0) + (aLinear - 1.0) * cosW0 - twoSqrtAAlpha
            }
            Type.HIGH_SHELF -> {
                val sqrtA = sqrt(aLinear)
                val twoSqrtAAlpha = 2.0 * sqrtA * alpha
                b0 = aLinear * ((aLinear + 1.0) + (aLinear - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = -2.0 * aLinear * ((aLinear - 1.0) + (aLinear + 1.0) * cosW0)
                b2 = aLinear * ((aLinear + 1.0) + (aLinear - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (aLinear + 1.0) - (aLinear - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = 2.0 * ((aLinear - 1.0) - (aLinear + 1.0) * cosW0)
                a2 = (aLinear + 1.0) - (aLinear - 1.0) * cosW0 - twoSqrtAAlpha
            }
            Type.ALL_PASS -> {
                b0 = 1.0 - alpha
                b1 = -2.0 * cosW0
                b2 = 1.0 + alpha
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
            Type.NOTCH -> {
                b0 = 1.0
                b1 = -2.0 * cosW0
                b2 = 1.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
        }

        // Normalize by a0 and update coeffs atomically
        val invA0 = 1.0 / a0
        coeffs = Coefficients(
            b0 = b0 * invA0,
            b1 = b1 * invA0,
            b2 = b2 * invA0,
            a1 = a1 * invA0,
            a2 = a2 * invA0
        )
    }

    /**
     * Process Left sample in Direct Form II Transposed
     */
    fun processLeft(input: Float): Float {
        val c = coeffs
        val out = c.b0 * input + z1L
        z1L = c.b1 * input - c.a1 * out + z2L
        z2L = c.b2 * input - c.a2 * out
        return out.toFloat()
    }

    /**
     * Process Right sample in Direct Form II Transposed
     */
    fun processRight(input: Float): Float {
        val c = coeffs
        val out = c.b0 * input + z1R
        z1R = c.b1 * input - c.a1 * out + z2R
        z2R = c.b2 * input - c.a2 * out
        return out.toFloat()
    }
}
