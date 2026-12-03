/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package chromahub.rhythm.app.shared.presentation.components.dialogs

import android.graphics.Color as AndroidColor
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.carousel.CarouselDefaults
import androidx.compose.material3.carousel.HorizontalUncontainedCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.repository.ListeningRecap
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsGroup
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsItem
import chromahub.rhythm.app.shared.presentation.components.SettingsBadgePalette
import chromahub.rhythm.app.shared.presentation.components.SettingsPalettes
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapeTarget
import chromahub.rhythm.app.shared.presentation.components.common.MarqueeText
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonType
import chromahub.rhythm.app.shared.presentation.components.common.RhythmDetailActionButton
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShape
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShapeFor
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.ui.theme.MusicDimensions
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.ImageUtils
import chromahub.rhythm.app.util.HapticUtils
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.SchemeExpressive
import java.util.Locale
import kotlin.random.Random
import java.util.concurrent.TimeUnit
import kotlin.math.absoluteValue

private enum class RecapStep(val word: String) {
    HOURS("Hours"),
    RHYTHM("Rhythm"),
    DAY("Top day"),
    ARTIST("Top artist"),
    ALBUMS("Top albums"),
    SONGS("Top songs"),
    ERA("Your era"),
    DISCOVERY("Discovery")
}

private fun recapSteps(recap: ListeningRecap): List<RecapStep> = buildList {
    add(RecapStep.HOURS)
    add(RecapStep.RHYTHM)
    if (recap.biggestDay != null || recap.favoriteDayOfWeek != null) add(RecapStep.DAY)
    if (recap.topArtist != null) add(RecapStep.ARTIST)
    if (recap.topAlbums.isNotEmpty()) add(RecapStep.ALBUMS)
    if (recap.topSongs.isNotEmpty()) add(RecapStep.SONGS)
    if (recap.topDecade != null) add(RecapStep.ERA)
    if (recap.uniqueArtists > 0 || recap.uniqueAlbums > 0) add(RecapStep.DISCOVERY)
}

private data class ReplayBlob(
    val sizeFactor: Float,
    val xFactor: Float,
    val yFactor: Float,
    val alpha: Float
)

/** One big, one medium, one small shape; the trio morphs and re-skins per step. */
private val REPLAY_BLOBS = listOf(
    ReplayBlob(0.92f, -0.26f, -0.10f, 0.10f),
    ReplayBlob(0.46f, 0.58f, 0.36f, 0.08f),
    ReplayBlob(0.24f, 0.04f, 0.74f, 0.10f)
)

private val REPLAY_BLOB_SHAPES = listOf(
    listOf("SUNNY", "FLOWER", "GEM"),
    listOf("COOKIE_12", "HEART", "GEM"),
    listOf("SOFT_BURST", "CLOVER_4_LEAF", "HEART"),
    listOf("FLOWER", "SUNNY", "CLOVER_8_LEAF"),
    listOf("HEART", "COOKIE_6", "GEM"),
    listOf("COOKIE_9", "SOFT_BURST", "CLOVER_4_LEAF"),
    listOf("CLOVER_8_LEAF", "GEM", "SUNNY")
)

