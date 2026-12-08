/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.ports.Clock
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import kotlinx.coroutines.withContext

/**
 * Creates a tournament for the current team, once [CheckNewTournament] accepts it (a unique
 * index backs its name check up in the database).
 */
class SaveTournament(
    private val repository: TournamentRepository,
    private val checkNewTournament: CheckNewTournament,
    private val clock: Clock,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(
        tournament: Tournament
    ): Result<Tournament> = runCatchingCancellable {
        val checked = checkNewTournament(tournament).getOrThrow()
        withContext(dispatcherProvider.io()) {
            val withCreatedAt = checked.copy(createdAt = clock.nowMillis())
            withCreatedAt.copy(id = repository.insertTournament(withCreatedAt))
        }
    }
}
