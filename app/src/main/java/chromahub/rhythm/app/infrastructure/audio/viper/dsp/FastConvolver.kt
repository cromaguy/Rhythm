/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.audio.viper.dsp

import android.content.Context
import androidx.core.net.toUri
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Hybrid FIR / Partitioned Overlap-Add FFT Impulse Response (IRS) Convolver for ViPER4Rhythm.
 *
 * - Built-in 64-tap analog presets execute via zero-latency direct time-domain FIR convolution.
 * - Custom `.wav` / `.irs` impulses longer than 64 taps automatically switch to uniform-block
 *   partitioned FFT overlap-add (`B = 256`, `N = 512`) powered by [FftProcessor], supporting arbitrary
 *   room/headphone impulse lengths in real time with zero steady-state allocations.
 */
class FastConvolver {

    companion object {
        const val PRESET_STUDIO_MASTER = "Studio Master"
        const val PRESET_WARM_TUBE = "Warm Tube"
        const val PRESET_ANALOG_TAPE = "Analog Tape"
        const val PRESET_ACOUSTIC_ROOM = "Acoustic Room"
        const val PRESET_CUSTOM_IR = "Custom IR"

        const val FFT_BLOCK_SIZE = 256
        const val FFT_SIZE = FFT_BLOCK_SIZE * 2

        val BUILTIN_PRESETS = listOf(
            PRESET_STUDIO_MASTER,
            PRESET_WARM_TUBE,
            PRESET_ANALOG_TAPE,
            PRESET_ACOUSTIC_ROOM
        )

        private const val PRESET_RATE = 44100
        private const val PRESET_TAPS = 64
        private const val DIRECT_TAPS = 64

        private val loader: ExecutorService = Executors.newSingleThreadExecutor { task ->
            Thread(task, "viper-impulse").apply { isDaemon = true }
        }

        /** The last file read, at the rate it was made for: both players and every rate change use the same one. */
        private var cachedUri: String? = null
        private var cachedIr: WavIrParser.ParsedIr? = null

        private fun fileEngine(context: Context, uri: String, sampleRate: Int): Engine? {
            // Only called on the loader thread
            val ir = cachedIr?.takeIf { cachedUri == uri }
                ?: WavIrParser.loadFromUri(context, uri.toUri())?.also { cachedUri = uri; cachedIr = it }
                ?: return null
            if (ir.left.isEmpty()) return null
            if (ir.sampleRate == sampleRate) return impulseEngine(ir.left, ir.right)
            val left = resample(ir.left, ir.sampleRate, sampleRate)
            val right = resample(ir.right, ir.sampleRate, sampleRate)
            return FftEngine(left, right, min(left.size, right.size), resampleLead(ir.sampleRate, sampleRate))
        }

        private fun impulseEngine(leftIr: FloatArray, rightIr: FloatArray): Engine {
            val taps = min(leftIr.size, rightIr.size)
            if (taps == 0) return DirectEngine(floatArrayOf(1f), floatArrayOf(1f))
            return if (taps <= DIRECT_TAPS) DirectEngine(leftIr.copyOf(taps), rightIr.copyOf(taps))
            else FftEngine(leftIr, rightIr, taps)
        }

        private fun resampleReach(from: Int, to: Int): Double = 16.0 / min(1.0, to.toDouble() / from)

        /** Frames that [resample] puts in front of the impulse. */
        internal fun resampleLead(from: Int, to: Int): Int = ceil(resampleReach(from, to) * to / from).toInt()

        /**
         * Brings an impulse made at [from] Hz to [to] Hz, so that its tone and length stay what they were.
         * It starts [resampleLead] frames late: a sharp first tap needs room on both sides.
         */
        internal fun resample(ir: FloatArray, from: Int, to: Int): FloatArray {
            val step = from.toDouble() / to
            val cutoff = min(1.0, 1.0 / step)
            val reach = resampleReach(from, to)
            val lead = resampleLead(from, to)
            return FloatArray(ceil(ir.size / step).toInt() + 2 * lead) { n ->
                val center = (n - lead) * step
                var sum = 0.0
                for (k in max(0, ceil(center - reach).toInt())..min(ir.size - 1, floor(center + reach).toInt())) {
                    val d = k - center
                    val x = PI * d * cutoff
                    val sinc = if (abs(x) < 1e-9) 1.0 else sin(x) / x
                    sum += ir[k] * sinc * (0.5 + 0.5 * cos(PI * d / reach))
                }
                // cutoff: band limit; step: more taps per second must not mean more gain
                (sum * cutoff * step).toFloat()
            }
        }

        /** The presets are tuned as 64 taps at 44.1 kHz; at other rates the taps keep their place in time. */
        private fun presetEngine(name: String, sampleRate: Int): Engine {
            val tuned = presetKernel(name)
            if (sampleRate == PRESET_RATE) return DirectEngine(tuned, tuned)
            val scale = sampleRate.coerceAtLeast(8000).toDouble() / PRESET_RATE
            val kernel = FloatArray(ceil((PRESET_TAPS - 1) * scale).toInt() + 1)
            for (i in tuned.indices) {
                val at = i * scale
                val k = at.toInt()
                val part = (at - k).toFloat()
                kernel[k] += tuned[i] * (1f - part)
                if (part > 0f) kernel[min(k + 1, kernel.size - 1)] += tuned[i] * part
            }
            return DirectEngine(kernel, kernel)
        }

        private fun presetKernel(name: String): FloatArray {
            val size = PRESET_TAPS
            val safeFs = PRESET_RATE.toFloat()
            val newKernel = FloatArray(size)

            when (name) {
                PRESET_WARM_TUBE -> {
                    for (i in 0 until size) {
                        val t = i.toFloat() / safeFs
                        val decay = exp(-t * 2200f)
                        val osc = cos(2.0 * PI * 180.0 * t).toFloat()
                        newKernel[i] = if (i == 0) 0.85f else 0.15f * decay * osc
                    }
                }
                PRESET_ANALOG_TAPE -> {
                    for (i in 0 until size) {
                        val t = i.toFloat() / safeFs
                        val decay = exp(-t * 3500f)
                        val osc = sin(2.0 * PI * 80.0 * t).toFloat()
                        newKernel[i] = if (i == 0) 0.90f else 0.10f * decay * osc
                    }
                }
                PRESET_ACOUSTIC_ROOM -> {
                    for (i in 0 until size) {
                        val t = i.toFloat() / safeFs
                        val decay = exp(-t * 1800f)
                        val reflection = (if (i % 7 == 0) 0.15f else 0.03f) * (if (i % 2 == 0) 1f else -1f)
                        newKernel[i] = if (i == 0) 0.80f else reflection * decay
                    }
                }
                else -> {
                    for (i in 0 until size) {
                        val t = i.toFloat() / safeFs
                        val decay = exp(-t * 5000f)
                        newKernel[i] = if (i == 0) 0.94f else 0.06f * decay
                    }
                }
            }

            var sum = 0f
            for (v in newKernel) sum += abs(v)
            if (sum > 0.0001f) {
                val scale = 1.0f / sum
                for (i in newKernel.indices) newKernel[i] *= scale
            }
            return newKernel
        }
    }

