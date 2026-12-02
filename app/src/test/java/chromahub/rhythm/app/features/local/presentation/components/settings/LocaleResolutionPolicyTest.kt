/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.presentation.components.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class LocaleResolutionPolicyTest {

    private val codes = LanguageHelper.supportedLanguages.map { it.code }

    @Test
    fun resolveBestMatchingLanguageCode_handlesChineseScriptsAndRegions() {
        assertEquals("zh-TW", LocaleResolutionPolicy.resolveBestMatchingLanguageCode("zh-TW", codes))
        assertEquals("zh-TW", LocaleResolutionPolicy.resolveBestMatchingLanguageCode("zh-Hant-TW", codes))
        assertEquals("zh-TW", LocaleResolutionPolicy.resolveBestMatchingLanguageCode("zh-Hant", codes))
        assertEquals("zh-TW", LocaleResolutionPolicy.resolveBestMatchingLanguageCode("zh-HK", codes))
        assertEquals("zh", LocaleResolutionPolicy.resolveBestMatchingLanguageCode("zh-Hans-CN", codes))
        assertEquals("zh", LocaleResolutionPolicy.resolveBestMatchingLanguageCode("zh-CN", codes))
        assertEquals("zh", LocaleResolutionPolicy.resolveBestMatchingLanguageCode("zh", codes))
    }

    @Test
    fun resolveBestMatchingLanguageCode_handlesLegacyIndonesianAndRegionalFallbacks() {
        assertEquals("id", LocaleResolutionPolicy.resolveBestMatchingLanguageCode("in-ID", codes))
        assertEquals("fr-CA", LocaleResolutionPolicy.resolveBestMatchingLanguageCode("fr_CA", codes))
        assertEquals("pt-BR", LocaleResolutionPolicy.resolveBestMatchingLanguageCode("pt-BR", codes))
        assertEquals("tr", LocaleResolutionPolicy.resolveBestMatchingLanguageCode("tr-TR", codes))
        assertEquals("de", LocaleResolutionPolicy.resolveBestMatchingLanguageCode("de-AT", codes))
        assertEquals("en", LocaleResolutionPolicy.resolveBestMatchingLanguageCode(null, codes))
    }

    @Test
    fun filterLanguages_matchesNativeDisplayAndCode() {
        val all = LanguageHelper.supportedLanguages
        assertEquals(listOf("tr"), LocaleResolutionPolicy.filterLanguages(all, "türk").map { it.code })
        assertEquals(listOf("de"), LocaleResolutionPolicy.filterLanguages(all, "german").map { it.code })
        assertEquals(listOf("zh", "zh-TW"), LocaleResolutionPolicy.filterLanguages(all, "zh").map { it.code })
    }
}
