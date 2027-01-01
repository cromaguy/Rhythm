/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.player

import android.app.Activity
import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.media3.common.Player
import androidx.navigation.NavController
import chromahub.rhythm.app.R
import chromahub.rhythm.app.features.local.presentation.navigation.Screen
import chromahub.rhythm.app.features.local.presentation.screens.LibraryTab
import chromahub.rhythm.app.network.CanvasArtwork
import chromahub.rhythm.app.shared.data.model.Album
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.Artist
import chromahub.rhythm.app.shared.data.model.LyricsData
import chromahub.rhythm.app.shared.data.model.PlaybackLocation
import chromahub.rhythm.app.shared.data.model.Playlist
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.data.model.UserAudioDevice
import chromahub.rhythm.app.shared.data.model.findAlbumForSong
import chromahub.rhythm.app.shared.presentation.components.AudioQualityBadges
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.AddToPlaylistBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.ArtistChooserBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.AudioBookmarksBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.DeviceConfigurationBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.ExtraControlBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.LyricsOptionAction
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.LyricsOptionsBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.LocalSongShareHandler
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.PlaybackBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.PlaybackQualityBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.PlaybackSpeedAndPitchBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.QueueBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongInfoBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongShareRequest
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.shareSongAudioFile
import chromahub.rhythm.app.shared.presentation.components.common.AutoScrollingTextOnDemand
import chromahub.rhythm.app.shared.presentation.components.common.ExpressivePlayerControlGroup
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapeTarget
import chromahub.rhythm.app.shared.presentation.components.common.M3CircularLoader
import chromahub.rhythm.app.shared.presentation.components.common.M3LinearLoader
import chromahub.rhythm.app.shared.presentation.components.common.ProgressStyle
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonType
import chromahub.rhythm.app.shared.presentation.components.common.RhythmDetailActionButton
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import chromahub.rhythm.app.shared.presentation.components.common.ShimmerBox
import chromahub.rhythm.app.shared.presentation.components.common.StyledProgressBar
import chromahub.rhythm.app.shared.presentation.components.common.ThumbStyle
import chromahub.rhythm.app.shared.presentation.components.common.WaveSlider
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShapeFor
import chromahub.rhythm.app.shared.presentation.components.dialogs.AutoEQSuggestionDialog
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.lyrics.LyricsEditorBottomSheet
import chromahub.rhythm.app.shared.presentation.components.lyrics.LyricsInteractionPolicy
import chromahub.rhythm.app.shared.presentation.components.lyrics.LyricsShareCardSheet
import chromahub.rhythm.app.shared.presentation.components.lyrics.RhythmPlayerLyricsPanel
import chromahub.rhythm.app.shared.presentation.components.player.CanvasArtworkPlayer
import chromahub.rhythm.app.shared.presentation.components.player.FullPlayerCompositionPolicy
import chromahub.rhythm.app.shared.presentation.components.player.FullPlayerRuntimePolicy
import chromahub.rhythm.app.shared.presentation.components.player.MaterialControlsOrderBottomSheet
import chromahub.rhythm.app.shared.presentation.components.player.PlayerArtworkColorPolicy
import chromahub.rhythm.app.shared.presentation.components.player.PlayerArtworkThemeTokens
import chromahub.rhythm.app.shared.presentation.components.player.SleepTimerBottomSheetNew
import chromahub.rhythm.app.shared.presentation.components.player.formatDuration
import chromahub.rhythm.app.shared.presentation.components.player.resolvePlayerButtonDescriptor
import chromahub.rhythm.app.shared.presentation.screens.settings.AudioRoutingDialog
import chromahub.rhythm.app.shared.presentation.theme.dynamic.LocalRhythmDynamicTheme
import chromahub.rhythm.app.shared.presentation.theme.dynamic.isReactiveTakeoverActive
import chromahub.rhythm.app.util.ArtistSeparator
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.windowScreenHeightDp
import chromahub.rhythm.app.util.windowScreenWidthDp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Stable
private class MaterialPlayerUiState {
    var showQueueSheet by mutableStateOf(false)
    var showDeviceOutputSheet by mutableStateOf(false)
    var showSongInfoSheet by mutableStateOf(false)
    var showPlaybackQualitySheet by mutableStateOf(false)
    var showAudioRoutingDialog by mutableStateOf(false)
    var candidateArtists by mutableStateOf<List<Artist>>(emptyList())
    var showArtistChooserSheet by mutableStateOf(false)
    var showCompactChipsSheet by mutableStateOf(false)
    var selectedSongForPlaylist by mutableStateOf<Song?>(null)
    var showAddToPlaylistSheetInternal by mutableStateOf(false)
    var showAutoEQSuggestion by mutableStateOf(false)
    var detectedDevice by mutableStateOf<UserAudioDevice?>(null)
    var showDeviceConfig by mutableStateOf(false)
    var showSleepTimerBottomSheet by mutableStateOf(false)
    var showLyricsEditorDialog by mutableStateOf(false)
    var showPlaybackSpeedDialog by mutableStateOf(false)
    var showPlaybackPitchDialog by mutableStateOf(false)
    var showBookmarksSheet by mutableStateOf(false)
    var showMaterialControlsOrderSheet by mutableStateOf(false)
    var pendingMetadataEditCompleteCallback by mutableStateOf<((Boolean) -> Unit)?>(null)
    var isAutoFetchingMissingArtwork by mutableStateOf(false)
    var fetchedAutoArtworkUriStr by mutableStateOf<String?>(null)
    var showAutoFetchEmbedDialog by mutableStateOf(false)
    var pendingAutoFetchSong by mutableStateOf<Song?>(null)
    var autoFetchPromptedSongIds by mutableStateOf<Set<String>>(emptySet())
    var lastNoArtworkToastTime by mutableLongStateOf(0L)
    var showLyricsView by mutableStateOf(false)
    var qualityBadgeRevealToken by mutableIntStateOf(0)
    var lyricsFocusControlsVisible by mutableStateOf(true)
    var lastLyricsInteractionTime by mutableLongStateOf(System.currentTimeMillis())
    var suppressNextLyricsTap by mutableStateOf(false)
    var manualSyncOffsetMs by mutableLongStateOf(0L)
    var showSyncTuner by mutableStateOf(false)
    var showLyricsShareCardSheet by mutableStateOf(false)
    var showLyricsOptionsSheet by mutableStateOf(false)

    fun revealLyricsControls() {
        lyricsFocusControlsVisible = true
        lastLyricsInteractionTime = System.currentTimeMillis()
    }
}

@Immutable
private data class MaterialPlayerLayoutMetrics(
    val screenHeightPx: Float,
    val isCompactHeight: Boolean,
    val isLargeHeight: Boolean,
    val isTablet: Boolean,
    val isTwoPaneLandscape: Boolean,
    val isExtraSmallWidth: Boolean,
    val isCompactWidth: Boolean,
    val albumArtFraction: Float
)

