/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.PlayerWithPosition
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.getDesignatedPlayerOrder
import com.telen.easylineup.domain.model.isDpDh
import com.telen.easylineup.domain.model.isFlex
import com.telen.easylineup.domain.model.toPlayer
import com.telen.easylineup.domain.usecases.SaveDpAndFlex
import com.telen.easylineup.domain.usecases.exceptions.NeedAssignBothPlayersException
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
internal class SaveDpAndFlexTests : BaseUseCaseTests() {
    private val strategy = PresetStrategies.CLASSIC
    private val extraHitters = 0
    private val lineup = Lineup(strategyId = strategy.id, extraHitters = extraHitters)
    private lateinit var useCase: SaveDpAndFlex
    lateinit var players: MutableList<PlayerWithPosition>

    @Before
    fun init() {

        useCase = SaveDpAndFlex(testDispatcherProvider())

        val noFlag = PlayerFieldPosition.FLAG_NONE
        players = mutableListOf(
            generate(1L, FieldPosition.PITCHER, noFlag, 1),
            generate(2L, FieldPosition.RIGHT_FIELD, noFlag, 2),
            generate(3L, FieldPosition.DP_DH, noFlag, 3),
            generate(4L, FieldPosition.SHORT_STOP, noFlag, 4),
            generate(5L, FieldPosition.SUBSTITUTE, noFlag, 0)
        )
    }

    private suspend fun startUseCase(
        dp: Player?,
        flex: Player?,
        players: List<PlayerWithPosition> = this.players,
        exception: Class<out Throwable>? = null
    ) {
        val playersSize = players.size
        val original = players.toList()
        val result = useCase(lineup, strategy, dp, flex, players)
        exception?.let {
            assertTrue(exception.isInstance(result.exceptionOrNull()))
        } ?: let {
            assertTrue(result.isSuccess)
            Assert.assertEquals("The input list must not change", original, players)
            val updated = result.getOrThrow()
            Assert.assertEquals("Size of player list must not change", playersSize, updated.size)
            if (players === this.players) {
                this.players.clear()
                this.players.addAll(updated)
            }
        }
    }

    @Test
    fun shouldTriggerAnErrorIfDpNotAssigned() = runTest {
        startUseCase(
            dp = null,
            flex = players.first().toPlayer(),
            players = players,
            NeedAssignBothPlayersException::class.java
        )
    }

    @Test
    fun shouldTriggerAnErrorIfFlexNotAssigned() = runTest {
        startUseCase(
            dp = players.first().toPlayer(),
            flex = null,
            players = players,
            NeedAssignBothPlayersException::class.java
        )
    }

    @Test
    fun shouldChangeFlagAndOrderOfTheFlex() = runTest {
        val dp = players[3]
        val flex = players[1]
        startUseCase(dp = dp.toPlayer(), flex = flex.toPlayer(), players = players)

        val newFlex = players.first { it.playerId == flex.playerId }
        Assert.assertEquals(PlayerFieldPosition.FLAG_FLEX, newFlex.flags)
        Assert.assertEquals(
            PresetStrategies.CLASSIC.getDesignatedPlayerOrder(extraHitters),
            newFlex.order
        )
    }

    @Test
    fun shouldChangeFlagAndOrderOfOldFlex() = runTest {
        players.replaceAll { it.copy(flags = PlayerFieldPosition.FLAG_FLEX) }

        val dp = players[3]
        val flex = players[1]
        startUseCase(dp = dp.toPlayer(), flex = flex.toPlayer(), players = players)

        // flex
        Assert.assertEquals(1, players.count { it.isFlex() })
        Assert.assertEquals(flex.playerId, players.firstOrNull { it.isFlex() }?.playerId)
        Assert.assertEquals(
            PresetStrategies.CLASSIC.getDesignatedPlayerOrder(extraHitters),
            players.first { it.playerId == flex.playerId }.order
        )

        // others
        Assert.assertEquals(4, players.count { !it.isFlex() })
        Assert.assertArrayEquals(
            longArrayOf(1L, 3L, 4L, 5L),
            players.filter { !it.isFlex() }.map { it.playerId }.sorted().toLongArray()
        )
    }

