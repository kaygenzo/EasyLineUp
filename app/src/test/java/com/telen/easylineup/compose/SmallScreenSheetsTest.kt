/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

import android.app.Application
import android.content.Context
import android.view.ContextThemeWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.telen.easylineup.R
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.RosterPlayerStatus
import com.telen.easylineup.domain.model.TeamRosterSummary
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.lineup.edition.EditLineupSheet
import com.telen.easylineup.lineup.edition.EditLineupStep
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The sheets whose content is taller than a 360x640 dp phone, at the default and at a large font:
 * their action must stay on screen, and everything above it stay in reach by scrolling.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class SmallScreenSheetsTest(qualifiers: String, fontScale: Float) {
    init {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
    }

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun string(id: Int): String =
        ApplicationProvider.getApplicationContext<Context>().getString(id)

    /** In the unmerged tree: a side sheet, clickable as a whole, merges all its texts in one. */
    private fun node(text: String): SemanticsNodeInteraction =
        composeTestRule.onNodeWithText(text, useUnmergedTree = true)

    private fun setThemedContent(content: @Composable () -> Unit) {
        composeTestRule.setContent {
            val themed = ContextThemeWrapper(LocalContext.current, R.style.AppTheme)
            CompositionLocalProvider(LocalContext provides themed) {
                DugoutTheme { content() }
            }
        }
    }

    @Test
    fun editingALineupKeepsItsButtonsOnScreenAndItsLastTextInReach() {
        var saved = 0
        setThemedContent { EditLineup(onSaveClick = { saved++ }) }

        node(string(R.string.cancel_button)).assertIsDisplayed()
        node(string(R.string.edit_lineup_save_changes))
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, saved)
        node(string(R.string.edit_lineup_footnote))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Composable
    private fun EditLineup(onSaveClick: () -> Unit) {
        EditLineupSheet(
            name = "Game 3",
            nameError = null,
            selectedTournament = Tournament(
                id = 1L,
                name = "Fall Classic",
                createdAt = 0L,
                startTime = 0L,
                endTime = 0L,
                address = "Riverside Park"
            ),
            tournamentError = null,
            eventTimeMoveText = null,
            roster = TeamRosterSummary(
                status = 1,
                players = listOf(RosterPlayerStatus(Player(1L, 1L, "Alex", 12, ""), true, null))
            ),
            step = EditLineupStep.FIELDS,
            teamType = TeamType.BASEBALL,
            onDismiss = {},
            onNameChanged = {},
            onTournamentClick = {},
            onRosterClick = {},
            onRosterBackClick = {},
            onPlayerToggled = { _, _ -> },
            onNumberChanged = { _, _ -> },
            onToggleAll = {},
            onCancelClick = {},
            onSaveClick = onSaveClick
        )
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}, font x{1}")
        fun parameters(): List<Array<Any>> =
            listOf("w360dp-h640dp-port-xhdpi", "w640dp-h360dp-land-xhdpi").flatMap { screen ->
                listOf(1f, 1.3f).map { arrayOf(screen, it) }
            }
    }
}
