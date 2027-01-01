/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.presentation.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import chromahub.rhythm.app.shared.presentation.motion.LocalRhythmMorphRadiiStore
import chromahub.rhythm.app.shared.presentation.motion.LocalRhythmSharedTransitionScope
import chromahub.rhythm.app.shared.presentation.motion.ProvideRhythmMorphScope
import chromahub.rhythm.app.shared.presentation.motion.RhythmMorphRadiiStore
import chromahub.rhythm.app.shared.presentation.motion.rhythmRecede
import chromahub.rhythm.app.core.domain.library.LibraryTabPolicy
import chromahub.rhythm.app.core.domain.library.UnifiedLibraryMerger
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.Icon

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import chromahub.rhythm.app.ui.theme.DisplayScalingPolicy
import chromahub.rhythm.app.ui.theme.MusicDimensions
import chromahub.rhythm.app.util.windowScreenHeightDp
import chromahub.rhythm.app.util.windowScreenWidthDp
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.LocalSongShareHandler
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongPickerBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongShareHost
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongShareRequest
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.shareSongAudioFile
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveFilledIconButton
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapes
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShape
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import chromahub.rhythm.app.ui.UiConstants
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.util.rememberOffMain
import chromahub.rhythm.app.util.DevicePosture
import chromahub.rhythm.app.util.rememberDevicePosture
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.AddToPlaylistBottomSheet

import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongInfoBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.UpdateBottomSheet
import chromahub.rhythm.app.features.local.presentation.screens.AddToPlaylistScreen
import chromahub.rhythm.app.shared.presentation.components.dialogs.CreatePlaylistDialog
import chromahub.rhythm.app.shared.presentation.components.dialogs.QueueActionDialog
import chromahub.rhythm.app.shared.presentation.components.dialogs.QueueListActionDialog
import chromahub.rhythm.app.shared.presentation.components.player.MiniPlayer
import chromahub.rhythm.app.shared.presentation.components.player.RhythmPlayerSheet
import chromahub.rhythm.app.shared.presentation.components.player.SleepTimerBottomSheetNew
import chromahub.rhythm.app.features.local.presentation.screens.LibraryScreen
import chromahub.rhythm.app.features.local.presentation.screens.HomeScreen
import chromahub.rhythm.app.shared.presentation.screens.RhythmStatsScreen
import chromahub.rhythm.app.shared.presentation.screens.rerhythm.ReRhythmRoute
import chromahub.rhythm.app.features.local.presentation.screens.EqualizerScreen
import chromahub.rhythm.app.shared.presentation.screens.player.PlayerScreen

import chromahub.rhythm.app.features.local.presentation.screens.PlaylistDetailScreen
import chromahub.rhythm.app.features.local.presentation.screens.ArtistDetailScreen
import chromahub.rhythm.app.features.local.presentation.screens.AlbumDetailScreen
import chromahub.rhythm.app.shared.presentation.screens.settings.SettingsScreenWrapper
import chromahub.rhythm.app.shared.presentation.screens.settings.*
import chromahub.rhythm.app.features.streaming.presentation.screens.StreamingServiceSetupScreen
import chromahub.rhythm.app.features.streaming.presentation.screens.GoSettingsScreen
import chromahub.rhythm.app.features.streaming.presentation.screens.toLibraryAlbum
import chromahub.rhythm.app.features.streaming.presentation.screens.toLibraryArtist
import chromahub.rhythm.app.features.streaming.presentation.screens.toLibraryPlaylist
import chromahub.rhythm.app.features.streaming.presentation.screens.toLibrarySong
import chromahub.rhythm.app.features.streaming.presentation.screens.toStreamingSongFallback
import chromahub.rhythm.app.features.streaming.presentation.model.StreamingServiceOptions
import chromahub.rhythm.app.features.streaming.presentation.viewmodel.StreamingMusicViewModel
import androidx.core.net.toUri
import chromahub.rhythm.app.features.streaming.domain.model.StreamingArtist
import chromahub.rhythm.app.features.streaming.domain.model.StreamingAlbum
import chromahub.rhythm.app.features.streaming.domain.model.StreamingPlaylist
import chromahub.rhythm.app.features.streaming.domain.model.StreamingSong
import chromahub.rhythm.app.shared.data.model.Album
import chromahub.rhythm.app.shared.data.model.Artist
import chromahub.rhythm.app.shared.data.model.Playlist
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.data.model.PlaybackLocation
import chromahub.rhythm.app.shared.data.model.findAlbumForSong
import chromahub.rhythm.app.shared.presentation.components.MediaScanLoader // Add MediaScanLoader import
import chromahub.rhythm.app.util.ArtistSeparator
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel.SortOrder
import chromahub.rhythm.app.shared.presentation.viewmodel.ThemeViewModel
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeEffectTrigger
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeGlitchAction
import chromahub.rhythm.app.shared.presentation.viewmodel.AppUpdaterViewModel
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberAppUpdaterViewModel
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberMusicViewModel
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberStreamingMusicViewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.EaseOutQuint
import androidx.compose.animation.core.EaseInOutQuart
import androidx.compose.animation.core.EaseInBack
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.features.local.presentation.screens.LibraryTab
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.rememberLazyListState // Redundant, but ensuring it's there
import androidx.compose.material3.OutlinedTextField // Redundant, but ensuring it's there
import androidx.compose.foundation.shape.CircleShape // Redundant, but ensuring it's there
import androidx.compose.ui.text.style.TextAlign // Redundant, but ensuring it's there
import androidx.compose.ui.res.stringResource

private fun libraryTabFromId(tabId: String?): LibraryTab {
    return when (LibraryTabPolicy.resolveTabIdFromRouteArg(tabId)) {
        "LIKED" -> LibraryTab.LIKED
        "PLAYLISTS" -> LibraryTab.PLAYLISTS
        "ALBUMS" -> LibraryTab.ALBUMS
        "ARTISTS" -> LibraryTab.ARTISTS
        "ALBUM_ARTISTS" -> LibraryTab.ALBUM_ARTISTS
        "DATES" -> LibraryTab.DATES
        "EXPLORER" -> LibraryTab.EXPLORER
        else -> LibraryTab.SONGS
    }
}

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Search : Screen("search")
    object Library : Screen("library?tab={tab}") {
        fun createRoute(tab: LibraryTab = LibraryTab.SONGS): String = "library?tab=${tab.name.lowercase()}"
    }
    object Player : Screen("player")
    object Settings : Screen("settings")
    object AddToPlaylist : Screen("add_to_playlist")
    object PlaylistDetail : Screen("playlist/{playlistId}") {
        fun createRoute(playlistId: String) = "playlist/$playlistId"
    }
    object ArtistDetail : Screen("artist/{artistName}") {
        fun createRoute(artistName: String) = "artist/${Uri.encode(artistName)}"
    }
    object AlbumDetail : Screen("album/{albumId}?albumName={albumName}") {
        fun createRoute(albumId: String, albumName: String): String {
            val safeId = if (albumId.contains('/')) albumId.replace('/', '_') else albumId
            return "album/${Uri.encode(safeId)}?albumName=${Uri.encode(albumName)}"
        }
    }
    
    // Tuner Settings Subroutes
    object TunerNotifications : Screen("tuner_notifications_settings")
    object TunerLabs : Screen("tuner_labs_settings")
    val TunerExperimentalFeatures = TunerLabs
    object TunerAbout : Screen("tuner_about_screen")
    object TunerUpdates : Screen("tuner_updates_screen")
    object TunerMediaScan : Screen("tuner_media_scan_settings")
    object TunerPlaylists : Screen("tuner_playlist_settings")
    object TunerApiManagement : Screen("tuner_api_management_settings")
    object TunerCacheManagement : Screen("tuner_cache_management_settings")
    object TunerBackupRestore : Screen("tuner_backup_restore_settings")
    object TunerThemeCustomization : Screen("tuner_theme_customization_settings")
    object TunerEqualizer : Screen("tuner_equalizer_settings")
    object TunerViper : Screen("tuner_viper_settings")
    object TunerSleepTimer : Screen("tuner_sleep_timer_settings")
    object TunerCrashLogHistory : Screen("tuner_crash_log_history_settings")
    object TunerQueue : Screen("tuner_queue_settings")
    object TunerPlayback : Screen("tuner_playback_settings")
    object TunerHomeScreen : Screen("tuner_home_screen_settings")
    object TunerExpressiveShapes : Screen("tuner_expressive_shapes_settings")
    object TunerPlayerCustomization : Screen("tuner_player_customization_settings")
    object TunerMiniPlayerCustomization : Screen("tuner_miniplayer_customization_settings")
    object TunerExternalPlayerCustomization : Screen("tuner_external_player_customization_settings")
    object TunerBatterySaver : Screen("tuner_battery_saver_settings")
    object TunerLibrarySettings : Screen("tuner_library_settings")
    object TunerRhythmGuard : Screen("tuner_rhythm_guard_settings")
    object TunerLyrics : Screen("tuner_lyrics_settings")
    object TunerGestures : Screen("tuner_gestures_settings")
    object TunerWidget : Screen("tuner_widget_settings")
    object TunerArtistSeparators : Screen("tuner_artist_separators_settings")
    object TunerGoSettings : Screen("tuner_go_settings")
    object TunerReplayGain : Screen("tuner_replay_gain_settings")
    object TunerCrossfade : Screen("tuner_crossfade_settings")
    object TunerRhythmHaptics : Screen("tuner_rhythm_haptics_settings")
    object TunerRhythmThemes : Screen(SettingsRoutes.RHYTHM_THEMES)
    object TunerDefaultPlaylists : Screen("tuner_default_playlists_settings")
    object TunerNativeCapabilities : Screen(SettingsRoutes.NATIVE_CAPABILITIES)
    val TunerDeviceCapabilities = TunerNativeCapabilities
    object TunerExternalCapabilities : Screen(SettingsRoutes.EXTERNAL_CAPABILITIES)
    val TunerAudioCapabilities = TunerExternalCapabilities
    val TunerAudioEngine = TunerExternalCapabilities
    object TunerDecoderExtensions : Screen(SettingsRoutes.DECODER_EXTENSIONS)
    val TunerFallbackEngines = TunerDecoderExtensions
    
    // Stats Screen
    object RhythmStats : Screen("rhythm_stats")
    object ReRhythm : Screen("rerhythm")
    object Equalizer : Screen("equalizer")
}

// Streaming detail/service routes hosted inside the unified navigation shell.
private object StreamingRoutes {
    const val ArtistDetail = "streaming_artist/{artistId}?artistName={artistName}"
    const val AlbumDetail = "streaming_album/{albumId}?albumName={albumName}"
    const val PlaylistDetail = "streaming_playlist/{playlistId}"
    const val ServiceSetup = "streaming_service_setup/{serviceId}"
    const val GoSettings = "streaming_go_settings"

    fun artist(artistId: String, artistName: String): String =
        "streaming_artist/${Uri.encode(artistId)}?artistName=${Uri.encode(artistName)}"
    fun album(albumId: String, albumName: String): String =
        "streaming_album/${Uri.encode(albumId)}?albumName=${Uri.encode(albumName)}"
    fun playlist(playlistId: String): String =
        "streaming_playlist/${Uri.encode(playlistId)}"
    fun serviceSetup(serviceId: String): String =
        "streaming_service_setup/${Uri.encode(serviceId)}"
}

private fun StreamingSong.toLocalSong(): Song? {
    val playbackUri = when {
        !streamingUrl.isNullOrBlank() -> (streamingUrl).toUri()
        !previewUrl.isNullOrBlank() -> (previewUrl).toUri()
        else -> ("streaming://track/$id").toUri()
    }

    return Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId.orEmpty(),
        duration = duration,
        uri = playbackUri,
        artworkUri = artworkUri?.takeIf { it.isNotBlank() }?.let(Uri::parse),
        albumArtist = albumArtist,
        trackNumber = trackNumber ?: 0,
        year = year ?: 0,
        genre = genre,
        bitrate = bitrate,
        sampleRate = sampleRate,
        channels = channels,
        codec = codec
    )
}

private fun StreamingSong.toDisplaySong(): Song {
    val playbackUri = when {
        !streamingUrl.isNullOrBlank() -> (streamingUrl).toUri()
        !previewUrl.isNullOrBlank() -> (previewUrl).toUri()
        else -> ("streaming://track/$id").toUri()
    }

    return Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId.orEmpty(),
        duration = duration,
        uri = playbackUri,
        artworkUri = artworkUri?.takeIf { it.isNotBlank() }?.let(Uri::parse),
        albumArtist = albumArtist,
        trackNumber = trackNumber ?: 0,
        year = year ?: 0,
        genre = genre,
        bitrate = bitrate,
        sampleRate = sampleRate,
        channels = channels,
        codec = codec
    )
}

private fun StreamingArtist.toDisplayArtist(
    fallbackName: String,
    songs: List<Song>,
    albums: List<Album>
): Artist {
    return Artist(
        id = id,
        name = name.ifBlank { fallbackName.ifBlank { "Artist" } },
        artworkUri = artworkUri?.takeIf { it.isNotBlank() }?.let(Uri::parse),
        albums = albums,
        songs = songs,
        numberOfAlbums = if (albumCount > 0) albumCount else albums.size,
        numberOfTracks = if (songCount > 0) songCount else songs.size
    )
}

