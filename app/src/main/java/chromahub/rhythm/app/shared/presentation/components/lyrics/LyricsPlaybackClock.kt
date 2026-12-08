/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay

@Stable
internal class LyricsPlaybackClock internal constructor(
    private val timeMs: MutableLongState,
) {
    val value: Long get() = timeMs.longValue
}

internal class LyricsClockCore(initialMs: Long) {

    private var anchorMediaMs = initialMs.toDouble()
    private var anchorFrameNs = Long.MIN_VALUE
    private var lastTargetMs = Long.MIN_VALUE
    private var lastTargetChangeFrameNs = Long.MIN_VALUE
    private var lastValueMs = initialMs

    private var rewindCandidateStartNs = Long.MIN_VALUE

    private var softHoldActive = false

    private var hardSeekStartNs = Long.MIN_VALUE

    private var lastPausedTargetMs = Long.MIN_VALUE

    private val jitterFloorMs = 750.0

    private val seekThresholdMs = 2_000.0

    private val seekConfirmMs = 300L

    private val stallFreezeAfterMs = 2_000.0

    fun value(): Long = lastValueMs

    fun onFrame(targetMs: Long, frameNs: Long, playing: Boolean): Long {
        val target = targetMs.coerceAtLeast(0L)

        if (!playing) {
            onPausedSample(target, frameNs)
            return lastValueMs
        }

        if (anchorFrameNs == Long.MIN_VALUE) {
            val start = maxOf(target, lastValueMs)
            anchorMediaMs = start.toDouble()
            anchorFrameNs = frameNs
            lastTargetMs = target
            lastTargetChangeFrameNs = frameNs
            lastValueMs = start
            lastPausedTargetMs = Long.MIN_VALUE
            clearRewindCandidate()
            return lastValueMs
        }

        val predictedMs = anchorMediaMs + (frameNs - anchorFrameNs) / 1_000_000.0
        val newTarget = target != lastTargetMs
        if (newTarget) {
            lastTargetMs = target
            lastTargetChangeFrameNs = frameNs
            lastPausedTargetMs = Long.MIN_VALUE
        }

        if (softHoldActive) {
            if (target >= lastValueMs) {
                softHoldActive = false
                anchorMediaMs = target.toDouble()
                anchorFrameNs = frameNs
                lastValueMs = target
            } else {
                return lastValueMs
            }
        } else if (hardSeekStartNs != Long.MIN_VALUE) {
            if (target >= lastValueMs) {
                hardSeekStartNs = Long.MIN_VALUE
                anchorMediaMs = target.toDouble()
                anchorFrameNs = frameNs
                lastValueMs = target
            } else if (frameNs - hardSeekStartNs >= seekConfirmMs * 1_000_000L) {
                lastValueMs = target
                anchorMediaMs = target.toDouble()
                anchorFrameNs = frameNs
                lastTargetChangeFrameNs = frameNs
                hardSeekStartNs = Long.MIN_VALUE
                return lastValueMs
            } else {
                return lastValueMs
            }
        } else if (newTarget) {
            val behindMs = predictedMs - target
            when {
                target >= predictedMs -> {
                    if (target > predictedMs + seekThresholdMs) {
                        lastValueMs = target
                    }
                    anchorMediaMs = target.toDouble()
                    anchorFrameNs = frameNs
                }

                behindMs <= jitterFloorMs -> {
                }

                behindMs > seekThresholdMs -> {
                    hardSeekStartNs = frameNs
                    return lastValueMs
                }

                else -> {
                    softHoldActive = true
                    return lastValueMs
                }
            }
        }

        val targetAgeMs = (frameNs - lastTargetChangeFrameNs) / 1_000_000.0
        if (targetAgeMs > stallFreezeAfterMs) {
            return lastValueMs
        }

        val value = (anchorMediaMs + (frameNs - anchorFrameNs) / 1_000_000.0)
            .coerceAtLeast(lastValueMs.toDouble())
            .coerceAtLeast(0.0)
        lastValueMs = value.toLong()
        return lastValueMs
    }

