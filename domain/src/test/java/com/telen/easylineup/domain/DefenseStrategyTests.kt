/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.MatchType
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.availableFor
import com.telen.easylineup.domain.model.defaultMatchType
import com.telen.easylineup.domain.model.isUsableBy
import com.telen.easylineup.domain.model.matchTypes
import com.telen.easylineup.domain.model.strategyFor
import com.telen.easylineup.domain.model.supportsDesignatedPlayer
import com.telen.easylineup.domain.model.usableStrategyFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class DefenseStrategyTests {
    private val custom = DefenseStrategy(
        id = 1_001L,
        hash = "custom",
        matchType = MatchType.CLASSIC,
        preset = null,
        name = "Shift",
        teamId = 7L,
        strategyPositions = PresetStrategies.CLASSIC.strategyPositions
    )
    private val archived = custom.copy(id = 1_002L, hash = "archived", archived = true)
    private val all = PresetStrategies.all + custom + archived

    @Test
    fun baseballAndSoftballOfferClassicThenSlowpitch() {
        listOf(TeamType.BASEBALL, TeamType.SOFTBALL, TeamType.UNKNOWN).forEach {
            assertEquals(listOf(MatchType.CLASSIC, MatchType.SLOWPITCH), it.matchTypes())
            assertEquals(MatchType.CLASSIC, it.defaultMatchType)
        }
    }

    @Test
    fun baseball5HasASingleMatchType() {
        assertEquals(listOf(MatchType.BASEBALL_5), TeamType.BASEBALL_5.matchTypes())
        assertEquals(MatchType.BASEBALL_5, TeamType.BASEBALL_5.defaultMatchType)
    }

    @Test
    fun classicOffersPresetsFirstThenActiveCustomOnes() {
        assertEquals(
            listOf(PresetStrategies.CLASSIC, PresetStrategies.FIVE_MAN, custom),
            all.availableFor(MatchType.CLASSIC)
        )
    }

    @Test
    fun slowpitchAndBaseball5OnlyOfferTheirClassicStrategy() {
        assertEquals(listOf(PresetStrategies.SLOWPITCH), all.availableFor(MatchType.SLOWPITCH))
        assertEquals(listOf(PresetStrategies.BASEBALL_5), all.availableFor(MatchType.BASEBALL_5))
    }

    @Test
    fun aTeamTypeOffersEveryMatchTypesStrategies() {
        assertEquals(
            listOf(PresetStrategies.CLASSIC, PresetStrategies.FIVE_MAN, PresetStrategies.SLOWPITCH),
            PresetStrategies.all.availableFor(TeamType.SOFTBALL)
        )
    }

    @Test
    fun changingTheMatchTypeKeepsAStrategyStillAvailable() {
        assertEquals(
            PresetStrategies.FIVE_MAN,
            all.strategyFor(MatchType.CLASSIC, PresetStrategies.FIVE_MAN)
        )
    }

    @Test
    fun changingTheMatchTypeFallsBackToItsClassicStrategy() {
        assertEquals(
            PresetStrategies.SLOWPITCH,
            all.strategyFor(MatchType.SLOWPITCH, PresetStrategies.FIVE_MAN)
        )
        assertEquals(PresetStrategies.CLASSIC, all.strategyFor(MatchType.CLASSIC, archived))
        assertNull(emptyList<DefenseStrategy>().strategyFor(MatchType.CLASSIC, null))
    }

    @Test
    fun aStrategyIsUsableForItsMatchTypesAndItsTeamOnly() {
        assertTrue(PresetStrategies.FIVE_MAN.isUsableBy(TeamType.SOFTBALL, 3L))
        assertTrue(PresetStrategies.SLOWPITCH.isUsableBy(TeamType.BASEBALL, 3L))
        assertFalse(PresetStrategies.BASEBALL_5.isUsableBy(TeamType.BASEBALL, 3L))
        assertFalse(PresetStrategies.CLASSIC.isUsableBy(TeamType.BASEBALL_5, 3L))
        assertTrue(custom.isUsableBy(TeamType.BASEBALL, 7L))
        assertFalse(custom.isUsableBy(TeamType.BASEBALL, 3L))
    }

    @Test
    fun baseball5HasNoDesignatedPlayer() {
        assertFalse(PresetStrategies.BASEBALL_5.supportsDesignatedPlayer())
        listOf(PresetStrategies.CLASSIC, PresetStrategies.FIVE_MAN, PresetStrategies.SLOWPITCH)
            .forEach { assertTrue(it.hash, it.supportsDesignatedPlayer()) }
    }

    @Test
    fun oneBatterPerDefensivePosition() {
        assertEquals(9, PresetStrategies.CLASSIC.batterSize)
        assertEquals(9, PresetStrategies.FIVE_MAN.batterSize)
        assertEquals(10, PresetStrategies.SLOWPITCH.batterSize)
        assertEquals(5, PresetStrategies.BASEBALL_5.batterSize)
    }

    @Test
    fun presetsKeepTheirReservedIdsAndUniqueHashes() {
        assertEquals(listOf(1L, 2L, 3L, 4L), PresetStrategies.all.map { it.id })
        assertTrue(PresetStrategies.all.all { it.id < PresetStrategies.FIRST_CUSTOM_ID })
        assertEquals(4, PresetStrategies.all.map { it.hash }.toSet().size)
        assertTrue(PresetStrategies.all.all { it.isPreset && it.teamId == null })
    }

    @Test
    fun legacyValuesMapToTheStrategyDrawnTheSameWay() {
        assertEquals(PresetStrategies.CLASSIC, PresetStrategies.fromLegacy(0))
        assertEquals(PresetStrategies.SLOWPITCH, PresetStrategies.fromLegacy(1))
        assertEquals(PresetStrategies.BASEBALL_5, PresetStrategies.fromLegacy(2))
        assertEquals(PresetStrategies.FIVE_MAN, PresetStrategies.fromLegacy(3))
        assertEquals(PresetStrategies.CLASSIC, PresetStrategies.fromLegacy(42))
    }

    @Test
    fun everyPresetRoundTripsThroughItsLegacyValue() {
        PresetStrategies.all.forEach {
            assertEquals(it, PresetStrategies.fromLegacy(PresetStrategies.toLegacy(it)))
        }
    }

    @Test
    fun aCustomStrategyIsWrittenAsTheLegacyValueOfItsMatchType() {
        assertEquals(0, PresetStrategies.toLegacy(custom))
        assertEquals(1, PresetStrategies.toLegacy(custom.copy(matchType = MatchType.SLOWPITCH)))
    }

    @Test
    fun theFirstUsableCandidateIsKept() {
        assertEquals(
            PresetStrategies.FIVE_MAN,
            usableStrategyFor(
                TeamType.SOFTBALL,
                7L,
                PresetStrategies.BASEBALL_5,
                null,
                PresetStrategies.FIVE_MAN,
                PresetStrategies.CLASSIC
            )
        )
    }

    @Test
    fun noUsableCandidateGivesTheTeamTypeDefault() {
        assertEquals(
            PresetStrategies.BASEBALL_5,
            usableStrategyFor(TeamType.BASEBALL_5, 7L, PresetStrategies.FIVE_MAN)
        )
        assertEquals(
            PresetStrategies.CLASSIC,
            usableStrategyFor(TeamType.BASEBALL, 7L, PresetStrategies.BASEBALL_5, null)
        )
        assertEquals(PresetStrategies.CLASSIC, usableStrategyFor(TeamType.UNKNOWN, 7L))
    }

    @Test
    fun anotherTeamsStrategyIsNotUsable() {
        assertEquals(
            PresetStrategies.CLASSIC,
            usableStrategyFor(TeamType.BASEBALL, 8L, custom)
        )
    }

    /** [preset]'s layout, as a team's own strategy of [matchType], changed by [change]. */
}
