/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.LineupRepository
import kotlinx.coroutines.withContext

class DeleteLineup(
    private val lineupDao: LineupRepository,
    private val deleteOrphanStrategies: DeleteOrphanStrategies,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(lineupId: Long?): Result<Unit> = runCatchingCancellable {
        withContext(dispatcherProvider.io()) {
            val id = requireNotNull(lineupId) { "Lineup id is null" }
            val lineup = lineupDao.getLineupById(id)
            lineupDao.deleteLineup(lineup)
            deleteOrphanStrategies().getOrThrow()
        }
    }
}