    /** One loaded impulse with its own memory. Swapped as a whole, so the audio thread never sees half of one. */
    private abstract class Engine(val taps: Int) {
        var dryL = 0f
        var dryR = 0f
        var wetL = 0f
        var wetR = 0f
        abstract fun process(left: Float, right: Float)
        abstract fun reset()
    }

    private class DirectEngine(private val kernelL: FloatArray, private val kernelR: FloatArray) : Engine(kernelL.size) {
        private val size = kernelL.size
        private val historyL = FloatArray(size)
        private val historyR = FloatArray(size)
        private var index = 0

        override fun process(left: Float, right: Float) {
            val now = index
            historyL[now] = left
            historyR[now] = right
            var sumL = 0.0f
            var sumR = 0.0f
            var h = now
            for (k in 0 until size) {
                sumL += historyL[h] * kernelL[k]
                sumR += historyR[h] * kernelR[k]
                h--
                if (h < 0) h = size - 1
            }
            index = if (now + 1 >= size) 0 else now + 1
            dryL = left
            dryR = right
            wetL = sumL
            wetR = sumR
        }

        override fun reset() {
            historyL.fill(0f)
            historyR.fill(0f)
        }
    }

    /** [lead]: frames by which the impulse itself starts late. */
    private class FftEngine(leftIr: FloatArray, rightIr: FloatArray, taps: Int, lead: Int = 0) : Engine(taps) {
        private val delayL = FloatArray(FFT_BLOCK_SIZE + lead)
        private val delayR = FloatArray(FFT_BLOCK_SIZE + lead)
        private var delayPos = 0
        private val fft = FftProcessor(FFT_SIZE)
        private val partitions = ceil(taps.toDouble() / FFT_BLOCK_SIZE).toInt().coerceAtLeast(1)
        private fun spectra() = Array(partitions) { DoubleArray(FFT_SIZE) }
        private val irSpecRealL = spectra()
        private val irSpecImagL = spectra()
        private val irSpecRealR = spectra()
        private val irSpecImagR = spectra()
        private val fdlRealL = spectra()
        private val fdlImagL = spectra()
        private val fdlRealR = spectra()
        private val fdlImagR = spectra()
        private var fdlHead = 0
        private val blockInL = DoubleArray(FFT_BLOCK_SIZE)
        private val blockInR = DoubleArray(FFT_BLOCK_SIZE)
        private val blockOutL = DoubleArray(FFT_BLOCK_SIZE)
        private val blockOutR = DoubleArray(FFT_BLOCK_SIZE)
        private val overlapL = DoubleArray(FFT_BLOCK_SIZE)
        private val overlapR = DoubleArray(FFT_BLOCK_SIZE)
        private val accumRealL = DoubleArray(FFT_SIZE)
        private val accumImagL = DoubleArray(FFT_SIZE)
        private val accumRealR = DoubleArray(FFT_SIZE)
        private val accumImagR = DoubleArray(FFT_SIZE)
        private val workReal = DoubleArray(FFT_SIZE)
        private val workImag = DoubleArray(FFT_SIZE)
        private var blockPos = 0

