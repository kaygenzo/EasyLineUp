/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.FieldPositionCoordinate
import com.telen.easylineup.domain.model.StrategyPosition
import com.telen.easylineup.domain.model.MatchType
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.availableFor
import com.telen.easylineup.domain.model.defaultMatchType
import com.telen.easylineup.domain.model.hasValidLayout
import com.telen.easylineup.domain.model.groupsStatisticsPositions
import com.telen.easylineup.domain.model.isUsableBy
import com.telen.easylineup.domain.model.isValidStrategyName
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
    fun theTeamsOwnStrategiesComeAfterThePresetsByName() {
        val zebra = custom.copy(id = 1_003L, hash = "zebra", name = "zebra")
        val alpha = custom.copy(id = 1_004L, hash = "alpha", name = "Alpha")
        // accents aside too: "Écho" with the e's, not after the z's
        val echo = custom.copy(id = 1_005L, hash = "echo", name = "Écho")
        assertEquals(
            listOf(PresetStrategies.CLASSIC, PresetStrategies.FIVE_MAN, alpha, echo, custom, zebra),
            listOf(zebra, echo, custom, PresetStrategies.CLASSIC, alpha, PresetStrategies.FIVE_MAN)
                .availableFor(MatchType.CLASSIC)
        )
    }

    @Test
    fun aStrategyNameNeedsMoreThanWhitespace() {
        listOf(null, "", " ", "\t\n", "\u00A0 ").forEach {
            assertFalse("'$it'", isValidStrategyName(it))
        }
        listOf("Shift", " Shift A ", "5").forEach { assertTrue(it, isValidStrategyName(it)) }
    }

    @Test
    fun slowpitchAndBaseball5OnlyOfferTheirClassicStrategy() {
        assertEquals(listOf(PresetStrategies.SLOWPITCH), all.availableFor(MatchType.SLOWPITCH))
        assertEquals(listOf(PresetStrategies.BASEBALL_5), all.availableFor(MatchType.BASEBALL_5))
    }

    @Test
    fun onlyATeamThatCanPlaySlowpitchGroupsItsStatisticsPositions() {
        assertTrue(TeamType.BASEBALL.groupsStatisticsPositions)
        assertTrue(TeamType.SOFTBALL.groupsStatisticsPositions)
        assertFalse(TeamType.BASEBALL_5.groupsStatisticsPositions)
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
    private fun layoutOf(
        preset: DefenseStrategy,
        matchType: MatchType = preset.matchType,
        change: (List<StrategyPosition>) -> List<StrategyPosition> = { it }
    ) = preset.copy(
        id = 1001L,
        hash = "own",
        matchType = matchType,
        preset = null,
        teamId = 7L,
        strategyPositions = change(preset.strategyPositions)
    )

    @Test
    fun everyPredefinedLayoutIsValid() {
        PresetStrategies.all.forEach { assertTrue(it.hash, it.hasValidLayout()) }
    }

    @Test
    fun aPredefinedLayoutMovedAroundIsValid() {
        val moved = layoutOf(PresetStrategies.BASEBALL_5) { positions ->
            positions.map { it.copy(coordinate = FieldPositionCoordinate(20f, 80f)) }
        }
        assertTrue(moved.hasValidLayout())
        // the five-man layout is one of the classic match type's
        assertTrue(layoutOf(PresetStrategies.FIVE_MAN).hasValidLayout())
    }

    @Test
    fun theDesignatedPlayerIsOptionalButNeverInBaseball5() {
        val withoutDp = layoutOf(PresetStrategies.SLOWPITCH) { positions ->
            positions.filterNot { it.position == FieldPosition.DP_DH }
        }
        assertTrue(withoutDp.hasValidLayout())
        val baseball5WithDp = layoutOf(PresetStrategies.BASEBALL_5) { positions ->
            positions + StrategyPosition(FieldPosition.DP_DH, FieldPositionCoordinate(0f, 100f))
        }
        assertFalse(baseball5WithDp.hasValidLayout())
    }

    @Test
    fun aMissingOrExtraDefenderIsNotValid() {
        val missing = layoutOf(PresetStrategies.BASEBALL_5) { positions ->
            positions.filterNot { it.position == FieldPosition.MID_FIELDER }
        }
        assertFalse(missing.hasValidLayout())
        // a pitcher and a catcher instead of the second base and the mid fielder
        val swapped = layoutOf(PresetStrategies.BASEBALL_5) { positions ->
            positions.filterNot {
                it.position == FieldPosition.SECOND_BASE || it.position == FieldPosition.MID_FIELDER
            } + listOf(
                StrategyPosition(FieldPosition.PITCHER, FieldPositionCoordinate(50f, 50f)),
                StrategyPosition(FieldPosition.CATCHER, FieldPositionCoordinate(50f, 90f))
            )
        }
        assertFalse(swapped.hasValidLayout())
        val extra = layoutOf(PresetStrategies.CLASSIC) { positions ->
            positions +
                StrategyPosition(FieldPosition.MID_FIELDER, FieldPositionCoordinate(50f, 35f))
        }
        assertFalse(extra.hasValidLayout())
        val substitute = layoutOf(PresetStrategies.CLASSIC) { positions ->
            positions + StrategyPosition(FieldPosition.SUBSTITUTE, FieldPositionCoordinate(0f, 0f))
        }
        assertFalse(substitute.hasValidLayout())
    }

    @Test
    fun anotherMatchTypesLayoutIsNotValid() {
        assertFalse(layoutOf(PresetStrategies.SLOWPITCH, MatchType.CLASSIC).hasValidLayout())
        assertFalse(layoutOf(PresetStrategies.CLASSIC, MatchType.BASEBALL_5).hasValidLayout())
    }

    @Test
    fun aDefenderOutsideTheFieldIsNotValid() {
        listOf(
            FieldPositionCoordinate(110f, 50f),
            FieldPositionCoordinate(50f, -1f),
            FieldPositionCoordinate(Float.NaN, 50f)
        ).forEach { outside ->
            val strategy = layoutOf(PresetStrategies.CLASSIC) { positions ->
                positions.mapIndexed { i, it -> if (i == 0) it.copy(coordinate = outside) else it }
            }
            assertFalse(outside.toString(), strategy.hasValidLayout())
        }
    }
}
