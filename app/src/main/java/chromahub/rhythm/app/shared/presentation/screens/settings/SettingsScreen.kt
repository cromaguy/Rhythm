/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.settings

import chromahub.rhythm.app.shared.presentation.components.bottomsheets.AdaptiveSheetScrollContainer
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.RhythmAdaptiveModalSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SheetAdaptiveType
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.StandardBottomSheetHeader
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.groupedBottomSheetItemShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeEffectTrigger
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeGlitchAction

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import chromahub.rhythm.app.shared.presentation.motion.LocalRhythmAnimatedVisibilityScope
import chromahub.rhythm.app.shared.presentation.motion.LocalRhythmMorphRadiiStore
import chromahub.rhythm.app.shared.presentation.motion.LocalRhythmMorphStarter
import chromahub.rhythm.app.shared.presentation.motion.LocalRhythmRecede
import chromahub.rhythm.app.shared.presentation.motion.LocalRhythmSharedTransitionScope
import chromahub.rhythm.app.shared.presentation.motion.RhythmMorphOverlayClip
import chromahub.rhythm.app.shared.presentation.motion.RhythmMorphRadiiStore
import chromahub.rhythm.app.shared.presentation.motion.RhythmMotion
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import chromahub.rhythm.app.shared.presentation.motion.rememberRhythmMorphAllowed
import chromahub.rhythm.app.shared.presentation.motion.rhythmMorphKey
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.absoluteValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import chromahub.rhythm.app.shared.data.repository.PlaybackStatsRepository
import chromahub.rhythm.app.shared.presentation.navigation.RhythmGuardRiskLevel
import chromahub.rhythm.app.shared.presentation.navigation.rhythmGuardResolveRiskLevel
import androidx.compose.ui.draw.clip
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.runtime.mutableIntStateOf
import chromahub.rhythm.app.R
import chromahub.rhythm.app.BuildConfig
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.shared.presentation.components.common.LocalSuppressHeaderEntrance
import chromahub.rhythm.app.ui.utils.LazyListStateSaver
import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.features.local.presentation.components.settings.LanguageSwitcherBottomSheet
import chromahub.rhythm.app.shared.presentation.components.dialogs.FdroidUpdateWarningDialog
import android.content.Context
import androidx.compose.animation.animateColorAsState
import android.view.WindowManager
import androidx.compose.ui.platform.LocalContext
import chromahub.rhythm.app.util.findActivity
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalConfiguration
import chromahub.rhythm.app.ui.theme.RhythmTheme
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.HapticType
import androidx.lifecycle.viewmodel.compose.viewModel
import chromahub.rhythm.app.shared.presentation.components.player.SleepTimerBottomSheetNew
import chromahub.rhythm.app.features.local.presentation.navigation.Screen
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsGroup
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsItem
import androidx.compose.ui.res.stringResource
import chromahub.rhythm.app.util.windowScreenWidthDp
import chromahub.rhythm.app.util.windowScreenHeightDp

import chromahub.rhythm.app.shared.presentation.components.SettingsBadgePalette
import chromahub.rhythm.app.shared.presentation.components.SettingsPalettes

// Define routes for navigation
object SettingsRoutes {
    const val NOTIFICATIONS = "notifications_settings"
    const val LABS = "labs_settings"
    const val EXPERIMENTAL_FEATURES = LABS
    const val ABOUT = "about_screen"
    const val UPDATES = "updates_screen"
    const val MEDIA_SCAN = "media_scan_settings"
    const val ARTIST_SEPARATORS = "artist_separators_settings"
    const val PLAYLISTS = "playlist_settings"
    const val DEFAULT_PLAYLISTS = "default_playlists_settings"
    const val API_MANAGEMENT = "api_management_settings"
    const val CACHE_MANAGEMENT = "cache_management_settings"
    const val BACKUP_RESTORE = "backup_restore_settings"
    const val THEME_CUSTOMIZATION = "theme_customization_settings"
    const val PLAYER_CUSTOMIZATION = "player_customization_settings"
    const val MINIPLAYER_CUSTOMIZATION = "miniplayer_customization_settings"
    const val EXTERNAL_PLAYER_CUSTOMIZATION = "tuner_external_player_customization_settings"
    const val EQUALIZER = "equalizer_settings"
    const val VIPER = "viper_settings"
    const val SLEEP_TIMER = "sleep_timer_settings"
    const val CRASH_LOG_HISTORY = "crash_log_history_settings"
    const val QUEUE = "queue_settings"
    const val PLAYBACK = "playback_settings"
    const val LYRICS = "lyrics_settings"
    const val WIDGET = "widget_settings"
    const val HOME_SCREEN = "home_screen_settings"
    const val GESTURES = "gestures_settings"
    const val RHYTHM_STATS = "rhythm_stats"
    const val EXPRESSIVE_SHAPES = "expressive_shapes_settings"
    const val LIBRARY_SETTINGS = "library_settings"
    const val RHYTHM_GUARD = "rhythm_guard_settings"
    @Deprecated("Use RHYTHM_GUARD")
    const val RHYTHM_AURA = RHYTHM_GUARD
    const val GO_SETTINGS = "go_settings"
    const val BATTERY_SAVER = "battery_saver_settings"
    const val REPLAY_GAIN = "replay_gain_settings"
    const val CROSSFADE = "crossfade_settings"
    const val RHYTHM_HAPTICS = "rhythm_haptics_settings"
    const val RHYTHM_THEMES = "rhythm_themes_settings"
    const val NATIVE_CAPABILITIES = "tuner_native_capabilities_settings"
    const val EXTERNAL_CAPABILITIES = "tuner_external_capabilities_settings"
    const val DECODER_EXTENSIONS = "tuner_decoder_extensions_settings"
    const val DEVICE_CAPABILITIES = NATIVE_CAPABILITIES
    const val AUDIO_CAPABILITIES = EXTERNAL_CAPABILITIES
    const val AUDIO_ENGINE = EXTERNAL_CAPABILITIES
    const val FALLBACK_ENGINES = DECODER_EXTENSIONS
}

data class SettingItem(
    val icon: MaterialSymbolIcon? = null,
    val title: String,
    val description: String? = null,
    val onClick: (() -> Unit)? = null,
    val toggleState: Boolean? = null,
    val onToggleChange: ((Boolean) -> Unit)? = null,
    val data: Any? = null,
    val enabled: Boolean = true,
    val palette: SettingsBadgePalette? = null,
    val settingKey: String? = null,
    val morphKey: String? = null
)