        init {
            for (p in 0 until partitions) {
                val start = p * FFT_BLOCK_SIZE
                for (i in start until min(start + FFT_BLOCK_SIZE, taps)) {
                    irSpecRealL[p][i - start] = leftIr[i].toDouble()
                    irSpecRealR[p][i - start] = rightIr[i].toDouble()
                }
                fft.fft(irSpecRealL[p], irSpecImagL[p])
                fft.fft(irSpecRealR[p], irSpecImagR[p])
            }
        }

        override fun process(left: Float, right: Float) {
            val pos = blockPos
            // The effect comes out one block late, so the original is handed back equally late:
            // mixing it in undelayed would cancel some frequencies completely.
            dryL = delayL[delayPos]
            dryR = delayR[delayPos]
            delayL[delayPos] = left
            delayR[delayPos] = right
            delayPos = if (delayPos + 1 >= delayL.size) 0 else delayPos + 1
            wetL = blockOutL[pos].toFloat()
            wetR = blockOutR[pos].toFloat()
            blockInL[pos] = left.toDouble()
            blockInR[pos] = right.toDouble()
            if (pos + 1 >= FFT_BLOCK_SIZE) {
                convolveBlock()
                blockPos = 0
            } else {
                blockPos = pos + 1
            }
        }

        override fun reset() {
            delayL.fill(0f)
            delayR.fill(0f)
            for (a in arrayOf(blockInL, blockInR, blockOutL, blockOutR, overlapL, overlapR)) a.fill(0.0)
            for (line in arrayOf(fdlRealL, fdlImagL, fdlRealR, fdlImagR)) for (a in line) a.fill(0.0)
        }

