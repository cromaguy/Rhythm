/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.presentation.screens.onboarding

/**
 * How much of the optional setup the user asked for.
 *
 * - [EXPRESS]: core setup + hearing safety only. Everything else is available from Settings.
 * - [GUIDED]: core setup + only the topics that the current settings/library say are still undecided.
 * - [COMPLETE]: the full, explicit tour (previous behaviour) for users who want it.
 */
enum class TourPath {
    EXPRESS,
    GUIDED,
    COMPLETE;

    companion object {
        fun fromStorage(raw: String?): TourPath? = entries.firstOrNull { it.name == raw }
    }
}

/** What the user listens on. Only used to decide whether AutoEQ is worth asking about. */
enum class ListeningOutput {
    UNKNOWN,
    HEADPHONES,
    SPEAKER;

    companion object {
        fun fromStorage(raw: String?): ListeningOutput =
            entries.firstOrNull { it.name == raw } ?: UNKNOWN
    }
}

/**
 * Answers collected on the single "profile" screen. They are persisted so a resumed tour keeps
 * the same shape, and they are applied to the corresponding settings where that is harmless
 * (lyrics visibility) or purely additive (widgets / backup gating).
 */
data class TourAnswers(
    val output: ListeningOutput = ListeningOutput.UNKNOWN,
    val wantsLyrics: Boolean? = null,
    val wantsWidgets: Boolean? = null,
    val wantsBackup: Boolean? = null
) {
    val isComplete: Boolean
        get() = output != ListeningOutput.UNKNOWN &&
            wantsLyrics != null &&
            wantsWidgets != null &&
            wantsBackup != null

    companion object {
        fun fromStorage(
            output: String?,
            lyrics: String?,
            widgets: String?,
            backup: String?
        ): TourAnswers = TourAnswers(
            output = ListeningOutput.fromStorage(output),
            wantsLyrics = parseTriState(lyrics),
            wantsWidgets = parseTriState(widgets),
            wantsBackup = parseTriState(backup)
        )
    }
}

/** Tri-state answers are stored as strings so that "not asked" stays distinguishable from "no". */
fun parseTriState(raw: String?): Boolean? = when (raw) {
    TRI_STATE_YES -> true
    TRI_STATE_NO -> false
    else -> null
}

fun triStateToString(value: Boolean?): String = when (value) {
    true -> TRI_STATE_YES
    false -> TRI_STATE_NO
    null -> TRI_STATE_UNSET
}

const val TRI_STATE_YES = "YES"
const val TRI_STATE_NO = "NO"
const val TRI_STATE_UNSET = "UNSET"

/** A snapshot of everything the planner is allowed to look at. Deliberately Android-free. */
data class TourSignals(
    val appMode: String,
    val permissionsGranted: Boolean,
    val scanCompleted: Boolean,
    val songCount: Int,
    val tracksWithMultipleArtists: Int,
    val widgetsPlaced: Int,
    val autoEqProfileBlank: Boolean,
    val useSystemVolume: Boolean,
    val gaplessPlayback: Boolean,
    val stopPlaybackOnZeroVolume: Boolean,
    val colorSource: String,
    val playerSwipeDismiss: Boolean,
    val playerSwipeTracks: Boolean,
    val miniPlayerSwipeGestures: Boolean,
    val artworkDoubleTap: Boolean,
    val hapticFeedbackEnabled: Boolean,
    val artistSeparatorEnabled: Boolean,
    val autoBackupEnabled: Boolean,
    val updatesEnabled: Boolean,
    val updateChannel: String
) {
    val isLocal: Boolean get() = appMode != "STREAMING"

    companion object {
        const val STREAMING = "STREAMING"
    }
}

/** Broad grouping used for progress labelling and for the finish screen checklist. */
enum class TourAct {
    CORE,
    FIT,
    OPTIONAL
}

/** COMPACT screens show the 1-3 meaningful controls; FULL screens mirror the Settings page. */
enum class StepVariant {
    COMPACT,
    FULL
}

data class TourStepSpec(
    val step: OnboardingStep,
    val act: TourAct,
    val variant: StepVariant = StepVariant.COMPACT,
    /** Why this step was included - only used for logging and tests, never shown to the user. */
    val reason: String = ""
) {
    val isOptional: Boolean get() = act != TourAct.CORE
}

/**
 * Pure planner that turns "what is already configured" into "what is worth asking now".
 *
 * Order is canonical regardless of the path so that Back/Next never jump around, and
 * [resolve] keeps a restored/resumed step valid even when the plan shrinks.
 */
object TourPlanBuilder {

