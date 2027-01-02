/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.settings


import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import androidx.compose.foundation.layout.PaddingValues
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.Icon

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsGroup
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsItem
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.safeGetQuantityString
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextAlign
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveCookieEmptyState
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShape

/**
 * Extra bottom content padding reserved for the floating settings search bar
 * on settings screens.
 */
val LocalSettingsSearchBarBottomPadding = compositionLocalOf { 0.dp }

/**
 * Represents a searchable setting item with its metadata for search indexing
 */
data class SearchableSettingItem(
    val id: String,
    val title: String,
    val description: String,
    val keywords: List<String>,
    val icon: MaterialSymbolIcon,
    val route: String?, // null means it's in the main settings screen
    val parentScreen: String, // e.g., "Settings", "Theme", "Player", etc.
    val settingKey: String? = null // for highlighting specific setting
)

/**
 * Builds the complete search index for all settings in the app
 */
fun buildSettingsSearchIndex(context: Context): List<SearchableSettingItem> {
    return buildList {
        // ======================== MAIN SETTINGS SCREEN ========================
        
        // Look & Feel Section
        add(SearchableSettingItem(
            id = "theme_customization",
            title = context.getString(R.string.settings_theme_customization),
            description = context.getString(R.string.settings_theme_customization_desc),
            keywords = listOf("theme", "color", "appearance", "dark mode", "light mode", "colors", "customize", "style"),
            icon = RhythmIcons.Palette,
            route = SettingsRoutes.THEME_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_section_appearance)
        ))
        add(SearchableSettingItem(
            id = "expressive_shapes_nav",
            title = context.getString(R.string.settings_shapes),
            description = context.getString(R.string.settings_shapes_desc),
            keywords = listOf("shapes", "expressive", "custom", "corners", "rounded", "design"),
            icon = MaterialSymbolIcon("interests"),
            route = SettingsRoutes.EXPRESSIVE_SHAPES,
            parentScreen = context.getString(R.string.settings_section_appearance)
        ))
        add(SearchableSettingItem(
            id = "player_customization",
            title = context.getString(R.string.settings_player_customization),
            description = context.getString(R.string.settings_player_customization_desc),
            keywords = listOf("player", "now playing", "full player", "music player", "controls", "artwork"),
            icon = RhythmIcons.MusicNote,
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_section_appearance)
        ))
        add(SearchableSettingItem(
            id = "miniplayer_customization",
            title = context.getString(R.string.settings_miniplayer_customization),
            description = context.getString(R.string.settings_miniplayer_customization_desc),
            keywords = listOf("miniplayer", "mini player", "compact player", "bottom bar", "progress"),
            icon = MaterialSymbolIcon("dock_to_bottom"),
            route = SettingsRoutes.MINIPLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_section_appearance)
        ))
        add(SearchableSettingItem(
            id = "external_player_customization",
            title = context.getString(R.string.settings_external_player_customization),
            description = context.getString(R.string.settings_external_player_customization_desc),
            keywords = listOf("preview player", "preview", "intent", "audio file", "background playback", "lyrics", "haptics"),
            icon = MaterialSymbolIcon("open_in_new"),
            route = SettingsRoutes.EXTERNAL_PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_section_appearance)
        ))
        add(SearchableSettingItem(
            id = "external_player_isolate_preview",
            title = context.getString(R.string.external_player_isolate_preview),
            description = context.getString(R.string.external_player_isolate_preview_desc),
            keywords = listOf("preview player", "isolated preview", "queue", "intent", "preview sheet"),
            icon = MaterialSymbolIcon("queue_music"),
            route = SettingsRoutes.EXTERNAL_PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_external_player_customization),
            settingKey = "external_player_isolate_preview"
        ))
        add(SearchableSettingItem(
            id = "sample_rate_cap_hz",
            title = context.getString(R.string.search_index_sample_rate_title),
            description = context.getString(R.string.search_index_sample_rate_desc),
            keywords = listOf("sample rate", "resampler", "48khz", "96khz", "192khz", "labs"),
            icon = MaterialSymbolIcon("speed"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "sample_rate_cap_hz"
        ))
        add(SearchableSettingItem(
            id = "surround_downmix_enabled",
            title = context.getString(R.string.search_index_surround_title),
            description = context.getString(R.string.search_index_surround_desc),
            keywords = listOf("surround", "5.1", "7.1", "downmix", "multichannel", "labs"),
            icon = MaterialSymbolIcon("surround_sound"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "surround_downmix_enabled"
        ))
        add(SearchableSettingItem(
            id = "alac_decoder_enabled",
            title = context.getString(R.string.search_index_alac_title),
            description = context.getString(R.string.search_index_alac_desc),
            keywords = listOf("alac", "apple lossless", "m4a", "decoder", "labs"),
            icon = MaterialSymbolIcon("high_quality"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "alac_decoder_enabled"
        ))
        add(SearchableSettingItem(
            id = "music_haptics_enabled",
            title = context.getString(R.string.settings_rhythm_haptics),
            description = context.getString(R.string.settings_rhythm_haptics_desc),
            keywords = listOf("rhythm haptics", "music haptics", "beat sync", "vibration", "tactile", "haptics", "labs"),
            icon = MaterialSymbolIcon("vibration"),
            route = SettingsRoutes.RHYTHM_HAPTICS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "music_haptics_enabled"
        ))
        add(SearchableSettingItem(
            id = "rhythm_haptics_mode",
            title = context.getString(R.string.settings_rhythm_haptics_mode),
            description = context.getString(R.string.settings_rhythm_haptics_mode_desc),
            keywords = listOf("rhythm haptics", "haptic style", "bass", "beats", "vocals", "mode"),
            icon = MaterialSymbolIcon("tune"),
            route = SettingsRoutes.RHYTHM_HAPTICS,
            parentScreen = context.getString(R.string.settings_rhythm_haptics)
        ))
        add(SearchableSettingItem(
            id = "rhythm_haptics_strength",
            title = context.getString(R.string.settings_rhythm_haptics_strength),
            description = context.getString(R.string.settings_rhythm_haptics_strength_desc),
            keywords = listOf("rhythm haptics", "vibration strength", "intensity", "haptics"),
            icon = MaterialSymbolIcon("bolt"),
            route = SettingsRoutes.RHYTHM_HAPTICS,
            parentScreen = context.getString(R.string.settings_rhythm_haptics)
        ))
        add(SearchableSettingItem(
            id = "rhythm_haptics_mute_external",
            title = context.getString(R.string.settings_rhythm_haptics_mute_external),
            description = context.getString(R.string.settings_rhythm_haptics_mute_external_desc),
            keywords = listOf("rhythm haptics", "bluetooth", "wired", "external audio", "mute"),
            icon = RhythmIcons.Devices.Usb,
            route = SettingsRoutes.RHYTHM_HAPTICS,
            parentScreen = context.getString(R.string.settings_rhythm_haptics)
        ))
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            add(SearchableSettingItem(
                id = "rhythm_haptics_system_generator",
                title = context.getString(R.string.settings_rhythm_haptics_system_generator),
                description = context.getString(R.string.settings_rhythm_haptics_system_generator_desc),
                keywords = listOf("rhythm haptics", "system haptics", "audio coupled", "vibration"),
                icon = MaterialSymbolIcon("graphic_eq"),
                route = SettingsRoutes.RHYTHM_HAPTICS,
                parentScreen = context.getString(R.string.settings_rhythm_haptics)
            ))
        }
        add(SearchableSettingItem(
            id = "automix_bpm_sync_enabled",
            title = context.getString(R.string.search_index_automix_title),
            description = context.getString(R.string.search_index_automix_desc),
            keywords = listOf("automix", "crossfade", "bpm", "dj", "transition", "bass swap", "labs"),
            icon = MaterialSymbolIcon("graphic_eq"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "automix_bpm_sync_enabled"
        ))
        add(SearchableSettingItem(
            id = "status_bar_ticker_enabled",
            title = context.getString(R.string.search_index_ticker_title),
            description = context.getString(R.string.search_index_ticker_desc),
            keywords = listOf("status bar", "ticker", "lyrics", "flyme", "hyperos", "miui", "labs"),
            icon = MaterialSymbolIcon("subtitles"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "status_bar_ticker_enabled"
        ))
        add(SearchableSettingItem(
            id = "rhythm_themes",
            title = context.getString(R.string.search_index_rhythm_themes_title),
            description = context.getString(R.string.search_index_rhythm_themes_desc),
            keywords = listOf("rhythm themes", "doom", "winter", "christmas", "new year", "seasonal", "festive", "dynamic theme"),
            icon = MaterialSymbolIcon("auto_awesome"),
            route = SettingsRoutes.RHYTHM_THEMES,
            parentScreen = context.getString(R.string.settings_theme_customization),
            settingKey = "rhythm_themes"
        ))
        add(SearchableSettingItem(
            id = "rhythm_themes_blend_mode",
            title = context.getString(R.string.search_index_rhythm_themes_blend_title),
            description = context.getString(R.string.search_index_rhythm_themes_blend_desc),
            keywords = listOf("rhythm themes", "blend", "tint", "full palette"),
            icon = MaterialSymbolIcon("palette"),
            route = SettingsRoutes.RHYTHM_THEMES,
            parentScreen = context.getString(R.string.exp_section_rhythm_themes),
            settingKey = "rhythm_themes_blend_mode"
        ))
        add(SearchableSettingItem(
            id = "rhythm_themes_effects_enabled",
            title = context.getString(R.string.search_index_rhythm_themes_effects_title),
            description = context.getString(R.string.search_index_rhythm_themes_effects_desc),
            keywords = listOf("rhythm themes", "visual effects", "animations", "particles"),
            icon = MaterialSymbolIcon("blur_on"),
            route = SettingsRoutes.RHYTHM_THEMES,
            parentScreen = context.getString(R.string.exp_section_rhythm_themes),
            settingKey = "rhythm_themes_effects_enabled"
        ))
        add(SearchableSettingItem(
            id = "rhythm_themes_sounds_enabled",
            title = context.getString(R.string.search_index_rhythm_themes_sounds_title),
            description = context.getString(R.string.search_index_rhythm_themes_sounds_desc),
            keywords = listOf("rhythm themes", "sound effects", "sfx", "glitch", "doom", "mute"),
            icon = MaterialSymbolIcon("volume_up"),
            route = SettingsRoutes.RHYTHM_THEMES,
            parentScreen = context.getString(R.string.exp_section_rhythm_themes),
            settingKey = "rhythm_themes_sounds_enabled"
        ))
        add(SearchableSettingItem(
            id = "agsl_fluid_backdrop_enabled",
            title = context.getString(R.string.player_ambient_backdrop_style),
            description = context.getString(R.string.player_ambient_backdrop_style_desc),
            keywords = listOf("agsl", "fluid", "shader", "backdrop", "ambient", "blur", "reactive", "beat", "expressive", "player"),
            icon = MaterialSymbolIcon("water_drop"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization),
            settingKey = "agsl_fluid_backdrop_enabled"
        ))
        add(SearchableSettingItem(
            id = "listenbrainz_scrobble",
            title = context.getString(R.string.search_index_listenbrainz_title),
            description = context.getString(R.string.search_index_listenbrainz_desc),
            keywords = listOf("listenbrainz", "scrobble", "tracking", "labs"),
            icon = MaterialSymbolIcon("graphic_eq"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "listenbrainz_scrobble"
        ))
        add(SearchableSettingItem(
            id = "librefm_scrobble",
            title = context.getString(R.string.search_index_librefm_title),
            description = context.getString(R.string.search_index_librefm_desc),
            keywords = listOf("librefm", "libre.fm", "scrobble", "gnu fm", "labs"),
            icon = MaterialSymbolIcon("radio"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "librefm_scrobble"
        ))
        add(SearchableSettingItem(
            id = "maloja_scrobble",
            title = context.getString(R.string.search_index_maloja_title),
            description = context.getString(R.string.search_index_maloja_desc),
            keywords = listOf("maloja", "self-hosted", "scrobble", "server", "labs"),
            icon = MaterialSymbolIcon("dns"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "maloja_scrobble"
        ))
        if (chromahub.rhythm.app.infrastructure.network.presence.DiscordPresenceFactory.isSupported()) {
            add(SearchableSettingItem(
                id = "discord_rpc_enabled",
                title = context.getString(R.string.search_index_discord_title),
                description = context.getString(R.string.search_index_discord_desc),
                keywords = listOf("discord", "rich presence", "rpc", "ipc", "status", "labs"),
                icon = MaterialSymbolIcon("sensors"),
                route = SettingsRoutes.LABS,
                parentScreen = context.getString(R.string.settings_labs),
                settingKey = "discord_rpc_enabled"
            ))
        }
        add(SearchableSettingItem(
            id = "main_thread_stall_watchdog",
            title = context.getString(R.string.search_index_hang_title),
            description = context.getString(R.string.search_index_hang_desc),
            keywords = listOf("watchdog", "anr", "stall", "crash", "tombstone", "diagnostics", "labs"),
            icon = MaterialSymbolIcon("monitor_heart"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "main_thread_stall_watchdog"
        ))
        add(SearchableSettingItem(
            id = "m3u8_playlist_sync",
            title = context.getString(R.string.search_index_playlist_sync_title),
            description = context.getString(R.string.search_index_playlist_sync_desc),
            keywords = listOf("m3u", "m3u8", "playlist", "sync", "saf", "folder", "labs"),
            icon = MaterialSymbolIcon("sync"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "m3u8_playlist_sync"
        ))
        add(SearchableSettingItem(
            id = "backup_safety_rollback",
            title = context.getString(R.string.search_index_restore_title),
            description = context.getString(R.string.search_index_restore_desc),
            keywords = listOf("rollback", "restore", "backup", "snapshot", "labs"),
            icon = MaterialSymbolIcon("history"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "backup_safety_rollback"
        ))
        add(SearchableSettingItem(
            id = "album_bottom_sheet_blur",
            title = context.getString(R.string.settings_album_bottom_sheet_gradient_blur),
            description = context.getString(R.string.settings_album_bottom_sheet_gradient_blur_desc),
            keywords = listOf("album", "bottom sheet", "gradient", "blur", "effect", "background"),
            icon = MaterialSymbolIcon("lens_blur"),
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "albumBottomSheetGradientBlur"
        ))
        add(SearchableSettingItem(
            id = "album_hide_about",
            title = context.getString(R.string.settings_album_hide_about),
            description = context.getString(R.string.settings_album_hide_about_desc),
            keywords = listOf("album", "about", "description", "album about", "info"),
            icon = MaterialSymbolIcon("info"),
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "albumHideAbout"
        ))

        
        // Home & Widgets Section
        add(SearchableSettingItem(
            id = "home_customization",
            title = context.getString(R.string.settings_home_customization),
            description = context.getString(R.string.settings_home_customization_desc),
            keywords = listOf("home", "screen", "layout", "sections", "customize", "greeting", "carousel", "discover"),
            icon = RhythmIcons.Home,
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_section_home_widgets)
        ))
        add(SearchableSettingItem(
            id = "widget_settings",
            title = context.getString(R.string.settings_widget),
            description = context.getString(R.string.settings_widget_desc),
            keywords = listOf("widget", "home screen", "launcher", "music widget", "album art"),
            icon = MaterialSymbolIcon("widgets"),
            route = SettingsRoutes.WIDGET,
            parentScreen = context.getString(R.string.settings_section_home_widgets)
        ))
        add(SearchableSettingItem(
            id = "widget_theme",
            title = context.getString(R.string.widgetsettingsscreen_widget_theme),
            description = context.getString(R.string.settings_widget_theme_desc),
            keywords = listOf("widget theme", "dynamic", "solid", "translucent", "dark", "purple", "style"),
            icon = MaterialSymbolIcon("widgets"),
            route = SettingsRoutes.WIDGET,
            parentScreen = context.getString(R.string.settings_widget),
            settingKey = "widgetTheme"
        ))
        add(SearchableSettingItem(
            id = "widget_show_album",
            title = context.getString(R.string.onboarding_widget_album),
            description = context.getString(R.string.widget_show_album_desc),
            keywords = listOf("widget", "album", "name", "title", "show"),
            icon = MaterialSymbolIcon("album"),
            route = SettingsRoutes.WIDGET,
            parentScreen = context.getString(R.string.settings_widget),
            settingKey = "widgetShowAlbum"
        ))
        add(SearchableSettingItem(
            id = "widget_show_artist",
            title = context.getString(R.string.onboarding_widget_artist),
            description = context.getString(R.string.widget_show_artist_desc),
            keywords = listOf("widget", "artist", "name", "show", "title"),
            icon = RhythmIcons.Artist,
            route = SettingsRoutes.WIDGET,
            parentScreen = context.getString(R.string.settings_widget),
            settingKey = "widgetShowArtist"
        ))
        add(SearchableSettingItem(
            id = "widget_favorite_button",
            title = context.getString(R.string.widgetsettingsscreen_show_favorite_button),
            description = context.getString(R.string.widget_show_favorite_button_desc),
            keywords = listOf("widget", "favorite", "like", "heart", "button"),
            icon = MaterialSymbolIcon("favorite"),
            route = SettingsRoutes.WIDGET,
            parentScreen = context.getString(R.string.settings_widget),
            settingKey = "widgetShowFavoriteButton"
        ))
        add(SearchableSettingItem(
            id = "widget_corner_radius",
            title = context.getString(R.string.settings_miniplayer_corner_radius),
            description = context.getString(R.string.widget_settings_radius_desc),
            keywords = listOf("widget", "corner", "radius", "rounded", "shape"),
            icon = MaterialSymbolIcon("rounded_corner"),
            route = SettingsRoutes.WIDGET,
            parentScreen = context.getString(R.string.settings_widget),
            settingKey = "widgetCornerRadius"
        ))
        add(SearchableSettingItem(
            id = "widget_cookie_bottom_left",
            title = context.getString(R.string.widget_cookie_bottom_left),
            description = context.getString(R.string.widget_cookie_section_title),
            keywords = listOf("widget", "cookie", "bottom", "left", "action", "shuffle", "repeat", "favorite"),
            icon = MaterialSymbolIcon("widgets"),
            route = SettingsRoutes.WIDGET,
            parentScreen = context.getString(R.string.settings_widget),
            settingKey = "widgetCookieBottomLeft"
        ))
        add(SearchableSettingItem(
            id = "widget_cookie_bottom_right",
            title = context.getString(R.string.widget_cookie_bottom_right),
            description = context.getString(R.string.widget_cookie_section_title),
            keywords = listOf("widget", "cookie", "bottom", "right", "action", "shuffle", "repeat", "favorite"),
            icon = MaterialSymbolIcon("widgets"),
            route = SettingsRoutes.WIDGET,
            parentScreen = context.getString(R.string.settings_widget),
            settingKey = "widgetCookieBottomRight"
        ))
        add(SearchableSettingItem(
            id = "widget_stats_range",
            title = context.getString(R.string.widget_stats_time_range),
            description = context.getString(R.string.widget_stats_section_title),
            keywords = listOf("widget", "stats", "range", "time", "today", "week", "month"),
            icon = MaterialSymbolIcon("calendar_today"),
            route = SettingsRoutes.WIDGET,
            parentScreen = context.getString(R.string.settings_widget),
            settingKey = "widgetStatsRange"
        ))
        add(SearchableSettingItem(
            id = "widget_stats_gem",
            title = context.getString(R.string.widget_stats_gem),
            description = context.getString(R.string.widget_stats_section_title),
            keywords = listOf("widget", "stats", "gem", "streak", "days", "sessions"),
            icon = MaterialSymbolIcon("auto_graph"),
            route = SettingsRoutes.WIDGET,
            parentScreen = context.getString(R.string.settings_widget),
            settingKey = "widgetStatsGem"
        ))
        
        // Navigation & Interaction Section
        add(SearchableSettingItem(
            id = "default_screen",
            title = context.getString(R.string.settings_default_screen),
            description = context.getString(R.string.settings_default_screen_desc),
            keywords = listOf("default", "screen", "start", "launch", "home", "library", "startup"),
            icon = RhythmIcons.Home,
            route = null,
            parentScreen = context.getString(R.string.settings_section_user_interface),
            settingKey = "defaultScreen"
        ))
        add(SearchableSettingItem(
            id = "language",
            title = context.getString(R.string.settings_language),
            description = context.getString(R.string.settings_language_desc),
            keywords = listOf("language", "locale", "translation", "english", "spanish", "french", "german", "hindi", "chinese", "japanese", "korean"),
            icon = RhythmIcons.Public,
            route = null,
            parentScreen = context.getString(R.string.settings_section_user_interface),
            settingKey = "language"
        ))
        add(SearchableSettingItem(
            id = "haptic_feedback",
            title = context.getString(R.string.settings_haptic_feedback),
            description = context.getString(R.string.settings_haptic_feedback_desc),
            keywords = listOf("haptic", "vibration", "feedback", "touch", "vibrate"),
            icon = MaterialSymbolIcon("touch_app"),
            route = null,
            parentScreen = context.getString(R.string.settings_section_user_interface),
            settingKey = "hapticFeedback"
        ))
        add(SearchableSettingItem(
            id = "settings_suggestions",
            title = context.getString(R.string.settingssearch_settings_suggestions),
            description = context.getString(R.string.settings_search_suggestions_desc),
            keywords = listOf("suggestions", "tips", "recommendations", "contextual", "settings"),
            icon = MaterialSymbolIcon("lightbulb"),
            route = null,
            parentScreen = context.getString(R.string.settings_section_user_interface),
            settingKey = "showSettingsSuggestions"
        ))
        add(SearchableSettingItem(
            id = "gestures",
            title = context.getString(R.string.settings_gestures),
            description = context.getString(R.string.settings_gestures_desc),
            keywords = listOf("gestures", "swipe", "touch", "double tap", "navigation"),
            icon = MaterialSymbolIcon("gesture"),
            route = SettingsRoutes.GESTURES,
            parentScreen = context.getString(R.string.settings_section_user_interface)
        ))
        add(SearchableSettingItem(
            id = "auto_focus_search",
            title = context.getString(R.string.settings_show_keyboard_on_search_open),
            description = context.getString(R.string.settings_show_keyboard_on_search_open_desc),
            keywords = listOf(
                "search",
                "keyboard",
                "focus",
                "auto focus",
                "search screen",
                "open keyboard",
                "auto keyboard"
            ),
            icon = RhythmIcons.Search,
            route = null,
            parentScreen = context.getString(R.string.settings_section_user_interface),
            settingKey = "showKeyboardOnSearchOpen"
        ))
        
        // Audio & Playback Section
        add(SearchableSettingItem(
            id = "system_volume",
            title = context.getString(R.string.settings_system_volume),
            description = context.getString(R.string.settings_system_volume_desc),
            keywords = listOf("volume", "system volume", "audio", "sound", "media volume"),
            icon = RhythmIcons.Player.VolumeUp,
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_section_queue_playback),
            settingKey = "useSystemVolume"
        ))
        add(SearchableSettingItem(
            id = "resume_on_device_reconnect",
            title = context.getString(R.string.settings_resume_on_device_reconnect),
            description = context.getString(R.string.settings_resume_on_device_reconnect_desc),
            keywords = listOf("resume", "device", "reconnect", "bluetooth", "headphones", "audio device", "playback"),
            icon = MaterialSymbolIcon("bluetooth_connected", filled = true),
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_section_queue_playback),
            settingKey = "resumeOnDeviceReconnect"
        ))
        add(SearchableSettingItem(
            id = "auto_play_on_launch",
            title = context.getString(R.string.settings_auto_play_on_launch),
            description = context.getString(R.string.settings_auto_play_on_launch_desc),
            keywords = listOf("auto play", "autoplay", "launch", "startup", "resume playback", "android tv", "car"),
            icon = RhythmIcons.Play,
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_section_queue_playback),
            settingKey = "autoPlayOnLaunch"
        ))
        add(SearchableSettingItem(
            id = "lyrics_source",
            title = context.getString(R.string.lyrics_source_priority),
            description = context.getString(R.string.playback_lyrics_priority_desc),
            keywords = listOf("lyrics", "synced lyrics", "lrc", "subtitle", "song text", "karaoke", "source", "priority"),
            icon = MaterialSymbolIcon("lyrics"),
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "lyricsSource"
        ))
        add(SearchableSettingItem(
            id = "lyrics_api_priority",
            title = context.getString(R.string.lyricssourcesettingsscreen_lyrics_api_priority),
            description = context.getString(R.string.lyrics_api_priority_desc),
            keywords = listOf("lyrics", "api", "priority", "lyrically", "lrclib", "online"),
            icon = MaterialSymbolIcon("lyrics"),
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "lyricsApiPriority"
        ))
        add(SearchableSettingItem(
            id = "lyrics_api_fallback",
            title = context.getString(R.string.lyricssourcesettingsscreen_retry_using_fallbacks),
            description = context.getString(R.string.lyrics_api_fallback_desc),
            keywords = listOf("lyrics", "fallback", "retry", "api", "online"),
            icon = MaterialSymbolIcon("compare_arrows"),
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "lyricsApiFallbackRetry"
        ))
        add(SearchableSettingItem(
            id = "lyrics_lrc_rename_behavior",
            title = context.getString(R.string.lyrics_lrc_rename_behavior),
            description = context.getString(R.string.lyrics_lrc_rename_behavior_desc),
            keywords = listOf("lyrics", "lrc", "rename", "behavior", "ask", "always", "never", "tag", "file"),
            icon = MaterialSymbolIcon("drive_file_rename_outline"),
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "lrcRenameBehavior"
        ))
        add(SearchableSettingItem(
            id = "queue_settings",
            title = context.getString(R.string.settings_queue_title),
            description = context.getString(R.string.settings_queue_desc),
            keywords = listOf("queue", "shuffle", "auto queue", "playlist", "clear", "remember"),
            icon = RhythmIcons.Queue,
            route = SettingsRoutes.QUEUE,
            parentScreen = context.getString(R.string.settings_section_queue_playback)
        ))
        add(SearchableSettingItem(
            id = "playback_settings",
            title = context.getString(R.string.settings_playback_title),
            description = context.getString(R.string.settings_playback_desc),
            keywords = listOf("playback", "repeat", "shuffle", "stop", "gapless", "crossfade", "hours", "duration"),
            icon = RhythmIcons.Play,
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_section_queue_playback)
        ))
        add(SearchableSettingItem(
            id = "equalizer",
            title = context.getString(R.string.settings_equalizer_title),
            description = context.getString(R.string.settings_equalizer_desc),
            keywords = listOf("equalizer", "eq", "audio", "bass", "treble", "sound", "effects", "audio enhancement"),
            icon = RhythmIcons.Equalizer,
            route = SettingsRoutes.EQUALIZER,
            parentScreen = context.getString(R.string.settings_section_audio_lyrics)
        ))
        add(SearchableSettingItem(
            id = "viper4android",
            title = context.getString(R.string.settings_viper_title),
            description = context.getString(R.string.settings_viper_desc),
            keywords = listOf("viper", "viper4android", "dsp", "clarity", "ddc", "convolver", "irs", "audio", "effects", "enhancement"),
            icon = MaterialSymbolIcon("developer_board", filled = true),
            route = SettingsRoutes.VIPER,
            parentScreen = context.getString(R.string.settings_viper_group)
        ))
        add(SearchableSettingItem(
            id = "battery_saver",
            title = context.getString(R.string.performancesettingsscreen_performance),
            description = context.getString(R.string.performancesettingsscreen_performance_desc),
            keywords = listOf("battery", "power", "saver", "offload", "haptics", "marquee", "optimize"),
            icon = MaterialSymbolIcon("speed"),
            route = SettingsRoutes.BATTERY_SAVER,
            parentScreen = context.getString(R.string.settings_section_audio_lyrics)
        ))
        add(SearchableSettingItem(
            id = "audio_offload",
            title = context.getString(R.string.settingsscreen_audio_offload),
            description = context.getString(R.string.settingsscreen_audio_offload_desc),
            keywords = listOf("audio", "offload", "hardware", "dsp", "decode", "battery", "power"),
            icon = MaterialSymbolIcon("bolt", filled = true),
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "audioOffloadEnabled"
        ))
        add(SearchableSettingItem(
            id = "mono_audio",
            title = context.getString(R.string.settings_mono_audio),
            description = context.getString(R.string.settings_mono_audio_desc),
            keywords = listOf("mono", "mono audio", "downmix", "stereo", "single earpiece", "earpiece", "one ear", "center", "audio"),
            icon = MaterialSymbolIcon("spatial_audio_off", filled = true),
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "monoAudioEnabled"
        ))
        add(SearchableSettingItem(
            id = "audio_routing_mode",
            title = context.getString(R.string.settings_audio_routing_mode),
            description = context.getString(R.string.settings_audio_routing_mode_desc),
            keywords = listOf("audio routing", "bit perfect", "dac", "usb dac", "external dac", "output routing", "hi-res", "direct dac", "system forced"),
            icon = RhythmIcons.Devices.Usb,
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "audioRoutingMode"
        ))
        add(SearchableSettingItem(
            id = "battery_saver_disable_haptics",
            title = context.getString(R.string.performancesettingsscreen_disable_haptics),
            description = context.getString(R.string.performancesettingsscreen_disable_haptics_desc),
            keywords = listOf("battery", "performance", "disable haptics", "vibration", "vibrate", "feedback"),
            icon = MaterialSymbolIcon("touch_app"),
            route = SettingsRoutes.BATTERY_SAVER,
            parentScreen = context.getString(R.string.performancesettingsscreen_performance),
            settingKey = "batterySaverDisableHaptics"
        ))
        add(SearchableSettingItem(
            id = "battery_saver_enable_offload",
            title = context.getString(R.string.performancesettingsscreen_enable_audio_offload),
            description = context.getString(R.string.performancesettingsscreen_enable_audio_offload_desc),
            keywords = listOf("battery", "performance", "audio offload", "dsp", "hardware decoding"),
            icon = MaterialSymbolIcon("bolt"),
            route = SettingsRoutes.BATTERY_SAVER,
            parentScreen = context.getString(R.string.performancesettingsscreen_performance),
            settingKey = "batterySaverEnableOffload"
        ))
        add(SearchableSettingItem(
            id = "battery_saver_disable_marquee",
            title = context.getString(R.string.performancesettingsscreen_disable_text_marquee),
            description = context.getString(R.string.performancesettingsscreen_disable_text_marquee_desc),
            keywords = listOf("battery", "performance", "disable marquee", "slide animation", "marquee"),
            icon = MaterialSymbolIcon("slideshow"),
            route = SettingsRoutes.BATTERY_SAVER,
            parentScreen = context.getString(R.string.performancesettingsscreen_performance),
            settingKey = "batterySaverDisableMarquee"
        ))
        add(SearchableSettingItem(
            id = "battery_saver_disable_lossless_artwork",
            title = context.getString(R.string.performancesettingsscreen_disable_lossless_artwork),
            description = context.getString(R.string.performancesettingsscreen_disable_lossless_artwork_desc),
            keywords = listOf("battery", "performance", "disable lossless artwork", "artwork quality", "compressed art"),
            icon = RhythmIcons.Image,
            route = SettingsRoutes.BATTERY_SAVER,
            parentScreen = context.getString(R.string.performancesettingsscreen_performance),
            settingKey = "batterySaverDisableLosslessArtwork"
        ))
        add(SearchableSettingItem(
            id = "battery_saver_disable_auto_fetch_artwork",
            title = context.getString(R.string.performancesettingsscreen_disable_auto_fetch_artwork),
            description = context.getString(R.string.performancesettingsscreen_disable_auto_fetch_artwork_desc),
            keywords = listOf("battery", "performance", "disable auto fetch artwork", "network load", "lag"),
            icon = MaterialSymbolIcon("cloud_off"),
            route = SettingsRoutes.BATTERY_SAVER,
            parentScreen = context.getString(R.string.performancesettingsscreen_performance),
            settingKey = "batterySaverDisableAutoFetchArtwork"
        ))
        add(SearchableSettingItem(
            id = "battery_saver_disable_visual_effects",
            title = context.getString(R.string.performancesettingsscreen_disable_visual_effects),
            description = context.getString(R.string.performancesettingsscreen_disable_visual_effects_desc),
            keywords = listOf("battery", "performance", "lite mode", "shaders", "agsl", "canvas", "blur", "animations", "wavy"),
            icon = MaterialSymbolIcon("animation"),
            route = SettingsRoutes.BATTERY_SAVER,
            parentScreen = context.getString(R.string.performancesettingsscreen_performance),
            settingKey = "batterySaverDisableVisualEffects"
        ))
        add(SearchableSettingItem(
            id = "battery_saver_limit_background_network",
            title = context.getString(R.string.performancesettingsscreen_limit_background_network),
            description = context.getString(R.string.performancesettingsscreen_limit_background_network_desc),
            keywords = listOf("battery", "performance", "lite mode", "preload", "network", "wikipedia", "canvas", "status bar lyrics"),
            icon = MaterialSymbolIcon("wifi_off"),
            route = SettingsRoutes.BATTERY_SAVER,
            parentScreen = context.getString(R.string.performancesettingsscreen_performance),
            settingKey = "batterySaverLimitBackgroundNetwork"
        ))

        
        // Library & Media Section
        add(SearchableSettingItem(
            id = "media_scan",
            title = context.getString(R.string.settings_media_scan_title),
            description = context.getString(R.string.settings_media_scan_desc),
            keywords = listOf("media", "scan", "folder", "exclude", "include", "library", "music folder", "directory"),
            icon = RhythmIcons.Folder,
            route = SettingsRoutes.MEDIA_SCAN,
            parentScreen = context.getString(R.string.settings_section_library_content)
        ))
        add(SearchableSettingItem(
            id = "media_scan_hidden_whitelist",
            title = context.getString(R.string.settings_include_hidden_whitelisted_media),
            description = context.getString(R.string.settings_include_hidden_whitelisted_media_desc),
            keywords = listOf("hidden", "nomedia", "whitelist", "scan behavior", "folders", "media scan"),
            icon = RhythmIcons.Visibility,
            route = SettingsRoutes.MEDIA_SCAN,
            parentScreen = context.getString(R.string.settings_section_library_content),
            settingKey = "includeHiddenWhitelistedMedia"
        ))
        add(SearchableSettingItem(
            id = "media_scan_mode",
            title = context.getString(R.string.settings_whitelist_mode),
            description = context.getString(R.string.settings_whitelist_mode_desc),
            keywords = listOf("scan mode", "whitelist", "blacklist", "allowlist", "blocklist", "media scan", "folder filter"),
            icon = MaterialSymbolIcon("filter_list"),
            route = SettingsRoutes.MEDIA_SCAN,
            parentScreen = context.getString(R.string.settings_media_scan_title),
            settingKey = "mediaScanMode"
        ))
        add(SearchableSettingItem(
            id = "manual_library_scan_only",
            title = context.getString(R.string.settings_manual_library_scan),
            description = context.getString(R.string.settings_manual_library_scan_desc),
            keywords = listOf("manual scan", "auto scan", "startup scan", "refresh library", "disable auto scan", "media scan"),
            icon = MaterialSymbolIcon("sync_disabled"),
            route = SettingsRoutes.MEDIA_SCAN,
            parentScreen = context.getString(R.string.settings_media_scan_title),
            settingKey = "manualLibraryScanOnly"
        ))
        add(SearchableSettingItem(
            id = "media_manage_folders",
            title = context.getString(R.string.settings_manage_folders),
            description = context.getString(R.string.settings_manage_folders_desc),
            keywords = listOf("folders", "manage", "whitelisted folders", "blocked folders", "media scan"),
            icon = MaterialSymbolIcon("folder_open"),
            route = SettingsRoutes.MEDIA_SCAN,
            parentScreen = context.getString(R.string.settings_media_scan_title)
        ))
        add(SearchableSettingItem(
            id = "media_add_folder",
            title = context.getString(R.string.settings_add_folder),
            description = context.getString(R.string.settings_add_folder_desc),
            keywords = listOf("add folder", "browse", "pick folder", "music folder", "include"),
            icon = MaterialSymbolIcon("add"),
            route = SettingsRoutes.MEDIA_SCAN,
            parentScreen = context.getString(R.string.settings_media_scan_title)
        ))
        add(SearchableSettingItem(
            id = "media_manage_songs",
            title = context.getString(R.string.settings_manage_songs),
            description = context.getString(R.string.settings_manage_songs_desc),
            keywords = listOf("songs", "manage", "blocked songs", "hidden songs", "media scan"),
            icon = MaterialSymbolIcon("library_music"),
            route = SettingsRoutes.MEDIA_SCAN,
            parentScreen = context.getString(R.string.settings_media_scan_title)
        ))
        add(SearchableSettingItem(
            id = "media_clear_all_songs",
            title = context.getString(R.string.settings_clear_all_songs),
            description = context.getString(R.string.settings_clear_all_songs_desc, context.getString(R.string.settings_blocked)),
            keywords = listOf("clear", "all songs", "remove songs", "blocked songs", "whitelisted songs", "reset", "media scan"),
            icon = MaterialSymbolIcon("delete_sweep"),
            route = SettingsRoutes.MEDIA_SCAN,
            parentScreen = context.getString(R.string.settings_media_scan_title)
        ))
        add(SearchableSettingItem(
            id = "media_clear_all_folders",
            title = context.getString(R.string.settings_clear_all_folders),
            description = context.getString(R.string.settings_clear_all_folders_desc, context.getString(R.string.settings_blocked)),
            keywords = listOf("clear", "all folders", "remove folders", "blocked folders", "whitelisted folders", "reset", "media scan"),
            icon = MaterialSymbolIcon("delete_sweep"),
            route = SettingsRoutes.MEDIA_SCAN,
            parentScreen = context.getString(R.string.settings_media_scan_title)
        ))
        add(SearchableSettingItem(
            id = "media_allowed_formats",
            title = context.getString(R.string.settings_allowed_formats),
            description = context.getString(R.string.settings_allowed_formats_open_desc),
            keywords = listOf(
                "formats", "audio formats", "file types", "extensions", "codec", "mp3", "flac", "m4a",
                "aac", "ogg", "opus", "wav", "alac", "ape", "wv", "dsd", "dts", "mp4", "mkv",
                "allowed", "scan", "include formats", "exclude formats"
            ),
            icon = RhythmIcons.MusicNote,
            route = SettingsRoutes.MEDIA_SCAN,
            parentScreen = context.getString(R.string.settings_media_scan_title),
            settingKey = "allowedFormats"
        ))
        add(SearchableSettingItem(
            id = "media_minimum_duration",
            title = context.getString(R.string.settings_min_duration),
            description = context.getString(R.string.settings_min_duration_desc),
            keywords = listOf(
                "duration", "minimum duration", "filter", "short tracks", "opera", "ringtones",
                "length", "song duration", "media scan", "filter duration", "scan filter"
            ),
            icon = RhythmIcons.Player.Timer,
            route = SettingsRoutes.MEDIA_SCAN,
            parentScreen = context.getString(R.string.settings_media_scan_title),
            settingKey = "minimumDuration"
        ))
        add(SearchableSettingItem(
            id = "artist_parsing",
            title = context.getString(R.string.settings_artist_parsing),
            description = context.getString(R.string.settings_artist_parsing_desc),
            keywords = listOf("artist", "parsing", "separator", "featuring", "collaboration", "split", "feat"),
            icon = RhythmIcons.Artist,
            route = SettingsRoutes.ARTIST_SEPARATORS,
            parentScreen = context.getString(R.string.settings_section_library_content)
        ))
        add(SearchableSettingItem(
            id = "artist_separation",
            title = context.getString(R.string.artist_enable_separation),
            description = context.getString(R.string.artist_enable_separation_desc),
            keywords = listOf("artist", "separation", "split", "feat", "featuring", "collaboration", "parsing"),
            icon = RhythmIcons.Artist,
            route = SettingsRoutes.ARTIST_SEPARATORS,
            parentScreen = context.getString(R.string.settings_artist_parsing),
            settingKey = "artistSeparatorEnabled"
        ))
        add(SearchableSettingItem(
            id = "artist_multi_parsing",
            title = context.getString(R.string.artist_multi_parsing),
            description = context.getString(R.string.settings_about_multi_artist),
            keywords = listOf("artist", "multi", "multiple artists", "delimiters", "ampersand", "comma", "parsing"),
            icon = RhythmIcons.Artist,
            route = SettingsRoutes.ARTIST_SEPARATORS,
            parentScreen = context.getString(R.string.settings_artist_parsing)
        ))
        add(SearchableSettingItem(
            id = "playlists",
            title = context.getString(R.string.settings_playlists_title),
            description = context.getString(R.string.settings_playlists_desc),
            keywords = listOf("playlist", "m3u", "import", "export", "manage", "collection"),
            icon = MaterialSymbolIcon("playlist_add_check_circle"),
            route = SettingsRoutes.PLAYLISTS,
            parentScreen = context.getString(R.string.settings_section_library_content)
        ))
        add(SearchableSettingItem(
            id = "default_playlists_enabled",
            title = context.getString(R.string.settings_enable_default_playlists),
            description = context.getString(R.string.settings_enable_default_playlists_desc),
            keywords = listOf("default playlists", "recently added", "most played", "auto playlist", "smart playlist"),
            icon = RhythmIcons.Library,
            route = SettingsRoutes.DEFAULT_PLAYLISTS,
            parentScreen = context.getString(R.string.settings_default_playlists),
            settingKey = "defaultPlaylistsEnabled"
        ))
        add(SearchableSettingItem(
            id = "smart_playlists",
            title = context.getString(R.string.settings_default_playlists),
            description = context.getString(R.string.settings_default_playlists_summary),
            keywords = listOf("default playlists", "smart playlists", "auto playlists", "playlists"),
            icon = RhythmIcons.Library,
            route = SettingsRoutes.DEFAULT_PLAYLISTS,
            parentScreen = context.getString(R.string.settings_playlists_title)
        ))
        add(SearchableSettingItem(
            id = "show_liked_in_playlists",
            title = context.getString(R.string.settings_show_liked_in_playlists),
            description = context.getString(R.string.settings_show_liked_in_playlists_desc),
            keywords = listOf("liked songs", "favorites", "liked playlist"),
            icon = RhythmIcons.Favorite,
            route = SettingsRoutes.DEFAULT_PLAYLISTS,
            parentScreen = context.getString(R.string.settings_default_playlists),
            settingKey = "showLikedInPlaylists"
        ))
        add(SearchableSettingItem(
            id = "smart_playlist_recently_added",
            title = context.getString(R.string.settings_smart_playlist_recently_added),
            description = context.getString(R.string.settings_smart_playlist_recently_added_desc),
            keywords = listOf("recently added", "new songs", "smart playlist"),
            icon = MaterialSymbolIcon("schedule"),
            route = SettingsRoutes.DEFAULT_PLAYLISTS,
            parentScreen = context.getString(R.string.settings_default_playlists),
            settingKey = "smartPlaylistRecentlyAdded"
        ))
        add(SearchableSettingItem(
            id = "smart_playlist_most_played",
            title = context.getString(R.string.settings_smart_playlist_most_played),
            description = context.getString(R.string.settings_smart_playlist_most_played_desc),
            keywords = listOf("most played", "top songs", "smart playlist"),
            icon = MaterialSymbolIcon("trending_up"),
            route = SettingsRoutes.DEFAULT_PLAYLISTS,
            parentScreen = context.getString(R.string.settings_default_playlists),
            settingKey = "smartPlaylistMostPlayed"
        ))
        add(SearchableSettingItem(
            id = "smart_playlist_on_repeat",
            title = context.getString(R.string.settings_smart_playlist_on_repeat),
            description = context.getString(R.string.settings_smart_playlist_on_repeat_desc),
            keywords = listOf("on repeat", "heavy rotation", "smart playlist"),
            icon = MaterialSymbolIcon("repeat"),
            route = SettingsRoutes.DEFAULT_PLAYLISTS,
            parentScreen = context.getString(R.string.settings_default_playlists),
            settingKey = "smartPlaylistOnRepeat"
        ))
        add(SearchableSettingItem(
            id = "smart_playlist_forgotten_favorites",
            title = context.getString(R.string.settings_smart_playlist_forgotten_favorites),
            description = context.getString(R.string.settings_smart_playlist_forgotten_favorites_desc),
            keywords = listOf("forgotten favorites", "nostalgia", "smart playlist"),
            icon = MaterialSymbolIcon("history"),
            route = SettingsRoutes.DEFAULT_PLAYLISTS,
            parentScreen = context.getString(R.string.settings_default_playlists),
            settingKey = "smartPlaylistForgottenFavorites"
        ))
        add(SearchableSettingItem(
            id = "smart_playlist_recently_played",
            title = context.getString(R.string.settings_smart_playlist_recently_played),
            description = context.getString(R.string.settings_smart_playlist_recently_played_desc),
            keywords = listOf("recently played", "history", "smart playlist"),
            icon = MaterialSymbolIcon("restore"),
            route = SettingsRoutes.DEFAULT_PLAYLISTS,
            parentScreen = context.getString(R.string.settings_default_playlists),
            settingKey = "smartPlaylistRecentlyPlayed"
        ))
        add(SearchableSettingItem(
            id = "playlists_create",
            title = context.getString(R.string.settings_create_new_playlist),
            description = context.getString(R.string.settings_create_new_playlist_desc),
            keywords = listOf("playlist", "create", "new", "add"),
            icon = MaterialSymbolIcon("playlist_add"),
            route = SettingsRoutes.PLAYLISTS,
            parentScreen = context.getString(R.string.settings_playlists_title)
        ))
        add(SearchableSettingItem(
            id = "playlists_export",
            title = context.getString(R.string.settings_export_all_playlists),
            description = context.getString(R.string.settings_export_all_playlists_desc),
            keywords = listOf("playlist", "export", "m3u", "save", "backup"),
            icon = MaterialSymbolIcon("upload"),
            route = SettingsRoutes.PLAYLISTS,
            parentScreen = context.getString(R.string.settings_playlists_title)
        ))
        add(SearchableSettingItem(
            id = "playlists_import",
            title = context.getString(R.string.settings_import_playlists),
            description = context.getString(R.string.settings_import_playlists_desc),
            keywords = listOf("playlist", "import", "m3u", "load", "restore"),
            icon = MaterialSymbolIcon("download"),
            route = SettingsRoutes.PLAYLISTS,
            parentScreen = context.getString(R.string.settings_playlists_title)
        ))
        add(SearchableSettingItem(
            id = "playlists_cleanup_empty",
            title = context.getString(R.string.settings_cleanup_empty_playlists),
            description = context.resources.safeGetQuantityString(R.plurals.settings_cleanup_empty_playlists_desc, 1, 1),
            keywords = listOf("playlist", "cleanup", "empty", "remove", "delete"),
            icon = MaterialSymbolIcon("delete_sweep"),
            route = SettingsRoutes.PLAYLISTS,
            parentScreen = context.getString(R.string.settings_playlists_title)
        ))
        add(SearchableSettingItem(
            id = "library_settings",
            title = context.getString(R.string.settings_library_settings),
            description = context.getString(R.string.settings_library_settings_desc),
            keywords = listOf("library", "settings", "song ratings", "artwork", "album artist", "cover", "blur", "gradient"),
            icon = RhythmIcons.Library,
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_section_library_content)
        ))
        add(SearchableSettingItem(
            id = "library_tab_order",
            title = context.getString(R.string.settings_library_tab_order),
            description = context.getString(R.string.settings_library_tab_order_desc),
            keywords = listOf("library", "tab", "order", "reorder", "visibility", "hide tab", "show tab"),
            icon = MaterialSymbolIcon("reorder"),
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "libraryTabOrder"
        ))
        add(SearchableSettingItem(
            id = "default_library_tab",
            title = context.getString(R.string.settings_default_library_tab),
            description = context.getString(R.string.settings_default_library_tab_desc, context.getString(R.string.settings_default_library_tab_auto)),
            keywords = listOf("library", "default tab", "landing tab", "startup tab", "albums", "songs", "playlists", "artists"),
            icon = MaterialSymbolIcon("tab"),
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings)
        ))
        add(SearchableSettingItem(
            id = "show_library_filter_chips",
            title = context.getString(R.string.settings_show_library_filter_chips),
            description = context.getString(R.string.settings_show_library_filter_chips_desc),
            keywords = listOf("filter chips", "hi-res", "lossless", "dolby", "category", "hide chips", "library style"),
            icon = MaterialSymbolIcon("filter_list"),
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "showLibraryFilterChips"
        ))
        add(SearchableSettingItem(
            id = "show_scrollbar",
            title = context.getString(R.string.settings_show_scrollbar),
            description = context.getString(R.string.settings_show_scrollbar_desc),
            keywords = listOf("scrollbar", "scroll bar", "scroll indicator", "fast scroll", "hide scrollbar"),
            icon = MaterialSymbolIcon("unfold_more"),
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "showScrollbar"
        ))
        add(SearchableSettingItem(
            id = "bottom_nav_icon_only",
            title = context.getString(R.string.settings_bottom_nav_icon_only),
            description = context.getString(R.string.settings_bottom_nav_icon_only_desc),
            keywords = listOf("icon only", "bottom bar", "navigation bar", "hide labels", "compact nav", "floating navigation"),
            icon = MaterialSymbolIcon("label_off"),
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "bottomNavIconOnly"
        ))
        add(SearchableSettingItem(
            id = "song_menu_hide_delete",
            title = context.getString(R.string.settings_song_menu_hide_delete),
            description = context.getString(R.string.settings_song_menu_hide_delete_desc),
            keywords = listOf("song menu", "3-dot", "overflow", "hide delete", "remove delete"),
            icon = MaterialSymbolIcon("delete_outline"),
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "songMenuHideDelete"
        ))
        add(SearchableSettingItem(
            id = "song_menu_hide_blacklist",
            title = context.getString(R.string.settings_song_menu_hide_blacklist),
            description = context.getString(R.string.settings_song_menu_hide_blacklist_desc),
            keywords = listOf("song menu", "3-dot", "overflow", "hide blacklist", "block"),
            icon = RhythmIcons.Block,
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "songMenuHideBlacklist"
        ))
        add(SearchableSettingItem(
            id = "library_combine_discs",
            title = context.getString(R.string.settings_library_combine_discs),
            description = context.getString(R.string.settings_library_combine_discs_desc),
            keywords = listOf("disc", "multi-disc", "combine", "album", "sorting", "track list"),
            icon = RhythmIcons.Album,
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "libraryCombineDiscs"
        ))
        add(SearchableSettingItem(
            id = "show_library_bottom_bar_always",
            title = context.getString(R.string.settings_show_library_bottom_bar_always),
            description = context.getString(R.string.settings_show_library_bottom_bar_always_desc),
            keywords = listOf("bottom bar", "library", "visible", "visibility", "always", "hide", "show"),
            icon = MaterialSymbolIcon("view_agenda"),
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "showLibraryBottomBarAlways"
        ))
        add(SearchableSettingItem(
            id = "unified_library_enabled",
            title = context.getString(R.string.settings_unified_library),
            description = context.getString(R.string.settings_unified_library_desc),
            keywords = listOf("unified", "library", "combine", "merge", "local", "streaming", "go mode", "subsonic", "jellyfin", "labs"),
            icon = MaterialSymbolIcon("layers"),
            route = SettingsRoutes.EXPERIMENTAL_FEATURES,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "unifiedLibraryEnabled"
        ))
        add(SearchableSettingItem(
            id = "auto_fetch_artwork",
            title = context.getString(R.string.librarysettingsscreen_autofetch_artwork),
            description = context.getString(R.string.library_auto_fetch_artwork_desc),
            keywords = listOf("auto fetch", "fetch artwork", "online artwork", "missing cover", "embed artwork", "auto fetch artwork", "track artwork", "startup"),
            icon = MaterialSymbolIcon("cloud_download"),
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "autoFetchArtwork"
        ))
        add(SearchableSettingItem(
            id = "prefer_song_artwork",
            title = context.getString(R.string.settings_ignore_mediastore_covers),
            description = context.getString(R.string.settings_ignore_mediastore_covers_desc),
            keywords = listOf("song art", "album art", "artwork", "cover", "mediastore", "embedded", "prefer song"),
            icon = RhythmIcons.Album,
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "preferSongArtwork"
        ))
        add(SearchableSettingItem(
            id = "artist_artwork_source",
            title = context.getString(R.string.settings_artist_artwork_source),
            description = context.getString(R.string.settings_artist_artwork_source_desc),
            keywords = listOf("artist image", "artist art", "artist photo", "artist cover", "deezer", "local image", "artist.jpg", "band.jpg", "api", "artwork source"),
            icon = MaterialSymbolIcon("portrait"),
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "artistArtworkSource"
        ))

        // Notifications & Services Section
        add(SearchableSettingItem(
            id = "notifications",
            title = context.getString(R.string.settings_notifications),
            description = context.getString(R.string.settings_notifications_desc),
            keywords = listOf("notification", "alert", "media control", "playback notification", "status bar"),
            icon = RhythmIcons.Notifications,
            route = SettingsRoutes.NOTIFICATIONS,
            parentScreen = context.getString(R.string.settings_section_notifications_services)
        ))
        add(SearchableSettingItem(
            id = "api_management",
            title = context.getString(R.string.settings_api_management),
            description = context.getString(R.string.settings_api_management_desc),
            keywords = listOf("api", "spotify", "integration", "services"),
            icon = MaterialSymbolIcon("hub"),
            route = SettingsRoutes.API_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_section_notifications_services)
        ))
        add(SearchableSettingItem(
            id = "integrations_master",
            title = context.getString(R.string.settings_api_management),
            description = context.getString(R.string.settings_api_management_desc),
            keywords = listOf("enable integrations", "disable integrations", "master switch", "services", "online"),
            icon = MaterialSymbolIcon("hub"),
            route = SettingsRoutes.API_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_api_management),
            settingKey = "integrationsEnabled"
        ))
        add(SearchableSettingItem(
            id = "api_deezer",
            title = context.getString(R.string.onboarding_integration_deezer),
            description = context.getString(R.string.settings_search_api_deezer_desc),
            keywords = listOf("deezer", "api", "integration", "artwork", "artist images", "online"),
            icon = MaterialSymbolIcon("cloud"),
            route = SettingsRoutes.API_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_api_management),
            settingKey = "deezerApiEnabled"
        ))
        add(SearchableSettingItem(
            id = "api_lrclib",
            title = context.getString(R.string.onboarding_integration_lrclib),
            description = context.getString(R.string.settings_search_api_lrclib_desc),
            keywords = listOf("lrclib", "api", "lyrics", "synced", "lrc"),
            icon = MaterialSymbolIcon("lyrics"),
            route = SettingsRoutes.API_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_api_management),
            settingKey = "lrcLibApiEnabled"
        ))
        add(SearchableSettingItem(
            id = "api_betterlyrics",
            title = context.getString(R.string.onboarding_integration_betterlyrics),
            description = context.getString(R.string.api_betterlyrics_desc),
            keywords = listOf("betterlyrics", "api", "lyrics", "word-by-word", "karaoke", "synced"),
            icon = MaterialSymbolIcon("lyrics"),
            route = SettingsRoutes.API_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_api_management),
            settingKey = "betterLyricsApiEnabled"
        ))
        add(SearchableSettingItem(
            id = "api_lyrically",
            title = context.getString(R.string.apimanagementsettingsscreen_lyrically),
            description = context.getString(R.string.settings_search_api_lyrically_desc),
            keywords = listOf("lyrically", "api", "lyrics", "online", "fetch"),
            icon = MaterialSymbolIcon("lyrics"),
            route = SettingsRoutes.API_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_api_management),
            settingKey = "lyricallyApiEnabled"
        ))
        add(SearchableSettingItem(
            id = "api_apple_canvas",
            title = context.getString(R.string.api_apple_motion_canvas),
            description = context.getString(R.string.api_apple_motion_canvas_desc, context.getString(R.string.api_apple_canvas_wifi)),
            keywords = listOf("apple music", "canvas", "motion canvas", "animated artwork", "video artwork", "album art"),
            icon = MaterialSymbolIcon("motion_photos_on"),
            route = SettingsRoutes.API_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_api_management),
            settingKey = "appleCanvasEnabled"
        ))
        add(SearchableSettingItem(
            id = "api_ytmusic",
            title = context.getString(R.string.onboarding_integration_ytmusic),
            description = context.getString(R.string.settings_search_api_ytmusic_desc),
            keywords = listOf("youtube music", "ytmusic", "api", "search", "integration"),
            icon = MaterialSymbolIcon("music_video"),
            route = SettingsRoutes.API_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_api_management),
            settingKey = "yTMusicApiEnabled"
        ))
        add(SearchableSettingItem(
            id = "api_wikipedia",
            title = context.getString(R.string.onboarding_integration_wikipedia),
            description = context.getString(R.string.onboarding_integration_wikipedia_desc),
            keywords = listOf("wikipedia", "api", "artist info", "biography", "online"),
            icon = MaterialSymbolIcon("public"),
            route = SettingsRoutes.API_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_api_management),
            settingKey = "wikipediaApiEnabled"
        ))
        add(SearchableSettingItem(
            id = "api_github",
            title = context.getString(R.string.apimanagementsettingsscreen_github),
            description = context.getString(R.string.api_github_desc),
            keywords = listOf("github", "api", "releases", "integration", "source"),
            icon = MaterialSymbolIcon("code"),
            route = SettingsRoutes.API_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_api_management)
        ))
        add(SearchableSettingItem(
            id = "api_app_updates",
            title = context.getString(R.string.apimanagementsettingsscreen_app_updates_and_release),
            description = context.getString(R.string.api_app_updates_desc),
            keywords = listOf("updates", "release", "app updates", "changelog", "version"),
            icon = MaterialSymbolIcon("system_update"),
            route = SettingsRoutes.API_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_api_management)
        ))
        
        // Data & Storage Section
        add(SearchableSettingItem(
            id = "cache_management",
            title = context.getString(R.string.settings_cache_management_title),
            description = context.getString(R.string.settings_cache_management_desc),
            keywords = listOf("cache", "storage", "clear", "delete", "memory", "disk space", "images", "album art"),
            icon = RhythmIcons.Storage,
            route = SettingsRoutes.CACHE_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_section_storage_data)
        ))
        add(SearchableSettingItem(
            id = "artwork_cache_size",
            title = context.getString(R.string.settings_artwork_cache_size),
            description = context.getString(R.string.cache_current_status),
            keywords = listOf("artwork cache", "embedded art", "song art cache", "cache size", "album art files", "image cache", "trim artwork cache", "clear all cache"),
            icon = RhythmIcons.Storage,
            route = SettingsRoutes.CACHE_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_cache_management_title)
        ))
        add(SearchableSettingItem(
            id = "cache_max_size",
            title = context.getString(R.string.cache_max_size),
            description = context.getString(R.string.settings_cache_max_size_desc),
            keywords = listOf("cache", "max size", "limit", "storage", "mb", "gb"),
            icon = MaterialSymbolIcon("sd_storage"),
            route = SettingsRoutes.CACHE_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_cache_management_title),
            settingKey = "maxCacheSize"
        ))
        add(SearchableSettingItem(
            id = "cache_auto_trim",
            title = context.getString(R.string.cache_auto_trim),
            description = context.getString(R.string.cache_auto_trim_desc),
            keywords = listOf("cache", "auto trim", "automatic", "cleanup", "free space"),
            icon = MaterialSymbolIcon("auto_delete"),
            route = SettingsRoutes.CACHE_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_cache_management_title)
        ))
        add(SearchableSettingItem(
            id = "cache_clear_all",
            title = context.getString(R.string.settings_clear_all_cache),
            description = context.getString(R.string.settings_clear_all_cache_desc),
            keywords = listOf("clear", "cache", "delete", "free space", "wipe"),
            icon = MaterialSymbolIcon("delete_sweep"),
            route = SettingsRoutes.CACHE_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_cache_management_title)
        ))
        add(SearchableSettingItem(
            id = "cache_clear_lyrics",
            title = context.getString(R.string.settings_clear_lyrics_cache),
            description = context.getString(R.string.settings_clear_lyrics_cache_desc),
            keywords = listOf("clear", "lyrics cache", "delete", "cached lyrics"),
            icon = MaterialSymbolIcon("lyrics"),
            route = SettingsRoutes.CACHE_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_cache_management_title)
        ))
        add(SearchableSettingItem(
            id = "cache_rebuild_storage",
            title = context.getString(R.string.settings_storage_rebuild_room),
            description = context.getString(R.string.settings_storage_rebuild_room_desc),
            keywords = listOf("rebuild", "storage", "database", "room", "recreate", "fix"),
            icon = MaterialSymbolIcon("dns"),
            route = SettingsRoutes.CACHE_MANAGEMENT,
            parentScreen = context.getString(R.string.settings_cache_management_title)
        ))
        add(SearchableSettingItem(
            id = "backup_restore",
            title = context.getString(R.string.settings_backup_restore_title),
            description = context.getString(R.string.settings_backup_restore_desc),
            keywords = listOf("backup", "restore", "export", "import", "settings", "playlists", "data"),
            icon = MaterialSymbolIcon("backup"),
            route = SettingsRoutes.BACKUP_RESTORE,
            parentScreen = context.getString(R.string.settings_section_storage_data)
        ))
        add(SearchableSettingItem(
            id = "backup_create",
            title = context.getString(R.string.settings_create_backup),
            description = context.getString(R.string.settings_create_backup_desc),
            keywords = listOf("backup", "create", "save", "export", "snapshot"),
            icon = MaterialSymbolIcon("backup"),
            route = SettingsRoutes.BACKUP_RESTORE,
            parentScreen = context.getString(R.string.settings_backup_restore_title)
        ))
        add(SearchableSettingItem(
            id = "backup_restore_clipboard",
            title = context.getString(R.string.settings_restore_clipboard),
            description = context.getString(R.string.settings_restore_clipboard_desc),
            keywords = listOf("restore", "clipboard", "paste", "import", "recover"),
            icon = MaterialSymbolIcon("content_paste"),
            route = SettingsRoutes.BACKUP_RESTORE,
            parentScreen = context.getString(R.string.settings_backup_restore_title)
        ))
        add(SearchableSettingItem(
            id = "backup_restore_file",
            title = context.getString(R.string.settings_restore_file),
            description = context.getString(R.string.settings_restore_file_desc),
            keywords = listOf("restore", "file", "open", "import", "recover"),
            icon = MaterialSymbolIcon("file_open"),
            route = SettingsRoutes.BACKUP_RESTORE,
            parentScreen = context.getString(R.string.settings_backup_restore_title)
        ))
        add(SearchableSettingItem(
            id = "backup_auto_backup",
            title = context.getString(R.string.settings_auto_backup),
            description = context.getString(R.string.settings_auto_backup_desc),
            keywords = listOf("auto backup", "automatic", "schedule", "periodic"),
            icon = MaterialSymbolIcon("autorenew"),
            route = SettingsRoutes.BACKUP_RESTORE,
            parentScreen = context.getString(R.string.settings_backup_restore_title),
            settingKey = "autoBackupEnabled"
        ))
        add(SearchableSettingItem(
            id = "rhythm_stats",
            title = context.getString(R.string.settings_rhythm_stats),
            description = context.getString(R.string.settings_rhythm_stats_desc),
            keywords = listOf("stats", "statistics", "listening", "history", "play count", "most played", "analytics"),
            icon = MaterialSymbolIcon("auto_graph"),
            route = SettingsRoutes.RHYTHM_STATS,
            parentScreen = context.getString(R.string.settings_section_storage_data)
        ))
        add(SearchableSettingItem(
            id = "rhythm_guard",
            title = context.getString(R.string.settings_rhythm_guard),
            description = context.getString(R.string.settings_rhythm_guard_list_desc),
            keywords = listOf("aura", "ear health", "hearing", "safe listening", "auto mode", "manual mode", "volume warning"),
            icon = RhythmIcons.Security,
            route = SettingsRoutes.RHYTHM_GUARD,
            parentScreen = context.getString(R.string.settings_section_storage_data)
        ))
        add(SearchableSettingItem(
            id = "rhythm_guard_mode",
            title = context.getString(R.string.settings_rhythm_guard_mode_title),
            description = context.getString(R.string.settings_rhythm_guard_mode_desc),
            keywords = listOf("auto", "manual", "off", "mode", "listening health mode"),
            icon = RhythmIcons.Security,
            route = SettingsRoutes.RHYTHM_GUARD,
            parentScreen = context.getString(R.string.settings_rhythm_guard),
            settingKey = "rhythmGuardMode"
        ))
        add(SearchableSettingItem(
            id = "rhythm_guard_enable",
            title = context.getString(R.string.settings_rhythm_guard_enable_search_title),
            description = context.getString(R.string.settings_rhythm_guard_enable_search_desc),
            keywords = listOf("enable", "disable", "on", "off", "protection switch", "guard toggle"),
            icon = RhythmIcons.Security,
            route = SettingsRoutes.RHYTHM_GUARD,
            parentScreen = context.getString(R.string.settings_rhythm_guard),
            settingKey = "rhythmGuardMode"
        ))
        add(SearchableSettingItem(
            id = "rhythm_guard_age",
            title = context.getString(R.string.settings_rhythm_guard_age_search_title),
            description = context.getString(R.string.settings_rhythm_guard_age_search_desc),
            keywords = listOf("age", "hearing profile", "safe volume", "daily limit", "ear health"),
            icon = RhythmIcons.Artist,
            route = SettingsRoutes.RHYTHM_GUARD,
            parentScreen = context.getString(R.string.settings_rhythm_guard),
            settingKey = "rhythmGuardAge"
        ))
        add(SearchableSettingItem(
            id = "rhythm_guard_manual_warnings",
            title = context.getString(R.string.settings_rhythm_guard_manual_warning_toggle),
            description = context.getString(R.string.settings_rhythm_guard_manual_warning_toggle_desc),
            keywords = listOf("warning", "manual", "volume warning", "risk warning", "health warning"),
            icon = RhythmIcons.Warning,
            route = SettingsRoutes.RHYTHM_GUARD,
            parentScreen = context.getString(R.string.settings_rhythm_guard),
            settingKey = "rhythmGuardManualWarningsEnabled"
        ))
        add(SearchableSettingItem(
            id = "rhythm_guard_threshold",
            title = context.getString(R.string.settings_rhythm_guard_manual_threshold_search_title),
            description = context.getString(R.string.settings_rhythm_guard_manual_threshold_search_desc),
            keywords = listOf("threshold", "safe volume", "manual threshold", "volume limit", "ear safety"),
            icon = MaterialSymbolIcon("graphic_eq"),
            route = SettingsRoutes.RHYTHM_GUARD,
            parentScreen = context.getString(R.string.settings_rhythm_guard),
            settingKey = "rhythmGuardManualVolumeThreshold"
        ))
        add(SearchableSettingItem(
            id = "rhythm_guard_alert_threshold",
            title = context.getString(R.string.settings_rhythm_guard_alert_threshold_search_title),
            description = context.getString(R.string.settings_rhythm_guard_alert_threshold_search_desc),
            keywords = listOf("exposure", "alert threshold", "daily limit", "minutes", "safety alert"),
            icon = MaterialSymbolIcon("timer"),
            route = SettingsRoutes.RHYTHM_GUARD,
            parentScreen = context.getString(R.string.settings_rhythm_guard),
            settingKey = "rhythmGuardAlertThresholdMinutes"
        ))
        add(SearchableSettingItem(
            id = "rhythm_guard_warning_timeout",
            title = context.getString(R.string.settings_rhythm_guard_warning_timeout_search_title),
            description = context.getString(R.string.settings_rhythm_guard_warning_timeout_search_desc),
            keywords = listOf("cooldown", "alert timeout", "repeat warning", "warning interval"),
            icon = RhythmIcons.AccessTime,
            route = SettingsRoutes.RHYTHM_GUARD,
            parentScreen = context.getString(R.string.settings_rhythm_guard),
            settingKey = "rhythmGuardWarningTimeoutMinutes"
        ))
        add(SearchableSettingItem(
            id = "rhythm_guard_post_timeout_cooldown",
            title = context.getString(R.string.settings_rhythm_guard_post_timeout_cooldown_search_title),
            description = context.getString(R.string.settings_rhythm_guard_post_timeout_cooldown_search_desc),
            keywords = listOf("post-timeout", "recovery cooldown", "timeout cooldown", "break cooldown"),
            icon = RhythmIcons.AccessTime,
            route = SettingsRoutes.RHYTHM_GUARD,
            parentScreen = context.getString(R.string.settings_rhythm_guard),
            settingKey = "rhythmGuardPostTimeoutCooldownMinutes"
        ))
        add(SearchableSettingItem(
            id = "rhythm_guard_protection_presets",
            title = context.getString(R.string.settings_rhythm_guard_protection_presets_search_title),
            description = context.getString(R.string.settings_rhythm_guard_protection_presets_search_desc),
            keywords = listOf("preset", "strict", "balanced", "gentle", "quick setup", "guard profile"),
            icon = RhythmIcons.Security,
            route = SettingsRoutes.RHYTHM_GUARD,
            parentScreen = context.getString(R.string.settings_rhythm_guard),
            settingKey = "rhythmGuardProtectionPreset"
        ))
        add(SearchableSettingItem(
            id = "rhythm_guard_break_resume",
            title = context.getString(R.string.settings_rhythm_guard_break_resume_search_title),
            description = context.getString(R.string.settings_rhythm_guard_break_resume_search_desc),
            keywords = listOf("break", "resume", "timeout length", "scheduled break", "pause duration"),
            icon = RhythmIcons.AccessTime,
            route = SettingsRoutes.RHYTHM_GUARD,
            parentScreen = context.getString(R.string.settings_rhythm_guard),
            settingKey = "rhythmGuardBreakResumeMinutes"
        ))
        add(SearchableSettingItem(
            id = "rhythm_guard_zero_volume",
            title = context.getString(R.string.settings_stop_playback_on_zero_volume),
            description = context.getString(R.string.settings_stop_playback_on_zero_volume_desc),
            keywords = listOf("zero volume", "pause on zero", "mute protection", "auto pause"),
            icon = RhythmIcons.Stop,
            route = SettingsRoutes.RHYTHM_GUARD,
            parentScreen = context.getString(R.string.settings_rhythm_guard),
            settingKey = "stopPlaybackOnZeroVolume"
        ))
        add(SearchableSettingItem(
            id = "rhythm_guard_speaker_limit",
            title = context.getString(R.string.settings_rhythm_guard_device_controls_speaker_limit_title),
            description = context.getString(R.string.settings_rhythm_guard_device_controls_speaker_limit_desc),
            keywords = listOf("speaker limit", "speaker volume", "speaker", "volume limit", "hearing safety"),
            icon = RhythmIcons.Speaker,
            route = SettingsRoutes.RHYTHM_GUARD,
            parentScreen = context.getString(R.string.settings_rhythm_guard),
            settingKey = "rhythmGuardApplyVolumeLimitOnSpeaker"
        ))
        
        // Updates & Info Section
        add(SearchableSettingItem(
            id = "updates",
            title = context.getString(R.string.settings_updates_title),
            description = context.getString(R.string.settings_updates_desc),
            keywords = listOf("update", "check update", "new version", "download", "changelog", "auto update"),
            icon = RhythmIcons.Update,
            route = SettingsRoutes.UPDATES,
            parentScreen = context.getString(R.string.settings_section_updates_info),
            settingKey = "updatesEnabled"
        ))
        add(SearchableSettingItem(
            id = "updates_interval",
            title = context.getString(R.string.updates_check_interval_title),
            description = context.getString(R.string.onboarding_check_interval_desc),
            keywords = listOf("update interval", "check frequency", "hourly", "daily", "weekly", "polling schedule"),
            icon = RhythmIcons.AccessTime,
            route = SettingsRoutes.UPDATES,
            parentScreen = context.getString(R.string.settings_updates_title),
            settingKey = "updateCheckIntervalHours"
        ))
        add(SearchableSettingItem(
            id = "updates_channel",
            title = context.getString(R.string.updates_channel_title),
            description = context.getString(R.string.updates_channel_desc),
            keywords = listOf("update channel", "stable", "beta", "nightly", "release channel"),
            icon = MaterialSymbolIcon("autorenew"),
            route = SettingsRoutes.UPDATES,
            parentScreen = context.getString(R.string.settings_updates_title),
            settingKey = "updateChannel"
        ))
        add(SearchableSettingItem(
            id = "updates_enable",
            title = context.getString(R.string.updates_enable_updates),
            description = context.getString(R.string.settings_updates_enable_desc),
            keywords = listOf("update", "enable", "disable", "toggle", "switch"),
            icon = RhythmIcons.Update,
            route = SettingsRoutes.UPDATES,
            parentScreen = context.getString(R.string.settings_updates_title),
            settingKey = "updatesEnabled"
        ))
        add(SearchableSettingItem(
            id = "updates_auto_check",
            title = context.getString(R.string.updates_enable_auto_check),
            description = context.getString(R.string.settings_updates_auto_check_desc),
            keywords = listOf("update", "auto check", "automatic", "background"),
            icon = MaterialSymbolIcon("sync"),
            route = SettingsRoutes.UPDATES,
            parentScreen = context.getString(R.string.settings_updates_title),
            settingKey = "autoCheckForUpdates"
        ))
        add(SearchableSettingItem(
            id = "updates_manual_check",
            title = context.getString(R.string.updates_manual_check),
            description = context.getString(R.string.settings_updates_manual_check_desc),
            keywords = listOf("update", "check now", "manual", "refresh"),
            icon = MaterialSymbolIcon("refresh"),
            route = SettingsRoutes.UPDATES,
            parentScreen = context.getString(R.string.settings_updates_title)
        ))
        add(SearchableSettingItem(
            id = "updates_source",
            title = context.getString(R.string.updates_source_title),
            description = context.getString(R.string.updates_source_desc),
            keywords = listOf("update source", "github", "fdroid", "installed", "apk", "download source"),
            icon = MaterialSymbolIcon("cloud_download"),
            route = SettingsRoutes.UPDATES,
            parentScreen = context.getString(R.string.settings_updates_title),
            settingKey = "updateSource"
        ))
        add(SearchableSettingItem(
            id = "about",
            title = context.getString(R.string.settings_about_title),
            description = context.getString(R.string.settings_about_desc),
            keywords = listOf("about", "version", "app info", "credits", "developer", "github", "license"),
            icon = RhythmIcons.Info,
            route = SettingsRoutes.ABOUT,
            parentScreen = context.getString(R.string.settings_section_updates_info)
        ))
        add(SearchableSettingItem(
            id = "native_capabilities",
            title = context.getString(R.string.settings_category_native_capabilities_title),
            description = context.getString(R.string.settings_category_native_capabilities_desc),
            keywords = listOf("native", "device", "hardware", "capabilities", "dac", "sample rate", "buffer", "hal", "hifi", "pro audio", "cpu", "ram", "soc"),
            icon = MaterialSymbolIcon("perm_device_information", filled = true),
            route = SettingsRoutes.NATIVE_CAPABILITIES,
            parentScreen = context.getString(R.string.settings_about_title)
        ))
        add(SearchableSettingItem(
            id = "external_capabilities",
            title = context.getString(R.string.settings_category_external_capabilities_title),
            description = context.getString(R.string.settings_category_external_capabilities_desc),
            keywords = listOf("external", "audio engine", "decoder", "codec", "software", "mediacodec", "exoplayer", "pcm float", "flac", "opus", "aac"),
            icon = MaterialSymbolIcon("graphic_eq", filled = true),
            route = SettingsRoutes.EXTERNAL_CAPABILITIES,
            parentScreen = context.getString(R.string.settings_about_title)
        ))
        add(SearchableSettingItem(
            id = "decoder_extensions",
            title = context.getString(R.string.settings_category_decoder_extensions_title),
            description = context.getString(R.string.settings_category_decoder_extensions_desc),
            keywords = listOf("decoder extensions", "fallback engines", "ffmpeg", "midi", "dolby", "atmos", "ac4", "ac3", "eac3", "alac", "wma", "truehd", "dts", "exoplayer"),
            icon = MaterialSymbolIcon("extension", filled = true),
            route = SettingsRoutes.DECODER_EXTENSIONS,
            parentScreen = context.getString(R.string.settings_about_title)
        ))
        
        // Advanced Section
        add(SearchableSettingItem(
            id = "crash_log_history",
            title = context.getString(R.string.settings_crash_log_history),
            description = context.getString(R.string.settings_crash_log_history_desc),
            keywords = listOf("crash", "log", "error", "bug", "debug", "report", "history"),
            icon = RhythmIcons.BugReport,
            route = SettingsRoutes.CRASH_LOG_HISTORY,
            parentScreen = context.getString(R.string.settings_section_advanced)
        ))
        add(SearchableSettingItem(
            id = "labs",
            title = context.getString(R.string.settings_labs),
            description = context.getString(R.string.settings_labs_desc),
            keywords = listOf("labs", "experimental", "beta", "testing", "new features", "developer", "debug", "advanced"),
            icon = MaterialSymbolIcon("science"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_section_advanced)
        ))
        add(SearchableSettingItem(
            id = "experimental_go_mode",
            title = context.getString(R.string.exp_go_mode),
            description = context.getString(R.string.exp_go_mode_desc),
            keywords = listOf("go mode", "rhythm go", "streaming mode", "streaming navigation", "integration"),
            icon = MaterialSymbolIcon("cloud_queue"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs)
        ))
        add(SearchableSettingItem(
            id = "go_preferred_service",
            title = context.getString(R.string.streaming_settings_preferred_service),
            description = context.getString(R.string.streaming_settings_service_sheet_desc),
            keywords = listOf("preferred service", "subsonic", "jellyfin", "streaming provider", "go settings"),
            icon = MaterialSymbolIcon("cloud_queue"),
            route = SettingsRoutes.GO_SETTINGS,
            parentScreen = context.getString(R.string.exp_go_mode)
        ))
        add(SearchableSettingItem(
            id = "go_streaming_quality",
            title = context.getString(R.string.streaming_settings_quality),
            description = context.getString(R.string.streaming_settings_quality_sheet_desc),
            keywords = listOf("streaming quality", "bitrate", "audio quality", "go settings", "data usage"),
            icon = MaterialSymbolIcon("speed"),
            route = SettingsRoutes.GO_SETTINGS,
            parentScreen = context.getString(R.string.exp_go_mode)
        ))
        add(SearchableSettingItem(
            id = "go_cellular_streaming",
            title = context.getString(R.string.exp_cellular_streaming),
            description = context.getString(R.string.gosettingsscreen_enable_streaming_over_mobile),
            keywords = listOf("cellular", "mobile data", "streaming over cellular", "mobile network", "data usage", "go settings"),
            icon = MaterialSymbolIcon("signal_cellular_alt"),
            route = SettingsRoutes.GO_SETTINGS,
            parentScreen = context.getString(R.string.exp_go_mode)
        ))
        
        // ======================== THEME CUSTOMIZATION SCREEN ========================
        add(SearchableSettingItem(
            id = "theme_follow_system",
            title = context.getString(R.string.settings_theme_follow_system),
            description = context.getString(R.string.settings_theme_follow_system_desc),
            keywords = listOf("system theme", "auto", "automatic", "follow system", "dark light"),
            icon = RhythmIcons.Settings,
            route = SettingsRoutes.THEME_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_theme_customization)
        ))
        add(SearchableSettingItem(
            id = "theme_dark_mode",
            title = context.getString(R.string.settings_theme_dark_mode),
            description = context.getString(R.string.settings_theme_dark_mode_desc),
            keywords = listOf("dark mode", "dark theme", "night mode", "black theme"),
            icon = RhythmIcons.DarkMode,
            route = SettingsRoutes.THEME_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_theme_customization),
            settingKey = "darkMode"
        ))
        add(SearchableSettingItem(
            id = "theme_amoled_theme",
            title = context.getString(R.string.settings_amoled_theme),
            description = context.getString(R.string.settings_amoled_theme_desc),
            keywords = listOf("amoled", "pure black", "pitch black", "oled", "battery saver", "dark mode"),
            icon = RhythmIcons.DarkMode,
            route = SettingsRoutes.THEME_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_theme_customization),
            settingKey = "amoledTheme"
        ))
        add(SearchableSettingItem(
            id = "theme_color_source",
            title = context.getString(R.string.settings_theme_color_source),
            description = context.getString(R.string.settings_theme_color_source_desc),
            keywords = listOf("color source", "album art colors", "monet", "material you", "dynamic colors", "custom colors", "palette"),
            icon = MaterialSymbolIcon("colorize"),
            route = SettingsRoutes.THEME_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_theme_customization)
        ))
        add(SearchableSettingItem(
            id = "theme_expressive_colors",
            title = context.getString(R.string.settings_expressive_colors),
            description = context.getString(R.string.settings_expressive_colors_desc),
            keywords = listOf("expressive", "expressive color palette", "expressive colors", "elevation", "containers", "contrast", "surface", "tonal depth", "cards"),
            icon = MaterialSymbolIcon("layers"),
            route = SettingsRoutes.THEME_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_theme_customization),
            settingKey = "expressiveColors"
        ))
        add(SearchableSettingItem(
            id = "theme_intensity",
            title = context.getString(R.string.settings_theme_intensity),
            description = context.getString(R.string.settings_theme_intensity_desc),
            keywords = listOf("intensity", "theme intensity", "vivid", "medium", "standard", "contrast", "saturation", "vibrancy", "monet contrast"),
            icon = MaterialSymbolIcon("tune"),
            route = SettingsRoutes.THEME_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_theme_customization),
            settingKey = "themeIntensity"
        ))
        add(SearchableSettingItem(
            id = "theme_color_schemes",
            title = context.getString(R.string.settings_theme_color_schemes),
            description = context.getString(R.string.settings_theme_color_schemes_desc),
            keywords = listOf("color scheme", "palette", "preset", "default purple", "warm sunset", "cool ocean", "forest green", "rose pink"),
            icon = MaterialSymbolIcon("palette"),
            route = SettingsRoutes.THEME_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_theme_customization)
        ))
        add(SearchableSettingItem(
            id = "theme_font_source",
            title = context.getString(R.string.settings_theme_font_source),
            description = context.getString(R.string.settings_theme_font_source_desc),
            keywords = listOf("font", "typography", "text style", "font family", "custom font"),
            icon = MaterialSymbolIcon("text_fields"),
            route = SettingsRoutes.THEME_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_theme_customization)
        ))
        add(SearchableSettingItem(
            id = "theme_import_font",
            title = context.getString(R.string.settings_theme_import_font),
            description = context.getString(R.string.settings_theme_import_font_desc),
            keywords = listOf("import font", "custom font", "ttf", "otf", "font file"),
            icon = MaterialSymbolIcon("file_upload"),
            route = SettingsRoutes.THEME_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_theme_customization)
        ))
        add(SearchableSettingItem(
            id = "theme_font_selection",
            title = context.getString(R.string.settings_font_selection),
            description = context.getString(R.string.settings_font_selection_desc),
            keywords = listOf("font", "choose font", "font family", "typography", "custom font", "system font"),
            icon = MaterialSymbolIcon("text_fields"),
            route = SettingsRoutes.THEME_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_theme_customization),
            settingKey = "customFont"
        ))
        add(SearchableSettingItem(
            id = "theme_floating_navigation",
            title = context.getString(R.string.settings_floating_navigation),
            description = context.getString(R.string.settings_floating_navigation_desc),
            keywords = listOf("floating", "docked", "navigation", "navigation bar", "bottom bar", "rail", "dock", "float"),
            icon = MaterialSymbolIcon("dock_to_left"),
            route = SettingsRoutes.THEME_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_theme_customization),
            settingKey = "floatingNavigationBar"
        ))
        add(SearchableSettingItem(
            id = "theme_search_left",
            title = context.getString(R.string.settings_floating_nav_search_left),
            description = context.getString(R.string.settings_floating_nav_search_left_desc),
            keywords = listOf("search", "left", "right", "navigation", "bottom bar"),
            icon = MaterialSymbolIcon("dock_to_right"),
            route = SettingsRoutes.THEME_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_theme_customization),
            settingKey = "floatingNavSearchLeft"
        ))
        
        // ======================== PLAYER CUSTOMIZATION SCREEN ========================
        add(SearchableSettingItem(
            id = "material_controls_order",
            title = context.getString(R.string.settings_material_controls_order),
            description = context.getString(R.string.settings_material_controls_order_desc),
            keywords = listOf("controls", "bar controls", "device", "queue", "lyrics", "more", "order", "reorder", "material"),
            icon = MaterialSymbolIcon("reorder"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization)
        ))
        add(SearchableSettingItem(
            id = "material_move_controls_up",
            title = context.getString(R.string.settings_material_move_controls_up),
            description = context.getString(R.string.settings_material_move_controls_up_desc),
            keywords = listOf("move controls up", "top controls", "bottom controls", "bar position", "material", "layout"),
            icon = MaterialSymbolIcon("vertical_align_top"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization),
            settingKey = "materialMoveControlsUp"
        ))
        add(SearchableSettingItem(
            id = "material_auto_hide_lyrics",
            title = context.getString(R.string.settings_material_auto_hide_lyrics),
            description = context.getString(R.string.settings_material_auto_hide_lyrics_desc),
            keywords = listOf("lyrics", "auto hide", "focus mode", "immersive", "hide controls", "material", "progress"),
            icon = MaterialSymbolIcon("visibility_off"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization),
            settingKey = "materialAutoHideLyricsControls"
        ))
        add(SearchableSettingItem(
            id = "material_ambient_backdrop",
            title = context.getString(R.string.player_background_style_ambient_rhythm_title),
            description = context.getString(R.string.player_material_background_style_desc),
            keywords = listOf("rhythm", "material", "background", "ambient", "default", "blur", "player background"),
            icon = MaterialSymbolIcon("blur_on"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization),
            settingKey = "materialAmbientBackdropEnabled"
        ))
        add(SearchableSettingItem(
            id = "lyrics_show_translation",
            title = context.getString(R.string.settings_lyrics_show_translation),
            description = context.getString(R.string.settings_lyrics_show_translation_desc),
            keywords = listOf("lyrics", "translation", "translate", "multi-language", "subtitle"),
            icon = RhythmIcons.Info,
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "showLyricsTranslation"
        ))
        add(SearchableSettingItem(
            id = "lyrics_show_romanization",
            title = context.getString(R.string.settings_lyrics_show_romanization),
            description = context.getString(R.string.settings_lyrics_show_romanization_desc),
            keywords = listOf("lyrics", "romanization", "romaji", "pinyin", "transliteration"),
            icon = MaterialSymbolIcon("text_fields"),
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "showLyricsRomanization"
        ))
        add(SearchableSettingItem(
            id = "keep_screen_on_lyrics",
            title = context.getString(R.string.settings_keep_screen_on_lyrics),
            description = context.getString(R.string.settings_keep_screen_on_lyrics_desc),
            keywords = listOf("screen", "awake", "wake", "lyrics", "screen on", "display", "timeout", "dim"),
            icon = RhythmIcons.Visibility,
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "keepScreenOnLyrics"
        ))
        add(SearchableSettingItem(
            id = "embed_lyrics_in_file",
            title = context.getString(R.string.settings_embed_lyrics_in_file),
            description = context.getString(R.string.settings_embed_lyrics_in_file_desc),
            keywords = listOf("embed", "lyrics", "file", "metadata", "write", "save", "tag", "id3"),
            icon = RhythmIcons.MusicNote,
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source)
        ))
        add(SearchableSettingItem(
            id = "lyrics_alignment",
            title = context.getString(R.string.settings_lyrics_alignment),
            description = context.getString(R.string.settings_lyrics_alignment_desc),
            keywords = listOf("lyrics", "alignment", "left", "center", "right", "text position"),
            icon = MaterialSymbolIcon("format_align_center"),
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "playerLyricsAlignment"
        ))
        add(SearchableSettingItem(
            id = "translation_auto_word",
            title = context.getString(R.string.lyrics_settings_auto_word_sync),
            description = context.getString(R.string.lyrics_settings_auto_word_sync_desc),
            keywords = listOf("lyrics", "word sync", "auto word", "word by word", "karaoke", "sync", "timing"),
            icon = MaterialSymbolIcon("lyrics"),
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "translation_auto_word"
        ))
        add(SearchableSettingItem(
            id = "lyrics_text_size",
            title = context.getString(R.string.settings_lyrics_text_size),
            description = context.getString(R.string.lyrics_settings_size_percentage),
            keywords = listOf("lyrics", "text size", "font size", "percentage", "bigger", "smaller"),
            icon = MaterialSymbolIcon("format_size"),
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "playerLyricsTextSize"
        ))
        add(SearchableSettingItem(
            id = "lyrics_bold_text",
            title = context.getString(R.string.lyrics_settings_bold_text),
            description = context.getString(R.string.lyrics_settings_bold_text_desc),
            keywords = listOf("lyrics", "bold", "text", "weight", "font"),
            icon = MaterialSymbolIcon("format_bold"),
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "lyricBold"
        ))
        add(SearchableSettingItem(
            id = "lyrics_trim",
            title = context.getString(R.string.lyrics_settings_trim_lyrics),
            description = context.getString(R.string.lyrics_settings_trim_lyrics_desc),
            keywords = listOf("lyrics", "trim", "clean", "white space", "gaps"),
            icon = MaterialSymbolIcon("content_cut"),
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "trimLyrics"
        ))
        add(SearchableSettingItem(
            id = "lyrics_disable_animations",
            title = context.getString(R.string.lyrics_settings_disable_animations),
            description = context.getString(R.string.lyrics_settings_disable_animations_desc),
            keywords = listOf("lyrics", "animations", "disable", "smooth", "transitions"),
            icon = MaterialSymbolIcon("animation"),
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "lyricNoAnimation"
        ))
        add(SearchableSettingItem(
            id = "lyrics_autohide_controls",
            title = context.getString(R.string.lyrics_settings_autohide_controls),
            description = context.getString(R.string.lyrics_settings_autohide_controls_desc),
            keywords = listOf("lyrics", "auto hide", "controls", "immersive", "fullscreen"),
            icon = MaterialSymbolIcon("visibility_off"),
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "autoHideLyricsControls"
        ))
        add(SearchableSettingItem(
            id = "lyrics_background_artwork",
            title = context.getString(R.string.settings_show_lyrics_background_artwork),
            description = context.getString(R.string.settings_show_lyrics_background_artwork_desc),
            keywords = listOf("lyrics", "background", "artwork", "blur", "ambient"),
            icon = MaterialSymbolIcon("wallpaper"),
            route = SettingsRoutes.LYRICS,
            parentScreen = context.getString(R.string.settings_lyrics_source),
            settingKey = "showLyricsBackgroundArtwork"
        ))
        add(SearchableSettingItem(
            id = "lossless_artwork",
            title = context.getString(R.string.settings_lossless_artwork),
            description = context.getString(R.string.settings_lossless_artwork_desc),
            keywords = listOf("lossless", "artwork", "png", "quality", "album art", "image", "uncompressed", "high quality"),
            icon = RhythmIcons.MusicNote,
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "losslessArtwork"
        ))
        add(SearchableSettingItem(
            id = "player_gradient",
            title = context.getString(R.string.settings_player_gradient),
            description = context.getString(R.string.settings_player_gradient_desc),
            keywords = listOf("gradient", "overlay", "artwork gradient", "background"),
            icon = MaterialSymbolIcon("gradient"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization)
        ))
        add(SearchableSettingItem(
            id = "player_seek_buttons",
            title = context.getString(R.string.settings_player_seek_buttons),
            description = context.getString(R.string.settings_player_seek_buttons_desc),
            keywords = listOf("seek", "skip", "forward", "backward", "5 seconds", "10 seconds", "15 seconds", "30 seconds", "rewind"),
            icon = RhythmIcons.Forward10,
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization)
        ))
        add(SearchableSettingItem(
            id = "player_seek_interval",
            title = context.getString(R.string.settings_seek_interval),
            description = context.resources.safeGetQuantityString(R.plurals.settings_seek_interval_desc, 10, 10),
            keywords = listOf("seek interval", "skip duration", "5s", "10s", "15s", "30s", "fast forward", "rewind"),
            icon = MaterialSymbolIcon("timer"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization)
        ))
        add(SearchableSettingItem(
            id = "player_text_alignment",
            title = context.getString(R.string.settings_player_text_alignment),
            description = context.getString(R.string.settings_player_text_alignment_desc),
            keywords = listOf("text", "alignment", "left", "center", "right", "title position"),
            icon = MaterialSymbolIcon("format_align_center"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization)
        ))
        add(SearchableSettingItem(
            id = "player_progress_style",
            title = context.getString(R.string.settings_player_progress_style),
            description = context.getString(R.string.settings_player_progress_style_desc),
            keywords = listOf("progress bar", "seekbar", "style", "wavy", "dotted", "dashed", "glowing"),
            icon = MaterialSymbolIcon("linear_scale"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization)
        ))
        add(SearchableSettingItem(
            id = "player_artwork_radius",
            title = context.getString(R.string.settings_player_artwork_radius),
            description = context.getString(R.string.settings_player_artwork_radius_desc),
            keywords = listOf("artwork", "corner", "radius", "rounded", "square", "album art shape"),
            icon = MaterialSymbolIcon("rounded_corner"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization)
        ))
        add(SearchableSettingItem(
            id = "player_quality_badges",
            title = context.getString(R.string.settings_player_quality_badges),
            description = context.getString(R.string.settings_player_quality_badges_desc),
            keywords = listOf("quality", "badge", "codec", "bitrate", "flac", "mp3", "audio format"),
            icon = MaterialSymbolIcon("high_quality"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization)
        ))
        add(SearchableSettingItem(
            id = "expressive_quality_badge_always_visible",
            title = context.getString(R.string.settings_expressive_quality_badge_always_visible),
            description = context.getString(R.string.settings_expressive_quality_badge_always_visible_desc),
            keywords = listOf("quality", "badge", "always visible", "auto hide", "indicator", "lossless"),
            icon = MaterialSymbolIcon("visibility"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization),
            settingKey = "expressiveQualityBadgeAlwaysVisible"
        ))
        add(SearchableSettingItem(
            id = "player_thumb_style",
            title = context.getString(R.string.settings_thumb_style),
            description = context.getString(R.string.settings_player_thumb_style_desc),
            keywords = listOf("thumb", "progress thumb", "seekbar handle", "slider knob", "style", "progress"),
            icon = MaterialSymbolIcon("touch_app"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization),
            settingKey = "playerProgressThumbStyle"
        ))
        add(SearchableSettingItem(
            id = "player_thumb_rotate",
            title = context.getString(R.string.settings_thumb_rotate),
            description = context.getString(R.string.settings_thumb_rotate_desc),
            keywords = listOf("thumb", "rotate", "spin", "animation", "playing", "progress"),
            icon = MaterialSymbolIcon("rotate_right"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization),
            settingKey = "playerProgressThumbRotate"
        ))
        add(SearchableSettingItem(
            id = "player_ambient_backdrop",
            title = context.getString(R.string.player_ambient_backdrop),
            description = context.getString(R.string.player_ambient_desc),
            keywords = listOf("ambient", "backdrop", "blur", "artwork background", "player background", "glass"),
            icon = MaterialSymbolIcon("blur_on"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization),
            settingKey = "playerAmbientBackdropEnabled"
        ))
        add(SearchableSettingItem(
            id = "player_ambient_motion_zoom",
            title = context.getString(R.string.player_ambient_motion_zoom),
            description = context.getString(R.string.player_ambient_motion_zoom_desc),
            keywords = listOf("ambient", "motion", "zoom", "infinite zoom", "ken burns", "breathing", "animation"),
            icon = MaterialSymbolIcon("zoom_out_map"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization),
            settingKey = "playerAmbientInfiniteZoom"
        ))
        add(SearchableSettingItem(
            id = "player_artwork_color_ignore_theme",
            title = context.getString(R.string.player_artwork_color_ignore_theme),
            description = context.getString(R.string.player_artwork_color_ignore_theme_desc),
            keywords = listOf("artwork color", "adaptive color", "theme mode", "dark mode", "light mode", "expressive", "material", "palette"),
            icon = MaterialSymbolIcon("palette"),
            route = SettingsRoutes.PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_player_customization),
            settingKey = "playerArtworkColorIgnoreTheme"
        ))
        
        // ======================== MINIPLAYER CUSTOMIZATION SCREEN ========================
        add(SearchableSettingItem(
            id = "miniplayer_theme",
            title = context.getString(R.string.miniplayercustomizationsettingsscreen_miniplayer_theme),
            description = context.getString(R.string.miniplayercustomizationsettingsscreen_choose_between_rhythm_default),
            keywords = listOf("miniplayer theme", "mini player", "expressive", "material", "default", "theme", "bottom bar"),
            icon = MaterialSymbolIcon("palette"),
            route = SettingsRoutes.MINIPLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_miniplayer_customization),
            settingKey = "miniPlayerThemeId"
        ))
        add(SearchableSettingItem(
            id = "miniplayer_show_progress",
            title = context.getString(R.string.settings_miniplayer_show_progress),
            description = context.getString(R.string.settings_miniplayer_show_progress_desc),
            keywords = listOf("miniplayer progress", "progress bar", "indicator", "mini player"),
            icon = RhythmIcons.Visibility,
            route = SettingsRoutes.MINIPLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_miniplayer_customization)
        ))
        add(SearchableSettingItem(
            id = "miniplayer_progress_style",
            title = context.getString(R.string.settings_miniplayer_progress_style),
            description = context.getString(R.string.settings_miniplayer_progress_style_desc),
            keywords = listOf("progress style", "miniplayer", "wavy", "dotted", "normal"),
            icon = MaterialSymbolIcon("linear_scale"),
            route = SettingsRoutes.MINIPLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_miniplayer_customization)
        ))
        add(SearchableSettingItem(
            id = "miniplayer_show_artwork",
            title = context.getString(R.string.settings_miniplayer_show_artwork),
            description = context.getString(R.string.settings_miniplayer_show_artwork_desc),
            keywords = listOf("artwork", "album art", "cover", "image", "miniplayer"),
            icon = RhythmIcons.Album,
            route = SettingsRoutes.MINIPLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_miniplayer_customization)
        ))
        add(SearchableSettingItem(
            id = "miniplayer_artwork_size",
            title = context.getString(R.string.settings_miniplayer_artwork_size),
            description = context.getString(R.string.settings_miniplayer_artwork_size_desc),
            keywords = listOf("artwork size", "image size", "cover size", "miniplayer"),
            icon = MaterialSymbolIcon("photo_size_select_large"),
            route = SettingsRoutes.MINIPLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_miniplayer_customization)
        ))
        add(SearchableSettingItem(
            id = "miniplayer_corner_radius",
            title = context.getString(R.string.settings_miniplayer_corner_radius),
            description = context.getString(R.string.settings_miniplayer_corner_radius_desc),
            keywords = listOf("corner", "radius", "rounded", "shape", "miniplayer"),
            icon = MaterialSymbolIcon("rounded_corner"),
            route = SettingsRoutes.MINIPLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_miniplayer_customization)
        ))
        add(SearchableSettingItem(
            id = "miniplayer_show_time",
            title = context.getString(R.string.settings_miniplayer_show_time),
            description = context.getString(R.string.settings_miniplayer_show_time_desc),
            keywords = listOf("time", "duration", "elapsed", "remaining", "miniplayer"),
            icon = MaterialSymbolIcon("timer"),
            route = SettingsRoutes.MINIPLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_miniplayer_customization)
        ))
        add(SearchableSettingItem(
            id = "miniplayer_tablet_layout",
            title = context.getString(R.string.settings_miniplayer_tablet_layout),
            description = context.getString(R.string.settings_miniplayer_tablet_layout_desc),
            keywords = listOf("tablet", "layout", "phone", "style", "miniplayer"),
            icon = MaterialSymbolIcon("tablet"),
            route = SettingsRoutes.MINIPLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_miniplayer_customization)
        ))

        add(SearchableSettingItem(
            id = "external_player_continue_playback",
            title = context.getString(R.string.external_player_continue_playback),
            description = context.getString(R.string.external_player_continue_playback_desc),
            keywords = listOf("preview", "preview player", "background", "playback", "continue", "close", "dismiss"),
            icon = MaterialSymbolIcon("play_circle"),
            route = SettingsRoutes.EXTERNAL_PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_external_player_customization)
        ))
        add(SearchableSettingItem(
            id = "external_player_auto_close",
            title = context.getString(R.string.external_player_auto_close),
            description = context.getString(R.string.external_player_auto_close_desc),
            keywords = listOf("preview", "preview player", "auto dismiss", "close", "completion", "finish"),
            icon = MaterialSymbolIcon("timer"),
            route = SettingsRoutes.EXTERNAL_PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_external_player_customization)
        ))
        add(SearchableSettingItem(
            id = "external_player_lyrics",
            title = context.getString(R.string.external_player_show_lyrics),
            description = context.getString(R.string.external_player_show_lyrics_desc),
            keywords = listOf("preview", "preview player", "lyrics", "synchronized", "lrc"),
            icon = MaterialSymbolIcon("lyrics"),
            route = SettingsRoutes.EXTERNAL_PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_external_player_customization)
        ))
        add(SearchableSettingItem(
            id = "external_player_haptics",
            title = context.getString(R.string.external_player_haptics),
            description = context.getString(R.string.external_player_haptics_desc),
            keywords = listOf("preview", "preview player", "haptic", "vibration", "feedback"),
            icon = MaterialSymbolIcon("vibration"),
            route = SettingsRoutes.EXTERNAL_PLAYER_CUSTOMIZATION,
            parentScreen = context.getString(R.string.settings_external_player_customization)
        ))
        
        // ======================== GESTURES SCREEN ========================
        add(SearchableSettingItem(
            id = "gesture_miniplayer_swipe",
            title = context.getString(R.string.settings_gesture_miniplayer_swipe),
            description = context.getString(R.string.settings_gesture_miniplayer_swipe_desc),
            keywords = listOf("swipe", "gesture", "miniplayer", "up", "down", "left", "right", "skip"),
            icon = MaterialSymbolIcon("swipe", filled = true),
            route = SettingsRoutes.GESTURES,
            parentScreen = context.getString(R.string.settings_gestures)
        ))
        add(SearchableSettingItem(
            id = "gesture_player_dismiss",
            title = context.getString(R.string.settings_gesture_player_dismiss),
            description = context.getString(R.string.settings_gesture_player_dismiss_desc),
            keywords = listOf("swipe down", "dismiss", "close", "player", "gesture"),
            icon = MaterialSymbolIcon("swipe_down", filled = true),
            route = SettingsRoutes.GESTURES,
            parentScreen = context.getString(R.string.settings_gestures),
            settingKey = "gesturePlayerSwipeDismiss"
        ))
        add(SearchableSettingItem(
            id = "gesture_player_swipe_up_queue",
            title = context.getString(R.string.settings_swipe_up_queue),
            description = context.getString(R.string.settings_swipe_up_queue_desc),
            keywords = listOf("swipe up", "queue", "open queue", "player", "gesture"),
            icon = MaterialSymbolIcon("swipe_up", filled = true),
            route = SettingsRoutes.GESTURES,
            parentScreen = context.getString(R.string.settings_gestures),
            settingKey = "gesturePlayerSwipeUpQueue"
        ))
        add(SearchableSettingItem(
            id = "gesture_artwork_swipe",
            title = context.getString(R.string.settings_gesture_artwork_swipe),
            description = context.getString(R.string.settings_gesture_artwork_swipe_desc),
            keywords = listOf("swipe", "artwork", "album art", "skip", "next", "previous"),
            icon = MaterialSymbolIcon("swipe_left", filled = true),
            route = SettingsRoutes.GESTURES,
            parentScreen = context.getString(R.string.settings_gestures)
        ))
        add(SearchableSettingItem(
            id = "gesture_double_tap",
            title = context.getString(R.string.settings_gesture_double_tap),
            description = context.getString(R.string.settings_gesture_double_tap_desc),
            keywords = listOf("double tap", "artwork", "play", "pause", "tap gesture"),
            icon = MaterialSymbolIcon("touch_app", filled = true),
            route = SettingsRoutes.GESTURES,
            parentScreen = context.getString(R.string.settings_gestures)
        ))
        add(SearchableSettingItem(
            id = "gesture_artwork_single_tap",
            title = context.getString(R.string.settings_tap_artwork_lyrics),
            description = context.getString(R.string.settings_tap_artwork_lyrics_desc),
            keywords = listOf("tap", "artwork", "album art", "lyrics", "gesture", "toggle"),
            icon = MaterialSymbolIcon("music_note", filled = true),
            route = SettingsRoutes.GESTURES,
            parentScreen = context.getString(R.string.settings_gestures)
        ))
        add(SearchableSettingItem(
            id = "gesture_miniplayer_swipe_tracks",
            title = context.getString(R.string.settings_miniplayer_swipe_tracks),
            description = context.getString(R.string.settings_miniplayer_swipe_tracks_desc),
            keywords = listOf("miniplayer", "swipe", "tracks", "skip", "next", "previous", "gesture"),
            icon = MaterialSymbolIcon("fast_forward", filled = true),
            route = SettingsRoutes.GESTURES,
            parentScreen = context.getString(R.string.settings_gestures)
        ))
        add(SearchableSettingItem(
            id = "gesture_miniplayer_swipe_dismiss",
            title = context.getString(R.string.settings_miniplayer_swipe_dismiss),
            description = context.getString(R.string.settings_miniplayer_swipe_dismiss_desc),
            keywords = listOf("miniplayer", "swipe", "dismiss", "open", "close", "expand", "gesture"),
            icon = MaterialSymbolIcon("swipe_vertical", filled = true),
            route = SettingsRoutes.GESTURES,
            parentScreen = context.getString(R.string.settings_gestures)
        ))
        add(SearchableSettingItem(
            id = "gesture_queue_swipe_remove",
            title = context.getString(R.string.settings_queue_swipe_remove),
            description = context.getString(R.string.settings_queue_swipe_remove_desc),
            keywords = listOf("queue", "swipe", "remove", "delete", "dismiss", "gesture"),
            icon = MaterialSymbolIcon("delete_sweep", filled = true),
            route = SettingsRoutes.GESTURES,
            parentScreen = context.getString(R.string.settings_gestures)
        ))
        add(SearchableSettingItem(
            id = "gesture_library_swipe_tabs",
            title = context.getString(R.string.settings_library_swipe_tabs),
            description = context.getString(R.string.settings_library_swipe_tabs_desc),
            keywords = listOf("library", "swipe", "tabs", "switch", "pager", "gesture"),
            icon = MaterialSymbolIcon("tab", filled = true),
            route = SettingsRoutes.GESTURES,
            parentScreen = context.getString(R.string.settings_gestures)
        ))
        add(SearchableSettingItem(
            id = "gesture_lyrics_tap_seek",
            title = context.getString(R.string.settings_lyrics_tap_seek),
            description = context.getString(R.string.settings_lyrics_tap_seek_desc),
            keywords = listOf("lyrics", "tap", "seek", "jump", "playback", "gesture"),
            icon = MaterialSymbolIcon("ads_click", filled = true),
            route = SettingsRoutes.GESTURES,
            parentScreen = context.getString(R.string.settings_gestures)
        ))
        add(SearchableSettingItem(
            id = "gesture_disable_unused",
            title = context.getString(R.string.settings_disable_unused_gestures),
            description = context.getString(R.string.settings_gesture_disable_unused_desc),
            keywords = listOf("gestures", "disable", "unused", "off", "customize"),
            icon = MaterialSymbolIcon("gesture"),
            route = SettingsRoutes.GESTURES,
            parentScreen = context.getString(R.string.settings_gestures)
        ))
        
        // ======================== QUEUE & PLAYBACK SCREEN ========================
        add(SearchableSettingItem(
            id = "queue_exoplayer_shuffle",
            title = context.getString(R.string.settings_use_exoplayer_shuffle),
            description = context.getString(R.string.settings_use_exoplayer_shuffle_desc),
            keywords = listOf("shuffle", "exoplayer", "random", "playback", "algorithm", "shuffle engine", "shuffle timeline", "shuffle mode", "shuffle algorithm"),
            icon = RhythmIcons.Shuffle,
            route = SettingsRoutes.QUEUE,
            parentScreen = context.getString(R.string.settings_queue_title),
            settingKey = "shuffleUsesExoplayer"
        ))
        add(SearchableSettingItem(
            id = "queue_infinite_shuffle",
            title = context.getString(R.string.settings_infinite_shuffle),
            description = context.getString(R.string.settings_infinite_shuffle_desc),
            keywords = listOf("infinite shuffle", "endless shuffle", "random", "autoplay", "queue", "continuous", "shuffle"),
            icon = RhythmIcons.Shuffle,
            route = SettingsRoutes.QUEUE,
            parentScreen = context.getString(R.string.settings_queue_title),
            settingKey = "infiniteShuffleEnabled"
        ))
        add(SearchableSettingItem(
            id = "queue_auto_add",
            title = context.getString(R.string.settings_auto_queue),
            description = context.getString(R.string.settings_auto_queue_desc),
            keywords = listOf("auto add", "auto queue", "add", "related", "similar songs", "automatic"),
            icon = RhythmIcons.AddToQueue,
            route = SettingsRoutes.QUEUE,
            parentScreen = context.getString(R.string.settings_queue_title),
            settingKey = "autoAddToQueue"
        ))
        add(SearchableSettingItem(
            id = "queue_clear_on_new",
            title = context.getString(R.string.settings_clear_queue_on_new_song),
            description = context.getString(R.string.settings_clear_queue_on_new_song_desc),
            keywords = listOf("clear queue", "new song", "replace", "reset", "empty", "fresh"),
            icon = RhythmIcons.Delete,
            route = SettingsRoutes.QUEUE,
            parentScreen = context.getString(R.string.settings_queue_title),
            settingKey = "clearQueueOnNewSong"
        ))
        add(SearchableSettingItem(
            id = "queue_hide_played",
            title = context.getString(R.string.settings_show_played_queue_songs),
            description = context.getString(R.string.settings_show_played_queue_songs_desc),
            keywords = listOf("queue", "played", "history", "show", "finished songs", "already played"),
            icon = RhythmIcons.Queue,
            route = SettingsRoutes.QUEUE,
            parentScreen = context.getString(R.string.settings_queue_title),
            settingKey = "hidePlayedQueueSongs"
        ))
        add(SearchableSettingItem(
            id = "queue_action_dialog",
            title = context.getString(R.string.settings_queue_action_dialog),
            description = context.getString(R.string.settings_queue_action_dialog_desc),
            keywords = listOf("queue", "new song", "playing", "ask", "prompt", "add", "dialog"),
            icon = MaterialSymbolIcon("help", filled = true),
            route = SettingsRoutes.QUEUE,
            parentScreen = context.getString(R.string.settings_queue_title),
            settingKey = "showQueueDialog"
        ))
        add(SearchableSettingItem(
            id = "queue_behavior",
            title = context.getString(R.string.list_queue_behavior_title),
            description = context.getString(R.string.list_queue_behavior_desc),
            keywords = listOf("queue behavior", "play next", "add to end", "replace", "ask", "tap song"),
            icon = MaterialSymbolIcon("queue_music"),
            route = SettingsRoutes.QUEUE,
            parentScreen = context.getString(R.string.settings_queue_title),
            settingKey = "listQueueActionBehavior"
        ))
        add(SearchableSettingItem(
            id = "queue_context_persistence",
            title = context.getString(R.string.settings_context_queue_persistence),
            description = context.getString(R.string.settings_context_queue_persistence_desc),
            keywords = listOf("context queue", "persistence", "ephemeral", "persistent", "auto queue"),
            icon = MaterialSymbolIcon("history"),
            route = SettingsRoutes.QUEUE,
            parentScreen = context.getString(R.string.settings_queue_title),
            settingKey = "contextQueuePersistence"
        ))
        add(SearchableSettingItem(
            id = "queue_context_preference",
            title = context.getString(R.string.settings_context_queue_preference),
            description = context.getString(R.string.settings_context_queue_preference_desc),
            keywords = listOf("auto add", "similar", "related", "artist", "genre", "preference", "match"),
            icon = MaterialSymbolIcon("tune", filled = true),
            route = SettingsRoutes.QUEUE,
            parentScreen = context.getString(R.string.settings_queue_title),
            settingKey = "contextQueuePreference"
        ))
        add(SearchableSettingItem(
            id = "queue_repeat_persistence",
            title = context.getString(R.string.settings_queue_repeat_persistence),
            description = context.getString(R.string.settings_queue_repeat_persistence_desc),
            keywords = listOf("repeat", "remember", "save", "persistence", "loop"),
            icon = RhythmIcons.Repeat,
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "repeatModePersistence"
        ))
        add(SearchableSettingItem(
            id = "queue_shuffle_persistence",
            title = context.getString(R.string.settings_queue_shuffle_persistence),
            description = context.getString(R.string.settings_queue_shuffle_persistence_desc),
            keywords = listOf("shuffle", "remember", "save", "persistence", "random"),
            icon = RhythmIcons.Shuffle,
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "shuffleModePersistence"
        ))
        add(SearchableSettingItem(
            id = "keep_shuffle_on_selection",
            title = context.getString(R.string.settings_keep_shuffle_on_selection),
            description = context.getString(R.string.settings_keep_shuffle_on_selection_desc),
            keywords = listOf("shuffle", "persist", "library", "select", "song", "keep", "queue", "random"),
            icon = MaterialSymbolIcon("shuffle_on", filled = true),
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "keepShuffleOnSelection"
        ))
        add(SearchableSettingItem(
            id = "queue_stop_on_close",
            title = context.getString(R.string.settings_queue_stop_on_close),
            description = context.getString(R.string.settings_queue_stop_on_close_desc),
            keywords = listOf("stop", "playback", "close", "exit", "quit"),
            icon = MaterialSymbolIcon("stop_circle", filled = true),
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "stopPlaybackOnAppClose"
        ))
        add(SearchableSettingItem(
            id = "use_default_playback_speed",
            title = context.getString(R.string.use_default_playback_speed),
            description = context.getString(R.string.use_default_playback_speed_desc),
            keywords = listOf("speed", "playback speed", "rate", "pace", "tempo", "fast", "slow", "pitch"),
            icon = RhythmIcons.Player.Speed,
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "useDefaultPlaybackSpeed"
        ))
        add(SearchableSettingItem(
            id = "default_playback_speed",
            title = context.getString(R.string.default_playback_speed),
            description = context.getString(R.string.default_playback_speed_desc),
            keywords = listOf("speed", "playback speed", "default speed", "rate", "tempo", "fast", "slow"),
            icon = MaterialSymbolIcon("pace", filled = true),
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "defaultPlaybackSpeed"
        ))
        add(SearchableSettingItem(
            id = "sleep_timer",
            title = context.getString(R.string.settings_sleep_timer_search),
            description = context.getString(R.string.settings_sleep_timer_search_desc),
            keywords = listOf("sleep", "timer", "auto stop", "automatic", "fade out", "pause", "bedtime"),
            icon = MaterialSymbolIcon("timer"),
            route = SettingsRoutes.SLEEP_TIMER,
            parentScreen = context.getString(R.string.settings_playback_title)
        ))
        add(SearchableSettingItem(
            id = "queue_hours_format",
            title = context.getString(R.string.settings_queue_hours_format),
            description = context.getString(R.string.settings_queue_hours_format_desc),
            keywords = listOf("hours", "time", "format", "duration", "display"),
            icon = RhythmIcons.AccessTime,
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "useHoursInTimeFormat"
        ))
        add(SearchableSettingItem(
            id = "show_remaining_time",
            title = context.getString(R.string.settings_show_remaining_time),
            description = context.getString(R.string.settings_show_remaining_time_desc),
            keywords = listOf("remaining", "time", "duration", "display", "countdown", "total"),
            icon = MaterialSymbolIcon("timelapse", filled = true),
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "showRemainingTime"
        ))
        add(SearchableSettingItem(
            id = "gapless_playback",
            title = context.getString(R.string.settings_gapless_playback),
            description = context.getString(R.string.settings_gapless_playback_desc),
            keywords = listOf("gapless", "transition", "silence", "playback", "next track"),
            icon = MaterialSymbolIcon("graphic_eq", filled = true),
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "gaplessPlayback"
        ))
        add(SearchableSettingItem(
            id = "crossfade",
            title = context.getString(R.string.settings_crossfade),
            description = context.getString(R.string.settings_crossfade_desc),
            keywords = listOf("crossfade", "transition", "fade", "overlap", "smooth", "songs", "playback"),
            icon = MaterialSymbolIcon("compare_arrows", filled = true),
            route = SettingsRoutes.CROSSFADE,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "crossfade"
        ))
        add(SearchableSettingItem(
            id = "crossfade_repeat_one",
            title = context.getString(R.string.settings_crossfade_repeat_one),
            description = context.getString(R.string.settings_crossfade_repeat_one_desc),
            keywords = listOf("crossfade", "repeat one", "loop one", "transition", "single track"),
            icon = RhythmIcons.Player.RepeatOne,
            route = SettingsRoutes.CROSSFADE,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "crossfadeRepeatOne"
        ))
        add(SearchableSettingItem(
            id = "crossfade_duration",
            title = context.getString(R.string.settings_crossfade_duration),
            description = context.getString(R.string.settings_crossfade_duration_desc, 4.0f),
            keywords = listOf("crossfade", "duration", "seconds", "time", "length", "transition"),
            icon = MaterialSymbolIcon("timer", filled = true),
            route = SettingsRoutes.CROSSFADE,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "crossfadeDuration"
        ))
        add(SearchableSettingItem(
            id = "crossfade_on_skip",
            title = context.getString(R.string.settings_crossfade_on_skip),
            description = context.getString(R.string.settings_crossfade_on_skip_desc),
            keywords = listOf("crossfade", "skip", "next", "previous", "manual", "transition", "fade"),
            icon = RhythmIcons.Player.SkipNext,
            route = SettingsRoutes.CROSSFADE,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "crossfadeOnSkip"
        ))
        add(SearchableSettingItem(
            id = "queue_persistence",
            title = context.getString(R.string.settings_remember_queue),
            description = context.getString(R.string.settings_remember_queue_desc),
            keywords = listOf("queue", "remember", "save", "restore", "persistence", "restart", "reopen", "app"),
            icon = RhythmIcons.Queue,
            route = SettingsRoutes.QUEUE,
            parentScreen = context.getString(R.string.settings_queue_title),
            settingKey = "queuePersistenceEnabled"
        ))
        add(SearchableSettingItem(
            id = "respect_album_on_play",
            title = context.getString(R.string.settings_respect_album_on_play),
            description = context.getString(R.string.settings_respect_album_on_play_desc),
            keywords = listOf("album", "artist", "context", "queue", "play", "respect"),
            icon = RhythmIcons.Album,
            route = SettingsRoutes.QUEUE,
            parentScreen = context.getString(R.string.settings_queue_title),
            settingKey = "respectAlbumOnPlay"
        ))
        
        // ======================== LABS & RELOCATED SETTINGS ========================
        
        add(SearchableSettingItem(
            id = "skip_silence",
            title = context.getString(R.string.settings_skip_silence),
            description = context.getString(R.string.settings_skip_silence_desc),
            keywords = listOf("skip silence", "silence", "cut silence", "audio effects", "smart play", "gapless", "playback"),
            icon = MaterialSymbolIcon("hearing", filled = true),
            route = SettingsRoutes.PLAYBACK,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "skipSilenceEnabled"
        ))
        
        add(SearchableSettingItem(
            id = "replay_gain",
            title = context.getString(R.string.replay_gain),
            description = context.getString(R.string.replay_gain_desc),
            keywords = listOf("replay gain", "replaygain", "volume normalization", "normalization", "gain", "audio effects"),
            icon = MaterialSymbolIcon("equalizer", filled = true),
            route = SettingsRoutes.REPLAY_GAIN,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "replayGain"
        ))
        add(SearchableSettingItem(
            id = "replay_gain_mode",
            title = context.getString(R.string.replay_gain_mode_title),
            description = context.getString(R.string.replay_gain_mode_desc),
            keywords = listOf("replay gain", "mode", "album", "track", "volume normalization"),
            icon = MaterialSymbolIcon("graphic_eq"),
            route = SettingsRoutes.REPLAY_GAIN,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "replayGainMode"
        ))
        add(SearchableSettingItem(
            id = "replay_gain_preamp_tagged",
            title = context.getString(R.string.replay_gain_preamp_tagged),
            description = context.getString(R.string.replay_gain_preamp_tagged_desc),
            keywords = listOf("replay gain", "preamp", "tagged", "gain offset", "boost"),
            icon = MaterialSymbolIcon("volume_up"),
            route = SettingsRoutes.REPLAY_GAIN,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "replayGainPreamp"
        ))
        add(SearchableSettingItem(
            id = "replay_gain_preamp_untagged",
            title = context.getString(R.string.replay_gain_preamp_untagged),
            description = context.getString(R.string.replay_gain_preamp_untagged_desc),
            keywords = listOf("replay gain", "preamp", "untagged", "no tags", "offset"),
            icon = MaterialSymbolIcon("volume_up"),
            route = SettingsRoutes.REPLAY_GAIN,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "replayGainPreampUntagged"
        ))
        add(SearchableSettingItem(
            id = "replay_gain_prevent_clipping",
            title = context.getString(R.string.replay_gain_prevent_clipping),
            description = context.getString(R.string.replay_gain_prevent_clipping_desc),
            keywords = listOf("replay gain", "clipping", "prevent", "drc", "limiter"),
            icon = MaterialSymbolIcon("volume_off"),
            route = SettingsRoutes.REPLAY_GAIN,
            parentScreen = context.getString(R.string.settings_playback_title),
            settingKey = "replayGainDrc"
        ))

        
        add(SearchableSettingItem(
            id = "exp_ignore_mediastore",
            title = context.getString(R.string.settings_exp_ignore_mediastore),
            description = context.getString(R.string.settings_exp_ignore_mediastore_desc),
            keywords = listOf("song art", "song artwork", "mediastore", "album art", "cover", "extract", "embedded"),
            icon = RhythmIcons.Album,
            route = SettingsRoutes.LIBRARY_SETTINGS,
            parentScreen = context.getString(R.string.settings_library_settings),
            settingKey = "preferSongArtwork"
        ))
        add(SearchableSettingItem(
            id = "exp_codec_monitoring",
            title = context.getString(R.string.settings_exp_codec_monitoring),
            description = context.getString(R.string.settings_exp_codec_monitoring_desc),
            keywords = listOf("codec", "debug", "log", "monitoring", "audio format"),
            icon = RhythmIcons.Code,
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs)
        ))
        add(SearchableSettingItem(
            id = "exp_audio_device_logging",
            title = context.getString(R.string.settings_exp_audio_device_logging),
            description = context.getString(R.string.settings_exp_audio_device_logging_desc),
            keywords = listOf("audio device", "bluetooth", "headphones", "log", "debug"),
            icon = RhythmIcons.Headphones,
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs)
        ))
        add(SearchableSettingItem(
            id = "exp_force_compact_mode",
            title = context.getString(R.string.exp_force_player_compact_mode),
            description = context.getString(R.string.exp_force_player_compact_mode_desc),
            keywords = listOf("compact mode", "force", "player", "expressive", "experimental"),
            icon = MaterialSymbolIcon("smartphone"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "forcePlayerCompactMode"
        ))
        add(SearchableSettingItem(
            id = "exp_track_error_checker",
            title = context.getString(R.string.exp_track_error_checker),
            description = context.getString(R.string.exp_track_error_checker_desc),
            keywords = listOf("track error", "checker", "validation", "debug", "experimental"),
            icon = MaterialSymbolIcon("running_with_errors"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "trackErrorCheckerEnabled"
        ))
        add(SearchableSettingItem(
            id = "app_launch_onboarding",
            title = context.getString(R.string.about_replay_tour),
            description = context.getString(R.string.about_replay_tour_desc),
            keywords = listOf("rhythm tour", "tour", "reset", "restart", "welcome", "setup", "intro", "onboarding", "guide"),
            icon = MaterialSymbolIcon("restart_alt"),
            route = SettingsRoutes.ABOUT,
            parentScreen = context.getString(R.string.settings_about_title)
        ))
        add(SearchableSettingItem(
            id = "exp_test_crash",
            title = context.getString(R.string.settings_exp_test_crash),
            description = context.getString(R.string.settings_exp_test_crash_desc),
            keywords = listOf("crash", "test", "debug", "error", "reporting"),
            icon = RhythmIcons.BugReport,
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs)
        ))

        add(SearchableSettingItem(
            id = "broadcast_status_enabled",
            title = context.getString(R.string.settings_broadcast_status_enabled),
            description = context.getString(R.string.settings_broadcast_status_enabled_desc),
            keywords = listOf("broadcast", "status", "playback", "share", "other apps"),
            icon = RhythmIcons.Info,
            route = SettingsRoutes.NOTIFICATIONS,
            parentScreen = context.getString(R.string.settings_notifications),
            settingKey = "broadcastStatusEnabled"
        ))
        add(SearchableSettingItem(
            id = "bluetooth_lyrics_enabled",
            title = context.getString(R.string.settings_bluetooth_lyrics_enabled),
            description = context.getString(R.string.settings_bluetooth_lyrics_enabled_desc),
            keywords = listOf("notification lyrics", "lyrics", "notification", "bluetooth", "broadcast", "avrcp", "metadata", "rokid", "smart glasses", "wearables", "ticker", "smart watch"),
            icon = MaterialSymbolIcon("lyrics"),
            route = SettingsRoutes.NOTIFICATIONS,
            parentScreen = context.getString(R.string.settings_notifications),
            settingKey = "bluetoothLyricsEnabled"
        ))
        add(SearchableSettingItem(
            id = "enable_album_editing",
            title = context.getString(R.string.settings_enable_album_editing),
            description = context.getString(R.string.settings_enable_album_editing_desc),
            keywords = listOf("album editing", "batch edit", "album metadata", "edit album", "artwork", "batch"),
            icon = MaterialSymbolIcon("edit"),
            route = SettingsRoutes.LABS,
            parentScreen = context.getString(R.string.settings_labs),
            settingKey = "enableAlbumEditing"
        ))
        add(SearchableSettingItem(
            id = "home_section_order",
            title = context.getString(R.string.settings_home_section_order),
            description = context.getString(R.string.settings_home_section_order_desc),
            keywords = listOf("section order", "home", "reorder", "arrange", "layout"),
            icon = MaterialSymbolIcon("reorder"),
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization)
        ))
        add(SearchableSettingItem(
            id = "home_greeting",
            title = context.getString(R.string.settings_home_greeting_search),
            description = context.getString(R.string.settings_home_greeting_search_desc),
            keywords = listOf("greeting", "hello", "welcome", "message", "home"),
            icon = RhythmIcons.Info,
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization)
        ))
        add(SearchableSettingItem(
            id = "home_recently_played",
            title = context.getString(R.string.settings_home_recently_played),
            description = context.getString(R.string.settings_home_recently_played_desc),
            keywords = listOf("recently played", "history", "recent", "last played"),
            icon = RhythmIcons.AccessTime,
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization)
        ))
        add(SearchableSettingItem(
            id = "home_discover_carousel",
            title = context.getString(R.string.settings_home_discover_carousel),
            description = context.getString(R.string.settings_home_discover_carousel_desc),
            keywords = listOf("discover", "carousel", "featured", "slider", "banner"),
            icon = RhythmIcons.AutoAwesome,
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization)
        ))
        add(SearchableSettingItem(
            id = "home_carousel_auto_scroll",
            title = context.getString(R.string.settings_home_carousel_auto_scroll),
            description = context.getString(R.string.settings_home_carousel_auto_scroll_desc),
            keywords = listOf("auto scroll", "carousel", "automatic", "slide"),
            icon = MaterialSymbolIcon("play_circle_filled"),
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization)
        ))
        add(SearchableSettingItem(
            id = "home_carousel_style",
            title = context.getString(R.string.settings_carousel_style),
            description = context.getString(R.string.settings_carousel_style_desc),
            keywords = listOf("carousel", "style", "hero", "default", "discover", "banner"),
            icon = MaterialSymbolIcon("view_carousel"),
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization)
        ))
        add(SearchableSettingItem(
            id = "home_always_start_collapsed",
            title = context.getString(R.string.settings_always_start_collapsed),
            description = context.getString(R.string.settings_home_start_collapsed_desc),
            keywords = listOf("collapsed", "header", "start", "expand", "home layout"),
            icon = MaterialSymbolIcon("unfold_less"),
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization),
            settingKey = "headerCollapseBehavior"
        ))
        add(SearchableSettingItem(
            id = "home_choose_header_content",
            title = context.getString(R.string.settings_choose_header_content),
            description = context.getString(R.string.settings_home_header_content_desc),
            keywords = listOf("header", "greeting", "content", "display", "home"),
            icon = RhythmIcons.Info,
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization),
            settingKey = "homeHeaderDisplayMode"
        ))
        add(SearchableSettingItem(
            id = "home_discover_album_name",
            title = context.getString(R.string.settings_discover_album_name),
            description = context.getString(R.string.settings_discover_album_name_desc),
            keywords = listOf("discover", "album name", "carousel", "label"),
            icon = MaterialSymbolIcon("album"),
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization),
            settingKey = "homeDiscoverShowAlbumName"
        ))
        add(SearchableSettingItem(
            id = "home_discover_artist_name",
            title = context.getString(R.string.settings_discover_artist_name),
            description = context.getString(R.string.settings_discover_artist_name_desc),
            keywords = listOf("discover", "artist name", "carousel", "label"),
            icon = RhythmIcons.Artist,
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization),
            settingKey = "homeDiscoverShowArtistName"
        ))
        add(SearchableSettingItem(
            id = "home_discover_gradient_overlay",
            title = context.getString(R.string.settings_discover_gradient_overlay),
            description = context.getString(R.string.settings_discover_gradient_overlay_desc),
            keywords = listOf("discover", "gradient", "overlay", "carousel", "text contrast"),
            icon = MaterialSymbolIcon("gradient"),
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization),
            settingKey = "homeDiscoverShowGradient"
        ))
        add(SearchableSettingItem(
            id = "home_discover_play_button",
            title = context.getString(R.string.settings_discover_play_button),
            description = context.getString(R.string.settings_discover_play_button_desc),
            keywords = listOf("discover", "play button", "carousel", "quick play"),
            icon = MaterialSymbolIcon("play_circle_filled"),
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization),
            settingKey = "homeDiscoverShowPlayButton"
        ))
        add(SearchableSettingItem(
            id = "home_discover_release_year",
            title = context.getString(R.string.settings_discover_release_year),
            description = context.getString(R.string.settings_discover_release_year_desc),
            keywords = listOf("discover", "release year", "carousel", "date"),
            icon = MaterialSymbolIcon("calendar_today"),
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization),
            settingKey = "homeDiscoverShowYear"
        ))
        add(SearchableSettingItem(
            id = "home_disable_unused_sections",
            title = context.getString(R.string.settings_disable_unused_sections),
            description = context.getString(R.string.settings_home_hide_unused_sections_desc),
            keywords = listOf("sections", "hide", "disable", "home layout", "visibility"),
            icon = MaterialSymbolIcon("visibility_off"),
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization)
        ))
        add(SearchableSettingItem(
            id = "home_widget_item_counts",
            title = context.getString(R.string.settings_widget_item_counts),
            description = context.getString(R.string.settings_home_widget_counts_desc),
            keywords = listOf("widget", "counts", "numbers", "item count", "home"),
            icon = MaterialSymbolIcon("data_usage"),
            route = SettingsRoutes.HOME_SCREEN,
            parentScreen = context.getString(R.string.settings_home_customization)
        ))
        
        // ======================== NOTIFICATIONS SCREEN ========================
        add(SearchableSettingItem(
            id = "notifications_updates",
            title = context.getString(R.string.settings_update_notifications),
            description = context.getString(R.string.settings_update_notifications_merged_desc),
            keywords = listOf("updates", "update notifications", "new version", "release", "update available", "up to date", "update error", "check result"),
            icon = RhythmIcons.Update,
            route = SettingsRoutes.NOTIFICATIONS,
            parentScreen = context.getString(R.string.settings_notifications),
            settingKey = "updateNotificationsEnabled"
        ))
        add(SearchableSettingItem(
            id = "notifications_rhythm_guard_alerts",
            title = context.getString(R.string.settings_notifications_rhythm_guard_alerts),
            description = context.getString(R.string.settings_notifications_rhythm_guard_alerts_desc),
            keywords = listOf("rhythm guard", "safety alert", "hearing warning", "volume risk", "exposure alert"),
            icon = RhythmIcons.Warning,
            route = SettingsRoutes.NOTIFICATIONS,
            parentScreen = context.getString(R.string.settings_notifications),
            settingKey = "rhythmGuardAlertNotificationsEnabled"
        ))
        add(SearchableSettingItem(
            id = "notifications_rhythm_guard_timers",
            title = context.getString(R.string.settings_notifications_rhythm_guard_timers),
            description = context.getString(R.string.settings_notifications_rhythm_guard_timers_desc),
            keywords = listOf("rhythm guard timer", "break timer", "timeout", "resume countdown", "listening break"),
            icon = MaterialSymbolIcon("timer"),
            route = SettingsRoutes.NOTIFICATIONS,
            parentScreen = context.getString(R.string.settings_notifications),
            settingKey = "rhythmGuardTimerNotificationsEnabled"
        ))
        add(SearchableSettingItem(
            id = "notifications_rhythm_pulse",
            title = context.getString(R.string.settings_notifications_rhythm_pulse),
            description = context.getString(R.string.settings_notifications_rhythm_pulse_desc),
            keywords = listOf("rhythm tips", "greetings", "comic tips", "music tips", "motivational notifications"),
            icon = MaterialSymbolIcon("celebration"),
            route = SettingsRoutes.NOTIFICATIONS,
            parentScreen = context.getString(R.string.settings_notifications),
            settingKey = "rhythmPulseNotificationsEnabled"
        ))
        add(SearchableSettingItem(
            id = "notifications_rhythm_pulse_interval",
            title = context.getString(R.string.settings_notifications_rhythm_pulse_interval),
            description = context.getString(R.string.settings_notifications_rhythm_pulse_interval_desc),
            keywords = listOf("tips interval", "rhythm tips frequency", "hours", "6 hours", "24 hours", "72 hours"),
            icon = RhythmIcons.AccessTime,
            route = SettingsRoutes.NOTIFICATIONS,
            parentScreen = context.getString(R.string.settings_notifications),
            settingKey = "rhythmPulseNotificationIntervalHours"
        ))
        add(SearchableSettingItem(
            id = "notifications_library_operations",
            title = context.getString(R.string.settings_library_operations_notifications),
            description = context.getString(R.string.settings_library_operations_notifications_desc),
            keywords = listOf("library", "operations", "scan", "notifications", "sync"),
            icon = RhythmIcons.Notifications,
            route = SettingsRoutes.NOTIFICATIONS,
            parentScreen = context.getString(R.string.settings_notifications),
            settingKey = "libraryOperationsNotificationsEnabled"
        ))
        add(SearchableSettingItem(
            id = "notifications_system_channels",
            title = context.getString(R.string.settings_system_notification_channels),
            description = context.getString(R.string.settings_system_notification_channels_desc),
            keywords = listOf("system", "notification channels", "categories", "android channels"),
            icon = MaterialSymbolIcon("settings"),
            route = SettingsRoutes.NOTIFICATIONS,
            parentScreen = context.getString(R.string.settings_notifications)
        ))
        
        // ======================== EXPRESSIVE SHAPES SCREEN ========================
        add(SearchableSettingItem(
            id = "expressive_shapes_enabled",
            title = context.getString(R.string.settings_expressive_shapes_enabled),
            description = context.getString(R.string.settings_expressive_shapes_enabled_search_desc),
            keywords = listOf("shapes", "expressive", "custom", "ui", "design", "artwork", "corners"),
            icon = MaterialSymbolIcon("interests"),
            route = SettingsRoutes.EXPRESSIVE_SHAPES,
            parentScreen = context.getString(R.string.settings_shapes),
            settingKey = "expressiveShapesEnabled"
        ))
        add(SearchableSettingItem(
            id = "shape_preset",
            title = context.getString(R.string.settings_shape_preset),
            description = context.getString(R.string.settings_shape_preset_desc),
            keywords = listOf("preset", "shapes", "collection", "playful", "organic", "geometric", "retro", "custom"),
            icon = MaterialSymbolIcon("color_lens"),
            route = SettingsRoutes.EXPRESSIVE_SHAPES,
            parentScreen = context.getString(R.string.settings_shapes),
            settingKey = "expressiveShapePreset"
        ))
        add(SearchableSettingItem(
            id = "shape_album_art",
            title = context.getString(R.string.settings_shape_album_art),
            description = context.getString(R.string.settings_shape_album_art_desc),
            keywords = listOf("album", "artwork", "shape", "cover", "image", "display"),
            icon = RhythmIcons.Album,
            route = SettingsRoutes.EXPRESSIVE_SHAPES,
            parentScreen = context.getString(R.string.settings_shapes),
            settingKey = "expressiveShapeAlbumArt"
        ))
        add(SearchableSettingItem(
            id = "shape_player_art",
            title = context.getString(R.string.settings_shape_player_art),
            description = context.getString(R.string.settings_shape_player_art_desc),
            keywords = listOf("player", "artwork", "shape", "screen", "display", "now playing"),
            icon = MaterialSymbolIcon("play_circle_filled"),
            route = SettingsRoutes.EXPRESSIVE_SHAPES,
            parentScreen = context.getString(R.string.settings_shapes),
            settingKey = "expressiveShapePlayerArt"
        ))
        add(SearchableSettingItem(
            id = "shape_song_art",
            title = context.getString(R.string.settings_shape_song_art),
            description = context.getString(R.string.settings_shape_song_art_desc),
            keywords = listOf("song", "artwork", "shape", "list", "thumbnail", "image"),
            icon = RhythmIcons.MusicNote,
            route = SettingsRoutes.EXPRESSIVE_SHAPES,
            parentScreen = context.getString(R.string.settings_shapes),
            settingKey = "expressiveShapeSongArt"
        ))
        add(SearchableSettingItem(
            id = "shape_playlist_art",
            title = context.getString(R.string.settings_shape_playlist_art),
            description = context.getString(R.string.settings_shape_playlist_art_desc),
            keywords = listOf("playlist", "artwork", "shape", "cover", "collection"),
            icon = MaterialSymbolIcon("playlist_add_check_circle"),
            route = SettingsRoutes.EXPRESSIVE_SHAPES,
            parentScreen = context.getString(R.string.settings_shapes),
            settingKey = "expressiveShapePlaylistArt"
        ))
        add(SearchableSettingItem(
            id = "shape_artist_art",
            title = context.getString(R.string.settings_shape_artist_art),
            description = context.getString(R.string.settings_shape_artist_art_desc),
            keywords = listOf("artist", "artwork", "shape", "image", "profile", "photo"),
            icon = RhythmIcons.Artist,
            route = SettingsRoutes.EXPRESSIVE_SHAPES,
            parentScreen = context.getString(R.string.settings_shapes),
            settingKey = "expressiveShapeArtistArt"
        ))
        add(SearchableSettingItem(
            id = "shape_player_controls",
            title = context.getString(R.string.settings_shape_player_controls),
            description = context.getString(R.string.settings_shape_player_controls_desc),
            keywords = listOf("player", "controls", "shape", "buttons", "play", "pause", "skip"),
            icon = MaterialSymbolIcon("play_circle_filled"),
            route = SettingsRoutes.EXPRESSIVE_SHAPES,
            parentScreen = context.getString(R.string.settings_shapes),
            settingKey = "expressiveShapePlayerControls"
        ))
        add(SearchableSettingItem(
            id = "shape_mini_player",
            title = context.getString(R.string.settings_shape_mini_player),
            description = context.getString(R.string.settings_shape_mini_player_desc),
            keywords = listOf("mini player", "artwork", "shape", "compact", "bottom bar"),
            icon = MaterialSymbolIcon("dock_to_bottom"),
            route = SettingsRoutes.EXPRESSIVE_SHAPES,
            parentScreen = context.getString(R.string.settings_shapes),
            settingKey = "expressiveShapeMiniPlayer"
        ))
    }
}

