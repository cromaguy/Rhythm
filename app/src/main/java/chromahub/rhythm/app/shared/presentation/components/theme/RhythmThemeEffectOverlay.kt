/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.theme

import android.graphics.Paint
import android.graphics.RuntimeShader
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import chromahub.rhythm.app.shared.presentation.theme.dynamic.LocalRhythmDynamicTheme
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeEffectTrigger
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeEffectType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val MIN_TAKEOVER_SEC = 1.0f
private const val MAX_TAKEOVER_SEC = 2.2f

private const val DOOM_GLITCH_AGSL = """
uniform float2 viewSize;
uniform float timeSec;
uniform float intensity;

half4 main(float2 fragCoord) {
    if (intensity <= 0.005) {
        return half4(0.0);
    }
    float2 uv = fragCoord / max(viewSize, float2(1.0));
    float band = floor(uv.y * 46.0);
    float bandHash = fract(sin(band * 127.1 + floor(timeSec * 24.0) * 311.7) * 43758.5453);
    float scanLine = 0.5 + 0.5 * sin(fragCoord.y * 1.45 + timeSec * 18.0);
    float edgeMask = smoothstep(0.20, 0.0, uv.x) + smoothstep(0.80, 1.0, uv.x)
                   + smoothstep(0.12, 0.0, uv.y) + smoothstep(0.88, 1.0, uv.y);

    float sliceHit = step(0.83, bandHash);
    float alpha = (sliceHit * 0.13 + scanLine * 0.04 * edgeMask) * intensity;
    half3 col = mix(half3(0.0, 0.90, 0.46), half3(0.41, 0.94, 0.68), half(fract(bandHash * 7.3)));
    return half4(col * half(alpha), half(alpha));
}
"""

/**
 * Touch-transparent root overlay rendering seasonal/event visual effects for the active Rhythm Theme.
 * Automatically pauses when Battery Saver or system reduce-motion is active, or when lifecycle is backgrounded.
 */
@Composable
fun RhythmThemeEffectOverlay(
    batterySaverEnabled: Boolean,
    soundsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val activeTheme = LocalRhythmDynamicTheme.current ?: return
    if (!activeTheme.effectsEnabled || batterySaverEnabled) return

    val context = LocalContext.current
    val animatorDisabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    if (animatorDisabled) return

    val previewTick by RhythmThemeEffectTrigger.previewTick.collectAsState()
    val doomGlitchTick by RhythmThemeEffectTrigger.doomGlitchTick.collectAsState()
    val navGlitchTick by RhythmThemeEffectTrigger.navGlitchTick.collectAsState()

    Box(modifier = modifier.fillMaxSize()) {
        when (activeTheme.pack.effectType) {
            RhythmThemeEffectType.NONE -> Unit
            RhythmThemeEffectType.DOOM_GLITCH -> {
                DoomGlitchOverlay(
                    packId = activeTheme.pack.id,
                    previewTick = previewTick,
                    actionGlitchTick = doomGlitchTick,
                    navGlitchTick = navGlitchTick,
                    soundsEnabled = soundsEnabled
                )
            }
            RhythmThemeEffectType.WINTER_SNOW_AND_SPARKLE -> {
                WinterEffectOverlay(
                    isNewYearSparkleActive = activeTheme.isNewYearSparkleActive,
                    previewTick = previewTick
                )
            }
        }
    }
}

private enum class DoomParticleShape {
    SHARD,
    DIAMOND_STAR,
    SPARK_STREAK,
    GLITCH_BLOCK,
    ENERGY_CROSS
}

private data class GlitchSlice(
    val yFraction: Float,
    val heightDp: Float,
    val xOffsetFraction: Float,
    val widthFraction: Float,
    val color: Color
)

private class DoomGasCloud(
    val anchorX: Float,
    val anchorY: Float,
    val radiusFraction: Float,
    val driftX: Float,
    val driftY: Float,
    val phase: Float,
    val peakAlpha: Float,
    val coreColor: Color
)

private class DoomEnergyParticle(
    var x: Float,
    var y: Float,
    val sizeDp: Float,
    val aspect: Float,
    val vx: Float,
    val vy: Float,
    val phase: Float,
    var rotationDeg: Float,
    val spinDegPerSec: Float,
    val shape: DoomParticleShape,
    val color: Color
)

