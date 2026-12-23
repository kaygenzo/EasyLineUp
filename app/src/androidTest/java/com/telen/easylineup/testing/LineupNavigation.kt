/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.testing

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.telen.easylineup.R

/** From the dashboard to the fixture lineup's screen, for tests that start on that lineup. */
fun ComposeTestRule.openFixtureLineup() {
    OrientationTestUtils.rotateToPortrait()
    waitForText(TestFixtures.TEAM_NAME)
    onNodeWithText(string(R.string.title_lineups).uppercase()).scrollToAndClick()
    waitForText(TestFixtures.TOURNAMENT_NAME)
    onNodeWithText(TestFixtures.TOURNAMENT_NAME).scrollToAndClick()
    waitForText(TestFixtures.LINEUP_NAME)
    onNodeWithText(TestFixtures.LINEUP_NAME).scrollToAndClick()
    waitForText(string(R.string.new_lineup_tab_field_defense))
}

/**
 * Shows the lineup's offense: through its tab in portrait, while in landscape the lineup already
 * shows defense and offense side by side, with no tabbar.
 */
fun ComposeTestRule.showOffense() {
    val tab = onAllNodesWithText(string(R.string.new_lineup_tab_field_offense).uppercase())
    if (tab.fetchSemanticsNodes().isNotEmpty()) {
        tab.onFirst().scrollToAndClick()
    }
}

/**
 * On the lineup creation form, picks the fixture's tournament in the picker sheet, right after
 * typing in a field. The keyboard then closes while the sheet opens: the sheet is still moving,
 * and a tap injected where the row was can land above the sheet, which closes it with nothing
 * picked. The row's click is invoked through its semantics action instead.
 */
fun ComposeTestRule.pickTournamentWithKeyboardUp() {
    onNodeWithText(string(R.string.lineup_creation_tournament_placeholder)).performClick()
    waitForText(string(R.string.lineup_creation_tournament_sheet_title))
    onNodeWithText(TestFixtures.TOURNAMENT_NAME)
        .performSemanticsAction(SemanticsActions.OnClick)
    waitForAbsence(string(R.string.lineup_creation_tournament_sheet_title))
}
