/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.dialogs

import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.Icon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.groupedBottomSheetItemShape
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.HapticType
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    song: Song? = null,
    onConfirmWithSong: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var playlistName by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var addSong by remember { mutableStateOf(song != null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = RhythmIcons.AddToPlaylist,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = context.getString(R.string.playlist_create),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { 
                        playlistName = it
                        isError = it.isBlank()
                    },
                    label = { Text(stringResource(R.string.playlist_name_field)) },
                    isError = isError,
                    supportingText = {
                        if (isError) {
                            Text(
                                text = context.getString(R.string.playlist_name_empty),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
                
                if (song != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = addSong,
                            onCheckedChange = {
                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                addSong = it
                            }
                        )
                        
                        Text(
                            text = context.getString(R.string.dialog_add_song_to_playlist, song.title),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (playlistName.isBlank()) {
                        isError = true
                    } else {
                        if (song != null && addSong) {
                            onConfirmWithSong(playlistName)
                        } else {
                            onConfirm(playlistName)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = RhythmIcons.AddToPlaylist,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_create))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Icon(
                    imageVector = RhythmIcons.Close,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.ui_cancel))
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

private data class QueueDialogOption(
    val title: String,
    val description: String,
    val icon: MaterialSymbolIcon,
    val iconTint: Color,
    val onClick: () -> Unit
)

@Composable
private fun QueueDialogOptionsGroup(
    options: List<QueueDialogOption>
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { index, option ->
            Card(
                onClick = {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                    option.onClick()
                },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = groupedBottomSheetItemShape(index, options.size),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = option.icon,
                        contentDescription = null,
                        tint = option.iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = option.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = option.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueOptionsAlertDialog(
    title: String,
    subtitle: String,
    detailText: String?,
    options: List<QueueDialogOption>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = RhythmIcons.Playlist,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (!detailText.isNullOrBlank()) {
                    Text(
                        text = detailText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                QueueDialogOptionsGroup(options = options)
            }
        },
        confirmButton = {},
        dismissButton = {
            OutlinedButton(
                onClick = {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                    onDismiss()
                }
            ) {
                Icon(
                    imageVector = RhythmIcons.Close,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.ui_cancel))
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    )
}

@Composable
fun QueueActionDialog(
    song: Song,
    queueSize: Int,
    onDismiss: () -> Unit,
    onClearAndPlay: () -> Unit,
    onAddToQueue: () -> Unit
) {
    QueueOptionsAlertDialog(
        title = stringResource(R.string.playlist_queue_not_empty),
        subtitle = pluralStringResource(R.plurals.dialog_songs_in_queue, queueSize, queueSize),
        detailText = stringResource(R.string.dialog_play_song_how, song.title),
        options = listOf(
            QueueDialogOption(
                title = stringResource(R.string.dialog_clear_and_play),
                description = stringResource(R.string.dialog_clear_and_play_desc),
                icon = RhythmIcons.Playlist,
                iconTint = MaterialTheme.colorScheme.primary,
                onClick = onClearAndPlay
            ),
            QueueDialogOption(
                title = stringResource(R.string.dialog_add_to_queue),
                description = stringResource(R.string.dialog_add_to_queue_desc),
                icon = RhythmIcons.AddToPlaylist,
                iconTint = MaterialTheme.colorScheme.secondary,
                onClick = onAddToQueue
            )
        ),
        onDismiss = onDismiss
    )
}

@Composable
fun QueueListActionDialog(
    queueSize: Int,
    incomingCount: Int,
    sourceLabel: String?,
    onDismiss: () -> Unit,
    onReplaceQueue: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToEnd: () -> Unit
) {
    QueueOptionsAlertDialog(
        title = stringResource(R.string.list_queue_action_dialog_title),
        subtitle = pluralStringResource(
            R.plurals.list_queue_action_dialog_body,
            queueSize,
            queueSize,
            incomingCount
        ),
        detailText = sourceLabel?.takeIf { it.isNotBlank() }?.let { label ->
            stringResource(R.string.list_queue_action_source, label)
        },
        options = listOf(
            QueueDialogOption(
                title = stringResource(R.string.list_queue_action_replace_title),
                description = stringResource(R.string.list_queue_action_replace_desc),
                icon = RhythmIcons.Playlist,
                iconTint = MaterialTheme.colorScheme.primary,
                onClick = onReplaceQueue
            ),
            QueueDialogOption(
                title = stringResource(R.string.list_queue_action_play_next_title),
                description = stringResource(R.string.list_queue_action_play_next_desc),
                icon = RhythmIcons.Play,
                iconTint = MaterialTheme.colorScheme.secondary,
                onClick = onPlayNext
            ),
            QueueDialogOption(
                title = stringResource(R.string.list_queue_action_add_end_title),
                description = stringResource(R.string.list_queue_action_add_end_desc),
                icon = RhythmIcons.AddToPlaylist,
                iconTint = MaterialTheme.colorScheme.tertiary,
                onClick = onAddToEnd
            )
        ),
        onDismiss = onDismiss
    )
}
