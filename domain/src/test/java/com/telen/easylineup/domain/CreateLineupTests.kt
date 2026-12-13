/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import org.mockito.kotlin.any
import org.mockito.kotlin.check
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.RosterPlayerStatus
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import com.telen.easylineup.domain.usecases.CheckNewTournament
import com.telen.easylineup.domain.usecases.CreateLineup
import com.telen.easylineup.domain.usecases.SaveTournament
import com.telen.easylineup.domain.usecases.exceptions.AlreadyExistingTournamentException
import com.telen.easylineup.domain.usecases.GetTeam
import com.telen.easylineup.domain.usecases.exceptions.LineupIncompleteException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
internal class CreateLineupBaseballStandardTests : CreateLineupTests() {
    @Before
    override fun init() {
        strategy = PresetStrategies.CLASSIC
        extraHitters = 0
        super.init()
    }
}

@RunWith(MockitoJUnitRunner::class)
internal class CreateLineupSoftballStandardTests : CreateLineupTests() {
    @Before
    override fun init() {
        strategy = PresetStrategies.CLASSIC
        extraHitters = 0
        super.init()
    }
}

@RunWith(MockitoJUnitRunner::class)
internal class CreateLineupSoftballSlowpitchTests : CreateLineupTests() {
    @Before
    override fun init() {
        strategy = PresetStrategies.SLOWPITCH
        extraHitters = 0
        super.init()
    }
}

////////////// CUSTOM HITTER SIZE //////////////

@RunWith(MockitoJUnitRunner::class)
internal class CreateLineupBaseballCustomStandardTests : CreateLineupTests() {
    @Before
    override fun init() {
        strategy = PresetStrategies.CLASSIC
        extraHitters = 3
        super.init()
    }
}

@RunWith(MockitoJUnitRunner::class)
internal class CreateLineupSoftballCustomStandardTests : CreateLineupTests() {
    @Before
    override fun init() {
        strategy = PresetStrategies.CLASSIC
        extraHitters = 3
        super.init()
    }
}

@RunWith(MockitoJUnitRunner::class)
internal class CreateLineupSoftballCustomSlowpitchTests : CreateLineupTests() {
    @Before
    override fun init() {
        strategy = PresetStrategies.SLOWPITCH
        extraHitters = 3
        super.init()
    }
}

internal abstract class CreateLineupTests {
    var strategy: DefenseStrategy = PresetStrategies.CLASSIC
    var extraHitters: Int = 0
    private lateinit var lineup: Lineup

    @Mock
    private lateinit var lineupDao: LineupRepository
    @Mock
    private lateinit var teamDao: TeamRepository
    @Mock
    private lateinit var tournamentDao: TournamentRepository
    private val transactionRunner = TestTransactionRunner()
    private lateinit var createLineup: CreateLineup
    private lateinit var roster: MutableList<RosterPlayerStatus>

    @Before
    open fun init() {
        val getTeam = GetTeam(teamDao, testDispatcherProvider())
        createLineup = CreateLineup(
            lineupDao,
            FakeStrategyRepository(),
            getTeam,
            SaveTournament(
                tournamentDao,
                CheckNewTournament(tournamentDao, getTeam, testDispatcherProvider()),
                fixedClock(),
                testDispatcherProvider()
            ),
            transactionRunner,
            fixedClock(),
            testDispatcherProvider()
        )

        runBlocking {
            Mockito.`when`(teamDao.getTeams())
                .thenReturn(listOf(Team(id = 1L, name = "toto", main = true)))

            Mockito.`when`(lineupDao.insertLineup(any())).thenReturn(1L)
        }

        lineup = Lineup(
            name = "title",
            strategyId = strategy.id,
            extraHitters = extraHitters,
            tournamentId = 1L
        )

        roster = mutableListOf(
            RosterPlayerStatus(Player(1, 1, "toto", 1, "1"), true, null),
            RosterPlayerStatus(Player(2, 1, "tata", 1, "1"), true, null),
            RosterPlayerStatus(Player(3, 1, "titi", 1, "1"), true, null)
        )
    }

    private suspend fun startUseCase(roster: List<RosterPlayerStatus>): Result<Lineup> {
        val result = createLineup(lineup, roster)
        assertTrue(result.isSuccess)
        return result
    }

    @Test
    fun shouldLineupSavedWithRosterNullForAll() = runTest {
        startUseCase(roster)
        verify(lineupDao).insertLineup(check {
            Assert.assertNull(null, it.roster)
        })
    }