    private fun onPausedSample(target: Long, frameNs: Long) {
        if (target >= lastValueMs) {
            lastValueMs = target
            anchorMediaMs = target.toDouble()
            anchorFrameNs = frameNs
            lastTargetMs = target
            lastTargetChangeFrameNs = frameNs
            lastPausedTargetMs = target
            clearRewindCandidate()
            return
        }

        val changed = lastPausedTargetMs != Long.MIN_VALUE && lastPausedTargetMs != target
        lastPausedTargetMs = target

        if (lastValueMs - target <= jitterFloorMs) {
            return
        }

        if (!changed) {
            if (rewindCandidateStartNs == Long.MIN_VALUE) return
        } else {
            rewindCandidateStartNs = frameNs
        }

        if (frameNs - rewindCandidateStartNs >= seekConfirmMs * 1_000_000L) {
            lastValueMs = target
            anchorMediaMs = target.toDouble()
            anchorFrameNs = frameNs
            lastTargetMs = target
            lastTargetChangeFrameNs = frameNs
            clearRewindCandidate()
        }
    }

    private fun clearRewindCandidate() {
        rewindCandidateStartNs = Long.MIN_VALUE
    }
}

@Composable
internal fun rememberLyricsPlaybackClock(
    positionMs: Long,
    isPlaying: Boolean,
    syncOffsetMs: Long = 0L,
    resetKey: Any? = null,
    positionProvider: (() -> Long)? = null,
): LyricsPlaybackClock {
    val clockState = remember(resetKey) { mutableLongStateOf(positionMs + syncOffsetMs) }
    val latestPosition = rememberUpdatedState(positionMs)
    val latestOffset = rememberUpdatedState(syncOffsetMs)
    val latestProvider = rememberUpdatedState(positionProvider)

    LaunchedEffect(clockState, isPlaying, resetKey) {
        val core = LyricsClockCore(clockState.longValue)
        Log.d("LyricsClock", "start playing=$isPlaying initial=${clockState.longValue}")
        var lastLoggedTarget = Long.MIN_VALUE
        var lastLoggedNs = 0L
        var framesSinceLog = 0
        var lastLoggedValue = clockState.longValue
        while (true) {
            if (isPlaying) {
                withFrameNanos { frameNs ->
                    val target = (latestProvider.value?.invoke() ?: latestPosition.value) +
                        latestOffset.value
                    val before = clockState.longValue
                    val next = core.onFrame(target, frameNs, playing = true)
                    framesSinceLog++
                    if (target != lastLoggedTarget) {
                        Log.d(
                            "LyricsClock",
                            "sample t=${frameNs / 1_000_000} target=$target value=$next " +
                                "prev=$before jump=${next - before} framesSinceLog=$framesSinceLog"
                        )
                        lastLoggedTarget = target
                    }
                    if (frameNs - lastLoggedNs >= 500_000_000L) {
                        Log.d(
                            "LyricsClock",
                            "summary t=${frameNs / 1_000_000} target=$target value=$next " +
                                "valueDelta=${next - lastLoggedValue} frames=$framesSinceLog"
                        )
                        lastLoggedNs = frameNs
                        framesSinceLog = 0
                        lastLoggedValue = next
                    }
                    if (next < before) {
                        Log.d(
                            "LyricsClock",
                            "rewind t=${frameNs / 1_000_000} target=$target " +
                                "prev=$before value=$next"
                        )
                    }
                    if (next != clockState.longValue) {
                        clockState.longValue = next
                    }
                }
            } else {
                val target = (latestProvider.value?.invoke() ?: latestPosition.value) +
                    latestOffset.value
                val before = clockState.longValue
                val next = core.onFrame(target, System.nanoTime(), playing = false)
                if (next < before) {
                    Log.d(
                        "LyricsClock",
                        "paused-rewind target=$target prev=$before value=$next"
                    )
                }
                if (next != clockState.longValue) {
                    clockState.longValue = next
                }
                delay(100L)
            }
        }
    }

    return remember(clockState) { LyricsPlaybackClock(clockState) }
}
