/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.presentation.components.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.ui.theme.ActiveItemShape
import chromahub.rhythm.app.core.domain.library.LibraryTabPolicy
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.AdaptiveSheetScrollContainer
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.RhythmAdaptiveModalSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SheetAdaptiveType
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.StandardBottomSheetHeader
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.groupedBottomSheetItemShape
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils

internal fun resolveLibraryTabDisplayInfo(
    context: Context,
    tabId: String
): Pair<String, MaterialSymbolIcon> = when (tabId) {
    "SONGS" -> context.getString(R.string.settings_tab_songs) to RhythmIcons.HeadphonesFilled
    "LIKED" -> context.getString(R.string.settings_tab_liked) to RhythmIcons.FavoriteFilled
    "PLAYLISTS" -> context.getString(R.string.settings_tab_playlists) to RhythmIcons.PlaylistFilled
    "ALBUMS" -> context.getString(R.string.settings_tab_albums) to RhythmIcons.Music.Album
    "ARTISTS" -> context.getString(R.string.settings_tab_artists) to RhythmIcons.Artist
    "ALBUM_ARTISTS" -> context.getString(R.string.settings_tab_album_artists) to MaterialSymbolIcon("person_pin")
    "DATES" -> context.getString(R.string.settings_tab_dates) to MaterialSymbolIcon("calendar_today")
    "EXPLORER" -> context.getString(R.string.settings_tab_explorer) to RhythmIcons.Folder
    else -> tabId to RhythmIcons.Music.Song
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefaultLibraryTabBottomSheet(
    onDismiss: () -> Unit,
    appSettings: AppSettings,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        confirmValueChange = { true },
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val tabOrder by appSettings.libraryTabOrder.collectAsState()
    val hiddenTabs by appSettings.hiddenLibraryTabs.collectAsState()
    val appMode by appSettings.appMode.collectAsState()
    val unifiedLibraryEnabled by appSettings.unifiedLibraryEnabled.collectAsState()
    val currentDefaultTab by appSettings.defaultLibraryTab.collectAsState()

    val visibleTabIds = LibraryTabPolicy.resolveVisibleTabIds(
        tabOrder = tabOrder,
        hiddenTabs = hiddenTabs,
        isStreamingMode = appMode == "STREAMING",
        unifiedLibraryEnabled = unifiedLibraryEnabled
    )

    val options = buildList {
        add(
            LibraryTabPolicy.DEFAULT_LANDING_TAB_AUTO to Triple(
                stringResource(R.string.settings_default_library_tab_auto),
                stringResource(R.string.settings_default_library_tab_auto_desc),
                MaterialSymbolIcon("auto_awesome")
            )
        )
        visibleTabIds.forEach { tabId ->
            val (label, icon) = resolveLibraryTabDisplayInfo(context, tabId)
            add(tabId to Triple(label, "", icon))
        }
    }

    RhythmAdaptiveModalSheet(
        adaptiveType = SheetAdaptiveType.COMPACT_DIALOG,
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth(),
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.primary
            )
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        StandardBottomSheetHeader(
            title = stringResource(R.string.settings_default_library_tab),
            subtitle = stringResource(R.string.settings_default_library_tab_auto_desc),
            visible = true
        )

        val scrollState = rememberScrollState()
        AdaptiveSheetScrollContainer(
            scrollState = scrollState,
            modifier = Modifier.fillMaxWidth()
        ) { endPadding ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(start = 24.dp, end = 24.dp + endPadding, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val effectiveSelected = LibraryTabPolicy.sanitizeDefaultLandingTab(currentDefaultTab)
                options.forEachIndexed { index, (tabId, info) ->
                    val (title, description, icon) = info
                    val isSelected = effectiveSelected == tabId
                    Card(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            appSettings.setDefaultLibraryTab(tabId)
                            onDismiss()
                        },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        shape = if (isSelected) ActiveItemShape else groupedBottomSheetItemShape(index, options.size),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected)
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(if (isSelected) 28.dp else 24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected)
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    else
                                        MaterialTheme.colorScheme.onSurface
                                )
                                if (description.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected)
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        else
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(12.dp))
                                Icon(
                                    imageVector = MaterialSymbolIcon("check"),
                                    contentDescription = null,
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