/**
 * Performs Settings Search 2.0 fuzzy matching on the settings index.
 */
fun searchSettings(query: String, index: List<SearchableSettingItem>): List<SearchableSettingItem> {
    return SettingsFuzzyMatcher.search(query, index).map { it.item }
}

/**
 * Search bar composable for settings
 */
@Composable
fun SettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onFocusChanged: (Boolean) -> Unit = {},
    hint: String = LocalContext.current.getString(R.string.search_settings_hint),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val textFieldState = rememberTextFieldState(query)
    val currentQuery by rememberUpdatedState(query)
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)

    LaunchedEffect(query) {
        if (textFieldState.text.toString() != query) {
            textFieldState.setTextAndPlaceCursorAtEnd(query)
        }
    }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .collect { newText ->
                if (newText != currentQuery) {
                    currentOnQueryChange(newText)
                }
            }
    }
    
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = RhythmIcons.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            BasicTextField(
                state = textFieldState,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .onFocusChanged { onFocusChanged(it.isFocused) },
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize
                ),
                lineLimits = TextFieldLineLimits.SingleLine,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = keyboardOptions,
                onKeyboardAction = { performDefaultAction ->
                    performDefaultAction()
                },
                decorator = { innerTextField ->
                    Box {
                        if (textFieldState.text.isEmpty()) {
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        innerTextField()
                    }
                }
            )
            
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Icon(
                    imageVector = MaterialSymbolIcon("clear"),
                    contentDescription = context.getString(R.string.clear_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            onQueryChange("")
                        }
                )
            }
        }
    }
}

