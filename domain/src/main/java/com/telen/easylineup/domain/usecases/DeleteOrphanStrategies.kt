/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.StrategyRepository
import kotlinx.coroutines.withContext

/**
 * A custom strategy still used by lineups is archived rather than deleted; once the last of
 * those lineups is deleted, nothing keeps it any more and it goes too. A strategy still active
 * stays even unused - it is usually created before the lineup using it - and a preset always
 * stays. Called after every deletion of lineups; the database also runs the same cleanup each
 * time it opens, for a deletion that cascaded from elsewhere. Returns how many were deleted.
 */
class DeleteOrphanStrategies(
    private val strategyRepository: StrategyRepository,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(): Result<Int> = runCatchingCancellable {
        withContext(dispatcherProvider.io()) {
            strategyRepository.deleteOrphanStrategies()
        }
    }
}
