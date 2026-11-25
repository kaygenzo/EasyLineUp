/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.RosterPlayerStatus
import com.telen.easylineup.domain.model.pickedIds
import com.telen.easylineup.domain.ports.Clock
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.usecases.exceptions.LineupNameEmptyException
import com.telen.easylineup.domain.usecases.exceptions.TournamentNameEmptyException
import kotlinx.coroutines.withContext

class CreateLineup(
    private val lineupsDao: LineupRepository,
    private val getTeam: GetTeam,
    private val clock: Clock,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(lineup: Lineup, roster: List<RosterPlayerStatus>): Result<Lineup> =
        runCatchingCancellable {
            withContext(dispatcherProvider.io()) {
                if ("" == lineup.name.trim()) {
                    throw LineupNameEmptyException()
                }
                if (lineup.tournamentId <= 0) {
                    throw TournamentNameEmptyException()
                }

                // Everyone picked is the whole team, whoever joins it later included.
                val picked = if (roster.all { it.status }) null else roster.pickedIds()

                val team = getTeam().getOrThrow()
                val now = clock.nowMillis()
                val toInsert = lineup.copy(
                    roster = picked,
                    teamId = team.id,
                    createdTimeInMillis = now,
                    editedTimeInMillis = now
                )
                toInsert.copy(id = lineupsDao.insertLineup(toInsert))
            }
        }
}
