/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports.repository

import com.telen.easylineup.domain.model.DefenseStrategy
import kotlinx.coroutines.flow.Flow

interface StrategyRepository {
    /** Every preset, then every strategy of [teamId], archived ones included, by id. */
    fun observeStrategies(teamId: Long): Flow<List<DefenseStrategy>>
    suspend fun getStrategyById(id: Long): DefenseStrategy?
    suspend fun getStrategyByHash(hash: String): DefenseStrategy?

    /** Inserts a team's own [strategy] and its positions; returns its new id. */
    suspend fun insertStrategy(strategy: DefenseStrategy): Long

    /** Replaces the name, archived flag and positions of the custom strategy [strategy].id. */
    suspend fun updateStrategy(strategy: DefenseStrategy)

    /**
     * Deletes every archived strategy no lineup uses any more, presets never; returns how many.
     */
    suspend fun deleteOrphanStrategies(): Int
}
