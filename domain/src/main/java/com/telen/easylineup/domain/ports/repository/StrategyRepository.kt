/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports.repository

import com.telen.easylineup.domain.model.DefenseStrategy
import kotlinx.coroutines.flow.Flow

/**
 * Stores the defense strategies: the presets shipped with the app, and each team's own.
 */
interface StrategyRepository {
    /**
     * Observes the strategies a team can use: every preset, then the team's own, archived ones
     * included.
     *
     * @param teamId the id of the team
     * @return a flow of the strategies by id, emitting again on each change
     */
    fun observeStrategies(teamId: Long): Flow<List<DefenseStrategy>>

    /**
     * Returns the strategy with the given id.
     *
     * @param id the id of the strategy
     * @return the strategy, or null if none has this id
     */
    suspend fun getStrategyById(id: Long): DefenseStrategy?

    /**
     * Returns the strategy with the given hash.
     *
     * @param hash the identifier that follows the strategy across exports and devices
     * @return the strategy, or null if none has this hash
     */
    suspend fun getStrategyByHash(hash: String): DefenseStrategy?

    /**
     * Inserts a team's own strategy and its positions. Call it in a transaction, see
     * [com.telen.easylineup.domain.ports.TransactionRunner].
     *
     * @param strategy the strategy to insert; its id is ignored, it always gets a new one
     * @return the id of the inserted strategy
     * @throws IllegalArgumentException if [strategy] is a preset
     * @throws RuntimeException if its hash is already used, or if its team doesn't exist
     */
    suspend fun insertStrategy(strategy: DefenseStrategy): Long

    /**
     * Updates a team's own strategy that has the same id, and replaces its positions. Call it in a
     * transaction, see [com.telen.easylineup.domain.ports.TransactionRunner].
     *
     * @param strategy the strategy to save, already inserted
     * @throws IllegalArgumentException if [strategy] is a preset
     * @throws RuntimeException if the strategy was never inserted, if its hash is already used, or
     *   if its team doesn't exist
     */
    suspend fun updateStrategy(strategy: DefenseStrategy)

    /**
     * Deletes the archived strategies no lineup uses any more, never a preset.
     *
     * @return how many strategies were deleted
     */
    suspend fun deleteOrphanStrategies(): Int
}