    @Test
    fun shouldAssignDpToExistingPosition() = runTest {
        val dp = players[3]
        val flex = players[1]
        startUseCase(dp = dp.toPlayer(), flex = flex.toPlayer(), players = players)

        Assert.assertEquals(1, players.count { it.isDpDh() })
        Assert.assertEquals(dp.playerId, players.firstOrNull { it.isDpDh() }?.playerId)
        Assert.assertEquals(2, players.firstOrNull { it.isDpDh() }?.order)
    }

    @Test
    fun shouldAssignDpToNotExistingPosition() = runTest {
        players.removeIf { it.isDpDh() }
        val dp = players[3]
        val flex = players[1]
        startUseCase(dp = dp.toPlayer(), flex = flex.toPlayer(), players = players)

        Assert.assertEquals(1, players.count { it.isDpDh() })
        Assert.assertEquals(dp.playerId, players.firstOrNull { it.isDpDh() }?.playerId)
        Assert.assertEquals(2, players.firstOrNull { it.isDpDh() }?.order)
    }

    @Test
    fun shouldReplaceBatterOrderWhenSwitchFlex() = runTest {
        players.clear()
        players.addAll(generateFullLineup(lineup, strategy, withDpDh = true))
        val dp = players.first { it.isDpDh() }.toPlayer()
        val oldFlex = players.first { it.isFlex() }
        val newFlex = players.first { it.isCatcher() }.toPlayer()
        val oldCatcherOrder = players.first { it.isCatcher() }.order

        startUseCase(dp = dp, flex = newFlex, players = players)
        Assert.assertEquals(
            strategy.getDesignatedPlayerOrder(lineup.extraHitters),
            players.first { it.isFlex() }.order
        )
        Assert.assertEquals(newFlex.id, players.first { it.isFlex() }.playerId)
        val formerFlex = players.first { it.playerId == oldFlex.playerId }
        Assert.assertEquals(PlayerFieldPosition.FLAG_NONE, formerFlex.flags)
        Assert.assertEquals(oldCatcherOrder, formerFlex.order)
    }
    @Test
    fun aBattingSubstituteMadeTheDpLeavesNoHoleInTheBattingOrder() = runTest {
        // The pitcher, batting 1st, becomes the flex and the substitute batting 11th the DP:
        // the DP takes the 1st, and the substitute batting 12th moves up to the 11th.
        val unlimited = Lineup(strategyId = strategy.id, extraHitters = UNLIMITED)
        val noFlag = PlayerFieldPosition.FLAG_NONE
        val draft = generateFullLineup(unlimited, strategy, withDpDh = false) + listOf(
            generate(20L, FieldPosition.SUBSTITUTE, noFlag, 10),
            generate(21L, FieldPosition.SUBSTITUTE, noFlag, 11),
            generate(22L, FieldPosition.SUBSTITUTE, noFlag, 12)
        )
        val pitcher = draft.first { it.position == FieldPosition.PITCHER.id }

        val updated = useCase(
            unlimited, strategy, draft[draft.size - 2].toPlayer(), pitcher.toPlayer(), draft
        ).getOrThrow()

        Assert.assertEquals(pitcher.order, updated.first { it.isDpDh() }.order)
        val battingOrder = updated.filter { it.order > 0 && !it.isFlex() }
            .map { it.order }.sorted()
        Assert.assertEquals((1..11).toList(), battingOrder)
        Assert.assertEquals(11, updated.first { it.playerId == 22L }.order)
    }

    @Test
    fun everyBatterAfterTheFreedSlotMovesUp() = runTest {
        // The 12th is a fielder's: the fielder moves up to the 11th, the substitute to the 12th.
        val unlimited = Lineup(strategyId = strategy.id, extraHitters = UNLIMITED)
        val noFlag = PlayerFieldPosition.FLAG_NONE
        val draft = listOf(
            generate(1L, FieldPosition.PITCHER, noFlag, 1),
            generate(2L, FieldPosition.CATCHER, noFlag, 12),
            generate(20L, FieldPosition.SUBSTITUTE, noFlag, 11),
            generate(21L, FieldPosition.SUBSTITUTE, noFlag, 13)
        )

        val updated = useCase(unlimited, strategy, draft[2].toPlayer(), draft[0].toPlayer(), draft)
            .getOrThrow()

        Assert.assertEquals(11, updated.first { it.playerId == 2L }.order)
        Assert.assertEquals(12, updated.first { it.playerId == 21L }.order)
    }

