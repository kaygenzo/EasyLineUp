/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.FieldPositionCoordinate
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.coordinateOf
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Covers the marker-placement coordinates [com.telen.easylineup.lineup.defense.DefenseScreen]
 * renders from - a wrong branch here silently moves a marker to the wrong spot on the field
 * rather than crashing, so the presets' coordinates need their own dedicated test rather than
 * only being exercised incidentally through a screen test with one fixed strategy.
 */
internal class DefenseStrategyCoordinateTests {

    @Test
    fun classicPlacesOutfieldersAtTheirOwnCoordinates() {
        assertEquals(
            FieldPositionCoordinate(15f, 15f),
            PresetStrategies.CLASSIC.coordinateOf(FieldPosition.LEFT_FIELD)
        )
        assertEquals(
            FieldPositionCoordinate(50f, 10f),
            PresetStrategies.CLASSIC.coordinateOf(FieldPosition.CENTER_FIELD)
        )
    }

    @Test
    fun infieldAndBatteryAreSharedByEveryStrategyButBaseball5() {
        assertEquals(
            FieldPositionCoordinate(50f, 59f),
            PresetStrategies.CLASSIC.coordinateOf(FieldPosition.PITCHER)
        )
        assertEquals(
            FieldPositionCoordinate(50f, 59f),
            PresetStrategies.SLOWPITCH.coordinateOf(FieldPosition.PITCHER)
        )
        assertEquals(
            FieldPositionCoordinate(0f, 100f),
            PresetStrategies.CLASSIC.coordinateOf(FieldPosition.DP_DH)
        )
    }

    @Test
    fun slowpitchStrategyPlacesItsOwnFourOutfielders() {
        assertEquals(
            FieldPositionCoordinate(14f, 20f),
            PresetStrategies.SLOWPITCH.coordinateOf(FieldPosition.SLOWPITCH_LF)
        )
        assertEquals(
            FieldPositionCoordinate(86f, 20f),
            PresetStrategies.SLOWPITCH.coordinateOf(FieldPosition.SLOWPITCH_RF)
        )
    }

    @Test
    fun fiveManPlacesItsMidFielder() {
        assertEquals(
            FieldPositionCoordinate(50f, 35f),
            PresetStrategies.FIVE_MAN.coordinateOf(FieldPosition.MID_FIELDER)
        )
    }

    @Test
    fun baseball5PlacesItsOwnFivePositions() {
        assertEquals(
            FieldPositionCoordinate(73.8f, 11.9f),
            PresetStrategies.BASEBALL_5.coordinateOf(FieldPosition.FIRST_BASE)
        )
        assertEquals(
            FieldPositionCoordinate(11.9f, 11.9f),
            PresetStrategies.BASEBALL_5.coordinateOf(FieldPosition.MID_FIELDER)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun baseball5HasNoCoordinateForPitcher() {
        PresetStrategies.BASEBALL_5.coordinateOf(FieldPosition.PITCHER)
    }

    @Test
    fun substitutesAlwaysSitAtTheOriginRegardlessOfStrategy() {
        assertEquals(
            FieldPositionCoordinate(0f, 0f),
            PresetStrategies.CLASSIC.coordinateOf(FieldPosition.SUBSTITUTE)
        )
    }
}
