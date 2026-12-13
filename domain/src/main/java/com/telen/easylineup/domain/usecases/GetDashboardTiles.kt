/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.DashboardTile
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.playedTheGame
import com.telen.easylineup.domain.model.tiles.LastLineupData
import com.telen.easylineup.domain.model.tiles.LastPlayerNumberResearchData
import com.telen.easylineup.domain.model.tiles.MostUsedPlayerData
import com.telen.easylineup.domain.model.tiles.TeamSizeData
import com.telen.easylineup.domain.model.tiles.TileData
import com.telen.easylineup.domain.model.tiles.TileType
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.StrategyRepository
import com.telen.easylineup.domain.ports.repository.TilesRepository
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import kotlinx.coroutines.withContext

/**
 * Resolves the current team's dashboard tiles, auto-provisioning the default set the first
 * time a team has none.
 */
class GetDashboardTiles(
    private val playerDao: PlayerRepository,
    private val lineupDao: LineupRepository,
    private val tilesRepo: TilesRepository,
    private val tournamentDao: TournamentRepository,
    private val strategyRepository: StrategyRepository,
    private val getTeam: GetTeam,
    private val createDashboardTiles: CreateDashboardTiles,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(): Result<List<DashboardTile>> = runCatchingCancellable {
        withContext(dispatcherProvider.io()) {
            val team = getTeam().getOrThrow()
            val tiles = tilesRepo.getTiles().ifEmpty {
                createDashboardTiles().getOrThrow()
                tilesRepo.getTiles()
            }
            tiles.fetchData(team)
        }
    }

    private suspend fun List<DashboardTile>.fetchData(team: Team): List<DashboardTile> {
        return mapNotNull { tile ->
            val data = when (tile.type) {
                TileType.TEAM_SIZE.type -> getTeamSize(team)
                TileType.MOST_USED_PLAYER.type -> getMostUsedPlayer(team)
                TileType.LAST_LINEUP.type -> getLastLineup(team)
                TileType.LAST_PLAYER_NUMBER.type -> getLastPlayerNumberResearch()
                else -> null
            }
            data?.let { tile.copy(data = it) }
        }
    }

    /** The player of [team] with the most games played; a tie goes to the first one added. */
    private suspend fun getMostUsedPlayer(team: Team): TileData? {
        val gamesByPlayer = lineupDao.getAllPlayerPositionsForTeam(team.id)
            .filter { playedTheGame(it.position, it.order) }
            .mapNotNull { it.playerId }
            .groupingBy { it }
            .eachCount()
        val (playerId, games) = gamesByPlayer.entries
            .minWithOrNull(compareByDescending<Map.Entry<Long, Int>> { it.value }.thenBy { it.key })
            ?.toPair() ?: return null
        val player = playerDao.getPlayerById(playerId)
        return MostUsedPlayerData(player.image, player.name, player.shirtNumber, games)
    }

    private suspend fun getTeamSize(team: Team): TileData {
        val players = playerDao.getPlayersByTeamId(team.id)
        return TeamSizeData(
            players.size,
            teamType = team.type,
            teamImage = team.image,
            teamName = team.name
        )
    }

    private suspend fun getLastLineup(team: Team): TileData? {
        val lineup = lineupDao.getLastLineup(team.id) ?: return null
        val strategy = strategyRepository.getStrategyById(lineup.strategyId)
            ?: PresetStrategies.CLASSIC
        val tournamentName = lineup.tournamentId.takeIf { it > 0 }?.let { tournamentId ->
            tournamentDao.getTeamTournaments(team.id).firstOrNull { it.id == tournamentId }?.name
        }
        return LastLineupData(
            lineup.id,
            lineup.name,
            strategy,
            lineup.extraHitters,
            lineup.eventTimeInMillis,
            tournamentName
        )
    }

    private fun getLastPlayerNumberResearch(): TileData {
        return LastPlayerNumberResearchData
    }
}
