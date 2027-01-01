/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.motion

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.math.abs
import kotlin.math.min

object RhythmMotion {
        val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    const val DURATION_SHORT = 200
    const val DURATION_MEDIUM = 350
    const val DURATION_LONG = 450

    val ScreenCornerRadii = RhythmCornerRadii(
        topStart = 32.dp,
        topEnd = 32.dp,
        bottomStart = 28.dp,
        bottomEnd = 28.dp
    )

    val MorphScreenShape: Shape = RoundedCornerShape(
        topStart = ScreenCornerRadii.topStart,
        topEnd = ScreenCornerRadii.topEnd,
        bottomStart = ScreenCornerRadii.bottomStart,
        bottomEnd = ScreenCornerRadii.bottomEnd
    )

    /**
     * Shared-bounds morph spec. iOS-style quick ease-out that lands softly with no
     * overshoot, so the opened screen never bounces after the morph settles.
     */
    fun spatialSpring(): FiniteAnimationSpec<Rect> =
        tween<Rect>(
            durationMillis = 400,
            easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
        )

        fun effectSpring(): FiniteAnimationSpec<Float> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
}

/**
 * Per-corner radii (in dp) used to animate the shared-bounds morph clip between
 * the source item's own shape and the full-screen [RhythmMotion.ScreenCornerRadii].
 */
data class RhythmCornerRadii(
    val topStart: Dp,
    val topEnd: Dp,
    val bottomStart: Dp,
    val bottomEnd: Dp
) {
    fun lerp(other: RhythmCornerRadii, fraction: Float): RhythmCornerRadii {
        val t = fraction.coerceIn(0f, 1f)
        return RhythmCornerRadii(
            topStart = androidx.compose.ui.unit.lerp(topStart, other.topStart, t),
            topEnd = androidx.compose.ui.unit.lerp(topEnd, other.topEnd, t),
            bottomStart = androidx.compose.ui.unit.lerp(bottomStart, other.bottomStart, t),
            bottomEnd = androidx.compose.ui.unit.lerp(bottomEnd, other.bottomEnd, t)
        )
    }

    companion object {
        val Zero = RhythmCornerRadii(0.dp, 0.dp, 0.dp, 0.dp)
        val Uniform24 = RhythmCornerRadii(24.dp, 24.dp, 24.dp, 24.dp)
    }
}

private const val MAX_SOURCE_RADIUS_DP = 64f
private const val MORPH_RECEDE_DEPTH = 0.05f

/** Extracts per-corner radii from a [Shape]'s rounded outline, or null if unsupported. */
fun Shape.toRhythmCornerRadii(layoutDirection: LayoutDirection, density: Density): RhythmCornerRadii? {
    return runCatching {
        when (val outline = createOutline(Size(1_000_000f, 1_000_000f), layoutDirection, density)) {
            is Outline.Rounded -> {
                val roundRect = outline.roundRect
                fun radiusDp(px: Float): Dp = with(density) {
                    px.toDp().value.coerceIn(0f, MAX_SOURCE_RADIUS_DP).dp
                }
                RhythmCornerRadii(
                    topStart = radiusDp(roundRect.topLeftCornerRadius.x),
                    topEnd = radiusDp(roundRect.topRightCornerRadius.x),
                    bottomStart = radiusDp(roundRect.bottomLeftCornerRadius.x),
                    bottomEnd = radiusDp(roundRect.bottomRightCornerRadius.x)
                )
            }
            is Outline.Rectangle -> RhythmCornerRadii.Zero
            else -> null
        }
    }.getOrNull()
}

@Composable
fun rememberRhythmCornerRadii(shape: Shape?): RhythmCornerRadii? {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    return remember(shape, density.density, layoutDirection) {
        shape?.toRhythmCornerRadii(layoutDirection, density)
    }
}

/** Remembers source item corner radii per morph key so destination screens can read them. */
class RhythmMorphRadiiStore {
    private val radiiByKey = HashMap<String, RhythmCornerRadii>()

    fun put(key: String, radii: RhythmCornerRadii) {
        radiiByKey[key] = radii
    }

    fun get(key: String): RhythmCornerRadii? = radiiByKey[key]
}

val LocalRhythmMorphRadiiStore = compositionLocalOf<RhythmMorphRadiiStore?> { null }

