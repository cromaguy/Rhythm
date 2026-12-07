/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.viewmodel

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.features.streaming.presentation.viewmodel.StreamingMusicViewModel

@PublishedApi
internal fun Context.findViewModelStoreOwnerActivity(): ViewModelStoreOwner? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) {
            return ctx as? ViewModelStoreOwner
        }
        ctx = ctx.baseContext
    }
    return ctx as? ViewModelStoreOwner
}

/**
 * Resolves a [ViewModel] scoped to the enclosing [Activity] rather than a NavBackStackEntry,
 * preventing Compose Navigation destinations from spawning duplicate ViewModel instances.
 */
@Composable
inline fun <reified VM : ViewModel> rememberActivityViewModel(): VM {
    val context = LocalContext.current
    val activityOwner = remember(context) { context.findViewModelStoreOwnerActivity() }
    return if (activityOwner != null) {
        viewModel(viewModelStoreOwner = activityOwner)
    } else {
        viewModel()
    }
}

/**
 * Composable helper to get the AppUpdaterViewModel scoped to the Activity,
 * ensuring only a single instance exists across the app lifecycle.
 */
@Composable
fun rememberAppUpdaterViewModel(): AppUpdaterViewModel = rememberActivityViewModel()

/**
 * Composable helper to get the MusicViewModel scoped to the Activity so settings and detail
 * routes share the main instance instead of re-connecting MediaController and re-running startup logic.
 */
@Composable
fun rememberMusicViewModel(): MusicViewModel = rememberActivityViewModel()

/**
 * Composable helper to get the StreamingMusicViewModel scoped to the Activity.
 */
@Composable
fun rememberStreamingMusicViewModel(): StreamingMusicViewModel = rememberActivityViewModel()
