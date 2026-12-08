/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package chromahub.rhythm.app.shared.presentation.components.lyrics

import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.shared.data.model.LyricsData
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.nestedscroll.nestedScroll

import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.network.CanvasArtwork
import chromahub.rhythm.app.shared.presentation.components.player.CanvasArtworkPlayer
import chromahub.rhythm.app.shared.presentation.theme.dynamic.LocalRhythmDynamicTheme
import chromahub.rhythm.app.shared.presentation.theme.dynamic.isReactiveTakeoverActive
import chromahub.rhythm.app.shared.presentation.components.common.M3CircularLoader
import androidx.compose.material3.ContainedLoadingIndicator
import chromahub.rhythm.app.shared.presentation.components.common.M3PlaceholderType
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShapeFor
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapeTarget
import chromahub.rhythm.app.shared.presentation.components.common.ExpressivePlayerControlGroup
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonWeighted
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.M3ImageUtils
import chromahub.rhythm.app.util.LrcUtils
import chromahub.rhythm.app.util.SemanticLyrics
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.luminance
import kotlinx.coroutines.delay
import chromahub.rhythm.app.R
import androidx.compose.ui.res.stringResource
import java.util.Locale
import chromahub.rhythm.app.util.windowScreenWidthDp
import chromahub.rhythm.app.util.windowScreenHeightDp

