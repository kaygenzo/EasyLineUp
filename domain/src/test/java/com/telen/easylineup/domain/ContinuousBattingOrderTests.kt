/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.MODE_DISABLED
import com.telen.easylineup.domain.model.MODE_ENABLED
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.PlayerWithPosition
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.toPlayer
import com.telen.easylineup.domain.usecases.DeletePlayerFieldPosition
import com.telen.easylineup.domain.usecases.UpdatePlayersWithLineupMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Whoever leaves the batting order leaves no hole in it: the batters after them move up. (A
 * position left empty gets its batter at the end of the order once filled.)
 */
internal class ContinuousBattingOrderTests : BaseUseCaseTests() {
    private val delete = DeletePlayerFieldPosition(testDispatcherProvider())
    private val updateMode = UpdatePlayersWithLineupMode(testDispatcherProvider())
    private val strategy = PresetStrategies.CLASSIC
    private val none = PlayerFieldPosition.FLAG_NONE

    private fun fullDefense() =
        generateFullLineup(Lineup(strategyId = strategy.id), strategy, withDpDh = false)

    private fun battingOrder(players: List<PlayerWithPosition>) = players
        .filter { it.order > 0 && it.flags and PlayerFieldPosition.FLAG_FLEX == 0 }
        .map { it.order }
        .sorted()

    @Test
    fun aBattingSubstituteRemovedWithNobodyOnTheBench() = runTest {
        val players = fullDefense() + (10..14).map {
            generate(it + 10L, FieldPosition.SUBSTITUTE, none, it)
        }

        val updated = delete(players, players.first { it.order == 12 }.toPlayer(),
            MODE_DISABLED, UNLIMITED).getOrThrow()

        assertEquals((1..13).toList(), battingOrder(updated))
        assertEquals(12, updated.first { it.playerId == 23L }.order)
    }

    @Test
    fun aFielderSentToTheBenchWithoutAnExtraHitterSlot() = runTest {
        val players = fullDefense() + generate(30L, FieldPosition.SUBSTITUTE, none, 10)
        val shortStop = players.first { it.isShortStop() }

        val updated = delete(players, shortStop.toPlayer(), MODE_DISABLED, 1).getOrThrow()

        assertEquals(0, updated.first { it.playerId == shortStop.playerId }.order)
        assertEquals((1..9).toList(), battingOrder(updated))
    }

    @Test
    fun theDpAndFlexRemovedTogether() = runTest {
        // Softball: the pitcher is the flex, the DP bats 1st in their place.
        val players = fullDefense().map {
            if (it.position == FieldPosition.PITCHER.id) it.copy(order = 10, flags = 1) else it
        } + generate(40L, FieldPosition.DP_DH, none, 1)

        val updated = delete(players, players.first { it.playerId == 40L }.toPlayer(),
            MODE_ENABLED, 0).getOrThrow()

        assertEquals((1..8).toList(), battingOrder(updated))
    }

    @Test
    fun theDpTurnedOff() = runTest {
        val players = fullDefense().map {
            if (it.position == FieldPosition.PITCHER.id) it.copy(order = 10, flags = 1) else it
        } + generate(40L, FieldPosition.DP_DH, none, 1)

        val updated = updateMode(players, Lineup(strategyId = strategy.id, mode = MODE_DISABLED),
            strategy, TeamType.SOFTBALL.id).getOrThrow()

        assertEquals((1..8).toList(), battingOrder(updated))
    }

    private companion object {
        const val UNLIMITED = 255
    }
}
