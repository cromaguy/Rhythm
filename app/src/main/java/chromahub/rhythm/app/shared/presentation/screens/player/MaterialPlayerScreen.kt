/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.player

import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.Icon

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import chromahub.rhythm.app.shared.presentation.components.player.PlayerArtworkColorPolicy
import chromahub.rhythm.app.shared.presentation.components.player.PlayerArtworkThemeTokens
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChange
import chromahub.rhythm.app.shared.presentation.components.player.FullPlayerCompositionPolicy
import chromahub.rhythm.app.shared.presentation.components.player.FullPlayerRuntimePolicy
import chromahub.rhythm.app.shared.presentation.components.player.MaterialControlsOrderBottomSheet
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonType
import chromahub.rhythm.app.shared.presentation.components.common.RhythmDetailActionButton
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import chromahub.rhythm.app.shared.presentation.components.common.horizontalEdgeBlend
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.SuggestionChip
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.core.net.toUri
import androidx.activity.result.IntentSenderRequest
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.core.graphics.get
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.PlaybackLocation
import chromahub.rhythm.app.shared.data.model.Playlist
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.network.CanvasArtwork
import chromahub.rhythm.app.shared.presentation.components.player.CanvasArtworkPlayer
import chromahub.rhythm.app.shared.presentation.components.common.WaveSlider
import chromahub.rhythm.app.shared.presentation.components.common.StyledProgressBar
import chromahub.rhythm.app.shared.presentation.components.common.ProgressStyle
import chromahub.rhythm.app.shared.presentation.components.common.ThumbStyle
import chromahub.rhythm.app.shared.presentation.components.common.M3CircularLoader
import chromahub.rhythm.app.shared.presentation.components.common.M3LinearLoader
import chromahub.rhythm.app.shared.presentation.components.common.FixedHeaderScreen
import chromahub.rhythm.app.shared.presentation.components.common.AutoScrollingTextOnDemand
import chromahub.rhythm.app.shared.presentation.components.player.PlayingEqIcon
import chromahub.rhythm.app.shared.presentation.components.common.ShimmerBox
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveButtonGroup
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveGroupButton
import chromahub.rhythm.app.shared.presentation.components.common.ButtonGroupStyle
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapeTarget
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShapeFor
import chromahub.rhythm.app.ui.theme.PlayerButtonColor
import chromahub.rhythm.app.util.ImageUtils
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.LyricsFileUtils
import chromahub.rhythm.app.util.LrcUtils
import chromahub.rhythm.app.util.SemanticLyrics
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import chromahub.rhythm.app.shared.presentation.components.common.NetworkOperationLoader
import android.view.animation.OvershootInterpolator
import chromahub.rhythm.app.shared.presentation.components.player.SleepTimerBottomSheetNew
import chromahub.rhythm.app.shared.presentation.components.lyrics.SyncedLyricsView
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import chromahub.rhythm.app.shared.presentation.components.player.formatDuration
import java.util.concurrent.TimeUnit
import chromahub.rhythm.app.shared.presentation.components.common.PlaybackBufferingLoader
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.ArtistChooserBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.QueueBottomSheet
import chromahub.rhythm.app.features.local.presentation.screens.LibraryTab
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.AddToPlaylistBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.LocalSongShareHandler
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.PlaybackBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongInfoBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.PlaybackQualityBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongShareRequest
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.shareSongAudioFile
import chromahub.rhythm.app.shared.presentation.screens.settings.AudioRoutingDialog
import chromahub.rhythm.app.infrastructure.service.MediaPlaybackService

