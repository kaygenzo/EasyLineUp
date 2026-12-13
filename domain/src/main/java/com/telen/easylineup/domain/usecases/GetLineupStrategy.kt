/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.StrategyRepository
import kotlinx.coroutines.withContext

/**
 * The strategy [Lineup.strategyId] points at. The database's foreign key guarantees it exists;
 * a lineup not saved yet with an unknown id still falls back to its preset, or the classic one.
 */
class GetLineupStrategy(
    private val strategyRepository: StrategyRepository,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(lineup: Lineup): Result<DefenseStrategy> =
        runCatchingCancellable {
            withContext(dispatcherProvider.io()) {
                strategyRepository.getStrategyById(lineup.strategyId)
                    ?: PresetStrategies.getById(lineup.strategyId)
                    ?: PresetStrategies.CLASSIC
            }
        }
}