    /**
     * Canonical order. Used only to compare "is this step before or after that one" when a
     * persisted or current step is no longer part of a freshly built plan.
     */
    private val canonicalOrder: List<OnboardingStep> = listOf(
        OnboardingStep.APP_MODE_CHOICE,
        OnboardingStep.STREAMING_SERVICE_CHOICE,
        OnboardingStep.STREAMING_SETUP,
        OnboardingStep.PERMISSIONS,
        OnboardingStep.MEDIA_SCAN,
        OnboardingStep.FULL_TOUR_PROMPT,
        OnboardingStep.RHYTHM_GUARD,
        OnboardingStep.PROFILE,
        OnboardingStep.AUDIO_PLAYBACK,
        OnboardingStep.THEMING,
        OnboardingStep.PLAYER_THEME_CHOICE,
        OnboardingStep.GESTURES,
        OnboardingStep.LIBRARY_SETUP,
        OnboardingStep.WIDGETS,
        OnboardingStep.INTEGRATIONS,
        OnboardingStep.UPDATER,
        OnboardingStep.BACKUP_RESTORE,
        OnboardingStep.RHYTHM_STATS,
        OnboardingStep.SETUP_FINISHED,
        OnboardingStep.COMPLETE
    )

    fun build(
        path: TourPath,
        answers: TourAnswers,
        signals: TourSignals
    ): List<TourStepSpec> {
        val steps = mutableListOf<TourStepSpec>()

        fun add(
            step: OnboardingStep,
            act: TourAct = TourAct.CORE,
            variant: StepVariant = StepVariant.COMPACT,
            reason: String = ""
        ) {
            if (steps.none { it.step == step }) {
                steps += TourStepSpec(step, act, variant, reason)
            }
        }

        add(OnboardingStep.APP_MODE_CHOICE)
        if (!signals.isLocal) {
            add(OnboardingStep.STREAMING_SERVICE_CHOICE)
            add(OnboardingStep.STREAMING_SETUP)
        }
        if (signals.isLocal && !signals.permissionsGranted) {
            add(OnboardingStep.PERMISSIONS)
        }
        if (signals.isLocal && (!signals.scanCompleted || signals.songCount == 0)) {
            add(OnboardingStep.MEDIA_SCAN)
        }
        add(OnboardingStep.FULL_TOUR_PROMPT)
        // Hearing safety is never optional.
        add(OnboardingStep.RHYTHM_GUARD)

        when (path) {
            TourPath.EXPRESS -> Unit

            TourPath.GUIDED -> {
                add(
                    OnboardingStep.PROFILE,
                    TourAct.FIT,
                    reason = "single personalisation screen"
                )
                if (audioNeedsAttention(answers, signals)) {
                    add(
                        OnboardingStep.AUDIO_PLAYBACK,
                        TourAct.FIT,
                        reason = audioReason(answers, signals)
                    )
                }
                if (lookNeedsAttention(signals)) {
                    add(
                        OnboardingStep.THEMING,
                        TourAct.FIT,
                        reason = "colour source never chosen"
                    )
                }
                if (libraryNeedsAttention(signals)) {
                    add(
                        OnboardingStep.LIBRARY_SETUP,
                        TourAct.FIT,
                        reason = "${signals.tracksWithMultipleArtists} tracks with multiple artists"
                    )
                }
                if (gesturesNeedAttention(signals)) {
                    add(
                        OnboardingStep.GESTURES,
                        TourAct.FIT,
                        reason = "gestures or haptics differ from defaults"
                    )
                }
                // An explicit "not now" wins even when a widget is already on the launcher.
                if (answers.wantsWidgets != false &&
                    (signals.widgetsPlaced > 0 || answers.wantsWidgets == true)
                ) {
                    add(
                        OnboardingStep.WIDGETS,
                        TourAct.OPTIONAL,
                        reason = "widget already placed or requested"
                    )
                }
                if (updatesNeedAttention(signals)) {
                    add(
                        OnboardingStep.UPDATER,
                        TourAct.OPTIONAL,
                        reason = "updates paused or non-default channel"
                    )
                }
                if (backupNeedsAttention(answers, signals)) {
                    add(
                        OnboardingStep.BACKUP_RESTORE,
                        TourAct.OPTIONAL,
                        reason = "auto backup disabled"
                    )
                }
            }

            TourPath.COMPLETE -> {
                add(OnboardingStep.AUDIO_PLAYBACK, TourAct.FIT, StepVariant.FULL, "full tour")
                add(OnboardingStep.THEMING, TourAct.FIT, StepVariant.FULL, "full tour")
                add(
                    OnboardingStep.PLAYER_THEME_CHOICE,
                    TourAct.FIT,
                    StepVariant.FULL,
                    "full tour"
                )
                add(OnboardingStep.GESTURES, TourAct.FIT, StepVariant.FULL, "full tour")
                if (signals.isLocal) {
                    add(OnboardingStep.LIBRARY_SETUP, TourAct.FIT, StepVariant.FULL, "full tour")
                }
                add(OnboardingStep.WIDGETS, TourAct.OPTIONAL, StepVariant.FULL, "full tour")
                add(OnboardingStep.INTEGRATIONS, TourAct.OPTIONAL, StepVariant.FULL, "full tour")
                add(OnboardingStep.UPDATER, TourAct.OPTIONAL, StepVariant.FULL, "full tour")
                if (signals.isLocal) {
                    add(
                        OnboardingStep.BACKUP_RESTORE,
                        TourAct.OPTIONAL,
                        StepVariant.FULL,
                        "full tour"
                    )
                }
                add(OnboardingStep.RHYTHM_STATS, TourAct.OPTIONAL, StepVariant.FULL, "full tour")
            }
        }

        add(OnboardingStep.SETUP_FINISHED, TourAct.CORE, reason = "completion")
        return steps
    }

