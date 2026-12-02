/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.ui.theme

/**
 * Responsive navigation chrome dimensions resolved solely from logical viewport size and
 * bounded font scale (never raw hardware pixel density).
 */
data class NavBarDimensions(
    val heightDp: Float,
    val selectedPillMinWidthDp: Float,
    val pillInnerHeightDp: Float,
    val pillHorizontalPaddingDp: Float,
    val unselectedHorizontalPaddingDp: Float
)

/**
 * Pure layout-scaling rules replacing brittle `LocalDensity.current.density` step multipliers
 * that caused high-DPI devices to shrink navigation chrome abnormally.
 */
object DisplayScalingPolicy {
    const val BASE_NAV_HEIGHT_DP = 64f
    const val COMPACT_NAV_HEIGHT_DP = 60f
    const val MIN_NAV_HEIGHT_DP = 60f
    const val MAX_NAV_HEIGHT_DP = 74f

    fun clampFontScale(
        fontScale: Float,
        minScale: Float = 0.85f,
        maxScale: Float = 1.35f
    ): Float {
        if (!fontScale.isFinite() || fontScale <= 0f) return 1f
        return fontScale.coerceIn(minScale, maxScale)
    }

    /**
     * Resolves floating bottom navigation bar height in `dp` independently of raw screen `density`
     * (so `450 ppi` / high-DPI displays never lose height relative to `xxhdpi` screens).
     */
    fun resolveBottomNavigationHeightDp(
        windowWidthDp: Int,
        windowHeightDp: Int,
        fontScale: Float
    ): Float {
        val isCompactViewport = (windowHeightDp in 1 until 640) || (windowWidthDp in 1 until 360)
        val baseHeight = if (isCompactViewport) COMPACT_NAV_HEIGHT_DP else BASE_NAV_HEIGHT_DP
        val safeFontScale = clampFontScale(fontScale)
        val extraFontHeadroom = (safeFontScale - 1f).coerceAtLeast(0f) * 14f
        return (baseHeight + extraFontHeadroom).coerceIn(MIN_NAV_HEIGHT_DP, MAX_NAV_HEIGHT_DP)
    }

    fun resolveNavBarDimensions(
        windowWidthDp: Int,
        windowHeightDp: Int,
        fontScale: Float
    ): NavBarDimensions {
        val heightDp = resolveBottomNavigationHeightDp(windowWidthDp, windowHeightDp, fontScale)
        val isNarrowWidth = windowWidthDp in 1 until 360
        val isExpandedWidth = windowWidthDp >= 600
        return NavBarDimensions(
            heightDp = heightDp,
            selectedPillMinWidthDp = when {
                isNarrowWidth -> 96f
                isExpandedWidth -> 128f
                else -> 112f
            },
            pillInnerHeightDp = (heightDp - 16f).coerceIn(44f, 54f),
            pillHorizontalPaddingDp = if (isNarrowWidth) 14f else 18f,
            unselectedHorizontalPaddingDp = if (isNarrowWidth) 12f else 16f
        )
    }
}
