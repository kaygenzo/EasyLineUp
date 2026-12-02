/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.ports.Clock
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.LineupRepository
import kotlinx.coroutines.withContext

/** Saves a lineup's own fields, stamping it as edited now. */
class UpdateLineup(
    private val lineupRepo: LineupRepository,
    private val clock: Clock,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(lineup: Lineup): Result<Unit> = runCatchingCancellable {
        withContext(dispatcherProvider.io()) {
            requireCompleteLineup(lineup)
            lineupRepo.updateLineup(lineup.copy(editedTimeInMillis = clock.nowMillis()))
        }
    }
}
