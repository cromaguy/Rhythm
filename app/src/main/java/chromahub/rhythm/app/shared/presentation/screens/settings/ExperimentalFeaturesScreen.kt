/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package chromahub.rhythm.app.shared.presentation.screens.settings



import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import androidx.compose.foundation.layout.PaddingValues
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.Icon

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import chromahub.rhythm.app.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.*
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Slider
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import chromahub.rhythm.app.BuildConfig
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.Playlist
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.data.repository.PlaybackStatsRepository
import chromahub.rhythm.app.shared.data.repository.StatsTimeRange
import chromahub.rhythm.app.util.GsonUtils
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.HapticType
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import kotlin.system.exitProcess
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.shared.presentation.components.common.ButtonGroupStyle
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveScrollBar
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveButtonGroup
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveGroupButton
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.AdaptiveSheetScrollContainer
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.RhythmAdaptiveModalSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SheetAdaptiveType
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.StandardBottomSheetHeader
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.groupedBottomSheetItemShape
import chromahub.rhythm.app.shared.presentation.components.common.StyledProgressBar
import chromahub.rhythm.app.shared.presentation.components.common.ProgressStyle
import chromahub.rhythm.app.shared.presentation.components.common.ThumbStyle
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.LicensesBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.UpdateBottomSheet
import chromahub.rhythm.app.ui.utils.LazyListStateSaver
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapeProvider
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapes
import chromahub.rhythm.app.shared.presentation.components.common.buildSplashBackdropShapes
import chromahub.rhythm.app.shared.presentation.components.common.SplashBackgroundOrbs
import chromahub.rhythm.app.shared.presentation.viewmodel.AppUpdaterViewModel
import chromahub.rhythm.app.shared.presentation.viewmodel.AppVersion
import chromahub.rhythm.app.ui.theme.getFontPreviewStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.io.File
import chromahub.rhythm.app.utils.FontLoader
import chromahub.rhythm.app.ui.theme.parseCustomColorScheme
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.TextView
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.text.HtmlCompat
import chromahub.rhythm.app.shared.presentation.components.common.M3FourColorCircularLoader
import chromahub.rhythm.app.shared.presentation.components.player.PlayingEqIcon
import chromahub.rhythm.app.shared.presentation.components.dialogs.CreatePlaylistDialog
import chromahub.rhythm.app.shared.presentation.components.dialogs.BulkPlaylistExportDialog
import chromahub.rhythm.app.shared.presentation.components.dialogs.PlaylistImportDialog
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShape
import chromahub.rhythm.app.shared.presentation.components.dialogs.PlaylistOperationProgressDialog
import chromahub.rhythm.app.shared.presentation.components.dialogs.PlaylistOperationResultDialog
import chromahub.rhythm.app.shared.presentation.components.dialogs.AppRestartDialog
import chromahub.rhythm.app.shared.presentation.components.player.PlayerChipOrderBottomSheet
import chromahub.rhythm.app.features.local.presentation.components.settings.HomeSectionOrderBottomSheet
import chromahub.rhythm.app.features.local.presentation.components.settings.LibraryTabOrderBottomSheet
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsGroup
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsItem
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonType
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonWeighted
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.flow.distinctUntilChanged

import chromahub.rhythm.app.shared.presentation.screens.settings.TunerSettingRow
import chromahub.rhythm.app.shared.presentation.screens.settings.TunerAnimatedSwitch
import chromahub.rhythm.app.shared.presentation.screens.settings.TunerSettingCard
import chromahub.rhythm.app.shared.presentation.screens.settings.SettingItem
import chromahub.rhythm.app.shared.presentation.screens.settings.SettingGroup


@Composable
fun ExperimentalFeaturesScreen(
    onBackClick: () -> Unit,
    onNavigateTo: (String) -> Unit = {},
    onNavigateToGoSettings: (() -> Unit)? = null
) {
    LabsSettingsScreen(
        onBackClick = onBackClick,
        onNavigateTo = onNavigateTo,
        onNavigateToGoSettings = onNavigateToGoSettings
    )
}

