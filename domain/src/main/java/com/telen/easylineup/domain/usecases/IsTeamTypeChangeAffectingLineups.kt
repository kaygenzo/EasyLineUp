/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.LineupRepository
import kotlinx.coroutines.withContext

/**
 * Whether saving [team] changes the type of a team that already has lineups: those keep the
 * strategy and field of the type they were made for, so the user is warned first. A new team,
 * or a type left as [originalType], affects nothing.
 */
class IsTeamTypeChangeAffectingLineups(
    private val lineupRepository: LineupRepository,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(team: Team, originalType: Int?): Result<Boolean> =
        runCatchingCancellable {
            withContext(dispatcherProvider.io()) {
                team.id > 0 && originalType != null && team.type != originalType &&
                    lineupRepository.getLastLineup(team.id) != null
            }
        }
}
