/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.player

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.core.graphics.get
import chromahub.rhythm.app.ui.theme.resolveIntensity
import chromahub.rhythm.app.util.ColorExtractor
import chromahub.rhythm.app.util.ImageUtils.loadArtworkBitmap
import com.google.android.material.color.utilities.Hct
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Artwork-derived palette and theme polarity tokens shared between the Expressive and Material
 * full-screen players.
 */
data class PlayerArtworkThemeTokens(
    val colorScheme: ColorScheme,
    val accentBg: Color,
    val accentFg: Color,
    val averageColor: Color,
    val averageLuminance: Float,
    val isDarkScheme: Boolean
)

private val artworkThemeTokensCache = object : LinkedHashMap<String, PlayerArtworkThemeTokens>(32, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PlayerArtworkThemeTokens>?): Boolean {
        return size > 24
    }
}

/**
 * Pure policy helpers for resolving artwork-driven player theming across Expressive and Material
 * players while always honoring the active light/dark theme mode.
 */
object PlayerArtworkColorPolicy {

    /**
     * Resolves whether artwork-derived player schemes should generate a dark M3 scheme.
     *
     * Always matches [chosenDarkTheme] so light mode stays light and dark mode stays dark even
     * when overriding the app's color source with track artwork colors.
     */
    fun resolveTargetDarkPolarity(chosenDarkTheme: Boolean): Boolean = chosenDarkTheme

    /**
     * Resolves whether an artwork backdrop should render light surfaces (dark text/frosted controls).
     *
     * Always matches `!chosenDarkTheme` so light mode stays light and dark mode stays dark.
     */
    fun resolveAmbientLightArtwork(chosenDarkTheme: Boolean): Boolean = !chosenDarkTheme

    /**
     * Computes average RGB [Color] and its Compose luminance from a sampled [bitmap].
     */
    fun computeAverageColor(bitmap: Bitmap): Pair<Color, Float> {
        var r = 0L
        var g = 0L
        var b = 0L
        val stepX = (bitmap.width / 48).coerceAtLeast(1)
        val stepY = (bitmap.height / 48).coerceAtLeast(1)
        var count = 0
        var x = 0
        while (x < bitmap.width) {
            var y = 0
            while (y < bitmap.height) {
                val pixel = bitmap[x, y]
                r += android.graphics.Color.red(pixel)
                g += android.graphics.Color.green(pixel)
                b += android.graphics.Color.blue(pixel)
                count++
                y += stepY
            }
            x += stepX
        }
        if (count <= 0) return Color(0xFF1C1C1E) to 0.05f
        val avg = Color(
            red = r.toFloat() / count / 255f,
            green = g.toFloat() / count / 255f,
            blue = b.toFloat() / count / 255f
        )
        return avg to avg.luminance()
    }

    /**
     * Extracts and caches [PlayerArtworkThemeTokens] from [artworkUri] for the active [chosenDarkTheme].
     */
    @SuppressLint("RestrictedApi")
    suspend fun resolveArtworkThemeTokens(
        context: Context,
        artworkUri: Uri?,
        chosenDarkTheme: Boolean,
        themeIntensity: String = "STANDARD"
    ): PlayerArtworkThemeTokens? {
        if (artworkUri == null) return null
        val targetDark = resolveTargetDarkPolarity(chosenDarkTheme)
        val cacheKey = "${artworkUri}_${targetDark}_${themeIntensity}"
        synchronized(artworkThemeTokensCache) {
            artworkThemeTokensCache[cacheKey]?.let { return it }
        }

        val resolved = withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = loadArtworkBitmap(context, artworkUri, 128) ?: return@runCatching null
                val (avgColor, avgLuminance) = computeAverageColor(bitmap)
                val extracted = ColorExtractor.extractColorsFromBitmap(bitmap)
                val fallbackPrimary = if (targetDark) extracted?.darkPrimary else extracted?.primary
                val seedArgb = extracted?.seedColor?.takeIf { it != 0 }
                    ?: fallbackPrimary
                    ?: return@runCatching null

                val sourceHct = Hct.fromInt(seedArgb)
                val isMonochrome = extracted?.isMonochrome == true ||
                    sourceHct.chroma <= 8.0 ||
                    ColorExtractor.isArgbNearGrayscale(seedArgb)

                val (contrastLevel, chromaMultiplier) = resolveIntensity(themeIntensity)
                val schemeType = when {
                    isMonochrome -> "MONOCHROME"
                    sourceHct.chroma > 18.0 -> "VIBRANT"
                    else -> "TONAL_SPOT"
                }
                val dynamicScheme = ColorExtractor.createDynamicScheme(
                    sourceHct = sourceHct,
                    paletteStyle = schemeType,
                    isDark = targetDark,
                    contrastLevel = contrastLevel,
                    chromaMultiplier = chromaMultiplier
                )

                val accentBg = if (isMonochrome) {
                    if (targetDark) Color(0xFF1E1E1E) else Color(0xFFE5E5E5)
                } else {
                    dynamicScheme.primary
                }
                val accentFg = if (isMonochrome) {
                    if (targetDark) Color.White else Color.Black
                } else {
                    dynamicScheme.onPrimary
                }

                PlayerArtworkThemeTokens(
                    colorScheme = dynamicScheme,
                    accentBg = accentBg,
                    accentFg = accentFg,
                    averageColor = avgColor,
                    averageLuminance = avgLuminance,
                    isDarkScheme = targetDark
                )
            }.getOrNull()
        }

        if (resolved != null) {
            synchronized(artworkThemeTokensCache) {
                artworkThemeTokensCache[cacheKey] = resolved
            }
        }
        return resolved
    }
}
