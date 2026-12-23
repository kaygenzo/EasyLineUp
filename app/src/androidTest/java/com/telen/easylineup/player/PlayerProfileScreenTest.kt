/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.player

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.telen.easylineup.HomeActivity
import com.telen.easylineup.R
import com.telen.easylineup.testing.OrientationTestUtils
import com.telen.easylineup.testing.SeedDatabaseRule
import com.telen.easylineup.testing.TestFixtures
import com.telen.easylineup.testing.pressBack
import com.telen.easylineup.testing.string
import com.telen.easylineup.testing.waitForAbsence
import com.telen.easylineup.testing.waitForText
import com.telen.easylineup.testing.waitUntilDisplayed
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Covers [PlayerProfileScreen] (view) and [PlayerFormScreen] (edit), reached together via the
 * roster's "Starter 1" row - render, every interaction across both screens (edit/save,
 * validation, discard confirmation, delete, the profile pager's swipe) and rotation, the full
 * matrix policy for a core screen (see the test plan).
 *
 * Roster is sorted alphabetically by default (case-insensitive): "Starter 1" is immediately
 * followed by "Starter 10" (a string-prefix, not "Starter 2" - "Starter 10" < "Starter 2"
 * lexicographically), which is what the pager swipe test expects next.
 */
@RunWith(AndroidJUnit4::class)
class PlayerProfileScreenTest {
    @get:Rule(order = 0)
    val seedRule = SeedDatabaseRule()

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<HomeActivity>()

    @Before
    fun openStarterOneProfile() {
        OrientationTestUtils.rotateToPortrait()
        composeTestRule.waitForText(TestFixtures.TEAM_NAME)
        composeTestRule.onNodeWithText("12").performClick()
        composeTestRule.waitForText(string(R.string.title_team))
        composeTestRule.waitForText("Starter 1")
        composeTestRule.onNodeWithText("Starter 1").performClick()
        // PlayerViewModel's own state (license/positions) lands a frame or more after
        // navigating - the license number is unique to this screen once loaded.
        composeTestRule.waitForText("1000")
    }

    @After
    fun resetOrientation() {
        OrientationTestUtils.rotateToPortrait()
    }

    @Test
    fun rendersPlayerProfileFromFixture() {
        composeTestRule.onNodeWithText("Starter 1").waitUntilDisplayed()
        composeTestRule.onNodeWithText("1000").waitUntilDisplayed()
        // No email/phone in the fixture - both InfoCells render the same "-" empty marker.
        composeTestRule.onAllNodesWithText("-").assertCountEquals(2)
    }

    @Test
    fun swipingPagerAdvancesToNextPlayerAlphabetically() {
        composeTestRule.onRoot().performTouchInput { swipeLeft() }

        composeTestRule.waitForText("Starter 10")
        composeTestRule.onNodeWithText("Starter 10").waitUntilDisplayed()
    }

    @Test
    fun editNameAndSaveUpdatesProfile() {
        composeTestRule.onNodeWithContentDescription(string(R.string.action_edit)).performClick()
        composeTestRule.waitForText(string(R.string.player_form_title_edit))

        composeTestRule.onNodeWithTag(PlayerFormTestTags.NAME_FIELD).performTextClearance()
        composeTestRule.onNodeWithTag(PlayerFormTestTags.NAME_FIELD)
            .performTextInput("Starter 1 Edited")
        composeTestRule.onNodeWithText(string(R.string.save_button)).performClick()

        composeTestRule.waitForText("Starter 1 Edited")
        composeTestRule.onNodeWithText("Starter 1 Edited").waitUntilDisplayed()
    }

