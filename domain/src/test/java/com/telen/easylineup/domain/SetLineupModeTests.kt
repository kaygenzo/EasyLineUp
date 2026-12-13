/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.MODE_DISABLED
import com.telen.easylineup.domain.model.MODE_ENABLED
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.usecases.GetTeam
import com.telen.easylineup.domain.usecases.SetLineupMode
import com.telen.easylineup.domain.usecases.UpdatePlayersWithLineupMode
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
internal class SetLineupModeTests {
    private val extraHitters = 0
    @Mock lateinit var teamDao: TeamRepository
    lateinit var setLineupMode: SetLineupMode
    lateinit var lineup: Lineup

    @Before
    fun init() {
        runBlocking {
        setLineupMode = SetLineupMode(
            GetTeam(teamDao, testDispatcherProvider()),
            UpdatePlayersWithLineupMode(testDispatcherProvider()),
            testDispatcherProvider()
        )

        val team = Team(id = 1L, name = "toto", type = TeamType.SOFTBALL.id, main = true)
        Mockito.`when`(teamDao.getTeams()).thenReturn(listOf(team))

        lineup = Lineup(
            1, "test1", 1, 1, MODE_DISABLED, PresetStrategies.CLASSIC.id, extraHitters, 3L
        )
    }
    }

    private suspend fun startUseCase(mode: Boolean) {
        lineup = lineup.copy(mode = if (mode) MODE_DISABLED else MODE_ENABLED)
        val lineupMode = if (mode) MODE_ENABLED else MODE_DISABLED
        val result = setLineupMode(mode, lineup, PresetStrategies.CLASSIC, emptyList())
        assertTrue(result.isSuccess)
        Assert.assertEquals(lineupMode, result.getOrNull()?.lineup?.mode)
    }

    @Test
    fun shouldSaveTheLineupModeNone() = runTest {
        startUseCase(false)
    }

    @Test
    fun shouldSaveTheLineupModeDh() = runTest {
        startUseCase(true)
    }
}
