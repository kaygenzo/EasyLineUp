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
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.isFlex
import com.telen.easylineup.domain.model.isPitcher
import com.telen.easylineup.domain.model.isSubstitute
import com.telen.easylineup.domain.model.toPlayer
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.usecases.AssignPlayerFieldPosition
import com.telen.easylineup.domain.usecases.DeletePlayerFieldPosition
import com.telen.easylineup.domain.usecases.GetTeam
import com.telen.easylineup.domain.usecases.SaveDpAndFlex
import com.telen.easylineup.domain.usecases.UpdatePlayersWithLineupMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.whenever

/**
 * Whoever goes to the bench becomes a substitute and doesn't bat, unless an extra-hitter slot is
 * free: then they bat at the end of the order. A player replaced on their position by another one
 * leaves them their batting slot.
 */
@RunWith(MockitoJUnitRunner::class)
internal class ReplacedPlayerOnTheBenchTests : BaseUseCaseTests() {
    @Mock lateinit var teams: TeamRepository
    private val strategy = PresetStrategies.CLASSIC
    private val none = PlayerFieldPosition.FLAG_NONE

    private fun lineup(extraHitters: Int) =
        Lineup(strategyId = strategy.id, extraHitters = extraHitters, mode = MODE_ENABLED)

    private suspend fun replaceShortStop(extraHitters: Int): List<PlayerWithPosition> {
        whenever(teams.getTeams())
            .thenReturn(listOf(Team(id = 1, type = TeamType.SOFTBALL.id, main = true)))
        val lineup = lineup(extraHitters)
        val players = generateFullLineup(lineup, strategy, withDpDh = false) +
            generate(30L, FieldPosition.SUBSTITUTE, none, 0)
        val assign = AssignPlayerFieldPosition(GetTeam(teams, testDispatcherProvider()),
            testDispatcherProvider())
        return assign(players.first { it.playerId == 30L }.toPlayer(), FieldPosition.SHORT_STOP,
            lineup, strategy, players).getOrThrow()
    }

    @Test
    fun aFielderReplacedBatsWhileAnExtraHitterSlotIsFree() = runTest {
        val updated = replaceShortStop(extraHitters = 1)
        val shortStopOrder = generateFullLineup(lineup(1), strategy, false)
            .first { it.isShortStop() }.order

        assertEquals(shortStopOrder, updated.first { it.playerId == 30L }.order)
        val replaced = updated.first { it.isSubstitute() }
        assertEquals(10, replaced.order)
    }

    @Test
    fun aFielderReplacedSitsOnTheBenchOnlyWithoutAnExtraHitterSlot() = runTest {
        val updated = replaceShortStop(extraHitters = 0)

        assertEquals(0, updated.first { it.isSubstitute() }.order)
        assertEquals((1..9).toList(), updated.filter { it.order > 0 }.map { it.order }.sorted())
    }

    @Test
    fun aBattingSubstituteMadeTheDpLeavesTheirSlotToTheBench() = runTest {
        // Karine, batting 10th as the one extra hitter, becomes the DP in the pitcher's 1st:
        // Laurent, on the bench only, now bats 10th in the extra-hitter slot she left.
        val lineup = lineup(extraHitters = 1)
        val players = generateFullLineup(lineup, strategy, withDpDh = false) + listOf(
            generate(20L, FieldPosition.SUBSTITUTE, none, 10),
            generate(21L, FieldPosition.SUBSTITUTE, none, 0)
        )
        val pitcher = players.first { it.isPitcher() }

        val updated = SaveDpAndFlex(testDispatcherProvider())(lineup, strategy,
            players.first { it.playerId == 20L }.toPlayer(), pitcher.toPlayer(), players)
            .getOrThrow()

        assertEquals(pitcher.order, updated.first { it.playerId == 20L }.order)
        assertEquals(10, updated.first { it.playerId == 21L }.order)
    }

    @Test
    fun theFormerDpGoesToTheBenchBattingWhileASlotIsFree() = runTest {
        val lineup = lineup(extraHitters = 1)
        val players = generateFullLineup(lineup, strategy, withDpDh = true) +
            generate(20L, FieldPosition.SUBSTITUTE, none, 0)
        val flex = players.first { it.isFlex() }

        val updated = SaveDpAndFlex(testDispatcherProvider())(lineup, strategy,
            players.first { it.playerId == 20L }.toPlayer(), flex.toPlayer(), players)
            .getOrThrow()

        assertEquals(FieldPosition.DP_DH.id, updated.first { it.playerId == 20L }.position)
        assertEquals(10, updated.first { it.playerId == 42L }.order)
    }

    private fun dpLineup(extraHitters: Int) =
        generateFullLineup(lineup(extraHitters), strategy, withDpDh = true)

    @Test
    fun theDpRemovedBatsWhileAnExtraHitterSlotIsFree() = runTest {
        // The DP (42) bats 1st for the flex pitcher: removed, both go to the bench, the batters
        // move up, and the former DP bats 9th in the free extra-hitter slot. The flex doesn't.
        val players = dpLineup(extraHitters = 1)

        val updated = DeletePlayerFieldPosition(testDispatcherProvider())(players,
            players.first { it.playerId == 42L }.toPlayer(), MODE_ENABLED, 1).getOrThrow()

        val flex = players.first { it.isFlex() }.playerId
        assertEquals(9, updated.first { it.playerId == 42L }.order)
        assertEquals(0, updated.first { it.playerId == flex }.order)
        assertEquals((1..9).toList(), updated.filter { it.order > 0 }.map { it.order }.sorted())
    }

    @Test
    fun theDpRemovedSitsOnTheBenchOnlyWithoutAnExtraHitterSlot() = runTest {
        val players = dpLineup(extraHitters = 0)

        val updated = DeletePlayerFieldPosition(testDispatcherProvider())(players,
            players.first { it.playerId == 42L }.toPlayer(), MODE_ENABLED, 0).getOrThrow()

        assertEquals(0, updated.first { it.playerId == 42L }.order)
    }

    @Test
    fun theDpTurnedOffBatsWhileAnExtraHitterSlotIsFree() = runTest {
        val players = dpLineup(extraHitters = 1)

        val updated = UpdatePlayersWithLineupMode(testDispatcherProvider())(players,
            lineup(1).copy(mode = MODE_DISABLED), strategy, TeamType.SOFTBALL.id).getOrThrow()

        val flex = players.first { it.isFlex() }.playerId
        assertEquals(9, updated.first { it.playerId == 42L }.order)
        assertEquals(0, updated.first { it.playerId == flex }.order)
    }
}
