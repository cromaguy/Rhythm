/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.streaming.domain.model

import chromahub.rhythm.app.core.domain.model.SourceType

/**
 * Folder entry inside a remote streaming server library (e.g. Jellyfin or Subsonic/Navidrome).
 */
data class StreamingFolder(
    val id: String,
    val name: String,
    val parentId: String? = null,
    val itemCount: Int = 0,
    val artworkUri: String? = null,
    val sourceType: SourceType
)

/**
 * Child folders and audio tracks contained within a remote server directory.
 */
data class StreamingFolderContents(
    val folders: List<StreamingFolder> = emptyList(),
    val songs: List<StreamingSong> = emptyList()
)
