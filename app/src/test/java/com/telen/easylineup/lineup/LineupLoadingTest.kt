/*
    Copyright (c) Karim Yarboua. 2010-2026
*/

package com.telen.easylineup.lineup

import android.app.Application
import android.content.Context
import android.view.ContextThemeWrapper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.domain.model.MODE_DISABLED
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.TeamType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Save and the DP/DH toggle wait for the lineup to be loaded, wherever the layout puts them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LineupLoadingTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private var isLoading by mutableStateOf(true)
    private val actions = mutableListOf<String>()

    private val save
        get() = composeTestRule.onNodeWithText(
            ApplicationProvider.getApplicationContext<Context>()
                .getString(R.string.action_save_lineup)
        )
    private val dhToggle get() = composeTestRule.onNode(isToggleable())

    private fun showEditedLineup() {
        composeTestRule.setContent {
            val context = ContextThemeWrapper(LocalContext.current, R.style.AppTheme)
            CompositionLocalProvider(LocalContext provides context) {
                DugoutTheme {
                    LineupScreen(
                        lineupName = "vs Hawks",
                        editable = true,
                        selectedTab = LINEUP_DEFENSE_TAB,
                        onTabSelected = {},
                        onBackClick = {},
                        onCancelClick = {},
                        onSaveClick = { actions += "save" },
                        onShareLineup = {},
                        onDeleteClick = {},
                        onEditClick = {},
                        onEditRosterClick = {},
                        defenseStrategy = PresetStrategies.CLASSIC,
                        defensePlayers = emptyList(),
                        lineupMode = MODE_DISABLED,
                        teamType = TeamType.BASEBALL,
                        extraHitters = 0,
                        onPositionClicked = {},
                        onPlayersSwitched = { _, _ -> },
                        onPlayerReassigned = { _, _ -> },
                        onPlayerSentToTrash = { _, _ -> },
                        onSubstituteLongClicked = {},
                        onAddSubstitute = {},
                        onLineupModeChanged = { actions += "dh $it" },
                        batters = emptyList(),
                        onReorder = {},
                        isLoading = isLoading
                    )
                }
            }
        }
    }

    private fun assertDisabledUntilLoaded() {
        showEditedLineup()

        save.assertIsNotEnabled().performClick()
        dhToggle.assertIsNotEnabled().performClick()
        assertEquals(emptyList<String>(), actions)

        isLoading = false

        dhToggle.assertIsEnabled().performClick()
        save.assertIsEnabled().performClick()
        assertEquals(listOf("dh true", "save"), actions)
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun inPortraitBothWaitForTheLineup() = assertDisabledUntilLoaded()

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun inLandscapeBothWaitForTheLineup() = assertDisabledUntilLoaded()
}
