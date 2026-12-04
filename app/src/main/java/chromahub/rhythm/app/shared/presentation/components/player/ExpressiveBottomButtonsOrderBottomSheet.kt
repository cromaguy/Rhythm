/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
package chromahub.rhythm.app.shared.presentation.components.player

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.AdaptiveSheetScrollContainer
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.RhythmAdaptiveModalSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SheetAdaptiveType
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.StandardBottomSheetHeader
import chromahub.rhythm.app.shared.presentation.components.common.DragDropLazyColumn
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveButtonGroup
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonWeighted
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils
import kotlinx.coroutines.launch

internal fun groupedPlayerButtonItemShape(index: Int, totalCount: Int): RoundedCornerShape {
    return when {
        totalCount <= 1 -> RoundedCornerShape(24.dp)
        index == 0 -> RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp,
            bottomStart = 8.dp,
            bottomEnd = 8.dp
        )
        index == totalCount - 1 -> RoundedCornerShape(
            topStart = 8.dp,
            topEnd = 8.dp,
            bottomStart = 24.dp,
            bottomEnd = 24.dp
        )
        else -> RoundedCornerShape(8.dp)
    }
}

internal data class PlayerButtonDescriptor(
    val title: String,
    val icon: MaterialSymbolIcon
)

internal fun resolvePlayerButtonDescriptor(
    context: android.content.Context,
    buttonId: String
): PlayerButtonDescriptor {
    return when (buttonId) {
        "LYRICS" -> PlayerButtonDescriptor(
            title = context.getString(R.string.player_chip_lyrics),
            icon = RhythmIcons.Player.Lyrics
        )
        "FAVORITE" -> PlayerButtonDescriptor(
            title = context.getString(R.string.expressiveplayerscreen_favorite),
            icon = MaterialSymbolIcon("thumb_up", filled = true)
        )
        "BOOKMARK" -> PlayerButtonDescriptor(
            title = context.getString(R.string.audio_bookmarks_title),
            icon = MaterialSymbolIcon("bookmark", filled = true)
        )
        "DEVICE" -> PlayerButtonDescriptor(
            title = context.getString(R.string.expressiveplayerscreen_device),
            icon = RhythmIcons.SpeakerFilled
        )
        "QUEUE" -> PlayerButtonDescriptor(
            title = context.getString(R.string.bottomsheet_queue),
            icon = RhythmIcons.Queue
        )
        "MORE" -> PlayerButtonDescriptor(
            title = context.getString(R.string.libraryscreen_more_actions),
            icon = RhythmIcons.More
        )
        "SHUFFLE" -> PlayerButtonDescriptor(
            title = context.getString(R.string.action_shuffle),
            icon = RhythmIcons.Player.Shuffle
        )
        "REPEAT" -> PlayerButtonDescriptor(
            title = context.getString(R.string.player_chip_repeat),
            icon = RhythmIcons.Player.Repeat
        )
        "EQUALIZER" -> PlayerButtonDescriptor(
            title = context.getString(R.string.equalizer),
            icon = MaterialSymbolIcon("graphic_eq", filled = true)
        )
        "SPEED" -> PlayerButtonDescriptor(
            title = context.getString(R.string.player_chip_speed),
            icon = MaterialSymbolIcon("tune", filled = true)
        )
        "SLEEP_TIMER" -> PlayerButtonDescriptor(
            title = context.getString(R.string.sleep_timer),
            icon = RhythmIcons.AccessTime
        )
        "ADD_TO_PLAYLIST" -> PlayerButtonDescriptor(
            title = context.getString(R.string.bottomsheet_add_to_playlist),
            icon = RhythmIcons.AddToPlaylist
        )
        "ALBUM" -> PlayerButtonDescriptor(
            title = context.getString(R.string.player_chip_album),
            icon = RhythmIcons.Music.Album
        )
        "ARTIST" -> PlayerButtonDescriptor(
            title = context.getString(R.string.player_chip_artist),
            icon = RhythmIcons.Music.Artist
        )
        "SONG_INFO" -> PlayerButtonDescriptor(
            title = context.getString(R.string.action_song_info),
            icon = RhythmIcons.Info
        )
        "SHARE" -> PlayerButtonDescriptor(
            title = context.getString(R.string.extrasheet_share_file),
            icon = RhythmIcons.Share
        )
        else -> PlayerButtonDescriptor(
            title = buttonId,
            icon = RhythmIcons.Edit
        )
    }
}

