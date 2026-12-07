/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.player

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import chromahub.rhythm.app.features.local.data.database.RhythmDatabase
import chromahub.rhythm.app.infrastructure.service.player.automix.SmartMixInput
import chromahub.rhythm.app.infrastructure.service.player.automix.SmartTransitionPlanner
import chromahub.rhythm.app.infrastructure.service.player.automix.TagBpmReader
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.Curve
import chromahub.rhythm.app.shared.data.model.TransitionMode
import chromahub.rhythm.app.shared.data.model.TransitionSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Orchestrates gapless / crossfade / two-tier Smart AutoMix transitions by monitoring playback
 * position, resolving global/per-playlist transition rules and BPM/Camelot metadata off the main
 * thread, and triggering [RhythmPlayerEngine] with smooth bass-swap & tempo lock.
 */
@OptIn(UnstableApi::class)
class TransitionController(
    private val engine: RhythmPlayerEngine,
    private val appSettings: AppSettings,
    private val context: Context? = null
) {
    companion object {
        private const val TAG = "TransitionController"
        private const val TIMELINE_CHANGE_DEBOUNCE_MS = 50L
    }

    interface TransitionListener {
        fun onTransitionCompleted()
        fun onTransitionCancelled()
    }

    enum class TransitionState {
        IDLE,
        SCHEDULED,
        PREPARING,
        TRANSITIONING,
        CLEANUP
    }

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var transitionListener: Player.Listener? = null
    private var transitionSchedulerJob: Job? = null
    private var transitionCompletionWatchJob: Job? = null
    private var currentObservedPlayer: Player? = null
    private var scheduleGeneration: Long = 0L
    private var currentState: TransitionState = TransitionState.IDLE
    private var completionListener: TransitionListener? = null
    private var pendingScheduleMediaItem: MediaItem? = null
    private var lastScheduledQueueSnapshot: QueueTimelinePolicy.QueueStructureSnapshot? = null
    private var timelineChangeDebounceJob: Job? = null

    fun setTransitionListener(listener: TransitionListener) {
        completionListener = listener
    }

    private fun nextScheduleGeneration(): Long {
        scheduleGeneration += 1L
        return scheduleGeneration
    }

    private fun setState(newState: TransitionState) {
        Log.d(TAG, "Transition state: $currentState -> $newState")
        currentState = newState
        
        if (newState == TransitionState.IDLE) {
            completionListener?.onTransitionCompleted()
        }
    }

    /**
     * Check if currently in a destructive state where cancellation would cause issues
     */
    fun isInDestructiveState(): Boolean {
        return currentState == TransitionState.TRANSITIONING || currentState == TransitionState.CLEANUP
    }

    /**
     * Update state based on engine status
     */
    fun updateTransitionState() {
        if (currentState == TransitionState.TRANSITIONING && !engine.isTransitionRunning()) {
            setState(TransitionState.CLEANUP)
            // Reset to IDLE after a short delay to allow cleanup
            scope.launch {
                kotlinx.coroutines.delay(100)
                setState(TransitionState.IDLE)
            }
        }
    }

    private fun watchForTransitionCompletion(generation: Long) {
        transitionCompletionWatchJob?.cancel()
        transitionCompletionWatchJob = scope.launch {
            if (engine.isTransitionRunning()) {
                engine.transitionRunningFlow.first { !it }
            }

            if (isActive) {
                setState(TransitionState.IDLE)
                val itemToSchedule = pendingScheduleMediaItem ?: engine.masterPlayer.currentMediaItem
                pendingScheduleMediaItem = null
                val player = engine.masterPlayer
                if (itemToSchedule != null && canSchedule(player)) {
                    Log.d(TAG, "Transition finished. Rescheduling transition for track: ${itemToSchedule.mediaId}")
                    scheduleTransitionFor(itemToSchedule)
                }
            }
        }
    }

    private fun isBitPerfectActive(): Boolean = appSettings.audioRoutingMode.value == "app"

    private fun isOffloadEnforced(): Boolean {
        if (!appSettings.batterySaverEnabled.value) return false
        return when (appSettings.batterySaverMode.value) {
            "auto" -> true
            "manual" -> appSettings.batterySaverEnableOffload.value
            else -> false
        }
    }

    private fun hasActivePlayIntent(player: Player): Boolean {
        return player.playWhenReady &&
            player.playbackState != Player.STATE_IDLE &&
            player.playbackState != Player.STATE_ENDED
    }

    private fun canSchedule(player: Player = engine.masterPlayer): Boolean {
        return TransitionSchedulingPolicy.shouldSchedule(
            isPlaying = hasActivePlayIntent(player),
            crossfadeEnabled = appSettings.crossfade.value,
            isBitPerfect = isBitPerfectActive(),
            isOffloadEnforced = isOffloadEnforced()
        )
    }

    private fun abortSchedule(generation: Long, message: String) {
        Log.d(TAG, message)
        if (generation != scheduleGeneration) return
        engine.cancelNext()
        engine.setPauseAtEndOfMediaItems(false)
        setState(TransitionState.IDLE)
    }

    private fun invalidateScheduledTransitions() {
        scheduleGeneration += 1L
    }

    private fun isLatestSchedule(
        generation: Long,
        expectedMediaId: String,
        player: Player = engine.masterPlayer,
    ): Boolean {
        return generation == scheduleGeneration && player.currentMediaItem?.mediaId == expectedMediaId
    }

    /** Re-attaches the listener when RhythmPlayerEngine swaps players */
    private val swapListener: (Player) -> Unit = { newPlayer ->
        Log.d(TAG, "Controller detected player swap. Moving listener.")
        transitionListener?.let { listener ->
            currentObservedPlayer?.removeListener(listener)
            currentObservedPlayer = newPlayer
            newPlayer.addListener(listener)

            val currentItem = newPlayer.currentMediaItem
            if (currentItem != null) {
                if (currentState == TransitionState.TRANSITIONING) {
                    pendingScheduleMediaItem = currentItem
                } else if (canSchedule(newPlayer)) {
                    scheduleTransitionFor(currentItem)
                }
            }
        }
    }

    /**
     * Attaches the transition listener to the master player.
     * Should be called once after the engine is initialized.
     */
    fun initialize() {
        if (transitionListener != null) return

        Log.d(TAG, "Initializing TransitionController...")

        transitionListener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val snapshot = QueueTimelinePolicy.captureQueueStructure(engine.masterPlayer)
                if (
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED &&
                    !QueueTimelinePolicy.hasQueueStructureChanged(lastScheduledQueueSnapshot, snapshot)
                ) {
                    Log.d(TAG, "Ignoring metadata-only transition for ${mediaItem?.mediaId}")
                    return
                }
                lastScheduledQueueSnapshot = null
                Log.d(TAG, "onMediaItemTransition: ${mediaItem?.mediaId} (reason=$reason)")
                engine.setPauseAtEndOfMediaItems(false)

                if (mediaItem != null && canSchedule(engine.masterPlayer)) {
                    scheduleTransitionFor(mediaItem)
                } else if (!isInDestructiveState()) {
                    cancelPendingTransition()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                val job = transitionSchedulerJob
                if (isPlaying) {
                    if ((job == null || job.isCompleted) && canSchedule(engine.masterPlayer)) {
                        Log.d(TAG, "Playback resumed. Checking if transition needs scheduling.")
                        engine.masterPlayer.currentMediaItem?.let { scheduleTransitionFor(it) }
                    }
                } else if (!hasActivePlayIntent(engine.masterPlayer) && !isInDestructiveState()) {
                    Log.d(TAG, "Playback paused/stopped. Cancelling pending transition polling.")
                    cancelPendingTransition()
                }
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                if (reason != Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) return
                val snapshot = QueueTimelinePolicy.captureQueueStructure(engine.masterPlayer)
                if (!QueueTimelinePolicy.hasQueueStructureChanged(lastScheduledQueueSnapshot, snapshot)) {
                    Log.d(TAG, "Metadata-only timeline update; preserving prepared transition.")
                    return
                }
                if (isInDestructiveState()) {
                    Log.d(TAG, "Timeline changed (reason=$reason). Ignore cancellation since transitioning.")
                    return
                }
                lastScheduledQueueSnapshot = null
                timelineChangeDebounceJob?.cancel()
                timelineChangeDebounceJob = scope.launch {
                    delay(TIMELINE_CHANGE_DEBOUNCE_MS)
                    if (!isActive) return@launch
                    Log.d(TAG, "Timeline changed (reason=$reason). Cancelling pending transition.")
                    cancelPendingTransition()
                    if (canSchedule(engine.masterPlayer)) {
                        engine.masterPlayer.currentMediaItem?.let { scheduleTransitionFor(it) }
                    }
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                Log.d(TAG, "Shuffle mode changed to $shuffleModeEnabled. Rescheduling transition.")
                if (isInDestructiveState()) {
                    pendingScheduleMediaItem = engine.masterPlayer.currentMediaItem
                    return
                }
                lastScheduledQueueSnapshot = null
                cancelPendingTransition()
                if (canSchedule(engine.masterPlayer)) {
                    engine.masterPlayer.currentMediaItem?.let { scheduleTransitionFor(it) }
                }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                if (isInDestructiveState()) {
                    Log.d(TAG, "Repeat mode changed. Ignore cancellation since transitioning.")
                    return
                }
                lastScheduledQueueSnapshot = null
                Log.d(TAG, "Repeat mode changed to $repeatMode. Rescheduling transition.")
                cancelPendingTransition()
                if (canSchedule(engine.masterPlayer)) {
                    engine.masterPlayer.currentMediaItem?.let { scheduleTransitionFor(it) }
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                    Log.d(TAG, "onPositionDiscontinuity: SEEK detected. Old pos=${oldPosition.positionMs}, New pos=${newPosition.positionMs}")
                    handleSeek(newPosition.positionMs)
                }
            }
        }

        currentObservedPlayer = engine.masterPlayer
        currentObservedPlayer?.addListener(transitionListener!!)
        engine.addPlayerSwapListener(swapListener)

        scope.launch {
            appSettings.crossfade.collect { enabled ->
                Log.d(TAG, "Crossfade setting changed: $enabled")
                if (!isInDestructiveState()) {
                    if (enabled && canSchedule(engine.masterPlayer)) {
                        engine.masterPlayer.currentMediaItem?.let { scheduleTransitionFor(it) }
                    } else {
                        cancelPendingTransition()
                        engine.setPauseAtEndOfMediaItems(false)
                    }
                }
            }
        }
        scope.launch {
            appSettings.crossfadeDuration.collect { duration ->
                Log.d(TAG, "Crossfade duration changed: $duration s")
                if (!isInDestructiveState() && canSchedule(engine.masterPlayer)) {
                    engine.masterPlayer.currentMediaItem?.let { scheduleTransitionFor(it) }
                }
            }
        }
        scope.launch {
            appSettings.crossfadeRepeatOne.collect { repeatOne ->
                Log.d(TAG, "Crossfade repeat-one setting changed: $repeatOne")
                if (!isInDestructiveState() && canSchedule(engine.masterPlayer)) {
                    engine.masterPlayer.currentMediaItem?.let { scheduleTransitionFor(it) }
                }
            }
        }
        scope.launch {
            appSettings.audioRoutingMode.collect { reevaluateSchedule() }
        }
        scope.launch {
            appSettings.batterySaverEnabled.collect { reevaluateSchedule() }
        }
        scope.launch {
            appSettings.batterySaverMode.collect { reevaluateSchedule() }
        }
        scope.launch {
            appSettings.batterySaverEnableOffload.collect { reevaluateSchedule() }
        }
    }

    private fun reevaluateSchedule() {
        if (isInDestructiveState()) return
        if (canSchedule(engine.masterPlayer)) {
            engine.masterPlayer.currentMediaItem?.let { scheduleTransitionFor(it) }
        } else {
            cancelPendingTransition()
            engine.setPauseAtEndOfMediaItems(false)
        }
    }

    /**
     * Schedules a crossfade transition for the given [currentMediaItem].
     *
     * This method:
     * 1. Waits for any active transition to finish
     * 2. Resolves the next track (respecting repeat mode)
     * 3. Pre-buffers the next track on Player B
     * 4. Reads crossfade settings from AppSettings
     * 5. Calculates the transition point
     * 6. Polls playback position until the transition point, then fires
     */
    private fun scheduleTransitionFor(currentMediaItem: MediaItem) {
        if (currentState == TransitionState.TRANSITIONING) {
            Log.d(TAG, "Cannot schedule immediately while actively transitioning; stashing ${currentMediaItem.mediaId} for post-transition.")
            pendingScheduleMediaItem = currentMediaItem
            return
        }

        if (!canSchedule(engine.masterPlayer)) {
            Log.d(TAG, "Skipping transition schedule for ${currentMediaItem.mediaId}: playback inactive or crossfade disabled.")
            return
        }

        val expectedMediaId = currentMediaItem.mediaId
        val generation = nextScheduleGeneration()
        transitionSchedulerJob?.cancel()

        setState(TransitionState.SCHEDULED)
        transitionSchedulerJob = scope.launch {
            if (engine.isTransitionRunning()) {
                engine.transitionRunningFlow.first { !it }
            }

            val player = engine.masterPlayer
            if (!isActive || !isLatestSchedule(generation, expectedMediaId, player) || !canSchedule(player)) {
                abortSchedule(generation, "Aborting stale/inactive schedule before transition preparation.")
                return@launch
            }
            lastScheduledQueueSnapshot = QueueTimelinePolicy.captureQueueStructure(player)

            val repeatMode = player.repeatMode

            if (repeatMode == Player.REPEAT_MODE_ONE && !appSettings.crossfadeRepeatOne.value) {
                Log.d(TAG, "Repeat-one active and crossfade-for-repeat-one disabled. Skipping transition.")
                if (currentState != TransitionState.TRANSITIONING) {
                    engine.cancelNext()
                }
                engine.setPauseAtEndOfMediaItems(false)
                setState(TransitionState.IDLE)
                return@launch
            }
            
            // Use ExoPlayer's timeline to get the next track correctly (respects shuffle mode)
            val currentWindowIndex = player.currentMediaItemIndex
            val timeline = player.currentTimeline
            val nextIndex: Int
            
            // Get the next window index using ExoPlayer's timeline (shuffle-aware)
            if (timeline.isEmpty || currentWindowIndex == C.INDEX_UNSET) {
                abortSchedule(generation, "Timeline is empty or current index is unset. No transition.")
                return@launch
            }
            
            val window = Timeline.Window()
            timeline.getWindow(currentWindowIndex, window)
            nextIndex = timeline.getNextWindowIndex(
                currentWindowIndex,
                repeatMode,
                player.shuffleModeEnabled
            )
            
            Log.d(TAG, "Current index: $currentWindowIndex, Next index (shuffle-aware): $nextIndex, Shuffle enabled: ${player.shuffleModeEnabled}")

            // Resolve the next media item based on repeat mode and timeline
            val nextMediaItem = when {
                repeatMode == Player.REPEAT_MODE_ONE -> currentMediaItem
                nextIndex != C.INDEX_UNSET -> player.getMediaItemAt(nextIndex)
                else -> null
            }

            if (nextMediaItem == null) {
                abortSchedule(generation, "No next track (repeat=$repeatMode). No transition.")
                return@launch
            }

            if (!isLatestSchedule(generation, expectedMediaId, player) || !canSchedule(player)) {
                abortSchedule(generation, "Aborting stale schedule before resolving transition plan.")
                return@launch
            }

            var duration = player.duration
            while ((duration == C.TIME_UNSET || duration <= 0) && isActive) {
                if (!isLatestSchedule(generation, expectedMediaId, player) || !canSchedule(player)) {
                    abortSchedule(generation, "Aborting schedule while waiting for duration.")
                    return@launch
                }
                delay(500)
                duration = player.duration
            }

            if (!isActive || !isLatestSchedule(generation, expectedMediaId, player) || !canSchedule(player)) {
                abortSchedule(generation, "Aborting inactive schedule after duration wait.")
                return@launch
            }

            val crossfadeDurationMs = (appSettings.crossfadeDuration.value * 1000).toInt()
            val settings = TransitionSettings(
                mode = TransitionMode.OVERLAP,
                durationMs = crossfadeDurationMs,
            )

            if (settings.mode == TransitionMode.NONE || settings.durationMs <= 0) {
                abortSchedule(generation, "Transition disabled or zero duration.")
                return@launch
            }

            val incomingDurationMs = nextMediaItem.mediaMetadata.durationMs
                ?.takeIf { it > 0L }
                ?: duration
            val smartPlan = resolveSmartMixPlan(
                outgoingItem = currentMediaItem,
                incomingItem = nextMediaItem,
                outgoingDurationMs = duration,
                incomingDurationMs = incomingDurationMs,
                baseDurationMs = settings.durationMs,
                baseMode = settings.mode
            )
            val resolvedSettings = smartPlan.settings
            if (resolvedSettings.mode == TransitionMode.NONE || resolvedSettings.durationMs <= 0) {
                abortSchedule(generation, "Smart AutoMix preserved gapless playback.")
                return@launch
            }

            val minFade = 500L
            val guardWindow = 150L
            val leadTimeMs = 50L
            val playbackSpeed = player.playbackParameters.speed.coerceAtLeast(0.25f)

            if (duration < minFade * 2) {
                abortSchedule(generation, "Track too short for crossfade (duration=$duration).")
                return@launch
            }

            val effectiveDuration = effectiveFadeDurationMs(
                requestedMs = resolvedSettings.durationMs.toLong(),
                outgoingDurationMs = duration,
                incomingDurationMs = incomingDurationMs
            )

            val transitionPoint = (duration - effectiveDuration - leadTimeMs).coerceAtLeast(0L)
            val preBufferPoint = TransitionSchedulingPolicy.computePreBufferPointMs(transitionPoint)

            Log.d(TAG, "Scheduled crossfade at ${transitionPoint}ms (preBufferAt=${preBufferPoint}ms, trackDur=$duration, leadTime=${leadTimeMs}ms, bpmRatio=${smartPlan.tempoRatio}, bassSwap=${smartPlan.useBassSwap}). Fade: ${effectiveDuration}ms")

            while (TransitionSchedulingPolicy.shouldKeepPolling(hasActivePlayIntent(player), player.currentPosition, preBufferPoint) && isActive) {
                if (!isLatestSchedule(generation, expectedMediaId, player) || !canSchedule(player)) {
                    abortSchedule(generation, "Aborting schedule before pre-buffer window.")
                    return@launch
                }
                val sleepMs = TransitionSchedulingPolicy.computeSleepMs(
                    remainingToTargetMs = preBufferPoint - player.currentPosition,
                    speed = player.playbackParameters.speed,
                    inPreBufferWindow = false
                )
                delay(sleepMs)
            }

            if (!isActive || !isLatestSchedule(generation, expectedMediaId, player) || !canSchedule(player)) {
                abortSchedule(generation, "Aborting inactive schedule before preparing next deck.")
                return@launch
            }

            val fullQueue = if (player.mediaItemCount > 0) {
                (0 until player.mediaItemCount).map { player.getMediaItemAt(it) }
            } else {
                listOf(nextMediaItem)
            }
            val targetIdx = if (repeatMode == Player.REPEAT_MODE_ONE) {
                currentWindowIndex
            } else {
                nextIndex.takeIf { it in fullQueue.indices } ?: 0
            }
            val shuffleIndices = if (player.shuffleModeEnabled) {
                engine.extractShuffleIndices(player)
            } else {
                null
            }

            Log.d(TAG, "Preparing next track: ${nextMediaItem.mediaId} at targetIndex=$targetIdx (queueSize=${fullQueue.size})")
            setState(TransitionState.PREPARING)
            engine.prepareNext(
                mediaItem = nextMediaItem,
                targetIndex = targetIdx,
                fullQueue = fullQueue,
                shuffleIndices = shuffleIndices
            )

            if (transitionPoint <= player.currentPosition) {
                val remaining = duration - player.currentPosition
                val adjustedDuration = (remaining - guardWindow).coerceAtLeast(minFade)
                if (remaining > guardWindow + minFade / 2) {
                    if (isLatestSchedule(generation, expectedMediaId, player) && canSchedule(player)) {
                        Log.w(TAG, "Already past transition point! Triggering immediately.")
                        setState(TransitionState.TRANSITIONING)
                        engine.setPauseAtEndOfMediaItems(true)
                        engine.performTransition(resolvedSettings.copy(durationMs = adjustedDuration.toInt()))
                        watchForTransitionCompletion(generation)
                    } else {
                        abortSchedule(generation, "Skipping immediate trigger for stale/inactive schedule.")
                    }
                } else {
                    Log.w(TAG, "Too close to end (${remaining}ms left). Skipping to avoid glitch.")
                    engine.cancelNext()
                    engine.setPauseAtEndOfMediaItems(false)
                    setState(TransitionState.IDLE)
                }
                return@launch
            }

            while (TransitionSchedulingPolicy.shouldKeepPolling(hasActivePlayIntent(player), player.currentPosition, transitionPoint) && isActive) {
                if (!isLatestSchedule(generation, expectedMediaId, player) || !canSchedule(player)) {
                    abortSchedule(generation, "Aborting stale/paused schedule while polling transition point.")
                    return@launch
                }
                val remaining = transitionPoint - player.currentPosition
                if (remaining <= 2000L) {
                    engine.setPauseAtEndOfMediaItems(true)
                }
                val sleep = TransitionSchedulingPolicy.computeSleepMs(
                    remainingToTargetMs = remaining,
                    speed = player.playbackParameters.speed,
                    inPreBufferWindow = true
                )
                delay(sleep)
            }

            if (isActive && isLatestSchedule(generation, expectedMediaId, player) && canSchedule(player)) {
                engine.setPauseAtEndOfMediaItems(true)
                val leadWallMs = TransitionSchedulingPolicy.toWallClockMs(leadTimeMs, playbackSpeed)
                val preFireDelayMs = TransitionSchedulingPolicy
                    .toWallClockMs((transitionPoint + leadTimeMs) - player.currentPosition, playbackSpeed)
                    .coerceIn(0L, leadWallMs)
                if (preFireDelayMs > 0L) {
                    delay(preFireDelayMs)
                }
            }

            if (isActive && isLatestSchedule(generation, expectedMediaId, player) && canSchedule(player)) {
                setState(TransitionState.TRANSITIONING)
                Log.d(TAG, "FIRING TRANSITION NOW!")
                engine.setPauseAtEndOfMediaItems(true)
                engine.performTransition(resolvedSettings.copy(durationMs = effectiveDuration.toInt()))
                watchForTransitionCompletion(generation)
            } else {
                abortSchedule(generation, "Job cancelled or paused before firing.")
            }
        }
    }

    private fun effectiveFadeDurationMs(
        requestedMs: Long,
        outgoingDurationMs: Long,
        incomingDurationMs: Long
    ): Long {
        val minFade = 500L
        val guardWindow = 150L
        val maxAllowedFade = (outgoingDurationMs * 0.45f).toLong().coerceAtLeast(minFade)
        val maxIncomingFade = if (incomingDurationMs > 0L) {
            (incomingDurationMs * 0.9f).toLong().coerceAtLeast(minFade)
        } else {
            maxAllowedFade
        }
        return requestedMs.coerceIn(minFade, maxAllowedFade)
            .coerceAtMost((outgoingDurationMs - guardWindow).coerceAtLeast(minFade))
            .coerceAtMost(maxIncomingFade)
    }

    private suspend fun resolveSmartMixPlan(
        outgoingItem: MediaItem,
        incomingItem: MediaItem,
        outgoingDurationMs: Long,
        incomingDurationMs: Long,
        baseDurationMs: Int,
        baseMode: TransitionMode
    ) = withContext(Dispatchers.IO) {
        val ctx = context
        var ruleDuration = baseDurationMs
        var ruleMode = baseMode
        var curveIn = Curve.EQUAL_POWER
        var curveOut = Curve.EQUAL_POWER

        var ruleBpmSync = appSettings.playbackPrefs.autoMixBpmSyncEnabled.value

        if (ctx != null) {
            try {
                val rule = RhythmDatabase.getInstance(ctx).transitionRuleDao().resolveBestRule(
                    fromSongId = outgoingItem.mediaId,
                    toSongId = incomingItem.mediaId,
                    playlistId = null
                )
                if (rule != null) {
                    ruleDuration = rule.durationMs
                    ruleMode = if (rule.mode.equals("NONE", true)) TransitionMode.NONE else TransitionMode.OVERLAP
                    curveIn = runCatching { Curve.valueOf(rule.curveIn) }.getOrDefault(Curve.EQUAL_POWER)
                    curveOut = runCatching { Curve.valueOf(rule.curveOut) }.getOrDefault(Curve.EQUAL_POWER)
                    ruleBpmSync = rule.bpmSync
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to resolve transition rule for ${outgoingItem.mediaId} -> ${incomingItem.mediaId}", e)
            }
        }

        val outTags = if (ctx != null) outgoingItem.localConfiguration?.uri?.let { TagBpmReader.readFromUri(ctx, it) } else null
        val inTags = if (ctx != null) incomingItem.localConfiguration?.uri?.let { TagBpmReader.readFromUri(ctx, it) } else null
        val hasVocalClash = if (ctx != null) {
            val outTimestamps = readCachedSyncedLyricsTimestamps(ctx, outgoingItem)
            val inTimestamps = readCachedSyncedLyricsTimestamps(ctx, incomingItem)
            SmartTransitionPlanner.detectVocalOverlap(
                outgoingVocalTimestampsMs = outTimestamps,
                incomingVocalTimestampsMs = inTimestamps,
                outgoingDurationMs = outgoingDurationMs,
                overlapDurationMs = ruleDuration
            )
        } else {
            false
        }

        SmartTransitionPlanner.plan(
            SmartMixInput(
                baseDurationMs = ruleDuration,
                baseMode = ruleMode,
                curveIn = curveIn,
                curveOut = curveOut,
                outgoingDurationMs = outgoingDurationMs,
                incomingDurationMs = incomingDurationMs,
                outgoingBpm = outTags?.bpm,
                incomingBpm = inTags?.bpm,
                outgoingKey = outTags?.initialKey,
                incomingKey = inTags?.initialKey,
                bpmSyncEnabled = ruleBpmSync,
                sameAlbumSequence = false,
                hasVocalClash = hasVocalClash
            )
        )
    }

    private fun readCachedSyncedLyricsTimestamps(
        context: android.content.Context,
        item: MediaItem
    ): List<Long> {
        val artist = item.mediaMetadata.artist?.toString()?.trim().orEmpty()
        val title = item.mediaMetadata.title?.toString()?.trim().orEmpty()
        if (artist.isBlank() || title.isBlank()) return emptyList()
        return runCatching {
            val fileName = chromahub.rhythm.app.features.local.data.repository.LyricsRepositoryDelegate.cacheFileName(
                artist = artist,
                title = title
            )
            val cacheFile = java.io.File(java.io.File(context.filesDir, "lyrics"), fileName)
            if (!cacheFile.exists() || !cacheFile.isFile) return emptyList()
            val lyrics = com.google.gson.Gson().fromJson(
                cacheFile.readText(),
                chromahub.rhythm.app.shared.data.model.LyricsData::class.java
            ) ?: return emptyList()
            SmartTransitionPlanner.parseSyncedTimestampsMs(lyrics.syncedLyrics)
        }.getOrDefault(emptyList())
    }

    private fun handleSeek(positionMs: Long) {
        val player = engine.masterPlayer
        val mediaItem = player.currentMediaItem ?: return

        if (isInDestructiveState()) {
            Log.d(TAG, "Seek during active transition. Snap-completing transition immediately.")
            engine.snapCompleteTransition()
            setState(TransitionState.IDLE)
        }

        Log.d(TAG, "Handling seek to ${positionMs}ms for ${mediaItem.mediaId}")

        pendingScheduleMediaItem = null
        invalidateScheduledTransitions()
        transitionSchedulerJob?.cancel()
        timelineChangeDebounceJob?.cancel()
        engine.cancelNext()
        engine.setPauseAtEndOfMediaItems(false)

        if (!canSchedule(player)) {
            Log.d(TAG, "Skipping seek transition scheduling while paused or crossfade disabled.")
            setState(TransitionState.IDLE)
            return
        }

        val duration = player.duration
        if (duration == C.TIME_UNSET || duration <= 0) {
            Log.d(TAG, "Duration unset. Rescheduling transition normally.")
            setState(TransitionState.IDLE)
            scheduleTransitionFor(mediaItem)
            return
        }

        val currentWindowIndex = player.currentMediaItemIndex
        val repeatMode = player.repeatMode
        val timeline = player.currentTimeline
        val nextIndex = if (repeatMode == Player.REPEAT_MODE_ONE) {
            currentWindowIndex
        } else {
            timeline.getNextWindowIndex(currentWindowIndex, repeatMode, player.shuffleModeEnabled)
        }
        val nextMediaItem = when {
            repeatMode == Player.REPEAT_MODE_ONE -> mediaItem
            nextIndex != C.INDEX_UNSET -> player.getMediaItemAt(nextIndex)
            else -> null
        }

        val generation = nextScheduleGeneration()
        setState(TransitionState.IDLE)
        transitionSchedulerJob = scope.launch {
            val crossfadeDurationMs = (appSettings.crossfadeDuration.value * 1000).toInt()
            val incomingDurationMs = nextMediaItem?.mediaMetadata?.durationMs?.takeIf { it > 0L } ?: duration
            val resolvedDurationMs = if (nextMediaItem != null) {
                val plan = resolveSmartMixPlan(
                    outgoingItem = mediaItem,
                    incomingItem = nextMediaItem,
                    outgoingDurationMs = duration,
                    incomingDurationMs = incomingDurationMs,
                    baseDurationMs = crossfadeDurationMs,
                    baseMode = TransitionMode.OVERLAP
                )
                if (plan.settings.mode == TransitionMode.NONE || plan.settings.durationMs <= 0) {
                    crossfadeDurationMs.toLong()
                } else {
                    plan.settings.durationMs.toLong()
                }
            } else {
                crossfadeDurationMs.toLong()
            }

            if (!isActive || generation != scheduleGeneration) return@launch

            val leadTimeMs = 50L
            val effectiveDuration = effectiveFadeDurationMs(
                requestedMs = resolvedDurationMs,
                outgoingDurationMs = duration,
                incomingDurationMs = incomingDurationMs
            )
            val transitionPoint = (duration - effectiveDuration - leadTimeMs).coerceAtLeast(0L)

            if (positionMs >= transitionPoint) {
                Log.d(TAG, "Seek is PAST the transition point ($transitionPoint <= $positionMs). Skipping crossfade to avoid premature skip.")
                engine.cancelNext()
                engine.setPauseAtEndOfMediaItems(false)
                setState(TransitionState.IDLE)
            } else {
                Log.d(TAG, "Seek is BEFORE the transition point ($positionMs < $transitionPoint). Rescheduling transition.")
                scheduleTransitionFor(engine.masterPlayer.currentMediaItem ?: mediaItem)
            }
        }
    }

    fun cancelPendingTransition() {
        Log.d(TAG, "cancelPendingTransition requested")
        pendingScheduleMediaItem = null
        lastScheduledQueueSnapshot = null
        invalidateScheduledTransitions()
        transitionSchedulerJob?.cancel()
        transitionCompletionWatchJob?.cancel()
        engine.cancelNext()
        setState(TransitionState.IDLE)
    }

    fun setManualTransitioning() {
        Log.d(TAG, "setManualTransitioning requested")
        invalidateScheduledTransitions()
        transitionSchedulerJob?.cancel()
        
        setState(TransitionState.TRANSITIONING)
        watchForTransitionCompletion(scheduleGeneration)
    }

    /**
     * Releases the controller, removing all listeners and cancelling jobs.
     */
    fun release() {
        Log.d(TAG, "Releasing controller.")
        lastScheduledQueueSnapshot = null
        invalidateScheduledTransitions()
        transitionSchedulerJob?.cancel()
        transitionCompletionWatchJob?.cancel()
        timelineChangeDebounceJob?.cancel()
        engine.removePlayerSwapListener(swapListener)
        transitionListener?.let { currentObservedPlayer?.removeListener(it) }
        transitionListener = null
        currentObservedPlayer = null
        scope.cancel()
    }
}
