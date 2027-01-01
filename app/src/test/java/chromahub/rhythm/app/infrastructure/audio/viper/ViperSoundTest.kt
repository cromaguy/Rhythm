/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.audio.viper

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import chromahub.rhythm.app.infrastructure.audio.viper.dsp.FastConvolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** What ViPER does to known signals, at the rates music is really played at. */
class ViperSoundTest {
    private val rates = listOf(44100, 96000)
    private val base = ViperMasterConfig(masterEnabled = true, masterGate = MasterGateConfig(limiterEnabled = false))

    private fun processor(config: ViperMasterConfig, rate: Int) = ViperAudioProcessor().apply {
        updateConfig(config)
        configure(AudioProcessor.AudioFormat(rate, 2, C.ENCODING_PCM_FLOAT))
    }

    private fun ViperAudioProcessor.play(input: DoubleArray): DoubleArray {
        val output = DoubleArray(input.size)
        var at = 0
        while (at < input.size) {
            val n = min(2048, input.size - at)
            val block = input.copyOfRange(at, at + n)
            processDoubleSamples(block, n)
            block.copyInto(output, at)
            at += n
        }
        return output
    }

    private fun sine(hz: Double, level: Double, rate: Int, seconds: Double = 1.5) =
        DoubleArray((rate * seconds).toInt() * 2) { level * sin(2 * PI * hz * (it / 2) / rate) }

    /** Level of [hz] in the last half second, left channel. */
    private fun level(sound: DoubleArray, hz: Double, rate: Int): Double {
        val n = rate / 2
        val start = sound.size / 2 - n
        var c = 0.0
        var s = 0.0
        for (i in 0 until n) {
            c += sound[(start + i) * 2] * cos(2 * PI * hz * i / rate)
            s += sound[(start + i) * 2] * sin(2 * PI * hz * i / rate)
        }
        return 2 * hypot(c, s) / n
    }

    private fun rms(sound: DoubleArray, rate: Int): Double {
        val n = rate / 2
        val start = sound.size / 2 - n
        return sqrt((0 until n).sumOf { sound[(start + it) * 2] * sound[(start + it) * 2] } / n)
    }

    /** Share of everything that is not [hz]. */
    private fun distortion(sound: DoubleArray, hz: Double, rate: Int): Double {
        val tone = level(sound, hz, rate) / sqrt(2.0)
        val all = rms(sound, rate)
        return sqrt(max(0.0, all * all - tone * tone)) / tone
    }

    private fun db(ratio: Double) = 20 * log10(ratio)

    private fun gainDb(config: ViperMasterConfig, hz: Double, rate: Int) =
        db(level(processor(config, rate).play(sine(hz, .1, rate)), hz, rate) / .1)

    @Test
    fun `neutral stereo imager and multiband leave every frequency alone`() {
        val imager = base.copy(stereoImager = StereoImagerConfig(true, 1f, 1f, 1f))
        val multiband = base.copy(
            multibandCompressor = MultibandCompressorConfig(enabled = true, bandEnables = List(5) { false })
        )
        for (rate in rates) for (hz in listOf(40.0, 120.0, 250.0, 500.0, 1000.0, 4000.0, 8000.0, 12000.0)) {
            assertEquals("imager $hz Hz at $rate", 0.0, gainDb(imager, hz, rate), .1)
            assertEquals("multiband $hz Hz at $rate", 0.0, gainDb(multiband, hz, rate), .1)
        }
    }

    @Test
    fun `multiband compressor keeps bass clean`() {
        val config = base.copy(multibandCompressor = MultibandCompressorConfig(enabled = true))
        for (rate in rates) for (hz in listOf(40.0, 60.0)) {
            val share = distortion(processor(config, rate).play(sine(hz, .6, rate)), hz, rate)
            assertTrue("$hz Hz at $rate: $share", share < .01)
        }
    }

    @Test
    fun `limiter holds its ceiling without bending loud bass`() {
        val config = ViperMasterConfig(masterEnabled = true, masterGate = MasterGateConfig(outputVolumeDb = 6f))
        val ceiling = Math.pow(10.0, -.5 / 20)
        for (rate in rates) {
            val sound = processor(config, rate).play(sine(40.0, .98, rate))
            assertTrue("peak ${sound.maxOf { abs(it) }}", sound.maxOf { abs(it) } <= ceiling + 1e-5)
            assertTrue(distortion(sound, 40.0, rate) < .001)
        }
    }

    @Test
    fun `quiet sound passes the limiter unchanged`() {
        val input = sine(60.0, .9, 96000, .5)
        val sound = processor(ViperMasterConfig(masterEnabled = true), 96000).play(input)
        for (i in input.indices) assertEquals(input[i], sound[i], 1e-6)
    }

    @Test
    fun `sound passes unchanged again once a loud passage is over`() {
        for (rate in rates + 192000) {
            val input = sine(60.0, 1.5, rate, .5) + sine(1000.0, .3, rate, 3.0)
            val sound = processor(ViperMasterConfig(masterEnabled = true), rate).play(input)
            assertTrue("the limiter has to have worked", sound.maxOf { abs(it) } < 1.0)
            for (i in input.size - rate until input.size) assertEquals("at $rate", input[i], sound[i], 1e-6)
        }
    }

    @Test
    fun `reverb lasts as long at every sample rate`() {
        val config = base.copy(reverberation = ReverberationConfig(true, roomSize = .8f, damp = 0f, wet = 1f, dry = 0f))
        fun seconds(rate: Int): Double {
            val click = DoubleArray(rate * 4).also { it[0] = 1.0; it[1] = 1.0 }
            val sound = processor(config, rate).play(click)
            val total = sound.sumOf { it * it }
            var sum = 0.0
            return sound.indexOfFirst { sum += it * it; total - sum < total * 1e-6 } / 2.0 / rate
        }
        assertEquals(seconds(44100), seconds(96000), .03)
    }

