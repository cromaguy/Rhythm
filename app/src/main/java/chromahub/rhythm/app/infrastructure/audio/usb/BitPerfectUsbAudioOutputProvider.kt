/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.audio.usb

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.Clock
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioOutput
import androidx.media3.exoplayer.audio.AudioOutputProvider
import androidx.media3.exoplayer.audio.AudioOutputProvider.FormatConfig
import androidx.media3.exoplayer.audio.AudioOutputProvider.OutputConfig
import androidx.media3.exoplayer.audio.AudioTrackAudioOutputProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import android.media.AudioAttributes as PlatformAudioAttributes

data class BitPerfectUsbStatus(
    val deviceName: String,
    val sampleRateHz: Int,
    val channelCount: Int,
    val encoding: Int
)

internal typealias MixerFormat = UsbMixerCandidate

/**
 * Selects the index in [offered] of the bit-perfect mixer format that carries PCM in
 * [pipelineEncoding] at [sampleRate] and [channelCount] without altering sample values, or -1.
 */
internal fun selectBitPerfectMixerFormat(
    offered: List<MixerFormat>,
    sampleRate: Int,
    channelCount: Int,
    pipelineEncoding: Int
): Int = UsbBitPerfectPolicy.selectBitPerfectMixerIndex(
    offered = offered,
    sampleRateHz = sampleRate,
    channelCount = channelCount,
    pcmEncoding = pipelineEncoding
)

