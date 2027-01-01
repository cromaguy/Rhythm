/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.util

import java.text.Normalizer
import java.util.Locale

private val COMBINING_DIACRITICS_REGEX = Regex("\\p{M}+")

/**
 * Normalizes text for accent- and case-insensitive search matching.
 * Leaves non-Latin scripts (CJK, Hangul, Cyrillic, etc.) intact.
 */
fun String.foldForSearch(): String {
    if (isEmpty()) return ""
    val decomposed = Normalizer.normalize(this, Normalizer.Form.NFD)
    return COMBINING_DIACRITICS_REGEX.replace(decomposed, "").lowercase(Locale.ROOT)
}

fun String.containsIgnoreAccents(query: String): Boolean {
    if (query.isEmpty()) return true
    return foldForSearch().contains(query.foldForSearch())
}
