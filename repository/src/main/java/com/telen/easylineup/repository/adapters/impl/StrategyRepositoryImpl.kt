/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.repository.adapters.impl

import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.ports.repository.StrategyRepository
import com.telen.easylineup.repository.dao.StrategyDao
import com.telen.easylineup.repository.model.RoomStrategy
import com.telen.easylineup.repository.model.RoomStrategyPosition
import com.telen.easylineup.repository.model.toDomain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class StrategyRepositoryImpl(private val strategyDao: StrategyDao) : StrategyRepository {
    override fun observeStrategies(teamId: Long): Flow<List<DefenseStrategy>> {
        return strategyDao.observeStrategies(teamId).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getStrategyById(id: Long): DefenseStrategy? {
        return strategyDao.getStrategyById(id)?.toDomain()
    }

    override suspend fun getStrategyByHash(hash: String): DefenseStrategy? {
        return strategyDao.getStrategyByHash(hash)?.toDomain()
    }

    // Callers run these in their own transaction (see TransactionRunner): a strategy is never
    // left without its positions.
    override suspend fun insertStrategy(strategy: DefenseStrategy): Long {
        require(!strategy.isPreset) { "Presets come from PresetStrategySync only" }
        val id = strategyDao.insertStrategy(strategy.toRoom().copy(id = 0L))
        strategyDao.insertStrategyPositions(strategy.toRoomPositions(id))
        return id
    }

    override suspend fun updateStrategy(strategy: DefenseStrategy) {
        require(!strategy.isPreset) { "Presets come from PresetStrategySync only" }
        strategyDao.updateStrategy(strategy.toRoom())
        strategyDao.deleteStrategyPositions(strategy.id)
        strategyDao.insertStrategyPositions(strategy.toRoomPositions(strategy.id))
    }

    override suspend fun deleteOrphanStrategies(): Int {
        return strategyDao.deleteOrphanStrategies()
    }
}

private fun DefenseStrategy.toRoom() = RoomStrategy(
    id = id,
    hash = hash,
    teamId = teamId,
    matchType = matchType.id,
    presetKey = preset?.key,
    name = name,
    archived = archived
)

private fun DefenseStrategy.toRoomPositions(strategyId: Long) =
    strategyPositions.mapIndexed { index, it ->
        RoomStrategyPosition(
            strategyId = strategyId,
            position = it.position.id,
            sortOrder = index,
            x = it.coordinate.x,
            y = it.coordinate.y
        )
    }
