/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.PlayerWithPosition
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.PlayerNumberOverlayRepository
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.usecases.GetListAvailablePlayersForSelection
import com.telen.easylineup.domain.usecases.GetRoster
import com.telen.easylineup.domain.usecases.GetTeam
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
internal class GetListAvailablePlayersForSelectionTests : BaseUseCaseTests() {
    @Mock lateinit var lineupDao: LineupRepository
    @Mock lateinit var playerDao: PlayerRepository
    @Mock lateinit var playerNumberOverlayDao: PlayerNumberOverlayRepository
    @Mock lateinit var teamDao: TeamRepository
    lateinit var getListAvailablePlayersForSelection: GetListAvailablePlayersForSelection
    lateinit var players: MutableList<PlayerWithPosition>
    lateinit var lineup: Lineup

    @Before
    fun init() {
        runBlocking {
        val getRoster = GetRoster(
            dao = playerDao,
            playerNumberOverlayDao = playerNumberOverlayDao,
            lineupDao = lineupDao,
            getTeam = GetTeam(teamDao, testDispatcherProvider()),
            dispatcherProvider = testDispatcherProvider()
        )
        getListAvailablePlayersForSelection = GetListAvailablePlayersForSelection(
            getRoster,
            testDispatcherProvider()
        )

        val team = Team(id = 1L, name = "toto", main = true)
        Mockito.`when`(teamDao.getTeams()).thenReturn(listOf(team))

        lineup = Lineup(id = 10L, teamId = team.id, roster = setOf(1L, 2L, 3L, 4L, 5L))

        players = mutableListOf(
            generate(1L, FieldPosition.PITCHER, PlayerFieldPosition.FLAG_NONE, 0, 1),
            generate(2L, null, PlayerFieldPosition.FLAG_NONE, 2, 2),
            generate(3L, FieldPosition.CENTER_FIELD, PlayerFieldPosition.FLAG_NONE, 9, 4),
            generate(4L, null, PlayerFieldPosition.FLAG_NONE, 10, 8),
            generate(
                5L,
                FieldPosition.SUBSTITUTE,
                PlayerFieldPosition.FLAG_NONE,
                Constants.SUBSTITUTE_ORDER_VALUE,
                16
            )
        )

        val teamPlayers = mutableListOf(
            Player(id = 1L, teamId = team.id, name = "p1", shirtNumber = 1, licenseNumber = "1"),
            Player(id = 2L, teamId = team.id, name = "p2", shirtNumber = 2, licenseNumber = "2"),
            Player(id = 3L, teamId = team.id, name = "p3", shirtNumber = 3, licenseNumber = "3"),
            Player(id = 4L, teamId = team.id, name = "p4", shirtNumber = 4, licenseNumber = "4"),
            Player(id = 5L, teamId = team.id, name = "p5", shirtNumber = 5, licenseNumber = "5")
        )

        Mockito.`when`(lineupDao.getLineupById(lineup.id)).thenAnswer { lineup }
        Mockito.`when`(playerDao.getPlayersByTeamId(team.id)).thenReturn(teamPlayers)
        Mockito.`when`(playerNumberOverlayDao.getPlayersNumberOverlay(lineup.id))
            .thenReturn(emptyList())
    }
    }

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
}
