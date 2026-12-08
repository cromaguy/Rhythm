/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app

import androidx.compose.ui.graphics.toArgb
import chromahub.rhythm.app.shared.presentation.theme.dynamic.DOOM_THEME_VARIANTS
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmMonthDay
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeBlendMode
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeColorMutator
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeEffectTrigger
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeEffectType
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeGlitchAction
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeRegistry
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeSchedule
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeSelectionMode
import chromahub.rhythm.app.shared.presentation.theme.dynamic.isReactiveTakeoverActive
import chromahub.rhythm.app.ui.theme.getCustomColorScheme
import com.google.android.material.color.utilities.Hct
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.abs

class RhythmThemeEngineTest {

    @Test
    fun autoModeResolvesDoomAndYearWrapWinterCorrectly() {
        assertNull(
            RhythmThemeRegistry.resolveActiveState(
                today = LocalDate.of(2026, 12, 6),
                mode = RhythmThemeSelectionMode.AUTO,
                manualPackId = RhythmThemeRegistry.ID_DOOM,
                blendMode = RhythmThemeBlendMode.FULL_PALETTE,
                effectsEnabled = true
            )
        )

        assertNull(
            RhythmThemeRegistry.resolveActiveState(
                today = LocalDate.of(2026, 12, 9),
                mode = RhythmThemeSelectionMode.AUTO,
                manualPackId = RhythmThemeRegistry.ID_DOOM,
                blendMode = RhythmThemeBlendMode.FULL_PALETTE,
                effectsEnabled = true
            )
        )

        listOf(10, 11, 13, 14, 18, 22).forEach { day ->
            val idleState = RhythmThemeRegistry.resolveActiveState(
                today = LocalDate.of(2026, 12, day),
                mode = RhythmThemeSelectionMode.AUTO,
                manualPackId = RhythmThemeRegistry.ID_WINTER,
                blendMode = RhythmThemeBlendMode.FULL_PALETTE,
                effectsEnabled = true,
                isReactiveTakeoverActive = false
            )
            assertNotNull("Expected Doom on Dec $day", idleState)
            assertEquals(RhythmThemeRegistry.ID_DOOM, idleState?.pack?.id)
            assertEquals(RhythmThemeEffectType.DOOM_GLITCH, idleState?.pack?.effectType)
            assertFalse("Idle Doom should keep normal user theme", idleState?.isTakeoverActive == true)
            assertFalse(idleState?.isNewYearSparkleActive == true)

            val glitchState = RhythmThemeRegistry.resolveActiveState(
                today = LocalDate.of(2026, 12, day),
                mode = RhythmThemeSelectionMode.AUTO,
                manualPackId = RhythmThemeRegistry.ID_WINTER,
                blendMode = RhythmThemeBlendMode.FULL_PALETTE,
                effectsEnabled = true,
                isReactiveTakeoverActive = true
            )
            assertTrue("Active glitch should trigger green takeover", glitchState?.isTakeoverActive == true)
        }

        val christmasEve = RhythmThemeRegistry.resolveActiveState(
            today = LocalDate.of(2026, 12, 24),
            mode = RhythmThemeSelectionMode.AUTO,
            manualPackId = RhythmThemeRegistry.ID_DOOM,
            blendMode = RhythmThemeBlendMode.FULL_PALETTE,
            effectsEnabled = true,
            isReactiveTakeoverActive = false
        )
        assertEquals(RhythmThemeRegistry.ID_WINTER, christmasEve?.pack?.id)
        assertEquals(RhythmThemeEffectType.WINTER_SNOW_AND_SPARKLE, christmasEve?.pack?.effectType)
        assertTrue(christmasEve?.isTakeoverActive == true)
        assertFalse(christmasEve?.isNewYearSparkleActive == true)

        listOf(
            LocalDate.of(2026, 12, 31),
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 1, 2)
        ).forEach { date ->
            val newYearState = RhythmThemeRegistry.resolveActiveState(
                today = date,
                mode = RhythmThemeSelectionMode.AUTO,
                manualPackId = RhythmThemeRegistry.ID_DOOM,
                blendMode = RhythmThemeBlendMode.FULL_PALETTE,
                effectsEnabled = true
            )
            assertEquals(RhythmThemeRegistry.ID_WINTER, newYearState?.pack?.id)
            assertTrue("Expected New Year sparkles on $date", newYearState?.isNewYearSparkleActive == true)
        }

