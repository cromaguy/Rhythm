/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

/**
 * Pure touch-routing rules for fullscreen and synced lyrics so lyric-line seeking never
 * conflicts with auto-hiding controls or empty-space control toggles.
 */
object LyricsInteractionPolicy {

    /**
     * Lyric rows only attach a clickable handler when either line-tap seeking is actively enabled
     * (`hasSeekCallback && tapToSeekEnabled`) or a parent tap callback needs row taps.
     */
    fun shouldAttachRowClick(
        hasSeekCallback: Boolean,
        tapToSeekEnabled: Boolean,
        hasOverlayTapCallback: Boolean
    ): Boolean {
        return (hasSeekCallback && tapToSeekEnabled) || hasOverlayTapCallback
    }

    /**
     * Resolves the next `controlsVisible` state on an unhandled background tap inside
     * [FullScreenLyricsView]. When [autoHideEnabled] is false, controls stay pinned visible.
     */
    fun toggleControlsVisibilityOnBackgroundTap(
        autoHideEnabled: Boolean,
        controlsVisible: Boolean
    ): Boolean {
        if (!autoHideEnabled) return true
        return !controlsVisible
    }
}
