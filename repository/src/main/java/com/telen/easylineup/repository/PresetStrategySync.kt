/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.repository

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.repository.dao.StrategyDao

/**
 * Brings the `strategies` table in line with [PresetStrategies] every time the database opens:
 * a fresh install, a migrated database and a version shipping a new or moved preset all go
 * through the same code, which runs before any query. A preset is never edited by the user, so
 * the code stays its only source of truth. Not `INSERT OR REPLACE`: replacing deletes the row
 * first, which the lineups' foreign key refuses; nor an upsert, which needs SQLite 3.24 (API 30).
 * Also deletes the archived strategies no lineup uses any more, for a lineup deletion that
 * cascaded from its team or tournament.
 */
internal object PresetStrategySync : RoomDatabase.Callback() {
    override fun onOpen(db: SupportSQLiteDatabase) {
        sync(db)
    }

    fun sync(db: SupportSQLiteDatabase) {
        db.beginTransaction()
        try {
            PresetStrategies.all.forEach { strategy ->
                val values = arrayOf<Any?>(
                    strategy.hash,
                    strategy.matchType.id,
                    strategy.preset?.key,
                    strategy.id
                )
                db.execSQL(
                    "INSERT OR IGNORE INTO strategies " +
                        "(hash, matchType, presetKey, id, teamID, name, archived) " +
                        "VALUES (?, ?, ?, ?, NULL, NULL, 0)",
                    values
                )
                db.execSQL(
                    "UPDATE strategies SET hash = ?, matchType = ?, presetKey = ?, " +
                        "teamID = NULL, name = NULL, archived = 0 WHERE id = ?",
                    values
                )
                db.execSQL(
                    "DELETE FROM strategyPositions WHERE strategyID = ?",
                    arrayOf<Any>(strategy.id)
                )
                strategy.strategyPositions.forEachIndexed { index, it ->
                    db.execSQL(
                        "INSERT INTO strategyPositions (strategyID, position, sortOrder, x, y) " +
                            "VALUES (?, ?, ?, ?, ?)",
                        arrayOf<Any>(
                            strategy.id,
                            it.position.id,
                            index,
                            it.coordinate.x,
                            it.coordinate.y
                        )
                    )
                }
            }
            // custom strategies start after the ids reserved to presets
            db.execSQL(
                "UPDATE sqlite_sequence SET seq = ? WHERE name = 'strategies' AND seq < ?",
                arrayOf<Any>(PresetStrategies.FIRST_CUSTOM_ID, PresetStrategies.FIRST_CUSTOM_ID)
            )
            db.execSQL(StrategyDao.DELETE_ORPHAN_STRATEGIES)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
