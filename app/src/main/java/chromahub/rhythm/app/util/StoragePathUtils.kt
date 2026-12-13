/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import java.io.File
import java.util.Locale

data class StorageVolumeCandidate(
    val label: String,
    val path: String,
    val isPrimary: Boolean = false,
    val uuid: String? = null
)

/**
 * Centralized utility for resolving SAF Document Tree URIs, normalizing storage paths,
 * sanitizing corrupted paths, and evaluating folder hierarchies.
 */
object StoragePathUtils {
    private const val TAG = "StoragePathUtils"

    /**
     * Resolves an Android Storage Access Framework (SAF) tree URI into a local filesystem path.
     * Handles external storage documents, downloads provider, media documents, SD cards, and raw URIs.
     */
    fun getPathFromTreeUri(context: Context, uri: Uri): String? {
        try {
            val authority = uri.authority ?: return null

            if (authority == "com.android.externalstorage.documents") {
                val docId = try {
                    DocumentsContract.getTreeDocumentId(uri)
                } catch (_: Exception) {
                    try {
                        DocumentsContract.getDocumentId(uri)
                    } catch (_: Exception) {
                        uri.lastPathSegment ?: ""
                    }
                }

                if (docId.isNotEmpty()) {
                    val colonIndex = docId.indexOf(':')
                    val storageType = if (colonIndex != -1) docId.substring(0, colonIndex) else docId
                    val relativePath = if (colonIndex != -1) {
                        docId.substring(colonIndex + 1).trimStart('/')
                    } else {
                        ""
                    }

                    val basePath = if (storageType.equals("primary", ignoreCase = true) ||
                        storageType.equals("home", ignoreCase = true)
                    ) {
                        try {
                            Environment.getExternalStorageDirectory()?.absolutePath
                        } catch (_: Exception) { null } ?: "/storage/emulated/0"
                    } else {
                        resolveRemovableStoragePath(context, storageType)
                    }

                    val fullPath = if (relativePath.isNotEmpty()) "$basePath/$relativePath" else basePath
                    return sanitizeAndNormalizePath(fullPath)
                }
            }

            if (authority == "com.android.providers.downloads.documents") {
                val docId = try {
                    DocumentsContract.getTreeDocumentId(uri)
                } catch (_: Exception) {
                    try {
                        DocumentsContract.getDocumentId(uri)
                    } catch (_: Exception) {
                        uri.lastPathSegment ?: ""
                    }
                }

                val downloadsDir = try {
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)?.absolutePath
                } catch (_: Exception) { null } ?: "/storage/emulated/0/Download"
                if (docId.equals("downloads", ignoreCase = true)) {
                    return sanitizeAndNormalizePath(downloadsDir)
                }

                if (docId.startsWith("raw:", ignoreCase = true)) {
                    val rawPath = docId.substring(4)
                    return sanitizeAndNormalizePath(rawPath)
                }

                if (docId.startsWith("msf:", ignoreCase = true)) {
                    val resolved = queryDataColumn(context, uri)
                    return if (!resolved.isNullOrBlank()) {
                        sanitizeAndNormalizePath(resolved)
                    } else {
                        sanitizeAndNormalizePath(downloadsDir)
                    }
                }

                val colonIndex = docId.indexOf(':')
                if (colonIndex != -1) {
                    val relPath = docId.substring(colonIndex + 1).trimStart('/')
                    if (relPath.startsWith("/")) {
                        return sanitizeAndNormalizePath(relPath)
                    }
                    return sanitizeAndNormalizePath("$downloadsDir/$relPath")
                }

                return sanitizeAndNormalizePath(downloadsDir)
            }

            if (authority == "com.android.providers.media.documents") {
                val docId = try {
                    DocumentsContract.getTreeDocumentId(uri)
                } catch (_: Exception) {
                    try {
                        DocumentsContract.getDocumentId(uri)
                    } catch (_: Exception) {
                        uri.lastPathSegment ?: ""
                    }
                }

                val musicDir = try {
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)?.absolutePath
                } catch (_: Exception) { null } ?: "/storage/emulated/0/Music"

                if (docId.contains("audio_root", ignoreCase = true) || docId.contains("music_root", ignoreCase = true)) {
                    return sanitizeAndNormalizePath(musicDir)
                }

                val colonIndex = docId.indexOf(':')
                if (colonIndex != -1) {
                    val relPath = docId.substring(colonIndex + 1).trimStart('/')
                    return sanitizeAndNormalizePath("$musicDir/$relPath")
                }
            }

