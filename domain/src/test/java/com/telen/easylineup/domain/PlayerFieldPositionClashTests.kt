/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.clashesWith
import com.telen.easylineup.domain.model.sharesBattingSlotWith
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class PlayerFieldPositionClashTests {
    private fun position(playerId: Long, position: Int, order: Int = 0) =
        PlayerFieldPosition(playerId = playerId, position = position, order = order)

    @Test
    fun theSamePlayerTwiceClashes() {
        assertTrue(position(1, FieldPosition.PITCHER.id).clashesWith(position(1, 3)))
    }

    @Test
    fun twoPlayersOnOnePositionClash() {
        val pitcher = FieldPosition.PITCHER.id
        assertTrue(position(1, pitcher).clashesWith(position(2, pitcher)))
    }

    @Test
    fun twoPlayersOnTheBenchDoNot() {
        listOf(FieldPosition.SUBSTITUTE, FieldPosition.OLD_SUBSTITUTE).forEach {
            assertFalse(position(1, it.id).clashesWith(position(2, it.id)))
        }
    }

    @Test
    fun twoUnassignedPlayersDoNot() {
        assertFalse(position(1, -1).clashesWith(position(2, -1)))
    }

    @Test
    fun onlyBattersShareASlot() {
        assertTrue(position(1, 1, order = 3).sharesBattingSlotWith(position(2, 2, order = 3)))
        assertFalse(position(1, 1, order = 3).sharesBattingSlotWith(position(2, 2, order = 4)))
        assertFalse(position(1, 1, order = 0).sharesBattingSlotWith(position(2, 2, order = 0)))
        val bench = Constants.SUBSTITUTE_ORDER_VALUE
        assertFalse(position(1, 16, bench).sharesBattingSlotWith(position(2, 16, bench)))
    }
}