    /** The new name moves the player to the end of the roster, their profile must follow. */
    @Test
    fun renamingAPlayerKeepsTheirProfileOnScreenAtItsNewPlace() {
        composeTestRule.onNodeWithContentDescription(string(R.string.action_edit)).performClick()
        composeTestRule.waitForText(string(R.string.player_form_title_edit))

        composeTestRule.onNodeWithTag(PlayerFormTestTags.NAME_FIELD).performTextClearance()
        composeTestRule.onNodeWithTag(PlayerFormTestTags.NAME_FIELD).performTextInput("Zoe")
        composeTestRule.onNodeWithText(string(R.string.save_button)).performClick()

        composeTestRule.waitForAbsence(string(R.string.player_form_title_edit))
        composeTestRule.waitForText("Zoe")
        composeTestRule.onNodeWithText("Zoe").waitUntilDisplayed()
        composeTestRule.onNodeWithText("1000").waitUntilDisplayed()

        composeTestRule.onRoot().performTouchInput { swipeRight() }
        composeTestRule.waitForText("Substitute 2")
        composeTestRule.onNodeWithText("Substitute 2").waitUntilDisplayed()
    }

    @Test
    fun validationBlocksEmptyName() {
        composeTestRule.onNodeWithContentDescription(string(R.string.action_edit)).performClick()
        composeTestRule.waitForText(string(R.string.player_form_title_edit))

        composeTestRule.onNodeWithTag(PlayerFormTestTags.NAME_FIELD).performTextClearance()
        composeTestRule.onNodeWithText(string(R.string.save_button)).performClick()

        composeTestRule.waitForText(string(R.string.player_creation_error_name_empty))
        composeTestRule.onNodeWithText(string(R.string.player_form_title_edit)).waitUntilDisplayed()
    }

    @Test
    fun discardDialogKeepEditingPreservesFormDiscardLeavesUnsaved() {
        composeTestRule.onNodeWithContentDescription(string(R.string.action_edit)).performClick()
        composeTestRule.waitForText(string(R.string.player_form_title_edit))
        composeTestRule.onNodeWithTag(PlayerFormTestTags.NAME_FIELD).performTextClearance()
        composeTestRule.onNodeWithTag(PlayerFormTestTags.NAME_FIELD)
            .performTextInput("Unsaved Name")

        // A back press while the field still holds IME focus just dismisses the keyboard
        // first (standard Android behavior) - close it explicitly so this back press is the
        // one the Compose BackHandler actually sees.
        closeSoftKeyboard()
        pressBack()
        composeTestRule.waitForText(string(R.string.action_keep_editing))
        composeTestRule.onNodeWithText(string(R.string.action_keep_editing)).performClick()

        // Dismissing the confirm sheet must not have discarded the in-progress edit.
        composeTestRule.waitForAbsence(string(R.string.action_keep_editing))
        composeTestRule.onNodeWithText("Unsaved Name").waitUntilDisplayed()

        closeSoftKeyboard()
        pressBack()
        composeTestRule.waitForText(string(R.string.action_discard))
        composeTestRule.onNodeWithText(string(R.string.action_discard)).performClick()

        composeTestRule.waitForText("Starter 1")
        composeTestRule.onNodeWithText("Starter 1").waitUntilDisplayed()
    }

    @Test
    fun deletePlayerRemovesFromRoster() {
        composeTestRule.onNodeWithContentDescription(string(R.string.action_delete)).performClick()
        composeTestRule.waitForText(string(R.string.dialog_delete_player_title))

        composeTestRule.onNodeWithText(string(R.string.action_delete)).performClick()

        composeTestRule.waitForText(string(R.string.roster_sort_by_name).uppercase())
        composeTestRule.waitForAbsence("Starter 1")
    }

    @Test
    fun rotatingPortraitToLandscapeKeepsContent() {
        OrientationTestUtils.rotateToLandscape()
        composeTestRule.waitForIdle()

        composeTestRule.waitForText("Starter 1")
        composeTestRule.onNodeWithText("1000").waitUntilDisplayed()

        OrientationTestUtils.rotateToPortrait()
        composeTestRule.waitForIdle()
    }
}
