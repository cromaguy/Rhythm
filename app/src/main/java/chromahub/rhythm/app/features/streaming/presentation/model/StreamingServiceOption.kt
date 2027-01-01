/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.streaming.presentation.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import chromahub.rhythm.app.R
import chromahub.rhythm.app.features.streaming.domain.model.StreamingServiceId

data class StreamingServiceOption(
    val id: String,
    @param:StringRes val nameRes: Int,
    @param:StringRes val descriptionRes: Int,
    @param:DrawableRes val iconRes: Int? = null
)

object StreamingServiceOptions {
    const val SUBSONIC = StreamingServiceId.SUBSONIC
    const val JELLYFIN = StreamingServiceId.JELLYFIN
    val defaults: List<StreamingServiceOption> = listOf(
        StreamingServiceOption(
            id = SUBSONIC,
            nameRes = R.string.streaming_service_subsonic,
            descriptionRes = R.string.streaming_service_subsonic_desc,
            iconRes = R.drawable.ic_subsonic
        ),
        StreamingServiceOption(
            id = JELLYFIN,
            nameRes = R.string.streaming_service_jellyfin,
            descriptionRes = R.string.streaming_service_jellyfin_desc,
            iconRes = R.drawable.ic_jellyfin
        ),
    )
}
