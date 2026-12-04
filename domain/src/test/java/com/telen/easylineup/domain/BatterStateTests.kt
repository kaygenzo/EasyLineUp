/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.BatterState
import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.battingOnly
import com.telen.easylineup.domain.model.battingOnlyThenFlex
import com.telen.easylineup.domain.model.isDpDh
import com.telen.easylineup.domain.model.isExtraHitter
import com.telen.easylineup.domain.model.isFlex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class BatterStateTests {
    private fun batter(
        id: Long,
        order: Int,
        position: FieldPosition,
        canShowOrder: Boolean,
        flag: Int = PlayerFieldPosition.FLAG_NONE
    ) = BatterState(
        playerId = id, playerFlag = flag, playerOrder = order, playerName = "p$id",
        playerNumber = id.toString(), playerPosition = position, playerPositionDesc = "",
        canShowPosition = true, canMove = false, canShowDescription = true,
        canShowOrder = canShowOrder, applyBackground = flag == PlayerFieldPosition.FLAG_FLEX,
        isEditable = false
    )

    @Test
    fun onlyThoseWhoBatAreInTheBattingOrder() {
        val batters = listOf(
            batter(1L, order = 2, FieldPosition.CATCHER, canShowOrder = true),
            batter(2L, order = 1, FieldPosition.DP_DH, canShowOrder = true),
            batter(3L, order = 10, FieldPosition.SUBSTITUTE, canShowOrder = true),
            batter(4L, order = 10, FieldPosition.PITCHER, canShowOrder = false,
                flag = PlayerFieldPosition.FLAG_FLEX),
            batter(5L, order = 0, FieldPosition.SUBSTITUTE, canShowOrder = false)
        )

        val battingOrder = batters.battingOnly()

        assertEquals(listOf(2L, 1L, 3L), battingOrder.map { it.playerId })
    }

    @Test
    fun anEmptySlotKeepsTheNextBattersOrder() {
        // Nobody bats 1st yet (the position is empty): the 2nd is still the 2nd.
        val batters = listOf(
            batter(1L, order = 3, FieldPosition.SHORT_STOP, canShowOrder = true),
            batter(2L, order = 2, FieldPosition.CATCHER, canShowOrder = true)
        )

        assertEquals(listOf(2, 3), batters.battingOnly().map { it.playerOrder })
    }

    @Test
    fun onlyASubstituteWhoBatsIsAnExtraHitter() {
        assertTrue(batter(1L, 10, FieldPosition.SUBSTITUTE, canShowOrder = true).isExtraHitter())
        assertFalse(batter(2L, 0, FieldPosition.SUBSTITUTE, canShowOrder = false).isExtraHitter())
        assertFalse(batter(3L, 1, FieldPosition.DP_DH, canShowOrder = true).isExtraHitter())
        assertFalse(batter(4L, 2, FieldPosition.CATCHER, canShowOrder = true).isExtraHitter())
    }

    @Test
    fun aCardListsTheFlexAfterThoseWhoBat() {
        val batters = listOf(
            batter(4L, order = 10, FieldPosition.PITCHER, canShowOrder = false,
                flag = PlayerFieldPosition.FLAG_FLEX),
            batter(1L, order = 2, FieldPosition.CATCHER, canShowOrder = true),
            batter(2L, order = 1, FieldPosition.DP_DH, canShowOrder = true),
            batter(5L, order = 0, FieldPosition.SUBSTITUTE, canShowOrder = false)
        )

        assertEquals(listOf(2L, 1L, 4L), batters.battingOnlyThenFlex().map { it.playerId })
    }

    @Test
    fun aCardWithoutAFlexListsOnlyThoseWhoBat() {
        val batters = listOf(
            batter(1L, order = 1, FieldPosition.CATCHER, canShowOrder = true),
            batter(2L, order = 0, FieldPosition.SUBSTITUTE, canShowOrder = false)
        )

        assertEquals(listOf(1L), batters.battingOnlyThenFlex().map { it.playerId })
    }

    @Test
    fun theFlexIsTheFlaggedFielderAndTheDpTheDpDhPosition() {
        assertTrue(batter(1L, 10, FieldPosition.PITCHER, canShowOrder = false,
            flag = PlayerFieldPosition.FLAG_FLEX).isFlex())
        assertFalse(batter(2L, 1, FieldPosition.PITCHER, canShowOrder = true).isFlex())
        assertTrue(batter(3L, 1, FieldPosition.DP_DH, canShowOrder = true).isDpDh())
        assertFalse(batter(4L, 2, FieldPosition.CATCHER, canShowOrder = true).isDpDh())
    }
}