    /** First step after the path chooser: hearing safety is part of every path. */
    fun firstStepAfterPrompt(): OnboardingStep = OnboardingStep.RHYTHM_GUARD

    fun isInPlan(plan: List<TourStepSpec>, step: OnboardingStep): Boolean =
        plan.any { it.step == step }

    fun indexOf(plan: List<TourStepSpec>, step: OnboardingStep): Int =
        plan.indexOfFirst { it.step == step }

    /**
     * Next step in the plan. If [current] is no longer in the plan (mode change, path change,
     * resumed stale step) the nearest following canonical step is used so we never get stuck.
     */
    fun next(plan: List<TourStepSpec>, current: OnboardingStep): OnboardingStep? {
        val index = indexOf(plan, current)
        if (index >= 0) return plan.getOrNull(index + 1)?.step
        return resolve(plan, current)
    }

    /** Previous step in the plan, or null when [current] is the first page. */
    fun previous(plan: List<TourStepSpec>, current: OnboardingStep): OnboardingStep? {
        val index = indexOf(plan, current)
        if (index >= 0) return plan.getOrNull(index - 1)?.step
        val currentOrder = canonicalOrder.indexOf(current)
        return plan.lastOrNull { canonicalOrder.indexOf(it.step) < currentOrder }?.step
    }

    /**
     * Nearest step that actually exists in [plan]. Used for resume and for stale current steps.
     * Falls back to the first page, then to SETUP_FINISHED for an empty plan.
     */
    fun resolve(plan: List<TourStepSpec>, step: OnboardingStep): OnboardingStep =
        resolveStep(plan.map { it.step }, step)

    /** Same as [resolve] but for a plan already reduced to steps (used by the pager). */
    fun resolveStep(steps: List<OnboardingStep>, step: OnboardingStep): OnboardingStep {
        if (steps.isEmpty()) return OnboardingStep.SETUP_FINISHED
        if (step in steps) return step
        val order = canonicalOrder.indexOf(step)
        if (order < 0) return steps.first()
        return steps.firstOrNull { canonicalOrder.indexOf(it) >= order } ?: steps.last()
    }

    /** True once the user reached the completion page of the plan. */
    fun isLast(plan: List<TourStepSpec>, step: OnboardingStep): Boolean =
        plan.lastOrNull()?.step == step

    private fun audioNeedsAttention(answers: TourAnswers, signals: TourSignals): Boolean =
        answers.output == ListeningOutput.HEADPHONES ||
            answers.wantsLyrics == true ||
            signals.autoEqProfileBlank ||
            !signals.useSystemVolume ||
            !signals.gaplessPlayback ||
            (answers.output == ListeningOutput.SPEAKER && !signals.stopPlaybackOnZeroVolume)

    private fun audioReason(answers: TourAnswers, signals: TourSignals): String = when {
        answers.output == ListeningOutput.HEADPHONES -> "headphone profile"
        signals.autoEqProfileBlank -> "AutoEQ never chosen"
        !signals.useSystemVolume -> "hardware volume in use"
        !signals.gaplessPlayback -> "gapless disabled"
        else -> "playback defaults changed"
    }

    private fun lookNeedsAttention(signals: TourSignals): Boolean =
        signals.colorSource == "MONET"

    private fun libraryNeedsAttention(signals: TourSignals): Boolean =
        signals.isLocal &&
            signals.artistSeparatorEnabled &&
            signals.tracksWithMultipleArtists > 0

    private fun gesturesNeedAttention(signals: TourSignals): Boolean =
        !signals.playerSwipeDismiss ||
            !signals.playerSwipeTracks ||
            !signals.miniPlayerSwipeGestures ||
            !signals.artworkDoubleTap ||
            !signals.hapticFeedbackEnabled

    private fun updatesNeedAttention(signals: TourSignals): Boolean =
        !signals.updatesEnabled || !signals.updateChannel.equals("stable", ignoreCase = true)

    private fun backupNeedsAttention(answers: TourAnswers, signals: TourSignals): Boolean =
        signals.isLocal &&
            !signals.autoBackupEnabled &&
            answers.wantsBackup != false
}

/** Heuristic used to decide whether "split multiple artists" is worth offering. */
object ArtistTagEvidence {
    private val separators = listOf(" & ", " and ", ";", " feat. ", " feat ", " ft. ", ", ")

    fun hasMultipleArtists(artist: String?): Boolean {
        val value = artist?.trim().orEmpty()
        if (value.isEmpty()) return false
        return separators.any { value.contains(it, ignoreCase = true) }
    }

    fun countTracksWithMultipleArtists(artists: Sequence<String?>): Int =
        artists.count { hasMultipleArtists(it) }
}
