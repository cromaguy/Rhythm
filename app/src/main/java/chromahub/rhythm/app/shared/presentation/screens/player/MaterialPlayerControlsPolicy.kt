/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.player

/**
 * Pure domain rules for Material Player's one-line expanded control bar.
 *
 * The left (`LYRICS`) and right (`MORE`) anchors stay fixed in place; up to two center actions can
 * be reordered and toggled by the user, defaulting to `DEVICE` and `QUEUE`.
 */
object MaterialPlayerControlsPolicy {

    const val FIXED_LEFT_ACTION: String = "LYRICS"
    const val FIXED_RIGHT_ACTION: String = "MORE"
    const val MAX_CENTER_ACTIONS: Int = 2

    val DEFAULT_CENTER_ACTIONS: List<String> = listOf("DEVICE", "QUEUE")

    val ALL_CUSTOMIZABLE_CENTER_ACTIONS: List<String> = listOf(
        "DEVICE",
        "QUEUE",
        "FAVORITE",
        "BOOKMARK",
        "SHUFFLE",
        "REPEAT",
        "EQUALIZER",
        "SPEED",
        "SLEEP_TIMER",
        "ADD_TO_PLAYLIST",
        "ALBUM",
        "ARTIST",
        "SONG_INFO",
        "SHARE"
    )

    val DEFAULT_HIDDEN_CENTER_ACTIONS: Set<String> =
        (ALL_CUSTOMIZABLE_CENTER_ACTIONS - DEFAULT_CENTER_ACTIONS.toSet()).toSet()

    fun sanitizeCenterOrder(rawOrder: String?): List<String> {
        val parsed = rawOrder
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it in ALL_CUSTOMIZABLE_CENTER_ACTIONS }
            ?.distinct()
            .orEmpty()

        val result = (parsed.ifEmpty { DEFAULT_CENTER_ACTIONS }).toMutableList()
        ALL_CUSTOMIZABLE_CENTER_ACTIONS.forEach { action ->
            if (!result.contains(action)) {
                result.add(action)
            }
        }
        return result
    }

    fun sanitizeCenterOrderList(order: List<String>): List<String> {
        val result = order
            .map { it.trim() }
            .filter { it in ALL_CUSTOMIZABLE_CENTER_ACTIONS }
            .distinct()
            .toMutableList()
        if (result.isEmpty()) {
            result.addAll(DEFAULT_CENTER_ACTIONS)
        }
        ALL_CUSTOMIZABLE_CENTER_ACTIONS.forEach { action ->
            if (!result.contains(action)) {
                result.add(action)
            }
        }
        return result
    }

    fun resolveInitialHiddenCenterActions(rawHidden: String?, rawOrder: String?): Set<String> {
        if (rawHidden != null) {
            val sanitized = rawHidden
                .split(",")
                .map { it.trim() }
                .filter { it in ALL_CUSTOMIZABLE_CENTER_ACTIONS }
                .toSet()
            return if (sanitized.size >= ALL_CUSTOMIZABLE_CENTER_ACTIONS.size) {
                DEFAULT_HIDDEN_CENTER_ACTIONS
            } else {
                sanitized
            }
        }

        val activeLegacy = rawOrder
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it in ALL_CUSTOMIZABLE_CENTER_ACTIONS }
            ?.distinct()
            ?.take(MAX_CENTER_ACTIONS)
            ?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_CENTER_ACTIONS

        return (ALL_CUSTOMIZABLE_CENTER_ACTIONS - activeLegacy.toSet()).toSet()
    }

    fun resolveVisibleCenterActions(order: List<String>, hidden: Set<String>): List<String> {
        val sanitizedOrder = sanitizeCenterOrderList(order)
        val visible = sanitizedOrder
            .filter { it in ALL_CUSTOMIZABLE_CENTER_ACTIONS && it !in hidden }
            .take(MAX_CENTER_ACTIONS)
        return visible.ifEmpty { DEFAULT_CENTER_ACTIONS }
    }

    fun resolveBarActionIds(order: List<String>, hidden: Set<String>): List<String> {
        return listOf(FIXED_LEFT_ACTION) +
            resolveVisibleCenterActions(order, hidden) +
            listOf(FIXED_RIGHT_ACTION)
    }

    /**
     * Resolves horizontal slide direction (`1` for forward / slide-in from right, `-1` for backward)
     * across normal skips, shuffle mode, and queue wrap-arounds.
     *
     * Explicit user direction (button tap or artwork swipe) always wins, including when shuffle is
     * enabled. Unattributed transitions in shuffle mode always move forward (`1`) instead of using
     * the unshuffled timeline index delta.
     */
    fun resolveQueueNavigationDirection(
        currentPosition: Int,
        previousPosition: Int,
        queueTotal: Int,
        explicitDirection: Int = 0,
        isShuffleEnabled: Boolean = false
    ): Int {
        if (explicitDirection != 0) {
            return if (explicitDirection > 0) 1 else -1
        }
        if (isShuffleEnabled) {
            return 1
        }
        if (queueTotal > 1 && currentPosition != previousPosition) {
            val fwd = ((currentPosition - previousPosition) % queueTotal + queueTotal) % queueTotal
            val bwd = queueTotal - fwd
            return if (fwd <= bwd) 1 else -1
        }
        return if (currentPosition < previousPosition) -1 else 1
    }
}

object MaterialLyricsOptionsPolicy {

    const val ACTION_EXIT: String = "EXIT"
    const val ACTION_ROMANIZATION: String = "ROMANIZATION"
    const val ACTION_TRANSLATION: String = "TRANSLATION"
    const val ACTION_MORE: String = "MORE"
    const val ACTION_SYNC_TUNER: String = "SYNC_TUNER"
    const val ACTION_SHARE_CARD: String = "SHARE_CARD"
    const val ACTION_EDIT: String = "EDIT"
    const val ACTION_SETTINGS: String = "SETTINGS"

    const val MAX_BAR_ACTIONS: Int = 1 + MaterialPlayerControlsPolicy.MAX_CENTER_ACTIONS + 1

    fun resolveBarActionIds(hasSyncedLyrics: Boolean): List<String> = buildList {
        add(ACTION_EXIT)
        if (hasSyncedLyrics) add(ACTION_SYNC_TUNER)
        add(ACTION_EDIT)
        add(ACTION_MORE)
    }

    fun resolveOverflowActionIds(): List<String> = listOf(
        ACTION_ROMANIZATION,
        ACTION_TRANSLATION,
        ACTION_SHARE_CARD,
        ACTION_SETTINGS
    )
}
