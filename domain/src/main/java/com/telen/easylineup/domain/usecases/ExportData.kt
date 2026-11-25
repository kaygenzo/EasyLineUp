/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.currentTeam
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
import com.telen.easylineup.domain.model.toTournamentExport
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.PlayerFieldPositionRepository
import com.telen.easylineup.domain.ports.repository.PlayerNumberOverlayRepository
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.ports.repository.TournamentRepository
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
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(): Result<ExportBase> = runCatchingCancellable {
        withContext(dispatcherProvider.io()) {
            checkHashData().getOrThrow()

            val teams: MutableList<TeamExport> = mutableListOf()
            val root = ExportBase(teams)

            val allTeams = teamDao.getTeams()
            val allTournaments = tournamentDao.getTournaments()
            // A tournament no team has a lineup in belongs to none of them: the current team's
            // part of the file holds it.
            val emptyTournamentsHolder = allTeams.currentTeam() ?: allTeams.firstOrNull()

            allTeams.forEach { team ->
                val tournamentsExport: MutableList<TournamentExport> = mutableListOf()
                val playersExport: MutableList<PlayerExport> = mutableListOf()
                val teamExport = team.toTeamExport(playersExport, tournamentsExport)
                    .let { it.copy(image = it.image?.takeIf(String::isNotBlank)) }
                teams.add(teamExport)

                val playersUuidMap: MutableMap<Long, String?> = mutableMapOf()

                playerDao.getPlayersByTeamId(team.id).forEach { player ->
                    val playerExport = player.toPlayerExport()
                        .let { it.copy(image = it.image?.takeIf(String::isNotBlank)) }

                    playersExport.add(playerExport)
                    playersUuidMap[player.id] = player.hash
                }

                allTournaments.forEach { tournament ->
                    val lineupsExport: MutableList<LineupExport> = mutableListOf()
                    val tournamentExport = tournament.toTournamentExport(lineupsExport)

                    val lineups =
                        lineupDao.getLineupsForTournament(tournament.id, team.id)
                    val heldHere = team.id == emptyTournamentsHolder?.id &&
                        !lineupDao.hasLineupsForTournament(tournament.id)
                    if (lineups.isNotEmpty() || heldHere) {
                        tournamentsExport.add(tournamentExport)
                    }

                    lineups.forEach { lineup ->
                        val positionsExport: MutableList<PlayerPositionExport> = mutableListOf()
                        val playerNumberOverlays: MutableList<PlayerNumberOverlayExport> =
                            mutableListOf()
                        val roster = rosterToUuid(playersUuidMap, lineup.roster)
                        val lineupExport = lineup.toLineupExport(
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

    private fun rosterToUuid(
        players: Map<Long, String?>,
        roaster: String?
    ): List<String>? {
        return roaster?.run {
            this.split(";")
                .filter { it.isNotBlank() && it.all { c -> c.isDigit() } }
                .map {
                    it.toLong()
                }
                .map { players[it] ?: "" }
                .filter { it.isNotEmpty() }
        }
    }
}
