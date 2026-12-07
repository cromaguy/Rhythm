/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package chromahub.rhythm.app.shared.presentation.components.common

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import kotlin.math.PI
import kotlin.math.sin

private fun backdropPolygonsForStep(step: Int): List<RoundedPolygon> {
    val sets = listOf(
        listOf(MaterialShapes.Sunny, MaterialShapes.Flower, MaterialShapes.Gem),
        listOf(MaterialShapes.Cookie12Sided, MaterialShapes.Heart, MaterialShapes.Clover4Leaf),
        listOf(MaterialShapes.SoftBurst, MaterialShapes.Clover8Leaf, MaterialShapes.PuffyDiamond),
        listOf(MaterialShapes.Flower, MaterialShapes.Sunny, MaterialShapes.Heart),
        listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Cookie6Sided, MaterialShapes.Gem),
        listOf(MaterialShapes.Clover8Leaf, MaterialShapes.SoftBurst, MaterialShapes.Clover4Leaf),
        listOf(MaterialShapes.SoftBoom, MaterialShapes.Gem, MaterialShapes.Sunny),
        listOf(MaterialShapes.Cookie12Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Heart),
        listOf(MaterialShapes.Sunny, MaterialShapes.Cookie9Sided, MaterialShapes.SoftBurst),
        listOf(MaterialShapes.Flower, MaterialShapes.Heart, MaterialShapes.PuffyDiamond),
        listOf(MaterialShapes.Cookie9Sided, MaterialShapes.SoftBurst, MaterialShapes.Clover4Leaf)
    )
    return sets[((step % sets.size) + sets.size) % sets.size]
}

private data class BackdropBlobSpec(
    val size: Dp,
    val alignment: Alignment,
    val offsetX: Dp,
    val offsetY: Dp,
    val spinFactor: Float,
    val tint: Color
)

/**
 * Shared edge-to-edge backdrop of three expressive polygons that morph smoothly on every [step]
 * change with no scaling/growing, spinning gently normally and accelerating during morphs.
 */
@Composable
fun ExpressiveMorphingBackdrop(
    step: Int,
    primaryTint: Color,
    modifier: Modifier = Modifier,
    secondaryTint: Color = primaryTint,
    bottomGradientColor: Color? = null,
    reducedMotion: Boolean = remember {
        runCatching { !ValueAnimator.areAnimatorsEnabled() }.getOrDefault(false)
    }
) {
    var fromStep by remember { mutableIntStateOf(step) }
    var toStep by remember { mutableIntStateOf(step) }
    val morphProgress = remember { Animatable(1f) }
    var spinAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(step, reducedMotion) {
        if (step != toStep) {
            fromStep = toStep
            toStep = step
            if (reducedMotion) {
                morphProgress.snapTo(1f)
            } else {
                morphProgress.snapTo(0f)
                morphProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            val p = morphProgress.value.coerceIn(0f, 1f)
            val morphPulse = if (p < 1f) sin(PI.toFloat() * p) else 0f
            val degPerSec = 7f + 135f * morphPulse
            spinAngle = (spinAngle + degPerSec * dt) % 7200f
        }
    }

    val startShapes = remember(fromStep) { backdropPolygonsForStep(fromStep) }
    val endShapes = remember(toStep) { backdropPolygonsForStep(toStep) }
    val morphs = remember(startShapes, endShapes) {
        List(3) { index -> Morph(startShapes[index], endShapes[index]) }
    }
    val paths = remember { List(3) { Path() } }
    val matrix = remember { Matrix() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        val unit = minOf(maxWidth, maxHeight)
        val large = unit * 0.90f
        val medium = unit * 0.46f
        val small = unit * 0.24f

        val blobs = listOf(
            BackdropBlobSpec(large, Alignment.TopStart, -large * 0.28f, -large * 0.14f, 1f, primaryTint),
            BackdropBlobSpec(medium, Alignment.CenterEnd, medium * 0.34f, maxHeight * 0.06f, -0.65f, secondaryTint),
            BackdropBlobSpec(small, Alignment.BottomStart, unit * 0.06f, small * 0.45f, 0.45f, primaryTint)
        )

        blobs.forEachIndexed { index, blob ->
            Canvas(
                modifier = Modifier
                    .align(blob.alignment)
                    .offset(x = blob.offsetX, y = blob.offsetY)
                    .requiredSize(blob.size)
            ) {
                rotate(degrees = spinAngle * blob.spinFactor) {
                    val path = paths[index]
                    morphs[index].toPath(progress = morphProgress.value, path = path)
                    val side = minOf(size.width, size.height)
                    matrix.reset()
                    matrix.scale(side, side)
                    path.transform(matrix)
                    val bounds = path.getBounds()
                    path.translate(center - bounds.center)
                    drawPath(path = path, color = blob.tint, style = Fill)
                }
            }
        }

        if (bottomGradientColor != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, bottomGradientColor)
                        )
                    )
            )
        }
    }
}
