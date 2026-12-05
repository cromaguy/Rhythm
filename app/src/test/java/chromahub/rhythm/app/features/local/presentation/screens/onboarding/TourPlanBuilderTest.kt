/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.presentation.screens.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TourPlanBuilderTest {

    private fun defaultSignals(
        appMode: String = "LOCAL",
        permissionsGranted: Boolean = false,
        scanCompleted: Boolean = false,
        songCount: Int = 0,
        tracksWithMultipleArtists: Int = 0,
        widgetsPlaced: Int = 0,
        autoEqProfileBlank: Boolean = true,
        useSystemVolume: Boolean = true,
        gaplessPlayback: Boolean = true,
        stopPlaybackOnZeroVolume: Boolean = false,
        colorSource: String = "MONET",
        playerSwipeDismiss: Boolean = true,
        playerSwipeTracks: Boolean = true,
        miniPlayerSwipeGestures: Boolean = true,
        artworkDoubleTap: Boolean = true,
        hapticFeedbackEnabled: Boolean = true,
        artistSeparatorEnabled: Boolean = true,
        autoBackupEnabled: Boolean = false,
        updatesEnabled: Boolean = true,
        updateChannel: String = "stable"
    ) = TourSignals(
        appMode = appMode,
        permissionsGranted = permissionsGranted,
        scanCompleted = scanCompleted,
        songCount = songCount,
        tracksWithMultipleArtists = tracksWithMultipleArtists,
        widgetsPlaced = widgetsPlaced,
        autoEqProfileBlank = autoEqProfileBlank,
        useSystemVolume = useSystemVolume,
        gaplessPlayback = gaplessPlayback,
        stopPlaybackOnZeroVolume = stopPlaybackOnZeroVolume,
        colorSource = colorSource,
        playerSwipeDismiss = playerSwipeDismiss,
        playerSwipeTracks = playerSwipeTracks,
        miniPlayerSwipeGestures = miniPlayerSwipeGestures,
        artworkDoubleTap = artworkDoubleTap,
        hapticFeedbackEnabled = hapticFeedbackEnabled,
        artistSeparatorEnabled = artistSeparatorEnabled,
        autoBackupEnabled = autoBackupEnabled,
        updatesEnabled = updatesEnabled,
        updateChannel = updateChannel
    )

    private fun steps(
        path: TourPath = TourPath.GUIDED,
        answers: TourAnswers = TourAnswers(),
        signals: TourSignals = defaultSignals()
    ): List<OnboardingStep> =
        TourPlanBuilder.build(path, answers, signals).map { it.step }

    @Test
    fun `guided fresh local only asks what is undecided`() {
        assertEquals(
            listOf(
                OnboardingStep.APP_MODE_CHOICE,
                OnboardingStep.PERMISSIONS,
                OnboardingStep.MEDIA_SCAN,
                OnboardingStep.FULL_TOUR_PROMPT,
                OnboardingStep.RHYTHM_GUARD,
                OnboardingStep.PROFILE,
                OnboardingStep.AUDIO_PLAYBACK,
                OnboardingStep.THEMING,
                OnboardingStep.BACKUP_RESTORE,
                OnboardingStep.SETUP_FINISHED
            ),
            steps()
        )
    }

    @Test
    fun `express keeps only core setup`() {
        assertEquals(
            listOf(
                OnboardingStep.APP_MODE_CHOICE,
                OnboardingStep.PERMISSIONS,
                OnboardingStep.MEDIA_SCAN,
                OnboardingStep.FULL_TOUR_PROMPT,
                OnboardingStep.RHYTHM_GUARD,
                OnboardingStep.SETUP_FINISHED
            ),
            steps(path = TourPath.EXPRESS)
        )
    }

    @Test
    fun `complete keeps every legacy topic`() {
        val plan = steps(path = TourPath.COMPLETE)
        listOf(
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
            OnboardingStep.SETUP_FINISHED
        ).forEach { assertTrue("missing $it", plan.contains(it)) }
        assertEquals(OnboardingStep.SETUP_FINISHED, plan.last())
    }

    @Test
    fun `granted permissions drop the permission page`() {
        val plan = steps(signals = defaultSignals(permissionsGranted = true))
        assertFalse(plan.contains(OnboardingStep.PERMISSIONS))
        assertEquals(OnboardingStep.MEDIA_SCAN, plan[1])
    }

    @Test
    fun `scanned non-empty library drops the scan page`() {
        val plan = steps(
            signals = defaultSignals(scanCompleted = true, songCount = 1200)
        )
        assertFalse(plan.contains(OnboardingStep.MEDIA_SCAN))
    }

    @Test
    fun `completed scan with an empty library still offers the scan`() {
        val plan = steps(signals = defaultSignals(scanCompleted = true, songCount = 0))
        assertTrue(plan.contains(OnboardingStep.MEDIA_SCAN))
    }

    @Test
    fun `already customised look is not asked again`() {
        val plan = steps(signals = defaultSignals(colorSource = "CUSTOM"))
        assertFalse(plan.contains(OnboardingStep.THEMING))
    }

    @Test
    fun `multi artist evidence adds the library page only in local mode`() {
        assertTrue(
            steps(signals = defaultSignals(tracksWithMultipleArtists = 64))
                .contains(OnboardingStep.LIBRARY_SETUP)
        )
        assertFalse(
            steps(
                signals = defaultSignals(
                    appMode = TourSignals.STREAMING,
                    tracksWithMultipleArtists = 64
                )
            ).contains(OnboardingStep.LIBRARY_SETUP)
        )
    }

    @Test
    fun `turned off gestures surface the controls page`() {
        assertFalse(steps().contains(OnboardingStep.GESTURES))
        assertTrue(
            steps(signals = defaultSignals(playerSwipeTracks = false))
                .contains(OnboardingStep.GESTURES)
        )
        assertTrue(
            steps(signals = defaultSignals(hapticFeedbackEnabled = false))
                .contains(OnboardingStep.GESTURES)
        )
    }

    @Test
    fun `widgets page follows placed widgets or an explicit yes`() {
        assertFalse(steps().contains(OnboardingStep.WIDGETS))
        assertTrue(
            steps(signals = defaultSignals(widgetsPlaced = 1))
                .contains(OnboardingStep.WIDGETS)
        )
        assertTrue(
            steps(answers = TourAnswers(wantsWidgets = true))
                .contains(OnboardingStep.WIDGETS)
        )
        assertFalse(
            steps(
                answers = TourAnswers(wantsWidgets = false),
                signals = defaultSignals(widgetsPlaced = 1)
            ).contains(OnboardingStep.WIDGETS)
        )
    }

    @Test
    fun `backup page is dropped when auto backup is on or declined`() {
        assertFalse(
            steps(signals = defaultSignals(autoBackupEnabled = true))
                .contains(OnboardingStep.BACKUP_RESTORE)
        )
        assertFalse(
            steps(answers = TourAnswers(wantsBackup = false))
                .contains(OnboardingStep.BACKUP_RESTORE)
        )
        assertTrue(steps().contains(OnboardingStep.BACKUP_RESTORE))
        assertFalse(
            steps(signals = defaultSignals(appMode = TourSignals.STREAMING))
                .contains(OnboardingStep.BACKUP_RESTORE)
        )
    }

    @Test
    fun `paused updates surface the updater`() {
        assertFalse(steps().contains(OnboardingStep.UPDATER))
        assertTrue(
            steps(signals = defaultSignals(updatesEnabled = false))
                .contains(OnboardingStep.UPDATER)
        )
        assertTrue(
            steps(signals = defaultSignals(updateChannel = "beta"))
                .contains(OnboardingStep.UPDATER)
        )
    }

    @Test
    fun `headphone answer adds sound even when AutoEQ is already set`() {
        val configured = defaultSignals(
            autoEqProfileBlank = false,
            useSystemVolume = true,
            gaplessPlayback = true
        )
        assertFalse(steps(signals = configured).contains(OnboardingStep.AUDIO_PLAYBACK))
        assertTrue(
            steps(
                answers = TourAnswers(output = ListeningOutput.HEADPHONES),
                signals = configured
            ).contains(OnboardingStep.AUDIO_PLAYBACK)
        )
    }

    @Test
    fun `declining lyrics does not pull the sound page back in`() {
        val plan = steps(
            answers = TourAnswers(wantsLyrics = false),
            signals = defaultSignals(
                autoEqProfileBlank = false,
                useSystemVolume = true,
                gaplessPlayback = true,
                stopPlaybackOnZeroVolume = false
            )
        )
        assertFalse(plan.contains(OnboardingStep.AUDIO_PLAYBACK))
    }

    @Test
    fun `speaker profile only asks about zero volume stop`() {
        val speakerDefaults = defaultSignals(
            autoEqProfileBlank = false,
            stopPlaybackOnZeroVolume = false
        )
        assertTrue(
            steps(
                answers = TourAnswers(output = ListeningOutput.SPEAKER),
                signals = speakerDefaults
            ).contains(OnboardingStep.AUDIO_PLAYBACK)
        )
        assertFalse(
            steps(
                answers = TourAnswers(output = ListeningOutput.SPEAKER),
                signals = speakerDefaults.copy(stopPlaybackOnZeroVolume = true)
            ).contains(OnboardingStep.AUDIO_PLAYBACK)
        )
    }

    @Test
    fun `streaming mode never shows local only pages`() {
        val plan = steps(signals = defaultSignals(appMode = TourSignals.STREAMING))
        assertTrue(plan.contains(OnboardingStep.STREAMING_SERVICE_CHOICE))
        assertTrue(plan.contains(OnboardingStep.STREAMING_SETUP))
        listOf(
            OnboardingStep.PERMISSIONS,
            OnboardingStep.MEDIA_SCAN,
            OnboardingStep.LIBRARY_SETUP,
            OnboardingStep.BACKUP_RESTORE
        ).forEach { assertFalse("should not show $it", plan.contains(it)) }
    }

    @Test
    fun `hearing safety is never optional`() {
        listOf(TourPath.EXPRESS, TourPath.GUIDED, TourPath.COMPLETE).forEach { path ->
            assertTrue(
                "$path dropped hearing safety",
                steps(path = path).contains(OnboardingStep.RHYTHM_GUARD)
            )
        }
    }

    @Test
    fun `walking forward visits each page once and then completes`() {
        val specs = TourPlanBuilder.build(TourPath.GUIDED, TourAnswers(), defaultSignals())
        val visited = mutableListOf(specs.first().step)
        var current: OnboardingStep? = specs.first().step
        while (true) {
            val next = TourPlanBuilder.next(specs, current!!) ?: break
            assertFalse("revisited $next", visited.contains(next))
            visited += next
            current = next
            assertTrue("runaway plan", visited.size <= specs.size)
        }
        assertEquals(specs.map { it.step }, visited)
        assertEquals(OnboardingStep.SETUP_FINISHED, visited.last())
    }

    @Test
    fun `previous mirrors next`() {
        val specs = TourPlanBuilder.build(TourPath.GUIDED, TourAnswers(), defaultSignals())
        var current = specs.first().step
        while (true) {
            val next = TourPlanBuilder.next(specs, current) ?: break
            assertEquals(current, TourPlanBuilder.previous(specs, next))
            current = next
        }
        assertNull(TourPlanBuilder.previous(specs, specs.first().step))
    }

    @Test
    fun `stale current step resolves forward instead of looping`() {
        val specs = TourPlanBuilder.build(
            TourPath.EXPRESS,
            TourAnswers(),
            defaultSignals(permissionsGranted = true)
        )
        val next = TourPlanBuilder.next(specs, OnboardingStep.PERMISSIONS)
        assertEquals(OnboardingStep.MEDIA_SCAN, next)
    }

    @Test
    fun `resolve keeps a resumed step when it still exists`() {
        val specs = TourPlanBuilder.build(TourPath.GUIDED, TourAnswers(), defaultSignals())
        assertEquals(
            OnboardingStep.PROFILE,
            TourPlanBuilder.resolve(specs, OnboardingStep.PROFILE)
        )
    }

    @Test
    fun `resolve falls back to the finish page for unknown or trailing steps`() {
        val specs = TourPlanBuilder.build(TourPath.EXPRESS, TourAnswers(), defaultSignals())
        assertEquals(
            OnboardingStep.SETUP_FINISHED,
            TourPlanBuilder.resolve(specs, OnboardingStep.RHYTHM_STATS)
        )
        assertEquals(
            OnboardingStep.SETUP_FINISHED,
            TourPlanBuilder.resolve(emptyList(), OnboardingStep.PROFILE)
        )
        assertEquals(
            OnboardingStep.APP_MODE_CHOICE,
            TourPlanBuilder.resolveStep(specs.map { it.step }, OnboardingStep.WELCOME)
        )
    }

    @Test
    fun `plan is deterministic for the same signals`() {
        assertEquals(steps(), steps())
    }

    @Test
    fun `artist separator evidence matches real tag shapes`() {
        assertTrue(ArtistTagEvidence.hasMultipleArtists("A & B"))
        assertTrue(ArtistTagEvidence.hasMultipleArtists("A feat. B"))
        assertTrue(ArtistTagEvidence.hasMultipleArtists("Simon;Garfunkel"))
        assertTrue(ArtistTagEvidence.hasMultipleArtists("A, B"))
        assertFalse(ArtistTagEvidence.hasMultipleArtists("ABBA"))
        assertFalse(ArtistTagEvidence.hasMultipleArtists(""))
        assertFalse(ArtistTagEvidence.hasMultipleArtists(null))
        assertEquals(
            2,
            ArtistTagEvidence.countTracksWithMultipleArtists(
                sequenceOf("A & B", "ABBA", "C feat. D")
            )
        )
    }
}