private fun StreamingPlaylist.toDisplayPlaylist(displaySongs: List<Song>): Playlist {
    return Playlist(
        id = id,
        name = name,
        songs = displaySongs,
        artworkUri = artworkUri?.takeIf { it.isNotBlank() }?.let(Uri::parse)
    )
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

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun LocalNavigation(
    navController: NavHostController = rememberNavController(),
    viewModel: MusicViewModel = rememberMusicViewModel(),
    themeViewModel: ThemeViewModel = viewModel(),
    appSettings: chromahub.rhythm.app.shared.data.model.AppSettings,
    streamingMusicViewModel: StreamingMusicViewModel = rememberStreamingMusicViewModel()
) {
    val miniPlayerThemeId by appSettings.miniPlayerThemeId.collectAsState()
    val respectAlbumOnPlay by appSettings.respectAlbumOnPlay.collectAsState()
    // Update monitoring
    val updaterViewModel: AppUpdaterViewModel = rememberAppUpdaterViewModel()
    val updateAvailable by updaterViewModel.updateAvailable.collectAsState()
    val updatesEnabled by appSettings.updatesEnabled.collectAsState()
    val latestVersion by updaterViewModel.latestVersion.collectAsState()
    var showUpdateBottomSheet by remember { mutableStateOf(false) }
    
    // Track the version we've shown to avoid re-showing for the same version
    var lastShownVersion by remember { mutableStateOf<String?>(null) }
    
    // Monitor for updates and show bottom sheet automatically
    LaunchedEffect(updateAvailable, updatesEnabled, latestVersion) {
        if (updateAvailable && updatesEnabled) {
            val currentVersion = latestVersion?.versionName
            // Show if we haven't shown this version yet, or if the version changed
            if (currentVersion != null && currentVersion != lastShownVersion) {
                showUpdateBottomSheet = true
                lastShownVersion = currentVersion
            }
        } else {
            // Reset when update is no longer available
            lastShownVersion = null
        }
    }
    // Collect state from ViewModel
    val songs by viewModel.filteredSongs.collectAsState() // Use filtered songs to exclude blacklisted ones
    val allSongs by viewModel.songs.collectAsState() // Keep all songs for specific cases
    val albums by viewModel.filteredAlbums.collectAsState() // Use filtered albums to exclude albums with all songs blacklisted
    val artists by viewModel.filteredArtists.collectAsState() // Use filtered artists to exclude artists with all songs blacklisted
    val playlists by viewModel.playlists.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val progressState = viewModel.progress.collectAsState()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()
    val isFavorite by viewModel.isFavorite.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()
    val showLyrics by viewModel.showLyrics.collectAsState()
    val showOnlineOnlyLyrics by viewModel.showOnlineOnlyLyrics.collectAsState()
    val lyrics by viewModel.currentLyrics.collectAsState()
    val isLoadingLyrics by viewModel.isLoadingLyrics.collectAsState()
    val useExperimentalPlayerUi by appSettings.useExperimentalPlayerUi.collectAsState()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState()
    val currentDevice by viewModel.currentDevice.collectAsState()
    val isMediaScanning by viewModel.isMediaScanning.collectAsState() // Add media scanning state

    // Theme state
    val useSystemTheme by themeViewModel.useSystemTheme.collectAsState()
    val darkMode by themeViewModel.darkMode.collectAsState()
    
    // Library tab order settings - used to determine first visible tab
    val appMode by appSettings.appMode.collectAsState()
    val isStreamingMode = appMode == "STREAMING"
    val unifiedLibraryEnabled by appSettings.unifiedLibraryEnabled.collectAsState()
    val libraryTabOrder by appSettings.libraryTabOrder.collectAsState()
    val hiddenLibraryTabs by appSettings.hiddenLibraryTabs.collectAsState()
    val defaultLibraryTab by appSettings.defaultLibraryTab.collectAsState()
    val bottomNavIconOnly by appSettings.bottomNavIconOnly.collectAsState()

    val firstVisibleLibraryTab = remember(
        libraryTabOrder,
        hiddenLibraryTabs,
        isStreamingMode,
        unifiedLibraryEnabled,
        defaultLibraryTab
    ) {
        val visibleIds = LibraryTabPolicy.resolveVisibleTabIds(
            tabOrder = libraryTabOrder,
            hiddenTabs = hiddenLibraryTabs,
            isStreamingMode = isStreamingMode,
            unifiedLibraryEnabled = unifiedLibraryEnabled
        )
        val landingTabId = LibraryTabPolicy.resolveLandingTabId(
            preferredTabId = defaultLibraryTab,
            visibleTabIds = visibleIds
        )
        libraryTabFromId(landingTabId)
    }
    
    // Default landing screen
    val defaultScreen by appSettings.defaultScreen.collectAsState()
    val floatingNavigationBar by appSettings.floatingNavigationBar.collectAsState()
    val startDestination = when (defaultScreen) {
        "library" -> Screen.Library.createRoute(firstVisibleLibraryTab)
        else -> Screen.Home.route
    }

    var selectedTab by remember { mutableIntStateOf(0) }

    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val windowSizeClass = calculateWindowSizeClass(context as android.app.Activity)
    val postureState by rememberDevicePosture()
    // Kept above the phone/landscape layout switch (LocalNavigationContent is composed in either branch), so a
    // rotation does not reset the search box.
    var universalSearchQuery by rememberSaveable { mutableStateOf("") }
    val isTablet = windowSizeClass.widthSizeClass >= WindowWidthSizeClass.Medium || postureState is DevicePosture.Book || postureState is DevicePosture.Separated

    val onPlayPause = { viewModel.togglePlayPause() }
    val onSkipNext = { viewModel.skipToNext() }
    val onSkipPrevious = { viewModel.skipToPrevious() }
    val onSeek = { value: Float -> viewModel.seekTo(value) }
    val onLyricsSeek: (Long) -> Unit = { timestampMs ->
        // Use the timestamp-based seekTo method directly for lyrics and auto-play if paused
        Log.d("RhythmNavigation", "Lyrics seek: timestampMs=$timestampMs")
        viewModel.seekTo(timestampMs, autoPlayIfPaused = true)
    }
    val onPlaySong = { song: chromahub.rhythm.app.shared.data.model.Song -> viewModel.playSong(song) }
    val onPlayAlbum = { album: chromahub.rhythm.app.shared.data.model.Album -> viewModel.playAlbum(album) }
    val onPlayAlbumShuffled = { album: chromahub.rhythm.app.shared.data.model.Album -> viewModel.playAlbumShuffled(album) }
    val onPlayArtist = { artist: chromahub.rhythm.app.shared.data.model.Artist -> viewModel.playArtist(artist) }
    val onPlayPlaylist =
        { playlist: chromahub.rhythm.app.shared.data.model.Playlist -> viewModel.playPlaylist(playlist) }
    val onPlayPlaylistShuffled = { playlist: chromahub.rhythm.app.shared.data.model.Playlist -> viewModel.playPlaylistShuffled(playlist) }
    val onToggleShuffle = { viewModel.toggleShuffle() }
    val onToggleRepeat = { viewModel.toggleRepeatMode() }
    val onToggleFavorite = { viewModel.toggleFavorite() }

    var isPlayerExpanded by rememberSaveable { mutableStateOf(false) }
    val openPlayer: () -> Unit = {
        viewModel.refreshAudioDevices()
        isPlayerExpanded = true
    }

    val onPlayerClick = {
        openPlayer()
    }

    // Track current destination for hiding navigation bar on player screen
    var currentRoute by remember { mutableStateOf(Screen.Home.route) }
    var lastNonPlayerRoute by remember { mutableStateOf(Screen.Home.route) }

    // Update current route when destination changes
    LaunchedEffect(navController) {
        var hasObservedInitialRoute = false
        navController.currentBackStackEntryFlow.collect { backStackEntry ->
            val route = backStackEntry.destination.route ?: Screen.Home.route
            if (hasObservedInitialRoute && route != currentRoute) {
                RhythmThemeEffectTrigger.onPlaybackAction(RhythmThemeGlitchAction.UI_NAVIGATION)
            }
            hasObservedInitialRoute = true
            currentRoute = route
            if (route == Screen.Player.route) {
                openPlayer()
            } else {
                lastNonPlayerRoute = route
                if (isPlayerExpanded) isPlayerExpanded = false
            }
            val routeBase = route.substringBefore("?")
            // Update selectedTab based on current route
            when {
                route == Screen.Home.route -> selectedTab = 0
                routeBase == Screen.Library.route.substringBefore("?") -> selectedTab = 1
            }
        }
    }

    BackHandler(enabled = isPlayerExpanded) {
        isPlayerExpanded = false
    }

    // Consume pending startup route from shared settings handoff and navigate if valid.
    LaunchedEffect(navController, appSettings) {
        val pendingRoute = appSettings.consumeInitialStreamingRoute()
        if (!pendingRoute.isNullOrBlank()) {
            val isValidLocalRoute = pendingRoute == Screen.Home.route ||
                pendingRoute == Screen.Search.route ||
                pendingRoute == Screen.Player.route ||
                pendingRoute == Screen.Settings.route ||
                pendingRoute == Screen.RhythmStats.route ||
                pendingRoute.startsWith(Screen.Library.route.substringBefore("?")) ||
                pendingRoute.startsWith("playlist/") ||
                pendingRoute.startsWith("artist/") ||
                pendingRoute.startsWith("streaming_artist/") ||
                pendingRoute.startsWith("streaming_album/") ||
                pendingRoute.startsWith("streaming_playlist/") ||
                pendingRoute.startsWith("streaming_service_setup/") ||
                pendingRoute == StreamingRoutes.GoSettings

            if (isValidLocalRoute) {
                if (pendingRoute == Screen.Player.route) {
                    openPlayer()
                } else {
                    navController.navigate(pendingRoute) {
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    val pendingTopLevelRoute by appSettings.pendingTopLevelRoute.collectAsState()
    LaunchedEffect(pendingTopLevelRoute) {
        pendingTopLevelRoute?.let { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
            appSettings.clearPendingTopLevelRoute()
        }
    }

    val isLibraryRoute = remember(currentRoute) {
        currentRoute.substringBefore("?") == Screen.Library.route.substringBefore("?")
    }

    var isMiniPlayerDismissed by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(currentSong?.id, isPlaying) {
        if (currentSong != null && isPlaying) {
            isMiniPlayerDismissed = false
        }
    }

    // Provide dynamic mini-player padding with comprehensive navigation handling
    val showMiniPlayer =
        currentSong != null &&
            !isMiniPlayerDismissed &&
            !isPlayerExpanded &&
            currentRoute != Screen.Search.route &&
            currentRoute != Screen.ReRhythm.route &&
            currentRoute != Screen.Settings.route
    val showNavBar = remember(currentRoute, isPlayerExpanded) {
        !isPlayerExpanded && (
            currentRoute == Screen.Home.route ||
                isLibraryRoute ||
                currentRoute == Screen.Search.route ||
                currentRoute == Screen.Settings.route ||
                currentRoute == Screen.RhythmStats.route
            )
    }
    val showBottomNav = remember(currentRoute, floatingNavigationBar, isPlayerExpanded) {
        !isPlayerExpanded && if (floatingNavigationBar) {
            currentRoute == Screen.Home.route || isLibraryRoute
        } else {
            currentRoute == Screen.Home.route ||
                isLibraryRoute ||
                currentRoute == Screen.Settings.route
        }
    }
    val effectiveAnchorRoute = if (currentRoute == Screen.Player.route) lastNonPlayerRoute else currentRoute
    val effectiveIsLibraryRoute = remember(effectiveAnchorRoute) {
        effectiveAnchorRoute.substringBefore("?") == Screen.Library.route.substringBefore("?")
    }
    val effectiveShowMiniPlayer =
        currentSong != null &&
            !isMiniPlayerDismissed &&
            effectiveAnchorRoute != Screen.Search.route &&
            effectiveAnchorRoute != Screen.ReRhythm.route &&
            effectiveAnchorRoute != Screen.Settings.route
    val effectiveShowBottomNav = remember(effectiveAnchorRoute, floatingNavigationBar) {
        if (floatingNavigationBar) {
            effectiveAnchorRoute == Screen.Home.route || effectiveIsLibraryRoute
        } else {
            effectiveAnchorRoute == Screen.Home.route ||
                effectiveIsLibraryRoute ||
                effectiveAnchorRoute == Screen.Settings.route
        }
    }
    
    val systemNavBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val miniPlayerBottomPadding by animateDpAsState(
        targetValue = if (!isTablet) {
            val miniPlayerHeight = if (miniPlayerThemeId == "EXPRESSIVE") 84.dp else 96.dp
            val bottomNavigationHeight = if (floatingNavigationBar) MusicDimensions.bottomNavigationHeight else 80.dp
            val basePadding = when {
                effectiveShowBottomNav && effectiveShowMiniPlayer -> {
                    if (floatingNavigationBar) {
                        bottomNavigationHeight + 16.dp + miniPlayerHeight + 16.dp
                    } else {
                        bottomNavigationHeight + miniPlayerHeight + 16.dp
                    }
                }
                effectiveShowBottomNav -> {
                    if (floatingNavigationBar) bottomNavigationHeight + 16.dp else bottomNavigationHeight
                }
                effectiveShowMiniPlayer -> miniPlayerHeight + 16.dp
                else -> 0.dp
            }
            basePadding + systemNavBarPadding
        } else {
            if (effectiveShowMiniPlayer) {
                val miniPlayerHeight = if (miniPlayerThemeId == "EXPRESSIVE") 84.dp else 96.dp
                miniPlayerHeight + 16.dp + systemNavBarPadding
            } else {
                0.dp
            }
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "local_miniplayer_bottom_padding"
    )
    val tabletContentStartPadding by animateDpAsState(
        targetValue = if (isTablet && showNavBar) {
            if (floatingNavigationBar) 96.dp else 84.dp
        } else {
            0.dp
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "local_tablet_content_start_padding"
    )

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val miniPlayerPaddingValues = PaddingValues(bottom = miniPlayerBottomPadding.coerceAtLeast(0.dp))

    CompositionLocalProvider(LocalMiniPlayerPadding provides miniPlayerPaddingValues) {
        SongShareHost(
            lyricsResolver = { song -> viewModel.fetchLyricsForPreviewSong(song) }
        ) {
        if (isTablet) {
            val showDockedRail = showNavBar && !floatingNavigationBar
            val tabletContainerColor = MaterialTheme.colorScheme.surfaceContainer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (showDockedRail) tabletContainerColor else Color.Transparent)
            ) {
                // Main content wrapped in Scaffold (without bottom nav)
                LocalNavigationContent(
                    universalSearchQuery = universalSearchQuery,
                    onUniversalSearchQueryChange = { universalSearchQuery = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = tabletContentStartPadding)
                        .then(
                            if (showDockedRail) {
                                Modifier.clip(RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp))
                            } else Modifier
                        ),
                    navController = navController,
                    viewModel = viewModel,
                    themeViewModel = themeViewModel,
                    appSettings = appSettings,
                    snackbarHostState = snackbarHostState,
                    coroutineScope = coroutineScope,
                    currentSong = currentSong,
                    currentRoute = currentRoute,
                    isPlayerExpanded = isPlayerExpanded,
                    onPlayerExpandedChange = { isPlayerExpanded = it },
                    isPlaying = isPlaying,
                    progress = { progressState.value },
                    onPlayPause = onPlayPause,
                    onPlayerClick = onPlayerClick,
                    onSkipNext = onSkipNext,
                    onSkipPrevious = onSkipPrevious,
                    onMiniPlayerDismiss = {
                        isMiniPlayerDismissed = true
                        if (isPlaying) {
                            onPlayPause()
                        }
                        viewModel.clearQueue()
                    },
                    showMiniPlayer = showMiniPlayer,
                    showBottomNav = false,
                    effectiveAnchorRoute = effectiveAnchorRoute,
                    effectiveShowMiniPlayer = effectiveShowMiniPlayer,
                    effectiveShowBottomNav = false,
                    isTablet = true,
                    startDestination = startDestination,
                    songs = songs,
                    allSongs = allSongs,
                    albums = albums,
                    artists = artists,
                    playlists = playlists,
                    isShuffleEnabled = isShuffleEnabled,
                    repeatMode = repeatMode,
                    isFavorite = isFavorite,
                    sortOrder = sortOrder,
                    showLyrics = showLyrics,
                    showOnlineOnlyLyrics = showOnlineOnlyLyrics,
                    lyrics = lyrics,
                    isLoadingLyrics = isLoadingLyrics,
                    recentlyPlayed = recentlyPlayed,
                    currentDevice = currentDevice,
                    isMediaScanning = isMediaScanning,
                    useSystemTheme = useSystemTheme,
                    darkMode = darkMode,
                    useExperimentalPlayerUi = useExperimentalPlayerUi,
                    libraryTabOrder = libraryTabOrder,
                    hiddenLibraryTabs = hiddenLibraryTabs,
                    firstVisibleLibraryTab = firstVisibleLibraryTab,
                    onPlaySong = onPlaySong,
                    onPlayAlbum = onPlayAlbum,
                    onPlayAlbumShuffled = onPlayAlbumShuffled,
                    onPlayArtist = onPlayArtist,
                    onPlayPlaylist = onPlayPlaylist,
                    onPlayPlaylistShuffled = onPlayPlaylistShuffled,
                    onToggleShuffle = onToggleShuffle,
                    onToggleRepeat = onToggleRepeat,
                    onToggleFavorite = onToggleFavorite,
                    onSeek = onSeek,
                    onLyricsSeek = onLyricsSeek,
                    streamingMusicViewModel = streamingMusicViewModel
                )

                AnimatedVisibility(
                    visible = showNavBar,
                    enter = slideInHorizontally(
                        initialOffsetX = { -it },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ) + fadeIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ),
                    exit = slideOutHorizontally(
                        targetOffsetX = { -it },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ) + fadeOut(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    )
                ) {
                    LocalNavigationRail(
                        currentRoute = currentRoute,
                        navController = navController,
                        firstVisibleLibraryTab = firstVisibleLibraryTab,
                        context = context,
                        haptic = haptic,
                        isFloating = floatingNavigationBar,
                        iconOnly = bottomNavIconOnly
                    )
                }
            }
        } else {
            // Main content wrapped in Scaffold for phone
            LocalNavigationContent(
                universalSearchQuery = universalSearchQuery,
                onUniversalSearchQueryChange = { universalSearchQuery = it },
                modifier = Modifier.fillMaxSize(),
                navController = navController,
                viewModel = viewModel,
                themeViewModel = themeViewModel,
                appSettings = appSettings,
                snackbarHostState = snackbarHostState,
                coroutineScope = coroutineScope,
                currentSong = currentSong,
                currentRoute = currentRoute,
                isPlayerExpanded = isPlayerExpanded,
                onPlayerExpandedChange = { isPlayerExpanded = it },
                isPlaying = isPlaying,
                progress = { progressState.value },
                onPlayPause = onPlayPause,
                onPlayerClick = onPlayerClick,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                onMiniPlayerDismiss = {
                    isMiniPlayerDismissed = true
                    if (isPlaying) {
                        onPlayPause()
                    }
                    viewModel.clearQueue()
                },
                showMiniPlayer = showMiniPlayer,
                showBottomNav = showBottomNav,
                effectiveAnchorRoute = effectiveAnchorRoute,
                effectiveShowMiniPlayer = effectiveShowMiniPlayer,
                effectiveShowBottomNav = effectiveShowBottomNav,
                isTablet = false,
                startDestination = startDestination,
                songs = songs,
                allSongs = allSongs,
                albums = albums,
                artists = artists,
                playlists = playlists,
                isShuffleEnabled = isShuffleEnabled,
                repeatMode = repeatMode,
                isFavorite = isFavorite,
                sortOrder = sortOrder,
                showLyrics = showLyrics,
                showOnlineOnlyLyrics = showOnlineOnlyLyrics,
                lyrics = lyrics,
                isLoadingLyrics = isLoadingLyrics,
                recentlyPlayed = recentlyPlayed,
                currentDevice = currentDevice,
                isMediaScanning = isMediaScanning,
                useSystemTheme = useSystemTheme,
                darkMode = darkMode,
                useExperimentalPlayerUi = useExperimentalPlayerUi,
                libraryTabOrder = libraryTabOrder,
                hiddenLibraryTabs = hiddenLibraryTabs,
                firstVisibleLibraryTab = firstVisibleLibraryTab,
                onPlaySong = onPlaySong,
                onPlayAlbum = onPlayAlbum,
                onPlayAlbumShuffled = onPlayAlbumShuffled,
                onPlayArtist = onPlayArtist,
                onPlayPlaylist = onPlayPlaylist,
                onPlayPlaylistShuffled = onPlayPlaylistShuffled,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
                onToggleFavorite = onToggleFavorite,
                onSeek = onSeek,
                onLyricsSeek = onLyricsSeek,
                streamingMusicViewModel = streamingMusicViewModel
            )
        }
        }
    }
    
    // Global Update Bottom Sheet - shows automatically when update is available
    val isOnUpdatesScreen = currentRoute == Screen.TunerUpdates.route
    if (showUpdateBottomSheet && !isOnUpdatesScreen) {
        UpdateBottomSheet(
            updaterViewModel = updaterViewModel,
            onDismiss = { showUpdateBottomSheet = false },
            onUpdateClick = { immediate ->
                showUpdateBottomSheet = false
                // Navigate to update settings
                navController.navigate(Screen.TunerUpdates.route) {
                    launchSingleTop = true
                }
            }
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun LocalNavigationContent(
    universalSearchQuery: String,
    onUniversalSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController,
    viewModel: MusicViewModel,
    themeViewModel: ThemeViewModel,
    appSettings: chromahub.rhythm.app.shared.data.model.AppSettings,
    snackbarHostState: SnackbarHostState,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    currentSong: chromahub.rhythm.app.shared.data.model.Song?,
    currentRoute: String,
    isPlayerExpanded: Boolean,
    onPlayerExpandedChange: (Boolean) -> Unit,
    isPlaying: Boolean,
    progress: () -> Float,
    onPlayPause: () -> Unit,
    onPlayerClick: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onMiniPlayerDismiss: () -> Unit,
    showMiniPlayer: Boolean,
    showBottomNav: Boolean,
    effectiveAnchorRoute: String,
    effectiveShowMiniPlayer: Boolean,
    effectiveShowBottomNav: Boolean,
    isTablet: Boolean,
    startDestination: String,
    songs: List<chromahub.rhythm.app.shared.data.model.Song>,
    allSongs: List<chromahub.rhythm.app.shared.data.model.Song>,
    albums: List<chromahub.rhythm.app.shared.data.model.Album>,
    artists: List<chromahub.rhythm.app.shared.data.model.Artist>,
    playlists: List<chromahub.rhythm.app.shared.data.model.Playlist>,
    isShuffleEnabled: Boolean,
    repeatMode: Int,
    isFavorite: Boolean,
    sortOrder: MusicViewModel.SortOrder,
    showLyrics: Boolean,
    showOnlineOnlyLyrics: Boolean,
    lyrics: chromahub.rhythm.app.shared.data.model.LyricsData?,
    isLoadingLyrics: Boolean,
    recentlyPlayed: List<chromahub.rhythm.app.shared.data.model.Song>,
    currentDevice: PlaybackLocation?,
    isMediaScanning: Boolean,
    useSystemTheme: Boolean,
    darkMode: Boolean,
    useExperimentalPlayerUi: Boolean,
    libraryTabOrder: List<String>,
    hiddenLibraryTabs: Set<String>,
    firstVisibleLibraryTab: LibraryTab,
    onPlaySong: (chromahub.rhythm.app.shared.data.model.Song) -> Unit,
    onPlayAlbum: (chromahub.rhythm.app.shared.data.model.Album) -> Unit,
    onPlayAlbumShuffled: (chromahub.rhythm.app.shared.data.model.Album) -> Unit,
    onPlayArtist: (chromahub.rhythm.app.shared.data.model.Artist) -> Unit,
    onPlayPlaylist: (chromahub.rhythm.app.shared.data.model.Playlist) -> Unit,
    onPlayPlaylistShuffled: (chromahub.rhythm.app.shared.data.model.Playlist) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSeek: (Float) -> Unit,
    onLyricsSeek: (Long) -> Unit,
    streamingMusicViewModel: StreamingMusicViewModel
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val songShareHandler = LocalSongShareHandler.current

    val openPlayer: () -> Unit = {
        viewModel.refreshAudioDevices()
        onPlayerExpandedChange(true)
    }

    val appMode by appSettings.appMode.collectAsState()
    val isStreamingMode = appMode == "STREAMING"
    val unifiedLibraryEnabled by appSettings.unifiedLibraryEnabled.collectAsState()
    val floatingNavigationBar by appSettings.floatingNavigationBar.collectAsState()
    val floatingNavSearchLeft by appSettings.floatingNavSearchLeft.collectAsState()
    val streamingSessions by streamingMusicViewModel.serviceSessions.collectAsState()
    val streamingLikedSongs by streamingMusicViewModel.likedSongs.collectAsState()
    val streamingSavedPlaylists by streamingMusicViewModel.savedPlaylists.collectAsState()
    val streamingSavedAlbums by streamingMusicViewModel.savedAlbums.collectAsState()
    val streamingNewReleases by streamingMusicViewModel.newReleases.collectAsState()
    val streamingRecommendations by streamingMusicViewModel.recommendations.collectAsState()
    val streamingDownloadedSongs by streamingMusicViewModel.downloadedSongs.collectAsState()
    val streamingDownloadedAlbums by streamingMusicViewModel.downloadedAlbums.collectAsState()
    val streamingDownloadedArtists by streamingMusicViewModel.downloadedArtists.collectAsState()
    val streamingAllSongs by streamingMusicViewModel.allSongs.collectAsState()
    val streamingDownloadingSongIds by streamingMusicViewModel.downloadingSongIds.collectAsState()
    val streamingBulkDownload by streamingMusicViewModel.bulkDownload.collectAsState()
    val streamingFollowedArtists by streamingMusicViewModel.followedArtists.collectAsState()
    val streamingCurrentSong by streamingMusicViewModel.currentSong.collectAsState()
    val streamingLikedSongIds = remember(streamingLikedSongs) {
        streamingLikedSongs.map { it.id }.toSet()
    }
    val streamingDownloadedSongIds = remember(streamingDownloadedSongs) {
        streamingDownloadedSongs.map { it.id }.toSet()
    }
    val streamingAlbumCatalog = remember(streamingSavedAlbums, streamingNewReleases, streamingDownloadedAlbums) {
        (streamingSavedAlbums + streamingNewReleases + streamingDownloadedAlbums).distinctBy { it.id }
    }
    val playbackStatsSummary by viewModel.playbackStatsSummary.collectAsState()
    val listeningTime by viewModel.listeningTime.collectAsState()

    var showStreamingAddToPlaylist by remember { mutableStateOf(false) }
    var selectedStreamingSongForPlaylist by remember { mutableStateOf<StreamingSong?>(null) }
    val onStreamingAddSongToPlaylist: (StreamingSong) -> Unit = { song ->
        selectedStreamingSongForPlaylist = song
        showStreamingAddToPlaylist = true
    }

    val streamingIsLoading by streamingMusicViewModel.isLoading.collectAsState()
    val streamingError by streamingMusicViewModel.error.collectAsState()
    val selectedStreamingService by appSettings.streamingService.collectAsState()
    val streamingServiceId = remember(selectedStreamingService) {
        StreamingServiceOptions.defaults.firstOrNull { it.id == selectedStreamingService }?.id
            ?: selectedStreamingService
    }
    val streamingServiceName = remember(streamingServiceId) {
        StreamingServiceOptions.defaults.firstOrNull { it.id == streamingServiceId }
            ?.let { context.getString(it.nameRes) }
            ?: streamingServiceId
    }
    val streamingIsAuthenticated by streamingMusicViewModel.isAuthenticated.collectAsState()
    val streamingIsOnline by streamingMusicViewModel.isOnline.collectAsState()
    val offlineMode by appSettings.offlineMode.collectAsState()
    val isEffectivelyOffline = !streamingIsOnline || !streamingIsAuthenticated || offlineMode
    val streamingServiceConnected = remember(streamingSessions, streamingServiceId, isEffectivelyOffline) {
        streamingSessions[streamingServiceId]?.isConnected == true && !isEffectivelyOffline
    }
    val streamingSongById by rememberOffMain(emptyMap<String, StreamingSong>(), streamingAllSongs, streamingRecommendations, streamingLikedSongs, streamingDownloadedSongs) {
        (streamingAllSongs + streamingRecommendations + streamingLikedSongs + streamingDownloadedSongs)
            .distinctBy { it.id }
            .associateBy { it.id }
    }
    val playStreamingMappedQueue: (List<chromahub.rhythm.app.shared.data.model.Song>, Int, Boolean) -> Unit =
        { mappedSongs, startIndex, shuffle ->
            val fallbackSource = streamingMusicViewModel.currentService.value
            val originals = mappedSongs.map { song ->
                streamingSongById[song.id] ?: song.toStreamingSongFallback(fallbackSource)
            }
            if (originals.isNotEmpty()) {
                streamingMusicViewModel.playQueue(originals, startIndex, shuffle, pinStartIndex = shuffle)
            }
        }
    val streamingMappedSongs by rememberOffMain(emptyList<chromahub.rhythm.app.shared.data.model.Song>(), streamingServiceConnected, streamingAllSongs, streamingRecommendations, streamingLikedSongs, streamingDownloadedSongs) {
        val base = if (!streamingServiceConnected) {
            streamingDownloadedSongs
        } else if (streamingAllSongs.isNotEmpty()) {
            (streamingAllSongs + streamingDownloadedSongs).distinctBy { it.id }
        } else {
            (streamingRecommendations + streamingLikedSongs + streamingDownloadedSongs).distinctBy { it.id }
        }
        base.map { it.toLibrarySong() }
    }
    val streamingMappedAlbums = remember(streamingServiceConnected, streamingSavedAlbums, streamingNewReleases, streamingDownloadedAlbums) {
        val base = if (!streamingServiceConnected) {
            streamingDownloadedAlbums
        } else {
            (streamingSavedAlbums + streamingNewReleases + streamingDownloadedAlbums).distinctBy { it.id }
        }
        base.map { it.toLibraryAlbum(emptyList()) }
    }
    val streamingMappedArtists by rememberOffMain(emptyList<chromahub.rhythm.app.shared.data.model.Artist>(), streamingServiceConnected, streamingFollowedArtists, streamingAllSongs, streamingDownloadedArtists, streamingDownloadedSongs) {
        val baseArtists = if (!streamingServiceConnected) {
            streamingDownloadedArtists
        } else if (streamingFollowedArtists.isNotEmpty() || streamingDownloadedArtists.isNotEmpty()) {
            (streamingFollowedArtists + streamingDownloadedArtists).distinctBy { it.id }
        } else {
            val allSongsPool = (streamingAllSongs + streamingDownloadedSongs).distinctBy { it.id }
            val artistNames = allSongsPool.mapNotNull { it.artist.takeIf { a -> a.isNotBlank() } }.distinct()
            artistNames.map { name ->
                val fallbackArt = allSongsPool.firstOrNull { it.artist.equals(name, ignoreCase = true) }?.artworkUri
                StreamingArtist(
                    id = "derived::$name",
                    name = name,
                    artworkUri = fallbackArt,
                    songCount = allSongsPool.count { it.artist.equals(name, ignoreCase = true) },
                    albumCount = allSongsPool.filter { it.artist.equals(name, ignoreCase = true) }.map { it.album }.distinct().size,
                    sourceType = streamingMusicViewModel.currentService.value
                )
            }
        }
        baseArtists.map {
            it.toLibraryArtist(
                librarySongs = emptyList(),
                libraryAlbums = emptyList(),
                separatorEnabled = false,
                separatorDelimiters = ""
            )
        }
    }
    // The playlists cached on the device are shown offline too; they were hidden whenever the
    // service counted as not connected, so offline the Playlists tab read "No playlists yet".
    val streamingMappedPlaylists = remember(streamingSavedPlaylists) {
        streamingSavedPlaylists.map { it.toLibraryPlaylist(context) }
    }

    LaunchedEffect(unifiedLibraryEnabled, streamingServiceConnected) {
        if (unifiedLibraryEnabled && streamingServiceConnected && streamingAllSongs.isEmpty() && !streamingIsLoading) {
            streamingMusicViewModel.loadLibrary()
        }
    }

    val streamingSongIds = remember(streamingMappedSongs) { streamingMappedSongs.mapTo(HashSet()) { it.id } }
    val streamingAlbumIds = remember(streamingMappedAlbums) { streamingMappedAlbums.mapTo(HashSet()) { it.id } }
    val streamingArtistIds = remember(streamingMappedArtists) { streamingMappedArtists.mapTo(HashSet()) { it.id } }
    val streamingPlaylistIds = remember(streamingMappedPlaylists) { streamingMappedPlaylists.mapTo(HashSet()) { it.id } }

    val displaySongs = remember(songs, streamingMappedSongs, unifiedLibraryEnabled, isStreamingMode) {
        UnifiedLibraryMerger.mergeSongs(songs, streamingMappedSongs, unifiedLibraryEnabled, isStreamingMode)
    }
    val displayAlbums = remember(albums, streamingMappedAlbums, unifiedLibraryEnabled, isStreamingMode) {
        UnifiedLibraryMerger.mergeAlbums(albums, streamingMappedAlbums, unifiedLibraryEnabled, isStreamingMode)
    }
    val displayArtists = remember(artists, streamingMappedArtists, unifiedLibraryEnabled, isStreamingMode) {
        UnifiedLibraryMerger.mergeArtists(artists, streamingMappedArtists, unifiedLibraryEnabled, isStreamingMode)
    }
    val displayPlaylists = remember(playlists, streamingMappedPlaylists, unifiedLibraryEnabled, isStreamingMode) {
        UnifiedLibraryMerger.mergePlaylists(playlists, streamingMappedPlaylists, unifiedLibraryEnabled, isStreamingMode)
    }

    // Route streaming playback through the shared local player (streaming songs map to local songs).
    LaunchedEffect(streamingMusicViewModel, viewModel, navController) {
        streamingMusicViewModel.setPlaybackHandler { streamingQueue, startIndex ->
            val mappedQueue = streamingQueue.mapNotNull { it.toLocalSong() }
            if (mappedQueue.isEmpty()) {
                streamingMusicViewModel.reportError(
                    "Playback failed: Unable to convert streaming songs for playback. " +
                        "Try reconnecting to your service."
                )
                return@setPlaybackHandler
            }
            if (streamingQueue.size != mappedQueue.size) {
                streamingMusicViewModel.reportWarning(
                    "Some songs in queue couldn't be loaded for playback."
                )
            }
            val safeIndex = startIndex.coerceIn(0, mappedQueue.lastIndex)
            viewModel.playSongFromSearch(mappedQueue[safeIndex], mappedQueue)
            openPlayer()
        }
        streamingMusicViewModel.setSeekHandlers(
            progressHandler = { progress -> viewModel.seekTo(progress) },
            positionHandler = { positionMs -> viewModel.seekTo(positionMs) }
        )
    }

    if (showStreamingAddToPlaylist && selectedStreamingSongForPlaylist != null) {
        val displaySong = remember(selectedStreamingSongForPlaylist) {
            selectedStreamingSongForPlaylist!!.toDisplaySong()
        }
        val displayPlaylists = remember(streamingSavedPlaylists) {
            streamingSavedPlaylists.map { it.toLibraryPlaylist(context) }
        }
        var showCreateStreamingPlaylistDialog by remember { mutableStateOf(false) }

        if (showCreateStreamingPlaylistDialog) {
            CreatePlaylistDialog(
                onDismiss = { showCreateStreamingPlaylistDialog = false },
                onConfirm = { name ->
                    streamingMusicViewModel.createPlaylist(name)
                    showCreateStreamingPlaylistDialog = false
                },
                song = selectedStreamingSongForPlaylist?.toLocalSong(),
                onConfirmWithSong = { name ->
                    selectedStreamingSongForPlaylist?.let { streamingSong ->
                        streamingMusicViewModel.createPlaylist(name, listOf(streamingSong))
                    } ?: run {
                        streamingMusicViewModel.createPlaylist(name)
                    }
                    showCreateStreamingPlaylistDialog = false
                }
            )
        }

        AddToPlaylistBottomSheet(
            song = displaySong,
            playlists = displayPlaylists,
            onDismissRequest = {
                showStreamingAddToPlaylist = false
                selectedStreamingSongForPlaylist = null
            },
            onAddToPlaylist = { playlist ->
                selectedStreamingSongForPlaylist?.let { song ->
                    streamingMusicViewModel.addSongToPlaylist(playlist.id, song)
                }
                showStreamingAddToPlaylist = false
                selectedStreamingSongForPlaylist = null
            },
            onCreateNewPlaylist = {
                showCreateStreamingPlaylistDialog = true
            }
        )
    }

    val showAddToPlaylistSheet = remember { mutableStateOf(false) }
    val showCreatePlaylistDialog = remember { mutableStateOf(false) }
    val songForCreatePlaylistDialog = remember { mutableStateOf<chromahub.rhythm.app.shared.data.model.Song?>(null) }

    LaunchedEffect(viewModel.selectedSongForPlaylist.collectAsState().value) {
        if (viewModel.selectedSongForPlaylist.value != null) {
            showAddToPlaylistSheet.value = true
        }
    }

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isLibraryRoute = remember(currentRoute) {
        currentRoute.substringBefore("?") == Screen.Library.route.substringBefore("?")
    }
    val isLibraryStartDestination = remember(startDestination) {
        startDestination.substringBefore("?") == Screen.Library.route.substringBefore("?")
    }

    BackHandler(enabled = isLibraryRoute && !isLibraryStartDestination) {
        navigateToTopLevel(Screen.Home.route)
    }

    val navigateBackOrToLanding: () -> Unit = {
        val previousRoute = navController.previousBackStackEntry?.destination?.route
        if (previousRoute == Screen.Player.route) {
            navController.popBackStack(Screen.Player.route, inclusive = true)
        } else {
            val popped = navController.popBackStack()
            if (!popped) {
                navController.navigate(startDestination) {
                    popUpTo(navController.graph.id) {
                        inclusive = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }
    val navigateToLanding: () -> Unit = {
        navController.navigate(startDestination) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }
    val navigateBackOrToSettings: () -> Unit = {
        val popped = navController.popBackStack()
        if (!popped) {
            navigateToTopLevel(Screen.Settings.route)
        }
    }


    val miniPlayerThemeId by appSettings.miniPlayerThemeId.collectAsState()
    val bottomNavIconOnly by appSettings.bottomNavIconOnly.collectAsState()
    val respectAlbumOnPlay by appSettings.respectAlbumOnPlay.collectAsState()

    Scaffold(
        modifier = modifier,
        snackbarHost = {},
        bottomBar = {
            val bottomChromeVisible = showMiniPlayer || showBottomNav
            val bottomChromeAlpha by animateFloatAsState(
                targetValue = if (bottomChromeVisible) 1f else 0f,
                animationSpec = tween(durationMillis = 220),
                label = "local_bottom_chrome_alpha"
            )
            val systemNavBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val miniPlayerBottomOffset by animateDpAsState(
                targetValue = when {
                    effectiveShowBottomNav -> MusicDimensions.bottomNavigationHeight + 12.dp + systemNavBarPadding
                    effectiveAnchorRoute == Screen.Search.route -> 88.dp + systemNavBarPadding
                    else -> 8.dp + systemNavBarPadding
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "local_miniplayer_bottom_offset"
            )

            val miniPlayerHeight = if (miniPlayerThemeId == "EXPRESSIVE") 84.dp else 110.dp
            val gradientHeight by animateDpAsState(
                targetValue = when {
                    effectiveShowBottomNav && effectiveShowMiniPlayer -> MusicDimensions.bottomNavigationHeight + 16.dp + miniPlayerHeight + 32.dp
                    effectiveShowBottomNav -> MusicDimensions.bottomNavigationHeight + 32.dp
                    effectiveShowMiniPlayer -> miniPlayerHeight + 32.dp
                    else -> 0.dp
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "local_navigation_gradient_height"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                if (gradientHeight > 0.dp && !isTablet) {
                    val systemNavBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(gradientHeight + systemNavBarPadding)
                            .align(Alignment.BottomCenter)
                            .graphicsLayer { alpha = bottomChromeAlpha }
                            .background(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0f to Color.Transparent,
                                        0.25f to MaterialTheme.colorScheme.background.copy(alpha = 0.28f),
                                        0.62f to MaterialTheme.colorScheme.background.copy(alpha = 0.76f),
                                        1f to MaterialTheme.colorScheme.background.copy(alpha = 1f)
                                    )
                                )
                            )
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {

                // Global RhythmPlayerSheet
                val showPlayerSheet = currentSong != null && (showMiniPlayer || isPlayerExpanded)
                if (showPlayerSheet) {
                    val bottomBarHeightPx = with(LocalDensity.current) { MusicDimensions.bottomNavigationHeight.roundToPx() }
                    val queueState by viewModel.currentQueue.collectAsState()
                    RhythmPlayerSheet(
                        isExpanded = isPlayerExpanded,
                        onExpand = {
                            openPlayer()
                        },
                        onCollapse = {
                            onPlayerExpandedChange(false)
                        },
                        onMiniPlayerDismiss = {
                            onMiniPlayerDismiss()
                        },
                        song = currentSong,
                        isPlaying = isPlaying,
                        progress = progress,
                        location = currentDevice,
                        queuePosition = queueState.currentIndex + 1,
                        queueTotal = queueState.songs.size,
                        onPlayPause = onPlayPause,
                        onSkipNext = onSkipNext,
                        onSkipPrevious = onSkipPrevious,
                        onSeek = { position ->
                            viewModel.seekTo(position)
                        },
                        onLyricsSeek = onLyricsSeek,
                        onLocationClick = {
                            viewModel.showOutputSwitcherDialog()
                        },
                        onQueueClick = {
                            // Handled internally by PlayerScreen
                        },
                        isShuffleEnabled = isShuffleEnabled,
                        repeatMode = repeatMode,
                        isFavorite = if (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(currentSong, streamingSongIds))) {
                            (streamingSongById[currentSong.id] ?: streamingCurrentSong)?.let {
                                streamingLikedSongIds.contains(it.id)
                            } ?: streamingLikedSongIds.contains(currentSong.id)
                        } else isFavorite,
                        onToggleFavorite = if (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(currentSong, streamingSongIds))) {
                            {
                                val s = streamingSongById[currentSong.id] ?: streamingCurrentSong
                                if (s != null) {
                                    val isLiked = streamingLikedSongIds.contains(s.id)
                                    if (isLiked) streamingMusicViewModel.unlikeSong(s)
                                    else streamingMusicViewModel.likeSong(s)
                                }
                            }
                        } else onToggleFavorite,
                        onToggleShuffle = onToggleShuffle,
                        onToggleRepeat = onToggleRepeat,
                        onAddToPlaylist = { showAddToPlaylistSheet.value = true },
                        showLyrics = showLyrics,
                        onlineOnlyLyrics = showOnlineOnlyLyrics,
                        lyrics = lyrics,
                        isLoadingLyrics = isLoadingLyrics,
                        onRetryLyrics = {
                            viewModel.retryFetchLyrics()
                        },
                        volume = viewModel.volume.collectAsState().value,
                        isMuted = viewModel.isMuted.collectAsState().value,
                        onVolumeChange = { volume ->
                            viewModel.setVolume(volume)
                        },
                        onToggleMute = {
                            viewModel.toggleMute()
                        },
                        onRefreshDevices = {
                            viewModel.startDeviceMonitoringOnDemand()
                        },
                        onStopDeviceMonitoring = {
                            viewModel.stopDeviceMonitoringOnDemand()
                        },
                        locations = viewModel.locations.collectAsState().value,
                        onLocationSelect = { location ->
                            viewModel.setCurrentDevice(location)
                        },
                        onMaxVolume = {
                            viewModel.maxVolume()
                        },
                        playlists = displayPlaylists,
                        queue = viewModel.currentQueue.collectAsState().value.songs,
                        onSongClick = { song ->
                            viewModel.playSong(song)
                        },
                        onSongClickAtIndex = { index ->
                            viewModel.playSongAtIndex(index)
                        },
                        onRemoveFromQueueAtIndex = { index ->
                            viewModel.removeFromQueueAtIndex(index)
                        },
                        onMoveQueueItem = { fromIndex, toIndex ->
                            viewModel.moveQueueItem(fromIndex, toIndex)
                        },
                        onAddSongsToQueue = {
                            viewModel.addSongsToQueue()
                        },
                        onNavigateToLibrary = { tab ->
                            navController.navigate(Screen.Library.createRoute(tab)) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        showAddToPlaylistSheet = showAddToPlaylistSheet.value,
                        onAddToPlaylistSheetDismiss = {
                            showAddToPlaylistSheet.value = false
                            viewModel.clearSelectedSongForPlaylist()
                        },
                        onAddSongToPlaylist = { song, playlistId ->
                            if (isStreamingMode || playlistId.startsWith("subsonic::") || playlistId.startsWith("jellyfin::")) {
                                val streamingSong = streamingSongById[song.id] ?: streamingCurrentSong
                                if (streamingSong != null) {
                                    streamingMusicViewModel.addSongToPlaylist(playlistId, streamingSong)
                                } else {
                                    viewModel.addSongToPlaylist(song, playlistId) { message ->
                                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } else {
                                viewModel.addSongToPlaylist(song, playlistId) { message ->
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onCreatePlaylist = { name ->
                            if (isStreamingMode) {
                                val streamingSong = streamingSongById[currentSong.id] ?: streamingCurrentSong
                                streamingMusicViewModel.createPlaylist(name, listOfNotNull(streamingSong))
                            } else {
                                viewModel.createPlaylist(name)
                            }
                        },
                        onShowCreatePlaylistDialog = { song ->
                            songForCreatePlaylistDialog.value = song
                            showCreatePlaylistDialog.value = true
                        },
                        onClearQueue = {
                            viewModel.clearQueue()
                        },
                        isMediaLoading = viewModel.isBuffering.collectAsState().value,
                        isSeeking = viewModel.isSeeking.collectAsState().value,
                        songs = if (unifiedLibraryEnabled) displaySongs else viewModel.filteredSongs.collectAsState().value,
                        albums = if (unifiedLibraryEnabled) displayAlbums else viewModel.albums.collectAsState().value,
                        artists = if (unifiedLibraryEnabled) displayArtists else viewModel.artists.collectAsState().value,
                        onPlayAlbumSongs = { songs -> viewModel.playSongs(songs) },
                        onShuffleAlbumSongs = { songs -> viewModel.playShuffled(songs) },
                        onPlayArtistSongs = { songs -> viewModel.playSongs(songs) },
                        onShuffleArtistSongs = { songs -> viewModel.playShuffled(songs) },
                        appSettings = appSettings,
                        musicViewModel = viewModel,
                        navController = navController,
                        isStreamingMode = isStreamingMode,
                        miniPlayerBottomOffset = miniPlayerBottomOffset
                    )
                }

                // Navigation bar shown only on specific routes with spring animation
                AnimatedVisibility(
                    visible = showBottomNav,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically(
                        initialOffsetY = { fullHeight -> fullHeight / 2 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ) + fadeIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ),
                    exit = slideOutVertically(
                        targetOffsetY = { fullHeight -> fullHeight / 2 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ) + fadeOut(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    )
                ) {
                    if (floatingNavigationBar) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(top = 8.dp, bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .align(Alignment.BottomCenter),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                val navBarDims = DisplayScalingPolicy.resolveNavBarDimensions(
                                    windowWidthDp = windowScreenWidthDp(),
                                    windowHeightDp = windowScreenHeightDp(),
                                    fontScale = LocalDensity.current.fontScale
                                )
                                if (floatingNavSearchLeft) {
                                    FloatingNavSearchButton(context, haptic, navController, navBarDims.heightDp.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                }

                                // Expressive Navigation bar Surface with pill shape
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = ExpressiveShapes.Full, // Full pill shape for expressive design
                                    tonalElevation = 3.dp,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .height(navBarDims.heightDp.dp)
                                        .weight(1f) // Make it take up available space
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Use first visible library tab based on user's tab order
                                        val libraryRoute =
                                            Screen.Library.createRoute(firstVisibleLibraryTab)
                                        val items = listOf(
                                             Triple(
                                                 Screen.Home.route, context.getString(R.string.common_home),
                                                 Pair(RhythmIcons.HomeFilled, RhythmIcons.Home)
                                             ),
                                             Triple(
                                                 libraryRoute, context.getString(R.string.common_library),
                                                 Pair(RhythmIcons.Navigation.Library, RhythmIcons.Navigation.LibraryOutlined)
                                             )
                                         )

                                         items.forEachIndexed { index, (route, title, icons) ->
                                             val isSelected = when (route) {
                                                 Screen.Home.route -> currentRoute == Screen.Home.route
                                                 libraryRoute -> currentRoute.startsWith("library")
                                                 else -> false
                                             }

                                            val (selectedIcon, unselectedIcon) = icons

                                            // Enhanced animation values with spring physics
                                            val animatedScale by animateFloatAsState(
                                                targetValue = if (isSelected) 1.05f else 1.0f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessLow
                                                ),
                                                label = "scale_$title"
                                            )

                                            val animatedAlpha by animateFloatAsState(
                                                targetValue = if (isSelected) 1f else 0.7f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessLow
                                                ),
                                                label = "alpha_$title"
                                            )

                                            // Background pill animation with spring
                                            val pillWidth by animateDpAsState(
                                                targetValue = if (isSelected) {
                                                    if (bottomNavIconOnly) 56.dp else navBarDims.selectedPillMinWidthDp.dp
                                                } else {
                                                    0.dp
                                                },
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessLow
                                                ),
                                                label = "pillWidth_$title"
                                            )

                                            val iconColor by animateColorAsState(
                                                targetValue = if (isSelected)
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                else
                                                    MaterialTheme.colorScheme.onSurfaceVariant,
                                                animationSpec = tween(300),
                                                label = "iconColor_$title"
                                            )

                                            val haptic = LocalHapticFeedback.current

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clickable {
                                                        HapticUtils.performHapticFeedback(
                                                            context,
                                                            haptic,
                                                            HapticType.HEAVY
                                                        )
                                                        navController.navigate(route) {
                                                            popUpTo(navController.graph.findStartDestination().id) {
                                                                saveState = true
                                                            }
                                                            launchSingleTop = true
                                                            restoreState = true
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                // Horizontal layout for icon and text with animated pill background
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center,
                                                    modifier = Modifier
                                                        .graphicsLayer {
                                                            scaleX = animatedScale
                                                            scaleY = animatedScale
                                                            alpha = animatedAlpha
                                                        }
                                                        .then(
                                                            if (isSelected) Modifier
                                                                .clip(ExpressiveShapes.Full) // Expressive pill shape
                                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                                                .heightIn(min = navBarDims.pillInnerHeightDp.dp)
                                                                .widthIn(min = pillWidth) // Animated width
                                                                .padding(
                                                                    horizontal = navBarDims.pillHorizontalPaddingDp.dp,
                                                                    vertical = 6.dp
                                                                )
                                                            else Modifier.padding(
                                                                horizontal = navBarDims.unselectedHorizontalPaddingDp.dp
                                                            )
                                                        )
                                                ) {
                                                    // Animated icon with crossfade
                                                    androidx.compose.animation.Crossfade(
                                                        targetState = isSelected,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessVeryLow
                                                        ),
                                                        label = "iconCrossfade_$title"
                                                    ) { selected ->
                                                        Icon(
                                                            imageVector = if (selected) selectedIcon else unselectedIcon,
                                                            contentDescription = title,
                                                            tint = iconColor,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }

                                                    AnimatedVisibility(
                                                        visible = isSelected && !bottomNavIconOnly,
                                                        enter = fadeIn(
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                stiffness = Spring.StiffnessMedium
                                                            )
                                                        ) + expandHorizontally(
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                stiffness = Spring.StiffnessLow
                                                            )
                                                        ),
                                                        exit = fadeOut(
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                                stiffness = Spring.StiffnessLow
                                                            )
                                                        ) + shrinkHorizontally(
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                                stiffness = Spring.StiffnessLow
                                                            )
                                                        )
                                                    ) {
                                                        Row {
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(
                                                                text = title,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = iconColor,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!floatingNavSearchLeft) {
                                    Spacer(modifier = Modifier.width(12.dp))
                                    FloatingNavSearchButton(context, haptic, navController, navBarDims.heightDp.dp)
                                }
                            }
                        }
                    } else {
                        // Docked navigation bar
                        val libraryRoute = Screen.Library.createRoute(firstVisibleLibraryTab)
                        val dockedItems = listOf(
                            Triple(
                                Screen.Home.route,
                                context.getString(R.string.common_home),
                                Pair(RhythmIcons.HomeFilled, RhythmIcons.Home)
                            ),
                            Triple(
                                libraryRoute,
                                context.getString(R.string.common_library),
                                Pair(RhythmIcons.Navigation.Library, RhythmIcons.Navigation.LibraryOutlined)
                            ),
                            Triple(
                                Screen.Search.route,
                                stringResource(R.string.cd_search),
                                Pair(RhythmIcons.SearchFilled, RhythmIcons.Search)
                            ),
                            Triple(
                                Screen.Settings.route,
                                context.getString(R.string.settings_title),
                                Pair(RhythmIcons.SettingsFilled, RhythmIcons.Settings)
                            )
                        )

                        val navContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        val cornerRadius = 24.dp

                        Box(modifier = Modifier.fillMaxWidth()) {
                            // Left inverted corner fillet
                            Canvas(
                                modifier = Modifier
                                    .size(cornerRadius)
                                    .align(Alignment.TopStart)
                                    .offset(y = -cornerRadius)
                            ) {
                                val path = Path().apply {
                                    moveTo(0f, 0f)
                                    lineTo(0f, size.height)
                                    lineTo(size.width, size.height)
                                    arcTo(
                                        rect = Rect(0f, -size.height, size.width * 2, size.height),
                                        startAngleDegrees = 90f,
                                        sweepAngleDegrees = 90f,
                                        forceMoveTo = false
                                    )
                                    close()
                                }
                                drawPath(path, color = navContainerColor)
                            }

                            // Right inverted corner fillet
                            Canvas(
                                modifier = Modifier
                                    .size(cornerRadius)
                                    .align(Alignment.TopEnd)
                                    .offset(y = -cornerRadius)
                            ) {
                                val path = Path().apply {
                                    moveTo(size.width, 0f)
                                    lineTo(size.width, size.height)
                                    lineTo(0f, size.height)
                                    arcTo(
                                        rect = Rect(-size.width, -size.height, size.width, size.height),
                                        startAngleDegrees = 90f,
                                        sweepAngleDegrees = -90f,
                                        forceMoveTo = false
                                    )
                                    close()
                                }
                                drawPath(path, color = navContainerColor)
                            }

                            NavigationBar(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = navContainerColor,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                Spacer(Modifier.width(8.dp))
                                dockedItems.forEach { (route, title, icons) ->
                                    val isSelected = when (route) {
                                        Screen.Home.route -> currentRoute == Screen.Home.route
                                        libraryRoute -> currentRoute.startsWith("library")
                                        Screen.Search.route -> currentRoute == Screen.Search.route
                                        Screen.Settings.route -> currentRoute == Screen.Settings.route
                                        else -> false
                                    }
                                    val (selectedIcon, unselectedIcon) = icons

                                    NavigationBarItem(
                                        selected = isSelected,
                                        onClick = {
                                            HapticUtils.performHapticFeedback(
                                                context,
                                                haptic,
                                                HapticType.HEAVY
                                            )
                                            navController.navigate(route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (isSelected) selectedIcon else unselectedIcon,
                                                contentDescription = title,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        },
                                        label = if (bottomNavIconOnly) null else {
                                            {
                                                Text(
                                                    text = title,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Main content
            SharedTransitionLayout {
            CompositionLocalProvider(
                LocalRhythmSharedTransitionScope provides this,
                LocalRhythmMorphRadiiStore provides remember { RhythmMorphRadiiStore() }
            ) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier
                    .fillMaxSize()
                    .rhythmRecede(MaterialTheme.colorScheme.background),
                predictivePopEnterTransition = { swipeEdge ->
                    when {
                        targetState.destination.route == Screen.Player.route -> {
                            EnterTransition.None
                        }
                        targetState.destination.route?.startsWith("home") == true &&
                            initialState.destination.route?.startsWith("library") == true -> {
                            fadeIn(animationSpec = tween(300)) +
                                slideInHorizontally(
                                    initialOffsetX = { -it },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                        }
                        targetState.destination.route?.startsWith("library") == true &&
                            initialState.destination.route?.startsWith("home") == true -> {
                            fadeIn(animationSpec = tween(300)) +
                                slideInHorizontally(
                                    initialOffsetX = { it },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                        }
                        else -> {
                            fadeIn(animationSpec = tween(250))
                        }
                    }
                },
                predictivePopExitTransition = { swipeEdge ->
                    when {
                        initialState.destination.route == Screen.Player.route -> {
                            ExitTransition.None
                        }
                        initialState.destination.route?.startsWith("library") == true &&
                            targetState.destination.route?.startsWith("home") == true -> {
                            fadeOut(animationSpec = tween(300)) +
                                slideOutHorizontally(
                                    targetOffsetX = { if (swipeEdge == 0) it else -it },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                        }
                        initialState.destination.route?.startsWith("home") == true &&
                            targetState.destination.route?.startsWith("library") == true -> {
                            fadeOut(animationSpec = tween(300)) +
                                slideOutHorizontally(
                                    targetOffsetX = { if (swipeEdge == 0) it else -it },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                        }
                        else -> {
                            fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                        }
                    }
                }
            ) {
                composable(
                    route = Screen.Home.route,
                    enterTransition = {
                        when {
                            initialState.destination.route?.startsWith("library") == true -> {
                                // Horizontal slide animation when coming from Library
                                fadeIn(animationSpec = tween(300)) +
                                        slideInHorizontally(
                                            initialOffsetX = { -it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Default animation for other sources
                                fadeIn(animationSpec = tween(300))
                            }
                        }
                    },
                    exitTransition = {
                        when {
                            targetState.destination.route == Screen.Player.route -> {
                                ExitTransition.None
                            }
                            targetState.destination.route?.startsWith("library") == true -> {
                                // Horizontal slide animation when going to Library
                                fadeOut(animationSpec = tween(300)) +
                                        slideOutHorizontally(
                                            targetOffsetX = { -it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Default animation for other destinations
                                fadeOut(animationSpec = tween(300))
                            }
                        }
                    },
                    popEnterTransition = {
                        when {
                            initialState.destination.route == Screen.Player.route -> {
                                EnterTransition.None
                            }
                            initialState.destination.route?.startsWith("library") == true -> {
                                // Restore horizontal slide animation when popping back from Library
                                fadeIn(animationSpec = tween(300)) +
                                        slideInHorizontally(
                                            initialOffsetX = { -it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Simple faster fade animation when popping back from other screens
                                fadeIn(animationSpec = tween(200))
                            }
                        }
                    },
                    popExitTransition = {
                        // Simple faster fade animation when being popped from
                        fadeOut(animationSpec = tween(200))
                    }
                ) {
                    ProvideRhythmMorphScope(this@composable) {
                    HomeScreen(
                            musicViewModel = viewModel,
                            songs = displaySongs,
                            albums = displayAlbums,
                            artists = displayArtists,
                            recentlyPlayed = recentlyPlayed,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            onSongClick = { song ->
                                if (unifiedLibraryEnabled) {
                                    val keepShuffle = appSettings.keepShuffleOnSelection.value && isShuffleEnabled
                                    val idx = displaySongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                    viewModel.playQueue(
                                        songs = displaySongs,
                                        enableShuffle = keepShuffle,
                                        startIndex = idx,
                                        pinStartIndex = keepShuffle
                                    )
                                } else {
                                    onPlaySong(song)
                                }
                            },
                            onAlbumClick = { album ->
                                if (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingAlbum(album, streamingAlbumIds, streamingSongIds)) {
                                    navController.navigate(StreamingRoutes.album(album.id, album.title)) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    navController.navigate(Screen.AlbumDetail.createRoute(album.id, album.title))
                                }
                            },
                            onArtistClick = { artist ->
                                if (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingArtist(artist, streamingArtistIds)) {
                                    navController.navigate(StreamingRoutes.artist(artist.id, artist.name)) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    onPlayArtist(artist)
                                }
                            },
                            onPlayPause = onPlayPause,
                            onPlayerClick = {
                                openPlayer()},
                            onViewAllSongs = {
                                // Navigate to songs screen
                                navController.navigate(Screen.Library.createRoute(LibraryTab.SONGS)) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onViewAllAlbums = {
                                navController.navigate(Screen.Library.createRoute(LibraryTab.ALBUMS)) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onViewAllArtists = {
                                navController.navigate(Screen.Library.createRoute(LibraryTab.ARTISTS)) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onSkipNext = onSkipNext,
                            onSearchClick = {
                                navigateToTopLevel(Screen.Search.route)
                            },
                            onSettingsClick = {
                                // Navigate to the settings screen
                                navigateToTopLevel(Screen.Settings.route)
                            },
                            onNavigateToLibrary = {
                                // Navigate to library with playlists tab selected
                                navController.navigate(Screen.Library.createRoute(LibraryTab.PLAYLISTS)) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onNavigateToPlaylist = { playlistId ->
                                // Navigate to the specified playlist
                                // For "favorites", we'll use the ID "1" which is the favorites playlist
                                val id = if (playlistId == "favorites") "1" else playlistId
                                navController.navigate(Screen.PlaylistDetail.createRoute(id))
                            },
                            onAddToQueue = { song ->
                                viewModel.addSongToQueue(song)
                            },
                            onAddSongToPlaylist = { song, playlistId ->
                                viewModel.addSongToPlaylist(song, playlistId) { message ->
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onNavigateToStats = {
                                navigateToTopLevel(Screen.RhythmStats.route)
                            },
                            onNavigateToRhythmGuard = {
                                navController.navigate(Screen.TunerRhythmGuard.route)
                            },
                            onNavigateToReRhythm = {
                                navController.navigate(Screen.ReRhythm.route)
                            },
                            onNavigateToArtist = { artist ->
                                if (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingArtist(artist, streamingArtistIds)) {
                                    navController.navigate(StreamingRoutes.artist(artist.id, artist.name)) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    navController.navigate(Screen.ArtistDetail.createRoute(artist.name))
                                }
                            },
                            isStreamingMode = isStreamingMode,
                            unifiedLibraryEnabled = unifiedLibraryEnabled,
                            streamingSongIds = streamingSongIds,
                            streamingViewModel = streamingMusicViewModel,
                            streamingSongs = streamingMappedSongs,
                            streamingAlbums = streamingMappedAlbums,
                            streamingArtists = streamingMappedArtists,
                            streamingPlaylists = streamingMappedPlaylists,
                            streamingRecentlyPlayed = recentlyPlayed,
                            streamingServiceName = streamingServiceName,
                            streamingServiceConnected = streamingServiceConnected,
                            streamingIsLoading = streamingIsLoading,
                            streamingError = streamingError,
                            onConfigureService = { serviceId ->
                                val target = StreamingServiceOptions.defaults
                                    .firstOrNull { it.id.equals(serviceId, ignoreCase = true) }
                                    ?.id
                                    ?: streamingServiceId
                                navController.navigate(StreamingRoutes.serviceSetup(target)) {
                                    launchSingleTop = true
                                }
                            },
                            onSwitchToLocalMode = {
                                appSettings.setAppMode("LOCAL")
                                viewModel.restartApp()
                            },
                            onStreamingNavigateToArtist = { artist ->
                                navController.navigate(StreamingRoutes.artist(artist.id, artist.name)) {
                                    launchSingleTop = true
                                }
                            },
                            onStreamingNavigateToAlbum = { album ->
                                navController.navigate(StreamingRoutes.album(album.id, album.title)) {
                                    launchSingleTop = true
                                }
                            },
                            onStreamingNavigateToPlaylist = { playlist ->
                                navController.navigate(StreamingRoutes.playlist(playlist.id)) {
                                    launchSingleTop = true
                                }
                            },
                            onStreamingPlayQueue = { queue, startIndex, shuffle ->
                                streamingMusicViewModel.playQueue(queue, startIndex, shuffle)
                            },
                            onStreamingShuffleQueue = { queue ->
                                streamingMusicViewModel.playQueue(queue, 0, true)
                            }
                        )
                    }
                }

                composable(
                    Screen.Search.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    SlideUpCornerWrapper {
                        chromahub.rhythm.app.shared.presentation.screens.UniversalSearchScreen(
                            localViewModel = viewModel,
                            streamingViewModel = streamingMusicViewModel,
                            savedQuery = universalSearchQuery,
                            onQueryChange = onUniversalSearchQueryChange,
                            onLocalSongClick = { song, searchContextSongs ->
                                viewModel.playSongFromSearch(song, searchContextSongs)
                                openPlayer()},
                            onLocalAlbumClick = { album ->
                                navController.navigate(Screen.AlbumDetail.createRoute(album.id, album.title))
                            },
                            onLocalArtistClick = { artist -> navController.navigate(Screen.ArtistDetail.createRoute(artist.name)) },
                            onLocalPlaylistClick = { playlist -> navController.navigate(Screen.PlaylistDetail.createRoute(playlist.id)) },
                            onStreamingSongClick = { song ->
                                streamingMusicViewModel.playSong(song)
                                openPlayer()},
                            onStreamingAlbumClick = { streamingAlbum ->
                                navController.navigate(StreamingRoutes.album(streamingAlbum.id, streamingAlbum.title)) {
                                    launchSingleTop = true
                                }
                            },
                            onStreamingArtistClick = { artist ->
                                navController.navigate(StreamingRoutes.artist(artist.id, artist.name)) {
                                    launchSingleTop = true
                                }
                            },
                            onStreamingPlaylistClick = { playlist ->
                                navController.navigate(StreamingRoutes.playlist(playlist.id)) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = { navigateToLanding() }
                        )
                    }
                }


                composable(
                    Screen.Settings.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    SlideUpCornerWrapper {
                        // Use the settings screen (now the default)
                        SettingsScreenWrapper(
                            onBack = {
                                navigateBackOrToLanding()
                            },
                            appSettings = appSettings,
                            navController = navController,
                            musicViewModel = viewModel
                        )
                    }
                }
                // Tuner Settings Subroutes
                composable(Screen.TunerNotifications.route) {
                    NotificationsSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerLabs.route) {
                    chromahub.rhythm.app.shared.presentation.screens.settings.LabsSettingsScreen(
                        onBackClick = navigateBackOrToSettings,
                        onNavigateTo = { route ->
                            when (route) {
                                SettingsRoutes.VIPER -> navController.navigate(Screen.TunerViper.route)
                                SettingsRoutes.NATIVE_CAPABILITIES -> navController.navigate(Screen.TunerNativeCapabilities.route)
                                SettingsRoutes.RHYTHM_HAPTICS -> navController.navigate(Screen.TunerRhythmHaptics.route)
                                SettingsRoutes.RHYTHM_THEMES -> navController.navigate(Screen.TunerRhythmThemes.route)
                            }
                        }
                    )
                }

                composable(Screen.TunerAbout.route) {
                    chromahub.rhythm.app.shared.presentation.screens.settings.AboutScreen(
                        onBackClick = navigateBackOrToSettings,
                        onNavigateToUpdates = {
                            navController.navigate(Screen.TunerUpdates.route) {
                                launchSingleTop = true
                            }
                        },
                        onNavigateTo = { route ->
                            navController.navigate(route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.TunerNativeCapabilities.route) {
                    chromahub.rhythm.app.shared.presentation.screens.settings.NativeCapabilitiesSettingsScreen(
                        onBackClick = navigateBackOrToSettings
                    )
                }

                composable(Screen.TunerExternalCapabilities.route) {
                    chromahub.rhythm.app.shared.presentation.screens.settings.ExternalCapabilitiesSettingsScreen(
                        onBackClick = navigateBackOrToSettings,
                        onNavigateTo = { route ->
                            when (route) {
                                SettingsRoutes.DECODER_EXTENSIONS, SettingsRoutes.FALLBACK_ENGINES -> navController.navigate(Screen.TunerDecoderExtensions.route)
                                else -> navController.navigate(route)
                            }
                        }
                    )
                }

                composable(Screen.TunerDecoderExtensions.route) {
                    chromahub.rhythm.app.shared.presentation.screens.settings.DecoderExtensionsSettingsScreen(
                        onBackClick = navigateBackOrToSettings
                    )
                }

                composable(Screen.TunerUpdates.route) {
                    UpdatesSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerMediaScan.route) {
                    MediaScanSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerPlaylists.route) {
                    PlaylistsSettingsScreen(
                        onBackClick = navigateBackOrToSettings,
                        onNavigateTo = { route ->
                            if (route == SettingsRoutes.DEFAULT_PLAYLISTS) {
                                navController.navigate(Screen.TunerDefaultPlaylists.route)
                            }
                        }
                    )
                }

                composable(Screen.TunerDefaultPlaylists.route) {
                    DefaultPlaylistsSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerApiManagement.route) {
                    ApiManagementSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerCacheManagement.route) {
                    CacheManagementSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerBackupRestore.route) {
                    BackupRestoreSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerThemeCustomization.route) {
                    ThemeCustomizationSettingsScreen(
                        onBackClick = navigateBackOrToSettings,
                        onNavigateToRhythmThemes = { navController.navigate(Screen.TunerRhythmThemes.route) }
                    )
                }

                composable(
                    route = Screen.Equalizer.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    SlideUpCornerWrapper {
                        EqualizerScreen(navController = navController, viewModel = viewModel)
                    }
                }

                composable(
                    route = Screen.TunerViper.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    SlideUpCornerWrapper {
                        ViperSettingsScreen(onBackClick = navigateBackOrToSettings)
                    }
                }

                composable(Screen.TunerSleepTimer.route) {
                    // Show sleep timer bottom sheet directly instead of placeholder screen
                    var showBottomSheet by remember { mutableStateOf(true) }
                    
                    if (showBottomSheet) {
                        SleepTimerBottomSheetNew(
                            onDismiss = {
                                showBottomSheet = false
                                navigateBackOrToSettings()
                            },
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            musicViewModel = viewModel
                        )
                    } else {
                        // Navigate back if bottom sheet is dismissed without opening
                        LaunchedEffect(Unit) {
                            navigateBackOrToSettings()
                        }
                    }
                }

                composable(Screen.TunerCrashLogHistory.route) {
                    CrashLogHistorySettingsScreen(
                        onBackClick = navigateBackOrToSettings,
                        appSettings = appSettings
                    )
                }

                composable(Screen.TunerQueue.route) {
                    QueueSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerPlayback.route) {
                    PlaybackSettingsScreen(
                        onBackClick = navigateBackOrToSettings,
                        onNavigateTo = { route ->
                            when (route) {
                                SettingsRoutes.REPLAY_GAIN -> navController.navigate(Screen.TunerReplayGain.route)
                                SettingsRoutes.CROSSFADE -> navController.navigate(Screen.TunerCrossfade.route)
                                SettingsRoutes.EXTERNAL_CAPABILITIES, SettingsRoutes.AUDIO_CAPABILITIES, SettingsRoutes.AUDIO_ENGINE -> navController.navigate(Screen.TunerExternalCapabilities.route)
                                SettingsRoutes.DECODER_EXTENSIONS, SettingsRoutes.FALLBACK_ENGINES -> navController.navigate(Screen.TunerDecoderExtensions.route)
                                SettingsRoutes.NATIVE_CAPABILITIES, SettingsRoutes.DEVICE_CAPABILITIES -> navController.navigate(Screen.TunerNativeCapabilities.route)
                            }
                        }
                    )
                }

                composable(Screen.TunerReplayGain.route) {
                    ReplayGainSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerCrossfade.route) {
                    CrossfadeSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerRhythmHaptics.route) {
                    RhythmHapticsSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerRhythmThemes.route) {
                    chromahub.rhythm.app.shared.presentation.screens.settings.RhythmThemesSettingsScreen(
                        onBackClick = navigateBackOrToSettings
                    )
                }

                composable(Screen.TunerHomeScreen.route) {
                    HomeScreenCustomizationSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerExpressiveShapes.route) {
                    ExpressiveShapesSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerPlayerCustomization.route) {
                    PlayerCustomizationSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerMiniPlayerCustomization.route) {
                    MiniPlayerCustomizationSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerExternalPlayerCustomization.route) {
                    ExternalPlayerCustomizationSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerBatterySaver.route) {
                    PerformanceSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerLibrarySettings.route) {
                    LibrarySettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerRhythmGuard.route) {
                    ProvideRhythmMorphScope(this@composable) {
                        RhythmGuardSettingsScreen(onBackClick = navigateBackOrToSettings)
                    }
                }

                composable(Screen.TunerLyrics.route) {
                    LyricsSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerGestures.route) {
                    GesturesSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerWidget.route) {
                    WidgetSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerArtistSeparators.route) {
                    ArtistSeparatorsSettingsScreen(onBackClick = navigateBackOrToSettings)
                }

                composable(Screen.TunerGoSettings.route) {
                    chromahub.rhythm.app.features.streaming.presentation.screens.GoSettingsScreen(
                        onBackClick = navigateBackOrToSettings,
                        onConfigureCurrentProvider = { serviceId ->
                            appSettings.setInitialStreamingRoute("streaming_service_setup/$serviceId")
                            appSettings.setAppMode("STREAMING")
                            if (!navController.popBackStack()) {
                                navController.navigate("main") { launchSingleTop = true }
                            }
                        },
                        viewModel = streamingMusicViewModel
                    )
                }

                composable(
                    route = Screen.RhythmStats.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    ProvideRhythmMorphScope(this@composable) {
                        SlideUpCornerWrapper {
                            RhythmStatsScreen(navController = navController, viewModel = viewModel)
                        }
                    }
                }

                composable(
                    route = Screen.ReRhythm.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    SlideUpCornerWrapper {
                        ReRhythmRoute(
                            onClose = { navController.popBackStack() },
                            viewModel = viewModel
                        )
                    }
                }

                composable(
                    route = Screen.Equalizer.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    SlideUpCornerWrapper {
                        EqualizerScreen(navController = navController, viewModel = viewModel)
                    }
                }

                composable(
                    route = Screen.TunerViper.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    SlideUpCornerWrapper {
                        ViperSettingsScreen(onBackClick = navigateBackOrToSettings)
                    }
                }

                composable(
                    route = StreamingRoutes.AlbumDetail,
                    arguments = listOf(
                        navArgument("albumId") { type = NavType.StringType },
                        navArgument("albumName") { type = NavType.StringType }
                    ),
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                            slideInVertically(
                                initialOffsetY = { it / 4 },
                                animationSpec = tween(350, easing = EaseInOutQuart)
                            )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                            slideOutVertically(
                                targetOffsetY = { it / 4 },
                                animationSpec = tween(350, easing = EaseInOutQuart)
                            )
                    }
                ) { backStackEntry ->
                    val albumId = backStackEntry.arguments?.getString("albumId").orEmpty()
                    val albumName = backStackEntry.arguments?.getString("albumName").orEmpty()

                    var isAlbumLoading by remember(albumId) { mutableStateOf(true) }
                    var albumSongs by remember(albumId) { mutableStateOf<List<StreamingSong>>(emptyList()) }
                    var streamingAlbum by remember(albumId) { mutableStateOf<StreamingAlbum?>(null) }

                    val searchResults by streamingMusicViewModel.searchResults.collectAsState()
                    val currentService by streamingMusicViewModel.currentService.collectAsState()

                    val matchedAlbum = remember(albumId, searchResults, currentService, streamingDownloadedAlbums, streamingSavedAlbums, streamingNewReleases) {
                        (streamingDownloadedAlbums + streamingSavedAlbums + streamingNewReleases + searchResults.albums)
                            .distinctBy { it.id }
                            .firstOrNull { it.id == albumId }
                            ?: StreamingAlbum(
                                id = albumId,
                                title = albumName,
                                artist = "",
                                artworkUri = null,
                                songCount = 0,
                                year = 0,
                                sourceType = currentService
                            )
                    }

                    LaunchedEffect(albumId) {
                        if (albumId.isBlank()) {
                            isAlbumLoading = false
                            return@LaunchedEffect
                        }

                        // Immediate offline/memory resolution: if matchedAlbum already has tracks or downloaded songs match
                        if (matchedAlbum.tracks.isNotEmpty()) {
                            streamingAlbum = matchedAlbum
                            albumSongs = matchedAlbum.tracks
                            isAlbumLoading = false
                        } else {
                            val localSongs = streamingMusicViewModel.getAlbumSongs(matchedAlbum)
                            if (localSongs.isNotEmpty()) {
                                streamingAlbum = matchedAlbum
                                albumSongs = localSongs
                                isAlbumLoading = false
                            } else {
                                isAlbumLoading = true
                            }
                        }

                        try {
                            val albumDetail = streamingMusicViewModel.repository.getAlbumById(albumId)
                            if (albumDetail != null && albumDetail is StreamingAlbum) {
                                streamingAlbum = albumDetail
                            }

                            val targetAlbum = (albumDetail as? StreamingAlbum) ?: streamingAlbum ?: matchedAlbum
                            var songs = streamingMusicViewModel.getAlbumSongs(targetAlbum)

                            if (songs.isEmpty() && albumName.isNotBlank()) {
                                val queueSongs = streamingMusicViewModel.queue.value
                                val queueMatches = queueSongs.filter {
                                    it.album.equals(albumName, ignoreCase = true)
                                }
                                if (queueMatches.isNotEmpty()) {
                                    songs = queueMatches
                                    if (streamingAlbum == null) {
                                        val first = queueMatches.first()
                                        streamingAlbum = StreamingAlbum(
                                            id = albumId,
                                            title = albumName,
                                            artist = first.albumArtist ?: first.artist,
                                            artworkUri = first.artworkUri,
                                            songCount = queueMatches.size,
                                            year = first.year,
                                            sourceType = currentService
                                        )
                                    }
                                }
                            }

                            if (songs.isNotEmpty()) {
                                albumSongs = songs
                            }
                        } catch (e: Exception) {
                            Log.w("AlbumDetail", "Failed to load/refresh album $albumId", e)
                        } finally {
                            isAlbumLoading = false
                        }
                    }

                    val localAlbumSongs = remember(albumSongs) {
                        albumSongs.map { it.toDisplaySong() }
                    }

                    val localAlbum = remember(matchedAlbum, streamingAlbum, localAlbumSongs) {
                        val active = streamingAlbum ?: matchedAlbum
                        val albumWithArt = if (active.artworkUri.isNullOrBlank()) {
                            val songArt = localAlbumSongs.firstOrNull { it.artworkUri != null }?.artworkUri?.toString()
                            if (!songArt.isNullOrBlank()) active.copy(artworkUri = songArt) else active
                        } else {
                            active
                        }
                        albumWithArt.toLibraryAlbum(localAlbumSongs)
                    }

                    val albumSongsById = remember(albumSongs) { albumSongs.associateBy { it.id } }
                    var showSongInfoSheet by remember { mutableStateOf(false) }
                    var selectedSongForInfo by remember { mutableStateOf<chromahub.rhythm.app.shared.data.model.Song?>(null) }

                    ProvideRhythmMorphScope(this@composable) {
                    AlbumDetailScreen(
                        albumId = albumId,
                        albumName = localAlbum.title,
                        onDownloadAll = {
                            if (albumSongs.isNotEmpty()) {
                                streamingMusicViewModel.downloadSongs(albumSongs, targetId = albumId, label = localAlbum.title)
                            }
                        },
                        onCancelDownloadAll = { streamingMusicViewModel.cancelBulkDownload() },
                        downloadedSongCount = albumSongs.count { it.id in streamingDownloadedSongIds },
                        activeDownloadProgress = streamingBulkDownload
                            ?.takeIf { it.targetId == albumId }
                            ?.let { it.finished to it.total },
                        onBack = {
                            val popped = navController.popBackStack()
                            if (!popped) {
                                // Entry already popped
                            }
                        },
                        onSongClick = { localSong ->
                            val queue = if (respectAlbumOnPlay && albumSongs.isNotEmpty()) albumSongs else {
                                albumSongsById[localSong.id]?.let { listOf(it) }.orEmpty()
                            }
                            if (queue.isNotEmpty()) {
                                val index = queue.indexOfFirst { it.id == localSong.id }.coerceAtLeast(0)
                                val keepShuffle = appSettings.keepShuffleOnSelection.value && isShuffleEnabled
                                streamingMusicViewModel.playQueue(
                                    queue = queue,
                                    startIndex = index,
                                    shuffle = keepShuffle,
                                    pinStartIndex = keepShuffle
                                )
                            }
                        },
                        onPlayAll = { songs ->
                            if (albumSongs.isNotEmpty()) {
                                streamingMusicViewModel.playQueue(
                                    queue = albumSongs,
                                    startIndex = 0,
                                    shuffle = false
                                )
                            }
                        },
                        onShufflePlay = {
                            if (albumSongs.isNotEmpty()) {
                                streamingMusicViewModel.playQueue(
                                    queue = albumSongs,
                                    startIndex = 0,
                                    shuffle = true
                                )
                            }
                        },
                        onAddToQueue = { localSong ->
                            albumSongsById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.addSongToQueue(streamingSong, viewModel)
                            }
                        },
                        onAddSongToPlaylist = { localSong ->
                            albumSongsById[localSong.id]?.let { onStreamingAddSongToPlaylist(it) }
                        },
                        onGoToArtist = { song ->
                            val separatorEnabled = appSettings.artistSeparatorEnabled.value
                            val delimiters = appSettings.artistSeparatorDelimiters.value.ifBlank { AppSettings.DEFAULT_ARTIST_SEPARATOR_DELIMITERS }
                            val candidates = ArtistSeparator.splitArtistNames(
                                song.artist,
                                delimiters = delimiters,
                                enabled = separatorEnabled
                            )
                            val artistName = candidates.firstOrNull()?.trim().orEmpty().ifBlank { song.artist.trim() }
                            if (artistName.isNotBlank()) {
                                val streamingSong = albumSongsById[song.id]
                                val artistId = streamingSong?.artist?.trim() ?: artistName
                                navController.navigate(StreamingRoutes.artist(artistId, artistName)) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onPlayerClick = {
                            openPlayer()
                        },
                        onPlayNext = { localSong ->
                            albumSongsById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.playNext(streamingSong, viewModel)
                            }
                        },
                        onToggleFavorite = { localSong ->
                            albumSongsById[localSong.id]?.let { streamingSong ->
                                val isLiked = streamingLikedSongIds.contains(streamingSong.id)
                                if (isLiked) streamingMusicViewModel.unlikeSong(streamingSong)
                                else streamingMusicViewModel.likeSong(streamingSong)
                            }
                        },
                        isStreamingMode = true,
                        favoriteSongs = streamingLikedSongIds,
                        onShowSongInfo = { song ->
                            selectedSongForInfo = song
                            showSongInfoSheet = true
                        },
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        albumOverride = localAlbum,
                        songsOverride = localAlbumSongs,
                        isContentLoadingOverride = isAlbumLoading,
                        viewModel = viewModel
                    )
                    }

                    if (showSongInfoSheet && selectedSongForInfo != null) {
                        val currentSelectedSong = selectedSongForInfo!!
                        SongInfoBottomSheet(
                            song = currentSelectedSong,
                            onDismiss = {
                                showSongInfoSheet = false
                                selectedSongForInfo = null
                            },
                            appSettings = appSettings,
                            isStreamingMode = true,
                            isDownloaded = streamingDownloadedSongIds.contains(currentSelectedSong.id),
                            isDownloading = streamingDownloadingSongIds.contains(currentSelectedSong.id),
                            onToggleDownload = {
                                if (streamingDownloadedSongIds.contains(currentSelectedSong.id)) {
                                    streamingMusicViewModel.removeDownload(currentSelectedSong.id)
                                } else {
                                    val orig = streamingSongById[currentSelectedSong.id]
                                    if (orig != null) {
                                        streamingMusicViewModel.downloadSong(orig)
                                    } else {
                                        streamingMusicViewModel.downloadSongById(currentSelectedSong.id)
                                    }
                                }
                            }
                        )
                    }
                }

                composable(
                    route = StreamingRoutes.ArtistDetail,
                    arguments = listOf(
                        navArgument("artistId") { type = NavType.StringType },
                        navArgument("artistName") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = ""
                        }
                    ),
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                            slideInVertically(
                                initialOffsetY = { it / 4 },
                                animationSpec = tween(350, easing = EaseInOutQuart)
                            )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                            slideOutVertically(
                                targetOffsetY = { it / 4 },
                                animationSpec = tween(350, easing = EaseInOutQuart)
                            )
                    }
                ) { backStackEntry ->
                    val artistId = backStackEntry.arguments?.getString("artistId").orEmpty()
                    val routeArtistName = backStackEntry.arguments?.getString("artistName").orEmpty()

                    val followedArtists by streamingMusicViewModel.followedArtists.collectAsState()
                    val searchResults by streamingMusicViewModel.searchResults.collectAsState()
                    val currentService by streamingMusicViewModel.currentService.collectAsState()

                    val resolvedArtistName = remember(artistId, routeArtistName) {
                        routeArtistName.ifBlank { artistId }
                    }

                    val selectedArtist = remember(
                        artistId,
                        resolvedArtistName,
                        followedArtists,
                        searchResults,
                        currentService,
                        streamingDownloadedArtists
                    ) {
                        (streamingDownloadedArtists + followedArtists + searchResults.artists)
                            .distinctBy { it.id }
                            .firstOrNull { it.id == artistId || it.name.equals(resolvedArtistName, ignoreCase = true) }
                            ?: StreamingArtist(
                                id = artistId,
                                name = resolvedArtistName.ifBlank {
                                    context.getString(R.string.artists_title)
                                },
                                artworkUri = null,
                                songCount = 0,
                                albumCount = 0,
                                sourceType = currentService
                            )
                    }

                    var artistSongs by remember(artistId) {
                        mutableStateOf(selectedArtist.getTopTracks())
                    }
                    var artistAlbums by remember(artistId) { mutableStateOf<List<StreamingAlbum>>(emptyList()) }
                    var isArtistLoading by remember(artistId) { mutableStateOf(true) }
                    var fetchedArtist by remember(artistId) { mutableStateOf<StreamingArtist?>(null) }

                    LaunchedEffect(artistId, selectedArtist.name) {
                        if (artistId.isBlank()) {
                            artistSongs = emptyList()
                            isArtistLoading = false
                            return@LaunchedEffect
                        }

                        // Immediate resolution from downloads / memory
                        val separatorEnabled = appSettings.artistSeparatorEnabled.value
                        val separatorDelimiters = appSettings.artistSeparatorDelimiters.value.ifBlank { AppSettings.DEFAULT_ARTIST_SEPARATOR_DELIMITERS }

                        val downloadedTracks = streamingMusicViewModel.downloadedSongs.value.filter { song ->
                            song.artist.equals(selectedArtist.name, ignoreCase = true) ||
                            song.albumArtist?.equals(selectedArtist.name, ignoreCase = true) == true ||
                            ArtistSeparator.splitArtistNames(song.artist, delimiters = separatorDelimiters, enabled = separatorEnabled).any { it.equals(selectedArtist.name, ignoreCase = true) } ||
                            (song.albumArtist != null && ArtistSeparator.splitArtistNames(song.albumArtist, delimiters = separatorDelimiters, enabled = separatorEnabled).any { it.equals(selectedArtist.name, ignoreCase = true) })
                        }
                        val downloadedAlbumsForArtist = streamingMusicViewModel.downloadedAlbums.value.filter { album ->
                            album.artist.equals(selectedArtist.name, ignoreCase = true) ||
                            ArtistSeparator.splitArtistNames(album.artist, delimiters = separatorDelimiters, enabled = separatorEnabled).any { it.equals(selectedArtist.name, ignoreCase = true) }
                        }

                        if (downloadedTracks.isNotEmpty() || downloadedAlbumsForArtist.isNotEmpty() || selectedArtist.getTopTracks().isNotEmpty()) {
                            artistSongs = downloadedTracks.ifEmpty { selectedArtist.getTopTracks() }
                            artistAlbums = downloadedAlbumsForArtist
                            isArtistLoading = false
                        } else {
                            isArtistLoading = true
                        }

                        try {
                            if (selectedArtist.artworkUri == null) {
                                fetchedArtist = streamingMusicViewModel.getArtistInfo(
                                    artistId = artistId,
                                    artistNameHint = selectedArtist.name
                                )
                            }
                            val songs = streamingMusicViewModel.getArtistTopSongs(
                                artistId = artistId,
                                artistNameHint = selectedArtist.name,
                                limit = 80
                            )
                            if (songs.isNotEmpty()) {
                                artistSongs = songs
                            }
                            val albums = streamingMusicViewModel.getArtistAlbums(
                                artistId = artistId,
                                artistNameHint = selectedArtist.name
                            )
                            if (albums.isNotEmpty()) {
                                artistAlbums = albums
                            }
                        } catch (e: Exception) {
                            Log.w("ArtistDetail", "Failed to fetch remote artist details", e)
                        } finally {
                            isArtistLoading = false
                        }
                    }

                    val localArtistSongs = remember(artistSongs) {
                        artistSongs.map { it.toDisplaySong() }
                    }
                    val localArtistAlbums = remember(artistAlbums) {
                        artistAlbums.map { it.toLibraryAlbum(emptyList()) }
                    }
                    val effectiveArtist = remember(selectedArtist, fetchedArtist, localArtistSongs, localArtistAlbums) {
                        val base = when {
                            selectedArtist.artworkUri != null -> selectedArtist
                            fetchedArtist?.artworkUri != null -> fetchedArtist!!
                            else -> selectedArtist
                        }
                        if (base.artworkUri.isNullOrBlank()) {
                            val fallbackArt = localArtistSongs.firstOrNull { it.artworkUri != null }?.artworkUri?.toString()
                                ?: localArtistAlbums.firstOrNull { it.artworkUri != null }?.artworkUri?.toString()
                            if (!fallbackArt.isNullOrBlank()) base.copy(artworkUri = fallbackArt) else base
                        } else {
                            base
                        }
                    }
                    val localArtist = remember(
                        effectiveArtist,
                        resolvedArtistName,
                        localArtistSongs,
                        localArtistAlbums
                    ) {
                        effectiveArtist.toDisplayArtist(
                            fallbackName = resolvedArtistName,
                            songs = localArtistSongs,
                            albums = localArtistAlbums
                        )
                    }
                    val artistSongsById = remember(artistSongs) { artistSongs.associateBy { it.id } }
                    var showSongInfoSheet by remember { mutableStateOf(false) }
                    var selectedSongForInfo by remember { mutableStateOf<chromahub.rhythm.app.shared.data.model.Song?>(null) }

                    ProvideRhythmMorphScope(this@composable) {
                    ArtistDetailScreen(
                        viewModel = viewModel,
                        artistName = localArtist.name,
                        onBack = {
                            val popped = navController.popBackStack()
                            if (!popped) {
                                // Entry already popped
                            }
                        },
                        onSongClick = { localSong ->
                            val queue = if (respectAlbumOnPlay && artistSongs.isNotEmpty()) artistSongs else {
                                artistSongsById[localSong.id]?.let { listOf(it) }.orEmpty()
                            }
                            if (queue.isNotEmpty()) {
                                val index = queue.indexOfFirst { it.id == localSong.id }.coerceAtLeast(0)
                                val keepShuffle = appSettings.keepShuffleOnSelection.value && isShuffleEnabled
                                streamingMusicViewModel.playQueue(
                                    queue = queue,
                                    startIndex = index,
                                    shuffle = keepShuffle,
                                    pinStartIndex = keepShuffle
                                )
                            }
                        },
                        onAlbumClick = { album ->
                            navController.navigate(StreamingRoutes.album(album.id, album.title)) {
                                launchSingleTop = true
                            }
                        },
                        onPlayAll = { songs ->
                            if (artistSongs.isNotEmpty()) {
                                streamingMusicViewModel.playQueue(
                                    queue = artistSongs,
                                    startIndex = 0,
                                    shuffle = false
                                )
                            } else {
                                val fallbackQueue = songs.mapNotNull { artistSongsById[it.id] }
                                if (fallbackQueue.isNotEmpty()) {
                                    streamingMusicViewModel.playQueue(
                                        queue = fallbackQueue,
                                        startIndex = 0,
                                        shuffle = false
                                    )
                                }
                            }
                        },
                        onShufflePlay = {
                            if (artistSongs.isNotEmpty()) {
                                streamingMusicViewModel.playQueue(
                                    queue = artistSongs,
                                    startIndex = 0,
                                    shuffle = true
                                )
                            }
                        },
                        onAddToQueue = { localSong ->
                            artistSongsById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.addSongToQueue(streamingSong, viewModel)
                            }
                        },
                        onAddSongToPlaylist = { localSong ->
                            artistSongsById[localSong.id]?.let { onStreamingAddSongToPlaylist(it) }
                        },
                        onPlayerClick = {
                            openPlayer()
                        },
                        onPlayNext = { localSong ->
                            artistSongsById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.playNext(streamingSong, viewModel)
                            }
                        },
                        onToggleFavorite = { localSong ->
                            artistSongsById[localSong.id]?.let { streamingSong ->
                                val isLiked = streamingLikedSongIds.contains(streamingSong.id)
                                if (isLiked) streamingMusicViewModel.unlikeSong(streamingSong)
                                else streamingMusicViewModel.likeSong(streamingSong)
                            }
                        },
                        favoriteSongs = streamingLikedSongIds,
                        onShowSongInfo = { song ->
                            selectedSongForInfo = song
                            showSongInfoSheet = true
                        },
                        showPlayNextAction = false,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        artistOverride = localArtist,
                        songsOverride = localArtistSongs,
                        albumsOverride = localArtistAlbums,
                        isContentLoadingOverride = isArtistLoading
                    )
                    }

                    if (showSongInfoSheet && selectedSongForInfo != null) {
                        val currentSelectedSong = selectedSongForInfo!!
                        SongInfoBottomSheet(
                            song = currentSelectedSong,
                            onDismiss = {
                                showSongInfoSheet = false
                                selectedSongForInfo = null
                            },
                            appSettings = appSettings,
                            isStreamingMode = true,
                            isDownloaded = streamingDownloadedSongIds.contains(currentSelectedSong.id),
                            isDownloading = streamingDownloadingSongIds.contains(currentSelectedSong.id),
                            onToggleDownload = {
                                if (streamingDownloadedSongIds.contains(currentSelectedSong.id)) {
                                    streamingMusicViewModel.removeDownload(currentSelectedSong.id)
                                } else {
                                    val orig = streamingSongById[currentSelectedSong.id]
                                    if (orig != null) {
                                        streamingMusicViewModel.downloadSong(orig)
                                    } else {
                                        streamingMusicViewModel.downloadSongById(currentSelectedSong.id)
                                    }
                                }
                            }
                        )
                    }
                }

                composable(
                    route = StreamingRoutes.PlaylistDetail,
                    arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
                    enterTransition = {
                        fadeIn(animationSpec = tween(350)) +
                            scaleIn(
                                initialScale = 0.85f,
                                animationSpec = tween(400, easing = EaseOutQuint)
                            )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(350)) +
                            scaleOut(
                                targetScale = 0.85f,
                                animationSpec = tween(300, easing = EaseInOutQuart)
                            )
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(350)) +
                            scaleIn(
                                initialScale = 0.85f,
                                animationSpec = tween(400, easing = EaseOutQuint)
                            )
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(350)) +
                            scaleOut(
                                targetScale = 0.85f,
                                animationSpec = tween(300, easing = EaseInOutQuart)
                            )
                    }
                ) { backStackEntry ->
                    val playlistId = backStackEntry.arguments?.getString("playlistId").orEmpty()

                    val savedPlaylists by streamingMusicViewModel.savedPlaylists.collectAsState()
                    val featuredPlaylists by streamingMusicViewModel.featuredPlaylists.collectAsState()
                    val searchResults by streamingMusicViewModel.searchResults.collectAsState()

                    LaunchedEffect(playlistId) {
                        if (playlistId.isNotBlank()) {
                            streamingMusicViewModel.loadPlaylist(playlistId)
                        }
                    }

                    val selectedPlaylist = remember(
                        playlistId,
                        savedPlaylists,
                        featuredPlaylists,
                        searchResults
                    ) {
                        (savedPlaylists + featuredPlaylists + searchResults.playlists)
                            .distinctBy { it.id }
                            .firstOrNull { it.id == playlistId }
                    }

                    val playlistTracks = remember(selectedPlaylist) {
                        selectedPlaylist?.getTracks().orEmpty()
                    }
                    val playlistTracksById = remember(playlistTracks) {
                        playlistTracks.associateBy { it.id }
                    }
                    val playlistDownloadedCount = remember(playlistTracks, streamingDownloadedSongIds) {
                        playlistTracks.count { it.id in streamingDownloadedSongIds }
                    }
                    val localPlaylistSongs = remember(playlistTracks) {
                        playlistTracks.map { it.toDisplaySong() }
                    }
                    val localPlaylist = remember(selectedPlaylist, localPlaylistSongs, playlistId) {
                        selectedPlaylist?.toDisplayPlaylist(localPlaylistSongs)
                            ?: Playlist(
                                id = playlistId,
                                name = context.getString(R.string.library_tab_playlists),
                                songs = localPlaylistSongs
                            )
                    }
                    val scope = rememberCoroutineScope()

                    ProvideRhythmMorphScope(this@composable) {
                    PlaylistDetailScreen(
                        musicViewModel = viewModel,
                        playlist = localPlaylist,
                        isStreamingPlaylist = true,
                        availableSongsPool = streamingMappedSongs,
                        onAddSongs = { localSongsToAdd ->
                            val streamingSongsToAdd = localSongsToAdd.mapNotNull { streamingSongById[it.id] }
                            if (streamingSongsToAdd.isNotEmpty()) {
                                streamingMusicViewModel.addSongsToPlaylist(playlistId, streamingSongsToAdd)
                            }
                        },
                        onDownloadAll = {
                            selectedPlaylist?.let { streamingMusicViewModel.downloadPlaylist(it) }
                        },
                        onCancelDownloadAll = { streamingMusicViewModel.cancelBulkDownload() },
                        downloadedSongCount = playlistDownloadedCount,
                        activeDownloadProgress = streamingBulkDownload
                            ?.takeIf { it.targetId == playlistId }
                            ?.let { it.finished to it.total },
                        downloadedSongIds = streamingDownloadedSongIds,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        onPlayPause = { viewModel.togglePlayPause() },
                        onPlayerClick = {
                            openPlayer()
                        },
                        onPlayAll = {
                            if (playlistTracks.isNotEmpty()) {
                                streamingMusicViewModel.playQueue(
                                    queue = playlistTracks,
                                    startIndex = 0,
                                    shuffle = false
                                )
                            }
                        },
                        onShufflePlay = {
                            if (playlistTracks.isNotEmpty()) {
                                streamingMusicViewModel.playQueue(
                                    queue = playlistTracks,
                                    startIndex = 0,
                                    shuffle = true
                                )
                            }
                        },
                        onSongClick = { localSong ->
                            val keepShuffle = appSettings.keepShuffleOnSelection.value && isShuffleEnabled
                            if (respectAlbumOnPlay) {
                                val index = playlistTracks.indexOfFirst { it.id == localSong.id }
                                if (index >= 0) {
                                    streamingMusicViewModel.playQueue(
                                        queue = playlistTracks,
                                        startIndex = index,
                                        shuffle = keepShuffle,
                                        pinStartIndex = keepShuffle
                                    )
                                }
                            } else {
                                playlistTracks.firstOrNull { it.id == localSong.id }?.let { single ->
                                    streamingMusicViewModel.playQueue(
                                        queue = listOf(single),
                                        startIndex = 0,
                                        shuffle = keepShuffle,
                                        pinStartIndex = keepShuffle
                                    )
                                }
                            }
                        },
                        onPlaySongFromPlaylist = { localSong, localQueue ->
                            val queue = localQueue
                                .mapNotNull { playlistTracksById[it.id] }
                                .ifEmpty { playlistTracks }
                            if (queue.isNotEmpty()) {
                                val index = queue.indexOfFirst { it.id == localSong.id }.coerceAtLeast(0)
                                val keepShuffle = appSettings.keepShuffleOnSelection.value && isShuffleEnabled
                                streamingMusicViewModel.playQueue(
                                    queue = queue,
                                    startIndex = index,
                                    shuffle = keepShuffle,
                                    pinStartIndex = keepShuffle
                                )
                            }
                        },
                        onBack = {
                            val popped = navController.popBackStack()
                            if (!popped) {
                                // Entry already popped
                            }
                        },
                        onRemoveSong = { localSong, _ ->
                            playlistTracksById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.removeSongFromPlaylist(playlistId, streamingSong.id)
                            }
                        },
                        onRemoveSongs = { songsToRemove ->
                            val songIds = songsToRemove.mapNotNull { playlistTracksById[it.id]?.id }
                            if (songIds.isNotEmpty()) {
                                streamingMusicViewModel.removeSongsFromPlaylist(playlistId, songIds)
                            }
                        },
                        onToggleDownload = { song ->
                            playlistTracksById[song.id]?.let { streamingSong ->
                                if (song.id in streamingDownloadedSongIds) {
                                    streamingMusicViewModel.removeDownload(streamingSong.id)
                                } else {
                                    streamingMusicViewModel.downloadSong(streamingSong)
                                }
                            }
                        },
                        onRenamePlaylist = { newName ->
                            selectedPlaylist?.let { playlist ->
                                streamingMusicViewModel.renamePlaylist(playlist, newName)
                            }
                        },
                        onDeletePlaylist = {
                            selectedPlaylist?.let { playlist ->
                                streamingMusicViewModel.deletePlaylist(playlist) { success ->
                                    if (success) {
                                        val popped = navController.popBackStack()
                                        if (!popped) {
                                            // Entry already popped
                                        }
                                    }
                                }
                            }
                        },
                        onSkipNext = { streamingMusicViewModel.skipToNext() },
                        onSearchClick = { navigateToTopLevel(Screen.Search.route) },
                        onPlayNext = { localSong ->
                            playlistTracksById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.playNext(streamingSong, viewModel)
                            }
                        },
                        onAddToQueue = { localSong ->
                            playlistTracksById[localSong.id]?.let { streamingSong ->
                                streamingMusicViewModel.addSongToQueue(streamingSong, viewModel)
                            }
                        },
                        onToggleFavorite = { localSong ->
                            playlistTracksById[localSong.id]?.let { streamingSong ->
                                val isLiked = streamingLikedSongs.any { it.id == streamingSong.id }
                                if (isLiked) streamingMusicViewModel.unlikeSong(streamingSong)
                                else streamingMusicViewModel.likeSong(streamingSong)
                            }
                        },
                        onAddToPlaylist = { localSong ->
                            playlistTracksById[localSong.id]?.let { onStreamingAddSongToPlaylist(it) }
                        },
                        onGoToAlbum = { song ->
                            val baseAlbumId = song.albumId.takeIf { it.isNotBlank() }
                            val albumArtist = song.albumArtist?.takeIf { it.isNotBlank() } ?: song.artist
                            val matchingAlbum = streamingAlbumCatalog.firstOrNull { album ->
                                val albumMatchesByTrack = album.tracks.any { it.id == song.id }
                                val albumMatchesById = baseAlbumId?.let { album.id == it } == true
                                val albumMatchesByMetadata = album.title.equals(song.album, ignoreCase = true) &&
                                    album.artist.equals(albumArtist, ignoreCase = true)
                                albumMatchesByTrack || albumMatchesById || albumMatchesByMetadata
                            } ?: streamingAlbumCatalog.firstOrNull { album ->
                                album.title.equals(song.album, ignoreCase = true)
                            }

                            val resolvedAlbumId = matchingAlbum?.id ?: baseAlbumId ?: "streaming-playlist:${song.id}:${song.album.lowercase()}"
                            val resolvedAlbumTitle = matchingAlbum?.title ?: song.album

                            navController.navigate(
                                StreamingRoutes.album(resolvedAlbumId, resolvedAlbumTitle)
                            ) {
                                launchSingleTop = true
                            }
                        },
                        onGoToArtist = { song ->
                            val separatorEnabled = appSettings.artistSeparatorEnabled.value
                            val delimiters = appSettings.artistSeparatorDelimiters.value.ifBlank { AppSettings.DEFAULT_ARTIST_SEPARATOR_DELIMITERS }
                            val candidates = ArtistSeparator.splitArtistNames(
                                song.artist,
                                delimiters = delimiters,
                                enabled = separatorEnabled
                            )
                            val artistName = candidates.firstOrNull()?.trim().orEmpty().ifBlank { song.artist.trim() }
                            if (artistName.isNotBlank()) {
                                val streamingSong = playlistTracksById[song.id]
                                val artistId = streamingSong?.artist?.trim()?.let { name ->
                                    name
                                } ?: artistName
                                navController.navigate(
                                    StreamingRoutes.artist(artistId, artistName)
                                ) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onShare = { song ->
                            val req = SongShareRequest(song = song)
                            if (songShareHandler != null) {
                                songShareHandler(req)
                            } else {
                                shareSongAudioFile(context, song)
                            }
                        }
                    )
                    }
                }

                composable(
                    route = StreamingRoutes.ServiceSetup,
                    arguments = listOf(navArgument("serviceId") { type = NavType.StringType }),
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                            slideInVertically(
                                initialOffsetY = { it / 4 },
                                animationSpec = tween(350, easing = EaseInOutQuart)
                            )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300))
                    }
                ) { backStackEntry ->
                    val serviceId = backStackEntry.arguments?.getString("serviceId").orEmpty()
                    StreamingServiceSetupScreen(
                        serviceId = serviceId,
                        viewModel = streamingMusicViewModel,
                        onBackClick = {
                            val popped = navController.popBackStack()
                            if (!popped) {
                                // Entry already popped
                            }
                        }
                    )
                }

                composable(
                    route = StreamingRoutes.GoSettings,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                            slideInVertically(
                                initialOffsetY = { it / 4 },
                                animationSpec = tween(350, easing = EaseInOutQuart)
                            )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300))
                    }
                ) {
                    GoSettingsScreen(
                        onBackClick = {
                            val popped = navController.popBackStack()
                            if (!popped) {
                                // Entry already popped
                            }
                        },
                        onConfigureCurrentProvider = { serviceId ->
                            navController.navigate(StreamingRoutes.serviceSetup(serviceId)) {
                                launchSingleTop = true
                            }
                        },
                        viewModel = streamingMusicViewModel
                    )
                }

                composable(
                    route = Screen.Library.route,
                    arguments = listOf(
                        navArgument("tab") {
                            type = NavType.StringType
                            defaultValue = "songs"
                        }
                    ),
                    enterTransition = {
                        when (initialState.destination.route) {
                            Screen.Home.route -> {
                                // Horizontal slide animation when coming from Home
                                fadeIn(animationSpec = tween(300)) +
                                        slideInHorizontally(
                                            initialOffsetX = { it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Default animation for other sources
                                fadeIn(animationSpec = tween(300))
                            }
                        }
                    },
                    exitTransition = {
                        when (targetState.destination.route) {
                            Screen.Player.route -> {
                                ExitTransition.None
                            }
                            Screen.Home.route -> {
                                // Horizontal slide animation when going to Home
                                fadeOut(animationSpec = tween(300)) +
                                        slideOutHorizontally(
                                            targetOffsetX = { it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Default animation for other destinations
                                fadeOut(animationSpec = tween(300))
                            }
                        }
                    },
                    popEnterTransition = {
                        when (initialState.destination.route) {
                            Screen.Player.route -> {
                                EnterTransition.None
                            }
                            Screen.Home.route -> {
                                // Restore horizontal slide animation when popping back from Home
                                fadeIn(animationSpec = tween(300)) +
                                        slideInHorizontally(
                                            initialOffsetX = { it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Simple faster fade animation when popping back from other screens
                                fadeIn(animationSpec = tween(200))
                            }
                        }
                    },
                    popExitTransition = {
                        when (targetState.destination.route) {
                            Screen.Home.route -> {
                                // Restore horizontal slide animation when popping back to Home
                                fadeOut(animationSpec = tween(300)) +
                                        slideOutHorizontally(
                                            targetOffsetX = { it },
                                            animationSpec = tween(350, easing = EaseInOutQuart)
                                        )
                            }

                            else -> {
                                // Simple faster fade animation when being popped from for other destinations
                                fadeOut(animationSpec = tween(200))
                            }
                        }
                    }
                ) {
                    val tabArg = it.arguments?.getString("tab") ?: "songs"
                    val initialTab = libraryTabFromId(tabArg)

                    ProvideRhythmMorphScope(this@composable) {
                    LibraryScreen(
                        songs = displaySongs,
                        albums = displayAlbums,
                        playlists = displayPlaylists,
                        artists = displayArtists,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        onSongClick = { song ->
                            if (unifiedLibraryEnabled) {
                                val keepShuffle = appSettings.keepShuffleOnSelection.value && isShuffleEnabled
                                val idx = displaySongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                viewModel.playQueue(
                                    songs = displaySongs,
                                    enableShuffle = keepShuffle,
                                    startIndex = idx,
                                    pinStartIndex = keepShuffle
                                )
                            } else if (isStreamingMode) {
                                val keepShuffle = appSettings.keepShuffleOnSelection.value && isShuffleEnabled
                                if (respectAlbumOnPlay) {
                                    val index = streamingMappedSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                    playStreamingMappedQueue(streamingMappedSongs, index, keepShuffle)
                                } else {
                                    playStreamingMappedQueue(listOf(song), 0, keepShuffle)
                                }
                            } else {
                                onPlaySong(song)
                            }
                        },
                        onPlayPause = onPlayPause,
                        onPlayerClick = {
                            openPlayer()},
                        onPlaylistClick = { playlist ->
                            if (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingPlaylist(playlist, streamingPlaylistIds))) {
                                navController.navigate(StreamingRoutes.playlist(playlist.id)) {
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(Screen.PlaylistDetail.createRoute(playlist.id))
                            }
                        },
                        onAddPlaylist = {
                            // This is now handled internally with the dialog
                        },
                        onAlbumClick = { album ->
                            if (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingAlbum(album, streamingAlbumIds, streamingSongIds))) {
                                navController.navigate(StreamingRoutes.album(album.id, album.title)) {
                                    launchSingleTop = true
                                }
                            } else {
                                onPlayAlbum(album)
                            }
                        },
                        onArtistClick = { artist ->
                            if (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingArtist(artist, streamingArtistIds))) {
                                navController.navigate(StreamingRoutes.artist(artist.id, artist.name)) {
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(Screen.ArtistDetail.createRoute(artist.name))
                            }
                        },
                        onAlbumShufflePlay = { album ->
                            if (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingAlbum(album, streamingAlbumIds, streamingSongIds))) {
                                playStreamingMappedQueue(album.songs, 0, true)
                            } else {
                                onPlayAlbumShuffled(album)
                            }
                        },
                        onPlayQueue = { queue ->
                            if (isStreamingMode && !unifiedLibraryEnabled) {
                                playStreamingMappedQueue(queue, 0, false)
                            } else {
                                viewModel.playSongs(queue)
                            }
                        },
                        onPlayQueueFromIndex = { queue, startIndex ->
                            val keepShuffle = appSettings.keepShuffleOnSelection.value && isShuffleEnabled
                            if (isStreamingMode && !unifiedLibraryEnabled) {
                                playStreamingMappedQueue(queue, startIndex, keepShuffle)
                            } else {
                                viewModel.playQueue(
                                    songs = queue,
                                    enableShuffle = keepShuffle,
                                    startIndex = startIndex,
                                    pinStartIndex = keepShuffle
                                )
                            }
                        },
                        onShuffleQueue = { queue ->
                            if (isStreamingMode && !unifiedLibraryEnabled) {
                                playStreamingMappedQueue(queue, 0, true)
                            } else {
                                viewModel.playShuffled(queue)
                            }
                        },
                        onAlbumBottomSheetClick = { album ->
                            if (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingAlbum(album, streamingAlbumIds, streamingSongIds))) {
                                navController.navigate(StreamingRoutes.album(album.id, album.title)) {
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(Screen.AlbumDetail.createRoute(album.id, album.title))
                            }
                        },
                        onSort = {
                            // Implement sort functionality
                            viewModel.sortLibrary()
                        },
                        onAddSongToPlaylist = { song, playlistId ->
                            if (isStreamingMode || playlistId.startsWith("subsonic::") || playlistId.startsWith("jellyfin::")) {
                                val resolved = streamingSongById[song.id]
                                if (resolved != null) {
                                    onStreamingAddSongToPlaylist(resolved)
                                } else {
                                    viewModel.addSongToPlaylist(song, playlistId) { message ->
                                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } else {
                                viewModel.addSongToPlaylist(song, playlistId) { message ->
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onCreatePlaylist = { name ->
                            if (isStreamingMode) {
                                streamingMusicViewModel.createPlaylist(name)
                            } else {
                                viewModel.createPlaylist(name)
                            }
                        },
                        onRefreshClick = {
                            if (isStreamingMode) {
                                streamingMusicViewModel.loadLibrary()
                            } else if (unifiedLibraryEnabled && streamingServiceConnected) {
                                viewModel.refreshLibrary(showMediaScanLoader = false)
                                streamingMusicViewModel.loadLibrary()
                            } else {
                                viewModel.refreshLibrary(showMediaScanLoader = false)
                            }
                        }, // Added onRefreshClick
                        sortOrder = sortOrder,
                        onSkipNext = onSkipNext,
                        onAddToQueue = { song ->
                            // Add song to queue
                            viewModel.addSongToQueue(song)
                        },
                        initialTab = initialTab,
                        musicViewModel = viewModel, // Pass musicViewModel
                        onExportAllPlaylists = if (isStreamingMode) null else { format, includeDefault, userDirectoryUri, resultCallback ->
                            // Export all playlists with optional user-selected directory
                            viewModel.exportAllPlaylists(
                                format,
                                includeDefault,
                                userDirectoryUri
                            ) { result ->
                                result.fold(
                                    onSuccess = { message ->
                                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                    },
                                    onFailure = { error ->
                                        Toast.makeText(context, context.getString(R.string.backup_export_failed, error.message), Toast.LENGTH_SHORT).show()
                                    }
                                )
                                resultCallback(result)
                            }
                        },
                        onImportPlaylist = if (isStreamingMode) null else { uri, resultCallback, onRestartRequired ->
                            // Import playlist from URI with restart functionality
                            viewModel.importPlaylist(uri, { result ->
                                result.fold(
                                    onSuccess = { message ->
                                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                    },
                                    onFailure = { error ->
                                        Toast.makeText(context, context.getString(R.string.backup_import_failed, error.message), Toast.LENGTH_SHORT).show()
                                    }
                                )
                                resultCallback(result)
                            }, onRestartRequired = {
                                // Trigger restart dialog or function
                                onRestartRequired?.invoke()
                            })
                        },
                        onRestartApp = {
                            viewModel.restartApp()
                        },
                            onNavigateToArtist = { artist ->
                                if (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingArtist(artist, streamingArtistIds))) {
                                    navController.navigate(StreamingRoutes.artist(artist.id, artist.name)) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    navController.navigate(Screen.ArtistDetail.createRoute(artist.name))
                                }
                            },
                        isStreamingMode = isStreamingMode,
                        unifiedLibraryEnabled = unifiedLibraryEnabled,
                        streamingSongIds = streamingSongIds,
                        streamingServiceName = streamingServiceName,
                        streamingServiceConnected = streamingServiceConnected,
                        streamingIsLoading = streamingIsLoading,
                        streamingError = streamingError,
                        onConfigureService = { serviceId ->
                            val target = StreamingServiceOptions.defaults
                                .firstOrNull { it.id.equals(serviceId, ignoreCase = true) }
                                ?.id
                                ?: streamingServiceId
                            navController.navigate(StreamingRoutes.serviceSetup(target)) {
                                launchSingleTop = true
                            }
                        },
                        onStreamingPlayNext = { song ->
                            val resolved = streamingSongById[song.id] ?: song.toStreamingSongFallback(streamingMusicViewModel.currentService.value)
                            streamingMusicViewModel.playNext(resolved, viewModel)
                        },
                        onStreamingAddToQueue = { song ->
                            val resolved = streamingSongById[song.id] ?: song.toStreamingSongFallback(streamingMusicViewModel.currentService.value)
                            streamingMusicViewModel.addSongToQueue(resolved, viewModel)
                        },
                        onStreamingToggleFavorite = if (isStreamingMode) ({ song ->
                            val resolved = streamingSongById[song.id] ?: song.toStreamingSongFallback(streamingMusicViewModel.currentService.value)
                            val isLiked = streamingLikedSongIds.contains(resolved.id)
                            if (isLiked) streamingMusicViewModel.unlikeSong(resolved)
                            else streamingMusicViewModel.likeSong(resolved)
                        }) else null,
                        onStreamingSetFavorite = if (isStreamingMode) ({ song, shouldLike ->
                            val resolved = streamingSongById[song.id] ?: song.toStreamingSongFallback(streamingMusicViewModel.currentService.value)
                            if (shouldLike) streamingMusicViewModel.likeSong(resolved)
                            else streamingMusicViewModel.unlikeSong(resolved)
                        }) else null,
                        streamingFavoriteSongIds = streamingLikedSongIds,
                        streamingDownloadedSongIds = streamingDownloadedSongIds,
                        streamingDownloadingSongIds = streamingDownloadingSongIds,
                        onStreamingToggleDownload = if (isStreamingMode) ({ song ->
                            if (streamingDownloadedSongIds.contains(song.id)) {
                                streamingMusicViewModel.removeDownload(song.id)
                            } else {
                                val orig = streamingSongById[song.id] ?: song.toStreamingSongFallback(streamingMusicViewModel.currentService.value)
                                streamingMusicViewModel.downloadSong(orig)
                            }
                        }) else null,
                        streamingServiceId = streamingServiceId,
                        onLoadRemoteFolder = { folderId ->
                            streamingMusicViewModel.getRemoteFolderContents(folderId)
                        },
                        onCollectRemoteFolderSongs = { folderId ->
                            streamingMusicViewModel.collectRemoteFolderSongs(folderId).map { it.toLibrarySong() }
                        }
                    )
                    }
                }

                composable(
                    route = Screen.Player.route,
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                    popEnterTransition = { EnterTransition.None },
                    popExitTransition = { ExitTransition.None }
                ) {
                    Box(modifier = Modifier.fillMaxSize())
                }

                // Add playlist detail screen
                @OptIn(ExperimentalMaterial3Api::class)
                composable(
                    route = Screen.PlaylistDetail.route,
                    arguments = listOf(
                        navArgument("playlistId") {
                            type = NavType.StringType
                        }
                    ),
                    // Enhanced transitions to match AboutScreen pattern
                    enterTransition = {
                        fadeIn(animationSpec = tween(350)) +
                                scaleIn(
                                    initialScale = 0.85f,
                                    animationSpec = tween(400, easing = EaseOutQuint)
                                )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(350)) +
                                scaleOut(
                                    targetScale = 0.85f,
                                    animationSpec = tween(300, easing = EaseInOutQuart)
                                )
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(350)) +
                                scaleIn(
                                    initialScale = 0.85f,
                                    animationSpec = tween(400, easing = EaseOutQuint)
                                )
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(350)) +
                                scaleOut(
                                    targetScale = 0.85f,
                                    animationSpec = tween(300, easing = EaseInOutQuart)
                                )
                    }
                ) { backStackEntry ->
                    val playlistId = backStackEntry.arguments?.getString("playlistId") ?: ""
                    val playlist = playlists.find { it.id == playlistId }
                    val favoriteSongs by viewModel.favoriteSongs.collectAsState()

                    // Album/Artist data for bottom sheets
                    val allAlbums by viewModel.albums.collectAsState()
                    val playlistHaptics = LocalHapticFeedback.current

                    // Write permission launcher for Android 11+ metadata editing
                    val writePermissionLauncher = rememberLauncherForActivityResult(
                        contract = androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
                    ) { result: androidx.activity.result.ActivityResult ->
                        if (result.resultCode == android.app.Activity.RESULT_OK) {
                            if (viewModel.pendingBatchWriteRequest.value != null) {
                                viewModel.completeBatchMetadataWriteAfterPermission(
                                    onSuccess = {
                                        android.widget.Toast.makeText(context, R.string.localnavigation_metadata_saved_successfully, android.widget.Toast.LENGTH_SHORT).show()
                                    },
                                    onError = { errorMessage ->
                                        android.widget.Toast.makeText(context, errorMessage, android.widget.Toast.LENGTH_LONG).show()
                                    }
                                )
                            } else {
                                viewModel.completeMetadataWriteAfterPermission(
                                    onSuccess = {
                                        android.widget.Toast.makeText(context, R.string.localnavigation_metadata_saved_successfully, android.widget.Toast.LENGTH_SHORT).show()
                                    },
                                    onError = { errorMessage ->
                                        android.widget.Toast.makeText(context, errorMessage, android.widget.Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        } else {
                            if (viewModel.pendingBatchWriteRequest.value != null) {
                                viewModel.cancelPendingBatchMetadataWrite()
                            } else {
                                viewModel.cancelPendingMetadataWrite()
                            }
                            android.widget.Toast.makeText(context, R.string.localnavigation_permission_denied_changes_saved, android.widget.Toast.LENGTH_LONG).show()
                        }
                    }

                    if (playlist != null) {
                    ProvideRhythmMorphScope(this@composable) {
                        PlaylistDetailScreen(
                            musicViewModel = viewModel,
                            playlist = playlist,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            onPlayPause = onPlayPause,
                            onPlayerClick = {
                                openPlayer()},
                            onPlayAll = {
                                onPlayPlaylist(playlist)
                            },
                            onShufflePlay = {
                                // Play shuffled playlist songs using the proper shuffled playlist playback
                                onPlayPlaylistShuffled(playlist)
                            },
                            onSongClick = onPlaySong,
                            onPlaySongFromPlaylist = { song, playlistSongs ->
                                viewModel.playSongFromContext(song, playlistSongs, playlist.name)
                            },
                            onBack = {
                                navigateBackOrToLanding()
                            },
                            onRemoveSong = { song, message ->
                                viewModel.removeSongFromPlaylist(
                                    song,
                                    playlistId
                                ) { snackbarMessage ->
                                    Toast.makeText(context, snackbarMessage, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onRenamePlaylist = { newName ->
                                viewModel.renamePlaylist(playlistId, newName)
                            },
                            onDeletePlaylist = {
                                viewModel.deletePlaylist(playlistId)
                                navigateBackOrToLanding()
                            },
                            onAddSongsToPlaylist = {},
                            onSkipNext = onSkipNext,
                            onReorderSongs = { fromIndex, toIndex ->
                                viewModel.reorderPlaylistSongs(playlistId, fromIndex, toIndex)
                            },
                            onUpdatePlaylistSongs = { newSongList ->
                                viewModel.updatePlaylistSongs(playlistId, newSongList)
                            },
                            onPlayNext = { song ->
                                viewModel.playNext(song)
                            },
                            onAddToQueue = { song ->
                                viewModel.addSongToQueue(song)
                            },
                            onGoToAlbum = { song ->
                                val album = allAlbums.findAlbumForSong(song)
                                val albumId = album?.id ?: song.albumId.ifBlank { "unknown_${song.album}" }
                                val albumTitle = album?.title ?: song.album
                                if (albumTitle.isNotBlank() || albumId.isNotBlank()) {
                                    navController.navigate(Screen.AlbumDetail.createRoute(albumId, albumTitle))
                                }
                            },
                            onGoToArtist = { song ->
                                val separatorEnabled = appSettings.artistSeparatorEnabled.value
                                val delimiters = appSettings.artistSeparatorDelimiters.value.ifBlank { chromahub.rhythm.app.shared.data.model.AppSettings.DEFAULT_ARTIST_SEPARATOR_DELIMITERS }
                                val candidates = ArtistSeparator.splitArtistNames(
                                    song.artist,
                                    delimiters = delimiters,
                                    enabled = separatorEnabled
                                )
                                val artistRouteName = candidates.firstOrNull { candidate ->
                                    artists.any { it.name.equals(candidate, ignoreCase = true) }
                                } ?: candidates.firstOrNull()?.trim().orEmpty().ifBlank {
                                    song.artist.trim()
                                }

                                if (artistRouteName.isNotBlank()) {
                                    navController.navigate(Screen.ArtistDetail.createRoute(artistRouteName))
                                }
                            },
                            onShare = { song ->
                                val req = SongShareRequest(song = song)
                                if (songShareHandler != null) {
                                    songShareHandler(req)
                                } else {
                                    shareSongAudioFile(context, song)
                                }
                            }
                        )
                    }
                    }
                }

                // Artist Detail Screen
                composable(
                    route = Screen.ArtistDetail.route,
                    arguments = listOf(
                        navArgument("artistName") {
                            type = NavType.StringType
                        }
                    ),
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) { backStackEntry ->
                    val artistName = backStackEntry.arguments?.getString("artistName") ?: ""
                    val favoriteSongs by viewModel.favoriteSongs.collectAsState()
                    var pendingMetadataEditCompleteCallback by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
                    
                    // Write permission launcher for Android 11+ metadata editing
                    val writePermissionLauncher = rememberLauncherForActivityResult(
                        contract = androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
                    ) { result: ActivityResult ->
                        if (result.resultCode == android.app.Activity.RESULT_OK) {
                            if (viewModel.pendingBatchWriteRequest.value != null) {
                                viewModel.completeBatchMetadataWriteAfterPermission(
                                    onSuccess = {
                                        android.widget.Toast.makeText(context, R.string.localnavigation_metadata_saved_successfully, android.widget.Toast.LENGTH_SHORT).show()
                                    },
                                    onError = { errorMessage ->
                                        android.widget.Toast.makeText(context, errorMessage, android.widget.Toast.LENGTH_LONG).show()
                                    }
                                )
                            } else {
                                viewModel.completeMetadataWriteAfterPermission(
                                    onSuccess = {
                                        android.widget.Toast.makeText(context, R.string.localnavigation_metadata_saved_successfully, android.widget.Toast.LENGTH_SHORT).show()
                                        pendingMetadataEditCompleteCallback?.invoke(true)
                                        pendingMetadataEditCompleteCallback = null
                                    },
                                    onError = { errorMessage ->
                                        android.widget.Toast.makeText(context, errorMessage, android.widget.Toast.LENGTH_LONG).show()
                                        pendingMetadataEditCompleteCallback?.invoke(false)
                                        pendingMetadataEditCompleteCallback = null
                                    }
                                )
                            }
                        } else {
                            if (viewModel.pendingBatchWriteRequest.value != null) {
                                viewModel.cancelPendingBatchMetadataWrite()
                            } else {
                                viewModel.cancelPendingMetadataWrite()
                                pendingMetadataEditCompleteCallback?.invoke(false)
                                pendingMetadataEditCompleteCallback = null
                            }
                            android.widget.Toast.makeText(context, R.string.localnavigation_permission_denied_changes_saved, android.widget.Toast.LENGTH_LONG).show()
                        }
                    }
                    
                    // State for bottom sheets
                    var showAddToPlaylistSheet by remember { mutableStateOf(false) }
                    var selectedSongForPlaylist by remember { mutableStateOf<chromahub.rhythm.app.shared.data.model.Song?>(null) }
                    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
                    var songForCreatePlaylistDialog by remember { mutableStateOf<chromahub.rhythm.app.shared.data.model.Song?>(null) }
                    var showSongInfoSheet by remember { mutableStateOf(false) }
                    var selectedSongForInfo by remember { mutableStateOf<chromahub.rhythm.app.shared.data.model.Song?>(null) }
                    
                    ProvideRhythmMorphScope(this@composable) {
                    ArtistDetailScreen(
                        viewModel = viewModel,
                        artistName = artistName,
                        onBack = {
                            navigateBackOrToLanding()
                        },
                        onSongClick = onPlaySong,
                        onSongClickInContext = { song, contextSongs ->
                            if (respectAlbumOnPlay) {
                                viewModel.playSongFromContext(song, contextSongs, artistName)
                            } else {
                                viewModel.playSong(song)
                            }
                        },
                        onAlbumClick = { album ->
                            navController.navigate(Screen.AlbumDetail.createRoute(album.id, album.title))
                        },
                        onPlayAll = { songs ->
                            if (songs.isNotEmpty()) {
                                viewModel.playSongs(songs)
                            }
                        },
                        onShufflePlay = { songs ->
                            if (songs.isNotEmpty()) {
                                viewModel.playShuffled(songs)
                            }
                        },
                        onAddToQueue = { song ->
                            viewModel.addSongToQueue(song)
                        },
                        onAddToQueueAll = { songs ->
                            viewModel.addSongsToQueue(songs)
                        },
                        onAddSongToPlaylist = { song ->
                            selectedSongForPlaylist = song
                            showAddToPlaylistSheet = true
                        },
                        onPlayerClick = {
                            openPlayer()},
                        onPlayNext = { song ->
                            viewModel.playNext(song)
                        },
                        onToggleFavorite = { song ->
                            viewModel.toggleFavorite(song)
                        },
                        favoriteSongs = favoriteSongs,
                        onShowSongInfo = { song ->
                            selectedSongForInfo = song
                            showSongInfoSheet = true
                        },
                        currentSong = currentSong,
                        isPlaying = isPlaying
                    )
                    }
                    
                    // Add to playlist bottom sheet
                    if (showAddToPlaylistSheet && selectedSongForPlaylist != null) {
                        AddToPlaylistBottomSheet(
                            song = selectedSongForPlaylist!!,
                            playlists = playlists,
                            onDismissRequest = { 
                                showAddToPlaylistSheet = false
                                selectedSongForPlaylist = null
                            },
                            onAddToPlaylist = { playlist ->
                                viewModel.addSongToPlaylist(selectedSongForPlaylist!!, playlist.id) { message ->
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                                showAddToPlaylistSheet = false
                                selectedSongForPlaylist = null
                            },
                            onCreateNewPlaylist = {
                                songForCreatePlaylistDialog = selectedSongForPlaylist
                                showCreatePlaylistDialog = true
                                showAddToPlaylistSheet = false
                            }
                        )
                    }

                    if (showCreatePlaylistDialog) {
                        CreatePlaylistDialog(
                            onDismiss = {
                                showCreatePlaylistDialog = false
                                songForCreatePlaylistDialog = null
                            },
                            onConfirm = { name ->
                                viewModel.createPlaylist(name)
                                showCreatePlaylistDialog = false
                                songForCreatePlaylistDialog = null
                            },
                            song = songForCreatePlaylistDialog,
                            onConfirmWithSong = { name ->
                                if (songForCreatePlaylistDialog != null) {
                                    viewModel.createPlaylist(name, listOf(songForCreatePlaylistDialog!!)) { message ->
                                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    viewModel.createPlaylist(name)
                                }
                                showCreatePlaylistDialog = false
                                songForCreatePlaylistDialog = null
                            }
                        )
                    }
                    
                    // Song info bottom sheet
                    if (showSongInfoSheet && selectedSongForInfo != null) {
                        SongInfoBottomSheet(
                            song = selectedSongForInfo!!,
                            onDismiss = { 
                                showSongInfoSheet = false
                                selectedSongForInfo = null
                            },
                            appSettings = appSettings,
                            onEditSong = { title, artist, album, genre, year, trackNumber, artworkUri, removeArtwork, albumArtist, composer, discNumber, onComplete ->
                                pendingMetadataEditCompleteCallback = onComplete
                                viewModel.saveMetadataChanges(
                                    song = selectedSongForInfo!!,
                                    title = title,
                                    artist = artist,
                                    album = album,
                                    genre = genre,
                                    year = year,
                                    trackNumber = trackNumber,
                                    artworkUri = artworkUri,
                                    removeArtwork = removeArtwork,
                                    albumArtist = albumArtist,
                                    composer = composer,
                                    discNumber = discNumber,
                                    onSuccess = { fileWriteSucceeded ->
                                        if (fileWriteSucceeded) {
                                            android.widget.Toast.makeText(context, R.string.localnavigation_metadata_saved_successfully_to, android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                        pendingMetadataEditCompleteCallback?.invoke(true)
                                        pendingMetadataEditCompleteCallback = null
                                    },
                                    onError = { errorMessage ->
                                        android.widget.Toast.makeText(context, errorMessage, android.widget.Toast.LENGTH_LONG).show()
                                        pendingMetadataEditCompleteCallback?.invoke(false)
                                        pendingMetadataEditCompleteCallback = null
                                    },
                                    onPermissionRequired = { pendingRequest ->
                                        try {
                                            val intentSenderRequest = androidx.activity.result.IntentSenderRequest.Builder(
                                                pendingRequest.intentSender
                                            ).build()
                                            writePermissionLauncher.launch(intentSenderRequest)
                                        } catch (e: Exception) {
                                            android.widget.Toast.makeText(context, R.string.localnavigation_permission_required_to_modify, android.widget.Toast.LENGTH_SHORT).show()
                                            pendingMetadataEditCompleteCallback?.invoke(false)
                                            pendingMetadataEditCompleteCallback = null
                                        }
                                    }
                                )
                            }
                        )
                    }

                }

                // Album Detail Screen
                composable(
                    route = Screen.AlbumDetail.route,
                    arguments = listOf(
                        navArgument("albumId") { type = NavType.StringType },
                        navArgument("albumName") { type = NavType.StringType }
                    ),
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) { backStackEntry ->
                    val albumId = backStackEntry.arguments?.getString("albumId") ?: ""
                    val albumName = backStackEntry.arguments?.getString("albumName") ?: ""
                    val favoriteSongs by viewModel.favoriteSongs.collectAsState()

                    // Write permission launcher for Android 11+ metadata editing
                    val writePermissionLauncher = rememberLauncherForActivityResult(
                        contract = androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
                    ) { result: androidx.activity.result.ActivityResult ->
                        if (result.resultCode == android.app.Activity.RESULT_OK) {
                            if (viewModel.pendingBatchWriteRequest.value != null) {
                                viewModel.completeBatchMetadataWriteAfterPermission(
                                    onSuccess = {
                                        android.widget.Toast.makeText(context, R.string.localnavigation_metadata_saved_successfully, android.widget.Toast.LENGTH_SHORT).show()
                                    },
                                    onError = { errorMessage ->
                                        android.widget.Toast.makeText(context, errorMessage, android.widget.Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        } else {
                            viewModel.cancelPendingBatchMetadataWrite()
                            android.widget.Toast.makeText(context, R.string.localnavigation_permission_denied_changes_saved, android.widget.Toast.LENGTH_LONG).show()
                        }
                    }

                    var showAddToPlaylistSheet by remember { mutableStateOf(false) }
                    var selectedSongForPlaylist by remember { mutableStateOf<chromahub.rhythm.app.shared.data.model.Song?>(null) }
                    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
                    var songForCreatePlaylistDialog by remember { mutableStateOf<chromahub.rhythm.app.shared.data.model.Song?>(null) }
                    var showSongInfoSheet by remember { mutableStateOf(false) }
                    var selectedSongForInfo by remember { mutableStateOf<chromahub.rhythm.app.shared.data.model.Song?>(null) }

                    ProvideRhythmMorphScope(this@composable) {
                    AlbumDetailScreen(
                        albumId = albumId,
                        albumName = albumName,
                        onBack = {
                            navigateBackOrToLanding()
                        },
                        onSongClick = onPlaySong,
                        onSongClickInContext = { song, contextSongs ->
                            if (respectAlbumOnPlay) {
                                viewModel.playSongFromContext(song, contextSongs, albumName)
                            } else {
                                viewModel.playSong(song)
                            }
                        },
                        onPlayAll = { songs ->
                            if (songs.isNotEmpty()) {
                                viewModel.playSongs(songs)
                            }
                        },
                        onShufflePlay = { songs ->
                            if (songs.isNotEmpty()) {
                                viewModel.playShuffled(songs)
                            }
                        },
                        onAddToQueue = { song ->
                            viewModel.addSongToQueue(song)
                        },
                        onAddSongToPlaylist = { song ->
                            selectedSongForPlaylist = song
                            showAddToPlaylistSheet = true
                        },
                        onPlayerClick = {
                            openPlayer()},
                        onPlayNext = { song ->
                            viewModel.playNext(song)
                        },
                        onToggleFavorite = { song ->
                            viewModel.toggleFavorite(song)
                        },
                        favoriteSongs = favoriteSongs,
                        onShowSongInfo = { song ->
                            selectedSongForInfo = song
                            showSongInfoSheet = true
                        },
                        onAddToBlacklist = { song ->
                            appSettings.addToBlacklist(song.id)
                        },
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        onEditAlbum = { title, artist, artworkUri, removeArtwork, onProgress, onComplete ->
                            val allAlbumsList = viewModel.albums.value
                            val activeAlbum = allAlbumsList.find { it.id == albumId }
                            if (activeAlbum != null) {
                                viewModel.batchEditMetadata(
                                    songs = activeAlbum.songs,
                                    artist = artist,
                                    album = title,
                                    genre = null,
                                    year = null,
                                    artworkUri = artworkUri,
                                    removeArtwork = removeArtwork,
                                    onProgress = onProgress,
                                    onComplete = { successCount, failCount ->
                                        onComplete(successCount, failCount)
                                    },
                                    onPermissionRequired = { pendingRequest ->
                                        try {
                                            val intentSenderRequest = androidx.activity.result.IntentSenderRequest.Builder(
                                                pendingRequest.intentSender
                                            ).build()
                                            writePermissionLauncher.launch(intentSenderRequest)
                                        } catch (e: Exception) {
                                            android.widget.Toast.makeText(
                                                context,
                                                "Failed to request permission: ${e.message}",
                                                android.widget.Toast.LENGTH_LONG
                                            ).show()
                                            viewModel.cancelPendingBatchMetadataWrite()
                                        }
                                    }
                                )
                            }
                        },
                        onGoToArtist = { song ->
                            val separatorEnabled = appSettings.artistSeparatorEnabled.value
                            val delimiters = appSettings.artistSeparatorDelimiters.value.ifBlank { chromahub.rhythm.app.shared.data.model.AppSettings.DEFAULT_ARTIST_SEPARATOR_DELIMITERS }
                            val candidates = chromahub.rhythm.app.util.ArtistSeparator.splitArtistNames(
                                song.artist,
                                delimiters = delimiters,
                                enabled = separatorEnabled
                            )
                            val artistRouteName = candidates.firstOrNull { candidate ->
                                artists.any { it.name.equals(candidate, ignoreCase = true) }
                            } ?: candidates.firstOrNull()?.trim().orEmpty().ifBlank {
                                song.artist.trim()
                            }
                            if (artistRouteName.isNotBlank()) {
                                navController.navigate(Screen.ArtistDetail.createRoute(artistRouteName))
                            }
                        },
                        onShare = { song ->
                            val req = SongShareRequest(song = song)
                            if (songShareHandler != null) {
                                songShareHandler(req)
                            } else {
                                shareSongAudioFile(context, song)
                            }
                        },
                        viewModel = viewModel
                    )
                    }

                    // Bottom sheets & Dialogs helpers
                    if (showAddToPlaylistSheet && selectedSongForPlaylist != null) {
                        AddToPlaylistBottomSheet(
                            song = selectedSongForPlaylist!!,
                            playlists = playlists,
                            onDismissRequest = { 
                                showAddToPlaylistSheet = false
                                selectedSongForPlaylist = null
                            },
                            onAddToPlaylist = { playlist ->
                                viewModel.addSongToPlaylist(selectedSongForPlaylist!!, playlist.id) { message ->
                                    android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                                }
                                showAddToPlaylistSheet = false
                                selectedSongForPlaylist = null
                            },
                            onCreateNewPlaylist = {
                                songForCreatePlaylistDialog = selectedSongForPlaylist
                                showCreatePlaylistDialog = true
                                showAddToPlaylistSheet = false
                            }
                        )
                    }

                    if (showCreatePlaylistDialog) {
                        CreatePlaylistDialog(
                            onDismiss = {
                                showCreatePlaylistDialog = false
                                songForCreatePlaylistDialog = null
                            },
                            onConfirm = { name ->
                                viewModel.createPlaylist(name)
                                showCreatePlaylistDialog = false
                                songForCreatePlaylistDialog = null
                            },
                            song = songForCreatePlaylistDialog,
                            onConfirmWithSong = { name ->
                                if (songForCreatePlaylistDialog != null) {
                                    viewModel.createPlaylist(name, listOf(songForCreatePlaylistDialog!!)) { message ->
                                        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    viewModel.createPlaylist(name)
                                }
                                showCreatePlaylistDialog = false
                                songForCreatePlaylistDialog = null
                            }
                        )
                    }

                    if (showSongInfoSheet && selectedSongForInfo != null) {
                        SongInfoBottomSheet(
                            song = selectedSongForInfo!!,
                            onDismiss = { 
                                showSongInfoSheet = false
                                selectedSongForInfo = null
                            },
                            appSettings = appSettings,
                            onEditSong = { title, artist, album, genre, year, trackNumber, artworkUri, removeArtwork, albumArtist, composer, discNumber, onComplete ->
                                viewModel.saveMetadataChanges(
                                    song = selectedSongForInfo!!,
                                    title = title,
                                    artist = artist,
                                    album = album,
                                    genre = genre,
                                    year = year,
                                    trackNumber = trackNumber,
                                    artworkUri = artworkUri,
                                    removeArtwork = removeArtwork,
                                    albumArtist = albumArtist,
                                    composer = composer,
                                    discNumber = discNumber,
                                    onSuccess = { fileWriteSucceeded ->
                                        if (fileWriteSucceeded) {
                                            android.widget.Toast.makeText(context, R.string.localnavigation_metadata_saved_successfully_to, android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                        onComplete(true)
                                    },
                                    onError = { errorMessage ->
                                        android.widget.Toast.makeText(context, errorMessage, android.widget.Toast.LENGTH_LONG).show()
                                        onComplete(false)
                                    },
                                    onPermissionRequired = { pendingRequest ->
                                        try {
                                            val intentSenderRequest = androidx.activity.result.IntentSenderRequest.Builder(
                                                pendingRequest.intentSender
                                            ).build()
                                            writePermissionLauncher.launch(intentSenderRequest)
                                        } catch (e: Exception) {
                                            android.widget.Toast.makeText(context, R.string.localnavigation_permission_required_to_modify, android.widget.Toast.LENGTH_SHORT).show()
                                            onComplete(false)
                                        }
                                    }
                                )
                            }
                        )
                    }
                }

                // Add to playlist screen
                @OptIn(ExperimentalMaterial3Api::class)
                composable(
                    Screen.AddToPlaylist.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(300)) +
                                slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    },
                    exitTransition = {
                        if (targetState.destination.route == Screen.Player.route) {
                            ExitTransition.None
                        } else {
                            fadeOut(animationSpec = tween(300))
                        }
                    },
                    popEnterTransition = {
                        if (initialState.destination.route == Screen.Player.route) {
                            EnterTransition.None
                        } else {
                            fadeIn(animationSpec = tween(200))
                        }
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(300)) +
                                slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = tween(350, easing = EaseInOutQuart)
                                )
                    }
                ) {
                    val songToAdd = viewModel.selectedSongForPlaylist.collectAsState().value
                    val targetPlaylistId = viewModel.targetPlaylistId.collectAsState().value

                    var searchQuery by remember { mutableStateOf("") }

                    // If we have a target playlist ID, we're adding songs to that playlist
                    if (targetPlaylistId != null) {
                        val isStreamingTarget = targetPlaylistId.contains("::playlist::")
                        val targetPlaylist = if (isStreamingTarget) {
                            streamingMappedPlaylists.find { it.id == targetPlaylistId }
                        } else {
                            playlists.find { it.id == targetPlaylistId }
                        }

                        if (targetPlaylist != null) {
                            val candidateSongs = if (isStreamingTarget) streamingMappedSongs else songs
                            // Filter available songs
                            val availableSongs =
                                remember(candidateSongs, targetPlaylist.songs, searchQuery) {
                                    candidateSongs.filter { song ->
                                        // Filter out songs that are already in the playlist
                                        !targetPlaylist.songs.any { it.id == song.id }
                                    }
                                }

                            if (availableSongs.isEmpty() && searchQuery.isBlank()) {
                                // No songs to add and no search query
                                AlertDialog(
                                    onDismissRequest = {
                                        viewModel.clearTargetPlaylistForAddingSongs()
                                        navigateBackOrToLanding()
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = RhythmIcons.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    },
                                    title = { Text(stringResource(R.string.playlist_no_songs_available)) },
                                    text = { Text(stringResource(R.string.playlist_all_in_playlist)) },
                                    confirmButton = {
                                        Button(onClick = {
                                            viewModel.clearTargetPlaylistForAddingSongs()
                                            navigateBackOrToLanding()
                                        }) {
                                            Icon(
                                                imageVector = RhythmIcons.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(R.string.ui_ok))
                                        }
                                    },
                                    shape = RoundedCornerShape(24.dp)
                                )
                            } else {
                                AddToPlaylistScreen(
                                    targetPlaylist = targetPlaylist,
                                    availableSongs = availableSongs,
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { searchQuery = it },
                                    onBackClick = {
                                        viewModel.clearTargetPlaylistForAddingSongs()
                                        navigateBackOrToLanding()
                                    },
                                    onAddSongsToPlaylist = { songsToAdd ->
                                        if (isStreamingTarget) {
                                            val streamingSongs = songsToAdd.mapNotNull { streamingSongById[it.id] }
                                            if (streamingSongs.isNotEmpty()) {
                                                streamingMusicViewModel.addSongsToPlaylist(targetPlaylistId, streamingSongs) {
                                                    viewModel.clearTargetPlaylistForAddingSongs()
                                                    navigateBackOrToLanding()
                                                }
                                            } else {
                                                viewModel.clearTargetPlaylistForAddingSongs()
                                                navigateBackOrToLanding()
                                            }
                                        } else {
                                            if (songsToAdd.size == 1) {
                                                viewModel.addSongToPlaylist(
                                                    songsToAdd[0],
                                                    targetPlaylistId
                                                ) { message ->
                                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                                }
                                            } else {
                                                val (successCount, playlistName) = viewModel.addSongsToPlaylist(
                                                    songsToAdd,
                                                    targetPlaylistId
                                                )
                                                val message = when {
                                                    successCount == 0 -> "No songs added - they may already be in the playlist"
                                                    successCount == songsToAdd.size -> "Added $successCount songs to $playlistName"
                                                    else -> "Added $successCount of ${songsToAdd.size} songs to $playlistName"
                                                }
                                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                            }
                                            viewModel.clearTargetPlaylistForAddingSongs()
                                            navigateBackOrToLanding()
                                        }
                                    }
                                )
                            }
                        } else {
                            // Playlist not found, go back
                            LaunchedEffect(Unit) {
                                viewModel.clearTargetPlaylistForAddingSongs()
                                navigateBackOrToLanding()
                            }
                        }
                    }
                    // If we have a song to add (from Player or Search), we're adding it to a playlist
                    else if (songToAdd != null) {
                        // Use a simpler approach without the bottom sheet state
                        var showCreatePlaylistDialog by remember { mutableStateOf(false) }

                        if (showCreatePlaylistDialog) {
                            CreatePlaylistDialog(
                                onDismiss = {
                                    showCreatePlaylistDialog = false
                                },
                                onConfirm = { name ->
                                    viewModel.createPlaylist(name)
                                    showCreatePlaylistDialog = false
                                },
                                song = songToAdd,
                                onConfirmWithSong = { name ->
                                    viewModel.createPlaylist(name, listOf(songToAdd)) { message ->
                                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                    }
                                    showCreatePlaylistDialog = false
                                    viewModel.clearSelectedSongForPlaylist()
                                    navigateBackOrToLanding()
                                }
                            )
                        } else {
                            // Navigate back to the player screen and show the bottom sheet there
                            LaunchedEffect(Unit) {
                                navigateBackOrToLanding()
                            }
                        }
                    } else {
                        // No song selected and no target playlist, go back
                        LaunchedEffect(Unit) {
                            viewModel.clearSelectedSongForPlaylist()
                            viewModel.clearTargetPlaylistForAddingSongs()
                            navigateBackOrToLanding()
                        }
                    }
                }
            }
            }
            }
        }
    }

    // Queue action dialog - show at top level
    val queueActionRequest by viewModel.queueActionRequest.collectAsState()
    val queueListActionRequest by viewModel.queueListActionRequest.collectAsState()
    val currentQueueForDialog by viewModel.currentQueue.collectAsState()

    queueActionRequest?.let { request ->
        QueueActionDialog(
            song = request.song,
            queueSize = currentQueueForDialog.songs.size,
            onDismiss = { viewModel.dismissQueueActionDialog() },
            onClearAndPlay = {
                viewModel.handleQueueActionChoice(request.song, clearQueue = true)
            },
            onAddToQueue = {
                viewModel.handleQueueActionChoice(request.song, clearQueue = false)
            }
        )
    }

    queueListActionRequest?.let { request ->
        QueueListActionDialog(
            queueSize = currentQueueForDialog.songs.size,
            incomingCount = request.songs.size,
            sourceLabel = request.sourceLabel,
            onDismiss = { viewModel.dismissQueueListActionDialog() },
            onReplaceQueue = {
                viewModel.handleQueueListActionChoice("replace")
            },
            onPlayNext = {
                viewModel.handleQueueListActionChoice("play_next")
            },
            onAddToEnd = {
                viewModel.handleQueueListActionChoice("add_to_end")
            }
        )
    }

    // Media scan loader overlay for refresh operations
    AnimatedVisibility(
        visible = isMediaScanning,
        enter = fadeIn(
            animationSpec = tween(
                800,
                easing = androidx.compose.animation.core.EaseOutCubic
            )
        ),
        exit = fadeOut(
            animationSpec = tween(
                800,
                easing = androidx.compose.animation.core.EaseInCubic
            )
        )
    ) {
        MediaScanLoader(
            musicViewModel = viewModel,
            onScanComplete = {
                // Media scan loader will hide automatically when isMediaScanning becomes false
            }
        )
    }

    if (showCreatePlaylistDialog.value) {
        val songForDialog = songForCreatePlaylistDialog.value
        CreatePlaylistDialog(
            onDismiss = {
                showCreatePlaylistDialog.value = false
                songForCreatePlaylistDialog.value = null
            },
            onConfirm = { name ->
                viewModel.createPlaylist(name)
                showCreatePlaylistDialog.value = false
                songForCreatePlaylistDialog.value = null
            },
            song = songForDialog,
            onConfirmWithSong = { name ->
                if (songForDialog != null) {
                    viewModel.createPlaylist(name, listOf(songForDialog)) { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                } else {
                    viewModel.createPlaylist(name)
                }
                showCreatePlaylistDialog.value = false
                songForCreatePlaylistDialog.value = null
            }
        )
    }
}

/**
 * Navigation rail for tablets with Material 3 Expressive design - Local Navigation
 */
@Composable
private fun LocalNavigationRail(
    currentRoute: String,
    navController: NavHostController,
    firstVisibleLibraryTab: LibraryTab,
    context: android.content.Context,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    isFloating: Boolean = true,
    iconOnly: Boolean = false
) {
    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val libraryRoute = Screen.Library.createRoute(firstVisibleLibraryTab)
    val coreItems = listOf(
        LocalNavRailItem(
            route = Screen.Home.route,
            title = stringResource(R.string.home),
            selectedIcon = RhythmIcons.HomeFilled,
            unselectedIcon = RhythmIcons.Home,
            onClick = {
                navigateToTopLevel(Screen.Home.route)
            }
        ),
        LocalNavRailItem(
            route = libraryRoute,
            title = stringResource(R.string.library),
            selectedIcon = RhythmIcons.Navigation.Library,
            unselectedIcon = RhythmIcons.Navigation.LibraryOutlined,
            onClick = {
                navigateToTopLevel(libraryRoute)
            }
        ),
        LocalNavRailItem(
            route = Screen.RhythmStats.route,
            title = stringResource(R.string.localnavigation_stats),
            selectedIcon = MaterialSymbolIcon("auto_graph", filled = true),
            unselectedIcon = MaterialSymbolIcon("auto_graph"),
            onClick = {
                navigateToTopLevel(Screen.RhythmStats.route)
            }
        ),
        LocalNavRailItem(
            route = Screen.Search.route,
            title = stringResource(R.string.search),
            selectedIcon = RhythmIcons.SearchFilled,
            unselectedIcon = RhythmIcons.Search,
            onClick = {
                navigateToTopLevel(Screen.Search.route)
            }
        )
    )

    val settingsItem = LocalNavRailItem(
        route = Screen.Settings.route,
        title = stringResource(R.string.settings_backup_settings),
        selectedIcon = RhythmIcons.SettingsFilled,
        unselectedIcon = RhythmIcons.Settings,
        onClick = {
            navigateToTopLevel(Screen.Settings.route)
        }
    )

    if (isFloating) {
        val floatingItems = coreItems + settingsItem
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                .padding(start = 12.dp, top = 16.dp, bottom = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 3.dp,
                shadowElevation = 4.dp,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .wrapContentHeight()
                    .width(80.dp)
            ) {
                Column(
                    modifier = Modifier
                        .wrapContentHeight()
                        .padding(vertical = 16.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                ) {
                    floatingItems.forEach { item ->
                        val isSelected = when {
                            item.route == Screen.Home.route -> currentRoute == Screen.Home.route
                            item.route.substringBefore("?") == Screen.Library.route.substringBefore("?") -> currentRoute.startsWith("library")
                            item.route == Screen.Search.route -> currentRoute == Screen.Search.route
                            item.route == Screen.RhythmStats.route -> currentRoute == Screen.RhythmStats.route
                            item.route == Screen.Settings.route -> currentRoute == Screen.Settings.route
                            else -> false
                        }
                        LocalNavigationRailItemWithAnimation(
                            item = item,
                            isSelected = isSelected,
                            haptic = haptic,
                            context = context,
                            iconOnly = iconOnly
                        )
                    }
                }
            }
        }
    } else {
        val railContainerColor = MaterialTheme.colorScheme.surfaceContainer
        val railWidth = 84.dp

        Surface(
            color = railContainerColor,
            tonalElevation = 1.dp,
            shadowElevation = 0.dp,
            shape = RectangleShape,
            modifier = Modifier
                .fillMaxHeight()
                .width(railWidth)
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 16.dp, horizontal = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .wrapContentHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                ) {
                    coreItems.forEach { item ->
                        val isSelected = when {
                            item.route == Screen.Home.route -> currentRoute == Screen.Home.route
                            item.route.substringBefore("?") == Screen.Library.route.substringBefore("?") -> currentRoute.startsWith("library")
                            item.route == Screen.Search.route -> currentRoute == Screen.Search.route
                            item.route == Screen.RhythmStats.route -> currentRoute == Screen.RhythmStats.route
                            else -> false
                        }
                        LocalNavigationRailItemWithAnimation(
                            item = item,
                            isSelected = isSelected,
                            haptic = haptic,
                            context = context,
                            iconOnly = iconOnly
                        )
                    }
                }

                Box(
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    LocalNavigationRailItemWithAnimation(
                        item = settingsItem,
                        isSelected = currentRoute == Screen.Settings.route,
                        haptic = haptic,
                        context = context,
                        iconOnly = iconOnly
                    )
                }
            }
        }
    }
}

/**
 * Data class for local navigation rail items
 */
private data class LocalNavRailItem(
    val route: String,
    val title: String,
    val selectedIcon: MaterialSymbolIcon,
    val unselectedIcon: MaterialSymbolIcon,
    val onClick: () -> Unit
)

/**
 * Local navigation rail item with animated selection indicator and spring physics
 */
@Composable
private fun LocalNavigationRailItemWithAnimation(
    item: LocalNavRailItem,
    isSelected: Boolean,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    context: android.content.Context,
    iconOnly: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animatedScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.90f
            isSelected -> 1.02f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "scale_${item.title}"
    )

    val iconColor by animateColorAsState(
        targetValue = if (isSelected)
            MaterialTheme.colorScheme.onPrimaryContainer
        else
            MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "iconColor_${item.title}"
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected)
            MaterialTheme.colorScheme.onSurface
        else
            MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "textColor_${item.title}"
    )

    val pillWidth by animateDpAsState(
        targetValue = if (isSelected) 56.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "pillWidth_${item.title}"
    )

    Column(
        modifier = Modifier
            .width(76.dp)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                item.onClick()
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .height(32.dp)
                .width(56.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .width(pillWidth)
                        .height(32.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape
                        )
                )
            }

            Icon(
                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.title,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
        }

        if (!iconOnly) {
            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = item.title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(androidx.compose.animation.ExperimentalAnimationApi::class)
@Composable
fun androidx.compose.animation.AnimatedVisibilityScope.SlideUpCornerWrapper(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val cornerRadius by transition.animateDp(
        label = "slideUpCornerRadius",
        transitionSpec = { androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMedium) }
    ) { state ->
        if (state == androidx.compose.animation.EnterExitState.Visible) 0.dp else 32.dp
    }
    val bottomCornerRadius by transition.animateDp(
        label = "slideUpBottomCornerRadius",
        transitionSpec = { androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMedium) }
    ) { state ->
        if (state == androidx.compose.animation.EnterExitState.Visible) 0.dp else 28.dp
    }
    
    androidx.compose.material3.Surface(
        modifier = modifier
            .fillMaxSize()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius, bottomStart = bottomCornerRadius, bottomEnd = bottomCornerRadius)),
        color = androidx.compose.ui.graphics.Color.Transparent
    ) {
        content()
    }
}


@Composable
private fun FloatingNavSearchButton(
    context: android.content.Context,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    navController: androidx.navigation.NavHostController,
    height: androidx.compose.ui.unit.Dp
) {
    val searchInteractionSource = remember { MutableInteractionSource() }
    val isSearchPressed by searchInteractionSource.collectIsPressedAsState()
    val searchScale by animateFloatAsState(
        targetValue = if (isSearchPressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "search_scale"
    )

    FilledIconButton(
        onClick = {
            HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
            navController.navigate(Screen.Search.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        },
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        shape = rememberExpressiveShape("COOKIE_9"),
        interactionSource = searchInteractionSource,
        modifier = Modifier
            .size(height)
            .graphicsLayer {
                scaleX = searchScale
                scaleY = searchScale
            }
    ) {
        Icon(
            imageVector = RhythmIcons.Search,
            contentDescription = stringResource(R.string.cd_search),
            modifier = Modifier.size(25.dp)
        )
    }
}
