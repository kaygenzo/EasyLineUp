/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.RosterPlayerStatus
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.model.isUsableBy
import com.telen.easylineup.domain.model.toLineupRoster
import com.telen.easylineup.domain.ports.Clock
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.TransactionRunner
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.StrategyRepository
import kotlinx.coroutines.withContext

/**
 * Creates a lineup in the current team. Its tournament is either an existing one
 * ([Lineup.tournamentId]) or [newTournament], a tournament not saved yet: it is created along
 * with the lineup, in one transaction, so a tournament only ever exists once a lineup uses it -
 * a lineup creation abandoned or failing leaves no tournament behind. Its strategy must be one
 * the team can use: a match type of the team's type, and a preset or one of the team's own.
 */
class CreateLineup(
    private val lineupsDao: LineupRepository,
    private val strategyRepository: StrategyRepository,
    private val getTeam: GetTeam,
    private val saveTournament: SaveTournament,
    private val transactionRunner: TransactionRunner,
    private val clock: Clock,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(
        lineup: Lineup,
        roster: List<RosterPlayerStatus>,
        newTournament: Tournament? = null
    ): Result<Lineup> = runCatchingCancellable {
        withContext(dispatcherProvider.io()) {
            requireCompleteLineup(lineup, hasNewTournament = newTournament != null)

            val team = getTeam().getOrThrow()
            val strategy = strategyRepository.getStrategyById(lineup.strategyId)
            require(strategy?.isUsableBy(TeamType.getTypeById(team.type), team.id) == true) {
                "Strategy ${lineup.strategyId} can't be used by team ${team.id}"
            }
            transactionRunner.inTransaction {
                val tournamentId = newTournament
                    ?.let { saveTournament(it).getOrThrow().id }
                    ?: lineup.tournamentId
                val now = clock.nowMillis()
                val toInsert = lineup.copy(
                    tournamentId = tournamentId,
                    roster = roster.toLineupRoster(),
                    teamId = team.id,
                    createdTimeInMillis = now,
                    editedTimeInMillis = now
                )
                toInsert.copy(id = lineupsDao.insertLineup(toInsert))
            }
        }
    }
}
