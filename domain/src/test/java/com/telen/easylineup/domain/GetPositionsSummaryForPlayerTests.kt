/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.PositionWithLineup
import com.telen.easylineup.domain.ports.repository.PlayerFieldPositionRepository
import com.telen.easylineup.domain.usecases.GetPositionsSummaryForPlayer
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
internal class GetPositionsSummaryForPlayerTests {
    @Mock
    lateinit var playerFieldPositionsDao: PlayerFieldPositionRepository
    lateinit var getPositionsSummaryForPlayer: GetPositionsSummaryForPlayer
    lateinit var positions: List<PositionWithLineup>

    @Before
    fun init() {
        runBlocking {
        getPositionsSummaryForPlayer =
            GetPositionsSummaryForPlayer(playerFieldPositionsDao, testDispatcherProvider())

        val position1 = PositionWithLineup(position = FieldPosition.CATCHER.id)
        val position2 = PositionWithLineup(position = FieldPosition.DP_DH.id)
        val position3 = PositionWithLineup(position = FieldPosition.PITCHER.id)
        val position4 = PositionWithLineup(position = FieldPosition.CATCHER.id)
        val position5 = PositionWithLineup(position = FieldPosition.CATCHER.id)
        val position6 = PositionWithLineup(position = FieldPosition.PITCHER.id)
        val position7 = PositionWithLineup(position = FieldPosition.CATCHER.id)
        val position8 = PositionWithLineup(position = FieldPosition.RIGHT_FIELD.id)
        val position9 = PositionWithLineup(position = FieldPosition.CATCHER.id)
        val position10 = PositionWithLineup(position = FieldPosition.SUBSTITUTE.id)

        positions = mutableListOf(
            position1,
            position2,
            position3,
            position4,
            position5,
            position6,
            position7,
            position8,
            position9,
            position10
        )

        Mockito.`when`(playerFieldPositionsDao.getAllPositionsForPlayer(1L))
            .thenReturn(positions)
    }
    }

    @Test
    fun shouldTriggerAnExceptionIfPlayerIdIsNull() = runTest {
        val result = getPositionsSummaryForPlayer(null)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun shouldCountEveryPositionButTheBench() = runTest {
        val positionsSummary = getPositionsSummaryForPlayer(1L).getOrThrow().positionCounts
        Assert.assertEquals(4, positionsSummary.count())

        Assert.assertEquals(null, positionsSummary[FieldPosition.SUBSTITUTE])
        Assert.assertEquals(1, positionsSummary[FieldPosition.DP_DH])
        Assert.assertEquals(5, positionsSummary[FieldPosition.CATCHER])
        Assert.assertEquals(2, positionsSummary[FieldPosition.PITCHER])
        Assert.assertEquals(1, positionsSummary[FieldPosition.RIGHT_FIELD])
    }

    @Test
    fun shouldCountTheSlowpitchOutfieldWithTheClassicOne() = runTest {
        val held = listOf(
            FieldPosition.SLOWPITCH_RF,
            FieldPosition.RIGHT_FIELD,
            FieldPosition.SLOWPITCH_LCF,
            FieldPosition.CENTER_FIELD,
            FieldPosition.SLOWPITCH_RCF,
            FieldPosition.SLOWPITCH_LF,
            FieldPosition.LEFT_FIELD,
            FieldPosition.PITCHER
        )
        Mockito.`when`(playerFieldPositionsDao.getAllPositionsForPlayer(1L))
            .thenReturn(held.map { PositionWithLineup(position = it.id) })

        val summary = getPositionsSummaryForPlayer(1L).getOrThrow()

        // as a list: the chart's columns come in this order
        Assert.assertEquals(
            listOf(
                FieldPosition.PITCHER to 1,
                FieldPosition.LEFT_FIELD to 2,
                FieldPosition.CENTER_FIELD to 3,
                FieldPosition.RIGHT_FIELD to 2
            ),
            summary.positionCounts.toList()
        )
        Assert.assertEquals(8, summary.gamesPlayed)
    }

    @Test
    fun shouldCountTheGamesPlayedOnTheFieldOrBattingAsASubstitute() = runTest {
        // 9 on the field (the DP included) and one on the bench only, then one batting sub
        Assert.assertEquals(9, getPositionsSummaryForPlayer(1L).getOrThrow().gamesPlayed)

        Mockito.`when`(playerFieldPositionsDao.getAllPositionsForPlayer(1L)).thenReturn(
            positions + PositionWithLineup(position = FieldPosition.SUBSTITUTE.id, order = 10)
        )
        Assert.assertEquals(10, getPositionsSummaryForPlayer(1L).getOrThrow().gamesPlayed)
    }
}
