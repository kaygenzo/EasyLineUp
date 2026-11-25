/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.lineup.edition

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.usecases.GetRoster
import com.telen.easylineup.domain.usecases.SaveLineupChanges
import com.telen.easylineup.testing.SeedDatabaseRule
import com.telen.easylineup.testing.inject
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Who can play in a lineup after it was edited, through the real use cases and database. */
@RunWith(AndroidJUnit4::class)
class WholeTeamLineupTest {
    @get:Rule
    val seedRule = SeedDatabaseRule()

    private val getRoster: GetRoster by inject()
    private val saveLineupChanges: SaveLineupChanges by inject()
    private val lineups: LineupRepository by inject()
    private val players: PlayerRepository by inject()

    private val lineupId get() = seedRule.fixture.lineupId

    private suspend fun edit(pick: (Player) -> Boolean) {
        val roster = getRoster(lineupId).getOrThrow().players
            .map { it.copy(status = pick(it.player)) }
        val renamed = lineups.getLineupById(lineupId).copy(name = "Renamed")
        saveLineupChanges(renamed, roster).getOrThrow()
    }

    private suspend fun addAPlayer(): Long {
        val teamId = lineups.getLineupById(lineupId).teamId
        val player =
            Player(teamId = teamId, name = "Rookie", shirtNumber = 99, licenseNumber = "")
        return players.insertPlayer(player)
    }

    private suspend fun isPicked(playerId: Long): Boolean =
        getRoster(lineupId).getOrThrow().players.single { it.player.id == playerId }.status

    @Test
    fun renamingALineupOfTheWholeTeamStillTakesWhoeverJoinsLater() = runBlocking {
        edit { true }

        assertEquals(true, isPicked(addAPlayer()))
    }

    @Test
    fun aLineupWithSomeonePickedOutDoesNotTakeWhoeverJoinsLater() = runBlocking {
        val out = seedRule.fixture.playerIds.last()
        edit { it.id != out }

        assertEquals(false, isPicked(addAPlayer()))
        assertEquals(false, isPicked(out))
    }
}