data class SettingGroup(
    val title: String,
    val items: List<SettingItem>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onNavigateTo: (String) -> Unit, // Add navigation callback
    scrollState: LazyListState? = null, // Optional scroll state parameter
    isTablet: Boolean = false, // Whether this is displayed on a tablet
    initialSearchQuery: String? = null,
    onSearchQueryChange: ((String) -> Unit)? = null,
    showSearchUi: Boolean = true
) {
    val hapticFeedback = LocalHapticFeedback.current
    val context = LocalContext.current
    val appSettings = AppSettings.getInstance(context)
    
    // Collect states for toggles
    val updatesEnabled by appSettings.updatesEnabled.collectAsState()
    val hapticFeedbackEnabled by appSettings.hapticFeedbackEnabled.collectAsState()
    val defaultScreen by appSettings.defaultScreen.collectAsState()
    val showAlphabetBar by appSettings.showAlphabetBar.collectAsState()
    val showScrollToTop by appSettings.showScrollToTop.collectAsState()
    val appMode by appSettings.appMode.collectAsState()
    val rhythmGuardMode by appSettings.rhythmGuardMode.collectAsState()
    val showSettingsSuggestions by appSettings.showSettingsSuggestions.collectAsState()
    val showKeyboardOnSearchOpen by appSettings.showKeyboardOnSearchOpen.collectAsState()

    var showDefaultScreenDialog by remember { mutableStateOf(false) }
    var showLanguageSwitcher by remember { mutableStateOf(false) }
    var showFdroidWarningDialog by remember { mutableStateOf(false) }
    
    var localSearchQuery by rememberSaveable { mutableStateOf("") }
    val searchQuery = initialSearchQuery ?: localSearchQuery
    val updateSearchQuery: (String) -> Unit = { updated ->
        if (onSearchQueryChange != null) {
            onSearchQueryChange(updated)
        } else {
            localSearchQuery = updated
        }
    }
    val restoredScrolled = remember {
        scrollState?.let { it.firstVisibleItemIndex > 0 || it.firstVisibleItemScrollOffset > 0 } ?: false
    }
    val searchIndex = remember(context) { buildSettingsSearchIndex(context) }
    val searchResults = remember(searchQuery, searchIndex) { 
        searchSettings(searchQuery, searchIndex) 
    }
    val isSearchActive = searchQuery.isNotEmpty()

    CollapsibleHeaderScreen(
        title = context.getString(R.string.settings_title),
        showBackButton = !isTablet,
        alwaysCollapsed = restoredScrolled,
        onBackClick = {
            if (isSearchActive) {
                updateSearchQuery("")
            } else {
                HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.HEAVY)
                onBackClick()
            }
        }
    ) { modifier ->
        val settingGroups = listOf(
            // 1. Look & Feel
            SettingGroup(
                title = context.getString(R.string.settings_section_appearance),
                items = buildList {
                    add(SettingItem(RhythmIcons.Palette, context.getString(R.string.settings_theme_customization), context.getString(R.string.settings_theme_customization_desc), palette = SettingsPalettes.Purple, onClick = { onNavigateTo(SettingsRoutes.THEME_CUSTOMIZATION) }))
                    add(SettingItem(MaterialSymbolIcon("interests"), context.getString(R.string.settings_shapes), context.getString(R.string.settings_shapes_desc), palette = SettingsPalettes.Purple, onClick = { onNavigateTo(SettingsRoutes.EXPRESSIVE_SHAPES) }))
                    add(SettingItem(RhythmIcons.MusicNote, context.getString(R.string.settings_player_customization), context.getString(R.string.settings_player_customization_desc), palette = SettingsPalettes.SkyBlue, onClick = { onNavigateTo(SettingsRoutes.PLAYER_CUSTOMIZATION) }))
                    add(SettingItem(MaterialSymbolIcon("dock_to_bottom"), context.getString(R.string.settings_miniplayer_customization), context.getString(R.string.settings_miniplayer_customization_desc), palette = SettingsPalettes.Rose, onClick = { onNavigateTo(SettingsRoutes.MINIPLAYER_CUSTOMIZATION) }))
                    add(SettingItem(MaterialSymbolIcon("open_in_new"), context.getString(R.string.settings_external_player_customization), context.getString(R.string.settings_external_player_customization_desc), palette = SettingsPalettes.Amber, onClick = { onNavigateTo(SettingsRoutes.EXTERNAL_PLAYER_CUSTOMIZATION) }))
                }
            ),
            // 2. Home & Widgets - only show in LOCAL mode
            if (appMode == "LOCAL") SettingGroup(
                title = context.getString(R.string.settings_section_home_widgets),
                items = listOf(
                    SettingItem(RhythmIcons.Home, context.getString(R.string.settings_home_customization), context.getString(R.string.settings_home_customization_desc), palette = SettingsPalettes.Orange, onClick = { onNavigateTo(SettingsRoutes.HOME_SCREEN) }),
                    SettingItem(MaterialSymbolIcon("widgets"), context.getString(R.string.settings_widget), context.getString(R.string.settings_widget_desc), palette = SettingsPalettes.Cyan, onClick = { onNavigateTo(SettingsRoutes.WIDGET) })
                )
            ) else null,
            // 3. Navigation & Controls
            SettingGroup(
                title = context.getString(R.string.settings_section_user_interface),
                items = buildList {
                    // Default screen only applies to local navigation (streaming has its own start screen)
                    if (appMode == "LOCAL") {
                        add(SettingItem(
                            RhythmIcons.Home,
                            context.getString(R.string.settings_default_screen),
                            if (defaultScreen == "library") context.getString(R.string.library) else context.getString(R.string.home),
                            palette = SettingsPalettes.Amber,
                            onClick = { showDefaultScreenDialog = true }
                        ))
                    }
                    add(SettingItem(
                        RhythmIcons.Public,
                        context.getString(R.string.settings_language),
                        context.getString(R.string.settings_language_desc),
                        palette = SettingsPalettes.SkyBlue,
                        onClick = { showLanguageSwitcher = true }
                    ))
                    add(SettingItem(
                        MaterialSymbolIcon("touch_app"), 
                        context.getString(R.string.settings_haptic_feedback), 
                        context.getString(R.string.settings_haptic_feedback_desc), 
                        palette = SettingsPalettes.SkyBlue,
                        toggleState = hapticFeedbackEnabled,
                        onToggleChange = { appSettings.setHapticFeedbackEnabled(it) }
                    ))
                    add(SettingItem(
                        MaterialSymbolIcon("gesture"),
                        context.getString(R.string.settings_gestures),
                        context.getString(R.string.settings_gestures_desc),
                        palette = SettingsPalettes.Purple,
                        onClick = { onNavigateTo(SettingsRoutes.GESTURES) }
                    ))
                    add(SettingItem(
                        RhythmIcons.Search,
                        context.getString(R.string.settings_show_keyboard_on_search_open),
                        context.getString(R.string.settings_show_keyboard_on_search_open_desc),
                        palette = SettingsPalettes.SkyBlue,
                        toggleState = showKeyboardOnSearchOpen,
                        onToggleChange = { appSettings.setShowKeyboardOnSearchOpen(it) }
                    ))
                    add(SettingItem(
                        MaterialSymbolIcon("lightbulb"),
                        context.getString(R.string.settings_suggestions),
                        context.getString(R.string.settings_suggestions_desc),
                        palette = SettingsPalettes.Amber,
                        toggleState = showSettingsSuggestions,
                        onToggleChange = { appSettings.setShowSettingsSuggestions(it) }
                    ))
                }
            ),
            // 4. Queue & Playback
            SettingGroup(
                title = context.getString(R.string.settings_section_queue_playback),
                items = buildList {
                    add(SettingItem(RhythmIcons.Queue, context.getString(R.string.settings_queue), context.getString(R.string.settings_queue_desc), palette = SettingsPalettes.SkyBlue, onClick = { onNavigateTo(SettingsRoutes.QUEUE) }))
                    add(SettingItem(RhythmIcons.Play, context.getString(R.string.settings_playback), context.getString(R.string.settings_playback_desc), palette = SettingsPalettes.Emerald, onClick = { onNavigateTo(SettingsRoutes.PLAYBACK) }))
                    // Sleep Timer is available in both LOCAL and STREAMING modes
                    add(SettingItem(RhythmIcons.AccessTime, context.getString(R.string.sleep_timer), context.getString(R.string.sleep_timer_set_control), palette = SettingsPalettes.Orange, onClick = { onNavigateTo(SettingsRoutes.SLEEP_TIMER) }))
                }
            ),
            // 5. Audio & Lyrics
            SettingGroup(
                title = context.getString(R.string.settings_section_audio_lyrics),
                items = buildList {
                    // Equalizer is available in both LOCAL and STREAMING modes
                    add(SettingItem(RhythmIcons.Equalizer, context.getString(R.string.settings_equalizer_title), context.getString(R.string.settings_equalizer_desc), palette = SettingsPalettes.Coral, onClick = { onNavigateTo(SettingsRoutes.EQUALIZER) }))
                    add(SettingItem(
                        icon = MaterialSymbolIcon("lyrics"),
                        title = context.getString(R.string.settings_lyrics_source),
                        description = context.getString(R.string.playback_lyrics_priority_desc),
                        palette = SettingsPalettes.Cyan,
                        onClick = { onNavigateTo(SettingsRoutes.LYRICS) }
                    ))
                    add(SettingItem(
                        icon = MaterialSymbolIcon("speed"),
                        title = stringResource(R.string.performancesettingsscreen_performance),
                        description = context.getString(R.string.settings_performance_desc_optimized),
                        palette = SettingsPalettes.Lime,
                        onClick = { onNavigateTo(SettingsRoutes.BATTERY_SAVER) }
                    ))
                }
            ),
            // 6. Library & Media - only show in LOCAL mode
            if (appMode == "LOCAL") SettingGroup(
                title = context.getString(R.string.settings_section_library_content),
                items = listOf(
                    SettingItem(RhythmIcons.Folder, context.getString(R.string.settings_media_scan_title), context.getString(R.string.settings_media_scan_desc), palette = SettingsPalettes.Amber, onClick = { onNavigateTo(SettingsRoutes.MEDIA_SCAN) }),
                    SettingItem(RhythmIcons.Artist, context.getString(R.string.settings_artist_parsing), context.getString(R.string.settings_artist_parsing_desc), palette = SettingsPalettes.Rose, onClick = { onNavigateTo(SettingsRoutes.ARTIST_SEPARATORS) }),
                    SettingItem(MaterialSymbolIcon("playlist_add_check_circle"), context.getString(R.string.settings_playlists_title), context.getString(R.string.settings_playlists_desc), palette = SettingsPalettes.Coral, onClick = { onNavigateTo(SettingsRoutes.PLAYLISTS) }),
                    SettingItem(RhythmIcons.Library, context.getString(R.string.settings_library_settings), context.getString(R.string.settings_library_settings_desc), palette = SettingsPalettes.Teal, onClick = { onNavigateTo(SettingsRoutes.LIBRARY_SETTINGS) })
                )
            ) else null,
            // 6. Notifications & Services
            SettingGroup(
                title = context.getString(R.string.settings_section_notifications_services),
                items = buildList {
                    add(SettingItem(RhythmIcons.Notifications, context.getString(R.string.settings_notifications), context.getString(R.string.settings_notifications_desc), palette = SettingsPalettes.Coral, onClick = { onNavigateTo(SettingsRoutes.NOTIFICATIONS) }))
                    // API Management/Integrations is available in both LOCAL and STREAMING modes
                    add(SettingItem(MaterialSymbolIcon("hub"), context.getString(R.string.settings_api_management), context.getString(R.string.settings_api_management_desc), palette = SettingsPalettes.Slate, onClick = { onNavigateTo(SettingsRoutes.API_MANAGEMENT) }))
                }
            ),
            // 7. Data & Storage - split into shared and local-only items
            SettingGroup(
                title = context.getString(R.string.settings_section_storage_data),
                items = buildList {
                    // Listening Stats and Rhythm Guard are shared across LOCAL and STREAMING modes
                    add(SettingItem(MaterialSymbolIcon("auto_graph"), context.getString(R.string.settings_rhythm_stats), context.getString(R.string.settings_rhythm_stats_desc), palette = SettingsPalettes.Purple, onClick = { onNavigateTo(SettingsRoutes.RHYTHM_STATS) }))
                    add(SettingItem(RhythmIcons.Security, context.getString(R.string.settings_rhythm_guard), context.getString(R.string.settings_rhythm_guard_list_desc), palette = SettingsPalettes.Emerald, onClick = { onNavigateTo(SettingsRoutes.RHYTHM_GUARD) }))
                    // Cache and Backup are LOCAL-only
                    if (appMode == "LOCAL") {
                        add(SettingItem(RhythmIcons.Storage, context.getString(R.string.settings_cache_management_title), context.getString(R.string.settings_cache_management_desc), palette = SettingsPalettes.Yellow, onClick = { onNavigateTo(SettingsRoutes.CACHE_MANAGEMENT) }))
                        add(SettingItem(MaterialSymbolIcon("backup"), context.getString(R.string.settings_backup_restore_title), context.getString(R.string.settings_backup_restore_desc), palette = SettingsPalettes.Emerald, onClick = { onNavigateTo(SettingsRoutes.BACKUP_RESTORE) }))
                    }
                }
            ),
            // 8. Updates & Info
            SettingGroup(
                title = context.getString(R.string.settings_section_updates_info),
                items = listOf(
                    SettingItem(
                        RhythmIcons.Update,
                        context.getString(R.string.settings_updates_title),
                        context.getString(R.string.settings_updates_desc),
                        palette = SettingsPalettes.SkyBlue,
                        toggleState = updatesEnabled,
                        onToggleChange = { enabled ->
                            if (enabled) {
                                if (BuildConfig.FLAVOR == "fdroid") {
                                    showFdroidWarningDialog = true
                                } else {
                                    appSettings.setUpdatesEnabled(true)
                                }
                            } else {
                                appSettings.setUpdatesEnabled(false)
                            }
                        },
                        onClick = { onNavigateTo(SettingsRoutes.UPDATES) }
                    ),
                    SettingItem(RhythmIcons.Info, context.getString(R.string.settings_about_title), context.getString(R.string.settings_about_desc), palette = SettingsPalettes.Slate, onClick = { onNavigateTo(SettingsRoutes.ABOUT) })
                )
            ),
            // 9. Advanced
            SettingGroup(
                title = context.getString(R.string.settings_section_advanced),
                items = listOf(
                    SettingItem(RhythmIcons.BugReport, context.getString(R.string.settings_crash_log_history), context.getString(R.string.settings_crash_log_history_desc), palette = SettingsPalettes.Coral, onClick = { onNavigateTo(SettingsRoutes.CRASH_LOG_HISTORY) }),
                    SettingItem(MaterialSymbolIcon("science"), context.getString(R.string.settings_labs), context.getString(R.string.settings_labs_desc), palette = SettingsPalettes.Purple, onClick = { onNavigateTo(SettingsRoutes.LABS) })
                )
            )
        ).filterNotNull() // Filter out null groups (for streaming mode)

        val lazyListState = scrollState ?: rememberSaveable(
            saver = LazyListStateSaver
        ) {
            LazyListState()
        }

        HighlightedSettingScrollEffect(
            listState = lazyListState,
            groups = settingGroups,
            extraLeadingItems = if (showSettingsSuggestions) 1 else 0
        )

        Box(modifier = modifier.fillMaxSize()) {
            // Main settings list
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = lazyListState,
                    contentPadding = PaddingValues(top = chromahub.rhythm.app.shared.presentation.components.common.LocalCollapsibleHeaderContentPadding.current, bottom = 24.dp + LocalMiniPlayerPadding.current.calculateBottomPadding() + if (showSearchUi) 88.dp else LocalSettingsSearchBarBottomPadding.current),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (isTablet) 32.dp else 20.dp)
                ) {
                    if (showSettingsSuggestions) {
                        item(key = "settings_suggestions") {
                            SettingsTipsRow(
                                onNavigateTo = onNavigateTo,
                                rhythmGuardMode = rhythmGuardMode,
                                appMode = appMode,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp, bottom = 2.dp)
                            )
                        }
                    }

                    itemsIndexed(settingGroups, key = { _, group -> "setting_${group.title}" }) { index, group ->
                        Spacer(
                            modifier = Modifier.height(
                                if (index == 0 && showSettingsSuggestions) 10.dp else 28.dp
                            )
                        )

                        val materialItems = group.items.map { item ->
                            Material3SettingsItem(
                                icon = item.icon,
                                palette = item.palette,
                                settingKey = item.settingKey,
                                settingTitle = item.title,
                                morphKey = if (item.onClick != null) "${group.title}|${item.title}" else null,
                                title = { Text(item.title) },
                                description = item.description?.let { descriptionText ->
                                    { Text(descriptionText) }
                                },
                                trailingContent = when {
                                    item.toggleState != null && item.onClick != null -> {
                                        {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = MaterialSymbolIcon("arrow_forward_ios", filled = true),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .width(1.dp)
                                                        .height(20.dp)
                                                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                AnimatedSwitch(
                                                    checked = item.toggleState,
                                                    onCheckedChange = {
                                                        HapticUtils.performHapticFeedback(
                                                            context,
                                                            hapticFeedback,
                                                            HapticType.LIGHT
                                                        )
                                                        item.onToggleChange?.invoke(it)
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    item.toggleState != null -> {
                                        {
                                            AnimatedSwitch(
                                                checked = item.toggleState,
                                                onCheckedChange = {
                                                    HapticUtils.performHapticFeedback(
                                                        context,
                                                        hapticFeedback,
                                                        HapticType.LIGHT
                                                    )
                                                    item.onToggleChange?.invoke(it)
                                                }
                                            )
                                        }
                                    }

                                    item.onClick != null -> {
                                        {
                                            Icon(
                                                imageVector = MaterialSymbolIcon("arrow_forward_ios", filled = true),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            )
                                        }
                                    }

                                    else -> null
                                },
                                isHighlighted = false,
                                enabled = item.enabled,
                                onClick = when {
                                    item.onClick != null -> {
                                        {
                                            HapticUtils.performHapticFeedback(
                                                context,
                                                hapticFeedback,
                                                HapticType.HEAVY
                                            )
                                            item.onClick.invoke()
                                        }
                                    }

                                    item.toggleState != null && item.onToggleChange != null -> {
                                        {
                                            HapticUtils.performHapticFeedback(
                                                context,
                                                hapticFeedback,
                                                HapticType.LIGHT
                                            )
                                            item.onToggleChange.invoke(!item.toggleState)
                                        }
                                    }

                                    else -> null
                                }
                            )
                        }

                        Material3SettingsGroup(
                            title = group.title,
                            items = materialItems,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    }
                }
            }
            SettingsSearchResultsOverlay(
                visible = showSearchUi && isSearchActive,
                results = searchResults,
                query = searchQuery,
                onResultClick = { result ->
                    SettingHighlightController.requestHighlight(
                        settingKey = result.settingKey,
                        title = result.title
                    )
                    if (result.route != null) {
                        onNavigateTo(result.route)
                    } else {
                        updateSearchQuery("")
                    }
                },
                onDismiss = { updateSearchQuery("") },
                horizontalPadding = if (isTablet) 40.dp else 20.dp
            )
            if (showSearchUi) {
                SettingsFloatingSearchBar(
                    query = searchQuery,
                    onQueryChange = updateSearchQuery,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    horizontalPadding = if (isTablet) 40.dp else 28.dp
                )
            }
        } // End of Column
        
        // Default screen selection bottom sheet
        if (showDefaultScreenDialog) {
            DefaultScreenDialog(
                onDismiss = { showDefaultScreenDialog = false },
                appSettings = appSettings,
                haptic = hapticFeedback
            )
        }

        if (showLanguageSwitcher) {
            LanguageSwitcherBottomSheet(
                onDismiss = { showLanguageSwitcher = false }
            )
        }
        
        if (showFdroidWarningDialog) {
            FdroidUpdateWarningDialog(
                onDismiss = { showFdroidWarningDialog = false },
                onConfirm = {
                    appSettings.setUpdatesEnabled(true)
                }
            )
        }
        
        // App Mode selection dialog
    }
}