    @Test
    fun shouldLineupSavedWithRosterNotNullForSelection() = runTest {
        roster.add(RosterPlayerStatus(Player(4, 1, "tutu", 1, "1"), false, null))
        startUseCase(roster)
        verify(lineupDao).insertLineup(check {
            Assert.assertEquals(setOf(1L, 2L, 3L), it.roster)
        })
    }

    @Test
    fun shouldStampTheCreationAndEditionTimesWithTheClock() = runTest {
        val result = startUseCase(roster)

        Assert.assertEquals(TEST_NOW, result.getOrNull()?.createdTimeInMillis)
        Assert.assertEquals(TEST_NOW, result.getOrNull()?.editedTimeInMillis)
    }

    @Test
    fun shouldSavedSuccessfullyTheNewLineup() = runTest {
        val result = startUseCase(roster)
        Assert.assertEquals(1L, result.getOrNull()?.id)
    }

    @Test
    fun shouldTriggerAnExceptionIfLineupNameEmpty() = runTest {
        lineup = lineup.copy(name = "      ")
        val error = createLineup(lineup, roster).exceptionOrNull() as LineupIncompleteException
        assertTrue(error.nameMissing)
        assertFalse(error.tournamentMissing)
    }

    @Test
    fun shouldTriggerAnExceptionIfTournamentMissing() = runTest {
        lineup = lineup.copy(tournamentId = 0)
        val error = createLineup(lineup, roster).exceptionOrNull() as LineupIncompleteException
        assertFalse(error.nameMissing)
        assertTrue(error.tournamentMissing)
    }

    @Test
    fun shouldReportBothMissingFieldsAtOnce() = runTest {
        lineup = lineup.copy(name = "", tournamentId = 0)
        val error = createLineup(lineup, roster).exceptionOrNull() as LineupIncompleteException
        assertTrue(error.nameMissing)
        assertTrue(error.tournamentMissing)
    }

    private val newTournament =
        Tournament(name = " Cup ", createdAt = 0L, startTime = 0L, endTime = 0L)

    @Test
    fun shouldCreateTheNewTournamentAlongWithTheLineupInOneTransaction() = runTest {
        Mockito.`when`(tournamentDao.getTeamTournaments(1L)).thenReturn(emptyList())
        Mockito.`when`(tournamentDao.insertTournament(any())).thenAnswer {
            assertTrue(transactionRunner.isInTransaction)
            9L
        }
        Mockito.`when`(lineupDao.insertLineup(any())).thenAnswer {
            assertTrue(transactionRunner.isInTransaction)
            1L
        }

        val result = createLineup(lineup.copy(tournamentId = 0), roster, newTournament)

        Assert.assertEquals(9L, result.getOrThrow().tournamentId)
        Assert.assertEquals(1, transactionRunner.transactions)
        verify(tournamentDao).insertTournament(check {
            Assert.assertEquals("Cup", it.name)
            Assert.assertEquals(1L, it.teamId)
            Assert.assertEquals(TEST_NOW, it.createdAt)
        })
        verify(lineupDao).insertLineup(check { Assert.assertEquals(9L, it.tournamentId) })
    }

    @Test
    fun shouldCreateNeitherWhenTheNewTournamentNameIsTaken() = runTest {
        Mockito.`when`(tournamentDao.getTeamTournaments(1L)).thenReturn(
            listOf(newTournament.copy(id = 4L, name = "cup", teamId = 1L))
        )

        val result = createLineup(lineup.copy(tournamentId = 0), roster, newTournament)

        assertTrue(result.exceptionOrNull() is AlreadyExistingTournamentException)
        verify(tournamentDao, never()).insertTournament(any())
        verify(lineupDao, never()).insertLineup(any())
    }

    @Test
    fun shouldRollTheNewTournamentBackWhenTheLineupFails() = runTest {
        Mockito.`when`(tournamentDao.getTeamTournaments(1L)).thenReturn(emptyList())
        Mockito.`when`(tournamentDao.insertTournament(any())).thenReturn(9L)
        Mockito.`when`(lineupDao.insertLineup(any())).thenThrow(IllegalStateException("db"))

        val result = createLineup(lineup.copy(tournamentId = 0), roster, newTournament)

        assertTrue(result.isFailure)
        Assert.assertEquals(1, transactionRunner.rollbacks)
    }

    @Test
    fun shouldNotReportTheTournamentMissingWithANewOne() = runTest {
        val error = createLineup(lineup.copy(name = "", tournamentId = 0), roster, newTournament)
            .exceptionOrNull() as LineupIncompleteException

        assertTrue(error.nameMissing)
        assertFalse(error.tournamentMissing)
        verify(tournamentDao, never()).insertTournament(any())
    }
}
