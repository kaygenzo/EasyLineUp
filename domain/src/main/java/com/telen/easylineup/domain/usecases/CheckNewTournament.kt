/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.model.hasDateWindow
import com.telen.easylineup.domain.model.withName
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import com.telen.easylineup.domain.usecases.exceptions.AlreadyExistingTournamentException
import com.telen.easylineup.domain.usecases.exceptions.TournamentEndBeforeStartException
import com.telen.easylineup.domain.usecases.exceptions.TournamentNameEmptyException
import kotlinx.coroutines.withContext

/**
 * Checks a tournament about to be created, without writing it: its name, trimmed, must not be
 * blank nor already taken by one of the current team's tournaments (another team's of the same
 * name is another one), and when it has a date window its end must not be before its start.
 * Returns it as it would be saved: name trimmed, owned by the current team.
 */
class CheckNewTournament(
    private val repository: TournamentRepository,
    private val getTeam: GetTeam,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(tournament: Tournament): Result<Tournament> =
        runCatchingCancellable {
            withContext(dispatcherProvider.io()) {
                val name = tournament.name.trim()
                if (name.isEmpty()) {
                    throw TournamentNameEmptyException()
                }
                if (tournament.hasDateWindow() && tournament.endTime < tournament.startTime) {
                    throw TournamentEndBeforeStartException()
                }
                val team = getTeam().getOrThrow()
                if (repository.getTeamTournaments(team.id).withName(name) != null) {
                    throw AlreadyExistingTournamentException()
                }
                tournament.copy(name = name, teamId = team.id)
            }
        }
}
