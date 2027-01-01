/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream
import kotlin.random.Random

class BackupImagesTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val source by lazy { folder.newFolder("source") }
    private val target by lazy { folder.newFolder("target") }

    private fun image(path: String, size: Int = 2_000): File =
        File(source, path).apply {
            parentFile?.mkdirs()
            writeBytes(Random.nextBytes(size))
        }

    private fun archive(payload: BackupPayload): ByteArray =
        ByteArrayOutputStream().also { BackupArchive.writeArchive(payload, it) }.toByteArray()

    private fun entryNames(archive: ByteArray): List<String> =
        ZipInputStream(ByteArrayInputStream(archive)).use { zip ->
            generateSequence { zip.nextEntry?.name }.toList()
        }

    private fun assertRestored(originals: List<File>) = originals.forEach { original ->
        val restored = File(target, original.relativeTo(source).path)
        assertArrayEquals(original.path, original.readBytes(), restored.readBytes())
    }

    @Test
    fun `every artist and playlist image is restored unchanged`() {
        val originals = (1..300).map { image("artist_images/Artist $it.jpg") } +
            image("artist_images/...And Dots_1a2b.jpg") +
            image("artist_images/Sigur Rós_3c4d.jpg") +
            image("playlist_images/mix.jpg", size = 3_000_000)
        val images = BackupImages.collect(source)
        val bytes = archive(BackupPayload("{}", images))

        assertEquals("{}", BackupArchive.readPayload(bytes))
        val restored = BackupImages.restore(target, BackupImages.index(images), ByteArrayInputStream(bytes), null)

        assertEquals(originals.size, restored)
        assertRestored(originals)
    }

    @Test
    fun `encrypted images need their key and reveal no file names`() {
        val originals = listOf(image("artist_images/Secret Artist.jpg"), image("playlist_images/mix.jpg"))
        val images = BackupImages.collect(source)
        val key = BackupCrypto.newImageKey()
        val bytes = archive(BackupPayload("{}", images, key))
        val index = BackupImages.index(images)

        assertFalse(String(bytes, Charsets.ISO_8859_1).contains("Secret Artist"))
        BackupArchive.forEachImage(ByteArrayInputStream(bytes), null) { name, stored ->
            assertFalse(stored.contentEquals(images.getValue(name).readBytes()))
        }
        assertTrue(
            runCatching {
                BackupImages.restore(target, index, ByteArrayInputStream(bytes), BackupCrypto.newImageKey())
            }.isFailure
        )

        assertEquals(2, BackupImages.restore(target, index, ByteArrayInputStream(bytes), key))
        assertRestored(originals)
    }

    @Test
    fun `an encrypted image cannot be passed off as another`() {
        val key = BackupCrypto.newImageKey()
        val encrypted = BackupCrypto.encryptImage(byteArrayOf(1, 2, 3), key, "images/0")

        assertArrayEquals(byteArrayOf(1, 2, 3), BackupCrypto.decryptImage(encrypted, key, "images/0"))
        assertTrue(runCatching { BackupCrypto.decryptImage(encrypted, key, "images/1") }.isFailure)
    }

    @Test
    fun `a cut-off or damaged image is refused before anything is restored`() {
        image("artist_images/a.jpg", size = 50_000)
        val bytes = archive(BackupPayload("{}", BackupImages.collect(source)))

        assertTrue(runCatching { BackupArchive.readPayload(bytes.copyOf(bytes.size / 2)) }.isFailure)
        val damaged = bytes.clone().also { it[it.size / 2] = (it[it.size / 2] + 1).toByte() }
        assertTrue(runCatching { BackupArchive.readPayload(damaged) }.isFailure)
    }

    @Test
    fun `images are only restored into their own folders`() {
        image("artist_images/a.jpg")
        val bytes = archive(BackupPayload("{}", BackupImages.collect(source)))

        listOf("../a.jpg", "artist_images/../../a.jpg", "databases/a.jpg", "artist_images/", "a.jpg").forEach { path ->
            val index = mapOf("images/0" to path)
            assertEquals(path, 0, BackupImages.restore(target, index, ByteArrayInputStream(bytes), null))
        }
        assertEquals(emptyList<File>(), folder.root.walk().filter { it.isFile && !it.startsWith(source) }.toList())
    }

    @Test
    fun `only the manifest and payload use names that older versions read`() {
        image("artist_images/a.jpg")
        val names = entryNames(archive(BackupPayload("{}", BackupImages.collect(source))))

        assertEquals(listOf(BackupArchive.MANIFEST_ENTRY, BackupArchive.PAYLOAD_ENTRY), names.filterNot { '/' in it })
        assertEquals(1, names.count { '/' in it })
    }

    @Test
    fun `BackupClipboard only accepts payloads that fit in a binder transaction`() {
        assertTrue(BackupClipboard.fits("x".repeat(200_000)))
        assertFalse(BackupClipboard.fits("x".repeat(200_001)))
    }
}
