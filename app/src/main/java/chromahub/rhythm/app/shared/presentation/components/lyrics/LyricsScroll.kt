/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import android.util.Log
import androidx.compose.foundation.lazy.LazyListState
import kotlin.math.abs

internal const val LYRIC_ANCHOR_FRACTION = 1f / 3f

private fun LazyListState.anchorPx(): Int =
    (layoutInfo.viewportSize.height * LYRIC_ANCHOR_FRACTION).toInt()

private fun LazyListState.scrollOffsetForAnchor(anchor: Int): Int = -anchor

internal fun LazyListState.isLyricAnchorOff(
    itemIndex: Int,
    tolerancePx: Int = 16
): Boolean {
    val info = layoutInfo.visibleItemsInfo.firstOrNull { it.index == itemIndex } ?: return false
    return abs(info.offset - anchorPx()) > tolerancePx
}

internal suspend fun LazyListState.anchorLyricsItem(
    itemIndex: Int,
    noAnimation: Boolean = false
) {
    val total = layoutInfo.totalItemsCount
    if (total == 0) return
    val target = itemIndex.coerceIn(0, total - 1)
    val anchor = anchorPx()
    val offset = scrollOffsetForAnchor(anchor)

    val current = layoutInfo.visibleItemsInfo.firstOrNull { it.index == target }
    if (current != null && abs(current.offset - anchor) <= 2) return

    Log.d("LyricsScroll", "anchor item=$target anchor=$anchor offset=$offset top=${current?.offset} first=$firstVisibleItemIndex noAnim=$noAnimation")
    if (noAnimation) {
        scrollToItem(target, offset)
    } else {
        animateScrollToItem(target, offset)
    }
}
