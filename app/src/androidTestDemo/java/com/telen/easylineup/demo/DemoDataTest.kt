/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.demo

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.telen.easylineup.HomeActivity
import com.telen.easylineup.domain.Constants
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.Sex
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import com.telen.easylineup.domain.usecases.SeedDemoData
import com.telen.easylineup.splashscreen.SplashScreenActivity
import com.telen.easylineup.testing.ActivityTestUtils
import com.telen.easylineup.testing.DatabaseSeeder
import com.telen.easylineup.testing.inject
import com.telen.easylineup.utils.AssetDemoDataSource
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * The demo's data set, `assets/demo.elu`, imported on its first launch. Every other test runs
 * with it skipped (TouchModeTestRunner): this one forgets that, then skips it again.
 */
@RunWith(AndroidJUnit4::class)
class DemoDataTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val seedDemoData: SeedDemoData by inject()
    private val teams: TeamRepository by inject()
    private val players: PlayerRepository by inject()
    private val tournaments: TournamentRepository by inject()
    private val lineups: LineupRepository by inject()

    @Before
    fun firstLaunch() {
        runBlocking { DatabaseSeeder().clear() }
        context.getSharedPreferences(AssetDemoDataSource.PREFERENCES, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @After
    fun skipItAgain() {
        ActivityTestUtils.finishAll()
        AssetDemoDataSource.skip(context)
        runBlocking { DatabaseSeeder().clear() }
    }

    @Test
    fun theFirstLaunchLandsOnHomeWithTheDataSet() {
        ActivityTestUtils.launch(context, SplashScreenActivity::class.java)

        // The import comes first, and it is slow on an emulator that has just started.
        ActivityTestUtils.waitForResumed(HomeActivity::class.java, IMPORT_TIMEOUT_MILLIS)
        assertEquals("Riverside Foxes", runBlocking { teams.getTeams() }.single { it.main }.name)
    }

    @Test
    fun everyTeamTypeStrategyAndExtraHittersCaseIsThere() = runBlocking {
        seedDemoData().getOrThrow()

        val allTeams = teams.getTeams()
        assertEquals(
            setOf(TeamType.BASEBALL, TeamType.SOFTBALL, TeamType.BASEBALL_5),
            allTeams.map { TeamType.getTypeById(it.type) }.toSet()
        )
        assertEquals(6, tournaments.getTournaments().size)
        val allLineups = lineups.getLineups()
        val unlimited = Constants.MAX_EXTRA_HITTERS_BEFORE_UNLIMITED + 1
        allTeams.forEach { team ->
            val ofTeam = allLineups.filter { it.teamId == team.id }
            val strategies = DEMO_STRATEGIES.getValue(TeamType.getTypeById(team.type))
            assertEquals(team.name, strategies, ofTeam.map { it.strategyId }.toSet())
            strategies.forEach { strategyId ->
                val extraHitters = ofTeam.filter { it.strategyId == strategyId }
                    .map { it.extraHitters.coerceAtMost(unlimited) }.toSet()
                assertEquals(
                    "${team.name}, strategy $strategyId",
                    setOf(0, 3, unlimited),
                    extraHitters
                )
            }
            assertTrue(team.name, ofTeam.any { it.roster != null })
            assertTrue(team.name, ofTeam.any { it.roster == null })
        }
    }

    @Test
    fun playersCoverEveryKindOfProfile() = runBlocking {
        seedDemoData().getOrThrow()

        val roster = players.getPlayers()
        assertEquals(60, roster.size)
        assertEquals(Sex.entries.toSet(), roster.map { Sex.getById(it.sex) }.toSet())
        val contacts = roster.map { !it.email.isNullOrBlank() to !it.phone.isNullOrBlank() }
        assertEquals(setOf(true to true, true to false, false to true, false to false),
            contacts.toSet())
        assertTrue(roster.any { it.positions == 0 })
        assertTrue(roster.any { it.image == null })
        assertTrue(roster.any { it.licenseNumber.isBlank() })
    }

    @Test
    fun itsDatesAreMovedToTodayAndItIsImportedOnce() = runBlocking {
        seedDemoData().getOrThrow()

        val starts = tournaments.getTournaments().map { it.startTime }.filter { it > 0 }
        val now = System.currentTimeMillis()
        // The data set's tournaments are within a month of the day it was written for.
        assertTrue(starts.all { abs(it - now) < 31 * DAY })

        DatabaseSeeder().clear()
        seedDemoData().getOrThrow()
        assertTrue(teams.getTeams().isEmpty())
    }

    private companion object {
        const val IMPORT_TIMEOUT_MILLIS = 60_000L
        const val DAY = 24 * 60 * 60 * 1000L

        /** The strategies demo.elu has lineups for, team type by team type. */
        val DEMO_STRATEGIES = mapOf(
            TeamType.BASEBALL to setOf(PresetStrategies.CLASSIC_ID, PresetStrategies.FIVE_MAN_ID),
            TeamType.SOFTBALL to setOf(
                PresetStrategies.CLASSIC_ID,
                PresetStrategies.FIVE_MAN_ID,
                PresetStrategies.SLOWPITCH_ID
            ),
            TeamType.BASEBALL_5 to setOf(PresetStrategies.BASEBALL_5_ID)
        )
    }
}
