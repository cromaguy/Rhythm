/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.audio.usb

import androidx.media3.common.C
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsbBitPerfectPolicyTest {

    @Test
    fun selectBitPerfectMixerIndex_neverGuessesFallbackBeforeFormatNegotiation() {
        val offeredWith48kFirst = listOf(
            UsbMixerCandidate(C.ENCODING_PCM_16BIT, 48_000, 2, bitPerfect = true),
            UsbMixerCandidate(C.ENCODING_PCM_24BIT, 44_100, 2, bitPerfect = true)
        )

        assertEquals(
            -1,
            UsbBitPerfectPolicy.selectBitPerfectMixerIndex(
                offered = offeredWith48kFirst,
                sampleRateHz = 0,
                channelCount = 2,
                pcmEncoding = C.ENCODING_PCM_16BIT
            )
        )
        assertEquals(
            -1,
            UsbBitPerfectPolicy.selectBitPerfectMixerIndex(
                offered = offeredWith48kFirst,
                sampleRateHz = 44_100,
                channelCount = 0,
                pcmEncoding = C.ENCODING_PCM_16BIT
            )
        )
        assertEquals(
            -1,
            UsbBitPerfectPolicy.selectBitPerfectMixerIndex(
                offered = offeredWith48kFirst,
                sampleRateHz = 44_100,
                channelCount = 2,
                pcmEncoding = C.ENCODING_INVALID
            )
        )
        assertEquals(
            1,
            UsbBitPerfectPolicy.selectBitPerfectMixerIndex(
                offered = offeredWith48kFirst,
                sampleRateHz = 44_100,
                channelCount = 2,
                pcmEncoding = C.ENCODING_PCM_16BIT
            )
        )
        assertEquals(
            -1,
            UsbBitPerfectPolicy.selectBitPerfectMixerIndex(
                offered = offeredWith48kFirst,
                sampleRateHz = 96_000,
                channelCount = 2,
                pcmEncoding = C.ENCODING_PCM_24BIT
            )
        )
    }

    @Test
    fun selectBitPerfectMixerIndex_ignoresNonBitPerfectAndPrefersExactEncoding() {
        val offered = listOf(
            UsbMixerCandidate(C.ENCODING_PCM_24BIT, 96_000, 2, bitPerfect = false),
            UsbMixerCandidate(C.ENCODING_PCM_32BIT, 96_000, 2, bitPerfect = true),
            UsbMixerCandidate(C.ENCODING_PCM_24BIT, 96_000, 2, bitPerfect = true)
        )

        assertEquals(
            2,
            UsbBitPerfectPolicy.selectBitPerfectMixerIndex(
                offered = offered,
                sampleRateHz = 96_000,
                channelCount = 2,
                pcmEncoding = C.ENCODING_PCM_24BIT
            )
        )
        assertEquals(
            1,
            UsbBitPerfectPolicy.selectBitPerfectMixerIndex(
                offered = offered,
                sampleRateHz = 96_000,
                channelCount = 2,
                pcmEncoding = C.ENCODING_PCM_32BIT
            )
        )
    }

    @Test
    fun resolveEffectiveFloatOutputForEngine_preservesHighResPcmInBitPerfectMode() {
        assertTrue(
            UsbBitPerfectPolicy.resolveEffectiveFloatOutputForEngine(
                floatSettingEnabled = false,
                hiFiSupported = true,
                isBitPerfectRouting = true,
                requires16BitOnly = true
            )
        )
        assertFalse(
            UsbBitPerfectPolicy.resolveEffectiveFloatOutputForEngine(
                floatSettingEnabled = false,
                hiFiSupported = true,
                isBitPerfectRouting = false,
                requires16BitOnly = false
            )
        )
        assertFalse(
            UsbBitPerfectPolicy.resolveEffectiveFloatOutputForEngine(
                floatSettingEnabled = true,
                hiFiSupported = false,
                isBitPerfectRouting = true,
                requires16BitOnly = false
            )
        )
    }

    @Test
    fun selectUsbOutputDevice_prioritizesRoutedAndIncludesUsbAccessory() {
        val speaker = 2
        val usbAccessory = UsbBitPerfectPolicy.DEVICE_TYPE_USB_ACCESSORY
        val usbDac = UsbBitPerfectPolicy.DEVICE_TYPE_USB_DEVICE

        assertEquals(
            usbAccessory,
            UsbBitPerfectPolicy.selectUsbOutputDevice(
                routedDevices = listOf(speaker, usbAccessory),
                allOutputDevices = listOf(speaker, usbDac, usbAccessory),
                deviceTypeOf = { it }
            )
        )
        assertEquals(
            usbDac,
            UsbBitPerfectPolicy.selectUsbOutputDevice(
                routedDevices = listOf(speaker),
                allOutputDevices = listOf(speaker, usbDac),
                deviceTypeOf = { it }
            )
        )
    }

    @Test
    fun resolveVerifiedBitPerfectState_verifiesApiAndSampleRateMatch() {
        assertTrue(
            UsbBitPerfectPolicy.resolveVerifiedBitPerfectState(
                sdkInt = 34,
                bitPerfectRoutingRequested = true,
                isUsbOutput = true,
                activeUsbSampleRateHz = 44_100,
                trackSampleRateHz = 44_100
            )
        )
        assertFalse(
            UsbBitPerfectPolicy.resolveVerifiedBitPerfectState(
                sdkInt = 34,
                bitPerfectRoutingRequested = true,
                isUsbOutput = true,
                activeUsbSampleRateHz = 48_000,
                trackSampleRateHz = 44_100
            )
        )
        assertFalse(
            UsbBitPerfectPolicy.resolveVerifiedBitPerfectState(
                sdkInt = 34,
                bitPerfectRoutingRequested = true,
                isUsbOutput = true,
                activeUsbSampleRateHz = null,
                trackSampleRateHz = 44_100
            )
        )
        assertFalse(
            UsbBitPerfectPolicy.resolveVerifiedBitPerfectState(
                sdkInt = 33,
                bitPerfectRoutingRequested = true,
                isUsbOutput = true,
                activeUsbSampleRateHz = 44_100,
                trackSampleRateHz = 44_100
            )
        )
    }
}
