/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package chromahub.rhythm.app.shared.presentation.screens.recap

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.repository.ListeningRecap
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShape
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.time.Month
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

internal const val STORY_STEP_COUNT = 11
internal const val STORY_STEP_DURATION_MS = 5_500

/** Standard horizontal page margin for every slide. */
internal val StoryGutter = 24.dp

/** Vertical space the persistent chrome occupies below the status bar. */
internal val StoryChromeHeight = 76.dp

/**
 * Explicit per-step tonal palette. Each slide pulls its background, headline ink, accent and
 * supporting ink from here so the story reads as one continuous, deliberate mood.
 */
internal data class StoryPalette(
    val background: Color,
    val foreground: Color,
    val accent: Color,
    val onAccent: Color,
    val secondaryText: Color,
    val container: Color,
    val onContainer: Color,
    val onContainerMuted: Color
)

/** A Material 3 container pair ordered light-to-dark instead of by theme polarity. */
private data class StoryRole(val light: Color, val dark: Color)

private fun Color.storyRoleWith(other: Color): StoryRole =
    if (luminance() >= other.luminance()) StoryRole(this, other) else StoryRole(other, this)

/**
 * Palettes built only from the active Material 3 scheme's own container/on-container pairs.
 * The story canvas is always the light half of the pair and every tile, chip or cookie is the
 * matching dark half, so content colors are real M3 colors in both light and dark themes.
 */
@Composable
internal fun rememberStoryPalettes(): List<StoryPalette> {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) {
        val roles = listOf(
            scheme.primaryContainer.storyRoleWith(scheme.onPrimaryContainer),
            scheme.secondaryContainer.storyRoleWith(scheme.onSecondaryContainer),
            scheme.tertiaryContainer.storyRoleWith(scheme.onTertiaryContainer)
        )

        List(11) { index ->
            val backgroundRole = roles[index % roles.size]
            val accentRole = roles[(index + 1) % roles.size]
            StoryPalette(
                background = backgroundRole.light,
                foreground = backgroundRole.dark,
                accent = accentRole.dark,
                onAccent = accentRole.light,
                secondaryText = lerp(backgroundRole.dark, backgroundRole.light, 0.3f),
                container = backgroundRole.dark,
                onContainer = backgroundRole.light,
                onContainerMuted = lerp(backgroundRole.light, backgroundRole.dark, 0.3f)
            )
        }
    }
}

private val StoryBlobShapes = listOf(
    listOf("SUNNY", "FLOWER", "GEM"),
    listOf("COOKIE_12", "HEART", "GEM"),
    listOf("SOFT_BURST", "CLOVER_4_LEAF", "HEART"),
    listOf("FLOWER", "SUNNY", "CLOVER_8_LEAF"),
    listOf("HEART", "COOKIE_6", "GEM"),
    listOf("COOKIE_9", "SOFT_BURST", "CLOVER_4_LEAF"),
    listOf("CLOVER_8_LEAF", "GEM", "SUNNY")
)

/**
 * Edge-to-edge backdrop shared by every slide: the shapes bleed behind the system bars and the
 * content, while [scroll] drifts them as the story advances.
 */
@Composable
internal fun StoryBackdrop(
    step: Int,
    scroll: Float,
    color: Color,
    background: Color
) {
    val transition = rememberInfiniteTransition(label = "story_backdrop")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 54_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "story_spin"
    )

    val shapes = StoryBlobShapes[((step % StoryBlobShapes.size) + StoryBlobShapes.size) % StoryBlobShapes.size]
    val largeShape = rememberExpressiveShape(shapes[0])
    val mediumShape = rememberExpressiveShape(shapes[1])
    val smallShape = rememberExpressiveShape(shapes[2])

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        val large = maxWidth * 0.92f
        val medium = maxWidth * 0.46f
        val small = maxWidth * 0.24f
        val strongTint = lerp(color, background, 0.9f)
        val softTint = lerp(color, background, 0.92f)

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = maxWidth * -0.26f, y = maxHeight * -0.10f)
                .size(large)
                .graphicsLayer { rotationZ = spin }
                .background(color = strongTint, shape = largeShape)
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = medium * 0.34f, y = maxHeight * 0.06f)
                .size(medium)
                .graphicsLayer { rotationZ = -spin * 0.6f + scroll * 24f }
                .background(color = softTint, shape = mediumShape)
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = maxWidth * 0.04f, y = small * 0.55f)
                .size(small)
                .graphicsLayer { rotationZ = spin * 0.35f }
                .background(color = strongTint, shape = smallShape)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(background, strongTint)
                    )
                )
        )
    }
}

