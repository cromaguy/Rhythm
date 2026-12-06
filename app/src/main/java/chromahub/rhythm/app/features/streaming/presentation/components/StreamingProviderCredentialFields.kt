/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.streaming.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedInputCard
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon

@Composable
fun StreamingProviderCredentialFields(
    requiresServerUrl: Boolean,
    serverUrl: String,
    onServerUrlChange: (String) -> Unit,
    serverUrlPlaceholder: String,
    serverUrlSupportingText: String,
    username: String,
    onUsernameChange: (String) -> Unit,
    usernameLabel: String,
    usernamePlaceholder: String,
    passwordState: TextFieldState,
    passwordPlaceholder: String,
    enabled: Boolean,
    onDiscoverClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh
) {
    val totalCount = if (requiresServerUrl) 3 else 2

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (requiresServerUrl) {
            RhythmGroupedInputCard(
                value = serverUrl,
                onValueChange = onServerUrlChange,
                label = stringResource(R.string.streaming_service_setup_server_url),
                placeholder = serverUrlPlaceholder,
                icon = MaterialSymbolIcon("dns"),
                index = 0,
                totalCount = totalCount,
                enabled = enabled,
                supportingText = serverUrlSupportingText,
                containerColor = containerColor,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Next,
                trailingContent = {
                    FilledTonalIconButton(
                        onClick = onDiscoverClick,
                        enabled = enabled,
                        shape = CircleShape,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = MaterialSymbolIcon("radar"),
                            contentDescription = stringResource(R.string.streaming_service_setup_auto_detect),
                            tint = if (enabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )
        }

        RhythmGroupedInputCard(
            value = username,
            onValueChange = onUsernameChange,
            label = usernameLabel,
            placeholder = usernamePlaceholder,
            icon = MaterialSymbolIcon("person"),
            index = if (requiresServerUrl) 1 else 0,
            totalCount = totalCount,
            enabled = enabled,
            containerColor = containerColor,
            imeAction = ImeAction.Next
        )

        RhythmGroupedInputCard(
            state = passwordState,
            label = stringResource(R.string.streaming_service_setup_password),
            placeholder = passwordPlaceholder,
            icon = MaterialSymbolIcon("lock"),
            index = totalCount - 1,
            totalCount = totalCount,
            isSecret = true,
            enabled = enabled,
            containerColor = containerColor,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        )
    }
}
