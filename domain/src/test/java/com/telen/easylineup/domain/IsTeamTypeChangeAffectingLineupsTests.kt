/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.usecases.IsTeamTypeChangeAffectingLineups
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito

internal class IsTeamTypeChangeAffectingLineupsTests {
    private val lineups = Mockito.mock(LineupRepository::class.java)
    private val isAffecting = IsTeamTypeChangeAffectingLineups(lineups, testDispatcherProvider())
    private val team = Team(id = 3L, name = "Tigers", type = TeamType.BASEBALL_5.id, main = true)

    @Test
    fun aTypeChangeOnATeamWithLineupsAffectsThem() = runTest {
        Mockito.`when`(lineups.getLastLineup(3L)).thenReturn(Lineup(id = 7L))
        assertTrue(isAffecting(team, TeamType.BASEBALL.id).getOrThrow())
    }

    @Test
    fun aTypeChangeOnATeamWithoutLineupsAffectsNothing() = runTest {
        Mockito.`when`(lineups.getLastLineup(3L)).thenReturn(null)
        assertFalse(isAffecting(team, TeamType.BASEBALL.id).getOrThrow())
    }

    @Test
    fun keepingTheSameTypeAffectsNothing() = runTest {
        assertFalse(isAffecting(team, TeamType.BASEBALL_5.id).getOrThrow())
    }

    @Test
    fun aNewTeamAffectsNothing() = runTest {
        assertFalse(isAffecting(team.copy(id = 0L), null).getOrThrow())
        assertFalse(isAffecting(team.copy(id = 0L), TeamType.BASEBALL.id).getOrThrow())
    }
}
