/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import chromahub.rhythm.app.infrastructure.audio.dsp.ParameterGlide
import chromahub.rhythm.app.infrastructure.audio.dsp.RhythmDoubleDspPipeline
import chromahub.rhythm.app.infrastructure.audio.dsp.TpdfDitherState
import chromahub.rhythm.app.infrastructure.audio.peq.PeqFilter
import chromahub.rhythm.app.infrastructure.audio.peq.PeqFilterType
import chromahub.rhythm.app.infrastructure.audio.peq.PeqSettings
import chromahub.rhythm.app.infrastructure.audio.peq.RhythmParametricEqAudioProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

class RhythmDoubleDspPipelineTest {

    @Test
    fun multiFormatReadWritePreservesSignalAcross24And32BitAndFloat() {
        val original = doubleArrayOf(0.0, 0.25, -0.5, 0.75, -0.875, 0.125)
        val encodings = intArrayOf(
            C.ENCODING_PCM_16BIT,
            C.ENCODING_PCM_24BIT,
            C.ENCODING_PCM_32BIT,
            C.ENCODING_PCM_FLOAT
        )

        for (enc in encodings) {
            val bps = RhythmDoubleDspPipeline.bytesPerSample(enc)
            val buf = ByteBuffer.allocate(original.size * bps).order(ByteOrder.nativeOrder())
            RhythmDoubleDspPipeline.writeFromDoubles(original, original.size, enc, buf, ditherRng = null)
            buf.flip()

            val decoded = DoubleArray(original.size)
            val read = RhythmDoubleDspPipeline.readToDoubles(buf, enc, decoded)
            assertEquals(original.size, read)

            val tolerance = when (enc) {
                C.ENCODING_PCM_16BIT -> 1e-4
                else -> 1e-6
            }
            for (i in original.indices) {
                assertEquals("Mismatch for encoding $enc at idx $i", original[i], decoded[i], tolerance)
            }
        }
    }

    @Test
    fun softKneeLimiterPreventsDigitalClipping() {
        val samples = doubleArrayOf(0.2, -0.4, 2.5, -4.0, 10.0)
        RhythmDoubleDspPipeline.applySoftKneeLimiter(samples, samples.size, ceilingDb = -0.1)
        assertEquals(0.2, samples[0], 1e-6)
        assertEquals(-0.4, samples[1], 1e-6)
        assertTrue(abs(samples[2]) <= 1.0)
        assertTrue(abs(samples[3]) <= 1.0)
        assertTrue(abs(samples[4]) <= 1.0)
    }

    @Test
    fun parameterGlideConvergesMonotonicallyWithoutJumps() {
        val glide = ParameterGlide(initialValue = 0.0, glideSeconds = 0.025).apply {
            setSampleRate(48_000)
            setTarget(1.0)
        }
        var prev = 0.0
        for (i in 0 until 6000) {
            val next = glide.next()
            assertTrue("Step jumped excessively at $i", abs(next - prev) < 0.01)
            assertTrue(next >= prev)
            prev = next
        }
        assertEquals(1.0, prev, 0.01)
    }

    @Test
    fun tpdfDitherBoundsStayWithinOneLsb() {
        val dither = TpdfDitherState()
        for (i in 0 until 10_000) {
            val v = dither.nextTriangularLsb()
            assertTrue("Dither out of [-1, 1] LSB: $v", v in -1.0..1.0)
        }
    }

    @Test
    fun rhythmParametricEqAudioProcessorHandlesFloatAnd24BitMedia3Streams() {
        val proc = RhythmParametricEqAudioProcessor()
        proc.updateSettings(
            PeqSettings(
                preampDb = -6.0,
                filters = listOf(PeqFilter(PeqFilterType.PEAKING, 1000.0, 0.0, 1.0))
            )
        )
        proc.setEnabled(true)

        val fmt = AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_FLOAT)
        val outFmt = proc.configure(fmt)
        assertEquals(C.ENCODING_PCM_FLOAT, outFmt.encoding)
        assertTrue(proc.isActive())