        val jan5 = RhythmThemeRegistry.resolveActiveState(
            today = LocalDate.of(2027, 1, 5),
            mode = RhythmThemeSelectionMode.AUTO,
            manualPackId = null,
            blendMode = RhythmThemeBlendMode.FULL_PALETTE,
            effectsEnabled = true
        )
        assertEquals(RhythmThemeRegistry.ID_WINTER, jan5?.pack?.id)
        assertFalse(jan5?.isNewYearSparkleActive == true)

        assertNull(
            RhythmThemeRegistry.resolveActiveState(
                today = LocalDate.of(2027, 1, 6),
                mode = RhythmThemeSelectionMode.AUTO,
                manualPackId = null,
                blendMode = RhythmThemeBlendMode.FULL_PALETTE,
                effectsEnabled = true
            )
        )
    }

    @Test
    fun manualAndOffModesRespectOverridesAndFallbacks() {
        val offDate = LocalDate.of(2026, 12, 18)
        assertNull(
            RhythmThemeRegistry.resolveActiveState(
                today = offDate,
                mode = RhythmThemeSelectionMode.OFF,
                manualPackId = RhythmThemeRegistry.ID_DOOM,
                blendMode = RhythmThemeBlendMode.FULL_PALETTE,
                effectsEnabled = true
            )
        )

        val manualWinter = RhythmThemeRegistry.resolveActiveState(
            today = LocalDate.of(2026, 6, 15),
            mode = RhythmThemeSelectionMode.MANUAL,
            manualPackId = RhythmThemeRegistry.ID_WINTER,
            blendMode = RhythmThemeBlendMode.TINT_EXISTING,
            effectsEnabled = false
        )
        assertEquals(RhythmThemeRegistry.ID_WINTER, manualWinter?.pack?.id)
        assertEquals(RhythmThemeBlendMode.TINT_EXISTING, manualWinter?.blendMode)
        assertFalse(manualWinter?.effectsEnabled == true)
        assertTrue(manualWinter?.isTakeoverActive == true)

        val fallback = RhythmThemeRegistry.resolvePack(
            today = LocalDate.of(2026, 6, 15),
            mode = RhythmThemeSelectionMode.MANUAL,
            manualPackId = "non_existent_pack"
        )
        assertEquals(RhythmThemeRegistry.ID_DOOM, fallback?.id)
    }

    @Test
    fun doomPlaybackActionGlitchRespectsArmingProbabilityAndCooldown() {
        try {
            RhythmThemeEffectTrigger.setDoomArmed(false)
            assertFalse(
                RhythmThemeEffectTrigger.onPlaybackAction(
                    action = RhythmThemeGlitchAction.SKIP_NEXT,
                    randomRoll = 0.0f,
                    nowMs = 10_000L
                )
            )

            RhythmThemeEffectTrigger.setDoomArmed(true)
            RhythmThemeEffectTrigger.setDoomTakeoverActive(false)

            assertFalse(
                RhythmThemeEffectTrigger.onPlaybackAction(
                    action = RhythmThemeGlitchAction.SKIP_NEXT,
                    randomRoll = 0.95f,
                    nowMs = 20_000L
                )
            )

            assertTrue(
                RhythmThemeEffectTrigger.onPlaybackAction(
                    action = RhythmThemeGlitchAction.SKIP_NEXT,
                    randomRoll = 0.05f,
                    nowMs = 20_500L
                )
            )

            assertFalse(
                RhythmThemeEffectTrigger.onPlaybackAction(
                    action = RhythmThemeGlitchAction.PLAY_PAUSE,
                    randomRoll = 0.0f,
                    nowMs = 21_500L
                )
            )

            val doomTickBefore = RhythmThemeEffectTrigger.doomGlitchTick.value
            val navTickBefore = RhythmThemeEffectTrigger.navGlitchTick.value

            assertTrue(
                RhythmThemeEffectTrigger.onPlaybackAction(
                    action = RhythmThemeGlitchAction.PLAY_PAUSE,
                    randomRoll = 0.05f,
                    modeRoll = 0.95f,
                    nowMs = 26_000L
                )
            )
            assertEquals(doomTickBefore, RhythmThemeEffectTrigger.doomGlitchTick.value)
            assertEquals(navTickBefore + 1, RhythmThemeEffectTrigger.navGlitchTick.value)

            assertTrue(
                RhythmThemeEffectTrigger.onPlaybackAction(
                    action = RhythmThemeGlitchAction.PLAY_PAUSE,
                    randomRoll = 0.05f,
                    modeRoll = 0.0f,
                    nowMs = 31_000L
                )
            )
            assertEquals(doomTickBefore + 1, RhythmThemeEffectTrigger.doomGlitchTick.value)
            assertEquals(navTickBefore + 1, RhythmThemeEffectTrigger.navGlitchTick.value)

            assertTrue(
                RhythmThemeEffectTrigger.onPlaybackAction(
                    action = RhythmThemeGlitchAction.UI_NAVIGATION,
                    randomRoll = 0.05f,
                    modeRoll = 0.0f,
                    nowMs = 36_000L
                )
            )
            assertEquals(doomTickBefore + 2, RhythmThemeEffectTrigger.doomGlitchTick.value)
            assertEquals(navTickBefore + 1, RhythmThemeEffectTrigger.navGlitchTick.value)

            assertTrue(
                RhythmThemeEffectTrigger.onPlaybackAction(
                    action = RhythmThemeGlitchAction.UI_NAVIGATION,
                    randomRoll = 0.05f,
                    modeRoll = 0.95f,
                    nowMs = 41_000L
                )
            )
            assertEquals(doomTickBefore + 2, RhythmThemeEffectTrigger.doomGlitchTick.value)
            assertEquals(navTickBefore + 2, RhythmThemeEffectTrigger.navGlitchTick.value)
        } finally {
            RhythmThemeEffectTrigger.setDoomArmed(false)
            RhythmThemeEffectTrigger.setDoomTakeoverActive(false)
        }
    }

    @Test
    fun doomThemeVariantsRotateWithoutImmediateRepeatAndStayInGreenHueSpectrum() {
        val baseDark = getCustomColorScheme("Default", darkTheme = true, themeIntensity = "STANDARD")
        val initial = RhythmThemeEffectTrigger.activeDoomVariantIndex.value
        val next = RhythmThemeEffectTrigger.advanceDoomVariant(kotlin.random.Random(42))
        assertNotEquals(initial, next)

        DOOM_THEME_VARIANTS.forEach { variant ->
            val scheme = RhythmThemeColorMutator.applyThemePack(
                baseScheme = baseDark,
                pack = RhythmThemeRegistry.DOOM.copy(
                    seedColor = variant.seedColor,
                    paletteStyle = variant.paletteStyle,
                    tintStrength = variant.tintStrength
                ),
                blendMode = RhythmThemeBlendMode.FULL_PALETTE,
                darkTheme = true,
                themeIntensity = "STANDARD"
            )
            val hue = Hct.fromInt(scheme.primary.toArgb()).hue
            assertTrue("Expected green-spectrum hue for Doom variant $variant, got $hue", hue in 105.0..185.0)
        }
    }

    @Test
    fun yearWrapScheduleHandlesSingleDayAndCrossYearRanges() {
        val singleDay = RhythmThemeSchedule(RhythmMonthDay(12, 25), RhythmMonthDay(12, 25))
        assertTrue(singleDay.matches(LocalDate.of(2026, 12, 25)))
        assertFalse(singleDay.matches(LocalDate.of(2026, 12, 24)))
        assertFalse(singleDay.matches(LocalDate.of(2026, 12, 26)))

        val wrap = RhythmThemeSchedule(RhythmMonthDay(12, 23), RhythmMonthDay(1, 5))
        assertTrue(wrap.matches(LocalDate.of(2026, 12, 23)))
        assertTrue(wrap.matches(LocalDate.of(2026, 12, 31)))
        assertTrue(wrap.matches(LocalDate.of(2027, 1, 1)))
        assertTrue(wrap.matches(LocalDate.of(2027, 1, 5)))
        assertFalse(wrap.matches(LocalDate.of(2026, 12, 22)))
        assertFalse(wrap.matches(LocalDate.of(2027, 1, 6)))
    }

    @Test
    fun colorMutatorSupportsFullPaletteAndHuePreservingTint() {
        val baseDark = getCustomColorScheme("Default", darkTheme = true, themeIntensity = "STANDARD")

        val doomFull = RhythmThemeColorMutator.applyThemePack(
            baseScheme = baseDark,
            pack = RhythmThemeRegistry.DOOM,
            blendMode = RhythmThemeBlendMode.FULL_PALETTE,
            darkTheme = true,
            themeIntensity = "STANDARD"
        )
        assertNotEquals(baseDark.primary.toArgb(), doomFull.primary.toArgb())
        val doomHue = Hct.fromInt(doomFull.primary.toArgb()).hue
        assertTrue("Expected green hue range for Doom, got $doomHue", doomHue in 115.0..175.0)

        val winterFull = RhythmThemeColorMutator.applyThemePack(
            baseScheme = baseDark,
            pack = RhythmThemeRegistry.WINTER,
            blendMode = RhythmThemeBlendMode.FULL_PALETTE,
            darkTheme = true,
            themeIntensity = "STANDARD"
        )
        val winterHue = Hct.fromInt(winterFull.primary.toArgb()).hue
        assertTrue("Expected cool frost hue range for Winter, got $winterHue", winterHue in 195.0..260.0)

        val tinted = RhythmThemeColorMutator.applyThemePack(
            baseScheme = baseDark,
            pack = RhythmThemeRegistry.DOOM,
            blendMode = RhythmThemeBlendMode.TINT_EXISTING,
            darkTheme = true,
            themeIntensity = "STANDARD"
        )
        assertNotEquals(baseDark.primary.toArgb(), tinted.primary.toArgb())
        assertEquals(baseDark.error.toArgb(), tinted.error.toArgb())
        assertEquals(baseDark.onError.toArgb(), tinted.onError.toArgb())

        val basePrimaryTone = Hct.fromInt(baseDark.primary.toArgb()).tone
        val tintedPrimaryTone = Hct.fromInt(tinted.primary.toArgb()).tone
        assertTrue(
            "Expected HCT tone to remain preserved within gamut rounding",
            abs(basePrimaryTone - tintedPrimaryTone) <= 2.0
        )
    }

    @Test
    fun nextUpcomingPackReturnsDoomBeforeDec14() {
        val upcoming = RhythmThemeRegistry.findNextUpcomingPack(LocalDate.of(2026, 12, 6))
        assertEquals(RhythmThemeRegistry.ID_DOOM, upcoming?.id)
    }

    @Test
    fun reactiveTakeoverHelperOnlyOverridesPlayerDuringActiveReactiveBurst() {
        val nullTheme: chromahub.rhythm.app.shared.presentation.theme.dynamic.ActiveRhythmTheme? = null
        assertFalse(nullTheme.isReactiveTakeoverActive())

        val doomIdle = RhythmThemeRegistry.resolveActiveState(
            today = LocalDate.of(2026, 12, 18),
            mode = RhythmThemeSelectionMode.AUTO,
            manualPackId = null,
            blendMode = RhythmThemeBlendMode.FULL_PALETTE,
            effectsEnabled = true,
            isReactiveTakeoverActive = false
        )
        assertFalse(doomIdle.isReactiveTakeoverActive())

        val doomBurst = RhythmThemeRegistry.resolveActiveState(
            today = LocalDate.of(2026, 12, 18),
            mode = RhythmThemeSelectionMode.AUTO,
            manualPackId = null,
            blendMode = RhythmThemeBlendMode.FULL_PALETTE,
            effectsEnabled = true,
            isReactiveTakeoverActive = true
        )
        assertTrue(doomBurst.isReactiveTakeoverActive())

        val winterActive = RhythmThemeRegistry.resolveActiveState(
            today = LocalDate.of(2026, 12, 25),
            mode = RhythmThemeSelectionMode.AUTO,
            manualPackId = null,
            blendMode = RhythmThemeBlendMode.FULL_PALETTE,
            effectsEnabled = true,
            isReactiveTakeoverActive = true
        )
        assertFalse(winterActive.isReactiveTakeoverActive())
    }
}
