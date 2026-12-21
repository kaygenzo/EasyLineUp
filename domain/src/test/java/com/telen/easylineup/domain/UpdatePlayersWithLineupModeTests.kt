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
import com.telen.easylineup.domain.model.getDesignatedPlayerOrder
import com.telen.easylineup.domain.model.isDpDhOrFlex
import com.telen.easylineup.domain.model.isPitcher
import com.telen.easylineup.domain.model.isSubstitute
import com.telen.easylineup.domain.usecases.UpdatePlayersWithLineupMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
internal class UpdatePlayersWithLineupModeTests {
    private val extraHitters = 0
    private val strategy = PresetStrategies.CLASSIC
    private var lineup = Lineup(strategyId = this.strategy.id, extraHitters = extraHitters)
    lateinit var updatePlayersWithLineupMode: UpdatePlayersWithLineupMode
    lateinit var players: MutableList<PlayerWithPosition>

    @Before
    fun init() {
        updatePlayersWithLineupMode = UpdatePlayersWithLineupMode(testDispatcherProvider())
        players = mutableListOf()
        players.add(
            PlayerWithPosition(
                "toto", 0, 1, "1", 1, null,
                FieldPosition.SECOND_BASE.id, 0f, 0f, PlayerFieldPosition.FLAG_NONE, 0, 1, 1, 1, 1
            )
        )
        players.add(
            PlayerWithPosition(
                "tata", 0, 2, "2", 1, null,
                FieldPosition.CATCHER.id, 0f, 0f, PlayerFieldPosition.FLAG_NONE, 2, 2, 2, 1, 2
            )
        )
        players.add(
            PlayerWithPosition(
                "titi", 0, 3, "3", 1, null,
                FieldPosition.CENTER_FIELD.id, 0f, 0f, PlayerFieldPosition.FLAG_NONE, 4, 3, 3, 1, 4
            )
        )
        players.add(
            PlayerWithPosition(
                "tutu", 0, 4, "4", 1, null,
                FieldPosition.FIRST_BASE.id, 0f, 0f, PlayerFieldPosition.FLAG_NONE, 6, 4, 4, 1, 8
            )
        )
        players.add(
            PlayerWithPosition(
                "tete",
                0,
                5,
                "5",
                1,
                null,
                FieldPosition.SUBSTITUTE.id,
                0f,
                0f,
                PlayerFieldPosition.FLAG_NONE,
                0,
                5,
                5,
                1,
                16
            )
        )
    }

    private suspend fun startUseCase(
        teamType: TeamType?,
        lineupMode: Boolean,
        players: List<PlayerWithPosition> = this.players,
        exception: Class<out Throwable>? = null
    ) {
        lineup = lineup.copy(mode = if (lineupMode) MODE_ENABLED else MODE_DISABLED)
        val playersSize = players.size
        val original = players.toList()
        val result = updatePlayersWithLineupMode(
            players,
            lineup,
            strategy,
            teamType?.id ?: 1_000
        )
        exception?.let {
            assertTrue(exception.isInstance(result.exceptionOrNull()))
        } ?: let {
            assertTrue(result.isSuccess)
            Assert.assertEquals("The input list must not change", original, players)
            val updated = result.getOrThrow()
            Assert.assertEquals(playersSize, updated.size)
            if (players === this.players) {
                this.players.clear()
                this.players.addAll(updated)
            }
        }
    }

    @Test
    fun shouldTriggerAnExceptionIfTeamTypeIsUnknown() = runTest {
        startUseCase(
            teamType = null,
            lineupMode = true,
            exception = IllegalArgumentException::class.java
        )
    }

    @Test
    fun shouldDoNothingIfListEmptyAndDpEnabled() = runTest {
        val playersCopy = players.map { it.copy() }
        startUseCase(players = mutableListOf(), lineupMode = true, teamType = TeamType.BASEBALL)
        Assert.assertArrayEquals(players.toTypedArray(), playersCopy.toTypedArray())
    }

    @Test
    fun shouldDoNothingIfListEmptyAndDpDisabled() = runTest {
        val playersCopy = players.map { it.copy() }
        startUseCase(players = mutableListOf(), lineupMode = false, teamType = TeamType.BASEBALL)
        Assert.assertArrayEquals(players.toTypedArray(), playersCopy.toTypedArray())
    }

    @Test
    fun shouldDoNothingIfDesignatedPlayerEnabledAndSoftballTeam() = runTest {
        val playersCopy = players.map { it.copy() }
        startUseCase(players = mutableListOf(), lineupMode = true, teamType = TeamType.SOFTBALL)
        Assert.assertArrayEquals(players.toTypedArray(), playersCopy.toTypedArray())
    }

    @Test
    fun shouldDoNothingIfDpEnabledAndNoPitcherAssigned() = runTest {
        val playersCopy = players.map { it.copy() }
        startUseCase(teamType = TeamType.BASEBALL, lineupMode = true)
        Assert.assertArrayEquals(players.toTypedArray(), playersCopy.toTypedArray())
    }

