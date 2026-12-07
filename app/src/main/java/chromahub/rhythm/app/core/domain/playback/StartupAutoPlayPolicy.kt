/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.playback

/**
 * Pure policy gating opt-in startup auto-playback once the media controller and queue are ready.
 */
object StartupAutoPlayPolicy {
    fun shouldAutoPlayOnLaunch(
        autoPlayEnabled: Boolean,
        hasHandledStartupAutoPlay: Boolean,
        isAlreadyPlaying: Boolean,
        hasControllerItems: Boolean,
        isRhythmGuardBlocked: Boolean,
        isStartupAutoPlaySuppressed: Boolean = false,
        isRestoringQueue: Boolean = false
    ): Boolean {
        return autoPlayEnabled &&
            !hasHandledStartupAutoPlay &&
            !isStartupAutoPlaySuppressed &&
            !isRestoringQueue &&
            !isAlreadyPlaying &&
            hasControllerItems &&
            !isRhythmGuardBlocked
    }
}
