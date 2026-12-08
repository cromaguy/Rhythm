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

private const val RESYNC_THRESHOLD_MS = 350.0
private const val MIN_OBSERVED_RATE = 0.2
private const val MAX_OBSERVED_RATE = 5.0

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
        var anchorMediaMs = Double.NaN
        var anchorFrameNs = 0L
        var rate = 1.0
        var lastSampleMediaMs = Long.MIN_VALUE
        var lastSampleFrameNs = 0L

        while (true) {
            withFrameNanos { frameNs ->
                val target = latestPosition.value + latestOffset.value

                if (!latestPlaying.value) {
                    clockState.longValue = target
                    anchorMediaMs = Double.NaN
                    lastSampleMediaMs = Long.MIN_VALUE
                    return@withFrameNanos
                }

                if (anchorMediaMs.isNaN()) {
                    anchorMediaMs = target.toDouble()
                    anchorFrameNs = frameNs
                    lastSampleMediaMs = target
                    lastSampleFrameNs = frameNs
                    clockState.longValue = target
                    return@withFrameNanos
                }

                if (target != lastSampleMediaMs) {
                    val sampleDtMs = (frameNs - lastSampleFrameNs) / 1_000_000.0
                    if (sampleDtMs > 20.0) {
                        val measuredRate = (target - lastSampleMediaMs) / sampleDtMs
                        if (measuredRate in MIN_OBSERVED_RATE..MAX_OBSERVED_RATE) {
                            rate = rate * 0.6 + measuredRate * 0.4
                        }
                    }

                    val predicted = anchorMediaMs + (frameNs - anchorFrameNs) / 1_000_000.0 * rate
                    if (abs(target - predicted) > RESYNC_THRESHOLD_MS) {
                        anchorMediaMs = target.toDouble()
                        anchorFrameNs = frameNs
                        clockState.longValue = target
                    } else {
                        anchorMediaMs += target - predicted
                        anchorFrameNs = frameNs
                    }
                    lastSampleMediaMs = target
                    lastSampleFrameNs = frameNs
                }

                val next = (anchorMediaMs + (frameNs - anchorFrameNs) / 1_000_000.0 * rate).toLong()
                if (next > clockState.longValue) {
                    clockState.longValue = next
                }
            }
        }
    }

    return remember(clockState) { LyricsPlaybackClock(clockState) }
}
