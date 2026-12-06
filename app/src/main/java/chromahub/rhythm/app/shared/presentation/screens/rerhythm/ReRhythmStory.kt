/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(
    androidx.compose.animation.ExperimentalSharedTransitionApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package chromahub.rhythm.app.shared.presentation.screens.rerhythm

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.repository.ReRhythm
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonType
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonWeighted
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils

private val STEP_LABELS = intArrayOf(
    R.string.recap_step_intro,
    R.string.recap_step_minutes,
    R.string.recap_step_top_song,
    R.string.recap_step_top_songs,
    R.string.recap_step_top_artists,
    R.string.recap_step_top_albums,
    R.string.recap_step_genres,
    R.string.recap_step_clock,
    R.string.recap_step_habits,
    R.string.recap_story_step_personality_label,
    R.string.recap_step_summary
)

/**
 * Full-screen, edge-to-edge ReRhythm story replay. Owns the pager-free step state, the persistent
 * chrome, touch navigation, auto-advance and the share preview overlay.
 */
@Composable
fun ReRhythmStory(
    reRhythm: ReRhythm,
    artistArtworkUri: String? = null,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()

    var step by rememberSaveable { mutableIntStateOf(0) }
    var holdPaused by remember { mutableStateOf(false) }
    var userPaused by remember { mutableStateOf(false) }
    var shareOpen by remember { mutableStateOf(false) }
    val entryState = remember { MutableTransitionState(false).apply { targetState = true } }

    BackHandler { if (shareOpen) shareOpen = false else onClose() }

    val paused = holdPaused || userPaused || shareOpen
    val pausedState = rememberUpdatedState(paused)

    val palettes = rememberStoryPalettes()
    val palette = palettes[step.coerceIn(0, palettes.lastIndex)]
    val background by animateColorAsState(
        targetValue = palette.background,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 380),
        label = "story_background"
    )

    val progress = remember { Animatable(0f) }

    val view = LocalView.current
    val storyLight = background.luminance() > 0.5f
    val themeLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    DisposableEffect(view, storyLight) {
        val window = (context as? Activity)?.window
        if (window != null) {
            WindowCompat.enableEdgeToEdge(window)
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = storyLight
            controller.isAppearanceLightNavigationBars = storyLight
        }
        onDispose {
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = themeLight
                controller.isAppearanceLightNavigationBars = themeLight
            }
        }
    }

    LaunchedEffect(step) {
        progress.snapTo(0f)
        var last = withFrameNanos { it }
        while (progress.value < 1f) {
            val now = withFrameNanos { it }
            if (!pausedState.value) {
                val delta = (now - last) / 1_000_000_000f
                progress.snapTo((progress.value + delta * 1000f / STORY_STEP_DURATION_MS).coerceAtMost(1f))
            }
            last = now
        }
        if (!pausedState.value && step < STORY_STEP_COUNT - 1) {
            step += 1
        }
    }

    val goPrevious: () -> Unit = {
        if (step > 0) {
            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
            step -= 1
        }
    }
    val goNext: () -> Unit = {
        if (step < STORY_STEP_COUNT - 1) {
            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
            step += 1
        }
    }

    AnimatedVisibility(
        visibleState = entryState,
        enter = EnterTransition.None
    ) {
        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(background)
                    .pointerInput(step, shareOpen) {
                        if (shareOpen) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Final
                            )
                            val consumedByChild = down.isConsumed
                            holdPaused = true

                            var released = false
                            var upPosition = down.position
                            while (!released) {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    upPosition = change.position
                                    released = true
                                }
                            }
                            holdPaused = false

                            if (
                                released && !consumedByChild &&
                                (upPosition - down.position).getDistance() <= viewConfiguration.touchSlop
                            ) {
                                if (down.position.x < size.width * 0.3f) goPrevious() else goNext()
                            }
                        }
                    }
            ) {
                StoryBackdrop(
                    step = step,
                    color = palette.foreground,
                    background = palette.background
                )

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        (
                            fadeIn(
                                animationSpec = tween(
                                    durationMillis = if (reducedMotion) 0 else 240,
                                    delayMillis = if (reducedMotion) 0 else 120
                                )
                            ) + slideInVertically(
                                animationSpec = tween(durationMillis = if (reducedMotion) 0 else 320)
                            ) { it / 32 }
                            ).togetherWith(
                            fadeOut(animationSpec = tween(durationMillis = if (reducedMotion) 0 else 160))
                        )
                    },
                    label = "story_step",
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    StoryStep(
                        step = page,
                        reRhythm = reRhythm,
                        artistArtworkUri = artistArtworkUri,
                        palette = palettes[page.coerceIn(0, palettes.lastIndex)],
                        paused = paused,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this@AnimatedContent,
                        reducedMotion = reducedMotion,
                        onReplay = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                            step = 0
                        },
                        onShare = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                            shareOpen = true
                        }
                    )
                }

                StoryChrome(
                    step = step,
                    year = reRhythm.year,
                    progress = progress.value,
                    paused = paused,
                    palette = palette,
                    reducedMotion = reducedMotion,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    onTogglePause = { userPaused = !userPaused },
                    onShare = {
                        HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                        shareOpen = true
                    },
                    onClose = onClose,
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                if (step in 1 until STORY_STEP_COUNT - 1) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .widthIn(max = 1040.dp)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                    ) {
                        Text(
                            text = stringResource(STEP_LABELS[step.coerceIn(0, STEP_LABELS.lastIndex)]),
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.foreground
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (shareOpen) {
                    ReRhythmShareSheet(
                        reRhythm = reRhythm,
                        onDismiss = { shareOpen = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun StoryStep(
    step: Int,
    reRhythm: ReRhythm,
    artistArtworkUri: String?,
    palette: StoryPalette,
    paused: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    reducedMotion: Boolean,
    onReplay: () -> Unit,
    onShare: () -> Unit
) {
    when (step) {
        0 -> ReRhythmIntroSlide(
            reRhythm = reRhythm,
            palette = palette,
            paused = paused,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            reducedMotion = reducedMotion
        )
        1 -> ReRhythmMinutesSlide(reRhythm = reRhythm, palette = palette, paused = paused)
        2 -> ReRhythmTopSongSlide(reRhythm = reRhythm, palette = palette, paused = paused)
        3 -> ReRhythmTopSongsSlide(reRhythm = reRhythm, palette = palette, paused = paused)
        4 -> ReRhythmTopArtistsSlide(reRhythm = reRhythm, artistArtworkUri = artistArtworkUri, palette = palette, paused = paused)
        5 -> ReRhythmTopAlbumsSlide(reRhythm = reRhythm, palette = palette, paused = paused)
        6 -> ReRhythmGenresSlide(reRhythm = reRhythm, palette = palette, paused = paused)
        7 -> ReRhythmClockSlide(reRhythm = reRhythm, palette = palette, paused = paused)
        8 -> ReRhythmHabitsSlide(reRhythm = reRhythm, palette = palette, paused = paused)
        9 -> ReRhythmPersonalitySlide(reRhythm = reRhythm, palette = palette, paused = paused)
        else -> ReRhythmSummarySlide(
            reRhythm = reRhythm,
            palette = palette,
            paused = paused,
            onReplay = onReplay,
            onShare = onShare
        )
    }
}

@Composable
private fun StoryChrome(
    step: Int,
    year: Int,
    progress: Float,
    paused: Boolean,
    palette: StoryPalette,
    reducedMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    onTogglePause: () -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val horizontalPadding = if (maxWidth >= 600.dp) 24.dp else 16.dp
        Column(
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(STORY_STEP_COUNT) { index ->
                val fraction = when {
                    index < step -> 1f
                    index > step -> 0f
                    else -> progress.coerceIn(0f, 1f)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(lerp(palette.foreground, palette.background, 0.75f))
                ) {
                    if (fraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .clip(RoundedCornerShape(50))
                                .background(palette.foreground)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                AnimatedContent(
                    targetState = step > 0,
                    transitionSpec = {
                        fadeIn(tween(if (reducedMotion) 0 else 200)) togetherWith
                            fadeOut(tween(if (reducedMotion) 0 else 150))
                    },
                    label = "story_watermark"
                ) { showWatermark ->
                    if (showWatermark) {
                        with(sharedTransitionScope) {
                            Row(
                                modifier = Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "rerhythm_brand"),
                                    animatedVisibilityScope = this@AnimatedContent,
                                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                                        contentScale = ContentScale.Fit,
                                        alignment = Alignment.CenterStart
                                    ),
                                    boundsTransform = { _, _ ->
                                        tween(
                                            durationMillis = if (reducedMotion) 0 else 480,
                                            easing = FastOutSlowInEasing
                                        )
                                    }
                                ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RhythmAppMark(size = 38.dp)
                                Text(
                                    text = stringResource(R.string.recap_brand_short, shortYearNumber(year)),
                                    style = StoryStyles.title(18, palette.foreground),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            val buttonContainer = palette.foreground
            val buttonContent = palette.background

            Spacer(Modifier.width(12.dp))

            RhythmGroupedButton(
                size = RhythmButtonSize.Small,
                isFillMaxWidth = false,
                spacing = 1.dp
            ) {
                RhythmButtonWeighted(
                    onClick = onTogglePause,
                    type = RhythmButtonType.Tonal,
                    size = RhythmButtonSize.Medium,
                    icon = MaterialSymbolIcon(
                        if (paused) "play_arrow" else "pause",
                        filled = true
                    ),
                    contentDescription = stringResource(
                        if (paused) R.string.cd_play else R.string.cd_pause
                    ),
                    isFirst = true,
                    isLast = false,
                    height = 38.dp,
                    iconSize = 24.dp,
                    useWeight = false,
                    containerColor = buttonContainer,
                    contentColor = buttonContent
                )
                RhythmButtonWeighted(
                    onClick = onShare,
                    type = RhythmButtonType.Tonal,
                    size = RhythmButtonSize.Medium,
                    icon = MaterialSymbolIcon("share"),
                    contentDescription = stringResource(R.string.cd_share),
                    isFirst = false,
                    isLast = false,
                    height = 38.dp,
                    iconSize = 24.dp,
                    useWeight = false,
                    containerColor = buttonContainer,
                    contentColor = buttonContent
                )
                RhythmButtonWeighted(
                    onClick = onClose,
                    type = RhythmButtonType.Tonal,
                    size = RhythmButtonSize.Medium,
                    icon = MaterialSymbolIcon("close"),
                    contentDescription = stringResource(R.string.cd_close),
                    isFirst = false,
                    isLast = true,
                    height = 38.dp,
                    iconSize = 24.dp,
                    useWeight = false,
                    containerColor = buttonContainer,
                    contentColor = buttonContent
                )
            }
        }
        }
    }
}
