/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.network

import chromahub.rhythm.app.util.VersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NightlyBuildResolverTest {

    private val ciGradle = """
        val overrideVersionCode = project.findProperty("versionCodeOverride")?.toString()?.toIntOrNull()
        val overrideVersionName = project.findProperty("versionNameOverride")?.toString()
        versionCode = overrideVersionCode ?: 575181419
        versionName = overrideVersionName ?: "5.7.518.1419 Beta"
        versionNameSuffix = "-gh"
    """.trimIndent()

    private val plainGradle = """
        versionCode = 560610360
        versionName = "5.6.506.1360 Stable"
    """.trimIndent()

    @Test
    fun parsesVersionFromCiOverrideForm() {
        val declared = NightlyBuildResolver.parseDeclaredVersion(ciGradle)
        assertNotNull(declared)
        assertEquals("5.7.518.1419 Beta", declared?.versionName)
        assertEquals(575181419, declared?.versionCode)
    }

    @Test
    fun parsesPlainVersionForm() {
        val declared = NightlyBuildResolver.parseDeclaredVersion(plainGradle)
        assertNotNull(declared)
        assertEquals("5.6.506.1360 Stable", declared?.versionName)
        assertEquals(560610360, declared?.versionCode)
    }

    @Test
    fun returnsNullWhenTheFileHasNoVersion() {
        assertEquals(null, NightlyBuildResolver.parseDeclaredVersion("plugins { }"))
    }

    @Test
    fun versionNameMatchesTheWorkflowNaming() {
        val base = NightlyBuildResolver.nightlyBaseVersion("5.7.518.1419 Beta")
        assertEquals("5.7.518.1419", base)
        assertEquals(
            "5.7.518.1419-nightly-r133-bdabe0c",
            NightlyBuildResolver.buildVersionName(base, 133, "bdabe0c7d89fac5735a4926ad31a0414d5d39f19")
        )
    }

    @Test
    fun userOn56StableIsOffered57Nightly() {
        val candidate = NightlyBuildResolver.buildVersionName("5.7.518.1419", 133, "bdabe0c7")
        assertTrue(
            VersionComparator.isNewer(
                candidate = candidate,
                current = "5.6.506.1360 Stable-gh",
                isCandidatePreRelease = true,
                isCurrentPreRelease = false
            )
        )
    }

    @Test
    fun candidateBuiltFromTheInstalledVersionWouldNeverBeNewer() {
        val fabricated = "5.6.506.1360 Stable-gh-nightly-r133-bdabe0c"
        assertFalse(
            VersionComparator.isNewer(
                candidate = fabricated,
                current = "5.6.506.1360 Stable-gh",
                isCandidatePreRelease = true,
                isCurrentPreRelease = false
            )
        )
    }

    @Test
    fun newerRunWinsAndTheSameRunIsNotAnUpdate() {
        val older = NightlyBuildResolver.buildVersionName("5.7.518.1419", 132, "e50a20c")
        val newer = NightlyBuildResolver.buildVersionName("5.7.518.1419", 133, "bdabe0c")
        assertTrue(VersionComparator.isNewer(newer, older, isCandidatePreRelease = true, isCurrentPreRelease = true))
        assertFalse(VersionComparator.isNewer(newer, newer, isCandidatePreRelease = true, isCurrentPreRelease = true))
    }

    @Test
    fun nightlyFromAnOlderBaseIsNotOfferedOverANewerInstall() {
        val candidate = NightlyBuildResolver.buildVersionName("5.6.506.1360", 133, "bdabe0c")
        assertFalse(
            VersionComparator.isNewer(
                candidate = candidate,
                current = "5.7.518.1419 Beta-gh",
                isCandidatePreRelease = true,
                isCurrentPreRelease = true
            )
        )
    }

    @Test
    fun nightlyVersionCodeIsTheDeclaredCodeAndNotTheRunNumber() {
        val declared = NightlyBuildResolver.parseDeclaredVersion(ciGradle)
        assertNotEquals(133, declared?.versionCode)
        assertTrue((declared?.versionCode ?: 0) > 560610360)
    }
}
