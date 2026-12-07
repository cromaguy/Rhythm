/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.theme.dynamic

import android.annotation.SuppressLint
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import chromahub.rhythm.app.ui.theme.resolveIntensity
import chromahub.rhythm.app.util.ColorExtractor
import com.google.android.material.color.utilities.Hct

/**
 * Applies an active [RhythmThemePack] onto a Material 3 [ColorScheme] using either
 * [RhythmThemeBlendMode.FULL_PALETTE] or HCT hue-preserving [RhythmThemeBlendMode.TINT_EXISTING].
 */
@SuppressLint("RestrictedApi")
object RhythmThemeColorMutator {

    fun applyThemePack(
        baseScheme: ColorScheme,
        pack: RhythmThemePack,
        blendMode: RhythmThemeBlendMode,
        darkTheme: Boolean,
        themeIntensity: String = "STANDARD"
    ): ColorScheme {
        return when (blendMode) {
            RhythmThemeBlendMode.FULL_PALETTE -> {
                val seedHct = Hct.fromInt(pack.seedColor.toArgb())
                val (contrastLevel, chromaMultiplier) = resolveIntensity(themeIntensity)
                ColorExtractor.createDynamicScheme(
                    sourceHct = seedHct,
                    paletteStyle = pack.paletteStyle,
                    isDark = darkTheme,
                    contrastLevel = contrastLevel,
                    chromaMultiplier = chromaMultiplier
                )
            }
            RhythmThemeBlendMode.TINT_EXISTING -> {
                tintColorScheme(
                    baseScheme = baseScheme,
                    seedColor = pack.seedColor,
                    strength = pack.tintStrength.coerceIn(0f, 1f)
                )
            }
        }
    }