/**
 * Slide canvas: content sits inside the system bars and below the persistent chrome, scrolls only
 * when it genuinely cannot fit, and is otherwise positioned by [alignment].
 */
@Composable
internal fun StoryPage(
    alignment: Alignment = Alignment.Center,
    extraTopPadding: Dp = 0.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .align(alignment)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = StoryGutter)
                .padding(top = StoryChromeHeight + extraTopPadding, bottom = 24.dp),
            horizontalAlignment = horizontalAlignment,
            content = content
        )
    }
}

@Composable
internal fun rememberReducedMotion(): Boolean =
    remember { runCatching { !ValueAnimator.areAnimatorsEnabled() }.getOrDefault(false) }

/**
 * Staggered entrance. [popFrom] < 1 scales the element up with the shared bouncy spring
 * (0.68 / 360); otherwise it fades in and lifts from [rise]. Every entrance freezes while the
 * story is paused and resumes from its current value.
 */
@Composable
internal fun StoryReveal(
    paused: Boolean,
    delayMs: Int = 0,
    rise: Dp = 18.dp,
    popFrom: Float = 1f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduced = rememberReducedMotion()
    val anim = remember { Animatable(if (reduced) 1f else 0f) }

    LaunchedEffect(paused, reduced) {
        when {
            reduced -> anim.snapTo(1f)
            paused -> anim.stop()
            anim.value < 1f -> {
                if (anim.value == 0f && delayMs > 0) delay(delayMs.toLong())
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = if (popFrom < 1f) {
                        spring(dampingRatio = 0.68f, stiffness = 360f)
                    } else {
                        tween(durationMillis = 320, easing = FastOutSlowInEasing)
                    }
                )
            }
        }
    }

    val value = anim.value
    Box(
        modifier = modifier.graphicsLayer {
            alpha = value.coerceIn(0f, 1f)
            if (popFrom < 1f) {
                val scale = popFrom + (1f - popFrom) * value
                scaleX = scale
                scaleY = scale
            } else {
                translationY = (1f - value.coerceIn(0f, 1f)) * rise.toPx()
            }
        }
    ) {
        content()
    }
}

/**
 * Pausable 0..1 progress used by data-driven reveals (bars, rays, counters) that cannot be
 * expressed as a graphics-layer transform alone.
 */
@Composable
internal fun rememberStoryProgress(
    paused: Boolean,
    delayMs: Int = 0,
    durationMs: Int = 500,
    bouncy: Boolean = false
): Float {
    val reduced = rememberReducedMotion()
    val anim = remember { Animatable(if (reduced) 1f else 0f) }

    LaunchedEffect(paused, reduced) {
        val spec: AnimationSpec<Float> = if (bouncy) {
            spring(dampingRatio = 0.72f, stiffness = 260f)
        } else {
            tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
        }
        when {
            reduced -> anim.snapTo(1f)
            paused -> anim.stop()
            anim.value < 1f -> {
                if (anim.value == 0f && delayMs > 0) delay(delayMs.toLong())
                anim.animateTo(1f, spec)
            }
        }
    }
    return anim.value
}