@Immutable
private data class MaterialPlayerActions(
    val triggerNextTrack: () -> Unit,
    val triggerPreviousTrack: () -> Unit,
    val openArtistForSong: (Song) -> Unit,
    val openCurrentSongAlbum: () -> Unit,
    val shareSong: () -> Unit
)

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
    onQueueClick: () -> Unit,
    appSettings: AppSettings,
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
    onVolumeChange: (Float) -> Unit = {},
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
    lyrics: LyricsData? = null,
    isLoadingLyrics: Boolean = false,
    onRetryLyrics: () -> Unit = {},
    playlists: List<Playlist> = emptyList(),
    queue: List<Song> = emptyList(),
    onSongClick: (Song) -> Unit = {},
    onSongClickAtIndex: (Int) -> Unit = { _ -> },
    onRemoveFromQueueAtIndex: (Int) -> Unit = { _ -> },
    onMoveQueueItem: (Int, Int) -> Unit = { _, _ -> },
    onNavigateToLibrary: (LibraryTab) -> Unit = {},
    showAddToPlaylistSheet: Boolean = false,
    onAddToPlaylistSheetDismiss: () -> Unit = {},
    onAddSongToPlaylist: (Song, String) -> Unit = { _, _ -> },
    onShowCreatePlaylistDialog: (Song?) -> Unit = {},
    onClearQueue: () -> Unit = {},
    isMediaLoading: Boolean = false,
    isSeeking: Boolean = false,
    albums: List<Album> = emptyList(),
    artists: List<Artist> = emptyList(),
    isStreamingMode: Boolean = false,
    swipeToDismissEnabled: Boolean = true,
    expansionFractionProvider: () -> Float = { 1f }
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val uiState = remember { MaterialPlayerUiState() }
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val artistSeparatorEnabled by appSettings.artistSeparatorEnabled.collectAsState()
    val artistSeparatorDelimiters by appSettings.artistSeparatorDelimiters.collectAsState()
    val materialAmbientBackdropEnabled by appSettings.materialAmbientBackdropEnabled.collectAsState()
    val isHeavyVisualsAllowed by appSettings.isHeavyVisualsAllowed.collectAsState()
    val playerAmbientBackdropIntensity by appSettings.playerAmbientBackdropIntensity.collectAsState()
    val playerArtworkColorIgnoreTheme by appSettings.playerArtworkColorIgnoreTheme.collectAsState()
    val themeIntensity by appSettings.themeIntensity.collectAsState()
    val forcePlayerCompactMode by appSettings.forcePlayerCompactMode.collectAsState()
    val gesturePlayerSwipeDismiss by appSettings.gesturePlayerSwipeDismiss.collectAsState()
    val gesturePlayerSwipeUpQueue by appSettings.gesturePlayerSwipeUpQueue.collectAsState()
    val materialMoveControlsUp by appSettings.materialMoveControlsUp.collectAsState()
    val materialAutoHideLyricsControls by appSettings.materialAutoHideLyricsControls.collectAsState()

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

    val isDoomTakeover = LocalRhythmDynamicTheme.current.isReactiveTakeoverActive()

    val effectiveColorScheme = if (!isDoomTakeover && playerArtworkColorIgnoreTheme && artworkThemeTokens != null) {
        artworkThemeTokens!!.colorScheme
    } else {
        MaterialTheme.colorScheme
    }
    val targetPlayerBackgroundColor = when {
        isDoomTakeover -> lerp(
            effectiveColorScheme.surfaceContainerLow,
            effectiveColorScheme.primaryContainer,
            if (isDarkTheme) 0.18f else 0.14f
        )
        playerArtworkColorIgnoreTheme && artworkThemeTokens != null -> effectiveColorScheme.surfaceContainerLow
        else -> BottomSheetDefaults.ContainerColor
    }
    val playerBackgroundColor by animateColorAsState(
        targetValue = targetPlayerBackgroundColor,
        animationSpec = tween(durationMillis = if (isDoomTakeover) 160 else 360, easing = FastOutSlowInEasing),
        label = "materialPlayerBackgroundColor"
    )
    val ambientArtworkColor = if (!isDoomTakeover && playerArtworkColorIgnoreTheme) {
        artworkThemeTokens?.averageColor
    } else {
        effectiveColorScheme.primary
    }
    val playerArtworkShape = rememberExpressiveShapeFor(
        ExpressiveShapeTarget.PLAYER_ART,
        RoundedCornerShape(28.dp)
    )

    val screenHeightDp = windowScreenHeightDp()
    val screenWidthDp = windowScreenWidthDp()
    val isCompactHeight = forcePlayerCompactMode || screenHeightDp < 600
    val isLargeHeight = screenHeightDp > 800
    val isTablet = screenWidthDp >= 600
    val isLandscapeTablet = isTablet && screenWidthDp > screenHeightDp
    val isTwoPaneLandscape = isLandscapeTablet || (screenWidthDp > screenHeightDp && screenWidthDp >= 500)
    val isExtraSmallWidth = screenWidthDp < 360
    val isCompactWidth = forcePlayerCompactMode || screenWidthDp < 400
    val metrics = MaterialPlayerLayoutMetrics(
        screenHeightPx = with(density) { screenHeightDp.dp.toPx() },
        isCompactHeight = isCompactHeight,
        isLargeHeight = isLargeHeight,
        isTablet = isTablet,
        isTwoPaneLandscape = isTwoPaneLandscape,
        isExtraSmallWidth = isExtraSmallWidth,
        isCompactWidth = isCompactWidth,
        albumArtFraction = when {
            isCompactHeight -> 0.78f
            isExtraSmallWidth -> 0.90f
            isCompactWidth -> 0.92f
            isLargeHeight -> 1.0f
            else -> 0.95f
        }
    )

    var showLoaderInPlayPauseButton by remember { mutableStateOf(false) }
    LaunchedEffect(isMediaLoading, isSeeking) {
        showLoaderInPlayPauseButton = isMediaLoading || isSeeking
    }

    val lyricsActive = showLyrics && uiState.showLyricsView
    val hasAnyLyrics = remember(lyrics, isLoadingLyrics) {
        !isLoadingLyrics && lyrics != null && (
            !lyrics.plainLyrics.isNullOrBlank() ||
                !lyrics.syncedLyrics.isNullOrBlank() ||
                lyrics.getWordByWordLyricsOrNull() != null
            )
    }
    val hasSyncedLyrics = remember(lyrics, isLoadingLyrics) {
        !isLoadingLyrics && (
            lyrics?.syncedLyrics?.isNotBlank() == true ||
                lyrics?.getWordByWordLyricsOrNull() != null
            )
    }
    val showLyricsOptionsBar = lyricsActive && hasAnyLyrics
    val allowAutoHideLyricsControls = materialAutoHideLyricsControls && !isTablet && !isTwoPaneLandscape
    val allowLyricsFocusAutoHide = materialAutoHideLyricsControls
    val showSecondaryLyricsChrome = !lyricsActive || !allowAutoHideLyricsControls || uiState.lyricsFocusControlsVisible

    val isSheetPastHalf by remember(expansionFractionProvider, swipeToDismissEnabled) {
        derivedStateOf { swipeToDismissEnabled || expansionFractionProvider() >= 0.5f }
    }
    val isPlayerActive by remember(swipeToDismissEnabled, expansionFractionProvider) {
        derivedStateOf { swipeToDismissEnabled || expansionFractionProvider() > 0.5f }
    }
    val isSheetFullyExtended by remember(expansionFractionProvider, swipeToDismissEnabled) {
        derivedStateOf { swipeToDismissEnabled || expansionFractionProvider() >= 0.96f }
    }
    val isStatusLight = effectiveColorScheme.surfaceContainerLow.luminance() > 0.5f

    val runDynamicAmbientBlur = FullPlayerRuntimePolicy.shouldRunAmbientEffects(
        backdropEnabled = materialAmbientBackdropEnabled,
        isSheetVisible = isSheetFullyExtended,
        swipeToDismissEnabled = swipeToDismissEnabled
    )
    val backdropBlurAlphaAnim = remember {
        Animatable(if (swipeToDismissEnabled) 1f else 0f)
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
    val entranceAnim = remember { Animatable(0f) }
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

    var swipeOffsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isSwipeDismissing by remember { mutableStateOf(false) }
    val dismissTargetOffset = metrics.screenHeightPx * 1.18f
    val swipeDismissThreshold = metrics.screenHeightPx * 0.16f

    val animatedSwipeOffsetState = animateFloatAsState(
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
    val showSwipeIndicator by remember { derivedStateOf { swipeOffsetY > 16f } }
    val isPastThreshold by remember { derivedStateOf { swipeOffsetY > swipeDismissThreshold } }

    // Track queue navigation direction synchronously so AnimatedContent receives the updated direction on frame 1.
    val prevQueuePosRef = remember { intArrayOf(queuePosition) }
    val prevTrackIdRef = remember { arrayOf<String?>(song?.id) }
    val pendingTrackDirectionRef = remember { intArrayOf(0) }
    val pendingTrackDirectionAtMsRef = remember { longArrayOf(0L) }
    val queueDirection = remember(song?.id) {
        val prevId = prevTrackIdRef[0]
        val prevPos = prevQueuePosRef[0]
        val nowMs = android.os.SystemClock.elapsedRealtime()
        val rawPending = pendingTrackDirectionRef[0]
        val pending = if (rawPending != 0 && (nowMs - pendingTrackDirectionAtMsRef[0]) <= 2500L) {
            rawPending
        } else {
            0
        }
        val resolved = if (song != null && prevId != null && song.id != prevId) {
            MaterialPlayerControlsPolicy.resolveQueueNavigationDirection(
                currentPosition = queuePosition,
                previousPosition = prevPos,
                queueTotal = queueTotal,
                explicitDirection = pending,
                isShuffleEnabled = isShuffleEnabled
            )
        } else {
            1
        }
        pendingTrackDirectionRef[0] = 0
        pendingTrackDirectionAtMsRef[0] = 0L
        prevTrackIdRef[0] = song?.id
        prevQueuePosRef[0] = queuePosition
        resolved
    }
    SideEffect {
        prevQueuePosRef[0] = queuePosition
        prevTrackIdRef[0] = song?.id
    }

    val songShareHandler = LocalSongShareHandler.current
    val actions = MaterialPlayerActions(
        triggerNextTrack = {
            pendingTrackDirectionRef[0] = 1
            pendingTrackDirectionAtMsRef[0] = android.os.SystemClock.elapsedRealtime()
            onSkipNext()
        },
        triggerPreviousTrack = {
            pendingTrackDirectionRef[0] = -1
            pendingTrackDirectionAtMsRef[0] = android.os.SystemClock.elapsedRealtime()
            onSkipPrevious()
        },
        openArtistForSong = { currentSong ->
            openMaterialArtistForSong(
                currentSong = currentSong,
                artists = artists,
                artistSeparatorDelimiters = artistSeparatorDelimiters,
                artistSeparatorEnabled = artistSeparatorEnabled,
                navController = navController,
                isStreamingMode = isStreamingMode,
                uiState = uiState
            )
        },
        openCurrentSongAlbum = {
            song?.let { currentSong ->
                val albumForSong = albums.findAlbumForSong(currentSong)
                if (albumForSong != null) {
                    navigateToMaterialAlbum(albumForSong.id, albumForSong.title, navController, isStreamingMode)
                } else {
                    val fallbackAlbumId = currentSong.albumId.takeIf { it.isNotBlank() }
                        ?: if (isStreamingMode) {
                            val serviceId = currentSong.id.substringBefore("::", "JELLYFIN")
                            "$serviceId::album::${currentSong.artist}::${currentSong.album}"
                        } else {
                            "unknown_${currentSong.album}"
                        }
                    navigateToMaterialAlbum(fallbackAlbumId, currentSong.album, navController, isStreamingMode)
                }
            }
        },
        shareSong = {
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
    )

    MaterialPlayerEffects(
        song = song,
        isPlaying = isPlaying,
        location = location,
        showLyrics = showLyrics,
        lyricsActive = lyricsActive,
        allowAutoHideLyricsControls = allowLyricsFocusAutoHide,
        isSheetPastHalf = isSheetPastHalf,
        isPlayerActive = isPlayerActive,
        isStatusLight = isStatusLight,
        isDarkTheme = isDarkTheme,
        isStreamingMode = isStreamingMode,
        appSettings = appSettings,
        musicViewModel = musicViewModel,
        onPlayPause = onPlayPause,
        onRefreshDevices = onRefreshDevices,
        onStopDeviceMonitoring = onStopDeviceMonitoring,
        uiState = uiState
    )

    MaterialPlayerQueueAndDeviceSheets(
        song = song,
        location = location,
        locations = locations,
        volume = volume,
        queue = queue,
        queuePosition = queuePosition,
        playlists = playlists,
        isShuffleEnabled = isShuffleEnabled,
        repeatMode = repeatMode,
        showAddToPlaylistSheet = showAddToPlaylistSheet,
        appSettings = appSettings,
        musicViewModel = musicViewModel,
        navController = navController,
        onLocationSelect = onLocationSelect,
        onVolumeChange = onVolumeChange,
        onRefreshDevices = onRefreshDevices,
        onStopDeviceMonitoring = onStopDeviceMonitoring,
        onSongClick = onSongClick,
        onSongClickAtIndex = onSongClickAtIndex,
        onRemoveFromQueueAtIndex = onRemoveFromQueueAtIndex,
        onMoveQueueItem = onMoveQueueItem,
        onNavigateToLibrary = onNavigateToLibrary,
        onClearQueue = onClearQueue,
        onToggleShuffle = onToggleShuffle,
        onToggleRepeat = onToggleRepeat,
        onAddToPlaylistSheetDismiss = onAddToPlaylistSheetDismiss,
        onAddSongToPlaylist = onAddSongToPlaylist,
        onShowCreatePlaylistDialog = onShowCreatePlaylistDialog,
        uiState = uiState
    )

    MaterialPlayerControlAndToolSheets(
        song = song,
        isPlaying = isPlaying,
        isFavorite = isFavorite,
        progress = progress,
        lyrics = lyrics,
        appSettings = appSettings,
        musicViewModel = musicViewModel,
        navController = navController,
        metrics = metrics,
        onToggleFavorite = onToggleFavorite,
        onAddToPlaylist = onAddToPlaylist,
        onLyricsSeek = onLyricsSeek,
        actions = actions,
        uiState = uiState
    )

    MaterialPlayerMetadataAndDeviceModals(
        song = song,
        location = location,
        lyrics = lyrics,
        isStreamingMode = isStreamingMode,
        appSettings = appSettings,
        musicViewModel = musicViewModel,
        navController = navController,
        uiState = uiState
    )

    val lyricsNestedScrollConnection = remember(lyricsActive, allowLyricsFocusAutoHide) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (lyricsActive && allowLyricsFocusAutoHide) {
                    uiState.revealLyricsControls()
                }
                return Offset.Zero
            }
        }
    }

    val rootBoxModifier = modifier
        .then(
            if (swipeToDismissEnabled) {
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val swipeProgress = (animatedSwipeOffsetState.value / metrics.screenHeightPx).coerceIn(0f, 1f)
                        val swipeScale = 1f - (swipeProgress * 0.10f)
                        val swipeAlpha = 1f - (swipeProgress * 0.42f)
                        val swipeCornerRadius = (swipeProgress * 26f).dp
                        alpha = swipeAlpha
                        translationY = animatedSwipeOffsetState.value
                        scaleX = swipeScale
                        scaleY = swipeScale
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
                                    if (dragAmount > 0) {
                                        change.consume()
                                        val currentSwipeProgress = (swipeOffsetY / metrics.screenHeightPx).coerceIn(0f, 1f)
                                        val dragResistance = (1f - (currentSwipeProgress * 0.35f)).coerceAtLeast(0.55f)
                                        swipeOffsetY = (swipeOffsetY + dragAmount * dragResistance).coerceIn(0f, dismissTargetOffset)
                                        velocityTracker = (dragAmount * 0.55f) + (velocityTracker * 0.45f)
                                    }
                                },
                                onDragEnd = {
                                    isDragging = false
                                    val fastSwipeThreshold = 900f
                                    val shouldDismiss = swipeOffsetY > swipeDismissThreshold ||
                                        (velocityTracker > fastSwipeThreshold && swipeOffsetY > metrics.screenHeightPx * 0.03f)
                                    if (shouldDismiss) {
                                        HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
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
        )
        .nestedScroll(lyricsNestedScrollConnection)
        .pointerInput(allowLyricsFocusAutoHide, lyricsActive) {
            if (allowLyricsFocusAutoHide && lyricsActive) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.changedToDownIgnoreConsumed() }) {
                            uiState.suppressNextLyricsTap = !uiState.lyricsFocusControlsVisible
                            uiState.revealLyricsControls()
                        } else if (uiState.lyricsFocusControlsVisible && event.changes.any { it.pressed }) {
                            uiState.lastLyricsInteractionTime = System.currentTimeMillis()
                        }
                    }
                }
            }
        }

    Box(modifier = rootBoxModifier) {
        MaterialTheme(colorScheme = effectiveColorScheme) {
            if (materialAmbientBackdropEnabled || isDoomTakeover) {
                chromahub.rhythm.app.shared.presentation.components.player.AmbientBackdrop(
                    artworkUri = if (isDoomTakeover) null else song?.artworkUri,
                    accentColor = ambientArtworkColor,
                    intensity = if (isDoomTakeover) 0.85f else playerAmbientBackdropIntensity,
                    baseColor = playerBackgroundColor,
                    blurAlpha = if (isDoomTakeover) 1f else backdropBlurAlphaAnim.value,
                    animateMotion = runDynamicAmbientBlur && isHeavyVisualsAllowed,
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
                MaterialPlayerDragHandle(
                    showSecondaryLyricsChrome = showSecondaryLyricsChrome,
                    swipeToDismissEnabled = swipeToDismissEnabled,
                    gesturePlayerSwipeDismiss = gesturePlayerSwipeDismiss,
                    context = context,
                    haptic = haptic,
                    onBack = onBack
                )

                val controlsBarContent: @Composable (Modifier) -> Unit = { barModifier ->
                    AnimatedContent(
                        targetState = showLyricsOptionsBar,
                        transitionSpec = {
                            val dir = if (materialMoveControlsUp) -1 else 1
                            (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 3 * dir })
                                .togetherWith(
                                    fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                                        slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 3 * dir }
                                )
                        },
                        modifier = barModifier,
                        label = "materialActionBarModeTransition"
                    ) { showingLyricsBar ->
                        if (showingLyricsBar) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val syncTunerContent: @Composable () -> Unit = {
                                    AnimatedVisibility(
                                        visible = hasSyncedLyrics && uiState.showSyncTuner,
                                        enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) +
                                            fadeIn(tween(200, easing = FastOutSlowInEasing)),
                                        exit = shrinkVertically(tween(160, easing = FastOutSlowInEasing)) +
                                            fadeOut(tween(160, easing = FastOutSlowInEasing))
                                    ) {
                                        MaterialLyricsSyncTunerBar(
                                            manualSyncOffsetMs = uiState.manualSyncOffsetMs,
                                            onNudgeOffset = { deltaMs ->
                                                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                                uiState.revealLyricsControls()
                                                uiState.manualSyncOffsetMs = LyricsInteractionPolicy.nudgeSyncOffsetMs(
                                                    currentOffsetMs = uiState.manualSyncOffsetMs,
                                                    deltaMs = deltaMs
                                                )
                                            },
                                            onResetOffset = {
                                                HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                                uiState.revealLyricsControls()
                                                uiState.manualSyncOffsetMs = 0L
                                            }
                                        )
                                    }
                                }
                                if (!materialMoveControlsUp) {
                                    syncTunerContent()
                                }
                                MaterialLyricsActionBar(
                                    hasSyncedLyrics = hasSyncedLyrics,
                                    showSyncTuner = uiState.showSyncTuner,
                                    onExitLyrics = {
                                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                        uiState.showLyricsView = false
                                        uiState.showSyncTuner = false
                                        uiState.showLyricsOptionsSheet = false
                                        uiState.revealLyricsControls()
                                    },
                                    onToggleSyncTuner = { enabled ->
                                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                        uiState.revealLyricsControls()
                                        uiState.showSyncTuner = enabled
                                    },
                                    onEditLyrics = {
                                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                        uiState.revealLyricsControls()
                                        uiState.showLyricsEditorDialog = true
                                    },
                                    onOpenOptions = {
                                        HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                        uiState.revealLyricsControls()
                                        uiState.showLyricsOptionsSheet = true
                                    }
                                )
                                if (materialMoveControlsUp) {
                                    syncTunerContent()
                                }
                            }
                        } else {
                            MaterialPlayerActionBar(
                                song = song,
                                location = location,
                                queuePosition = queuePosition,
                                queueTotal = queueTotal,
                                showLyrics = showLyrics,
                                lyricsActive = lyricsActive,
                                isFavorite = isFavorite,
                                isShuffleEnabled = isShuffleEnabled,
                                repeatMode = repeatMode,
                                appSettings = appSettings,
                                musicViewModel = musicViewModel,
                                navController = navController,
                                onQueueClick = onQueueClick,
                                onToggleFavorite = onToggleFavorite,
                                onToggleShuffle = onToggleShuffle,
                                onToggleRepeat = onToggleRepeat,
                                onAddToPlaylist = onAddToPlaylist,
                                actions = actions,
                                uiState = uiState,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                val topControlsBar: @Composable ColumnScope.(Modifier) -> Unit = { extraModifier ->
                    if (materialMoveControlsUp) {
                        AnimatedVisibility(
                            visible = showSecondaryLyricsChrome || showLyricsOptionsBar,
                            enter = fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                                expandVertically(tween(520, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(360, easing = FastOutSlowInEasing)) +
                                shrinkVertically(tween(520, easing = FastOutSlowInEasing))
                        ) {
                            controlsBarContent(
                                extraModifier.graphicsLayer {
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

                if (!metrics.isTwoPaneLandscape) {
                    topControlsBar(Modifier.padding(horizontal = 16.dp, vertical = 2.dp))
                }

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
                                if (!change.pressed || change.isConsumed) break
                                val delta = change.positionChange()
                                totalDx += delta.x
                                totalDy += delta.y
                                if (!lockedUpward) {
                                    if (kotlin.math.abs(totalDx) > touchSlop && kotlin.math.abs(totalDx) > kotlin.math.abs(totalDy)) break
                                    if (totalDy > touchSlop) break
                                    if (totalDy < -touchSlop && kotlin.math.abs(totalDy) > kotlin.math.abs(totalDx)) {
                                        lockedUpward = true
                                    }
                                }
                                if (lockedUpward) {
                                    change.consume()
                                }
                            }
                            if (lockedUpward && -totalDy >= queueSwipeThresholdPx) {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                uiState.showQueueSheet = true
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
                    MaterialPlayerSwipeDismissIndicator(
                        visible = showSwipeIndicator,
                        isPastThreshold = isPastThreshold,
                        swipeProgress = (swipeOffsetY / swipeDismissThreshold).coerceIn(0f, 1f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 16.dp)
                    )

                    val artworkContent: @Composable () -> Unit = {
                        MaterialPlayerArtworkOrLyricsStage(
                            song = song,
                            isPlaying = isPlaying,
                            progress = progress,
                            onPlayPause = onPlayPause,
                            lyricsActive = lyricsActive,
                            showLyrics = showLyrics,
                            onlineOnlyLyrics = onlineOnlyLyrics,
                            lyrics = lyrics,
                            isLoadingLyrics = isLoadingLyrics,
                            onRetryLyrics = onRetryLyrics,
                            onLyricsSeek = onLyricsSeek,
                            allowAutoHideLyricsControls = allowLyricsFocusAutoHide,
                            canvasArtwork = canvasArtwork,
                            canvasLoading = canvasLoading,
                            playerArtworkShape = playerArtworkShape,
                            queueDirection = queueDirection,
                            animatedSwipeOffsetProvider = { animatedSwipeOffsetState.value },
                            localEntranceProvider = localEntranceProvider,
                            metrics = metrics,
                            appSettings = appSettings,
                            musicViewModel = musicViewModel,
                            navController = navController,
                            actions = actions,
                            uiState = uiState
                        )
                    }

                    val songInfoContent: @Composable () -> Unit = {
                        MaterialPlayerSongInfo(
                            song = song,
                            showSecondaryLyricsChrome = showSecondaryLyricsChrome,
                            playerBackgroundColor = playerBackgroundColor,
                            queueDirection = queueDirection,
                            localEntranceProvider = localEntranceProvider,
                            metrics = metrics,
                            appSettings = appSettings,
                            musicViewModel = musicViewModel,
                            actions = actions,
                            uiState = uiState
                        )
                    }

                    val controlsContent: @Composable () -> Unit = {
                        MaterialPlayerPlaybackControls(
                            song = song,
                            isPlaying = isPlaying,
                            showLoaderInPlayPauseButton = showLoaderInPlayPauseButton,
                            progress = progress,
                            showSecondaryLyricsChrome = showSecondaryLyricsChrome,
                            materialMoveControlsUp = materialMoveControlsUp,
                            animatedSwipeOffsetProvider = { animatedSwipeOffsetState.value },
                            localEntranceProvider = localEntranceProvider,
                            metrics = metrics,
                            appSettings = appSettings,
                            musicViewModel = musicViewModel,
                            onPlayPause = onPlayPause,
                            onSeek = onSeek,
                            actions = actions
                        )
                    }

                    val bottomControlsBar: @Composable ColumnScope.() -> Unit = {
                        if (!materialMoveControlsUp) {
                            AnimatedVisibility(
                                visible = showSecondaryLyricsChrome || showLyricsOptionsBar,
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
                                    Spacer(modifier = Modifier.height(if (metrics.isCompactHeight) 8.dp else 16.dp))
                                }
                            }
                        }
                    }

                    if (metrics.isTwoPaneLandscape) {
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
                                    .padding(end = if (metrics.isTablet) 16.dp else 8.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                topControlsBar(Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                                AnimatedVisibility(
                                    visible = showSecondaryLyricsChrome,
                                    enter = fadeIn(tween(420, easing = FastOutSlowInEasing)) +
                                        expandVertically(tween(520, easing = FastOutSlowInEasing)),
                                    exit = fadeOut(tween(360, easing = FastOutSlowInEasing)) +
                                        shrinkVertically(tween(520, easing = FastOutSlowInEasing))
                                ) {
                                    Spacer(modifier = Modifier.height(if (metrics.isCompactHeight) 8.dp else 18.dp))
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
                            AnimatedVisibility(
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
}

private fun openMaterialArtistForSong(
    currentSong: Song,
    artists: List<Artist>,
    artistSeparatorDelimiters: String,
    artistSeparatorEnabled: Boolean,
    navController: NavController,
    isStreamingMode: Boolean,
    uiState: MaterialPlayerUiState
) {
    val artistNames = ArtistSeparator.splitArtistNames(
        artistName = currentSong.artist,
        delimiters = artistSeparatorDelimiters,
        enabled = artistSeparatorEnabled
    )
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
                navController.navigate("streaming_artist/${Uri.encode(artistId)}?artistName=${Uri.encode(artistName)}") {
                    launchSingleTop = true
                }
            } else {
                navController.navigate(Screen.ArtistDetail.createRoute(artistName))
            }
        } catch (e: Exception) {
            Log.e("MaterialPlayerScreen", "Failed to navigate to artist detail", e)
        }
    } else {
        uiState.candidateArtists = artistNames.map { name ->
            artists.firstOrNull { it.name.trim().equals(name.trim(), ignoreCase = true) }
                ?: Artist(id = name.trim(), name = name.trim())
        }
        uiState.showArtistChooserSheet = true
    }
}

private fun navigateToMaterialAlbum(
    id: String,
    title: String,
    navController: NavController,
    isStreamingMode: Boolean
) {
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
            navController.navigate("streaming_album/${Uri.encode(id)}?albumName=${Uri.encode(title)}") {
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

@Composable
private fun MaterialPlayerEffects(
    song: Song?,
    isPlaying: Boolean,
    location: PlaybackLocation?,
    showLyrics: Boolean,
    lyricsActive: Boolean,
    allowAutoHideLyricsControls: Boolean,
    isSheetPastHalf: Boolean,
    isPlayerActive: Boolean,
    isStatusLight: Boolean,
    isDarkTheme: Boolean,
    isStreamingMode: Boolean,
    appSettings: AppSettings,
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    onPlayPause: () -> Unit,
    onRefreshDevices: () -> Unit,
    onStopDeviceMonitoring: () -> Unit,
    uiState: MaterialPlayerUiState
) {
    val context = LocalContext.current
    val useSystemVolume by appSettings.useSystemVolume.collectAsState()
    val stopPlaybackOnZeroVolume by appSettings.stopPlaybackOnZeroVolume.collectAsState()
    val keepScreenOnLyrics by appSettings.keepScreenOnLyrics.collectAsState()
    val autoFetchArtwork by appSettings.autoFetchArtwork.collectAsState()
    val latestSong by rememberUpdatedState(song)

    var systemVolume by remember { mutableFloatStateOf(0.5f) }
    var wasPausedByZeroVolume by remember { mutableStateOf(false) }

    LaunchedEffect(useSystemVolume) {
        if (useSystemVolume) {
            musicViewModel.setVolume(1f)
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            systemVolume = if (maxVolume > 0) currentVolume.toFloat() / maxVolume.toFloat() else 0f

            val volumeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    val cv = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    val mv = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                    systemVolume = if (mv > 0) cv.toFloat() / mv.toFloat() else 0f
                }
            }
            context.contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                volumeObserver
            )
            try {
                awaitCancellation()
            } finally {
                context.contentResolver.unregisterContentObserver(volumeObserver)
            }
        }
    }

    LaunchedEffect(systemVolume, isPlaying) {
        if (useSystemVolume && stopPlaybackOnZeroVolume) {
            if (systemVolume > 0f && !isPlaying && wasPausedByZeroVolume) {
                onPlayPause()
                wasPausedByZeroVolume = false
            } else if (systemVolume == 0f && isPlaying) {
                wasPausedByZeroVolume = true
            }
        }
    }

    LaunchedEffect(Unit) {
        onRefreshDevices()
    }

    LaunchedEffect(location) {
        if (location != null && location.id != "speaker") {
            val matchedDevice = musicViewModel.findMatchingUserDevice(location.name)
            val activeDevice = musicViewModel.getActiveAudioDevice()
            if (matchedDevice != null && musicViewModel.shouldShowAutoEQSuggestion(matchedDevice.id)) {
                val isAlreadyActive = activeDevice?.id == matchedDevice.id &&
                    matchedDevice.autoEQProfileName != null
                if (!isAlreadyActive) {
                    uiState.detectedDevice = matchedDevice
                    uiState.showAutoEQSuggestion = true
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopDeviceMonitoring()
        }
    }

    LaunchedEffect(showLyrics) {
        if (!showLyrics && uiState.showLyricsView) {
            uiState.showLyricsView = false
        }
    }

    val artworkValidation = rememberArtworkValidation(song?.artworkUri, context)
    LaunchedEffect(song?.id, autoFetchArtwork, artworkValidation) {
        val currentSong = song
        val alreadyPrompted = currentSong != null && currentSong.id in uiState.autoFetchPromptedSongIds
        if (autoFetchArtwork && currentSong != null && artworkValidation == false && !uiState.isAutoFetchingMissingArtwork && !alreadyPrompted) {
            uiState.autoFetchPromptedSongIds = uiState.autoFetchPromptedSongIds + currentSong.id
            uiState.isAutoFetchingMissingArtwork = true
            musicViewModel.autoFetchArtworkForSong(currentSong) { success, uriStr ->
                uiState.isAutoFetchingMissingArtwork = false
                if (success && uriStr != null) {
                    if (isStreamingMode) {
                        if (latestSong?.id == currentSong.id) {
                            val artUri = uriStr.toUri()
                            musicViewModel.updateCurrentSongMetadata(currentSong.copy(artworkUri = artUri))
                            Toast.makeText(
                                context,
                                context.getString(R.string.expressiveplayerscreen_artwork_applied),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        uiState.pendingAutoFetchSong = currentSong
                        uiState.fetchedAutoArtworkUriStr = uriStr
                        uiState.showAutoFetchEmbedDialog = true
                    }
                } else {
                    val now = SystemClock.elapsedRealtime()
                    if (now - uiState.lastNoArtworkToastTime > 5000) {
                        uiState.lastNoArtworkToastTime = now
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

    val shouldKeepScreenOn = keepScreenOnLyrics && lyricsActive
    val activity = context as? Activity
    DisposableEffect(shouldKeepScreenOn) {
        if (shouldKeepScreenOn && activity != null) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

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

    LaunchedEffect(song?.id) {
        uiState.manualSyncOffsetMs = 0L
        uiState.showSyncTuner = false
    }

    LaunchedEffect(lyricsActive, uiState.lyricsFocusControlsVisible, uiState.lastLyricsInteractionTime, allowAutoHideLyricsControls) {
        if (lyricsActive && allowAutoHideLyricsControls && uiState.lyricsFocusControlsVisible) {
            delay(5000L)
            uiState.lyricsFocusControlsVisible = false
        } else if (!lyricsActive || !allowAutoHideLyricsControls) {
            uiState.lyricsFocusControlsVisible = true
            uiState.suppressNextLyricsTap = false
        }
    }

    LaunchedEffect(isSheetPastHalf, lyricsActive) {
        if (isSheetPastHalf || !lyricsActive) {
            uiState.revealLyricsControls()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaterialPlayerQueueAndDeviceSheets(
    song: Song?,
    location: PlaybackLocation?,
    locations: List<PlaybackLocation>,
    volume: Float,
    queue: List<Song>,
    queuePosition: Int,
    playlists: List<Playlist>,
    isShuffleEnabled: Boolean,
    repeatMode: Int,
    showAddToPlaylistSheet: Boolean,
    appSettings: AppSettings,
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    navController: NavController,
    onLocationSelect: (PlaybackLocation) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onRefreshDevices: () -> Unit,
    onStopDeviceMonitoring: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongClickAtIndex: (Int) -> Unit,
    onRemoveFromQueueAtIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onNavigateToLibrary: (LibraryTab) -> Unit,
    onClearQueue: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onAddToPlaylistSheetDismiss: () -> Unit,
    onAddSongToPlaylist: (Song, String) -> Unit,
    onShowCreatePlaylistDialog: (Song?) -> Unit,
    uiState: MaterialPlayerUiState
) {
    val queueSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val addToPlaylistSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val deviceOutputSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    if (uiState.showQueueSheet && song != null) {
        QueueBottomSheet(
            currentSong = song,
            queue = queue,
            currentQueueIndex = queuePosition - 1,
            isShuffleEnabled = isShuffleEnabled,
            repeatMode = repeatMode,
            onSongClick = { selectedSong ->
                onSongClick(selectedSong)
                uiState.showQueueSheet = false
            },
            onSongClickAtIndex = { index ->
                onSongClickAtIndex(index)
                uiState.showQueueSheet = false
            },
            onDismiss = { uiState.showQueueSheet = false },
            onRemoveSongAtIndex = onRemoveFromQueueAtIndex,
            onMoveQueueItem = onMoveQueueItem,
            onAddSongsClick = {
                uiState.showQueueSheet = false
                onNavigateToLibrary(LibraryTab.SONGS)
            },
            onClearQueue = onClearQueue,
            onToggleShuffle = onToggleShuffle,
            onToggleRepeat = onToggleRepeat,
            sheetState = queueSheetState
        )
    }

    if ((showAddToPlaylistSheet || uiState.showAddToPlaylistSheetInternal) && (uiState.selectedSongForPlaylist ?: song) != null) {
        AddToPlaylistBottomSheet(
            song = uiState.selectedSongForPlaylist ?: song!!,
            playlists = playlists,
            onDismissRequest = {
                if (uiState.showAddToPlaylistSheetInternal) {
                    uiState.showAddToPlaylistSheetInternal = false
                    uiState.selectedSongForPlaylist = null
                } else {
                    onAddToPlaylistSheetDismiss()
                }
            },
            onAddToPlaylist = { playlist ->
                onAddSongToPlaylist(uiState.selectedSongForPlaylist ?: song!!, playlist.id)
                if (uiState.showAddToPlaylistSheetInternal) {
                    uiState.showAddToPlaylistSheetInternal = false
                    uiState.selectedSongForPlaylist = null
                } else {
                    onAddToPlaylistSheetDismiss()
                }
            },
            onCreateNewPlaylist = {
                val songForDialog = uiState.selectedSongForPlaylist ?: song
                if (uiState.showAddToPlaylistSheetInternal) {
                    uiState.showAddToPlaylistSheetInternal = false
                    uiState.selectedSongForPlaylist = null
                } else {
                    onAddToPlaylistSheetDismiss()
                }
                onShowCreatePlaylistDialog(songForDialog)
            },
            sheetState = addToPlaylistSheetState
        )
    }

    if (uiState.showDeviceOutputSheet) {
        val appMode by appSettings.appMode.collectAsState()
        LaunchedEffect(uiState.showDeviceOutputSheet) {
            if (uiState.showDeviceOutputSheet) {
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
                uiState.showDeviceOutputSheet = false
            },
            onVolumeChange = onVolumeChange,
            onRefreshDevices = onRefreshDevices,
            onDismiss = {
                uiState.showDeviceOutputSheet = false
                onStopDeviceMonitoring()
            },
            appSettings = appSettings,
            onNavigateToSettings = {
                uiState.showDeviceOutputSheet = false
                try {
                    navController.navigate(Screen.TunerPlayback.route)
                } catch (e: Exception) {
                    Log.e("MaterialPlayerScreen", "Failed to navigate to playback settings", e)
                }
            },
            onNavigateToGoMode = if (appMode == "STREAMING") {
                {
                    uiState.showDeviceOutputSheet = false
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
                uiState.showDeviceOutputSheet = false
                try {
                    navController.navigate(Screen.Equalizer.route)
                } catch (e: Exception) {
                    Log.e("MaterialPlayerScreen", "Failed to navigate to equalizer", e)
                }
            },
            sheetState = deviceOutputSheetState
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaterialPlayerControlAndToolSheets(
    song: Song?,
    isPlaying: Boolean,
    isFavorite: Boolean,
    progress: () -> Float,
    lyrics: LyricsData?,
    appSettings: AppSettings,
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    navController: NavController,
    metrics: MaterialPlayerLayoutMetrics,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onLyricsSeek: ((Long) -> Unit)?,
    actions: MaterialPlayerActions,
    uiState: MaterialPlayerUiState
) {
    val haptic = LocalHapticFeedback.current

    if (uiState.showCompactChipsSheet) {
        val compactChipsSheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
        val equalizerEnabled by musicViewModel.equalizerEnabled.collectAsState()
        val sleepTimerActive by musicViewModel.sleepTimerActive.collectAsState()
        val sleepTimerRemainingSeconds by musicViewModel.sleepTimerRemainingSeconds.collectAsState()

        val materialChipOrder by appSettings.materialTopActions.collectAsState()
        val materialChipHidden by appSettings.materialHiddenTopActions.collectAsState()
        ExtraControlBottomSheet(
            onDismiss = { uiState.showCompactChipsSheet = false },
            sheetState = compactChipsSheetState,
            visibleChips = MaterialPlayerControlsPolicy.resolveBarActionIds(materialChipOrder, materialChipHidden).toSet(),
            onEditControls = { uiState.showMaterialControlsOrderSheet = true },
            equalizerEnabled = equalizerEnabled,
            sleepTimerActive = sleepTimerActive,
            sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
            lyrics = lyrics,
            onAddToPlaylist = onAddToPlaylist,
            onPlaybackSpeed = { uiState.showPlaybackSpeedDialog = true },
            onPlaybackPitch = { uiState.showPlaybackPitchDialog = true },
            onEqualizer = { navController.navigate(Screen.Equalizer.route) },
            onSleepTimer = { uiState.showSleepTimerBottomSheet = true },
            onLyricsEditor = { uiState.showLyricsEditorDialog = true },
            onAlbum = actions.openCurrentSongAlbum,
            onArtist = { song?.let { actions.openArtistForSong(it) } },
            onSongInfo = { uiState.showSongInfoSheet = true },
            onShareFile = actions.shareSong,
            onBookmarks = { uiState.showBookmarksSheet = true },
            onToggleFavorite = onToggleFavorite,
            isFavorite = isFavorite,
            onToggleLyrics = { uiState.showLyricsView = !uiState.showLyricsView },
            lyricsVisible = uiState.showLyricsView,
            haptic = haptic,
            isExtraSmallWidth = metrics.isExtraSmallWidth,
            isCompactWidth = metrics.isCompactWidth
        )
    }

    if (uiState.showMaterialControlsOrderSheet) {
        MaterialControlsOrderBottomSheet(
            onDismiss = { uiState.showMaterialControlsOrderSheet = false },
            appSettings = appSettings,
            haptics = haptic
        )
    }

    if (uiState.showPlaybackSpeedDialog || uiState.showPlaybackPitchDialog) {
        val syncSpeedAndPitch by appSettings.syncSpeedAndPitch.collectAsState()
        val playbackSpeed by musicViewModel.playbackSpeed.collectAsState()
        val playbackPitch by musicViewModel.playbackPitch.collectAsState()
        PlaybackSpeedAndPitchBottomSheet(
            currentSpeed = playbackSpeed,
            currentPitch = playbackPitch,
            syncEnabled = syncSpeedAndPitch,
            onSyncChange = { appSettings.setSyncSpeedAndPitch(it) },
            onDismiss = {
                uiState.showPlaybackSpeedDialog = false
                uiState.showPlaybackPitchDialog = false
            },
            onSave = { speed, pitch ->
                musicViewModel.setPlaybackSpeed(speed)
                musicViewModel.setPlaybackPitch(pitch)
                uiState.showPlaybackSpeedDialog = false
                uiState.showPlaybackPitchDialog = false
            }
        )
    }

    if (uiState.showSleepTimerBottomSheet) {
        SleepTimerBottomSheetNew(
            onDismiss = { uiState.showSleepTimerBottomSheet = false },
            currentSong = song,
            isPlaying = isPlaying,
            musicViewModel = musicViewModel
        )
    }

    if (uiState.showBookmarksSheet) {
        val resolvedDurationMs by musicViewModel.duration.collectAsState()
        val totalDurationMs = song?.duration?.takeIf { it > 0 } ?: resolvedDurationMs.takeIf { it > 0 } ?: 0L
        val currentPositionMs = (progress().coerceIn(0f, 1f) * totalDurationMs).toLong()
        AudioBookmarksBottomSheet(
            song = song,
            currentPositionMs = currentPositionMs,
            musicViewModel = musicViewModel,
            onSeekTo = { posMs -> onLyricsSeek?.invoke(posMs) ?: musicViewModel.seekTo(posMs) },
            onDismiss = { uiState.showBookmarksSheet = false },
            haptic = haptic
        )
    }
}

@Composable
private fun MaterialPlayerMetadataAndDeviceModals(
    song: Song?,
    location: PlaybackLocation?,
    lyrics: LyricsData?,
    isStreamingMode: Boolean,
    appSettings: AppSettings,
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    navController: NavController,
    uiState: MaterialPlayerUiState
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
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
                        uiState.pendingMetadataEditCompleteCallback?.invoke(true)
                        uiState.pendingMetadataEditCompleteCallback = null
                    },
                    onError = { errorMessage ->
                        Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                        uiState.pendingMetadataEditCompleteCallback?.invoke(false)
                        uiState.pendingMetadataEditCompleteCallback = null
                    }
                )
            }
        } else {
            if (musicViewModel.pendingBatchWriteRequest.value != null) {
                musicViewModel.cancelPendingBatchMetadataWrite()
            } else {
                musicViewModel.cancelPendingMetadataWrite()
                uiState.pendingMetadataEditCompleteCallback?.invoke(false)
                uiState.pendingMetadataEditCompleteCallback = null
            }
            Toast.makeText(context, R.string.localnavigation_permission_denied_changes_saved, Toast.LENGTH_LONG).show()
        }
    }

    val lyricsWritePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            musicViewModel.completeLyricsWriteAfterPermission(
                onSuccess = {},
                onError = { errorMessage ->
                    Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                }
            )
        } else {
            musicViewModel.cancelPendingLyricsWrite()
            Toast.makeText(context, R.string.materialplayerscreen_permission_denied_could_not, Toast.LENGTH_LONG).show()
        }
    }

    if (uiState.showSongInfoSheet && song != null) {
        SongInfoBottomSheet(
            song = song,
            onDismiss = { uiState.showSongInfoSheet = false },
            appSettings = appSettings,
            isStreamingMode = isStreamingMode,
            onEditSong = { title, artist, album, genre, year, trackNumber, artworkUri, removeArtwork, albumArtist, composer, discNumber, onComplete ->
                uiState.pendingMetadataEditCompleteCallback = onComplete
                try {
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
                            }
                            uiState.pendingMetadataEditCompleteCallback?.invoke(true)
                            uiState.pendingMetadataEditCompleteCallback = null
                        },
                        onError = { errorMessage ->
                            Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                            uiState.pendingMetadataEditCompleteCallback?.invoke(false)
                            uiState.pendingMetadataEditCompleteCallback = null
                        },
                        onPermissionRequired = { pendingRequest ->
                            try {
                                val intentSenderRequest = IntentSenderRequest.Builder(pendingRequest.intentSender).build()
                                writePermissionLauncher.launch(intentSenderRequest)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Failed to request permission: ${e.message}", Toast.LENGTH_LONG).show()
                                musicViewModel.cancelPendingMetadataWrite()
                                uiState.pendingMetadataEditCompleteCallback?.invoke(false)
                                uiState.pendingMetadataEditCompleteCallback = null
                            }
                        }
                    )
                } catch (e: Exception) {
                    Toast.makeText(context, "Unexpected error: ${e.message}", Toast.LENGTH_LONG).show()
                    uiState.pendingMetadataEditCompleteCallback?.invoke(false)
                    uiState.pendingMetadataEditCompleteCallback = null
                    Log.w("MaterialPlayerScreen", "Metadata update failed for song: ${song.title}", e)
                }
            },
            onShowLyricsEditor = { uiState.showLyricsEditorDialog = true }
        )
    }

    if (uiState.showArtistChooserSheet && uiState.candidateArtists.isNotEmpty()) {
        ArtistChooserBottomSheet(
            candidateArtists = uiState.candidateArtists,
            onDismiss = { uiState.showArtistChooserSheet = false },
            onArtistSelected = { artist ->
                uiState.showArtistChooserSheet = false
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
                        navController.navigate("streaming_artist/${Uri.encode(artist.id)}?artistName=${Uri.encode(artist.name)}") {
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

    if (uiState.showLyricsEditorDialog) {
        val lyricsTimeOffset by musicViewModel.lyricsTimeOffset.collectAsState()
        LyricsEditorBottomSheet(
            lyricsData = lyrics,
            songTitle = song?.title ?: stringResource(R.string.common_unknown),
            initialTimeOffset = lyricsTimeOffset,
            song = song,
            isStreamingMode = isStreamingMode,
            onDismiss = { uiState.showLyricsEditorDialog = false },
            onSave = { editedLyrics, timeOffset, format ->
                musicViewModel.saveEditedLyrics(editedLyrics, timeOffset, format)
            },
            onRefresh = {
                musicViewModel.clearLyricsCacheAndRefetch()
            },
            onEmbedInFile = { editedLyrics ->
                musicViewModel.embedLyricsInFile(
                    lyrics = editedLyrics,
                    onPermissionRequired = { pendingRequest ->
                        try {
                            val intentSenderRequest = IntentSenderRequest.Builder(pendingRequest.intentSender).build()
                            lyricsWritePermissionLauncher.launch(intentSenderRequest)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Failed to request permission: ${e.message}", Toast.LENGTH_LONG).show()
                            musicViewModel.cancelPendingLyricsWrite()
                        }
                    }
                )
            }
        )
    }

    if (uiState.showLyricsShareCardSheet) {
        LyricsShareCardSheet(
            song = song,
            lyrics = lyrics,
            currentPositionMs = musicViewModel.currentPositionSnapshot() + uiState.manualSyncOffsetMs,
            onDismiss = { uiState.showLyricsShareCardSheet = false }
        )
    }

    if (uiState.showLyricsOptionsSheet) {
        val lyricsOptionsSheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
        val showLyricsRomanization by appSettings.showLyricsRomanization.collectAsState()
        val showLyricsTranslation by appSettings.showLyricsTranslation.collectAsState()
        val secondary = MaterialTheme.colorScheme.secondaryContainer
        val onSecondary = MaterialTheme.colorScheme.onSecondaryContainer
        val tertiary = MaterialTheme.colorScheme.tertiaryContainer
        val onTertiary = MaterialTheme.colorScheme.onTertiaryContainer
        val lyricsOptionActions = MaterialLyricsOptionsPolicy
            .resolveOverflowActionIds()
            .map { actionId ->
                when (actionId) {
                    MaterialLyricsOptionsPolicy.ACTION_ROMANIZATION -> LyricsOptionAction(
                        icon = MaterialSymbolIcon("translate"),
                        label = stringResource(R.string.fullscreenlyricsview_romanization),
                        description = null,
                        containerColor = if (showLyricsRomanization) tertiary else secondary,
                        iconColor = if (showLyricsRomanization) onTertiary else onSecondary,
                        onClick = {},
                        toggleState = showLyricsRomanization,
                        onToggleChange = { enabled ->
                            uiState.revealLyricsControls()
                            appSettings.setShowLyricsRomanization(enabled)
                        }
                    )
                    MaterialLyricsOptionsPolicy.ACTION_TRANSLATION -> LyricsOptionAction(
                        icon = MaterialSymbolIcon("subtitles"),
                        label = stringResource(R.string.fullscreenlyricsview_translation),
                        description = null,
                        containerColor = if (showLyricsTranslation) tertiary else secondary,
                        iconColor = if (showLyricsTranslation) onTertiary else onSecondary,
                        onClick = {},
                        toggleState = showLyricsTranslation,
                        onToggleChange = { enabled ->
                            uiState.revealLyricsControls()
                            appSettings.setShowLyricsTranslation(enabled)
                        }
                    )
                    MaterialLyricsOptionsPolicy.ACTION_SHARE_CARD -> LyricsOptionAction(
                        icon = MaterialSymbolIcon("share"),
                        label = stringResource(R.string.share_lyrics_card_title),
                        description = null,
                        containerColor = secondary,
                        iconColor = onSecondary,
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            uiState.revealLyricsControls()
                            uiState.showLyricsShareCardSheet = true
                        }
                    )
                    MaterialLyricsOptionsPolicy.ACTION_SETTINGS -> LyricsOptionAction(
                        icon = MaterialSymbolIcon("settings"),
                        label = stringResource(R.string.lyrics_settings),
                        description = null,
                        containerColor = secondary,
                        iconColor = onSecondary,
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            try {
                                navController.navigate(Screen.TunerLyrics.route) {
                                    popUpTo(Screen.Player.route) {
                                        inclusive = true
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e("MaterialPlayerScreen", "Failed to navigate to lyrics settings", e)
                            }
                        }
                    )
                    else -> null
                }
            }
            .filterNotNull()
        LyricsOptionsBottomSheet(
            onDismiss = { uiState.showLyricsOptionsSheet = false },
            sheetState = lyricsOptionsSheetState,
            actions = lyricsOptionActions
        )
    }

    if (uiState.showAutoEQSuggestion && uiState.detectedDevice != null) {
        val equalizerEnabled by appSettings.equalizerEnabled.collectAsState()
        val autoEQProfiles by musicViewModel.autoEQProfiles.collectAsState()
        val detected = uiState.detectedDevice!!

        AutoEQSuggestionDialog(
            deviceName = location?.name ?: detected.name,
            savedDevice = detected,
            equalizerEnabled = equalizerEnabled,
            onApplyProfile = {
                val profile = autoEQProfiles.find { it.name == detected.autoEQProfileName }
                if (profile != null) {
                    musicViewModel.applyAutoEQProfile(profile)
                    musicViewModel.setActiveAudioDevice(detected)
                    Toast.makeText(context, "Applied ${profile.name} profile", Toast.LENGTH_SHORT).show()
                }
                uiState.showAutoEQSuggestion = false
            },
            onDismiss = { uiState.showAutoEQSuggestion = false },
            onDontAskAgain = {
                musicViewModel.dismissAutoEQSuggestion(detected.id)
                uiState.showAutoEQSuggestion = false
            },
            onConfigureDevice = {
                uiState.showAutoEQSuggestion = false
                uiState.showDeviceConfig = true
            }
        )
    }

    if (uiState.showDeviceConfig) {
        DeviceConfigurationBottomSheet(
            musicViewModel = musicViewModel,
            onDismiss = { uiState.showDeviceConfig = false }
        )
    }

    if (uiState.showAutoFetchEmbedDialog) {
        val dialogSong = uiState.pendingAutoFetchSong ?: song
        AlertDialog(
            onDismissRequest = {
                uiState.showAutoFetchEmbedDialog = false
                uiState.pendingAutoFetchSong = null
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
                            uiState.showAutoFetchEmbedDialog = false
                            val uriStr = uiState.fetchedAutoArtworkUriStr
                            val currentSong = dialogSong
                            uiState.pendingAutoFetchSong = null
                            uiState.fetchedAutoArtworkUriStr = null
                            if (currentSong != null) {
                                val artUri = uriStr?.toUri()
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
                                        val msgRes = if (fileWritten) {
                                            R.string.expressiveplayerscreen_artwork_embedded_toast
                                        } else {
                                            R.string.expressiveplayerscreen_artwork_applied_toast
                                        }
                                        Toast.makeText(context, context.getString(msgRes), Toast.LENGTH_SHORT).show()
                                    },
                                    onError = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    },
                                    onPermissionRequired = { pendingRequest ->
                                        try {
                                            val intentSenderRequest = IntentSenderRequest.Builder(pendingRequest.intentSender).build()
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
                        modifier = Modifier.fillMaxWidth().height(52.dp)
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
                            uiState.showAutoFetchEmbedDialog = false
                            val uriStr = uiState.fetchedAutoArtworkUriStr
                            val currentSong = dialogSong
                            uiState.pendingAutoFetchSong = null
                            uiState.fetchedAutoArtworkUriStr = null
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
                        modifier = Modifier.fillMaxWidth().height(52.dp)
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

    if (uiState.showPlaybackQualitySheet && song != null) {
        val currentPlaybackQuality by musicViewModel.currentPlaybackQuality.collectAsState()
        PlaybackQualityBottomSheet(
            song = song,
            playbackQuality = currentPlaybackQuality,
            onDismissRequest = { uiState.showPlaybackQualitySheet = false },
            onViewSongInfo = {
                uiState.showPlaybackQualitySheet = false
                uiState.showSongInfoSheet = true
            },
            onRouteAudio = {
                uiState.showPlaybackQualitySheet = false
                uiState.showAudioRoutingDialog = true
            }
        )
    }

    if (uiState.showAudioRoutingDialog) {
        AudioRoutingDialog(
            onDismiss = { uiState.showAudioRoutingDialog = false },
            appSettings = appSettings,
            context = context,
            haptic = haptic
        )
    }
}

@Composable
private fun MaterialPlayerDragHandle(
    showSecondaryLyricsChrome: Boolean,
    swipeToDismissEnabled: Boolean,
    gesturePlayerSwipeDismiss: Boolean,
    context: Context,
    haptic: HapticFeedback,
    onBack: () -> Unit
) {
    val handleDimAlpha by animateFloatAsState(
        targetValue = if (showSecondaryLyricsChrome) 1f else 0.45f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "dragHandleDimAlpha"
    )
    val dismissHandleThresholdPx = with(LocalDensity.current) { 48.dp.toPx() }
    val dragHandleBaseModifier = Modifier
        .fillMaxWidth()
        .graphicsLayer { alpha = handleDimAlpha }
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
}

@Composable
private fun MaterialPlayerActionBar(
    song: Song?,
    location: PlaybackLocation?,
    queuePosition: Int,
    queueTotal: Int,
    showLyrics: Boolean,
    lyricsActive: Boolean,
    isFavorite: Boolean,
    isShuffleEnabled: Boolean,
    repeatMode: Int,
    appSettings: AppSettings,
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    navController: NavController,
    onQueueClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onAddToPlaylist: () -> Unit,
    actions: MaterialPlayerActions,
    uiState: MaterialPlayerUiState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val materialTopActionOrder by appSettings.materialTopActions.collectAsState()
    val materialHiddenTopActions by appSettings.materialHiddenTopActions.collectAsState()
    val equalizerEnabled by musicViewModel.equalizerEnabled.collectAsState()
    val sleepTimerActive by musicViewModel.sleepTimerActive.collectAsState()

    val orderedTopActions = remember(materialTopActionOrder, materialHiddenTopActions) {
        MaterialPlayerControlsPolicy.resolveBarActionIds(
            order = materialTopActionOrder,
            hidden = materialHiddenTopActions
        )
    }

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
        uiState.showMaterialControlsOrderSheet = true
    }

    RhythmGroupedButton(
        size = RhythmButtonSize.Small,
        isFillMaxWidth = true,
        modifier = modifier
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
                                    uiState.showLyricsView = !uiState.showLyricsView
                                    uiState.revealLyricsControls()
                                }
                            } else {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                uiState.showCompactChipsSheet = true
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
                    val descriptor = resolvePlayerButtonDescriptor(context, actionId)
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
                        "REPEAT" -> if (repeatMode == Player.REPEAT_MODE_ONE) {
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
                                "DEVICE" -> uiState.showDeviceOutputSheet = true
                                "QUEUE" -> if (song != null) uiState.showQueueSheet = true else onQueueClick()
                                "FAVORITE" -> onToggleFavorite()
                                "SHUFFLE" -> onToggleShuffle()
                                "REPEAT" -> onToggleRepeat()
                                "EQUALIZER" -> navController.navigate(Screen.Equalizer.route)
                                "SPEED" -> uiState.showPlaybackSpeedDialog = true
                                "SLEEP_TIMER" -> uiState.showSleepTimerBottomSheet = true
                                "ADD_TO_PLAYLIST" -> onAddToPlaylist()
                                "ALBUM" -> actions.openCurrentSongAlbum()
                                "ARTIST" -> song?.let { actions.openArtistForSong(it) }
                                "SONG_INFO" -> uiState.showSongInfoSheet = true
                                "BOOKMARK" -> uiState.showBookmarksSheet = true
                                "SHARE" -> actions.shareSong()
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

@Composable
private fun MaterialPlayerSwipeDismissIndicator(
    visible: Boolean,
    isPastThreshold: Boolean,
    swipeProgress: Float,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier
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
                        .fillMaxWidth(swipeProgress)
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
}

@Composable
private fun MaterialPlayerSongInfo(
    song: Song?,
    showSecondaryLyricsChrome: Boolean,
    playerBackgroundColor: Color,
    queueDirection: Int,
    localEntranceProvider: () -> Float,
    metrics: MaterialPlayerLayoutMetrics,
    appSettings: AppSettings,
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    actions: MaterialPlayerActions,
    uiState: MaterialPlayerUiState
) {
    if (song == null) return

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val playerTextAlignment by appSettings.playerTextAlignment.collectAsState()
    val playerShowAudioQualityBadges by appSettings.playerShowAudioQualityBadges.collectAsState()
    val expressiveQualityBadgeAlwaysVisible by appSettings.expressiveQualityBadgeAlwaysVisible.collectAsState()
    val currentPlaybackQuality by musicViewModel.currentPlaybackQuality.collectAsState()

    AnimatedVisibility(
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
                        metrics.isExtraSmallWidth -> 12.dp
                        metrics.isCompactWidth -> 16.dp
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
                                metrics.isExtraSmallWidth -> 18.sp
                                metrics.isCompactHeight -> 20.sp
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
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                uiState.showSongInfoSheet = true
                            }
                    )

                    Spacer(modifier = Modifier.height(if (metrics.isExtraSmallWidth) 4.dp else 8.dp))

                    Text(
                        text = displaySong.artist,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.4.sp,
                            fontSize = when {
                                metrics.isExtraSmallWidth -> 12.sp
                                metrics.isCompactHeight -> 13.sp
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
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                actions.openArtistForSong(displaySong)
                            }
                    )

                    if (playerShowAudioQualityBadges) {
                        AudioQualityBadges(
                            song = displaySong,
                            playbackQuality = currentPlaybackQuality,
                            onClick = { uiState.showPlaybackQualitySheet = true },
                            autoHideAfterMs = if (expressiveQualityBadgeAlwaysVisible) 0L else 5000L,
                            revealTrigger = uiState.qualityBadgeRevealToken,
                            topSpacing = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (metrics.isTablet) 12.dp else 8.dp))
        }
    }
}

@Composable
private fun MaterialPlayerArtworkOrLyricsStage(
    song: Song?,
    isPlaying: Boolean,
    progress: () -> Float,
    onPlayPause: () -> Unit,
    lyricsActive: Boolean,
    showLyrics: Boolean,
    onlineOnlyLyrics: Boolean,
    lyrics: LyricsData?,
    isLoadingLyrics: Boolean,
    onRetryLyrics: () -> Unit,
    onLyricsSeek: ((Long) -> Unit)?,
    allowAutoHideLyricsControls: Boolean,
    canvasArtwork: CanvasArtwork?,
    canvasLoading: Boolean,
    playerArtworkShape: Shape,
    queueDirection: Int,
    animatedSwipeOffsetProvider: () -> Float,
    localEntranceProvider: () -> Float,
    metrics: MaterialPlayerLayoutMetrics,
    appSettings: AppSettings,
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    navController: NavController,
    actions: MaterialPlayerActions,
    uiState: MaterialPlayerUiState
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val playerLyricsTransition by appSettings.playerLyricsTransition.collectAsState()
    val playerLyricsTextSize by appSettings.playerLyricsTextSize.collectAsState()
    val playerLyricsAlignment by appSettings.playerLyricsAlignment.collectAsState()
    val showLyricsTranslation by appSettings.showLyricsTranslation.collectAsState()
    val showLyricsRomanization by appSettings.showLyricsRomanization.collectAsState()
    val showLyricsBackgroundArtwork by appSettings.showLyricsBackgroundArtwork.collectAsState()
    val materialAmbientBackdropEnabled by appSettings.materialAmbientBackdropEnabled.collectAsState()
    val isHeavyVisualsAllowed by appSettings.isHeavyVisualsAllowed.collectAsState()
    val gesturePlayerSwipeTracks by appSettings.gesturePlayerSwipeTracks.collectAsState()
    val gestureArtworkDoubleTap by appSettings.gestureArtworkDoubleTap.collectAsState()
    val gestureArtworkSingleTap by appSettings.gestureArtworkSingleTap.collectAsState()
    val playerShowAudioQualityBadges by appSettings.playerShowAudioQualityBadges.collectAsState()
    val resolvedDurationMs by musicViewModel.duration.collectAsState()

    val totalTimeMs = song?.duration?.takeIf { it > 0 } ?: resolvedDurationMs.takeIf { it > 0 } ?: 0L
    val lyricsTextAlign = when (playerLyricsAlignment) {
        "START" -> TextAlign.Start
        "END" -> TextAlign.End
        else -> TextAlign.Center
    }
    val materialInlineLyricsTextSize = playerLyricsTextSize.coerceIn(0.5f, 2.0f)
    val onLyricsPanelTap: (() -> Unit)? = if (allowAutoHideLyricsControls || gestureArtworkSingleTap) {
        {
            if (uiState.suppressNextLyricsTap) {
                uiState.suppressNextLyricsTap = false
                uiState.revealLyricsControls()
            } else if (allowAutoHideLyricsControls) {
                val nextVisible = LyricsInteractionPolicy.toggleControlsVisibilityOnBackgroundTap(
                    autoHideEnabled = true,
                    controlsVisible = uiState.lyricsFocusControlsVisible
                )
                uiState.lyricsFocusControlsVisible = nextVisible
                if (nextVisible) {
                    uiState.lastLyricsInteractionTime = System.currentTimeMillis()
                }
            } else if (gestureArtworkSingleTap) {
                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                uiState.showLyricsView = false
            }
        }
    } else {
        null
    }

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
                val currentSwipeProgress = (animatedSwipeOffsetProvider() / metrics.screenHeightPx).coerceIn(0f, 1f)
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
                metrics.isTwoPaneLandscape -> 12.dp
                metrics.isTablet -> 24.dp
                metrics.isExtraSmallWidth -> 10.dp
                metrics.isCompactWidth -> 12.dp
                else -> 16.dp
            }
            val lyricsStageVerticalPadding = if (metrics.isCompactHeight) 2.dp else 4.dp
            val openLyricsSettings: () -> Unit = {
                try {
                    navController.navigate(Screen.TunerLyrics.route) {
                        popUpTo(Screen.Player.route) {
                            inclusive = true
                        }
                    }
                } catch (e: Exception) {
                    Log.e("MaterialPlayerScreen", "Failed to navigate to lyrics settings", e)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = lyricsStageHorizontalPadding,
                        vertical = lyricsStageVerticalPadding
                    )
            ) {
                if (showLyricsBackgroundArtwork && !materialAmbientBackdropEnabled && song?.artworkUri != null) {
                    val sampleSize = if (isHeavyVisualsAllowed) 128 else 64
                    AsyncImage(
                        model = remember(song.artworkUri, sampleSize) {
                            ImageRequest.Builder(context)
                                .data(song.artworkUri)
                                .size(sampleSize, sampleSize)
                                .crossfade(300)
                                .build()
                        },
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp))
                            .graphicsLayer { alpha = 0.16f }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.62f))
                    )
                }

                RhythmPlayerLyricsPanel(
                    lyrics = lyrics,
                    isLoadingLyrics = isLoadingLyrics,
                    onlineOnlyLyrics = onlineOnlyLyrics,
                    currentTimeMs = musicViewModel.currentPositionSnapshot(),
                    isPlaying = isPlaying,
                    positionProvider = { musicViewModel.currentPositionSnapshot() },
                    syncOffset = uiState.manualSyncOffsetMs,
                    onLyricsSeek = onLyricsSeek,
                    textSizeMultiplier = materialInlineLyricsTextSize,
                    onRetryLyrics = onRetryLyrics,
                    onShowLyricsEditor = { uiState.showLyricsEditorDialog = true },
                    showTranslation = showLyricsTranslation,
                    showRomanization = showLyricsRomanization,
                    textAlignment = lyricsTextAlign,
                    onTapLyricsView = onLyricsPanelTap,
                    onNavigateToLyricsSettings = openLyricsSettings,
                    textColor = MaterialTheme.colorScheme.onSurface,
                    subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    activeColor = MaterialTheme.colorScheme.primary,
                    buttonContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    buttonContentColor = MaterialTheme.colorScheme.onSurface,
                    plainLyricsPadding = PaddingValues(
                        start = 8.dp,
                        top = 20.dp,
                        end = 8.dp,
                        bottom = 20.dp
                    ),
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = when {
                            metrics.isExtraSmallWidth -> 4.dp
                            metrics.isCompactWidth -> 6.dp
                            else -> 12.dp
                        },
                        vertical = when {
                            metrics.isExtraSmallWidth && metrics.isCompactHeight -> 4.dp
                            metrics.isCompactWidth && metrics.isCompactHeight -> 6.dp
                            !metrics.isTablet && metrics.isCompactHeight -> 8.dp
                            !metrics.isTablet -> 12.dp
                            metrics.isCompactHeight -> 2.dp
                            else -> 4.dp
                        }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (metrics.isCompactHeight) Arrangement.Center else Arrangement.SpaceEvenly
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
                        .fillMaxHeight(if (metrics.isTwoPaneLandscape) 0.94f else if (metrics.isTablet) 0.80f else metrics.albumArtFraction)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            val currentSwipeProgress = (animatedSwipeOffsetProvider() / metrics.screenHeightPx).coerceIn(0f, 1f)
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
                                    uiState.qualityBadgeRevealToken++
                                    if (gestureArtworkSingleTap && showLyrics) {
                                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                        uiState.showLyricsView = !uiState.showLyricsView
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
                                            actions.triggerNextTrack()
                                        } else if (artworkOffsetX > artworkSwipeThreshold) {
                                            HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                            actions.triggerPreviousTrack()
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
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .clip(
                                if (song != null) playerArtworkShape
                                else RoundedCornerShape(if (metrics.isCompactHeight) 20.dp else 28.dp)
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
                                                .placeholder(R.drawable.rhythm_logo)
                                                .error(R.drawable.rhythm_logo)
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
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(10.dp)
                                                    .background(
                                                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.82f),
                                                        RoundedCornerShape(50)
                                                    )
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                                        BottomSheetDefaults.ContainerColor.copy(alpha = 0.3f),
                                                        BottomSheetDefaults.ContainerColor
                                                    ),
                                                    radius = 400f
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.rhythm_logo),
                                            contentDescription = stringResource(R.string.album_artwork_description, displaySong.title),
                                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                            modifier = Modifier.size(120.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(if (metrics.isCompactHeight) 20.dp else 28.dp))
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
                                    painter = painterResource(id = R.drawable.rhythm_logo),
                                    contentDescription = stringResource(R.string.cd_no_song_playing),
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(120.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (metrics.isTablet) 14.dp else 12.dp))
            }
        }
    }
}

@Composable
private fun MaterialPlayerSeekAndTimeSection(
    progress: () -> Float,
    totalTimeMs: Long,
    isPlaying: Boolean,
    showLoaderInPlayPauseButton: Boolean,
    canSeek: Boolean,
    showSecondaryLyricsChrome: Boolean,
    localEntranceProvider: () -> Float,
    metrics: MaterialPlayerLayoutMetrics,
    appSettings: AppSettings,
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    onSeek: (Float) -> Unit
) {
    if (totalTimeMs <= 0L) return
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val useHoursFormat by appSettings.useHoursInTimeFormat.collectAsState()
    val showRemainingTime by appSettings.showRemainingTime.collectAsState()
    val playerProgressStyle by appSettings.playerProgressStyle.collectAsState()
    val playerProgressThumbStyle by appSettings.playerProgressThumbStyle.collectAsState()
    val playerProgressThumbRotate by appSettings.playerProgressThumbRotate.collectAsState()
    val enhancedSeekingEnabled by appSettings.enhancedSeekingEnabled.collectAsState()

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(0f) }
    val currentTimeMs by musicViewModel.currentPositionMs.collectAsState()
    val scrubTimeMs = (totalTimeMs * scrubProgress).toLong()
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

    if (metrics.isTablet && showSecondaryLyricsChrome) {
        Spacer(modifier = Modifier.height(24.dp))
    }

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
                    metrics.isExtraSmallWidth -> 8.dp
                    metrics.isCompactWidth -> 12.dp
                    metrics.isTablet -> 20.dp
                    else -> 16.dp
                }
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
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
                    fontSize = if (metrics.isExtraSmallWidth) 10.sp else 12.sp
                ),
                color = if (isScrubbing && enhancedSeekingEnabled)
                    MaterialTheme.colorScheme.onSecondary
                else
                    MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(
                    horizontal = if (metrics.isExtraSmallWidth) 6.dp else 8.dp,
                    vertical = if (metrics.isExtraSmallWidth) 2.dp else 4.dp
                )
            )
        }

        if (showLoaderInPlayPauseButton) {
            M3LinearLoader(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .height(8.dp),
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
            )
        } else if (playerProgressStyle == "WAVY") {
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
            val progressStyle = try {
                ProgressStyle.valueOf(playerProgressStyle)
            } catch (_: IllegalArgumentException) {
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

        Surface(
            onClick = { appSettings.setShowRemainingTime(!showRemainingTime) },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp)
        ) {
            Text(
                text = totalTimeFormatted,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = if (metrics.isExtraSmallWidth) 10.sp else 12.sp
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(
                    horizontal = if (metrics.isExtraSmallWidth) 6.dp else 8.dp,
                    vertical = if (metrics.isExtraSmallWidth) 2.dp else 4.dp
                )
            )
        }
    }

    Spacer(modifier = Modifier.height(if (metrics.isTablet) 20.dp else if (metrics.isCompactHeight) 6.dp else 12.dp))
    Spacer(modifier = Modifier.height(if (metrics.isTablet) 12.dp else if (metrics.isCompactHeight) 4.dp else 8.dp))
}

@Composable
private fun MaterialPlayerPlaybackControls(
    song: Song?,
    isPlaying: Boolean,
    showLoaderInPlayPauseButton: Boolean,
    progress: () -> Float,
    showSecondaryLyricsChrome: Boolean,
    materialMoveControlsUp: Boolean,
    animatedSwipeOffsetProvider: () -> Float,
    localEntranceProvider: () -> Float,
    metrics: MaterialPlayerLayoutMetrics,
    appSettings: AppSettings,
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    onPlayPause: () -> Unit,
    onSeek: (Float) -> Unit,
    actions: MaterialPlayerActions
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val playerShowSeekButtons by appSettings.playerShowSeekButtons.collectAsState()
    val playerSeekIntervalSeconds by appSettings.playerSeekIntervalSeconds.collectAsState()
    val resolvedDurationMs by musicViewModel.duration.collectAsState()
    val totalTimeMs = song?.duration?.takeIf { it > 0 } ?: resolvedDurationMs.takeIf { it > 0 } ?: 0L
    val canSeek = totalTimeMs > 0

    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val swipeProgress = (animatedSwipeOffsetProvider() / metrics.screenHeightPx).coerceIn(0f, 1f)
                    alpha = 1f - (swipeProgress * 1.2f)
                    translationY = swipeProgress * 50f
                }
        ) {
            MaterialPlayerSeekAndTimeSection(
                progress = progress,
                totalTimeMs = totalTimeMs,
                isPlaying = isPlaying,
                showLoaderInPlayPauseButton = showLoaderInPlayPauseButton,
                canSeek = canSeek,
                showSecondaryLyricsChrome = showSecondaryLyricsChrome,
                localEntranceProvider = localEntranceProvider,
                metrics = metrics,
                appSettings = appSettings,
                musicViewModel = musicViewModel,
                onSeek = onSeek
            )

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
                ExpressivePlayerControlGroup(
                    isPlaying = isPlaying && !showLoaderInPlayPauseButton,
                    showSeekButtons = playerShowSeekButtons && canSeek,
                    onPrevious = {
                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                        actions.triggerPreviousTrack()
                    },
                    onPlayPause = {
                        HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                        onPlayPause()
                    },
                    onNext = {
                        HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                        actions.triggerNextTrack()
                    },
                    onSeekBack = {
                        if (canSeek) {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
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
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                            onSeek(
                                SeekIntervalPolicy.computeSeekForwardFraction(
                                    currentFraction = progress(),
                                    totalDurationMs = totalTimeMs,
                                    intervalSeconds = playerSeekIntervalSeconds
                                )
                            )
                        }
                    },
                    isExtraSmallWidth = metrics.isExtraSmallWidth,
                    isCompactWidth = metrics.isCompactWidth,
                    isCompactHeight = metrics.isCompactHeight,
                    isLoading = showLoaderInPlayPauseButton,
                    showContainer = false,
                    sizeScale = 1.15f,
                    seekIntervalSeconds = playerSeekIntervalSeconds,
                    modifier = Modifier.padding(
                        horizontal = when {
                            metrics.isExtraSmallWidth -> 10.dp
                            metrics.isCompactWidth -> 16.dp
                            metrics.isTablet -> 32.dp
                            else -> 20.dp
                        }
                    )
                )
            }

            Spacer(
                modifier = Modifier.height(
                    when {
                        metrics.isTwoPaneLandscape && !showSecondaryLyricsChrome -> 0.dp
                        !materialMoveControlsUp && showSecondaryLyricsChrome ->
                            if (metrics.isCompactHeight) 8.dp else 14.dp
                        metrics.isTwoPaneLandscape -> if (metrics.isCompactHeight) 8.dp else 16.dp
                        metrics.isTablet -> 28.dp
                        metrics.isCompactHeight -> 12.dp
                        metrics.isExtraSmallWidth -> 20.dp
                        else -> 28.dp
                    }
                )
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MaterialPlayerChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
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

@Composable
private fun MaterialLyricsSyncTunerBar(
    manualSyncOffsetMs: Long,
    onNudgeOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barContainer = MaterialTheme.colorScheme.surfaceContainerHigh
    val barContentColor = MaterialTheme.colorScheme.onSurface
    val activeBarContainer = MaterialTheme.colorScheme.primaryContainer
    val activeBarContent = MaterialTheme.colorScheme.onPrimaryContainer
    val offsetChanged = manualSyncOffsetMs != 0L

    RhythmGroupedButton(
        size = RhythmButtonSize.Small,
        isFillMaxWidth = true,
        modifier = modifier
    ) {
        RhythmDetailActionButton(
            onClick = { onNudgeOffset(-LyricsInteractionPolicy.SYNC_OFFSET_STEP_MS) },
            weight = 0.85f,
            height = 42.dp,
            isFirst = true,
            isLast = false,
            type = RhythmButtonType.Tonal,
            icon = MaterialSymbolIcon("chevron_left"),
            iconSize = 20.dp,
            text = null,
            contentDescription = stringResource(R.string.lyrics_nudge_backward),
            containerColor = barContainer,
            contentColor = barContentColor
        )
        RhythmDetailActionButton(
            onClick = onResetOffset,
            weight = 1.6f,
            height = 42.dp,
            enabled = offsetChanged,
            isFirst = false,
            isLast = !offsetChanged,
            type = RhythmButtonType.Tonal,
            icon = null,
            iconSize = 18.dp,
            fontWeight = FontWeight.SemiBold,
            text = LyricsInteractionPolicy.formatSyncOffsetSeconds(manualSyncOffsetMs),
            textStyle = MaterialTheme.typography.labelLarge,
            gradientEdgeColor = if (offsetChanged) activeBarContainer else barContainer,
            respectMarqueeGlobalSetting = false,
            contentDescription = stringResource(R.string.fullscreenlyricsview_realtime_sync_adjustment),
            containerColor = if (offsetChanged) activeBarContainer else barContainer,
            contentColor = if (offsetChanged) activeBarContent else barContentColor,
            contentPadding = PaddingValues(horizontal = 10.dp)
        )
        if (offsetChanged) {
            RhythmDetailActionButton(
                onClick = onResetOffset,
                weight = 0.75f,
                height = 42.dp,
                isFirst = false,
                isLast = false,
                type = RhythmButtonType.Tonal,
                icon = MaterialSymbolIcon("refresh"),
                iconSize = 18.dp,
                text = null,
                contentDescription = stringResource(R.string.fullscreenlyricsview_reset_offset),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        RhythmDetailActionButton(
            onClick = { onNudgeOffset(LyricsInteractionPolicy.SYNC_OFFSET_STEP_MS) },
            weight = 0.85f,
            height = 42.dp,
            isFirst = false,
            isLast = true,
            type = RhythmButtonType.Tonal,
            icon = MaterialSymbolIcon("chevron_right"),
            iconSize = 20.dp,
            text = null,
            contentDescription = stringResource(R.string.lyrics_nudge_forward),
            containerColor = barContainer,
            contentColor = barContentColor
        )
    }
}

@Composable
private fun MaterialLyricsActionBar(
    hasSyncedLyrics: Boolean,
    showSyncTuner: Boolean,
    onExitLyrics: () -> Unit,
    onToggleSyncTuner: (Boolean) -> Unit,
    onEditLyrics: () -> Unit,
    onOpenOptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barContainer = MaterialTheme.colorScheme.surfaceContainerHigh
    val barContentColor = MaterialTheme.colorScheme.onSurface
    val activeBarContainer = MaterialTheme.colorScheme.primaryContainer
    val activeBarContent = MaterialTheme.colorScheme.onPrimaryContainer
    val barActionIds = MaterialLyricsOptionsPolicy.resolveBarActionIds(hasSyncedLyrics)

    RhythmGroupedButton(
        size = RhythmButtonSize.Small,
        isFillMaxWidth = true,
        modifier = modifier
    ) {
        barActionIds.forEachIndexed { index, actionId ->
            val isFirst = index == 0
            val isLast = index == barActionIds.lastIndex
            val isAnchor = actionId == MaterialLyricsOptionsPolicy.ACTION_EXIT ||
                actionId == MaterialLyricsOptionsPolicy.ACTION_MORE
            when (actionId) {
                MaterialLyricsOptionsPolicy.ACTION_EXIT -> RhythmDetailActionButton(
                    onClick = onExitLyrics,
                    weight = if (isAnchor) 0.55f else 1.25f,
                    height = 46.dp,
                    isFirst = isFirst,
                    isLast = isLast,
                    type = RhythmButtonType.Tonal,
                    icon = RhythmIcons.Player.Lyrics,
                    iconSize = 20.dp,
                    text = null,
                    contentDescription = stringResource(R.string.expressiveplayerscreen_lyrics),
                    containerColor = activeBarContainer,
                    contentColor = activeBarContent
                )
                MaterialLyricsOptionsPolicy.ACTION_SYNC_TUNER -> {
                    val syncContainer = if (showSyncTuner) activeBarContainer else barContainer
                    RhythmDetailActionButton(
                        onClick = { onToggleSyncTuner(!showSyncTuner) },
                        weight = 1.25f,
                        height = 46.dp,
                        isFirst = isFirst,
                        isLast = isLast,
                        type = RhythmButtonType.Tonal,
                        icon = MaterialSymbolIcon("sync"),
                        iconSize = 18.dp,
                        fontWeight = FontWeight.SemiBold,
                        text = stringResource(R.string.fullscreenlyricsview_realtime_sync_adjustment),
                        textStyle = MaterialTheme.typography.labelLarge,
                        gradientEdgeColor = syncContainer,
                        respectMarqueeGlobalSetting = false,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        contentDescription = stringResource(R.string.fullscreenlyricsview_realtime_sync_adjustment),
                        containerColor = syncContainer,
                        contentColor = if (showSyncTuner) activeBarContent else barContentColor
                    )
                }
                MaterialLyricsOptionsPolicy.ACTION_EDIT -> RhythmDetailActionButton(
                    onClick = onEditLyrics,
                    weight = 1.25f,
                    height = 46.dp,
                    isFirst = isFirst,
                    isLast = isLast,
                    type = RhythmButtonType.Tonal,
                    icon = MaterialSymbolIcon("edit"),
                    iconSize = 18.dp,
                    fontWeight = FontWeight.SemiBold,
                    text = stringResource(R.string.bottomsheet_timer_edit),
                    textStyle = MaterialTheme.typography.labelLarge,
                    gradientEdgeColor = barContainer,
                    respectMarqueeGlobalSetting = false,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    contentDescription = stringResource(R.string.edit_lyrics),
                    containerColor = barContainer,
                    contentColor = barContentColor
                )
                MaterialLyricsOptionsPolicy.ACTION_MORE -> RhythmDetailActionButton(
                    onClick = onOpenOptions,
                    weight = if (isAnchor) 0.55f else 1.25f,
                    height = 46.dp,
                    isFirst = isFirst,
                    isLast = isLast,
                    type = RhythmButtonType.Tonal,
                    icon = RhythmIcons.More,
                    iconSize = 20.dp,
                    text = null,
                    contentDescription = stringResource(R.string.expressiveplayerscreen_more),
                    containerColor = barContainer,
                    contentColor = barContentColor
                )
            }
        }
    }
}
