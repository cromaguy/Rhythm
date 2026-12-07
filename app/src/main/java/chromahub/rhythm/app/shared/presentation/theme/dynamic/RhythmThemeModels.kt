/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.theme.dynamic

import androidx.annotation.StringRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import kotlin.random.Random

/**
 * Controls how Rhythm Themes selects an active seasonal/event theme pack.
 */
enum class RhythmThemeSelectionMode {
    AUTO,
    MANUAL,
    OFF;

    companion object {
        fun fromStorage(raw: String?): RhythmThemeSelectionMode {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AUTO
        }
    }
}

/**
 * Controls how an active dynamic theme pack modifies the Material 3 ColorScheme.
 */
enum class RhythmThemeBlendMode {
    /** Replaces the color seed with the pack's dedicated Material 3 palette. */
    FULL_PALETTE,
    /** Shifts the user's active Album Art / Monet / Preset palette toward the pack's hue. */
    TINT_EXISTING;

    companion object {
        fun fromStorage(raw: String?): RhythmThemeBlendMode {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FULL_PALETTE
        }
    }
}

/**
 * Visual ambient overlay effect associated with a theme pack.
 */
enum class RhythmThemeEffectType {
    NONE,
    DOOM_GLITCH,
    WINTER_SNOW_AND_SPARKLE
}

/**
 * User/playback actions that can randomly trigger a transient reactive glitch when Doom is active.
 */
enum class RhythmThemeGlitchAction(val probability: Float) {
    SKIP_NEXT(0.32f),
    SKIP_PREVIOUS(0.32f),
    PLAY_TRACK(0.30f),
    PLAY_PAUSE(0.22f),
    SHUFFLE(0.24f),
    REPEAT(0.24f),
    UI_NAVIGATION(0.22f)
}

/**
 * Curated tonal variants picked randomly whenever Doom appears so each green takeover looks distinct.
 */
data class RhythmDoomThemeVariant(
    val seedColor: Color,
    val paletteStyle: String,
    val tintStrength: Float
)

val DOOM_THEME_VARIANTS: List<RhythmDoomThemeVariant> = listOf(
    RhythmDoomThemeVariant(Color(0xFF00C853), "VIBRANT", 0.50f),
    RhythmDoomThemeVariant(Color(0xFF64DD17), "FIDELITY", 0.54f),
    RhythmDoomThemeVariant(Color(0xFF00E676), "TONAL_SPOT", 0.46f),
    RhythmDoomThemeVariant(Color(0xFF1DE9B6), "VIBRANT", 0.48f),
    RhythmDoomThemeVariant(Color(0xFF2E7D32), "CONTENT", 0.56f)
)

/**
 * Calendar month-day pair (1-indexed month 1..12, day 1..31).
 */
data class RhythmMonthDay(
    val month: Int,
    val day: Int
) {
    init {
        require(month in 1..12) { "Month must be 1..12, got $month" }
        require(day in 1..31) { "Day must be 1..31, got $day" }
    }

    internal fun sortKey(): Int = month * 100 + day
}

/**
 * Inclusive calendar date range supporting ranges that cross year boundaries (e.g. Dec 23 -> Jan 5).
 */
data class RhythmThemeSchedule(
    val start: RhythmMonthDay,
    val end: RhythmMonthDay
) {
    fun matches(date: LocalDate): Boolean {
        val current = date.monthValue * 100 + date.dayOfMonth
        val startKey = start.sortKey()
        val endKey = end.sortKey()
        return if (startKey <= endKey) {
            current in startKey..endKey
        } else {
            current >= startKey || current <= endKey
        }
    }
}

/**
 * Reserved extension hook for future launch text / audio dialogue lines.
 */
data class RhythmLaunchDialogue(
    val lines: List<String> = emptyList(),
    val audioAssetPath: String? = null
)

/**
 * Definition of a seasonal or event theme pack in Rhythm Themes.
 */
data class RhythmThemePack(
    val id: String,
    @StringRes val titleRes: Int,
    val priority: Int,
    val schedule: RhythmThemeSchedule,
    val sparkleWindow: RhythmThemeSchedule? = null,
    val seedColor: Color,
    val paletteStyle: String = "VIBRANT",
    val tintStrength: Float = 0.44f,
    val defaultBlendMode: RhythmThemeBlendMode = RhythmThemeBlendMode.FULL_PALETTE,
    val effectType: RhythmThemeEffectType = RhythmThemeEffectType.NONE,
    val isReactiveTakeover: Boolean = false,
    val scheduleLabel: String = "",
    val launchDialogue: RhythmLaunchDialogue? = null
)