/** Smooth count-up from zero, frozen while paused. */
@Composable
internal fun rememberStoryCountUp(target: Long, paused: Boolean, delayMs: Int = 0): Long {
    val reduced = rememberReducedMotion()
    val anim = remember { Animatable(0f) }

    LaunchedEffect(paused, reduced, target) {
        when {
            reduced -> anim.snapTo(target.toFloat())
            paused -> anim.stop()
            anim.value < target -> anim.animateTo(
                targetValue = target.toFloat(),
                animationSpec = tween(
                    durationMillis = 1_000,
                    delayMillis = if (anim.value == 0f) delayMs else 0,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }
    return anim.value.toLong()
}

/**
 * Re-skin for the shareable summary card. Every colour a card needs travels together so a
 * swatch can be light or dark and the whole composition stays readable.
 */
internal data class ShareCardPalette(
    val background: Color,
    val ink: Color,
    val muted: Color,
    val hero: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val panel: Color,
    val panelInk: Color,
    val panelMuted: Color
)

/** Summary palette derived from the active M3 scheme, used by the in-app slide. */
@Composable
internal fun rememberSummaryPalette(): ShareCardPalette {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) {
        ShareCardPalette(
            background = scheme.surfaceContainerHigh,
            ink = scheme.onSurface,
            muted = scheme.onSurfaceVariant,
            hero = scheme.primaryContainer,
            onHero = scheme.onPrimaryContainer,
            onHeroMuted = scheme.onPrimaryContainer,
            panel = scheme.surfaceContainerLowest,
            panelInk = scheme.onSurface,
            panelMuted = scheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun RhythmAppMark(
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(R.drawable.rhythm_splash_logo),
        contentDescription = null,
        modifier = modifier.size(size)
    )
}

/** Artwork with a tinted placeholder so sparse libraries never break alignment. */
@Composable
internal fun StoryArtwork(
    uri: String?,
    shape: Shape,
    modifier: Modifier = Modifier,
    fallbackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    icon: MaterialSymbolIcon = MaterialSymbolIcon("music_note"),
    iconTint: Color = Color.White,
    contentDescription: String? = null
) {
    BoxWithConstraints(
        modifier = modifier.clip(shape).background(fallbackColor),
        contentAlignment = Alignment.Center
    ) {
        if (uri != null) {
            AsyncImage(
                model = uri,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(minOf(maxWidth, maxHeight) * 0.34f)
            )
        }
    }
}

/**
 * Story typography. Sizes come from each slide's spec, but the family always comes from the
 * app's active typography (Settings → Font), never the platform default.
 */
internal object StoryStyles {

    @Composable
    @ReadOnlyComposable
    private fun displayFamily(): FontFamily =
        MaterialTheme.typography.displayLarge.fontFamily ?: FontFamily.Default

    @Composable
    @ReadOnlyComposable
    private fun textFamily(): FontFamily =
        MaterialTheme.typography.bodyLarge.fontFamily ?: FontFamily.Default

    @Composable
    @ReadOnlyComposable
    fun headline(size: Int, color: Color, centered: Boolean = false): TextStyle =
        TextStyle(
            fontFamily = displayFamily(),
            fontSize = size.sp,
            lineHeight = (size + 4).sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.8).sp,
            color = color,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start
        )

    @Composable
    @ReadOnlyComposable
    fun title(size: Int, color: Color, centered: Boolean = false): TextStyle =
        TextStyle(
            fontFamily = displayFamily(),
            fontSize = size.sp,
            lineHeight = (size + 4).sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
            color = color,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start
        )

    @Composable
    @ReadOnlyComposable
    fun number(size: Int, color: Color): TextStyle =
        TextStyle(
            fontFamily = displayFamily(),
            fontSize = size.sp,
            lineHeight = (size * 1.05f).sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-1.5).sp,
            color = color,
            fontFeatureSettings = "tnum"
        )

    @Composable
    @ReadOnlyComposable
    fun label(size: Int, color: Color, weight: FontWeight = FontWeight.Medium): TextStyle =
        TextStyle(
            fontFamily = textFamily(),
            fontSize = size.sp,
            fontWeight = weight,
            color = color
        )

    @Composable
    @ReadOnlyComposable
    fun chip(size: Int, color: Color, weight: FontWeight = FontWeight.SemiBold): TextStyle =
        TextStyle(
            fontFamily = textFamily(),
            fontSize = size.sp,
            fontWeight = weight,
            color = color,
            letterSpacing = 0.1.sp
        )
}

internal fun recapMinutes(ms: Long): Long = (ms / 60_000L).coerceAtLeast(0L)

internal fun numberText(value: Long): String = NumberFormat.getIntegerInstance().format(value)

internal fun compactNumberText(value: Long): String =
    if (value >= 10_000L) "${value / 1_000}K" else numberText(value)

/** "18m" / "2h 45m" */
internal fun shortDuration(ms: Long): String {
    val minutes = recapMinutes(ms)
    return if (minutes >= 60L) "${minutes / 60}h ${minutes % 60}m" else "${minutes}m"
}

/** Whole days of continuous music, with one decimal while the figure is small. */
internal fun daysOfMusic(ms: Long): String {
    val days = ms / 86_400_000.0
    return if (days < 10.0) String.format(Locale.getDefault(), "%.1f", days) else numberText(days.toLong())
}

internal fun monthShortName(index: Int): String =
    Month.of((index + 1).coerceIn(1, 12)).getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())

internal fun hourLabel(hour: Int): String =
    String.format(Locale.getDefault(), "%02d:00", hour.coerceIn(0, 23))

internal fun topGenreName(recap: ListeningRecap): String? =
    recap.genreShares.firstOrNull()?.name?.takeIf { it.isNotBlank() }

internal fun peakHourOf(hourly: List<Long>): Int =
    hourly.indices.maxByOrNull { hourly[it] } ?: 0
