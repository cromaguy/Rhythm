/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.presentation.screens

/**
 * Persisted sort modes for the Library Explorer tab.
 */
enum class ExplorerSortOrder(val key: String, val ascending: Boolean) {
    FILENAME_ASC("FILENAME", true),
    FILENAME_DESC("FILENAME", false),
    TITLE_ASC("TITLE", true),
    TITLE_DESC("TITLE", false),
    DATE_MODIFIED_ASC("DATE_MODIFIED", true),
    DATE_MODIFIED_DESC("DATE_MODIFIED", false),
    DATE_ADDED_ASC("DATE_ADDED", true),
    DATE_ADDED_DESC("DATE_ADDED", false),
    TRACK_NUMBER_ASC("TRACK_NUMBER", true),
    TRACK_NUMBER_DESC("TRACK_NUMBER", false);

    companion object {
        fun fromStorage(raw: String?): ExplorerSortOrder {
            val normalized = raw?.trim()
            if (normalized.isNullOrEmpty()) return FILENAME_ASC
            return entries.firstOrNull { it.name.equals(normalized, ignoreCase = true) }
                ?: FILENAME_ASC
        }

        fun fromKey(key: String, ascending: Boolean): ExplorerSortOrder {
            return entries.firstOrNull { it.key == key && it.ascending == ascending }
                ?: FILENAME_ASC
        }
    }
}

/**
 * Pure sorting rules for [ExplorerItem] lists that keep storage roots and folders ahead of audio
 * files while applying [ExplorerSortOrder] across files.
 */
object ExplorerSortPolicy {
    fun fileNameKey(item: ExplorerItem): String {
        val rawFileName = item.path.replace('\\', '/').substringAfterLast('/')
        return rawFileName.ifBlank { item.name }.lowercase()
    }

    fun sortItems(items: List<ExplorerItem>, order: ExplorerSortOrder): List<ExplorerItem> {
        if (items.size <= 1) return items
        val directories = items.filter { it.type != ExplorerItemType.FILE }
            .sortedWith(
                compareBy<ExplorerItem> { if (it.type == ExplorerItemType.STORAGE) 0 else 1 }
                    .thenBy { fileNameKey(it) }
            )
        val fileComparator = fileComparator(order)
        val files = items.filter { it.type == ExplorerItemType.FILE }
            .sortedWith(fileComparator)
        return directories + files
    }

    private fun fileComparator(order: ExplorerSortOrder): Comparator<ExplorerItem> {
        val primary: Comparator<ExplorerItem> = when (order) {
            ExplorerSortOrder.FILENAME_ASC -> compareBy { fileNameKey(it) }
            ExplorerSortOrder.FILENAME_DESC -> compareByDescending { fileNameKey(it) }
            ExplorerSortOrder.TITLE_ASC -> compareBy { (it.song?.title ?: it.name).lowercase() }
            ExplorerSortOrder.TITLE_DESC -> compareByDescending { (it.song?.title ?: it.name).lowercase() }
            ExplorerSortOrder.DATE_MODIFIED_ASC -> compareBy { it.lastModifiedMs }
            ExplorerSortOrder.DATE_MODIFIED_DESC -> compareByDescending { it.lastModifiedMs }
            ExplorerSortOrder.DATE_ADDED_ASC -> compareBy { it.song?.dateAdded ?: 0L }
            ExplorerSortOrder.DATE_ADDED_DESC -> compareByDescending { it.song?.dateAdded ?: 0L }
            ExplorerSortOrder.TRACK_NUMBER_ASC -> compareBy(
                { (it.song?.trackNumber ?: 0) <= 0 },
                { it.song?.discNumber ?: 1 },
                { it.song?.trackNumber ?: Int.MAX_VALUE }
            )
            ExplorerSortOrder.TRACK_NUMBER_DESC -> compareBy<ExplorerItem> {
                (it.song?.trackNumber ?: 0) <= 0
            }.thenByDescending { it.song?.discNumber ?: 1 }
                .thenByDescending { it.song?.trackNumber ?: 0 }
        }
        return primary.thenBy { fileNameKey(it) }
    }
}
