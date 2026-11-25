/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.DashboardTile
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.TournamentWithLineup
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.usecases.GetDashboardTiles
import com.telen.easylineup.domain.usecases.ObserveDashboardTiles
import com.telen.easylineup.domain.usecases.exceptions.NoCurrentTeamException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.doSuspendableAnswer
import org.mockito.kotlin.stub

@RunWith(MockitoJUnitRunner::class)
internal class ObserveDashboardTilesTests {
    @Mock lateinit var teamRepo: TeamRepository
    @Mock lateinit var playerRepo: PlayerRepository
    @Mock lateinit var lineupRepo: LineupRepository
    @Mock lateinit var getDashboardTiles: GetDashboardTiles
    private val teams = MutableStateFlow(listOf(Team(id = 1L, name = "Panthers", main = true)))
    private val players = MutableStateFlow(listOf(player(1)))
    private val lineups = MutableStateFlow(emptyList<TournamentWithLineup>())
    private var tiles = Result.success(listOf(DashboardTile(position = 1, type = 1)))
    private var reads = 0
    private lateinit var observeDashboardTiles: ObserveDashboardTiles

    private fun player(id: Long) =
        Player(id = id, teamId = 1L, name = "p$id", shirtNumber = 1, licenseNumber = "")

    @Before
    fun init() {
        Mockito.`when`(teamRepo.observeTeams()).thenReturn(teams)
        Mockito.lenient().`when`(playerRepo.observePlayers(1L)).thenReturn(players)
        Mockito.lenient().`when`(lineupRepo.observeAllTournamentsWithLineups(1L))
            .thenReturn(lineups)
        getDashboardTiles.stub {
            onBlocking { invoke() } doSuspendableAnswer {
                reads++
                tiles
            }
        }
        observeDashboardTiles =
            ObserveDashboardTiles(teamRepo, playerRepo, lineupRepo, getDashboardTiles)
    }

    @Test
    fun readsTheTilesAgainWhenAPlayerIsDeleted() = runTest {
        val emitted = mutableListOf<List<DashboardTile>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            observeDashboardTiles().toList(emitted)
        }
        val updated = listOf(DashboardTile(position = 2, type = 2))

        tiles = Result.success(updated)
        players.value = emptyList()

        assertEquals(2, emitted.size)
        assertEquals(updated, emitted.last())
    }

    @Test
    fun emitsNothingWhenTheTilesAreTheSame() = runTest {
        val emitted = mutableListOf<List<DashboardTile>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            observeDashboardTiles().toList(emitted)
        }
        val before = reads

        players.value = listOf(player(1), player(2))

        assertTrue(reads > before)
        assertEquals(1, emitted.size)
    }

    @Test
    fun failsWhenThereIsNoTeamLeft() = runTest {
        teams.value = emptyList()
        tiles = Result.failure(NoCurrentTeamException())
        var error: Throwable? = null

        observeDashboardTiles().catch { error = it }.toList()

        assertTrue(error is NoCurrentTeamException)
    }
}
