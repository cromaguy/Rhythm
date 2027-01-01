/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.presentation.screens

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Encodes and resolves hierarchical navigation paths for remote streaming folders (`remote://<service>/<id>:<name>/...`).
 */
object RemoteExplorerPath {
    const val SCHEME_PREFIX = "remote://"

    fun isRemotePath(path: String?): Boolean = path?.startsWith(SCHEME_PREFIX) == true

    fun serviceRootPath(serviceId: String): String {
        val cleanService = serviceId.trim().lowercase().ifBlank { "streaming" }
        return "$SCHEME_PREFIX$cleanService"
    }

    fun serviceId(path: String?): String? {
        if (!isRemotePath(path)) return null
        val remainder = path!!.removePrefix(SCHEME_PREFIX).trim('/')
        return remainder.substringBefore('/').takeIf { it.isNotBlank() }
    }

    fun appendSegment(
        currentPath: String?,
        serviceId: String,
        folderId: String,
        folderName: String
    ): String {
        val base = if (isRemotePath(currentPath)) {
            currentPath!!.trimEnd('/')
        } else {
            serviceRootPath(serviceId)
        }
        val encodedId = encodePart(folderId)
        val encodedName = encodePart(folderName.ifBlank { folderId })
        return "$base/$encodedId:$encodedName"
    }

    fun currentFolderId(path: String?): String? {
        val segments = rawFolderSegments(path)
        if (segments.isEmpty()) return null
        return decodeSegment(segments.last()).first
    }

    fun currentFolderName(path: String?): String? {
        val segments = rawFolderSegments(path)
        if (segments.isEmpty()) return null
        return decodeSegment(segments.last()).second
    }

    fun parentPath(path: String?, allowServiceRoot: Boolean): String? {
        if (!isRemotePath(path)) return null
        val svcId = serviceId(path) ?: return null
        val segments = rawFolderSegments(path)
        if (segments.isEmpty()) return null
        if (segments.size == 1) {
            return if (allowServiceRoot) serviceRootPath(svcId) else null
        }
        return buildString {
            append(serviceRootPath(svcId))
            for (i in 0 until segments.lastIndex) {
                append('/')
                append(segments[i])
            }
        }
    }

    fun breadcrumbSegments(
        path: String,
        serviceDisplayName: String,
        includeServiceRoot: Boolean
    ): List<Pair<String, String>> {
        if (!isRemotePath(path)) return emptyList()
        val svcId = serviceId(path) ?: return emptyList()
        val rootPath = serviceRootPath(svcId)
        val result = mutableListOf<Pair<String, String>>()
        if (includeServiceRoot) {
            val label = serviceDisplayName.ifBlank { svcId.replaceFirstChar { it.uppercaseChar() } }
            result.add(label to rootPath)
        }
        var built = rootPath
        for (rawSegment in rawFolderSegments(path)) {
            built = "$built/$rawSegment"
            val (_, name) = decodeSegment(rawSegment)
            result.add(name to built)
        }
        return result
    }

    private fun rawFolderSegments(path: String?): List<String> {
        if (!isRemotePath(path)) return emptyList()
        val remainder = path!!.removePrefix(SCHEME_PREFIX).trim('/')
        if (remainder.isEmpty()) return emptyList()
        val parts = remainder.split('/').filter { it.isNotEmpty() }
        return if (parts.size <= 1) emptyList() else parts.drop(1)
    }

    private fun encodePart(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun decodePart(value: String): String =
        URLDecoder.decode(value, "UTF-8")

    private fun decodeSegment(segment: String): Pair<String, String> {
        val sep = segment.indexOf(':')
        if (sep < 0) {
            val decoded = decodePart(segment)
            return decoded to decoded
        }
        val id = decodePart(segment.substring(0, sep))
        val name = decodePart(segment.substring(sep + 1))
        return id to name.ifBlank { id }
    }
}
