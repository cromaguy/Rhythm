/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.groupedBottomSheetItemShape
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun RhythmGroupedInputCard(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: MaterialSymbolIcon,
    index: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
    isSecret: Boolean = false,
    enabled: Boolean = true,
    digitsOnly: Boolean = false,
    maxLength: Int? = null,
    supportingText: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape: Shape? = null,
    horizontalPadding: Dp = 18.dp,
    verticalPadding: Dp = 14.dp,
    fieldSpacing: Dp = 14.dp,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    val textState = rememberTextFieldState(value)
    LaunchedEffect(value) {
        if (textState.text.toString() != value) {
            textState.setTextAndPlaceCursorAtEnd(value)
        }
    }
    LaunchedEffect(textState, digitsOnly, maxLength) {
        snapshotFlow { textState.text.toString() }
            .distinctUntilChanged()
            .collect { current ->
                var filtered = if (digitsOnly) current.filter { it.isDigit() } else current
                if (maxLength != null && filtered.length > maxLength) {
                    filtered = filtered.take(maxLength)
                }
                if (filtered != current) {
                    textState.setTextAndPlaceCursorAtEnd(filtered)
                }
                onValueChange(filtered)
            }
    }

    RhythmGroupedInputCard(
        state = textState,
        label = label,
        placeholder = placeholder,
        icon = icon,
        index = index,
        totalCount = totalCount,
        modifier = modifier,
        isSecret = isSecret,
        enabled = enabled,
        supportingText = supportingText,
        containerColor = containerColor,
        shape = shape,
        horizontalPadding = horizontalPadding,
        verticalPadding = verticalPadding,
        fieldSpacing = fieldSpacing,
        keyboardType = keyboardType,
        imeAction = imeAction,
        trailingContent = trailingContent
    )
}

@Composable
fun RhythmGroupedInputCard(
    state: TextFieldState,
    label: String,
    placeholder: String,
    icon: MaterialSymbolIcon,
    index: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
    isSecret: Boolean = false,
    enabled: Boolean = true,
    supportingText: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape: Shape? = null,
    horizontalPadding: Dp = 18.dp,
    verticalPadding: Dp = 14.dp,
    fieldSpacing: Dp = 14.dp,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    var revealed by remember { mutableStateOf(false) }

    val decorator = TextFieldDecorator { innerTextField ->
        Box(modifier = Modifier.fillMaxWidth()) {
            if (state.text.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            innerTextField()
        }
    }

    Card(
        shape = shape ?: groupedBottomSheetItemShape(index, totalCount),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(fieldSpacing)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val fieldTextColor = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                }
                if (isSecret) {
                    BasicSecureTextField(
                        state = state,
                        enabled = enabled,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = fieldTextColor),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                        textObfuscationMode = if (revealed) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                        modifier = Modifier.fillMaxWidth(),
                        decorator = decorator
                    )
                } else {
                    BasicTextField(
                        state = state,
                        enabled = enabled,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = fieldTextColor),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                        modifier = Modifier.fillMaxWidth(),
                        decorator = decorator
                    )
                }
                if (!supportingText.isNullOrBlank()) {
                    Text(
                        text = supportingText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            trailingContent?.invoke(this)
            if (isSecret && state.text.isNotEmpty()) {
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
            if (enabled && state.text.isNotEmpty()) {
                IconButton(
                    onClick = { state.clearText() },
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
