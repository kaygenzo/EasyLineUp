/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.team

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.telen.easylineup.HomeActivity
import com.telen.easylineup.R
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.player.PlayerFormTestTags
import com.telen.easylineup.testing.OrientationTestUtils
import com.telen.easylineup.testing.SeedDatabaseRule
import com.telen.easylineup.testing.TestFixtures
import com.telen.easylineup.testing.UI_TIMEOUT_MILLIS
import com.telen.easylineup.testing.inject
import com.telen.easylineup.testing.pressBack
import com.telen.easylineup.testing.string
import com.telen.easylineup.testing.waitForAbsence
import com.telen.easylineup.testing.waitForDisplayed
import com.telen.easylineup.testing.waitForText
import com.telen.easylineup.testing.waitUntilDisplayed
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Covers [RosterScreen]: render, every interaction, and rotation - the full
 * matrix policy for a core screen (see the test plan). Reached by navigating from Dashboard's
 * roster-size stat, same as a real user would, rather than deep-linking the route directly.
 */
@RunWith(AndroidJUnit4::class)
class RosterScreenTest {
    @get:Rule(order = 0)
    val seedRule = SeedDatabaseRule()

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<HomeActivity>()

    private val players: PlayerRepository by inject()

    @Before
    fun openRoster() {
        OrientationTestUtils.rotateToPortrait()
        composeTestRule.waitForText(TestFixtures.TEAM_NAME)
        composeTestRule.onNodeWithText("12").performClick()
        // TeamViewModel's own Room/Flow-backed state lands a frame or more after navigating -
        // wait for the roster list itself, not just the static header title, before any test
        // body starts interacting.
        composeTestRule.waitForText(string(R.string.title_team))
        composeTestRule.waitForText("Starter 1")
    }

    @After
    fun resetOrientation() {
        OrientationTestUtils.rotateToPortrait()
    }

    @Test
    fun rendersRosterFromFixture() {
        // The header's own eyebrow renders the team name uppercased (ScreenHeader), unlike
        // Dashboard's un-uppercased header - using the wrong case here would silently match a
        // stale, not-yet-disposed Dashboard node instead of this screen's own.
        composeTestRule.onNodeWithText(TestFixtures.TEAM_NAME.uppercase()).waitUntilDisplayed()
        composeTestRule
            .onNodeWithText(string(R.string.roster_sort_by_name).uppercase())
            .waitUntilDisplayed()
        composeTestRule
            .onNodeWithText(string(R.string.roster_sort_by_number).uppercase())
            .waitUntilDisplayed()
        composeTestRule.onNodeWithText("Starter 1").waitUntilDisplayed()
        // Last row in the LazyColumn - not yet composed at all at the initial scroll position
        // (virtualization), so a plain performScrollTo() has nothing to scroll to yet;
        // performScrollToNode scrolls the list incrementally until it appears.
        composeTestRule.onNodeWithTag(RosterTestTags.PLAYER_LIST)
            .performScrollToNode(hasText("Substitute 2"))
        composeTestRule.onNodeWithText("Substitute 2", useUnmergedTree = true).waitUntilDisplayed()
    }

    @Test
    fun sortPillsSwitchWithoutLosingContent() {
        composeTestRule
            .onNodeWithText(string(R.string.roster_sort_by_number).uppercase())
            .performClick()
        composeTestRule.waitForDisplayed("Starter 1")

        composeTestRule
            .onNodeWithText(string(R.string.roster_sort_by_name).uppercase())
            .performClick()
        composeTestRule.waitForDisplayed("Starter 1")
    }

    @Test
    fun changingTheSortShowsTheListFromItsTop() {
        // The fixture's 12 players all but fit on a tablet in portrait, where the first one is
        // still visible once scrolled to the last: enough players to scroll on any screen.
        val lastPlayer = addPlayersSortedLast(30)
        composeTestRule.waitUntil(UI_TIMEOUT_MILLIS) {
            runCatching {
                composeTestRule.onNodeWithTag(RosterTestTags.PLAYER_LIST)
                    .performScrollToNode(hasText(lastPlayer))
            }.isSuccess
        }
        composeTestRule.onNodeWithText("Starter 1").assertDoesNotExist()

        composeTestRule
            .onNodeWithText(string(R.string.roster_sort_by_number).uppercase())
            .performClick()

        composeTestRule.waitForText("Starter 1")
        composeTestRule.onNodeWithText("Starter 1").waitUntilDisplayed()
    }

    /** Adds [count] players, last by name and by number; returns the very last one's name. */
    private fun addPlayersSortedLast(count: Int): String {
        val names = (1..count).map { "Zoe %02d".format(Locale.ROOT, it) }
        runBlocking {
            names.forEachIndexed { index, name ->
                players.insertPlayer(
                    Player(
                        teamId = seedRule.fixture.teamId,
                        name = name,
                        shirtNumber = 100 + index,
                        licenseNumber = (3000 + index).toString()
                    )
                )
            }
        }
        return names.last()
    }

