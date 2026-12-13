/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.ports.repository.StrategyRepository
import kotlinx.coroutines.flow.Flow

/**
 * Every strategy a lineup of team [teamId] can point at - presets, then the team's own, archived
 * ones included so lineups still using them show them. To pick one for a new lineup, filter with
 * [com.telen.easylineup.domain.model.availableFor]. A flow, so a strategy created while a form
 * is open shows up in it.
 */
class ObserveStrategies(private val strategyRepository: StrategyRepository) {
    operator fun invoke(teamId: Long): Flow<List<DefenseStrategy>> {
        return strategyRepository.observeStrategies(teamId)
    }
}
