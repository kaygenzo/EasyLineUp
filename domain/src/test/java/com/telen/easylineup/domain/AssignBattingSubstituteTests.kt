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
import com.telen.easylineup.domain.model.getDesignatedPlayerOrder
import com.telen.easylineup.domain.model.isPitcher
import com.telen.easylineup.domain.model.reset
import com.telen.easylineup.domain.model.toPlayer
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.usecases.AssignPlayerFieldPosition
import com.telen.easylineup.domain.usecases.GetTeam
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.whenever

/**
 * A substitute batting 11th, among substitutes batting 10th to 12th, put on the field: the
 * substitute batting 12th moves up to the 11th, so the batting order keeps no hole.
 */
@RunWith(MockitoJUnitRunner::class)
internal class AssignBattingSubstituteTests : BaseUseCaseTests() {
    @Mock lateinit var teams: TeamRepository
    private val strategy = PresetStrategies.CLASSIC
    private val lineup = Lineup(strategyId = strategy.id, extraHitters = 3)
    private lateinit var assign: AssignPlayerFieldPosition
    private lateinit var players: MutableList<PlayerWithPosition>

    @Before
    fun init() {
        assign = AssignPlayerFieldPosition(GetTeam(teams, testDispatcherProvider()),
            testDispatcherProvider())
        players = (generateFullLineup(lineup, strategy, withDpDh = false) + listOf(
            generate(20L, FieldPosition.SUBSTITUTE, PlayerFieldPosition.FLAG_NONE, 10),
            generate(21L, FieldPosition.SUBSTITUTE, PlayerFieldPosition.FLAG_NONE, 11),
            generate(22L, FieldPosition.SUBSTITUTE, PlayerFieldPosition.FLAG_NONE, 12)
        )).toMutableList()
    }

    @Test
    fun replacingAFielder() = runTest {
        // The short stop replaced takes the extra-hitter slot the substitute left, at the end.
        val shortStop = players.first { it.isShortStop() }

        val updated = assign(FieldPosition.SHORT_STOP).getOrThrow()

        assertEquals(shortStop.order, updated.first { it.playerId == 21L }.order)
        assertEquals((1..12).toList(), battingOrder(updated))
        assertEquals(11, updated.first { it.playerId == 22L }.order)
        assertEquals(12, updated.first { it.playerId == shortStop.playerId }.order)
    }

    @Test
    fun onAnEmptyPosition() = runTest {
        val shortStopOrder = players.first { it.isShortStop() }.order
        // out of the lineup altogether: reset() would leave them on the bench, next to bat
        players.removeAll { it.isShortStop() }

        val updated = assign(FieldPosition.SHORT_STOP).getOrThrow()

        assertEquals(shortStopOrder, updated.first { it.playerId == 21L }.order)
        assertEquals((1..11).toList(), battingOrder(updated))
    }

    @Test
    fun asTheBaseballPitcherWithADh() = runTest {
        // The pitcher bats as the flex, out of the order: the substitutes still close up.
        players.edit({ it.isPitcher() }) { reset() }

        val updated = assign(FieldPosition.PITCHER, MODE_ENABLED, TeamType.BASEBALL).getOrThrow()

        assertEquals(strategy.getDesignatedPlayerOrder(lineup.extraHitters),
            updated.first { it.playerId == 21L }.order)
        assertEquals(11, updated.first { it.playerId == 22L }.order)
    }

    @Test
    fun aSubstituteStaysOnTheBenchAsItWas() = runTest {
        val updated = assign(FieldPosition.SUBSTITUTE).getOrThrow()

        assertEquals(11, updated.first { it.playerId == 21L }.order)
        assertEquals(12, updated.first { it.playerId == 22L }.order)
    }

    @Test
    fun theSlotLeftGoesToTheFirstOnTheBench() = runTest {
        // Two extra hitters, batting 10th and 11th, and one more on the bench: the one batting
        // 11th goes on an empty position, and the one on the bench takes the 11th.
        val limited = lineup.copy(extraHitters = 2)
        val noFlag = PlayerFieldPosition.FLAG_NONE
        val draft = generateFullLineup(limited, strategy, withDpDh = false).toMutableList()
        val shortStopOrder = draft.first { it.isShortStop() }.order
        draft.removeAll { it.isShortStop() }
        draft += listOf(
            generate(20L, FieldPosition.SUBSTITUTE, noFlag, 10),
            generate(21L, FieldPosition.SUBSTITUTE, noFlag, 11),
            generate(22L, FieldPosition.SUBSTITUTE, noFlag, 0)
        )
        whenever(teams.getTeams())
            .thenReturn(listOf(Team(id = 1, type = TeamType.SOFTBALL.id, main = true)))

        val updated = assign(draft.first { it.playerId == 21L }.toPlayer(),
            FieldPosition.SHORT_STOP, limited, strategy, draft).getOrThrow()

        assertEquals(shortStopOrder, updated.first { it.playerId == 21L }.order)
        assertEquals(11, updated.first { it.playerId == 22L }.order)
    }

    @Test
    fun aFielderStillBatsWhenEveryExtraHitterSlotIsTaken() = runTest {
        // Eight fielders batting 1st to 8th and the three extra-hitter slots all taken (9th to
        // 11th): a player put on the empty short stop bats after them, 12th, not bench-only.
        val noFlag = PlayerFieldPosition.FLAG_NONE
        val draft = generateFullLineup(lineup, strategy, withDpDh = false)
            .filterNot { it.isShortStop() }
            .sortedBy { it.order }
            .mapIndexed { index, player -> player.copy(order = index + 1) }
            .toMutableList()
        draft += listOf(
            generate(20L, FieldPosition.SUBSTITUTE, noFlag, 9),
            generate(21L, FieldPosition.SUBSTITUTE, noFlag, 10),
            generate(22L, FieldPosition.SUBSTITUTE, noFlag, 11),
            generate(30L, null, noFlag, 0)
        )
        whenever(teams.getTeams())
            .thenReturn(listOf(Team(id = 1, type = TeamType.SOFTBALL.id, main = true)))

        val updated = assign(draft.first { it.playerId == 30L }.toPlayer(),
            FieldPosition.SHORT_STOP, lineup, strategy, draft).getOrThrow()

        assertEquals(12, updated.first { it.playerId == 30L }.order)
        assertEquals((1..12).toList(), battingOrder(updated))
    }

    private suspend fun assign(
        position: FieldPosition,
        mode: Int = MODE_DISABLED,
        type: TeamType = TeamType.SOFTBALL
    ): Result<List<PlayerWithPosition>> {
        whenever(teams.getTeams()).thenReturn(listOf(Team(id = 1, type = type.id, main = true)))
        val substitute = players.first { it.playerId == 21L }.toPlayer()
        return assign(substitute, position, lineup.copy(mode = mode), strategy, players)
    }

    private fun battingOrder(players: List<PlayerWithPosition>) = players
        .filter { it.order > 0 && it.flags == 0 }
        .map { it.order }
        .sorted()
}
