/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import android.util.Log
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.withFrameNanos
import kotlin.math.abs
import kotlin.math.exp

internal const val LYRIC_ANCHOR_FRACTION = 1f / 3f

private fun LazyListState.anchorPx(): Int =
    (layoutInfo.viewportSize.height * LYRIC_ANCHOR_FRACTION).toInt()

private fun LazyListState.scrollOffsetForAnchor(anchor: Int): Int = -anchor

internal suspend fun LazyListState.followLyricsAnchor(
    targetIndex: () -> Int,
    timeToNextLineMs: () -> Long,
    shouldFollow: () -> Boolean,
    noAnimation: () -> Boolean
) {
    var lastFrameNs = 0L
    var lastLoggedTarget = -1

    while (true) {
        val frameNs = withFrameNanos { it }
        val dtMs = if (lastFrameNs == 0L) 16.0
        else ((frameNs - lastFrameNs) / 1_000_000.0).coerceIn(1.0, 64.0)
        lastFrameNs = frameNs

        val target = targetIndex()
        val total = layoutInfo.totalItemsCount
        if (target < 0 || total == 0 || !shouldFollow()) continue
        val boundedTarget = target.coerceIn(0, total - 1)

        if (boundedTarget != lastLoggedTarget) {
            Log.d(
                "LyricsScroll",
                "follow target=$boundedTarget first=$firstVisibleItemIndex " +
                    "pace=${timeToNextLineMs()} items=$total"
            )
            lastLoggedTarget = boundedTarget
        }

        val anchor = anchorPx()
        val targetInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == boundedTarget }

        if (noAnimation()) {
            if (targetInfo == null || abs(targetInfo.offset - anchor) > 1) {
                scrollToItem(boundedTarget, scrollOffsetForAnchor(anchor))
            }
            continue
        }

        val delta = if (targetInfo != null) {
            (targetInfo.offset - anchor).toFloat()
        } else {
            val visible = layoutInfo.visibleItemsInfo
            val averageHeight = if (visible.isEmpty()) 140f
            else visible.sumOf { it.size }.toFloat() / visible.size
            val first = visible.firstOrNull()
            val estimate = if (first == null) {
                (boundedTarget - firstVisibleItemIndex) * averageHeight
            } else {
                first.offset + (boundedTarget - first.index) * averageHeight
            }
            estimate - anchor
        }

        if (abs(delta) <= 0.5f) continue

        val paceMs = timeToNextLineMs().coerceIn(60L, 4_000L)
        val tauMs = (paceMs * 0.30).coerceIn(45.0, 220.0)
        val fraction = 1.0 - exp(-dtMs / tauMs)
        var step = (delta * fraction).toFloat()

        val maxStep = (dtMs * maxOf(2.5, abs(delta) / 350.0)).toFloat()
        step = step.coerceIn(-maxStep, maxStep)
        if (abs(step) > abs(delta)) step = delta

        scrollBy(step)
    }
}
