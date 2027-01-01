/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service

import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.content.BroadcastReceiver
import android.content.Context
import android.widget.Toast
import androidx.core.app.ServiceCompat
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Timeline
import androidx.media3.common.Player
import androidx.media3.common.ForwardingPlayer
import chromahub.rhythm.app.shared.data.model.TransitionSettings
import chromahub.rhythm.app.shared.data.model.TransitionMode
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaController
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import chromahub.rhythm.app.RhythmApplication
import chromahub.rhythm.app.activities.MainActivity
import chromahub.rhythm.app.core.domain.performance.LiteModePolicy
import chromahub.rhythm.app.infrastructure.audio.usb.BitPerfectUsbAudioOutputProvider
import chromahub.rhythm.app.infrastructure.audio.usb.UsbBitPerfectPolicy
import chromahub.rhythm.app.infrastructure.audio.usb.UsbMixerCandidate
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.infrastructure.service.player.RhythmPlayerEngine
import chromahub.rhythm.app.infrastructure.service.player.TransitionController
import chromahub.rhythm.app.infrastructure.service.player.PreloadController
import chromahub.rhythm.app.infrastructure.service.player.QueueTimelinePolicy
import chromahub.rhythm.app.infrastructure.service.player.replaygain.ReplayGainCache
import chromahub.rhythm.app.infrastructure.service.player.MissingLocalMediaClassifier
import chromahub.rhythm.app.infrastructure.provider.RhythmAlbumArtProvider
import chromahub.rhythm.app.infrastructure.service.util.RhythmBitmapLoader
import chromahub.rhythm.app.core.device.HiFiCapabilityChecker
import chromahub.rhythm.app.core.device.DeviceCapabilitiesProvider
import chromahub.rhythm.app.infrastructure.widget.WidgetUpdater
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.Locale
import kotlinx.coroutines.*
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes as ExoAudioAttributes
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import chromahub.rhythm.app.util.GsonUtils
import chromahub.rhythm.app.shared.data.model.Playlist
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import chromahub.rhythm.app.shared.data.repository.PlaybackStatsRepository
import chromahub.rhythm.app.shared.data.repository.StatsTimeRange
import chromahub.rhythm.app.infrastructure.service.coordinator.AudioEffectsCoordinator
import chromahub.rhythm.app.infrastructure.service.coordinator.NotificationActionHelper
import chromahub.rhythm.app.infrastructure.service.coordinator.RhythmGuardController
import chromahub.rhythm.app.shared.presentation.screens.settings.rhythmGuardFormatDurationFromMinutes
import chromahub.rhythm.app.activities.RhythmGuardTimeoutActivity
import androidx.core.net.toUri
import chromahub.rhythm.app.shared.data.model.PlaybackQualityInfo
import chromahub.rhythm.app.util.AudioQualityDetector
import chromahub.rhythm.app.util.diagnostics.SessionMarker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first

@OptIn(UnstableApi::class)
class MediaPlaybackService : MediaLibraryService(), Player.Listener {
    private var mediaSession: MediaLibrarySession? = null
    private lateinit var player: Player
    private lateinit var customCommands: List<CommandButton>
    private lateinit var preloadController: PreloadController

    private var controller: MediaController? = null
    
    // Service-scoped coroutine scope for background operations
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    
    // Track current custom layout state to avoid unnecessary updates
    private var lastShuffleState: Boolean? = null
    private var lastRepeatMode: Int? = null
    @Volatile
    private var rhythmGuardInFlightElapsedMs: Long = 0L
    @Volatile
    private var rhythmGuardLastTickMs: Long = 0L
    @Volatile
    private var rhythmGuardTrackedMediaId: String? = null
    private var lastFavoriteState: Boolean? = null
    private var lastNotificationShowFavorite: Boolean? = null
    private var lastNotificationShowShuffle: Boolean? = null
    private var lastNotificationShowRepeat: Boolean? = null
    private var lastWidgetSnapshotKey: String? = null
    private var lastHandledPlayerTransitionMediaId: String? = null
    private var lastHandledControllerTransitionMediaId: String? = null
    private val recentGrantedArtworkUris = ArrayDeque<Uri>()
    private var lastPreloadedQueueSnapshot: QueueTimelinePolicy.QueueStructureSnapshot? = null
    
    // Debounce custom layout updates to prevent flickering
    private var updateLayoutJob: Job? = null
    
    // Rhythm player engine (dual-player crossfade) and transition controller
    private lateinit var rhythmPlayerEngine: RhythmPlayerEngine
    private lateinit var transitionController: TransitionController
    
    // Sleep Timer functionality
    private var sleepTimerJob: Job? = null
    private var sleepTimerDurationMs: Long = 0L
    private var sleepTimerStartTime: Long = 0L
    private var fadeOutEnabled: Boolean = true
    private var pauseOnlyEnabled: Boolean = false
    private var lastVolumeExtendTimeMs: Long = 0L
    private var pausedByZeroVolume: Boolean = false
    
    // Audio effects (for equalizer integration)
    @Volatile
    private var equalizer: android.media.audiofx.Equalizer? = null
    private val equalizerHandleLock = Any()
    private val effectsQueueLock = Any()
    @Volatile
    private var attachedEqualizerSessionId: Int = 0
    @Volatile
    private var isServiceDestroyed: Boolean = false
    
    // Rhythm audio processors (replaced Android BassBoost and Spatializer for better quality)
    private var rhythmBassBoostProcessor: chromahub.rhythm.app.infrastructure.audio.RhythmBassBoostProcessor? = null
    private var rhythmSpatializationProcessor: chromahub.rhythm.app.infrastructure.audio.RhythmSpatializationProcessor? = null
    private var rhythmMonoAudioProcessor: chromahub.rhythm.app.infrastructure.audio.RhythmMonoAudioProcessor? = null
    private var rhythmViperProcessor: chromahub.rhythm.app.infrastructure.audio.viper.ViperAudioProcessor? = null
    private var rhythmParametricEqProcessor: chromahub.rhythm.app.infrastructure.audio.peq.RhythmParametricEqAudioProcessor? = null
    private var musicHapticsController: chromahub.rhythm.app.infrastructure.audio.haptics.MusicHapticsController? = null
    private var audioDeviceCallback: ServiceAudioDeviceCallback? = null
    private var audioDeviceCallbackHandler: android.os.Handler? = null
    private var playerSwapListener: ((Player) -> Unit)? = null
    private var forwardingPlayerRef: ServiceForwardingPlayer? = null
    private var controllerFuture: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null
    
    private var virtualizerStrength: Short = 0 // Store strength for virtualizer
    private var isInitializingAudioEffects: Boolean = false // Prevent concurrent initialization
    private var audioEffectsInitialized: Boolean = false // Track if effects have been successfully initialized
    private var isBassBoostAvailable: Boolean = true // Rhythm bass boost is always available
    private val audioEffectsInitMutex = Mutex()
    private var audioEffectsInitJob: Job? = null
    private var equalizerVolumeTransitionJob: Job? = null
    private var equalizerVolumeRestoreTarget: Float? = null
    private var equalizerVolumeGuardGeneration: Int = 0
    @Volatile
    private var activeVolumeGuardEnableTarget: Boolean? = null
    @Volatile
    private var pendingAudioEffectsSessionId: Int = 0
    @Volatile
    private var pendingEffectsSyncRequested: Boolean = false
    @Volatile
    private var pendingEffectsFullSync: Boolean = false
    @Volatile
    private var pendingEffectsApplyBands: Boolean = false
    @Volatile
    private var pendingEffectsUseVolumeGuard: Boolean = false
    @Volatile
    private var pendingEffectsForceReattach: Boolean = false
    @Volatile
    private var lastPlatformEqChannelCount: Int = 0
    @Volatile
    private var currentAudioEffectsSessionId: Int = 0
    @Volatile
    private var pendingEqualizerLevels: FloatArray? = null
    @Volatile
    private var pendingDirectBandLevel: Pair<Short, Short>? = null
    
    // Player listener reference for proper cleanup
    private var playerListener: Player.Listener? = null
    
