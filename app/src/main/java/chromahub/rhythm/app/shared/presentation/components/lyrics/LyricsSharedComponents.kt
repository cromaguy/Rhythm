/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.R

/**
 * Expressive instrumental-break indicator rendered during long breaks in both word-by-word
 * and line-synced lyrics views.
 */
@Composable
internal fun InstrumentalBreakIndicator(
    startTimeMs: Long,
    durationMs: Long,
    currentPlaybackTime: Long,
    textColor: Color?,
    activeColor: Color?,
    noAnimation: Boolean,
    modifier: Modifier = Modifier,
    onSeek: ((Long) -> Unit)? = null
) {
    val isCurrentGap = currentPlaybackTime >= startTimeMs &&
        currentPlaybackTime < startTimeMs + durationMs

    val breakProgress = if (isCurrentGap && durationMs > 0L) {
        ((currentPlaybackTime - startTimeMs).toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = breakProgress,
        animationSpec = if (noAnimation) snap() else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "gapProgress"
    )
    val contentScale by animateFloatAsState(
        targetValue = if (isCurrentGap) 1.04f else 0.96f,
        animationSpec = if (noAnimation) snap() else spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "gapScale"
    )

    val baseInk = activeColor ?: textColor ?: MaterialTheme.colorScheme.primary
    val subtleInk = textColor ?: MaterialTheme.colorScheme.onSurface
    val gapPadding = (durationMs / 1000f).coerceIn(8f, 18f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onSeek != null) Modifier.clickable { onSeek(startTimeMs) } else Modifier
            )
            .padding(vertical = gapPadding.dp)
            .graphicsLayer {
                scaleX = contentScale
                scaleY = contentScale
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LinearWavyProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .width(120.dp)
                .height(12.dp),
            color = baseInk.copy(alpha = if (isCurrentGap) 1f else 0.4f),
            trackColor = subtleInk.copy(alpha = if (isCurrentGap) 0.18f else 0.1f),
            gapSize = 3.dp,
            stopSize = 4.dp,
            amplitude = { if (isCurrentGap) 0.65f else 0f },
            wavelength = 20.dp
        )
        Text(
            text = stringResource(R.string.lyrics_instrumental),
            style = MaterialTheme.typography.labelMedium,
            color = subtleInk.copy(alpha = if (isCurrentGap) 0.72f else 0.38f)
        )
    }
}

@Composable
internal fun LyricsInstrumentalPlaceholder(
    modifier: Modifier = Modifier,
    titleText: String = "Instrumental",
    subtitleText: String = "Enjoy the music",
    textColor: Color? = null,
    activeColor: Color? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "instrumentalPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                        alpha = pulseAlpha
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "♪ ♫ ♪",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp
                    ),
                    color = activeColor ?: MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = titleText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = textColor ?: MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodyMedium,
                color = (textColor ?: MaterialTheme.colorScheme.onSurface).copy(alpha = 0.5f),
                textAlign = TextAlign.Center
            )
        }
    }
}
