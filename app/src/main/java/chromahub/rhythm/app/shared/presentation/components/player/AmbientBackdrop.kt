/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.player

import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import chromahub.rhythm.app.shared.data.model.AppSettings

/**
 * Shared blur backdrop for the full-screen players' ambient background style.
 *
 * Renders the track artwork heavily blurred under a base-colour wash and an accent gradient, so
 * the Expressive and Rhythm (Material) players show exactly the same ambient treatment in both
 * light and dark modes.
 *
 * @param artworkUri track artwork to blur, or `null` for a plain washed base.
 * @param accentColor optional artwork/theme accent used for the colour wash.
 * @param intensity how strongly the artwork and accent are painted, `0f..1f`.
 * @param baseColor the surface the backdrop fades to (keeps light mode light and dark mode dark).
 * @param blurAlpha animated entry/exit multiplier for the blur layers.
 * @param animateMotion slowly drifts the blurred artwork while [blurAlpha] is visible.
 */
@Composable
fun AmbientBackdrop(
    artworkUri: Uri?,
    accentColor: Color?,
    intensity: Float,
    baseColor: Color,
    modifier: Modifier = Modifier,
    blurAlpha: Float = 1f,
    animateMotion: Boolean = false
) {
    val context = LocalContext.current
    val isHeavyVisualsAllowed by if (LocalInspectionMode.current) {
        remember { mutableStateOf(true) }
    } else {
        remember(context) { AppSettings.getInstance(context).isHeavyVisualsAllowed }.collectAsState()
    }
    val clampedIntensity = intensity.coerceIn(0f, 1f)
    val clampedBlurAlpha = blurAlpha.coerceIn(0f, 1f)

    val phaseState: State<Float>? = if (animateMotion && isHeavyVisualsAllowed && clampedBlurAlpha > 0.002f) {
        val infiniteTransition = rememberInfiniteTransition(label = "materialAmbientDrift")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * kotlin.math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "materialAmbientPhase"
        )
    } else {
        null
    }

    val isLightSurface = baseColor.luminance() >= 0.5f

    Box(modifier = modifier.background(baseColor)) {
        if (artworkUri != null && clampedBlurAlpha > 0.002f) {
            val samplePx = BackdropBlurPolicy.resolveSampleSizePx(64)
            val request = remember(artworkUri, context, samplePx) {
                ImageRequest.Builder(context)
                    .data(artworkUri)
                    .size(samplePx, samplePx)
                    .crossfade(400)
                    .build()
            }
            val blurStrength = if (isLightSurface) 0.45f else 1f
            val blurRadiusDp = BackdropBlurPolicy.clampBlurRadiusDp(80f).dp

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = clampedIntensity * clampedBlurAlpha * blurStrength }
                    .cachedBackdropBlur(blurRadiusDp)
            ) {
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val phase = phaseState?.value ?: 0f
                            val driftX = kotlin.math.cos(phase.toDouble()).toFloat()
                            val driftY = kotlin.math.sin(phase.toDouble()).toFloat()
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
                            val phase = phaseState?.value ?: 0f
                            val driftX = kotlin.math.cos(phase.toDouble()).toFloat()
                            val driftY = kotlin.math.sin(phase.toDouble()).toFloat()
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