@Composable
fun ExpressiveBottomButtonsOrderBottomSheet(
    onDismiss: () -> Unit,
    appSettings: AppSettings,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    initialModeIndex: Int = 0
) {
    val context = LocalContext.current
    val normalOrder by appSettings.expressiveBottomButtonsNormal.collectAsState()
    val hiddenNormal by appSettings.expressiveHiddenBottomButtonsNormal.collectAsState()
    val mergeOrder by appSettings.expressiveBottomButtonsMerge.collectAsState()
    val hiddenMerge by appSettings.expressiveHiddenBottomButtonsMerge.collectAsState()

    var selectedModeIndex by remember { mutableIntStateOf(initialModeIndex.coerceIn(0, 1)) }

    val normalEditableIds = remember {
        appSettings.allExpressiveBottomButtons
            .filterNot { it in AppSettings.fixedBottomButtonsNormal }
            .filterNot { it == "MORE" }
    }
    val mergeIds = appSettings.allExpressiveBottomButtons

    fun buildNormalEditable(order: List<String>, hidden: Set<String>): List<String> {
        val ordered = order.filter { it in normalEditableIds }.distinct()
        val visible = ordered.filterNot { hidden.contains(it) }
        val result = (visible + ordered.filterNot { visible.contains(it) }).toMutableList()
        normalEditableIds.forEach { if (!result.contains(it)) result.add(it) }
        return result
    }

    fun buildMergeEditable(order: List<String>, hidden: Set<String>): List<String> {
        val ordered = order.filter { it in mergeIds }.distinct()
        val visible = ordered.filterNot { hidden.contains(it) }
        val result = (visible + ordered.filterNot { visible.contains(it) }).toMutableList()
        mergeIds.forEach { if (!result.contains(it)) result.add(it) }
        return result
    }

    var normalEditable by remember(normalOrder, hiddenNormal) {
        mutableStateOf(buildNormalEditable(normalOrder, hiddenNormal))
    }
    var mergeEditable by remember(mergeOrder, hiddenMerge) {
        mutableStateOf(buildMergeEditable(mergeOrder, hiddenMerge))
    }

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val scope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()

    val isNormalMode = selectedModeIndex == 0
    val displayList = if (isNormalMode) {
        listOf("LYRICS", "FAVORITE") + normalEditable + "MORE"
    } else {
        mergeEditable
    }
    val lockedIndices: Set<Int> = if (isNormalMode) {
        setOf(0, 1, displayList.lastIndex)
    } else {
        emptySet()
    }
    val maxVisible = if (isNormalMode) {
        AppSettings.MAX_EXPRESSIVE_BOTTOM_PINS_NORMAL
    } else {
        AppSettings.MAX_EXPRESSIVE_BOTTOM_BUTTONS_MERGE
    }
    val editableList = if (isNormalMode) normalEditable else mergeEditable
    val visibleCount = editableList.take(maxVisible).size

    RhythmAdaptiveModalSheet(
        adaptiveType = SheetAdaptiveType.AUTO_DIALOG,
        lazyListState = lazyListState,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.primary
            )
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
    ) {
        StandardBottomSheetHeader(
            title = context.getString(R.string.expressive_bottom_buttons_title),
            subtitle = context.getString(R.string.expressive_bottom_buttons_desc),
            visible = true,
            trailingContent = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "$visibleCount / $maxVisible",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                ExpressiveButtonGroup(
                    items = listOf(
                        stringResource(R.string.expressive_bottom_buttons_normal_tab),
                        stringResource(R.string.expressive_bottom_buttons_merge_tab)
                    ),
                    selectedIndex = selectedModeIndex,
                    onItemClick = { index ->
                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                        selectedModeIndex = index
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            AdaptiveSheetScrollContainer(
                lazyListState = lazyListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { endPadding ->
                DragDropLazyColumn(
                    items = displayList,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp + endPadding),
                    lazyListState = lazyListState,
                    onMove = { fromIndex, toIndex ->
                        if (fromIndex !in lockedIndices) {
                            val safeTo = toIndex.coerceIn(0, displayList.lastIndex)
                            if (safeTo !in lockedIndices && safeTo != fromIndex) {
                                val updated = displayList.toMutableList()
                                val moved = updated.removeAt(fromIndex)
                                updated.add(safeTo, moved)
                                if (isNormalMode) {
                                    normalEditable = updated.subList(2, updated.lastIndex).toList()
                                } else {
                                    mergeEditable = updated
                                }
                            }
                        }
                    },
                    itemKey = { "${selectedModeIndex}_$it" }
                ) { buttonId, isDragging, index ->
                    val descriptor = resolvePlayerButtonDescriptor(context, buttonId)
                    val isLocked = index in lockedIndices
                    val isVisible = isLocked || if (isNormalMode) {
                        (index - 2) < maxVisible
                    } else {
                        index < maxVisible
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDragging) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ),
                        shape = groupedPlayerButtonItemShape(index, displayList.size)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isVisible && !isLocked) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isVisible && !isLocked) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            }
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = descriptor.icon,
                                    contentDescription = null,
                                    tint = if (isVisible) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    },
                                    modifier = Modifier.size(24.dp)
                                )

                                Text(
                                    text = descriptor.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isVisible) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isLocked) {
                                        MaterialSymbolIcon("lock", filled = true)
                                    } else if (isVisible) {
                                        RhythmIcons.Visibility
                                    } else {
                                        RhythmIcons.VisibilityOff
                                    },
                                    contentDescription = if (isLocked) null else stringResource(R.string.drag_to_reorder),
                                    tint = if (isLocked) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    } else if (isVisible) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    },
                                    modifier = Modifier.size(20.dp)
                                )

                                if (!isLocked) {
                                    Icon(
                                        imageVector = RhythmIcons.DragHandle,
                                        contentDescription = stringResource(R.string.drag_to_reorder),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .size(24.dp)
                                            .padding(horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 3.dp
            ) {
                RhythmGroupedButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    size = RhythmButtonSize.Large
                ) {
                    RhythmButtonWeighted(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                            if (isNormalMode) {
                                appSettings.resetExpressiveBottomButtonsNormal()
                                normalEditable = buildNormalEditable(
                                    appSettings.defaultExpressiveBottomButtonsNormal + normalEditableIds,
                                    emptySet()
                                )
                            } else {
                                appSettings.resetExpressiveBottomButtonsMerge()
                                mergeEditable = buildMergeEditable(
                                    appSettings.defaultExpressiveBottomButtonsMerge + mergeIds,
                                    emptySet()
                                )
                            }
                        },
                        weight = 1f,
                        isFirst = true,
                        icon = MaterialSymbolIcon("restart_alt"),
                        text = context.getString(R.string.bottomsheet_reset)
                    )

                    RhythmButtonWeighted(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                            appSettings.setExpressiveBottomButtonsNormal(normalEditable)
                            appSettings.setExpressiveHiddenBottomButtonsNormal(
                                normalEditable
                                    .drop(AppSettings.MAX_EXPRESSIVE_BOTTOM_PINS_NORMAL)
                                    .toSet()
                            )
                            appSettings.setExpressiveBottomButtonsMerge(mergeEditable)
                            appSettings.setExpressiveHiddenBottomButtonsMerge(
                                mergeEditable
                                    .drop(AppSettings.MAX_EXPRESSIVE_BOTTOM_BUTTONS_MERGE)
                                    .toSet()
                            )
                            scope.launch {
                                sheetState.hide()
                            }.invokeOnCompletion {
                                if (!sheetState.isVisible) {
                                    onDismiss()
                                }
                            }
                        },
                        weight = 1f,
                        isLast = true,
                        icon = RhythmIcons.Check,
                        text = context.getString(R.string.bottomsheet_save)
                    )
                }
            }
        }
    }
}