/**
 * Bottom floating settings search bar with a bottom gradient blend and
 * navigation-bar / bottom-chrome aware padding.
 */
@Composable
fun SettingsFloatingSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 28.dp,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onFocusChanged: (Boolean) -> Unit = {}
) {
    val bottomChrome = LocalMiniPlayerPadding.current.calculateBottomPadding()
    val systemNav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val imeVisible = imeBottom > 0.dp
    val focusManager = LocalFocusManager.current
    var barFocused by remember { mutableStateOf(false) }
    var keyboardShownWhileFocused by remember { mutableStateOf(false) }

    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            if (barFocused) keyboardShownWhileFocused = true
        } else if (keyboardShownWhileFocused) {
            // Keyboard dismissed by the system/back: drop focus so the bar
            // doesn't keep a cursor or reopen the keyboard.
            keyboardShownWhileFocused = false
            focusManager.clearFocus()
        }
    }
    val bottomReserved = if (imeVisible) 0.dp else maxOf(bottomChrome, systemNav)
    Box(
        modifier = modifier.fillMaxWidth().imePadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp + bottomReserved)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.32f to MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                            0.68f to MaterialTheme.colorScheme.background.copy(alpha = 0.9f),
                            1f to MaterialTheme.colorScheme.background.copy(alpha = 1f)
                        )
                    )
                )
        )
        SettingsSearchBar(
            query = query,
            onQueryChange = onQueryChange,
            focusRequester = focusRequester,
            onFocusChanged = { focused ->
                barFocused = focused
                if (!focused) keyboardShownWhileFocused = false
                onFocusChanged(focused)
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = horizontalPadding)
                .padding(bottom = bottomReserved + 12.dp)
        )
    }
}