@Composable
fun SettingRow(item: SettingItem) {
    val hapticFeedback = LocalHapticFeedback.current
    val context = LocalContext.current
    val appSettings = AppSettings.getInstance(context)
    val hapticFeedbackEnabled by appSettings.hapticFeedbackEnabled.collectAsState()
    
    // Animation states
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "setting_scale"
    )
    
    val iconBackgroundColor by animateColorAsState(
        targetValue = when {
            item.toggleState == true -> MaterialTheme.colorScheme.primaryContainer
            isPressed -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "icon_bg_color"
    )
    
    val iconTintColor by animateColorAsState(
        targetValue = when {
            item.toggleState == true -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "icon_tint_color"
    )
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icon container with expressive design
        item.icon?.let { icon ->
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(24.dp),
                color = iconBackgroundColor,
                tonalElevation = if (item.toggleState == true) 2.dp else 0.dp
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = item.title,
                        modifier = Modifier.size(24.dp),
                        tint = iconTintColor
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
        }
        
        Column(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (item.onClick != null && item.toggleState == null) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                isPressed = true
                                HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.HEAVY)
                                item.onClick()
                            }
                        )
                    } else if (item.onClick != null && item.toggleState != null) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                isPressed = true
                                HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.HEAVY)
                                item.onClick()
                            }
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            item.description?.let {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
                )
            }
        }

        if (item.toggleState != null && item.onClick != null) {
            Icon(
                imageVector = MaterialSymbolIcon("arrow_forward_ios", filled = true),
                contentDescription = stringResource(R.string.cd_navigate),
                modifier = Modifier
                    .size(18.dp)
                    .padding(end = 8.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            AnimatedSwitch(
                checked = item.toggleState,
                onCheckedChange = {
                    HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                    item.onToggleChange?.invoke(it)
                }
            )
        } else if (item.toggleState != null) {
            AnimatedSwitch(
                checked = item.toggleState,
                onCheckedChange = {
                    HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                    item.onToggleChange?.invoke(it)
                }
            )
        } else if (item.onClick != null) {
            Icon(
                imageVector = MaterialSymbolIcon("arrow_forward_ios", filled = true),
                contentDescription = stringResource(R.string.cd_navigate),
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    RhythmTheme {
        SettingsScreen(onBackClick = {}, onNavigateTo = {})
    }
}

// Wrapper function for navigation
@OptIn(ExperimentalAnimationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun SettingsScreenWrapper(
    onBack: () -> Unit,
    appSettings: chromahub.rhythm.app.shared.data.model.AppSettings,
    navController: androidx.navigation.NavController,
    musicViewModel: MusicViewModel
) {
    val isTablet = windowScreenWidthDp() >= 600
    val isLandscapeTablet = isTablet && windowScreenWidthDp() > windowScreenHeightDp()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val focusManager = LocalFocusManager.current

    // Keep the settings window fixed when the keyboard opens; only the
    // floating search bar moves with the IME insets.
    DisposableEffect(activity) {
        val window = activity?.window
        val previousAdjust = window?.attributes?.softInputMode
            ?.and(WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST)
        if (window != null) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        }
        onDispose {
            if (window != null && previousAdjust != null) {
                window.setSoftInputMode(previousAdjust)
            }
        }
    }

    var routeStack by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var showSleepTimerBottomSheet by rememberSaveable { mutableStateOf(false) }

    // Navigating to another settings screen should always dismiss search focus/keyboard.
    LaunchedEffect(routeStack.lastOrNull()) {
        focusManager.clearFocus()
    }
    val currentSong by musicViewModel.currentSong.collectAsState()
    val isPlaying by musicViewModel.isPlaying.collectAsState()
    val appMode by appSettings.appMode.collectAsState()

    val mainSettingsScrollState = rememberSaveable(
        saver = LazyListStateSaver
    ) {
        LazyListState()
    }
    var savedSettingsSearchQuery by remember { mutableStateOf("") }
    val settingsSearchIndex = remember(context) { buildSettingsSearchIndex(context) }
    val settingsSearchResults = remember(savedSettingsSearchQuery, settingsSearchIndex) {
        if (savedSettingsSearchQuery.isBlank()) emptyList()
        else searchSettings(savedSettingsSearchQuery, settingsSearchIndex)
    }
    var pendingMorphSourceKey by remember { mutableStateOf<String?>(null) }
    var routeMorphSources by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val morphRadiiStore = remember { RhythmMorphRadiiStore() }
    val morphAllowed = rememberRhythmMorphAllowed()

    // Handle back navigation
    val handleBack: () -> Unit = {
        if (savedSettingsSearchQuery.isNotEmpty()) {
            savedSettingsSearchQuery = ""
            focusManager.clearFocus()
        } else if (routeStack.isNotEmpty()) {
            focusManager.clearFocus()
            val newStack = routeStack.dropLast(1)
            routeStack = newStack
            pendingMorphSourceKey = null
        } else {
            onBack()
        }
    }

    // Consume any initial subroute requested by external callers (e.g., open settings -> specific pane)
    val pendingSettingsSubroute by appSettings.pendingSettingsSubroute.collectAsState()
    LaunchedEffect(pendingSettingsSubroute) {
        val pending = pendingSettingsSubroute ?: appSettings.consumeInitialSettingsSubroute()
        if (!pending.isNullOrBlank()) {
            routeMorphSources = emptyMap()
            routeStack = listOf(pending)
            appSettings.consumeInitialSettingsSubroute()
        }
    }

    // Handle system back gestures when in subsettings
    BackHandler(enabled = routeStack.isNotEmpty() || savedSettingsSearchQuery.isNotEmpty()) {
        handleBack()
    }

    val onNavigateToSubsetting: (String) -> Unit = { route: String ->
        savedSettingsSearchQuery = ""
        focusManager.clearFocus()
        if (route == SettingsRoutes.RHYTHM_STATS) {
            pendingMorphSourceKey = null
            val localStatsRoute = Screen.RhythmStats.route
            val streamingStatsRoute = "streaming_rhythm_stats"
            when {
                navController.graph.findNode(streamingStatsRoute) != null -> navController.navigate(streamingStatsRoute)
                navController.graph.findNode(localStatsRoute) != null -> navController.navigate(localStatsRoute)
                appMode == "STREAMING" -> {
                    appSettings.setInitialStreamingRoute(streamingStatsRoute)
                    if (!navController.popBackStack()) {
                        safeNavigateToMain(navController)
                    }
                }
                else -> {
                    appSettings.setInitialStreamingRoute(localStatsRoute)
                    if (!navController.popBackStack()) {
                        safeNavigateToMain(navController)
                    }
                }
            }
        } else if (route == SettingsRoutes.EQUALIZER) {
            pendingMorphSourceKey = null
            navController.navigate(Screen.Equalizer.route)
        } else if (route == SettingsRoutes.VIPER) {
            pendingMorphSourceKey = null
            navController.navigate(Screen.TunerViper.route)
        } else if (route == SettingsRoutes.SLEEP_TIMER) {
            pendingMorphSourceKey = null
            showSleepTimerBottomSheet = true
        } else {
            if (routeStack.lastOrNull() != route) {
                val sourceKey = pendingMorphSourceKey
                if (sourceKey != null) {
                    routeMorphSources = routeMorphSources + (route to sourceKey)
                } else {
                    routeMorphSources = routeMorphSources - route
                }
                pendingMorphSourceKey = null
                routeStack = routeStack + route
                RhythmThemeEffectTrigger.onPlaybackAction(RhythmThemeGlitchAction.UI_NAVIGATION)
            }
        }
    }

    if (isLandscapeTablet) {
        // Tablet layout: Master-detail with settings always visible on left
        Row(modifier = Modifier.fillMaxSize()) {
            // Master pane - always visible settings list
            Surface(
                modifier = Modifier
                    .weight(0.35f)
                    .fillMaxHeight(),
            ) {
                SettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = { route ->
                        savedSettingsSearchQuery = ""
                        focusManager.clearFocus()
                        if (route == SettingsRoutes.RHYTHM_STATS || route == SettingsRoutes.EQUALIZER || route == SettingsRoutes.VIPER || route == SettingsRoutes.SLEEP_TIMER) {
                            onNavigateToSubsetting(route)
                        } else {
                            routeMorphSources = emptyMap()
                            pendingMorphSourceKey = null
                            routeStack = listOf(route)
                        }
                    },
                    scrollState = mainSettingsScrollState,
                    isTablet = true,
                    initialSearchQuery = savedSettingsSearchQuery,
                    onSearchQueryChange = { savedSettingsSearchQuery = it }
                )
            }

            // Divider

            // Detail pane - subsettings or placeholder
            Surface(
                modifier = Modifier
                    .weight(0.65f)
                    .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                AnimatedContent(
                    targetState = routeStack,
                    transitionSpec = {
                        val isBacking = targetState.size < initialState.size
                        if (!isBacking && targetState.isNotEmpty()) {
                            slideInHorizontally(
                                initialOffsetX = { it },
                                animationSpec = tween(
                                    durationMillis = 400,
                                    easing = androidx.compose.animation.core.EaseOutCubic
                                )
                            ) + fadeIn(
                                animationSpec = tween(
                                    durationMillis = 350,
                                    delayMillis = 50
                                )
                            ) togetherWith
                            slideOutHorizontally(
                                targetOffsetX = { -it / 4 },
                                animationSpec = tween(
                                    durationMillis = 350,
                                    easing = androidx.compose.animation.core.EaseInCubic
                                )
                            ) + fadeOut(
                                animationSpec = tween(durationMillis = 250)
                            )
                        } else {
                            slideInHorizontally(
                                initialOffsetX = { -it / 4 },
                                animationSpec = tween(
                                    durationMillis = 400,
                                    easing = androidx.compose.animation.core.EaseOutCubic
                                )
                            ) + fadeIn(
                                animationSpec = tween(
                                    durationMillis = 350,
                                    delayMillis = 50
                                )
                            ) togetherWith
                            slideOutHorizontally(
                                targetOffsetX = { it },
                                animationSpec = tween(
                                    durationMillis = 350,
                                    easing = androidx.compose.animation.core.EaseInCubic
                                )
                            ) + fadeOut(
                                animationSpec = tween(durationMillis = 250)
                            )
                        }
                    },
                    label = "tablet_detail_navigation",
                    contentKey = { it.lastOrNull() ?: "placeholder" }
                ) { stack ->
                    val route = stack.lastOrNull()
                    CompositionLocalProvider(LocalSuppressHeaderEntrance provides true) {
                    when (route) {
                        SettingsRoutes.NOTIFICATIONS -> NotificationsSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.PLAYLISTS -> PlaylistsSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.DEFAULT_PLAYLISTS -> DefaultPlaylistsSettingsScreen(
                            onBackClick = handleBack
                        )
                        SettingsRoutes.MEDIA_SCAN -> MediaScanSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.ARTIST_SEPARATORS -> ArtistSeparatorsSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.ABOUT -> chromahub.rhythm.app.shared.presentation.screens.settings.AboutScreen(
                            onBackClick = handleBack,
                            onNavigateToUpdates = { onNavigateToSubsetting(SettingsRoutes.UPDATES) },
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.NATIVE_CAPABILITIES, SettingsRoutes.DEVICE_CAPABILITIES -> NativeCapabilitiesSettingsScreen(
                            onBackClick = handleBack
                        )
                        SettingsRoutes.EXTERNAL_CAPABILITIES, SettingsRoutes.AUDIO_CAPABILITIES, SettingsRoutes.AUDIO_ENGINE -> ExternalCapabilitiesSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.DECODER_EXTENSIONS, SettingsRoutes.FALLBACK_ENGINES -> DecoderExtensionsSettingsScreen(
                            onBackClick = handleBack
                        )
                        SettingsRoutes.UPDATES -> UpdatesSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.LABS, SettingsRoutes.EXPERIMENTAL_FEATURES -> LabsSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting,
                            onNavigateToGoSettings = { onNavigateToSubsetting(SettingsRoutes.GO_SETTINGS) }
                        )
                        SettingsRoutes.GO_SETTINGS -> chromahub.rhythm.app.features.streaming.presentation.screens.GoSettingsScreen(
                            onBackClick = handleBack,
                            onConfigureCurrentProvider = { serviceId ->
                                appSettings.setInitialStreamingRoute("streaming_service_setup/$serviceId")
                                appSettings.setAppMode("STREAMING")
                                if (!navController.popBackStack()) {
                                    safeNavigateToMain(navController)
                                }
                            }
                        )
                        SettingsRoutes.API_MANAGEMENT -> ApiManagementSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.CACHE_MANAGEMENT -> CacheManagementSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.BACKUP_RESTORE -> BackupRestoreSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.THEME_CUSTOMIZATION -> ThemeCustomizationSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateToRhythmThemes = {
                        pendingMorphSourceKey?.let { routeMorphSources = routeMorphSources + (SettingsRoutes.RHYTHM_THEMES to it) }
                        pendingMorphSourceKey = null
                        routeStack = routeStack + SettingsRoutes.RHYTHM_THEMES
                    }
                        )
                        SettingsRoutes.PLAYER_CUSTOMIZATION -> PlayerCustomizationSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.MINIPLAYER_CUSTOMIZATION -> MiniPlayerCustomizationSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.EXTERNAL_PLAYER_CUSTOMIZATION -> ExternalPlayerCustomizationSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.CRASH_LOG_HISTORY -> CrashLogHistorySettingsScreen(onBackClick = handleBack, appSettings = appSettings)
                        SettingsRoutes.QUEUE -> QueueSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.PLAYBACK -> PlaybackSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.REPLAY_GAIN -> ReplayGainSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.CROSSFADE -> CrossfadeSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.RHYTHM_HAPTICS -> RhythmHapticsSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.RHYTHM_THEMES -> RhythmThemesSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.LYRICS -> LyricsSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.WIDGET -> WidgetSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.HOME_SCREEN -> HomeScreenCustomizationSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.GESTURES -> GesturesSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.EXPRESSIVE_SHAPES -> ExpressiveShapesSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.LIBRARY_SETTINGS -> LibrarySettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.RHYTHM_GUARD -> RhythmGuardSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.BATTERY_SAVER -> PerformanceSettingsScreen(onBackClick = handleBack)
                        else -> PlaceholderSettingsScreen()
                    }
                    }
                }
            }
        }
    } else {
        // Phone layout: Traditional navigation with AnimatedContent
        // Keep the search UI outside SharedTransitionLayout so shared-bounds
        // morph overlays cannot draw over the floating bar during navigation.
        val recedeState = LocalRhythmRecede.current
        var phoneContainerSize by remember { mutableStateOf(IntSize.Zero) }
        Box(modifier = Modifier.fillMaxSize().onSizeChanged { phoneContainerSize = it }) {
        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalRhythmMorphRadiiStore provides morphRadiiStore) {
        CompositionLocalProvider(LocalSettingsSearchBarBottomPadding provides 88.dp) {
        AnimatedContent(
            targetState = routeStack,
            transitionSpec = {
                val isBacking = targetState.size < initialState.size
                val isMorphing = targetState.lastOrNull()?.let { routeMorphSources.containsKey(it) } == true ||
                    initialState.lastOrNull()?.let { routeMorphSources.containsKey(it) } == true
                if (isMorphing) {
                    fadeIn(tween(durationMillis = 180)) togetherWith fadeOut(tween(durationMillis = 140))
                } else if (!isBacking && targetState.isNotEmpty()) {
                    slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(
                            durationMillis = 400,
                            easing = androidx.compose.animation.core.EaseOutCubic
                        )
                    ) + fadeIn(
                        animationSpec = tween(
                            durationMillis = 350,
                            delayMillis = 50
                        )
                    ) + scaleIn(
                        initialScale = 0.92f,
                        animationSpec = tween(
                            durationMillis = 400,
                            easing = androidx.compose.animation.core.EaseOutCubic
                        )
                    ) togetherWith
                    slideOutHorizontally(
                        targetOffsetX = { -it / 4 },
                        animationSpec = tween(
                            durationMillis = 350,
                            easing = androidx.compose.animation.core.EaseInCubic
                        )
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = 250)
                    ) + scaleOut(
                        targetScale = 0.95f,
                        animationSpec = tween(
                            durationMillis = 350,
                            easing = androidx.compose.animation.core.EaseInCubic
                        )
                    )
                } else {
                    slideInHorizontally(
                        initialOffsetX = { -it / 4 },
                        animationSpec = tween(
                            durationMillis = 400,
                            easing = androidx.compose.animation.core.EaseOutCubic
                        )
                    ) + fadeIn(
                        animationSpec = tween(
                            durationMillis = 350,
                            delayMillis = 50
                        )
                    ) + scaleIn(
                        initialScale = 0.95f,
                        animationSpec = tween(
                            durationMillis = 400,
                            easing = androidx.compose.animation.core.EaseOutCubic
                        )
                    ) togetherWith
                    slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(
                            durationMillis = 350,
                            easing = androidx.compose.animation.core.EaseInCubic
                        )
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = 250)
                    ) + scaleOut(
                        targetScale = 0.92f,
                        animationSpec = tween(
                            durationMillis = 350,
                            easing = androidx.compose.animation.core.EaseInCubic
                        )
                    )
                }
            },
            label = "settings_navigation",
            contentKey = { it.lastOrNull() ?: "main_settings" }
        ) { stack ->
            val route = stack.lastOrNull()
            val morphSourceKey = route?.let { routeMorphSources[it] }
            val destinationRadiiStore = LocalRhythmMorphRadiiStore.current
            val destinationOverlayClip = remember(morphSourceKey, morphAllowed, destinationRadiiStore) {
                if (morphSourceKey != null && morphAllowed) {
                    RhythmMorphOverlayClip(
                        sourceRadii = destinationRadiiStore?.get(morphSourceKey) ?: RhythmMotion.ScreenCornerRadii,
                        destinationRadii = RhythmMotion.ScreenCornerRadii,
                        sourceSide = false
                    )
                } else {
                    null
                }
            }
            DisposableEffect(destinationOverlayClip) {
                onDispose { destinationOverlayClip?.clearMorphRecede() }
            }
            val destinationMorphModifier = if (morphSourceKey != null && morphAllowed && destinationOverlayClip != null) {
                with(this@SharedTransitionLayout) {
                    Modifier
                        .onSizeChanged { destinationOverlayClip.updateRestSize(it.toSize()) }
                        .sharedBounds(
                            sharedContentState = rememberSharedContentState(key = rhythmMorphKey(morphSourceKey)),
                            animatedVisibilityScope = this@AnimatedContent,
                            enter = fadeIn(tween(durationMillis = 140)),
                            exit = fadeOut(tween(durationMillis = 120)),
                            boundsTransform = { _, _ -> RhythmMotion.spatialSpring() },
                            clipInOverlayDuringTransition = destinationOverlayClip
                        )
                }
            } else {
                Modifier
            }
            CompositionLocalProvider(
                LocalRhythmSharedTransitionScope provides if (morphAllowed) this@SharedTransitionLayout else null,
                LocalRhythmAnimatedVisibilityScope provides if (morphAllowed) this@AnimatedContent else null,
                LocalRhythmMorphStarter provides { key -> pendingMorphSourceKey = key },
                LocalSuppressHeaderEntrance provides true
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(destinationMorphModifier)
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    when (route) {
                SettingsRoutes.NOTIFICATIONS -> NotificationsSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.PLAYLISTS -> PlaylistsSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.DEFAULT_PLAYLISTS -> DefaultPlaylistsSettingsScreen(
                    onBackClick = handleBack
                )
                SettingsRoutes.MEDIA_SCAN -> MediaScanSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.ARTIST_SEPARATORS -> ArtistSeparatorsSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.ABOUT -> chromahub.rhythm.app.shared.presentation.screens.settings.AboutScreen(
                    onBackClick = handleBack,
                    onNavigateToUpdates = { onNavigateToSubsetting(SettingsRoutes.UPDATES) },
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.NATIVE_CAPABILITIES, SettingsRoutes.DEVICE_CAPABILITIES -> NativeCapabilitiesSettingsScreen(
                    onBackClick = handleBack
                )
                SettingsRoutes.EXTERNAL_CAPABILITIES, SettingsRoutes.AUDIO_CAPABILITIES, SettingsRoutes.AUDIO_ENGINE -> ExternalCapabilitiesSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.DECODER_EXTENSIONS, SettingsRoutes.FALLBACK_ENGINES -> DecoderExtensionsSettingsScreen(
                    onBackClick = handleBack
                )
                SettingsRoutes.UPDATES -> UpdatesSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.LABS, SettingsRoutes.EXPERIMENTAL_FEATURES -> LabsSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting,
                    onNavigateToGoSettings = { onNavigateToSubsetting(SettingsRoutes.GO_SETTINGS) }
                )
                SettingsRoutes.GO_SETTINGS -> chromahub.rhythm.app.features.streaming.presentation.screens.GoSettingsScreen(
                    onBackClick = handleBack,
                    onConfigureCurrentProvider = { serviceId ->
                        appSettings.setInitialStreamingRoute("streaming_service_setup/$serviceId")
                        appSettings.setAppMode("STREAMING")
                        if (!navController.popBackStack()) {
                            safeNavigateToMain(navController)
                        }
                    }
                )
                SettingsRoutes.API_MANAGEMENT -> ApiManagementSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.CACHE_MANAGEMENT -> CacheManagementSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.BACKUP_RESTORE -> BackupRestoreSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.THEME_CUSTOMIZATION -> ThemeCustomizationSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateToRhythmThemes = {
                        pendingMorphSourceKey?.let { routeMorphSources = routeMorphSources + (SettingsRoutes.RHYTHM_THEMES to it) }
                        pendingMorphSourceKey = null
                        routeStack = routeStack + SettingsRoutes.RHYTHM_THEMES
                    }
                )
                SettingsRoutes.PLAYER_CUSTOMIZATION -> PlayerCustomizationSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.MINIPLAYER_CUSTOMIZATION -> MiniPlayerCustomizationSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.EXTERNAL_PLAYER_CUSTOMIZATION -> ExternalPlayerCustomizationSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.CRASH_LOG_HISTORY -> CrashLogHistorySettingsScreen(onBackClick = handleBack, appSettings = appSettings)
                SettingsRoutes.QUEUE -> QueueSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.PLAYBACK -> PlaybackSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.REPLAY_GAIN -> ReplayGainSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.CROSSFADE -> CrossfadeSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.RHYTHM_HAPTICS -> RhythmHapticsSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.RHYTHM_THEMES -> RhythmThemesSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.LYRICS -> LyricsSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.WIDGET -> WidgetSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.HOME_SCREEN -> HomeScreenCustomizationSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.GESTURES -> GesturesSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.EXPRESSIVE_SHAPES -> ExpressiveShapesSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.LIBRARY_SETTINGS -> LibrarySettingsScreen(onBackClick = handleBack)
                SettingsRoutes.RHYTHM_GUARD -> RhythmGuardSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.BATTERY_SAVER -> PerformanceSettingsScreen(onBackClick = handleBack)
                else -> SettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting,
                    scrollState = mainSettingsScrollState,
                    showSearchUi = false
                )
                    }
                }
            }
        }
        }
        }
        }
            SettingsSearchResultsOverlay(
                visible = savedSettingsSearchQuery.isNotBlank(),
                results = settingsSearchResults,
                query = savedSettingsSearchQuery,
                onResultClick = { result ->
                    SettingHighlightController.requestHighlight(
                        settingKey = result.settingKey,
                        title = result.title
                    )
                    val resultRoute = result.route
                    savedSettingsSearchQuery = ""
                    focusManager.clearFocus()
                    if (resultRoute == null) {
                        if (routeStack.isNotEmpty()) {
                            routeStack = emptyList()
                            pendingMorphSourceKey = null
                        }
                    } else {
                        onNavigateToSubsetting(resultRoute)
                    }
                },
                onDismiss = { savedSettingsSearchQuery = "" },
                horizontalPadding = if (isTablet) 40.dp else 20.dp
            )
            SettingsFloatingSearchBar(
                query = savedSettingsSearchQuery,
                onQueryChange = { savedSettingsSearchQuery = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer {
                        // Counteract the NavHost's whole-screen recede scale during
                        // morph transitions so the bar stays fixed out of the morph.
                        if (morphAllowed) {
                            val depth = recedeState.currentDepth()
                            if (depth > 0.0005f) {
                                val s = (1f - depth).coerceAtLeast(0.01f)
                                scaleX = 1f / s
                                scaleY = 1f / s
                                val barHeight = size.height
                                val containerHeight = phoneContainerSize.height.toFloat()
                                if (barHeight > 0f && containerHeight > 0f) {
                                    transformOrigin = TransformOrigin(
                                        pivotFractionX = 0.5f,
                                        pivotFractionY = (barHeight - containerHeight / 2f) / barHeight
                                    )
                                }
                            }
                        }
                    },
                horizontalPadding = 28.dp
            )
        }
    }

    if (showSleepTimerBottomSheet) {
        SleepTimerBottomSheetNew(
            onDismiss = { showSleepTimerBottomSheet = false },
            currentSong = currentSong,
            isPlaying = isPlaying,
            musicViewModel = musicViewModel
        )
    }
}

