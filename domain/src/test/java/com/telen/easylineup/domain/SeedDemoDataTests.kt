/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.export.ExportBase
import com.telen.easylineup.domain.model.export.LineupExport
import com.telen.easylineup.domain.model.export.TeamExport
import com.telen.easylineup.domain.model.export.TournamentExport
import com.telen.easylineup.domain.model.export.shiftedBy
import com.telen.easylineup.domain.ports.DemoData
import com.telen.easylineup.domain.ports.DemoDataSource
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.usecases.ImportData
import com.telen.easylineup.domain.usecases.ImportResult
import com.telen.easylineup.domain.usecases.SeedDemoData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@RunWith(MockitoJUnitRunner::class)
internal class SeedDemoDataTests {
    @Mock lateinit var source: DemoDataSource
    @Mock lateinit var importData: ImportData
    @Mock lateinit var teams: TeamRepository
    private var now = WRITTEN_FOR
    private lateinit var seedDemoData: SeedDemoData

    @Before
    fun init() {
        seedDemoData = SeedDemoData(source, teams, importData, { now }, testDispatcherProvider())
    }

    @Test
    fun nothingIsImportedWithoutADataSet() = runTest {
        whenever(source.pending()).thenReturn(null)

        assertTrue(seedDemoData().isSuccess)

        verify(importData, never()).invoke(any(), any())
        verify(source, never()).markImported()
    }

    @Test
    fun theDataSetIsImportedOnceWithItsDatesMovedToToday() = runTest {
        whenever(source.pending()).thenReturn(DemoData(export(), WRITTEN_FOR))
        whenever(teams.getTeams()).thenReturn(emptyList())
        whenever(importData.invoke(any(), eq(false))).thenReturn(Result.success(ImportResult()))
        // Ten days and five hours later: the dates move by the ten days only.
        now = WRITTEN_FOR + 10 * DAY + 5 * HOUR

        assertTrue(seedDemoData().isSuccess)

        val imported = argumentCaptor<ExportBase>()
        verify(importData).invoke(imported.capture(), eq(false))
        assertEquals(export().shiftedBy(10 * DAY), imported.firstValue)
        verify(source).markImported()
    }

    @Test
    fun anInstallWithTeamsKeepsThemAlone() = runTest {
        whenever(source.pending()).thenReturn(DemoData(export(), WRITTEN_FOR))
        whenever(teams.getTeams()).thenReturn(listOf(Team(id = 1, name = "Mine", main = true)))

        assertTrue(seedDemoData().isSuccess)

        verify(importData, never()).invoke(any(), any())
        verify(source).markImported()
    }

    @Test
    fun aFailedImportIsTriedAgainNextTime() = runTest {
        whenever(source.pending()).thenReturn(DemoData(export(), WRITTEN_FOR))
        whenever(teams.getTeams()).thenReturn(emptyList())
        whenever(importData.invoke(anyOrNull(), any()))
            .thenReturn(Result.failure(IllegalStateException()))

        assertTrue(seedDemoData().isFailure)

        verify(source, never()).markImported()
    }

    @Test
    fun shiftingMovesEveryDateButTheUnsetOnes() {
        val shifted = export().shiftedBy(DAY)

        val team = shifted.teams.single()
        assertEquals(1_000 + DAY, team.createdAt)
        val dated = team.tournaments[0]
        assertEquals(listOf(2_000 + DAY, 3_000 + DAY, 4_000 + DAY),
            listOf(dated.createdAt, dated.startTime, dated.endTime))
        val lineup = dated.lineups.single()
        assertEquals(listOf(5_000 + DAY, 6_000 + DAY, 7_000 + DAY),
            listOf(lineup.eventTime, lineup.createdAt, lineup.editedAt))
        val undated = team.tournaments[1]
        assertEquals(listOf(2_000 + DAY, 0L, 0L),
            listOf(undated.createdAt, undated.startTime, undated.endTime))
        assertEquals(0L, undated.lineups.single().eventTime)
    }

    private fun export() = ExportBase(listOf(TeamExport(
        id = "team", name = "Team", image = null, type = 1, main = true, createdAt = 1_000,
        players = emptyList(),
        tournaments = listOf(
            TournamentExport("dated", "Dated", 2_000, 3_000, 4_000, null,
                listOf(lineup("dated-lineup", 5_000))),
            TournamentExport("undated", "Undated", 2_000, 0, 0, null,
                listOf(lineup("undated-lineup", 0)))
        )
    )))

    private fun lineup(id: String, eventTime: Long) = LineupExport(
        id = id, name = id, eventTime = eventTime, createdAt = 6_000, editedAt = 7_000,
        mode = 0, strategy = 0, extraHitters = 0, roster = null,
        playerPositions = emptyList(), playerNumberOverlays = emptyList()
    )

    private companion object {
        const val HOUR = 60 * 60 * 1000L
        const val DAY = 24 * HOUR
        const val WRITTEN_FOR = 1_767_225_600_000L
    }
}
