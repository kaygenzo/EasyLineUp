/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.repository.dao

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.repository.Migrations
import com.telen.easylineup.repository.PresetStrategySync
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises the migrations for which a pre-migration schema is available (the schemas directory
 * only started being committed at version 16 - see repository/.gitignore). Every migration added
 * from now on should get a matching test here.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun migrate16To17_addsTournamentDateAndAddressColumnsWithDefaults() {
        helper.createDatabase(TEST_DB_NAME, 16).apply {
            execSQL(
                "INSERT INTO tournaments (id, name, createdAt, hash) " +
                    "VALUES (1, 'Tournament', 1000, 'hash-1')"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            17,
            true,
            Migrations.migration16To17()
        )

        db.query("SELECT startTime, endTime, address FROM tournaments WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0L, cursor.getLong(0))
            assertEquals(0L, cursor.getLong(1))
            assertTrue(cursor.isNull(2))
        }
    }

    @Test
    fun migrate17To18_addsTeamCreatedAtColumnWithDefault() {
        helper.createDatabase(TEST_DB_NAME, 17).apply {
            // type/main have no SQL-level DEFAULT in the exported v17 schema (ALTER TABLE ...
            // DEFAULT only takes effect on a real upgrade's live table, not on the schema
            // createDatabase() replays from the frozen 17.json) - must be supplied explicitly.
            execSQL(
                "INSERT INTO teams (id, name, type, main, hash) " +
                    "VALUES (1, 'Team', 0, 1, 'hash-1')"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            18,
            true,
            Migrations.migration17To18()
        )

        db.query("SELECT createdAt FROM teams WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0L, cursor.getLong(0))
        }
    }

    @Test
    fun migrate18To19_fixesBaseball5LineupsStuckOnStandardStrategy() {
        helper.createDatabase(TEST_DB_NAME, 18).apply {
            execSQL(
                "INSERT INTO teams (id, name, type, main, createdAt) " +
                    "VALUES (1, 'B5 Team', ${TeamType.BASEBALL_5.id}, 1, 1000)"
            )
            execSQL(
                "INSERT INTO teams (id, name, type, main, createdAt) " +
                    "VALUES (2, 'Baseball Team', ${TeamType.BASEBALL.id}, 1, 1000)"
            )
            execSQL(
                "INSERT INTO tournaments (id, name, createdAt, startTime, endTime, hash) " +
                    "VALUES (1, 'Tournament', 1000, 0, 0, 'hash-1')"
            )
            execSQL(
                "INSERT INTO lineups (id, name, teamID, tournamentID, mode, strategy, " +
                    "extraHitters, eventTime, createdAt, editedAt) VALUES " +
                    "(1, 'B5 Lineup', 1, 1, 0, $LEGACY_STANDARD, 0, 0, 1000, 1000)"
            )
            execSQL(
                "INSERT INTO lineups (id, name, teamID, tournamentID, mode, strategy, " +
                    "extraHitters, eventTime, createdAt, editedAt) VALUES " +
                    "(2, 'Baseball Lineup', 2, 1, 0, $LEGACY_STANDARD, 0, 0, " +
                    "1000, 1000)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            19,
            true,
            Migrations.migration18To19()
        )

        db.query("SELECT strategy FROM lineups WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(LEGACY_B5_DEFAULT.toLong(), cursor.getLong(0))
        }
        db.query("SELECT strategy FROM lineups WHERE id = 2").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(LEGACY_STANDARD.toLong(), cursor.getLong(0))
        }
    }

    /**
     * The single-step tests above each start from a schema with only the rows that step needs.
     * This one is what a real user on version 16 goes through: every table populated, all three
     * migrations in one upgrade, then the result read back through the real Room DAOs. It catches
     * what the others can't - a step breaking the next one, or rows lost along the way.
     */
    @Test
    fun migrate19To20_turnsLicenseNumbersIntoTextAndKeepsTheirLineups() {
        helper.createDatabase(TEST_DB_NAME, 19).apply {
            execSQL(
                "INSERT INTO teams (id, name, type, main, hash, createdAt) " +
                    "VALUES (1, 'T', 1, 1, 'h', 0)"
            )
            execSQL(
                "INSERT INTO players (id, teamID, name, shirtNumber, licenseNumber, positions, " +
                    "pitching, batting, sex, hash) VALUES " +
                    "(1, 1, 'Licensed', 7, 22841, 0, 0, 0, 0, 'p1'), " +
                    "(2, 1, 'Unlicensed', 8, 0, 0, 0, 0, 0, 'p2')"
            )
            execSQL(
                "INSERT INTO tournaments (id, name, createdAt, startTime, endTime, hash) " +
                    "VALUES (1, 'Cup', 1, 0, 0, 'th')"
            )
            execSQL(
                "INSERT INTO lineups (id, name, teamID, tournamentID, mode, strategy, " +
                    "extraHitters, eventTime, createdAt, editedAt, roaster, hash) VALUES " +
                    "(1, 'L', 1, 1, 0, 0, 0, 0, 1, 1, NULL, 'lh')"
            )
            // A player's field positions reference the players table: rebuilding that table
            // must not cascade-delete them.
            execSQL(
                "INSERT INTO playerFieldPosition (id, playerID, lineupID, position, x, y, " +
                    "`order`, flags, hash) VALUES (1, 1, 1, 3, 0.5, 0.5, 1, 0, 'fp')"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            20,
            true,
            Migrations.migration19To20()
        )

        db.query("SELECT id, licenseNumber FROM players ORDER BY id").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("22841", cursor.getString(1))
            assertTrue(cursor.moveToNext())
            assertEquals("", cursor.getString(1))
        }
        db.query("SELECT COUNT(*) FROM playerFieldPosition").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
    }

    @Test
    fun migrate20To21_indexesEveryForeignKeyColumn() {
        helper.createDatabase(TEST_DB_NAME, 20).close()

        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            21,
            true,
            Migrations.migration20To21()
        )

        // SQLite must now pick the new index for each foreign key lookup, not scan the table.
        listOf(
            "SELECT * FROM playerFieldPosition WHERE lineupID = 1" to
                "index_playerFieldPosition_lineupID",
            "SELECT * FROM players WHERE teamID = 1" to "index_players_teamID",
            "SELECT * FROM lineups WHERE teamID = 1" to "index_lineups_teamID",
            "SELECT * FROM lineups WHERE tournamentID = 1" to "index_lineups_tournamentID",
            "SELECT * FROM playerNumberOverlay WHERE lineupID = 1" to
                "index_playerNumberOverlay_lineupID",
            "SELECT * FROM playerNumberOverlay WHERE playerID = 1" to
                "index_playerNumberOverlay_playerID"
        ).forEach { (query, index) ->
            db.query("EXPLAIN QUERY PLAN $query").use { cursor ->
                assertTrue(cursor.moveToFirst())
                val plan = cursor.getString(cursor.getColumnIndexOrThrow("detail"))
                assertTrue("$query used: $plan", plan.contains(index))
            }
        }
    }

    @Test
    fun migrate21To22_mergesTournamentsSharingANameAndMakesNamesUnique() {
        helper.createDatabase(TEST_DB_NAME, 21).apply {
            execSQL("INSERT INTO teams (id, name, type, main, createdAt) VALUES (1, 'T', 0, 1, 0)")
            listOf(1 to "Cup", 2 to "Cup", 3 to "Open").forEach { (id, name) ->
                execSQL(
                    "INSERT INTO tournaments (id, name, createdAt, startTime, endTime) " +
                        "VALUES ($id, '$name', 0, 0, 0)"
                )
            }
            listOf(1 to 1, 2 to 2, 3 to 3).forEach { (id, tournamentId) ->
                execSQL(
                    "INSERT INTO lineups (id, name, teamID, tournamentID, mode, strategy, " +
                        "extraHitters, eventTime, createdAt, editedAt) " +
                        "VALUES ($id, 'L$id', 1, $tournamentId, 0, 0, 0, 0, 0, 0)"
                )
            }
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            22,
            true,
            Migrations.migration21To22()
        )

        db.query("SELECT id FROM tournaments ORDER BY id").use { cursor ->
            val ids = generateSequence { if (cursor.moveToNext()) cursor.getLong(0) else null }
            assertEquals(listOf(1L, 3L), ids.toList())
        }
        db.query("SELECT tournamentID FROM lineups ORDER BY id").use { cursor ->
            val ids = generateSequence { if (cursor.moveToNext()) cursor.getLong(0) else null }
            // Both "Cup" lineups now sit in the kept "Cup"; "Open" is untouched.
            assertEquals(listOf(1L, 1L, 3L), ids.toList())
        }
        val duplicate = runCatching {
            db.execSQL(
                "INSERT INTO tournaments (name, createdAt, startTime, endTime) " +
                    "VALUES ('Cup', 0, 0, 0)"
            )
        }
        assertTrue(duplicate.exceptionOrNull() is SQLiteConstraintException)
    }

    @Test
    fun migrate22To23_givesEveryRowItsOwnHashAndMakesHashesUnique() {
        helper.createDatabase(TEST_DB_NAME, 22).apply {
            listOf(1 to "'same'", 2 to "'same'", 3 to "NULL", 4 to "''", 5 to "'own'")
                .forEach { (id, hash) ->
                    execSQL(
                        "INSERT INTO teams (id, name, type, main, createdAt, hash) " +
                            "VALUES ($id, 'T$id', 0, 0, 0, $hash)"
                    )
                }
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            23,
            true,
            Migrations.migration22To23()
        )

        val hashes = db.query("SELECT id, hash FROM teams ORDER BY id").use { cursor ->
            generateSequence {
                if (cursor.moveToNext()) cursor.getLong(0) to cursor.getString(1) else null
            }.toMap()
        }
        // The oldest row keeps a shared hash, and a hash nobody else had is untouched.
        assertEquals("same", hashes[1L])
        assertEquals("own", hashes[5L])
        assertEquals(5, hashes.values.filterNot { it.isNullOrBlank() }.toSet().size)

        db.query("EXPLAIN QUERY PLAN SELECT * FROM players WHERE hash = 'x'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            val plan = cursor.getString(cursor.getColumnIndexOrThrow("detail"))
            assertTrue(plan, plan.contains("index_players_hash"))
        }
        val duplicate = runCatching {
            db.execSQL(
                "INSERT INTO teams (name, type, main, createdAt, hash) " +
                    "VALUES ('T6', 0, 0, 0, 'own')"
            )
        }
        assertTrue(duplicate.exceptionOrNull() is SQLiteConstraintException)
    }

    @Test
    fun migrate23To24_movesTheRostersToATableOfTheirOwn() {
        helper.createDatabase(TEST_DB_NAME, 23).apply {
            execSQL("INSERT INTO teams (id, name, type, main, createdAt) VALUES (1, 'T', 0, 1, 0)")
            execSQL(
                "INSERT INTO tournaments (id, name, createdAt, startTime, endTime) " +
                    "VALUES (1, 'Cup', 0, 0, 0)"
            )
            listOf(1, 2, 3).forEach { id ->
                execSQL(
                    "INSERT INTO players (id, teamID, name, shirtNumber, licenseNumber, " +
                        "positions, pitching, batting, sex) " +
                        "VALUES ($id, 1, 'P$id', $id, '', 0, 0, 0, 0)"
                )
            }
            // The whole team, two players, one of them twice and one deleted, nobody, nonsense.
            listOf("NULL", "'1;3'", "'2;2;404'", "''", "'a;;1'").forEachIndexed { index, roster ->
                execSQL(
                    "INSERT INTO lineups (id, name, teamID, tournamentID, mode, strategy, " +
                        "extraHitters, eventTime, createdAt, editedAt, roaster, hash) VALUES " +
                        "(${index + 1}, 'L', 1, 1, 1, 2, 3, 4, 5, 6, $roster, 'h$index')"
                )
            }
            execSQL(
                "INSERT INTO playerFieldPosition (playerID, lineupID, position, x, y, `order`, " +
                    "flags) VALUES (1, 2, 3, 0, 0, 1, 0)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            24,
            true,
            Migrations.migration23To24()
        )

        fun longs(sql: String) = db.query(sql).use { cursor ->
            generateSequence { if (cursor.moveToNext()) cursor.getLong(0) else null }.toList()
        }
        fun rosterOf(id: Int) =
            longs("SELECT playerID FROM lineupRoster WHERE lineupID = $id ORDER BY playerID")
        assertEquals(
            listOf(0L, 1L, 1L, 1L, 1L),
            longs("SELECT hasRoster FROM lineups ORDER BY id")
        )
        assertEquals(emptyList<Long>(), rosterOf(1))
        assertEquals(listOf(1L, 3L), rosterOf(2))
        assertEquals(listOf(2L), rosterOf(3))
        assertEquals(emptyList<Long>(), rosterOf(4))
        assertEquals(listOf(1L), rosterOf(5))
        // The rest of the lineups, and what points at them, is as it was.
        listOf("mode" to 1L, "strategy" to 2L, "extraHitters" to 3L, "eventTime" to 4L)
            .forEach { (column, value) ->
                assertEquals(List(5) { value }, longs("SELECT $column FROM lineups"))
            }
        assertEquals(listOf(2L), longs("SELECT lineupID FROM playerFieldPosition"))
        db.query("PRAGMA foreign_key_check").use { assertEquals(0, it.count) }

        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL("DELETE FROM players WHERE id = 1")
        assertEquals(listOf(3L), rosterOf(2))
        db.execSQL("DELETE FROM lineups WHERE id = 2")
        assertEquals(emptyList<Long>(), rosterOf(2))
    }

    @Test
    fun migrate24To25_takesTheBenchOutOfTheBattingOrder() {
        helper.createDatabase(TEST_DB_NAME, 24).apply {
            execSQL("INSERT INTO teams (id, name, type, main, createdAt) VALUES (1, 'T', 1, 1, 0)")
            execSQL(
                "INSERT INTO tournaments (id, name, createdAt, startTime, endTime) " +
                    "VALUES (1, 'Cup', 0, 0, 0)"
            )
            execSQL(
                "INSERT INTO lineups (id, name, teamID, tournamentID, mode, strategy, " +
                    "extraHitters, eventTime, createdAt, editedAt, hasRoster) VALUES " +
                    "(1, 'L', 1, 1, 1, 0, 255, 0, 0, 0, 0)"
            )
            // A fielder, a batting substitute, two on the bench (both substitute positions),
            // and the unlimited lineup's flex pitcher, whose order is above 200 too.
            listOf(
                "3, 1, 0" to 1, "16, 10, 0" to 2, "16, 200, 0" to 3, "0, 200, 0" to 4,
                "1, 265, 1" to 5
            ).forEach { (positionOrderFlags, id) ->
                execSQL(
                    "INSERT INTO players (id, teamID, name, shirtNumber, licenseNumber, " +
                        "positions, pitching, batting, sex) " +
                        "VALUES ($id, 1, 'P$id', $id, '', 0, 0, 0, 0)"
                )
                execSQL(
                    "INSERT INTO playerFieldPosition (id, playerID, lineupID, position, " +
                        "`order`, flags, x, y) VALUES ($id, $id, 1, $positionOrderFlags, 0, 0)"
                )
            }
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            25,
            true,
            Migrations.migration24To25()
        )

        val orders = db.query("SELECT `order` FROM playerFieldPosition ORDER BY id").use { cursor ->
            generateSequence { if (cursor.moveToNext()) cursor.getLong(0) else null }.toList()
        }
        assertEquals(listOf(1L, 10L, 0L, 0L, 265L), orders)
    }

    @Test
    fun migrate25To26_givesEachTeamItsOwnCopyOfTheTournamentsItUsed() {
        helper.createDatabase(TEST_DB_NAME, 25).apply {
            (1..3).forEach { team ->
                execSQL(
                    "INSERT INTO teams (id, name, type, main, createdAt) " +
                        "VALUES ($team, 'T$team', 1, ${if (team == 1) 1 else 0}, 0)"
                )
            }
            // Shared: teams 1 and 2 have lineups in it. Mine: team 3 only. Empty: no lineup.
            listOf(1 to "Shared", 2 to "Mine", 3 to "Empty").forEach { (id, name) ->
                execSQL(
                    "INSERT INTO tournaments (id, name, createdAt, startTime, endTime, " +
                        "address, hash) VALUES ($id, '$name', $id, 10, 20, 'Paris', 'h$id')"
                )
            }
            listOf("1, 1, 1", "2, 2, 1", "3, 2, 1", "4, 3, 2").forEach { idTeamTournament ->
                execSQL(
                    "INSERT INTO lineups (id, teamID, tournamentID, name, mode, strategy, " +
                        "extraHitters, eventTime, createdAt, editedAt, hasRoster) VALUES " +
                        "($idTeamTournament, 'L', 0, 0, 0, 0, 0, 0, 0)"
                )
            }
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            26,
            true,
            Migrations.migration25To26()
        )

        fun rows(sql: String) = db.query(sql).use { cursor ->
            generateSequence {
                if (cursor.moveToNext()) {
                    (0 until cursor.columnCount).joinToString("|") { cursor.getString(it) }
                } else {
                    null
                }
            }.toList()
        }
        // the originals keep their id, for the team with the lowest id using them
        assertEquals(
            listOf("1|1|Shared", "2|3|Mine", "3|1|Empty"),
            rows("SELECT id, teamID, name FROM tournaments WHERE id <= 3 ORDER BY id")
        )
        // one copy per other team using it, every field and the hash kept: none of Empty
        assertEquals(
            listOf("2|Shared|1|10|20|Paris|h1"),
            rows(
                "SELECT teamID, name, createdAt, startTime, endTime, address, hash " +
                    "FROM tournaments WHERE id > 3 ORDER BY name DESC, teamID"
            )
        )
        // each team's lineups now in its own team's tournament
        assertEquals(
            listOf("1|1|Shared", "2|2|Shared", "3|2|Shared", "4|3|Mine"),
            rows(
                "SELECT lineups.id, tournaments.teamID, tournaments.name FROM lineups " +
                    "JOIN tournaments ON tournaments.id = lineups.tournamentID ORDER BY lineups.id"
            )
        )
        assertEquals(
            listOf("0"),
            rows(
                "SELECT COUNT(*) FROM lineups JOIN tournaments " +
                    "ON tournaments.id = lineups.tournamentID " +
                    "WHERE tournaments.teamID != lineups.teamID"
            )
        )
        // deleting a team now takes its tournaments along, and leaves the other teams' alone
        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL("DELETE FROM teams WHERE id = 2")
        assertEquals(
            listOf("1", "1", "3"),
            rows("SELECT teamID FROM tournaments ORDER BY teamID")
        )
        assertEquals(listOf("1", "4"), rows("SELECT id FROM lineups ORDER BY id"))
    }

    @Test
    fun migrate26To27_pointsEveryLineupAtThePresetDrawnLikeItsOldStrategy() {
        helper.createDatabase(TEST_DB_NAME, 26).apply {
            insertVersion26TeamAndTournament(TeamType.SOFTBALL)
            // old strategy values: 0 standard, 1 slowpitch, 2 B5, 3 five man, 7 unknown
            listOf(0, 1, 2, 3, 7).forEachIndexed { index, legacy ->
                execSQL(
                    "INSERT INTO lineups (id, teamID, tournamentID, name, mode, strategy, " +
                        "extraHitters, eventTime, createdAt, editedAt, hasRoster, hash) VALUES " +
                        "(${index + 1}, 1, 1, 'L$legacy', 1, $legacy, 2, 5, 6, 7, 1, 'h$legacy')"
                )
            }
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            27,
            true,
            Migrations.migration26To27()
        )

        assertEquals(
            listOf(
                "1|L0|${PresetStrategies.CLASSIC_ID}",
                "2|L1|${PresetStrategies.SLOWPITCH_ID}",
                // a Baseball5 strategy a softball team can't use
                "3|L2|${PresetStrategies.CLASSIC_ID}",
                "4|L3|${PresetStrategies.FIVE_MAN_ID}",
                "5|L7|${PresetStrategies.CLASSIC_ID}"
            ),
            db.rows("SELECT id, name, strategyID FROM lineups ORDER BY id")
        )
        // every other column kept as it was
        assertEquals(
            listOf("1|1|1|2|5|6|7|1|h0"),
            db.rows(
                "SELECT teamID, tournamentID, mode, extraHitters, eventTime, createdAt, " +
                    "editedAt, hasRoster, hash FROM lineups WHERE id = 1"
            )
        )
    }

    @Test
    fun migrate26To27_givesEveryLineupOfABaseball5TeamTheBaseball5Strategy() {
        helper.createDatabase(TEST_DB_NAME, 26).apply {
            insertVersion26TeamAndTournament(TeamType.BASEBALL_5)
            listOf(0, 1, 2, 3, 7).forEachIndexed { index, legacy ->
                execSQL(
                    "INSERT INTO lineups (id, teamID, tournamentID, name, mode, strategy, " +
                        "extraHitters, eventTime, createdAt, editedAt, hasRoster, hash) VALUES " +
                        "(${index + 1}, 1, 1, 'L$legacy', 0, $legacy, 0, 5, 6, 7, 0, 'h$legacy')"
                )
            }
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            27,
            true,
            Migrations.migration26To27()
        )

        assertEquals(
            List(5) { PresetStrategies.BASEBALL_5_ID.toString() },
            db.rows("SELECT strategyID FROM lineups ORDER BY id")
        )
    }

    @Test
    fun migrate26To27_createsThePresetsTheirPositionsComingWithTheSyncAtOpening() {
        helper.createDatabase(TEST_DB_NAME, 26).close()

        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            27,
            true,
            Migrations.migration26To27()
        )

        assertEquals(
            PresetStrategies.all.map {
                "${it.id}|${it.hash}|${it.matchType.id}|${it.preset?.key}|0"
            },
            db.rows(
                "SELECT id, hash, matchType, presetKey, archived FROM strategies " +
                    "WHERE teamID IS NULL ORDER BY id"
            )
        )
        // the positions are the sync's, at every opening: none frozen in the migration
        assertEquals(listOf("0"), db.rows("SELECT COUNT(*) FROM strategyPositions"))
        PresetStrategySync.sync(db)
        PresetStrategies.all.forEach { strategy ->
            val positions = db.query(
                "SELECT position, x, y FROM strategyPositions " +
                    "WHERE strategyID = ${strategy.id} ORDER BY sortOrder"
            ).use { cursor ->
                generateSequence {
                    if (cursor.moveToNext()) {
                        Triple(cursor.getInt(0), cursor.getFloat(1), cursor.getFloat(2))
                    } else {
                        null
                    }
                }.toList()
            }
            assertEquals(
                strategy.strategyPositions.map {
                    Triple(it.position.id, it.coordinate.x, it.coordinate.y)
                },
                positions
            )
        }
    }

    @Test
    fun migrate26To27_deletingATeamStillTakesItsLineupsAlong() {
        helper.createDatabase(TEST_DB_NAME, 26).apply {
            insertVersion26TeamAndTournament()
            execSQL(
                "INSERT INTO lineups (id, teamID, tournamentID, name, mode, strategy, " +
                    "extraHitters, eventTime, createdAt, editedAt, hasRoster, hash) VALUES " +
                    "(1, 1, 1, 'L', 0, 3, 0, 0, 0, 0, 0, 'h')"
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            27,
            true,
            Migrations.migration26To27()
        )
        db.execSQL("PRAGMA foreign_keys = ON")

        db.execSQL("DELETE FROM teams WHERE id = 1")

        assertEquals(listOf("0"), db.rows("SELECT COUNT(*) FROM lineups"))
        // a preset belongs to no team: it stays
        assertEquals(listOf("4"), db.rows("SELECT COUNT(*) FROM strategies"))
    }

    @Test(expected = SQLiteConstraintException::class)
    fun migrate26To27_aStrategyStillUsedByALineupCannotBeDeleted() {
        helper.createDatabase(TEST_DB_NAME, 26).apply {
            insertVersion26TeamAndTournament()
            execSQL(
                "INSERT INTO lineups (id, teamID, tournamentID, name, mode, strategy, " +
                    "extraHitters, eventTime, createdAt, editedAt, hasRoster, hash) VALUES " +
                    "(1, 1, 1, 'L', 0, 3, 0, 0, 0, 0, 0, 'h')"
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            27,
            true,
            Migrations.migration26To27()
        )
        db.execSQL("PRAGMA foreign_keys = ON")

        db.execSQL("DELETE FROM strategies WHERE id = ${PresetStrategies.FIVE_MAN_ID}")
    }

    @Test
    fun migrate16ToLatest_keepsEveryRowAndStaysReadableThroughTheDaos() {
        helper.createDatabase(TEST_DB_NAME, 16).apply {
            insertVersion16Rows()
            close()
        }

        helper.runMigrationsAndValidate(
            TEST_DB_NAME,
            27,
            true,
            Migrations.migration16To17(),
            Migrations.migration17To18(),
            Migrations.migration18To19(),
            Migrations.migration19To20(),
            Migrations.migration20To21(),
            Migrations.migration21To22(),
            Migrations.migration22To23(),
            Migrations.migration23To24(),
            Migrations.migration24To25(),
            Migrations.migration25To26(),
            Migrations.migration26To27()
        ).close()

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.databaseBuilder(context, AppDatabase::class.java, TEST_DB_NAME)
            .addCallback(PresetStrategySync)
            .build()
        try {
            runBlocking {
                val team = database.teamDao().getTeamById(1L)
                assertEquals("B5 Team", team.name)
                assertEquals("team-hash", team.hash)
                assertEquals(0L, team.createdAt)

                val tournament = database.tournamentDao().getTournaments().single()
                assertEquals("Tournament", tournament.name)
                assertEquals(1L, tournament.teamId)
                assertEquals(1_000L, tournament.createdAt)
                assertEquals(0L, tournament.startTime)
                assertEquals(0L, tournament.endTime)
                assertNull(tournament.address)

                val saved = database.lineupDao().getLineupById(1L)
                val lineup = saved.lineup
                assertEquals("B5 Lineup", lineup.name)
                assertEquals(PresetStrategies.BASEBALL_5.id, lineup.strategyId)
                assertTrue(lineup.hasRoster)
                assertEquals(listOf(1L), saved.pickedIds)

                val player = database.playerDao().getPlayerById(1L)
                assertEquals("Player", player.name)
                assertEquals(7, player.shirtNumber)
                assertEquals("1000", player.licenseNumber)

                val position = database.playerFieldPositionsDao()
                    .getAllPlayersWithPositionsForLineup(1L)
                    .single()
                assertEquals("Player", position.playerName)
                assertEquals(3, position.position)
                assertEquals(0.5f, position.x)

                val overlay = database.playerNumberOverlaysDao()
                    .getPlayerNumberOverlays(1L)
                    .single()
                assertEquals(42, overlay.number)

                assertEquals(2, database.tilesDao().getTiles().single().type)
            }
        } finally {
            database.close()
        }
    }

    private fun SupportSQLiteDatabase.insertVersion26TeamAndTournament(
        type: TeamType = TeamType.SOFTBALL
    ) {
        execSQL(
            "INSERT INTO teams (id, name, type, main, createdAt, hash) " +
                "VALUES (1, 'T', ${type.id}, 1, 0, 'team-hash')"
        )
        execSQL(
            "INSERT INTO tournaments (id, teamID, name, createdAt, startTime, endTime, hash) " +
                "VALUES (1, 1, 'Tournament', 0, 0, 0, 'tournament-hash')"
        )
    }

    private fun SupportSQLiteDatabase.rows(sql: String): List<String> = query(sql).use { cursor ->
        generateSequence {
            if (cursor.moveToNext()) {
                (0 until cursor.columnCount).joinToString("|") { cursor.getString(it) }
            } else {
                null
            }
        }.toList()
    }

    private fun SupportSQLiteDatabase.insertVersion16Rows() {
        execSQL(
            "INSERT INTO teams (id, name, type, main, hash) " +
                "VALUES (1, 'B5 Team', ${TeamType.BASEBALL_5.id}, 1, 'team-hash')"
        )
        execSQL(
            "INSERT INTO tournaments (id, name, createdAt, hash) " +
                "VALUES (1, 'Tournament', 1000, 'tournament-hash')"
        )
        execSQL(
            "INSERT INTO players (id, teamID, name, shirtNumber, licenseNumber, positions, " +
                "pitching, batting, sex, hash) " +
                "VALUES (1, 1, 'Player', 7, 1000, 0, 0, 0, 0, 'player-hash')"
        )
        execSQL(
            "INSERT INTO lineups (id, name, teamID, tournamentID, mode, strategy, extraHitters, " +
                "eventTime, createdAt, editedAt, roaster, hash) VALUES " +
                "(1, 'B5 Lineup', 1, 1, 0, $LEGACY_STANDARD, 0, 0, 1000, 1000, " +
                "'1;404', 'lineup-hash')"
        )
        execSQL(
            "INSERT INTO playerFieldPosition (id, playerID, lineupID, position, x, y, `order`, " +
                "flags, hash) VALUES (1, 1, 1, 3, 0.5, 0.5, 1, 0, 'position-hash')"
        )
        execSQL(
            "INSERT INTO playerNumberOverlay (id, lineupID, playerID, number, hash) " +
                "VALUES (1, 1, 1, 42, 'overlay-hash')"
        )
        execSQL("INSERT INTO tiles (id, position, type, enabled) VALUES (1, 0, 2, 1)")
    }

    companion object {
        private const val TEST_DB_NAME = "migration-test"

        // The `strategy` values lineups had before version 27, frozen as old schemas know them.
        private const val LEGACY_STANDARD = 0
        private const val LEGACY_B5_DEFAULT = 2
    }
}
