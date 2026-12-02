/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.presentation.components.settings

/**
 * Pure locale matching and search-filtering rules for [LanguageHelper] and [LanguageSwitcherBottomSheet].
 */
object LocaleResolutionPolicy {

    /**
     * Resolves the best matching language code from [supportedCodes] for a raw BCP-47 [languageTag]
     * (supporting Android script tags like `zh-Hans-CN`, `zh-Hant-TW`, `zh-HK`, and legacy `in`).
     */
    fun resolveBestMatchingLanguageCode(
        languageTag: String?,
        supportedCodes: Collection<String>
    ): String {
        val normalized = languageTag
            ?.trim()
            ?.replace('_', '-')
            ?.takeIf { it.isNotEmpty() }
            ?: return "en"

        supportedCodes.firstOrNull { it.equals(normalized, ignoreCase = true) }?.let { return it }

        val lower = normalized.lowercase()
        val primary = lower.substringBefore('-')

        if (primary == "zh") {
            val isTraditional = lower.contains("-hant") ||
                lower.endsWith("-tw") || lower.contains("-tw-") ||
                lower.endsWith("-hk") || lower.contains("-hk-") ||
                lower.endsWith("-mo") || lower.contains("-mo-")
            if (isTraditional) {
                supportedCodes.firstOrNull { it.equals("zh-TW", ignoreCase = true) }?.let { return it }
            }
            supportedCodes.firstOrNull { it.equals("zh", ignoreCase = true) }?.let { return it }
        }

        if (primary == "in") {
            supportedCodes.firstOrNull { it.equals("id", ignoreCase = true) }?.let { return it }
        }

        supportedCodes.firstOrNull { it.equals(primary, ignoreCase = true) }?.let { return it }
        return "en"
    }

    /**
     * Filters [languages] by [query] matching native name, English display name, or language code.
     */
    fun filterLanguages(
        languages: List<LanguageOption>,
        query: String
    ): List<LanguageOption> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return languages
        return languages.filter { lang ->
            lang.displayName.contains(trimmed, ignoreCase = true) ||
                lang.nativeName.contains(trimmed, ignoreCase = true) ||
                lang.code.contains(trimmed, ignoreCase = true)
        }
    }
}
