/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.ports.repository.StrategyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * The `strategies` table in memory: the presets, plus any custom strategy a test adds. Orphans are
 * the archived custom strategies none of [usedStrategyIds] points at, as the real query has it.
 */
internal class FakeStrategyRepository(
    custom: List<DefenseStrategy> = emptyList(),
    var usedStrategyIds: Set<Long> = emptySet()
) : StrategyRepository {
    val strategies = MutableStateFlow(PresetStrategies.all + custom)
    var deleteOrphanCalls = 0
        private set

    override fun observeStrategies(teamId: Long): Flow<List<DefenseStrategy>> {
        return strategies.map { all -> all.filter { it.teamId == null || it.teamId == teamId } }
    }

    override suspend fun getStrategyById(id: Long): DefenseStrategy? {
        return strategies.value.firstOrNull { it.id == id }
    }

    override suspend fun getStrategyByHash(hash: String): DefenseStrategy? {
        return strategies.value.firstOrNull { it.hash == hash }
    }

    override suspend fun insertStrategy(strategy: DefenseStrategy): Long {
        val id = maxOf(
            PresetStrategies.FIRST_CUSTOM_ID,
            strategies.value.maxOf { it.id }
        ) + 1
        strategies.value = strategies.value + strategy.copy(id = id)
        return id
    }

    override suspend fun updateStrategy(strategy: DefenseStrategy) {
        strategies.value = strategies.value.map { if (it.id == strategy.id) strategy else it }
    }

    override suspend fun deleteOrphanStrategies(): Int {
        deleteOrphanCalls++
        val orphans = strategies.value.filter {
            it.archived && !it.isPreset && it.id !in usedStrategyIds
        }
        strategies.value = strategies.value - orphans.toSet()
        return orphans.size
    }
}
