/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.performance

/**
 * Pure policy resolving Lite Mode ("Battery Saver") overrides across audio DSP offload,
 * haptic feedback, GPU visuals/animations, artwork resolution, and background network/preload work.
 */
object LiteModePolicy {
    const val MODE_AUTO = "auto"
    const val MODE_MANUAL = "manual"
    const val LITE_PRELOAD_LIMIT = 0
    const val MAX_PRELOAD_LIMIT = 5

    data class ManualOverrides(
        val disableHaptics: Boolean = true,
        val enforceAudioOffload: Boolean = true,
        val disableMarquee: Boolean = true,
        val disableLosslessArtwork: Boolean = true,
        val disableAutoFetchArtwork: Boolean = true,
        val disableVisualEffects: Boolean = true,
        val limitBackgroundNetwork: Boolean = true
    )

    data class EffectiveState(
        val isActive: Boolean = false,
        val isAutoMode: Boolean = false,
        val disableHaptics: Boolean = false,
        val enforceAudioOffload: Boolean = false,
        val disableMarquee: Boolean = false,
        val disableLosslessArtwork: Boolean = false,
        val disableAutoFetchArtwork: Boolean = false,
        val disableVisualEffects: Boolean = false,
        val limitBackgroundNetwork: Boolean = false
    ) {
        val allowsHeavyVisuals: Boolean get() = !disableVisualEffects
        val allowsBackgroundMediaNetwork: Boolean get() = !limitBackgroundNetwork
        val allowsDynamicThemeEffects: Boolean get() = !isActive && !disableVisualEffects
    }

    fun normalizeMode(rawMode: String?): String {
        return if (rawMode.equals(MODE_MANUAL, ignoreCase = true)) MODE_MANUAL else MODE_AUTO
    }

    fun resolveEffectiveState(
        enabled: Boolean,
        mode: String?,
        manualOverrides: ManualOverrides = ManualOverrides()
    ): EffectiveState {
        if (!enabled) {
            return EffectiveState()
        }
        val normalized = normalizeMode(mode)
        val isAuto = normalized == MODE_AUTO
        return EffectiveState(
            isActive = true,
            isAutoMode = isAuto,
            disableHaptics = isAuto || manualOverrides.disableHaptics,
            enforceAudioOffload = isAuto || manualOverrides.enforceAudioOffload,
            disableMarquee = isAuto || manualOverrides.disableMarquee,
            disableLosslessArtwork = isAuto || manualOverrides.disableLosslessArtwork,
            disableAutoFetchArtwork = isAuto || manualOverrides.disableAutoFetchArtwork,
            disableVisualEffects = isAuto || manualOverrides.disableVisualEffects,
            limitBackgroundNetwork = isAuto || manualOverrides.limitBackgroundNetwork
        )
    }

    fun resolveUiHapticsEnabled(
        baseHapticsEnabled: Boolean,
        state: EffectiveState
    ): Boolean = baseHapticsEnabled && !state.disableHaptics

    fun resolveMusicHapticsActive(
        baseMusicHapticsEnabled: Boolean,
        isBitPerfectRouting: Boolean,
        state: EffectiveState
    ): Boolean = baseMusicHapticsEnabled && !isBitPerfectRouting && !state.disableHaptics

    fun resolveAudioOffloadActive(
        baseOffloadEnabled: Boolean,
        isBitPerfectRouting: Boolean = false,
        state: EffectiveState
    ): Boolean = !isBitPerfectRouting && (baseOffloadEnabled || state.enforceAudioOffload)

    fun shouldBypassAudioProcessing(
        isBitPerfectRouting: Boolean,
        state: EffectiveState
    ): Boolean = isBitPerfectRouting || state.enforceAudioOffload

    fun resolveMarqueeActive(
        baseMarqueeEnabled: Boolean,
        state: EffectiveState
    ): Boolean = baseMarqueeEnabled && !state.disableMarquee

    fun resolveLosslessArtworkActive(
        baseLosslessArtwork: Boolean,
        state: EffectiveState
    ): Boolean = baseLosslessArtwork && !state.disableLosslessArtwork

    fun resolveAutoFetchArtworkActive(
        integrationsEnabled: Boolean,
        baseAutoFetchArtwork: Boolean,
        state: EffectiveState
    ): Boolean = integrationsEnabled && baseAutoFetchArtwork && !state.disableAutoFetchArtwork

    fun resolveVisualFeatureActive(
        baseFeatureEnabled: Boolean,
        state: EffectiveState
    ): Boolean = baseFeatureEnabled && state.allowsHeavyVisuals

    fun resolveBackgroundNetworkFeatureActive(
        integrationsEnabled: Boolean,
        baseFeatureEnabled: Boolean,
        state: EffectiveState
    ): Boolean = integrationsEnabled && baseFeatureEnabled && state.allowsBackgroundMediaNetwork

    fun resolveAppleCanvasActive(
        integrationsEnabled: Boolean,
        appleCanvasEnabled: Boolean,
        state: EffectiveState
    ): Boolean = integrationsEnabled &&
        appleCanvasEnabled &&
        state.allowsHeavyVisuals &&
        state.allowsBackgroundMediaNetwork

    fun resolveStatusBarTickerEnabled(
        baseTickerEnabled: Boolean,
        state: EffectiveState
    ): Boolean = baseTickerEnabled && state.allowsBackgroundMediaNetwork

    fun resolveEffectivePreloadLimit(
        configuredPreloadLimit: Int,
        state: EffectiveState
    ): Int = if (state.limitBackgroundNetwork) {
        LITE_PRELOAD_LIMIT
    } else {
        configuredPreloadLimit.coerceIn(0, MAX_PRELOAD_LIMIT)
    }
}
