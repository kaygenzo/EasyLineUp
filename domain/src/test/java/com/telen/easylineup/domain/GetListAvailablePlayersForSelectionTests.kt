/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.PlayerWithPosition
import com.telen.easylineup.domain.model.RosterPlayerStatus
import com.telen.easylineup.domain.usecases.ApplyRosterToLineup
import com.telen.easylineup.domain.usecases.DeletePlayerFieldPosition
import com.telen.easylineup.domain.usecases.GetListAvailablePlayersForSelection
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Assert.assertTrue
import org.junit.Test

internal class GetListAvailablePlayersForSelectionTests : BaseUseCaseTests() {
    private val getListAvailablePlayersForSelection =
        GetListAvailablePlayersForSelection(testDispatcherProvider())
    private val players: List<PlayerWithPosition> = listOf(
        generate(1L, FieldPosition.PITCHER, PlayerFieldPosition.FLAG_NONE, 0, 1),
        generate(2L, null, PlayerFieldPosition.FLAG_NONE, 2, 2),
        generate(3L, FieldPosition.CENTER_FIELD, PlayerFieldPosition.FLAG_NONE, 9, 4),
        generate(4L, null, PlayerFieldPosition.FLAG_NONE, 10, 8),
        generate(
            5L,
            FieldPosition.SUBSTITUTE,
            PlayerFieldPosition.FLAG_NONE,
            0,
            16
        )
    )
    private var lineup = Lineup(id = 10L, teamId = 1L, roster = setOf(1L, 2L, 3L, 4L, 5L))

    private suspend fun startUseCase(
        position: FieldPosition?,
        players: List<PlayerWithPosition> = this.players,
        exception: Class<out Throwable>? = null
    ): Result<List<PlayerWithPosition>> {
        val result = getListAvailablePlayersForSelection(players, position, lineup)
        exception?.let {
            assertTrue(exception.isInstance(result.exceptionOrNull()))
        } ?: let {
            assertTrue(result.isSuccess)
        }
        return result
    }

    @Test
    fun shouldReturnEmptyListIfNoPlayersAvailable() = runTest {
        val result = startUseCase(players = mutableListOf(), position = FieldPosition.PITCHER)
        Assert.assertEquals(emptyList<PlayerWithPosition>(), result.getOrNull())
    }

    @Test
    fun shouldOnlyReturnPlayersWithoutFieldPositionOrSubstitutes() = runTest {
        val result = startUseCase(position = FieldPosition.PITCHER)
        result.getOrNull()!!.let {
            Assert.assertEquals(3, it.size)
            Assert.assertEquals(1, it.filter { it.playerId == 2L }.size)
            Assert.assertEquals(1, it.filter { it.playerId == 4L }.size)
            Assert.assertEquals(1, it.filter { it.playerId == 5L }.size)
        }
    }

    @Test
    fun shouldSortPlayersByFieldPositionCatcher() = runTest {
        val result = startUseCase(position = FieldPosition.CATCHER)
        result.getOrNull()!!.let {
            Assert.assertEquals(2, it[0].playerId)
            Assert.assertEquals(4, it[1].playerId)
        }
    }

    @Test
    fun shouldSortPlayersByFieldPositionSecondBase() = runTest {
        val result = startUseCase(position = FieldPosition.SECOND_BASE)
        result.getOrNull()!!.let {
            Assert.assertEquals(4, it[0].playerId)
            Assert.assertEquals(2, it[1].playerId)
        }
    }

    @Test
    fun shouldSortPlayersByNameWhateverTheAccents() = runTest {
        val bench = listOf("Zoé", "Éric", "Amy").mapIndexed { index, name ->
            generate(index + 1L, null, PlayerFieldPosition.FLAG_NONE, 0, 0)
                .copy(playerName = name)
        }
        val result = startUseCase(position = FieldPosition.CATCHER, players = bench)
        Assert.assertEquals(listOf("Amy", "Éric", "Zoé"), result.getOrNull()?.map { it.playerName })
    }

    @Test
    fun shouldReturnEmptyListWhenRosterIsEmpty() = runTest {
        lineup = lineup.copy(roster = emptySet())
        val result = startUseCase(position = FieldPosition.SECOND_BASE)
        Assert.assertEquals(emptyList<PlayerWithPosition>(), result.getOrNull())
    }

    @Test
    fun shouldReturnSomePlayersWhenRosterIsNotFull() = runTest {
        lineup = lineup.copy(roster = setOf(1L, 2L, 3L))
        val result = startUseCase(position = FieldPosition.SECOND_BASE)
        Assert.assertEquals(1, result.getOrNull()?.size)
        Assert.assertEquals(2L, result.getOrNull()?.first()?.playerId)
    }

    @Test
    fun shouldOfferEveryUnplacedPlayerWhenTheRosterIsTheWholeTeam() = runTest {
        lineup = lineup.copy(roster = null)
        val result = startUseCase(position = FieldPosition.PITCHER)
        Assert.assertEquals(listOf(2L, 4L, 5L), result.getOrNull()?.map { it.playerId })
    }

    /**
     * Editing a lineup whose roster has one player on the field, the roster sheet adds two more:
     * the lineup changes in memory only, and those two must be offered before it is saved.
     */
    @Test
    fun shouldOfferThePlayersARosterEditAddedBeforeTheLineupIsSaved() = runTest {
        val saved = Lineup(id = 10L, teamId = 1L, roster = setOf(1L))
        val draft = listOf(
            generate(1L, FieldPosition.PITCHER, PlayerFieldPosition.FLAG_NONE, 1, 1),
            generate(2L, null, PlayerFieldPosition.FLAG_NONE, 0, 2),
            generate(3L, null, PlayerFieldPosition.FLAG_NONE, 0, 4)
        )
        val roster = (1L..3L).map {
            RosterPlayerStatus(
                Player(id = it, teamId = 1L, name = "p$it", shirtNumber = 0, licenseNumber = ""),
                status = true,
                playerNumberOverlay = null
            )
        }
        val edited = ApplyRosterToLineup(DeletePlayerFieldPosition(testDispatcherProvider()))(
            saved,
            draft,
            roster
        ).getOrThrow()

        val result = getListAvailablePlayersForSelection(
            edited.players,
            FieldPosition.CATCHER,
            edited.lineup
        )

        Assert.assertEquals(listOf(2L, 3L), result.getOrThrow().map { it.playerId })
    }
}