/**
 * Search results list composable
 */
@Composable
fun SettingsSearchResults(
    results: List<SearchableSettingItem>,
    onResultClick: (SearchableSettingItem) -> Unit,
    modifier: Modifier = Modifier,
    query: String = "",
    contentPadding: PaddingValues? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val appSettings = remember(context) {
        chromahub.rhythm.app.shared.data.model.AppSettings.getInstance(context)
    }
    val highlightColor = MaterialTheme.colorScheme.primary
    val matchById = remember(results, query) {
        if (query.isBlank()) emptyMap()
        else SettingsFuzzyMatcher.search(query, results).associateBy { it.item.id }
    }
    val searchListState = rememberLazyListState()
    LaunchedEffect(query, results.firstOrNull()?.id) {
        searchListState.scrollToItem(0)
    }

    val resolvedContentPadding = contentPadding ?: PaddingValues(
        top = chromahub.rhythm.app.shared.presentation.components.common.LocalCollapsibleHeaderContentPadding.current,
        bottom = 24.dp + LocalMiniPlayerPadding.current.calculateBottomPadding() + 88.dp
    )

    LazyColumn(
        state = searchListState,
        contentPadding = resolvedContentPadding,
        modifier = modifier
    ) {
        if (results.isEmpty()) {
            item {
                ExpressiveCookieEmptyState(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    title = context.getString(R.string.no_results_found),
                    subtitle = context.getString(R.string.try_different_search),
                    mainIcon = RhythmIcons.Search,
                    accentIcon = RhythmIcons.Search,
                    cornerIcon = RhythmIcons.Tune,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        } else {
            // Group results by parent screen
            val groupedResults = results.groupBy { it.parentScreen }
            
            groupedResults.forEach { (screenName, items) ->
                item(key = "group_$screenName") {
                    Spacer(modifier = Modifier.height(16.dp))

                    val materialItems = items.map { setting ->
                        val match = matchById[setting.id]
                        val inlineToggle = SettingsInlineToggleRegistry.resolve(appSettings, setting.settingKey)
                        val checkedState = inlineToggle?.stateFlow?.collectAsState()?.value
                        Material3SettingsItem(
                            icon = setting.icon,
                            settingKey = setting.settingKey,
                            settingTitle = setting.title,
                            title = {
                                Text(
                                    SettingsFuzzyMatcher.highlightMatchedText(
                                        setting.title,
                                        match?.titleMatchedRanges.orEmpty(),
                                        highlightColor
                                    )
                                )
                            },
                            description = {
                                Text(
                                    SettingsFuzzyMatcher.highlightMatchedText(
                                        setting.description,
                                        match?.descriptionMatchedRanges.orEmpty(),
                                        highlightColor
                                    )
                                )
                            },
                            trailingContent = {
                                if (inlineToggle != null && checkedState != null) {
                                    androidx.compose.foundation.layout.Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = MaterialSymbolIcon("arrow_forward_ios", filled = true),
                                            contentDescription = context.getString(R.string.cd_navigate),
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
                                        TunerAnimatedSwitch(
                                            checked = checkedState,
                                            onCheckedChange = { newValue ->
                                                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                                inlineToggle.onToggle(newValue)
                                            }
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = MaterialSymbolIcon("arrow_forward_ios", filled = true),
                                        contentDescription = context.getString(R.string.cd_navigate),
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                onResultClick(setting)
                            }
                        )
                    }

                    Material3SettingsGroup(
                        title = screenName,
                        items = materialItems,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                }
            }
            
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

/**
 * Animated full-screen results layer shown over the active settings screen.
 * Only the search bar moves with the keyboard/insets; this layer stays put.
 */
@Composable
fun SettingsSearchResultsOverlay(
    visible: Boolean,
    results: List<SearchableSettingItem>,
    query: String,
    onResultClick: (SearchableSettingItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 28.dp
) {
    // Retain the last active query/results so the exit fade never shows the
    // empty state after the query has been cleared.
    val cache = remember { SearchResultsDisplayCache() }
    val active = visible && query.isNotBlank()
    if (active) {
        cache.query = query
        cache.results = results
    }
    val displayQuery = if (active) query else cache.query
    val displayResults = if (active) results else cache.results

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(150)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            SettingsSearchResults(
                results = displayResults,
                query = displayQuery,
                onResultClick = onResultClick,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = horizontalPadding)
            )
        }
    }
}

private class SearchResultsDisplayCache {
    var query: String = ""
    var results: List<SearchableSettingItem> = emptyList()
}
