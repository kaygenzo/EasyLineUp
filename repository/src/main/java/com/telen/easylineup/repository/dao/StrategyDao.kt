/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.repository.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.telen.easylineup.repository.model.RoomStrategy
import com.telen.easylineup.repository.model.RoomStrategyPosition
import com.telen.easylineup.repository.model.RoomStrategyWithPositions
import kotlinx.coroutines.flow.Flow

@Dao
internal interface StrategyDao {
    @Transaction
    @Query("SELECT * FROM strategies WHERE teamID IS NULL OR teamID = :teamId ORDER BY id")
    fun observeStrategies(teamId: Long): Flow<List<RoomStrategyWithPositions>>

    @Transaction
    @Query("SELECT * FROM strategies WHERE id = :id")
    suspend fun getStrategyById(id: Long): RoomStrategyWithPositions?

    @Transaction
    @Query("SELECT * FROM strategies WHERE hash = :hash")
    suspend fun getStrategyByHash(hash: String): RoomStrategyWithPositions?

    @Insert
    suspend fun insertStrategy(strategy: RoomStrategy): Long

    @Update
    suspend fun updateStrategy(strategy: RoomStrategy)

    @Insert
    suspend fun insertStrategyPositions(positions: List<RoomStrategyPosition>)

    @Query("DELETE FROM strategyPositions WHERE strategyID = :strategyId")
    suspend fun deleteStrategyPositions(strategyId: Long)

    @Query(DELETE_ORPHAN_STRATEGIES)
    suspend fun deleteOrphanStrategies(): Int

    companion object {
        /** Archived custom strategies no lineup uses any more: never a preset nor an active one. */
        const val DELETE_ORPHAN_STRATEGIES = "DELETE FROM strategies WHERE archived = 1 " +
            "AND presetKey IS NULL AND id NOT IN (SELECT strategyID FROM lineups)"
    }
}