private fun buildRandomGasClouds(rng: Random, variantColor: Color): List<DoomGasCloud> {
    val style = rng.nextInt(3)
    val palette = listOf(
        variantColor,
        Color(0xFF00E676),
        Color(0xFF00C853),
        Color(0xFF1B5E20),
        Color(0xFF69F0AE)
    )
    val cloudCount = rng.nextInt(5, 10)
    return List(cloudCount) { idx ->
        val (ax, ay) = when (style) {
            0 -> (0.06f + rng.nextFloat() * 0.88f) to (0.58f + rng.nextFloat() * 0.36f)
            1 -> {
                val left = idx % 2 == 0
                val top = (idx / 2) % 2 == 0
                val x = if (left) rng.nextFloat() * 0.28f else 0.72f + rng.nextFloat() * 0.28f
                val y = if (top) rng.nextFloat() * 0.28f else 0.72f + rng.nextFloat() * 0.28f
                x to y
            }
            else -> (0.08f + rng.nextFloat() * 0.84f) to (0.08f + rng.nextFloat() * 0.84f)
        }
        DoomGasCloud(
            anchorX = ax,
            anchorY = ay,
            radiusFraction = 0.28f + rng.nextFloat() * 0.34f,
            driftX = (rng.nextFloat() - 0.5f) * 0.14f,
            driftY = if (style == 0) -0.05f - rng.nextFloat() * 0.08f else (rng.nextFloat() - 0.5f) * 0.10f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            peakAlpha = 0.14f + rng.nextFloat() * 0.15f,
            coreColor = palette[rng.nextInt(palette.size)]
        )
    }
}

private fun buildRandomParticles(rng: Random, variantColor: Color): List<DoomEnergyParticle> {
    val flowMode = rng.nextInt(3)
    val colors = listOf(
        variantColor,
        Color(0xFF69F0AE),
        Color(0xFF00E676),
        Color(0xFFB9F6CA),
        Color(0xFF00C853),
        Color(0xFFAEEA00)
    )
    val shapes = DoomParticleShape.entries
    val count = rng.nextInt(28, 46)
    return List(count) {
        val (vx, vy) = when (flowMode) {
            0 -> ((rng.nextFloat() - 0.5f) * 0.11f) to (-0.09f - rng.nextFloat() * 0.20f)
            1 -> (0.08f + rng.nextFloat() * 0.16f) * (if (rng.nextBoolean()) 1f else -1f) to
                ((rng.nextFloat() - 0.5f) * 0.14f)
            else -> {
                val angle = rng.nextFloat() * (2f * PI.toFloat())
                val speed = 0.09f + rng.nextFloat() * 0.18f
                (cos(angle) * speed) to (sin(angle) * speed)
            }
        }
        DoomEnergyParticle(
            x = rng.nextFloat(),
            y = rng.nextFloat(),
            sizeDp = 2.6f + rng.nextFloat() * 4.8f,
            aspect = 1.3f + rng.nextFloat() * 1.4f,
            vx = vx,
            vy = vy,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            rotationDeg = rng.nextFloat() * 360f,
            spinDegPerSec = (rng.nextFloat() - 0.5f) * 140f,
            shape = shapes[rng.nextInt(shapes.size)],
            color = colors[rng.nextInt(colors.size)]
        )
    }
}

