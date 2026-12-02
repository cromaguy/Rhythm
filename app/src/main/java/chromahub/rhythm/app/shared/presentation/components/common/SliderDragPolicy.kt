/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.common

import android.view.View
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils
import kotlin.math.roundToInt

/**
 * Pure math and state synchronization helpers for horizontal seek bars and Material 3 sliders.
 */
internal object SliderDragPolicy {

    fun coerceSliderValue(
        value: Float,
        valueRange: ClosedFloatingPointRange<Float>
    ): Float {
        if (!value.isFinite()) return valueRange.start
        return value.coerceIn(valueRange.start, valueRange.endInclusive)
    }

    fun normalizedFractionForX(
        rawX: Float,
        widthPx: Float,
        edgePaddingPx: Float = 0f
    ): Float {
        if (!rawX.isFinite() || !widthPx.isFinite() || widthPx <= 0f) return 0f
        val safePadding = if (edgePaddingPx.isFinite()) {
            edgePaddingPx.coerceIn(0f, widthPx / 2f)
        } else {
            0f
        }
        val trackStart = safePadding
        val trackEnd = widthPx - safePadding
        val trackWidth = (trackEnd - trackStart).coerceAtLeast(1f)
        return ((rawX - trackStart) / trackWidth).coerceIn(0f, 1f)
    }

    fun valueForX(
        rawX: Float,
        widthPx: Float,
        edgePaddingPx: Float,
        valueRange: ClosedFloatingPointRange<Float>
    ): Float {
        val normalized = normalizedFractionForX(
            rawX = rawX,
            widthPx = widthPx,
            edgePaddingPx = edgePaddingPx
        )
        return valueRange.start + normalized * (valueRange.endInclusive - valueRange.start)
    }

    fun hapticTickForNormalized(normalized: Float): Int {
        return (normalized.coerceIn(0f, 1f) * 100f).roundToInt()
    }
}

/**
 * Remembers a Material 3 [SliderState] keyed only on structural slider configuration
 * ([steps], [valueRange]) — never on the live [value] — so updating [value] during a drag
 * never recreates the [SliderState] and cancels active pointer tracking.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberSyncedSliderState(
    value: Float,
    steps: Int = 0,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
): SliderState {
    val coerced = SliderDragPolicy.coerceSliderValue(value, valueRange)
    val state = remember(steps, valueRange) {
        SliderState(
            value = coerced,
            steps = steps,
            trackRange = valueRange
        )
    }
    state.value = coerced
    return state
}

/**
 * Shared tap-and-scrub horizontal pointer handler for seek bars and custom wave sliders.
 * Claims touch ownership from ancestor vertical sheets/scroll containers cleanly so diagonal
 * finger drift cannot abort an active seek drag.
 */
@Composable
internal fun Modifier.horizontalSliderScrubbing(
    enabled: Boolean,
    edgePaddingPx: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onPointerSeekingChange: (Boolean) -> Unit,
    onNormalizedProgress: ((Float) -> Unit)? = null,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
): Modifier {
    if (!enabled) return this

    val context = LocalContext.current
    val hapticFeedback: HapticFeedback = LocalHapticFeedback.current
    val view: View = LocalView.current

    val latestOnSeekingChange = rememberUpdatedState(onPointerSeekingChange)
    val latestOnNormalizedProgress = rememberUpdatedState(onNormalizedProgress)
    val latestOnValueChange = rememberUpdatedState(onValueChange)
    val latestOnValueChangeFinished = rememberUpdatedState(onValueChangeFinished)

    return this.pointerInput(enabled, view, valueRange, edgePaddingPx) {
        var lastHapticTick = Int.MIN_VALUE

        awaitEachGesture {
            try {
                val down = awaitFirstDown(requireUnconsumed = false)
                view.parent?.requestDisallowInterceptTouchEvent(true)
                latestOnSeekingChange.value(true)
                down.consume()

                val initialNormalized = SliderDragPolicy.normalizedFractionForX(
                    rawX = down.position.x,
                    widthPx = size.width.toFloat(),
                    edgePaddingPx = edgePaddingPx
                )
                latestOnNormalizedProgress.value?.invoke(initialNormalized)
                val initialValue = valueRange.start +
                    initialNormalized * (valueRange.endInclusive - valueRange.start)
                latestOnValueChange.value(initialValue)
                lastHapticTick = SliderDragPolicy.hapticTickForNormalized(initialNormalized)
                HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)

                var pointerId = down.id
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == pointerId }
                        ?: event.changes.firstOrNull { it.pressed }
                        ?: break

                    pointerId = change.id
                    if (!change.pressed) {
                        change.consume()
                        break
                    }

                    if (change.position != change.previousPosition) {
                        // Consume all drag motion (even vertical drift) so parent sheets don't steal focus.
                        change.consume()
                        val normalized = SliderDragPolicy.normalizedFractionForX(
                            rawX = change.position.x,
                            widthPx = size.width.toFloat(),
                            edgePaddingPx = edgePaddingPx
                        )
                        latestOnNormalizedProgress.value?.invoke(normalized)
                        val mappedValue = valueRange.start +
                            normalized * (valueRange.endInclusive - valueRange.start)
                        latestOnValueChange.value(mappedValue)
                        val newTick = SliderDragPolicy.hapticTickForNormalized(normalized)
                        if (newTick != lastHapticTick) {
                            HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                            lastHapticTick = newTick
                        }
                    }
                }

                latestOnValueChangeFinished.value()
            } finally {
                latestOnSeekingChange.value(false)
                view.parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
    }
}
