/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.export.ExportBase
import com.telen.easylineup.domain.model.export.LineupExport
import com.telen.easylineup.domain.model.export.PlayerExport
import com.telen.easylineup.domain.model.export.PlayerNumberOverlayExport
import com.telen.easylineup.domain.model.export.PlayerPositionExport
import com.telen.easylineup.domain.model.export.TeamExport
import com.telen.easylineup.domain.model.export.TournamentExport
import com.telen.easylineup.domain.model.toLineupExport
import com.telen.easylineup.domain.model.toPlayerExport
import com.telen.easylineup.domain.model.toPlayerFieldPositionsExport
import com.telen.easylineup.domain.model.toPlayerNumberOverlayExport
import com.telen.easylineup.domain.model.toTeamExport
import com.telen.easylineup.domain.model.toStrategyExport
import com.telen.easylineup.domain.model.toTournamentExport
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.PlayerFieldPositionRepository
import com.telen.easylineup.domain.ports.repository.PlayerNumberOverlayRepository
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.StrategyRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Refreshes hashes for any record missing one, then builds the export payload. Writing that
 * payload to a file is an Android/UI concern handled by the caller (`SettingsViewModel`), not
 * by this UseCase.
 */
class ExportData(
    private val checkHashData: CheckHashData,
    private val teamDao: TeamRepository,
    private val playerDao: PlayerRepository,
    private val playerNumberOverlayDao: PlayerNumberOverlayRepository,
    private val tournamentDao: TournamentRepository,
    private val lineupDao: LineupRepository,
    private val playerFieldPositionsDao: PlayerFieldPositionRepository,
    private val strategyRepository: StrategyRepository,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(): Result<ExportBase> = runCatchingCancellable {
        withContext(dispatcherProvider.io()) {
            checkHashData().getOrThrow()

            val teams: MutableList<TeamExport> = mutableListOf()
            val root = ExportBase(teams)

            val allTeams = teamDao.getTeams()

            allTeams.forEach { team ->
                val tournamentsExport: MutableList<TournamentExport> = mutableListOf()
                val playersExport: MutableList<PlayerExport> = mutableListOf()
                // the team's own strategies in full, the presets every device has left out
                val strategiesExport = strategyRepository.observeStrategies(team.id).first()
                    .filter { !it.isPreset && it.teamId == team.id }
                    .map { it.toStrategyExport() }
                val teamExport = team.toTeamExport(playersExport, tournamentsExport)
                    .let {
                        it.copy(
                            image = it.image?.takeIf(String::isNotBlank),
                            strategies = strategiesExport
                        )
                    }
                teams.add(teamExport)

                val playersUuidMap: MutableMap<Long, String?> = mutableMapOf()

                playerDao.getPlayersByTeamId(team.id).forEach { player ->
                    val playerExport = player.toPlayerExport()
                        .let { it.copy(image = it.image?.takeIf(String::isNotBlank)) }

                    playersExport.add(playerExport)
                    playersUuidMap[player.id] = player.hash
                }

                // each team's own tournaments, those without any lineup too
                tournamentDao.getTeamTournaments(team.id).forEach { tournament ->
                    val lineupsExport: MutableList<LineupExport> = mutableListOf()
                    tournamentsExport.add(tournament.toTournamentExport(lineupsExport))

                    val lineups =
                        lineupDao.getLineupsForTournament(tournament.id, team.id)

                    lineups.forEach { lineup ->
                        val positionsExport: MutableList<PlayerPositionExport> = mutableListOf()
                        val playerNumberOverlays: MutableList<PlayerNumberOverlayExport> =
                            mutableListOf()
                        val roster = lineup.roster?.mapNotNull { playersUuidMap[it] }
                        val strategy = strategyRepository.getStrategyById(lineup.strategyId)
                            ?: PresetStrategies.CLASSIC
                        val lineupExport = lineup.toLineupExport(
                            strategy,
                            positionsExport,
                            playerNumberOverlays,
                            roster
                        )
                        lineupsExport.add(lineupExport)

                        playerFieldPositionsDao.getAllPlayerFieldPositionsForLineup(lineup.id)
                            .forEach {
                                val positionExport = it.toPlayerFieldPositionsExport(
                                    playersUuidMap[it.playerId]
                                )
                                positionsExport.add(positionExport)
                            }

                        playerNumberOverlayDao.getPlayersNumberOverlay(lineup.id).forEach {
                            val playerNumberExport = it.toPlayerNumberOverlayExport(
                                playersUuidMap[it.playerId]
                            )
                            playerNumberOverlays.add(playerNumberExport)
                        }
                    }
                }
            }

            root
        }
    }
}
