/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.repository

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.telen.easylineup.domain.model.Sex
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.tiles.TileType

/**
 * Every Room schema migration, from version 1 to the current one. Each step is also exposed on
 * its own so MigrationTest can run a precise range.
 */
internal object Migrations {
    /** The whole chain, in order, for the database builder. */
    val all: Array<Migration>
        get() = arrayOf(
            migration1To2(),
            migration2To3(),
            migration3To4(),
            migration4To5(),
            migration5To6(),
            migration6To7(),
            migration7To8(),
            migration8To9(),
            migration9To10(),
            migration10To11(),
            migration11To12(),
            migration12To13(),
            migration13To14(),
            migration14To15(),
            migration15To16(),
            migration16To17(),
            migration17To18(),
            migration18To19(),
            migration19To20(),
            migration20To21(),
            migration21To22(),
            migration22To23(),
            migration23To24(),
            migration24To25(),
            migration25To26(),
            migration26To27()
        )

    private fun migration1To2(): Migration {
        return object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database
                    .execSQL("ALTER TABLE Players ADD COLUMN positions INTEGER NOT NULL DEFAULT 0")
            }
        }
    }

    private fun migration2To3(): Migration {
        return object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE Lineups ADD COLUMN mode INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE Teams ADD COLUMN type INTEGER NOT NULL DEFAULT 0")
            }
        }
    }

    private fun migration3To4(): Migration {
        return object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE Teams ADD COLUMN main INTEGER NOT NULL DEFAULT 1")
            }
        }
    }

    private fun migration4To5(): Migration {
        return object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE Lineups ADD COLUMN roaster TEXT DEFAULT null")
            }
        }
    }

    // delete columns x and y + add new column hash in each table
    private fun migration5To6(): Migration {
        return object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // database.execSQL("CREATE TABLE IF NOT EXISTS playerFieldPosition_tmp (" +
                // "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                // "`playerID` INTEGER NOT NULL, " +
                // "`lineupID` INTEGER NOT NULL, " +
                // "`position` INTEGER NOT NULL, " +
                // "`order` INTEGER NOT NULL, " +
                // "FOREIGN KEY(`playerID`) REFERENCES `players`(`id`) " +
                // "ON UPDATE NO ACTION ON DELETE CASCADE , " +
                // "FOREIGN KEY(`lineupID`) REFERENCES `lineups`(`id`) " +
                // "ON UPDATE NO ACTION ON DELETE CASCADE" +
                // ")")
                // // Copy the data
                // database.execSQL(
                // "INSERT INTO playerFieldPosition_tmp " +
                // "(id, playerID, lineupID, position, order) " +
                // "SELECT id, playerID, lineupID, position, order FROM playerFieldPosition")
                // // Remove the old table
                // database.execSQL("DROP TABLE playerFieldPosition")
                // // Change the table name to the correct one
                // database.execSQL(
                // "ALTER TABLE playerFieldPosition_tmp RENAME TO playerFieldPosition")

                database.execSQL("ALTER TABLE teams ADD COLUMN hash TEXT DEFAULT null")
                database.execSQL("ALTER TABLE players ADD COLUMN hash TEXT DEFAULT null")
                database.execSQL("ALTER TABLE lineups ADD COLUMN hash TEXT DEFAULT null")
                database.execSQL("ALTER TABLE tournaments ADD COLUMN hash TEXT DEFAULT null")
                database
                    .execSQL("ALTER TABLE playerFieldPosition ADD COLUMN hash TEXT DEFAULT null")
            }
        }
    }

    private fun migration6To7(): Migration {
        return object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE playerFieldPosition ADD COLUMN flags INTEGER NOT NULL DEFAULT 0"
                )
            }
        }
    }

    private fun migration7To8(): Migration {
        return object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // database.execSQL("UPDATE playerFieldPosition set flags=1 where position=10")
                database.execSQL(
                    """
                    update playerFieldPosition
                    set flags=1
                    where id in (
                        select playerFieldPosition.id
                        from playerFieldPosition
                        left join lineups on lineups.id=playerFieldPosition.lineupID
                        left join teams on lineups.teamID=teams.id
                        where position=1 and mode=1
                    )
                    """
                )
            }
        }
    }

    private fun migration8To9(): Migration {
        return object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database
                    .execSQL("ALTER TABLE players ADD COLUMN pitching INTEGER NOT NULL DEFAULT 0")
                database
                    .execSQL("ALTER TABLE players ADD COLUMN batting INTEGER NOT NULL DEFAULT 0")
            }
        }
    }

    private fun migration9To10(): Migration {
        return object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS tiles (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`position` INTEGER NOT NULL, " +
                            "`type` INTEGER NOT NULL, " +
                            "`enabled` INTEGER NOT NULL default 1)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_tiles_position` ON tiles (`position`)"
                )
                database.execSQL(
                    "INSERT INTO tiles (id, position, type) VALUES (1, 0, ${TileType.BETA.type})"
                )
                database.execSQL(
                    "INSERT INTO tiles (id, position, type) " +
                            "VALUES (2, 1, ${TileType.TEAM_SIZE.type})"
                )
                database.execSQL(
                    "INSERT INTO tiles (id, position, type) " +
                            "VALUES (3, 2, ${TileType.MOST_USED_PLAYER.type})"
                )
                database.execSQL(
                    "INSERT INTO tiles (id, position, type) " +
                            "VALUES (4, 3, ${TileType.LAST_LINEUP.type})"
                )
            }
        }
    }

    private fun migration10To11(): Migration {
        return object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS playerNumberOverlay (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`lineupID` INTEGER NOT NULL, " +
                            "`playerID` INTEGER NOT NULL, " +
                            "`number` INTEGER NOT NULL, " +
                            "`hash` TEXT, " +
                            "FOREIGN KEY(`playerID`) REFERENCES `players`(`id`) " +
                            "ON UPDATE NO ACTION ON DELETE CASCADE , " +
                            "FOREIGN KEY(`lineupID`) REFERENCES `lineups`(`id`) " +
                            "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_playerNumberOverlay_number` " +
                            "ON playerNumberOverlay (`number`)"
                )

                // update player indexes
                database.execSQL("DROP INDEX IF EXISTS index_players_name_licenseNumber")
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_players_name_licenseNumber_teamID` " +
                            "ON players (`name`, `licenseNumber`, `teamID`)"
                )

                // update lineups indexes
                database.execSQL("DROP INDEX IF EXISTS index_lineups_name")
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_lineups_name_teamID_tournamentID` " +
                            "ON lineups (`name`, `teamID`, `tournamentID`)"
                )

                // update playerFieldPosition indexes
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_playerFieldPosition_playerID_lineupID` " +
                            "ON playerFieldPosition (`playerID`, `lineupID`)"
                )
            }
        }
    }

    private fun migration11To12(): Migration {
        return object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "INSERT INTO tiles (id, position, type, enabled) " +
                            "VALUES (5, 4, ${TileType.LAST_PLAYER_NUMBER.type}, 1)"
                )
            }
        }
    }

    private fun migration12To13(): Migration {
        return object : Migration(12, 13) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database
                    .execSQL("ALTER TABLE lineups ADD COLUMN eventTime INTEGER NOT NULL DEFAULT 0")
            }
        }
    }

    private fun migration13To14(): Migration {
        return object : Migration(13, 14) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE players ADD COLUMN email TEXT DEFAULT null")
                database.execSQL("ALTER TABLE players ADD COLUMN phone TEXT DEFAULT null")
            }
        }
    }

    private fun migration14To15(): Migration {
        return object : Migration(14, 15) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    // 0 was TeamStrategy.STANDARD: frozen, the enum no longer exists
                    "ALTER TABLE lineups ADD COLUMN strategy INTEGER NOT NULL DEFAULT 0"
                )
                database.execSQL(
                    "ALTER TABLE lineups ADD COLUMN extraHitters INTEGER NOT NULL DEFAULT 0"
                )
            }
        }
    }

    private fun migration15To16(): Migration {
        return object : Migration(15, 16) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE players ADD COLUMN sex INTEGER NOT NULL DEFAULT ${Sex.UNKNOWN.id}"
                )
            }
        }
    }

    // non-private: exercised directly by MigrationTest (repository/src/androidTest), the only
    // migrations we can test end-to-end since schemas only started being committed at version 16.
    fun migration16To17(): Migration {
        return object : Migration(16, 17) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE tournaments ADD COLUMN startTime INTEGER NOT NULL DEFAULT 0"
                )
                database.execSQL(
                    "ALTER TABLE tournaments ADD COLUMN endTime INTEGER NOT NULL DEFAULT 0"
                )
                database.execSQL("ALTER TABLE tournaments ADD COLUMN address TEXT DEFAULT null")
            }
        }
    }

    fun migration17To18(): Migration {
        return object : Migration(17, 18) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database
                    .execSQL("ALTER TABLE teams ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
            }
        }
    }

    // Data-only fix: LineupCreationFragment used to hardcode its strategy default to
    // STANDARD (0) and never correct it for team types with no strategy picker
    // (Baseball5 only ever has one valid strategy, so the picker never shows and the user
    // never gets a chance to fix the wrong default themselves). Re-derives the correct
    // strategy for every Baseball5 lineup that was created with the stale STANDARD default.
    // The ids are frozen: 0 was STANDARD and 2 was B5_DEFAULT in the TeamStrategy of the time.
    fun migration18To19(): Migration {
        return object : Migration(18, 19) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    update lineups
                    set strategy = 2
                    where strategy = 0
                    and teamID in (
                        select id from teams where type = ${TeamType.BASEBALL_5.id}
                    )
                    """
                )
            }
        }
    }

    /**
     * License numbers become free text (federations issue alphanumeric ones). SQLite can't change
     * a column's type, so the players table is rebuilt: copied into a new table, then swapped in
     * by rename, so the old table is never dropped while still referenced. An old 0 meant "no
     * license" and becomes an empty string; every other number keeps its digits.
     */
    fun migration19To20(): Migration {
        return object : Migration(19, 20) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `players_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `teamID` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `shirtNumber` INTEGER NOT NULL,
                        `licenseNumber` TEXT NOT NULL,
                        `image` TEXT,
                        `positions` INTEGER NOT NULL,
                        `pitching` INTEGER NOT NULL,
                        `batting` INTEGER NOT NULL,
                        `email` TEXT,
                        `phone` TEXT,
                        `sex` INTEGER NOT NULL,
                        `hash` TEXT,
                        FOREIGN KEY(`teamID`) REFERENCES `teams`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """
                )
                database.execSQL(
                    """
                    INSERT INTO `players_new` (id, teamID, name, shirtNumber, licenseNumber, image,
                        positions, pitching, batting, email, phone, sex, hash)
                    SELECT id, teamID, name, shirtNumber,
                        CASE WHEN licenseNumber = 0 THEN '' ELSE CAST(licenseNumber AS TEXT) END,
                        image, positions, pitching, batting, email, phone, sex, hash
                    FROM `players`
                    """
                )
                database.execSQL("DROP TABLE `players`")
                database.execSQL("ALTER TABLE `players_new` RENAME TO `players`")
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_players_name_licenseNumber_teamID` " +
                        "ON `players` (`name`, `licenseNumber`, `teamID`)"
                )
            }
        }
    }

    /**
     * Indexes every foreign key column. SQLite only uses an index whose first column is the one
     * looked up, so the existing composite indexes left `lineupID` (positions), `teamID`
     * (players, lineups), `tournamentID` and both overlay keys unindexed: each lookup by them,
     * and each `ON DELETE CASCADE` from their parent, scanned the whole table.
     */
    fun migration20To21(): Migration {
        return object : Migration(20, 21) {
            override fun migrate(database: SupportSQLiteDatabase) {
                listOf(
                    "index_playerFieldPosition_lineupID" to "`playerFieldPosition` (`lineupID`)",
                    "index_players_teamID" to "`players` (`teamID`)",
                    "index_lineups_teamID" to "`lineups` (`teamID`)",
                    "index_lineups_tournamentID" to "`lineups` (`tournamentID`)",
                    "index_playerNumberOverlay_lineupID" to "`playerNumberOverlay` (`lineupID`)",
                    "index_playerNumberOverlay_playerID" to "`playerNumberOverlay` (`playerID`)"
                ).forEach { (name, target) ->
                    database.execSQL("CREATE INDEX IF NOT EXISTS `$name` ON $target")
                }
            }
        }
    }

    /**
     * Makes tournament names unique in the database, not just checked by `SaveTournament`. Two
     * tournaments could share a name until now (an import from another device, a race between
     * two saves): the lineups of each duplicate move to the oldest one of that name, then the
     * emptied duplicates go, before the unique index can be created.
     */
    fun migration21To22(): Migration {
        return object : Migration(21, 22) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "UPDATE lineups SET tournamentID = (SELECT MIN(kept.id) FROM tournaments " +
                        "AS kept JOIN tournaments AS current ON kept.name = current.name " +
                        "WHERE current.id = lineups.tournamentID)"
                )
                database.execSQL(
                    "DELETE FROM tournaments WHERE id NOT IN " +
                        "(SELECT MIN(id) FROM tournaments GROUP BY name)"
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_tournaments_name` " +
                        "ON `tournaments` (`name`)"
                )
            }
        }
    }

    /**
     * Makes `hash`, the column an import matches rows by, unique and indexed in every table that
     * has one: each import lookup scanned the whole table, and nothing stopped two rows from
     * sharing a hash, after which an import would update only one of them. Missing, blank and
     * duplicate hashes (all but the oldest row of each) get a fresh random one first. The column
     * stays nullable: making it NOT NULL means rebuilding six tables and their foreign keys,
     * and every write already sets it.
     */
    fun migration22To23(): Migration {
        return object : Migration(22, 23) {
            override fun migrate(database: SupportSQLiteDatabase) {
                val newHash = "lower(hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-' || " +
                    "hex(randomblob(2)) || '-' || hex(randomblob(2)) || '-' || " +
                    "hex(randomblob(6)))"
                listOf(
                    "teams",
                    "players",
                    "tournaments",
                    "lineups",
                    "playerFieldPosition",
                    "playerNumberOverlay"
                ).forEach { table ->
                    database.execSQL(
                        "UPDATE `$table` SET hash = $newHash WHERE hash IS NULL OR hash = '' " +
                            "OR id NOT IN (SELECT MIN(id) FROM `$table` GROUP BY hash)"
                    )
                    database.execSQL(
                        "CREATE UNIQUE INDEX IF NOT EXISTS `index_${table}_hash` " +
                            "ON `$table` (`hash`)"
                    )
                }
            }
        }
    }

        /**
     * A substitute on the bench only was stored at order 200, to sort after those who bat; it
     * now holds no spot in the batting order at all, order 0, as anyone else who doesn't bat.
     * The flex keeps its order (it can be above 200 with unlimited extra hitters).
     */
    fun migration24To25(): Migration {
        return object : Migration(24, 25) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "UPDATE playerFieldPosition SET `order` = 0 " +
                        "WHERE `order` >= 200 AND position IN (0, 16) AND (flags & 1) = 0"
                )
            }
        }
    }

/**
     * A lineup's roster, until now its players' ids joined by ";" in one text, moves to a table
     * of its own, where a player deleted leaves it. An id that is no longer a player's is
     * dropped. SQLite can't drop a column on the Android versions supported, so the lineups
     * table is rebuilt as the players' was (see [migration19To20]).
     */
    fun migration23To24(): Migration {
        return object : Migration(23, 24) {
            override fun migrate(database: SupportSQLiteDatabase) {
                val rosters = readRosters(database)
                rebuildLineupsWithoutRosterText(database)
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `lineupRoster` (
                        `lineupID` INTEGER NOT NULL,
                        `playerID` INTEGER NOT NULL,
                        PRIMARY KEY(`lineupID`, `playerID`),
                        FOREIGN KEY(`lineupID`) REFERENCES `lineups`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE ,
                        FOREIGN KEY(`playerID`) REFERENCES `players`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_lineupRoster_playerID` " +
                        "ON `lineupRoster` (`playerID`)"
                )
                rosters.forEach { (lineupId, playerIds) ->
                    playerIds.forEach { playerId ->
                        database.execSQL(
                            "INSERT OR IGNORE INTO lineupRoster (lineupID, playerID) " +
                                "SELECT ?, id FROM players WHERE id = ?",
                            arrayOf<Any>(lineupId, playerId)
                        )
                    }
                }
            }

            private fun readRosters(database: SupportSQLiteDatabase): Map<Long, List<Long>> =
                database.query("SELECT id, roaster FROM lineups WHERE roaster IS NOT NULL")
                    .use { cursor ->
                        buildMap {
                            while (cursor.moveToNext()) {
                                val ids = cursor.getString(1).split(";")
                                put(cursor.getLong(0), ids.mapNotNull { it.toLongOrNull() })
                            }
                        }
                    }

            private fun rebuildLineupsWithoutRosterText(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `lineups_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `teamID` INTEGER NOT NULL,
                        `tournamentID` INTEGER NOT NULL,
                        `mode` INTEGER NOT NULL,
                        `strategy` INTEGER NOT NULL,
                        `extraHitters` INTEGER NOT NULL,
                        `eventTime` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `editedAt` INTEGER NOT NULL,
                        `hasRoster` INTEGER NOT NULL,
                        `hash` TEXT,
                        FOREIGN KEY(`teamID`) REFERENCES `teams`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE ,
                        FOREIGN KEY(`tournamentID`) REFERENCES `tournaments`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """
                )
                database.execSQL(
                    """
                    INSERT INTO `lineups_new` (id, name, teamID, tournamentID, mode, strategy,
                        extraHitters, eventTime, createdAt, editedAt, hasRoster, hash)
                    SELECT id, name, teamID, tournamentID, mode, strategy, extraHitters,
                        eventTime, createdAt, editedAt, roaster IS NOT NULL, hash
                    FROM `lineups`
                    """
                )
                database.execSQL("DROP TABLE `lineups`")
                database.execSQL("ALTER TABLE `lineups_new` RENAME TO `lineups`")
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_lineups_name_teamID_tournamentID` " +
                        "ON `lineups` (`name`, `teamID`, `tournamentID`)"
                )
                listOf("teamID", "tournamentID").forEach { column ->
                    database.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_lineups_$column` " +
                            "ON `lineups` (`$column`)"
                    )
                }
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_lineups_hash` ON `lineups` (`hash`)"
                )
            }
        }
    }

    /**
     * Tournaments become a team's own, as its players and lineups are: a `teamID` column, and
     * names and hashes unique within a team only. A tournament some teams' lineups shared is
     * duplicated, one copy per team, and each team's lineups move to its copy; the team with the
     * lowest id keeps the original row. A copy keeps the hash, so an import of an older file,
     * which lists the shared tournament under each team, finds each team's copy. A team gets no
     * copy of a tournament none of its lineups used: a tournament no lineup used at all goes to
     * the team with the lowest id, and is dropped only if there is no team. The table is
     * rebuilt as the players' was (see [migration19To20]); originals go in first, at their own
     * ids, so no copy can take one of them.
     */
    fun migration25To26(): Migration {
        return object : Migration(25, 26) {
            override fun migrate(database: SupportSQLiteDatabase) {
                val teams = database.longs("SELECT id FROM teams ORDER BY id")
                val tournaments = database.longs("SELECT id FROM tournaments ORDER BY id")
                val teamsByTournament = database
                    .query("SELECT DISTINCT tournamentID, teamID FROM lineups ORDER BY teamID")
                    .use { cursor ->
                        buildMap<Long, MutableList<Long>> {
                            while (cursor.moveToNext()) {
                                getOrPut(cursor.getLong(0)) { mutableListOf() }
                                    .add(cursor.getLong(1))
                            }
                        }
                    }
                val owners = tournaments.associateWith { teamsByTournament[it] ?: teams.take(1) }
                    .filterValues { it.isNotEmpty() }

                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tournaments_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `teamID` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `startTime` INTEGER NOT NULL,
                        `endTime` INTEGER NOT NULL,
                        `address` TEXT,
                        `hash` TEXT,
                        FOREIGN KEY(`teamID`) REFERENCES `teams`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """
                )
                val columns = "name, createdAt, startTime, endTime, address, hash"
                owners.forEach { (tournament, teamIds) ->
                    database.execSQL(
                        "INSERT INTO tournaments_new (id, teamID, $columns) " +
                            "SELECT id, ?, $columns FROM tournaments WHERE id = ?",
                        arrayOf<Any>(teamIds.first(), tournament)
                    )
                }
                owners.forEach { (tournament, teamIds) ->
                    teamIds.drop(1).forEach { team ->
                        database.execSQL(
                            "INSERT INTO tournaments_new (teamID, $columns) " +
                                "SELECT ?, $columns FROM tournaments WHERE id = ?",
                            arrayOf<Any>(team, tournament)
                        )
                        val copy = database.longs("SELECT last_insert_rowid()").single()
                        database.execSQL(
                            "UPDATE lineups SET tournamentID = ? " +
                                "WHERE tournamentID = ? AND teamID = ?",
                            arrayOf<Any>(copy, tournament, team)
                        )
                    }
                }
                database.execSQL("DROP TABLE `tournaments`")
                database.execSQL("ALTER TABLE `tournaments_new` RENAME TO `tournaments`")
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_tournaments_teamID` " +
                        "ON `tournaments` (`teamID`)"
                )
                listOf("name", "hash").forEach { column ->
                    database.execSQL(
                        "CREATE UNIQUE INDEX IF NOT EXISTS `index_tournaments_teamID_$column` " +
                            "ON `tournaments` (`teamID`, `$column`)"
                    )
                }
            }

            private fun SupportSQLiteDatabase.longs(sql: String): List<Long> =
                query(sql).use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) {
                            add(cursor.getLong(0))
                        }
                    }
                }
        }
    }

    /**
     * Splits the lineups' `strategy` - which mixed the match type (slowpitch, Baseball5) with the
     * actual strategy (five-man) - into a `strategies` table each lineup points at: a strategy
     * now carries its match type and positions, so a team can have its own later. The 4 presets
     * go in here with frozen values, only so the lineups' foreign key holds; their positions,
     * and any later change to them, come from [PresetStrategySync] when the database opens.
     * Each old value maps to the preset drawn exactly as before: 0 standard -> 1 classic,
     * 1 slowpitch -> 3, 2 baseball5 -> 4, 3 five-man -> 2, anything else -> 1 - as long as the
     * team can use it: every lineup of a Baseball5 team gets 4, and no lineup of another team
     * does (1 instead), as `usableStrategyFor` has it for an import. SQLite can neither rename a
     * column (before API 30) nor add a foreign key in place, so the lineups table is rebuilt, as
     * the players' was (see [migration19To20]).
     */
    fun migration26To27(): Migration {
        return object : Migration(26, 27) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `strategies` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `hash` TEXT NOT NULL,
                        `teamID` INTEGER,
                        `matchType` INTEGER NOT NULL,
                        `presetKey` TEXT,
                        `name` TEXT,
                        `archived` INTEGER NOT NULL,
                        FOREIGN KEY(`teamID`) REFERENCES `teams`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_strategies_hash` " +
                        "ON `strategies` (`hash`)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_strategies_teamID` " +
                        "ON `strategies` (`teamID`)"
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `strategyPositions` (
                        `strategyID` INTEGER NOT NULL,
                        `position` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `x` REAL NOT NULL,
                        `y` REAL NOT NULL,
                        PRIMARY KEY(`strategyID`, `position`),
                        FOREIGN KEY(`strategyID`) REFERENCES `strategies`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_strategyPositions_strategyID` " +
                        "ON `strategyPositions` (`strategyID`)"
                )
                database.execSQL(
                    """
                    INSERT INTO `strategies` (id, hash, teamID, matchType, presetKey, name,
                        archived)
                    VALUES (1, 'preset-classic-classic', NULL, 0, 'classic', NULL, 0),
                        (2, 'preset-classic-five-man', NULL, 0, 'five_man', NULL, 0),
                        (3, 'preset-slowpitch-classic', NULL, 1, 'classic', NULL, 0),
                        (4, 'preset-baseball5-classic', NULL, 2, 'classic', NULL, 0)
                    """
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `lineups_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `teamID` INTEGER NOT NULL,
                        `tournamentID` INTEGER NOT NULL,
                        `mode` INTEGER NOT NULL,
                        `strategyID` INTEGER NOT NULL,
                        `extraHitters` INTEGER NOT NULL,
                        `eventTime` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `editedAt` INTEGER NOT NULL,
                        `hasRoster` INTEGER NOT NULL,
                        `hash` TEXT,
                        FOREIGN KEY(`teamID`) REFERENCES `teams`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`tournamentID`) REFERENCES `tournaments`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`strategyID`) REFERENCES `strategies`(`id`)
                            ON UPDATE NO ACTION ON DELETE NO ACTION
                    )
                    """
                )
                database.execSQL(
                    """
                    INSERT INTO `lineups_new` (id, name, teamID, tournamentID, mode, strategyID,
                        extraHitters, eventTime, createdAt, editedAt, hasRoster, hash)
                    SELECT id, name, teamID, tournamentID, mode,
                        CASE
                            WHEN (SELECT type FROM teams WHERE teams.id = lineups.teamID) = 3
                                THEN 4
                            WHEN strategy = 1 THEN 3
                            WHEN strategy = 3 THEN 2
                            ELSE 1
                        END,
                        extraHitters, eventTime, createdAt, editedAt, hasRoster, hash
                    FROM `lineups`
                    """
                )
                database.execSQL("DROP TABLE `lineups`")
                database.execSQL("ALTER TABLE `lineups_new` RENAME TO `lineups`")
                listOf(
                    "CREATE INDEX IF NOT EXISTS `index_lineups_name_teamID_tournamentID` " +
                        "ON `lineups` (`name`, `teamID`, `tournamentID`)",
                    "CREATE INDEX IF NOT EXISTS `index_lineups_teamID` ON `lineups` (`teamID`)",
                    "CREATE INDEX IF NOT EXISTS `index_lineups_tournamentID` " +
                        "ON `lineups` (`tournamentID`)",
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_lineups_hash` ON `lineups` (`hash`)",
                    "CREATE INDEX IF NOT EXISTS `index_lineups_strategyID` " +
                        "ON `lineups` (`strategyID`)"
                ).forEach { database.execSQL(it) }
            }
        }
    }
}
