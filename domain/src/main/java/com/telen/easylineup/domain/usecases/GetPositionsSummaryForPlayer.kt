/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.FieldPosition
import com.telen.easylineup.domain.model.PlayerPositionsSummary
import com.telen.easylineup.domain.model.countByStatisticsPosition
import com.telen.easylineup.domain.model.isSubstitute
import com.telen.easylineup.domain.model.playedTheGame
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.PlayerFieldPositionRepository
import kotlinx.coroutines.withContext

class GetPositionsSummaryForPlayer(
    private val dao: PlayerFieldPositionRepository,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(playerId: Long?): Result<PlayerPositionsSummary> =
        runCatchingCancellable {
            withContext(dispatcherProvider.io()) {
                val id = requireNotNull(playerId)
                val list = dao.getAllPositionsForPlayer(id)
                PlayerPositionsSummary(
                    gamesPlayed = list.count { playedTheGame(it.position, it.order) },
                    positionCounts = list
                        .mapNotNull { FieldPosition.getFieldPositionById(it.position) }
                        .filterNot { it.isSubstitute() }
                        .countByStatisticsPosition()
                )
            }
        }
}
