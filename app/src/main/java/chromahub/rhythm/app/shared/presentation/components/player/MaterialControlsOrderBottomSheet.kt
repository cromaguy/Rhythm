/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
package chromahub.rhythm.app.shared.presentation.components.player

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonWeighted
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.screens.player.MaterialPlayerControlsPolicy
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils
import kotlinx.coroutines.launch

@Composable
fun MaterialControlsOrderBottomSheet(
    onDismiss: () -> Unit,
    appSettings: AppSettings,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    val context = LocalContext.current
    val centerOrder by appSettings.materialTopActions.collectAsState()
    val hiddenCenter by appSettings.materialHiddenTopActions.collectAsState()

    fun buildEditableOrder(order: List<String>, hidden: Set<String>): List<String> {
        val sanitized = MaterialPlayerControlsPolicy.sanitizeCenterOrderList(order)
        val visible = MaterialPlayerControlsPolicy.resolveVisibleCenterActions(order, hidden)
        val result = (visible + sanitized.filterNot { visible.contains(it) }).toMutableList()
        MaterialPlayerControlsPolicy.ALL_CUSTOMIZABLE_CENTER_ACTIONS.forEach { action ->
            if (!result.contains(action)) result.add(action)
        }
        return result
    }

    var editableOrder by remember(centerOrder, hiddenCenter) {
        mutableStateOf(buildEditableOrder(centerOrder, hiddenCenter))
    }

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val scope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()

    val fullList = listOf(MaterialPlayerControlsPolicy.FIXED_LEFT_ACTION) +
        editableOrder +
        MaterialPlayerControlsPolicy.FIXED_RIGHT_ACTION
    val lockedLeftIndex = 0
    val lockedRightIndex = fullList.lastIndex
    val visibleCenterCount = editableOrder
        .take(MaterialPlayerControlsPolicy.MAX_CENTER_ACTIONS)
        .size

    RhythmAdaptiveModalSheet(
        adaptiveType = SheetAdaptiveType.AUTO_DIALOG,
        lazyListState = lazyListState,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.primary)
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
    ) {
        StandardBottomSheetHeader(
            title = context.getString(R.string.material_controls_order_title),
            subtitle = context.getString(R.string.material_controls_order_desc),
            visible = true,
            trailingContent = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "$visibleCenterCount / ${MaterialPlayerControlsPolicy.MAX_CENTER_ACTIONS}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            AdaptiveSheetScrollContainer(
                lazyListState = lazyListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { endPadding ->
                DragDropLazyColumn(
                    items = fullList,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp + endPadding),
                    lazyListState = lazyListState,
                    onMove = { fromIndex, toIndex ->
                        if (fromIndex > lockedLeftIndex && fromIndex < lockedRightIndex) {
                            val safeTo = toIndex.coerceIn(lockedLeftIndex + 1, lockedRightIndex - 1)
                            if (safeTo != fromIndex) {
                                val updated = fullList.toMutableList()
                                val moved = updated.removeAt(fromIndex)
                                updated.add(safeTo, moved)
                                editableOrder = updated.subList(
                                    lockedLeftIndex + 1,
                                    lockedRightIndex
                                ).toList()
                            }
                        }
                    },
                    itemKey = { it }
                ) { buttonId, isDragging, index ->
                    val descriptor = resolvePlayerButtonDescriptor(context, buttonId)
                    val isLocked = index == lockedLeftIndex || index == lockedRightIndex
                    val isVisible = isLocked || (index - lockedLeftIndex) <= MaterialPlayerControlsPolicy.MAX_CENTER_ACTIONS

                    ControlOrderRow(
                        descriptor = descriptor,
                        index = index,
                        totalCount = fullList.size,
                        isDragging = isDragging,
                        isLocked = isLocked,
                        isVisible = isVisible
                    )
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
                            appSettings.resetMaterialTopActions()
                            editableOrder = buildEditableOrder(
                                MaterialPlayerControlsPolicy.sanitizeCenterOrder(null),
                                MaterialPlayerControlsPolicy.DEFAULT_HIDDEN_CENTER_ACTIONS
                            )
                        },
                        weight = 1f,
                        isFirst = true,
                        icon = MaterialSymbolIcon("restart_alt"),
                        text = context.getString(R.string.bottomsheet_reset)
                    )

                    RhythmButtonWeighted(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                            appSettings.setMaterialTopActions(editableOrder)
                            appSettings.setMaterialHiddenTopActions(
                                editableOrder
                                    .drop(MaterialPlayerControlsPolicy.MAX_CENTER_ACTIONS)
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

@Composable
private fun ControlOrderRow(
    descriptor: PlayerButtonDescriptor,
    index: Int,
    totalCount: Int,
    isDragging: Boolean,
    isLocked: Boolean,
    isVisible: Boolean
) {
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
        shape = groupedPlayerButtonItemShape(index, totalCount)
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
