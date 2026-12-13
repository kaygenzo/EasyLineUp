/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.TransactionRunner
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import kotlinx.coroutines.withContext

/**
 * Deletes [Tournament] and its lineups. A tournament belongs to the team that created it, so this
 * touches the current team's data only: another team's tournament is refused, never deleted.
 */
class DeleteTournamentLineups(
    private val lineupDao: LineupRepository,
    private val tournamentDao: TournamentRepository,
    private val getTeam: GetTeam,
    private val transactionRunner: TransactionRunner,
    private val deleteOrphanStrategies: DeleteOrphanStrategies,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(tournament: Tournament): Result<Unit> = runCatchingCancellable {
        withContext(dispatcherProvider.io()) {
            val team = getTeam().getOrThrow()
            transactionRunner.inTransaction {
                require(tournament.teamId == team.id) { "Not a tournament of the current team" }
                lineupDao.deleteLineups(lineupDao.getLineupsForTournament(tournament.id, team.id))
                tournamentDao.deleteTournament(tournament)
                deleteOrphanStrategies().getOrThrow()
            }
        }
    }
}
