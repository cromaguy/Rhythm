/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.shared.data.model.AppSettings
import kotlinx.coroutines.delay

@Composable
fun AutoScrollingTextOnDemand(
    text: String,
    gradientEdgeColor: Color,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    enabled: Boolean = true,
    textAlign: TextAlign = TextAlign.Start,
    respectGlobalSetting: Boolean = true
) {
    val context = LocalContext.current
    val appSettings = remember { AppSettings.getInstance(context) }
    val isMarqueeActive by appSettings.isMarqueeActive.collectAsState()
    val effectivelyEnabled = enabled && (!respectGlobalSetting || isMarqueeActive)

    if (!effectivelyEnabled) {
        Text(
            text = text,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            modifier = modifier
        )
    } else {
        AutoScrollingText(
            text = text,
            style = style,
            textAlign = textAlign,
            gradientEdgeColor = gradientEdgeColor,
            modifier = modifier
        )
    }
}

/**
 * Auto-scrolling text with smooth edge alpha masks when content exceeds bounded width.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AutoScrollingText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    textAlign: TextAlign? = null,
    gradientEdgeColor: Color,
    gradientWidth: Dp = 24.dp,
    initialDelayMillis: Int = 1500,
    velocity: Dp = 25.dp
) {
    // DstIn alpha-masking requires an opaque inside stop (1f) and transparent edge stop (0f);
    // passing Color.Transparent as gradientEdgeColor previously zeroed out the entire text!
    val opaqueMask = Color.Black

    SubcomposeLayout(modifier = modifier.clipToBounds()) { constraints ->
        val textPlaceable = subcompose("measure_$text") {
            Text(text = text, style = style, maxLines = 1, softWrap = false)
        }[0].measure(constraints.copy(minWidth = 0, maxWidth = Int.MAX_VALUE))

        val isOverflowing = MarqueePolicy.shouldAnimateMarquee(
            textWidthPx = textPlaceable.width,
            maxWidthPx = constraints.maxWidth,
            effectivelyEnabled = true
        )

        val content = @Composable {
            // Only stretch to full width when overflowing (for marquee) or when the caller explicitly passed a fixed width.
            val fillModifier = if (constraints.hasFixedWidth || isOverflowing) Modifier.fillMaxWidth() else Modifier
            if (isOverflowing) {
                val fadeAnimationDuration = 500
                var isScrolling by remember(text, initialDelayMillis) { mutableStateOf(false) }
                LaunchedEffect(text, initialDelayMillis) {
                    isScrolling = false
                    delay(initialDelayMillis.toLong())
                    isScrolling = true
                }

                val leftMaskAlpha by animateFloatAsState(
                    targetValue = MarqueePolicy.computeLeftMaskAlpha(isScrolling),
                    animationSpec = tween(durationMillis = fadeAnimationDuration),
                    label = "LeftMaskAlpha"
                )

                Box(
                    modifier = fillModifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val fadeWidthPx = MarqueePolicy.computeSafeFadeEdgeWidthPx(
                                requestedFadePx = gradientWidth.toPx(),
                                containerWidthPx = size.width
                            )
                            if (fadeWidthPx > 0f) {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(opaqueMask.copy(alpha = leftMaskAlpha), opaqueMask),
                                        startX = 0f,
                                        endX = fadeWidthPx
                                    ),
                                    blendMode = BlendMode.DstIn
                                )
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(opaqueMask, Color.Transparent),
                                        startX = size.width - fadeWidthPx,
                                        endX = size.width
                                    ),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                        }
                ) {
                    Text(
                        text = text,
                        style = style,
                        textAlign = textAlign,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(
                                iterations = Int.MAX_VALUE,
                                spacing = MarqueeSpacing(gradientWidth + 6.dp),
                                velocity = velocity,
                                initialDelayMillis = initialDelayMillis
                            )
                    )
                }
            } else {
                Text(
                    text = text,
                    style = style,
                    textAlign = textAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = fillModifier
                )
            }
        }

        val contentPlaceable = subcompose("content_${isOverflowing}_$text", content)[0].measure(constraints)
        layout(contentPlaceable.width, contentPlaceable.height) {
            contentPlaceable.place(0, 0)
        }
    }
}

/**
 * A simple marquee text component that automatically scrolls text when it overflows.
 * This is a convenience wrapper around AutoScrollingTextOnDemand with sensible defaults.
 */
@Composable
fun MarqueeText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    gradientEdgeColor: Color = Color.Transparent,
    enabled: Boolean = true
) {
    AutoScrollingTextOnDemand(
        text = text,
        style = style,
        gradientEdgeColor = gradientEdgeColor,
        modifier = modifier,
        enabled = enabled
    )
}

fun Modifier.rhythmMarquee(
    iterations: Int = Int.MAX_VALUE,
    spacing: MarqueeSpacing = MarqueeSpacing(30.dp),
    velocity: Dp = 30.dp,
    initialDelayMillis: Int = 1200
): Modifier = composed {
    val context = LocalContext.current
    val appSettings = remember { AppSettings.getInstance(context) }
    val isMarqueeActive by appSettings.isMarqueeActive.collectAsState()
    if (isMarqueeActive) {
        this.basicMarquee(
            iterations = iterations,
            spacing = spacing,
            velocity = velocity,
            initialDelayMillis = initialDelayMillis
        )
    } else {
        this
    }
}
