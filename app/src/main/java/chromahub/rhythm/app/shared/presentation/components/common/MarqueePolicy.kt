/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.common

/**
 * Pure overflow and alpha-mask calculations for marquee auto-scrolling text.
 */
object MarqueePolicy {

    /**
     * Returns true only when marquee animation is permitted, layout width is bounded, and the
     * unconstrained single-line text exceeds available container width.
     */
    fun shouldAnimateMarquee(
        textWidthPx: Int,
        maxWidthPx: Int,
        effectivelyEnabled: Boolean
    ): Boolean {
        if (!effectivelyEnabled) return false
        if (maxWidthPx <= 0 || maxWidthPx == Int.MAX_VALUE) return false
        return textWidthPx > maxWidthPx
    }

    /**
     * Bounds the edge-fade width to at most one third of the container so left and right alpha
     * masks cannot collapse text readability on narrow labels.
     */
    fun computeSafeFadeEdgeWidthPx(
        requestedFadePx: Float,
        containerWidthPx: Float
    ): Float {
        if (!requestedFadePx.isFinite() || !containerWidthPx.isFinite()) return 0f
        if (requestedFadePx <= 0f || containerWidthPx <= 0f) return 0f
        return minOf(requestedFadePx, containerWidthPx / 3f)
    }

    /**
     * Alpha of the left edge mask for `BlendMode.DstIn`: remains opaque (`1f`) while waiting on
     * the initial delay so the first glyph is sharp, then fades to `0f` once scrolling begins.
     */
    fun computeLeftMaskAlpha(isScrolling: Boolean): Float = if (isScrolling) 0f else 1f
}
