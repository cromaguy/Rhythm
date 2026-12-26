/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.viper

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ViperSegmentedRowAndroidTest {
    @get:Rule
    val compose = createComposeRule()

    /** Lists of up to three options are one row of buttons, longer ones wrap. */
    @Test
    fun everyButtonChoosesItsOwnOption() {
        val count = mutableIntStateOf(1)
        val chosen = mutableIntStateOf(0)
        compose.setContent {
            MaterialTheme {
                ViperSegmentedRow(
                    label = "Mode",
                    options = List(count.intValue) { "O$it" },
                    selectedIndex = chosen.intValue,
                    onSelectIndex = { chosen.intValue = it }
                )
            }
        }
        for (options in listOf(2, 3, 5, 7)) {
            count.intValue = options
            // backwards, so that no button is pressed that is chosen already
            for (option in options - 1 downTo 0) {
                compose.onNodeWithText("O$option").performClick()
                compose.runOnIdle { assertEquals("option $option of $options", option, chosen.intValue) }
            }
        }
    }
}
