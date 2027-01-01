/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

/**
 * Pure interaction rules for player lyrics views so lyric-line seeking never conflicts with
 * auto-hiding controls, focus-mode taps, or live sync offset tuning.
 */
object LyricsInteractionPolicy {
    const val SYNC_OFFSET_STEP_MS = 500L
    const val MIN_SYNC_OFFSET_MS = -10_000L
    const val MAX_SYNC_OFFSET_MS = 10_000L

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
     * Resolves the next `controlsVisible` state on an unhandled background tap inside the player
     * lyrics stage. When [autoHideEnabled] is false, controls stay pinned visible.
     */
    fun toggleControlsVisibilityOnBackgroundTap(
        autoHideEnabled: Boolean,
        controlsVisible: Boolean
    ): Boolean {
        if (!autoHideEnabled) return true
        return !controlsVisible
    }

    fun nudgeSyncOffsetMs(currentOffsetMs: Long, deltaMs: Long): Long {
        return (currentOffsetMs + deltaMs).coerceIn(MIN_SYNC_OFFSET_MS, MAX_SYNC_OFFSET_MS)
    }

    fun formatSyncOffsetSeconds(offsetMs: Long): String {
        return String.format(java.util.Locale.ROOT, "%+.1fs", offsetMs / 1000f)
    }
}