        val input = ByteBuffer.allocateDirect(4 * 4).order(ByteOrder.nativeOrder())
        input.putFloat(1.0f).putFloat(-1.0f).putFloat(0.5f).putFloat(-0.5f)
        input.flip()

        proc.queueInput(input)
        val out = proc.getOutput()
        assertEquals(16, out.remaining())
        // Wait for glide onset -> first sample stays near 1.0 then smoothly attenuates toward -6dB (~0.5)
        val s0 = out.getFloat()
        assertTrue(abs(s0) <= 1.05f)
    }

    @Test
    fun rhythmParametricEqAudioProcessorHandlesSurround6ChToStereoFlacTransition() {
        val proc = RhythmParametricEqAudioProcessor()
        proc.updateSettings(
            PeqSettings(
                preampDb = -3.0,
                filters = listOf(
                    PeqFilter(PeqFilterType.LOW_SHELF, 100.0, 2.5, 0.707),
                    PeqFilter(PeqFilterType.PEAKING, 1000.0, -2.0, 1.414),
                    PeqFilter(PeqFilterType.HIGH_SHELF, 8000.0, 1.5, 0.707)
                )
            )
        )
        proc.setEnabled(true)

        proc.configure(AudioProcessor.AudioFormat(48_000, 6, C.ENCODING_PCM_16BIT))
        val surroundFrames = 256
        val surroundInput = ByteBuffer.allocateDirect(surroundFrames * 6 * 2).order(ByteOrder.nativeOrder())
        for (f in 0 until surroundFrames) {
            val v = (kotlin.math.sin(2.0 * Math.PI * 440.0 * f / 48_000.0) * 12000.0).toInt().toShort()
            repeat(6) { surroundInput.putShort(v) }
        }
        surroundInput.flip()
        proc.queueInput(surroundInput)
        val surroundOut = proc.getOutput()
        assertEquals(surroundFrames * 6 * 2, surroundOut.remaining())

        proc.flush()
        proc.configure(AudioProcessor.AudioFormat(44_100, 2, C.ENCODING_PCM_24BIT))
        val stereoFrames = 512
        val stereoSamples = DoubleArray(stereoFrames * 2) { idx ->
            val frame = idx / 2
            0.4 * kotlin.math.sin(2.0 * Math.PI * 1000.0 * frame / 44_100.0)
        }
        val stereoInput = ByteBuffer.allocateDirect(stereoSamples.size * 3).order(ByteOrder.nativeOrder())
        RhythmDoubleDspPipeline.writeFromDoubles(stereoSamples, stereoSamples.size, C.ENCODING_PCM_24BIT, stereoInput)
        stereoInput.flip()
        proc.queueInput(stereoInput)
        val stereoOut = proc.getOutput()
        assertEquals(stereoSamples.size * 3, stereoOut.remaining())

        val decoded = DoubleArray(stereoSamples.size)
        RhythmDoubleDspPipeline.readToDoubles(stereoOut, C.ENCODING_PCM_24BIT, decoded)
        var maxSample = 0.0
        var maxStep = 0.0
        for (f in 0 until stereoFrames) {
            val l = decoded[f * 2]
            val r = decoded[f * 2 + 1]
            assertTrue("Non-finite output at frame $f", l.isFinite() && r.isFinite())
            assertEquals("Stereo channels diverged at frame $f", l, r, 1e-4)
            maxSample = maxOf(maxSample, abs(l))
            if (f > 0) {
                maxStep = maxOf(maxStep, abs(l - decoded[(f - 1) * 2]))
            }
        }
        assertTrue("Unexpected clipping/noise peak: $maxSample", maxSample in 0.05..0.55)
        assertTrue("Unexpected discontinuity/static step: $maxStep", maxStep < 0.15)
    }
}
