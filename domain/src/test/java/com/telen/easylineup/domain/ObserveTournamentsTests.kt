/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import com.telen.easylineup.domain.usecases.ObserveCurrentTeam
import com.telen.easylineup.domain.usecases.ObserveTournaments
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
internal class ObserveTournamentsTests {
    @Mock lateinit var tournamentDao: TournamentRepository
    @Mock lateinit var teamDao: TeamRepository
    lateinit var observeTournaments: ObserveTournaments

    @Before
    fun init() {
        observeTournaments = ObserveTournaments(tournamentDao, ObserveCurrentTeam(teamDao))
    }

    @Test
    fun givesTheCurrentTeamsTournamentsOnly() = runTest {
        val tournaments = listOf(Tournament(id = 1L, name = "Cup", 0L, 0L, 0L, teamId = 2L))
        Mockito.`when`(teamDao.observeTeams()).thenReturn(flowOf(listOf(
            Team(id = 1L, name = "other", main = false),
            Team(id = 2L, name = "current", main = true)
        )))
        Mockito.`when`(tournamentDao.observeTeamTournaments(2L)).thenReturn(flowOf(tournaments))

        assertEquals(listOf(tournaments), observeTournaments().toList())
    }

    @Test
    fun givesNoneWithoutACurrentTeam() = runTest {
        Mockito.`when`(teamDao.observeTeams()).thenReturn(flowOf(emptyList()))

        assertEquals(listOf(emptyList<Tournament>()), observeTournaments().toList())
    }
}
