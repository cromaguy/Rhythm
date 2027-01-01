/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
package chromahub.rhythm.app.features.local.presentation.screens

import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.Icon

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import chromahub.rhythm.app.R
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.MediaScanMode
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.util.StoragePathUtils
import chromahub.rhythm.app.shared.presentation.components.common.ContentLoadingIndicator
import chromahub.rhythm.app.shared.presentation.components.common.DataProcessingLoader
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapeTarget
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShapeFor
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveOutlinedButton
import chromahub.rhythm.app.shared.presentation.theme.ExpressiveMaterialShape
import chromahub.rhythm.app.shared.presentation.theme.rememberExpressiveShape
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.HapticType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import chromahub.rhythm.app.features.streaming.domain.model.StreamingFolderContents
import chromahub.rhythm.app.features.streaming.presentation.screens.toLibrarySong
import chromahub.rhythm.app.infrastructure.provider.RhythmAlbumArtProvider
import java.util.Locale

// Data classes for explorer functionality
data class ExplorerItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val itemCount: Int,
    val type: ExplorerItemType,
    val song: Song? = null,
    val lastModifiedMs: Long = song?.dateModified ?: 0L
)

enum class ExplorerItemType {
    STORAGE, FOLDER, FILE
}

@Composable
private fun AnimateIn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visible = true
    }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 300, delayMillis = 50),
        label = "alpha"
    )

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    Box(
        modifier = modifier.graphicsLayer(
            alpha = alpha,
            scaleX = scale,
            scaleY = scale
        )
    ) {
        content()
    }
}

const val FOLDER_NAVIGATION_FORWARD = 1
const val FOLDER_NAVIGATION_BACKWARD = -1

fun resolveFolderNavigationDirection(initialPath: String?, targetPath: String?): Int =
    when {
        initialPath == targetPath -> FOLDER_NAVIGATION_FORWARD
        initialPath == null && targetPath != null -> FOLDER_NAVIGATION_FORWARD
        initialPath != null && targetPath == null -> FOLDER_NAVIGATION_BACKWARD
        initialPath != null && targetPath != null && isDescendantFolderPath(initialPath, targetPath) -> FOLDER_NAVIGATION_FORWARD
        initialPath != null && targetPath != null && isDescendantFolderPath(targetPath, initialPath) -> FOLDER_NAVIGATION_BACKWARD
        else -> FOLDER_NAVIGATION_FORWARD
    }

private fun isDescendantFolderPath(ancestorPath: String, candidatePath: String): Boolean {
    val normalizedAncestor = ancestorPath.replace('\\', '/').trimEnd('/')
    val normalizedCandidate = candidatePath.replace('\\', '/').trimEnd('/')
    if (normalizedAncestor == normalizedCandidate) return false
    return normalizedCandidate.startsWith("$normalizedAncestor/")
}

