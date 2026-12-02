/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.common

import org.junit.Assert.assertEquals
import org.junit.Test

class SliderDragPolicyTest {

    @Test
    fun normalizedFractionForX_respectsEdgePaddingAndBounds() {
        assertEquals(0f, SliderDragPolicy.normalizedFractionForX(rawX = 0f, widthPx = 100f, edgePaddingPx = 10f), 0.0001f)
        assertEquals(0f, SliderDragPolicy.normalizedFractionForX(rawX = 10f, widthPx = 100f, edgePaddingPx = 10f), 0.0001f)
        assertEquals(0.5f, SliderDragPolicy.normalizedFractionForX(rawX = 50f, widthPx = 100f, edgePaddingPx = 10f), 0.0001f)
        assertEquals(1f, SliderDragPolicy.normalizedFractionForX(rawX = 90f, widthPx = 100f, edgePaddingPx = 10f), 0.0001f)
        assertEquals(1f, SliderDragPolicy.normalizedFractionForX(rawX = 150f, widthPx = 100f, edgePaddingPx = 10f), 0.0001f)
    }

    @Test
    fun normalizedFractionForX_handlesInvalidDimensionsAndExcessPaddingSafely() {
        assertEquals(0f, SliderDragPolicy.normalizedFractionForX(rawX = 50f, widthPx = 0f, edgePaddingPx = 10f), 0.0001f)
        assertEquals(0f, SliderDragPolicy.normalizedFractionForX(rawX = Float.NaN, widthPx = 100f, edgePaddingPx = 10f), 0.0001f)
        assertEquals(1f, SliderDragPolicy.normalizedFractionForX(rawX = 60f, widthPx = 100f, edgePaddingPx = 80f), 0.0001f)
    }

    @Test
    fun valueForX_mapsNegativeAndCustomRangesAccurately() {
        assertEquals(
            0f,
            SliderDragPolicy.valueForX(rawX = 50f, widthPx = 100f, edgePaddingPx = 0f, valueRange = -15f..15f),
            0.001f
        )
        assertEquals(
            -7.5f,
            SliderDragPolicy.valueForX(rawX = 25f, widthPx = 100f, edgePaddingPx = 0f, valueRange = -15f..15f),
            0.001f
        )
        assertEquals(
            3.0f,
            SliderDragPolicy.valueForX(rawX = 100f, widthPx = 100f, edgePaddingPx = 10f, valueRange = 0.25f..3.0f),
            0.001f
        )
    }

    @Test
    fun coerceSliderValue_clampsOutOfRangeAndNonFiniteInputs() {
        assertEquals(0.5f, SliderDragPolicy.coerceSliderValue(0.2f, 0.5f..12.0f), 0.0001f)
        assertEquals(12.0f, SliderDragPolicy.coerceSliderValue(20f, 0.5f..12.0f), 0.0001f)
        assertEquals(0.5f, SliderDragPolicy.coerceSliderValue(Float.NaN, 0.5f..12.0f), 0.0001f)
        assertEquals(0.5f, SliderDragPolicy.coerceSliderValue(Float.POSITIVE_INFINITY, 0.5f..12.0f), 0.0001f)
    }

    @Test
    fun hapticTickForNormalized_quantizesAcrossZeroToHundredPercent() {
        assertEquals(0, SliderDragPolicy.hapticTickForNormalized(-0.1f))
        assertEquals(50, SliderDragPolicy.hapticTickForNormalized(0.504f))
        assertEquals(100, SliderDragPolicy.hapticTickForNormalized(1.2f))
    }
}