    @Test
    fun aBattingSubstituteMadeTheDpTakesTheFlexSlotEvenAfterTheirOwn() = runTest {
        // The substitute batting 11th becomes the DP and the catcher, batting 13th, the flex:
        // the DP takes the catcher's place, the 11th closes, so the DP ends up 12th and the
        // substitute batting 12th moves up to the 11th.
        val unlimited = Lineup(strategyId = strategy.id, extraHitters = UNLIMITED)
        val noFlag = PlayerFieldPosition.FLAG_NONE
        val draft = listOf(
            generate(1L, FieldPosition.PITCHER, noFlag, 1),
            generate(2L, FieldPosition.CATCHER, noFlag, 13),
            generate(20L, FieldPosition.SUBSTITUTE, noFlag, 11),
            generate(21L, FieldPosition.SUBSTITUTE, noFlag, 12),
            generate(22L, FieldPosition.SUBSTITUTE, noFlag, 14)
        )

        val updated = useCase(unlimited, strategy, draft[2].toPlayer(), draft[1].toPlayer(), draft)
            .getOrThrow()

        Assert.assertEquals(11, updated.first { it.playerId == 21L }.order)
        Assert.assertEquals(12, updated.first { it.isDpDh() }.order)
        Assert.assertEquals(13, updated.first { it.playerId == 22L }.order)
    }

    @Test
    fun confirmingTheSameDpAndFlexAgainLeavesTheBenchAsItWas() = runTest {
        // A substitute on the bench only, with unlimited extra hitters (as an imported lineup can
        // have): confirming the same DP and flex again frees no slot, so nobody joins the order.
        val unlimited = Lineup(strategyId = strategy.id, extraHitters = UNLIMITED)
        val draft = generateFullLineup(unlimited, strategy, withDpDh = true) +
            generate(20L, FieldPosition.SUBSTITUTE, PlayerFieldPosition.FLAG_NONE, 0)
        val dp = draft.first { it.isDpDh() }
        val flex = draft.first { it.isFlex() }

        val updated = useCase(unlimited, strategy, dp.toPlayer(), flex.toPlayer(), draft)
            .getOrThrow()

        Assert.assertEquals(0, updated.first { it.playerId == 20L }.order)
        Assert.assertEquals(dp.order, updated.first { it.isDpDh() }.order)
    }

    @Test
    fun changingTheFlexLeavesTheBenchAsItWas() = runTest {
        val unlimited = Lineup(strategyId = strategy.id, extraHitters = UNLIMITED)
        val draft = generateFullLineup(unlimited, strategy, withDpDh = true) +
            generate(20L, FieldPosition.SUBSTITUTE, PlayerFieldPosition.FLAG_NONE, 0)
        val dp = draft.first { it.isDpDh() }
        val catcher = draft.first { it.position == FieldPosition.CATCHER.id }

        val updated = useCase(unlimited, strategy, dp.toPlayer(), catcher.toPlayer(), draft)
            .getOrThrow()

        Assert.assertEquals(0, updated.first { it.playerId == 20L }.order)
    }

    @Test
    fun aBattingSubstituteMadeTheDpLetsTheFirstOnTheBenchBat() = runTest {
        // Two extra hitters, batting 10th and 11th, and one more on the bench: the one batting
        // 10th becomes the DP, the 11th moves up, and the one on the bench takes the 11th.
        val limited = Lineup(strategyId = strategy.id, extraHitters = 2)
        val noFlag = PlayerFieldPosition.FLAG_NONE
        val draft = generateFullLineup(limited, strategy, withDpDh = false) + listOf(
            generate(20L, FieldPosition.SUBSTITUTE, noFlag, 10),
            generate(21L, FieldPosition.SUBSTITUTE, noFlag, 11),
            generate(22L, FieldPosition.SUBSTITUTE, noFlag, 0)
        )
        val pitcher = draft.first { it.position == FieldPosition.PITCHER.id }

        val updated = useCase(limited, strategy, draft.first { it.playerId == 20L }.toPlayer(),
            pitcher.toPlayer(), draft).getOrThrow()

        Assert.assertEquals(10, updated.first { it.playerId == 21L }.order)
        Assert.assertEquals(11, updated.first { it.playerId == 22L }.order)
    }

    private companion object {
        const val UNLIMITED = 255
    }
}
