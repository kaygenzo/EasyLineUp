/*
    Copyright (c) Karim Yarboua. 2010-2026
*/

package com.telen.easylineup.lineup

import android.app.Application
import android.view.ContextThemeWrapper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.domain.model.BatterState
import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.lineup.attack.AttackScreen
import com.telen.easylineup.lineup.attack.AttackTestTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A batter dragged over several rows: their row stays under the finger, lands where the finger
 * is, and the list only scrolls with the row held against its edge.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class BattingOrderDragGestureTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    /** Player id to batting order, as the screen reported it. */
    private val orders = (1L..BATTERS).associateWith { it.toInt() }.toMutableMap()

    private fun batter(id: Long, canMove: Boolean) = BatterState(
        playerId = id,
        playerFlag = 0,
        playerOrder = id.toInt(),
        playerName = "Batter $id",
        playerNumber = "${id + 20}",
        playerPosition = FieldPosition.SHORT_STOP,
        playerPositionDesc = "SS",
        canShowPosition = true,
        canMove = canMove,
        canShowDescription = true,
        canShowOrder = true,
        applyBackground = false,
        isEditable = true
    )

    private fun show(qualifiers: String, movable: Long = BATTERS) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        composeTestRule.setContent {
            val context = ContextThemeWrapper(LocalContext.current, R.style.AppTheme)
            CompositionLocalProvider(LocalContext provides context) {
                DugoutTheme {
                    AttackScreen(
                        batters = (1L..BATTERS).map { batter(it, canMove = it <= movable) },
                        editable = true,
                        onReorder = { changed ->
                            changed.forEach { orders[it.playerId] = it.playerOrder }
                        }
                    )
                }
            }
        }
    }

    private fun centerY(id: Long): Float =
        composeTestRule.onNodeWithText("Batter $id", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.center.y

    private fun press(id: Long) {
        composeTestRule.onNodeWithTag(AttackTestTags.dragHandle(id)).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveBy(Offset.Zero)
        }
    }

    private fun move(id: Long, distance: Float) {
        composeTestRule.onNodeWithTag(AttackTestTags.dragHandle(id)).performTouchInput {
            repeat(STEPS) { moveBy(Offset(0f, distance / STEPS)) }
        }
        composeTestRule.waitForIdle()
    }

    private fun release(id: Long) {
        composeTestRule.onNodeWithTag(AttackTestTags.dragHandle(id)).performTouchInput { up() }
        composeTestRule.waitForIdle()
    }

    private fun order(): List<Long> = orders.entries.sortedBy { it.value }.map { it.key }

    @Test
    fun aBatterLandsOnTheRowUnderTheFinger() {
        show(LARGE_PHONE)
        val start = centerY(2)
        val target = centerY(7)

        press(2)
        move(2, target - start)

        assertEquals("under the finger", target, centerY(2), ONE_ROW / 4)
        release(2)
        assertEquals(listOf(1L, 3, 4, 5, 6, 7, 2, 8, 9, 10, 11, 12), order())
        assertEquals(target, centerY(2), 1f)
    }

    @Test
    fun aBatterDraggedUpLandsOnTheRowUnderTheFinger() {
        show(LARGE_PHONE)
        val start = centerY(8)
        val target = centerY(2)

        press(8)
        move(8, target - start)
        release(8)

        assertEquals(listOf(1L, 8, 2, 3, 4, 5, 6, 7, 9, 10, 11, 12), order())
    }

    @Test
    fun theListStaysStillWhenItsFirstRowIsDragged() {
        show(SMALL_PHONE)
        val first = centerY(1)
        val target = centerY(4)

        press(1)
        move(1, target - first)

        assertEquals("under the finger", target, centerY(1), ONE_ROW / 4)
        release(1)
        assertEquals("the second batter takes the first row", first, centerY(2), 1f)
        assertEquals(listOf(2L, 3, 4, 1), order().take(4))
    }

    @Test
    fun aBatterHeldAgainstTheBottomScrollsToTheLastSpotAndBack() {
        show(SMALL_PHONE)
        val start = centerY(2)
        val list = composeTestRule.onNodeWithTag(AttackTestTags.BATTING_ORDER)
            .fetchSemanticsNode().boundsInRoot

        composeTestRule.mainClock.autoAdvance = false
        press(2)
        composeTestRule.mainClock.advanceTimeByFrame()
        dragAndHold(2, list.bottom - start)
        composeTestRule.onNodeWithText("Batter 2", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(BATTERS.toInt(), orders[2])

        dragAndHold(2, list.top - list.bottom)
        composeTestRule.onNodeWithText("Batter 2", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(1, orders[2])
    }

    @Test
    fun aBatterDraggedBelowTheListStaysDrawnInsideIt() {
        show(SMALL_PHONE, movable = 6)
        val list = composeTestRule.onNodeWithTag(AttackTestTags.BATTING_ORDER)
            .fetchSemanticsNode().boundsInRoot

        press(2)
        move(2, list.bottom + ONE_ROW * 2 - centerY(2))

        // Not boundsInRoot, which is already cut at the list's edge.
        val handle = composeTestRule.onNodeWithTag(AttackTestTags.dragHandle(2))
            .fetchSemanticsNode().layoutInfo.coordinates
        val row = handle.findRootCoordinates().localBoundingBoxOf(handle, clipBounds = false)
        assertTrue("${row.bottom} inside ${list.bottom}", row.bottom <= list.bottom + 1f)
        release(2)
    }

    @Test
    fun aBatterNeverGoesPastOneWhoCannotMove() {
        show(LARGE_PHONE, movable = 5)
        val start = centerY(3)

        press(3)
        move(3, centerY(9) - start)
        release(3)

        assertEquals(listOf(1L, 2, 4, 5, 3, 6, 7, 8, 9, 10, 11, 12), order())
        assertTrue(centerY(3) < centerY(6))
    }

    /** Moves the held batter, then leaves the finger there long enough to cross the list. */
    private fun dragAndHold(id: Long, distance: Float) {
        repeat(STEPS) {
            composeTestRule.onNodeWithTag(AttackTestTags.dragHandle(id))
                .performTouchInput { moveBy(Offset(0f, distance / STEPS)) }
            composeTestRule.mainClock.advanceTimeByFrame()
        }
        composeTestRule.mainClock.advanceTimeBy(HOLD_MILLIS)
    }

    private companion object {
        const val BATTERS = 12L
        const val STEPS = 20
        const val HOLD_MILLIS = 6_000L

        /** In px on these mdpi screens, where 1 px is 1 dp. */
        const val ONE_ROW = 68f
        const val LARGE_PHONE = "w411dp-h1100dp-mdpi"
        const val SMALL_PHONE = "w411dp-h480dp-mdpi"
    }
}