@Composable
fun LabsSettingsScreen(
    onBackClick: () -> Unit,
    onNavigateTo: (String) -> Unit = {},
    onNavigateToGoSettings: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val appSettings = AppSettings.getInstance(context)
    val appMode by appSettings.appMode.collectAsState()
    val hapticFeedbackEnabled by appSettings.hapticFeedbackEnabled.collectAsState()
    val enableAlbumEditing by appSettings.enableAlbumEditing.collectAsState()
    val haptic = LocalHapticFeedback.current
    
    val forcePlayerCompactMode by appSettings.forcePlayerCompactMode.collectAsState()
    
    val updaterViewModel: AppUpdaterViewModel = viewModel()
    val latestVersion by updaterViewModel.latestVersion.collectAsState()

    var showRestartDialog by remember { mutableStateOf(false) }
    var restartDialogMessage by remember { mutableStateOf("") }

    val audioRoutingMode by appSettings.audioRoutingMode.collectAsState()
    val isBitPerfect = audioRoutingMode == "app"
    var showAudioRoutingDialog by remember { mutableStateOf(false) }

    val playbackPrefs = remember(appSettings) { appSettings.playbackPrefs }
    val uiPrefs = remember(appSettings) { appSettings.uiPrefs }
    val streamingPrefs = remember(appSettings) { appSettings.streamingPrefs }

    val sampleRateCapHz by playbackPrefs.sampleRateCapHz.collectAsState()
    val surroundDownmixEnabled by playbackPrefs.surroundDownmixEnabled.collectAsState()
    val alacDecoderEnabled by playbackPrefs.alacDecoderEnabled.collectAsState()
    val musicHapticsEnabled by playbackPrefs.musicHapticsEnabled.collectAsState()
    val musicHapticsIntensity by playbackPrefs.musicHapticsIntensity.collectAsState()
    val autoMixBpmSync by playbackPrefs.autoMixBpmSyncEnabled.collectAsState()
    val isolatePreview by appSettings.externalPlayerIsolatePreview.collectAsState()
    val unifiedLibraryEnabled by appSettings.unifiedLibraryEnabled.collectAsState()
    val playerAmbientBackdropEnabled by appSettings.playerAmbientBackdropEnabled.collectAsState()
    val agslFluidBackdropEnabled by uiPrefs.agslFluidBackdropEnabled.collectAsState()
    val statusBarTickerEnabled by uiPrefs.statusBarTickerEnabled.collectAsState()
    val stallMonitorEnabled by appSettings.mainThreadStallMonitorEnabled.collectAsState()
    val playlistSyncUri by appSettings.playlistSyncUri.collectAsState()

    val listenBrainzToken by streamingPrefs.listenBrainzToken.collectAsState()
    val libreFmSessionKey by streamingPrefs.libreFmSessionKey.collectAsState()
    val malojaServerUrl by streamingPrefs.malojaServerUrl.collectAsState()
    val malojaToken by streamingPrefs.malojaToken.collectAsState()
    val discordRpcEnabled by streamingPrefs.discordRpcEnabled.collectAsState()
    val discordRpcAppId by streamingPrefs.discordRpcApplicationId.collectAsState()
    val discordSupported = remember {
        chromahub.rhythm.app.infrastructure.network.presence.DiscordPresenceFactory.isSupported()
    }

    val musicViewModel: MusicViewModel = viewModel()
    val labsScope = rememberCoroutineScope()
    var rollbackRefreshCounter by remember { mutableIntStateOf(0) }
    val hasSafetyRollback = remember(rollbackRefreshCounter) {
        musicViewModel.hasSafetyRollbackSnapshot()
    }

    var showSampleRateSheet by remember { mutableStateOf(false) }
    var showListenBrainzSheet by remember { mutableStateOf(false) }
    var showLibreFmSheet by remember { mutableStateOf(false) }
    var showMalojaSheet by remember { mutableStateOf(false) }
    var showDiscordSheet by remember { mutableStateOf(false) }
    var showM3uSyncSheet by remember { mutableStateOf(false) }

    val m3uSyncFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            appSettings.setPlaylistSyncUri(treeUri.toString())
            chromahub.rhythm.app.infrastructure.worker.M3uSyncWorker.enqueue(context)
            Toast.makeText(context, R.string.exp_m3u8_sync_enabled, Toast.LENGTH_SHORT).show()
        }
    }

    CollapsibleHeaderScreen(
        title = context.getString(R.string.settings_labs),
        showBackButton = true,
        onBackClick = onBackClick
    ) { modifier ->
        val settingGroups = buildList {
            add(
                SettingGroup(
                    title = stringResource(R.string.exp_section_audio_output),
                    items = listOf(
                        SettingItem(
                            icon = RhythmIcons.Devices.Usb,
                            title = context.getString(R.string.settings_audio_routing_mode),
                            description = when (audioRoutingMode) {
                                "app" -> context.getString(R.string.audio_routing_app)
                                "system" -> context.getString(R.string.audio_routing_system)
                                else -> context.getString(R.string.audio_routing_default)
                            },
                            onClick = { showAudioRoutingDialog = true },
                            settingKey = "audioRoutingMode"
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("speed", filled = true),
                            title = stringResource(R.string.exp_sample_rate_limit),
                            description = when (sampleRateCapHz) {
                                48_000 -> "48 kHz"
                                96_000 -> "96 kHz"
                                192_000 -> "192 kHz"
                                else -> stringResource(R.string.exp_sample_rate_native)
                            },
                            onClick = { if (!isBitPerfect) showSampleRateSheet = true },
                            enabled = !isBitPerfect,
                            settingKey = "sample_rate_cap_hz"
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("surround_sound", filled = true),
                            title = stringResource(R.string.exp_surround_downmix),
                            description = stringResource(R.string.exp_surround_downmix_desc),
                            toggleState = surroundDownmixEnabled && !isBitPerfect,
                            onToggleChange = { playbackPrefs.setSurroundDownmixEnabled(it) },
                            enabled = !isBitPerfect,
                            settingKey = "surround_downmix_enabled"
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("high_quality", filled = true),
                            title = stringResource(R.string.exp_alac_decoder),
                            description = stringResource(R.string.exp_alac_decoder_desc),
                            toggleState = alacDecoderEnabled,
                            onToggleChange = { playbackPrefs.setAlacDecoderEnabled(it) },
                            settingKey = "alac_decoder_enabled"
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("perm_device_information", filled = true),
                            title = context.getString(R.string.settings_category_device_capabilities_title),
                            description = context.getString(R.string.settings_category_device_capabilities_desc),
                            onClick = { onNavigateTo(SettingsRoutes.NATIVE_CAPABILITIES) }
                        )
                    )
                )
            )

            add(
                SettingGroup(
                    title = stringResource(R.string.exp_section_sound_haptics),
                    items = listOf(
                        SettingItem(
                            icon = MaterialSymbolIcon("developer_board", filled = true),
                            title = context.getString(R.string.settings_viper_title),
                            description = context.getString(R.string.settings_viper_desc),
                            onClick = { onNavigateTo(SettingsRoutes.VIPER) }
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("vibration", filled = true),
                            title = context.getString(R.string.settings_rhythm_haptics),
                            description = when {
                                isBitPerfect -> context.getString(R.string.audio_routing_bit_perfect_disabled_effect)
                                musicHapticsEnabled -> "${context.getString(R.string.status_active)} • ${(musicHapticsIntensity * 100).toInt()}%"
                                else -> context.getString(R.string.settings_rhythm_haptics_desc)
                            },
                            toggleState = musicHapticsEnabled && !isBitPerfect,
                            onToggleChange = { playbackPrefs.setMusicHapticsEnabled(it) },
                            onClick = { if (!isBitPerfect) onNavigateTo(SettingsRoutes.RHYTHM_HAPTICS) },
                            enabled = !isBitPerfect,
                            settingKey = "music_haptics_enabled"
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("graphic_eq", filled = true),
                            title = stringResource(R.string.exp_smart_transitions),
                            description = stringResource(R.string.exp_smart_transitions_desc),
                            toggleState = autoMixBpmSync,
                            onToggleChange = { playbackPrefs.setAutoMixBpmSyncEnabled(it) },
                            settingKey = "automix_bpm_sync_enabled"
                        )
                    )
                )
            )

            add(
                SettingGroup(
                    title = stringResource(R.string.exp_section_library),
                    items = listOf(
                        SettingItem(
                            icon = MaterialSymbolIcon("layers"),
                            title = context.getString(R.string.settings_unified_library),
                            description = context.getString(R.string.settings_unified_library_desc),
                            toggleState = unifiedLibraryEnabled,
                            onToggleChange = { appSettings.setUnifiedLibraryEnabled(it) },
                            settingKey = "unifiedLibraryEnabled"
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("edit"),
                            title = context.getString(R.string.settings_enable_album_editing),
                            description = context.getString(R.string.settings_enable_album_editing_desc),
                            toggleState = enableAlbumEditing,
                            onToggleChange = { appSettings.setEnableAlbumEditing(it) },
                            settingKey = "enableAlbumEditing"
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("cloud_queue"),
                            title = context.getString(R.string.exp_go_mode),
                            description = context.getString(R.string.exp_go_mode_desc),
                            toggleState = appMode == "STREAMING",
                            onToggleChange = { enabled ->
                                appSettings.setAppMode(if (enabled) "STREAMING" else "LOCAL")
                            },
                            onClick = { onNavigateToGoSettings?.invoke() }
                        )
                    )
                )
            )

            add(
                SettingGroup(
                    title = stringResource(R.string.exp_section_player_display),
                    items = listOf(
                        SettingItem(
                            icon = MaterialSymbolIcon("water_drop"),
                            title = stringResource(R.string.exp_beat_backdrop),
                            description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                stringResource(R.string.exp_backdrop_desc)
                            } else {
                                stringResource(R.string.exp_backdrop_requires_13)
                            },
                            toggleState = agslFluidBackdropEnabled,
                            onToggleChange = { uiPrefs.setAgslFluidBackdropEnabled(it) },
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && playerAmbientBackdropEnabled,
                            settingKey = "agsl_fluid_backdrop_enabled"
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("subtitles"),
                            title = stringResource(R.string.exp_status_lyrics),
                            description = stringResource(R.string.exp_status_lyrics_desc),
                            toggleState = statusBarTickerEnabled,
                            onToggleChange = { uiPrefs.setStatusBarTickerEnabled(it) },
                            settingKey = "status_bar_ticker_enabled"
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("smartphone"),
                            title = context.getString(R.string.exp_force_player_compact_mode),
                            description = context.getString(R.string.exp_force_player_compact_mode_desc),
                            toggleState = forcePlayerCompactMode,
                            onToggleChange = { appSettings.setForcePlayerCompactMode(it) }
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("queue_music"),
                            title = context.getString(R.string.external_player_isolate_preview),
                            description = context.getString(R.string.external_player_isolate_preview_desc),
                            toggleState = isolatePreview,
                            onToggleChange = { appSettings.setExternalPlayerIsolatePreview(it) },
                            settingKey = "external_player_isolate_preview"
                        )
                    )
                )
            )

            add(
                SettingGroup(
                    title = stringResource(R.string.exp_section_scrobbling),
                    items = listOf(
                        SettingItem(
                            icon = MaterialSymbolIcon("graphic_eq"),
                            title = stringResource(R.string.exp_listenbrainz),
                            description = if (!listenBrainzToken.isNullOrBlank()) stringResource(R.string.exp_status_connected) else stringResource(R.string.exp_tap_add_token),
                            onClick = { showListenBrainzSheet = true },
                            settingKey = "listenbrainz_scrobble"
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("radio"),
                            title = stringResource(R.string.exp_librefm),
                            description = if (!libreFmSessionKey.isNullOrBlank()) stringResource(R.string.exp_status_connected) else stringResource(R.string.exp_tap_sign_in),
                            onClick = { showLibreFmSheet = true },
                            settingKey = "librefm_scrobble"
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("dns"),
                            title = stringResource(R.string.exp_maloja),
                            description = if (!malojaServerUrl.isNullOrBlank() && !malojaToken.isNullOrBlank()) stringResource(R.string.exp_connected_to, malojaServerUrl.orEmpty()) else stringResource(R.string.exp_tap_set_server),
                            onClick = { showMalojaSheet = true },
                            settingKey = "maloja_scrobble"
                        )
                    ) + if (discordSupported) {
                        listOf(
                            SettingItem(
                                icon = MaterialSymbolIcon("sensors"),
                                title = stringResource(R.string.exp_discord_presence),
                                description = when {
                                    discordRpcEnabled && discordRpcAppId.isNotBlank() -> stringResource(R.string.status_active)
                                    discordRpcEnabled -> stringResource(R.string.exp_tap_discord_app_id)
                                    else -> stringResource(R.string.exp_show_active_track_discord)
                                },
                                toggleState = discordRpcEnabled,
                                onToggleChange = { checked -> streamingPrefs.setDiscordRpcConfig(checked, discordRpcAppId) },
                                onClick = { showDiscordSheet = true },
                                settingKey = "discord_rpc_enabled"
                            )
                        )
                    } else emptyList()
                )
            )

            add(
                SettingGroup(
                    title = stringResource(R.string.exp_section_backup),
                    items = listOf(
                        SettingItem(
                            icon = MaterialSymbolIcon("sync"),
                            title = stringResource(R.string.exp_auto_sync),
                            description = if (playlistSyncUri.isNullOrBlank()) {
                                stringResource(R.string.exp_m3u8_keep_synced)
                            } else {
                                stringResource(R.string.exp_m3u8_syncing)
                            },
                            onClick = { showM3uSyncSheet = true },
                            settingKey = "m3u8_playlist_sync"
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("history"),
                            title = stringResource(R.string.exp_undo_restore),
                            description = if (hasSafetyRollback) {
                                stringResource(R.string.exp_rollback_available)
                            } else {
                                stringResource(R.string.exp_rollback_none)
                            },
                            onClick = {
                                if (hasSafetyRollback) {
                                    musicViewModel.restoreLastSafetyRollback()
                                    rollbackRefreshCounter++
                                    Toast.makeText(context, R.string.exp_rollback_restored, Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = hasSafetyRollback,
                            settingKey = "backup_safety_rollback"
                        ),
                        SettingItem(
                            icon = MaterialSymbolIcon("monitor_heart", filled = true),
                            title = stringResource(R.string.exp_freeze_monitor),
                            description = stringResource(R.string.exp_freeze_monitor_desc),
                            toggleState = stallMonitorEnabled,
                            onToggleChange = { enabled ->
                                appSettings.setMainThreadStallMonitorEnabled(enabled)
                                chromahub.rhythm.app.RhythmApplication.instance.setStallMonitorEnabled(enabled)
                            },
                            settingKey = "main_thread_stall_watchdog"
                        ),
                        SettingItem(
                            MaterialSymbolIcon("running_with_errors"),
                            context.getString(R.string.exp_track_error_checker),
                            context.getString(R.string.exp_track_error_checker_desc),
                            toggleState = appSettings.trackErrorCheckerEnabled.collectAsState().value,
                            onToggleChange = { appSettings.setTrackErrorCheckerEnabled(it) }
                        ),
                        SettingItem(
                            RhythmIcons.Code,
                            context.getString(R.string.exp_codec_monitoring),
                            context.getString(R.string.exp_codec_monitoring_desc),
                            toggleState = appSettings.codecMonitoringEnabled.collectAsState().value,
                            onToggleChange = { appSettings.setCodecMonitoringEnabled(it) }
                        ),
                        SettingItem(
                            RhythmIcons.Headphones,
                            context.getString(R.string.exp_audio_device_logging),
                            context.getString(R.string.exp_audio_device_logging_desc),
                            toggleState = appSettings.audioDeviceLoggingEnabled.collectAsState().value,
                            onToggleChange = { appSettings.setAudioDeviceLoggingEnabled(it) }
                        ),
                        SettingItem(
                            RhythmIcons.BugReport,
                            context.getString(R.string.exp_test_crash),
                            context.getString(R.string.exp_test_crash_desc),
                            onClick = { chromahub.rhythm.app.util.CrashReporter.testCrash() }
                        )
                    )
                )
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp + LocalMiniPlayerPadding.current.calculateBottomPadding()),
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 24.dp)
        ) {
            items(settingGroups, key = { "setting_${it.title}_${settingGroups.indexOf(it)}" }) { group ->
                Spacer(modifier = Modifier.height(24.dp))

                val materialItems = group.items.map { item ->
                    toMaterial3SettingsItem(context = context, item = item, hapticFeedback = haptic)
                }

                Material3SettingsGroup(
                    title = group.title,
                    items = materialItems,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            }




            
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = MaterialSymbolIcon("lightbulb", filled = true),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = context.getString(R.string.updates_experimental_coming),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(40.dp)) }
        }
    }

    if (showRestartDialog) {
        AppRestartDialog(
            onDismiss = { showRestartDialog = false },
            onRestart = {
                showRestartDialog = false
                chromahub.rhythm.app.util.AppRestarter.restartApp(context)
            },
            onContinue = {
                showRestartDialog = false
            },
            message = restartDialogMessage
        )
    }

    if (showAudioRoutingDialog) {
        AudioRoutingDialog(
            onDismiss = { showAudioRoutingDialog = false },
            appSettings = appSettings,
            context = context,
            haptic = haptic
        )
    }

    if (showSampleRateSheet) {
        SampleRateCapBottomSheet(
            currentSampleRateHz = sampleRateCapHz,
            onSelect = { hz ->
                playbackPrefs.setSampleRateCapHz(hz)
                showSampleRateSheet = false
            },
            onDismiss = { showSampleRateSheet = false },
            haptic = haptic
        )
    }

    if (showM3uSyncSheet) {
        M3uSyncOptionsBottomSheet(
            syncUri = playlistSyncUri,
            onSelectFolder = {
                showM3uSyncSheet = false
                m3uSyncFolderLauncher.launch(null)
            },
            onSyncNow = {
                chromahub.rhythm.app.infrastructure.worker.M3uSyncWorker.enqueue(context)
                Toast.makeText(context, R.string.exp_m3u8_sync_scheduled, Toast.LENGTH_SHORT).show()
                showM3uSyncSheet = false
            },
            onDisable = {
                appSettings.setPlaylistSyncUri(null)
                Toast.makeText(context, R.string.exp_m3u8_sync_disabled, Toast.LENGTH_SHORT).show()
                showM3uSyncSheet = false
            },
            onDismiss = { showM3uSyncSheet = false },
            haptic = haptic
        )
    }

    if (showListenBrainzSheet) {
        ListenBrainzLabsBottomSheet(
            currentToken = listenBrainzToken,
            onSave = { token ->
                streamingPrefs.setListenBrainzToken(token)
                showListenBrainzSheet = false
            },
            onDismiss = { showListenBrainzSheet = false }
        )
    }

    if (showLibreFmSheet) {
        LibreFmLabsBottomSheet(
            hasActiveSession = !libreFmSessionKey.isNullOrBlank(),
            onConnect = { username, password ->
                labsScope.launch {
                    val res = chromahub.rhythm.app.infrastructure.network.scrobble.MultiScrobblerManager
                        .getInstance(context)
                        .authenticateLibreFm(username, password)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            context,
                            if (res.isSuccess) context.getString(R.string.exp_librefm_connected) else (res.exceptionOrNull()?.message ?: context.getString(R.string.exp_sign_in_failed)),
                            Toast.LENGTH_SHORT
                        ).show()
                        if (res.isSuccess) showLibreFmSheet = false
                    }
                }
            },
            onDisconnect = {
                streamingPrefs.setLibreFmSessionKey(null)
                showLibreFmSheet = false
            },
            onDismiss = { showLibreFmSheet = false }
        )
    }

    if (showMalojaSheet) {
        MalojaLabsBottomSheet(
            currentUrl = malojaServerUrl,
            currentToken = malojaToken,
            onSave = { url, token ->
                streamingPrefs.setMalojaConfig(url, token)
                showMalojaSheet = false
            },
            onDismiss = { showMalojaSheet = false }
        )
    }

    if (showDiscordSheet && discordSupported) {
        DiscordRpcLabsBottomSheet(
            enabled = discordRpcEnabled,
            currentAppId = discordRpcAppId,
            onSave = { enabled, appId ->
                streamingPrefs.setDiscordRpcConfig(enabled = enabled && appId.isNotBlank(), applicationId = appId)
                showDiscordSheet = false
            },
            onDismiss = { showDiscordSheet = false }
        )
    }
}