/**
 * Negotiates Android 14+ (API 34+) `MIXER_BEHAVIOR_BIT_PERFECT` USB DAC mixer attributes when a
 * connected USB DAC advertises a compatible rate/channel mixer, transparently widening 16-bit or
 * Float32 PCM containers via [PcmWideningAudioOutput] when the DAC demands 24/32-bit integers.
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@OptIn(UnstableApi::class)
class BitPerfectUsbAudioOutputProvider(
    context: Context,
    private val delegate: AudioOutputProvider = AudioTrackAudioOutputProvider.Builder(context).build(),
    private val isEnabled: () -> Boolean = { true }
) : AudioOutputProvider {

    companion object {
        private const val TAG = "BitPerfectUsb"
        private const val MAX_PLANS = 8
        private val mixerLock = Any()
        private var currentOwner: BitPerfectUsbAudioOutputProvider? = null
        private val _activeStatus = MutableStateFlow<BitPerfectUsbStatus?>(null)
        val activeStatus: StateFlow<BitPerfectUsbStatus?> = _activeStatus.asStateFlow()

        internal fun clearActiveStatus() {
            synchronized(mixerLock) {
                currentOwner = null
                _activeStatus.value = null
            }
        }
    }

    private class Plan(
        val device: AudioDeviceInfo,
        val attributes: PlatformAudioAttributes,
        val mixer: AudioMixerAttributes,
        val outputConfig: OutputConfig
    )

    private class AppliedMixer(val device: AudioDeviceInfo, val attributes: PlatformAudioAttributes)

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val plans = HashMap<OutputConfig, Plan>()
    private var appliedMixer: AppliedMixer? = null

    override fun getFormatSupport(formatConfig: FormatConfig): AudioOutputProvider.FormatSupport {
        val baseSupport = delegate.getFormatSupport(formatConfig)
        if (!isEnabled() || baseSupport.supportLevel != AudioOutputProvider.FORMAT_UNSUPPORTED) {
            return baseSupport
        }
        val format = formatConfig.format
        if (formatConfig.enableOffload || formatConfig.enableTunneling || format.sampleMimeType != MimeTypes.AUDIO_RAW) {
            return baseSupport
        }
        val (_, mixer) = findMatchingBitPerfectMixer(formatConfig, formatConfig.audioAttributes.platformAudioAttributes)
            ?: return baseSupport
        val mixerEncoding = mixer.format.encoding
        return if (mixerEncoding == format.pcmEncoding) {
            baseSupport
        } else {
            delegate.getFormatSupport(formatConfig.withPcmEncoding(mixerEncoding, enableHighRes = true))
        }
    }

    override fun getOutputConfig(formatConfig: FormatConfig): OutputConfig {
        val config = delegate.getOutputConfig(formatConfig)
        if (!isEnabled()) return config
        return try {
            planBitPerfectOutput(formatConfig, config)
        } catch (e: Exception) {
            Log.w(TAG, "Bit-perfect USB mixer setup failed; falling back to standard AudioTrack", e)
            config
        }
    }

    private fun resolveTargetUsbDevice(
        formatConfig: FormatConfig,
        attributes: PlatformAudioAttributes
    ): AudioDeviceInfo? {
        val preferredDevice = formatConfig.preferredDevice
        return if (preferredDevice != null) {
            preferredDevice.takeIf { UsbBitPerfectPolicy.isUsbOutputDeviceType(it.type) }
        } else {
            audioManager?.getAudioDevicesForAttributes(attributes)
                ?.firstOrNull { UsbBitPerfectPolicy.isUsbOutputDeviceType(it.type) }
        }
    }

    private fun findMatchingBitPerfectMixer(
        formatConfig: FormatConfig,
        attributes: PlatformAudioAttributes
    ): Pair<AudioDeviceInfo, AudioMixerAttributes>? {
        val device = resolveTargetUsbDevice(formatConfig, attributes) ?: return null
        val offered = runCatching { audioManager?.getSupportedMixerAttributes(device) }.getOrNull() ?: return null
        val format = formatConfig.format
        val index = UsbBitPerfectPolicy.selectBitPerfectMixerIndex(
            offered = offered.map { it.toMixerFormat() },
            sampleRateHz = format.sampleRate,
            channelCount = format.channelCount,
            pcmEncoding = format.pcmEncoding
        )
        return if (index >= 0) device to offered[index] else null
    }

    private fun planBitPerfectOutput(formatConfig: FormatConfig, config: OutputConfig): OutputConfig {
        val format = formatConfig.format
        if (config.isOffload || config.isTunneling || format.sampleMimeType != MimeTypes.AUDIO_RAW) return config

        val attributes = formatConfig.audioAttributes.platformAudioAttributes
        val (device, mixer) = findMatchingBitPerfectMixer(formatConfig, attributes) ?: return config
        val mixerEncoding = mixer.format.encoding
        if (plans.size >= MAX_PLANS) plans.clear()
        if (mixerEncoding == format.pcmEncoding) {
            plans[config] = Plan(device, attributes, mixer, config)
            return config
        }

        val widened = delegate.getOutputConfig(formatConfig.withPcmEncoding(mixerEncoding))
        if (widened.encoding != mixerEncoding) {
            Log.w(TAG, "Widened config encoding ${widened.encoding} did not match USB mixer encoding $mixerEncoding; falling back")
            return config
        }
        val channelCount = format.channelCount.coerceAtLeast(1)
        val widenedFrameBytes = channelCount * PcmWideningAudioOutput.bytesPerSample(mixerEncoding)
        val sinkFrameBytes = channelCount * PcmWideningAudioOutput.bytesPerSample(format.pcmEncoding)
        val sinkBufferSize = (widened.bufferSize / widenedFrameBytes) * sinkFrameBytes
        val forSink = widened.buildUpon()
            .setEncoding(format.pcmEncoding)
            .setBufferSize(sinkBufferSize)
            .build()
        plans[forSink] = Plan(device, attributes, mixer, widened)
        return forSink
    }

    override fun getAudioOutput(config: OutputConfig): AudioOutput {
        val plan = plans[config]
        if (plan == null || !isEnabled()) {
            clearPreferredMixer()
            return delegate.getAudioOutput(config)
        }
        if (!applyPreferredMixer(plan)) {
            clearPreferredMixer()
            return delegate.getAudioOutput(config)
        }
        val output = delegate.getAudioOutput(plan.outputConfig)
        return if (plan.outputConfig.encoding == config.encoding) {
            output
        } else {
            PcmWideningAudioOutput(output, config.encoding, plan.outputConfig.encoding)
        }
    }

    override fun addListener(listener: AudioOutputProvider.Listener) = delegate.addListener(listener)

    override fun removeListener(listener: AudioOutputProvider.Listener) = delegate.removeListener(listener)

    override fun setClock(clock: Clock) = delegate.setClock(clock)

    override fun release() {
        clearPreferredMixer()
        plans.clear()
        delegate.release()
    }

    private fun applyPreferredMixer(plan: Plan): Boolean {
        synchronized(mixerLock) {
            return try {
                val mgr = audioManager ?: return false
                val previous = appliedMixer
                if (previous != null && previous.device.id != plan.device.id && currentOwner === this) {
                    try {
                        mgr.clearPreferredMixerAttributes(previous.attributes, previous.device)
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to clear previous USB mixer attributes", e)
                    }
                    appliedMixer = null
                }
                val current = mgr.getPreferredMixerAttributes(plan.attributes, plan.device)
                if (current != plan.mixer) {
                    val applied = mgr.setPreferredMixerAttributes(plan.attributes, plan.device, plan.mixer)
                    Log.i(TAG, "Preferred mixer on ${plan.device.productName} -> ${plan.mixer.toMixerFormat()}: $applied")
                    if (!applied) return false
                }
                appliedMixer = AppliedMixer(plan.device, plan.attributes)
                currentOwner = this
                _activeStatus.value = BitPerfectUsbStatus(
                    deviceName = plan.device.productName?.toString().orEmpty(),
                    sampleRateHz = plan.mixer.format.sampleRate,
                    channelCount = plan.mixer.format.channelCount,
                    encoding = plan.mixer.format.encoding
                )
                true
            } catch (e: Exception) {
                Log.w(TAG, "Failed to apply bit-perfect USB mixer attributes", e)
                false
            }
        }
    }

    private fun clearPreferredMixer() {
        synchronized(mixerLock) {
            val applied = appliedMixer ?: return
            appliedMixer = null
            if (currentOwner !== this) return
            currentOwner = null
            _activeStatus.value = null
            try {
                audioManager?.clearPreferredMixerAttributes(applied.attributes, applied.device)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear preferred USB mixer attributes", e)
            }
        }
    }

    private fun AudioMixerAttributes.toMixerFormat() = UsbMixerCandidate(
        encoding = format.encoding,
        sampleRateHz = format.sampleRate,
        channelCount = format.channelCount,
        bitPerfect = mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT
    )

    private fun FormatConfig.withPcmEncoding(
        encoding: Int,
        enableHighRes: Boolean = enableHighResolutionPcmOutput
    ): FormatConfig =
        FormatConfig.Builder(format.buildUpon().setPcmEncoding(encoding).build())
            .setAudioAttributes(audioAttributes)
            .setPreferredDevice(preferredDevice)
            .setEnableHighResolutionPcmOutput(enableHighRes)
            .setEnablePlaybackParameters(enablePlaybackParameters)
            .setEnableOffload(false)
            .setAudioSessionId(audioSessionId)
            .setVirtualDeviceId(virtualDeviceId)
            .setEnableTunneling(false)
            .setPreferredBufferSize(preferredBufferSize)
            .build()
}