@Composable
fun ListeningRecapDialog(
    recap: ListeningRecap,
    onDismiss: () -> Unit,
    artistArtworkUri: String? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val steps = remember(recap) { recapSteps(recap) }
    val pageCount = steps.size + 1
    val pagerState = rememberPagerState(pageCount = { pageCount })

    val themeBackground = MaterialTheme.colorScheme.primary
    val songAccent = rememberArtworkAccent(recap.topSongs.firstOrNull()?.albumArtUri)
    val artistAccent = rememberArtworkAccent(artistArtworkUri) ?: songAccent
    val albumAccent = rememberArtworkAccent(recap.topAlbums.firstOrNull()?.artworkUri)

    var paletteTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(pagerState.currentPage) { paletteTick++ }
    val expressiveAccents = remember(recap, paletteTick, pageCount) {
        val random = Random(recap.year * 1000L + paletteTick * 7919L + pageCount)
        List(pageCount) { randomExpressiveAccent(random.nextLong()) }
    }
    var introArtworkUri by remember(recap) { mutableStateOf<String?>(null) }
    val introAccent = rememberArtworkAccent(introArtworkUri)
    val stepAccent = if (pagerState.currentPage == 0) {
        introAccent ?: expressiveAccents[0]
    } else when (steps.getOrNull(pagerState.currentPage - 1)) {
        RecapStep.SONGS -> songAccent ?: themeBackground
        RecapStep.ARTIST -> artistAccent ?: themeBackground
        RecapStep.ALBUMS -> albumAccent ?: themeBackground
        else -> expressiveAccents[pagerState.currentPage % expressiveAccents.size]
    }
    val background by animateColorAsState(
        targetValue = stepAccent.asReplayBackground(),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "replay_background"
    )
    val foreground = if (background.luminance() > 0.45f) Color(0xFF141414) else Color.White

    val useDarkSystemIcons = foreground.luminance() > 0.5f
    LaunchedEffect(Unit) {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
        window.statusBarColor = AndroidColor.TRANSPARENT
        window.navigationBarColor = AndroidColor.TRANSPARENT
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = useDarkSystemIcons
            isAppearanceLightNavigationBars = useDarkSystemIcons
        }
    }

    val onShareReplay: () -> Unit = {
        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
        scope.launch {
            val bitmap = ReplayShareCardRenderer.renderCard(
                context = context,
                recap = recap,
                accentColor = background,
                artistArtworkUri = artistArtworkUri
            )
            if (bitmap != null) {
                val intent = ReplayShareCardRenderer.shareIntent(context, bitmap)
                if (intent != null) {
                    context.startActivity(Intent.createChooser(intent, "Share Replay"))
                }
            }
        }
    }

    val goNext: () -> Unit = {
        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
        if (pagerState.currentPage >= pageCount - 1) {
            onDismiss()
        } else {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme.copy(
                primary = background,
                onPrimary = foreground
            )
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
        ) {
            RecapBackdrop(
                pagerState = pagerState,
                foreground = foreground,
                accent = background
            )

            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                AnimatedVisibility(
                    visible = pagerState.currentPage > 0,
                    enter = fadeIn(tween(280)) + slideInVertically(tween(320)) { -it / 2 },
                    exit = fadeOut(tween(200)) + slideOutVertically(tween(220)) { -it / 2 }
                ) {
                    Box(modifier = Modifier.statusBarsPadding()) {
                        RecapBrandHeader(recap = recap, foreground = foreground)
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { page ->
                    val pageOffset = (
                        (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        ).absoluteValue

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = 1f - (pageOffset * 0.55f).coerceAtMost(0.45f)
                                val scale = 1f - (pageOffset * 0.04f).coerceAtMost(0.04f)
                                scaleX = scale
                                scaleY = scale
                            }
                    ) {
                        if (page == 0) {
                            ReplayIntroPage(
                                recap = recap,
                                pagerState = pagerState,
                                foreground = foreground,
                                onShare = onShareReplay,
                                onStart = {
                                    scope.launch { pagerState.animateScrollToPage(1) }
                                },
                                onArtworkChanged = { uri -> introArtworkUri = uri },
                                fallbackColor = background,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 24.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 560.dp)
                                ) {
                                    val step = steps.getOrNull(page - 1)
                                    if (step != null) {
                                        when (step) {
                                            RecapStep.HOURS -> RecapHoursPage(recap, step, page)
                                            RecapStep.RHYTHM -> RecapRhythmPage(recap, step, page)
                                            RecapStep.DAY -> RecapDayPage(recap, step, page)
                                            RecapStep.ARTIST -> RecapArtistPage(recap, step, page, artistArtworkUri)
                                            RecapStep.ALBUMS -> RecapAlbumsPage(recap, step, page)
                                            RecapStep.SONGS -> RecapSongsPage(recap, step, page)
                                            RecapStep.ERA -> RecapEraPage(recap, step, page)
                                            RecapStep.DISCOVERY -> RecapDiscoveryPage(recap, step, page)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (pagerState.currentPage > 0) {
                    RecapFooter(
                        pagerState = pagerState,
                        pageCount = pageCount,
                        onNext = goNext
                    )
                }
            }

            if (pagerState.currentPage == 0) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 16.dp, end = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.rhythm_splash_logo),
                        contentDescription = null,
                        modifier = Modifier
                            .size(42.dp)
                            .alpha(0.55f)
                    )
                    Text(
                        text = "Rhythm",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun ReplayIntroPage(
    recap: ListeningRecap,
    pagerState: PagerState,
    foreground: Color,
    onShare: () -> Unit,
    onStart: () -> Unit,
    onArtworkChanged: (String?) -> Unit,
    fallbackColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val progress = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
    val artworks = remember(recap) {
        (recap.topAlbums.mapNotNull { it.artworkUri } + recap.topSongs.mapNotNull { it.albumArtUri })
            .distinct()
            .take(8)
    }
    val carouselState = rememberCarouselState { artworks.size.coerceAtLeast(1) }
    LaunchedEffect(artworks) {
        if (artworks.size <= 1) return@LaunchedEffect
        carouselState.scrollToItem(carouselState.currentItem.coerceIn(0, artworks.lastIndex))
        while (true) {
            kotlinx.coroutines.delay(3400)
            if (!carouselState.isScrollInProgress) {
                carouselState.animateScrollToItem(
                    (carouselState.currentItem + 1) % artworks.size,
                    animationSpec = tween(durationMillis = 900)
                )
            }
        }
    }
    LaunchedEffect(carouselState) {
        snapshotFlow { carouselState.currentItem }.collect { index ->
            onArtworkChanged(artworks.getOrNull(index))
        }
    }

    BoxWithConstraints(modifier = modifier.background(fallbackColor)) {
        if (artworks.isEmpty()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(fallbackColor)
            )
        } else {
            HorizontalUncontainedCarousel(
                state = carouselState,
                itemWidth = maxWidth,
                itemSpacing = 0.dp,
                contentPadding = PaddingValues(0.dp),
                flingBehavior = CarouselDefaults.singleAdvanceFlingBehavior(state = carouselState),
                modifier = Modifier.fillMaxSize()
            ) { index ->
                artworks.getOrNull(index)?.let { uri ->
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(uri)
                            .crossfade(false)
                            .build(),
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to fallbackColor.copy(alpha = 0.16f),
                            0.34f to fallbackColor.copy(alpha = 0.10f),
                            0.60f to fallbackColor.copy(alpha = 0.42f),
                            0.82f to fallbackColor.copy(alpha = 0.82f),
                            1f to fallbackColor.copy(alpha = 0.97f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = (1f - progress * 1.35f).coerceIn(0f, 1f)
                    translationY = progress * 80f
                }
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "Replay",
                    style = MaterialTheme.typography.displayLarge.copy(letterSpacing = (-2).sp),
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = (recap.year % 100).toString(),
                    style = MaterialTheme.typography.displayMedium.copy(letterSpacing = (-1).sp),
                    fontWeight = FontWeight.Black,
                    color = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Your Music, Your Rhythm.",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.95f),
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Your year, one story at a time.",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Normal,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(22.dp))
            RhythmGroupedButton(
                size = RhythmButtonSize.Large,
                isFillMaxWidth = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                RhythmDetailActionButton(
                    onClick = onShare,
                    weight = 1f,
                    height = 52.dp,
                    isFirst = true,
                    isLast = false,
                    type = RhythmButtonType.Tonal,
                    icon = RhythmIcons.Share,
                    iconSize = 20.dp,
                    text = "Share",
                    textStyle = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                RhythmDetailActionButton(
                    onClick = onStart,
                    weight = 1f,
                    height = 52.dp,
                    isFirst = false,
                    isLast = true,
                    type = RhythmButtonType.Filled,
                    icon = RhythmIcons.ArrowRight,
                    iconSize = 20.dp,
                    text = "Start",
                    textStyle = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    containerColor = Color.White,
                    contentColor = Color.Black
                )
            }
        }
    }
}
private fun randomExpressiveAccent(seed: Long): Color {
    val random = Random(seed)
    val scheme = SchemeExpressive(
        Hct.from(
            (random.nextFloat() * 360f).toDouble(),
            45.0 + random.nextDouble() * 20.0,
            50.0
        ),
        false,
        0.0
    )
    return Color(scheme.primary)
}

@Composable
private fun RecapBrandHeader(
    recap: ListeningRecap,
    foreground: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(top = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(R.drawable.rhythm_splash_logo),
            contentDescription = null,
            modifier = Modifier.size(70.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = "Replay",
            style = MaterialTheme.typography.displaySmall.copy(letterSpacing = (-1).sp),
            fontWeight = FontWeight.Black,
            color = foreground
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = (recap.year % 100).toString(),
            style = MaterialTheme.typography.displaySmall.copy(letterSpacing = (-1).sp),
            fontWeight = FontWeight.Black,
            color = foreground.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun RecapBackdrop(
    pagerState: PagerState,
    foreground: Color,
    accent: Color
) {
    val transition = rememberInfiniteTransition(label = "replay_backdrop")
    val breathe by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 54000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    val scroll = pagerState.currentPage + pagerState.currentPageOffsetFraction
    val shapeSet = REPLAY_BLOB_SHAPES[
        ((pagerState.currentPage % REPLAY_BLOB_SHAPES.size) + REPLAY_BLOB_SHAPES.size) % REPLAY_BLOB_SHAPES.size
    ]

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        REPLAY_BLOBS.forEachIndexed { index, blob ->
            val shape = rememberExpressiveShape(shapeSet[index.coerceAtMost(shapeSet.lastIndex)])
            val phase = scroll * (0.6f + index * 0.35f) + index * 0.33f
            Box(
                modifier = Modifier
                    .offset(x = maxWidth * blob.xFactor, y = maxHeight * blob.yFactor)
                    .size(maxWidth * blob.sizeFactor)
                    .graphicsLayer {
                        rotationZ = if (index == 0) spin else phase * 120f
                        val morph = 1f + 0.12f * (phase - kotlin.math.floor(phase))
                        scaleX = breathe * morph
                        scaleY = breathe * morph
                        alpha = blob.alpha * (0.7f + 0.3f * (1f - (scroll - kotlin.math.floor(scroll))))
                    }
                    .background(color = foreground, shape = shape)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0f),
                            Color.Black.copy(alpha = 0.10f)
                        )
                    )
                )
        )
    }
}

@Composable
private fun rememberArtworkAccent(uri: String?): Color? {
    val context = LocalContext.current
    return produceState<Color?>(initialValue = null, uri) {
        value = if (uri.isNullOrBlank()) {
            null
        } else {
            runCatching {
                val bitmap = ImageUtils.loadArtworkBitmap(context, uri.toUri())
                    ?: return@runCatching null
                var red = 0L
                var green = 0L
                var blue = 0L
                var samples = 0
                val stepX = (bitmap.width / 12).coerceAtLeast(1)
                val stepY = (bitmap.height / 12).coerceAtLeast(1)
                var y = 0
                while (y < bitmap.height) {
                    var x = 0
                    while (x < bitmap.width) {
                        val pixel = bitmap.getPixel(x, y)
                        if (AndroidColor.alpha(pixel) > 200) {
                            red += AndroidColor.red(pixel)
                            green += AndroidColor.green(pixel)
                            blue += AndroidColor.blue(pixel)
                            samples++
                        }
                        x += stepX
                    }
                    y += stepY
                }
                if (samples == 0) {
                    null
                } else {
                    Color(
                        red = (red / samples / 255f),
                        green = (green / samples / 255f),
                        blue = (blue / samples / 255f)
                    )
                }
            }.getOrNull()
        }
    }.value
}

private fun Color.asReplayBackground(): Color {
    val luma = luminance()
    return when {
        luma > 0.55f -> lerp(this, Color.Black, 0.35f)
        luma < 0.10f -> lerp(this, Color.White, 0.15f)
        else -> this
    }
}
@Composable
private fun RecapStepWord(word: String, page: Int) {
    var entered by remember(page) { mutableStateOf(false) }
    val progress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(
            durationMillis = 480,
            delayMillis = 120,
            easing = FastOutSlowInEasing
        ),
        label = "recap_step_word"
    )
    LaunchedEffect(page) { entered = true }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(
            text = word,
            style = MaterialTheme.typography.displayLarge.copy(letterSpacing = (-2).sp),
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onPrimary,
            maxLines = 1,
            modifier = Modifier.graphicsLayer {
                alpha = progress
                translationX = (1f - progress) * 80f
            }
        )
    }
}

@Composable
private fun RecapFooter(
    pagerState: PagerState,
    pageCount: Int,
    onNext: () -> Unit
) {
    val isLast = pagerState.currentPage >= pageCount - 1
    val accent = MaterialTheme.colorScheme.primary
    val foreground = MaterialTheme.colorScheme.onPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(top = 4.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            repeat(pageCount) { index ->
                val isActive = pagerState.currentPage == index
                val width by animateDpAsState(
                    targetValue = if (isActive) 22.dp else 8.dp,
                    label = "recap_dot_width"
                )
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(width = width, height = 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) foreground else foreground.copy(alpha = 0.3f)
                        )
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onNext,
            shape = RoundedCornerShape(40.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = foreground,
                contentColor = accent
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
        ) {
            Text(
                text = when {
                    isLast -> "Done"
                    pagerState.currentPage == 0 -> "Start"
                    else -> "Next"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = if (isLast) RhythmIcons.Check else RhythmIcons.ArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun RecapHoursPage(recap: ListeningRecap, step: RecapStep, page: Int) {
    val foreground = MaterialTheme.colorScheme.onPrimary
    val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(recap.totalListenedMs)
    val hours = totalMinutes / 60
    val avgMinutes = TimeUnit.MILLISECONDS.toMinutes(recap.averageDailyMs)
    val straightDays = totalMinutes / (60 * 24)

    RecapStepWord(word = step.word, page = page)
    Spacer(Modifier.height(2.dp))

    Text(
        text = "You spent",
        style = MaterialTheme.typography.titleMedium,
        color = foreground.copy(alpha = 0.75f)
    )

    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = if (hours > 0) hours.grouped() else totalMinutes.grouped(),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Black,
            color = foreground
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = when {
                hours > 1L -> "hours"
                hours == 1L -> "hour"
                else -> "minutes"
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = foreground.copy(alpha = 0.8f),
            modifier = Modifier.padding(bottom = 10.dp)
        )
    }

    Text(
        text = "listening to music in ${recap.year}.",
        style = MaterialTheme.typography.bodyLarge,
        color = foreground.copy(alpha = 0.8f)
    )

    Spacer(Modifier.height(14.dp))

    Text(
        text = buildString {
            append("${recap.totalPlays.grouped()} plays across ${recap.activeDays} active days")
            append(" — about $avgMinutes minutes a day.")
            if (straightDays > 0) append(" That's $straightDays full days of music, back to back.")
        },
        style = MaterialTheme.typography.bodyLarge,
        color = foreground.copy(alpha = 0.75f)
    )

    Spacer(Modifier.height(20.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        RecapMetricTile(
            metric = RecapMetric(
                icon = MaterialSymbolIcon("play_circle", filled = true),
                label = "Total plays",
                value = recap.totalPlays.grouped(),
                palette = SettingsPalettes.Lime
            ),
            shape = connectedRecapTileShape(row = 0, col = 0, totalRows = 1),
            modifier = Modifier.weight(1f)
        )
        RecapMetricTile(
            metric = RecapMetric(
                icon = MaterialSymbolIcon("schedule", filled = true),
                label = "Daily average",
                value = "$avgMinutes min",
                palette = SettingsPalettes.SkyBlue
            ),
            shape = connectedRecapTileShape(row = 0, col = 1, totalRows = 1),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun RecapRhythmPage(recap: ListeningRecap, step: RecapStep, page: Int) {
    val foreground = MaterialTheme.colorScheme.onPrimary
    val peakHour = recap.hourlyDurationsMs.indices.maxByOrNull { recap.hourlyDurationsMs[it] } ?: 0
    val maxBucket = (recap.hourlyDurationsMs.maxOrNull() ?: 0L).coerceAtLeast(1L)

    RecapStepWord(word = step.word, page = page)
    Spacer(Modifier.height(2.dp))

    Text(
        text = "You're a",
        style = MaterialTheme.typography.titleMedium,
        color = foreground.copy(alpha = 0.75f)
    )
    Text(
        text = recap.personality.title,
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Black,
        color = foreground
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = recap.personality.subtitle,
        style = MaterialTheme.typography.bodyLarge,
        color = foreground.copy(alpha = 0.8f)
    )

    Spacer(Modifier.height(20.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "When you listen",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = foreground,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = CircleShape,
            color = recapSolidColor(0.28f),
            contentColor = foreground
        ) {
            Text(
                text = "Peak ${hourLabel(peakHour)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }

    Spacer(Modifier.height(16.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(116.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        recap.hourlyDurationsMs.forEachIndexed { hour, bucketMs ->
            val fraction = (bucketMs.toFloat() / maxBucket.toFloat()).coerceIn(0f, 1f)
            val isPeak = hour == peakHour && bucketMs > 0L
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height((10f + fraction * 106f).dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        when {
                            isPeak -> foreground
                            fraction >= 0.5f -> foreground.copy(alpha = 0.6f)
                            else -> foreground.copy(alpha = 0.25f)
                        }
                    )
            )
        }
    }

    Spacer(Modifier.height(8.dp))

    Row(modifier = Modifier.fillMaxWidth()) {
        listOf("12a", "6a", "12p", "6p", "12a").forEachIndexed { index, label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = foreground.copy(alpha = 0.7f),
                textAlign = when (index) {
                    0 -> TextAlign.Start
                    4 -> TextAlign.End
                    else -> TextAlign.Center
                },
                modifier = Modifier.weight(1f)
            )
        }
    }

    Spacer(Modifier.height(18.dp))

    RecapHighlightCard(
        icon = MaterialSymbolIcon("schedule", filled = true),
        title = "Your peak listening hour",
        subtitle = "That's when your library gets the most airtime",
        trailing = hourLabel(peakHour)
    )
}

@Composable
private fun RecapDayPage(recap: ListeningRecap, step: RecapStep, page: Int) {
    val foreground = MaterialTheme.colorScheme.onPrimary
    val biggestDayMinutes = TimeUnit.MILLISECONDS.toMinutes(recap.biggestDayDurationMs)
    val favouriteWeekday = recap.favoriteDayOfWeek
        ?.getDisplayName(TextStyle.FULL, Locale.getDefault())

    RecapStepWord(word = step.word, page = page)
    Spacer(Modifier.height(2.dp))

    Text(
        text = stringResource(R.string.recap_biggest_listening_day),
        style = MaterialTheme.typography.titleMedium,
        color = foreground.copy(alpha = 0.75f)
    )

    recap.biggestDay?.let { day ->
        Text(
            text = day.formattedDay(),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Black,
            color = foreground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "$biggestDayMinutes minutes of music on a single day — no other day came close.",
            style = MaterialTheme.typography.bodyLarge,
            color = foreground.copy(alpha = 0.8f)
        )
        Spacer(Modifier.height(20.dp))
    }

    favouriteWeekday?.let { weekday ->
        RecapHighlightCard(
            icon = MaterialSymbolIcon("calendar_month", filled = true),
            title = "$weekday is your day",
            subtitle = "Across ${recap.year}, this weekday got the most playtime",
            trailing = weekday.take(3)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "You showed up on ${recap.activeDays} of ${recap.daysInRange} days in ${recap.year}.",
            style = MaterialTheme.typography.bodyLarge,
            color = foreground.copy(alpha = 0.75f)
        )
    }
}

@Composable
private fun RecapArtistPage(
    recap: ListeningRecap,
    step: RecapStep,
    page: Int,
    artistArtworkUri: String?
) {
    val context = LocalContext.current
    val foreground = MaterialTheme.colorScheme.onPrimary
    val artistShape = rememberExpressiveShapeFor(
        ExpressiveShapeTarget.ARTIST_ART,
        fallbackShape = CircleShape
    )
    val artist = recap.topArtist ?: return
    val playShare = if (recap.totalPlays > 0) {
        (recap.topArtistPlayCount.toFloat() / recap.totalPlays.toFloat() * 100f).toInt()
    } else 0

    RecapStepWord(word = step.word, page = page)
    Spacer(Modifier.height(2.dp))

    Text(
        text = "You couldn't stop playing",
        style = MaterialTheme.typography.titleMedium,
        color = foreground.copy(alpha = 0.75f)
    )

    Spacer(Modifier.height(14.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = artistShape,
            color = recapSolidColor(0.28f),
            contentColor = foreground,
            modifier = Modifier.size(84.dp)
        ) {
            if (!artistArtworkUri.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(artistArtworkUri)
                        .crossfade(true)
                        .build(),
                    contentDescription = artist,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = artist.trim().take(1).uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = foreground
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = artist,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = foreground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${recap.topArtistPlayCount.grouped()} plays",
                style = MaterialTheme.typography.bodyLarge,
                color = foreground.copy(alpha = 0.78f)
            )
        }
    }

    Spacer(Modifier.height(20.dp))

    RecapHighlightCard(
        icon = MaterialSymbolIcon("artist", filled = true),
        title = "$playShare% of your plays",
        subtitle = "Out of ${recap.uniqueArtists.grouped()} artists in your year",
        trailing = "#1"
    )

    val alsoPlayed = recap.topArtists
        .filterNot { it.name.equals(artist, ignoreCase = true) }
        .take(3)
    if (alsoPlayed.isNotEmpty()) {
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Also in your top artists",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = foreground.copy(alpha = 0.8f)
        )
        Spacer(Modifier.height(8.dp))
        Material3SettingsGroup(
            items = alsoPlayed.map { recapArtist ->
                Material3SettingsItem(
                    leadingContent = {
                        ArtistRankArt(
                            name = recapArtist.name,
                            uri = null
                        )
                    },
                    title = {
                        Text(
                            text = recapArtist.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    trailingContent = {
                        Text(
                            text = "${recapArtist.playCount.grouped()} plays",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = foreground
                        )
                    }
                )
            },
            containerColor = recapSolidColor(0.2f)
        )
        val remainingArtists = recap.uniqueArtists - 1 - alsoPlayed.size
        if (remainingArtists > 0) {
            Spacer(Modifier.height(14.dp))
            RecapMoreRow(
                label = "and ${remainingArtists.grouped()} more artists",
                artworks = listOfNotNull(artistArtworkUri),
                fallbackIcon = RhythmIcons.ArtistFilled
            )
        }
    }
}

@Composable
private fun ArtistRankArt(name: String, uri: String?) {
    val context = LocalContext.current
    val shape = rememberExpressiveShapeFor(
        ExpressiveShapeTarget.ARTIST_ART,
        fallbackShape = CircleShape
    )
    Surface(
        shape = shape,
        color = recapSolidColor(0.34f),
        modifier = Modifier.size(44.dp)
    ) {
        if (!uri.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(uri)
                    .crossfade(true)
                    .build(),
                contentDescription = name,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = name.trim().take(1).uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun RecapMoreRow(
    label: String,
    artworks: List<String>,
    fallbackIcon: MaterialSymbolIcon
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(modifier = Modifier.width(110.dp).height(44.dp)) {
            repeat(3) { index ->
                val uri = artworks.getOrNull(index)
                if (uri != null) {
                    AlbumStackArt(uri = uri, offsetDp = index * 22)
                } else {
                    Box(
                        modifier = Modifier
                            .padding(start = (index * 22).dp)
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(recapSolidColor(0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = fallbackIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun RecapSongsPage(recap: ListeningRecap, step: RecapStep, page: Int) {
    val foreground = MaterialTheme.colorScheme.onPrimary

    RecapStepWord(word = step.word, page = page)
    Spacer(Modifier.height(2.dp))

    Text(
        text = "Your most played songs",
        style = MaterialTheme.typography.titleMedium,
        color = foreground.copy(alpha = 0.75f)
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = "The tracks you kept coming back to in ${recap.year}.",
        style = MaterialTheme.typography.bodyLarge,
        color = foreground.copy(alpha = 0.75f)
    )

    Spacer(Modifier.height(14.dp))

    Material3SettingsGroup(
        items = recap.topSongs.take(5).mapIndexed { index, song ->
            Material3SettingsItem(
                leadingContent = {
                    SongRankBadge(
                        rank = index + 1,
                        albumArtUri = song.albumArtUri,
                        isTop = index == 0
                    )
                },
                title = {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                description = {
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = foreground.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingContent = {
                    Text(
                        text = "${song.playCount.grouped()} plays",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = foreground
                    )
                }
            )
        },
        containerColor = recapSolidColor(0.2f)
    )
}

@Composable
private fun RecapEraPage(recap: ListeningRecap, step: RecapStep, page: Int) {
    val foreground = MaterialTheme.colorScheme.onPrimary
    val decade = recap.topDecade ?: return
    val share = (decade.share * 100).toInt()

    RecapStepWord(word = step.word, page = page)
    Spacer(Modifier.height(2.dp))

    Text(
        text = "Your favourite era",
        style = MaterialTheme.typography.titleMedium,
        color = foreground.copy(alpha = 0.75f)
    )
    Text(
        text = "${decade.decade}s",
        style = MaterialTheme.typography.displayLarge,
        fontWeight = FontWeight.Black,
        color = foreground
    )
    Text(
        text = "$share% of everything you listened to was released in the ${decade.decade}s.",
        style = MaterialTheme.typography.bodyLarge,
        color = foreground.copy(alpha = 0.8f)
    )

    Spacer(Modifier.height(20.dp))

    RecapHighlightCard(
        icon = MaterialSymbolIcon("history", filled = true),
        title = "A decade on repeat",
        subtitle = "Release years of the music in your library",
        trailing = "${decade.decade}s"
    )
}

@Composable
private fun RecapDiscoveryPage(recap: ListeningRecap, step: RecapStep, page: Int) {
    val foreground = MaterialTheme.colorScheme.onPrimary

    RecapStepWord(word = step.word, page = page)
    Spacer(Modifier.height(2.dp))

    Text(
        text = "You explored",
        style = MaterialTheme.typography.titleMedium,
        color = foreground.copy(alpha = 0.75f)
    )
    Text(
        text = "${recap.uniqueArtists.grouped()} artists",
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Black,
        color = foreground
    )
    Text(
        text = "across ${recap.uniqueAlbums.grouped()} albums in ${recap.year}.",
        style = MaterialTheme.typography.bodyLarge,
        color = foreground.copy(alpha = 0.8f)
    )

    Spacer(Modifier.height(20.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        RecapMetricTile(
            metric = RecapMetric(
                icon = MaterialSymbolIcon("artist", filled = true),
                label = "Artists",
                value = recap.uniqueArtists.grouped(),
                palette = SettingsPalettes.Amber
            ),
            shape = connectedRecapTileShape(row = 0, col = 0, totalRows = 1),
            modifier = Modifier.weight(1f)
        )
        RecapMetricTile(
            metric = RecapMetric(
                icon = MaterialSymbolIcon("album", filled = true),
                label = "Albums",
                value = recap.uniqueAlbums.grouped(),
                palette = SettingsPalettes.Rose
            ),
            shape = connectedRecapTileShape(row = 0, col = 1, totalRows = 1),
            modifier = Modifier.weight(1f)
        )
    }
}
@Composable
private fun RecapAlbumsPage(recap: ListeningRecap, step: RecapStep, page: Int) {
    val foreground = MaterialTheme.colorScheme.onPrimary
    val albums = recap.topAlbums
    val visible = albums.take(4)

    RecapStepWord(word = step.word, page = page)
    Spacer(Modifier.height(2.dp))

    Text(
        text = "Your top albums",
        style = MaterialTheme.typography.titleMedium,
        color = foreground.copy(alpha = 0.75f)
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = "The records that shaped your year.",
        style = MaterialTheme.typography.bodyLarge,
        color = foreground.copy(alpha = 0.75f)
    )

    Spacer(Modifier.height(14.dp))

    Material3SettingsGroup(
        items = visible.mapIndexed { index, album ->
            Material3SettingsItem(
                leadingContent = {
                    AlbumRankArt(album.artworkUri, rank = index + 1)
                },
                title = {
                    Text(
                        text = album.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                description = {
                    Text(
                        text = album.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = foreground.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingContent = {
                    Text(
                        text = "${album.playCount.grouped()} plays",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = foreground
                    )
                }
            )
        },
        containerColor = recapSolidColor(0.2f)
    )

    if (recap.uniqueAlbums > visible.size) {
        Spacer(Modifier.height(14.dp))
        RecapMoreRow(
            label = "and ${(recap.uniqueAlbums - visible.size).grouped()} more albums",
            artworks = albums.mapNotNull { it.artworkUri }.take(3),
            fallbackIcon = RhythmIcons.AlbumFilled
        )
    }
}

@Composable
private fun AlbumRankArt(uri: String?, rank: Int) {
    val context = LocalContext.current
    val shape = rememberExpressiveShapeFor(
        ExpressiveShapeTarget.SONG_ART,
        fallbackShape = RoundedCornerShape(12.dp)
    )
    Surface(
        shape = shape,
        color = recapSolidColor(0.34f),
        modifier = Modifier.size(44.dp)
    ) {
        if (!uri.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(uri)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = rank.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun AlbumStackArt(uri: String, offsetDp: Int) {
    val context = LocalContext.current
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(uri)
            .crossfade(true)
            .build(),
        contentDescription = null,
        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        modifier = Modifier
            .padding(start = offsetDp.dp)
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
    )
}

private data class RecapMetric(
    val icon: MaterialSymbolIcon,
    val label: String,
    val value: String,
    val palette: SettingsBadgePalette
)

@Composable
private fun RecapMetricTile(
    metric: RecapMetric,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    val tileColor = metric.palette.container
    val contentColor = metric.palette.tint

    Surface(
        shape = shape,
        color = tileColor,
        contentColor = contentColor,
        modifier = modifier
            .fillMaxWidth()
            .height(MusicDimensions.infoTileHeight)
            .clip(shape)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = metric.icon,
                contentDescription = null,
                tint = contentColor.copy(alpha = MusicDimensions.infoTileWatermarkAlpha),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(
                        x = MusicDimensions.infoTileBackdropCut,
                        y = MusicDimensions.infoTileBackdropCut
                    )
                    .size(MusicDimensions.infoTileIconSize)
            )

            MarqueeText(
                text = metric.value,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 18.sp,
                    color = contentColor,
                    fontWeight = FontWeight.Bold
                ),
                gradientEdgeColor = tileColor,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(
                        start = MusicDimensions.infoTileInset,
                        end = MusicDimensions.infoTileInset,
                        bottom = MusicDimensions.infoTileInset
                    )
            )

            Text(
                text = metric.label,
                style = MaterialTheme.typography.titleSmall.copy(
                    color = contentColor,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(
                        top = MusicDimensions.infoTileInset,
                        start = MusicDimensions.infoTileInset,
                        end = MusicDimensions.infoTileInset
                    )
            )
        }
    }
}

private fun connectedRecapTileShape(row: Int, col: Int, totalRows: Int): RoundedCornerShape {
    val isFirstRow = row == 0
    val isLastRow = row == totalRows - 1
    return when (col) {
        0 -> when {
            isFirstRow && isLastRow -> RoundedCornerShape(topStart = 24.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 8.dp)
            isFirstRow -> RoundedCornerShape(topStart = 24.dp, topEnd = 8.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
            isLastRow -> RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 8.dp)
            else -> RoundedCornerShape(8.dp)
        }
        else -> when {
            isFirstRow && isLastRow -> RoundedCornerShape(topStart = 8.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 24.dp)
            isFirstRow -> RoundedCornerShape(topStart = 8.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
            isLastRow -> RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 8.dp, bottomEnd = 24.dp)
            else -> RoundedCornerShape(8.dp)
        }
    }
}

@Composable
private fun RecapHighlightCard(
    icon: MaterialSymbolIcon,
    title: String,
    subtitle: String,
    trailing: String
) {
    val accent = MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 6.dp),
        color = MaterialTheme.colorScheme.onPrimary,
        contentColor = accent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = accent.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun SongRankBadge(
    rank: Int,
    albumArtUri: String?,
    isTop: Boolean
) {
    val context = LocalContext.current
    val foreground = MaterialTheme.colorScheme.onPrimary
    val artShape = rememberExpressiveShapeFor(
        ExpressiveShapeTarget.SONG_ART,
        fallbackShape = RoundedCornerShape(12.dp)
    )

    if (albumArtUri.isNullOrBlank()) {
        Surface(
            shape = CircleShape,
            color = if (isTop) foreground else recapSolidColor(0.34f),
            contentColor = if (isTop) MaterialTheme.colorScheme.primary else foreground
        ) {
            Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rank.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black
                )
            }
        }
    } else {
        Surface(
            shape = artShape,
            color = recapSolidColor(0.34f),
            modifier = Modifier.size(40.dp)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(albumArtUri)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun recapSolidColor(blend: Float): Color = lerp(
    MaterialTheme.colorScheme.primary,
    MaterialTheme.colorScheme.onPrimary,
    blend
)

private fun Long.grouped(): String = NumberFormat.getIntegerInstance().format(this)

private fun Int.grouped(): String = NumberFormat.getIntegerInstance().format(this)

private fun hourLabel(hour: Int): String = when {
    hour == 0 -> "12 AM"
    hour < 12 -> "$hour AM"
    hour == 12 -> "12 PM"
    else -> "${hour - 12} PM"
}

private fun LocalDate.formattedDay(): String =
    format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
