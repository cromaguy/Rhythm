/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package chromahub.rhythm.app.shared.presentation.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsGroup
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsItem
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.groupedBottomSheetItemShape
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveButtonGroup
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeBlendMode
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeEffectTrigger
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeRegistry
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeSelectionMode
import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import chromahub.rhythm.app.ui.theme.rememberSettingsMasterCardShape
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils
import java.time.LocalDate

@Composable
fun RhythmThemesSettingsScreen(
    onBackClick: () -> Unit,
    onNavigateTo: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val appSettings = AppSettings.getInstance(context)
    val uiPrefs = remember(appSettings) { appSettings.uiPrefs }
    val haptic = LocalHapticFeedback.current

    val rhythmThemesMode by uiPrefs.rhythmThemesMode.collectAsState()
    val rhythmThemesSelectedId by uiPrefs.rhythmThemesSelectedId.collectAsState()
    val rhythmThemesBlendMode by uiPrefs.rhythmThemesBlendMode.collectAsState()
    val rhythmThemesEffectsEnabled by uiPrefs.rhythmThemesEffectsEnabled.collectAsState()
    val rhythmThemesSoundsEnabled by uiPrefs.rhythmThemesSoundsEnabled.collectAsState()
    val batterySaverEnabled by appSettings.batterySaverEnabled.collectAsState()

    val today = remember { LocalDate.now() }
    val resolvedMode = RhythmThemeSelectionMode.fromStorage(rhythmThemesMode)
    val resolvedBlendMode = RhythmThemeBlendMode.fromStorage(rhythmThemesBlendMode)
    val isEnabled = resolvedMode != RhythmThemeSelectionMode.OFF

    val activePack = remember(resolvedMode, rhythmThemesSelectedId, today) {
        RhythmThemeRegistry.resolvePack(
            today = today,
            mode = resolvedMode,
            manualPackId = rhythmThemesSelectedId
        )
    }

    val effectsActive = rhythmThemesEffectsEnabled && !batterySaverEnabled
    val canPreviewEffect = activePack != null && effectsActive

    CollapsibleHeaderScreen(
        title = stringResource(R.string.exp_section_rhythm_themes),
        showBackButton = true,
        onBackClick = onBackClick,
        headerContent = {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isEnabled) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                ),
                shape = rememberSettingsMasterCardShape(isEnabled),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Icon(
                        imageVector = MaterialSymbolIcon("auto_awesome", filled = isEnabled),
                        contentDescription = null,
                        tint = if (isEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(35.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = stringResource(
                            if (isEnabled) R.string.status_active else R.string.status_disabled
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TunerAnimatedSwitch(
                        checked = isEnabled,
                        onCheckedChange = { enabled ->
                            uiPrefs.setRhythmThemesMode(
                                if (enabled) RhythmThemeSelectionMode.AUTO.name
                                else RhythmThemeSelectionMode.OFF.name
                            )
                        }
                    )
                }
            }
        }
    ) { modifier ->
        LazyColumn(
            contentPadding = PaddingValues(top = chromahub.rhythm.app.shared.presentation.components.common.LocalCollapsibleHeaderContentPadding.current, bottom = 24.dp + LocalMiniPlayerPadding.current.calculateBottomPadding() + LocalSettingsSearchBarBottomPadding.current),
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp)
        ) {
            item(key = "rhythm_themes_controls") {
                AnimatedVisibility(
                    visible = isEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val packs = RhythmThemeRegistry.packs
                    val settingItems = listOf(
                        Material3SettingsItem(
                            icon = MaterialSymbolIcon("event_repeat"),
                            title = { Text(stringResource(R.string.rhythm_themes_mode_title)) },
                            description = {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(stringResource(R.string.rhythm_themes_mode_desc))
                                    Spacer(modifier = Modifier.height(10.dp))
                                    ExpressiveButtonGroup(
                                        items = listOf(
                                            stringResource(R.string.rhythm_themes_mode_auto_short),
                                            stringResource(R.string.rhythm_themes_mode_manual_short)
                                        ),
                                        selectedIndex = if (resolvedMode == RhythmThemeSelectionMode.MANUAL) 1 else 0,
                                        onItemClick = { index ->
                                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                            uiPrefs.setRhythmThemesMode(
                                                if (index == 1) RhythmThemeSelectionMode.MANUAL.name
                                                else RhythmThemeSelectionMode.AUTO.name
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        ),
                        Material3SettingsItem(
                            icon = MaterialSymbolIcon("style"),
                            title = { Text(stringResource(R.string.exp_rhythm_themes_packs_header)) },
                            description = {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(stringResource(R.string.rhythm_themes_packs_desc))
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        packs.forEachIndexed { index, pack ->
                                            val isManualSelected = resolvedMode == RhythmThemeSelectionMode.MANUAL &&
                                                RhythmThemeRegistry.findById(rhythmThemesSelectedId)?.id == pack.id
                                            val isAutoActive = resolvedMode == RhythmThemeSelectionMode.AUTO &&
                                                activePack?.id == pack.id
                                            Card(
                                                onClick = {
                                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                                    uiPrefs.setRhythmThemesSelectedId(pack.id)
                                                    uiPrefs.setRhythmThemesMode(RhythmThemeSelectionMode.MANUAL.name)
                                                },
                                                colors = CardDefaults.cardColors(
                                                    containerColor = if (isManualSelected) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                                    }
                                                ),
                                                shape = groupedBottomSheetItemShape(index, packs.size),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = stringResource(pack.titleRes),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isManualSelected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (pack.scheduleLabel.isNotBlank()) {
                                                        Text(
                                                            text = pack.scheduleLabel,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (isManualSelected) {
                                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            }
                                                        )
                                                    }
                                                    if (isManualSelected || isAutoActive) {
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Icon(
                                                            imageVector = RhythmIcons.CheckCircle,
                                                            contentDescription = stringResource(R.string.cd_selected),
                                                            tint = if (isManualSelected) {
                                                                MaterialTheme.colorScheme.onPrimaryContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.primary
                                                            },
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        ),
                        Material3SettingsItem(
                            icon = MaterialSymbolIcon("palette"),
                            title = { Text(stringResource(R.string.exp_rhythm_themes_blend_style)) },
                            description = {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(stringResource(R.string.rhythm_themes_blend_desc))
                                    Spacer(modifier = Modifier.height(10.dp))
                                    ExpressiveButtonGroup(
                                        items = listOf(
                                            stringResource(R.string.rhythm_themes_blend_full_short),
                                            stringResource(R.string.rhythm_themes_blend_tint_short)
                                        ),
                                        selectedIndex = if (resolvedBlendMode == RhythmThemeBlendMode.TINT_EXISTING) 1 else 0,
                                        onItemClick = { index ->
                                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                            uiPrefs.setRhythmThemesBlendMode(
                                                if (index == 1) RhythmThemeBlendMode.TINT_EXISTING.name
                                                else RhythmThemeBlendMode.FULL_PALETTE.name
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        ),
                        Material3SettingsItem(
                            icon = MaterialSymbolIcon("blur_on"),
                            title = { Text(stringResource(R.string.exp_rhythm_themes_effects)) },
                            description = {
                                Text(
                                    text = if (batterySaverEnabled) {
                                        stringResource(R.string.exp_rhythm_themes_effects_battery_saver)
                                    } else {
                                        stringResource(R.string.exp_rhythm_themes_effects_desc)
                                    }
                                )
                            },
                            trailingContent = {
                                TunerAnimatedSwitch(
                                    checked = rhythmThemesEffectsEnabled && !batterySaverEnabled,
                                    onCheckedChange = { enabled ->
                                        if (!batterySaverEnabled) {
                                            uiPrefs.setRhythmThemesEffectsEnabled(enabled)
                                        }
                                    },
                                    enabled = !batterySaverEnabled
                                )
                            },
                            onClick = {
                                if (!batterySaverEnabled) {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    uiPrefs.setRhythmThemesEffectsEnabled(!rhythmThemesEffectsEnabled)
                                }
                            }
                        ),
                        Material3SettingsItem(
                            icon = MaterialSymbolIcon("volume_up"),
                            title = { Text(stringResource(R.string.exp_rhythm_themes_sounds)) },
                            description = { Text(stringResource(R.string.exp_rhythm_themes_sounds_desc)) },
                            trailingContent = {
                                TunerAnimatedSwitch(
                                    checked = rhythmThemesSoundsEnabled && effectsActive,
                                    onCheckedChange = { enabled ->
                                        if (effectsActive) {
                                            uiPrefs.setRhythmThemesSoundsEnabled(enabled)
                                        }
                                    },
                                    enabled = effectsActive
                                )
                            },
                            onClick = {
                                if (effectsActive) {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    uiPrefs.setRhythmThemesSoundsEnabled(!rhythmThemesSoundsEnabled)
                                }
                            }
                        )
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Material3SettingsGroup(
                            title = stringResource(R.string.rhythm_themes_configuration),
                            items = settingItems,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )

                        FilledTonalButton(
                            onClick = {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                RhythmThemeEffectTrigger.triggerPreviewBurst()
                            },
                            enabled = canPreviewEffect,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Icon(
                                imageVector = MaterialSymbolIcon("play_arrow", filled = true),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (canPreviewEffect) {
                                    stringResource(R.string.exp_rhythm_themes_test_effect)
                                } else {
                                    stringResource(R.string.exp_rhythm_themes_test_effect_unavailable)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }
}
