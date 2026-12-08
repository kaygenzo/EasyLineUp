/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import com.telen.easylineup.domain.usecases.CheckNewTournament
import com.telen.easylineup.domain.usecases.GetTeam
import com.telen.easylineup.domain.usecases.exceptions.AlreadyExistingTournamentException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.verify

@RunWith(MockitoJUnitRunner::class)
internal class CheckNewTournamentTests {
    @Mock lateinit var repository: TournamentRepository
    @Mock lateinit var teams: TeamRepository
    private lateinit var checkNewTournament: CheckNewTournament
    private val tournament =
        Tournament(name = "  Cup ", createdAt = 0L, startTime = 0L, endTime = 0L)

    @Before
    fun init() = runTest {
        checkNewTournament = CheckNewTournament(
            repository,
            GetTeam(teams, testDispatcherProvider()),
            testDispatcherProvider()
        )
        Mockito.`when`(teams.getTeams())
            .thenReturn(listOf(Team(id = TEAM_ID, name = "team", main = true)))
    }

    @Test
    fun returnsItTrimmedForTheCurrentTeamWithoutSavingIt() = runTest {
        Mockito.`when`(repository.getTeamTournaments(TEAM_ID)).thenReturn(emptyList())

        val checked = checkNewTournament(tournament).getOrThrow()

        assertEquals("Cup", checked.name)
        assertEquals(TEAM_ID, checked.teamId)
        assertEquals(0L, checked.id)
        verify(repository, never()).insertTournament(any())
    }

    @Test
    fun refusesANameTheTeamAlreadyUses() = runTest {
        Mockito.`when`(repository.getTeamTournaments(TEAM_ID))
            .thenReturn(listOf(tournament.copy(id = 2L, name = "CUP", teamId = TEAM_ID)))

        val result = checkNewTournament(tournament)

        assertTrue(result.exceptionOrNull() is AlreadyExistingTournamentException)
    }

    private companion object {
        const val TEAM_ID = 3L
    }
}
