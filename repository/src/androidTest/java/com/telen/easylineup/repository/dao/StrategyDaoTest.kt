/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.repository.dao

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.FieldPositionCoordinate
import com.telen.easylineup.domain.model.MatchType
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.repository.PresetStrategySync
import com.telen.easylineup.repository.adapters.impl.StrategyRepositoryImpl
import com.telen.easylineup.repository.model.RoomLineup
import com.telen.easylineup.repository.model.RoomTeam
import com.telen.easylineup.repository.model.RoomTournament
import com.telen.easylineup.repository.model.toDomain
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The presets synced at every opening of the database, and the orphan strategies cleaned up. */
@RunWith(AndroidJUnit4::class)
class StrategyDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var sql: SupportSQLiteDatabase
    private var teamId = 0L
    private var tournamentId = 0L

    @Before
    fun createDatabase() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(PresetStrategySync)
            .build()
        sql = db.openHelper.writableDatabase
        teamId = db.teamDao().insertTeam(RoomTeam(name = "Hawks"))
        tournamentId = db.tournamentDao().insertTournament(
            RoomTournament(teamId = teamId, name = "Fall Classic")
        )
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    @Test
    fun aNewDatabaseHasEveryPresetWithItsPositions() = runBlocking {
        assertEquals(
            PresetStrategies.all,
            db.strategyDao().observeStrategies(teamId).first().map { it.toDomain() }
        )
    }

    @Test
    fun theSyncPutsBackAPresetsCoordinatesChangedInTheDatabase() = runBlocking {
        sql.execSQL(
            "UPDATE strategyPositions SET x = 1, y = 2 " +
                "WHERE strategyID = ${PresetStrategies.CLASSIC_ID} " +
                "AND position = ${FieldPosition.PITCHER.id}"
        )
        sql.execSQL(
            "DELETE FROM strategyPositions WHERE strategyID = ${PresetStrategies.FIVE_MAN_ID}"
        )

        PresetStrategySync.sync(sql)

        assertEquals(PresetStrategies.CLASSIC, strategy(PresetStrategies.CLASSIC_ID))
        assertEquals(PresetStrategies.FIVE_MAN, strategy(PresetStrategies.FIVE_MAN_ID))
        assertEquals(
            FieldPositionCoordinate(50f, 59f),
            strategy(PresetStrategies.CLASSIC_ID)
                .strategyPositions.first { it.position == FieldPosition.PITCHER }.coordinate
        )
    }

    @Test
    fun theSyncPutsBackADeletedPreset() = runBlocking {
        sql.execSQL("DELETE FROM strategies WHERE id = ${PresetStrategies.SLOWPITCH_ID}")

        PresetStrategySync.sync(sql)

        assertEquals(PresetStrategies.SLOWPITCH, strategy(PresetStrategies.SLOWPITCH_ID))
    }

    @Test
    fun customStrategiesStartAfterTheIdsReservedToPresets() {
        sql.execSQL(customStrategy(hash = "custom", archived = false))

        assertEquals(PresetStrategies.FIRST_CUSTOM_ID + 1, idOf("custom"))
    }

    @Test
    fun anArchivedStrategyNoLineupUsesIsDeleted() = runBlocking {
        sql.execSQL(customStrategy(hash = "archived", archived = true))

        assertEquals(1, db.strategyDao().deleteOrphanStrategies())
        assertNull(db.strategyDao().getStrategyByHash("archived"))
    }

    @Test
    fun anArchivedStrategyALineupUsesIsKeptUntilTheLineupIsGone() = runBlocking {
        sql.execSQL(customStrategy(hash = "archived", archived = true))
        val lineupId = db.lineupDao().insertLineup(
            RoomLineup(
                name = "Game 1",
                teamId = teamId,
                tournamentId = tournamentId,
                strategyId = idOf("archived")
            )
        )

        assertEquals(0, db.strategyDao().deleteOrphanStrategies())

        sql.execSQL("DELETE FROM lineups WHERE id = $lineupId")
        assertEquals(1, db.strategyDao().deleteOrphanStrategies())
    }

    @Test
    fun anActiveStrategyNoLineupUsesIsKept() = runBlocking {
        sql.execSQL(customStrategy(hash = "active", archived = false))

        PresetStrategySync.sync(sql)

        assertEquals(0, db.strategyDao().deleteOrphanStrategies())
        assertEquals("active", db.strategyDao().getStrategyByHash("active")?.strategy?.hash)
    }

    @Test
    fun theSyncAlsoCleansUpOrphans() = runBlocking {
        sql.execSQL(customStrategy(hash = "archived", archived = true))

        PresetStrategySync.sync(sql)

        assertNull(db.strategyDao().getStrategyByHash("archived"))
    }

    @Test
    fun aTeamOnlySeesThePresetsAndItsOwnStrategies() = runBlocking {
        val otherTeamId = db.teamDao().insertTeam(RoomTeam(name = "Others"))
        sql.execSQL(customStrategy(hash = "mine", archived = false))
        sql.execSQL(customStrategy(hash = "theirs", archived = false, team = otherTeamId))

        val hashes = db.strategyDao().observeStrategies(teamId).first().map { it.strategy.hash }

        assertEquals(PresetStrategies.all.map { it.hash } + "mine", hashes)
    }

    private suspend fun strategy(id: Long) = requireNotNull(db.strategyDao().getStrategyById(id))
        .toDomain()

    private fun idOf(hash: String): Long =
        sql.query("SELECT id FROM strategies WHERE hash = '$hash'").use {
            it.moveToFirst()
            it.getLong(0)
        }

    private fun customStrategy(hash: String, archived: Boolean, team: Long = teamId) =
        "INSERT INTO strategies (hash, teamID, matchType, presetKey, name, archived) " +
            "VALUES ('$hash', $team, 0, NULL, 'Shift', ${if (archived) 1 else 0})"

    @Test
    fun aTeamsOwnStrategyIsWrittenWithItsPositionsInOrderThenReplaced() = runBlocking {
        val repository = StrategyRepositoryImpl(db.strategyDao())
        val shift = DefenseStrategy(
            id = 0L,
            hash = "shift",
            matchType = MatchType.CLASSIC,
            preset = null,
            name = "Shift",
            teamId = teamId,
            strategyPositions = PresetStrategies.FIVE_MAN.strategyPositions.reversed()
        )

        val id = repository.insertStrategy(shift)

        // after the presets' reserved ids
        assertEquals(PresetStrategies.FIRST_CUSTOM_ID + 1, id)
        assertEquals(shift.copy(id = id), repository.getStrategyByHash("shift"))

        val renamed = shift.copy(
            id = id,
            name = "Shift 2",
            archived = true,
            strategyPositions = PresetStrategies.CLASSIC.strategyPositions
        )
        repository.updateStrategy(renamed)

        assertEquals(renamed, repository.getStrategyById(id))
    }
}