    // BroadcastReceiver to listen for favorite changes from ViewModel
    private val favoriteChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                "chromahub.rhythm.app.action.FAVORITE_CHANGED" -> {
                    Log.d(TAG, "Received favorite change notification from ViewModel")
                    // Update notification custom layout
                    scheduleCustomLayoutUpdate(250) // Longer delay for external changes
                    // Also update widget
                    updateWidgetFromMediaItem(player.currentMediaItem)
                }
            }
        }
    }

    private var wasPlayingBeforeTimeout = false
    private var playbackMonitorJob: Job? = null
    private var rhythmGuardTimeoutResumeJob: Job? = null
    private var idleShutdownJob: Job? = null

    private val volumeChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "android.media.VOLUME_CHANGED_ACTION") {
                val streamType = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1)
                if (streamType == AudioManager.STREAM_MUSIC) {
                    checkAndClampVolumeForRhythmGuard()
                    checkAndPauseOnZeroSystemVolume()
                    extendSleepTimer()
                }
            }
        }
    }

    private var btInfo: chromahub.rhythm.app.util.BtCodecInfo? = null
    private var btProxy: chromahub.rhythm.app.util.BtCodecInfo.Companion.Proxy? = null

    var currentLyricTexts: List<String> = emptyList()
    var currentLyricTranslations: List<String> = emptyList()
    var currentLyricRomanizations: List<String> = emptyList()
    var currentLyricTimestamps: LongArray = longArrayOf()
    var currentPlainLyricsLines: List<String> = emptyList()
    var currentLyricIndex: Int = -1

    private fun getProcessedLyricTexts(): List<String> {
        val showTranslation = appSettings.showLyricsTranslation.value
        val showRomanization = appSettings.showLyricsRomanization.value
        
        return currentLyricTexts.mapIndexed { index, text ->
            val translation = currentLyricTranslations.getOrNull(index)
            val romanization = currentLyricRomanizations.getOrNull(index)
            
            buildString {
                append(text)
                if (showTranslation && !translation.isNullOrBlank()) {
                    append("\n")
                    append(translation)
                }
                if (showRomanization && !romanization.isNullOrBlank()) {
                    append("\n")
                    append(romanization)
                }
            }
        }
    }

    private fun clearLyricsState() {
        currentLyricTexts = emptyList()
        currentLyricTranslations = emptyList()
        currentLyricRomanizations = emptyList()
        currentLyricTimestamps = longArrayOf()
        currentPlainLyricsLines = emptyList()
        currentLyricIndex = -1
        chromahub.rhythm.app.infrastructure.widget.glance.GlanceWidgetUpdater.updateLyrics(applicationContext, emptyList(), -1)
    }

    private val btReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                "android.bluetooth.a2dp.profile.action.CODEC_CONFIG_CHANGED" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val codecStatus = intent.getParcelableExtra("android.bluetooth.extra.CODEC_STATUS", android.bluetooth.BluetoothCodecStatus::class.java)
                        val newBtInfo = chromahub.rhythm.app.util.BtCodecInfo.fromCodecConfig(codecStatus?.codecConfig)
                        if (newBtInfo != null && newBtInfo != btInfo) {
                            btInfo = newBtInfo
                            Log.d(TAG, "New Bluetooth codec config: $btInfo")
                            updatePlaybackQuality()
                            if (appSettings.codecMonitoringEnabled.value && appSettings.showCodecNotifications.value) {
                                showCodecNotification(newBtInfo)
                            }
                        }
                    } else {
                        updatePlaybackQuality()
                    }
                }
                android.bluetooth.BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
                android.bluetooth.BluetoothA2dp.ACTION_PLAYING_STATE_CHANGED,
                android.media.AudioManager.ACTION_HEADSET_PLUG,
                android.media.AudioManager.ACTION_AUDIO_BECOMING_NOISY -> {
                    Log.d(TAG, "Audio routing change broadcast ($action): updating playback quality")
                    updatePlaybackQuality()
                }
            }
        }
    }

    private fun showCodecNotification(info: chromahub.rhythm.app.util.BtCodecInfo) {
        val codecName = info.codec ?: "Unknown"
        val sampleRate = info.sampleRateHz?.let { "$it Hz" } ?: "Unknown Rate"
        val bits = info.bitsPerSample?.let { "$it bits" } ?: ""
        val quality = info.quality?.let { " ($it)" } ?: ""
        val message = "Bluetooth Codec: $codecName, $sampleRate, $bits$quality"
        Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
    }

    /**
     * When "Pause on Zero Volume" is enabled and system-volume mode is active,
     * pause playback as soon as the system music stream reaches 0.
     * Also broadcasts ACTION_ZERO_VOLUME_PAUSE so the UI can show the dialog
     * regardless of whether MaterialPlayerScreen is currently in composition.
     */
    private fun checkAndPauseOnZeroSystemVolume() {
        try {
            if (!::appSettings.isInitialized) return
            if (!appSettings.useSystemVolume.value) return
            if (!appSettings.stopPlaybackOnZeroVolume.value) return

            val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

            // Auto-resume when system volume rises above 0 after a zero-volume pause
            if (current > 0 && pausedByZeroVolume && !player.isPlaying) {
                Log.d(TAG, "System volume rose above 0 — resuming from zero-volume pause")
                pausedByZeroVolume = false
                player.play()
                val broadcastIntent = Intent(ACTION_ZERO_VOLUME_RESUME).apply {
                    `package` = packageName
                }
                sendBroadcast(broadcastIntent)
                return
            }

            if (current == 0 && player.isPlaying) {
                Log.d(TAG, "System volume hit 0 while playing — pausing (pause-on-zero active)")
                pausedByZeroVolume = true
                player.pause()
                val broadcastIntent = Intent(ACTION_ZERO_VOLUME_PAUSE).apply {
                    `package` = packageName
                }
                sendBroadcast(broadcastIntent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in checkAndPauseOnZeroSystemVolume", e)
        }
    }

    private val rhythmGuardController by lazy { RhythmGuardController(applicationContext, appSettings) }

    private fun checkAndClampVolumeForRhythmGuard() {
        if (::appSettings.isInitialized) {
            rhythmGuardController.checkAndClampVolumeIfEnabled()
        }
    }

    private fun isSpeakerOutputActive(audioManager: AudioManager): Boolean =
        rhythmGuardController.isSpeakerOutputActive(audioManager)

    private fun showRhythmGuardAlertNotification(title: String, text: String, riskLevel: String) {
        rhythmGuardController.showAlertNotification(title, text, riskLevel)
    }

    private fun showRhythmGuardTimerNotification(title: String, text: String, remainingSeconds: Long, totalSeconds: Long) {
        rhythmGuardController.showTimerNotification(title, text, remainingSeconds, totalSeconds)
    }

    private fun ensureRhythmGuardNotificationChannels(notificationManager: NotificationManager) {
        rhythmGuardController.ensureChannels(notificationManager)
    }

    private fun cancelRhythmGuardTimerNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(1302)
    }

    private fun cancelRhythmGuardAlertNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(1301)
    }


    private val repeatCommand: CommandButton
        get() {
            val mode = if (::player.isInitialized) {
                player.repeatMode
            } else {
                controller?.repeatMode ?: Player.REPEAT_MODE_OFF
            }
            return when (mode) {
                Player.REPEAT_MODE_OFF -> customCommands[2]
                Player.REPEAT_MODE_ALL -> customCommands[3]
                Player.REPEAT_MODE_ONE -> customCommands[4]
                else -> customCommands[2] // Fallback to REPEAT_MODE_OFF command
            }
        }

    private val shuffleCommand: CommandButton
        get() {
            val isShuffle = if (::player.isInitialized) {
                player.shuffleModeEnabled
            } else {
                controller?.shuffleModeEnabled == true
            }
            return if (isShuffle) {
                customCommands[1]
            } else {
                customCommands[0]
            }
        }

    private fun getCurrentFavoriteCommand(): CommandButton {
        return if (isCurrentSongFavorite()) {
            customCommands[6] // Remove from favorites (filled heart)
        } else {
            customCommands[5] // Add to favorites (heart outline)
        }
    }

    // Track external files that have been played
    private val externalUriCache = ConcurrentHashMap<String, MediaItem>()

    // Settings manager
    private lateinit var appSettings: AppSettings
    
    // Status broadcaster for Tasker, KWGT, and other automation apps
    private lateinit var statusBroadcaster: chromahub.rhythm.app.utils.StatusBroadcaster
    private var statusBarLyricController: StatusBarLyricController? = null
    private var discordPresenceController: chromahub.rhythm.app.infrastructure.network.presence.DiscordPresenceController? = null

    private class ServiceAudioDeviceCallback(
        private val serviceRef: java.lang.ref.WeakReference<MediaPlaybackService>,
        private val appContext: Context,
        private val appSettings: AppSettings
    ) : android.media.AudioDeviceCallback() {
        fun detach() {
            serviceRef.clear()
        }

        private fun handleDeviceChange() {
            val service = serviceRef.get() ?: return
            val audioManager =
                appContext.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            service.applyUsbExclusiveRoutingPreference()
            service.updatePlaybackQuality()
            service.syncExternalOutputHapticsMute(audioManager)
            service.serviceScope.launch {
                chromahub.rhythm.app.infrastructure.audio.peq.AutoEqController.syncForActiveOutputDevice(
                    appContext,
                    appSettings
                )
            }
        }

        override fun onAudioDevicesAdded(addedDevices: Array<out android.media.AudioDeviceInfo>?) {
            handleDeviceChange()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out android.media.AudioDeviceInfo>?) {
            handleDeviceChange()
        }
    }
    
    // SharedPreferences keys
    companion object {
        data class StreamHealthSnapshot(
            val driftPpm: Double? = null,
            val glitchCount: Long = 0L
        )

        var instanceForWidgetAndLyricsOnly: MediaPlaybackService? = null
        private val _currentPlaybackQuality = MutableStateFlow<PlaybackQualityInfo?>(null)
        val currentPlaybackQuality: StateFlow<PlaybackQualityInfo?> = _currentPlaybackQuality.asStateFlow()
        private val _streamHealthSnapshot = MutableStateFlow(StreamHealthSnapshot())
        val streamHealthSnapshot: StateFlow<StreamHealthSnapshot> = _streamHealthSnapshot.asStateFlow()
        private const val TAG = "MediaPlaybackService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "RhythmMediaPlayback"
        private const val SLEEP_TIMER_NOTIFICATION_ID = 1002
        private const val SLEEP_TIMER_CHANNEL_ID = "RhythmSleepTimer"
        private const val EQ_TOGGLE_DUCK_FACTOR = 0.12f
        private const val EQ_TOGGLE_SETTLE_DELAY_MS = 45L
        private const val EQ_TOGGLE_RAMP_STEPS = 6
        private const val EQ_TOGGLE_RAMP_STEP_DELAY_MS = 22L

        private const val PREF_NAME = "rhythm_preferences"
        private const val PREF_GAPLESS_PLAYBACK = "gapless_playback"
        private const val PREF_CROSSFADE = "crossfade"
        private const val PREF_CROSSFADE_DURATION = "crossfade_duration"
        private const val PREF_AUDIO_NORMALIZATION = "audio_normalization"
        private const val PREF_REPLAY_GAIN = "replay_gain"
        
        // Intent action for updating settings
        const val ACTION_UPDATE_SETTINGS = "chromahub.rhythm.app.action.UPDATE_SETTINGS"
        
        // Intent action for playing external files
        const val ACTION_PLAY_EXTERNAL_FILE = "chromahub.rhythm.app.action.PLAY_EXTERNAL_FILE"
        
        // Intent action for initializing the service
        const val ACTION_INIT_SERVICE = "chromahub.rhythm.app.action.INIT_SERVICE"
        
        // Intent actions for sleep timer
        const val ACTION_START_SLEEP_TIMER = "chromahub.rhythm.app.action.START_SLEEP_TIMER"
        const val ACTION_STOP_SLEEP_TIMER = "chromahub.rhythm.app.action.STOP_SLEEP_TIMER"
        const val ACTION_EXTEND_SLEEP_TIMER = "chromahub.rhythm.app.action.EXTEND_SLEEP_TIMER"
        
        // Intent actions for equalizer
        const val ACTION_SET_EQUALIZER_ENABLED = "chromahub.rhythm.app.action.SET_EQUALIZER_ENABLED"
        const val ACTION_SET_EQUALIZER_BAND = "chromahub.rhythm.app.action.SET_EQUALIZER_BAND"
        const val ACTION_SET_BASS_BOOST = "chromahub.rhythm.app.action.SET_BASS_BOOST"
        const val ACTION_SET_VIRTUALIZER = "chromahub.rhythm.app.action.SET_VIRTUALIZER"
        const val ACTION_SET_MONO_AUDIO = "chromahub.rhythm.app.action.SET_MONO_AUDIO"
        const val ACTION_APPLY_EQUALIZER_PRESET = "chromahub.rhythm.app.action.APPLY_EQUALIZER_PRESET"
        const val ACTION_GET_EQUALIZER_DIAGNOSTICS = "chromahub.rhythm.app.action.GET_EQUALIZER_DIAGNOSTICS"
        
        // Widget control actions
        const val ACTION_PLAY_PAUSE = "chromahub.rhythm.app.action.PLAY_PAUSE"
        const val ACTION_SKIP_NEXT = "chromahub.rhythm.app.action.SKIP_NEXT"
        const val ACTION_SKIP_PREVIOUS = "chromahub.rhythm.app.action.SKIP_PREVIOUS"
        const val ACTION_TOGGLE_FAVORITE = "chromahub.rhythm.app.action.TOGGLE_FAVORITE"
        const val ACTION_TOGGLE_SHUFFLE = "chromahub.rhythm.app.action.TOGGLE_SHUFFLE"
        const val ACTION_TOGGLE_REPEAT = "chromahub.rhythm.app.action.TOGGLE_REPEAT"
        
        // Broadcast actions for status updates
        const val BROADCAST_SLEEP_TIMER_STATUS = "chromahub.rhythm.app.broadcast.SLEEP_TIMER_STATUS"
        const val EXTRA_TIMER_ACTIVE = "timer_active"
        const val EXTRA_REMAINING_TIME = "remaining_time"
        const val EXTRA_TOTAL_TIME = "total_time"

        // Broadcast actions for shuffle updates
        const val ACTION_SHUFFLE_STATE_CHANGED = "chromahub.rhythm.app.action.SHUFFLE_STATE_CHANGED"
        const val EXTRA_SHUFFLE_ENABLED = "shuffle_enabled"
        
        // Audio session ID
        const val ACTION_GET_AUDIO_SESSION_ID = "chromahub.rhythm.app.action.GET_AUDIO_SESSION_ID"
        const val BROADCAST_AUDIO_SESSION_ID = "chromahub.rhythm.app.broadcast.AUDIO_SESSION_ID"
        const val EXTRA_AUDIO_SESSION_ID = "audio_session_id"
        
        // Mute/Unmute actions (Media3 1.9.0 feature)
        const val ACTION_MUTE = "chromahub.rhythm.app.action.MUTE"
        const val ACTION_UNMUTE = "chromahub.rhythm.app.action.UNMUTE"
        const val ACTION_TOGGLE_MUTE = "chromahub.rhythm.app.action.TOGGLE_MUTE"

        // Zero-volume pause/resume broadcasts — sent by service, received by UI to show/dismiss dialog
        const val ACTION_ZERO_VOLUME_PAUSE = "chromahub.rhythm.app.action.ZERO_VOLUME_PAUSE"
        const val ACTION_ZERO_VOLUME_RESUME = "chromahub.rhythm.app.action.ZERO_VOLUME_RESUME"

        // Playback custom commands
        const val REPEAT_MODE_ALL = "repeat_all"
        const val REPEAT_MODE_ONE = "repeat_one"
        const val REPEAT_MODE_OFF = "repeat_off"
        const val SHUFFLE_MODE_ON = "shuffle_on"
        const val SHUFFLE_MODE_OFF = "shuffle_off"
        const val FAVORITE_ON = "favorite_on"
        const val FAVORITE_OFF = "favorite_off"
        const val UPDATE_CURRENT_ITEM_METADATA = QueueTimelinePolicy.CMD_UPDATE_CURRENT_ITEM_METADATA
    }

    override fun onCreate() {
        super.onCreate()
        instanceForWidgetAndLyricsOnly = this
        Log.d(TAG, "Service created")

        setMediaNotificationProvider(
            androidx.media3.session.DefaultMediaNotificationProvider(applicationContext).apply {
                setSmallIcon(chromahub.rhythm.app.R.drawable.ic_notification)
            }
        )

        // Create notification channel first (required for Android 8.0+)
        createNotificationChannel()

        // Initialize settings manager (fast operation)
        appSettings = AppSettings.getInstance(applicationContext)
        
        // Initialize preloader
        preloadController = PreloadController(applicationContext, appSettings)
        
        // Initialize Rhythm audio processors early (before player creation)
        try {
            val initialBypass = shouldBypassDspForRoutingOrLiteMode()
            rhythmBassBoostProcessor = chromahub.rhythm.app.infrastructure.audio.RhythmBassBoostProcessor().apply {
                setEnabled(!initialBypass && appSettings.bassBoostEnabled.value)
                setStrength(appSettings.bassBoostStrength.value.toShort())
            }
            rhythmSpatializationProcessor = chromahub.rhythm.app.infrastructure.audio.RhythmSpatializationProcessor().apply {
                setEnabled(!initialBypass && appSettings.virtualizerEnabled.value)
                setStrength(appSettings.virtualizerStrength.value.toShort())
            }
            rhythmMonoAudioProcessor = chromahub.rhythm.app.infrastructure.audio.RhythmMonoAudioProcessor().apply {
                setEnabled(!initialBypass && appSettings.monoAudioEnabled.value)
            }
            val viperRepo = chromahub.rhythm.app.infrastructure.audio.viper.ViperSettingsRepository.getInstance(applicationContext)
            rhythmViperProcessor = chromahub.rhythm.app.infrastructure.audio.viper.ViperAudioProcessor().apply {
                setApplicationContext(applicationContext)
                setForcedBypass(initialBypass)
                updateConfig(viperRepo.configFlow.value)
            }
            rhythmParametricEqProcessor = chromahub.rhythm.app.infrastructure.audio.peq.RhythmParametricEqAudioProcessor().also {
                syncParametricEqFromSettings(it)
            }
            musicHapticsController = chromahub.rhythm.app.infrastructure.audio.haptics.MusicHapticsController(applicationContext).apply {
                val initialMode = chromahub.rhythm.app.infrastructure.audio.haptics.MusicHapticsMode.entries
                    .firstOrNull { it.name == appSettings.playbackPrefs.musicHapticsMode.value }
                    ?: chromahub.rhythm.app.infrastructure.audio.haptics.MusicHapticsMode.BASS_AND_BEATS
                val initialHapticsEnabled = LiteModePolicy.resolveMusicHapticsActive(
                    baseMusicHapticsEnabled = appSettings.playbackPrefs.musicHapticsEnabled.value,
                    isBitPerfectRouting = appSettings.audioRoutingMode.value == "app",
                    state = appSettings.liteModeState.value
                )
                updateConfig(
                    chromahub.rhythm.app.infrastructure.audio.haptics.MusicHapticsConfig(
                        enabled = initialHapticsEnabled,
                        intensityScale = appSettings.playbackPrefs.musicHapticsIntensity.value,
                        mode = initialMode,
                        muteOnExternalOutput = appSettings.playbackPrefs.musicHapticsMuteOnExternal.value,
                        useSystemHapticGenerator = appSettings.playbackPrefs.musicHapticsUseSystemGenerator.value
                    )
                )
            }
            serviceScope.launch {
                kotlinx.coroutines.flow.combine<Any, Pair<chromahub.rhythm.app.infrastructure.audio.haptics.MusicHapticsConfig, Boolean>>(
                    listOf(
                        appSettings.playbackPrefs.musicHapticsEnabled,
                        appSettings.playbackPrefs.musicHapticsIntensity,
                        appSettings.playbackPrefs.musicHapticsMode,
                        appSettings.playbackPrefs.musicHapticsMuteOnExternal,
                        appSettings.playbackPrefs.musicHapticsUseSystemGenerator,
                        appSettings.audioRoutingMode,
                        appSettings.liteModeState
                    )
                ) { values ->
                    val enabled = values[0] as Boolean
                    val intensity = values[1] as Float
                    val modeName = values[2] as String
                    val muteExternal = values[3] as Boolean
                    val useSystemGenerator = values[4] as Boolean
                    val routing = values[5] as String
                    val liteState = values[6] as LiteModePolicy.EffectiveState
                    val bitPerfect = routing == "app"
                    val effectiveEnabled = LiteModePolicy.resolveMusicHapticsActive(
                        baseMusicHapticsEnabled = enabled,
                        isBitPerfectRouting = bitPerfect,
                        state = liteState
                    )
                    val mode = chromahub.rhythm.app.infrastructure.audio.haptics.MusicHapticsMode.entries
                        .firstOrNull { it.name == modeName }
                        ?: chromahub.rhythm.app.infrastructure.audio.haptics.MusicHapticsMode.BASS_AND_BEATS
                    chromahub.rhythm.app.infrastructure.audio.haptics.MusicHapticsConfig(
                        enabled = effectiveEnabled,
                        intensityScale = intensity,
                        mode = mode,
                        muteOnExternalOutput = muteExternal,
                        useSystemHapticGenerator = useSystemGenerator
                    ) to bitPerfect
                }.collect { (cfg, bitPerfect) ->
                    musicHapticsController?.isBitPerfectActive = bitPerfect
                    musicHapticsController?.updateConfig(cfg)
                }
            }
            serviceScope.launch {
                viperRepo.configFlow.collect { newConfig ->
                    rhythmViperProcessor?.updateConfig(newConfig)
                }
            }
            isBassBoostAvailable = true
            appSettings.setBassBoostAvailable(true)
            Log.d(TAG, "Rhythm audio processors initialized early with saved settings (mono=${appSettings.monoAudioEnabled.value}, bass=${appSettings.bassBoostEnabled.value}, spatial=${appSettings.virtualizerEnabled.value})")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Rhythm processors", e)
            rhythmBassBoostProcessor = null
            rhythmSpatializationProcessor = null
            rhythmMonoAudioProcessor = null
            rhythmViperProcessor = null
            isBassBoostAvailable = false
            appSettings.setBassBoostAvailable(false)
        }
        
        // Initialize status broadcaster for Tasker/KWGT
        statusBroadcaster = chromahub.rhythm.app.utils.StatusBroadcaster(applicationContext)
        statusBarLyricController = StatusBarLyricController(applicationContext, CHANNEL_ID)
        discordPresenceController = chromahub.rhythm.app.infrastructure.network.presence.DiscordPresenceFactory.create(applicationContext)

        // Register BroadcastReceiver for favorite changes
        androidx.core.content.ContextCompat.registerReceiver(
            this,
            favoriteChangeReceiver,
            IntentFilter("chromahub.rhythm.app.action.FAVORITE_CHANGED"),
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val volumeFilter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        androidx.core.content.ContextCompat.registerReceiver(
            this,
            volumeChangeReceiver,
            volumeFilter,
            androidx.core.content.ContextCompat.RECEIVER_EXPORTED
        )

        try {
            val btFilter = IntentFilter().apply {
                addAction("android.bluetooth.a2dp.profile.action.CODEC_CONFIG_CHANGED")
                addAction(android.bluetooth.BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
                addAction(android.bluetooth.BluetoothA2dp.ACTION_PLAYING_STATE_CHANGED)
                addAction(android.media.AudioManager.ACTION_HEADSET_PLUG)
                addAction(android.media.AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            }
            androidx.core.content.ContextCompat.registerReceiver(
                this,
                btReceiver,
                btFilter,
                androidx.core.content.ContextCompat.RECEIVER_EXPORTED
            )

            val serviceWeakRef = java.lang.ref.WeakReference(this)
            btProxy = chromahub.rhythm.app.util.BtCodecInfo.getCodec(applicationContext) { info ->
                val svc = serviceWeakRef.get() ?: return@getCodec
                if (info != null) {
                    svc.btInfo = info
                    Log.d(TAG, "First Bluetooth codec config: ${svc.btInfo}")
                    svc.updatePlaybackQuality()
                }
            }

            val audioManager = applicationContext.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            val callback = ServiceAudioDeviceCallback(
                serviceRef = java.lang.ref.WeakReference(this),
                appContext = applicationContext,
                appSettings = appSettings
            )
            val callbackHandler = android.os.Handler(android.os.Looper.getMainLooper())
            audioDeviceCallback = callback
            audioDeviceCallbackHandler = callbackHandler
            audioManager?.registerAudioDeviceCallback(callback, callbackHandler)
            syncExternalOutputHapticsMute(audioManager)
            serviceScope.launch {
                chromahub.rhythm.app.infrastructure.audio.peq.AutoEqController.syncForActiveOutputDevice(
                    applicationContext,
                    appSettings
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up Bluetooth codec and audio device monitoring", e)
        }

        try {
            // Initialize core components on main thread (required for media service)
            initializePlayer()
            createCustomCommands()

            // Create the media session (required synchronously)
            mediaSession = createMediaSession()
            serviceScope.launch {
                kotlinx.coroutines.flow.combine(
                    appSettings.notificationShowFavorite,
                    appSettings.notificationShowShuffle,
                    appSettings.notificationShowRepeat
                ) { showFav, showShuffle, showRepeat ->
                    Triple(showFav, showShuffle, showRepeat)
                }.collect {
                    updateCustomLayoutSmart()
                }
            }

            // Initialize controller asynchronously to avoid blocking
            createController()
            SessionMarker.updateBreadcrumb(applicationContext, "service_created")

            if (::player.isInitialized && player.isPlaying) {
                startPlaybackMonitorLoop()
            } else {
                scheduleRhythmGuardTimeoutResumeIfNeeded()
                scheduleIdleShutdownIfNeeded()
            }

            updateForegroundNotification(
                getString(chromahub.rhythm.app.R.string.service_rhythm_music),
                getString(chromahub.rhythm.app.R.string.service_ready)
            )

            Log.d(TAG, "Service initialized successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing service", e)
            updateForegroundNotification(
                getString(chromahub.rhythm.app.R.string.service_rhythm_music),
                getString(chromahub.rhythm.app.R.string.service_init_failed)
            )
        }
    }
    
    private suspend fun computeTodayListeningMinutes(): Int {
        val statsRepository = PlaybackStatsRepository.getInstance(applicationContext)
        val todaySummary = runCatching {
            statsRepository.loadSummary(StatsTimeRange.TODAY)
        }.getOrNull()
        val dbDurationMs = todaySummary?.totalDurationMs ?: 0L
        val totalMs = dbDurationMs + rhythmGuardInFlightElapsedMs
        return (totalMs / 60000L).toInt().coerceAtLeast(0)
    }

    private fun sampleStreamHealthAndGuardTick(
        isPlaying: Boolean,
        nowElapsed: Long = android.os.SystemClock.elapsedRealtime()
    ) {
        if (!::player.isInitialized) return
        val mediaId = player.currentMediaItem?.mediaId
        val pos = player.currentPosition
        if (::rhythmPlayerEngine.isInitialized) {
            if (mediaId != rhythmGuardTrackedMediaId) {
                rhythmPlayerEngine.resetStreamHealth()
            }
            rhythmPlayerEngine.sampleStreamHealth(pos, nowElapsed, isPlaying)
            val (driftPpm, glitchCount) = rhythmPlayerEngine.getStreamHealthSnapshot()
            _streamHealthSnapshot.value = StreamHealthSnapshot(driftPpm, glitchCount)
        }
        if (mediaId != rhythmGuardTrackedMediaId) {
            rhythmGuardTrackedMediaId = mediaId
            rhythmGuardInFlightElapsedMs = 0L
            rhythmGuardLastTickMs = if (isPlaying) nowElapsed else 0L
        } else {
            val prevTick = rhythmGuardLastTickMs
            if (prevTick > 0L) {
                val delta = (nowElapsed - prevTick).coerceIn(0L, 15_000L)
                rhythmGuardInFlightElapsedMs += delta
            }
            rhythmGuardLastTickMs = if (isPlaying) nowElapsed else 0L
        }
    }

    private suspend fun evaluateRhythmGuardDuringPlayback() {
        val mode = appSettings.rhythmGuardMode.value
        if (!ServiceIdlePolicy.shouldEvaluateRhythmGuard(true, mode, AppSettings.RHYTHM_GUARD_MODE_OFF)) {
            return
        }
        val now = System.currentTimeMillis()
        val timeoutUntil = appSettings.rhythmGuardTimeoutUntilMs.value
        val cooldownUntil = appSettings.rhythmGuardTimeoutCooldownUntilMs.value
        if (timeoutUntil > 0L && now >= timeoutUntil && cooldownUntil <= 0L) {
            val cooldownMinutes = appSettings.rhythmGuardPostTimeoutCooldownMinutes.value.coerceIn(1, 60)
            val cooldownUntilMs = now + cooldownMinutes.toLong() * 60_000L
            val currentMinutes = computeTodayListeningMinutes()
            appSettings.setRhythmGuardTimeoutCooldownWithLimit(cooldownUntilMs, currentMinutes + 15)
            appSettings.clearRhythmGuardListeningTimeout()
            cancelRhythmGuardTimerNotification()
        } else if (now < timeoutUntil) {
            wasPlayingBeforeTimeout = true
            player.pause()
        } else if (now >= cooldownUntil) {
            if (cooldownUntil > 0L) {
                appSettings.clearRhythmGuardTimeoutCooldown()
            }
            val age = appSettings.rhythmGuardAge.value
            val policy = appSettings.getRhythmGuardPolicy(age)
            val alertThresholdMinutes = appSettings.rhythmGuardAlertThresholdMinutes.value
            val effectiveLimitMinutes = if (mode == AppSettings.RHYTHM_GUARD_MODE_AUTO) {
                policy.recommendedDailyMinutes
            } else if (alertThresholdMinutes > 0) {
                alertThresholdMinutes
            } else {
                policy.recommendedDailyMinutes
            }

            val currentMinutes = computeTodayListeningMinutes()
            if (currentMinutes <= effectiveLimitMinutes && appSettings.rhythmGuardNextAllowedLimitMinutes.value != 0) {
                appSettings.setRhythmGuardNextAllowedLimitMinutes(0)
            }

            val nextAllowedLimit = appSettings.rhythmGuardNextAllowedLimitMinutes.value
            val activeLimit = if (nextAllowedLimit > effectiveLimitMinutes) {
                nextAllowedLimit
            } else {
                effectiveLimitMinutes
            }

            if (currentMinutes > activeLimit) {
                val breakResumeMinutes = appSettings.rhythmGuardBreakResumeMinutes.value.coerceIn(1, 180)
                val newTimeoutUntilMs = now + breakResumeMinutes * 60_000L
                val formattedToday = rhythmGuardFormatDurationFromMinutes(currentMinutes)
                val formattedLimit = rhythmGuardFormatDurationFromMinutes(effectiveLimitMinutes)
                val timeoutReason = getString(
                    chromahub.rhythm.app.R.string.settings_rhythm_guard_timeout_reason_auto,
                    formattedToday,
                    formattedLimit
                )

                appSettings.setRhythmGuardListeningTimeout(
                    untilEpochMs = newTimeoutUntilMs,
                    reason = timeoutReason,
                    startedAtEpochMs = now
                )

                if (appSettings.rhythmGuardAlertNotificationsEnabled.value) {
                    showRhythmGuardAlertNotification(
                        title = getString(chromahub.rhythm.app.R.string.settings_rhythm_guard_notification_alert_title),
                        text = timeoutReason,
                        riskLevel = "HIGH"
                    )
                }

                if (appSettings.rhythmGuardTimerNotificationsEnabled.value) {
                    showRhythmGuardTimerNotification(
                        title = getString(chromahub.rhythm.app.R.string.settings_rhythm_guard_notification_timer_active_title),
                        text = getString(
                            chromahub.rhythm.app.R.string.settings_rhythm_guard_notification_timer_active_text,
                            rhythmGuardFormatDurationFromMinutes(breakResumeMinutes)
                        ),
                        remainingSeconds = breakResumeMinutes.toLong() * 60L,
                        totalSeconds = breakResumeMinutes.toLong() * 60L
                    )
                }

                if (player.isPlaying) {
                    wasPlayingBeforeTimeout = true
                    player.pause()
                }
                try {
                    RhythmGuardTimeoutActivity.start(
                        context = applicationContext,
                        reason = timeoutReason,
                        timeoutUntilMs = newTimeoutUntilMs,
                        timeoutStartedAtMs = now
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to start RhythmGuardTimeoutActivity from background", e)
                }
            }
        }
    }

    private fun startPlaybackMonitorLoop() {
        if (playbackMonitorJob?.isActive == true) return
        if (!::player.isInitialized || !ServiceIdlePolicy.shouldRunPlaybackMonitor(player.isPlaying)) return
        playbackMonitorJob = serviceScope.launch {
            while (isActive && ::player.isInitialized && ServiceIdlePolicy.shouldRunPlaybackMonitor(player.isPlaying)) {
                try {
                    sampleStreamHealthAndGuardTick(isPlaying = true)
                    evaluateRhythmGuardDuringPlayback()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Error in playback monitor loop", e)
                }
                delay(ServiceIdlePolicy.PLAYBACK_MONITOR_INTERVAL_MS)
            }
        }
    }

    private fun stopPlaybackMonitorLoop() {
        playbackMonitorJob?.cancel()
        playbackMonitorJob = null
        if (::player.isInitialized) {
            sampleStreamHealthAndGuardTick(isPlaying = false)
        }
    }

    private fun scheduleRhythmGuardTimeoutResumeIfNeeded() {
        rhythmGuardTimeoutResumeJob?.cancel()
        if (!wasPlayingBeforeTimeout) return
        if (appSettings.rhythmGuardMode.value == AppSettings.RHYTHM_GUARD_MODE_OFF) return
        val timeoutUntil = appSettings.rhythmGuardTimeoutUntilMs.value
        val now = System.currentTimeMillis()
        if (timeoutUntil <= 0L) return
        rhythmGuardTimeoutResumeJob = serviceScope.launch {
            val waitMs = (timeoutUntil - now).coerceAtLeast(0L)
            if (waitMs > 0L) delay(waitMs)
            val currentTimeoutUntil = appSettings.rhythmGuardTimeoutUntilMs.value
            val currentCooldownUntil = appSettings.rhythmGuardTimeoutCooldownUntilMs.value
            val expiredNow = System.currentTimeMillis()
            if (currentTimeoutUntil > 0L && expiredNow >= currentTimeoutUntil && currentCooldownUntil <= 0L) {
                val cooldownMinutes = appSettings.rhythmGuardPostTimeoutCooldownMinutes.value.coerceIn(1, 60)
                val cooldownUntilMs = expiredNow + cooldownMinutes.toLong() * 60_000L
                val currentMinutes = computeTodayListeningMinutes()
                appSettings.setRhythmGuardTimeoutCooldownWithLimit(cooldownUntilMs, currentMinutes + 15)
                appSettings.clearRhythmGuardListeningTimeout()
                cancelRhythmGuardTimerNotification()
                if (wasPlayingBeforeTimeout && ::player.isInitialized) {
                    wasPlayingBeforeTimeout = false
                    player.play()
                }
            }
        }
    }

    private fun cancelIdleShutdown() {
        idleShutdownJob?.cancel()
        idleShutdownJob = null
    }

    private fun scheduleIdleShutdownIfNeeded() {
        if (!::player.isInitialized) return
        if (!ServiceIdlePolicy.shouldScheduleIdleShutdown(player.isPlaying, player.playWhenReady)) {
            cancelIdleShutdown()
            return
        }
        if (idleShutdownJob?.isActive == true) return
        idleShutdownJob = serviceScope.launch {
            while (isActive) {
                if (RhythmApplication.isUiForeground.value) {
                    RhythmApplication.isUiForeground.first { !it }
                }
                delay(ServiceIdlePolicy.IDLE_SHUTDOWN_DELAY_MS)
                if (!isActive || !::player.isInitialized) return@launch
                if (ServiceIdlePolicy.shouldExecuteIdleShutdown(
                        isPlaying = player.isPlaying,
                        playWhenReady = player.playWhenReady,
                        isUiInForeground = RhythmApplication.isUiForeground.value
                    )
                ) {
                    Log.d(TAG, "Idle grace period elapsed in background; persisting state and stopping MediaPlaybackService")
                    if (appSettings.queuePersistenceEnabled.value) {
                        val currentIndex = player.currentMediaItemIndex
                        if (currentIndex != C.INDEX_UNSET) {
                            appSettings.setSavedQueueIndex(currentIndex)
                            appSettings.setSavedPlaybackPosition(player.currentPosition)
                        }
                    }
                    if (::transitionController.isInitialized) {
                        transitionController.cancelPendingTransition()
                    }
                    SessionMarker.updateBreadcrumb(applicationContext, "service_idle_stop")
                    (getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.cancel(NOTIFICATION_ID)
                    ServiceCompat.stopForeground(this@MediaPlaybackService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@launch
                }
                if (player.isPlaying || player.playWhenReady) {
                    return@launch
                }
            }
        }
    }

    private fun createNotificationChannel() {
val channel = NotificationChannel(
    CHANNEL_ID,
    getString(chromahub.rhythm.app.R.string.media3_notification_channel_name),
    NotificationManager.IMPORTANCE_LOW
).apply {
    description = getString(chromahub.rhythm.app.R.string.media3_notification_channel_description)
    setShowBadge(false)
}

val sleepTimerChannel = NotificationChannel(
    SLEEP_TIMER_CHANNEL_ID,
    getString(chromahub.rhythm.app.R.string.notification_sleep_timer_channel_name),
    NotificationManager.IMPORTANCE_DEFAULT
).apply {
    description = getString(chromahub.rhythm.app.R.string.notification_sleep_timer_channel_desc)
    setShowBadge(false)
    enableVibration(false)
}

val notificationManager = getSystemService(NotificationManager::class.java)
notificationManager.createNotificationChannel(channel)
notificationManager.createNotificationChannel(sleepTimerChannel)
    }
    
    private fun startForegroundWithNotification(title: String = "Rhythm Music", content: String = "Rhythm is starting.") {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(chromahub.rhythm.app.R.drawable.ic_notification)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()

        // CRITICAL: startForeground() MUST be called within 5 seconds when service is
        // started via startForegroundService(), or Android will ANR the app.
        // Even if an exception occurs, we must attempt the call.
        var foregroundStartSucceeded = false
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                super.startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                super.startForeground(NOTIFICATION_ID, notification)
            }
            foregroundStartSucceeded = true
            Log.d(TAG, "Started foreground service: $title - $content")
        } catch (e: Exception) {
            Log.e(TAG, "startForeground() failed with exception: ${e.javaClass.simpleName}: ${e.message}", e)
            
            // Check if this is a background restriction issue
            val isForegroundRestricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                e.javaClass.name.contains("ForegroundServiceStartNotAllowedException")
            
            if (isForegroundRestricted) {
                Log.w(TAG, "Foreground service start blocked by system (background restriction). Service will run with standard notification.")
                // In this case, we can't satisfy the startForegroundService() contract,
                // but we'll continue anyway and show a regular notification.
                // This is not ideal but better than crashing.
            } else {
                // For other exceptions, log them but try to continue
                Log.w(TAG, "Unexpected exception during startForeground(), will attempt notification fallback.", e)
            }
            
            // Attempt to show notification as fallback (will not satisfy startForegroundService contract)
            try {
                val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.notify(NOTIFICATION_ID, notification)
                Log.w(TAG, "Posted notification as fallback. Service may experience issues on some Android versions.")
            } catch (notifyError: Exception) {
                Log.e(TAG, "Failed to post fallback notification", notifyError)
            }
        }
        
        if (!foregroundStartSucceeded) {
            Log.w(TAG, "WARNING: startForeground() was not successfully called. This service may be terminated if it stays in background.")
        }
    }

    private fun updateForegroundNotification(title: String, content: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(chromahub.rhythm.app.R.drawable.ic_notification)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
        Log.d(TAG, "Updated foreground notification: $title - $content")
    }
    
    private fun initializePlayer() {
        // Initialize RhythmPlayerEngine for crossfade support
        val audioRoutingMode = appSettings.audioRoutingMode.value
        Log.d(TAG, "Initializing player (routing: $audioRoutingMode)")
        rhythmPlayerEngine = RhythmPlayerEngine(
            applicationContext,
            bassBoostProcessor = rhythmBassBoostProcessor,
            spatializationProcessor = rhythmSpatializationProcessor,
            monoProcessor = rhythmMonoAudioProcessor,
            viperProcessor = rhythmViperProcessor,
            parametricEqProcessor = rhythmParametricEqProcessor,
            hapticsController = musicHapticsController,
            preloadController = if (::preloadController.isInitialized) preloadController else null
        )
        rhythmPlayerEngine.initialize()
        serviceScope.launch {
            rhythmPlayerEngine.currentEngineFormat.collect {
                applyUsbExclusiveRoutingPreference()
                updatePlaybackQuality()
            }
        }
        serviceScope.launch {
            rhythmPlayerEngine.pipelineTelemetry.collect { telemetry ->
                val newChannels = telemetry.channelCount
                if (newChannels > 0) {
                    val prevChannels = lastPlatformEqChannelCount
                    lastPlatformEqChannelCount = newChannels
                    if (prevChannels > 0 && prevChannels != newChannels && shouldAttachPlatformEqualizer()) {
                        Log.d(
                            TAG,
                            "AudioSink channel layout changed ($prevChannels -> $newChannels ch); " +
                                "reattaching platform equalizer to prevent stale channel state"
                        )
                        scheduleAudioEffectsSync(
                            applyBands = true,
                            useVolumeGuard = true,
                            forceReattach = true
                        )
                    }
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            serviceScope.launch {
                BitPerfectUsbAudioOutputProvider.activeStatus.collect {
                    updatePlaybackQuality()
                }
            }
        }
        applyUsbExclusiveRoutingPreference()
        
        // The master player is exposed to MediaSession and used everywhere
        player = wrapPlayer(rhythmPlayerEngine.masterPlayer)
        
        // Restore saved shuffle and repeat states on startup
        if (appSettings.shuffleModePersistence.value) {
            val savedShuffle = appSettings.savedShuffleState.value
            val useExoPlayerShuffle = appSettings.shuffleUsesExoplayer.value
            player.shuffleModeEnabled = savedShuffle && useExoPlayerShuffle
            Log.d(TAG, "Restored player shuffle mode: ${player.shuffleModeEnabled} (useExoPlayerShuffle=$useExoPlayerShuffle)")
        }
        if (appSettings.repeatModePersistence.value) {
            player.repeatMode = appSettings.savedRepeatMode.value
            Log.d(TAG, "Restored player repeat mode: ${player.repeatMode}")
        }
        
        // Register player swap listener for crossfade transitions
        val swapListener: (Player) -> Unit = { newPlayer ->
            Log.d(TAG, "Player swapped during crossfade transition")
            val oldPlayer = player
            val wrappedNewPlayer = wrapPlayer(newPlayer)
            player = wrappedNewPlayer
            
            // Move the service-level player listener to the new player
            playerListener?.let { listener ->
                oldPlayer.removeListener(listener)
                wrappedNewPlayer.addListener(listener)
            }
            
            // Update the MediaSession to use the new player
            mediaSession?.player = wrappedNewPlayer
            
            // Force custom layout update for the new player
            scheduleCustomLayoutUpdate(50)
            
            // Update widget with current song info
            updateWidgetFromMediaItem(newPlayer.currentMediaItem)

            handleActiveTrackChanged(
                mediaItem = newPlayer.currentMediaItem,
                reason = Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED
            )

            updatePlaybackQuality()
            
            // Reinitialize audio effects with new session ID if session changed
            val newSessionId = (newPlayer as? ExoPlayer)?.audioSessionId ?: 0
            if (newSessionId != 0 && (!audioEffectsInitialized || currentAudioEffectsSessionId != newSessionId)) {
                initializeAudioEffects()
            }
        }
        playerSwapListener = swapListener
        rhythmPlayerEngine.addPlayerSwapListener(swapListener)
            
        // Add listener to initialize audio effects when session ID is ready and handle errors
        // Store reference for proper cleanup in onDestroy
        playerListener = object : Player.Listener {
            override fun onRepeatModeChanged(repeatMode: Int) {
                this@MediaPlaybackService.onRepeatModeChanged(repeatMode)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                this@MediaPlaybackService.onShuffleModeEnabledChanged(shuffleModeEnabled)
            }

            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                val snapshot = QueueTimelinePolicy.captureQueueStructure(player)
                val structureChanged = if (::preloadController.isInitialized) {
                    val changed = QueueTimelinePolicy.hasQueueStructureChanged(
                        previous = lastPreloadedQueueSnapshot,
                        current = snapshot,
                        requireSameCurrentIndex = false
                    )
                    lastPreloadedQueueSnapshot = snapshot
                    if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED && !changed) {
                        return
                    }
                    val mediaItems = mutableListOf<MediaItem>()
                    for (i in 0 until player.mediaItemCount) {
                        mediaItems.add(player.getMediaItemAt(i))
                    }
                    preloadController.addOrUpdateQueue(mediaItems, player.currentMediaItemIndex)
                    changed
                } else {
                    reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED
                }
                if (appSettings.broadcastStatusEnabled.value && structureChanged && player.mediaItemCount > 0) {
                    statusBroadcaster.broadcastQueueChanged(
                        queueSize = player.mediaItemCount,
                        queuePosition = player.currentMediaItemIndex
                    )
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && getPlayerAudioSessionId() != 0) {
                    val currentSessionId = getPlayerAudioSessionId()
                    val needsInit = !audioEffectsInitialized || currentAudioEffectsSessionId != currentSessionId
                    if (needsInit) {
                        Log.d(TAG, "Player ready with new session ID $currentSessionId, initializing effects")
                        initializeAudioEffects()

                        serviceScope.launch {
                            delay(200)
                            if (isServiceDestroyed) return@launch
                            syncRhythmProcessorsFromSettings()

                            delay(100)
                            if (isServiceDestroyed) return@launch
                            Log.d(TAG, "Re-applying Rhythm processor settings for cold boot fix")
                            syncRhythmProcessorsFromSettings()
                        }
                    }
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (playWhenReady) {
                    cancelIdleShutdown()
                    val now = System.currentTimeMillis()
                    if (appSettings.rhythmGuardTimeoutUntilMs.value > now) {
                        Log.d(TAG, "Blocking player start due to active Rhythm Guard timeout")
                        try {
                            // Force pause to prevent playback
                            player.pause()
                        } catch (e: Exception) {
                            Log.w(TAG, "Failed to pause player while enforcing Rhythm Guard", e)
                        }
                    }
                } else if (!player.isPlaying) {
                    scheduleIdleShutdownIfNeeded()
                }
            }
            
            override fun onPlayerError(error: PlaybackException) {
                handlePlaybackError(error)
            }
            
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                musicHapticsController?.isPlaybackActive = isPlaying
                SessionMarker.updateBreadcrumb(
                    applicationContext,
                    if (isPlaying) "playback_playing" else "playback_paused"
                )
                if (isPlaying) {
                    cancelIdleShutdown()
                    rhythmGuardTimeoutResumeJob?.cancel()
                    startPlaybackMonitorLoop()
                } else {
                    stopPlaybackMonitorLoop()
                    statusBarLyricController?.clear()
                    scheduleRhythmGuardTimeoutResumeIfNeeded()
                    if (!player.playWhenReady) {
                        scheduleIdleShutdownIfNeeded()
                    }
                }
                syncDiscordPresence(isPlaying = isPlaying, mediaItem = player.currentMediaItem)
                
                // Broadcast status for Tasker/KWGT/automation apps
                if (appSettings.broadcastStatusEnabled.value) {
                    statusBroadcaster.broadcastPlaystateChanged(
                        isPlaying = isPlaying,
                        position = player.currentPosition,
                        song = player.currentMediaItem?.let(::convertMediaItemToSong),
                        queueSize = player.mediaItemCount,
                        queuePosition = player.currentMediaItemIndex,
                        bluetoothLyricsMode = appSettings.bluetoothLyricsEnabled.value
                    )
                }

                // Persist playback position when paused and queue persistence is enabled
                if (!isPlaying && appSettings.queuePersistenceEnabled.value) {
                    val currentIndex = player.currentMediaItemIndex
                    if (currentIndex != androidx.media3.common.C.INDEX_UNSET) {
                        appSettings.setSavedQueueIndex(currentIndex)
                        appSettings.setSavedPlaybackPosition(player.currentPosition)
                        Log.d(TAG, "Persisted queue index $currentIndex and position ${player.currentPosition} on pause")
                    }
                }
            }
            
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (
                    QueueTimelinePolicy.shouldIgnoreMetadataOnlyTransition(
                        reason = reason,
                        currentMediaId = mediaItem?.mediaId,
                        lastHandledMediaId = lastHandledPlayerTransitionMediaId
                    )
                ) {
                    Log.d(TAG, "Ignoring metadata-only player transition for mediaId=${mediaItem?.mediaId}")
                    return
                }

                handleActiveTrackChanged(mediaItem, reason)
            }
            
            // NEW in Media3 1.9.0: Monitor audio capabilities changes
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                Log.d(TAG, "Audio session ID changed: $audioSessionId")
                // Reinitialize audio effects with new session
                if (audioSessionId != 0) {
                    initializeAudioEffects()
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK && appSettings.broadcastStatusEnabled.value) {
                    statusBroadcaster.broadcastPlaystateChanged(
                        isPlaying = isPlaybackActiveForBroadcast(player),
                        position = newPosition.positionMs.coerceAtLeast(0L),
                        song = player.currentMediaItem?.let(::convertMediaItemToSong),
                        queueSize = player.mediaItemCount,
                        queuePosition = player.currentMediaItemIndex,
                        bluetoothLyricsMode = appSettings.bluetoothLyricsEnabled.value
                    )
                }
            }

            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                applyUsbExclusiveRoutingPreference()
            }
        }
        playerListener?.let { player.addListener(it) }
        
        // Initialize transition controller for crossfade scheduling
        transitionController = TransitionController(rhythmPlayerEngine, appSettings, applicationContext)
        transitionController.initialize()
        
        // Apply current settings
        applyPlayerSettings()
        
        // Try to initialize audio effects (might fail if session ID not ready)
        initializeAudioEffects()
        serviceScope.launch {
            appSettings.audioRoutingMode.drop(1).collect { routingMode ->
                applyUsbExclusiveRoutingPreference()
                if (routingMode == "app") {
                    Log.i(TAG, "Bit-Perfect audio routing activated: disabling audio DSP effects")
                    if (::rhythmPlayerEngine.isInitialized) {
                        rhythmPlayerEngine.applyReplayGainSettings(false)
                        rhythmPlayerEngine.setSkipSilenceEnabled(false)
                    }
                    scheduleAudioEffectsSync(
                        fullSessionSync = true,
                        applyBands = false,
                        useVolumeGuard = true
                    )
                } else {
                    Log.i(TAG, "Standard audio routing restored: re-applying user audio effects")
                    if (::rhythmPlayerEngine.isInitialized) {
                        rhythmPlayerEngine.applyReplayGainSettings(appSettings.replayGain.value)
                        rhythmPlayerEngine.setSkipSilenceEnabled(appSettings.skipSilenceEnabled.value)
                    }
                    scheduleAudioEffectsSync(
                        fullSessionSync = true,
                        applyBands = true,
                        useVolumeGuard = true
                    )
                }
                updatePlaybackQuality()
            }
        }

        // Collect replayGain setting reactively
        serviceScope.launch {
            kotlinx.coroutines.flow.combine<Any, Boolean>(
                listOf(
                    appSettings.replayGain,
                    appSettings.replayGainMode,
                    appSettings.replayGainDrc,
                    appSettings.replayGainPreamp,
                    appSettings.replayGainPreampUntagged,
                    appSettings.isOffloadEnforced
                )
            ) { values ->
                val enabled = values[0] as Boolean
                val offloadEnforced = values[5] as Boolean
                enabled && !offloadEnforced
            }.collect { effectiveEnabled ->
                val bypassed = shouldBypassDspForRoutingOrLiteMode()
                if (::rhythmPlayerEngine.isInitialized) {
                    rhythmPlayerEngine.applyReplayGainSettings(if (bypassed) false else effectiveEnabled)
                }
            }
        }

        serviceScope.launch {
            kotlinx.coroutines.flow.combine(
                appSettings.skipSilenceEnabled,
                appSettings.isOffloadEnforced
            ) { enabled, _ -> enabled }.collect { enabled ->
                if (::rhythmPlayerEngine.isInitialized) {
                    rhythmPlayerEngine.setSkipSilenceEnabled(if (shouldBypassDspForRoutingOrLiteMode()) false else enabled)
                }
            }
        }

        serviceScope.launch {
            var previousDoublePeq = appSettings.presetsPrefs.doublePrecisionPeqEnabled.value
            var previousEqEnabled = appSettings.equalizerEnabled.value
            var previousBypass = shouldBypassDspForRoutingOrLiteMode()
            kotlinx.coroutines.flow.combine<Any, List<Any>>(
                listOf(
                    appSettings.equalizerEnabled,
                    appSettings.equalizerBandLevels,
                    appSettings.presetsPrefs.parametricEqJson,
                    appSettings.presetsPrefs.doublePrecisionPeqEnabled,
                    appSettings.audioRoutingMode,
                    appSettings.isOffloadEnforced
                )
            ) { values ->
                val eqEnabled = values[0] as Boolean
                val doublePeq = values[3] as Boolean
                val routingMode = values[4] as String
                val offloadEnforced = values[5] as Boolean
                listOf(eqEnabled, doublePeq, routingMode, offloadEnforced)
            }.drop(1).collect { state ->
                val eqEnabled = state[0] as Boolean
                val doublePeq = state[1] as Boolean
                val routingMode = state[2] as String
                val offloadEnforced = state[3] as Boolean
                val bypassNow = routingMode == "app" || offloadEnforced
                syncParametricEqFromSettings()
                if (doublePeq != previousDoublePeq || eqEnabled != previousEqEnabled || bypassNow != previousBypass) {
                    previousDoublePeq = doublePeq
                    previousEqEnabled = eqEnabled
                    previousBypass = bypassNow
                    val shouldAttach = AudioEffectsCoordinator.shouldAttachPlatformEqualizer(
                        audioRoutingMode = routingMode,
                        doublePrecisionPeqEnabled = doublePeq,
                        equalizerEnabled = eqEnabled,
                        isOffloadEnforced = offloadEnforced
                    )
                    scheduleAudioEffectsSync(
                        applyBands = shouldAttach,
                        useVolumeGuard = true
                    )
                }
            }
        }

        serviceScope.launch {
            appSettings.isOffloadEnforced.drop(1).collect {
                syncRhythmProcessorsFromSettings()
                applyPlayerSettings()
            }
        }

        serviceScope.launch {
            appSettings.effectivePreloadLimit.collect { limit ->
                if (::preloadController.isInitialized) {
                    preloadController.updatePreloadLimit(limit)
                }
            }
        }

        serviceScope.launch {
            appSettings.isBackgroundMediaNetworkAllowed.collect { allowed ->
                if (!allowed) {
                    statusBarLyricController?.clear()
                }
            }
        }

        // Collect widget lyrics settings reactively
        serviceScope.launch {
            kotlinx.coroutines.flow.combine(
                appSettings.showLyricsTranslation,
                appSettings.showLyricsRomanization
            ) { _, _ -> }.collect {
                if (currentLyricTexts.isNotEmpty()) {
                    chromahub.rhythm.app.infrastructure.widget.glance.GlanceWidgetUpdater.updateLyrics(
                        this@MediaPlaybackService,
                        getProcessedLyricTexts(),
                        currentLyricIndex
                    )
                }
            }
        }
    }

    private inline fun <T> withEqualizerSafe(
        operation: String,
        defaultValue: T,
        block: (android.media.audiofx.Equalizer) -> T
    ): T {
        val eq = synchronized(equalizerHandleLock) { equalizer } ?: return defaultValue
        return try {
            block(eq)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Skipping equalizer $operation because effect is not initialized", e)
            defaultValue
        } catch (e: Exception) {
            Log.w(TAG, "Equalizer $operation failed", e)
            defaultValue
        }
    }

    private fun getEqualizerEnabledSafe(): Boolean {
        return withEqualizerSafe("enabled state read", false) { it.enabled }
    }

    private fun setEqualizerEnabledSafe(enabled: Boolean): Boolean {
        return withEqualizerSafe("enabled state write", false) { eq ->
            eq.enabled = enabled
            eq.enabled
        }
    }

    private fun shouldBypassDspForRoutingOrLiteMode(): Boolean {
        if (!::appSettings.isInitialized) return false
        return LiteModePolicy.shouldBypassAudioProcessing(
            isBitPerfectRouting = appSettings.audioRoutingMode.value == "app",
            state = appSettings.liteModeState.value
        )
    }

    private fun shouldAttachPlatformEqualizer(): Boolean {
        if (!::appSettings.isInitialized) return false
        return AudioEffectsCoordinator.shouldAttachPlatformEqualizer(
            audioRoutingMode = appSettings.audioRoutingMode.value,
            doublePrecisionPeqEnabled = appSettings.presetsPrefs.doublePrecisionPeqEnabled.value,
            equalizerEnabled = appSettings.equalizerEnabled.value,
            isOffloadEnforced = appSettings.isOffloadEnforced.value
        )
    }

    private fun zeroAttachedEqualizerBands() {
        withEqualizerSafe("zero bands", Unit) { eq ->
            val numberOfBands = eq.numberOfBands.toInt()
            for (i in 0 until numberOfBands) {
                eq.setBandLevel(i.toShort(), 0)
            }
        }
    }

    private fun releasePlatformEqualizerNow(reason: String): Boolean {
        val (eqToRelease, previousSessionId) = synchronized(equalizerHandleLock) {
            val current = equalizer
            val prevSession = attachedEqualizerSessionId
            equalizer = null
            attachedEqualizerSessionId = 0
            current to prevSession
        }
        if (eqToRelease == null) return false
        try {
            try {
                eqToRelease.enabled = false
            } catch (_: Exception) {
            }
            eqToRelease.release()
            Log.d(TAG, "Platform equalizer detached from session $previousSessionId ($reason)")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to release platform equalizer ($reason)", e)
        }
        return true
    }

    private fun attachPlatformEqualizerLocked(sessionId: Int): Boolean {
        if (sessionId <= 0 || isServiceDestroyed) return false
        return try {
            val created = android.media.audiofx.Equalizer(0, sessionId).apply {
                enabled = false
            }
            val keep = synchronized(equalizerHandleLock) {
                if (isServiceDestroyed) {
                    false
                } else {
                    equalizer = created
                    attachedEqualizerSessionId = sessionId
                    true
                }
            }
            if (!keep) {
                try {
                    created.release()
                } catch (_: Exception) {
                }
                return false
            }
            Log.d(TAG, "Platform equalizer attached for session $sessionId (${created.numberOfBands} bands, enabled=false)")
            true
        } catch (e: Exception) {
            Log.w(TAG, "Equalizer is not available on this device for session $sessionId: ${e.message}")
            synchronized(equalizerHandleLock) {
                equalizer = null
                attachedEqualizerSessionId = 0
            }
            false
        }
    }

    private fun resolveEqualizerGuardRestoreVolume(): Float {
        val engineUserVolume = if (::rhythmPlayerEngine.isInitialized) rhythmPlayerEngine.getUserVolume() else 0f
        return AudioEffectsCoordinator.resolveVolumeGuardRestoreTarget(
            pendingRestoreTarget = equalizerVolumeRestoreTarget,
            engineUserVolume = engineUserVolume,
            livePlayerVolume = if (::player.isInitialized) player.volume else 0f
        )
    }

    private fun canUseEqualizerVolumeGuard(): Boolean {
        if (isServiceDestroyed || !::player.isInitialized || !::rhythmPlayerEngine.isInitialized) return false
        if (!player.isPlaying || rhythmPlayerEngine.isTransitionRunning()) return false
        return resolveEqualizerGuardRestoreVolume() > 0f
    }

    private fun cancelActiveVolumeGuardOnMain() {
        val restoreVolume = equalizerVolumeRestoreTarget
        equalizerVolumeGuardGeneration++
        equalizerVolumeTransitionJob?.cancel()
        equalizerVolumeTransitionJob = null
        equalizerVolumeRestoreTarget = null
        activeVolumeGuardEnableTarget = null
        if (!isServiceDestroyed && restoreVolume != null && ::player.isInitialized && ::rhythmPlayerEngine.isInitialized) {
            if (!rhythmPlayerEngine.isTransitionRunning() && player.volume < restoreVolume) {
                try {
                    player.volume = restoreVolume
                } catch (_: Exception) {
                }
            }
            rhythmPlayerEngine.isInternalVolumeAdjustment = false
        }
    }

    private fun transitionPlatformEqualizerWithVolumeGuard(
        enable: Boolean,
        detachOnDisable: Boolean,
        forceRestart: Boolean = false
    ) {
        if (!forceRestart && activeVolumeGuardEnableTarget == enable && equalizerVolumeTransitionJob?.isActive == true) {
            return
        }

        val restoreVolume = if (canUseEqualizerVolumeGuard()) resolveEqualizerGuardRestoreVolume() else 0f
        if (restoreVolume <= 0f) {
            if (detachOnDisable) {
                serviceScope.launch(Dispatchers.Default) {
                    audioEffectsInitMutex.withLock {
                        if (!shouldAttachPlatformEqualizer()) {
                            releasePlatformEqualizerNow("volume guard skipped")
                        }
                    }
                }
            } else if (enable) {
                setEqualizerEnabledSafe(true)
            }
            return
        }

        val guardGeneration = ++equalizerVolumeGuardGeneration
        equalizerVolumeTransitionJob?.cancel()
        equalizerVolumeRestoreTarget = restoreVolume
        activeVolumeGuardEnableTarget = enable

        val guardedPlayer = player
        rhythmPlayerEngine.isInternalVolumeAdjustment = true
        guardedPlayer.volume = 0.0f

        equalizerVolumeTransitionJob = serviceScope.launch(Dispatchers.Main.immediate) {
            try {
                if (!enable) {
                    withContext(Dispatchers.Default) {
                        audioEffectsInitMutex.withLock {
                            if (guardGeneration == equalizerVolumeGuardGeneration && !isServiceDestroyed) {
                                zeroAttachedEqualizerBands()
                            }
                        }
                    }
                }

                val drainDelay = if (enable) 120L else 300L
                delay(drainDelay)

                withContext(Dispatchers.Default) {
                    audioEffectsInitMutex.withLock {
                        if (guardGeneration != equalizerVolumeGuardGeneration || isServiceDestroyed) {
                            return@withLock
                        }
                        if (enable) {
                            if (shouldAttachPlatformEqualizer()) {
                                setEqualizerEnabledSafe(true)
                            }
                        } else if (detachOnDisable && !shouldAttachPlatformEqualizer()) {
                            releasePlatformEqualizerNow("equalizer disabled after volume guard drain")
                        } else {
                            setEqualizerEnabledSafe(false)
                        }
                    }
                }

                val settleDelay = if (enable) 45L else 550L
                delay(settleDelay)

                if (!isServiceDestroyed && guardedPlayer === player && !rhythmPlayerEngine.isTransitionRunning()) {
                    val startVolume = guardedPlayer.volume
                    repeat(EQ_TOGGLE_RAMP_STEPS) { step ->
                        if (isServiceDestroyed || guardedPlayer !== player || rhythmPlayerEngine.isTransitionRunning()) {
                            return@repeat
                        }
                        val fraction = (step + 1).toFloat() / EQ_TOGGLE_RAMP_STEPS.toFloat()
                        guardedPlayer.volume = startVolume + (restoreVolume - startVolume) * fraction
                        delay(EQ_TOGGLE_RAMP_STEP_DELAY_MS)
                    }
                }
            } finally {
                if (guardGeneration == equalizerVolumeGuardGeneration) {
                    equalizerVolumeRestoreTarget = null
                    activeVolumeGuardEnableTarget = null
                    if (!isServiceDestroyed && guardedPlayer === player && !rhythmPlayerEngine.isTransitionRunning()) {
                        try {
                            if (guardedPlayer.volume < restoreVolume) {
                                guardedPlayer.volume = restoreVolume
                            }
                        } catch (_: Exception) {
                        }
                    }
                    rhythmPlayerEngine.isInternalVolumeAdjustment = false
                }
            }
        }
    }
    
    private fun handlePlaybackError(error: PlaybackException) {
        if (::rhythmPlayerEngine.isInitialized && rhythmPlayerEngine.handleOffloadErrorIfApplicable(error)) {
            try {
                player.prepare()
                player.playWhenReady = true
                return
            } catch (e: Exception) {
                Log.w(TAG, "Offload fallback retry failed", e)
            }
        }
        if (skipMissingLocalItem(error)) return

        val message = when (error.errorCode) {
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ->
                "Audio codec not supported on this device"
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED ->
                "Cannot read audio file"
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ->
                "Audio format not supported"
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                "Audio file not found"
            PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
                "Permission denied to access audio file"
            else -> "Playback error: ${error.message}"
        }
        Log.e(TAG, "Playback error: $message", error)
        
        // Prevent auto skip and looping loading on corrupted songs by pausing/stopping the player
        if (appSettings.trackErrorCheckerEnabled.value) {
            try {
                player.pause()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to pause player on error", e)
            }
        }
    }

    /**
     * A local item whose file/MediaStore entry no longer exists (deleted or re-scanned
     * under a new id) can never play. Remove it from the queue and continue with the
     * next item instead of leaving the player stopped in the error state.
     *
     * @return true if the error was handled by skipping the item.
     */
    private fun skipMissingLocalItem(error: PlaybackException): Boolean {
        val currentPlayer = player
        val index = resolveErrorItemIndex(currentPlayer, error)
        if (index == C.INDEX_UNSET || index !in 0 until currentPlayer.mediaItemCount) return false

        val item = currentPlayer.getMediaItemAt(index)
        val uri = item.localConfiguration?.uri ?: return false
        if (!MissingLocalMediaClassifier.isMissingLocalItem(error.errorCode, error.cause, uri.scheme)) {
            return false
        }

        Log.w(TAG, "Skipping missing local item ${item.mediaId} ($uri) and removing it from the queue: ${error.errorCodeName}")
        return try {
            currentPlayer.removeMediaItem(index)
            if (currentPlayer.mediaItemCount > 0) {
                // Clears the error state; playWhenReady is preserved, so playback continues.
                currentPlayer.prepare()
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to skip missing local item ${item.mediaId}", e)
            false
        }
    }

    /** Index of the item that caused [error]: its media period if known, else the current item. */
    private fun resolveErrorItemIndex(currentPlayer: Player, error: PlaybackException): Int {
        val periodUid = (error as? ExoPlaybackException)?.mediaPeriodId?.periodUid
        if (periodUid != null) {
            val timeline = currentPlayer.currentTimeline
            val periodIndex = timeline.getIndexOfPeriod(periodUid)
            if (periodIndex != C.INDEX_UNSET) {
                return timeline.getPeriod(periodIndex, Timeline.Period()).windowIndex
            }
        }
        return currentPlayer.currentMediaItemIndex
    }

    private fun createController() {
        // Build the controller asynchronously to avoid blocking the main thread
        val future = MediaController.Builder(applicationContext, mediaSession!!.token)
            .buildAsync()
        controllerFuture = future
        val serviceWeakRef = java.lang.ref.WeakReference(this)

        future.addListener({
            val service = serviceWeakRef.get()
            if (service == null || future.isCancelled) {
                MediaController.releaseFuture(future)
                return@addListener
            }
            try {
                val builtController = future.get()
                service.controller = builtController
                builtController?.addListener(service)
                builtController?.let {
                    service.forceCustomLayoutUpdate()
                }
                Log.d(TAG, "MediaController initialized successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing MediaController", e)
            }
        }, androidx.core.content.ContextCompat.getMainExecutor(applicationContext))
    }

    private fun createCustomCommands() {
        customCommands = listOf(
            CommandButton.Builder(CommandButton.ICON_SHUFFLE_OFF)
                .setDisplayName("Shuffle mode")
                .setSessionCommand(
                    SessionCommand(SHUFFLE_MODE_ON, Bundle.EMPTY)
                )
                .build(),
            CommandButton.Builder(CommandButton.ICON_SHUFFLE_ON)
                .setDisplayName("Shuffle mode")
                .setSessionCommand(
                    SessionCommand(SHUFFLE_MODE_OFF, Bundle.EMPTY)
                )
                .build(),
            CommandButton.Builder(CommandButton.ICON_REPEAT_OFF)
                .setDisplayName("Repeat mode")
                .setSessionCommand(
                    SessionCommand(REPEAT_MODE_ALL, Bundle.EMPTY)
                )
                .build(),
            CommandButton.Builder(CommandButton.ICON_REPEAT_ALL)
                .setDisplayName("Repeat mode")
                .setSessionCommand(
                    SessionCommand(REPEAT_MODE_ONE, Bundle.EMPTY)
                )
                .build(),
            CommandButton.Builder(CommandButton.ICON_REPEAT_ONE)
                .setDisplayName("Repeat mode")
                .setSessionCommand(
                    SessionCommand(REPEAT_MODE_OFF, Bundle.EMPTY)
                )
                .build(),
            createCustomIconButton(
                "Add to favorites",
                FAVORITE_ON,
                chromahub.rhythm.app.R.drawable.ic_favorite_border,
                CommandButton.ICON_HEART_UNFILLED
            ),
            createCustomIconButton(
                "Remove from favorites",
                FAVORITE_OFF,
                chromahub.rhythm.app.R.drawable.ic_favorite_filled,
                CommandButton.ICON_HEART_FILLED
            )
        )
    }

    private fun createCustomIconButton(
        displayName: String,
        commandAction: String,
        iconResId: Int,
        builtInIcon: Int = CommandButton.ICON_UNDEFINED
    ): CommandButton {
        val extras = Bundle().apply {
            putInt("iconResId", iconResId)
        }
        return CommandButton.Builder(builtInIcon)
            .setDisplayName(displayName)
            .setCustomIconResId(iconResId)
            .setSessionCommand(SessionCommand(commandAction, extras))
            .setExtras(extras)
            .build()
    }

    private fun createMediaSession(): MediaLibrarySession {
        // PendingIntent that launches MainActivity when user taps media controls
        val sessionIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val rhythmBitmapLoader = RhythmBitmapLoader(applicationContext)

        return MediaLibrarySession.Builder(
            this,
            player,
            MediaSessionCallback()
        ).setSessionActivity(pendingIntent)
            .setBitmapLoader(rhythmBitmapLoader)
            .build()
    }
    
    private fun isCurrentSongFavorite(): Boolean {
        val currentMediaItem = player.currentMediaItem
        return if (currentMediaItem != null) {
            // Get favorite songs from settings
            val favoriteSongsJson = appSettings.favoriteSongs.value
            if (favoriteSongsJson != null && favoriteSongsJson.isNotEmpty()) {
                try {
                    val type = object : TypeToken<Set<String>>() {}.type
                    val favoriteSongs: Set<String> = GsonUtils.gson.fromJson(favoriteSongsJson, type)
                    favoriteSongs.contains(currentMediaItem.mediaId)
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing favorite songs", e)
                    false
                }
            } else {
                false
            }
        } else {
            false
        }
    }
    
    private fun toggleCurrentSongFavorite() {
        val currentMediaItem = player.currentMediaItem
        val songId = currentMediaItem?.mediaId?.takeIf { it.isNotEmpty() } ?: run {
            // FALLBACK: Read song_id from widget preferences if player has no active song
            val prefs = getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
            val id = prefs.getString("song_id", null)
            if (id.isNullOrEmpty()) null else id
        }

        if (songId != null) {
            try {
                val favoriteSongsJson = appSettings.favoriteSongs.value
                val currentFavorites = if (favoriteSongsJson != null && favoriteSongsJson.isNotEmpty()) {
                    try {
                        val type = object : TypeToken<Set<String>>() {}.type
                        GsonUtils.gson.fromJson<Set<String>>(favoriteSongsJson, type).toMutableSet()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing favorite songs", e)
                        mutableSetOf<String>()
                    }
                } else {
                    mutableSetOf<String>()
                }

                val isAdding = !currentFavorites.contains(songId)

                if (isAdding) {
                    currentFavorites.add(songId)
                    Log.d(TAG, "Added song to favorites via widget/notification: $songId")
                } else {
                    currentFavorites.remove(songId)
                    Log.d(TAG, "Removed song from favorites via widget/notification: $songId")
                }

                appSettings.setFavoriteSongs(GsonUtils.gson.toJson(currentFavorites))
                
                // Fetch song details from mediaItem or construct fallback Song using preferences
                val song = if (currentMediaItem != null) {
                    convertMediaItemToSong(currentMediaItem)
                } else {
                    val prefs = getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
                    Song(
                        id = songId,
                        title = prefs.getString("song_title", "Rhythm") ?: "Rhythm",
                        artist = prefs.getString("artist_name", "") ?: "",
                        album = prefs.getString("album_name", "") ?: "",
                        uri = Uri.EMPTY,
                        artworkUri = prefs.getString("artwork_uri", null)?.let { 
                            try { (it).toUri() } catch (_: Exception) { null } 
                        },
                        duration = 0L,
                        trackNumber = 0,
                        year = 0,
                        genre = "",
                        albumId = ""
                    )
                }
                updateFavoritesPlaylist(songId = songId, song = song, isAdding = isAdding)

                val notifyIntent = Intent("chromahub.rhythm.app.action.FAVORITE_CHANGED").apply {
                    setPackage(packageName)
                }
                sendBroadcast(notifyIntent)
                Log.d(TAG, "Sent FAVORITE_CHANGED broadcast to notify ViewModel")

                scheduleCustomLayoutUpdate(120)
            } catch (e: Exception) {
                Log.e(TAG, "Error toggling favorite", e)
            }
        }
    }

    private fun updateFavoritesPlaylist(songId: String, song: Song?, isAdding: Boolean) {
        try {
            val playlistsJson = appSettings.playlists.value
            if (playlistsJson.isNullOrEmpty()) return
            
            val type = object : TypeToken<List<Playlist>>() {}.type
            val playlists: MutableList<Playlist> = GsonUtils.gson.fromJson(playlistsJson, type)
            
            val favoritesPlaylist = playlists.find { it.id == "1" && it.name == "Liked" } ?: return
            val existingSongs = favoritesPlaylist.songs
            val updatedSongs = when {
                isAdding && song != null && existingSongs.none { it.id == songId } -> existingSongs + song
                isAdding -> existingSongs
                else -> existingSongs.filterNot { it.id == songId }
            }

            if (updatedSongs == existingSongs) return

            val updatedPlaylist = favoritesPlaylist.copy(
                songs = updatedSongs,
                dateModified = System.currentTimeMillis()
            )

            val updatedPlaylists = playlists.map { if (it.id == "1") updatedPlaylist else it }
            appSettings.setPlaylists(GsonUtils.gson.toJson(updatedPlaylists))
            Log.d(TAG, "Updated Liked playlist: ${if (isAdding) "added" else "removed"} song $songId")
        } catch (e: Exception) {
            Log.e(TAG, "Error updating favorites playlist", e)
        }
    }
    
    private fun buildNotificationCustomLayout(): ImmutableList<CommandButton> {
        val builder = ImmutableList.builder<CommandButton>()
        if (appSettings.notificationShowFavorite.value) {
            builder.add(getCurrentFavoriteCommand())
        }
        if (appSettings.notificationShowShuffle.value) {
            builder.add(shuffleCommand)
        }
        if (appSettings.notificationShowRepeat.value) {
            builder.add(repeatCommand)
        }
        return builder.build()
    }

    private fun updateCustomLayout() {
        try {
            mediaSession?.setCustomLayout(buildNotificationCustomLayout())
            
            // Update state tracking after successful update
            lastShuffleState = if (::player.isInitialized) player.shuffleModeEnabled else (controller?.shuffleModeEnabled ?: false)
            lastRepeatMode = if (::player.isInitialized) player.repeatMode else (controller?.repeatMode ?: Player.REPEAT_MODE_OFF)
            lastFavoriteState = isCurrentSongFavorite()
            lastNotificationShowFavorite = appSettings.notificationShowFavorite.value
            lastNotificationShowShuffle = appSettings.notificationShowShuffle.value
            lastNotificationShowRepeat = appSettings.notificationShowRepeat.value
            
            val currentMediaItem = player.currentMediaItem
            Log.d(TAG, "Updated custom layout - Song: ${currentMediaItem?.mediaMetadata?.title}, " +
                      "Favorite state: ${lastFavoriteState}, " +
                      "Shuffle: ${lastShuffleState}, " +
                      "Repeat: ${lastRepeatMode}")
        } catch (e: Exception) {
            Log.e(TAG, "Error updating custom layout", e)
        }
    }
    
    private fun updateCustomLayoutSmart() {
        // Only update if layout actually needs to change
        // This helps prevent unnecessary recreations and flickering
        mediaSession?.let { session ->
            try {
                val currentShuffleState = if (::player.isInitialized) {
                    player.shuffleModeEnabled
                } else {
                    controller?.shuffleModeEnabled ?: false
                }
                val currentRepeatMode = if (::player.isInitialized) {
                    player.repeatMode
                } else {
                    controller?.repeatMode ?: Player.REPEAT_MODE_OFF
                }
                val currentFavoriteState = isCurrentSongFavorite()
                val showFavorite = appSettings.notificationShowFavorite.value
                val showShuffle = appSettings.notificationShowShuffle.value
                val showRepeat = appSettings.notificationShowRepeat.value
                
                // Check if anything actually changed
                if (currentShuffleState == lastShuffleState &&
                    currentRepeatMode == lastRepeatMode &&
                    currentFavoriteState == lastFavoriteState &&
                    showFavorite == lastNotificationShowFavorite &&
                    showShuffle == lastNotificationShowShuffle &&
                    showRepeat == lastNotificationShowRepeat) {
                    Log.d(TAG, "Custom layout state unchanged, skipping update")
                    return
                }
                
                // Update state tracking
                lastShuffleState = currentShuffleState
                lastRepeatMode = currentRepeatMode
                lastFavoriteState = currentFavoriteState
                lastNotificationShowFavorite = showFavorite
                lastNotificationShowShuffle = showShuffle
                lastNotificationShowRepeat = showRepeat
                
                // Create the layout
                session.setCustomLayout(buildNotificationCustomLayout())
                
                Log.d(TAG, "Smart updated custom layout - Favorite: $currentFavoriteState, " +
                          "Shuffle: $currentShuffleState, Repeat: $currentRepeatMode")
            } catch (e: Exception) {
                Log.e(TAG, "Error in smart custom layout update", e)
            }
        }
    }
    
    private fun scheduleCustomLayoutUpdate(delayMs: Long = 150) {
        // Cancel any pending update
        updateLayoutJob?.cancel()
        
        // Schedule a new update with debouncing
        updateLayoutJob = serviceScope.launch {
            kotlinx.coroutines.delay(delayMs)
            updateCustomLayoutSmart()
        }
    }
    
    private fun forceCustomLayoutUpdate() {
        // Force an immediate update without debouncing (for initial setup)
        serviceScope.launch {
            updateCustomLayout()
        }
    }

    /**
     * Requests Android 14+ preferred mixer attributes for USB output when app routing is selected.
     * Coordinates with [BitPerfectUsbAudioOutputProvider] using [UsbBitPerfectPolicy] and never
     * locks a 48 kHz `firstOrNull()` fallback profile before track format negotiation completes.
     */
    private fun applyUsbExclusiveRoutingPreference() {
        if (!::rhythmPlayerEngine.isInitialized) {
            return
        }
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val mediaAttributes = android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val routedDevices = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { audioManager.getAudioDevicesForAttributes(mediaAttributes) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val allOutputDevices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
        val usbOutput = UsbBitPerfectPolicy.selectUsbOutputDevice(
            routedDevices = routedDevices,
            allOutputDevices = allOutputDevices,
            deviceTypeOf = { it.type }
        )

        if (appSettings.audioRoutingMode.value != "app") {
            clearUsbPreferredMixerAttributes(audioManager, mediaAttributes)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                BitPerfectUsbAudioOutputProvider.clearActiveStatus()
            }
            if (::rhythmPlayerEngine.isInitialized) {
                rhythmPlayerEngine.setPreferredAudioDevice(null)
            }
            return
        }

        if (usbOutput == null) {
            Log.i(TAG, "App routing enabled but no USB output device is connected")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                BitPerfectUsbAudioOutputProvider.clearActiveStatus()
            }
            if (::rhythmPlayerEngine.isInitialized) {
                rhythmPlayerEngine.setPreferredAudioDevice(null)
            }
            return
        }

        rhythmPlayerEngine.setPreferredAudioDevice(usbOutput)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return
        }

        val currentFormat = rhythmPlayerEngine.currentEngineFormat.value?.format
            ?: (rhythmPlayerEngine.masterPlayer as? ExoPlayer)?.audioFormat
        if (currentFormat == null || currentFormat.sampleRate <= 0 || currentFormat.channelCount <= 0 || currentFormat.pcmEncoding == C.ENCODING_INVALID) {
            // Defer mixer locking until track PCM format is negotiated so we never force 48 kHz early.
            clearUsbPreferredMixerAttributesOnUsbDevices(audioManager, mediaAttributes, listOf(usbOutput))
            return
        }

        try {
            val supportedMixerAttributes = audioManager.getSupportedMixerAttributes(usbOutput)
            val candidates = supportedMixerAttributes.map { mixer ->
                UsbMixerCandidate(
                    encoding = mixer.format.encoding,
                    sampleRateHz = mixer.format.sampleRate,
                    channelCount = mixer.format.channelCount,
                    bitPerfect = mixer.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT
                )
            }
            val matchedIndex = UsbBitPerfectPolicy.selectBitPerfectMixerIndex(
                offered = candidates,
                sampleRateHz = currentFormat.sampleRate,
                channelCount = currentFormat.channelCount,
                pcmEncoding = currentFormat.pcmEncoding
            )

            if (matchedIndex < 0) {
                clearUsbPreferredMixerAttributesOnUsbDevices(audioManager, mediaAttributes, listOf(usbOutput))
                Log.i(
                    TAG,
                    "No exact bit-perfect USB mixer matches ${currentFormat.sampleRate}Hz/${currentFormat.channelCount}ch/enc=${currentFormat.pcmEncoding}; leaving OS default"
                )
                return
            }

            val bitPerfectMixer = supportedMixerAttributes[matchedIndex]
            val currentPreferred = runCatching { audioManager.getPreferredMixerAttributes(mediaAttributes, usbOutput) }.getOrNull()
            if (currentPreferred != bitPerfectMixer) {
                val applied = audioManager.setPreferredMixerAttributes(mediaAttributes, usbOutput, bitPerfectMixer)
                Log.i(TAG, "Requested bit-perfect USB mixer attributes (${bitPerfectMixer.format}): applied=$applied")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to request USB preferred mixer attributes", e)
        }
    }

    private fun clearUsbPreferredMixerAttributes(
        audioManager: AudioManager,
        mediaAttributes: android.media.AudioAttributes
    ) {
        if (::rhythmPlayerEngine.isInitialized) {
            rhythmPlayerEngine.setPreferredAudioDevice(null)
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return
        }

        val usbDevices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .filter { UsbBitPerfectPolicy.isUsbOutputDeviceType(it.type) }
        clearUsbPreferredMixerAttributesOnUsbDevices(audioManager, mediaAttributes, usbDevices)
    }

    private fun clearUsbPreferredMixerAttributesOnUsbDevices(
        audioManager: AudioManager,
        mediaAttributes: android.media.AudioAttributes,
        devices: List<AudioDeviceInfo>
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        devices.forEach { device ->
            try {
                audioManager.clearPreferredMixerAttributes(mediaAttributes, device)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear preferred mixer attributes for USB device", e)
            }
        }
    }
    
    private fun applyPlayerSettings() {
        if (!::rhythmPlayerEngine.isInitialized || !::player.isInitialized) {
            return
        }
        applyUsbExclusiveRoutingPreference()
        val bypassDsp = shouldBypassDspForRoutingOrLiteMode()

        // Apply Replay Gain settings
        rhythmPlayerEngine.applyReplayGainSettings(if (bypassDsp) false else appSettings.replayGain.value)

        // Apply gapless playback setting
        rhythmPlayerEngine.setGaplessPlayback(appSettings.gaplessPlayback.value)

        // Apply skip silence setting
        rhythmPlayerEngine.setSkipSilenceEnabled(if (bypassDsp) false else appSettings.skipSilenceEnabled.value)

        // Crossfade is now managed by TransitionController + RhythmPlayerEngine
        // Settings are read reactively from AppSettings by the controller

        Log.d(TAG, "Applied player settings: " +
                "Gapless=${appSettings.gaplessPlayback.value}, " +
                "SkipSilence=${appSettings.skipSilenceEnabled.value}, " +
                "Crossfade=${appSettings.crossfade.value} (${appSettings.crossfadeDuration.value}s)")
    }
    
    // Crossfade is now handled by RhythmPlayerEngine + TransitionController
    // See: infrastructure/service/player/RhythmPlayerEngine.kt
    // See: infrastructure/service/player/TransitionController.kt

    // Skip debounce state for widget actions
    private var lastServiceSkipTime = 0L
    private val SERVICE_SKIP_DEBOUNCE_MS = 400L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "Service started with command: ${intent?.action}")
        
        when (intent?.action) {
            ACTION_UPDATE_SETTINGS -> {
                Log.d(TAG, "Updating service settings")
                applyPlayerSettings()
            }
            ACTION_PLAY_EXTERNAL_FILE -> {
                intent.data?.let { uri ->
                    playExternalFile(uri)
                }
            }
            ACTION_INIT_SERVICE -> {
                Log.d(TAG, "Service initialization requested")
                // Load and apply settings when service starts
                applyPlayerSettings()
                scheduleIdleShutdownIfNeeded()
            }
            ACTION_START_SLEEP_TIMER -> {
                val durationMs = intent.getLongExtra("duration", 0L)
                val fadeOut = intent.getBooleanExtra("fadeOut", true)
                val pauseOnly = intent.getBooleanExtra("pauseOnly", false)
                if (durationMs > 0) {
                    startSleepTimer(durationMs, fadeOut, pauseOnly)
                }
            }
            ACTION_STOP_SLEEP_TIMER -> {
                stopSleepTimer()
            }
            ACTION_EXTEND_SLEEP_TIMER -> {
                extendSleepTimer()
            }
            ACTION_SET_EQUALIZER_ENABLED -> {
                val enabled = intent.getBooleanExtra("enabled", false)
                Log.d(TAG, "Received intent to set equalizer enabled: $enabled")
                setEqualizerEnabled(enabled)
            }
            ACTION_SET_EQUALIZER_BAND -> {
                val band = intent.getShortExtra("band", 0)
                val level = intent.getShortExtra("level", 0)
                setEqualizerBandLevel(band, level)
            }
            ACTION_SET_BASS_BOOST -> {
                val enabled = intent.getBooleanExtra("enabled", false)
                val strength = intent.getShortExtra("strength", 0)
                Log.d(TAG, "Received intent to set bass boost - enabled: $enabled, strength: $strength")
                
                if (rhythmBassBoostProcessor == null) {
                    Log.d(TAG, "Rhythm bass boost processor is null, attempting initialization")
                    initializeRhythmProcessors()
                }
                
                setBassBoostEnabled(enabled)
                if (enabled && strength > 0) {
                    setBassBoostStrength(strength)
                }
            }
            ACTION_SET_VIRTUALIZER -> {
                val enabled = intent.getBooleanExtra("enabled", false)
                val strength = intent.getShortExtra("strength", 0)
                Log.d(TAG, "Received intent to set virtualizer - enabled: $enabled, strength: $strength")
                
                if (rhythmSpatializationProcessor == null) {
                    Log.d(TAG, "Rhythm spatialization processor is null, attempting initialization")
                    initializeRhythmProcessors()
                }
                
                setVirtualizerEnabled(enabled)
                if (enabled && strength > 0) {
                    setVirtualizerStrength(strength)
                }
            }
            ACTION_SET_MONO_AUDIO -> {
                val enabled = intent.getBooleanExtra("enabled", false)
                Log.d(TAG, "Received intent to set mono audio - enabled: $enabled")
                
                if (rhythmMonoAudioProcessor == null) {
                    Log.d(TAG, "Rhythm mono audio processor is null, attempting initialization")
                    initializeRhythmProcessors()
                }
                
                setMonoAudioEnabled(enabled)
            }
            ACTION_APPLY_EQUALIZER_PRESET -> {
                val preset = intent.getStringExtra("preset") ?: ""
                val levels = intent.getFloatArrayExtra("levels")
                if (levels != null) {
                    applyEqualizerPreset(levels)
                    Log.d(TAG, "Applied equalizer preset intent: $preset with ${levels.size} bands")
                }
            }
            ACTION_GET_EQUALIZER_DIAGNOSTICS -> {
                val diagnostics = getEqualizerDiagnostics()
                Log.i(TAG, diagnostics)
            }
            ACTION_PLAY_PAUSE -> {
                Log.d(TAG, "Widget play/pause action")
                if (player.isPlaying) {
                    player.pause()
                } else {
                    player.play()
                }
                // Update widget immediately after action
                updateWidgetFromMediaItem(player.currentMediaItem)
            }
            ACTION_SKIP_NEXT -> {
                Log.d(TAG, "Widget skip next action")
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastServiceSkipTime >= SERVICE_SKIP_DEBOUNCE_MS) {
                    lastServiceSkipTime = currentTime
                    player.seekToNext()
                    // Update widget immediately after action
                    serviceScope.launch {
                        kotlinx.coroutines.delay(100) // Small delay for track change
                        updateWidgetFromMediaItem(player.currentMediaItem)
                    }
                }
            }
            ACTION_SKIP_PREVIOUS -> {
                Log.d(TAG, "Widget skip previous action")
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastServiceSkipTime >= SERVICE_SKIP_DEBOUNCE_MS) {
                    lastServiceSkipTime = currentTime
                    player.seekToPrevious()
                    // Update widget immediately after action
                    serviceScope.launch {
                        kotlinx.coroutines.delay(100) // Small delay for track change
                        updateWidgetFromMediaItem(player.currentMediaItem)
                    }
                }
            }
            ACTION_TOGGLE_FAVORITE -> {
                Log.d(TAG, "Widget toggle favorite action")
                toggleCurrentSongFavorite()
                val currentMediaItem = player.currentMediaItem
                if (currentMediaItem != null) {
                    updateWidgetFromMediaItem(currentMediaItem)
                } else {
                    // Update only the favorite state in the widget without clearing it!
                    val prefs = getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
                    val songId = prefs.getString("song_id", null)
                    if (songId != null && songId.isNotEmpty()) {
                        val favoriteSongsJson = appSettings.favoriteSongs.value
                        val currentFavorites = if (favoriteSongsJson != null && favoriteSongsJson.isNotEmpty()) {
                            try {
                                val type = object : TypeToken<Set<String>>() {}.type
                                GsonUtils.gson.fromJson<Set<String>>(favoriteSongsJson, type)
                            } catch (e: Exception) {
                                emptySet()
                            }
                        } else {
                            emptySet()
                        }
                        val isFavorite = currentFavorites.contains(songId)
                        
                        val song = Song(
                            id = songId,
                            title = prefs.getString("song_title", "Rhythm") ?: "Rhythm",
                            artist = prefs.getString("artist_name", "") ?: "",
                            album = prefs.getString("album_name", "") ?: "",
                            uri = Uri.EMPTY,
                            artworkUri = prefs.getString("artwork_uri", null)?.let { 
                                try { (it).toUri() } catch (_: Exception) { null }
                            },
                            duration = 0L,
                            trackNumber = 0,
                            year = 0,
                            genre = "",
                            albumId = ""
                        )
                        val isPlaying = prefs.getBoolean("is_playing", false)
                        val hasPrevious = prefs.getBoolean("has_previous", false)
                        val hasNext = prefs.getBoolean("has_next", false)
                        val isShuffleEnabled = prefs.getBoolean("is_shuffle", false)
                        val repeatMode = prefs.getInt("repeat_mode", 0)
                        
                        WidgetUpdater.updateWidget(this, song, isPlaying, hasPrevious, hasNext, isFavorite, isShuffleEnabled, repeatMode)
                    }
                }
            }
            ACTION_TOGGLE_SHUFFLE -> {
                Log.d(TAG, "Widget toggle shuffle action")
                if (::player.isInitialized) {
                    player.shuffleModeEnabled = !player.shuffleModeEnabled
                    updateWidgetFromMediaItem(player.currentMediaItem)
                }
            }
            ACTION_TOGGLE_REPEAT -> {
                Log.d(TAG, "Widget toggle repeat action")
                if (::player.isInitialized) {
                    val nextRepeatMode = when (player.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_OFF
                        else -> Player.REPEAT_MODE_OFF
                    }
                    player.repeatMode = nextRepeatMode
                    updateWidgetFromMediaItem(player.currentMediaItem)
                }
            }
            ACTION_MUTE -> {
                Log.d(TAG, "Mute action")
                mutePlayer()
            }
            ACTION_UNMUTE -> {
                Log.d(TAG, "Unmute action")
                unmutePlayer()
            }
            ACTION_TOGGLE_MUTE -> {
                Log.d(TAG, "Toggle mute action")
                toggleMute()
            }
        }
        
        // If an external trigger (such as widget or tile) started this service via startForegroundService
        // while playback is paused or stopped, satisfy the Android OS contract to avoid ForegroundServiceDidNotStartInTimeException.
        if (::player.isInitialized && !player.isPlaying) {
            when (intent?.action) {
                ACTION_PLAY_PAUSE, ACTION_SKIP_NEXT, ACTION_SKIP_PREVIOUS,
                ACTION_TOGGLE_FAVORITE, ACTION_TOGGLE_SHUFFLE, ACTION_TOGGLE_REPEAT -> {
                    try {
                        startForegroundWithNotification(
                            getString(chromahub.rhythm.app.R.string.service_rhythm_music),
                            getString(chromahub.rhythm.app.R.string.service_ready)
                        )
                        androidx.core.app.ServiceCompat.stopForeground(this, androidx.core.app.ServiceCompat.STOP_FOREGROUND_REMOVE)
                    } catch (e: Exception) {
                        Log.w(TAG, "Could not satisfy foreground contract for action: ${intent.action}", e)
                    }
                }
            }
        }

        val superResult = super.onStartCommand(intent, flags, startId)
        val isPlayingNow = ::player.isInitialized && player.isPlaying
        val playWhenReadyNow = ::player.isInitialized && player.playWhenReady
        if (intent == null && !isPlayingNow && !playWhenReadyNow) {
            Log.d(TAG, "Idle null-intent restart ignored; stopping service")
            stopSelfResult(startId)
            return START_NOT_STICKY
        }
        return if (ServiceIdlePolicy.shouldKeepServiceSticky(intent != null, isPlayingNow, playWhenReadyNow)) {
            superResult
        } else {
            START_NOT_STICKY
        }
    }
    
    private class ServiceForwardingPlayer(
        rawPlayer: Player,
        private val serviceRef: java.lang.ref.WeakReference<MediaPlaybackService>
    ) : ForwardingPlayer(rawPlayer) {
        fun detach() {
            serviceRef.clear()
        }

        override fun seekToNext() {
            val service = serviceRef.get()
            if (service == null || !service.skipWithCrossfade(toNext = true)) {
                super.seekToNext()
            }
        }

        override fun seekToNextMediaItem() {
            val service = serviceRef.get()
            if (service == null || !service.skipWithCrossfade(toNext = true)) {
                super.seekToNextMediaItem()
            }
        }

        override fun seekToPrevious() {
            val service = serviceRef.get()
            if (service == null || !service.skipWithCrossfade(toNext = false)) {
                super.seekToPrevious()
            }
        }

        override fun seekToPreviousMediaItem() {
            val service = serviceRef.get()
            if (service == null || !service.skipWithCrossfade(toNext = false)) {
                super.seekToPreviousMediaItem()
            }
        }

        override fun seekToDefaultPosition(mediaItemIndex: Int) {
            val service = serviceRef.get()
            if (service != null && mediaItemIndex != currentMediaItemIndex && mediaItemIndex in 0 until mediaItemCount) {
                if (service.skipWithCrossfadeToIndex(mediaItemIndex)) {
                    return
                }
            }
            super.seekToDefaultPosition(mediaItemIndex)
        }

        override fun seekTo(mediaItemIndex: Int, positionMs: Long) {
            val service = serviceRef.get()
            if (service != null && mediaItemIndex != currentMediaItemIndex && mediaItemIndex in 0 until mediaItemCount) {
                if (service.skipWithCrossfadeToIndex(mediaItemIndex, positionMs)) {
                    return
                }
            }
            super.seekTo(mediaItemIndex, positionMs)
        }
    }

    private fun wrapPlayer(rawPlayer: Player): Player {
        forwardingPlayerRef?.detach()
        return ServiceForwardingPlayer(rawPlayer, java.lang.ref.WeakReference(this)).also {
            forwardingPlayerRef = it
        }
    }

    private var lastGlobalSkipTime = 0L
    private val GLOBAL_SKIP_DEBOUNCE_MS = 600L
    private val SKIP_PREVIOUS_REWIND_THRESHOLD_MS = 3000L

    private fun skipWithCrossfadeToIndex(
        targetIndex: Int,
        positionMs: Long = C.TIME_UNSET,
        isSkipPrevious: Boolean = false
    ): Boolean {
        try {
            if (!appSettings.crossfade.value || !appSettings.crossfadeOnSkip.value) {
                return false
            }
            if (isCrossfadeBlockedByRouting()) {
                Log.d(TAG, "Crossfade skip blocked by Bit-Perfect routing or enforced audio offload")
                return false
            }

            // Rate-limiting check to prevent ExoPlayer looper lockup under rapid spam clicks
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastGlobalSkipTime < GLOBAL_SKIP_DEBOUNCE_MS) {
                Log.d(TAG, "Ignored rapid skipWithCrossfade to prevent lockup. Falling back to standard skip.")
                return false
            }
            lastGlobalSkipTime = currentTime

            if (rhythmPlayerEngine.isTransitionRunning()) {
                Log.d(TAG, "Transition is running during skip request. Force completing it first and falling back to standard skip.")
                rhythmPlayerEngine.snapCompleteTransition()
                if (::transitionController.isInitialized) {
                    transitionController.cancelPendingTransition()
                }
                return false
            }

            val playerToUse = rhythmPlayerEngine.masterPlayer
            if (!playerToUse.isPlaying) {
                Log.d(TAG, "Player is not playing, skipping instant without crossfade")
                return false
            }

            val currentWindowIndex = playerToUse.currentMediaItemIndex
            val timeline = playerToUse.currentTimeline

            if (timeline.isEmpty || targetIndex < 0 || targetIndex >= playerToUse.mediaItemCount || targetIndex == currentWindowIndex) {
                return false
            }

            val nextMediaItem = playerToUse.getMediaItemAt(targetIndex)
            Log.d(TAG, "Skipping with crossfade to index $targetIndex: ${nextMediaItem.mediaId}")

            // Cancel any pending transitions
            if (::transitionController.isInitialized) {
                transitionController.cancelPendingTransition()
            }

            val startPos = if (positionMs != C.TIME_UNSET && positionMs > 0L) positionMs else 0L
            val prebufferFullQueue =
                chromahub.rhythm.app.infrastructure.service.player.TransitionSchedulingPolicy
                    .shouldPrebufferFullQueue(playerToUse.mediaItemCount)
            val fullQueue = if (prebufferFullQueue) {
                (0 until playerToUse.mediaItemCount).map { playerToUse.getMediaItemAt(it) }
            } else {
                null
            }
            val shuffleIndices = if (prebufferFullQueue && playerToUse.shuffleModeEnabled) {
                rhythmPlayerEngine.extractShuffleIndices(playerToUse)
            } else {
                null
            }
            rhythmPlayerEngine.prepareNext(
                mediaItem = nextMediaItem,
                targetIndex = targetIndex,
                fullQueue = fullQueue,
                shuffleIndices = shuffleIndices,
                startPositionMs = startPos
            )

            val computedSkipPrevious = isSkipPrevious ||
                (!playerToUse.shuffleModeEnabled && targetIndex < currentWindowIndex)
            val skipDuration = (appSettings.crossfadeDuration.value * 1000).toInt().coerceIn(500, 2000)
            val settings = TransitionSettings(
                mode = TransitionMode.OVERLAP,
                durationMs = skipDuration,
                isManualSkip = true,
                isSkipPrevious = computedSkipPrevious
            )

            if (::transitionController.isInitialized) {
                transitionController.setManualTransitioning()
            }

            rhythmPlayerEngine.performTransition(settings)
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Error performing skip with crossfade, falling back to standard skip", e)
            return false
        }
    }

    private fun skipWithCrossfade(toNext: Boolean): Boolean {
        val playerToUse = rhythmPlayerEngine.masterPlayer
        if (!playerToUse.isPlaying) {
            return false
        }

        if (!toNext && playerToUse.currentPosition > SKIP_PREVIOUS_REWIND_THRESHOLD_MS) {
            Log.d(TAG, "Previous skip past ${SKIP_PREVIOUS_REWIND_THRESHOLD_MS}ms, restarting track")
            return false
        }

        val currentWindowIndex = playerToUse.currentMediaItemIndex
        if (playerToUse.currentTimeline.isEmpty || currentWindowIndex == C.INDEX_UNSET) {
            return false
        }

        val nextIndex = if (toNext) {
            playerToUse.nextMediaItemIndex
        } else {
            playerToUse.previousMediaItemIndex
        }

        if (nextIndex == C.INDEX_UNSET) {
            return false
        }

        return skipWithCrossfadeToIndex(nextIndex, isSkipPrevious = !toNext)
    }

    private fun isCrossfadeBlockedByRouting(): Boolean {
        return appSettings.audioRoutingMode.value == "app" || appSettings.isOffloadEnforced.value
    }

    /**
     * Play an external audio file
     */
    private fun playExternalFile(uri: Uri) {
        Log.d(TAG, "Playing external file: $uri")

        // Use service-scoped coroutine to handle operations without blocking the main thread
        serviceScope.launch {
            try {
                // Respect Rhythm Guard timeout: do not start external playback if a timeout is active
                val now = System.currentTimeMillis()
                if (appSettings.rhythmGuardTimeoutUntilMs.value > now) {
                    Log.d(TAG, "Refusing to play external file due to active Rhythm Guard timeout: $uri")
                    return@launch
                }
                // Check if we've seen this URI before (on main thread - quick cache lookup)
                val cachedItem = externalUriCache[uri.toString()]
                if (cachedItem != null) {
                    Log.d(TAG, "Using cached media item for URI: $uri")
                    
                    // Clear the player first to avoid conflicts with existing items
                    player.clearMediaItems()
                    
                    // Play the media item
                    player.setMediaItem(cachedItem)
                    player.prepare()
                    player.play()
                    
                    return@launch
                }
                
                // Add a small delay before processing to allow previous operations to complete
                delay(500)
                
                // Extract metadata from the audio file in a background thread
                val mediaItem = withContext(Dispatchers.IO) {
                    val resolvedMimeType = chromahub.rhythm.app.util.MediaUtils.getMediaMimeType(this@MediaPlaybackService, uri)
                    try {
                        val song = chromahub.rhythm.app.util.MediaUtils.extractMetadataFromUri(this@MediaPlaybackService, uri)
                        Log.d(TAG, "Extracted metadata for external file: ${song.title} by ${song.artist}")
                        
                        // Create a media item with the extracted metadata
                        MediaItem.Builder()
                            .setUri(uri)
                            .setMediaId(uri.toString())
                            .apply {
                                if (resolvedMimeType != null) {
                                    setMimeType(resolvedMimeType)
                                }
                            }
                                .setMediaMetadata(
                                    MediaMetadata.Builder()
                                        .setTitle(song.title)
                                        .setArtist(song.artist)
                                        .setAlbumTitle(song.album)
                                        .setDurationMs(song.duration)
                                        .setArtworkUri(song.artworkUri)
                                        .build()
                                )
                            .build()
                            
                    } catch (e: Exception) {
                        Log.e(TAG, "Error extracting metadata from external file", e)
                        
                        // Fall back to basic playback if metadata extraction fails
                        Log.d(TAG, "Falling back to basic playback with mime type: $resolvedMimeType")
                        
                        MediaItem.Builder()
                            .setUri(uri)
                            .apply {
                                if (resolvedMimeType != null) {
                                    setMimeType(resolvedMimeType)
                                }
                            }
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(uri.lastPathSegment ?: "Unknown")
                                    .build()
                            )
                            .build()
                    }
                }
                
                // Back on main thread - set up playback
                player.clearMediaItems()
                player.setMediaItem(mediaItem)
                player.prepare()
                player.play()
                
                // Cache the media item
                externalUriCache[uri.toString()] = mediaItem
                
                // Force a recheck of playback state in case it doesn't start
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            Log.d(TAG, "Playback ready, ensuring play is called")
                            player.play()
                            player.removeListener(this)
                        }
                    }
                })
                
            } catch (e: Exception) {
                Log.e(TAG, "Error in playExternalFile coroutine", e)
            }
        }
    }

    override fun onDestroy() {
        instanceForWidgetAndLyricsOnly = null
        Log.d(TAG, "Service being destroyed")

        // Persist final playback position and index on destroy
        if (::player.isInitialized && appSettings.queuePersistenceEnabled.value) {
            val currentIndex = player.currentMediaItemIndex
            if (currentIndex != androidx.media3.common.C.INDEX_UNSET) {
                appSettings.setSavedQueueIndex(currentIndex)
                appSettings.setSavedPlaybackPosition(player.currentPosition)
                Log.d(TAG, "Persisted queue index $currentIndex and position ${player.currentPosition} on service destroy")
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val mediaAttributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            clearUsbPreferredMixerAttributes(audioManager, mediaAttributes)
        }
        
        // Unregister BroadcastReceiver
        try {
            unregisterReceiver(favoriteChangeReceiver)
        } catch (e: Exception) {
            Log.w(TAG, "Error unregistering favorite change receiver", e)
        }
        try {
            unregisterReceiver(btReceiver)
        } catch (_: Exception) {}
        btProxy?.close()
        btProxy = null
        try {
            unregisterReceiver(volumeChangeReceiver)
        } catch (e: Exception) {
            Log.w(TAG, "Error unregistering volume change receiver", e)
        }
        
        // Cancel all coroutines and pending jobs
        isServiceDestroyed = true
        equalizerVolumeGuardGeneration++
        SessionMarker.updateBreadcrumb(applicationContext, "service_destroyed")
        stopPlaybackMonitorLoop()
        rhythmGuardTimeoutResumeJob?.cancel()
        idleShutdownJob?.cancel()
        (getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.cancel(NOTIFICATION_ID)
        updateLayoutJob?.cancel()
        sleepTimerJob?.cancel()
        audioEffectsInitJob?.cancel()
        equalizerVolumeTransitionJob?.cancel()
        equalizerVolumeRestoreTarget = null
        activeVolumeGuardEnableTarget = null
        cancelSleepTimerProgressNotification()
        serviceScope.cancel()
        
        audioDeviceCallback?.let { callback ->
            callback.detach()
            try {
                (applicationContext.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager)
                    ?.unregisterAudioDeviceCallback(callback)
            } catch (_: Exception) {
            }
            audioDeviceCallback = null
        }
        audioDeviceCallbackHandler?.removeCallbacksAndMessages(null)
        audioDeviceCallbackHandler = null
        if (::preloadController.isInitialized) {
            preloadController.release()
        }
        
        // Release crossfade engine and transition controller
        if (::transitionController.isInitialized) {
            transitionController.release()
        }
        if (::rhythmPlayerEngine.isInitialized) {
            playerSwapListener?.let { rhythmPlayerEngine.removePlayerSwapListener(it) }
            playerSwapListener = null
            rhythmPlayerEngine.release()
        }
        
        // Release audio effects
        releaseAudioEffects()
        
        // Remove player listener before releasing player
        if (::player.isInitialized) {
            playerListener?.let { player.removeListener(it) }
        }
        playerListener = null
        forwardingPlayerRef?.detach()
        forwardingPlayerRef = null

        // Remove service as listener from controller and release pending controller future
        controller?.removeListener(this)
        controller?.release()
        controller = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null

        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = mediaSession
    
    @OptIn(UnstableApi::class)
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        // Let Media3 handle notification updates but ensure our icon is used
        super.onUpdateNotification(session, startInForegroundRequired)
    }

    private inner class MediaSessionCallback : MediaLibrarySession.Callback {
        @OptIn(UnstableApi::class)
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            Log.d(TAG, "onConnect: ${controller.packageName}")
            val controllerPkg = controller.packageName
            if (controllerPkg.isNotBlank() && controllerPkg != packageName) {
                grantArtworkProviderAccess(controllerPkg)
            }
            val availableCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                .buildUpon()
            if (session.isMediaNotificationController(controller) ||
                session.isAutoCompanionController(controller) ||
                session.isAutomotiveController(controller)
            ) {
                for (commandButton in customCommands) {
                    commandButton.sessionCommand?.let { availableCommands.add(it) }
                }
            }
            availableCommands.add(SessionCommand("UPDATE_ACTIVE_LYRIC", Bundle.EMPTY))
            availableCommands.add(SessionCommand("UPDATE_LYRICS_DATA", Bundle.EMPTY))
            availableCommands.add(SessionCommand(UPDATE_CURRENT_ITEM_METADATA, Bundle.EMPTY))
            return MediaSession.ConnectionResult.accept(
                availableCommands.build(),
                MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
            )
        }

        @OptIn(UnstableApi::class)
        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            val serviceController = this@MediaPlaybackService.controller
            if (serviceController == null && !::player.isInitialized) {
                Log.w(TAG, "Neither controller nor player ready for custom command: ${customCommand.customAction}")
                return Futures.immediateFuture(SessionResult(SessionError.ERROR_SESSION_DISCONNECTED))
            }
            
            return Futures.immediateFuture(
                when (customCommand.customAction) {
                    "UPDATE_LYRICS_DATA" -> {
                        val payload = NotificationActionHelper.parseLyricsDataBundle(args)
                        currentLyricTexts = payload.texts
                        currentLyricTranslations = payload.translations
                        currentLyricRomanizations = payload.romanizations
                        currentLyricTimestamps = payload.timestamps
                        currentPlainLyricsLines = payload.plainLyricsLines
                        currentLyricIndex = -1
                        chromahub.rhythm.app.infrastructure.widget.glance.GlanceWidgetUpdater.updateLyrics(this@MediaPlaybackService, getProcessedLyricTexts(), -1)
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }

                    "UPDATE_ACTIVE_LYRIC" -> {
                        val lyricLine = args.getString("lyric_line")
                        val lyricIndex = args.getInt("lyric_index", -1)
                        currentLyricIndex = lyricIndex
                        
                        // Update widgets
                        chromahub.rhythm.app.infrastructure.widget.glance.GlanceWidgetUpdater.updateLyrics(this@MediaPlaybackService, getProcessedLyricTexts(), lyricIndex)

                        statusBarLyricController?.updateLyric(
                            line = lyricLine,
                            enabled = LiteModePolicy.resolveStatusBarTickerEnabled(
                                baseTickerEnabled = appSettings.uiPrefs.statusBarTickerEnabled.value,
                                state = appSettings.liteModeState.value
                            ),
                            isPlaying = player.isPlaying
                        )
                        
                        // Update Bluetooth metadata lyrics
                        if (appSettings.bluetoothLyricsEnabled.value) {
                            val currentMediaItem = player.currentMediaItem
                            if (currentMediaItem != null) {
                                val song = convertMediaItemToSong(currentMediaItem)
                                if (song != null) {
                                    statusBroadcaster.broadcastNowPlaying(
                                        song = song,
                                        isPlaying = isPlaybackActiveForBroadcast(player),
                                        position = player.currentPosition,
                                        queueSize = player.mediaItemCount,
                                        queuePosition = player.currentMediaItemIndex,
                                        bluetoothLyricsMode = true,
                                        currentLyricLine = lyricLine
                                    )
                                }
                            }
                        }
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }

                    UPDATE_CURRENT_ITEM_METADATA -> {
                        val payload = QueueTimelinePolicy.MetadataUpdatePayload.fromBundle(args)
                        if (payload != null && ::player.isInitialized) {
                            val currentIndex = player.currentMediaItemIndex
                            if (currentIndex != C.INDEX_UNSET && currentIndex in 0 until player.mediaItemCount) {
                                val currentItem = player.getMediaItemAt(currentIndex)
                                if (currentItem.mediaId == payload.expectedMediaId) {
                                    // Apply metadata edits on the service ExoPlayer instead of MediaController.replaceMediaItem
                                    // to avoid Media3 MediaControllerImplBase's Repeat-One index-0 masking jump.
                                    val updatedItem = QueueTimelinePolicy.applyMetadataUpdateToMediaItem(
                                        currentItem = currentItem,
                                        payload = payload
                                    )
                                    player.replaceMediaItem(currentIndex, updatedItem)
                                    if (payload.forcePrepare) {
                                        val targetPos = if (payload.seekPositionMs >= 0L) {
                                            payload.seekPositionMs
                                        } else {
                                            player.currentPosition
                                        }
                                        player.seekTo(currentIndex, targetPos)
                                        player.prepare()
                                        if (payload.shouldPlay) {
                                            player.play()
                                        }
                                    }
                                }
                            }
                        }
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }

                    SHUFFLE_MODE_ON -> {
                        serviceController?.shuffleModeEnabled = true
                        if (::player.isInitialized) {
                            player.shuffleModeEnabled = true
                        }
                        if (appSettings.shuffleModePersistence.value) {
                            appSettings.setSavedShuffleState(true)
                        }
                        serviceScope.launch {
                            delay(50)
                            updateCustomLayoutSmart()
                        }
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }

                    SHUFFLE_MODE_OFF -> {
                        serviceController?.shuffleModeEnabled = false
                        if (::player.isInitialized) {
                            player.shuffleModeEnabled = false
                        }
                        if (appSettings.shuffleModePersistence.value) {
                            appSettings.setSavedShuffleState(false)
                        }
                        serviceScope.launch {
                            delay(50)
                            updateCustomLayoutSmart()
                        }
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }

                    REPEAT_MODE_OFF -> {
                        serviceController?.repeatMode = Player.REPEAT_MODE_OFF
                        if (::player.isInitialized) {
                            player.repeatMode = Player.REPEAT_MODE_OFF
                        }
                        if (appSettings.repeatModePersistence.value) {
                            appSettings.setSavedRepeatMode(Player.REPEAT_MODE_OFF)
                        }
                        serviceScope.launch {
                            delay(50)
                            updateCustomLayoutSmart()
                        }
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }

                    REPEAT_MODE_ONE -> {
                        serviceController?.repeatMode = Player.REPEAT_MODE_ONE
                        if (::player.isInitialized) {
                            player.repeatMode = Player.REPEAT_MODE_ONE
                        }
                        if (appSettings.repeatModePersistence.value) {
                            appSettings.setSavedRepeatMode(Player.REPEAT_MODE_ONE)
                        }
                        serviceScope.launch {
                            delay(50)
                            updateCustomLayoutSmart()
                        }
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }

                    REPEAT_MODE_ALL -> {
                        serviceController?.repeatMode = Player.REPEAT_MODE_ALL
                        if (::player.isInitialized) {
                            player.repeatMode = Player.REPEAT_MODE_ALL
                        }
                        if (appSettings.repeatModePersistence.value) {
                            appSettings.setSavedRepeatMode(Player.REPEAT_MODE_ALL)
                        }
                        serviceScope.launch {
                            delay(50)
                            updateCustomLayoutSmart()
                        }
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }

                    FAVORITE_ON -> {
                        // Add current song to favorites
                        Log.d(TAG, "Favorite ON command received")
                        toggleCurrentSongFavorite()
                        // Immediate UI feedback for responsive feel
                        serviceScope.launch {
                            kotlinx.coroutines.delay(50) // Very short delay for immediate response
                            updateCustomLayoutSmart()
                        }
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }

                    FAVORITE_OFF -> {
                        // Remove current song from favorites  
                        Log.d(TAG, "Favorite OFF command received")
                        toggleCurrentSongFavorite()
                        // Immediate UI feedback for responsive feel
                        serviceScope.launch {
                            kotlinx.coroutines.delay(50) // Very short delay for immediate response
                            updateCustomLayoutSmart()
                        }
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }

                    else -> {
                        SessionResult(SessionError.ERROR_NOT_SUPPORTED)
                    }
                })
        }

        // NOTE: we avoid overriding onPlay directly because MediaLibrarySession callback
        // signatures vary across Media3 versions. Instead we enforce Rhythm Guard at the
        // player level via the Player.Listener implementation (see onPlayWhenReadyChanged).

        override fun onDisconnected(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ) {
            Log.d(TAG, "onDisconnected: ${controller.packageName}")
            super.onDisconnected(session, controller)
        }

        private fun grantArtworkProviderAccess(targetPackage: String) {
            this@MediaPlaybackService.grantArtworkProviderAccess(
                targetPackage = targetPackage,
                activeArtwork = if (::player.isInitialized) player.currentMediaItem?.mediaMetadata?.artworkUri else null
            )
        }
        
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>
        ): ListenableFuture<List<MediaItem>> {
            Log.d(TAG, "onAddMediaItems: ${mediaItems.size} items")
            
            val updatedMediaItems = mediaItems.map { mediaItem ->
                if (mediaItem.requestMetadata.searchQuery != null) {
                    // This is a search request
                    Log.d(TAG, "Search request: ${mediaItem.requestMetadata.searchQuery}")
                    mediaItem
                } else if (mediaItem.mediaId.isNotEmpty()) {
                    // Check if this is an external URI that we've cached
                    val cachedItem = externalUriCache[mediaItem.mediaId]
                    cachedItem ?: mediaItem
                } else {
                    mediaItem
                }
            }
            
            return Futures.immediateFuture(updatedMediaItems)
        }
        
        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<androidx.media3.session.LibraryResult<MediaItem>> {
            Log.d(TAG, "onGetLibraryRoot from ${browser.packageName}")
            
            // Create a root media item
            val rootItem = MediaItem.Builder()
                .setMediaId("root")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("Rhythm Music Library")
                        .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                        .setIsPlayable(false)
                        .setIsBrowsable(true)
                        .build()
                )
                .build()
                
            return Futures.immediateFuture(androidx.media3.session.LibraryResult.ofItem(rootItem, params))
        }
    }

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        super.onShuffleModeEnabledChanged(shuffleModeEnabled)
        Log.d(TAG, "Shuffle mode changed to: $shuffleModeEnabled")

        if (appSettings.shuffleModePersistence.value) {
            appSettings.setSavedShuffleState(shuffleModeEnabled)
        }

        // Broadcast explicit shuffle state updates so UI can reconcile queue order immediately.
        val intent = Intent(ACTION_SHUFFLE_STATE_CHANGED).apply {
            setPackage(packageName)
            putExtra(EXTRA_SHUFFLE_ENABLED, shuffleModeEnabled)
        }
        sendBroadcast(intent)

        // Use debounced update to prevent rapid UI changes
        scheduleCustomLayoutUpdate(50)
        if (::player.isInitialized) {
            updateWidgetFromMediaItem(player.currentMediaItem)
        }
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        super<Player.Listener>.onRepeatModeChanged(repeatMode)
        Log.d(TAG, "Repeat mode changed to: $repeatMode")
        if (appSettings.repeatModePersistence.value) {
            appSettings.setSavedRepeatMode(repeatMode)
        }
        // Use debounced update to prevent rapid UI changes
        scheduleCustomLayoutUpdate(50)
        if (::player.isInitialized) {
            updateWidgetFromMediaItem(player.currentMediaItem)
        }
    }
    
    // Mute state tracking
    private var volumeBeforeMute: Float = 1.0f
    private var isMuted: Boolean = false
    
    /**
     * Mute the player while preserving the volume level
     * Manual implementation since mute()/unmute() require newer Media3 version
     */
    private fun mutePlayer() {
        if (!isMuted) {
            volumeBeforeMute = player.volume
            player.volume = 0f
            isMuted = true
            Log.d(TAG, "Player muted (volume $volumeBeforeMute preserved)")
        }
    }
    
    /**
     * Unmute the player and restore the previous volume
     */
    private fun unmutePlayer() {
        if (isMuted) {
            player.volume = volumeBeforeMute
            isMuted = false
            Log.d(TAG, "Player unmuted (volume $volumeBeforeMute restored)")
        }
    }
    
    /**
     * Toggle mute state
     */
    private fun toggleMute() {
        if (isMuted) {
            unmutePlayer()
        } else {
            mutePlayer()
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        super.onMediaItemTransition(mediaItem, reason)
        val transitionMediaId = mediaItem?.mediaId
        if (
            QueueTimelinePolicy.shouldIgnoreMetadataOnlyTransition(
                reason = reason,
                currentMediaId = transitionMediaId,
                lastHandledMediaId = lastHandledControllerTransitionMediaId
            )
        ) {
            Log.d(TAG, "Ignoring metadata-only controller transition for mediaId=$transitionMediaId")
            return
        }
        clearLyricsState()

        Log.d(TAG, "Media item transitioned: ${mediaItem?.mediaMetadata?.title}, reason=$reason")
        
        // Update custom layout when song changes to reflect correct favorite state
        scheduleCustomLayoutUpdate(50) // Shorter delay for song transitions
        
        // Update widget with new song info
        updateWidgetFromMediaItem(mediaItem)
        updatePlaybackQuality()

        lastHandledControllerTransitionMediaId = transitionMediaId
    }
    
    override fun onIsPlayingChanged(isPlaying: Boolean) {
        super.onIsPlayingChanged(isPlaying)
        Log.d(TAG, "Is playing changed: $isPlaying")
        // Update widget when play/pause state changes
        updateWidgetFromMediaItem(player.currentMediaItem)
    }

    override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
        super.onPlaybackParametersChanged(playbackParameters)
        Log.d(TAG, "onPlaybackParametersChanged: speed=${playbackParameters.speed}, pitch=${playbackParameters.pitch}")
        if (::rhythmPlayerEngine.isInitialized && rhythmPlayerEngine.isInternalTempoSyncActive) {
            return
        }
        if (appSettings.playbackSpeed.value != playbackParameters.speed) {
            appSettings.setPlaybackSpeed(playbackParameters.speed)
        }
        if (appSettings.playbackPitch.value != playbackParameters.pitch) {
            appSettings.setPlaybackPitch(playbackParameters.pitch)
        }
    }
    
    private fun grantArtworkProviderAccess(targetPackage: String, activeArtwork: Uri?) {
        if (targetPackage.isBlank() || targetPackage == packageName) return
        try {
            grantUriPermission(
                targetPackage,
                "content://${RhythmAlbumArtProvider.PROVIDER_AUTHORITY}".toUri(),
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        if (activeArtwork?.authority == RhythmAlbumArtProvider.PROVIDER_AUTHORITY) {
            try {
                grantUriPermission(
                    targetPackage,
                    activeArtwork,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            trackGrantedArtworkUri(activeArtwork)
        }
    }

    private fun grantActiveArtworkAccess(artworkUri: Uri?) {
        if (artworkUri?.authority != RhythmAlbumArtProvider.PROVIDER_AUTHORITY) return
        // Proactively grant SystemUI and all connected controllers read access to the exact
        // per-track URI (prefix grants with query params are not honored on all Android 11/MIUI builds).
        val targets = linkedSetOf("com.android.systemui")
        mediaSession?.connectedControllers?.forEach { controller ->
            val pkg = controller.packageName
            if (pkg.isNotBlank() && pkg != packageName) {
                targets.add(pkg)
            }
        }
        targets.forEach { target ->
            try {
                grantUriPermission(target, artworkUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
        }
        trackGrantedArtworkUri(artworkUri)
    }

    private fun trackGrantedArtworkUri(uri: Uri) {
        val evicted = mutableListOf<Uri>()
        synchronized(recentGrantedArtworkUris) {
            recentGrantedArtworkUris.remove(uri)
            recentGrantedArtworkUris.addLast(uri)
            while (recentGrantedArtworkUris.size > 4) {
                evicted.add(recentGrantedArtworkUris.removeFirst())
            }
        }
        evicted.forEach { oldUri ->
            if (oldUri != uri) {
                try {
                    revokeUriPermission(oldUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun handleActiveTrackChanged(mediaItem: MediaItem?, reason: Int) {
        val transitionMediaId = mediaItem?.mediaId
        grantActiveArtworkAccess(mediaItem?.mediaMetadata?.artworkUri)

        rhythmGuardInFlightElapsedMs = 0L
        rhythmGuardTrackedMediaId = transitionMediaId
        rhythmGuardLastTickMs = android.os.SystemClock.elapsedRealtime()
        if (::rhythmPlayerEngine.isInitialized) {
            rhythmPlayerEngine.resetStreamHealth()
        }
        if (::preloadController.isInitialized) {
            val currentIndex = player.currentMediaItemIndex
            if (currentIndex != C.INDEX_UNSET) {
                preloadController.setPlayingIndex(currentIndex)
            }
        }

        if (appSettings.queuePersistenceEnabled.value) {
            val currentIndex = player.currentMediaItemIndex
            if (currentIndex != C.INDEX_UNSET) {
                appSettings.setSavedQueueIndex(currentIndex)
                // Reset position to 0L only when transitioning automatically to the next track.
                // Do NOT wipe saved position on playlist change or seek (e.g. queue restoration).
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    appSettings.setSavedPlaybackPosition(0L)
                }
                Log.d(TAG, "Persisted queue index $currentIndex on track transition (reason=$reason)")
            }
        }

        if (transitionMediaId != null && ::rhythmPlayerEngine.isInitialized) {
            val cachedTags = ReplayGainCache.get(transitionMediaId)
            if (cachedTags != null) {
                rhythmPlayerEngine.getActiveReplayGainProcessor()?.setTags(cachedTags)
            }
        }

        // Broadcast status for Tasker/KWGT/automation apps
        if (appSettings.broadcastStatusEnabled.value && mediaItem != null) {
            try {
                val song = convertMediaItemToSong(mediaItem)
                if (song != null) {
                    statusBroadcaster.broadcastNowPlaying(
                        song = song,
                        isPlaying = isPlaybackActiveForBroadcast(player),
                        position = player.currentPosition,
                        queueSize = player.mediaItemCount,
                        queuePosition = player.currentMediaItemIndex,
                        bluetoothLyricsMode = appSettings.bluetoothLyricsEnabled.value
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error broadcasting status on track change", e)
            }
        }

        // Update widget when media item changes
        syncDiscordPresence(isPlaying = player.isPlaying, mediaItem = mediaItem)
        serviceScope.launch {
            updateWidgetFromMediaItem(mediaItem)
        }

        lastHandledPlayerTransitionMediaId = transitionMediaId
    }

    private fun isPlaybackActiveForBroadcast(targetPlayer: Player = player): Boolean {
        return targetPlayer.isPlaying ||
            (targetPlayer.playWhenReady &&
                targetPlayer.playbackState != Player.STATE_ENDED &&
                targetPlayer.playbackState != Player.STATE_IDLE)
    }

    /**
     * Helper function to convert MediaItem to Song for scrobbling and widgets
     */
    private fun convertMediaItemToSong(mediaItem: MediaItem): Song? {
        return try {
            val extras = mediaItem.mediaMetadata.extras
            val canonicalTitle = extras?.getString(QueueTimelinePolicy.EXTRA_ORIGINAL_TITLE)
            val canonicalArtist = extras?.getString(QueueTimelinePolicy.EXTRA_ORIGINAL_ARTIST)
            val canonicalAlbum = extras?.getString(QueueTimelinePolicy.EXTRA_ORIGINAL_ALBUM)

            Song(
                id = mediaItem.mediaId,
                title = canonicalTitle
                    ?.takeIf { it.isNotBlank() }
                    ?: mediaItem.mediaMetadata.title?.toString()
                    ?: "Unknown",
                artist = canonicalArtist
                    ?.takeIf { it.isNotBlank() }
                    ?: mediaItem.mediaMetadata.artist?.toString()
                    ?: "Unknown",
                album = canonicalAlbum
                    ?.takeIf { it.isNotBlank() }
                    ?: mediaItem.mediaMetadata.albumTitle?.toString()
                    ?: "",
                uri = mediaItem.requestMetadata.mediaUri ?: Uri.EMPTY,
                artworkUri = mediaItem.mediaMetadata.artworkUri,
                duration = player.duration.takeIf { it > 0 }
                    ?: mediaItem.mediaMetadata.durationMs?.takeIf { it > 0 }
                    ?: 0L,
                trackNumber = 0,
                year = 0,
                genre = "",
                albumId = "",
                albumArtist = mediaItem.mediaMetadata.albumArtist?.toString()
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error converting MediaItem to Song", e)
            null
        }
    }

    private fun syncExternalOutputHapticsMute(audioManager: android.media.AudioManager?) {
        if (audioManager == null) return
        val outputs = runCatching { audioManager.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS) }
            .getOrNull() ?: emptyArray()
        val externalMuted = chromahub.rhythm.app.infrastructure.audio.haptics.MusicHapticsController
            .hasExternalMuteOutputDevice(outputs)
        musicHapticsController?.isExternalOutputMuted = externalMuted
        musicHapticsController?.syncAudioSession(currentAudioEffectsSessionId)
    }

    private fun updatePlaybackQuality() {
        try {
            val mediaItem = if (::player.isInitialized) player.currentMediaItem else null
            val song = mediaItem?.let { convertMediaItemToSong(it) }
            val engineFormatInfo = if (::rhythmPlayerEngine.isInitialized) rhythmPlayerEngine.currentEngineFormat.value else null
            val engineFormat = engineFormatInfo?.format ?: (if (::rhythmPlayerEngine.isInitialized) (rhythmPlayerEngine.masterPlayer as? ExoPlayer)?.audioFormat else null)
            val decoderName = engineFormatInfo?.decoderName.orEmpty().ifBlank {
                if (::rhythmPlayerEngine.isInitialized) rhythmPlayerEngine.getCurrentDecoderName() else ""
            }

            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val outputDevices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)

            val bluetoothDevice = outputDevices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
            }
            val usbDevice = outputDevices.firstOrNull {
                UsbBitPerfectPolicy.isUsbOutputDeviceType(it.type)
            }
            val wiredDevice = outputDevices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
            }

            val isA2dpOn = outputDevices.any {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
            }
            val mediaRouterSelectedRoute = try {
                androidx.mediarouter.media.MediaRouter.getInstance(applicationContext).selectedRoute
            } catch (_: Exception) { null }

            val isSpeakerForced = mediaRouterSelectedRoute?.isDefault == true && usbDevice == null && wiredDevice == null

            val isBt = (bluetoothDevice != null || btInfo != null) && isA2dpOn && !isSpeakerForced
            val isUsb = usbDevice != null
            val isWired = wiredDevice != null && !isBt && !isUsb

            val usbRoutingRequested = appSettings.audioRoutingMode.value == "app"
            val usbBitPerfectStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                BitPerfectUsbAudioOutputProvider.activeStatus.value
            } else {
                null
            }
            val trackRateForVerify = engineFormat?.sampleRate?.takeIf { it > 0 } ?: song?.sampleRate ?: 0
            val isBitPerfect = UsbBitPerfectPolicy.resolveVerifiedBitPerfectState(
                sdkInt = Build.VERSION.SDK_INT,
                bitPerfectRoutingRequested = usbRoutingRequested,
                isUsbOutput = isUsb,
                activeUsbSampleRateHz = usbBitPerfectStatus?.sampleRateHz,
                trackSampleRateHz = trackRateForVerify
            )

            val outputDeviceType: String
            val outputDeviceName: String
            when {
                isUsb -> {
                    outputDeviceType = when {
                        isBitPerfect -> "USB DAC (Bit-Perfect)"
                        usbRoutingRequested -> "USB Audio Device (Mixer Fallback)"
                        else -> "USB Audio Device"
                    }
                    val devName = usbBitPerfectStatus?.deviceName?.takeIf { it.isNotBlank() }
                        ?: usbDevice.productName?.toString()?.takeIf { it.isNotBlank() }
                    outputDeviceName = devName ?: "External USB DAC"
                }
                isBt -> {
                    outputDeviceType = "Bluetooth (A2DP)"
                    val devName = mediaRouterSelectedRoute?.name?.takeIf { !mediaRouterSelectedRoute.isDefault && it.isNotBlank() }
                        ?: bluetoothDevice?.productName?.toString()?.takeIf { it.isNotBlank() }
                    outputDeviceName = devName ?: "Bluetooth Audio Device"
                }
                isWired -> {
                    outputDeviceType = "Wired Headphones (3.5mm)"
                    val devName = wiredDevice.productName?.toString()?.takeIf { it.isNotBlank() }
                    outputDeviceName = devName ?: "Wired Audio Output"
                }
                else -> {
                    outputDeviceType = "Built-in Speaker"
                    outputDeviceName = "Device Speaker"
                }
            }

            val sourceCodec = song?.codec?.takeIf { it.isNotBlank() }
                ?: engineFormat?.sampleMimeType?.substringAfterLast('/')?.uppercase(Locale.US)
                ?: "Audio"
            val sourceBitrate = (song?.bitrate ?: 0).takeIf { it > 0 }?.div(1000)
                ?: (if (engineFormat != null && engineFormat.bitrate > 0) engineFormat.bitrate / 1000 else 0)
            val sourceSampleRate = (song?.sampleRate ?: 0).takeIf { it > 0 }
                ?: (engineFormat?.sampleRate ?: 0)
            val sourceChannels = (song?.channels ?: 2).takeIf { it > 0 }
                ?: (engineFormat?.channelCount ?: 2)

            val decodedSampleRate = usbBitPerfectStatus?.sampleRateHz?.takeIf { isBitPerfect && it > 0 }
                ?: engineFormat?.sampleRate
                ?: sourceSampleRate
            val decodedChannels = usbBitPerfectStatus?.channelCount?.takeIf { isBitPerfect && it > 0 }
                ?: engineFormat?.channelCount
                ?: sourceChannels
            val decodedMime = engineFormat?.sampleMimeType.orEmpty()
            val decodedBitrate = if (engineFormat != null && engineFormat.bitrate > 0) engineFormat.bitrate / 1000 else sourceBitrate
            val effectiveEncoding = if (isBitPerfect && usbBitPerfectStatus != null) {
                usbBitPerfectStatus.encoding
            } else {
                engineFormat?.pcmEncoding ?: C.ENCODING_INVALID
            }
            val decodedBitDepth = when (effectiveEncoding) {
                C.ENCODING_PCM_24BIT -> 24
                C.ENCODING_PCM_32BIT -> 32
                C.ENCODING_PCM_FLOAT -> 32
                C.ENCODING_PCM_16BIT -> 16
                else -> if (sourceSampleRate >= 88200 || (sourceCodec.contains("FLAC", ignoreCase = true) && sourceBitrate > 1500)) 24 else 16
            }

            val nativeHalSampleRate = try {
                (getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull() ?: 48000
            } catch (_: Exception) { 48000 }

            val currentBtInfo = btInfo
            val btCodec = if (isBt) currentBtInfo?.codec ?: "A2DP" else null
            val btBitrate = if (isBt) currentBtInfo?.quality else null
            val btSampleRate = if (isBt) currentBtInfo?.sampleRateHz else null
            val btBitsPerSample = if (isBt) currentBtInfo?.bitsPerSample else null

            val isResampled: Boolean
            val resamplingDesc: String?
            when {
                isBitPerfect -> {
                    isResampled = false
                    resamplingDesc = "Bit-Perfect direct pipeline (Android HAL bypass, no resampling)"
                }
                isUsb && usbRoutingRequested && sourceSampleRate > 0 && sourceSampleRate != nativeHalSampleRate -> {
                    isResampled = true
                    resamplingDesc = "Resampled to ${PlaybackQualityInfo.formatSampleRate(nativeHalSampleRate)} • Bit-perfect USB mixer unavailable for ${PlaybackQualityInfo.formatSampleRate(sourceSampleRate)}"
                }
                isBt && btSampleRate != null && btSampleRate > 0 && sourceSampleRate > 0 -> {
                    if (btSampleRate != sourceSampleRate) {
                        isResampled = true
                        resamplingDesc = "Resampled from ${PlaybackQualityInfo.formatSampleRate(sourceSampleRate)} to ${PlaybackQualityInfo.formatSampleRate(btSampleRate)} by Bluetooth stack"
                    } else {
                        isResampled = false
                        resamplingDesc = "Direct sample rate match (${PlaybackQualityInfo.formatSampleRate(sourceSampleRate)})"
                    }
                }
                else -> {
                    isResampled = false
                    resamplingDesc = null
                }
            }

            val detectedQuality = AudioQualityDetector.detectQuality(
                codec = sourceCodec,
                sampleRateHz = if (sourceSampleRate > 0) sourceSampleRate else decodedSampleRate,
                bitrateKbps = if (sourceBitrate > 0) sourceBitrate else decodedBitrate,
                bitDepth = decodedBitDepth,
                channelCount = if (sourceChannels > 0) sourceChannels else decodedChannels
            )

            val resolvedIcon = PlaybackQualityInfo.resolveIconRes(detectedQuality.qualityType, detectedQuality.qualityLabel)

            val isPcmFloatSupported = HiFiCapabilityChecker.isSupported()
            val isHardwareDecoder = DeviceCapabilitiesProvider.isLikelyHardwareDecoder(decoderName)

            val outputQualityStatus: String = when {
                isBitPerfect -> {
                    "Bit-Perfect • Direct 1:1 hardware pass-through"
                }
                isUsb && usbRoutingRequested -> {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        "USB Mixer Fallback • Bit-perfect mixer requires Android 14+"
                    } else {
                        "USB Mixer Fallback • DAC/HAL did not advertise matching bit-perfect mixer"
                    }
                }
                isBt -> {
                    val isLossyBt = btCodec in listOf("SBC", "AAC")
                    when {
                        isLossyBt -> "Compressed via Bluetooth (${btCodec ?: "A2DP"}) • Lossy output"
                        isResampled -> "Resampled to ${PlaybackQualityInfo.formatSampleRate(btSampleRate ?: 48000)} • Bluetooth limit"
                        else -> "Full quality output • Hi-Res Bluetooth (${btCodec ?: "LDAC"})"
                    }
                }
                sourceSampleRate > nativeHalSampleRate && !isBitPerfect -> {
                    "Resampled to ${PlaybackQualityInfo.formatSampleRate(nativeHalSampleRate)} • Capped by Android audio HAL"
                }
                decodedBitDepth > 16 && !isPcmFloatSupported -> {
                    "Truncated to 16-bit • Device lacks Hi-Fi float support"
                }
                decoderName.isNotBlank() && !isHardwareDecoder && sourceCodec in listOf("FLAC", "AAC", "MP3") -> {
                    "Software decoder fallback • ${decoderName.substringAfterLast('.')}"
                }
                detectedQuality.qualityType == AudioQualityDetector.QualityType.DOLBY_ATMOS -> {
                    "Spatial Audio • Full object rendering reproduced"
                }
                detectedQuality.isDolby || detectedQuality.isDTS || detectedQuality.qualityType == AudioQualityDetector.QualityType.MPEG_H_3D -> {
                    "Multichannel surround sound • Full quality reproduced"
                }
                detectedQuality.isLossless -> {
                    "Full quality output • Matched device capability"
                }
                else -> {
                    "Full source quality reproduced"
                }
            }

            val qualityInfo = PlaybackQualityInfo(
                sourceCodec = sourceCodec,
                sourceBitrateKbps = sourceBitrate,
                sourceSampleRateHz = sourceSampleRate,
                sourceBitDepth = decodedBitDepth,
                sourceChannels = sourceChannels,
                decoderName = decoderName,
                decodedSampleRateHz = decodedSampleRate,
                decodedBitDepth = decodedBitDepth,
                decodedChannels = decodedChannels,
                decodedMimeType = decodedMime,
                decodedBitrateKbps = decodedBitrate,
                outputDeviceName = outputDeviceName,
                outputDeviceType = outputDeviceType,
                isBluetooth = isBt,
                bluetoothCodec = btCodec,
                bluetoothBitrate = btBitrate,
                bluetoothSampleRateHz = btSampleRate,
                bluetoothBitDepth = btBitsPerSample,
                isResampled = isResampled,
                resamplingDescription = resamplingDesc,
                isBitPerfect = isBitPerfect,
                isLossless = detectedQuality.isLossless,
                isHiRes = detectedQuality.isHiRes,
                isDolby = detectedQuality.isDolby,
                isDTS = detectedQuality.isDTS,
                qualityCategory = detectedQuality.category,
                qualityType = detectedQuality.qualityType,
                qualityLabel = detectedQuality.qualityLabel,
                qualityDescription = detectedQuality.qualityDescription,
                outputQualityStatus = outputQualityStatus,
                iconResId = resolvedIcon
            )

            _currentPlaybackQuality.value = qualityInfo
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating playback quality telemetry", e)
        }
    }
    
    private fun updateWidgetFromMediaItem(mediaItem: MediaItem?) {
        if (!appSettings.widgetAutoUpdate.value) {
            return
        }
        if (mediaItem != null) {
            val song = convertMediaItemToSong(mediaItem)
            if (song != null) {
                val isFavorite = isCurrentSongFavorite()
                val hasPrevious = player.hasPreviousMediaItem()
                val hasNext = player.hasNextMediaItem()
                val isShuffleEnabled = player.shuffleModeEnabled
                val repeatMode = player.repeatMode
                val upNext = buildList {
                    val curIdx = player.currentMediaItemIndex
                    val total = player.mediaItemCount
                    for (offset in 1..3) {
                        val nextIdx = curIdx + offset
                        if (nextIdx in 0 until total) {
                            val meta = player.getMediaItemAt(nextIdx).mediaMetadata
                            val t = meta.title?.toString()?.trim().orEmpty()
                            val a = meta.artist?.toString()?.trim().orEmpty()
                            if (t.isNotBlank()) add(if (a.isNotBlank()) "$t — $a" else t)
                        }
                    }
                }
                val snapshotKey = buildString {
                    append(song.id)
                    append('|')
                    append(player.isPlaying)
                    append('|')
                    append(hasPrevious)
                    append('|')
                    append(hasNext)
                    append('|')
                    append(isFavorite)
                    append('|')
                    append(isShuffleEnabled)
                    append('|')
                    append(repeatMode)
                    append('|')
                    append(upNext.joinToString(";"))
                }

                if (snapshotKey == lastWidgetSnapshotKey) {
                    return
                }
                lastWidgetSnapshotKey = snapshotKey

                WidgetUpdater.updateWidget(this, song, player.isPlaying, hasPrevious, hasNext, isFavorite, isShuffleEnabled, repeatMode, upNext)
            } else {
                if (lastWidgetSnapshotKey == "empty|false") {
                    return
                }
                lastWidgetSnapshotKey = "empty|false"
                WidgetUpdater.updateWidget(this, null, false)
            }
        } else {
            if (lastWidgetSnapshotKey == "empty|false") {
                return
            }
            lastWidgetSnapshotKey = "empty|false"
            WidgetUpdater.updateWidget(this, null, false)
        }
    }

    private fun playRandomFromCurrentQueue() {
        val queueSize = player.mediaItemCount
        if (queueSize <= 0) {
            Log.w(TAG, "Cannot start explore playback: queue is empty")
            return
        }

        val randomIndex = if (queueSize == 1) 0 else kotlin.random.Random.nextInt(queueSize)
        player.seekTo(randomIndex, 0L)
        player.playWhenReady = true
        player.play()

        serviceScope.launch {
            delay(120)
            updateWidgetFromMediaItem(player.currentMediaItem)
        }
    }

    // Sleep Timer functionality
    private var sleepTimerOriginalVolume: Float? = null

    private fun launchTimerCoroutine(startTime: Long, durationMs: Long, fadeOut: Boolean, pauseOnly: Boolean): Job {
        return serviceScope.launch {
            val localStartTime = startTime
            val localFadeOut = fadeOut
            val localPauseOnly = pauseOnly

            try {
                if (localFadeOut && durationMs > 10000) {
                    var remainingTime = durationMs
                    while (remainingTime > 10000) {
                        delay(1000)
                        remainingTime = durationMs - (System.currentTimeMillis() - localStartTime)
                        if (remainingTime <= 0) break
                        broadcastSleepTimerStatus()
                    }

                    val originalVolume = player.volume
                    sleepTimerOriginalVolume = originalVolume
                    rhythmPlayerEngine.isInternalVolumeAdjustment = true
                    val fadeSteps = 100
                    val fadeInterval = 10000L / fadeSteps

                    for (i in fadeSteps downTo 0) {
                        val volume = originalVolume * (i.toFloat() / fadeSteps)
                        player.volume = volume
                        delay(fadeInterval)
                        if (i % 10 == 0) {
                            broadcastSleepTimerStatus()
                        }
                    }
                } else {
                    var remainingTime = durationMs
                    while (remainingTime > 0) {
                        delay(1000)
                        remainingTime = durationMs - (System.currentTimeMillis() - localStartTime)
                        if (remainingTime <= 0) break
                        broadcastSleepTimerStatus()
                    }
                }

                if (localPauseOnly) {
                    player.pause()
                    Log.d(TAG, "Sleep timer paused playback")
                } else {
                    player.stop()
                    Log.d(TAG, "Sleep timer stopped playback")
                }

                if (localFadeOut) {
                    sleepTimerOriginalVolume?.let { player.volume = it }
                }
                rhythmPlayerEngine.isInternalVolumeAdjustment = false

                resetSleepTimer()

            } catch (e: CancellationException) {
                Log.d(TAG, "Sleep timer was cancelled")
                rhythmPlayerEngine.isInternalVolumeAdjustment = false
            } catch (e: Exception) {
                Log.e(TAG, "Error in sleep timer", e)
                rhythmPlayerEngine.isInternalVolumeAdjustment = false
                resetSleepTimer()
            } finally {
                rhythmPlayerEngine.isInternalVolumeAdjustment = false
                broadcastSleepTimerStatus()
            }
        }
    }

    fun startSleepTimer(durationMs: Long, fadeOut: Boolean = true, pauseOnly: Boolean = false) {
        Log.d(TAG, "Starting sleep timer: ${durationMs}ms, fadeOut: $fadeOut, pauseOnly: $pauseOnly")
        stopSleepTimer()

        if (durationMs <= 0) {
            Log.e(TAG, "Invalid sleep timer duration: $durationMs")
            return
        }

        sleepTimerDurationMs = durationMs
        sleepTimerStartTime = System.currentTimeMillis()
        fadeOutEnabled = fadeOut
        pauseOnlyEnabled = pauseOnly

        broadcastSleepTimerStatus()

        sleepTimerJob = launchTimerCoroutine(sleepTimerStartTime, durationMs, fadeOut, pauseOnly)
        Log.d(TAG, "Sleep timer job started for ${durationMs}ms")
    }

    fun extendSleepTimer() {
        if (sleepTimerDurationMs <= 0L || sleepTimerStartTime <= 0L) return

        val now = System.currentTimeMillis()
        if (now - lastVolumeExtendTimeMs < 3000) return
        lastVolumeExtendTimeMs = now

        Log.d(TAG, "Extending sleep timer due to volume change")

        val duration = sleepTimerDurationMs
        val fadeOut = fadeOutEnabled
        val pauseOnly = pauseOnlyEnabled

        sleepTimerJob?.cancel()
        sleepTimerJob = null
        rhythmPlayerEngine.isInternalVolumeAdjustment = false

        sleepTimerStartTime = now
        sleepTimerJob = launchTimerCoroutine(now, duration, fadeOut, pauseOnly)
        broadcastSleepTimerStatus()
        Log.d(TAG, "Sleep timer extended for ${duration}ms")
    }

    fun stopSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null

        if (fadeOutEnabled) {
            sleepTimerOriginalVolume?.let { player.volume = it }
        }
        rhythmPlayerEngine.isInternalVolumeAdjustment = false

        resetSleepTimer()
        broadcastSleepTimerStatus()
        Log.d(TAG, "Sleep timer stopped")
    }

    fun getRemainingTimeMs(): Long {
        if (sleepTimerDurationMs <= 0L || sleepTimerStartTime <= 0L) {
            return 0L
        }

        val elapsed = System.currentTimeMillis() - sleepTimerStartTime
        return maxOf(0L, sleepTimerDurationMs - elapsed)
    }

    private fun resetSleepTimer() {
        sleepTimerDurationMs = 0L
        sleepTimerStartTime = 0L
        fadeOutEnabled = true
        pauseOnlyEnabled = false
    }
    
    private fun broadcastSleepTimerStatus() {
        val timerActive = isSleepTimerActive()
        val remainingTimeMs = getRemainingTimeMs()

        val intent = Intent(BROADCAST_SLEEP_TIMER_STATUS).apply {
            putExtra(EXTRA_TIMER_ACTIVE, timerActive)
            putExtra(EXTRA_REMAINING_TIME, remainingTimeMs)
            putExtra(EXTRA_TOTAL_TIME, sleepTimerDurationMs)
            setPackage(packageName)
        }
        sendBroadcast(intent)

        if (timerActive && sleepTimerDurationMs > 0L) {
            updateSleepTimerProgressNotification(
                remainingMs = remainingTimeMs,
                totalMs = sleepTimerDurationMs,
                pauseOnly = pauseOnlyEnabled
            )
        } else {
            cancelSleepTimerProgressNotification()
        }
    }

    private fun updateSleepTimerProgressNotification(
        remainingMs: Long,
        totalMs: Long,
        pauseOnly: Boolean
    ) {
        val safeTotalSeconds = (totalMs / 1000L).coerceAtLeast(1L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val remainingSeconds = (remainingMs / 1000L).coerceIn(0L, safeTotalSeconds.toLong()).toInt()
        val completedSeconds = (safeTotalSeconds - remainingSeconds).coerceIn(0, safeTotalSeconds)

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_PLAYER, true)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            2001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = getString(chromahub.rhythm.app.R.string.notification_sleep_timer_title)
        val timeText = formatSleepTimerDuration(remainingMs)
        val content = if (pauseOnly) {
            getString(chromahub.rhythm.app.R.string.notification_sleep_timer_pause_in, timeText)
        } else {
            getString(chromahub.rhythm.app.R.string.notification_sleep_timer_stop_in, timeText)
        }

        val notification = NotificationCompat.Builder(this, SLEEP_TIMER_CHANNEL_ID)
            .setSmallIcon(chromahub.rhythm.app.R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setOngoing(true)
            .setAutoCancel(false)
            .setProgress(safeTotalSeconds, completedSeconds, false)
            .setContentIntent(pendingIntent)
            .build()

        val appSettings = chromahub.rhythm.app.shared.data.model.AppSettings.getInstance(applicationContext)
        if (!appSettings.sleepTimerNotificationsEnabled.value) {
            return
        }

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(SLEEP_TIMER_NOTIFICATION_ID, notification)
    }

    private fun cancelSleepTimerProgressNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(SLEEP_TIMER_NOTIFICATION_ID)
    }

    private fun formatSleepTimerDuration(milliseconds: Long): String {
        val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L

        return if (hours > 0L) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
        }
    }
    
    private fun getPlayerAudioSessionId(): Int {
        return if (::rhythmPlayerEngine.isInitialized) rhythmPlayerEngine.getAudioSessionId() else 0
    }

    // Audio Effects (Equalizer) functionality
    fun getAudioSessionId(): Int {
        return try {
            getPlayerAudioSessionId()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting audio session ID", e)
            0
        }
    }
    
    private fun initializeRhythmProcessors() {
        if (rhythmBassBoostProcessor == null) {
            Log.w(TAG, "Rhythm bass boost processor is null, creating new instance")
            try {
                rhythmBassBoostProcessor = chromahub.rhythm.app.infrastructure.audio.RhythmBassBoostProcessor()
                isBassBoostAvailable = true
                appSettings.setBassBoostAvailable(true)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create bass boost processor", e)
                isBassBoostAvailable = false
                appSettings.setBassBoostAvailable(false)
            }
        }
        
        if (rhythmSpatializationProcessor == null) {
            Log.w(TAG, "Rhythm spatialization processor is null, creating new instance")
            try {
                rhythmSpatializationProcessor = chromahub.rhythm.app.infrastructure.audio.RhythmSpatializationProcessor()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create spatialization processor", e)
            }
        }
        
        if (rhythmMonoAudioProcessor == null) {
            Log.w(TAG, "Rhythm mono audio processor is null, creating new instance")
            try {
                rhythmMonoAudioProcessor = chromahub.rhythm.app.infrastructure.audio.RhythmMonoAudioProcessor()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create mono audio processor", e)
            }
        }

        if (rhythmViperProcessor == null) {
            Log.w(TAG, "Rhythm ViPER processor is null, creating new instance")
            try {
                val viperRepo = chromahub.rhythm.app.infrastructure.audio.viper.ViperSettingsRepository.getInstance(applicationContext)
                rhythmViperProcessor = chromahub.rhythm.app.infrastructure.audio.viper.ViperAudioProcessor().apply {
                    setApplicationContext(applicationContext)
                    setForcedBypass(shouldBypassDspForRoutingOrLiteMode())
                    updateConfig(viperRepo.configFlow.value)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create ViPER processor", e)
            }
        }

        if (rhythmParametricEqProcessor == null) {
            try {
                rhythmParametricEqProcessor = chromahub.rhythm.app.infrastructure.audio.peq.RhythmParametricEqAudioProcessor().also {
                    syncParametricEqFromSettings(it)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create Double-precision PEQ processor", e)
            }
        }
    }

    private fun syncParametricEqFromSettings(
        target: chromahub.rhythm.app.infrastructure.audio.peq.RhythmParametricEqAudioProcessor? = rhythmParametricEqProcessor
    ) {
        val peq = target ?: return
        val bypassDsp = shouldBypassDspForRoutingOrLiteMode()
        val useDoublePeq = appSettings.presetsPrefs.doublePrecisionPeqEnabled.value
        val eqEnabled = appSettings.equalizerEnabled.value && !bypassDsp && useDoublePeq
        val storedPeq = chromahub.rhythm.app.infrastructure.audio.peq.PeqSettings.fromJson(
            appSettings.presetsPrefs.parametricEqJson.value
        ) ?: run {
            val bands = AudioEffectsCoordinator.parseBandLevels(appSettings.equalizerBandLevels.value)
                ?.toList().orEmpty()
            if (bands.any { kotlin.math.abs(it) >= 0.01f }) {
                chromahub.rhythm.app.infrastructure.audio.peq.PeqFitter.from10BandDirect(bands)
            } else {
                chromahub.rhythm.app.infrastructure.audio.peq.PeqSettings()
            }
        }
        peq.updateSettings(storedPeq)
        peq.setEnabled(eqEnabled && !storedPeq.isFlat)
    }

    fun initializeAudioEffects() {
        // Initialize Rhythm processors unconditionally, they don't need session IDs
        initializeRhythmProcessors()

        val requestedSessionId = try {
            getPlayerAudioSessionId()
        } catch (e: Exception) {
            Log.e(TAG, "Error reading audio session ID", e)
            0
        }

        if (requestedSessionId == 0) {
            Log.w(TAG, "Invalid audio session ID (0), skipping effects initialization")
            return
        }

        scheduleAudioEffectsSync(
            sessionId = requestedSessionId,
            fullSessionSync = true,
            applyBands = true,
            useVolumeGuard = false
        )
    }

    private fun scheduleAudioEffectsSync(
        sessionId: Int = runCatching { getPlayerAudioSessionId() }.getOrDefault(0),
        fullSessionSync: Boolean = false,
        applyBands: Boolean = false,
        useVolumeGuard: Boolean = false,
        forceReattach: Boolean = false
    ) {
        if (isServiceDestroyed) return
        synchronized(effectsQueueLock) {
            if (sessionId != 0) {
                pendingAudioEffectsSessionId = sessionId
            }
            pendingEffectsSyncRequested = true
            if (fullSessionSync) pendingEffectsFullSync = true
            if (applyBands) pendingEffectsApplyBands = true
            if (useVolumeGuard) pendingEffectsUseVolumeGuard = true
            if (forceReattach) pendingEffectsForceReattach = true

            if (audioEffectsInitJob?.isActive == true) {
                return
            }

            audioEffectsInitJob = serviceScope.launch(Dispatchers.Default) {
                while (isActive && !isServiceDestroyed) {
                    val requestedSession: Int
                    val doFullSync: Boolean
                    val doApplyBands: Boolean
                    val doVolumeGuard: Boolean
                    val doForceReattach: Boolean
                    synchronized(effectsQueueLock) {
                        if (!pendingEffectsSyncRequested) {
                            audioEffectsInitJob = null
                            return@launch
                        }
                        pendingEffectsSyncRequested = false
                        requestedSession = pendingAudioEffectsSessionId
                        pendingAudioEffectsSessionId = 0
                        doFullSync = pendingEffectsFullSync
                        pendingEffectsFullSync = false
                        doApplyBands = pendingEffectsApplyBands
                        pendingEffectsApplyBands = false
                        doVolumeGuard = pendingEffectsUseVolumeGuard
                        pendingEffectsUseVolumeGuard = false
                        doForceReattach = pendingEffectsForceReattach
                        pendingEffectsForceReattach = false
                    }

                    audioEffectsInitMutex.withLock {
                        reconcileAudioEffectsInternal(
                            requestedSessionId = requestedSession,
                            fullSessionSync = doFullSync,
                            applyBands = doApplyBands,
                            useVolumeGuard = doVolumeGuard,
                            forceReattach = doForceReattach
                        )
                    }
                }
            }
        }
    }

    private suspend fun reconcileAudioEffectsInternal(
        requestedSessionId: Int,
        fullSessionSync: Boolean,
        applyBands: Boolean,
        useVolumeGuard: Boolean,
        forceReattach: Boolean = false
    ) {
        if (isServiceDestroyed) return
        try {
            isInitializingAudioEffects = true
            val resolvedSessionId = withContext(Dispatchers.Main.immediate) {
                getPlayerAudioSessionId()
            }.takeIf { it > 0 } ?: requestedSessionId

            syncRhythmProcessorsFromSettings()

            val shouldAttach = shouldAttachPlatformEqualizer()
            val (hasEffect, currentAttachedSession) = synchronized(equalizerHandleLock) {
                (equalizer != null) to attachedEqualizerSessionId
            }
            val action = AudioEffectsCoordinator.resolvePlatformEqualizerAction(
                shouldAttach = shouldAttach,
                targetSessionId = resolvedSessionId,
                attachedSessionId = currentAttachedSession,
                hasAttachedEffect = hasEffect,
                forceReattach = forceReattach
            )

            Log.d(
                TAG,
                "Reconciling audio effects: session=$resolvedSessionId attachedSession=$currentAttachedSession " +
                    "shouldAttach=$shouldAttach action=$action fullSync=$fullSessionSync"
            )

            when (action) {
                AudioEffectsCoordinator.PlatformEqualizerAction.DETACH -> {
                    pendingEqualizerLevels = null
                    pendingDirectBandLevel = null
                    if (hasEffect) {
                        val shouldGuard = useVolumeGuard && withContext(Dispatchers.Main.immediate) {
                            canUseEqualizerVolumeGuard()
                        }
                        if (shouldGuard) {
                            withContext(Dispatchers.Main.immediate) {
                                transitionPlatformEqualizerWithVolumeGuard(
                                    enable = false,
                                    detachOnDisable = true,
                                    forceRestart = false
                                )
                            }
                        } else {
                            withContext(Dispatchers.Main.immediate) {
                                cancelActiveVolumeGuardOnMain()
                            }
                            releasePlatformEqualizerNow("not needed by current settings")
                        }
                    }
                }
                AudioEffectsCoordinator.PlatformEqualizerAction.ATTACH_AND_ENABLE -> {
                    if (releasePlatformEqualizerNow("reattaching for session $resolvedSessionId")) {
                        delay(50)
                    }
                    if (isServiceDestroyed || !shouldAttachPlatformEqualizer()) {
                        return
                    }
                    val liveSessionId = withContext(Dispatchers.Main.immediate) {
                        getPlayerAudioSessionId()
                    }.takeIf { it > 0 } ?: resolvedSessionId
                    if (liveSessionId <= 0 || !attachPlatformEqualizerLocked(liveSessionId)) {
                        return
                    }
                    pendingDirectBandLevel = null
                    applySavedOrPendingLevelsToAttachedEqualizer()

                    val shouldGuard = useVolumeGuard && withContext(Dispatchers.Main.immediate) {
                        canUseEqualizerVolumeGuard()
                    }
                    if (shouldGuard) {
                        withContext(Dispatchers.Main.immediate) {
                            transitionPlatformEqualizerWithVolumeGuard(
                                enable = true,
                                detachOnDisable = false,
                                forceRestart = true
                            )
                        }
                    } else {
                        withContext(Dispatchers.Main.immediate) {
                            cancelActiveVolumeGuardOnMain()
                        }
                        setEqualizerEnabledSafe(true)
                    }
                }
                AudioEffectsCoordinator.PlatformEqualizerAction.KEEP_ENABLED -> {
                    val directBand = pendingDirectBandLevel
                    pendingDirectBandLevel = null
                    if (applyBands || pendingEqualizerLevels != null) {
                        applySavedOrPendingLevelsToAttachedEqualizer()
                    } else if (directBand != null) {
                        applyDirectBandToAttachedEqualizer(directBand.first, directBand.second)
                    }

                    val needsEnableOrRestore = !getEqualizerEnabledSafe() || withContext(Dispatchers.Main.immediate) {
                        activeVolumeGuardEnableTarget == false || equalizerVolumeRestoreTarget != null
                    }
                    if (needsEnableOrRestore) {
                        val shouldGuard = useVolumeGuard && withContext(Dispatchers.Main.immediate) {
                            canUseEqualizerVolumeGuard()
                        }
                        if (shouldGuard) {
                            withContext(Dispatchers.Main.immediate) {
                                transitionPlatformEqualizerWithVolumeGuard(
                                    enable = true,
                                    detachOnDisable = false,
                                    forceRestart = false
                                )
                            }
                        } else {
                            withContext(Dispatchers.Main.immediate) {
                                cancelActiveVolumeGuardOnMain()
                            }
                            setEqualizerEnabledSafe(true)
                        }
                    }
                }
            }

            if (resolvedSessionId > 0) {
                val sessionChanged = currentAudioEffectsSessionId != resolvedSessionId
                currentAudioEffectsSessionId = resolvedSessionId
                audioEffectsInitialized = true
                if (fullSessionSync || sessionChanged) {
                    musicHapticsController?.syncAudioSession(resolvedSessionId)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reconciling audio effects", e)
            audioEffectsInitialized = false
        } finally {
            isInitializingAudioEffects = false
        }
    }

    private fun syncRhythmProcessorsFromSettings() {
        try {
            if (shouldBypassDspForRoutingOrLiteMode()) {
                rhythmBassBoostProcessor?.setEnabled(false)
                rhythmSpatializationProcessor?.setEnabled(false)
                rhythmMonoAudioProcessor?.setEnabled(false)
                rhythmParametricEqProcessor?.setEnabled(false)
                rhythmViperProcessor?.setForcedBypass(true)
                if (::rhythmPlayerEngine.isInitialized) {
                    rhythmPlayerEngine.updateTrackSelectionParameters()
                }
                return
            }

            rhythmViperProcessor?.setForcedBypass(false)
            syncParametricEqFromSettings()

            val bassBoostShouldBeEnabled = appSettings.bassBoostEnabled.value
            rhythmBassBoostProcessor?.let { processor ->
                processor.setEnabled(bassBoostShouldBeEnabled)
                if (bassBoostShouldBeEnabled) {
                    processor.setStrength(appSettings.bassBoostStrength.value.toShort())
                }
            }

            val virtualizerEnabled = appSettings.virtualizerEnabled.value
            virtualizerStrength = appSettings.virtualizerStrength.value.toShort()
            rhythmSpatializationProcessor?.let { processor ->
                processor.setEnabled(virtualizerEnabled)
                processor.setStrength(virtualizerStrength)
            }

            val monoAudioEnabled = appSettings.monoAudioEnabled.value
            rhythmMonoAudioProcessor?.setEnabled(monoAudioEnabled)

            if (::rhythmPlayerEngine.isInitialized) {
                rhythmPlayerEngine.updateTrackSelectionParameters()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing Rhythm processors from settings", e)
        }
    }

    private fun applySavedOrPendingLevelsToAttachedEqualizer() {
        val pending = pendingEqualizerLevels
        pendingEqualizerLevels = null
        val levels = pending ?: AudioEffectsCoordinator.parseBandLevels(appSettings.equalizerBandLevels.value)
        if (levels != null && levels.isNotEmpty()) {
            applyEqualizerLevelsInternal(levels)
        }
    }

    private fun applyDirectBandToAttachedEqualizer(band: Short, level: Short) {
        withEqualizerSafe("setBandLevel", Unit) { eq ->
            val range = eq.bandLevelRange
            val clamped = level.coerceIn(range[0], range[1])
            eq.setBandLevel(band, clamped)
            Log.d(TAG, "Set equalizer band $band to level $clamped")
        }
    }

    private fun applyEqualizerLevelsInternal(levels: FloatArray) {
        withEqualizerSafe("apply preset levels", Unit) { eq ->
            val numberOfBands = eq.numberOfBands.toInt()
            val inputBands = levels.size
            val bandRange = eq.bandLevelRange

            val interpolatedLevels = if (inputBands == numberOfBands) {
                levels.copyOf()
            } else {
                interpolateBands(levels, numberOfBands, eq)
            }

            val maxGain = interpolatedLevels.maxOrNull() ?: 0f
            val headroom = if (maxGain > 0f) maxGain else 0f

            for (i in 0 until numberOfBands) {
                val effectiveLevelDb = interpolatedLevels[i] - headroom
                val rawLevel = (effectiveLevelDb * 100).toInt().toShort()
                val clamped = rawLevel.coerceIn(bandRange[0], bandRange[1])
                eq.setBandLevel(i.toShort(), clamped)
            }
            Log.d(TAG, "Applied equalizer preset: ${levels.size} UI bands -> $numberOfBands hardware bands (headroom: -${headroom}dB)")
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        if (enabled && shouldBypassDspForRoutingOrLiteMode()) {
            Log.i(TAG, "Cannot enable equalizer: Bit-Perfect mode or Lite Mode offload is active")
            return
        }

        if (appSettings.equalizerEnabled.value != enabled) {
            appSettings.setEqualizerEnabled(enabled)
        }
        syncParametricEqFromSettings()
        if (::rhythmPlayerEngine.isInitialized) {
            rhythmPlayerEngine.updateTrackSelectionParameters()
        }

        scheduleAudioEffectsSync(
            applyBands = enabled && shouldAttachPlatformEqualizer(),
            useVolumeGuard = true
        )
    }

    fun setEqualizerBandLevel(band: Short, level: Short) {
        syncParametricEqFromSettings()
        if (!shouldAttachPlatformEqualizer()) {
            if (synchronized(equalizerHandleLock) { equalizer != null }) {
                scheduleAudioEffectsSync(applyBands = false, useVolumeGuard = false)
            }
            return
        }

        val bandLevels = AudioEffectsCoordinator.parseBandLevels(appSettings.equalizerBandLevels.value)
        if (bandLevels != null) {
            pendingEqualizerLevels = bandLevels
            pendingDirectBandLevel = null
        } else {
            pendingDirectBandLevel = band to level
        }
        scheduleAudioEffectsSync(applyBands = bandLevels != null, useVolumeGuard = false)
    }
    
    fun getEqualizerBandLevel(band: Short): Short {
        return withEqualizerSafe("band level read", 0) { it.getBandLevel(band) }
    }
    
    fun getNumberOfBands(): Short {
        return withEqualizerSafe("band count read", 0) { it.numberOfBands }
    }
    
    fun getBandFreqRange(band: Short): IntArray? {
        return withEqualizerSafe("band frequency range read", null) { it.getBandFreqRange(band) }
    }
    
    fun isEqualizerSupported(): Boolean {
        // All devices now support equalizer with software implementation
        return true
    }
    
    /**
     * Get diagnostic information about audio effects state for debugging
     */
    fun getEqualizerDiagnostics(): String {
        return buildString {
            appendLine("=== Audio Effects Diagnostics ===")
            appendLine("Audio effects initialized: $audioEffectsInitialized")
            appendLine("Currently initializing: $isInitializingAudioEffects")
            appendLine("Audio session ID: ${getPlayerAudioSessionId()}")
            appendLine("")
            appendLine("--- Equalizer ---")
            val eqSnapshot = synchronized(equalizerHandleLock) { equalizer }
            appendLine("Equalizer object: ${if (eqSnapshot != null) "initialized (session $attachedEqualizerSessionId)" else "null"}")
            appendLine("Should attach platform EQ: ${shouldAttachPlatformEqualizer()} (routing=${appSettings.audioRoutingMode.value}, 64-bit PEQ=${appSettings.presetsPrefs.doublePrecisionPeqEnabled.value})")
            eqSnapshot?.let { eq ->
                appendLine("Enabled state: ${withEqualizerSafe("diagnostics enabled read", false) { eq.enabled }}")
                val bandCount = withEqualizerSafe("diagnostics band count read", 0) { eq.numberOfBands.toInt() }
                appendLine("Number of bands: $bandCount")
                appendLine("Band levels: ${(0 until bandCount).map { bandIndex -> withEqualizerSafe("diagnostics band level read", 0) { eq.getBandLevel(bandIndex.toShort()) } }}")
            }
            appendLine("Settings - Enabled: ${appSettings.equalizerEnabled.value}")
            appendLine("Settings - Preset: ${appSettings.equalizerPreset.value}")
            appendLine("Settings - AutoEQ: ${appSettings.autoEQProfile.value}")
            appendLine("Settings - Band levels: ${appSettings.equalizerBandLevels.value}")
            appendLine("")
            appendLine("--- Rhythm Bass Boost ---")
            appendLine("Processor: ${if (rhythmBassBoostProcessor != null) "initialized" else "null"}")
            rhythmBassBoostProcessor?.let { bb ->
                appendLine("Enabled state: ${bb.isEnabled()}")
                appendLine("Strength: ${bb.getStrength()}")
            }
            appendLine("Settings - Enabled: ${appSettings.bassBoostEnabled.value}")
            appendLine("Settings - Strength: ${appSettings.bassBoostStrength.value}")
            appendLine("Available: $isBassBoostAvailable")
            appendLine("")
            appendLine("--- Rhythm Spatialization ---")
            appendLine("Processor: ${if (rhythmSpatializationProcessor != null) "initialized" else "null"}")
            rhythmSpatializationProcessor?.let { sp ->
                appendLine("Enabled state: ${sp.isEnabled()}")
                appendLine("Strength: ${sp.getStrength()}")
            }
            appendLine("Settings - Enabled: ${appSettings.virtualizerEnabled.value}")
            appendLine("Settings - Strength: ${appSettings.virtualizerStrength.value}")
        }
    }
    
    fun isBassBoostSupported(): Boolean {
        return isBassBoostAvailable
    }
    
    fun applyEqualizerPreset(levels: FloatArray) {
        syncParametricEqFromSettings()
        if (!shouldAttachPlatformEqualizer()) {
            if (synchronized(equalizerHandleLock) { equalizer != null }) {
                scheduleAudioEffectsSync(applyBands = false, useVolumeGuard = false)
            }
            return
        }
        pendingEqualizerLevels = levels.copyOf()
        pendingDirectBandLevel = null
        scheduleAudioEffectsSync(applyBands = true, useVolumeGuard = false)
    }
    
    /**
     * Interpolates 10-band EQ settings to the available hardware bands.
     * Uses logarithmic frequency mapping based on actual hardware center frequencies when available.
     * 
     * Standard 10-band frequencies: 31Hz, 62Hz, 125Hz, 250Hz, 500Hz, 1kHz, 2kHz, 4kHz, 8kHz, 16kHz
     */
    private fun interpolateBands(inputLevels: FloatArray, outputBands: Int, eq: android.media.audiofx.Equalizer? = null): FloatArray {
        val hwFreqs = if (eq != null && outputBands > 0) {
            runCatching { FloatArray(outputBands) { b -> eq.getCenterFreq(b.toShort()) / 1000f } }.getOrNull()
        } else null
        return AudioEffectsCoordinator.interpolateBands(inputLevels, outputBands, hwFreqs)
    }
    
    fun setBassBoostEnabled(enabled: Boolean) {
        if (rhythmBassBoostProcessor == null) {
            Log.w(TAG, "Attempting to enable bass boost but Rhythm processor is null. Reinitializing.")
            initializeRhythmProcessors()
        }
        
        val actualEnabled = if (shouldBypassDspForRoutingOrLiteMode()) false else enabled
        rhythmBassBoostProcessor?.setEnabled(actualEnabled)
        Log.d(TAG, "Rhythm bass boost enabled: $actualEnabled (applies to next audio buffer)")
        if (::rhythmPlayerEngine.isInitialized) {
            rhythmPlayerEngine.updateTrackSelectionParameters()
        }
    }
    
    fun setBassBoostStrength(strength: Short) {
        try {
            if (rhythmBassBoostProcessor == null) {
                Log.w(TAG, "Cannot set bass boost strength: Rhythm processor is null")
                return
            }
            rhythmBassBoostProcessor?.setStrength(strength)
            Log.d(TAG, "Rhythm bass boost strength set to $strength (applies to next audio buffer)")
        } catch (e: Exception) {
            Log.e(TAG, "Error setting bass boost strength", e)
        }
    }
    
    fun getBassBoostStrength(): Short {
        return rhythmBassBoostProcessor?.getStrength() ?: 0
    }
    
    fun setVirtualizerEnabled(enabled: Boolean) {
        if (rhythmSpatializationProcessor == null) {
            Log.w(TAG, "Rhythm spatialization processor is null, reinitializing")
            initializeRhythmProcessors()
        }
        
        val actualEnabled = if (shouldBypassDspForRoutingOrLiteMode()) false else enabled
        rhythmSpatializationProcessor?.setEnabled(actualEnabled)
        virtualizerStrength = if (actualEnabled) virtualizerStrength else 0
        Log.d(TAG, "Rhythm spatialization enabled: $actualEnabled (applies to next audio buffer)")
        if (::rhythmPlayerEngine.isInitialized) {
            rhythmPlayerEngine.updateTrackSelectionParameters()
        }
    }
    
    fun setVirtualizerStrength(strength: Short) {
        try {
            virtualizerStrength = strength
            rhythmSpatializationProcessor?.setStrength(strength)
            Log.d(TAG, "Rhythm spatialization strength set to $strength (applies to next audio buffer)")
        } catch (e: Exception) {
            Log.e(TAG, "Error setting virtualizer strength", e)
        }
    }
    
    fun getVirtualizerStrength(): Short {
        return rhythmSpatializationProcessor?.getStrength() ?: virtualizerStrength
    }
    
    fun isSpatializationAvailable(): Boolean {
        // Rhythm spatialization is always available
        return rhythmSpatializationProcessor != null
    }
    
    fun getSpatializationStatus(): String {
        return when {
            rhythmSpatializationProcessor == null -> "Not initialized"
            !rhythmSpatializationProcessor!!.isEnabled() -> "Available (Rhythm-based)"
            else -> "Active (Rhythm-based)"
        }
    }

    fun setMonoAudioEnabled(enabled: Boolean) {
        if (rhythmMonoAudioProcessor == null) {
            Log.w(TAG, "Attempting to enable mono audio but Rhythm processor is null. Reinitializing.")
            initializeRhythmProcessors()
        }
        
        val actualEnabled = if (shouldBypassDspForRoutingOrLiteMode()) false else enabled
        rhythmMonoAudioProcessor?.setEnabled(actualEnabled)
        Log.d(TAG, "Rhythm mono audio enabled: $actualEnabled (applies to next audio buffer)")
        if (::rhythmPlayerEngine.isInitialized) {
            rhythmPlayerEngine.updateTrackSelectionParameters()
        }
    }

    
    // Public methods for external access
    fun getMediaSession(): MediaLibrarySession? = mediaSession
    
    fun getSleepTimerRemainingTime(): Long = sleepTimerDurationMs - (System.currentTimeMillis() - sleepTimerStartTime)
    
    fun isSleepTimerActive(): Boolean =
        sleepTimerDurationMs > 0L && sleepTimerStartTime > 0L && getRemainingTimeMs() > 0L
    
    private fun releaseAudioEffects() {
        try {
            pendingEqualizerLevels = null
            pendingDirectBandLevel = null
            releasePlatformEqualizerNow("releaseAudioEffects")
            currentAudioEffectsSessionId = 0
            audioEffectsInitialized = false
            
            // Reset Rhythm processors
            rhythmBassBoostProcessor?.reset()
            rhythmSpatializationProcessor?.reset()
            rhythmMonoAudioProcessor?.reset()
            rhythmViperProcessor?.reset()
            rhythmParametricEqProcessor?.reset()
            rhythmBassBoostProcessor = null
            rhythmSpatializationProcessor = null
            rhythmMonoAudioProcessor = null
            rhythmViperProcessor = null
            rhythmParametricEqProcessor = null
            musicHapticsController?.release()
            musicHapticsController = null
            statusBarLyricController?.clear()
            statusBarLyricController = null
            discordPresenceController?.clear()
            discordPresenceController = null
            
            Log.d(TAG, "Audio effects released")
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing audio effects", e)
        }
    }

    private fun syncDiscordPresence(isPlaying: Boolean, mediaItem: MediaItem?) {
        val controller = discordPresenceController ?: return
        if (!controller.isSupported) return
        val enabled = appSettings.streamingPrefs.discordRpcEnabled.value
        val appId = appSettings.streamingPrefs.discordRpcApplicationId.value
        if (!enabled || mediaItem == null || !isPlaying) {
            controller.onPlaybackUpdated(enabled, appId, null)
            return
        }
        val song = convertMediaItemToSong(mediaItem)
        val state = song?.let {
            chromahub.rhythm.app.infrastructure.network.presence.DiscordPresenceTrackState(
                title = it.title,
                artist = it.artist,
                album = it.album,
                durationMs = it.duration,
                positionMs = if (::player.isInitialized) player.currentPosition else 0L,
                isPlaying = isPlaying,
                codecLabel = it.codec,
                sampleRateHz = it.sampleRate
            )
        }
        controller.onPlaybackUpdated(enabled, appId, state)
    }
    
    /**
     * Called when the app is removed from recents (swiped away).
     * Implements the "stop playback on app close" setting.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val shouldStopPlayback = appSettings.stopPlaybackOnAppClose.value
        
        Log.d(TAG, "onTaskRemoved called - stopPlaybackOnAppClose: $shouldStopPlayback")
        
        if (shouldStopPlayback) {
            // User wants playback to stop when app is closed
            player.apply {
                playWhenReady = false
                stop()
                clearMediaItems()
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            super.onTaskRemoved(rootIntent)
            return
        }
        
        // If not stopping on close, check if we should keep the service alive
        // Only keep alive if actually playing or has media
        if (!player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) {
            // Nothing playing, stop the service
            Log.d(TAG, "No active playback, stopping service")
            stopSelf()
        } else {
            Log.d(TAG, "Continuing playback in background")
        }
        
        super.onTaskRemoved(rootIntent)
    }
}