            val uriPath = uri.path
            if (!uriPath.isNullOrBlank()) {
                val decoded = Uri.decode(uriPath)
                val rawMarker = "/tree/raw:"
                val docRawMarker = "/document/raw:"
                when {
                    decoded.contains(rawMarker) -> {
                        val path = decoded.substringAfter(rawMarker)
                        return sanitizeAndNormalizePath(path)
                    }
                    decoded.contains(docRawMarker) -> {
                        val path = decoded.substringAfter(docRawMarker)
                        return sanitizeAndNormalizePath(path)
                    }
                    uri.scheme == "file" -> {
                        return sanitizeAndNormalizePath(decoded)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse path from tree URI: $uri", e)
        }

        return null
    }

    private val SYSTEM_MNT_EXCLUDES = setOf(
        "runtime", "pass_through", "installer", "androidwritable", "user",
        "asec", "obb", "secure", "expand", "vendor", "product", "shell",
        "sdcardfs", "media_rw"
    )

    private val UUID_VOLUME_REGEX = Regex("^[0-9a-fA-F]{4}-[0-9a-fA-F]{4}$|^[0-9a-fA-F-]{8,}$")

    fun hasAudioStoragePermission(context: Context): Boolean {
        val audioPermissionGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
        val allFilesGranted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()
        return audioPermissionGranted || allFilesGranted
    }

    internal fun isLikelyRemovableMountName(dirName: String): Boolean {
        if (dirName.isBlank() || dirName.startsWith(".")) return false
        val lower = dirName.lowercase(Locale.ROOT)
        if (lower == "emulated" || lower == "self" || lower in SYSTEM_MNT_EXCLUDES) return false
        return lower.startsWith("usb") ||
            lower.startsWith("udisk") ||
            lower.startsWith("sdcard") ||
            lower.startsWith("extsd") ||
            lower.startsWith("ext_sd") ||
            lower.startsWith("mmc") ||
            lower.startsWith("sata") ||
            lower.startsWith("otg") ||
            lower.startsWith("disk") ||
            lower.startsWith("volume") ||
            UUID_VOLUME_REGEX.matches(dirName)
    }

    internal fun normalizeStorageRootCandidates(
        primaryPath: String?,
        externalFilesDirs: List<String>,
        storageDirChildren: List<String>,
        mntMountPaths: List<String>,
        storageManagerVolumes: List<StorageVolumeCandidate>,
        canonicalPathResolver: (String) -> String = { path ->
            try {
                File(path).canonicalPath
            } catch (_: Exception) {
                path
            }
        }
    ): List<StorageVolumeCandidate> {
        val result = mutableListOf<StorageVolumeCandidate>()
        val seenKeys = HashSet<String>()

        fun addCandidate(candidate: StorageVolumeCandidate) {
            val normalized = sanitizeAndNormalizePath(candidate.path)
            if (normalized.isEmpty()) return
            val canonical = sanitizeAndNormalizePath(canonicalPathResolver(normalized)).ifEmpty { normalized }
            val key = canonical.lowercase(Locale.ROOT)
            if (seenKeys.add(key)) {
                result.add(candidate.copy(path = normalized))
            }
        }

        val resolvedPrimary = primaryPath?.let { sanitizeAndNormalizePath(it) }?.takeIf { it.isNotEmpty() }
        if (resolvedPrimary != null) {
            addCandidate(StorageVolumeCandidate("Internal Storage", resolvedPrimary, isPrimary = true))
        }

        storageManagerVolumes.forEach { volume ->
            val label = when {
                volume.isPrimary -> "Internal Storage"
                volume.label.isNotBlank() -> volume.label
                else -> "Removable Storage (${volume.path.substringAfterLast('/')})"
            }
            addCandidate(volume.copy(label = label))
        }

        var sdIndex = 1
        externalFilesDirs.forEachIndexed { index, dirPath ->
            val androidIdx = dirPath.replace('\\', '/').indexOf("/Android/data", ignoreCase = true)
            val rootPath = if (androidIdx > 0) dirPath.substring(0, androidIdx) else return@forEachIndexed
            val isPrimary = index == 0 || (resolvedPrimary != null && sanitizeAndNormalizePath(rootPath).equals(resolvedPrimary, ignoreCase = true))
            val label = if (isPrimary) {
                "Internal Storage"
            } else {
                val n = sdIndex++
                if (n == 1) "SD Card" else "SD Card $n"
            }
            addCandidate(StorageVolumeCandidate(label, rootPath, isPrimary = isPrimary))
        }

        storageDirChildren.forEach { childPath ->
            val normalized = sanitizeAndNormalizePath(childPath)
            val name = normalized.substringAfterLast('/')
            if (name.isNotEmpty() && name != "emulated" && name != "self" && !name.startsWith(".")) {
                addCandidate(StorageVolumeCandidate("Removable Storage ($name)", normalized))
            }
        }

        mntMountPaths.forEach { mntPath ->
            val normalized = sanitizeAndNormalizePath(mntPath)
            val name = normalized.substringAfterLast('/')
            if (name.isNotEmpty() && !name.startsWith(".")) {
                addCandidate(StorageVolumeCandidate("USB Storage ($name)", normalized))
            }
        }

        return result
    }

    fun discoverStorageRoots(context: Context): List<StorageVolumeCandidate> {
        val primaryPath = try {
            @Suppress("DEPRECATION")
            Environment.getExternalStorageDirectory()?.takeIf { it.exists() && (it.canRead() || it.list() != null) }?.absolutePath
        } catch (_: Exception) {
            null
        }

        val storageManagerVolumes = mutableListOf<StorageVolumeCandidate>()
        try {
            val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
            storageManager?.storageVolumes?.forEach { volume ->
                val dir = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) volume.directory else null
                val volumePath = when {
                    dir != null && dir.exists() && (dir.canRead() || dir.list() != null) -> dir.absolutePath
                    volume.isPrimary && primaryPath != null -> primaryPath
                    !volume.uuid.isNullOrBlank() -> listOf(
                        File("/storage/${volume.uuid}"),
                        File("/mnt/media_rw/${volume.uuid}")
                    ).firstOrNull { it.exists() && (it.canRead() || it.list() != null) }?.absolutePath
                    else -> null
                }
                if (!volumePath.isNullOrBlank()) {
                    val desc = try {
                        volume.getDescription(context)?.trim().orEmpty()
                    } catch (_: Exception) {
                        ""
                    }
                    val label = when {
                        volume.isPrimary -> "Internal Storage"
                        desc.isNotBlank() -> desc
                        else -> "Removable Storage (${File(volumePath).name})"
                    }
                    storageManagerVolumes.add(
                        StorageVolumeCandidate(
                            label = label,
                            path = volumePath,
                            isPrimary = volume.isPrimary,
                            uuid = volume.uuid
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed querying StorageManager volumes", e)
        }

        val externalFilesPaths = try {
            context.getExternalFilesDirs(null).mapNotNull { dir ->
                dir?.absolutePath
            }
        } catch (_: Exception) {
            emptyList()
        }

        val storageChildren = mutableListOf<String>()
        try {
            val storageDir = File("/storage")
            if (storageDir.exists() && storageDir.isDirectory) {
                storageDir.listFiles()?.forEach { file ->
                    if (file.isDirectory && file.name != "emulated" && file.name != "self" && !file.name.startsWith(".") &&
                        (file.canRead() || file.list() != null)
                    ) {
                        storageChildren.add(file.absolutePath)
                    }
                }
            }
        } catch (_: Exception) {}

        val mntMounts = mutableListOf<String>()
        try {
            val mntDir = File("/mnt")
            if (mntDir.exists() && mntDir.isDirectory) {
                mntDir.listFiles()?.forEach { entry ->
                    if (!entry.isDirectory || entry.name.startsWith(".")) return@forEach
                    val lower = entry.name.lowercase(Locale.ROOT)
                    if (lower == "media_rw" || lower == "usb_storage" || lower.startsWith("udisk") || lower.startsWith("usbhost")) {
                        val subMounts = entry.listFiles()?.filter {
                            it.isDirectory && !it.name.startsWith(".") && (it.canRead() || it.list() != null)
                        }.orEmpty()
                        if (subMounts.isNotEmpty()) {
                            subMounts.forEach { mntMounts.add(it.absolutePath) }
                        } else if ((lower.startsWith("udisk") || lower.startsWith("usb")) && (entry.canRead() || entry.list() != null)) {
                            mntMounts.add(entry.absolutePath)
                        }
                    } else if (isLikelyRemovableMountName(entry.name) && (entry.canRead() || entry.list() != null)) {
                        mntMounts.add(entry.absolutePath)
                    }
                }
            }
        } catch (_: Exception) {}

        val accessiblePrimary = if (primaryPath != null && File(primaryPath).let { it.exists() && (it.canRead() || it.list() != null) }) {
            primaryPath
        } else null

        val accessibleExternalDirs = externalFilesPaths.filter { dirPath ->
            val idx = dirPath.indexOf("/Android/data")
            if (idx <= 0) false else {
                val root = File(dirPath.substring(0, idx))
                root.exists() && (root.canRead() || root.list() != null)
            }
        }

        return normalizeStorageRootCandidates(
            primaryPath = accessiblePrimary,
            externalFilesDirs = accessibleExternalDirs,
            storageDirChildren = storageChildren,
            mntMountPaths = mntMounts,
            storageManagerVolumes = storageManagerVolumes
        )
    }

    /**
     * Resolves the mount point of an external SD card or removable volume ID (e.g. 1234-5678 or disk ID).
     */
    fun resolveRemovableStoragePath(context: Context, volumeId: String): String {
        val candidates = listOf(
            File("/storage/$volumeId"),
            File("/mnt/media_rw/$volumeId"),
            File("/mnt/$volumeId")
        )
        candidates.firstOrNull { it.exists() }?.let { return it.absolutePath }

        discoverStorageRoots(context).firstOrNull { root ->
            root.uuid.equals(volumeId, ignoreCase = true) ||
                root.path.substringAfterLast('/').equals(volumeId, ignoreCase = true) ||
                root.path.contains(volumeId, ignoreCase = true)
        }?.let { return it.path }

        try {
            val externalDirs = context.getExternalFilesDirs(null)
            for (dir in externalDirs) {
                if (dir == null) continue
                val full = dir.absolutePath
                val idx = full.indexOf("/Android/data")
                if (idx != -1) {
                    val root = full.substring(0, idx)
                    if (root.contains(volumeId, ignoreCase = true)) {
                        return root
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error resolving external storage dirs", e)
        }

        return "/storage/$volumeId"
    }

    /**
     * Queries the MediaStore DATA column for a given URI.
     */
    private fun queryDataColumn(context: Context, uri: Uri): String? {
        val projection = arrayOf(MediaStore.MediaColumns.DATA)
        try {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val colIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                    if (colIndex >= 0) {
                        return cursor.getString(colIndex)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query _data column for uri: $uri", e)
        }
        return null
    }

    /**
     * Sanitizes and normalizes filesystem storage paths:
     * - Heals duplicate storage prefixes (e.g. "/storage/emulated/0//storage/emulated/0/Download")
     * - Strips legacy prefixes like "raw:"
     * - Resolves symlinks (e.g. "/sdcard", "/storage/self/primary") to canonical storage paths
     * - Collapses consecutive slashes and trims trailing slashes
     */
    fun sanitizeAndNormalizePath(path: String?): String {
        if (path.isNullOrBlank()) return ""

        var normalized = path.trim().replace('\\', '/')

        if (normalized.startsWith("raw:", ignoreCase = true)) {
            normalized = normalized.substring(4).trim()
        }

        while (normalized.contains("//")) {
            normalized = normalized.replace("//", "/")
        }

        val emulatedPrefix = "/storage/emulated/0"
        while (normalized.startsWith("$emulatedPrefix$emulatedPrefix")) {
            normalized = normalized.removePrefix(emulatedPrefix)
        }
        while (normalized.startsWith("$emulatedPrefix/$emulatedPrefix")) {
            normalized = normalized.removePrefix(emulatedPrefix).trimStart('/')
            normalized = "$emulatedPrefix/$normalized"
        }

        if (normalized.length > 1 && normalized.endsWith('/')) {
            normalized = normalized.substring(0, normalized.length - 1)
        }

        try {
            val externalStorage = try {
                Environment.getExternalStorageDirectory()?.absolutePath
            } catch (_: Exception) { null } ?: "/storage/emulated/0"

            if (normalized.startsWith("/") && !normalized.startsWith(externalStorage)) {
                val candidate = File(normalized).canonicalPath
                if (candidate.startsWith(externalStorage)) {
                    normalized = candidate
                }
            }
        } catch (_: Exception) {}

        return normalized
    }

    /**
     * Set of standard audio file extensions.
     */
    val DEFAULT_AUDIO_EXTENSIONS = setOf(
        "mp3", "flac", "wav", "m4a", "aac", "ogg", "oga", "opus", "wma", "ape",
        "alac", "aiff", "dsd", "dsf", "dff", "mid", "midi"
    )

    /**
     * Checks if child is equal to or a subdirectory of parent.
     * Enforces path boundary check to avoid false matches (e.g., "Music2" will NOT match "Music").
     */
    fun isFolderSubdirectoryOrEqual(parentFolder: String, childPath: String): Boolean {
        val normParent = sanitizeAndNormalizePath(parentFolder)
        val normChild = sanitizeAndNormalizePath(childPath)

        if (normParent.isEmpty() || normChild.isEmpty()) return false

        if (normParent.equals(normChild, ignoreCase = true)) return true

        val parentPrefix = if (normParent.endsWith('/')) normParent else "$normParent/"
        return normChild.startsWith(parentPrefix, ignoreCase = true)
    }

    /**
     * Checks if childPath belongs to any of the specified parentFolders.
     */
    fun isPathInFolders(childPath: String?, parentFolders: Collection<String>): Boolean {
        if (parentFolders.isEmpty() || childPath.isNullOrBlank()) return false
        val normChild = sanitizeAndNormalizePath(childPath)
        val normParents = parentFolders.map { sanitizeAndNormalizePath(it) }.filter { it.isNotEmpty() }

        return normParents.any { normParent ->
            normParent.equals(normChild, ignoreCase = true) ||
                normChild.startsWith(if (normParent.endsWith('/')) normParent else "$normParent/", ignoreCase = true)
        }
    }

    /**
     * Checks if the given filename or path has an audio extension.
     */
    fun isAudioFile(fileNameOrPath: String, customAllowedFormats: Set<String>? = null): Boolean {
        val ext = fileNameOrPath.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext.isEmpty()) return false
        return customAllowedFormats?.contains(ext) ?: DEFAULT_AUDIO_EXTENSIONS.contains(ext)
    }

    /**
     * Extracts the relative folder path of a file with respect to a base folder.
     */
    fun extractFolderRelativePath(baseFolder: String, fullFilePath: String): String {
        val normBase = sanitizeAndNormalizePath(baseFolder)
        val normFull = sanitizeAndNormalizePath(fullFilePath)
        val parentDir = normFull.substringBeforeLast('/', "")
        if (parentDir.isEmpty() || parentDir.equals(normBase, ignoreCase = true)) {
            return ""
        }
        val basePrefix = if (normBase.endsWith('/')) normBase else "$normBase/"
        return if (parentDir.startsWith(basePrefix, ignoreCase = true)) {
            parentDir.removePrefix(basePrefix)
        } else {
            ""
        }
    }

    /**
     * Returns a list of standard common music/audio folders on the device that actually exist.
     * Useful for suggestions in MediaScanSettingsScreen even when the song library is empty.
     */
    fun getCommonMediaFolders(context: Context): List<String> {
        val candidates = mutableListOf<String>()

        try {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)?.absolutePath?.let { candidates.add(it) }
        } catch (_: Exception) {}

        try {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)?.absolutePath?.let { candidates.add(it) }
        } catch (_: Exception) {}

        try {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PODCASTS)?.absolutePath?.let { candidates.add(it) }
        } catch (_: Exception) {}

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_AUDIOBOOKS)?.absolutePath?.let { candidates.add(it) }
            } catch (_: Exception) {}
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_RECORDINGS)?.absolutePath?.let { candidates.add(it) }
            } catch (_: Exception) {}
        }

        val extStorage = try {
            Environment.getExternalStorageDirectory()
        } catch (_: Exception) { null } ?: File("/storage/emulated/0")

        listOf("Music", "Download", "Podcasts", "Audiobooks", "Recordings").forEach { sub ->
            candidates.add(File(extStorage, sub).absolutePath)
        }

        try {
            discoverStorageRoots(context)
                .filter { !it.isPrimary }
                .forEach { volume ->
                    val rootDir = File(volume.path)
                    val musicSub = File(rootDir, "Music")
                    if (musicSub.exists() && musicSub.isDirectory) {
                        candidates.add(musicSub.absolutePath)
                    } else {
                        candidates.add(rootDir.absolutePath)
                    }
                }
        } catch (_: Exception) {}

        return candidates
            .map { sanitizeAndNormalizePath(it) }
            .filter { path ->
                path.isNotEmpty() && try {
                    val file = File(path)
                    file.exists() && file.isDirectory && file.canRead()
                } catch (_: Exception) {
                    false
                }
            }
            .distinct()
            .sorted()
    }
}
