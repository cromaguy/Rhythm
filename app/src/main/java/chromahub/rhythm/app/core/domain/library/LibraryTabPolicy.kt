/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.library

/**
 * Pure domain rules for ordering, hiding, and selecting Library tabs across Local, Streaming (Go),
 * and Unified Library modes.
 */
object LibraryTabPolicy {
    val DEFAULT_TAB_ORDER: List<String> = listOf(
        "SONGS",
        "LIKED",
        "PLAYLISTS",
        "ALBUMS",
        "ARTISTS",
        "ALBUM_ARTISTS",
        "EXPLORER"
    )

    val DEFAULT_HIDDEN_TABS: Set<String> = setOf("ALBUM_ARTISTS")

    val STREAMING_ALLOWED_TABS: Set<String> = setOf(
        "SONGS",
        "LIKED",
        "PLAYLISTS",
        "ALBUMS",
        "ARTISTS",
        "ALBUM_ARTISTS",
        "EXPLORER"
    )

    private val KNOWN_ROUTE_TAB_IDS: Set<String> = DEFAULT_TAB_ORDER.toSet() + "DATES"
    const val DEFAULT_LANDING_TAB_AUTO: String = "AUTO"

    /**
     * Parses and normalizes a persisted comma-separated tab order string, injecting `LIKED` and
     * `ALBUM_ARTISTS` in canonical positions when migrating legacy saved orders.
     */
    fun normalizeTabOrder(raw: String?): List<String> {
        val parsed = raw
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.distinct()
            ?.takeIf { it.isNotEmpty() }
            ?: return DEFAULT_TAB_ORDER

        val withLiked = insertIfMissingAfter(
            list = parsed,
            target = "LIKED",
            anchor = "SONGS"
        )
        return insertIfMissingAfter(
            list = withLiked,
            target = "ALBUM_ARTISTS",
            anchor = "ARTISTS"
        )
    }

    /**
     * Sanitizes an in-memory tab order list before persisting so duplicates or blanks never sneak in.
     */
    fun sanitizeTabOrder(tabOrder: List<String>): List<String> {
        return tabOrder
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .ifEmpty { DEFAULT_TAB_ORDER }
    }

    /**
     * Restores the hidden-tab set on initialization.
     *
     * When [rawHiddenTabs] is present (even as `""`, e.g. after Reset or unhiding all tabs), the
     * explicit preference is honored verbatim. Only when [rawHiddenTabs] is absent (`null`) do we
     * apply the legacy migration default of hiding `ALBUM_ARTISTS` unless [rawTabOrder] already
     * explicitly included it.
     */
    fun computeInitialHiddenTabs(
        rawHiddenTabs: String?,
        rawTabOrder: String?
    ): Set<String> {
        if (rawHiddenTabs != null) {
            return rawHiddenTabs
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet()
        }

        val hasExplicitAlbumArtistsOrder = rawTabOrder
            ?.split(",")
            ?.any { it.trim() == "ALBUM_ARTISTS" } == true

        return if (hasExplicitAlbumArtistsOrder) emptySet() else DEFAULT_HIDDEN_TABS
    }

    /**
     * Resolves visible tab IDs honoring user order and user-hidden tabs across every app mode.
     *
     * Pure Streaming mode (`isStreamingMode && !unifiedLibraryEnabled`) excludes local-only tabs such
     * as `EXPLORER`, whereas Unified Library mode keeps all user-visible tabs available. Always
     * returns at least one tab ID so pager state never observes an empty count.
     */
    fun resolveVisibleTabIds(
        tabOrder: List<String>,
        hiddenTabs: Set<String>,
        isStreamingMode: Boolean,
        unifiedLibraryEnabled: Boolean
    ): List<String> {
        val isPureStreaming = isStreamingMode && !unifiedLibraryEnabled
        val ordered = tabOrder
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .ifEmpty { DEFAULT_TAB_ORDER }

        val visible = ordered.filter { tabId ->
            !hiddenTabs.contains(tabId) && (!isPureStreaming || tabId in STREAMING_ALLOWED_TABS)
        }
        if (visible.isNotEmpty()) {
            return visible
        }

        val fallbackTab = if (isPureStreaming) {
            ordered.firstOrNull { it in STREAMING_ALLOWED_TABS } ?: "SONGS"
        } else {
            ordered.firstOrNull() ?: "SONGS"
        }
        return listOf(fallbackTab)
    }

    /**
     * Preserves the user's active tab across tab-order changes whenever the active tab remains visible;
     * falls back to the nearest valid index if that tab was hidden.
     */
    fun resolveActiveTabIndexAfterChange(
        previousVisibleTabIds: List<String>,
        newVisibleTabIds: List<String>,
        currentIndex: Int
    ): Int {
        if (newVisibleTabIds.isEmpty()) return 0
        val currentTabId = previousVisibleTabIds.getOrNull(currentIndex)
        val preservedIndex = currentTabId?.let { newVisibleTabIds.indexOf(it) } ?: -1
        return if (preservedIndex >= 0) {
            preservedIndex
        } else {
            currentIndex.coerceIn(0, newVisibleTabIds.lastIndex)
        }
    }

    /**
     * Maps a navigation route `tab` query argument (case-insensitive) to a canonical tab ID.
     */
    fun resolveTabIdFromRouteArg(rawTab: String?): String {
        val candidate = rawTab?.trim()?.uppercase()
        return if (candidate != null && candidate in KNOWN_ROUTE_TAB_IDS) {
            candidate
        } else {
            "SONGS"
        }
    }

    /**
     * Sanitizes a saved default landing tab preference (`"AUTO"` or a known Library tab ID).
     */
    fun sanitizeDefaultLandingTab(rawTab: String?): String {
        val candidate = rawTab?.trim()?.uppercase().orEmpty()
        if (candidate.isBlank() || candidate == DEFAULT_LANDING_TAB_AUTO) {
            return DEFAULT_LANDING_TAB_AUTO
        }
        return if (candidate in KNOWN_ROUTE_TAB_IDS) candidate else DEFAULT_LANDING_TAB_AUTO
    }

    /**
     * Resolves the landing Library tab ID from user preference and currently visible tab IDs,
     * falling back cleanly to the first visible tab when set to [DEFAULT_LANDING_TAB_AUTO] or
     * when the preferred tab is hidden/unavailable in the active mode.
     */
    fun resolveLandingTabId(
        preferredTabId: String?,
        visibleTabIds: List<String>
    ): String {
        val normalized = sanitizeDefaultLandingTab(preferredTabId)
        if (normalized != DEFAULT_LANDING_TAB_AUTO && normalized in visibleTabIds) {
            return normalized
        }
        return visibleTabIds.firstOrNull() ?: "SONGS"
    }

    private fun insertIfMissingAfter(
        list: List<String>,
        target: String,
        anchor: String
    ): List<String> {
        if (target in list) return list
        val anchorIndex = list.indexOf(anchor)
        return list.toMutableList().apply {
            if (anchorIndex >= 0) add(anchorIndex + 1, target) else add(target)
        }
    }
}
