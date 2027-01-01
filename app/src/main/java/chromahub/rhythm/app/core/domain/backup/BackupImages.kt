/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.backup

import java.io.File
import java.io.InputStream

/**
 * A backup ready to be archived. [images] maps archive entry names to the files stored under them;
 * the matching restore paths are in [json], so an encrypted backup does not reveal file names.
 */
class BackupPayload(
    val json: String,
    val images: Map<String, File> = emptyMap(),
    val imageKey: ByteArray? = null
)

/**
 * Artist and playlist artwork carried by a backup. Every image is its own archive entry, so only
 * one is held in memory at a time however large the library is.
 */
internal object BackupImages {

    private val DIRECTORIES = listOf("artist_images", "playlist_images")

    fun collect(filesDir: File): Map<String, File> =
        DIRECTORIES
            .flatMap { File(filesDir, it).listFiles().orEmpty().sortedBy(File::getName) }
            .filter { it.isFile && it.name.endsWith(".jpg", ignoreCase = true) }
            .withIndex()
            .associate { (index, file) -> "${BackupArchive.IMAGE_ENTRY_PREFIX}$index" to file }

    /** Maps each archive entry name to the path its image is restored to, relative to `filesDir`. */
    fun index(images: Map<String, File>): Map<String, String> =
        images.mapValues { (_, file) -> "${file.parentFile?.name}/${file.name}" }

    /** Writes the images listed in [index] back under [filesDir] and returns how many were restored. */
    fun restore(filesDir: File, index: Map<*, *>, archive: InputStream, imageKey: ByteArray?): Int {
        var restored = 0
        BackupArchive.forEachImage(archive, imageKey) { entryName, bytes ->
            val target = (index[entryName] as? String)?.let { targetFile(filesDir, it) } ?: return@forEachImage
            target.parentFile?.mkdirs()
            target.writeBytes(bytes)
            restored++
        }
        return restored
    }

    private fun targetFile(filesDir: File, path: String): File? {
        val directory = path.substringBefore('/')
        if (directory !in DIRECTORIES) return null
        return BackupCrypto.sanitizeChildPath(File(filesDir, directory), path.substringAfter('/', ""))
    }
}