@Composable
fun SingleCardExplorerContent(
    songs: List<Song>,
    onSongClick: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onShowSongInfo: (Song) -> Unit,
    onPlayQueue: (List<Song>) -> Unit,
    onPlayQueueFromIndex: (List<Song>, Int) -> Unit,
    onShuffleQueue: (List<Song>) -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    appSettings: AppSettings,
    currentPath: String?,
    onPathChanged: (String?) -> Unit,
    onFolderSongsChanged: (List<Song>) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp,
    reloadTrigger: Int = 0,
    onCreatePlaylist: (String) -> Unit = { _ -> },
    musicViewModel: MusicViewModel,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    isSelectionMode: Boolean = false,
    selectedSongIds: Set<String> = emptySet(),
    onSongLongPress: (Song) -> Unit = {},
    onSongSelectionToggle: (Song) -> Unit = {},
    multiSelectionState: chromahub.rhythm.app.features.local.presentation.viewmodel.MultiSelectionStateHolder? = null,
    explorerSortOrder: ExplorerSortOrder = ExplorerSortOrder.FILENAME_ASC,
    isStreamingMode: Boolean = false,
    unifiedLibraryEnabled: Boolean = false,
    streamingServiceId: String = "",
    streamingServiceName: String = "",
    streamingServiceConnected: Boolean = false,
    onLoadRemoteFolder: (suspend (folderId: String?) -> Result<StreamingFolderContents>)? = null,
    onCollectRemoteFolderSongs: (suspend (folderId: String) -> List<Song>)? = null,
    onStreamingAddToQueue: ((Song) -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = context as Activity
    val folderActionScope = rememberCoroutineScope()
    val isPureStreamingExplorer = isStreamingMode && !unifiedLibraryEnabled
    val showRemoteRootInUnified = !isStreamingMode && unifiedLibraryEnabled && streamingServiceConnected && onLoadRemoteFolder != null
    val resolvedServiceId = streamingServiceId.trim().lowercase().ifBlank { "streaming" }
    
    // State for creating playlist from folder
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var folderSongsForPlaylist by remember { mutableStateOf<List<Song>>(emptyList()) }
    var playlistNamePrefix by remember { mutableStateOf("") }
    
    val playlists by musicViewModel.playlists.collectAsState()

    var hasStoragePermission by remember {
        mutableStateOf(StoragePathUtils.hasAudioStoragePermission(context))
    }

    var showPermissionDialog by remember { mutableStateOf(false) }
    var isLoadingDirectory by remember { mutableStateOf(false) }
    var isInitialLoading by remember { mutableStateOf(true) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = StoragePathUtils.hasAudioStoragePermission(context)
                hasStoragePermission = granted
                showPermissionDialog = !granted
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(hasStoragePermission) {
        showPermissionDialog = !hasStoragePermission
    }

    if (!isPureStreamingExplorer && (!hasStoragePermission || showPermissionDialog)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(80.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shadowElevation = 0.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = RhythmIcons.Folder,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Text(
                        text = context.getString(R.string.storage_permission_required),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = context.getString(R.string.storage_permission_desc),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.2
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)

                            when {
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                                    ActivityCompat.requestPermissions(
                                        activity,
                                        arrayOf(Manifest.permission.READ_MEDIA_AUDIO),
                                        1001
                                    )
                                }
                                else -> {
                                    ActivityCompat.requestPermissions(
                                        activity,
                                        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                                        1001
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = if (hasStoragePermission) RhythmIcons.Check else MaterialSymbolIcon("lock"),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hasStoragePermission) "Permission Granted" else "Grant Permission",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = RhythmIcons.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = context.getString(R.string.storage_permission_audio_only),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = MaterialTheme.typography.bodySmall.lineHeight * 1.2
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val audioExtensions = remember {
        setOf("mp3", "flac", "m4a", "mp4", "aac", "ogg", "wav", "wma", "aiff", "aif", "opus", "opa", "mkv", "mka", "ac3", "ac4", "eac", "eac3", "dts", "dtshd", "dtsx", "truehd", "alac", "m4b", "oga", "mid", "midi", "adts", "ape", "wv", "tta", "tak", "dsf", "dff", "dsd", "mhm", "mhm1")
    }

    var songPathMap by remember { mutableStateOf<Map<String, Song>>(emptyMap()) }
    var isPathMapLoading by remember { mutableStateOf(true) }
    var songPathMapVersion by remember { mutableIntStateOf(0) }
    
    LaunchedEffect(songs) {
        isPathMapLoading = true
        songPathMap = withContext(Dispatchers.IO) {
            buildSongPathMap(songs, context)
        }
        songPathMapVersion++
        isPathMapLoading = false
    }

    var currentItems by remember { mutableStateOf<List<ExplorerItem>>(emptyList()) }
    val pinnedFolders by appSettings.pinnedFolders.collectAsState()
    val mediaScanMode by appSettings.mediaScanMode.collectAsState()
    val whitelistedFolders by appSettings.whitelistedFolders.collectAsState()
    val breadcrumbScrollState = rememberLazyListState()

    LaunchedEffect(currentItems, currentPath) {
        if (currentItems.isNotEmpty()) {
            isLoadingDirectory = false
            isInitialLoading = false
        }
    }

    val directoryCache = remember { mutableMapOf<String?, List<ExplorerItem>>() }
    var lastCacheVersion by remember { mutableIntStateOf(-1) }
    var debounceJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var remoteLoadError by remember { mutableStateOf<String?>(null) }
    val remoteContextKey = "$isStreamingMode|$unifiedLibraryEnabled|$resolvedServiceId|$streamingServiceConnected"
    var lastRemoteContextKey by remember { mutableStateOf(remoteContextKey) }

    val preferSongArtwork by appSettings.preferSongArtwork.collectAsState()
    val losslessArtwork by appSettings.isLosslessArtworkActive.collectAsState()

    LaunchedEffect(remoteContextKey) {
        if (lastRemoteContextKey != remoteContextKey) {
            directoryCache.clear()
            remoteLoadError = null
            lastRemoteContextKey = remoteContextKey
            if (RemoteExplorerPath.isRemotePath(currentPath)) {
                val pathService = RemoteExplorerPath.serviceId(currentPath)
                if (!streamingServiceConnected || (pathService != null && !pathService.equals(resolvedServiceId, ignoreCase = true))) {
                    onPathChanged(null)
                }
            }
        }
    }

    suspend fun loadExplorerItemsForPath(targetPath: String?): Pair<List<ExplorerItem>, String?> {
        val isRemoteTarget = RemoteExplorerPath.isRemotePath(targetPath) || (isPureStreamingExplorer && targetPath == null)
        if (isRemoteTarget) {
            val loader = onLoadRemoteFolder
            if (loader == null || !streamingServiceConnected) {
                return emptyList<ExplorerItem>() to "Streaming service is not connected"
            }
            val remoteFolderId = RemoteExplorerPath.currentFolderId(targetPath)
            val result = loader.invoke(remoteFolderId)
            return result.fold(
                onSuccess = { contents ->
                    val activeSvc = RemoteExplorerPath.serviceId(targetPath) ?: resolvedServiceId
                    val folderItems = contents.folders.map { folder ->
                        ExplorerItem(
                            name = folder.name,
                            path = RemoteExplorerPath.appendSegment(targetPath, activeSvc, folder.id, folder.name),
                            isDirectory = true,
                            itemCount = folder.itemCount,
                            type = ExplorerItemType.FOLDER,
                            song = null
                        )
                    }
                    val songItems = contents.songs.map { streamingSong ->
                        val mappedSong = streamingSong.toLibrarySong()
                        ExplorerItem(
                            name = mappedSong.title,
                            path = mappedSong.uri.toString(),
                            isDirectory = false,
                            itemCount = 1,
                            type = ExplorerItemType.FILE,
                            song = mappedSong,
                            lastModifiedMs = mappedSong.dateModified
                        )
                    }
                    (folderItems + songItems) to null
                },
                onFailure = { error ->
                    emptyList<ExplorerItem>() to (error.message ?: "Failed to load remote folders")
                }
            )
        }

        return if (targetPath == null) {
            val localRoots = getStorageRoots(context, mediaScanMode, whitelistedFolders)
            if (showRemoteRootInUnified) {
                val remoteRoot = ExplorerItem(
                    name = streamingServiceName.ifBlank { "Cloud Library" },
                    path = RemoteExplorerPath.serviceRootPath(resolvedServiceId),
                    isDirectory = true,
                    itemCount = 0,
                    type = ExplorerItemType.STORAGE,
                    song = null
                )
                (localRoots + remoteRoot) to null
            } else {
                localRoots to null
            }
        } else {
            getDirectoryContentsOptimized(
                directoryPath = targetPath,
                songPathMap = songPathMap,
                context = context,
                mediaScanMode = mediaScanMode,
                whitelistedFolders = whitelistedFolders,
                preferSongArtwork = preferSongArtwork,
                losslessArtwork = losslessArtwork
            ) to null
        }
    }

    LaunchedEffect(reloadTrigger) {
        if (reloadTrigger > 0) {
            hasStoragePermission = StoragePathUtils.hasAudioStoragePermission(context)
            directoryCache.clear()
            val cacheKey = currentPath
            debounceJob?.cancel()
            val isRemoteTarget = RemoteExplorerPath.isRemotePath(currentPath) || (isPureStreamingExplorer && currentPath == null)
            if (currentPath != null && !isRemoteTarget && isPathMapLoading) {
                isLoadingDirectory = true
                return@LaunchedEffect
            }

            isLoadingDirectory = true
            try {
                val (items, loadErr) = withContext(Dispatchers.IO) {
                    loadExplorerItemsForPath(currentPath)
                }
                remoteLoadError = loadErr
                val sortedItems = ExplorerSortPolicy.sortItems(items, explorerSortOrder)
                currentItems = sortedItems
                if (loadErr == null) {
                    directoryCache[cacheKey] = sortedItems
                }
            } catch (_: Exception) {
                currentItems = emptyList()
            } finally {
                isLoadingDirectory = false
                isInitialLoading = false
            }
        }
    }

    LaunchedEffect(currentPath, songPathMap, mediaScanMode, whitelistedFolders, hasStoragePermission, remoteContextKey) {
        debounceJob?.cancel()
        val isRemoteTarget = RemoteExplorerPath.isRemotePath(currentPath) || (isPureStreamingExplorer && currentPath == null)
        if (!isPureStreamingExplorer && !isRemoteTarget && !hasStoragePermission) {
            isLoadingDirectory = false
            isInitialLoading = false
            return@LaunchedEffect
        }
        val cacheKey = currentPath

        if (currentPath != null && !isRemoteTarget && isPathMapLoading) {
            isLoadingDirectory = true
            return@LaunchedEffect
        }

        if (!isRemoteTarget && lastCacheVersion != songPathMapVersion) {
            android.util.Log.d("LibraryScreen", "SongPathMap version changed, clearing cache")
            directoryCache.clear()
            lastCacheVersion = songPathMapVersion
        }

        val cached = directoryCache[cacheKey]
        if (cached != null) {
            remoteLoadError = null
            isLoadingDirectory = false
            isInitialLoading = false
            currentItems = cached
        } else {
            isLoadingDirectory = true
            currentItems = emptyList()

            debounceJob = launch {
                try {
                    val (items, loadErr) = withContext(Dispatchers.IO) {
                        loadExplorerItemsForPath(currentPath)
                    }
                    val sortedItems = ExplorerSortPolicy.sortItems(items, explorerSortOrder)
                    if (isActive) {
                        remoteLoadError = loadErr
                        currentItems = sortedItems
                        if (loadErr == null) {
                            if (directoryCache.size >= 20) {
                                directoryCache.remove(directoryCache.keys.first())
                            }
                            directoryCache[cacheKey] = sortedItems
                        }
                    }
                } catch (e: Exception) {
                    if (isActive) {
                        android.util.Log.e("LibraryScreen", "Error loading directory $currentPath", e)
                        isInitialLoading = false
                        currentItems = directoryCache[cacheKey] ?: emptyList()
                    }
                } finally {
                    if (isActive) {
                        isLoadingDirectory = false
                        isInitialLoading = false
                    }
                }
            }
        }
    }

    val sortedCurrentItems = remember(currentItems, explorerSortOrder) {
        ExplorerSortPolicy.sortItems(currentItems, explorerSortOrder)
    }

    val currentFolderSongs = remember(sortedCurrentItems) {
        sortedCurrentItems.filter { it.type == ExplorerItemType.FILE && it.song != null }
            .mapNotNull { it.song }
    }

    LaunchedEffect(currentFolderSongs) {
        onFolderSongsChanged(currentFolderSongs)
    }

    fun resolveParentNavigationPath(path: String): String? {
        return if (RemoteExplorerPath.isRemotePath(path)) {
            RemoteExplorerPath.parentPath(path, allowServiceRoot = !isPureStreamingExplorer)
        } else {
            getParentPath(path)
        }
    }

    val onCreatePlaylistFromFolder: ((ExplorerItem) -> Unit)? = if (isStreamingMode) null else { folderItem ->
        if (RemoteExplorerPath.isRemotePath(folderItem.path)) {
            val remoteId = RemoteExplorerPath.currentFolderId(folderItem.path)
            val collector = onCollectRemoteFolderSongs
            if (remoteId != null && collector != null) {
                folderActionScope.launch {
                    val folderSongs = collector.invoke(remoteId)
                    if (folderSongs.isNotEmpty()) {
                        folderSongsForPlaylist = folderSongs
                        playlistNamePrefix = folderItem.name
                        showCreatePlaylistDialog = true
                    }
                }
            }
        } else {
            val folderSongs = findSongsInFolder(folderItem.path, songPathMap, songs, context)
            if (folderSongs.isNotEmpty()) {
                folderSongsForPlaylist = folderSongs
                playlistNamePrefix = folderItem.name
                showCreatePlaylistDialog = true
            }
        }
    }

    val onQueueFolder: (ExplorerItem) -> Unit = { folderItem ->
        if (RemoteExplorerPath.isRemotePath(folderItem.path)) {
            val remoteId = RemoteExplorerPath.currentFolderId(folderItem.path)
            val collector = onCollectRemoteFolderSongs
            if (remoteId != null && collector != null) {
                folderActionScope.launch {
                    val folderSongs = collector.invoke(remoteId)
                    if (folderSongs.isNotEmpty()) {
                        if (isStreamingMode && onStreamingAddToQueue != null) {
                            folderSongs.forEach { onStreamingAddToQueue(it) }
                        } else {
                            musicViewModel.addSongsToQueue(folderSongs)
                        }
                    }
                }
            }
        } else {
            val folderSongs = findSongsInFolder(folderItem.path, songPathMap, songs, context)
            if (folderSongs.isNotEmpty()) {
                musicViewModel.addSongsToQueue(folderSongs)
            }
        }
    }

    BackHandler(enabled = currentPath != null && !isSelectionMode) {
        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
        onPathChanged(resolveParentNavigationPath(currentPath!!))
    }

    AnimatedContent(
        targetState = currentPath,
        label = "ExplorerFolderNavigation",
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            val direction = resolveFolderNavigationDirection(
                initialPath = initialState,
                targetPath = targetState
            )
            val slideIn = slideInHorizontally { width ->
                if (direction == FOLDER_NAVIGATION_FORWARD) width else -width
            } + fadeIn()
            val slideOut = slideOutHorizontally { width ->
                if (direction == FOLDER_NAVIGATION_FORWARD) -width else width
            } + fadeOut()

            slideIn.togetherWith(slideOut)
        }
    ) { activePath ->
        val rawItemsForActivePath = directoryCache[activePath] ?: if (activePath == currentPath) currentItems else emptyList()
        val itemsForActivePath = remember(rawItemsForActivePath, explorerSortOrder) {
            ExplorerSortPolicy.sortItems(rawItemsForActivePath, explorerSortOrder)
        }
        val isPathLoading = (isLoadingDirectory || isInitialLoading || (isPathMapLoading && activePath != null)) && itemsForActivePath.isEmpty()
        val pathFolderSongs = remember(itemsForActivePath) {
            itemsForActivePath.filter { it.type == ExplorerItemType.FILE && it.song != null }.mapNotNull { it.song }
        }
        val localListState = if (activePath == currentPath) listState else rememberLazyListState()

        LazyColumn(
            state = localListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = LocalLibraryListTopInset.current + 16.dp,
                bottom = bottomPadding + 80.dp
            ),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            if (isPathLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ContentLoadingIndicator(
                                modifier = Modifier.size(48.dp)
                            )

                            Text(
                                text = if (isInitialLoading && activePath == null) {
                                    "Initializing Explorer..."
                                } else if (isPathMapLoading) {
                                    "Indexing music files..."
                                } else {
                                    "Loading directory..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!isInitialLoading && activePath == null && itemsForActivePath.any { it.type == ExplorerItemType.STORAGE }) {
                val storageItems = itemsForActivePath.filter { it.type == ExplorerItemType.STORAGE }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = RhythmIcons.Storage,
                            contentDescription = stringResource(R.string.cd_storage),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = context.getString(R.string.library_storage_locations),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                itemsIndexed(
                    items = storageItems,
                    key = { _, item -> "storage_${item.path}" }
                ) { index, item ->
                    ExplorerItemCard(
                        item = item,
                        onItemClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                            onPathChanged(item.path)
                        },
                        onSongClick = onSongClick,
                        onAddToPlaylist = onAddToPlaylist,
                        onAddToQueue = onAddToQueue,
                        onShowSongInfo = onShowSongInfo,
                        onAddToBlacklist = { song -> appSettings.addToBlacklist(song.id) },
                        haptics = haptics,
                        isPinned = false,
                        onPinToggle = null,
                        onPlayFolder = null,
                        onAddFolderToQueue = null,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        itemShape = groupedLibraryItemShape(index, storageItems.size)
                    )
                }
            }

            if (!isInitialLoading && activePath == null && pinnedFolders.isNotEmpty()) {
                val existingPinnedFolders = pinnedFolders.filter { pinnedPath ->
                    if (RemoteExplorerPath.isRemotePath(pinnedPath)) {
                        (isStreamingMode || unifiedLibraryEnabled) && streamingServiceConnected &&
                            RemoteExplorerPath.serviceId(pinnedPath).equals(resolvedServiceId, ignoreCase = true)
                    } else if (isPureStreamingExplorer) {
                        false
                    } else {
                        try {
                            val file = File(pinnedPath)
                            file.exists() && file.isDirectory && file.canRead()
                        } catch (e: Exception) {
                            false
                        }
                    }
                }

                if (existingPinnedFolders.isNotEmpty()) {
                    val pinnedFolderItems = existingPinnedFolders.map { folderPath ->
                        val isRemotePin = RemoteExplorerPath.isRemotePath(folderPath)
                        val folderName = if (isRemotePin) {
                            RemoteExplorerPath.currentFolderName(folderPath) ?: folderPath
                        } else {
                            File(folderPath).name
                        }
                        val itemCount = if (isRemotePin) 0 else countAudioFilesInDirectoryShallow(File(folderPath), audioExtensions)
                        ExplorerItem(
                            name = folderName,
                            path = folderPath,
                            isDirectory = true,
                            itemCount = itemCount,
                            type = ExplorerItemType.FOLDER,
                            song = null
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = RhythmIcons.Pushpin,
                                contentDescription = stringResource(R.string.cd_pinned),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = context.getString(R.string.library_pinned_folders),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    itemsIndexed(
                        items = pinnedFolderItems,
                        key = { _, item -> "pinned_${item.path}" }
                    ) { index, item ->
                        ExplorerItemCard(
                            item = item,
                            onItemClick = {
                                HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                onPathChanged(item.path)
                            },
                            onSongClick = onSongClick,
                            onAddToPlaylist = onAddToPlaylist,
                            onAddToQueue = onAddToQueue,
                            onShowSongInfo = onShowSongInfo,
                            onAddToBlacklist = { song -> appSettings.addToBlacklist(song.id) },
                            haptics = haptics,
                            isPinned = true,
                            onPinToggle = {
                                appSettings.removeFolderFromPinned(item.path)
                            },
                            onPlayFolder = onCreatePlaylistFromFolder,
                            onAddFolderToQueue = onQueueFolder,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            itemShape = groupedLibraryItemShape(index, pinnedFolderItems.size)
                        )
                    }
                }
            }

            val nonStorageItems = if (activePath == null) {
                itemsForActivePath.filter { it.type != ExplorerItemType.STORAGE }
            } else {
                itemsForActivePath
            }
            if (!isPathLoading && nonStorageItems.isNotEmpty()) {
                itemsIndexed(
                    items = nonStorageItems,
                    key = { _, item -> 
                        if (item.type == ExplorerItemType.FILE && item.song != null) {
                            "song_${item.song.id}"
                        } else {
                            "${item.type}_${item.path}_${item.name}"
                        }
                    }
                ) { index, item ->
                    ExplorerItemCard(
                        item = item,
                        onItemClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)

                            when (item.type) {
                                ExplorerItemType.STORAGE, ExplorerItemType.FOLDER -> {
                                    onPathChanged(item.path)
                                }
                                ExplorerItemType.FILE -> {
                                    item.song?.let { song ->
                                        if (isSelectionMode) {
                                            onSongSelectionToggle(song)
                                        } else {
                                            val songIndex = pathFolderSongs.indexOfFirst {
                                                it.id == song.id || (it.path != null && it.path == song.path)
                                            }
                                            if (songIndex >= 0) {
                                                onPlayQueueFromIndex(pathFolderSongs, songIndex)
                                            } else {
                                                onPlayQueueFromIndex(listOf(song), 0)
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        onSongClick = onSongClick,
                        onAddToPlaylist = onAddToPlaylist,
                        onAddToQueue = onAddToQueue,
                        onShowSongInfo = onShowSongInfo,
                        onAddToBlacklist = { song -> appSettings.addToBlacklist(song.id) },
                        haptics = haptics,
                        isPinned = pinnedFolders.contains(item.path),
                        onPinToggle = if (item.type == ExplorerItemType.FOLDER) {
                            {
                                if (pinnedFolders.contains(item.path)) {
                                    appSettings.removeFolderFromPinned(item.path)
                                } else {
                                    appSettings.addFolderToPinned(item.path)
                                }
                            }
                        } else null,
                        onPlayFolder = if (item.type == ExplorerItemType.FOLDER) onCreatePlaylistFromFolder else null,
                        onAddFolderToQueue = if (item.type == ExplorerItemType.FOLDER) onQueueFolder else null,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        itemShape = groupedLibraryItemShape(index, nonStorageItems.size),
                        isSelected = item.song?.let { selectedSongIds.contains(it.id) } ?: false,
                        isSelectionMode = isSelectionMode,
                        selectionIndex = item.song?.let { multiSelectionState?.getSelectionIndex(it.id) },
                        onLongPress = { item.song?.let { onSongLongPress(it) } }
                    )
                }
            }

            if (!isInitialLoading && itemsForActivePath.isEmpty() && !isPathLoading) {
                item {
                    val cookieShape = rememberExpressiveShape(ExpressiveMaterialShape.COOKIE_12)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            )
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 28.dp, vertical = 32.dp)
                            ) {
                                Surface(
                                    shape = cookieShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(72.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = MaterialSymbolIcon("folder_off"),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = if (activePath == null)
                                        context.getString(R.string.explorer_no_storage)
                                    else
                                        context.getString(R.string.explorer_empty_folder),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = remoteLoadError ?: if (activePath == null)
                                        context.getString(R.string.explorer_no_storage_desc)
                                    else
                                        context.getString(R.string.explorer_empty_folder_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                if (!isPureStreamingExplorer && !RemoteExplorerPath.isRemotePath(activePath) && (!hasStoragePermission || activePath == null)) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        shape = RoundedCornerShape(12.dp),
                                        tonalElevation = 0.dp,
                                        modifier = Modifier.padding(top = 20.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = RhythmIcons.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = context.getString(R.string.library_check_permissions),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (activePath != null) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    ExpressiveOutlinedButton(
                                        onClick = {
                                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                            onPathChanged(resolveParentNavigationPath(activePath))
                                        },
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = RhythmIcons.Back,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = context.getString(R.string.library_go_back),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    
    // Create playlist dialog for folder
    if (showCreatePlaylistDialog) {
        val scope = rememberCoroutineScope()
        var playlistName by remember { mutableStateOf(playlistNamePrefix) }
        var isCreating by remember { mutableStateOf(false) }
        var isError by remember { mutableStateOf(false) }
        
        AlertDialog(
            onDismissRequest = {
                if (!isCreating) {
                    showCreatePlaylistDialog = false
                    folderSongsForPlaylist = emptyList()
                    playlistNamePrefix = ""
                }
            },
            icon = {
                Icon(
                    imageVector = RhythmIcons.AddToPlaylist,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    "Create Playlist from Folder",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    if (isCreating) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                        ) {
                            DataProcessingLoader(
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = context.resources.getQuantityString(R.plurals.library_creating_playlist, folderSongsForPlaylist.size, folderSongsForPlaylist.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            "Add ${folderSongsForPlaylist.size} ${if (folderSongsForPlaylist.size == 1) "song" else "songs"} to a new playlist",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = playlistName,
                            onValueChange = { 
                                playlistName = it
                                isError = it.isBlank()
                            },
                            label = { Text(stringResource(R.string.playlist_name_field)) },
                            isError = isError,
                            supportingText = {
                                if (isError) {
                                    Text(
                                        text = context.getString(R.string.library_playlist_name_empty),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                if (!isCreating) {
                    Button(
                        onClick = {
                            if (playlistName.isBlank()) {
                                isError = true
                            } else {
                                isCreating = true
                                scope.launch {
                                    try {
                                        musicViewModel.createPlaylist(playlistName, folderSongsForPlaylist)
                                        Log.d("LibraryScreen", "Successfully created playlist '$playlistName' with ${folderSongsForPlaylist.size} songs")
                                        showCreatePlaylistDialog = false
                                        folderSongsForPlaylist = emptyList()
                                        playlistNamePrefix = ""
                                        isCreating = false
                                    } catch (e: Exception) {
                                        Log.e("LibraryScreen", "Error creating playlist", e)
                                        isCreating = false
                                    }
                                }
                            }
                        },
                        enabled = playlistName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = RhythmIcons.AddToPlaylist,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_create))
                    }
                }
            },
            dismissButton = {
                if (!isCreating) {
                    OutlinedButton(
                        onClick = {
                            showCreatePlaylistDialog = false
                            folderSongsForPlaylist = emptyList()
                            playlistNamePrefix = ""
                        }
                    ) {
                        Icon(
                            imageVector = RhythmIcons.Close,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.ui_cancel))
                    }
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

fun getStorageRoots(
    context: android.content.Context,
    mediaScanMode: MediaScanMode = MediaScanMode.BLACKLIST,
    whitelistedFolders: List<String> = emptyList()
): List<ExplorerItem> {
    val items = try {
        StoragePathUtils.discoverStorageRoots(context).map { root ->
            ExplorerItem(
                name = root.label,
                path = root.path,
                isDirectory = true,
                itemCount = 0,
                type = ExplorerItemType.STORAGE,
                song = null
            )
        }
    } catch (e: Exception) {
        android.util.Log.e("LibraryScreen", "Error getting storage roots", e)
        emptyList()
    }

    if (mediaScanMode == MediaScanMode.WHITELIST && whitelistedFolders.isNotEmpty()) {
        val filtered = items.filter { root ->
            whitelistedFolders.any { wl -> isFolderRelevantToWhitelist(root.path, wl) }
        }
        if (filtered.isNotEmpty()) return filtered
    }

    return items
}

fun getParentDirectory(uriString: String): String {
    return try {
        val uri = (uriString).toUri()
        val path = uri.path ?: ""
        val lastSlashIndex = path.lastIndexOf('/')
        if (lastSlashIndex > 0) {
            path.substring(0, lastSlashIndex)
        } else {
            path
        }
    } catch (e: Exception) {
        ""
    }
}

fun getParentPath(path: String): String? {
    val lastSlashIndex = path.lastIndexOf('/')
    return if (lastSlashIndex > 0) {
        path.substring(0, lastSlashIndex)
    } else {
        null
    }
}

fun getRootDirectories(songs: List<Song>): List<ExplorerItem> {
    val directories = mutableListOf<String>()

    songs.forEach { song ->
        try {
            val uri = (song.uri.toString()).toUri()
            val path = uri.path ?: ""
            val dirPath = path.substringBeforeLast('/', "")

            if (dirPath.isNotEmpty()) {
                val normalizedDir = dirPath.replace("//", "/")
                if (!directories.contains(normalizedDir)) {
                    directories.add(normalizedDir)
                }
            }
        } catch (e: Exception) {
            // Skip
        }
    }

    return directories.map { dirPath ->
        val itemCount = songs.count { song ->
            try {
                val songPath = (song.uri.toString()).toUri().path ?: ""
                val songDir = songPath.substringBeforeLast('/', "")
                songDir == dirPath
            } catch (e: Exception) {
                false
            }
        }

        val dirName = dirPath.substringAfterLast('/').takeIf { it.isNotEmpty() } ?: dirPath

        ExplorerItem(
            name = dirName,
            path = dirPath,
            isDirectory = true,
            itemCount = itemCount,
            type = ExplorerItemType.FOLDER,
            song = null
        )
    }
}

fun getAudioFileCountSongsInDirectory(
    songs: List<Song>,
    directoryPath: String,
    audioExtensions: Set<String>
): Int {
    return songs.count { song ->
        try {
            val songPath = (song.uri.toString()).toUri().path ?: ""
            val normalizedSongPath = songPath.replace("//", "/")
            val normalizedDirPath = directoryPath.replace("//", "/")

            normalizedSongPath.startsWith(normalizedDirPath) && normalizedSongPath != normalizedDirPath
        } catch (e: Exception) {
            false
        }
    }
}

fun isFolderRelevantToWhitelist(folderPath: String, whitelistedFolder: String): Boolean {
    val normFolder = StoragePathUtils.sanitizeAndNormalizePath(folderPath)
    val normWl = StoragePathUtils.sanitizeAndNormalizePath(whitelistedFolder)
    if (normFolder.isEmpty() || normWl.isEmpty()) return false

    if (normFolder.equals(normWl, ignoreCase = true)) return true

    val wlPrefix = if (normWl.endsWith('/')) normWl else "$normWl/"
    if (normFolder.startsWith(wlPrefix, ignoreCase = true)) return true

    val folderPrefix = if (normFolder.endsWith('/')) normFolder else "$normFolder/"
    if (normWl.startsWith(folderPrefix, ignoreCase = true)) return true

    return false
}

fun getDirectoryContentsOptimized(
    directoryPath: String,
    songPathMap: Map<String, Song>,
    context: android.content.Context,
    mediaScanMode: MediaScanMode = MediaScanMode.BLACKLIST,
    whitelistedFolders: List<String> = emptyList(),
    preferSongArtwork: Boolean = false,
    losslessArtwork: Boolean = false,
    fileUriBuilder: (File) -> android.net.Uri? = { android.net.Uri.fromFile(it) }
): List<ExplorerItem> {
    val startTime = System.currentTimeMillis()
    android.util.Log.d("LibraryScreen", "Loading directory: $directoryPath (Android ${Build.VERSION.SDK_INT})")
    
    val items = mutableListOf<ExplorerItem>()
    val normalizedDirPath = directoryPath.replace("\\", "/").replace("//", "/").trimEnd('/')
    val audioExtensions = setOf("mp3", "flac", "m4a", "mp4", "aac", "ogg", "wav", "wma", "aiff", "aif", "opus", "opa", "mkv", "mka", "ac3", "ac4", "eac", "eac3", "dts", "dtshd", "dtsx", "truehd", "alac", "m4b", "oga", "mid", "midi", "adts", "ape", "wv", "tta", "tak", "dsf", "dff", "dsd", "mhm", "mhm1")
    
    val subdirectorySongCounts = mutableMapOf<String, Int>()
    val directoriesWithSongs = mutableSetOf<String>()
    val songsInCurrentDir = mutableListOf<Pair<String, Song>>()
    
    songPathMap.forEach { (rawSongPath, song) ->
        try {
            val normalizedSongPath = rawSongPath.replace("\\", "/").replace("//", "/").trimEnd('/')
            val parentDir = File(normalizedSongPath).parent?.replace("\\", "/")?.replace("//", "/")?.trimEnd('/') ?: return@forEach
            
            if (parentDir == normalizedDirPath) {
                songsInCurrentDir.add(normalizedSongPath to song)
            } else if (parentDir.startsWith("$normalizedDirPath/")) {
                val relativePath = parentDir.removePrefix("$normalizedDirPath/")
                val firstSlash = relativePath.indexOf('/')
                val immediateChild = if (firstSlash > 0) {
                    relativePath.substring(0, firstSlash)
                } else {
                    relativePath
                }
                val childPath = "$normalizedDirPath/$immediateChild"
                subdirectorySongCounts[childPath] = (subdirectorySongCounts[childPath] ?: 0) + 1
                directoriesWithSongs.add(childPath)
            }
        } catch (e: Exception) {
            // Skip
        }
    }
    
    android.util.Log.d("LibraryScreen", "Found ${songsInCurrentDir.size} songs in current dir, ${subdirectorySongCounts.size} subdirs with songs")
    
    try {
        val directory = File(directoryPath)
        if (!directory.exists()) {
            android.util.Log.d("LibraryScreen", "Directory does not exist: $directoryPath")
            return items
        }
        
        val files = try {
            directory.listFiles()
        } catch (e: SecurityException) {
            android.util.Log.w("LibraryScreen", "Cannot list files for $directoryPath due to permissions, using MediaStore fallback", e)
            null
        } catch (e: Exception) {
            android.util.Log.e("LibraryScreen", "Error listing files for $directoryPath", e)
            null
        }
        
        if (files != null) {
            android.util.Log.d("LibraryScreen", "File system listing succeeded, found ${files.size} items")
            files.forEach { file ->
                try {
                    if (file.isDirectory) {
                        if (!file.name.startsWith(".")) {
                            val folderPath = file.absolutePath.replace("\\", "/").replace("//", "/").trimEnd('/')

                            if (mediaScanMode == MediaScanMode.WHITELIST && whitelistedFolders.isNotEmpty()) {
                                val isRelevant = whitelistedFolders.any { wl ->
                                    isFolderRelevantToWhitelist(folderPath, wl)
                                }
                                if (!isRelevant) {
                                    return@forEach
                                }
                            } else if (file.name.equals("Android", ignoreCase = true)) {
                                return@forEach
                            }
                            
                            var audioCount = subdirectorySongCounts[folderPath] ?: 0
                            
                            if (audioCount == 0) {
                                try {
                                    val canonicalPath = file.canonicalPath.replace("\\", "/").replace("//", "/").trimEnd('/')
                                    audioCount = subdirectorySongCounts[canonicalPath] ?: 0
                                } catch (e: Exception) {
                                    // Ignore
                                }
                            }
                            
                            if (audioCount == 0) {
                                val folderPrefix = "$folderPath/"
                                audioCount = songPathMap.keys.count { it.startsWith(folderPrefix) }
                            }

                            var shouldIncludeDir = audioCount > 0
                            if (!shouldIncludeDir && (file.canRead() || file.list() != null)) {
                                val (diskCount, hasReadableSubdirs) = inspectDirectoryAudioBounded(file, audioExtensions)
                                audioCount = diskCount
                                shouldIncludeDir = diskCount > 0 || hasReadableSubdirs
                            }
                            
                            if (shouldIncludeDir) {
                                items.add(ExplorerItem(
                                    name = file.name,
                                    path = file.absolutePath,
                                    isDirectory = true,
                                    itemCount = audioCount,
                                    type = ExplorerItemType.FOLDER,
                                    song = null
                                ))
                            }
                        }
                    } else if (file.isFile) {
                        val extension = file.extension.lowercase()
                        if (extension in audioExtensions) {
                            if (mediaScanMode == MediaScanMode.WHITELIST && whitelistedFolders.isNotEmpty()) {
                                val isFileWhitelisted = StoragePathUtils.isPathInFolders(file.absolutePath, whitelistedFolders) ||
                                    file.parent?.let { StoragePathUtils.isPathInFolders(it, whitelistedFolders) } == true
                                if (!isFileWhitelisted) {
                                    return@forEach
                                }
                            }

                            val normalizedPath = file.absolutePath.replace("\\", "/").replace("//", "/")
                            var song = songPathMap[normalizedPath]
                            
                            if (song == null) {
                                song = songPathMap[file.absolutePath]
                            }
                            
                            if (song == null) {
                                val lowercasePath = normalizedPath.lowercase()
                                song = songPathMap.entries.find { 
                                    it.key.lowercase() == lowercasePath 
                                }?.value
                            }
                            
                            val resolvedSong = song ?: if (file.canRead()) {
                                buildUnindexedLocalSong(file, preferSongArtwork, losslessArtwork, fileUriBuilder)
                            } else {
                                null
                            }

                            if (resolvedSong != null) {
                                items.add(ExplorerItem(
                                    name = resolvedSong.title,
                                    path = file.absolutePath,
                                    isDirectory = false,
                                    itemCount = 1,
                                    type = ExplorerItemType.FILE,
                                    song = resolvedSong,
                                    lastModifiedMs = file.lastModified().takeIf { it > 0L } ?: resolvedSong.dateModified
                                ))
                            }
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.d("LibraryScreen", "Skipping file ${file.name}: ${e.message}")
                }
            }
            
            if (items.none { !it.isDirectory } && songsInCurrentDir.isNotEmpty()) {
                android.util.Log.d("LibraryScreen", "File system scan missed songs, using pre-computed list")
                songsInCurrentDir.forEach { (path, song) ->
                    items.add(ExplorerItem(
                        name = song.title,
                        path = path,
                        isDirectory = false,
                        itemCount = 1,
                        type = ExplorerItemType.FILE,
                        song = song
                    ))
                }
            }
            
            val existingFolderPaths = items.filter { it.isDirectory }.map { it.path.replace("\\", "/").replace("//", "/").trimEnd('/') }.toSet()
            directoriesWithSongs.forEach { subdirPath ->
                val normalizedSubdirPath = subdirPath.replace("\\", "/").replace("//", "/").trimEnd('/')
                if (mediaScanMode == MediaScanMode.WHITELIST && whitelistedFolders.isNotEmpty()) {
                    val isRelevant = whitelistedFolders.any { wl ->
                        isFolderRelevantToWhitelist(normalizedSubdirPath, wl)
                    }
                    if (!isRelevant) {
                        return@forEach
                    }
                }
                if (normalizedSubdirPath !in existingFolderPaths) {
                    val subdirName = File(subdirPath).name
                    val songCount = subdirectorySongCounts[subdirPath] ?: 0
                    if (songCount > 0) {
                        android.util.Log.d("LibraryScreen", "Adding missed folder: $subdirPath with $songCount songs")
                        items.add(ExplorerItem(
                            name = subdirName,
                            path = subdirPath,
                            isDirectory = true,
                            itemCount = songCount,
                            type = ExplorerItemType.FOLDER,
                            song = null
                        ))
                    }
                }
            }
        } else {
            android.util.Log.w("LibraryScreen", "Using MediaStore-only fallback for $directoryPath")
            
            songsInCurrentDir.forEach { (path, song) ->
                items.add(ExplorerItem(
                    name = song.title,
                    path = path,
                    isDirectory = false,
                    itemCount = 1,
                    type = ExplorerItemType.FILE,
                    song = song
                ))
            }
            
            directoriesWithSongs.sorted().forEach { subdirPath ->
                val subdirName = File(subdirPath).name
                val songCount = subdirectorySongCounts[subdirPath] ?: 0
                
                if (songCount > 0) {
                    items.add(ExplorerItem(
                        name = subdirName,
                        path = subdirPath,
                        isDirectory = true,
                        itemCount = songCount,
                        type = ExplorerItemType.FOLDER,
                        song = null
                    ))
                }
            }
            
            android.util.Log.d("LibraryScreen", "MediaStore fallback found ${items.filter { !it.isDirectory }.size} songs and ${items.filter { it.isDirectory }.size} folders")
        }
    } catch (e: Exception) {
        android.util.Log.e("LibraryScreen", "Error reading directory: $directoryPath", e)
    }
    
    val elapsed = System.currentTimeMillis() - startTime
    android.util.Log.d("LibraryScreen", "Loaded ${items.size} items in ${elapsed}ms")
    
    return items
}

fun getDirectoryContentsOptimized_OLD(directoryPath: String, audioExtensions: Set<String>, songs: List<Song>, context: android.content.Context): List<ExplorerItem> {
    val items = mutableListOf<ExplorerItem>()

    try {
        val directory = File(directoryPath)
        if (!directory.exists()) {
            return items
        }

        val songsByPath = java.util.concurrent.ConcurrentHashMap<String, Song>()
        val dirPath = directoryPath.replace("//", "/").trimEnd('/')
        
        val relevantSongs = songs.asSequence()
            .filter { song ->
                try {
                    val uriPath = song.uri.path
                    uriPath != null && uriPath.contains(dirPath, ignoreCase = true)
                } catch (e: Exception) {
                    false
                }
            }
            .toList()
        
        relevantSongs.forEach { song ->
            try {
                val filePath = song.getSongPath(context)
                if (filePath != null) {
                    val normalizedPath = filePath.replace("//", "/")
                    songsByPath[normalizedPath] = song
                }
            } catch (e: Exception) {
                // Skip
            }
        }

        val files = try {
            directory.listFiles()
        } catch (e: SecurityException) {
            android.util.Log.d("LibraryScreen", "Cannot list files directly for $directoryPath, using MediaStore fallback")
            val songsInDir = relevantSongs
            val subdirs = mutableSetOf<String>()
            songsInDir.forEach { song ->
                try {
                    val songPath = song.getSongPath(context) ?: return@forEach
                    val normalizedSongPath = songPath.replace("//", "/")
                    val normalizedDirPath = dirPath.trimEnd('/')
                    
                    val relativePath = if (normalizedSongPath.startsWith("$normalizedDirPath/")) {
                        normalizedSongPath.removePrefix("$normalizedDirPath/")
                    } else {
                        normalizedSongPath.removePrefix(normalizedDirPath).removePrefix("/")
                    }
                    
                    val firstSlash = relativePath.indexOf('/')
                    if (firstSlash > 0) {
                        subdirs.add(relativePath.substring(0, firstSlash))
                    } else if (firstSlash < 0 && relativePath.isNotEmpty()) {
                        val extension = File(songPath).extension.lowercase()
                        if (extension in audioExtensions) {
                            items.add(ExplorerItem(
                                name = song.title,
                                path = songPath,
                                isDirectory = false,
                                itemCount = 1,
                                type = ExplorerItemType.FILE,
                                song = song
                            ))
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("LibraryScreen", "Error processing song ${song.title}", e)
                }
            }
            
            subdirs.forEach { subdir ->
                val subdirPath = "$dirPath/$subdir"
                val audioCount = songsInDir.count { song ->
                    try {
                        val songPath = song.getSongPath(context)
                        songPath != null && songPath.replace("//", "/").startsWith("$subdirPath/")
                    } catch (e: Exception) {
                        false
                    }
                }
                if (audioCount > 0) {
                    items.add(ExplorerItem(
                        name = subdir,
                        path = subdirPath,
                        isDirectory = true,
                        itemCount = audioCount,
                        type = ExplorerItemType.FOLDER,
                        song = null
                    ))
                }
            }
            
            return items
        }
        
        val maxFiles = 200
        val filesToProcess = files?.let { fileArray ->
            if (fileArray.size > maxFiles) {
                fileArray.sortedWith(compareBy(
                    { !it.isDirectory },
                    { !audioExtensions.contains(it.extension.lowercase()) }
                )).take(maxFiles)
            } else {
                fileArray.toList()
            }
        } ?: emptyList()
        
        filesToProcess.forEach { file ->
            try {
                if (file.isDirectory) {
                    if (!file.name.startsWith(".")) {
                        val audioCount = countMediaStoreAudioFilesInDirectoryShallow(file, songsByPath)
                        items.add(ExplorerItem(
                            name = file.name,
                            path = file.absolutePath,
                            isDirectory = true,
                            itemCount = audioCount,
                            type = ExplorerItemType.FOLDER,
                            song = null
                        ))
                    }
                } else if (file.isFile) {
                    val extension = file.extension.lowercase()
                    if (extension in audioExtensions) {
                        val normalizedPath = file.absolutePath.replace("//", "/")
                        var song = songsByPath[normalizedPath]
                        
                        if (song == null) {
                            song = songsByPath[file.absolutePath]
                        }
                        
                        if (song != null) {
                            items.add(ExplorerItem(
                                name = song.title,
                                path = file.absolutePath,
                                isDirectory = false,
                                itemCount = 1,
                                type = ExplorerItemType.FILE,
                                song = song
                            ))
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.d("LibraryScreen", "Skipping file ${file.name}: ${e.message}")
            }
        }
    } catch (e: Exception) {
        android.util.Log.e("LibraryScreen", "Error reading directory: $directoryPath", e)
    }

    return items
}

fun Song.getSongPath(context: android.content.Context): String? {
    if (!path.isNullOrBlank()) return path
    if (uri.scheme == "file") {
        val uriPath = uri.path
        if (!uriPath.isNullOrBlank()) return uriPath
    }
    return getFilePathFromUri(uri, context)
}

private val EXPLORER_AUDIO_EXTENSIONS = setOf(
    "mp3", "flac", "m4a", "mp4", "aac", "ogg", "wav", "wma", "aiff", "aif", "opus",
    "opa", "mkv", "mka", "ac3", "ac4", "eac", "eac3", "dts", "dtshd", "dtsx", "truehd",
    "alac", "m4b", "oga", "mid", "midi", "adts", "ape", "wv", "tta", "tak", "dsf",
    "dff", "dsd", "mhm", "mhm1"
)

internal fun inspectDirectoryAudioBounded(
    directory: File,
    audioExtensions: Set<String> = EXPLORER_AUDIO_EXTENSIONS,
    maxDepth: Int = 3,
    maxEntriesVisited: Int = 400
): Pair<Int, Boolean> {
    var audioCount = 0
    var hasReadableSubdirs = false
    var visited = 0

    fun visit(dir: File, depth: Int) {
        if (depth > maxDepth || visited >= maxEntriesVisited) return
        val children = try {
            dir.listFiles()
        } catch (_: Exception) {
            null
        } ?: return

        for (child in children) {
            if (visited >= maxEntriesVisited) return
            visited++
            if (child.name.startsWith(".")) continue
            if (child.isDirectory) {
                if (!child.name.equals("Android", ignoreCase = true) && (child.canRead() || child.list() != null)) {
                    hasReadableSubdirs = true
                    if (depth < maxDepth) {
                        visit(child, depth + 1)
                    }
                }
            } else if (child.isFile && child.extension.lowercase(Locale.ROOT) in audioExtensions) {
                audioCount++
            }
        }
    }

    visit(directory, 1)
    return audioCount to hasReadableSubdirs
}

internal fun buildUnindexedLocalSong(
    file: File,
    preferSongArtwork: Boolean = false,
    losslessArtwork: Boolean = false,
    fileUriBuilder: (File) -> android.net.Uri? = { android.net.Uri.fromFile(it) }
): Song? {
    val resolvedUri = try {
        fileUriBuilder(file)
    } catch (_: Exception) {
        null
    } ?: return null
    val normPath = StoragePathUtils.sanitizeAndNormalizePath(file.absolutePath).ifEmpty { file.absolutePath }
    val id = "file_${normPath.hashCode()}"
    val artworkUri = if (preferSongArtwork) {
        try {
            RhythmAlbumArtProvider.buildSongUri(
                id = id,
                path = file.absolutePath,
                albumId = "album_$id",
                lossless = losslessArtwork
            )
        } catch (_: Exception) {
            null
        }
    } else {
        null
    }
    return Song(
        id = id,
        title = file.nameWithoutExtension.ifBlank { file.name },
        artist = file.parentFile?.name?.takeIf { it.isNotBlank() } ?: "Unknown Artist",
        album = file.parentFile?.name?.takeIf { it.isNotBlank() } ?: "Unknown Album",
        albumId = "album_$id",
        duration = 0L,
        uri = resolvedUri,
        artworkUri = artworkUri,
        dateAdded = file.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis(),
        dateModified = file.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis(),
        codec = file.extension.uppercase(Locale.ROOT).takeIf { it.isNotBlank() },
        path = file.absolutePath
    )
}

fun findSongsInFolder(
    folderPath: String,
    songPathMap: Map<String, Song>,
    songs: List<Song>,
    context: android.content.Context,
    fileUriBuilder: (File) -> android.net.Uri? = { android.net.Uri.fromFile(it) }
): List<Song> {
    val normalizedFolderPath = folderPath.replace("//", "/").trimEnd('/')
    val prefixWithSlash = "$normalizedFolderPath/"
    if (songPathMap.isNotEmpty()) {
        val mapped = songPathMap.filterKeys { it.startsWith(prefixWithSlash) }.values.toList()
        if (mapped.isNotEmpty()) return mapped
    }
    val matchedFromSongs = songs.filter { song ->
        try {
            val songPath = song.getSongPath(context) ?: ""
            val normalizedSongPath = songPath.replace("//", "/")
            normalizedSongPath.startsWith(prefixWithSlash)
        } catch (e: Exception) {
            false
        }
    }
    if (matchedFromSongs.isNotEmpty()) return matchedFromSongs

    return try {
        val dir = File(folderPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        dir.walkTopDown()
            .onEnter { sub -> !sub.name.startsWith(".") && !sub.name.equals("Android", ignoreCase = true) }
            .filter { file -> file.isFile && !file.name.startsWith(".") && file.extension.lowercase(Locale.ROOT) in EXPLORER_AUDIO_EXTENSIONS && file.canRead() }
            .sortedBy { it.absolutePath.lowercase(Locale.ROOT) }
            .mapNotNull { file -> buildUnindexedLocalSong(file, fileUriBuilder = fileUriBuilder) }
            .toList()
    } catch (_: Exception) {
        emptyList()
    }
}

fun buildSongPathMap(songs: List<Song>, context: android.content.Context): Map<String, Song> {
    val pathMap = mutableMapOf<String, Song>()
    val songsNeedingResolution = mutableListOf<Song>()

    songs.forEach { song ->
        val directPath = song.path?.takeIf { it.isNotBlank() }
            ?: (if (song.uri.scheme == "file") song.uri.path?.takeIf { it.isNotBlank() } else null)

        if (directPath != null) {
            val normalizedPath = directPath.replace("//", "/").trimEnd('/')
            pathMap[normalizedPath] = song
        } else if (song.uri.scheme == "content") {
            songsNeedingResolution.add(song)
        }
    }

    if (songsNeedingResolution.isNotEmpty()) {
        try {
            val projection = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DATA)
            val idToSongMap = songsNeedingResolution.associateBy { it.id }

            songsNeedingResolution.chunked(500).forEach { chunk ->
                val ids = chunk.map { it.id }
                val selection = "${MediaStore.Audio.Media._ID} IN (${ids.joinToString(",") { "?" }})"
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    ids.toTypedArray(),
                    null
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                    val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                    if (idCol >= 0 && dataCol >= 0) {
                        while (cursor.moveToNext()) {
                            val id = cursor.getString(idCol)
                            val data = cursor.getString(dataCol)
                            if (!data.isNullOrBlank()) {
                                idToSongMap[id]?.let { song ->
                                    val normalizedPath = data.replace("//", "/").trimEnd('/')
                                    pathMap[normalizedPath] = song
                                }
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback to individual resolution if batch query fails
            songsNeedingResolution.forEach { song ->
                try {
                    val resolved = song.getSongPath(context)
                    if (!resolved.isNullOrBlank()) {
                        val normalizedPath = resolved.replace("//", "/").trimEnd('/')
                        pathMap[normalizedPath] = song
                    }
                } catch (_: Exception) {}
            }
        }
    }

    return pathMap
}

fun getFilePathFromUri(uri: android.net.Uri, context: android.content.Context): String? {
    return try {
        val projection = arrayOf(android.provider.MediaStore.Audio.Media.DATA)
        val cursor = context.contentResolver.query(
            uri,
            projection,
            null,
            null,
            null
        )
        
        cursor?.use {
            if (it.moveToFirst()) {
                val columnIndex = it.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.DATA)
                it.getString(columnIndex)
            } else null
        }
    } catch (e: Exception) {
        null
    }
}

fun countAudioFilesInDirectory(directory: File, audioExtensions: Set<String>): Int {
    var count = 0

    try {
        val files = directory.listFiles()
        files?.forEach { file ->
            if (file.isDirectory) {
                count += countAudioFilesInDirectory(file, audioExtensions)
            } else if (file.isFile) {
                val extension = file.extension.lowercase()
                if (extension in audioExtensions) {
                    count++
                }
            }
        }
    } catch (e: Exception) {
        // Skip
    }

    return count
}

fun countAudioFilesInDirectoryShallow(directory: File, audioExtensions: Set<String>): Int {
    var count = 0

    try {
        val files = directory.listFiles()
        files?.forEach { file ->
            if (file.isFile) {
                val extension = file.extension.lowercase()
                if (extension in audioExtensions) {
                    count++
                }
            }
        }
    } catch (e: Exception) {
        // Skip
    }

    return count
}

fun countMediaStoreAudioFilesInDirectoryShallow(directory: File, songsByPath: Map<String, Song>): Int {
    var count = 0

    try {
        val files = directory.listFiles()
        files?.forEach { file ->
            if (file.isFile) {
                if (songsByPath.containsKey(file.absolutePath)) {
                    count++
                }
            }
        }
    } catch (e: Exception) {
        // Skip
    }

    return count
}

fun hasAudioContentRecursive(path: String, songs: List<Song>, context: android.content.Context, maxDepth: Int = 3): Boolean {
    if (maxDepth <= 0) return false
    
    return try {
        val directory = File(path)
        if (!directory.exists() || !directory.isDirectory) {
            return false
        }
        
        val normalizedDirPath = path.replace("//", "/").trimEnd('/')
        songs.any { song ->
            try {
                val songPath = song.getSongPath(context) ?: return@any false
                val normalizedSongPath = songPath.replace("//", "/")
                normalizedSongPath.startsWith("$normalizedDirPath/")
            } catch (e: Exception) {
                false
            }
        }
    } catch (e: Exception) {
        false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderItem(
    folderName: String,
    songCount: Int,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(68.dp),
                shape = RoundedCornerShape(18.dp),
                tonalElevation = 0.dp,
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = RhythmIcons.Folder,
                        contentDescription = stringResource(R.string.cd_folder),
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(18.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = folderName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = RhythmIcons.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = "$songCount ${if (songCount == 1) "track" else "tracks"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            ) {
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = RhythmIcons.Forward,
                        contentDescription = stringResource(R.string.cd_open_folder),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ExplorerBreadcrumb(
    path: String,
    onNavigateTo: (String) -> Unit,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: LazyListState = rememberLazyListState(),
    isPureStreamingMode: Boolean = false,
    streamingServiceName: String = ""
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val rawSegments = path.split("/").filter { it.isNotEmpty() }

    val displaySegments: List<Pair<String, String>> = remember(path, isPureStreamingMode, streamingServiceName) {
        if (RemoteExplorerPath.isRemotePath(path)) {
            RemoteExplorerPath.breadcrumbSegments(
                path = path,
                serviceDisplayName = streamingServiceName,
                includeServiceRoot = !isPureStreamingMode
            )
        } else if (rawSegments.size >= 3 && rawSegments[0].equals("storage", true)
            && rawSegments[1].equals("emulated", true) && rawSegments[2] == "0"
        ) {
            val basePath = "/storage/emulated/0"
            val rest = if (rawSegments.size > 3) rawSegments.subList(3, rawSegments.size) else emptyList()
            val segments = mutableListOf<Pair<String, String>>()
            segments.add("Internal Storage" to basePath)
            var current = basePath
            for (s in rest) {
                current = "$current/$s"
                segments.add(s to current)
            }
            segments
        } else {
            val segments = mutableListOf<Pair<String, String>>()
            var current = ""
            for (s in rawSegments) {
                current = "$current/$s"
                segments.add(s to current)
            }
            segments
        }
    }

    LaunchedEffect(path) {
        val segments = displaySegments
        if (segments.isNotEmpty()) {
            val activeChipIndex = segments.size * 2
            scrollState.animateScrollToItem(activeChipIndex.coerceAtLeast(0))
        }
    }

    LazyRow(
        state = scrollState,
        modifier = modifier
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(start = 4.dp, end = 20.dp)
    ) {
        item {
            val homeScale by animateFloatAsState(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                label = "homeScale"
            )

            Surface(
                onClick = {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                    onGoHome()
                },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .height(36.dp)
                    .graphicsLayer {
                        scaleX = homeScale
                        scaleY = homeScale
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = RhythmIcons.Home,
                        contentDescription = stringResource(R.string.settings_home_screen),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = context.getString(R.string.library_home),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        displaySegments.forEachIndexed { index, pair ->
            val (segmentDisplay, segmentPath) = pair

            item {
                Icon(
                    imageVector = MaterialSymbolIcon("chevron_right"),
                    contentDescription = stringResource(R.string.cd_navigate),
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }

            val currentPath = segmentPath
            val isLastSegment = index == displaySegments.lastIndex

            item {
                val chipScale by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                    label = "chipScale_$index"
                )

                val chipBackgroundColor by animateColorAsState(
                    targetValue = if (isLastSegment)
                        Color.Transparent
                    else
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                    label = "chipBackground_$index"
                )

                val chipContentColor by animateColorAsState(
                    targetValue = if (isLastSegment)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                    label = "chipContent_$index"
                )

                val underlineColor = MaterialTheme.colorScheme.primary
                Surface(
                    onClick = {
                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                        onNavigateTo(currentPath)
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = chipBackgroundColor,
                    modifier = Modifier
                        .height(36.dp)
                        .graphicsLayer {
                            scaleX = chipScale
                            scaleY = chipScale
                        }
                        .drawWithContent {
                            drawContent()
                            if (isLastSegment) {
                                val inset = 12.dp.toPx()
                                val stroke = 2.5.dp.toPx()
                                val underlineY = size.height - stroke / 2f - 3.dp.toPx()
                                drawLine(
                                    color = underlineColor,
                                    start = Offset(inset, underlineY),
                                    end = Offset(size.width - inset, underlineY),
                                    strokeWidth = stroke,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                ) {
                    val displayText = if (segmentDisplay.length > 15) {
                        segmentDisplay.take(12) + "..."
                    } else {
                        segmentDisplay
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isLastSegment) {
                            Icon(
                                imageVector = RhythmIcons.Folder,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = chipContentColor
                            )
                        }

                        Text(
                            text = displayText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isLastSegment) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = chipContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExplorerItemCard(
    item: ExplorerItem,
    onItemClick: () -> Unit,
    onSongClick: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onShowSongInfo: (Song) -> Unit,
    onAddToBlacklist: (Song) -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    modifier: Modifier = Modifier,
    itemShape: RoundedCornerShape? = null,
    isPinned: Boolean = false,
    onPinToggle: (() -> Unit)? = null,
    onPlayFolder: ((ExplorerItem) -> Unit)? = null,
    onAddFolderToQueue: ((ExplorerItem) -> Unit)? = null,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    selectionIndex: Int? = null,
    onLongPress: () -> Unit = {}
) {
    val context = LocalContext.current

    when (item.type) {
        ExplorerItemType.STORAGE -> {
            Card(
                onClick = {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                    onItemClick()
                },
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 0.dp, vertical = 2.dp),
                shape = itemShape ?: RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(68.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shadowElevation = 0.dp
                    ) {
                        Box(
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    RemoteExplorerPath.isRemotePath(item.path) -> MaterialSymbolIcon("cloud")
                                    item.name == "Internal Storage" -> RhythmIcons.Storage
                                    item.name.contains("USB", ignoreCase = true) -> MaterialSymbolIcon("usb")
                                    else -> MaterialSymbolIcon("sd_storage")
                                },
                                contentDescription = stringResource(R.string.explorer_item_icon_description, item.name),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(18.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = context.getString(R.string.library_tap_browse),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = RhythmIcons.Forward,
                                contentDescription = stringResource(R.string.explorertabcontent_browse_storage),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        ExplorerItemType.FOLDER -> {
            Card(
                onClick = {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                    onItemClick()
                },
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 0.dp, vertical = 2.dp),
                shape = itemShape ?: RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = RhythmIcons.Folder,
                                contentDescription = stringResource(R.string.explorertabcontent_folder_icon),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = RhythmIcons.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (item.itemCount > 0) {
                                    "${item.itemCount} ${if (item.itemCount == 1) "track" else "tracks"}"
                                } else {
                                    context.getString(R.string.library_tap_browse)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onPinToggle != null) {
                            IconButton(
                                onClick = {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                    onPinToggle()
                                }
                            ) {
                                Icon(
                                    imageVector = if (isPinned) RhythmIcons.Pushpin else RhythmIcons.PinOutline,
                                    contentDescription = if (isPinned) "Unpin folder" else "Pin folder",
                                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        var showMenu by remember { mutableStateOf(false) }
                        if (onPlayFolder != null || onAddFolderToQueue != null) {
                            Box {
                                FilledIconButton(
                                    onClick = {
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                        showMenu = true
                                    },
                                    modifier = Modifier
                                        .width(32.dp)
                                        .height(44.dp),
                                    shape = RoundedCornerShape(50),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                ) {
                                    Icon(
                                        imageVector = RhythmIcons.More,
                                        contentDescription = stringResource(R.string.cd_folder_options),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = {
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                        showMenu = false
                                    },
                                    modifier = Modifier
                                        .widthIn(min = 220.dp)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(5.dp),
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    if (onPlayFolder != null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = stringResource(R.string.explorertabcontent_play_folder_as_playlist),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                },
                                                leadingIcon = {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                                        shape = CircleShape,
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = RhythmIcons.AddToPlaylist,
                                                            contentDescription = null,
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .padding(6.dp)
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                                    showMenu = false
                                                    onPlayFolder(item)
                                                }
                                            )
                                        }
                                    }

                                    if (onAddFolderToQueue != null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = stringResource(R.string.explorertabcontent_add_all_to_queue),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                },
                                                leadingIcon = {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                                        shape = CircleShape,
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = RhythmIcons.Queue,
                                                            contentDescription = null,
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .padding(6.dp)
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                                    showMenu = false
                                                    onAddFolderToQueue(item)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ExplorerItemType.FILE -> {
            val song = item.song
            if (song != null) {
                LibrarySongItemWrapper(
                    song = song,
                    onClick = { onItemClick() },
                    onMoreClick = { onAddToPlaylist(song) },
                    onAddToQueue = { onAddToQueue(song) },
                    onShowSongInfo = { onShowSongInfo(song) },
                    onAddToBlacklist = { onAddToBlacklist(song) },
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                    haptics = haptics,
                    itemShape = itemShape ?: RoundedCornerShape(16.dp),
                    isSelected = isSelected,
                    isSelectionMode = isSelectionMode,
                    selectionIndex = selectionIndex,
                    onLongPress = onLongPress
                )
            }
        }
    }
}