@Composable
private fun DoomGlitchOverlay(
    packId: String,
    previewTick: Int,
    actionGlitchTick: Int,
    navGlitchTick: Int,
    soundsEnabled: Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentSoundsEnabled by rememberUpdatedState(soundsEnabled)
    val isDarkBackground = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var hasPlayedLaunchGlitch by rememberSaveable(packId) { mutableStateOf(false) }
    var lastHandledPreviewTick by remember { mutableIntStateOf(previewTick) }
    var lastHandledActionTick by remember { mutableIntStateOf(actionGlitchTick) }
    var lastHandledNavTick by remember { mutableIntStateOf(navGlitchTick) }
    var activeBurstToken by remember { mutableIntStateOf(0) }
    var handledBurstToken by remember { mutableIntStateOf(0) }
    var activeBurstIsFullTakeover by remember { mutableStateOf(true) }
    var burstSeed by remember { mutableLongStateOf(20261218L) }

    var burstIntensity by remember { mutableFloatStateOf(0f) }
    var slicePhaseIntensity by remember { mutableFloatStateOf(0f) }
    var sliceStep by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var renderSlicesAsNeutral by remember { mutableStateOf(false) }

    val gasClouds = remember { mutableStateListOf<DoomGasCloud>() }
    val doomParticles = remember { mutableStateListOf<DoomEnergyParticle>() }
    val scratchPath = remember { Path() }

    DisposableEffect(context) {
        RhythmThemeGlitchAudio.preload(context)
        RhythmThemeEffectTrigger.setDoomArmed(true)
        onDispose {
            RhythmThemeEffectTrigger.setDoomArmed(false)
            RhythmThemeEffectTrigger.setDoomTakeoverActive(false)
        }
    }

    LaunchedEffect(hasPlayedLaunchGlitch, previewTick, actionGlitchTick, navGlitchTick) {
        var shouldTrigger = false
        var triggerFullTakeover = false

        if (!hasPlayedLaunchGlitch) {
            hasPlayedLaunchGlitch = true
            shouldTrigger = true
            triggerFullTakeover = true
        }
        if (previewTick != lastHandledPreviewTick) {
            lastHandledPreviewTick = previewTick
            shouldTrigger = true
            triggerFullTakeover = true
        }
        if (actionGlitchTick != lastHandledActionTick) {
            lastHandledActionTick = actionGlitchTick
            shouldTrigger = true
            triggerFullTakeover = true
        }
        if (navGlitchTick != lastHandledNavTick) {
            lastHandledNavTick = navGlitchTick
            if (!shouldTrigger) {
                shouldTrigger = true
                triggerFullTakeover = false
            }
        }

        if (shouldTrigger) {
            activeBurstIsFullTakeover = triggerFullTakeover
            burstSeed = Random.nextLong()
            activeBurstToken++
        }
    }

    LaunchedEffect(lifecycleOwner, activeBurstToken) {
        if (activeBurstToken == 0 || handledBurstToken == activeBurstToken) return@LaunchedEffect
        val isFullTakeover = activeBurstIsFullTakeover
        val seedForBurst = burstSeed
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (handledBurstToken == activeBurstToken) return@repeatOnLifecycle
            handledBurstToken = activeBurstToken

            val burstRng = Random(seedForBurst)
            val stingDurationMs = RhythmThemeGlitchAudio.playNextTurn(
                context = context,
                fullTakeover = isFullTakeover,
                soundEnabled = currentSoundsEnabled
            )
            val burstDurationSec = if (isFullTakeover) {
                (stingDurationMs / 1000f).coerceIn(MIN_TAKEOVER_SEC, MAX_TAKEOVER_SEC)
            } else {
                0.42f + burstRng.nextFloat() * 0.24f
            }
            val cadenceStyle = burstRng.nextInt(3)
            val sliceCadenceSec = 0.038f + burstRng.nextFloat() * 0.026f

            var burstTime = 0f
            var lastNanos = 0L
            var sliceAccum = 0f
            renderSlicesAsNeutral = !isFullTakeover

            try {
                if (isFullTakeover) {
                    RhythmThemeEffectTrigger.advanceDoomVariant(burstRng)
                    val variantColor = RhythmThemeEffectTrigger.currentDoomVariant().seedColor
                    gasClouds.clear()
                    gasClouds.addAll(buildRandomGasClouds(burstRng, variantColor))
                    doomParticles.clear()
                    doomParticles.addAll(buildRandomParticles(burstRng, variantColor))
                    RhythmThemeEffectTrigger.setDoomTakeoverActive(true)
                } else {
                    gasClouds.clear()
                    doomParticles.clear()
                    burstIntensity = 0f
                    RhythmThemeEffectTrigger.setDoomTakeoverActive(false)
                }

                while (burstTime < burstDurationSec) {
                    withFrameNanos { now ->
                        val prev = lastNanos
                        lastNanos = now
                        val dt = if (prev > 0L) {
                            ((now - prev) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        } else {
                            0.016f
                        }
                        burstTime += dt
                        elapsedSec += dt
                        sliceAccum += dt
                        if (sliceAccum >= sliceCadenceSec) {
                            sliceAccum = 0f
                            sliceStep++
                        }

                        val progress = (burstTime / burstDurationSec).coerceIn(0f, 1f)
                        if (isFullTakeover) {
                            val gasEnvelope = when {
                                progress < 0.14f -> progress / 0.14f
                                progress > 0.74f -> (1f - progress) / 0.26f
                                else -> 1f
                            }.coerceIn(0f, 1f)

                            val sliceEnvelope = when (cadenceStyle) {
                                0 -> {
                                    val entry = if (progress < 0.32f) (1f - progress / 0.32f) else 0f
                                    val exit = if (progress > 0.74f) sin(((progress - 0.74f) / 0.26f) * PI.toFloat()) else 0f
                                    maxOf(entry, exit * 0.9f)
                                }
                                1 -> {
                                    val first = if (progress < 0.26f) 1f - progress / 0.26f else 0f
                                    val mid = if (progress in 0.42f..0.64f) sin(((progress - 0.42f) / 0.22f) * PI.toFloat()) else 0f
                                    val tail = if (progress > 0.80f) 1f - (progress - 0.80f) / 0.20f else 0f
                                    maxOf(first, mid * 0.95f, tail * 0.85f)
                                }
                                else -> {
                                    val wave = 0.35f + 0.65f * abs(sin(progress * 4.5f * PI.toFloat()))
                                    wave * gasEnvelope
                                }
                            }.coerceIn(0f, 1f)

                            slicePhaseIntensity = sliceEnvelope
                            burstIntensity = gasEnvelope

                            doomParticles.forEach { p ->
                                p.x = (p.x + (p.vx + cos(elapsedSec * 4.2f + p.phase) * 0.035f) * dt + 1f) % 1f
                                p.y = (p.y + p.vy * dt + 1f) % 1f
                                p.rotationDeg = (p.rotationDeg + p.spinDegPerSec * dt) % 360f
                            }
                        } else {
                            burstIntensity = 0f
                            val navWave = abs(sin(progress * 3.0f * PI.toFloat()))
                            slicePhaseIntensity = ((1f - progress * 0.45f) * (0.45f + 0.55f * navWave)).coerceIn(0f, 1f)
                        }
                    }
                }
            } finally {
                burstIntensity = 0f
                slicePhaseIntensity = 0f
                renderSlicesAsNeutral = false
                gasClouds.clear()
                doomParticles.clear()
                if (isFullTakeover) {
                    RhythmThemeEffectTrigger.setDoomTakeoverActive(false)
                }
            }
        }
    }

    val slices = remember(sliceStep, slicePhaseIntensity, renderSlicesAsNeutral, isDarkBackground, burstSeed) {
        if (slicePhaseIntensity <= 0.04f) {
            emptyList()
        } else {
            val rng = Random(burstSeed xor (sliceStep * 7919L + 17L))
            val count = (4 + (slicePhaseIntensity * 11).toInt()).coerceIn(3, 15)
            List(count) { idx ->
                val sliceColor = if (renderSlicesAsNeutral) {
                    when (idx % 3) {
                        0 -> (if (isDarkBackground) Color.White else Color.Black).copy(alpha = 0.22f * slicePhaseIntensity)
                        1 -> Color(0xFF9E9E9E).copy(alpha = 0.20f * slicePhaseIntensity)
                        else -> (if (isDarkBackground) Color(0xFF141414) else Color(0xFFE0E0E0)).copy(alpha = 0.30f * slicePhaseIntensity)
                    }
                } else {
                    when (idx % 3) {
                        0 -> Color(0xFF00E676).copy(alpha = 0.28f * slicePhaseIntensity)
                        1 -> Color(0xFF69F0AE).copy(alpha = 0.22f * slicePhaseIntensity)
                        else -> Color(0xFF041C0F).copy(alpha = 0.30f * slicePhaseIntensity)
                    }
                }
                val isEdgeAccent = idx % 2 == 0
                GlitchSlice(
                    yFraction = rng.nextFloat(),
                    heightDp = 1.5f + rng.nextFloat() * 5.2f,
                    xOffsetFraction = if (isEdgeAccent) {
                        if (rng.nextBoolean()) 0f else 0.70f + rng.nextFloat() * 0.22f
                    } else {
                        rng.nextFloat() * 0.45f
                    },
                    widthFraction = if (isEdgeAccent) 0.14f + rng.nextFloat() * 0.24f else 0.36f + rng.nextFloat() * 0.64f,
                    color = sliceColor
                )
            }
        }
    }

    val shaderState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberDoomAgslShader()
    } else {
        null
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        if (burstIntensity <= 0.01f && slicePhaseIntensity <= 0.01f) return@Canvas

        if (!renderSlicesAsNeutral && burstIntensity > 0.01f) {
            val maxDim = maxOf(size.width, size.height)
            gasClouds.forEach { cloud ->
                val cx = (cloud.anchorX + cloud.driftX * elapsedSec + sin(elapsedSec * 1.8f + cloud.phase) * 0.03f) * size.width
                val cy = (cloud.anchorY + cloud.driftY * (burstIntensity * 0.65f) + cos(elapsedSec * 1.4f + cloud.phase) * 0.025f) * size.height
                val radiusPx = cloud.radiusFraction * maxDim * (0.85f + 0.25f * burstIntensity)
                val alpha = (cloud.peakAlpha * burstIntensity).coerceIn(0f, 0.34f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            cloud.coreColor.copy(alpha = alpha),
                            cloud.coreColor.copy(alpha = alpha * 0.42f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = radiusPx
                    ),
                    radius = radiusPx,
                    center = Offset(cx, cy)
                )
            }

            doomParticles.forEach { particle ->
                val center = Offset(particle.x * size.width, particle.y * size.height)
                val flicker = 0.58f + 0.42f * abs(sin(elapsedSec * 5.6f + particle.phase))
                val basePx = particle.sizeDp.dp.toPx() * (0.78f + 0.32f * burstIntensity)
                val particleAlpha = (burstIntensity * flicker * 0.90f).coerceIn(0f, 0.92f)
                drawVariedDoomParticle(
                    particle = particle,
                    center = center,
                    baseSizePx = basePx,
                    alpha = particleAlpha,
                    scratchPath = scratchPath
                )
            }
        }

        if (!renderSlicesAsNeutral &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            shaderState != null &&
            slicePhaseIntensity > 0.02f
        ) {
            drawDoomAgslPass(
                shader = shaderState.first,
                paint = shaderState.second,
                timeSec = elapsedSec,
                intensity = slicePhaseIntensity
            )
        }

        if (slicePhaseIntensity > 0.02f) {
            if (!renderSlicesAsNeutral) {
                val edgeAlpha = 0.12f * slicePhaseIntensity
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF00E676).copy(alpha = edgeAlpha),
                            Color.Transparent,
                            Color.Transparent,
                            Color(0xFF00C853).copy(alpha = edgeAlpha * 0.85f)
                        )
                    )
                )
            }
            slices.forEach { slice ->
                drawRect(
                    color = slice.color,
                    topLeft = Offset(slice.xOffsetFraction * size.width, slice.yFraction * size.height),
                    size = Size(slice.widthFraction * size.width, slice.heightDp.dp.toPx())
                )
            }
        }
    }
}

