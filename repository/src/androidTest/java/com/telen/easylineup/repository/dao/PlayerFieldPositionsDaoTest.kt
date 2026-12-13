/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.repository.dao

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.telen.easylineup.repository.PresetStrategySync
import com.telen.easylineup.repository.model.RoomLineup
import com.telen.easylineup.repository.model.RoomPlayer
import com.telen.easylineup.repository.model.RoomPlayerFieldPosition
import com.telen.easylineup.repository.model.RoomTeam
import com.telen.easylineup.repository.model.RoomTournament
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises the players' positions queries against a real in-memory Room database instead of a
 * mocked DAO. (Which player is the most used is the domain's to count, GetDashboardTiles, from
 * [com.telen.easylineup.repository.dao.LineupDao.getAllPlayerPositionsForTeam].)
 */
@RunWith(AndroidJUnit4::class)
class PlayerFieldPositionsDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: PlayerFieldPositionsDao

    @Before
    fun createDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(PresetStrategySync)
            .build()
        dao = db.playerFieldPositionsDao()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    private suspend fun insertTeam(name: String): Long =
        db.teamDao().insertTeam(RoomTeam(name = name))

    private suspend fun insertTournament(name: String, teamId: Long): Long =
        db.tournamentDao().insertTournament(RoomTournament(teamId = teamId, name = name))

    private suspend fun insertPlayer(teamId: Long, name: String): Long =
        db.playerDao().insertPlayer(RoomPlayer(teamId = teamId, name = name))

    private suspend fun insertLineup(teamId: Long, tournamentId: Long, name: String): Long =
        db.lineupDao().insertLineup(
            RoomLineup(name = name, teamId = teamId, tournamentId = tournamentId)
        )

    /** One game played = one [RoomPlayerFieldPosition] row in its own lineup. */
    private suspend fun playGames(playerId: Long, teamId: Long, tournamentId: Long, count: Int) {
        repeat(count) { index ->
            val lineupId = insertLineup(teamId, tournamentId, "Game ${playerId}_$index")
            dao.insertPlayerFieldPositions(
                listOf(
                    RoomPlayerFieldPosition(
                        playerId = playerId,
                        lineupId = lineupId,
                        position = 3,
                        order = 4
                    )
                )
            )
        }
    }

    @Test
    fun teamPositionsCarryTheBattingOrderOfEveryLineup() = runBlocking {
        val teamId = insertTeam("Riverside Hawks")
        val tournamentId = insertTournament("Fall Classic", teamId)
        val playerId = insertPlayer(teamId, "Starter")
        playGames(playerId, teamId, tournamentId, count = 3)

        val rows = db.lineupDao().getAllPlayerPositionsForTeam(teamId)

        assertEquals(listOf(playerId, playerId, playerId), rows.map { it.playerId })
        assertEquals(listOf(4, 4, 4), rows.map { it.order })
    }

    @Test
    fun teamPositionsExcludePlayersFromAnotherTeam() = runBlocking {
        val teamAId = insertTeam("Riverside Hawks")
        val teamBId = insertTeam("Lakeside Tigers")
        val teamAPlayerId = insertPlayer(teamAId, "Hawks Starter")
        val teamBPlayerId = insertPlayer(teamBId, "Tigers Starter")
        playGames(teamAPlayerId, teamAId, insertTournament("Fall Classic", teamAId), count = 1)
        playGames(teamBPlayerId, teamBId, insertTournament("Fall Classic", teamBId), count = 5)

        val rows = db.lineupDao().getAllPlayerPositionsForTeam(teamAId)

        assertEquals(listOf(teamAPlayerId), rows.map { it.playerId })
    }

    @Test
    fun getAllPlayersWithPositionsForLineupJoinsPlayersAndSortsByBattingOrder() = runBlocking {
        val teamId = insertTeam("Riverside Hawks")
        val tournamentId = insertTournament("Fall Classic", teamId)
        val lineupId = insertLineup(teamId, tournamentId, "Game 1")
        val secondBatter = insertPlayer(teamId, "Second Batter")
        val firstBatter = insertPlayer(teamId, "First Batter")
        dao.insertPlayerFieldPositions(
            listOf(
                RoomPlayerFieldPosition(
                    playerId = secondBatter,
                    lineupId = lineupId,
                    position = 2,
                    order = 2
                ),
                RoomPlayerFieldPosition(
                    playerId = firstBatter,
                    lineupId = lineupId,
                    position = 1,
                    order = 1
                )
            )
        )

        val rows = dao.getAllPlayersWithPositionsForLineup(lineupId)

        assertEquals(listOf("First Batter", "Second Batter"), rows.map { it.playerName })
        assertEquals(listOf(1, 2), rows.map { it.position })
        assertEquals(listOf(lineupId, lineupId), rows.map { it.lineupId })
    }

    @Test
    fun bothPlayerWithPositionQueriesCarryThePositionHash() = runBlocking {
        val teamId = insertTeam("Riverside Hawks")
        val tournamentId = insertTournament("Fall Classic", teamId)
        val lineupId = insertLineup(teamId, tournamentId, "Game 1")
        val playerId = insertPlayer(teamId, "Player")
        dao.insertPlayerFieldPositions(
            listOf(
                RoomPlayerFieldPosition(
                    playerId = playerId,
                    lineupId = lineupId,
                    position = 1,
                    hash = "position-hash"
                )
            )
        )

        val positioned = dao.getAllPlayersWithPositionsForLineup(lineupId).single()
        val teamRow = db.playerDao().getTeamPlayersAndMaybePositions(lineupId).first().single()

        assertEquals("position-hash", positioned.fieldPositionHash)
        assertEquals("position-hash", teamRow.fieldPositionHash)
    }

    @Test
    fun getAllPlayersWithPositionsForLineupExcludesOtherLineups() = runBlocking {
        val teamId = insertTeam("Riverside Hawks")
        val tournamentId = insertTournament("Fall Classic", teamId)
        val lineupId = insertLineup(teamId, tournamentId, "Game 1")
        val otherLineupId = insertLineup(teamId, tournamentId, "Game 2")
        val playerId = insertPlayer(teamId, "Player")
        dao.insertPlayerFieldPositions(
            listOf(RoomPlayerFieldPosition(playerId = playerId, lineupId = otherLineupId))
        )

        assertTrue(dao.getAllPlayersWithPositionsForLineup(lineupId).isEmpty())
    }

    @Test
    fun getAllPositionsForPlayerJoinsNamesAndSortsByMostRecentlyEditedLineup() = runBlocking {
        val teamId = insertTeam("Riverside Hawks")
        val tournamentId = insertTournament("Fall Classic", teamId)
        val playerId = insertPlayer(teamId, "Player")
        val olderLineupId = db.lineupDao().insertLineup(
            RoomLineup(
                name = "Older",
                teamId = teamId,
                tournamentId = tournamentId,
                editedTimeInMillis = 1_000L
            )
        )
        val latestLineupId = db.lineupDao().insertLineup(
            RoomLineup(
                name = "Latest",
                teamId = teamId,
                tournamentId = tournamentId,
                editedTimeInMillis = 2_000L
            )
        )
        dao.insertPlayerFieldPositions(
            listOf(
                RoomPlayerFieldPosition(
                    playerId = playerId,
                    lineupId = olderLineupId,
                    position = 1
                ),
                RoomPlayerFieldPosition(
                    playerId = playerId,
                    lineupId = latestLineupId,
                    position = 2
                )
            )
        )

        val rows = dao.getAllPositionsForPlayer(playerId)

        assertEquals(listOf("Latest", "Older"), rows.map { it.lineupName })
        assertEquals(listOf(2, 1), rows.map { it.position })
        assertEquals(
            listOf("Fall Classic", "Fall Classic"),
            rows.map { it.tournamentName }
        )
    }

    @Test
    fun getAllPositionsForPlayerExcludesOtherPlayers() = runBlocking {
        val teamId = insertTeam("Riverside Hawks")
        val tournamentId = insertTournament("Fall Classic", teamId)
        val lineupId = insertLineup(teamId, tournamentId, "Game 1")
        val playerId = insertPlayer(teamId, "Player")
        val otherPlayerId = insertPlayer(teamId, "Other Player")
        dao.insertPlayerFieldPositions(
            listOf(RoomPlayerFieldPosition(playerId = otherPlayerId, lineupId = lineupId))
        )

        assertTrue(dao.getAllPositionsForPlayer(playerId).isEmpty())
    }
}
