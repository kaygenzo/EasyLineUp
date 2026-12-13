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
import com.telen.easylineup.domain.model.isBatter
import com.telen.easylineup.domain.model.isDefensePlayer
import com.telen.easylineup.domain.model.isDpDh
import com.telen.easylineup.domain.model.isFlex
import com.telen.easylineup.domain.model.supportsDesignatedPlayer
import com.telen.easylineup.domain.model.toPlayer
import com.telen.easylineup.domain.usecases.SaveDpAndFlex
import com.telen.easylineup.domain.usecases.UpdatePlayersWithLineupMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * DP/Flex is allowed in slowpitch, whose defense has 10 players, not 9: the flex bats after the
 * 10 batters and any extra hitters, and the batting order stays continuous, with no gap and no
 * slot taken twice, when the DP/Flex is linked or the mode turned off.
 */
internal class SlowpitchDpFlexTests : BaseUseCaseTests() {
    private val strategy = PresetStrategies.SLOWPITCH
    private val fielders = strategy.positions.filter { it.isDefensePlayer() }
    private val saveDpAndFlex = SaveDpAndFlex(testDispatcherProvider())
    private val updateWithMode = UpdatePlayersWithLineupMode(testDispatcherProvider())

    /** 10 fielders batting 1 to 10, [battingSubstitutes] after them, then one on the bench. */
    private fun players(battingSubstitutes: Int): List<PlayerWithPosition> {
        val noFlag = PlayerFieldPosition.FLAG_NONE
        val onField = fielders.mapIndexed { index, position ->
            generate(index + 1L, position, noFlag, index + 1)
        }
        val batting = (1..battingSubstitutes).map {
            generate(100L + it, FieldPosition.SUBSTITUTE, noFlag, fielders.size + it)
        }
        return onField + batting + generate(200L, FieldPosition.SUBSTITUTE, noFlag, 0)
    }

    private fun List<PlayerWithPosition>.battingOrders(): List<Int> =
        filter { it.isBatter() && !it.isFlex() }.map { it.order }.sorted()

    @Test
    fun theSlowpitchStrategyHasTenBattersAndADpSlot() {
        assertEquals(10, strategy.batterSize)
        assertTrue(strategy.supportsDesignatedPlayer())
    }

    @Test
    fun theFlexBatsAfterTheTenBattersAndTheDpTakesItsSlot() = runTest {
        val players = players(battingSubstitutes = 0)
        val lineup = Lineup(strategyId = strategy.id, mode = MODE_ENABLED)
        val flex = players.first { it.order == 4 }
        val dp = players.first { it.playerId == 200L }

        val linked = saveDpAndFlex(lineup, strategy, dp.toPlayer(), flex.toPlayer(), players)
            .getOrThrow()

        assertEquals(11, linked.single { it.isFlex() }.order)
        assertEquals(4, linked.single { it.isDpDh() }.order)
        assertEquals((1..10).toList(), linked.battingOrders())
    }

    @Test
    fun withExtraHittersTheFlexBatsAfterThemToo() = runTest {
        val players = players(battingSubstitutes = 2)
        val lineup = Lineup(strategyId = strategy.id, mode = MODE_ENABLED, extraHitters = 2)
        val flex = players.first { it.order == 7 }
        val dp = players.first { it.playerId == 200L }

        val linked = saveDpAndFlex(lineup, strategy, dp.toPlayer(), flex.toPlayer(), players)
            .getOrThrow()

        assertEquals(13, linked.single { it.isFlex() }.order)
        assertEquals(7, linked.single { it.isDpDh() }.order)
        assertEquals((1..12).toList(), linked.battingOrders())
    }

    @Test
    fun aBattingSubstituteAsDpKeepsTheOrderContinuous() = runTest {
        val players = players(battingSubstitutes = 2)
        val lineup = Lineup(strategyId = strategy.id, mode = MODE_ENABLED, extraHitters = 2)
        val flex = players.first { it.order == 2 }
        val dp = players.first { it.playerId == 101L }

        val linked = saveDpAndFlex(lineup, strategy, dp.toPlayer(), flex.toPlayer(), players)
            .getOrThrow()

        assertEquals(13, linked.single { it.isFlex() }.order)
        assertEquals(2, linked.single { it.isDpDh() }.order)
        val orders = linked.battingOrders()
        assertEquals("no slot taken twice", orders.distinct(), orders)
        assertEquals((1..orders.size).toList(), orders)
        assertTrue(orders.size <= strategy.batterSize + 2)
    }

    @Test
    fun turningTheModeOffClosesTheDpSlot() = runTest {
        val players = players(battingSubstitutes = 0)
        val lineup = Lineup(strategyId = strategy.id, mode = MODE_ENABLED)
        val linked = saveDpAndFlex(
            lineup,
            strategy,
            players.first { it.playerId == 200L }.toPlayer(),
            players.first { it.order == 4 }.toPlayer(),
            players
        ).getOrThrow()

        val off = updateWithMode(
            linked,
            lineup.copy(mode = MODE_DISABLED),
            strategy,
            TeamType.SOFTBALL.id
        ).getOrThrow()

        assertTrue(off.none { it.isFlex() || it.isDpDh() })
        val orders = off.battingOrders()
        assertEquals((1..orders.size).toList(), orders)
    }
}