import chromahub.rhythm.app.shared.presentation.components.lyrics.LyricsEditorBottomSheet
import chromahub.rhythm.app.shared.presentation.components.AudioQualityBadges
import chromahub.rhythm.app.util.MediaUtils
import chromahub.rhythm.app.util.windowScreenHeightDp
import chromahub.rhythm.app.util.windowScreenWidthDp
import java.util.Locale
import chromahub.rhythm.app.shared.data.model.Album
import chromahub.rhythm.app.shared.data.model.Artist
import chromahub.rhythm.app.shared.data.model.findAlbumForSong
import chromahub.rhythm.app.features.local.presentation.navigation.Screen
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.shared.presentation.components.lyrics.WordByWordLyricsView
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.ExtraControlBottomSheet
import chromahub.rhythm.app.shared.presentation.components.dialogs.PlaybackSpeedDialog
import chromahub.rhythm.app.shared.presentation.components.dialogs.PlaybackPitchDialog
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.PlaybackSpeedAndPitchBottomSheet
import androidx.navigation.NavController
import androidx.compose.ui.res.stringResource
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialPlayerScreen(
    song: Song?,
    isPlaying: Boolean,
    progress: () -> Float,
    location: PlaybackLocation?,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onBack: () -> Unit,
    onLocationClick: () -> Unit,
    onQueueClick: () -> Unit,
    appSettings: chromahub.rhythm.app.shared.data.model.AppSettings,
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    navController: NavController,
    modifier: Modifier = Modifier,
    canvasArtwork: CanvasArtwork? = null,
    canvasLoading: Boolean = false,
    queuePosition: Int = 1,
    queueTotal: Int = 1,
    onLyricsSeek: ((Long) -> Unit)? = null,
    locations: List<PlaybackLocation> = emptyList(),
    onLocationSelect: (PlaybackLocation) -> Unit = {},
    volume: Float = 0.7f,
    isMuted: Boolean = false,
    onVolumeChange: (Float) -> Unit = {},
    onToggleMute: () -> Unit = {},
    onMaxVolume: () -> Unit = {},
    onRefreshDevices: () -> Unit = {},
    onStopDeviceMonitoring: () -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onToggleRepeat: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    isShuffleEnabled: Boolean = false,
    repeatMode: Int = 0,
    isFavorite: Boolean = false,
    showLyrics: Boolean = true,
    onlineOnlyLyrics: Boolean = false,
    lyrics: chromahub.rhythm.app.shared.data.model.LyricsData? = null,
    isLoadingLyrics: Boolean = false,
    onRetryLyrics: () -> Unit = {},
    onEditLyrics: (String) -> Unit = {},
    onPickLyricsFile: () -> Unit = {},
    onSaveLyrics: (String, String) -> Unit = { _, _ -> },
    playlists: List<Playlist> = emptyList(),
    queue: List<Song> = emptyList(),
    onSongClick: (Song) -> Unit = {},
    onSongClickAtIndex: (Int) -> Unit = { _ -> },
    onRemoveFromQueueAtIndex: (Int) -> Unit = { _ -> },
    onMoveQueueItem: (Int, Int) -> Unit = { _, _ -> },
    onAddSongsToQueue: () -> Unit = {},
    onNavigateToLibrary: (LibraryTab) -> Unit = {},
    showAddToPlaylistSheet: Boolean = false,
    onAddToPlaylistSheetDismiss: () -> Unit = {},
    onAddSongToPlaylist: (Song, String) -> Unit = { _, _ -> },
    onCreatePlaylist: (String) -> Unit = { _ -> },
    onShowCreatePlaylistDialog: (Song?) -> Unit = {},
    onClearQueue: () -> Unit = {},
    isMediaLoading: Boolean = false,
    isSeeking: Boolean = false,
    onShowAlbumBottomSheet: () -> Unit = {},
    // Album and artist data for bottom sheets
    songs: List<Song> = emptyList(),
    albums: List<Album> = emptyList(),
    artists: List<Artist> = emptyList(),
    onPlayAlbumSongs: (List<Song>) -> Unit = {},
    onShuffleAlbumSongs: (List<Song>) -> Unit = {},
    onPlayArtistSongs: (List<Song>) -> Unit = {},
    onShuffleArtistSongs: (List<Song>) -> Unit = {},
    isStreamingMode: Boolean = false,
    onOpenFullScreenLyrics: () -> Unit = {},
    swipeToDismissEnabled: Boolean = true,
    expansionFraction: Float = 1f,
    expansionFractionProvider: () -> Float = { expansionFraction }
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Get AppSettings for volume control setting
    val appSettingsInstance = appSettings
    val useSystemVolume by appSettingsInstance.useSystemVolume.collectAsState()
    val stopPlaybackOnZeroVolume by appSettingsInstance.stopPlaybackOnZeroVolume.collectAsState()
    val appMode by appSettingsInstance.appMode.collectAsState()
    val groupByAlbumArtist by appSettingsInstance.groupByAlbumArtist.collectAsState()
    val artistSeparatorEnabled by appSettingsInstance.artistSeparatorEnabled.collectAsState()
    val artistSeparatorDelimiters by appSettingsInstance.artistSeparatorDelimiters.collectAsState()
    val useHoursFormat by appSettingsInstance.useHoursInTimeFormat.collectAsState()
    val showRemainingTime by appSettingsInstance.showRemainingTime.collectAsState()
    
    // Player customization settings
    val playerLyricsTransition by appSettingsInstance.playerLyricsTransition.collectAsState()
    val playerLyricsTextSize by appSettingsInstance.playerLyricsTextSize.collectAsState()
    val playerLyricsAlignment by appSettingsInstance.playerLyricsAlignment.collectAsState()
    val playerShowArtBelowLyrics by appSettingsInstance.playerShowArtBelowLyrics.collectAsState()
    val playerShowSeekButtons by appSettingsInstance.playerShowSeekButtons.collectAsState()
    val playerSeekIntervalSeconds by appSettingsInstance.playerSeekIntervalSeconds.collectAsState()
    val playerTextAlignment by appSettingsInstance.playerTextAlignment.collectAsState()
    val playerArtworkCornerRadius by appSettingsInstance.playerArtworkCornerRadius.collectAsState()
    val playerShowAudioQualityBadges by appSettingsInstance.playerShowAudioQualityBadges.collectAsState()
    val expressiveQualityBadgeAlwaysVisible by appSettingsInstance.expressiveQualityBadgeAlwaysVisible.collectAsState()
    var qualityBadgeRevealToken by remember { mutableIntStateOf(0) }
    val materialAmbientBackdropEnabled by appSettingsInstance.materialAmbientBackdropEnabled.collectAsState()
    val playerAmbientBackdropIntensity by appSettingsInstance.playerAmbientBackdropIntensity.collectAsState()
    val playerArtworkColorIgnoreTheme by appSettingsInstance.playerArtworkColorIgnoreTheme.collectAsState()
    val themeIntensity by appSettingsInstance.themeIntensity.collectAsState()

    val artworkThemeTokens by produceState<PlayerArtworkThemeTokens?>(
        initialValue = null,
        song?.artworkUri,
        isDarkTheme,
        playerArtworkColorIgnoreTheme,
        materialAmbientBackdropEnabled,
        themeIntensity
    ) {
        val artworkUri = song?.artworkUri
        if (artworkUri == null || (!playerArtworkColorIgnoreTheme && !materialAmbientBackdropEnabled)) {
            value = null
            return@produceState
        }
        value = PlayerArtworkColorPolicy.resolveArtworkThemeTokens(
            context = context,
            artworkUri = artworkUri,
            chosenDarkTheme = isDarkTheme,
            themeIntensity = themeIntensity
        )
    }

    val effectiveColorScheme = if (playerArtworkColorIgnoreTheme && artworkThemeTokens != null) {
        artworkThemeTokens!!.colorScheme
    } else {
        MaterialTheme.colorScheme
    }
    val playerBackgroundColor by animateColorAsState(
        targetValue = if (playerArtworkColorIgnoreTheme && artworkThemeTokens != null) {
            effectiveColorScheme.surfaceContainerLow
        } else {
            BottomSheetDefaults.ContainerColor
        },
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "materialPlayerBackgroundColor"
    )
    val ambientArtworkColor = if (playerArtworkColorIgnoreTheme) {
        artworkThemeTokens?.averageColor
    } else {
        effectiveColorScheme.primary
    }
    val tapLyricsToFullScreen by appSettingsInstance.tapLyricsToFullScreen.collectAsState()
    val onTapLyricsView = if (tapLyricsToFullScreen) onOpenFullScreenLyrics else null
    
    // Expressive shape for player artwork display
    val playerArtworkShape = rememberExpressiveShapeFor(
        ExpressiveShapeTarget.PLAYER_ART,
        RoundedCornerShape(28.dp)
    )
    
    // Progress bar customization settings
    val playerProgressStyle by appSettingsInstance.playerProgressStyle.collectAsState()
    val playerProgressThumbStyle by appSettingsInstance.playerProgressThumbStyle.collectAsState()
    val playerProgressThumbRotate by appSettingsInstance.playerProgressThumbRotate.collectAsState()
    
    // Enhanced seeking settings
    val enhancedSeekingEnabled by appSettingsInstance.enhancedSeekingEnabled.collectAsState()
    val showLyricsTranslation by appSettingsInstance.showLyricsTranslation.collectAsState()
    val showLyricsRomanization by appSettingsInstance.showLyricsRomanization.collectAsState()
    val keepScreenOnLyrics by appSettingsInstance.keepScreenOnLyrics.collectAsState()
    val forcePlayerCompactMode by appSettingsInstance.forcePlayerCompactMode.collectAsState()
    
    // Enhanced seeking state - shows preview during scrubbing
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(0f) }
    val resolvedDurationMs by musicViewModel.duration.collectAsState()
    
    // Gesture settings
    val gesturePlayerSwipeDismiss by appSettingsInstance.gesturePlayerSwipeDismiss.collectAsState()
    val gesturePlayerSwipeTracks by appSettingsInstance.gesturePlayerSwipeTracks.collectAsState()
    val gestureArtworkDoubleTap by appSettingsInstance.gestureArtworkDoubleTap.collectAsState()
    val gestureArtworkSingleTap by appSettingsInstance.gestureArtworkSingleTap.collectAsState()

    // Helper function to split artist names
    val splitArtistNames: (String) -> List<String> = remember(artistSeparatorDelimiters, artistSeparatorEnabled) {
        { artistName ->
            chromahub.rhythm.app.util.ArtistSeparator.splitArtistNames(
                artistName = artistName,
                delimiters = artistSeparatorDelimiters,
                enabled = artistSeparatorEnabled
            )
        }
    }

    val resolveAlbumForSong: (Song) -> Album? = remember(albums) {
        { targetSong ->
            albums.findAlbumForSong(targetSong)
        }
    }

    // System volume state
    var systemVolume by remember { mutableFloatStateOf(0.5f) }
    var wasPausedByZeroVolume by remember { mutableStateOf(false) }

    // Monitor system volume changes using ContentObserver instead of polling
    LaunchedEffect(useSystemVolume) {
        if (useSystemVolume) {
            // Safety net: ensure app (ExoPlayer) volume is full when system volume mode is active.
            // setUseSystemVolumeMode() already does this, but guard against cold-start or direct
            // AppSettings toggle paths that bypass the ViewModel.
            musicViewModel.setVolume(1f)

            val audioManager =
                context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
            // Get initial volume
            val maxVolume = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
            val currentVolume = audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
            systemVolume = if (maxVolume > 0) currentVolume.toFloat() / maxVolume.toFloat() else 0f

            // Use ContentObserver to react to volume changes without polling
            val volumeObserver = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    val cv = audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
                    val mv = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
                    systemVolume = if (mv > 0) cv.toFloat() / mv.toFloat() else 0f
                }
            }
            context.contentResolver.registerContentObserver(
                android.provider.Settings.System.CONTENT_URI,
                true,
                volumeObserver
            )

            // Unregister when effect leaves composition
            try { kotlinx.coroutines.awaitCancellation() } finally {
                context.contentResolver.unregisterContentObserver(volumeObserver)
            }
        }
    }


    // Auto-resume: when system volume rises back above 0 after a zero-volume pause, resume playback.
    // NOTE: Pausing + dialog trigger are now handled in MediaPlaybackService.volumeChangeReceiver
    //       (via checkAndPauseOnZeroSystemVolume) so they work from any screen, not just the player.
    LaunchedEffect(systemVolume, isPlaying) {
        if (useSystemVolume && stopPlaybackOnZeroVolume) {
            if (systemVolume > 0f && !isPlaying && wasPausedByZeroVolume) {
                onPlayPause()
                wasPausedByZeroVolume = false
            } else if (systemVolume == 0f && isPlaying) {
                // Service will pause; track that we were playing so auto-resume can fire
                wasPausedByZeroVolume = true
            }
        }
    }

    // Calculate screen dimensions
    val screenHeight = with(density) { windowScreenHeightDp().dp.toPx() }
    val screenWidth = with(density) { windowScreenWidthDp().dp.toPx() }

    // Enhanced screen size detection for better responsiveness
    val isCompactHeight = forcePlayerCompactMode || windowScreenHeightDp() < 600
    val isLargeHeight = windowScreenHeightDp() > 800
    val isTablet = windowScreenWidthDp() >= 600 // Tablet detection
    val isLandscapeTablet = isTablet && windowScreenWidthDp() > windowScreenHeightDp()
    val isTwoPaneLandscape = isLandscapeTablet || (windowScreenWidthDp() > windowScreenHeightDp() && windowScreenWidthDp() >= 500)
    val isExtraSmallWidth = windowScreenWidthDp() < 360 // Extra small width (< 360dp)
    val isCompactWidth = forcePlayerCompactMode || windowScreenWidthDp() < 400 // Compact width (< 400dp)
    val isMidWidth = windowScreenWidthDp() in 400..499 // Mid-range width (400-499dp)
    
    // Bottom sheet states
    var showSleepTimerBottomSheet by remember { mutableStateOf(false) }
    var showLyricsEditorDialog by remember { mutableStateOf(false) }
    var showPlaybackSpeedDialog by remember { mutableStateOf(false) }
    var showPlaybackPitchDialog by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    
    // Sleep timer state from ViewModel
    val sleepTimerActive by musicViewModel.sleepTimerActive.collectAsState()
    val sleepTimerRemainingSeconds by musicViewModel.sleepTimerRemainingSeconds.collectAsState()
    
    // Playback speed/pitch state from ViewModel
    val playbackSpeed by musicViewModel.playbackSpeed.collectAsState()
    val playbackPitch by musicViewModel.playbackPitch.collectAsState()
    
    // Equalizer state from ViewModel
    val equalizerEnabled by musicViewModel.equalizerEnabled.collectAsState()
    
    val songShareHandler = LocalSongShareHandler.current
    val shareSong: () -> Unit = {
        song?.let { currentSong ->
            val posMs = (progress().coerceIn(0f, 1f) * currentSong.duration).toLong()
            val request = SongShareRequest(
                song = currentSong,
                lyrics = lyrics,
                currentPositionMs = posMs
            )
            if (songShareHandler != null) {
                songShareHandler(request)
            } else {
                shareSongAudioFile(context, currentSong)
            }
        }
    }
    
    val materialTopActionOrder by appSettings.materialTopActions.collectAsState()
    val materialHiddenTopActions by appSettings.materialHiddenTopActions.collectAsState()
    val materialMoveControlsUp by appSettings.materialMoveControlsUp.collectAsState()
    val gesturePlayerSwipeUpQueue by appSettingsInstance.gesturePlayerSwipeUpQueue.collectAsState()
    val orderedTopActions = remember(materialTopActionOrder, materialHiddenTopActions) {
        MaterialPlayerControlsPolicy.resolveBarActionIds(
            order = materialTopActionOrder,
            hidden = materialHiddenTopActions
        )
    }
    var showMaterialControlsOrderSheet by remember { mutableStateOf(false) }
    
    // Pending write request for metadata editing (Android 11+)
    val pendingWriteRequest by musicViewModel.pendingWriteRequest.collectAsState()
    var pendingMetadataEditCompleteCallback by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
    
    // Write permission launcher for Android 11+ metadata editing
    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            if (musicViewModel.pendingBatchWriteRequest.value != null) {
                musicViewModel.completeBatchMetadataWriteAfterPermission(
                    onSuccess = {
                        Toast.makeText(context, R.string.localnavigation_metadata_saved_successfully, Toast.LENGTH_SHORT).show()
                    },
                    onError = { errorMessage ->
                        Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                    }
                )
            } else {
                musicViewModel.completeMetadataWriteAfterPermission(
                    onSuccess = {
                        Toast.makeText(context, R.string.localnavigation_metadata_saved_successfully, Toast.LENGTH_SHORT).show()
                        pendingMetadataEditCompleteCallback?.invoke(true)
                        pendingMetadataEditCompleteCallback = null
                    },
                    onError = { errorMessage ->
                        Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                        pendingMetadataEditCompleteCallback?.invoke(false)
                        pendingMetadataEditCompleteCallback = null
                    }
                )
            }
        } else {
            if (musicViewModel.pendingBatchWriteRequest.value != null) {
                musicViewModel.cancelPendingBatchMetadataWrite()
            } else {
                musicViewModel.cancelPendingMetadataWrite()
                pendingMetadataEditCompleteCallback?.invoke(false)
                pendingMetadataEditCompleteCallback = null
            }
            Toast.makeText(context, R.string.localnavigation_permission_denied_changes_saved, Toast.LENGTH_LONG).show()
        }
    }
    
    // Write permission launcher for Android 11+ lyrics embedding
    val lyricsWritePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            musicViewModel.completeLyricsWriteAfterPermission(
                onSuccess = {
                    // Toast already shown by ViewModel
                },
                onError = { errorMessage ->
                    Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                }
            )
        } else {
            musicViewModel.cancelPendingLyricsWrite()
            Toast.makeText(context, R.string.materialplayerscreen_permission_denied_could_not, Toast.LENGTH_LONG).show()
        }
    }
    
    // File picker launcher for loading lyrics directly
    val loadLyricsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        LyricsFileUtils.loadLyricsFromUri(context, selectedUri)
                    }

                    if (result.lyrics != null) {
                        musicViewModel.saveEditedLyrics(result.lyrics)
                        showLyricsEditorDialog = true
                        Toast.makeText(context, R.string.lyrics_loaded_success, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(
                            context,
                            result.errorMessage ?: "Error loading lyrics file",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } catch (e: Exception) {
                    Log.e("MaterialPlayerScreen", "Error loading lyrics file", e)
                    Toast.makeText(context, context.getString(R.string.error_loading_lyrics, e.message ?: ""), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Allow lyrics files that may be exposed with generic or custom document MIME types.
    val lyricsOpenMimeTypes = arrayOf(
        "text/plain",
        "text/*",
        "text/x-lrc",
        "application/x-lrc",
        "application/octet-stream",
        "*/*"
    )

    // Dynamic sizing based on screen dimensions - used for artwork responsiveness
    val albumArtFraction = when {
        isCompactHeight -> 0.78f
        isExtraSmallWidth -> 0.90f
        isCompactWidth -> 0.92f
        isLargeHeight -> 1.0f
        else -> 0.95f
    }

    // Toggle between album art and lyrics with improved state management
    // Made lyrics view state persistent across song changes
    var showLyricsView by remember { mutableStateOf(false) }
    val lyricsActive = showLyrics && showLyricsView

    // Reset lyrics view when lyrics are disabled
    LaunchedEffect(showLyrics) {
        if (!showLyrics && showLyricsView) {
            showLyricsView = false
        }
    }

    val autoFetchArtwork by appSettings.autoFetchArtwork.collectAsState()
    val artworkValidation = rememberArtworkValidation(song?.artworkUri, context)
    var isAutoFetchingMissingArtwork by remember { mutableStateOf(false) }
    var fetchedAutoArtworkUriStr by remember { mutableStateOf<String?>(null) }
    var showAutoFetchEmbedDialog by remember { mutableStateOf(false) }
    var pendingAutoFetchSong by remember { mutableStateOf<Song?>(null) }
    val autoFetchPromptedSongIds = remember { mutableStateOf<Set<String>>(emptySet()) }
    var lastNoArtworkToastTime by remember { mutableLongStateOf(0L) }

    // Auto-fetch in both modes, but only after validation confirms the song has no
    // artwork (null = still checking). Each song is prompted at most once per session.
    LaunchedEffect(song?.id, autoFetchArtwork, artworkValidation) {
        val currentSong = song
        val alreadyPrompted = currentSong != null && currentSong.id in autoFetchPromptedSongIds.value
        if (autoFetchArtwork && currentSong != null && artworkValidation == false && !isAutoFetchingMissingArtwork && !alreadyPrompted) {
            autoFetchPromptedSongIds.value = autoFetchPromptedSongIds.value + currentSong.id
            isAutoFetchingMissingArtwork = true
            musicViewModel.autoFetchArtworkForSong(currentSong) { success, uriStr ->
                isAutoFetchingMissingArtwork = false
                if (success && uriStr != null) {
                    if (isStreamingMode) {
                        // Go mode: no file to embed — apply to the in-memory song (session-only).
                        if (song.id == currentSong.id) {
                            val artUri = uriStr.toUri()
                            musicViewModel.updateCurrentSongMetadata(currentSong.copy(artworkUri = artUri))
                            Toast.makeText(
                                context,
                                context.getString(R.string.expressiveplayerscreen_artwork_applied),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        pendingAutoFetchSong = currentSong
                        fetchedAutoArtworkUriStr = uriStr
                        showAutoFetchEmbedDialog = true
                    }
                } else {
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (now - lastNoArtworkToastTime > 5000) {
                        lastNoArtworkToastTime = now
                        Toast.makeText(
                            context,
                            context.getString(R.string.expressiveplayerscreen_no_artwork_found),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    // Keep screen awake while lyrics are visible
    val shouldKeepScreenOn = keepScreenOnLyrics && lyricsActive
    val activity = context as? android.app.Activity
    DisposableEffect(shouldKeepScreenOn) {
        if (shouldKeepScreenOn && activity != null) {
            activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Bottom sheet states
    val queueSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    val addToPlaylistSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    val deviceOutputSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    var showQueueSheet by remember { mutableStateOf(false) }
    var showDeviceOutputSheet by remember { mutableStateOf(false) }
    var showSongInfoSheet by remember { mutableStateOf(false) }
    var showPlaybackQualitySheet by remember { mutableStateOf(false) }
    var showAudioRoutingDialog by remember { mutableStateOf(false) }
    val currentPlaybackQuality by (musicViewModel.currentPlaybackQuality).collectAsState()
    var candidateArtists by remember { mutableStateOf<List<Artist>>(emptyList()) }
    var showArtistChooserSheet by remember { mutableStateOf(false) }

    val openArtistForSong: (Song) -> Unit = { currentSong ->
        val artistNames = splitArtistNames(currentSong.artist)

        if (artistNames.size <= 1) {
            val artistName = artistNames.firstOrNull()?.trim() ?: currentSong.artist.trim()
            val playerInStack = try {
                navController.getBackStackEntry(Screen.Player.route)
                true
            } catch (_: IllegalArgumentException) {
                false
            }
            if (playerInStack) {
                navController.popBackStack(Screen.Player.route, inclusive = true)
            }
            try {
                if (isStreamingMode) {
                    val serviceId = currentSong.id.substringBefore("::", "JELLYFIN")
                    val artistId = "$serviceId::artist::$artistName"
                    navController.navigate("streaming_artist/${android.net.Uri.encode(artistId)}?artistName=${android.net.Uri.encode(artistName)}") {
                        launchSingleTop = true
                    }
                } else {
                    navController.navigate(Screen.ArtistDetail.createRoute(artistName))
                }
            } catch (e: Exception) {
                Log.e("MaterialPlayerScreen", "Failed to navigate to artist detail", e)
            }
        } else {
            candidateArtists = artistNames.map { name ->
                artists.firstOrNull { it.name.trim().equals(name.trim(), ignoreCase = true) }
                    ?: Artist(id = name.trim(), name = name.trim())
            }
            showArtistChooserSheet = true
        }
    }
    
    val navigateToAlbum: (String, String) -> Unit = { id, title ->
        val playerInStack = try {
            navController.getBackStackEntry(Screen.Player.route)
            true
        } catch (_: IllegalArgumentException) {
            false
        }
        if (playerInStack) {
            navController.popBackStack(Screen.Player.route, inclusive = true)
        }
        if (isStreamingMode) {
            try {
                navController.navigate("streaming_album/${android.net.Uri.encode(id)}?albumName=${android.net.Uri.encode(title)}") {
                    launchSingleTop = true
                }
            } catch (e: Exception) {
                Log.e("MaterialPlayerScreen", "Failed to navigate to streaming album", e)
            }
        } else {
            try {
                navController.navigate(Screen.AlbumDetail.createRoute(id, title))
            } catch (e: Exception) {
                Log.e("MaterialPlayerScreen", "Failed to navigate to album detail", e)
            }
        }
    }
    var showCompactChipsSheet by remember { mutableStateOf(false) }
    var selectedSongForPlaylist by remember { mutableStateOf<Song?>(null) }
    var showAddToPlaylistSheetInternal by remember { mutableStateOf(false) }

    // AutoEQ Suggestion Dialog state
    var showAutoEQSuggestion by remember { mutableStateOf(false) }
    var detectedDevice by remember { mutableStateOf<chromahub.rhythm.app.shared.data.model.UserAudioDevice?>(null) }
    var showDeviceConfig by remember { mutableStateOf(false) }

    // State for showing loader in play/pause button
    var showLoaderInPlayPauseButton by remember { mutableStateOf(false) }
    
    // Show loader only when media is loading or seeking
    LaunchedEffect(isMediaLoading, isSeeking) {
        showLoaderInPlayPauseButton = isMediaLoading || isSeeking
    }

    val showPlayerControls = true

    val materialAutoHideLyricsControls by appSettingsInstance.materialAutoHideLyricsControls.collectAsState()
    val allowAutoHideLyricsControls = materialAutoHideLyricsControls && !isTablet && !isTwoPaneLandscape
    var lyricsFocusControlsVisible by remember { mutableStateOf(true) }
    var lastLyricsInteractionTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var suppressNextLyricsTap by remember { mutableStateOf(false) }

    fun revealLyricsControls() {
        lyricsFocusControlsVisible = true
        lastLyricsInteractionTime = System.currentTimeMillis()
    }

    LaunchedEffect(lyricsActive, lyricsFocusControlsVisible, lastLyricsInteractionTime, allowAutoHideLyricsControls) {
        if (lyricsActive && allowAutoHideLyricsControls && lyricsFocusControlsVisible) {
            delay(5000L)
            lyricsFocusControlsVisible = false
        } else if (!lyricsActive || !allowAutoHideLyricsControls) {
            lyricsFocusControlsVisible = true
            suppressNextLyricsTap = false
        }
    }

    val isSheetPastHalf by remember(expansionFractionProvider, swipeToDismissEnabled) {
        derivedStateOf { swipeToDismissEnabled || expansionFractionProvider() >= 0.5f }
    }
    LaunchedEffect(isSheetPastHalf, lyricsActive) {
        if (isSheetPastHalf || !lyricsActive) {
            revealLyricsControls()
        }
    }

    val showSecondaryLyricsChrome = !lyricsActive || !allowAutoHideLyricsControls || lyricsFocusControlsVisible
    val lyricsNestedScrollConnection = remember(lyricsActive, allowAutoHideLyricsControls) {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: androidx.compose.ui.geometry.Offset,
                source: NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                if (lyricsActive && allowAutoHideLyricsControls) {
                    revealLyricsControls()
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }

    val isPlayerActive by remember(swipeToDismissEnabled, expansionFractionProvider) {
        derivedStateOf { swipeToDismissEnabled || expansionFractionProvider() > 0.5f }
    }
    val isStatusLight = effectiveColorScheme.surfaceContainerLow.luminance() > 0.5f
    DisposableEffect(activity, isPlayerActive, isStatusLight, isDarkTheme) {
        val window = activity?.window
        val decorView = window?.decorView
        if (window != null && decorView != null && isPlayerActive) {
            val insetsController = WindowCompat.getInsetsController(window, decorView)
            insetsController.isAppearanceLightStatusBars = isStatusLight
        }
        onDispose {
            if (window != null && decorView != null) {
                val insetsController = WindowCompat.getInsetsController(window, decorView)
                insetsController.isAppearanceLightStatusBars = !isDarkTheme
            }
        }
    }

    val isSheetFullyExtended by remember(expansionFractionProvider, swipeToDismissEnabled) {
        derivedStateOf { swipeToDismissEnabled || expansionFractionProvider() >= 0.96f }
    }
    val runDynamicAmbientBlur = FullPlayerRuntimePolicy.shouldRunAmbientEffects(
        backdropEnabled = materialAmbientBackdropEnabled,
        isSheetVisible = isSheetFullyExtended,
        swipeToDismissEnabled = swipeToDismissEnabled
    )
    val backdropBlurAlphaAnim = remember {
        androidx.compose.animation.core.Animatable(if (swipeToDismissEnabled) 1f else 0f)
    }
    LaunchedEffect(runDynamicAmbientBlur) {
        backdropBlurAlphaAnim.animateTo(
            targetValue = if (runDynamicAmbientBlur) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (runDynamicAmbientBlur) 420 else 160,
                easing = FastOutSlowInEasing
            )
        )
    }

    val entranceSpec = remember { tween<Float>(durationMillis = 950, easing = LinearEasing) }
    val entranceAnim = remember { androidx.compose.animation.core.Animatable(0f) }
    if (swipeToDismissEnabled) {
        LaunchedEffect(Unit) {
            entranceAnim.animateTo(1f, animationSpec = entranceSpec)
        }
    } else {
        LaunchedEffect(isSheetPastHalf) {
            if (isSheetPastHalf) {
                delay(100)
                entranceAnim.animateTo(1f, animationSpec = entranceSpec)
            } else {
                entranceAnim.animateTo(
                    0f,
                    animationSpec = tween(durationMillis = 320, easing = LinearEasing)
                )
            }
        }
    }
    val localEntranceProvider: () -> Float = if (swipeToDismissEnabled) {
        { entranceAnim.value }
    } else {
        { minOf(expansionFractionProvider(), entranceAnim.value) }
    }
    
    // Swipe to dismiss gesture state - enhanced for mini player-like transition
    var swipeOffsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isSwipeDismissing by remember { mutableStateOf(false) }
    val dismissTargetOffset = screenHeight * 1.18f
    
    val animatedSwipeOffset by animateFloatAsState(
        targetValue = swipeOffsetY,
        animationSpec = if (isDragging) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        } else if (isSwipeDismissing) {
            tween(durationMillis = 220, easing = EaseInOut)
        } else {
            spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessLow
            )
        },
        label = "swipeOffset"
    )
    
    // Calculate swipe-based transformations for mini-player-like effect (moved to graphicsLayer to prevent recomposition loops)
    val swipeDismissThreshold = screenHeight * 0.16f
    
    // Derived states for visibility to prevent recomposition loops
    val showSwipeIndicator by remember { derivedStateOf { swipeOffsetY > 16f } }
    val isPastThreshold by remember { derivedStateOf { swipeOffsetY > swipeDismissThreshold } }

    // Calculate current and total time
    val totalTimeMs = song?.duration?.takeIf { it > 0 } ?: resolvedDurationMs.takeIf { it > 0 } ?: 0L
    val progressValue = progress().coerceIn(0f, 1f)
    val currentTimeMs = (totalTimeMs * progressValue).toLong()
    val canSeek = totalTimeMs > 0
    
    // Calculate scrub preview time when enhanced seeking is active
    val scrubTimeMs = (totalTimeMs * scrubProgress).toLong()

    // Format current and total time directly to ensure perfect sync
    val currentSeconds = currentTimeMs / 1000
    val totalSeconds = totalTimeMs / 1000
    val remainingSeconds = (totalSeconds - currentSeconds).coerceAtLeast(0L)

    val currentTimeFormatted = remember(currentSeconds, useHoursFormat) {
        formatDuration(currentSeconds * 1000, useHoursFormat)
    }
    val totalTimeFormatted = if (showRemainingTime) {
        remember(remainingSeconds, useHoursFormat) {
            "-" + formatDuration(remainingSeconds * 1000, useHoursFormat)
        }
    } else {
        remember(totalTimeMs, useHoursFormat) {
            formatDuration(totalSeconds * 1000, useHoursFormat)
        }
    }
    val scrubTimeFormatted = formatDuration(scrubTimeMs, useHoursFormat)

    // Track queue navigation direction synchronously so AnimatedContent receives the updated direction on frame 1.
    val prevQueuePosRef = remember { intArrayOf(queuePosition) }
    val prevTrackIdRef = remember { arrayOf<String?>(song?.id) }
    val pendingTrackDirectionRef = remember { intArrayOf(0) }
    val queueDirection = remember(song?.id) {
        val prevId = prevTrackIdRef[0]
        val prevPos = prevQueuePosRef[0]
        val pending = pendingTrackDirectionRef[0]
        val resolved = if (song != null && prevId != null && song.id != prevId) {
            MaterialPlayerControlsPolicy.resolveQueueNavigationDirection(
                currentPosition = queuePosition,
                previousPosition = prevPos,
                queueTotal = queueTotal,
                explicitDirection = pending
            )
        } else {
            1
        }
        pendingTrackDirectionRef[0] = 0
        prevTrackIdRef[0] = song?.id
        prevQueuePosRef[0] = queuePosition
        resolved
    }
    SideEffect {
        prevQueuePosRef[0] = queuePosition
        prevTrackIdRef[0] = song?.id
    }

    val triggerNextTrack: () -> Unit = {
        pendingTrackDirectionRef[0] = 1
        onSkipNext()
    }
    val triggerPreviousTrack: () -> Unit = {
        pendingTrackDirectionRef[0] = -1
        onSkipPrevious()
    }

    // Start device monitoring when player screen is shown and stop when closed
    LaunchedEffect(Unit) {
        onRefreshDevices()
    }
    
    // Device detection and AutoEQ suggestion
    LaunchedEffect(location) {
        if (location != null && location.id != "speaker") {
            // Try to match with saved user devices
            val matchedDevice = musicViewModel.findMatchingUserDevice(location.name)
            val activeDevice = musicViewModel.getActiveAudioDevice()
            
            if (matchedDevice != null && musicViewModel.shouldShowAutoEQSuggestion(matchedDevice.id)) {
                // Check if this device is already active with profile applied
                val isAlreadyActive = activeDevice?.id == matchedDevice.id && 
                                     matchedDevice.autoEQProfileName != null
                
                // Show popup only if:
                // 1. Device has NO preset configured (needs configuration), OR
                // 2. Device has preset but is NOT currently active (needs to be applied)
                if (!isAlreadyActive) {
                    detectedDevice = matchedDevice
                    showAutoEQSuggestion = true
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopDeviceMonitoring()
        }
    }

    // Find which playlist the current song belongs to
    val songPlaylist = remember(song, playlists) {
        if (song == null) null
        else playlists.find { playlist ->
            playlist.songs.any { it.id == song.id }
        }
    }

    // Show bottom sheets if needed
    if (showQueueSheet && song != null) {
        QueueBottomSheet(
            currentSong = song,
            queue = queue,
            currentQueueIndex = queuePosition - 1,
            isShuffleEnabled = isShuffleEnabled,
            repeatMode = repeatMode,
            onSongClick = { selectedSong ->
                onSongClick(selectedSong)
                showQueueSheet = false
            },
            onSongClickAtIndex = { index ->
                onSongClickAtIndex(index)
                showQueueSheet = false
            },
            onDismiss = { showQueueSheet = false },
            onRemoveSongAtIndex = { indexToRemove ->
                onRemoveFromQueueAtIndex(indexToRemove)
            },
            onMoveQueueItem = { fromIndex, toIndex ->
                onMoveQueueItem(fromIndex, toIndex)
            },
            onAddSongsClick = {
                showQueueSheet = false
                onNavigateToLibrary(LibraryTab.SONGS)
            },
            onClearQueue = {
                onClearQueue()
            },
            onToggleShuffle = onToggleShuffle,
            onToggleRepeat = onToggleRepeat,
            sheetState = queueSheetState
        )
    }

    if ((showAddToPlaylistSheet || showAddToPlaylistSheetInternal) && (selectedSongForPlaylist ?: song) != null) {
        AddToPlaylistBottomSheet(
            song = selectedSongForPlaylist ?: song!!,
            playlists = playlists,
            onDismissRequest = {
                if (showAddToPlaylistSheetInternal) {
                    showAddToPlaylistSheetInternal = false
                    selectedSongForPlaylist = null
                } else {
                    onAddToPlaylistSheetDismiss()
                }
            },
            onAddToPlaylist = { playlist ->
                onAddSongToPlaylist(selectedSongForPlaylist ?: song!!, playlist.id)
                if (showAddToPlaylistSheetInternal) {
                    showAddToPlaylistSheetInternal = false
                    selectedSongForPlaylist = null
                } else {
                    onAddToPlaylistSheetDismiss()
                }
            },
            onCreateNewPlaylist = {
                val songForDialog = selectedSongForPlaylist ?: song
                if (showAddToPlaylistSheetInternal) {
                    showAddToPlaylistSheetInternal = false
                    selectedSongForPlaylist = null
                } else {
                    onAddToPlaylistSheetDismiss()
                }
                onShowCreatePlaylistDialog(songForDialog)
            },
            sheetState = addToPlaylistSheetState
        )
    }

    // Device Output Bottom Sheet
    if (showDeviceOutputSheet) {
        LaunchedEffect(showDeviceOutputSheet) {
            if (showDeviceOutputSheet) {
                onRefreshDevices()
            }
        }

        PlaybackBottomSheet(
            locations = locations,
            currentLocation = location,
            volume = volume,
            musicViewModel = musicViewModel,
            onLocationSelect = {
                onLocationSelect(it)
                showDeviceOutputSheet = false
            },
            onVolumeChange = onVolumeChange,
            onRefreshDevices = onRefreshDevices,
            onDismiss = {
                showDeviceOutputSheet = false
                onStopDeviceMonitoring()
            },
            appSettings = appSettings,
            onNavigateToSettings = {
                showDeviceOutputSheet = false
                try {
                    navController.navigate(Screen.TunerPlayback.route)
                } catch (e: Exception) {
                    Log.e("MaterialPlayerScreen", "Failed to navigate to playback settings", e)
                }
            },
            onNavigateToGoMode = if (appMode == "STREAMING") {
                {
                    showDeviceOutputSheet = false
                    try {
                        navController.navigate("streaming_go_settings")
                    } catch (e: Exception) {
                        Log.e("MaterialPlayerScreen", "Failed to navigate to go settings", e)
                    }
                }
            } else {
                null
            },
            onNavigateToEqualizer = {
                showDeviceOutputSheet = false
                try {
                    navController.navigate(Screen.Equalizer.route)
                } catch (e: Exception) {
                    Log.e("MaterialPlayerScreen", "Failed to navigate to equalizer", e)
                }
            },
            sheetState = deviceOutputSheetState
        )
    }

    // Song Info Bottom Sheet
    if (showSongInfoSheet && song != null) {
        SongInfoBottomSheet(
            song = song,
            onDismiss = { showSongInfoSheet = false },
            appSettings = appSettings,
            isStreamingMode = isStreamingMode,
            onEditSong = { title, artist, album, genre, year, trackNumber, artworkUri, removeArtwork, albumArtist, composer, discNumber, onComplete ->
                pendingMetadataEditCompleteCallback = onComplete
                try {
                    // Use the ViewModel's new metadata saving function
                    musicViewModel.saveMetadataChanges(
                        song = song,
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
                                Toast.makeText(context, R.string.localnavigation_metadata_saved_successfully_to, Toast.LENGTH_SHORT).show()
                            } else {
                                // Don't show error here - permission request will be triggered
                            }
                            pendingMetadataEditCompleteCallback?.invoke(true)
                            pendingMetadataEditCompleteCallback = null
                        },
                        onError = { errorMessage ->
                            // Show detailed error message
                            Toast.makeText(
                                context, 
                                errorMessage, 
                                Toast.LENGTH_LONG
                            ).show()
                            pendingMetadataEditCompleteCallback?.invoke(false)
                            pendingMetadataEditCompleteCallback = null
                        },
                        onPermissionRequired = { pendingRequest ->
                            // Launch the system permission dialog for Android 11+
                            try {
                                val intentSenderRequest = androidx.activity.result.IntentSenderRequest.Builder(
                                    pendingRequest.intentSender
                                ).build()
                                writePermissionLauncher.launch(intentSenderRequest)
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    "Failed to request permission: ${e.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                                musicViewModel.cancelPendingMetadataWrite()
                                pendingMetadataEditCompleteCallback?.invoke(false)
                                pendingMetadataEditCompleteCallback = null
                            }
                        }
                    )
                } catch (e: Exception) {
                    // Show generic error message for unexpected exceptions
                    Toast.makeText(
                        context, 
                        "Unexpected error: ${e.message}", 
                        Toast.LENGTH_LONG
                    ).show()
                    pendingMetadataEditCompleteCallback?.invoke(false)
                    pendingMetadataEditCompleteCallback = null
                    
                    // Log additional debug info
                    android.util.Log.w("MaterialPlayerScreen", "Metadata update failed for song: ${song.title}", e)
                }
            },
            onShowLyricsEditor = { showLyricsEditorDialog = true }
        )
    }


    if (showArtistChooserSheet && candidateArtists.isNotEmpty()) {
        ArtistChooserBottomSheet(
            candidateArtists = candidateArtists,
            onDismiss = { showArtistChooserSheet = false },
            onArtistSelected = { artist ->
                showArtistChooserSheet = false
                val playerInStack = try {
                    navController.getBackStackEntry(Screen.Player.route)
                    true
                } catch (_: IllegalArgumentException) {
                    false
                }
                if (playerInStack) {
                    navController.popBackStack(Screen.Player.route, inclusive = true)
                }
                try {
                    if (isStreamingMode) {
                        navController.navigate("streaming_artist/${android.net.Uri.encode(artist.id)}?artistName=${android.net.Uri.encode(artist.name)}") {
                            launchSingleTop = true
                        }
                    } else {
                        navController.navigate(Screen.ArtistDetail.createRoute(artist.name))
                    }
                } catch (e: Exception) {
                    Log.e("MaterialPlayerScreen", "Failed to navigate to artist detail", e)
                }
            },
            haptic = haptic
        )
    }

    val openCurrentSongAlbum: () -> Unit = {
        song?.let { currentSong ->
            val albumForSong = resolveAlbumForSong(currentSong)
            if (albumForSong != null) {
                navigateToAlbum(albumForSong.id, albumForSong.title)
            } else {
                val fallbackAlbumId = currentSong.albumId.takeIf { it.isNotBlank() }
                    ?: if (isStreamingMode) {
                        val serviceId = currentSong.id.substringBefore("::", "JELLYFIN")
                        "$serviceId::album::${currentSong.artist}::${currentSong.album}"
                    } else {
                        "unknown_${currentSong.album}"
                    }
                navigateToAlbum(fallbackAlbumId, currentSong.album)
            }
        }
    }

    // Compact Mode Filter Chips Bottom Sheet
    if (showCompactChipsSheet) {
        val compactChipsSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
        
        ExtraControlBottomSheet(
            onDismiss = { showCompactChipsSheet = false },
            sheetState = compactChipsSheetState,
            hiddenChips = emptySet(),
            onEditControls = { showMaterialControlsOrderSheet = true },
            equalizerEnabled = equalizerEnabled,
            sleepTimerActive = sleepTimerActive,
            sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
            lyrics = lyrics,
            onAddToPlaylist = onAddToPlaylist,
            onPlaybackSpeed = { showPlaybackSpeedDialog = true },
            onPlaybackPitch = { showPlaybackPitchDialog = true },
            onEqualizer = { navController.navigate(Screen.Equalizer.route) },
            onSleepTimer = { showSleepTimerBottomSheet = true },
            onLyricsEditor = { showLyricsEditorDialog = true },
            onAlbum = openCurrentSongAlbum,
            onArtist = {
                song?.let { currentSong ->
                    openArtistForSong(currentSong)
                }
            },
            onSongInfo = { showSongInfoSheet = true },
            onShareFile = shareSong,
            onBookmarks = { showBookmarksSheet = true },
            onToggleFavorite = { onToggleFavorite() },
            isFavorite = isFavorite,
            onToggleLyrics = { showLyricsView = !showLyricsView },
            lyricsVisible = showLyricsView,
            haptic = haptic,
            isExtraSmallWidth = isExtraSmallWidth,
            isCompactWidth = isCompactWidth
        )
    }

    if (showMaterialControlsOrderSheet) {
        MaterialControlsOrderBottomSheet(
            onDismiss = { showMaterialControlsOrderSheet = false },
            appSettings = appSettings,
            haptics = haptic
        )
    }

    Box(
        modifier = if (swipeToDismissEnabled) {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val swipeProgress = (animatedSwipeOffset / screenHeight).coerceIn(0f, 1f)
                    val swipeScale = 1f - (swipeProgress * 0.10f)
                    val swipeAlpha = 1f - (swipeProgress * 0.42f)
                    val swipeCornerRadius = (swipeProgress * 26f).dp

                    // Apply swipe transitions to the whole scaffold so header and content dismiss together.
                    alpha = swipeAlpha
                    translationY = animatedSwipeOffset
                    scaleX = swipeScale
                    scaleY = swipeScale

                    // Add subtle corner radius animation (simulating mini player collapse)
                    clip = true
                    shape = RoundedCornerShape(
                        topStart = swipeCornerRadius,
                        topEnd = swipeCornerRadius,
                        bottomStart = 0.dp,
                        bottomEnd = 0.dp
                    )
                }
                .pointerInput(gesturePlayerSwipeDismiss) {
                    if (gesturePlayerSwipeDismiss) {
                        var velocityTracker = 0f

                        detectVerticalDragGestures(
                            onDragStart = {
                                isDragging = true
                                isSwipeDismissing = false
                                velocityTracker = 0f
                            },
                            onVerticalDrag = { change, dragAmount ->
                                // Only allow downward swipes
                                if (dragAmount > 0) {
                                    change.consume()
                                    val currentSwipeProgress = (swipeOffsetY / screenHeight).coerceIn(0f, 1f)
                                    val dragResistance = (1f - (currentSwipeProgress * 0.35f)).coerceAtLeast(0.55f)
                                    swipeOffsetY = (swipeOffsetY + dragAmount * dragResistance).coerceIn(0f, dismissTargetOffset)
                                    velocityTracker = (dragAmount * 0.55f) + (velocityTracker * 0.45f)
                                }
                            },
                            onDragEnd = {
                                isDragging = false

                                val fastSwipeThreshold = 900f
                                val shouldDismiss = swipeOffsetY > swipeDismissThreshold ||
                                    (velocityTracker > fastSwipeThreshold && swipeOffsetY > screenHeight * 0.03f)

                                if (shouldDismiss) {
                                    HapticUtils.performHapticFeedback(
                                        context,
                                        haptic,
                                        HapticType.HEAVY
                                    )
                                    scope.launch {
                                        isSwipeDismissing = true
                                        swipeOffsetY = dismissTargetOffset
                                        delay(240)
                                        onBack()
                                    }
                                } else {
                                    isSwipeDismissing = false
                                    swipeOffsetY = 0f
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                isSwipeDismissing = false
                                swipeOffsetY = 0f
                            }
                        )
                    }
                }
        } else {
            Modifier.fillMaxSize()
        }
            .nestedScroll(lyricsNestedScrollConnection)
            .pointerInput(allowAutoHideLyricsControls, lyricsActive) {
                if (allowAutoHideLyricsControls && lyricsActive) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.changedToDownIgnoreConsumed() }) {
                                suppressNextLyricsTap = !lyricsFocusControlsVisible
                                revealLyricsControls()
                            } else if (lyricsFocusControlsVisible && event.changes.any { it.pressed }) {
                                lastLyricsInteractionTime = System.currentTimeMillis()
                            }
                        }
                    }
                }
            }
    ) {
        MaterialTheme(colorScheme = effectiveColorScheme) {
        if (materialAmbientBackdropEnabled) {
            MaterialAmbientBackdrop(
                artworkUri = song?.artworkUri,
                accentColor = ambientArtworkColor,
                intensity = playerAmbientBackdropIntensity,
                baseColor = playerBackgroundColor,
                blurAlpha = backdropBlurAlphaAnim.value,
                animateMotion = runDynamicAmbientBlur,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize().background(playerBackgroundColor))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            val handleDimAlpha by animateFloatAsState(
                targetValue = if (showSecondaryLyricsChrome) 1f else 0.45f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                label = "dragHandleDimAlpha"
            )
            val dismissHandleThresholdPx = with(LocalDensity.current) { 48.dp.toPx() }
            val dragHandleBaseModifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = handleDimAlpha
                }
            val dragHandleModifier = if (!swipeToDismissEnabled && !gesturePlayerSwipeDismiss) {
                dragHandleBaseModifier
                    .pointerInput(Unit) {
                        var draggedDown = 0f
                        detectVerticalDragGestures(
                            onDragStart = { draggedDown = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                if (dragAmount > 0f) draggedDown += dragAmount
                            },
                            onDragEnd = {
                                if (draggedDown >= dismissHandleThresholdPx) {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                    onBack()
                                }
                                draggedDown = 0f
                            },
                            onDragCancel = { draggedDown = 0f }
                        )
                    }
                    .padding(top = 10.dp, bottom = 6.dp)
            } else {
                dragHandleBaseModifier.padding(top = 10.dp, bottom = 6.dp)
            }
            Box(
                modifier = dragHandleModifier,
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.size(width = 32.dp, height = 4.dp)
                ) {}
            }

            // One-line grouped bar ([LYRICS | center1..2 | MORE]) positioned above or below playback controls.
            val deviceIcon = when {
                location?.id?.startsWith("bt_") == true -> RhythmIcons.BluetoothFilled
                location?.id == "wired_headset" -> RhythmIcons.HeadphonesFilled
                location?.id == "speaker" -> RhythmIcons.SpeakerFilled
                else -> RhythmIcons.Location
            }
            val deviceValue = location?.name?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.expressiveplayerscreen_device)
            val queueValue = if (queueTotal > 0) "$queuePosition / $queueTotal"
                else stringResource(R.string.bottomsheet_queue)
            val barContainer = MaterialTheme.colorScheme.surfaceContainerHigh
            val barContentColor = MaterialTheme.colorScheme.onSurface
            val activeBarContainer = MaterialTheme.colorScheme.primaryContainer
            val activeBarContent = MaterialTheme.colorScheme.onPrimaryContainer
            val barTextStyle = MaterialTheme.typography.labelLarge
            val barExpandedIconSize = 18.dp
            val openControlsOrderEditor = {
                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                showMaterialControlsOrderSheet = true
            }

            val controlsBarContent: @Composable (Modifier) -> Unit = { barModifier ->
                RhythmGroupedButton(
                    size = RhythmButtonSize.Small,
                    isFillMaxWidth = true,
                    modifier = barModifier
                ) {
                    orderedTopActions.forEachIndexed { index, actionId ->
                        val isFirst = index == 0
                        val isLast = index == orderedTopActions.lastIndex
                        when (actionId) {
                            "LYRICS", "MORE" -> {
                                val isLyricsBtn = actionId == "LYRICS"
                                RhythmDetailActionButton(
                                    onClick = {
                                        if (isLyricsBtn) {
                                            if (showLyrics) {
                                                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                                showLyricsView = !showLyricsView
                                                revealLyricsControls()
                                            }
                                        } else {
                                            HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                            showCompactChipsSheet = true
                                        }
                                    },
                                    onLongClick = openControlsOrderEditor,
                                    weight = 0.55f,
                                    height = 46.dp,
                                    enabled = if (isLyricsBtn) showLyrics else true,
                                    isFirst = isFirst,
                                    isLast = isLast,
                                    type = RhythmButtonType.Tonal,
                                    icon = if (isLyricsBtn) RhythmIcons.Player.Lyrics else RhythmIcons.More,
                                    iconSize = 20.dp,
                                    text = null,
                                    contentDescription = stringResource(
                                        if (isLyricsBtn) R.string.expressiveplayerscreen_lyrics
                                        else R.string.expressiveplayerscreen_more
                                    ),
                                    containerColor = if (isLyricsBtn && lyricsActive) activeBarContainer else barContainer,
                                    contentColor = if (isLyricsBtn && lyricsActive) activeBarContent else barContentColor
                                )
                            }
                            else -> {
                                val descriptor = chromahub.rhythm.app.shared.presentation.components.player.resolvePlayerButtonDescriptor(context, actionId)
                                val isActive = when (actionId) {
                                    "FAVORITE" -> isFavorite
                                    "SHUFFLE" -> isShuffleEnabled
                                    "REPEAT" -> repeatMode != 0
                                    "EQUALIZER" -> equalizerEnabled
                                    "SLEEP_TIMER" -> sleepTimerActive
                                    else -> false
                                }
                                val actionIcon = when (actionId) {
                                    "DEVICE" -> deviceIcon
                                    "QUEUE" -> RhythmIcons.Queue
                                    "FAVORITE" -> MaterialSymbolIcon("thumb_up", filled = isFavorite)
                                    "REPEAT" -> if (repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE) {
                                        RhythmIcons.Player.RepeatOne
                                    } else {
                                        RhythmIcons.Player.Repeat
                                    }
                                    else -> descriptor.icon
                                }
                                val itemLabel = when (actionId) {
                                    "DEVICE" -> deviceValue
                                    "QUEUE" -> queueValue
                                    else -> descriptor.title
                                }
                                val itemDescription = when (actionId) {
                                    "DEVICE" -> stringResource(R.string.expressiveplayerscreen_device)
                                    "QUEUE" -> stringResource(R.string.bottomsheet_queue)
                                    else -> descriptor.title
                                }
                                val itemContainer = if (isActive) activeBarContainer else barContainer
                                RhythmDetailActionButton(
                                    onClick = {
                                        val feedback = if (actionId == "FAVORITE" || actionId == "SHUFFLE" || actionId == "REPEAT") {
                                            HapticType.LIGHT
                                        } else {
                                            HapticType.MEDIUM
                                        }
                                        HapticUtils.performHapticFeedback(context, haptic, feedback)
                                        when (actionId) {
                                            "DEVICE" -> showDeviceOutputSheet = true
                                            "QUEUE" -> if (song != null) showQueueSheet = true else onQueueClick()
                                            "FAVORITE" -> onToggleFavorite()
                                            "SHUFFLE" -> onToggleShuffle()
                                            "REPEAT" -> onToggleRepeat()
                                            "EQUALIZER" -> navController.navigate(Screen.Equalizer.route)
                                            "SPEED" -> showPlaybackSpeedDialog = true
                                            "SLEEP_TIMER" -> showSleepTimerBottomSheet = true
                                            "ADD_TO_PLAYLIST" -> onAddToPlaylist()
                                            "ALBUM" -> openCurrentSongAlbum()
                                            "ARTIST" -> song?.let { openArtistForSong(it) }
                                            "SONG_INFO" -> showSongInfoSheet = true
                                            "SHARE" -> shareSong()
                                        }
                                    },
                                    onLongClick = openControlsOrderEditor,
                                    weight = 1.25f,
                                    height = 46.dp,
                                    isFirst = isFirst,
                                    isLast = isLast,
                                    type = RhythmButtonType.Tonal,
                                    icon = actionIcon,
                                    iconSize = barExpandedIconSize,
                                    fontWeight = FontWeight.SemiBold,
                                    text = itemLabel,
                                    textStyle = barTextStyle,
                                    gradientEdgeColor = itemContainer,
                                    respectMarqueeGlobalSetting = false,
                                    contentDescription = itemDescription,
                                    containerColor = itemContainer,
                                    contentColor = if (isActive) activeBarContent else barContentColor,
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            val topControlsBar: @Composable (Modifier) -> Unit = { extraModifier ->
                if (materialMoveControlsUp) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showSecondaryLyricsChrome,
                        enter = fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                            expandVertically(tween(520, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(360, easing = FastOutSlowInEasing)) +
                            shrinkVertically(tween(520, easing = FastOutSlowInEasing))
                    ) {
                        controlsBarContent(
                            extraModifier
                                .graphicsLayer {
                                    applyMaterialStagger(
                                        fraction = localEntranceProvider(),
                                        startOffset = 0.16f,
                                        span = 0.46f,
                                        travelPx = 24.dp.toPx(),
                                        minScale = 0.95f
                                    )
                                }
                        )
                    }
                }
            }

            if (!isTwoPaneLandscape) {
                topControlsBar(Modifier.padding(horizontal = 16.dp, vertical = 2.dp))
            }

            // Root content container: only lock/consume strictly upward swipes so downward drags bubble to sheet dismiss.
            val queueSwipeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
            val queueSwipeModifier = if (gesturePlayerSwipeUpQueue && song != null) {
                Modifier.pointerInput(song.id, gesturePlayerSwipeUpQueue) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var totalDx = 0f
                        var totalDy = 0f
                        var lockedUpward = false

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed || change.isConsumed) {
                                break
                            }
                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y

                            if (!lockedUpward) {
                                if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy)) {
                                    break
                                }
                                if (totalDy > touchSlop) {
                                    break
                                }
                                if (totalDy < -touchSlop && abs(totalDy) > abs(totalDx)) {
                                    lockedUpward = true
                                }
                            }

                            if (lockedUpward) {
                                change.consume()
                            }
                        }

                        if (lockedUpward && -totalDy >= queueSwipeThresholdPx) {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                            showQueueSheet = true
                        }
                    }
                }
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .then(queueSwipeModifier)
            ) {
            // Enhanced swipe indicator with progress feedback
            androidx.compose.animation.AnimatedVisibility(
                visible = showSwipeIndicator,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isPastThreshold) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                        },
                        tonalElevation = 2.dp
                    ) {
                        Text(
                            text = stringResource(if (isPastThreshold) R.string.player_release_to_close else R.string.player_swipe_down_to_close),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isPastThreshold) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (isPastThreshold) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    
                    // Progress bar showing swipe progress
                    Box(
                        modifier = Modifier
                            .width(80.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((swipeOffsetY / swipeDismissThreshold).coerceIn(0f, 1f))
                                .background(
                                    if (isPastThreshold) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    }
                                )
                        )
                    }
                }
            }

            // Define Song Info Content for reuse
            val songInfoContent: @Composable () -> Unit = {
                if (song != null) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showSecondaryLyricsChrome,
                        enter = fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                            expandVertically(tween(520, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(360, easing = FastOutSlowInEasing)) +
                            shrinkVertically(tween(520, easing = FastOutSlowInEasing))
                    ) {
                        Column(
                            horizontalAlignment = when (playerTextAlignment) {
                                "START" -> Alignment.Start
                                "END" -> Alignment.End
                                else -> Alignment.CenterHorizontally
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    applyMaterialStagger(
                                        fraction = localEntranceProvider(),
                                        startOffset = 0.24f,
                                        span = 0.52f,
                                        travelPx = 30.dp.toPx(),
                                        minScale = 0.95f
                                    )
                                }
                                .padding(
                                    horizontal = when {
                                        isExtraSmallWidth -> 12.dp
                                        isCompactWidth -> 16.dp
                                        else -> 24.dp
                                    }
                                )
                        ) {
                            AnimatedContent(
                                targetState = song,
                                contentKey = { it.id },
                                transitionSpec = {
                                    val direction = queueDirection
                                    (slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { fullWidth ->
                                        fullWidth * direction
                                    } + fadeIn(tween(380, easing = FastOutSlowInEasing))).togetherWith(
                                        slideOutHorizontally(tween(420, easing = FastOutSlowInEasing)) { fullWidth ->
                                            -fullWidth * direction
                                        } + fadeOut(tween(320, easing = FastOutSlowInEasing))
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clipToBounds(),
                                contentAlignment = when (playerTextAlignment) {
                                    "START" -> Alignment.CenterStart
                                    "END" -> Alignment.CenterEnd
                                    else -> Alignment.Center
                                },
                                label = "materialSongInfoSlideTransition"
                            ) { targetSong ->
                                val displaySong = if (targetSong.id == song.id) song else targetSong
                                Column(
                                    horizontalAlignment = when (playerTextAlignment) {
                                        "START" -> Alignment.Start
                                        "END" -> Alignment.End
                                        else -> Alignment.CenterHorizontally
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    AutoScrollingTextOnDemand(
                                        text = displaySong.title,
                                        gradientEdgeColor = playerBackgroundColor,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.15.sp,
                                            fontSize = when {
                                                isExtraSmallWidth -> 18.sp
                                                isCompactHeight -> 20.sp
                                                else -> 28.sp
                                            }
                                        ),
                                        textAlign = when (playerTextAlignment) {
                                            "START" -> TextAlign.Start
                                            "END" -> TextAlign.End
                                            else -> TextAlign.Center
                                        },
                                        respectGlobalSetting = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                HapticUtils.performHapticFeedback(
                                                    context,
                                                    haptic,
                                                    HapticType.HEAVY
                                                )
                                                showSongInfoSheet = true
                                            }
                                    )

                                    Spacer(modifier = Modifier.height(if (isExtraSmallWidth) 4.dp else 8.dp))

                                    Text(
                                        text = displaySong.artist,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                            letterSpacing = 0.4.sp,
                                            fontSize = when {
                                                isExtraSmallWidth -> 12.sp
                                                isCompactHeight -> 13.sp
                                                else -> 16.sp
                                            }
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = when (playerTextAlignment) {
                                            "START" -> TextAlign.Start
                                            "END" -> TextAlign.End
                                            else -> TextAlign.Center
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                HapticUtils.performHapticFeedback(
                                                    context,
                                                    haptic,
                                                    HapticType.HEAVY
                                                )
                                                openArtistForSong(displaySong)
                                            }
                                    )

                                    if (playerShowAudioQualityBadges) {
                                        AudioQualityBadges(
                                            song = displaySong,
                                            playbackQuality = currentPlaybackQuality,
                                            onClick = { showPlaybackQualitySheet = true },
                                            autoHideAfterMs = if (expressiveQualityBadgeAlwaysVisible) 0L else 5000L,
                                            revealTrigger = qualityBadgeRevealToken,
                                            topSpacing = 12.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(if (isTablet) 12.dp else 8.dp))
                        }
                    }
                }
            }

            // Define content blocks for adaptive layout
            val lyricsTextAlign = when (playerLyricsAlignment) {
                "START" -> TextAlign.Start
                "END" -> TextAlign.End
                else -> TextAlign.Center
            }
            val materialInlineLyricsTextSize = (playerLyricsTextSize * 0.85f).coerceIn(0.5f, 2.0f)
            val onLyricsPanelTap: (() -> Unit)? = if (allowAutoHideLyricsControls || onTapLyricsView != null || gestureArtworkSingleTap) {
                {
                    if (suppressNextLyricsTap) {
                        suppressNextLyricsTap = false
                        revealLyricsControls()
                    } else if (onTapLyricsView != null) {
                        onTapLyricsView()
                    } else if (gestureArtworkSingleTap) {
                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                        showLyricsView = false
                    }
                }
            } else {
                null
            }

            val artworkContent: @Composable () -> Unit = {
                AnimatedContent(
                    targetState = lyricsActive,
                    transitionSpec = {
                        val enter = when (playerLyricsTransition) {
                            1 -> fadeIn(tween(380, easing = EaseInOut))
                            2 -> fadeIn(tween(340, easing = EaseInOut)) +
                                scaleIn(tween(340, easing = EaseInOut), initialScale = 0.94f)
                            3 -> fadeIn(tween(340, easing = EaseInOut)) +
                                slideInVertically(tween(340, easing = EaseInOut)) { it / 3 }
                            else -> fadeIn(tween(340, easing = EaseInOut)) +
                                slideInVertically(tween(340, easing = EaseInOut)) { -it / 3 }
                        }
                        val exit = when (playerLyricsTransition) {
                            1 -> fadeOut(tween(260, easing = EaseInOut))
                            2 -> fadeOut(tween(240, easing = EaseInOut)) +
                                scaleOut(tween(240, easing = EaseInOut), targetScale = 0.94f)
                            3 -> fadeOut(tween(240, easing = EaseInOut)) +
                                slideOutVertically(tween(240, easing = EaseInOut)) { it / 3 }
                            else -> fadeOut(tween(240, easing = EaseInOut)) +
                                slideOutVertically(tween(240, easing = EaseInOut)) { -it / 3 }
                        }
                        enter togetherWith exit
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val currentSwipeProgress = (animatedSwipeOffset / screenHeight).coerceIn(0f, 1f)
                            applyMaterialStagger(
                                fraction = localEntranceProvider(),
                                startOffset = 0.02f,
                                span = 0.46f,
                                travelPx = 28.dp.toPx(),
                                minScale = 0.94f,
                                extraAlpha = 1f - (currentSwipeProgress * 0.25f)
                            )
                        },
                    contentAlignment = Alignment.Center,
                    label = "materialArtworkLyricsTransition"
                ) { showingLyrics ->
                    if (showingLyrics) {
                        val lyricsStageHorizontalPadding = when {
                            isTwoPaneLandscape -> 12.dp
                            isTablet -> 24.dp
                            isExtraSmallWidth -> 10.dp
                            isCompactWidth -> 12.dp
                            else -> 16.dp
                        }
                        val lyricsStageVerticalPadding = if (isCompactHeight) 2.dp else 4.dp
                        chromahub.rhythm.app.shared.presentation.components.lyrics.RhythmPlayerLyricsPanel(
                            lyrics = lyrics,
                            isLoadingLyrics = isLoadingLyrics,
                            onlineOnlyLyrics = onlineOnlyLyrics,
                            currentTimeMs = currentTimeMs,
                            onLyricsSeek = onLyricsSeek,
                            textSizeMultiplier = materialInlineLyricsTextSize,
                            onRetryLyrics = onRetryLyrics,
                            onShowLyricsEditor = { showLyricsEditorDialog = true },
                            showTranslation = showLyricsTranslation,
                            showRomanization = showLyricsRomanization,
                            textAlignment = lyricsTextAlign,
                            onTapLyricsView = onLyricsPanelTap,
                            onNavigateToLyricsSettings = {
                                try {
                                    navController.navigate(Screen.TunerLyrics.route) {
                                        popUpTo(Screen.Player.route) {
                                            inclusive = true
                                        }
                                    }
                                } catch (e: Exception) {
                                    android.util.Log.e("MaterialPlayerScreen", "Failed to navigate to lyrics settings", e)
                                }
                            },
                            textColor = MaterialTheme.colorScheme.onSurface,
                            subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            activeColor = MaterialTheme.colorScheme.primary,
                            buttonContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            buttonContentColor = MaterialTheme.colorScheme.onSurface,
                            plainLyricsPadding = PaddingValues(horizontal = 8.dp, vertical = 20.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    horizontal = lyricsStageHorizontalPadding,
                                    vertical = lyricsStageVerticalPadding
                                )
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    horizontal = when {
                                        isExtraSmallWidth -> 4.dp
                                        isCompactWidth -> 6.dp
                                        else -> 12.dp
                                    },
                                    vertical = when {
                                        isExtraSmallWidth && isCompactHeight -> 4.dp
                                        isCompactWidth && isCompactHeight -> 6.dp
                                        !isTablet && isCompactHeight -> 8.dp
                                        !isTablet -> 12.dp
                                        isCompactHeight -> 2.dp
                                        else -> 4.dp
                                    }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = if (isCompactHeight) Arrangement.Center else Arrangement.SpaceEvenly
                        ) {
                            var artworkOffsetX by remember { mutableFloatStateOf(0f) }
                            val artworkSwipeThreshold = 150f

                            val artworkTranslationX by animateFloatAsState(
                                targetValue = artworkOffsetX.coerceIn(-200f, 200f),
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                ),
                                label = "artworkTranslationX"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxHeight(if (isTwoPaneLandscape) 0.94f else if (isTablet) 0.80f else albumArtFraction)
                                    .aspectRatio(1f)
                                    .graphicsLayer {
                                        val currentSwipeProgress = (animatedSwipeOffset / screenHeight).coerceIn(0f, 1f)
                                        val combinedScale = 1f - currentSwipeProgress * 0.2f
                                        scaleX = combinedScale
                                        scaleY = combinedScale
                                        alpha = 1f - currentSwipeProgress * 0.3f
                                        translationY = -currentSwipeProgress * 100f
                                        translationX = artworkTranslationX
                                    }
                                    .pointerInput(gesturePlayerSwipeTracks, gestureArtworkDoubleTap, gestureArtworkSingleTap, playerShowAudioQualityBadges) {
                                        detectTapGestures(
                                            onDoubleTap = if (gestureArtworkDoubleTap) {
                                                {
                                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                                    onPlayPause()
                                                }
                                            } else null,
                                            onTap = {
                                                qualityBadgeRevealToken++
                                                if (gestureArtworkSingleTap && showLyrics) {
                                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                                    showLyricsView = !showLyricsView
                                                }
                                            }
                                        )
                                    }
                                    .pointerInput(gesturePlayerSwipeTracks) {
                                        if (gesturePlayerSwipeTracks) {
                                            detectHorizontalDragGestures(
                                                onDragEnd = {
                                                    if (artworkOffsetX < -artworkSwipeThreshold) {
                                                        HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                                        triggerNextTrack()
                                                    } else if (artworkOffsetX > artworkSwipeThreshold) {
                                                        HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                                        triggerPreviousTrack()
                                                    }
                                                    artworkOffsetX = 0f
                                                },
                                                onDragCancel = {
                                                    artworkOffsetX = 0f
                                                },
                                                onHorizontalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    artworkOffsetX += dragAmount
                                                }
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(
                                    targetState = song,
                                    contentKey = { it?.id },
                                    transitionSpec = {
                                        val direction = queueDirection
                                        val enter = slideInHorizontally(
                                            tween(420, easing = FastOutSlowInEasing)
                                        ) { fullWidth ->
                                            fullWidth * direction
                                        } + fadeIn(
                                            tween(380, easing = FastOutSlowInEasing)
                                        ) + scaleIn(
                                            tween(420, easing = FastOutSlowInEasing),
                                            initialScale = 0.94f
                                        )
                                        val exit = slideOutHorizontally(
                                            tween(420, easing = FastOutSlowInEasing)
                                        ) { fullWidth ->
                                            -fullWidth * direction
                                        } + fadeOut(
                                            tween(300, easing = FastOutSlowInEasing)
                                        ) + scaleOut(
                                            tween(420, easing = FastOutSlowInEasing),
                                            targetScale = 0.94f
                                        )
                                        enter togetherWith exit
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(
                                            if (song != null) playerArtworkShape
                                            else RoundedCornerShape(if (isCompactHeight) 20.dp else 28.dp)
                                        ),
                                    contentAlignment = Alignment.Center,
                                    label = "materialArtworkTrackSlideTransition"
                                ) { targetSong ->
                                    val displaySong = if (targetSong?.id == song?.id) song else targetSong
                                    if (displaySong != null) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            if (displaySong.artworkUri != null) {
                                                var imageLoaded by remember(displaySong.id) { mutableStateOf(false) }

                                                Box(modifier = Modifier.fillMaxSize()) {
                                                    if (!imageLoaded) {
                                                        ShimmerBox(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .clip(playerArtworkShape)
                                                        )
                                                    }

                                                    AsyncImage(
                                                        model = ImageRequest.Builder(context)
                                                            .data(displaySong.artworkUri)
                                                            .placeholder(chromahub.rhythm.app.R.drawable.rhythm_logo)
                                                            .error(chromahub.rhythm.app.R.drawable.rhythm_logo)
                                                            .build(),
                                                        contentDescription = stringResource(R.string.album_artwork_description, displaySong.title),
                                                        contentScale = ContentScale.Crop,
                                                        onSuccess = { imageLoaded = true },
                                                        onError = { imageLoaded = true },
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(playerArtworkShape)
                                                    )

                                                    if (displaySong.id == song?.id && canvasArtwork?.preferredAnimationUrl != null) {
                                                        CanvasArtworkPlayer(
                                                            primaryUrl = canvasArtwork.animated,
                                                            fallbackUrl = canvasArtwork.videoUrl,
                                                            isPlaying = isPlaying,
                                                            alwaysPlay = true,
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .clip(playerArtworkShape)
                                                        )
                                                    }

                                                    if (displaySong.id == song?.id && canvasLoading && canvasArtwork == null) {
                                                        androidx.compose.foundation.layout.Box(
                                                            modifier = Modifier
                                                                .align(androidx.compose.ui.Alignment.TopEnd)
                                                                .padding(10.dp)
                                                                .background(
                                                                    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.82f),
                                                                    RoundedCornerShape(50)
                                                                )
                                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                                            contentAlignment = androidx.compose.ui.Alignment.Center
                                                        ) {
                                                            Row(
                                                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                M3CircularLoader(
                                                                    modifier = Modifier.size(12.dp),
                                                                    color = MaterialTheme.colorScheme.primary,
                                                                    strokeWidth = 2f
                                                                )
                                                                Text(
                                                                    text = stringResource(R.string.materialplayerscreen_canvas),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(playerArtworkShape)
                                                        .background(
                                                            Brush.radialGradient(
                                                                colors = listOf(
                                                                    BottomSheetDefaults.ContainerColor.copy(
                                                                        alpha = 0.3f
                                                                    ),
                                                                    BottomSheetDefaults.ContainerColor
                                                                ),
                                                                radius = 400f
                                                            )
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        painter = painterResource(id = chromahub.rhythm.app.R.drawable.rhythm_logo),
                                                        contentDescription = stringResource(R.string.album_artwork_description, displaySong.title),
                                                        tint = MaterialTheme.colorScheme.primary.copy(
                                                            alpha = 0.7f
                                                        ),
                                                        modifier = Modifier.size(120.dp)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(if (isCompactHeight) 20.dp else 28.dp))
                                                .background(
                                                    Brush.radialGradient(
                                                        colors = listOf(
                                                            BottomSheetDefaults.ContainerColor.copy(alpha = 0.3f),
                                                            BottomSheetDefaults.ContainerColor
                                                        ),
                                                        radius = 400f
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(id = chromahub.rhythm.app.R.drawable.rhythm_logo),
                                                contentDescription = stringResource(R.string.cd_no_song_playing),
                                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                                modifier = Modifier.size(120.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(if (isTablet) 14.dp else 12.dp))
                        }
                    }
                }
            }

            val controlsContent: @Composable () -> Unit = {
                // Bottom controls container - anchored to the bottom
                androidx.compose.animation.AnimatedVisibility(
                    visible = showPlayerControls,
                    enter = fadeIn() + slideInVertically { it },
                    exit = fadeOut() + slideOutVertically { it }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                // Fade out controls as we swipe down (mini-player doesn't show full controls)
                                val swipeProgress = (animatedSwipeOffset / screenHeight).coerceIn(0f, 1f)
                                alpha = 1f - (swipeProgress * 1.2f)
                                translationY = swipeProgress * 50f
                            }
                    ) {
                        // Show progress bar section only if song has duration
                        if (totalTimeMs > 0) {
                            // Add spacing above progress bar on tablet when song info is visible
                            if (isTablet && showSecondaryLyricsChrome) {
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                            
                            // Progress bar and time indicators - combined into a single row with pill-shaped time indicators
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        applyMaterialStagger(
                                            fraction = localEntranceProvider(),
                                            startOffset = 0.28f,
                                            span = 0.54f,
                                            travelPx = 32.dp.toPx(),
                                            minScale = 0.96f
                                        )
                                    }
                                    .padding(
                                        horizontal = when {
                                            isExtraSmallWidth -> 8.dp
                                            isCompactWidth -> 12.dp
                                            isTablet -> 20.dp
                                            else -> 16.dp
                                        }
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Current time pill (shows scrub preview when enhanced seeking)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isScrubbing && enhancedSeekingEnabled)
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f)
                                    else
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = if (isScrubbing && enhancedSeekingEnabled) scrubTimeFormatted else currentTimeFormatted,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isScrubbing && enhancedSeekingEnabled) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = if (isExtraSmallWidth) 10.sp else 12.sp
                                        ),
                                        color = if (isScrubbing && enhancedSeekingEnabled)
                                            MaterialTheme.colorScheme.onSecondary
                                        else
                                            MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(
                                            horizontal = if (isExtraSmallWidth) 6.dp else 8.dp, 
                                            vertical = if (isExtraSmallWidth) 2.dp else 4.dp
                                        )
                                    )
                                }

                                // Customizable progress slider based on user setting
                                if (showLoaderInPlayPauseButton) {
                                    M3LinearLoader(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                            .height(8.dp),
                                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
                                    )
                                                                } else if (playerProgressStyle == "WAVY") {
                                    // WaveSlider: proper animated waves + morphing thumb + play/pause reaction
                                    WaveSlider(
                                        valueProvider = { if (isScrubbing && enhancedSeekingEnabled) scrubProgress else progress() },
                                        onValueChange = { newValue ->
                                            if (canSeek && enhancedSeekingEnabled) {
                                                isScrubbing = true
                                                scrubProgress = newValue
                                            } else if (canSeek) {
                                                onSeek(newValue)
                                            }
                                        },
                                        onValueChangeFinished = {
                                            if (canSeek && enhancedSeekingEnabled && isScrubbing) {
                                                onSeek(scrubProgress)
                                                isScrubbing = false
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp),
                                        enabled = canSeek,
                                        isPlaying = isPlaying,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                    )
                                } else {
                                    // Other styled progress bars
                                    val progressStyle = try {
                                        ProgressStyle.valueOf(playerProgressStyle)
                                    } catch (e: IllegalArgumentException) {
                                        ProgressStyle.NORMAL
                                    }
                                    
                                    val thumbStyle = ThumbStyle.fromStorage(playerProgressThumbStyle)
                                    
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                            .height(56.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        StyledProgressBar(
                                            progress = if (isScrubbing && enhancedSeekingEnabled) scrubProgress else progress(),
                                            style = progressStyle,
                                            modifier = Modifier.fillMaxWidth(),
                                            progressColor = MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                            height = when (progressStyle) {
                                                ProgressStyle.THIN -> 2.dp
                                                ProgressStyle.THICK -> 12.dp
                                                else -> 8.dp
                                            },
                                            isPlaying = isPlaying,
                                            showThumb = thumbStyle != ThumbStyle.NONE,
                                            thumbStyle = thumbStyle,
                                            thumbSize = 18.dp,
                                            rotateThumbWhenPlaying = playerProgressThumbRotate,
                                            waveAmplitudeWhenPlaying = 3.dp,
                                            waveLength = 60.dp,
                                            enabled = canSeek,
                                            onSeek = { newValue ->
                                                if (canSeek && enhancedSeekingEnabled) {
                                                    isScrubbing = true
                                                    scrubProgress = newValue
                                                } else if (canSeek) {
                                                    onSeek(newValue)
                                                }
                                            },
                                            onSeekFinished = {
                                                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                                if (canSeek && enhancedSeekingEnabled && isScrubbing) {
                                                    onSeek(scrubProgress)
                                                    isScrubbing = false
                                                }
                                            }
                                        )
                                        
                                        // Enhanced seeking preview indicator
                                        if (isScrubbing && enhancedSeekingEnabled) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(fraction = scrubProgress)
                                                    .height(
                                                        when (progressStyle) {
                                                            ProgressStyle.THIN -> 4.dp
                                                            ProgressStyle.THICK -> 14.dp
                                                            else -> 10.dp
                                                        }
                                                    )
                                                    .background(
                                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .align(Alignment.CenterStart)
                                            )
                                        }
                                    }
                                }

                                // Total time pill
                                Surface(
                                    onClick = { appSettingsInstance.setShowRemainingTime(!showRemainingTime) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = totalTimeFormatted,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontSize = if (isExtraSmallWidth) 10.sp else 12.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(
                                            horizontal = if (isExtraSmallWidth) 6.dp else 8.dp, 
                                            vertical = if (isExtraSmallWidth) 2.dp else 4.dp
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(if (isTablet) 20.dp else if (isCompactHeight) 6.dp else 12.dp))
                            
                            // Add spacing below progress bar on both views
                            Spacer(modifier = Modifier.height(if (isTablet) 12.dp else if (isCompactHeight) 4.dp else 8.dp))
                        }

                        // Main player controls with Expressive Material 3 button group
                        // Full width container with same padding as toggle buttons
                        Box(
                            modifier = Modifier.graphicsLayer {
                                applyMaterialStagger(
                                    fraction = localEntranceProvider(),
                                    startOffset = 0.32f,
                                    span = 0.54f,
                                    travelPx = 34.dp.toPx(),
                                    minScale = 0.93f
                                )
                            }
                        ) {
                            chromahub.rhythm.app.shared.presentation.components.common.ExpressivePlayerControlGroup(
                            isPlaying = isPlaying && !showLoaderInPlayPauseButton,
                            showSeekButtons = playerShowSeekButtons && canSeek,
                            onPrevious = {
                                HapticUtils.performHapticFeedback(
                                    context,
                                    haptic,
                                    HapticType.LIGHT
                                )
                                triggerPreviousTrack()
                            },
                            onPlayPause = {
                                HapticUtils.performHapticFeedback(
                                    context,
                                    haptic,
                                    HapticType.HEAVY
                                )
                                onPlayPause()
                            },
                            onNext = {
                                HapticUtils.performHapticFeedback(
                                    context,
                                    haptic,
                                    HapticType.HEAVY
                                )
                                triggerNextTrack()
                            },
                            onSeekBack = {
                                if (canSeek) {
                                    HapticUtils.performHapticFeedback(
                                        context,
                                        haptic,
                                        HapticType.HEAVY
                                    )
                                    onSeek(
                                        SeekIntervalPolicy.computeSeekBackFraction(
                                            currentFraction = progress(),
                                            totalDurationMs = totalTimeMs,
                                            intervalSeconds = playerSeekIntervalSeconds
                                        )
                                    )
                                }
                            },
                            onSeekForward = {
                                if (canSeek) {
                                    HapticUtils.performHapticFeedback(
                                        context,
                                        haptic,
                                        HapticType.HEAVY
                                    )
                                    onSeek(
                                        SeekIntervalPolicy.computeSeekForwardFraction(
                                            currentFraction = progress(),
                                            totalDurationMs = totalTimeMs,
                                            intervalSeconds = playerSeekIntervalSeconds
                                        )
                                    )
                                }
                            },
                            isExtraSmallWidth = isExtraSmallWidth,
                            isCompactWidth = isCompactWidth,
                            isCompactHeight = isCompactHeight,
                            isLoading = showLoaderInPlayPauseButton,
                            showContainer = false,
                            sizeScale = 1.15f,
                            seekIntervalSeconds = playerSeekIntervalSeconds,
                            modifier = Modifier.padding(
                                horizontal = when {
                                    isExtraSmallWidth -> 10.dp
                                    isCompactWidth -> 16.dp
                                    isTablet -> 32.dp
                                    else -> 20.dp
                                }
                            )
                        )
                        }

                        Spacer(
                            modifier = Modifier.height(
                                when {
                                    isTwoPaneLandscape && !showSecondaryLyricsChrome -> 0.dp
                                    !materialMoveControlsUp && showSecondaryLyricsChrome ->
                                        if (isCompactHeight) 8.dp else 14.dp
                                    isTwoPaneLandscape -> if (isCompactHeight) 8.dp else 16.dp
                                    isTablet -> 28.dp
                                    isCompactHeight -> 12.dp
                                    isExtraSmallWidth -> 20.dp
                                    else -> 28.dp
                                }
                            )
                        )

                    }
                }
            }

            val bottomControlsBar: @Composable () -> Unit = {
                if (!materialMoveControlsUp) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showSecondaryLyricsChrome,
                        enter = fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                            expandVertically(tween(520, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(360, easing = FastOutSlowInEasing)) +
                            shrinkVertically(tween(520, easing = FastOutSlowInEasing))
                    ) {
                        Column {
                            controlsBarContent(
                                Modifier
                                    .graphicsLayer {
                                        applyMaterialStagger(
                                            fraction = localEntranceProvider(),
                                            startOffset = 0.36f,
                                            span = 0.56f,
                                            travelPx = 36.dp.toPx(),
                                            minScale = 0.95f
                                        )
                                    }
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                            Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 16.dp))
                        }
                    }
                }
            }

            // Adaptive Layout Logic
            if (isTwoPaneLandscape) {
                Row(
                    modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = if (lyricsActive) 8.dp else 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = if (lyricsActive) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier.fillMaxWidth(0.88f)
                            }
                        ) {
                            artworkContent()
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(end = if (isTablet) 16.dp else 8.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        topControlsBar(Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showSecondaryLyricsChrome,
                            enter = fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                                expandVertically(tween(520, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(360, easing = FastOutSlowInEasing)) +
                                shrinkVertically(tween(520, easing = FastOutSlowInEasing))
                        ) {
                            Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 18.dp))
                        }
                        songInfoContent()
                        controlsContent()
                        bottomControlsBar()
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        artworkContent()
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showSecondaryLyricsChrome,
                        enter = fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                            expandVertically(tween(520, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(360, easing = FastOutSlowInEasing)) +
                            shrinkVertically(tween(520, easing = FastOutSlowInEasing))
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    songInfoContent()
                    controlsContent()
                    bottomControlsBar()
                }
            }
        }
    }
    }
    }
    
    if (showPlaybackSpeedDialog || showPlaybackPitchDialog) {
        val syncSpeedAndPitch by appSettings.syncSpeedAndPitch.collectAsState()
        val playbackPitch by musicViewModel.playbackPitch.collectAsState()
        PlaybackSpeedAndPitchBottomSheet(
            currentSpeed = playbackSpeed,
            currentPitch = playbackPitch,
            syncEnabled = syncSpeedAndPitch,
            onSyncChange = { appSettings.setSyncSpeedAndPitch(it) },
            onDismiss = {
                showPlaybackSpeedDialog = false
                showPlaybackPitchDialog = false
            },
            onSave = { speed, pitch ->
                musicViewModel.setPlaybackSpeed(speed)
                musicViewModel.setPlaybackPitch(pitch)
                showPlaybackSpeedDialog = false
                showPlaybackPitchDialog = false
            }
        )
    }
    
    
    if (showSleepTimerBottomSheet) {
        SleepTimerBottomSheetNew(
            onDismiss = { showSleepTimerBottomSheet = false },
            currentSong = song,
            isPlaying = isPlaying,
            musicViewModel = musicViewModel
        )
    }

    if (showBookmarksSheet) {
        val totalDurationMs = song?.duration?.takeIf { it > 0 } ?: resolvedDurationMs.takeIf { it > 0 } ?: 0L
        val currentPositionMs = (progress().coerceIn(0f, 1f) * totalDurationMs).toLong()
        chromahub.rhythm.app.shared.presentation.components.bottomsheets.AudioBookmarksBottomSheet(
            song = song,
            currentPositionMs = currentPositionMs,
            musicViewModel = musicViewModel,
            onSeekTo = { posMs -> onLyricsSeek?.invoke(posMs) ?: musicViewModel.seekTo(posMs) },
            onDismiss = { showBookmarksSheet = false },
            haptic = haptic
        )
    }
    
    // Lyrics Editor Bottom Sheet
    if (showLyricsEditorDialog) {
        LyricsEditorBottomSheet(
            lyricsData = lyrics,
            songTitle = song?.title ?: stringResource(R.string.common_unknown),
            initialTimeOffset = musicViewModel.lyricsTimeOffset.collectAsState().value,
            song = song,
            isStreamingMode = isStreamingMode,
            onDismiss = { showLyricsEditorDialog = false },
            onSave = { editedLyrics, timeOffset, format ->
                // Save lyrics to cache and update current lyrics immediately with offset
                musicViewModel.saveEditedLyrics(editedLyrics, timeOffset, format)
            },
            onRefresh = {
                // Clear cache and refetch lyrics from source priority
                musicViewModel.clearLyricsCacheAndRefetch()
            },
            onEmbedInFile = { editedLyrics ->
                // Embed lyrics into the audio file's metadata with permission handling
                musicViewModel.embedLyricsInFile(
                    lyrics = editedLyrics,
                    onPermissionRequired = { pendingRequest ->
                        try {
                            val intentSenderRequest = androidx.activity.result.IntentSenderRequest.Builder(
                                pendingRequest.intentSender
                            ).build()
                            lyricsWritePermissionLauncher.launch(intentSenderRequest)
                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                "Failed to request permission: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                            musicViewModel.cancelPendingLyricsWrite()
                        }
                    }
                )
            }
        )
    }
    
    // AutoEQ Suggestion Dialog
    if (showAutoEQSuggestion && detectedDevice != null) {
        val equalizerEnabled by appSettings.equalizerEnabled.collectAsState()
        val autoEQProfiles by musicViewModel.autoEQProfiles.collectAsState()
        
        chromahub.rhythm.app.shared.presentation.components.dialogs.AutoEQSuggestionDialog(
            deviceName = location?.name ?: detectedDevice!!.name,
            savedDevice = detectedDevice!!,
            equalizerEnabled = equalizerEnabled,
            onApplyProfile = {
                // Apply the AutoEQ profile
                val profile = autoEQProfiles
                    .find { it.name == detectedDevice!!.autoEQProfileName }
                
                if (profile != null) {
                    musicViewModel.applyAutoEQProfile(profile)
                    musicViewModel.setActiveAudioDevice(detectedDevice!!)
                    android.widget.Toast.makeText(
                        context,
                        "Applied ${profile.name} profile",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
                showAutoEQSuggestion = false
            },
            onDismiss = {
                showAutoEQSuggestion = false
            },
            onDontAskAgain = {
                musicViewModel.dismissAutoEQSuggestion(detectedDevice!!.id)
                showAutoEQSuggestion = false
            },
            onConfigureDevice = {
                showAutoEQSuggestion = false
                showDeviceConfig = true
            }
        )
    }
    
    // Device Configuration Dialog
    if (showDeviceConfig) {
        chromahub.rhythm.app.shared.presentation.components.bottomsheets.DeviceConfigurationBottomSheet(
            musicViewModel = musicViewModel,
            onDismiss = { showDeviceConfig = false }
        )
    }

    if (showAutoFetchEmbedDialog) {
        val dialogSong = pendingAutoFetchSong ?: song
        AlertDialog(
            onDismissRequest = {
                showAutoFetchEmbedDialog = false
                pendingAutoFetchSong = null
            },
            icon = {
                Icon(
                    imageVector = MaterialSymbolIcon("cloud_download", filled = true),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.expressiveplayerscreen_artwork_auto_fetched),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.expressiveplayerscreen_artwork_auto_fetched_msg, dialogSong?.title ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            showAutoFetchEmbedDialog = false
                            val uriStr = fetchedAutoArtworkUriStr
                            val currentSong = dialogSong
                            pendingAutoFetchSong = null
                            fetchedAutoArtworkUriStr = null
                            if (currentSong != null) {
                                val artUri = uriStr?.let { it.toUri() }
                                musicViewModel.saveMetadataChanges(
                                    song = currentSong,
                                    title = currentSong.title,
                                    artist = currentSong.artist,
                                    album = currentSong.album,
                                    genre = currentSong.genre ?: "",
                                    year = currentSong.year,
                                    trackNumber = currentSong.trackNumber,
                                    artworkUri = artUri,
                                    onSuccess = { fileWritten ->
                                        if (fileWritten) {
                                            Toast.makeText(context, context.getString(R.string.expressiveplayerscreen_artwork_embedded_toast), Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, context.getString(R.string.expressiveplayerscreen_artwork_applied_toast), Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onError = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    },
                                    onPermissionRequired = { pendingRequest ->
                                        try {
                                            val intentSenderRequest = IntentSenderRequest.Builder(
                                                pendingRequest.intentSender
                                            ).build()
                                            writePermissionLauncher.launch(intentSenderRequest)
                                        } catch (e: Exception) {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.failed_to_request_permission, e.message ?: ""),
                                                Toast.LENGTH_LONG
                                            ).show()
                                            musicViewModel.cancelPendingMetadataWrite()
                                        }
                                    }
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = MaterialSymbolIcon("cloud_download", filled = true),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.expressiveplayerscreen_embed_in_file))
                    }

                    OutlinedButton(
                        onClick = {
                            showAutoFetchEmbedDialog = false
                            val uriStr = fetchedAutoArtworkUriStr
                            val currentSong = dialogSong
                            pendingAutoFetchSong = null
                            fetchedAutoArtworkUriStr = null
                            if (currentSong != null && uriStr != null) {
                                musicViewModel.saveArtworkToLibraryOnly(
                                    song = currentSong,
                                    artworkUri = uriStr.toUri(),
                                    onSuccess = {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.expressiveplayerscreen_artwork_applied_toast),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onError = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = MaterialSymbolIcon("library_music", filled = true),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.expressiveplayerscreen_keep_library_only))
                    }
                }
            },
            dismissButton = {}
        )
    }

    if (showPlaybackQualitySheet && song != null) {
        PlaybackQualityBottomSheet(
            song = song,
            playbackQuality = currentPlaybackQuality,
            onDismissRequest = { showPlaybackQualitySheet = false },
            onViewSongInfo = {
                showPlaybackQualitySheet = false
                showSongInfoSheet = true
            },
            onRouteAudio = {
                showPlaybackQualitySheet = false
                showAudioRoutingDialog = true
            }
        )
    }

    if (showAudioRoutingDialog) {
        AudioRoutingDialog(
            onDismiss = { showAudioRoutingDialog = false },
            appSettings = appSettings,
            context = context,
            haptic = haptic
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MaterialPlayerChip(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(16.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    height: Dp = 32.dp,
    extraScale: Float = 1f,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "materialPlayerChipPressScale"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale * extraScale
                scaleY = pressScale * extraScale
            }
            .clip(shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .height(height)
                .padding(horizontal = if (height < 30.dp) 10.dp else 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(6.dp))
            }
            label()
        }
    }
}

/**
 * Ambient artwork backdrop for the Material player.
 *
 * Uses two offset, counter-drifting cover crops beneath a single blur pass (plus an average-colour
 * tint and theme-aware scrim) for a dynamic ambient effect without regressing sheet close speed.
 * Heavy blur is gated via [blurAlpha] and [animateMotion] so collapsing skips RenderEffect work.
 */
@Composable
private fun MaterialAmbientBackdrop(
    artworkUri: Uri?,
    accentColor: Color?,
    intensity: Float,
    baseColor: Color,
    blurAlpha: Float = 1f,
    animateMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clampedIntensity = intensity.coerceIn(0f, 1f)
    val clampedBlurAlpha = blurAlpha.coerceIn(0f, 1f)

    var phase = 0f
    if (animateMotion && clampedBlurAlpha > 0.002f) {
        val infiniteTransition = rememberInfiniteTransition(label = "materialAmbientDrift")
        val animatedPhase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * kotlin.math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "materialAmbientPhase"
        )
        phase = animatedPhase
    }

    val isLightSurface = baseColor.luminance() >= 0.5f

    Box(modifier = modifier.background(baseColor)) {
        if (artworkUri != null && clampedBlurAlpha > 0.002f) {
            val request = remember(artworkUri, context) {
                ImageRequest.Builder(context)
                    .data(artworkUri)
                    .size(96, 96)
                    .crossfade(400)
                    .build()
            }
            val driftX = kotlin.math.cos(phase.toDouble()).toFloat()
            val driftY = kotlin.math.sin(phase.toDouble()).toFloat()
            val blurStrength = if (isLightSurface) 0.45f else 1f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = clampedIntensity * clampedBlurAlpha * blurStrength }
                    .blur(80.dp)
            ) {
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.48f
                            scaleY = 1.48f
                            translationX = (-size.width * 0.14f) + (driftX * size.width * 0.08f)
                            translationY = (-size.height * 0.16f) + (driftY * size.height * 0.08f)
                            rotationZ = -8f + (driftY * 6f)
                        }
                )
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = -1.62f
                            scaleY = 1.62f
                            translationX = (size.width * 0.18f) - (driftX * size.width * 0.10f)
                            translationY = (size.height * 0.20f) - (driftY * size.height * 0.10f)
                            rotationZ = 164f - (driftY * 7f)
                            alpha = 0.72f
                        }
                )
            }
        }

        accentColor?.let { accent ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accent.copy(alpha = (if (isLightSurface) 0.28f else 0.48f) * clampedIntensity),
                                accent.copy(alpha = (if (isLightSurface) 0.14f else 0.22f) * clampedIntensity),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (isLightSurface) {
                            listOf(
                                baseColor.copy(alpha = 0.72f),
                                baseColor.copy(alpha = 0.58f),
                                baseColor.copy(alpha = 0.86f)
                            )
                        } else {
                            listOf(
                                baseColor.copy(alpha = 0.42f),
                                baseColor.copy(alpha = 0.28f),
                                baseColor.copy(alpha = 0.68f)
                            )
                        }
                    )
                )
        )
    }
}

private fun androidx.compose.ui.graphics.GraphicsLayerScope.applyMaterialStagger(
    fraction: Float,
    startOffset: Float,
    span: Float,
    travelPx: Float,
    minScale: Float = 0.96f,
    extraAlpha: Float = 1f
) {
    val eased = FullPlayerCompositionPolicy.staggeredFraction(
        fraction = fraction.coerceIn(0f, 1f),
        startOffset = startOffset,
        span = span
    )
    alpha = eased * extraAlpha
    translationY = travelPx * (1f - eased)
    val scale = minScale + (1f - minScale) * eased
    scaleX = scale
    scaleY = scale
}
