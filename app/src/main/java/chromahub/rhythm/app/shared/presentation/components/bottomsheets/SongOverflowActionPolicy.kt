/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.bottomsheets

/**
 * Visibility flags resolved for destructive actions inside the 3-dot song overflow menu.
 */
data class SongOverflowVisibility(
    val showDelete: Boolean,
    val showBlacklist: Boolean
)

/**
 * Pure policy deciding which destructive song overflow actions should be displayed.
 */
object SongOverflowActionPolicy {
    fun resolveVisibility(
        isStreamingSong: Boolean,
        hideDelete: Boolean,
        hideBlacklist: Boolean
    ): SongOverflowVisibility {
        if (isStreamingSong) {
            return SongOverflowVisibility(
                showDelete = false,
                showBlacklist = false
            )
        }
        return SongOverflowVisibility(
            showDelete = !hideDelete,
            showBlacklist = !hideBlacklist
        )
    }
}