@Composable
private fun SampleRateCapBottomSheet(
    currentSampleRateHz: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    haptic: HapticFeedback
) {
    val context = LocalContext.current
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    val options = listOf(
        Triple(0, stringResource(R.string.exp_sample_rate_native), stringResource(R.string.exp_sample_rate_native_desc)),
        Triple(48_000, "48 kHz", stringResource(R.string.exp_sample_rate_48_desc)),
        Triple(96_000, "96 kHz", stringResource(R.string.exp_sample_rate_96_desc)),
        Triple(192_000, "192 kHz", stringResource(R.string.exp_sample_rate_192_desc))
    )

    RhythmAdaptiveModalSheet(
        adaptiveType = SheetAdaptiveType.COMPACT_DIALOG,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.primary) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
    ) {
        StandardBottomSheetHeader(
            title = stringResource(R.string.exp_sample_rate_limit),
            subtitle = stringResource(R.string.exp_sample_rate_desc),
            visible = true
        )
        val scrollState = rememberScrollState()
        AdaptiveSheetScrollContainer(scrollState = scrollState, modifier = Modifier.fillMaxWidth()) { endPadding ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(start = 24.dp, end = 24.dp + endPadding, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEachIndexed { index, (hz, title, subtitle) ->
                    val isSelected = currentSampleRateHz == hz
                    Card(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            onSelect(hz)
                        },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        shape = groupedBottomSheetItemShape(index, options.size),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = MaterialSymbolIcon("speed", filled = isSelected),
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = RhythmIcons.CheckCircle,
                                    contentDescription = context.getString(R.string.cd_selected),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun M3uSyncOptionsBottomSheet(
    syncUri: String?,
    onSelectFolder: () -> Unit,
    onSyncNow: () -> Unit,
    onDisable: () -> Unit,
    onDismiss: () -> Unit,
    haptic: HapticFeedback
) {
    val context = LocalContext.current
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    val hasFolder = !syncUri.isNullOrBlank()
    val optionCount = if (hasFolder) 3 else 1

    RhythmAdaptiveModalSheet(
        adaptiveType = SheetAdaptiveType.COMPACT_DIALOG,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.primary) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
    ) {
        StandardBottomSheetHeader(
            title = stringResource(R.string.exp_auto_sync),
            subtitle = if (hasFolder) stringResource(R.string.exp_folder_selected) else stringResource(R.string.exp_pick_folder),
            visible = true
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Card(
                onClick = {
                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                    onSelectFolder()
                },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = groupedBottomSheetItemShape(0, optionCount),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = RhythmIcons.FolderOpen, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (hasFolder) stringResource(R.string.exp_change_folder) else stringResource(R.string.exp_choose_folder), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.exp_pick_sync_folder), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (hasFolder) {
                Card(
                    onClick = {
                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                        onSyncNow()
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = groupedBottomSheetItemShape(1, optionCount),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = MaterialSymbolIcon("sync", filled = true), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.exp_sync_now), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(stringResource(R.string.exp_sync_now_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f))
                        }
                    }
                }
                Card(
                    onClick = {
                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                        onDisable()
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = groupedBottomSheetItemShape(2, optionCount),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = MaterialSymbolIcon("link_off"), contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.exp_turn_off_sync), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text(stringResource(R.string.exp_turn_off_sync_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.72f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabsStatusBannerCard(
    connected: Boolean,
    connectedText: String,
    disconnectedText: String
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (connected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (connected) RhythmIcons.CheckCircle else MaterialSymbolIcon("info"),
                contentDescription = null,
                tint = if (connected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = if (connected) connectedText else disconnectedText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (connected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LabsSheetInputCard(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: MaterialSymbolIcon,
    index: Int,
    totalCount: Int,
    isSecret: Boolean = false,
    digitsOnly: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done
) {
    var revealed by remember { mutableStateOf(false) }
    val textState = rememberTextFieldState(value)
    LaunchedEffect(value) {
        if (textState.text.toString() != value) {
            textState.setTextAndPlaceCursorAtEnd(value)
        }
    }
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }
            .distinctUntilChanged()
            .collect { current ->
                val filtered = if (digitsOnly) current.filter { it.isDigit() } else current
                if (digitsOnly && filtered != current) {
                    textState.setTextAndPlaceCursorAtEnd(filtered)
                }
                onValueChange(filtered)
            }
    }
    val decorator = TextFieldDecorator { innerTextField ->
        Box(modifier = Modifier.fillMaxWidth()) {
            if (textState.text.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
            }
            innerTextField()
        }
    }

    Card(
        shape = groupedBottomSheetItemShape(index, totalCount),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (isSecret) {
                    BasicSecureTextField(
                        state = textState,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                        textObfuscationMode = if (revealed) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                        modifier = Modifier.fillMaxWidth(),
                        decorator = decorator
                    )
                } else {
                    BasicTextField(
                        state = textState,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                        modifier = Modifier.fillMaxWidth(),
                        decorator = decorator
                    )
                }
            }
            if (isSecret && textState.text.isNotEmpty()) {
                IconButton(
                    onClick = { revealed = !revealed },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = MaterialSymbolIcon(if (revealed) "visibility_off" else "visibility"),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (textState.text.isNotEmpty()) {
                IconButton(
                    onClick = { textState.clearText() },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = RhythmIcons.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ListenBrainzLabsBottomSheet(
    currentToken: String?,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    var tokenInput by remember(currentToken) { mutableStateOf(currentToken.orEmpty()) }
    LaunchedEffect(Unit) { sheetState.expand() }

    RhythmAdaptiveModalSheet(
        adaptiveType = SheetAdaptiveType.COMPACT_DIALOG,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.primary) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
    ) {
        StandardBottomSheetHeader(title = stringResource(R.string.exp_listenbrainz), subtitle = stringResource(R.string.exp_listenbrainz_sheet_subtitle), visible = true)
        val scrollState = rememberScrollState()
        AdaptiveSheetScrollContainer(scrollState = scrollState, modifier = Modifier.fillMaxWidth()) { endPadding ->
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(scrollState).padding(start = 24.dp, end = 24.dp + endPadding, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LabsStatusBannerCard(
                    connected = !currentToken.isNullOrBlank(),
                    connectedText = stringResource(R.string.exp_banner_connected_scrobbling),
                    disconnectedText = stringResource(R.string.exp_listenbrainz_banner_disconnected)
                )
                LabsSheetInputCard(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = stringResource(R.string.exp_user_token),
                    placeholder = stringResource(R.string.exp_listenbrainz_token_hint),
                    icon = MaterialSymbolIcon("key"),
                    index = 0,
                    totalCount = 1,
                    isSecret = true
                )
                RhythmGroupedButton(modifier = Modifier.fillMaxWidth(), size = RhythmButtonSize.Large) {
                    RhythmButtonWeighted(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            onDismiss()
                        },
                        type = RhythmButtonType.Tonal,
                        size = RhythmButtonSize.Large,
                        text = stringResource(R.string.ui_cancel),
                        isFirst = true,
                        isLast = false
                    )
                    RhythmButtonWeighted(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                            onSave(tokenInput.trim())
                        },
                        type = RhythmButtonType.Filled,
                        size = RhythmButtonSize.Large,
                        text = if (tokenInput.isBlank() && !currentToken.isNullOrBlank()) "Disconnect" else stringResource(R.string.ui_save),
                        icon = MaterialSymbolIcon("check"),
                        isFirst = false,
                        isLast = true
                    )
                }
            }
        }
    }
}

@Composable
private fun LibreFmLabsBottomSheet(
    hasActiveSession: Boolean,
    onConnect: (String, String) -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    var userInput by remember { mutableStateOf("") }
    var passInput by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { sheetState.expand() }

    RhythmAdaptiveModalSheet(
        adaptiveType = SheetAdaptiveType.COMPACT_DIALOG,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.primary) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
    ) {
        StandardBottomSheetHeader(
            title = stringResource(R.string.exp_librefm),
            subtitle = if (hasActiveSession) stringResource(R.string.exp_account_connected) else stringResource(R.string.exp_sign_in_scrobble),
            visible = true
        )
        val scrollState = rememberScrollState()
        AdaptiveSheetScrollContainer(scrollState = scrollState, modifier = Modifier.fillMaxWidth()) { endPadding ->
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(scrollState).padding(start = 24.dp, end = 24.dp + endPadding, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LabsStatusBannerCard(
                    connected = hasActiveSession,
                    connectedText = stringResource(R.string.exp_banner_connected_scrobbling),
                    disconnectedText = stringResource(R.string.exp_librefm_banner_disconnected)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LabsSheetInputCard(
                        value = userInput,
                        onValueChange = { userInput = it },
                        label = stringResource(R.string.exp_username),
                        placeholder = stringResource(R.string.exp_librefm_username_hint),
                        icon = MaterialSymbolIcon("person"),
                        index = 0,
                        totalCount = 2,
                        imeAction = ImeAction.Next
                    )
                    LabsSheetInputCard(
                        value = passInput,
                        onValueChange = { passInput = it },
                        label = stringResource(R.string.exp_password),
                        placeholder = stringResource(R.string.exp_password_hint),
                        icon = MaterialSymbolIcon("lock"),
                        index = 1,
                        totalCount = 2,
                        isSecret = true,
                        keyboardType = KeyboardType.Password
                    )
                }
                RhythmGroupedButton(modifier = Modifier.fillMaxWidth(), size = RhythmButtonSize.Large) {
                    if (hasActiveSession) {
                        RhythmButtonWeighted(
                            onClick = {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                onDisconnect()
                            },
                            type = RhythmButtonType.Tonal,
                            size = RhythmButtonSize.Large,
                            text = stringResource(R.string.exp_disconnect),
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            isFirst = true,
                            isLast = false
                        )
                    } else {
                        RhythmButtonWeighted(
                            onClick = {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                onDismiss()
                            },
                            type = RhythmButtonType.Tonal,
                            size = RhythmButtonSize.Large,
                            text = stringResource(R.string.ui_cancel),
                            isFirst = true,
                            isLast = false
                        )
                    }
                    RhythmButtonWeighted(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                            onConnect(userInput.trim(), passInput)
                        },
                        type = RhythmButtonType.Filled,
                        size = RhythmButtonSize.Large,
                        text = stringResource(R.string.exp_connect),
                        icon = MaterialSymbolIcon("login"),
                        enabled = userInput.isNotBlank() && passInput.isNotBlank(),
                        isFirst = false,
                        isLast = true
                    )
                }
            }
        }
    }
}

@Composable
private fun MalojaLabsBottomSheet(
    currentUrl: String?,
    currentToken: String?,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    var urlInput by remember(currentUrl) { mutableStateOf(currentUrl.orEmpty()) }
    var keyInput by remember(currentToken) { mutableStateOf(currentToken.orEmpty()) }
    LaunchedEffect(Unit) { sheetState.expand() }

    RhythmAdaptiveModalSheet(
        adaptiveType = SheetAdaptiveType.COMPACT_DIALOG,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.primary) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
    ) {
        StandardBottomSheetHeader(title = stringResource(R.string.exp_maloja), subtitle = stringResource(R.string.exp_maloja_sheet_subtitle), visible = true)
        val scrollState = rememberScrollState()
        AdaptiveSheetScrollContainer(scrollState = scrollState, modifier = Modifier.fillMaxWidth()) { endPadding ->
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(scrollState).padding(start = 24.dp, end = 24.dp + endPadding, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val isConnected = !currentUrl.isNullOrBlank() && !currentToken.isNullOrBlank()
                LabsStatusBannerCard(
                    connected = isConnected,
                    connectedText = stringResource(R.string.exp_connected_to, currentUrl.orEmpty()),
                    disconnectedText = stringResource(R.string.exp_maloja_banner_disconnected)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LabsSheetInputCard(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = stringResource(R.string.exp_server_url),
                        placeholder = "https://maloja.local",
                        icon = MaterialSymbolIcon("dns"),
                        index = 0,
                        totalCount = 2,
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next
                    )
                    LabsSheetInputCard(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = stringResource(R.string.exp_api_key),
                        placeholder = stringResource(R.string.exp_maloja_token_hint),
                        icon = MaterialSymbolIcon("key"),
                        index = 1,
                        totalCount = 2,
                        isSecret = true
                    )
                }
                RhythmGroupedButton(modifier = Modifier.fillMaxWidth(), size = RhythmButtonSize.Large) {
                    RhythmButtonWeighted(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            onDismiss()
                        },
                        type = RhythmButtonType.Tonal,
                        size = RhythmButtonSize.Large,
                        text = stringResource(R.string.ui_cancel),
                        isFirst = true,
                        isLast = false
                    )
                    RhythmButtonWeighted(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                            onSave(urlInput.trim(), keyInput.trim())
                        },
                        type = RhythmButtonType.Filled,
                        size = RhythmButtonSize.Large,
                        text = if (urlInput.isBlank() && keyInput.isBlank() && isConnected) "Clear" else stringResource(R.string.ui_save),
                        icon = MaterialSymbolIcon("check"),
                        isFirst = false,
                        isLast = true
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscordRpcLabsBottomSheet(
    enabled: Boolean,
    currentAppId: String,
    onSave: (Boolean, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    var appIdInput by remember(currentAppId) { mutableStateOf(currentAppId) }
    var localEnabled by remember(enabled) { mutableStateOf(enabled) }
    LaunchedEffect(Unit) { sheetState.expand() }

    RhythmAdaptiveModalSheet(
        adaptiveType = SheetAdaptiveType.COMPACT_DIALOG,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.primary) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
    ) {
        StandardBottomSheetHeader(title = stringResource(R.string.exp_discord_presence), subtitle = stringResource(R.string.exp_discord_sheet_subtitle), visible = true)
        val scrollState = rememberScrollState()
        AdaptiveSheetScrollContainer(scrollState = scrollState, modifier = Modifier.fillMaxWidth()) { endPadding ->
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(scrollState).padding(start = 24.dp, end = 24.dp + endPadding, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LabsStatusBannerCard(
                    connected = enabled && currentAppId.isNotBlank(),
                    connectedText = stringResource(R.string.exp_discord_banner_connected, currentAppId),
                    disconnectedText = stringResource(R.string.exp_discord_banner_disconnected)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Card(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            localEnabled = !localEnabled
                        },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        shape = groupedBottomSheetItemShape(0, 2),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = MaterialSymbolIcon("sensors", filled = localEnabled),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.exp_discord_show_status), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(stringResource(R.string.exp_discord_show_status_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TunerAnimatedSwitch(checked = localEnabled, onCheckedChange = { localEnabled = it })
                        }
                    }
                    LabsSheetInputCard(
                        value = appIdInput,
                        onValueChange = { appIdInput = it },
                        label = stringResource(R.string.exp_discord_app_id),
                        placeholder = stringResource(R.string.exp_discord_app_id_hint),
                        icon = MaterialSymbolIcon("pin"),
                        index = 1,
                        totalCount = 2,
                        digitsOnly = true,
                        keyboardType = KeyboardType.Number
                    )
                }
                RhythmGroupedButton(modifier = Modifier.fillMaxWidth(), size = RhythmButtonSize.Large) {
                    RhythmButtonWeighted(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            onDismiss()
                        },
                        type = RhythmButtonType.Tonal,
                        size = RhythmButtonSize.Large,
                        text = stringResource(R.string.ui_cancel),
                        isFirst = true,
                        isLast = false
                    )
                    RhythmButtonWeighted(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                            onSave(localEnabled, appIdInput)
                        },
                        type = RhythmButtonType.Filled,
                        size = RhythmButtonSize.Large,
                        text = stringResource(R.string.ui_save),
                        icon = MaterialSymbolIcon("check"),
                        isFirst = false,
                        isLast = true
                    )
                }
            }
        }
    }
}



fun getUpdateSourceLabel(context: Context, source: String): String {
    return when (source.lowercase()) {
        "github" -> context.getString(R.string.updates_source_github_label)
        "fdroid" -> context.getString(R.string.updates_source_fdroid_label)
        else -> context.getString(R.string.updates_source_installed_label)
    }
}



/**
 * Toggle card for individual decoration elements
 */
@Composable
fun DecorationToggleCard(
    title: String,
    description: String,
    icon: MaterialSymbolIcon,
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isEnabled)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            else
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Icon with background
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isEnabled)
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                else
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isEnabled)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Text content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (isEnabled)
                        MaterialTheme.colorScheme.onSurface
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            // Toggle switch
            TunerAnimatedSwitch(
                checked = isEnabled,
                onCheckedChange = {
                    onToggle(it)
                }
            )
        }
    }
}



fun getFestivalDisplayName(festivalType: String): String {
    return when (festivalType) {
        "CHRISTMAS" -> "Christmas"
        "NEW_YEAR" -> "New Year"
        "NONE" -> "None"
        "CUSTOM" -> "Custom"
        else -> "Not selected"
    }
}