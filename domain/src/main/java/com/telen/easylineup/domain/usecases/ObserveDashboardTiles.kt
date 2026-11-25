/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.DashboardTile
import com.telen.easylineup.domain.model.currentTeam
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * The current team's dashboard tiles, read again whenever its players, its lineups or the team
 * itself change, so a tile never shows a player or a lineup deleted on another screen. The flow
 * fails when there is no team to show.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveDashboardTiles(
    private val teamRepo: TeamRepository,
    private val playerRepo: PlayerRepository,
    private val lineupRepo: LineupRepository,
    private val getDashboardTiles: GetDashboardTiles
) {
    operator fun invoke(): Flow<List<DashboardTile>> = teamRepo.observeTeams()
        .map { teams -> teams.currentTeam() }
        .flatMapLatest { team ->
            if (team == null) {
                flowOf(Unit)
            } else {
                combine(
                    playerRepo.observePlayers(team.id),
                    // Lineups, tournaments and field positions alike.
                    lineupRepo.observeAllTournamentsWithLineups(team.id)
                ) { _, _ -> }
            }
        }
        .conflate()
        .map { getDashboardTiles().getOrThrow() }
        .distinctUntilChanged()
}
