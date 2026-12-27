/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BackupSizeLimitsTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun image(name: String, bytes: Int, modified: Long): File =
        folder.newFile(name).apply {
            writeBytes(ByteArray(bytes))
            setLastModified(modified)
        }

    @Test
    fun `newestWithinBudget keeps every image when they fit`() {
        val old = image("old.jpg", 100, 1_000L)
        val new = image("new.jpg", 100, 2_000L)

        assertEquals(listOf(new, old), BackupRestoreManager.newestWithinBudget(listOf(old, new), 200L))
    }

    @Test
    fun `newestWithinBudget drops the oldest images first and never exceeds the limit`() {
        val images = (1..10).map { image("$it.jpg", 100, it * 1_000L) }

        val kept = BackupRestoreManager.newestWithinBudget(images, 350L)

        assertEquals(listOf("10.jpg", "9.jpg", "8.jpg"), kept.map { it.name })
        assertTrue(kept.sumOf { it.length() } <= 350L)
    }

    @Test
    fun `newestWithinBudget skips one oversized image without losing the rest`() {
        val small = image("small.jpg", 100, 1_000L)
        val huge = image("huge.jpg", 5_000, 2_000L)

        assertEquals(listOf(small), BackupRestoreManager.newestWithinBudget(listOf(small, huge), 200L))
    }

    @Test
    fun `BackupClipboard only accepts payloads that fit in a binder transaction`() {
        assertTrue(BackupClipboard.fits("x".repeat(200_000)))
        assertFalse(BackupClipboard.fits("x".repeat(200_001)))
    }
}
