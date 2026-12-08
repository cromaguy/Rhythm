/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import kotlin.math.abs

@Stable
internal class LyricsPlaybackClock internal constructor(
    private val timeMs: MutableLongState,
) {
    val value: Long get() = timeMs.longValue
}

internal class LyricsClockCore(initialMs: Long) {

    private var anchorMediaMs = initialMs.toDouble()
    private var anchorFrameNs = Long.MIN_VALUE
    private var lastTargetMs = initialMs
    private var lastValueMs = initialMs

    private val seekThresholdMs = 250.0

    private val maxLeadMs = 250.0

    private val maxCorrectionMs = 60.0

    fun value(): Long = lastValueMs

    fun onFrame(targetMs: Long, frameNs: Long, playing: Boolean): Long {
        if (!playing) {
            anchorMediaMs = targetMs.toDouble()
            anchorFrameNs = frameNs
            lastTargetMs = targetMs
            lastValueMs = targetMs
            return lastValueMs
        }

        if (anchorFrameNs == Long.MIN_VALUE) {
            anchorMediaMs = targetMs.toDouble()
            anchorFrameNs = frameNs
            lastTargetMs = targetMs
            lastValueMs = targetMs
            return lastValueMs
        }

        if (targetMs != lastTargetMs) {
            val predicted = anchorMediaMs + (frameNs - anchorFrameNs) / 1_000_000.0
            val error = targetMs - predicted
            val isSeek = targetMs < lastValueMs - seekThresholdMs ||
                targetMs - lastTargetMs > seekThresholdMs ||
                abs(error) > seekThresholdMs
            if (isSeek) {
                anchorMediaMs = targetMs.toDouble()
                anchorFrameNs = frameNs
                lastValueMs = targetMs.coerceAtLeast(0L)
            } else {
                anchorMediaMs += error.coerceIn(-maxCorrectionMs, maxCorrectionMs)
                anchorFrameNs = frameNs
            }
            lastTargetMs = targetMs
        }

        val elapsedMs = (frameNs - anchorFrameNs) / 1_000_000.0
        val predictedMs = anchorMediaMs + elapsedMs
        val clamped = predictedMs.coerceIn(targetMs - maxLeadMs, targetMs + maxLeadMs)
        val value = clamped.coerceAtLeast(lastValueMs.toDouble()).coerceAtLeast(0.0)
        lastValueMs = value.toLong()
        return lastValueMs
    }
}

@Composable
internal fun rememberLyricsPlaybackClock(
    positionMs: Long,
    isPlaying: Boolean,
    syncOffsetMs: Long = 0L,
    resetKey: Any? = null,
): LyricsPlaybackClock {
    val clockState = remember(resetKey) { mutableLongStateOf(positionMs + syncOffsetMs) }
    val latestPosition = rememberUpdatedState(positionMs)
    val latestPlaying = rememberUpdatedState(isPlaying)
    val latestOffset = rememberUpdatedState(syncOffsetMs)

    LaunchedEffect(resetKey) {
        clockState.longValue = latestPosition.value + latestOffset.value
    }

    LaunchedEffect(clockState) {
        val core = LyricsClockCore(clockState.longValue)
        while (true) {
            withFrameNanos { frameNs ->
                val target = latestPosition.value + latestOffset.value
                val next = core.onFrame(target, frameNs, latestPlaying.value)
                if (next != clockState.longValue) {
                    clockState.longValue = next
                }
            }
        }
    }

    return remember(clockState) { LyricsPlaybackClock(clockState) }
}
