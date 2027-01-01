/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package chromahub.rhythm.app.shared.presentation.screens.rerhythm

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseInOutQuart
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import chromahub.rhythm.app.R
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberMusicViewModel
import chromahub.rhythm.app.shared.data.repository.ReRhythm
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsGroup
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsItem
import chromahub.rhythm.app.shared.presentation.components.SettingsPalettes
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.shared.presentation.components.common.M3CircularLoader
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonType
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonWeighted
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils
import java.time.LocalDate

/**
 * Navigation destination wrapper. Loads the same year ReRhythm the stats screen computes and then
 * hosts the hub as a normal screen, so entry/exit transitions and system back match Stats.
 */
@Composable
fun ReRhythmRoute(
    onClose: () -> Unit,
    viewModel: MusicViewModel = rememberMusicViewModel()
) {
    val songs by viewModel.songs.collectAsState()
    val artists by viewModel.artists.collectAsState()
    var reRhythm by remember { mutableStateOf<ReRhythm?>(null) }

    LaunchedEffect(songs) {
        reRhythm = runCatching {
            viewModel.getPlaybackStatsRepository().loadReRhythm(LocalDate.now().year, songs)
        }.getOrNull()
    }

    val loaded = reRhythm
    if (loaded == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            M3CircularLoader(modifier = Modifier.size(48.dp), strokeWidth = 4f)
        }
    } else {
        val artistArtworkUri = loaded.topArtist?.let { topArtist ->
            artists.firstOrNull { it.name.equals(topArtist, ignoreCase = true) }
                ?.artworkUri?.toString()
        }
        ReRhythmHub(
            reRhythm = loaded,
            artistArtworkUri = artistArtworkUri,
            onDismiss = onClose
        )
    }
}

@Composable
fun ReRhythmHub(
    reRhythm: ReRhythm,
    artistArtworkUri: String? = null,
    onDismiss: () -> Unit
) {
    var playing by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = !playing) { onDismiss() }

    AnimatedContent(
        targetState = playing,
        transitionSpec = {
            (
                fadeIn(tween(300)) +
                    slideInVertically(
                        animationSpec = tween(350, easing = EaseInOutQuart)
                    ) { it / 4 }
                ).togetherWith(
                fadeOut(tween(300)) +
                    slideOutVertically(
                        animationSpec = tween(350, easing = EaseInOutQuart)
                    ) { it / 4 }
            )
        },
        label = "rerhythm_hub_nav",
        modifier = Modifier.fillMaxSize()
    ) { play ->
        if (play) {
            ReRhythmStory(
                reRhythm = reRhythm,
                artistArtworkUri = artistArtworkUri,
                onClose = { playing = false }
            )
        } else {
            ReRhythmHubContent(
                reRhythm = reRhythm,
                onBack = onDismiss,
                onPlay = { playing = true }
            )
        }
    }
}

