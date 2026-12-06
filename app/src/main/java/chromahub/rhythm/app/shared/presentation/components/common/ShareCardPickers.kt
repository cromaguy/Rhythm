/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.lyrics.LyricsShareCardRenderer
import chromahub.rhythm.app.shared.presentation.components.lyrics.ShareColorSwatch
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils
import kotlinx.coroutines.launch

@Composable
fun ShareShapePickerRow(
    selectedShapeId: String,
    onShapeSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRandomize: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .padding(start = 24.dp, end = if (onRandomize != null) 4.dp else 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LyricsShareCardRenderer.innerShapeIds.forEach { shapeId ->
                val shape = rememberExpressiveShape(shapeId)
                val isPicked = shapeId == selectedShapeId
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = if (isPicked) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            shape = shape
                        )
                        .border(
                            width = if (isPicked) 2.dp else 1.dp,
                            color = if (isPicked) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            shape = shape
                        )
                        .clickable {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            onShapeSelected(shapeId)
                        }
                )
            }
        }

        if (onRandomize != null) {
            FilledTonalIconButton(
                onClick = {
                    HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                    onRandomize()
                },
                modifier = Modifier
                    .padding(end = 24.dp)
                    .size(40.dp),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = RhythmIcons.Shuffle,
                    contentDescription = stringResource(R.string.share_lyrics_randomize),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun ShareColorSchemeRow(
    swatches: List<ShareColorSwatch>,
    selectedIndex: Int,
    onSwatchSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val rowState = rememberLazyListState()

    LazyRow(
        state = rowState,
        modifier = modifier
            .fillMaxWidth()
            .horizontalEdgeBlend(lazyListState = rowState, fadeWidth = 14.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(
            items = swatches,
            key = { index, swatch -> "${index}_${swatch.backgroundArgb}_${swatch.accentArgb}" }
        ) { index, swatch ->
            ShareColorSchemeSwatch(
                swatch = swatch,
                isSelected = index == selectedIndex,
                onClick = {
                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                    onSwatchSelected(index)
                }
            )
        }
    }
}

@Composable
fun ShareColorSchemeSwatch(
    swatch: ShareColorSwatch,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val clickScale = remember { Animatable(1f) }
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "shareSwatchScale"
    )
    val ringAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "shareSwatchRingAlpha"
    )
    val cornerSize by animateDpAsState(
        targetValue = if (isSelected) 18.dp else 26.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "shareSwatchOuterCorner"
    )
    val ringCornerSize by animateDpAsState(
        targetValue = if (isSelected) 15.dp else 26.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "shareSwatchRingCorner"
    )
    val circleCorner by animateDpAsState(
        targetValue = if (isSelected) 10.dp else 18.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "shareSwatchInnerCorner"
    )

    val topColor = Color(swatch.previewTopArgb)
    val bottomLeftColor = Color(swatch.previewBottomLeftArgb)
    val bottomRightColor = Color(swatch.previewBottomRightArgb)
    val ringColor = Color(swatch.accentArgb)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(52.dp)
            .graphicsLayer {
                scaleX = clickScale.value
                scaleY = clickScale.value
            }
            .clip(RoundedCornerShape(cornerSize))
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = {
                    scope.launch {
                        clickScale.animateTo(0.92f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                        clickScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    }
                    onClick()
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (ringAlpha > 0.01f) {
                val stroke = 2.2.dp.toPx()
                val ringPad = 3.5.dp.toPx()
                val ringSize = size.width - 2 * ringPad
                val ringCorner = ringCornerSize.toPx()
                drawRoundRect(
                    color = ringColor.copy(alpha = ringAlpha),
                    style = Stroke(width = stroke),
                    cornerRadius = CornerRadius(ringCorner, ringCorner),
                    topLeft = Offset(ringPad, ringPad),
                    size = Size(ringSize, ringSize)
                )
            }
        }

        Canvas(
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            val cr = circleCorner.toPx()
            val w = size.width
            val h = size.height
            val halfW = w / 2f
            val halfH = h / 2f

            val topPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        0f,
                        0f,
                        w,
                        halfH,
                        CornerRadius(cr),
                        CornerRadius(cr),
                        CornerRadius.Zero,
                        CornerRadius.Zero
                    )
                )
            }
            drawPath(topPath, color = topColor)

            val blPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        0f,
                        halfH,
                        halfW,
                        h,
                        CornerRadius.Zero,
                        CornerRadius.Zero,
                        CornerRadius.Zero,
                        CornerRadius(cr)
                    )
                )
            }
            drawPath(blPath, color = bottomLeftColor)

            val brPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        halfW,
                        halfH,
                        w,
                        h,
                        CornerRadius.Zero,
                        CornerRadius.Zero,
                        CornerRadius(cr),
                        CornerRadius.Zero
                    )
                )
            }
            drawPath(brPath, color = bottomRightColor)

            if (!isSelected) {
                drawRoundRect(
                    color = outlineColor,
                    cornerRadius = CornerRadius(cr, cr),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        if (isSelected) {
            Icon(
                imageVector = RhythmIcons.Check,
                contentDescription = stringResource(R.string.streaming_selected),
                tint = if (topColor.luminance() > 0.5f) {
                    Color.Black.copy(alpha = 0.72f)
                } else {
                    Color.White
                },
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        alpha = ringAlpha
                        scaleX = scale
                        scaleY = scale
                    }
            )
        }
    }
}
