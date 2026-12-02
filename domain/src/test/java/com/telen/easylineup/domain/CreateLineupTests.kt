/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import org.mockito.kotlin.any
import org.mockito.kotlin.check
import org.mockito.kotlin.verify
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.RosterPlayerStatus
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.TeamStrategy
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.usecases.CreateLineup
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
        strategy = TeamStrategy.STANDARD
        extraHitters = 0
        super.init()
    }
}

@RunWith(MockitoJUnitRunner::class)
internal class CreateLineupSoftballStandardTests : CreateLineupTests() {
    @Before
    override fun init() {
        strategy = TeamStrategy.STANDARD
        extraHitters = 0
        super.init()
    }
}

@RunWith(MockitoJUnitRunner::class)
internal class CreateLineupSoftballSlowpitchTests : CreateLineupTests() {
    @Before
    override fun init() {
        strategy = TeamStrategy.SLOWPITCH
        extraHitters = 0
        super.init()
    }
}

////////////// CUSTOM HITTER SIZE //////////////

@RunWith(MockitoJUnitRunner::class)
internal class CreateLineupBaseballCustomStandardTests : CreateLineupTests() {
    @Before
    override fun init() {
        strategy = TeamStrategy.STANDARD
        extraHitters = 3
        super.init()
    }
}

@RunWith(MockitoJUnitRunner::class)
internal class CreateLineupSoftballCustomStandardTests : CreateLineupTests() {
    @Before
    override fun init() {
        strategy = TeamStrategy.STANDARD
        extraHitters = 3
        super.init()
    }
}

@RunWith(MockitoJUnitRunner::class)
internal class CreateLineupSoftballCustomSlowpitchTests : CreateLineupTests() {
    @Before
    override fun init() {
        strategy = TeamStrategy.SLOWPITCH
        extraHitters = 3
        super.init()
    }
}

internal abstract class CreateLineupTests {
    var strategy: TeamStrategy = TeamStrategy.STANDARD
    var extraHitters: Int = 0
    private lateinit var lineup: Lineup

    @Mock
    private lateinit var lineupDao: LineupRepository
    @Mock
    private lateinit var teamDao: TeamRepository
    private lateinit var createLineup: CreateLineup
    private lateinit var roster: MutableList<RosterPlayerStatus>

    @Before
    open fun init() {
        createLineup = CreateLineup(
            lineupDao,
            GetTeam(teamDao, testDispatcherProvider()),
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
            strategy = strategy.id,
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
}