/**
 * Overlay clip for shared-bounds morphs whose corner radii follow the bounds animation
 * instead of applying the full-screen radii at the source item's small bounds.
 *
 * At any frame the radii are interpolated between the source item's corner radii
 * (bounds matching the item) and [RhythmMotion.ScreenCornerRadii] (bounds matching the
 * screen), so the source item is never over-rounded at the start of the animation while
 * the destination still ends up with the rounded screen corners.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
class RhythmMorphOverlayClip(
    private val sourceRadii: RhythmCornerRadii,
    private val destinationRadii: RhythmCornerRadii = RhythmMotion.ScreenCornerRadii,
    private val sourceSide: Boolean
) : SharedTransitionScope.OverlayClip {

    private var ownSize = Size.Zero
    private var hasOwnSize = false
    private var startSize = Size.Zero
    private var wasAtOwnRest = false
    private val path = Path()

    fun clearMorphRecede() {
        RhythmRecede.state.clearMorph(this)
    }

    /** Reports this entry's rest layout size (never changes during a transition). */
    fun updateRestSize(size: Size) {
        if (size.width > 0f && size.height > 0f) {
            ownSize = size
            hasOwnSize = true
        }
    }

    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density
    ): Path? {
        if (bounds.width <= 0f || bounds.height <= 0f) return null
        val current = bounds.size

        if (hasOwnSize) {
            val atOwnRest = abs(current.width - ownSize.width) <= 0.5f &&
                abs(current.height - ownSize.height) <= 0.5f
            if (startSize == Size.Zero) {
                startSize = current
            } else if (wasAtOwnRest && !atOwnRest) {
                // A new transition started on this same clip instance.
                startSize = current
            }
            wasAtOwnRest = atOwnRest
        }

        val itemSize: Size
        val screenSize: Size
        if (hasOwnSize && startSize != Size.Zero) {
            if (sourceSide) {
                itemSize = ownSize
                screenSize = startSize
            } else {
                itemSize = startSize
                screenSize = ownSize
            }
        } else {
            itemSize = current
            screenSize = current
        }

        val progress = boundsProgress(current, itemSize, screenSize)

        // Opening morphs (destination side) make the screen underneath recede like
        // sheets/player do, peaking mid-transition and settling back at the end.
        if (!sourceSide) {
            val t = progress.coerceIn(0f, 1f)
            val depth = MORPH_RECEDE_DEPTH * (4f * t * (1f - t))
            RhythmRecede.state.setMorphDepth(this, depth)
        }

        val radii = sourceRadii.lerp(destinationRadii, progress)

        val maxRadius = min(bounds.width, bounds.height) / 2f
        fun radiusPx(radius: Dp): Float = with(density) { radius.toPx() }.coerceIn(0f, maxRadius)
        val topLeft = radiusPx(radii.topStart)
        val topRight = radiusPx(radii.topEnd)
        val bottomRight = radiusPx(radii.bottomEnd)
        val bottomLeft = radiusPx(radii.bottomStart)

        path.reset()
        path.addRoundRect(
            RoundRect(
                left = bounds.left,
                top = bounds.top,
                right = bounds.right,
                bottom = bounds.bottom,
                topLeftCornerRadius = CornerRadius(topLeft, topLeft),
                topRightCornerRadius = CornerRadius(topRight, topRight),
                bottomRightCornerRadius = CornerRadius(bottomRight, bottomRight),
                bottomLeftCornerRadius = CornerRadius(bottomLeft, bottomLeft)
            )
        )
        return path
    }

    private fun boundsProgress(current: Size, itemSize: Size, screenSize: Size): Float {
        val widthDelta = screenSize.width - itemSize.width
        val heightDelta = screenSize.height - itemSize.height
        val useWidth = abs(widthDelta) >= abs(heightDelta)
        val delta = if (useWidth) widthDelta else heightDelta
        if (abs(delta) < 1f) return 1f
        val value = if (useWidth) current.width - itemSize.width else current.height - itemSize.height
        return (value / delta).coerceIn(0f, 1f)
    }
}

val LocalRhythmSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalRhythmAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

val LocalRhythmMorphStarter = compositionLocalOf<((String) -> Unit)?> { null }

const val RHYTHM_MORPH_KEY_PREFIX = "rhythm_morph_row_"

fun rhythmMorphKey(sourceKey: String): String = "$RHYTHM_MORPH_KEY_PREFIX$sourceKey"

/**
 * Shared-bounds morph target. Pass [sourceShape] for the source item (e.g. card or row);
 * leave it null for destination screens, which read the registered source radii for [key].
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.rhythmMorphTarget(key: String, sourceShape: Shape? = null): Modifier {
    val sharedScope = LocalRhythmSharedTransitionScope.current ?: return this
    val visibilityScope = LocalRhythmAnimatedVisibilityScope.current ?: return this
    val radiiStore = LocalRhythmMorphRadiiStore.current
    val isSource = sourceShape != null
    val ownRadii = rememberRhythmCornerRadii(sourceShape)
    val resolvedSourceRadii = if (isSource) (ownRadii ?: RhythmCornerRadii.Uniform24) else null

    if (resolvedSourceRadii != null) {
        SideEffect { radiiStore?.put(key, resolvedSourceRadii) }
    }

    val clip = remember(key, isSource, resolvedSourceRadii, radiiStore, sharedScope) {
        RhythmMorphOverlayClip(
            sourceRadii = if (isSource) {
                resolvedSourceRadii ?: RhythmCornerRadii.Uniform24
            } else {
                radiiStore?.get(key) ?: RhythmMotion.ScreenCornerRadii
            },
            destinationRadii = RhythmMotion.ScreenCornerRadii,
            sourceSide = isSource
        )
    }

    DisposableEffect(clip, isSource) {
        onDispose {
            if (!isSource) clip.clearMorphRecede()
        }
    }

    return this
        .onSizeChanged { clip.updateRestSize(it.toSize()) }
        .then(
            with(sharedScope) {
                this@rhythmMorphTarget.sharedBounds(
                    sharedContentState = rememberSharedContentState(key = rhythmMorphKey(key)),
                    animatedVisibilityScope = visibilityScope,
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(140)),
                    boundsTransform = { _, _ -> RhythmMotion.spatialSpring() },
                    clipInOverlayDuringTransition = clip
                )
            }
        )
}

@Composable
fun ProvideRhythmMorphScope(
    visibilityScope: AnimatedVisibilityScope,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalRhythmAnimatedVisibilityScope provides visibilityScope,
        content = content
    )
}

@Composable
fun rememberRhythmMorphAllowed(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        scale > 0.01f
    }
}
