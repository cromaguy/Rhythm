/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.streaming.presentation.components

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import chromahub.rhythm.app.R
import chromahub.rhythm.app.infrastructure.network.LocalNetworkAccessPolicy
import chromahub.rhythm.app.util.findActivity

@Stable
class LocalNetworkPermissionController internal constructor(
    private val context: Context,
    private val launchPermissionRequest: () -> Unit,
    private val hasPromptedProvider: () -> Boolean,
    private val markPrompted: () -> Unit,
    private val onRunOrPrompt: (String, () -> Unit, () -> Unit) -> Unit,
    hasPermissionInitial: Boolean
) {
    var hasPermission by mutableStateOf(hasPermissionInitial)
        internal set

    fun needsPermissionForUrl(serverUrl: String): Boolean {
        return LocalNetworkAccessPolicy.needsLocalNetworkPermission(context, serverUrl)
    }

    fun connectWithPermissionCheck(
        serverUrl: String,
        onDenied: () -> Unit = {},
        onConnect: () -> Unit
    ) {
        onRunOrPrompt(serverUrl, onDenied, onConnect)
    }

    fun shouldOpenSettingsDirectly(): Boolean {
        if (hasPermission) return false
        val activity = context.findActivity() ?: return false
        val canShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            LocalNetworkAccessPolicy.ACCESS_LOCAL_NETWORK_PERMISSION
        )
        return hasPromptedProvider() && !canShowRationale
    }

    fun requestOrOpenSettings() {
        if (LocalNetworkAccessPolicy.hasLocalNetworkPermission(context)) {
            hasPermission = true
            return
        }
        if (shouldOpenSettingsDirectly()) {
            LocalNetworkAccessPolicy.openAppSettings(context)
        } else {
            markPrompted()
            launchPermissionRequest()
        }
    }
}

@Composable
fun rememberLocalNetworkPermissionController(
    onPermissionGrantedOnResume: (() -> Unit)? = null
): LocalNetworkPermissionController {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPromptedOnce by rememberSaveable { mutableStateOf(false) }
    var pendingConnectAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingDeniedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    lateinit var controller: LocalNetworkPermissionController

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        controller.hasPermission = granted || LocalNetworkAccessPolicy.hasLocalNetworkPermission(context)
        val onAllow = pendingConnectAction
        val onDeny = pendingDeniedAction
        pendingConnectAction = null
        pendingDeniedAction = null
        if (controller.hasPermission) {
            onAllow?.invoke() ?: onPermissionGrantedOnResume?.invoke()
        } else {
            onDeny?.invoke()
        }
    }

    controller = remember(context) {
        LocalNetworkPermissionController(
            context = context,
            launchPermissionRequest = {
                launcher.launch(LocalNetworkAccessPolicy.ACCESS_LOCAL_NETWORK_PERMISSION)
            },
            hasPromptedProvider = { hasPromptedOnce },
            markPrompted = { hasPromptedOnce = true },
            onRunOrPrompt = { serverUrl, onDenied, onConnect ->
                val grantedNow = LocalNetworkAccessPolicy.hasLocalNetworkPermission(context)
                controller.hasPermission = grantedNow
                if (!LocalNetworkAccessPolicy.needsLocalNetworkPermission(context, serverUrl)) {
                    onConnect()
                } else {
                    pendingConnectAction = onConnect
                    pendingDeniedAction = onDenied
                    hasPromptedOnce = true
                    launcher.launch(LocalNetworkAccessPolicy.ACCESS_LOCAL_NETWORK_PERMISSION)
                }
            },
            hasPermissionInitial = LocalNetworkAccessPolicy.hasLocalNetworkPermission(context)
        )
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val previouslyGranted = controller.hasPermission
                val currentlyGranted = LocalNetworkAccessPolicy.hasLocalNetworkPermission(context)
                controller.hasPermission = currentlyGranted
                if (!previouslyGranted && currentlyGranted) {
                    onPermissionGrantedOnResume?.invoke()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    return controller
}

@Composable
fun LocalNetworkPermissionActionButton(
    controller: LocalNetworkPermissionController,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.error,
    contentColor: Color = MaterialTheme.colorScheme.onError
) {
    val labelRes = if (controller.shouldOpenSettingsDirectly()) {
        R.string.streaming_open_app_settings
    } else {
        R.string.streaming_grant_local_network_permission
    }
    FilledTonalButton(
        onClick = { controller.requestOrOpenSettings() },
        modifier = modifier,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Text(text = stringResource(id = labelRes))
    }
}

@Composable
fun StreamingConnectionErrorDetails(
    error: String,
    serverUrl: String,
    requiresLocalNetworkPermission: Boolean,
    localNetworkController: LocalNetworkPermissionController,
    modifier: Modifier = Modifier
) {
    val showPermissionAction = !localNetworkController.hasPermission &&
        (requiresLocalNetworkPermission || localNetworkController.needsPermissionForUrl(serverUrl))

    Column(modifier = modifier) {
        Text(
            text = error,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
        if (showPermissionAction) {
            Spacer(modifier = Modifier.height(10.dp))
            LocalNetworkPermissionActionButton(controller = localNetworkController)
        } else if (LocalNetworkAccessPolicy.isDomainServerUrl(serverUrl)) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = R.string.streaming_service_setup_lan_hairpin_tip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
            )
        }
    }
}