@Composable
fun FullScreenLyricsView(
    song: Song?,
    isPlaying: Boolean,
    currentTimeMs: Long,
    lyrics: LyricsData?,
    isLoadingLyrics: Boolean,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onLyricsSeek: ((Long) -> Unit)?,
    onRetryLyrics: () -> Unit,
    onClose: () -> Unit,
    onShowLyricsEditor: () -> Unit,
    onNavigateToLyricsSettings: () -> Unit,
    modifier: Modifier = Modifier,
    canvasArtwork: CanvasArtwork? = null,
    canvasLoading: Boolean = false,
    positionProvider: (() -> Long)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val appSettings = remember { AppSettings.getInstance(context) }
    val playerLyricsTextSize by appSettings.playerLyricsTextSize.collectAsState()
    val autoHideLyricsControls by appSettings.autoHideLyricsControls.collectAsState()
    val keepScreenOnLyrics by appSettings.keepScreenOnLyrics.collectAsState()
    val playerLyricsAlignment by appSettings.playerLyricsAlignment.collectAsState()
    val showLyricsBackgroundArtwork by appSettings.showLyricsBackgroundArtwork.collectAsState()

    var controlsVisible by remember { mutableStateOf(true) }
    var lastInteractionTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    fun showControls() {
        controlsVisible = true
        lastInteractionTime = System.currentTimeMillis()
    }

    fun touchDetected() {
        lastInteractionTime = System.currentTimeMillis()
    }

    LaunchedEffect(controlsVisible, lastInteractionTime, autoHideLyricsControls) {
        if (autoHideLyricsControls && controlsVisible) {
            delay(5000L) // Auto hide after 5 seconds of inactivity
            controlsVisible = false
        }
    }

    // Keep screen awake while full screen lyrics is visible
    val activity = context as? android.app.Activity
    DisposableEffect(keepScreenOnLyrics) {
        if (keepScreenOnLyrics && activity != null) {
            activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val lyricsTextAlign = when (playerLyricsAlignment) {
        "START" -> TextAlign.Start
        "END" -> TextAlign.End
        else -> TextAlign.Center
    }

    // Detect light or dark theme based on the app's theme background luminance
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isDoomTakeover = LocalRhythmDynamicTheme.current.isReactiveTakeoverActive()
    val rawBaseBg = if (isDark) Color.Black else Color.White
    val baseBgColor = if (isDoomTakeover) {
        lerp(rawBaseBg, MaterialTheme.colorScheme.primaryContainer, 0.28f)
    } else {
        rawBaseBg
    }
    val textPrimaryColor = if (isDark) Color.White else Color.Black
    val textSecondaryColor = if (isDark) Color.White.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.65f)
    val glassBgColor = (if (isDark) Color.White else Color.Black).copy(alpha = 0.08f)
    val glassBorderColor = (if (isDark) Color.White else Color.Black).copy(alpha = 0.12f)

    // Global settings for translation and romanization
    val showTranslation by appSettings.showLyricsTranslation.collectAsState()
    val showRomanization by appSettings.showLyricsRomanization.collectAsState()
    
    // Determine if lyrics have timestamps (synced LRC or word-by-word JSON)
    val hasSyncedLyrics = remember(lyrics) {
        lyrics?.syncedLyrics?.isNotBlank() == true || lyrics?.getWordByWordLyricsOrNull() != null
    }

    // Local manual sync offset in milliseconds (real-time offset tuning!)
    var manualSyncOffsetMs by remember { mutableLongStateOf(0L) }
    var showShareCardSheet by remember { mutableStateOf(false) }

    // Infinite transition for organic background morphing
    val infiniteTransition = rememberInfiniteTransition(label = "BackgroundAura")
    
    val pulseScale1 by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Orb1Scale"
    )

    val pulseScale2 by infiniteTransition.animateFloat(
        initialValue = 1.1f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(11000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Orb2Scale"
    )

    val translationX1 by infiniteTransition.animateFloat(
        initialValue = -80f,
        targetValue = 80f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Orb1X"
    )

    val translationY1 by infiniteTransition.animateFloat(
        initialValue = -120f,
        targetValue = 120f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Orb1Y"
    )

    // Beautiful slow rotation for a premium rotating cosmic aura background
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(38000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "CosmicRotation"
    )

    val artworkScaleState by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "ArtworkThumbnailScale"
    )

    val nestedScrollConnection = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                showControls()
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBgColor)
            .nestedScroll(nestedScrollConnection)
            .pointerInput(autoHideLyricsControls, controlsVisible) {
                if (autoHideLyricsControls) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (controlsVisible && event.changes.any { it.pressed }) {
                                touchDetected()
                            }
                        }
                    }
                }
            }
            .then(
                if (autoHideLyricsControls) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val nextVisible = LyricsInteractionPolicy.toggleControlsVisibilityOnBackgroundTap(
                            autoHideEnabled = true,
                            controlsVisible = controlsVisible
                        )
                        if (nextVisible) showControls() else controlsVisible = false
                    }
                } else {
                    Modifier
                }
            )
    ) {
        // 1. DYNAMIC BACKGROUND: Blurred scaled album art with animated moving orbs (if enabled)
        if (showLyricsBackgroundArtwork) {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                // Blurred base cover art + canvas player + moving gradient auras (drawn underneath)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(56.dp)
                        .alpha(0.68f)
                ) {
                    // Blurred base cover art
                    M3ImageUtils.M3MediaImage(
                        data = song?.artworkUri,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(0.dp),
                        type = M3PlaceholderType.TRACK,
                        name = song?.title,
                        expressiveShape = RoundedCornerShape(0.dp)
                    )

                    // Animated canvas player (blurred along with backdrop)
                    if (canvasArtwork?.preferredAnimationUrl != null) {
                        CanvasArtworkPlayer(
                            primaryUrl = canvasArtwork.animated,
                            fallbackUrl = canvasArtwork.videoUrl,
                            isPlaying = isPlaying,
                            alwaysPlay = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Dynamic Gradient Overlay 1 (Golden-accented Warm Aura)
                    Box(
                        modifier = Modifier
                            .size(340.dp)
                            .align(Alignment.TopStart)
                            .graphicsLayer {
                                translationX = translationX1
                                translationY = translationY1
                                scaleX = pulseScale1
                                scaleY = pulseScale1
                                rotationZ = rotationAngle
                            }
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Dynamic Gradient Overlay 2 (Cooler Toned Aurora Accent)
                    Box(
                        modifier = Modifier
                            .size(420.dp)
                            .align(Alignment.BottomEnd)
                            .graphicsLayer {
                                translationX = -translationX1 * 0.8f
                                translationY = -translationY1 * 0.9f
                                scaleX = pulseScale2
                                scaleY = pulseScale2
                                rotationZ = -rotationAngle * 1.2f
                            }
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
            }

            // Dynamic dim layer to boost readability of text overlay based on theme
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color.Black.copy(alpha = 0.72f),
                                    Color.Black.copy(alpha = 0.52f),
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.72f),
                                    Color.White.copy(alpha = 0.52f),
                                    Color.White.copy(alpha = 0.78f)
                                )
                            }
                        )
                    )
            )
        }

        // 2. MAIN LAYOUT CONTAINER
        // 2. MAIN LAYOUT CONTAINER (Adaptive Tablet Split or Phone Stack)
        val isTablet = windowScreenWidthDp() >= 600

        if (isTablet) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                // LEFT SIDE (40% width) - Metadata, controls, offset adjuster
                Column(
                    modifier = Modifier
                        .weight(0.4f)
                        .fillMaxHeight()
                        .padding(end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Close button aligned to top-left (no Now Playing text)
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                onClose()
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = RhythmIcons.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.onboarding_dismiss),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Centered content Column
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Large Artwork
                        val artShape = rememberExpressiveShapeFor(ExpressiveShapeTarget.SONG_ART)
                        Surface(
                            shape = artShape,
                            color = glassBgColor,
                            border = BorderStroke(1.dp, glassBorderColor),
                            modifier = Modifier
                                .size(240.dp)
                                .graphicsLayer {
                                    scaleX = artworkScaleState
                                    scaleY = artworkScaleState
                                }
                        ) {
                            M3ImageUtils.M3MediaImage(
                                data = song?.artworkUri,
                                contentDescription = stringResource(R.string.fullscreenlyricsview_cover_artwork),
                                modifier = Modifier.fillMaxSize(),
                                shape = RoundedCornerShape(16.dp),
                                type = M3PlaceholderType.TRACK,
                                name = song?.title,
                                expressiveShape = artShape
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Song Title & Artist
                        Text(
                            text = song?.title ?: stringResource(R.string.unknown_song),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = textPrimaryColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = song?.artist ?: stringResource(R.string.unknown_artist),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                                color = textSecondaryColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Sync tuner dock (only visible for synced lyrics and when controls are visible)
                    AnimatedVisibility(
                        visible = (isLoadingLyrics || hasSyncedLyrics) && (!autoHideLyricsControls || controlsVisible),
                        enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                        exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = glassBgColor,
                            border = BorderStroke(1.dp, glassBorderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.fullscreenlyricsview_realtime_sync_adjustment),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = textSecondaryColor
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Nudge Backwards
                                    val nudgeBackInteractionSource = remember { MutableInteractionSource() }
                                    val nudgeBackPressed by nudgeBackInteractionSource.collectIsPressedAsState()
                                    val nudgeBackScale by animateFloatAsState(
                                        targetValue = if (nudgeBackPressed) 0.90f else 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        ),
                                        label = "tablet_nudge_back_bounce"
                                    )
                                    Surface(
                                        onClick = {
                                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                            manualSyncOffsetMs -= 500L
                                        },
                                        shape = CircleShape,
                                        color = (if (isDark) Color.White else Color.Black).copy(alpha = 0.12f),
                                        modifier = Modifier
                                            .size(36.dp)
                                            .graphicsLayer {
                                                scaleX = nudgeBackScale
                                                scaleY = nudgeBackScale
                                            },
                                        interactionSource = nudgeBackInteractionSource
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                imageVector = MaterialSymbolIcon("chevron_left"),
                                                contentDescription = stringResource(R.string.lyrics_nudge_backward),
                                                tint = textPrimaryColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    // Display Current Offset
                                    val offsetSeconds = manualSyncOffsetMs / 1000f
                                    Text(
                                        text = String.format(Locale.ROOT, "%+.1fs", offsetSeconds),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )

                                    // Nudge Forwards
                                    val nudgeForwardInteractionSource = remember { MutableInteractionSource() }
                                    val nudgeForwardPressed by nudgeForwardInteractionSource.collectIsPressedAsState()
                                    val nudgeForwardScale by animateFloatAsState(
                                        targetValue = if (nudgeForwardPressed) 0.90f else 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        ),
                                        label = "tablet_nudge_forward_bounce"
                                    )
                                    Surface(
                                        onClick = {
                                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                            manualSyncOffsetMs += 500L
                                        },
                                        shape = CircleShape,
                                        color = (if (isDark) Color.White else Color.Black).copy(alpha = 0.12f),
                                        modifier = Modifier
                                            .size(36.dp)
                                            .graphicsLayer {
                                                scaleX = nudgeForwardScale
                                                scaleY = nudgeForwardScale
                                            },
                                        interactionSource = nudgeForwardInteractionSource
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                imageVector = MaterialSymbolIcon("chevron_right"),
                                                contentDescription = stringResource(R.string.lyrics_nudge_forward),
                                                tint = textPrimaryColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    // Reset Button
                                    if (manualSyncOffsetMs != 0L) {
                                        Icon(
                                            imageVector = RhythmIcons.Restore,
                                            contentDescription = stringResource(R.string.fullscreenlyricsview_reset_offset),
                                            tint = textSecondaryColor,
                                            modifier = Modifier
                                                .padding(start = 6.dp)
                                                .size(20.dp)
                                                .bouncyClickable {
                                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                                    manualSyncOffsetMs = 0L
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Glassmorphic control dock
                    AnimatedVisibility(
                        visible = isLoadingLyrics || !autoHideLyricsControls || controlsVisible,
                        enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                        exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        ExpressivePlayerControlGroup(
                            isPlaying = isPlaying,
                            showSeekButtons = false,
                            onPrevious = onSkipPrevious,
                            onPlayPause = onPlayPause,
                            onNext = onSkipNext,
                            onSeekBack = {},
                            onSeekForward = {},
                            useGlassEffect = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // RIGHT SIDE (60% width) - Lyrics scrolling area and settings/editor floating actions
                Box(
                    modifier = Modifier
                        .weight(0.6f)
                        .fillMaxHeight()
                ) {
                    val hasLyrics = lyrics?.hasLyrics() == true && lyrics.isErrorMessage().not()

                    when {
                        isLoadingLyrics -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ContainedLoadingIndicator()
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = stringResource(R.string.fullscreenlyricsview_loading_synced_lyrics),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = textSecondaryColor
                                    )
                                }
                            }
                        }

                        !hasLyrics -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(32.dp)
                                ) {
                                    Icon(
                                        imageVector = RhythmIcons.MusicNote,
                                        contentDescription = null,
                                        tint = textSecondaryColor.copy(alpha = 0.5f),
                                        modifier = Modifier.size(64.dp)
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Text(
                                        text = stringResource(R.string.fullscreenlyricsview_lyrics_arent_available_for),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = textPrimaryColor,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = onRetryLyrics,
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Text(stringResource(R.string.fullscreenlyricsview_retry_fetching))
                                    }
                                }
                            }
                        }

                        else -> {
                            val appSettings = remember { AppSettings.getInstance(context) }
                            val translationAutoWord by appSettings.playerLyricsAlignment.collectAsState()
                            val autoWordSync = translationAutoWord == "AUTO"
                            val wordByWordLyrics = remember(lyrics, autoWordSync) {
                                lyrics.getWordByWordLyricsOrNull() ?: run {
                                    if (autoWordSync && lyrics.syncedLyrics != null) {
                                        try {
                                            val options = LrcUtils.LrcParserOptions(
                                                trim = true, multiLine = true, errorText = null, autoWordSync = true
                                            )
                                            val parsed = LrcUtils.parseLyrics(
                                                lyrics.syncedLyrics, audioMimeType = null,
                                                parserOptions = options, format = LrcUtils.LyricFormat.LRC
                                            )
                                            if (parsed is SemanticLyrics.SyncedLyrics) {
                                                LrcUtils.convertSemanticLyricsToWordByWord(parsed)
                                            } else null
                                        } catch (e: Exception) {
                                            null
                                        }
                                    } else null
                                }
                            }

                            if (wordByWordLyrics != null) {
                                WordByWordLyricsView(
                                    wordByWordLyrics = wordByWordLyrics,
                                    currentPlaybackTime = currentTimeMs,
                                    isPlaying = isPlaying,
                                    positionProvider = positionProvider,
                                    syncOffset = manualSyncOffsetMs,
                                    modifier = Modifier.fillMaxSize(),
                                    onSeek = onLyricsSeek,
                                    lyricsSource = lyrics.source,
                                    textSizeMultiplier = playerLyricsTextSize,
                                    textAlignment = lyricsTextAlign,
                                    showTranslation = showTranslation,
                                    showRomanization = showRomanization
                                )
                            } else {
                                val lyricsText = remember(lyrics) {
                                    lyrics.getBestLyrics() ?: ""
                                }
                                SyncedLyricsView(
                                    lyrics = lyricsText,
                                    currentPlaybackTime = currentTimeMs,
                                    isPlaying = isPlaying,
                                    positionProvider = positionProvider,
                                    syncOffset = manualSyncOffsetMs,
                                    modifier = Modifier.fillMaxSize(),
                                    onSeek = onLyricsSeek,
                                    showTranslation = showTranslation,
                                    showRomanization = showRomanization,
                                    lyricsSource = lyrics.source,
                                    textSizeMultiplier = playerLyricsTextSize,
                                    textAlignment = lyricsTextAlign
                                )
                            }
                        }
                    }

                    // Floating Romanization and Translation Stack (on the right)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isLoadingLyrics || !autoHideLyricsControls || controlsVisible,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 16.dp, end = 4.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Quick Toggle Romanization
                            FilledTonalIconToggleButton(
                                checked = showRomanization,
                                onCheckedChange = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    appSettings.setShowLyricsRomanization(it)
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = MaterialSymbolIcon("translate"),
                                    contentDescription = stringResource(R.string.fullscreenlyricsview_romanization),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Quick Toggle Translation
                            FilledTonalIconToggleButton(
                                checked = showTranslation,
                                onCheckedChange = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    appSettings.setShowLyricsTranslation(it)
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = MaterialSymbolIcon("subtitles"),
                                    contentDescription = stringResource(R.string.fullscreenlyricsview_translation),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Floating Lyrics Editor and Lyrics Settings Stack (on the left)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isLoadingLyrics || !autoHideLyricsControls || controlsVisible,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut(),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(bottom = 16.dp, start = 4.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (lyrics?.hasLyrics() == true) {
                                FilledTonalIconButton(
                                    onClick = {
                                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                        showShareCardSheet = true
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = MaterialSymbolIcon("share"),
                                        contentDescription = stringResource(R.string.share_lyrics_card_title),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            // Quick Open Lyrics Editor
                            FilledTonalIconButton(
                                onClick = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    onShowLyricsEditor()
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = MaterialSymbolIcon("edit"),
                                    contentDescription = stringResource(R.string.edit_lyrics),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Quick Open Lyrics Settings
                            FilledTonalIconButton(
                                onClick = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    onNavigateToLyricsSettings()
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = MaterialSymbolIcon("settings"),
                                    contentDescription = stringResource(R.string.lyrics_settings),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
            ) {
                // A. TOP BAR: Horizontal Artwork, Metadata and close button (always visible)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Expressive-shaped Cover Art
                    val artShape = rememberExpressiveShapeFor(ExpressiveShapeTarget.SONG_ART)
                    Surface(
                        shape = artShape,
                        color = glassBgColor,
                        border = BorderStroke(1.dp, glassBorderColor),
                        modifier = Modifier
                            .size(64.dp)
                            .graphicsLayer {
                                scaleX = artworkScaleState
                                scaleY = artworkScaleState
                            }
                    ) {
                        M3ImageUtils.M3MediaImage(
                            data = song?.artworkUri,
                            contentDescription = stringResource(R.string.fullscreenlyricsview_cover_artwork),
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(12.dp),
                            type = M3PlaceholderType.TRACK,
                            name = song?.title,
                            expressiveShape = artShape
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // Song details (Title + Artist)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = song?.title ?: stringResource(R.string.unknown_song),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = textPrimaryColor,
                                letterSpacing = 0.1.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = song?.artist ?: stringResource(R.string.unknown_artist),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                color = textSecondaryColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Close button: Material 3 FilledTonalIconButton
                    FilledTonalIconButton(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            onClose()
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = RhythmIcons.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.onboarding_dismiss),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // B. SCROLLING LYRICS AREA (with floating controls)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val hasLyrics = lyrics?.hasLyrics() == true && lyrics.isErrorMessage().not()

                    when {
                        isLoadingLyrics -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ContainedLoadingIndicator()
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = stringResource(R.string.fullscreenlyricsview_loading_synced_lyrics),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = textSecondaryColor
                                    )
                                }
                            }
                        }

                        !hasLyrics -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(32.dp)
                                ) {
                                    Icon(
                                        imageVector = RhythmIcons.MusicNote,
                                        contentDescription = null,
                                        tint = textSecondaryColor.copy(alpha = 0.5f),
                                        modifier = Modifier.size(64.dp)
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Text(
                                        text = stringResource(R.string.fullscreenlyricsview_lyrics_arent_available_for),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = textPrimaryColor,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    RhythmGroupedButton(
                                        size = RhythmButtonSize.Small
                                    ) {
                                        RhythmButtonWeighted(
                                            onClick = {
                                                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                                onRetryLyrics()
                                            },
                                            weight = 1f,
                                            isFirst = true,
                                            isLast = false,
                                            icon = RhythmIcons.Refresh,
                                            text = stringResource(R.string.updates_retry)
                                        )
                                        RhythmButtonWeighted(
                                            onClick = {
                                                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                                onShowLyricsEditor()
                                            },
                                            weight = 1f,
                                            isFirst = false,
                                            isLast = false,
                                            icon = RhythmIcons.Player.Lyrics,
                                            text = stringResource(R.string.lyrics_editor_short)
                                        )
                                        RhythmButtonWeighted(
                                            onClick = {
                                                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                                onNavigateToLyricsSettings()
                                            },
                                            weight = 1f,
                                            isFirst = false,
                                            isLast = true,
                                            icon = MaterialSymbolIcon("settings", filled = true),
                                            text = stringResource(R.string.lyrics_settings_short)
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            val appSettingsInst = remember { AppSettings.getInstance(context) }
                            val lyricsAlignment by appSettingsInst.playerLyricsAlignment.collectAsState()
                            val autoWordSync = lyricsAlignment == "AUTO"
                            val wordByWordLyrics = remember(lyrics, autoWordSync) {
                                lyrics.getWordByWordLyricsOrNull() ?: run {
                                    if (autoWordSync && lyrics.syncedLyrics != null) {
                                        try {
                                            val options = LrcUtils.LrcParserOptions(
                                                trim = true, multiLine = true, errorText = null, autoWordSync = true
                                            )
                                            val parsed = LrcUtils.parseLyrics(
                                                lyrics.syncedLyrics, audioMimeType = null,
                                                parserOptions = options, format = LrcUtils.LyricFormat.LRC
                                            )
                                            if (parsed is SemanticLyrics.SyncedLyrics) {
                                                LrcUtils.convertSemanticLyricsToWordByWord(parsed)
                                            } else null
                                        } catch (e: Exception) {
                                            null
                                        }
                                    } else null
                                }
                            }

                            if (wordByWordLyrics != null) {
                                WordByWordLyricsView(
                                    wordByWordLyrics = wordByWordLyrics,
                                    currentPlaybackTime = currentTimeMs,
                                    isPlaying = isPlaying,
                                    positionProvider = positionProvider,
                                    syncOffset = manualSyncOffsetMs,
                                    modifier = Modifier.fillMaxSize(),
                                    onSeek = onLyricsSeek,
                                    lyricsSource = lyrics.source,
                                    textSizeMultiplier = playerLyricsTextSize,
                                    textAlignment = lyricsTextAlign,
                                    showTranslation = showTranslation,
                                    showRomanization = showRomanization
                                )
                            } else {
                                val lyricsText = remember(lyrics) {
                                    lyrics.getBestLyrics() ?: ""
                                }
                                SyncedLyricsView(
                                    lyrics = lyricsText,
                                    currentPlaybackTime = currentTimeMs,
                                    isPlaying = isPlaying,
                                    positionProvider = positionProvider,
                                    syncOffset = manualSyncOffsetMs,
                                    modifier = Modifier.fillMaxSize(),
                                    onSeek = onLyricsSeek,
                                    showTranslation = showTranslation,
                                    showRomanization = showRomanization,
                                    lyricsSource = lyrics.source,
                                    textSizeMultiplier = playerLyricsTextSize,
                                    textAlignment = lyricsTextAlign
                                )
                            }
                        }
                    }

                    // Floating Romanization and Translation Stack (on the right)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isLoadingLyrics || !autoHideLyricsControls || controlsVisible,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 16.dp, end = 4.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Quick Toggle Romanization
                            FilledTonalIconToggleButton(
                                checked = showRomanization,
                                onCheckedChange = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    appSettings.setShowLyricsRomanization(it)
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = MaterialSymbolIcon("translate"),
                                    contentDescription = stringResource(R.string.fullscreenlyricsview_romanization),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Quick Toggle Translation
                            FilledTonalIconToggleButton(
                                checked = showTranslation,
                                onCheckedChange = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    appSettings.setShowLyricsTranslation(it)
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = MaterialSymbolIcon("subtitles"),
                                    contentDescription = stringResource(R.string.fullscreenlyricsview_translation),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Floating Lyrics Editor and Lyrics Settings Stack (on the left)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isLoadingLyrics || !autoHideLyricsControls || controlsVisible,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut(),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(bottom = 16.dp, start = 4.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (lyrics?.hasLyrics() == true) {
                                FilledTonalIconButton(
                                    onClick = {
                                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                        showShareCardSheet = true
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = MaterialSymbolIcon("share"),
                                        contentDescription = stringResource(R.string.share_lyrics_card_title),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            // Quick Open Lyrics Editor
                            FilledTonalIconButton(
                                onClick = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    onShowLyricsEditor()
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = MaterialSymbolIcon("edit"),
                                    contentDescription = stringResource(R.string.edit_lyrics),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // Quick Open Lyrics Settings
                            FilledTonalIconButton(
                                onClick = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    onNavigateToLyricsSettings()
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = MaterialSymbolIcon("settings"),
                                    contentDescription = stringResource(R.string.lyrics_settings),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // C. SYNC TUNER DOCK: Translucent slider or quick buttons to tweak sync offset in real time
                AnimatedVisibility(
                    visible = (isLoadingLyrics || hasSyncedLyrics) && (!autoHideLyricsControls || controlsVisible),
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it })
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = glassBgColor,
                            border = BorderStroke(1.dp, glassBorderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.fullscreenlyricsview_realtime_sync_adjustment),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = textSecondaryColor
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Nudge Backwards
                                    val nudgeBackInteractionSource = remember { MutableInteractionSource() }
                                    val nudgeBackPressed by nudgeBackInteractionSource.collectIsPressedAsState()
                                    val nudgeBackScale by animateFloatAsState(
                                        targetValue = if (nudgeBackPressed) 0.90f else 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        ),
                                        label = "nudge_back_bounce"
                                    )
                                    Surface(
                                        onClick = {
                                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                            manualSyncOffsetMs -= 500L
                                        },
                                        shape = CircleShape,
                                        color = (if (isDark) Color.White else Color.Black).copy(alpha = 0.12f),
                                        modifier = Modifier
                                            .size(36.dp)
                                            .graphicsLayer {
                                                scaleX = nudgeBackScale
                                                scaleY = nudgeBackScale
                                            },
                                        interactionSource = nudgeBackInteractionSource
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                imageVector = MaterialSymbolIcon("chevron_left"),
                                                contentDescription = stringResource(R.string.lyrics_nudge_backward),
                                                tint = textPrimaryColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    // Display Current Offset
                                    val offsetSeconds = manualSyncOffsetMs / 1000f
                                    Text(
                                        text = String.format(Locale.ROOT, "%+.1fs", offsetSeconds),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )

                                    // Nudge Forwards
                                    val nudgeForwardInteractionSource = remember { MutableInteractionSource() }
                                    val nudgeForwardPressed by nudgeForwardInteractionSource.collectIsPressedAsState()
                                    val nudgeForwardScale by animateFloatAsState(
                                        targetValue = if (nudgeForwardPressed) 0.90f else 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        ),
                                        label = "nudge_forward_bounce"
                                    )
                                    Surface(
                                        onClick = {
                                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                            manualSyncOffsetMs += 500L
                                        },
                                        shape = CircleShape,
                                        color = (if (isDark) Color.White else Color.Black).copy(alpha = 0.12f),
                                        modifier = Modifier
                                            .size(36.dp)
                                            .graphicsLayer {
                                                scaleX = nudgeForwardScale
                                                scaleY = nudgeForwardScale
                                            },
                                        interactionSource = nudgeForwardInteractionSource
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                imageVector = MaterialSymbolIcon("chevron_right"),
                                                contentDescription = stringResource(R.string.lyrics_nudge_forward),
                                                tint = textPrimaryColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    // Reset Button
                                    if (manualSyncOffsetMs != 0L) {
                                        Icon(
                                            imageVector = RhythmIcons.Restore,
                                            contentDescription = stringResource(R.string.fullscreenlyricsview_reset_offset),
                                            tint = textSecondaryColor,
                                            modifier = Modifier
                                                .padding(start = 6.dp)
                                                .size(20.dp)
                                                .bouncyClickable {
                                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                                    manualSyncOffsetMs = 0L
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // D. GLASSMORPHIC CONTROL DOCK: Integrated with the official material ExpressivePlayerControlGroup
                AnimatedVisibility(
                    visible = isLoadingLyrics || !autoHideLyricsControls || controlsVisible,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it })
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp)
                        ) {
                            ExpressivePlayerControlGroup(
                                isPlaying = isPlaying,
                                showSeekButtons = false,
                                onPrevious = onSkipPrevious,
                                onPlayPause = onPlayPause,
                                onNext = onSkipNext,
                                onSeekBack = {},
                                onSeekForward = {},
                                useGlassEffect = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showShareCardSheet) {
        LyricsShareCardSheet(
            song = song,
            lyrics = lyrics,
            currentPositionMs = currentTimeMs + manualSyncOffsetMs,
            onDismiss = { showShareCardSheet = false }
        )
    }
}


@Composable
private fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bouncy_click"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}