/**
 * Resolved active Rhythm Theme state exposed to Compose via [LocalRhythmDynamicTheme].
 */
data class ActiveRhythmTheme(
    val pack: RhythmThemePack,
    val blendMode: RhythmThemeBlendMode,
    val effectsEnabled: Boolean,
    val isTakeoverActive: Boolean,
    val isNewYearSparkleActive: Boolean = false
)

/**
 * Returns `true` only while a reactive pack (such as Doom) is actively overriding the palette,
 * allowing player UI to temporarily suspend artwork-only or monochrome overrides.
 */
fun ActiveRhythmTheme?.isReactiveTakeoverActive(): Boolean {
    return this != null && isTakeoverActive && pack.isReactiveTakeover
}

val LocalRhythmDynamicTheme = staticCompositionLocalOf<ActiveRhythmTheme?> { null }

/**
 * Coordinates transient reactive glitches, green takeover state, and manual effect previews.
 */
object RhythmThemeEffectTrigger {
    private const val ACTION_COOLDOWN_MS = 3_800L

    /** Chance a triggered glitch escalates to a full green takeover instead of a glitch-only flicker. */
    private const val FULL_TAKEOVER_CHANCE = 0.45f

    private val _previewTick = MutableStateFlow(0)
    val previewTick: StateFlow<Int> = _previewTick.asStateFlow()

    private val _doomGlitchTick = MutableStateFlow(0)
    val doomGlitchTick: StateFlow<Int> = _doomGlitchTick.asStateFlow()

    private val _navGlitchTick = MutableStateFlow(0)
    val navGlitchTick: StateFlow<Int> = _navGlitchTick.asStateFlow()

    private val _isDoomTakeoverActive = MutableStateFlow(false)
    val isDoomTakeoverActive: StateFlow<Boolean> = _isDoomTakeoverActive.asStateFlow()

    private val _activeDoomVariantIndex = MutableStateFlow(0)
    val activeDoomVariantIndex: StateFlow<Int> = _activeDoomVariantIndex.asStateFlow()

    @Volatile
    private var isDoomArmed: Boolean = false

    @Volatile
    private var lastActionGlitchTimeMs: Long = 0L

    fun setDoomArmed(armed: Boolean) {
        isDoomArmed = armed
        if (!armed) {
            _isDoomTakeoverActive.value = false
        }
    }

    fun setDoomTakeoverActive(active: Boolean) {
        _isDoomTakeoverActive.value = active
    }

    /**
     * Picks a randomized Doom green variant index (avoiding back-to-back repeats when possible).
     */
    fun advanceDoomVariant(randomSource: Random = Random): Int {
        val count = DOOM_THEME_VARIANTS.size
        if (count <= 1) return 0
        val current = _activeDoomVariantIndex.value
        val step = randomSource.nextInt(1, count)
        val next = (current + step) % count
        _activeDoomVariantIndex.value = next
        return next
    }

    fun currentDoomVariant(): RhythmDoomThemeVariant {
        return DOOM_THEME_VARIANTS[_activeDoomVariantIndex.value.coerceIn(DOOM_THEME_VARIANTS.indices)]
    }

    fun triggerPreviewBurst() {
        _previewTick.value = _previewTick.value + 1
    }

    /**
     * Randomly fires a Doom burst for any [action], then independently picks a full green takeover
     * or a sound-and-glitch-only flicker, so neither is tied to the action type.
     */
    fun onPlaybackAction(
        action: RhythmThemeGlitchAction,
        randomRoll: Float = Random.nextFloat(),
        modeRoll: Float = Random.nextFloat(),
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!isDoomArmed || _isDoomTakeoverActive.value) return false
        if (nowMs - lastActionGlitchTimeMs < ACTION_COOLDOWN_MS) return false
        if (randomRoll >= action.probability) return false

        lastActionGlitchTimeMs = nowMs
        if (modeRoll < FULL_TAKEOVER_CHANCE) {
            _doomGlitchTick.value = _doomGlitchTick.value + 1
        } else {
            _navGlitchTick.value = _navGlitchTick.value + 1
        }
        return true
    }
}