private fun safeNavigateToMain(navController: androidx.navigation.NavController) {
    if (navController.graph.findNode("main") != null) {
        navController.navigate("main") { launchSingleTop = true }
    } else {
        val startDest = navController.graph.startDestinationRoute
        if (startDest != null) {
            navController.navigate(startDest) {
                popUpTo(startDest) { inclusive = true }
                launchSingleTop = true
            }
        }
    }
}

@Composable
fun AnimatedSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    TunerAnimatedSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier
    )
}

data class SettingsTipData(
    val icon: MaterialSymbolIcon,
    val title: String,
    val text: String,
    val route: String? = null,
    val isPrimary: Boolean = false,
    val riskLevel: RhythmGuardRiskLevel? = null,
    val fillProgress: Float? = null
)

@Composable
fun SettingsTipsRow(
    onNavigateTo: (String) -> Unit,
    rhythmGuardMode: String,
    appMode: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var todayExposureMinutes by remember { mutableIntStateOf(0) }
    var currentVolumePercent by remember { mutableIntStateOf(0) }
    var currentRiskLevel by remember { mutableStateOf(RhythmGuardRiskLevel.LOW) }

    val appSettings = remember { chromahub.rhythm.app.shared.data.model.AppSettings.getInstance(context) }
    val limitMinutes by appSettings.rhythmGuardAlertThresholdMinutes.collectAsState()
    val manualVolumeFloat by appSettings.rhythmGuardManualVolumeThreshold.collectAsState()
    val autoBackupEnabled by appSettings.autoBackupEnabled.collectAsState()
    val lastBackupTimestamp by appSettings.lastBackupTimestamp.collectAsState()
    val updatesEnabled by appSettings.updatesEnabled.collectAsState()
    val equalizerEnabled by appSettings.equalizerEnabled.collectAsState()
    val crossfade by appSettings.crossfade.collectAsState()
    val crossfadeDuration by appSettings.crossfadeDuration.collectAsState()
    val replayGain by appSettings.replayGain.collectAsState()
    val playerThemeId by appSettings.playerThemeId.collectAsState()
    val playerAmbientBackdropEnabled by appSettings.playerAmbientBackdropEnabled.collectAsState()
    val agslFluidBackdropEnabled by appSettings.uiPrefs.agslFluidBackdropEnabled.collectAsState()
    val isHeavyVisualsAllowed by appSettings.isHeavyVisualsAllowed.collectAsState()
    val materialMoveControlsUp by appSettings.materialMoveControlsUp.collectAsState()
    val gesturePlayerSwipeDismiss by appSettings.gesturePlayerSwipeDismiss.collectAsState()
    val gesturePlayerSwipeUpQueue by appSettings.gesturePlayerSwipeUpQueue.collectAsState()
    val gesturePlayerSwipeTracks by appSettings.gesturePlayerSwipeTracks.collectAsState()
    val gestureArtworkDoubleTap by appSettings.gestureArtworkDoubleTap.collectAsState()
    val manualLibraryScanOnly by appSettings.manualLibraryScanOnly.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(limitMinutes, manualVolumeFloat, lifecycleOwner) {
        val statsRepo = chromahub.rhythm.app.shared.data.repository.PlaybackStatsRepository.getInstance(context)
        val audioManager = context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager

        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val stats = statsRepo.loadSummary(chromahub.rhythm.app.shared.data.repository.StatsTimeRange.TODAY)
                todayExposureMinutes = (stats.totalDurationMs / 60000).toInt()

                val maxVol = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
                val currentVol = audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
                val volumePercent = if (maxVol > 0) ((currentVol.toFloat() / maxVol) * 100).toInt() else 0
                currentVolumePercent = volumePercent

                val safeLimit = if (limitMinutes > 0) limitMinutes else 90
                val safeThreshold = (manualVolumeFloat * 100).toInt().coerceAtLeast(1)

                currentRiskLevel = chromahub.rhythm.app.shared.presentation.navigation.rhythmGuardResolveRiskLevel(
                    currentVolumePercent = volumePercent,
                    safeThresholdPercent = safeThreshold,
                    exposureMinutes = todayExposureMinutes,
                    exposureLimitMinutes = safeLimit
                )
                kotlinx.coroutines.delay(5000)
            }
        }
    }

    val tips = remember(
        rhythmGuardMode,
        appMode,
        todayExposureMinutes,
        currentVolumePercent,
        currentRiskLevel,
        autoBackupEnabled,
        lastBackupTimestamp,
        updatesEnabled,
        equalizerEnabled,
        crossfade,
        crossfadeDuration,
        replayGain,
        playerThemeId,
        playerAmbientBackdropEnabled,
        agslFluidBackdropEnabled,
        isHeavyVisualsAllowed,
        materialMoveControlsUp,
        gesturePlayerSwipeDismiss,
        gesturePlayerSwipeUpQueue,
        gesturePlayerSwipeTracks,
        gestureArtworkDoubleTap,
        manualLibraryScanOnly
    ) {
        val isLocalMode = appMode == "LOCAL"
        val hourOfDay = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)

        buildList {
            if (isLocalMode) {
                val guardStatus = when (rhythmGuardMode) {
                    "OFF" -> "Protection is off · $todayExposureMinutes min today at $currentVolumePercent% volume"
                    "MANUAL" -> "Manual guard active · $todayExposureMinutes min today at $currentVolumePercent% volume"
                    else -> "Auto guard active · $todayExposureMinutes min today at $currentVolumePercent% volume"
                }
                val safeLimit = if (limitMinutes > 0) limitMinutes else 90
                val progress = (todayExposureMinutes.toFloat() / safeLimit.toFloat()).coerceIn(0.05f, 1f)
                add(
                    SettingsTipData(
                        icon = RhythmIcons.Security,
                        title = context.getString(R.string.settings_rhythm_guard),
                        text = guardStatus,
                        route = SettingsRoutes.RHYTHM_GUARD,
                        isPrimary = true,
                        riskLevel = if (rhythmGuardMode == "OFF") null else currentRiskLevel,
                        fillProgress = if (rhythmGuardMode == "OFF") null else progress
                    )
                )
            }

            if (isLocalMode && !autoBackupEnabled) {
                val backupText = if (lastBackupTimestamp <= 0L) {
                    "No backup saved yet — enable auto backup to protect playlists and settings"
                } else {
                    "Auto backup is off — enable scheduled backups to keep changes safe"
                }
                add(
                    SettingsTipData(
                        icon = MaterialSymbolIcon("backup"),
                        title = context.getString(R.string.settings_backup_restore),
                        text = backupText,
                        route = SettingsRoutes.BACKUP_RESTORE
                    )
                )
            }

            if (isLocalMode && (!equalizerEnabled || !crossfade || !replayGain)) {
                val offFeatures = buildList {
                    if (!equalizerEnabled) add("Equalizer")
                    if (!crossfade) add("Crossfade")
                    if (!replayGain) add("ReplayGain")
                }
                add(
                    SettingsTipData(
                        icon = RhythmIcons.Equalizer,
                        title = context.getString(R.string.settingsscreen_audio_equalizer),
                        text = "${offFeatures.joinToString(", ")} ${if (offFeatures.size == 1) "is" else "are"} off — tune playback sound",
                        route = if (!equalizerEnabled) SettingsRoutes.EQUALIZER else SettingsRoutes.PLAYBACK
                    )
                )
            }

            val enabledGestures = listOf(
                gesturePlayerSwipeDismiss,
                gesturePlayerSwipeUpQueue,
                gesturePlayerSwipeTracks,
                gestureArtworkDoubleTap
            ).count { it }
            if (enabledGestures < 4) {
                add(
                    SettingsTipData(
                        icon = MaterialSymbolIcon("gesture"),
                        title = context.getString(R.string.settings_gestures),
                        text = "$enabledGestures of 4 player gestures enabled — configure swipe and tap controls",
                        route = SettingsRoutes.GESTURES
                    )
                )
            }

            val playerSummary = if (playerThemeId != "MATERIAL") {
                val styleLabel = if (playerAmbientBackdropEnabled) {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU && agslFluidBackdropEnabled && isHeavyVisualsAllowed) {
                        "Reactive ambient"
                    } else {
                        "Blur ambient"
                    }
                } else {
                    "Accent color"
                }
                "Expressive player active with $styleLabel backdrop"
            } else {
                val posLabel = if (materialMoveControlsUp) "top" else "bottom"
                "Rhythm player active with bar controls at $posLabel"
            }
            add(
                SettingsTipData(
                    icon = RhythmIcons.MusicNote,
                    title = context.getString(R.string.settings_player_customization),
                    text = playerSummary,
                    route = SettingsRoutes.PLAYER_CUSTOMIZATION
                )
            )

            if (isLocalMode && manualLibraryScanOnly) {
                add(
                    SettingsTipData(
                        icon = RhythmIcons.Folder,
                        title = context.getString(R.string.settings_media_scan),
                        text = "Manual library scan active — pull to refresh or use Scan Now",
                        route = SettingsRoutes.MEDIA_SCAN
                    )
                )
            }

            if (!updatesEnabled) {
                add(
                    SettingsTipData(
                        icon = RhythmIcons.Update,
                        title = context.getString(R.string.cd_app_updates),
                        text = "Automatic update checks are paused",
                        route = SettingsRoutes.UPDATES
                    )
                )
            }

            if (isLocalMode && (hourOfDay >= 21 || hourOfDay <= 4)) {
                add(
                    SettingsTipData(
                        icon = RhythmIcons.AccessTime,
                        title = context.getString(R.string.settings_sleep_timer_search),
                        text = "Late listening — set a timer to fade out playback automatically",
                        route = SettingsRoutes.SLEEP_TIMER
                    )
                )
            }
        }.take(6)
    }

    if (tips.isNotEmpty()) {
        SettingsTipsCarousel(
            tips = tips,
            onTipClick = { tip -> tip.route?.let { onNavigateTo(it) } },
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun SettingsTipsCarousel(
    tips: List<SettingsTipData>,
    onTipClick: (SettingsTipData) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tips.isEmpty()) return

    val itemsCount = tips.size
    val pagerState = rememberPagerState { itemsCount }
    LaunchedEffect(itemsCount) {
        if (pagerState.currentPage >= itemsCount && itemsCount > 0) {
            pagerState.scrollToPage(itemsCount - 1)
        }
    }
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val spacing = 4.dp

    val carouselAnimationSpec = remember {
        spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
    }

    val interactionSources = remember(itemsCount) { List(itemsCount) { MutableInteractionSource() } }

    val expressiveSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessLow
    )

    val visualProgress by remember {
        derivedStateOf { pagerState.currentPage + pagerState.currentPageOffsetFraction }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            val totalWidthPx = constraints.maxWidth.toFloat()
            val spacingPx = with(density) { spacing.toPx() }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                for (i in 0 until itemsCount) {
                    val dist = (visualProgress - i).absoluteValue
                    val currentWeight = when {
                        dist < 1.0f -> {
                            val maxW = if (i == 0 || i == itemsCount - 1) 0.9f else 0.82f
                            lerp(maxW, 0.1f, dist)
                        }
                        dist < 2.0f -> lerp(0.1f, 0.0f, dist - 1.0f)
                        else -> 0.0f
                    }

                    if (currentWeight > 0.005f) {
                        val currentCornerRadius = if (dist < 1.0f) lerp(24f, 16f, dist) else 16f
                        val currentAlpha = when {
                            dist < 1.0f -> lerp(1f, 0.4f, dist)
                            dist < 2.0f -> lerp(0.4f, 0f, dist - 1.0f)
                            else -> 0f
                        }

                        val baseColor = if (tips[i].isPrimary) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.84f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        }

                        SettingsTipCard(
                            tip = tips[i],
                            dist = dist,
                            isToTheLeft = i < visualProgress,
                            interactionSource = interactionSources[i],
                            modifier = Modifier.weight(currentWeight),
                            containerColor = baseColor.copy(alpha = currentAlpha),
                            cornerRadius = currentCornerRadius.dp,
                            motionSpec = expressiveSpring,
                            onClick = { onTipClick(tips[i]) }
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .alpha(0f)
                    .pointerInput(itemsCount) {
                        detectTapGestures { offset ->
                            val tapX = offset.x
                            var currentX = 0f
                            val currentProgress = pagerState.currentPage + pagerState.currentPageOffsetFraction

                            val renderedWeights = (0 until itemsCount).map { i ->
                                val dist = (currentProgress - i).absoluteValue
                                when {
                                    dist < 1.0f -> lerp(if (i == 0 || i == itemsCount - 1) 0.9f else 0.82f, 0.1f, dist)
                                    dist < 2.0f -> lerp(0.1f, 0.0f, dist - 1.0f)
                                    else -> 0.0f
                                }
                            }

                            val visibleIndices = renderedWeights.indices.filter { renderedWeights[it] > 0.005f }
                            val totalGaps = (visibleIndices.size - 1).coerceAtLeast(0)
                            val availableWidthForCards = totalWidthPx - (spacingPx * totalGaps)

                            for (i in visibleIndices) {
                                val weight = renderedWeights[i]
                                val cardWidth = weight * availableWidthForCards

                                if (tapX >= currentX && tapX <= currentX + cardWidth) {
                                    coroutineScope.launch {
                                        val press = PressInteraction.Press(offset)
                                        interactionSources[i].emit(press)
                                        delay(150)
                                        interactionSources[i].emit(PressInteraction.Release(press))

                                        if (pagerState.currentPage == i) {
                                            tips[i].let(onTipClick)
                                        } else {
                                            pagerState.animateScrollToPage(
                                                page = i,
                                                animationSpec = carouselAnimationSpec
                                            )
                                        }
                                    }
                                    break
                                }
                                currentX += cardWidth + spacingPx
                            }
                        }
                    }
            ) {
                Box(Modifier.fillMaxSize())
            }
        }

    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun RowScope.SettingsTipCard(
    tip: SettingsTipData,
    dist: Float,
    isToTheLeft: Boolean,
    interactionSource: MutableInteractionSource,
    containerColor: Color,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    motionSpec: SpringSpec<Float>,
    onClick: () -> Unit
) {
    val isFocused = dist < 0.6f
    val isPrimary = tip.isPrimary
    val contentColor = if (isPrimary) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val iconColor = if (isPrimary) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }

    // Use health status directly for icon background if available, looks much cleaner than partial filling!
    val indicatorColor = if (tip.riskLevel != null) {
        when (tip.riskLevel) {
            RhythmGuardRiskLevel.LOW -> Color(0xFF4CAF50)
            RhythmGuardRiskLevel.MODERATE -> Color(0xFFFF9800)
            RhythmGuardRiskLevel.HIGH -> Color(0xFFFF5722)
            RhythmGuardRiskLevel.SEVERE -> MaterialTheme.colorScheme.error
        }
    } else null

    Card(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {}
            ),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(cornerRadius)
    ) {
        AnimatedContent(
            targetState = isFocused,
            transitionSpec = {
                val springSpec = spring<IntOffset>(
                    stiffness = motionSpec.stiffness,
                    dampingRatio = motionSpec.dampingRatio
                )

                val slideIn = if (targetState) {
                    slideInHorizontally(animationSpec = springSpec) { if (isToTheLeft) -it else it }
                } else {
                    slideInHorizontally(animationSpec = springSpec) { if (isToTheLeft) it else -it }
                }

                val slideOut = if (targetState) {
                    slideOutHorizontally(animationSpec = springSpec) { if (isToTheLeft) it else -it }
                } else {
                    slideOutHorizontally(animationSpec = springSpec) { if (isToTheLeft) -it else it }
                }

                (fadeIn(animationSpec = spring(stiffness = motionSpec.stiffness, dampingRatio = motionSpec.dampingRatio)) + slideIn +
                    scaleIn(initialScale = 0.92f, animationSpec = spring(stiffness = motionSpec.stiffness, dampingRatio = motionSpec.dampingRatio)))
                    .togetherWith(
                        fadeOut(animationSpec = spring(stiffness = motionSpec.stiffness, dampingRatio = motionSpec.dampingRatio)) + slideOut +
                            scaleOut(targetScale = 0.92f, animationSpec = spring(stiffness = motionSpec.stiffness, dampingRatio = motionSpec.dampingRatio))
                    )
            },
            label = "TipCardContentTransition",
            modifier = Modifier.fillMaxSize()
        ) { focused ->
            if (focused) {
                // Card content layout (icon row, title, description) minus the close button
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = tip.icon,
                            contentDescription = null,
                            tint = indicatorColor ?: iconColor,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = tip.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = tip.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor.copy(alpha = 0.85f),
                        lineHeight = 18.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.weight(1f))
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isToTheLeft)
                            MaterialSymbolIcon("chevron_left")
                        else
                            MaterialSymbolIcon("chevron_right"),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = contentColor.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}
