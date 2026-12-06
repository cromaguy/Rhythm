/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package chromahub.rhythm.app.shared.presentation.screens.recap

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseInOutQuart
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import chromahub.rhythm.app.R
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.shared.data.repository.ListeningRecap
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsGroup
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsItem
import chromahub.rhythm.app.shared.presentation.components.SettingsPalettes
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.shared.presentation.components.common.M3CircularLoader
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonType
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonWeighted
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils
import java.time.LocalDate

/**
 * Navigation destination wrapper. Loads the same year recap the stats screen computes and then
 * hosts the hub as a normal screen, so entry/exit transitions and system back match Stats.
 */
@Composable
fun ListeningRecapRoute(
    onClose: () -> Unit,
    viewModel: MusicViewModel = viewModel()
) {
    val songs by viewModel.songs.collectAsState()
    val artists by viewModel.artists.collectAsState()
    var recap by remember { mutableStateOf<ListeningRecap?>(null) }

    LaunchedEffect(songs) {
        recap = runCatching {
            viewModel.getPlaybackStatsRepository().loadListeningRecap(LocalDate.now().year, songs)
        }.getOrNull()
    }

    val loadedRecap = recap
    if (loadedRecap == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            M3CircularLoader(modifier = Modifier.size(48.dp), strokeWidth = 4f)
        }
    } else {
        val artistArtworkUri = loadedRecap.topArtist?.let { topArtist ->
            artists.firstOrNull { it.name.equals(topArtist, ignoreCase = true) }
                ?.artworkUri?.toString()
        }
        ListeningRecapHub(
            recap = loadedRecap,
            artistArtworkUri = artistArtworkUri,
            onDismiss = onClose
        )
    }
}

@Composable
fun ListeningRecapHub(
    recap: ListeningRecap,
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
        label = "recap_hub_nav",
        modifier = Modifier.fillMaxSize()
    ) { play ->
        if (play) {
            ListeningRecapStory(
                recap = recap,
                artistArtworkUri = artistArtworkUri,
                onClose = { playing = false }
            )
        } else {
            RecapHubContent(
                recap = recap,
                onBack = onDismiss,
                onPlay = { playing = true }
            )
        }
    }
}

/**
 * Same shell, spacing and component vocabulary as the Rhythm stats screen: a collapsible
 * header, 20dp gutters, 24dp section rhythm, settings groups for the summary rows and one
 * custom hero card for the recap itself.
 */
@Composable
private fun RecapHubContent(
    recap: ListeningRecap,
    onBack: () -> Unit,
    onPlay: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        CollapsibleHeaderScreen(
            title = stringResource(R.string.recap_hub_title),
            showBackButton = true,
            onBackClick = {
                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                onBack()
            },
        ) { modifier ->
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Spacer(Modifier.height(12.dp))

                RecapHeroCard(
                    recap = recap,
                    onPlay = {
                        HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                        onPlay()
                    }
                )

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
                                    stringResource(
                                        R.string.recap_hub_summary,
                                        compactNumberText(recapMinutes(recap.totalListenedMs)),
                                        recap.activeDays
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
                                Text(recap.topArtist ?: stringResource(R.string.recap_empty))
                            },
                            onClick = onPlay
                        ),
                        Material3SettingsItem(
                            icon = MaterialSymbolIcon("graphic_eq", filled = true),
                            palette = SettingsPalettes.Lime,
                            title = { Text(stringResource(R.string.recap_genres_badge)) },
                            description = {
                                Text(topGenreName(recap) ?: stringResource(R.string.recap_genres_fallback))
                            },
                            onClick = onPlay
                        ),
                        Material3SettingsItem(
                            icon = MaterialSymbolIcon("auto_stories", filled = true),
                            palette = SettingsPalettes.Amber,
                            title = { Text(stringResource(R.string.recap_personality_badge)) },
                            description = { Text(recap.personality.title) },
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
                                        if (recap.isYearComplete) R.string.recap_hub_status_complete
                                        else R.string.recap_hub_status_in_progress
                                    )
                                )
                            }
                        )
                    ),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun RecapHeroCard(recap: ListeningRecap, onPlay: () -> Unit) {
    val container = MaterialTheme.colorScheme.primaryContainer
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val cookie = MaterialShapes.Cookie9Sided.toShape()
    val flower = MaterialShapes.SoftBurst.toShape()
    val transition = rememberInfiniteTransition(label = "recap_hero_shapes")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 60_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "recap_hero_spin"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
        shape = RoundedCornerShape(32.dp),
        color = container
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 90.dp, y = (-70).dp)
                    .size(300.dp)
                    .graphicsLayer { rotationZ = spin }
                    .background(lerp(onContainer, container, 0.9f), cookie)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-80).dp, y = 70.dp)
                    .size(230.dp)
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
                    text = (recap.year % 100).toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 66.sp,
                        lineHeight = 68.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-2).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = onContainer
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = stringResource(
                        R.string.recap_hub_summary,
                        compactNumberText(recapMinutes(recap.totalListenedMs)),
                        recap.activeDays
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = onContainer
                )

                Spacer(Modifier.height(20.dp))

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