    @Test
    fun `nothing of the old place is heard after a seek`() {
        val config = base.copy(
            multibandCompressor = MultibandCompressorConfig(enabled = true),
            stereoImager = StereoImagerConfig(true),
            cureCrossfeed = CureCrossfeedConfig(true),
            diffSurround = DiffSurroundConfig(true),
            speakerOpt = SpeakerOptConfig(true),
            reverberation = ReverberationConfig(true)
        )
        val viper = processor(config, 96000)
        viper.play(sine(50.0, .9, 96000, .2))
        viper.flush()
        assertEquals(0.0, viper.play(DoubleArray(8192)).maxOf { abs(it) }, 0.0)
    }

    @Test
    fun `changing another setting does not interrupt the convolver`() {
        val config = base.copy(convolver = ConvolverConfig(true, FastConvolver.PRESET_STUDIO_MASTER))
        val rate = 96000
        val input = sine(100.0, .5, rate, .5)
        val steady = processor(config, rate).play(input)
        val viper = processor(config, rate)
        val half = 2048 * 20 + 480
        val first = viper.play(input.copyOf(half))
        viper.updateConfig(config.copy(viperClarity = ViperClarityConfig(false, 1, 5f)))
        val sound = first + viper.play(input.copyOfRange(half, input.size))
        for (i in sound.indices) assertEquals(steady[i], sound[i], 1e-6)
    }

    @Test
    fun `half mixed impulse does not cancel frequencies`() {
        val passThrough = FloatArray(1000).also { it[0] = 1f }
        for (hz in listOf(100.0, 187.5, 562.5, 1000.0)) {
            val convolver = FastConvolver().apply { loadCustomImpulse(passThrough, passThrough, .5f) }
            val sound = sine(hz, .5, 96000)
            for (i in 0 until sound.size / 2) {
                convolver.process(sound[2 * i].toFloat(), sound[2 * i + 1].toFloat(), 0f)
                sound[2 * i] = convolver.outLeft.toDouble()
            }
            assertEquals("$hz Hz", 0.0, db(level(sound, hz, 96000) / .5), .05)
        }
    }

    @Test
    fun `long impulse gives the same sound as adding up every tap`() {
        val random = java.util.Random(3)
        val ir = FloatArray(700) { (random.nextGaussian() * .05).toFloat() }
        val input = FloatArray(3000) { (random.nextGaussian() * .2).toFloat() }
        val convolver = FastConvolver().apply { loadCustomImpulse(ir, ir, 1f) }
        for (n in input.indices) {
            convolver.process(input[n], -input[n], 0f)
            val late = n - FastConvolver.FFT_BLOCK_SIZE
            var expected = 0.0
            for (k in ir.indices) if (late - k >= 0) expected += input[late - k] * ir[k]
            assertEquals(expected, convolver.outLeft.toDouble(), 1e-5)
            assertEquals(-expected, convolver.outRight.toDouble(), 1e-5)
        }
    }

    @Test
    fun `impulse keeps its tone and gain at another sample rate`() {
        val from = 44100
        val ir = FloatArray(400) { ((if (it == 0) .5 else 0.0) + .1 * Math.exp(-it / 60.0) * cos(2 * PI * 900.0 * it / from)).toFloat() }
        fun response(h: FloatArray, hz: Double, rate: Int): Double {
            var c = 0.0
            var s = 0.0
            for (i in h.indices) { c += h[i] * cos(2 * PI * hz * i / rate); s += h[i] * sin(2 * PI * hz * i / rate) }
            return hypot(c, s)
        }
        for (to in listOf(48000, 96000)) {
            val moved = FastConvolver.resample(ir, from, to)
            val lead = FastConvolver.resampleLead(from, to)
            assertEquals(ir.size * to.toDouble() / from, moved.size - 2.0 * lead, 1.0)
            assertEquals(lead, moved.indices.maxBy { abs(moved[it]) })
            for (hz in listOf(60.0, 900.0, 3000.0)) {
                assertEquals("$hz Hz to $to", 0.0, db(response(moved, hz, to) / response(ir, hz, from)), .1)
            }
        }
    }

    @Test
    fun `switching impulses while sound plays never fails`() {
        val convolver = FastConvolver()
        val stop = AtomicBoolean()
        val switcher = Thread {
            var turn = 0
            while (!stop.get()) when (turn++ % 3) {
                0 -> convolver.loadCustomImpulse(FloatArray(8000) { .001f })
                1 -> convolver.loadCustomImpulse(FloatArray(30) { .01f })
                else -> convolver.loadPreset(FastConvolver.PRESET_WARM_TUBE, 96000)
            }
        }
        switcher.start()
        try {
            val end = System.nanoTime() + 500_000_000L
            while (System.nanoTime() < end) convolver.process(.1f, .1f, 0f)
        } finally {
            stop.set(true)
            switcher.join()
        }
    }

    @Test
    fun `loudness target is met`() {
        val random = java.util.Random(1)
        for (rate in rates) {
            val noise = DoubleArray(rate * 2 * 8) { random.nextGaussian() * .05 }
            val config = base.copy(lufs = LufsConfig(true, -14f, 15f, 1))
            assertEquals(-14.0, db(rms(processor(config, rate).play(noise), rate)), 1.0)
        }
    }
}
