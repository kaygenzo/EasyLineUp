/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/**
 * The current team's tournaments, following the current team: switching team switches them, with
 * no team there are none. Another team's tournaments are never offered.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveTournaments(
    private val dao: TournamentRepository,
    private val observeCurrentTeam: ObserveCurrentTeam
) {
    operator fun invoke(): Flow<List<Tournament>> = observeCurrentTeam()
        .flatMapLatest { team ->
            team?.let { dao.observeTeamTournaments(it.id) } ?: flowOf(emptyList())
        }
}
