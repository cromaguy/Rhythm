/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.audio.usb

import androidx.media3.common.C

/**
 * Mixer profile descriptor decoupled from platform `AudioMixerAttributes` so USB bit-perfect
 * selection logic stays pure and unit-testable on the JVM.
 */
data class UsbMixerCandidate(
    val encoding: Int,
    val sampleRateHz: Int,
    val channelCount: Int,
    val bitPerfect: Boolean
)

/**
 * Pure domain rules for USB DAC detection, bit-perfect mixer profile selection, Hi-Res PCM
 * preservation, and verified bit-perfect status reporting.
 */
object UsbBitPerfectPolicy {
    // Stable android.media.AudioDeviceInfo constants kept literal so JVM tests avoid framework stubs.
    const val DEVICE_TYPE_USB_DEVICE = 11
    const val DEVICE_TYPE_USB_ACCESSORY = 12
    const val DEVICE_TYPE_USB_HEADSET = 22
    const val API_BIT_PERFECT_MIXER = 34

    fun isUsbOutputDeviceType(deviceType: Int): Boolean {
        return deviceType == DEVICE_TYPE_USB_DEVICE ||
            deviceType == DEVICE_TYPE_USB_ACCESSORY ||
            deviceType == DEVICE_TYPE_USB_HEADSET
    }

    /**
     * Picks the USB device from [routedDevices] if Android already routes media there, falling back
     * to the first USB output device in [allOutputDevices].
     */
    inline fun <T> selectUsbOutputDevice(
        routedDevices: Iterable<T>,
        allOutputDevices: Iterable<T>,
        deviceTypeOf: (T) -> Int
    ): T? {
        return routedDevices.firstOrNull { isUsbOutputDeviceType(deviceTypeOf(it)) }
            ?: allOutputDevices.firstOrNull { isUsbOutputDeviceType(deviceTypeOf(it)) }
    }

    /**
     * Selects the index in [offered] of a `MIXER_BEHAVIOR_BIT_PERFECT` profile that losslessly
     * carries [pcmEncoding] at exact [sampleRateHz] and [channelCount], or `-1` when none fits.
     *
     * Never guesses an arbitrary fallback index (such as index 0 / 48 kHz) before track format
     * parameters are valid.
     */
    fun selectBitPerfectMixerIndex(
        offered: List<UsbMixerCandidate>,
        sampleRateHz: Int,
        channelCount: Int,
        pcmEncoding: Int
    ): Int {
        if (sampleRateHz <= 0 || channelCount <= 0) return -1
        val preference = when (pcmEncoding) {
            C.ENCODING_PCM_16BIT -> listOf(C.ENCODING_PCM_16BIT, C.ENCODING_PCM_24BIT, C.ENCODING_PCM_32BIT)
            C.ENCODING_PCM_24BIT -> listOf(C.ENCODING_PCM_24BIT, C.ENCODING_PCM_32BIT)
            C.ENCODING_PCM_32BIT -> listOf(C.ENCODING_PCM_32BIT)
            C.ENCODING_PCM_FLOAT -> listOf(C.ENCODING_PCM_FLOAT, C.ENCODING_PCM_24BIT, C.ENCODING_PCM_32BIT)
            else -> emptyList()
        }
        for (encoding in preference) {
            val index = offered.indexOfFirst {
                it.bitPerfect &&
                    it.encoding == encoding &&
                    it.sampleRateHz == sampleRateHz &&
                    it.channelCount == channelCount
            }
            if (index >= 0) return index
        }
        return -1
    }

    /**
     * Computes `DefaultAudioSink`'s `enableFloatOutput` flag.
     *
     * Media3 `DefaultAudioSink` forces `ToInt16PcmAudioProcessor` whenever `enableFloatOutput` is
     * false, truncating 24/32-bit streams down to 16-bit before [BitPerfectUsbAudioOutputProvider]
     * can negotiate high-res USB mixers. Keeping high-res float enabled in bit-perfect routing
     * preserves 24/32-bit fidelity while leaving 16-bit PCM untouched at native 16-bit.
     */
    fun resolveEffectiveFloatOutputForEngine(
        floatSettingEnabled: Boolean,
        hiFiSupported: Boolean,
        isBitPerfectRouting: Boolean,
        requires16BitOnly: Boolean
    ): Boolean {
        if (!hiFiSupported) return false
        return (floatSettingEnabled || isBitPerfectRouting) && (isBitPerfectRouting || !requires16BitOnly)
    }

    /**
     * Returns whether bit-perfect USB Direct output is genuinely active for telemetry/UI reporting.
     * On API 34+, requires a confirmed [BitPerfectUsbStatus] matching [trackSampleRateHz].
     */
    fun resolveVerifiedBitPerfectState(
        sdkInt: Int,
        bitPerfectRoutingRequested: Boolean,
        isUsbOutput: Boolean,
        activeUsbSampleRateHz: Int?,
        trackSampleRateHz: Int
    ): Boolean {
        if (!bitPerfectRoutingRequested || !isUsbOutput) return false
        if (sdkInt < API_BIT_PERFECT_MIXER) return false
        val usbRate = activeUsbSampleRateHz ?: return false
        if (usbRate <= 0) return false
        return trackSampleRateHz <= 0 || usbRate == trackSampleRateHz
    }
}
