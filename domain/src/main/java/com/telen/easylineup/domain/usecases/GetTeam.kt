/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.currentTeam
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.usecases.exceptions.NoCurrentTeamException
import kotlinx.coroutines.withContext

class GetTeam(
    private val dao: TeamRepository,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(): Result<Team> = runCatchingCancellable {
        withContext(dispatcherProvider.io()) {
            dao.getTeams().currentTeam() ?: throw NoCurrentTeamException()
        }
    }
}