    @Test
    fun shouldDoNothingIfDpDisabledAndNoPitcherOrDpassigned() = runTest {
        val playersCopy = players.map { it.copy() }
        startUseCase(teamType = TeamType.BASEBALL, lineupMode = false)
        Assert.assertArrayEquals(players.toTypedArray(), playersCopy.toTypedArray())
    }

    @Test
    fun shouldUpdatePitcherOrderTo10IfAssignedAndDpEnabled() = runTest {
        players.edit(0) { copy(position = FieldPosition.PITCHER.id) }
        startUseCase(TeamType.BASEBALL, lineupMode = true)
        val pitcher = players.first { it.isPitcher() }
        val expectedOrder = PresetStrategies.CLASSIC.getDesignatedPlayerOrder(extraHitters)
        Assert.assertEquals(expectedOrder, pitcher.order)
        Assert.assertEquals(PlayerFieldPosition.FLAG_FLEX, pitcher.flags)
    }

    /** Baseball: the pitcher is the flex, with the DH, if any, batting at [dhOrder]. */
    private fun turnOnDh(dhOrder: Int?) {
        players.edit(0) {
            copy(
                position = FieldPosition.PITCHER.id,
                order = 10,
                flags = PlayerFieldPosition.FLAG_FLEX
            )
        }
        dhOrder?.let {
            players.edit(4) { copy(position = FieldPosition.DP_DH.id, order = it) }
        }
    }

    private fun assertPitcherBatsAt(order: Int) {
        val pitcher = players.first { it.isPitcher() }
        Assert.assertEquals("toto", pitcher.playerName)
        Assert.assertEquals(order, pitcher.order)
        Assert.assertEquals(PlayerFieldPosition.FLAG_NONE, pitcher.flags)
        Assert.assertNull(players.firstOrNull { it.isDpDhOrFlex() })
    }

    @Test
    fun theBaseballPitcherTakesTheDhSlotWhenTheDhIsTurnedOff() = runTest {
        turnOnDh(dhOrder = 1)

        startUseCase(TeamType.BASEBALL, lineupMode = false)

        assertPitcherBatsAt(1)
        val formerDh = players[4]
        Assert.assertTrue(formerDh.isSubstitute())
        Assert.assertEquals(0, formerDh.order)
        Assert.assertEquals(listOf(2, 4, 6), players.subList(1, 4).map { it.order })
    }

    @Test
    fun theBaseballPitcherTakesBackTheFreeSlotWithoutADh() = runTest {
        // batters 1, 2 and 4: the pitcher used to bat third
        players.edit(1) { copy(order = 1) }
        players.edit(2) { copy(order = 2) }
        players.edit(3) { copy(order = 4) }
        turnOnDh(dhOrder = null)

        startUseCase(TeamType.BASEBALL, lineupMode = false)

        assertPitcherBatsAt(3)
    }

    @Test
    fun theBaseballPitcherBatsLastWithoutADhNorAFreeSlot() = runTest {
        players.edit(1) { copy(order = 1) }
        players.edit(2) { copy(order = 2) }
        players.edit(3) { copy(order = 3) }
        turnOnDh(dhOrder = null)

        startUseCase(TeamType.BASEBALL, lineupMode = false)

        assertPitcherBatsAt(4)
    }

    @Test
    fun theFormerDhKeepsBattingInAFreeExtraHitterSlot() = runTest {
        lineup = lineup.copy(extraHitters = 1)
        players.edit(1) { copy(order = 1) }
        players.edit(2) { copy(order = 2) }
        players.edit(3) { copy(order = 4) }
        turnOnDh(dhOrder = 3)

        startUseCase(TeamType.BASEBALL, lineupMode = false)

        assertPitcherBatsAt(3)
        Assert.assertTrue(players[4].isSubstitute())
        Assert.assertEquals(5, players[4].order)
    }

    @Test
    fun theDhSlotClosesWithoutAPitcher() = runTest {
        players.edit(0) { copy(position = FieldPosition.SECOND_BASE.id, order = 3) }
        players.edit(1) { copy(order = 1) }
        players.edit(2) { copy(order = 4) }
        players.edit(3) { copy(order = 5) }
        players.edit(4) { copy(position = FieldPosition.DP_DH.id, order = 2) }

        startUseCase(TeamType.BASEBALL, lineupMode = false)

        Assert.assertNull(players.firstOrNull { it.isDpDhOrFlex() })
        Assert.assertEquals(listOf(2, 1, 3, 4, 0), players.map { it.order })
    }

    @Test
    fun theSoftballFlexStillGoesToTheBenchWithTheDp() = runTest {
        turnOnDh(dhOrder = 1)

        startUseCase(TeamType.SOFTBALL, lineupMode = false)

        Assert.assertNull(players.firstOrNull { it.isPitcher() })
        Assert.assertNull(players.firstOrNull { it.isDpDhOrFlex() })
    }
}
