/*
    Copyright (c) Karim Yarboua. 2010-2026
*/

package com.telen.easylineup.lineup

import android.app.Application
import android.content.Context
import android.view.ContextThemeWrapper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.MODE_ENABLED
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.PlayerWithPosition
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.lineup.defense.DhToggle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What turning the DP/DH off announces: who goes to the bench, and who keeps playing. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TurnOffDhTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val pitcher =
        player(1, "Mia", FieldPosition.PITCHER, 10, PlayerFieldPosition.FLAG_FLEX)
    private val designated = player(2, "Sam", FieldPosition.DP_DH, 3)
    private val changes = mutableListOf<Boolean>()

    private fun player(
        id: Long,
        name: String,
        position: FieldPosition,
        order: Int,
        flags: Int = PlayerFieldPosition.FLAG_NONE
    ) = PlayerWithPosition(
        playerName = name, playerSex = 0, shirtNumber = id.toInt(), licenseNumber = "$id",
        teamId = 1, image = null, position = position.id, x = 0f, y = 0f, flags = flags,
        order = order, fieldPositionId = id, playerId = id, lineupId = 1,
        playerPositions = position.mask
    )

    private fun string(id: Int, vararg args: Any): String =
        ApplicationProvider.getApplicationContext<Context>().getString(id, *args)

    private fun turnOff(teamType: TeamType, vararg players: PlayerWithPosition) {
        composeTestRule.setContent {
            val context = ContextThemeWrapper(LocalContext.current, R.style.AppTheme)
            CompositionLocalProvider(LocalContext provides context) {
                DugoutTheme {
                    DhToggle(
                        strategy = PresetStrategies.CLASSIC,
                        players = players.toList(),
                        teamType = teamType,
                        lineupMode = MODE_ENABLED,
                        onLineupModeChanged = { changes += it }
                    )
                }
            }
        }
        composeTestRule.onNode(isToggleable()).performClick()
        composeTestRule.waitForIdle()
    }

    private fun assertAnnounced(message: String) {
        assertEquals(emptyList<Boolean>(), changes)
        composeTestRule.onNodeWithText(message, useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText(string(R.string.defense_turn_off_dh_confirm)).performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf(false), changes)
    }

    @Test
    fun inBaseballOnlyTheDhGoesToTheBench() {
        turnOff(TeamType.BASEBALL, pitcher, designated)

        assertAnnounced(
            string(R.string.defense_turn_off_dh_pitcher_stays, "Mia", "Sam") + "\n" +
                string(R.string.defense_turn_off_dh_benched, "Sam")
        )
    }

    @Test
    fun withoutAPitcherOnlyTheDhIsNamed() {
        turnOff(TeamType.BASEBALL, designated)

        assertAnnounced(string(R.string.defense_turn_off_dh_benched, "Sam"))
    }

    @Test
    fun inSoftballBothGoToTheBench() {
        turnOff(TeamType.SOFTBALL, pitcher, designated)

        assertAnnounced(string(R.string.defense_turn_off_dh_message, "Sam", "Mia"))
    }

    @Test
    fun withoutADhItTurnsOffRightAway() {
        turnOff(TeamType.BASEBALL, pitcher)

        composeTestRule.onAllNodesWithText(string(R.string.defense_turn_off_dh_confirm))
            .assertCountEquals(0)
        assertEquals(listOf(false), changes)
    }
}
