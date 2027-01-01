/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.library

/**
 * Pure scale rules for Library collection tabs (`List`, `1x1` .. `6x6`).
 */
enum class LibraryGridScale(val columns: Int) {
    LIST(0),
    ONE_BY_ONE(1),
    TWO_BY_TWO(2),
    THREE_BY_THREE(3),
    FOUR_BY_FOUR(4),
    FIVE_BY_FIVE(5),
    SIX_BY_SIX(6);

    val isGrid: Boolean get() = columns > 0

    fun next(): LibraryGridScale = when (this) {
        LIST -> ONE_BY_ONE
        ONE_BY_ONE -> TWO_BY_TWO
        TWO_BY_TWO -> THREE_BY_THREE
        THREE_BY_THREE -> FOUR_BY_FOUR
        FOUR_BY_FOUR -> FIVE_BY_FIVE
        FIVE_BY_FIVE -> SIX_BY_SIX
        SIX_BY_SIX -> LIST
    }

    companion object {
        const val DEFAULT_COLUMNS: Int = 2
        const val MAX_COLUMNS: Int = 6

        fun sanitizeColumns(columns: Int): Int = columns.coerceIn(1, MAX_COLUMNS)

        fun fromViewTypeAndColumns(isGrid: Boolean, columns: Int): LibraryGridScale {
            if (!isGrid) return LIST
            return when (sanitizeColumns(columns)) {
                1 -> ONE_BY_ONE
                3 -> THREE_BY_THREE
                4 -> FOUR_BY_FOUR
                5 -> FIVE_BY_FIVE
                6 -> SIX_BY_SIX
                else -> TWO_BY_TWO
            }
        }

        fun fromKey(key: String): LibraryGridScale? = entries.firstOrNull { it.name == key }

        fun symbolName(scale: LibraryGridScale): String = when (scale) {
            LIST -> "view_list"
            ONE_BY_ONE -> "crop_square"
            TWO_BY_TWO -> "grid_view"
            THREE_BY_THREE, FOUR_BY_FOUR, FIVE_BY_FIVE, SIX_BY_SIX -> "apps"
        }
    }
}
