/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package chromahub.rhythm.app.shared.presentation.components.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapeProvider
import chromahub.rhythm.app.shared.presentation.motion.rememberRhythmMorphAllowed
import chromahub.rhythm.app.util.M3ImageUtils
import kotlin.math.roundToInt

class PlayerMorphState {
    var miniArtworkBounds by mutableStateOf<Rect?>(null)
    var fullArtworkBounds by mutableStateOf<Rect?>(null)
    var containerOrigin by mutableStateOf(Offset.Zero)
}

val LocalPlayerMorphState = compositionLocalOf<PlayerMorphState?> { null }

@Composable
fun Modifier.playerMorphMiniArtwork(): Modifier {
    val state = LocalPlayerMorphState.current ?: return this
    return this.onGloballyPositioned { coordinates ->
        state.miniArtworkBounds = coordinates.boundsInWindow()
    }
}

@Composable
fun Modifier.playerMorphFullArtwork(): Modifier {
    val state = LocalPlayerMorphState.current ?: return this
    return this.onGloballyPositioned { coordinates ->
        state.fullArtworkBounds = coordinates.boundsInWindow()
    }
}

internal fun playerMorphProgress(fraction: Float): Float {
    val t = ((fraction - 0.06f) / 0.56f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal fun playerMorphAlpha(fraction: Float): Float {
    val fadeIn = (fraction / 0.06f).coerceIn(0f, 1f)
    val fadeOut = 1f - ((fraction - 0.40f) / 0.22f).coerceIn(0f, 1f)
    val a = fadeIn * fadeOut
    return a * a * (3f - 2f * a)
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

private class MorphingPolygonShape(
    private val morph: Morph,
    private val progress: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        morph.toPath(progress = progress.coerceIn(0f, 1f), path = path)

        val bounds = path.getBounds()
        val matrix = Matrix()
        val scaleX = size.width / (bounds.width.takeIf { it > 0f } ?: 1f)
        val scaleY = size.height / (bounds.height.takeIf { it > 0f } ?: 1f)
        val scaledWidth = bounds.width * scaleX
        val scaledHeight = bounds.height * scaleY
        val translateX = (size.width - scaledWidth) / 2f - bounds.left * scaleX
        val translateY = (size.height - scaledHeight) / 2f - bounds.top * scaleY

        matrix.scale(scaleX, scaleY)
        matrix.translate(translateX / scaleX, translateY / scaleY)
        path.transform(matrix)
        return Outline.Generic(path)
    }
}

@Composable
fun PlayerArtworkMorphOverlay(
    state: PlayerMorphState,
    song: Song?,
    expansionFraction: () -> Float,
    modifier: Modifier = Modifier
) {
    val morphAllowed = rememberRhythmMorphAllowed()
    if (!morphAllowed) return
    val miniBounds = state.miniArtworkBounds
    val fullBounds = state.fullArtworkBounds
    if (song == null || miniBounds == null || fullBounds == null) return

    val context = LocalContext.current
    val appSettings = remember { AppSettings.getInstance(context) }
    val expressiveShapesEnabled by appSettings.expressiveShapesEnabled.collectAsState()
    val playerArtShapeId by appSettings.expressiveShapePlayerArt.collectAsState()
    val miniPlayerShapeId by appSettings.expressiveShapeMiniPlayer.collectAsState()

    val expressiveMorph = remember(
        expressiveShapesEnabled,
        playerArtShapeId,
        miniPlayerShapeId
    ) {
        if (!expressiveShapesEnabled) {
            null
        } else {
            val startPolygon = ExpressiveShapeProvider.getPolygonById(miniPlayerShapeId)
            val endPolygon = ExpressiveShapeProvider.getPolygonById(playerArtShapeId)
            if (startPolygon != null && endPolygon != null) {
                Morph(startPolygon, endPolygon)
            } else {
                null
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .layout { measurable, constraints ->
                    val fraction = expansionFraction().coerceIn(0f, 1f)
                    val t = playerMorphProgress(fraction)
                    val origin = state.containerOrigin
                    val mini = state.miniArtworkBounds ?: return@layout layout(0, 0) {}
                    val full = state.fullArtworkBounds ?: return@layout layout(0, 0) {}
                    val left = lerp(mini.left - origin.x, full.left - origin.x, t)
                    val top = lerp(mini.top - origin.y, full.top - origin.y, t)
                    val width = lerp(mini.width, full.width, t)
                    val height = lerp(mini.height, full.height, t)
                    val w = width.roundToInt().coerceAtLeast(1)
                    val h = height.roundToInt().coerceAtLeast(1)
                    val placeable = measurable.measure(Constraints.fixed(w, h))
                    layout(w, h) {
                        placeable.placeRelative(left.roundToInt(), top.roundToInt())
                    }
                }
                .graphicsLayer {
                    val fraction = expansionFraction().coerceIn(0f, 1f)
                    alpha = playerMorphAlpha(fraction)
                    val t = playerMorphProgress(fraction)
                    val radiusPx = lerp(16f, 28f, t) * density
                    shape = expressiveMorph?.let { MorphingPolygonShape(it, t) }
                        ?: RoundedCornerShape(radiusPx)
                    clip = true
                }
        ) {
            M3ImageUtils.TrackImage(
                imageUrl = song.artworkUri,
                trackName = song.title,
                modifier = Modifier.fillMaxSize(),
                shape = RectangleShape,
                applyExpressiveShape = false
            )
        }
    }
}