private fun DrawScope.drawVariedDoomParticle(
    particle: DoomEnergyParticle,
    center: Offset,
    baseSizePx: Float,
    alpha: Float,
    scratchPath: Path
) {
    val drawColor = particle.color.copy(alpha = alpha)
    when (particle.shape) {
        DoomParticleShape.SHARD -> {
            val h = baseSizePx * 1.45f
            val w = baseSizePx * 0.72f
            rotate(degrees = particle.rotationDeg, pivot = center) {
                scratchPath.reset()
                scratchPath.moveTo(center.x, center.y - h)
                scratchPath.lineTo(center.x + w, center.y + h * 0.7f)
                scratchPath.lineTo(center.x - w * 0.55f, center.y + h * 0.45f)
                scratchPath.close()
                drawPath(path = scratchPath, color = drawColor)
            }
        }
        DoomParticleShape.DIAMOND_STAR -> {
            val v = baseSizePx * particle.aspect
            val h = baseSizePx * 0.65f
            rotate(degrees = particle.rotationDeg, pivot = center) {
                scratchPath.reset()
                scratchPath.moveTo(center.x, center.y - v)
                scratchPath.lineTo(center.x + h, center.y)
                scratchPath.lineTo(center.x, center.y + v)
                scratchPath.lineTo(center.x - h, center.y)
                scratchPath.close()
                drawPath(path = scratchPath, color = drawColor)
            }
        }
        DoomParticleShape.SPARK_STREAK -> {
            val motionAngle = atan2(particle.vy, particle.vx)
            val halfLen = baseSizePx * 1.75f
            val dx = cos(motionAngle) * halfLen
            val dy = sin(motionAngle) * halfLen
            drawLine(
                color = drawColor,
                start = Offset(center.x - dx, center.y - dy),
                end = Offset(center.x + dx, center.y + dy),
                strokeWidth = (baseSizePx * 0.42f).coerceAtLeast(1.5f),
                cap = StrokeCap.Butt
            )
        }
        DoomParticleShape.GLITCH_BLOCK -> {
            val w = baseSizePx * 1.8f
            val h = baseSizePx * 0.62f
            rotate(degrees = particle.rotationDeg, pivot = center) {
                drawRect(
                    color = drawColor,
                    topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.5f),
                    size = Size(w, h)
                )
            }
        }
        DoomParticleShape.ENERGY_CROSS -> {
            val arm = baseSizePx * 1.25f
            val stroke = (baseSizePx * 0.34f).coerceAtLeast(1.2f)
            rotate(degrees = particle.rotationDeg, pivot = center) {
                drawLine(
                    color = drawColor,
                    start = Offset(center.x - arm, center.y),
                    end = Offset(center.x + arm, center.y),
                    strokeWidth = stroke,
                    cap = StrokeCap.Butt
                )
                drawLine(
                    color = drawColor,
                    start = Offset(center.x, center.y - arm),
                    end = Offset(center.x, center.y + arm),
                    strokeWidth = stroke,
                    cap = StrokeCap.Butt
                )
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun rememberDoomAgslShader(): Pair<RuntimeShader, Paint>? {
    return remember {
        runCatching {
            val shader = RuntimeShader(DOOM_GLITCH_AGSL)
            val paint = Paint().apply { this.shader = shader }
            shader to paint
        }.getOrNull()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun DrawScope.drawDoomAgslPass(
    shader: RuntimeShader,
    paint: Paint,
    timeSec: Float,
    intensity: Float
) {
    shader.setFloatUniform("viewSize", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
    shader.setFloatUniform("timeSec", timeSec)
    shader.setFloatUniform("intensity", intensity)
    drawIntoCanvas { canvas ->
        canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint)
    }
}

private class SnowParticle(
    var x: Float,
    var y: Float,
    val radiusDp: Float,
    val speedY: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val phase: Float,
    val baseAlpha: Float,
    val isIceTint: Boolean
)

private class SparkleParticle(
    var x: Float,
    var y: Float,
    val sizeDp: Float,
    val driftY: Float,
    val twinkleSpeed: Float,
    val phase: Float,
    val color: Color
)

@Composable
private fun WinterEffectOverlay(
    isNewYearSparkleActive: Boolean,
    previewTick: Int
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val isLightBackground = MaterialTheme.colorScheme.background.luminance() > 0.5f

    val snowflakes = remember {
        val rng = Random(20261225)
        List(30) {
            SnowParticle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                radiusDp = 1.6f + rng.nextFloat() * 2.5f,
                speedY = 0.042f + rng.nextFloat() * 0.068f,
                swayAmp = 0.008f + rng.nextFloat() * 0.015f,
                swayFreq = 0.7f + rng.nextFloat() * 1.1f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                baseAlpha = 0.22f + rng.nextFloat() * 0.34f,
                isIceTint = it % 3 == 0
            )
        }
    }

    val sparkles = remember {
        val rng = Random(20270101)
        val colors = listOf(
            Color(0xFFFFD54F),
            Color(0xFFFFECB3),
            Color(0xFF80DEEA)
        )
        List(16) { idx ->
            SparkleParticle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                sizeDp = 4.5f + rng.nextFloat() * 4.5f,
                driftY = 0.018f + rng.nextFloat() * 0.028f,
                twinkleSpeed = 2.0f + rng.nextFloat() * 2.6f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                color = colors[idx % colors.size]
            )
        }
    }

    var simTime by remember { mutableFloatStateOf(0f) }
    var lastFrameNanos by remember { mutableLongStateOf(0L) }
    var previewBoostRemainingSec by remember { mutableFloatStateOf(0f) }
    var lastPreviewTick by remember { mutableIntStateOf(previewTick) }
    val sparklePath = remember { Path() }

    LaunchedEffect(previewTick) {
        if (previewTick != lastPreviewTick) {
            lastPreviewTick = previewTick
            previewBoostRemainingSec = 3.5f
        }
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            lastFrameNanos = 0L
            while (true) {
                withFrameNanos { now ->
                    val prev = lastFrameNanos
                    lastFrameNanos = now
                    if (prev > 0L) {
                        val dt = ((now - prev) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        simTime += dt
                        if (previewBoostRemainingSec > 0f) {
                            previewBoostRemainingSec = (previewBoostRemainingSec - dt).coerceAtLeast(0f)
                        }
                        val speedScale = if (previewBoostRemainingSec > 0f) 1.55f else 1f
                        snowflakes.forEach { p ->
                            p.y += p.speedY * speedScale * dt
                            if (p.y > 1.04f) {
                                p.y = -0.04f
                            }
                        }
                        if (isNewYearSparkleActive || previewBoostRemainingSec > 0f) {
                            sparkles.forEach { s ->
                                s.y -= s.driftY * dt
                                if (s.y < -0.05f) {
                                    s.y = 1.05f
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val showSparkles = isNewYearSparkleActive || previewBoostRemainingSec > 0f

    Canvas(modifier = Modifier.fillMaxSize()) {
        val t = simTime
        val primaryFlakeColor = if (isLightBackground) Color(0xFF0284C7) else Color.White
        val iceFlakeColor = if (isLightBackground) Color(0xFF38BDF8) else Color(0xFFB3E5FC)
        val lightAlphaBoost = if (isLightBackground) 0.78f else 1.0f

        snowflakes.forEach { p ->
            val swayedX = (p.x + sin(t * p.swayFreq + p.phase) * p.swayAmp).coerceIn(0f, 1f)
            val center = Offset(swayedX * size.width, p.y * size.height)
            val r = p.radiusDp.dp.toPx()
            val color = (if (p.isIceTint) iceFlakeColor else primaryFlakeColor)
                .copy(alpha = (p.baseAlpha * lightAlphaBoost).coerceIn(0.08f, 0.65f))
            drawCircle(
                color = color,
                radius = r,
                center = center
            )
        }

        if (showSparkles) {
            sparkles.forEach { s ->
                val pulse = 0.25f + 0.75f * abs(sin(t * s.twinkleSpeed + s.phase))
                val cx = s.x * size.width
                val cy = s.y * size.height
                val arm = s.sizeDp.dp.toPx() * (0.65f + 0.45f * pulse)
                val inner = arm * 0.24f
                val sparkleColor = (if (isLightBackground) Color(0xFFF59E0B) else s.color)
                    .copy(alpha = (0.58f * pulse).coerceIn(0.10f, 0.70f))

                sparklePath.reset()
                sparklePath.moveTo(cx, cy - arm)
                sparklePath.lineTo(cx + inner, cy - inner)
                sparklePath.lineTo(cx + arm, cy)
                sparklePath.lineTo(cx + inner, cy + inner)
                sparklePath.lineTo(cx, cy + arm)
                sparklePath.lineTo(cx - inner, cy + inner)
                sparklePath.lineTo(cx - arm, cy)
                sparklePath.lineTo(cx - inner, cy - inner)
                sparklePath.close()

                drawPath(path = sparklePath, color = sparkleColor)
            }
        }
    }
}