@Composable
private fun ReRhythmHubContent(
    reRhythm: ReRhythm,
    onBack: () -> Unit,
    onPlay: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val launchStory: () -> Unit = {
        HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
        onPlay()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideOrShort = maxWidth >= 600.dp || maxHeight < 520.dp
            val useTwoColumns = maxWidth >= 600.dp
            val isCompactHeight = maxHeight < 520.dp

            CollapsibleHeaderScreen(
                title = stringResource(R.string.recap_hub_title),
                showBackButton = true,
                onBackClick = {
                    HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                    onBack()
                },
                headerContentSpacing = 12.dp,
                headerContent = if (isWideOrShort) {
                    null
                } else {
                    {
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            ReRhythmHeroCard(
                                reRhythm = reRhythm,
                                onPlay = launchStory
                            )
                        }
                    }
                }
            ) { modifier ->
                when {
                    useTwoColumns -> {
                        Box(
                            modifier = modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Row(
                                modifier = Modifier
                                    .widthIn(max = 1080.dp)
                                    .fillMaxSize()
                                    .padding(horizontal = 20.dp, vertical = if (isCompactHeight) 8.dp else 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(24.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(0.92f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState())
                                        .navigationBarsPadding()
                                ) {
                                    Spacer(Modifier.height(chromahub.rhythm.app.shared.presentation.components.common.LocalCollapsibleHeaderContentPadding.current))
                                    ReRhythmHeroCard(
                                        reRhythm = reRhythm,
                                        heroHeight = if (isCompactHeight) 212.dp else 284.dp,
                                        onPlay = launchStory
                                    )
                                    Spacer(Modifier.height(16.dp))
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1.08f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState())
                                        .navigationBarsPadding(),
                                    verticalArrangement = Arrangement.spacedBy(20.dp)
                                ) {
                                    Spacer(Modifier.height(chromahub.rhythm.app.shared.presentation.components.common.LocalCollapsibleHeaderContentPadding.current))
                                    ReRhythmHubSections(
                                        reRhythm = reRhythm,
                                        onPlay = onPlay
                                    )
                                    Spacer(Modifier.height(16.dp))
                                }
                            }
                        }
                    }
                    isWideOrShort -> {
                        Column(
                            modifier = modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Spacer(Modifier.height(chromahub.rhythm.app.shared.presentation.components.common.LocalCollapsibleHeaderContentPadding.current))
                            ReRhythmHeroCard(
                                reRhythm = reRhythm,
                                heroHeight = 212.dp,
                                onPlay = launchStory
                            )
                            ReRhythmHubSections(
                                reRhythm = reRhythm,
                                onPlay = onPlay
                            )
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                    else -> {
                        Column(
                            modifier = modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp)
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            Spacer(Modifier.height(chromahub.rhythm.app.shared.presentation.components.common.LocalCollapsibleHeaderContentPadding.current))
                            ReRhythmHubSections(
                                reRhythm = reRhythm,
                                onPlay = onPlay
                            )
                            Spacer(Modifier.height(32.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReRhythmHubSections(
    reRhythm: ReRhythm,
    onPlay: () -> Unit
) {
    Material3SettingsGroup(
        items = listOf(
            Material3SettingsItem(
                icon = MaterialSymbolIcon("schedule", filled = true),
                palette = SettingsPalettes.SkyBlue,
                title = {
                    Text(
                        text = stringResource(R.string.recap_step_minutes),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                description = {
                    Text(
                        pluralStringResource(
                            R.plurals.recap_hub_summary,
                            reRhythm.activeDays,
                            compactNumberText(reRhythmMinutes(reRhythm.totalListenedMs)),
                            reRhythm.activeDays
                        )
                    )
                },
                onClick = onPlay
            ),
            Material3SettingsItem(
                icon = MaterialSymbolIcon("artist", filled = true),
                palette = SettingsPalettes.Purple,
                title = { Text(stringResource(R.string.recap_artists_badge)) },
                description = {
                    Text(reRhythm.topArtist ?: stringResource(R.string.recap_empty))
                },
                onClick = onPlay
            ),
            Material3SettingsItem(
                icon = MaterialSymbolIcon("graphic_eq", filled = true),
                palette = SettingsPalettes.Lime,
                title = { Text(stringResource(R.string.recap_genres_badge)) },
                description = {
                    Text(topGenreName(reRhythm) ?: stringResource(R.string.recap_genres_fallback))
                },
                onClick = onPlay
            ),
            Material3SettingsItem(
                icon = MaterialSymbolIcon("history", filled = true),
                palette = SettingsPalettes.Amber,
                title = { Text(stringResource(R.string.recap_personality_badge)) },
                description = { Text(listeningAgeSummary(reRhythm)) },
                onClick = onPlay
            )
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    )

    Material3SettingsGroup(
        items = listOf(
            Material3SettingsItem(
                icon = MaterialSymbolIcon("lock", filled = true),
                palette = SettingsPalettes.Slate,
                title = {
                    Text(
                        text = stringResource(R.string.recap_hub_privacy),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            ),
            Material3SettingsItem(
                icon = MaterialSymbolIcon("event", filled = true),
                palette = SettingsPalettes.Emerald,
                title = { Text(stringResource(R.string.recap_step_summary)) },
                description = {
                    Text(
                        stringResource(
                            if (reRhythm.isYearComplete) R.string.recap_hub_status_complete
                            else R.string.recap_hub_status_in_progress
                        )
                    )
                }
            )
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    )
}

@Composable
private fun ReRhythmHeroCard(
    reRhythm: ReRhythm,
    heroHeight: Dp = 248.dp,
    onPlay: () -> Unit
) {
    val container = MaterialTheme.colorScheme.primaryContainer
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val cookie = MaterialShapes.Cookie9Sided.toShape()
    val flower = MaterialShapes.SoftBurst.toShape()
    val transition = rememberInfiniteTransition(label = "rerhythm_hero_shapes")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 60_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rerhythm_hero_spin"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeight),
        shape = RoundedCornerShape(32.dp),
        color = container
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 90.dp, y = (-70).dp)
                    .requiredSize(280.dp)
                    .graphicsLayer { rotationZ = spin }
                    .background(lerp(onContainer, container, 0.9f), cookie)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-80).dp, y = 70.dp)
                    .requiredSize(210.dp)
                    .graphicsLayer { rotationZ = -spin * 0.7f }
                    .background(lerp(onContainer, container, 0.92f), flower)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                Spacer(Modifier.weight(1f))

                Text(
                    text = shortYearText(reRhythm.year),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 58.sp,
                        lineHeight = 60.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-2).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = onContainer
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = pluralStringResource(
                        R.plurals.recap_hub_summary,
                        reRhythm.activeDays,
                        compactNumberText(reRhythmMinutes(reRhythm.totalListenedMs)),
                        reRhythm.activeDays
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = onContainer
                )

                Spacer(Modifier.height(16.dp))

                RhythmGroupedButton(
                    modifier = Modifier.fillMaxWidth(),
                    size = RhythmButtonSize.Large
                ) {
                    RhythmButtonWeighted(
                        onClick = onPlay,
                        type = RhythmButtonType.Filled,
                        size = RhythmButtonSize.Large,
                        text = stringResource(R.string.recap_hub_play),
                        icon = MaterialSymbolIcon("play_arrow", filled = true),
                        isFirst = true,
                        isLast = true,
                        height = 52.dp,
                        containerColor = onContainer,
                        contentColor = container
                    )
                }
            }
        }
    }
}
