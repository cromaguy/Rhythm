/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer

class RhythmRecedeState {
    var playerProgress by mutableFloatStateOf(0f)

    private val sheetDepths = mutableStateMapOf<Any, Float>()
    private val morphDepths = mutableStateMapOf<Any, Float>()
    private val sheetAnchors = mutableStateMapOf<Any, Unit>()

    fun setSheetDepth(key: Any, depth: Float) {
        if (depth <= 0.0001f) {
            if (sheetDepths.containsKey(key)) sheetDepths.remove(key)
        } else if (sheetDepths[key] != depth) {
            sheetDepths[key] = depth
        }
    }

    fun clearSheet(key: Any) {
        sheetDepths.remove(key)
    }

    fun setSheetAnchored(key: Any, anchored: Boolean) {
        if (anchored) {
            if (!sheetAnchors.containsKey(key)) sheetAnchors[key] = Unit
        } else {
            sheetAnchors.remove(key)
        }
    }

    fun setMorphDepth(key: Any, depth: Float) {
        if (depth <= 0.0001f) {
            if (morphDepths.containsKey(key)) morphDepths.remove(key)
        } else if (morphDepths[key] != depth) {
            morphDepths[key] = depth
        }
    }

    fun clearMorph(key: Any) {
        morphDepths.remove(key)
    }

    fun currentSheetDepth(): Float = sheetDepths.values.maxOrNull() ?: 0f

    fun currentMorphDepth(): Float = morphDepths.values.maxOrNull() ?: 0f

    private fun currentRootSheetDepth(): Float =
        if (sheetAnchors.isNotEmpty()) 0f else currentSheetDepth()

    fun currentDepth(): Float {
        val player = playerProgress.coerceIn(0f, 1f)
        val sheet = currentRootSheetDepth()
        val morph = currentMorphDepth()
        return (0.06f * player + sheet + morph).coerceIn(0f, 0.12f)
    }
}

object RhythmRecede {
    val state = RhythmRecedeState()
}

val LocalRhythmRecede = compositionLocalOf { RhythmRecede.state }

@Composable
fun rememberRhythmSheetRecedeAnchor() {
    val state = LocalRhythmRecede.current
    DisposableEffect(state) {
        val key = Any()
        state.setSheetAnchored(key, true)
        onDispose { state.setSheetAnchored(key, false) }
    }
}

@Composable
fun Modifier.rhythmRecede(fill: Color): Modifier {
    val state = LocalRhythmRecede.current
    val motionAllowed = rememberRhythmMorphAllowed()
    return this
        .drawBehind {
            if (motionAllowed && state.currentDepth() > 0.0005f) {
                drawRect(fill)
            }
        }
        .graphicsLayer {
            val depth = if (motionAllowed) state.currentDepth() else 0f
            val scale = 1f - depth
            scaleX = scale
            scaleY = scale
        }
}

/**
 * Recedes foreground content based only on open bottom sheets. Used on player
 * screens where the background/artwork layer and top handle must stay anchored.
 * Scales only; does not paint a fill so full-bleed backgrounds remain visible.
 */
@Composable
fun Modifier.rhythmSheetRecede(enabled: () -> Boolean): Modifier {
    val state = LocalRhythmRecede.current
    val motionAllowed = rememberRhythmMorphAllowed()
    return this.graphicsLayer {
        val depth = if (motionAllowed && enabled()) state.currentSheetDepth() else 0f
        val scale = 1f - depth
        scaleX = scale
        scaleY = scale
    }
}
