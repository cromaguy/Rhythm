/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.player

/**
 * Pure UI behavior rules for ExpressivePlayerScreen gestures and title typography.
 */
object ExpressivePlayerPolicy {

    /**
     * Expressive track titles use bold geometric tracking without compressing adjacent glyphs.
     */
    fun resolveTitleLetterSpacingSp(
        isCompactWidth: Boolean,
        titleLength: Int
    ): Float = when {
        isCompactWidth || titleLength > 32 -> -0.2f
        titleLength > 24 -> -0.35f
        else -> -0.5f
    }

    /**
     * Artwork tap/double-tap/swipe gestures must remain mounted whenever lyrics are closed, even
     * if visual cover art is hidden by the ambient backdrop.
     */
    fun shouldMountArtworkGestureSurface(lyricsVisible: Boolean): Boolean = !lyricsVisible
}
