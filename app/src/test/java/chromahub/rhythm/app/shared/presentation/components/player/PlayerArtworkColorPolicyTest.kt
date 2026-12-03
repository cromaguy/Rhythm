/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerArtworkColorPolicyTest {

    @Test
    fun resolveTargetDarkPolarity_alwaysMatchesChosenThemeMode() {
        assertFalse(PlayerArtworkColorPolicy.resolveTargetDarkPolarity(chosenDarkTheme = false))
        assertTrue(PlayerArtworkColorPolicy.resolveTargetDarkPolarity(chosenDarkTheme = true))
    }

    @Test
    fun resolveAmbientLightArtwork_alwaysMatchesChosenThemeMode() {
        assertTrue(PlayerArtworkColorPolicy.resolveAmbientLightArtwork(chosenDarkTheme = false))
        assertFalse(PlayerArtworkColorPolicy.resolveAmbientLightArtwork(chosenDarkTheme = true))
    }
}