        private fun convolveBlock() {
            val head = fdlHead

            workReal.fill(0.0)
            workImag.fill(0.0)
            System.arraycopy(blockInL, 0, workReal, 0, FFT_BLOCK_SIZE)
            fft.fft(workReal, workImag)
            System.arraycopy(workReal, 0, fdlRealL[head], 0, FFT_SIZE)
            System.arraycopy(workImag, 0, fdlImagL[head], 0, FFT_SIZE)

            workReal.fill(0.0)
            workImag.fill(0.0)
            System.arraycopy(blockInR, 0, workReal, 0, FFT_BLOCK_SIZE)
            fft.fft(workReal, workImag)
            System.arraycopy(workReal, 0, fdlRealR[head], 0, FFT_SIZE)
            System.arraycopy(workImag, 0, fdlImagR[head], 0, FFT_SIZE)

            accumRealL.fill(0.0)
            accumImagL.fill(0.0)
            accumRealR.fill(0.0)
            accumImagR.fill(0.0)

            for (p in 0 until partitions) {
                val histIdx = (head - p + partitions) % partitions
                val xRL = fdlRealL[histIdx]
                val xIL = fdlImagL[histIdx]
                val hRL = irSpecRealL[p]
                val hIL = irSpecImagL[p]

                val xRR = fdlRealR[histIdx]
                val xIR = fdlImagR[histIdx]
                val hRR = irSpecRealR[p]
                val hIR = irSpecImagR[p]

                // Real sound: the upper half of the spectrum mirrors the lower half
                for (k in 0..FFT_BLOCK_SIZE) {
                    accumRealL[k] += xRL[k] * hRL[k] - xIL[k] * hIL[k]
                    accumImagL[k] += xRL[k] * hIL[k] + xIL[k] * hRL[k]
                    accumRealR[k] += xRR[k] * hRR[k] - xIR[k] * hIR[k]
                    accumImagR[k] += xRR[k] * hIR[k] + xIR[k] * hRR[k]
                }
            }

            for (k in 1 until FFT_BLOCK_SIZE) {
                accumRealL[FFT_SIZE - k] = accumRealL[k]
                accumImagL[FFT_SIZE - k] = -accumImagL[k]
                accumRealR[FFT_SIZE - k] = accumRealR[k]
                accumImagR[FFT_SIZE - k] = -accumImagR[k]
            }

            fft.ifft(accumRealL, accumImagL)
            fft.ifft(accumRealR, accumImagR)

            for (i in 0 until FFT_BLOCK_SIZE) {
                blockOutL[i] = accumRealL[i] + overlapL[i]
                overlapL[i] = accumRealL[FFT_BLOCK_SIZE + i]
                blockOutR[i] = accumRealR[i] + overlapR[i]
                overlapR[i] = accumRealR[FFT_BLOCK_SIZE + i]
            }

            fdlHead = (head + 1) % partitions
        }
    }

    private data class Selection(val irUri: String?, val preset: String, val sampleRate: Int)

    @Volatile
    private var engine: Engine = presetEngine(PRESET_STUDIO_MASTER, 44100)

    private var selection: Selection? = null

    @Volatile
    var mixRatio: Float = 1.0f
        private set

    val activeIrTapCount: Int
        get() = engine.taps

    fun reset() {
        engine.reset()
    }

    fun setMix(mix: Float) {
        mixRatio = mix.coerceIn(0f, 1f)
    }

    /**
     * Makes the given preset or impulse file the active one. Does nothing if it already is, so changing
     * another setting does not interrupt the sound. Files are read in the background, never on the caller's
     * thread; until one is ready the previous impulse keeps playing.
     */
    fun select(context: Context?, irUri: String?, preset: String, sampleRate: Int, mix: Float) {
        setMix(mix)
        val wanted = Selection(irUri?.takeIf { it.isNotBlank() && context != null }, preset, sampleRate)
        synchronized(this) {
            if (wanted == selection) return
            selection = wanted
            if (wanted.irUri == null || context == null) {
                engine = presetEngine(preset, sampleRate)
                return
            }
        }
        loader.execute {
            val next = runCatching { fileEngine(context!!, wanted.irUri!!, sampleRate) }.getOrNull()
                ?: presetEngine(preset, sampleRate)
            synchronized(this) { if (selection == wanted) engine = next }
        }
    }

    fun loadCustomImpulse(leftIr: FloatArray, rightIr: FloatArray = leftIr, mix: Float = this.mixRatio) {
        setMix(mix)
        synchronized(this) {
            selection = null
            engine = impulseEngine(leftIr, rightIr)
        }
    }

    fun loadPreset(name: String, sampleRate: Int) {
        synchronized(this) {
            selection = null
            engine = presetEngine(name, sampleRate)
        }
    }

    var outLeft: Float = 0.0f
        private set
    var outRight: Float = 0.0f
        private set

    fun process(left: Float, right: Float, crossChannel: Float) {
        val e = engine
        e.process(left, right)
        val mix = mixRatio
        val mixedL = e.dryL * (1f - mix) + e.wetL * mix
        val mixedR = e.dryR * (1f - mix) + e.wetR * mix
        val cc = crossChannel.coerceIn(0f, 1f)
        outLeft = mixedL * (1.0f - cc) + mixedR * cc
        outRight = mixedR * (1.0f - cc) + mixedL * cc
    }
}