    @Test
    fun playerRowNavigatesToPlayerDetailsAndBack() {
        composeTestRule.onNodeWithText("Starter 1").performClick()
        // PlayerProfileScreen reuses the exact same "Roster" title text (both are R.string.
        // title_team) - its own sort pills are what's actually unique to RosterScreen.
        composeTestRule.waitForAbsence(string(R.string.roster_sort_by_name).uppercase())

        pressBack()

        composeTestRule.waitForText(string(R.string.roster_sort_by_name).uppercase())
        composeTestRule.onNodeWithText(string(R.string.title_team)).waitUntilDisplayed()
    }

    @Test
    fun addPlayerFabNavigatesToPlayerEditAndBack() {
        composeTestRule
            .onNodeWithContentDescription(string(R.string.roster_add_player_content_description))
            .performClick()
        composeTestRule.waitForAbsence(string(R.string.title_team))

        // The form's BackHandler always shows a discard-changes confirmation first, even with
        // nothing typed yet - confirm it to actually leave the screen.
        pressBack()
        composeTestRule.waitForText(string(R.string.action_discard))
        composeTestRule.onNodeWithText(string(R.string.action_discard)).performClick()

        composeTestRule.waitForText(string(R.string.title_team))
        composeTestRule.onNodeWithText(string(R.string.title_team)).waitUntilDisplayed()
    }

    @Test
    fun creatingNewPlayerAddsThemToTheRoster() {
        composeTestRule
            .onNodeWithContentDescription(string(R.string.roster_add_player_content_description))
            .performClick()
        composeTestRule.waitForText(string(R.string.player_form_title_create))

        composeTestRule.onNodeWithTag(PlayerFormTestTags.NAME_FIELD)
            .performTextInput("Brand New Player")
        composeTestRule.onNodeWithText(string(R.string.save_button)).performClick()

        // A successful save navigates back to Roster - re-finding the new name there (not just
        // asserting the form closed) proves the player was actually written to the database,
        // not just reflected in the form's own in-memory state.
        composeTestRule.waitForAbsence(string(R.string.player_form_title_create))
        // Scrolls first: the new name sorts above the rest, and the list can stay anchored on
        // the row it was showing, which leaves the new row just out of view.
        composeTestRule.waitUntil(UI_TIMEOUT_MILLIS) {
            runCatching {
                composeTestRule.onNodeWithTag(RosterTestTags.PLAYER_LIST)
                    .performScrollToNode(hasText("Brand New Player"))
            }.isSuccess
        }
        composeTestRule.onNodeWithText("Brand New Player").waitUntilDisplayed()
    }

    @Test
    fun messageTeamSheetShowsCountsAndEachActionIsSafeToTap() {
        composeTestRule
            .onNodeWithContentDescription(string(R.string.roster_message_team_content_description))
            .performClick()

        composeTestRule.waitForDisplayed(string(R.string.roster_message_phone_count, 0, 12))
        composeTestRule
            .onNodeWithText(string(R.string.roster_message_email_count, 0, 12))
            .waitUntilDisplayed()

        // Both counts are 0 in the fixture, so these are no-ops in RosterRoute (no intent is
        // launched) - safe to tap without leaving the app.
        composeTestRule.onNodeWithText(string(R.string.roster_message_text_label)).performClick()
        composeTestRule.waitForDisplayed(string(R.string.title_team))

        composeTestRule
            .onNodeWithContentDescription(string(R.string.roster_message_team_content_description))
            .performClick()
        composeTestRule.onNodeWithText(string(R.string.roster_message_email_label)).performClick()
        composeTestRule.waitForDisplayed(string(R.string.title_team))

        composeTestRule
            .onNodeWithContentDescription(string(R.string.roster_message_team_content_description))
            .performClick()
        composeTestRule.onNodeWithText(string(R.string.roster_message_share_label)).performClick()
        // The resulting Toast is a separate system window, outside Compose's own semantics
        // tree - not asserted here; the sheet dismissing (back to the Roster header) is what's
        // actually under test.
        composeTestRule.waitForDisplayed(string(R.string.title_team))
    }

    @Test
    fun rotatingPortraitToLandscapeKeepsContent() {
        OrientationTestUtils.rotateToLandscape()
        composeTestRule.waitForIdle()

        composeTestRule.waitForText(TestFixtures.TEAM_NAME.uppercase())
        composeTestRule.onNodeWithText(string(R.string.title_team)).waitUntilDisplayed()

        OrientationTestUtils.rotateToPortrait()
        composeTestRule.waitForIdle()
    }
}