    /**
     * Shifts hues toward [seedColor] in HCT space while keeping original tone (`L*`) intact
     * so foreground/background contrast ratios remain readable and semantic errors stay untouched.
     */
    fun tintColorScheme(
        baseScheme: ColorScheme,
        seedColor: Color,
        strength: Float
    ): ColorScheme {
        val clamped = strength.coerceIn(0f, 1f)
        if (clamped <= 0.001f) return baseScheme

        val targetHct = Hct.fromInt(seedColor.toArgb())
        val accentStrength = clamped
        val containerStrength = clamped * 0.78f
        val surfaceStrength = clamped * 0.32f

        return baseScheme.copy(
            primary = shiftColorHct(baseScheme.primary, targetHct, accentStrength, minTargetChroma = 20.0),
            onPrimary = shiftColorHct(baseScheme.onPrimary, targetHct, accentStrength * 0.5f, maxChroma = 24.0),
            primaryContainer = shiftColorHct(baseScheme.primaryContainer, targetHct, containerStrength, minTargetChroma = 16.0),
            onPrimaryContainer = shiftColorHct(baseScheme.onPrimaryContainer, targetHct, containerStrength * 0.6f, maxChroma = 28.0),
            inversePrimary = shiftColorHct(baseScheme.inversePrimary, targetHct, accentStrength, minTargetChroma = 18.0),
            secondary = shiftColorHct(baseScheme.secondary, targetHct, accentStrength * 0.75f, maxChroma = 40.0),
            onSecondary = shiftColorHct(baseScheme.onSecondary, targetHct, accentStrength * 0.4f, maxChroma = 20.0),
            secondaryContainer = shiftColorHct(baseScheme.secondaryContainer, targetHct, containerStrength * 0.75f, maxChroma = 34.0),
            onSecondaryContainer = shiftColorHct(baseScheme.onSecondaryContainer, targetHct, containerStrength * 0.5f, maxChroma = 26.0),
            tertiary = shiftColorHct(baseScheme.tertiary, targetHct, accentStrength * 0.65f, maxChroma = 44.0),
            onTertiary = shiftColorHct(baseScheme.onTertiary, targetHct, accentStrength * 0.4f, maxChroma = 20.0),
            tertiaryContainer = shiftColorHct(baseScheme.tertiaryContainer, targetHct, containerStrength * 0.65f, maxChroma = 36.0),
            onTertiaryContainer = shiftColorHct(baseScheme.onTertiaryContainer, targetHct, containerStrength * 0.5f, maxChroma = 26.0),
            background = shiftColorHct(baseScheme.background, targetHct, surfaceStrength, maxChroma = 10.0),
            surface = shiftColorHct(baseScheme.surface, targetHct, surfaceStrength, maxChroma = 10.0),
            surfaceVariant = shiftColorHct(baseScheme.surfaceVariant, targetHct, surfaceStrength * 1.2f, maxChroma = 16.0),
            surfaceTint = shiftColorHct(baseScheme.surfaceTint, targetHct, accentStrength, minTargetChroma = 20.0),
            outline = shiftColorHct(baseScheme.outline, targetHct, surfaceStrength * 1.4f, maxChroma = 18.0),
            outlineVariant = shiftColorHct(baseScheme.outlineVariant, targetHct, surfaceStrength * 1.4f, maxChroma = 14.0),
            surfaceBright = shiftColorHct(baseScheme.surfaceBright, targetHct, surfaceStrength, maxChroma = 14.0),
            surfaceDim = shiftColorHct(baseScheme.surfaceDim, targetHct, surfaceStrength, maxChroma = 10.0),
            surfaceContainer = shiftColorHct(baseScheme.surfaceContainer, targetHct, surfaceStrength, maxChroma = 12.0),
            surfaceContainerHigh = shiftColorHct(baseScheme.surfaceContainerHigh, targetHct, surfaceStrength, maxChroma = 14.0),
            surfaceContainerHighest = shiftColorHct(baseScheme.surfaceContainerHighest, targetHct, surfaceStrength, maxChroma = 16.0),
            surfaceContainerLow = shiftColorHct(baseScheme.surfaceContainerLow, targetHct, surfaceStrength, maxChroma = 10.0),
            surfaceContainerLowest = shiftColorHct(baseScheme.surfaceContainerLowest, targetHct, surfaceStrength, maxChroma = 8.0),
            primaryFixed = shiftColorHct(baseScheme.primaryFixed, targetHct, containerStrength, minTargetChroma = 16.0),
            primaryFixedDim = shiftColorHct(baseScheme.primaryFixedDim, targetHct, accentStrength, minTargetChroma = 16.0),
            onPrimaryFixed = shiftColorHct(baseScheme.onPrimaryFixed, targetHct, containerStrength * 0.5f, maxChroma = 24.0),
            onPrimaryFixedVariant = shiftColorHct(baseScheme.onPrimaryFixedVariant, targetHct, containerStrength * 0.6f, maxChroma = 28.0),
            secondaryFixed = shiftColorHct(baseScheme.secondaryFixed, targetHct, containerStrength * 0.75f, maxChroma = 34.0),
            secondaryFixedDim = shiftColorHct(baseScheme.secondaryFixedDim, targetHct, accentStrength * 0.75f, maxChroma = 34.0),
            onSecondaryFixed = shiftColorHct(baseScheme.onSecondaryFixed, targetHct, containerStrength * 0.4f, maxChroma = 22.0),
            onSecondaryFixedVariant = shiftColorHct(baseScheme.onSecondaryFixedVariant, targetHct, containerStrength * 0.5f, maxChroma = 26.0),
            tertiaryFixed = shiftColorHct(baseScheme.tertiaryFixed, targetHct, containerStrength * 0.65f, maxChroma = 36.0),
            tertiaryFixedDim = shiftColorHct(baseScheme.tertiaryFixedDim, targetHct, accentStrength * 0.65f, maxChroma = 36.0),
            onTertiaryFixed = shiftColorHct(baseScheme.onTertiaryFixed, targetHct, containerStrength * 0.4f, maxChroma = 22.0),
            onTertiaryFixedVariant = shiftColorHct(baseScheme.onTertiaryFixedVariant, targetHct, containerStrength * 0.5f, maxChroma = 26.0)
        )
    }

    private fun shiftColorHct(
        source: Color,
        targetHct: Hct,
        strength: Float,
        minTargetChroma: Double = 0.0,
        maxChroma: Double = 72.0
    ): Color {
        if (strength <= 0.001f) return source
        val srcHct = Hct.fromInt(source.toArgb())
        if (srcHct.tone >= 99.5 || srcHct.tone <= 0.5) return source

        val isNearNeutral = srcHct.chroma < 2.0
        val effectiveHue = if (isNearNeutral) {
            targetHct.hue
        } else {
            val deltaHue = ((targetHct.hue - srcHct.hue + 540.0) % 360.0) - 180.0
            (srcHct.hue + deltaHue * strength + 360.0) % 360.0
        }

        val desiredTargetChroma = targetHct.chroma.coerceIn(minTargetChroma, maxChroma)
        val blendedChroma = (srcHct.chroma + (desiredTargetChroma - srcHct.chroma) * strength)
            .coerceIn(0.0, maxChroma)

        val shifted = Hct.from(effectiveHue, blendedChroma, srcHct.tone)
        return Color(shifted.toInt())
    }
}
