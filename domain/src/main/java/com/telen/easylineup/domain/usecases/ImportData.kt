/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.PlayerNumberOverlay
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.model.clashesWith
import com.telen.easylineup.domain.model.currentTeam
import com.telen.easylineup.domain.model.export.ExportBase
import com.telen.easylineup.domain.model.export.LineupExport
import com.telen.easylineup.domain.model.export.PlayerExport
import com.telen.easylineup.domain.model.export.PlayerNumberOverlayExport
import com.telen.easylineup.domain.model.export.PlayerPositionExport
import com.telen.easylineup.domain.model.export.TeamExport
import com.telen.easylineup.domain.model.export.TournamentExport
import com.telen.easylineup.domain.model.normalizeLicenseNumber
import com.telen.easylineup.domain.model.onTheBenchIfUnknown
import com.telen.easylineup.domain.model.sharesBattingSlotWith
import com.telen.easylineup.domain.model.withName
import com.telen.easylineup.domain.model.withoutLegacyBenchOrder
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.TransactionRunner
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.PlayerFieldPositionRepository
import com.telen.easylineup.domain.ports.repository.PlayerNumberOverlayRepository
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import java.util.UUID
import kotlinx.coroutines.withContext

/**
 * How many rows of one entity type were inserted vs. updated by an import.
 */
class ImportCounts {
    var inserted: Int = 0
        private set
    var updated: Int = 0
        private set

    fun recordInsert() {
        inserted++
    }

    fun recordUpdate() {
        updated++
    }
}

/**
 * @property teams
 * @property players
 * @property tournaments
 * @property lineups
 * @property playerPositions
 * @property playerNumberOverlays
 */
class ImportResult(
    val teams: ImportCounts = ImportCounts(),
    val players: ImportCounts = ImportCounts(),
    val tournaments: ImportCounts = ImportCounts(),
    val lineups: ImportCounts = ImportCounts(),
    val playerPositions: ImportCounts = ImportCounts(),
    val playerNumberOverlays: ImportCounts = ImportCounts()
)

class ImportData(
    private val teamDao: TeamRepository,
    private val playerDao: PlayerRepository,
    private val playerNumberOverlayDao: PlayerNumberOverlayRepository,
    private val tournamentDao: TournamentRepository,
    private val lineupDao: LineupRepository,
    private val playerFieldPositionsDao: PlayerFieldPositionRepository,
    private val transactionRunner: TransactionRunner,
    private val dispatcherProvider: DispatcherProvider
) {
    suspend operator fun invoke(
        exportBase: ExportBase,
        updateIfExists: Boolean
    ): Result<ImportResult> = runCatchingCancellable {
        withContext(dispatcherProvider.io()) {
            transactionRunner.inTransaction {
                val result = ImportResult()
                val importedTeams = mutableListOf<Pair<Team, Boolean>>()

                exportBase.teams.forEach { teamExport ->
                    val team = processTeam(teamExport, result.teams, updateIfExists)
                    importedTeams += team to teamExport.main

                    val playerIdMap: MutableMap<String, Long> = mutableMapOf()
                    teamExport.players.forEach { playerExport ->
                        val player = processPlayer(
                            playerExport,
                            team.id,
                            result.players,
                            updateIfExists
                        )
                        playerIdMap[player.hash ?: UUID.randomUUID().toString()] = player.id
                    }

                    teamExport.tournaments.forEach { tournamentExport ->
                        val tournament = processTournament(
                            tournamentExport,
                            team.id,
                            result.tournaments,
                            updateIfExists
                        )

                        tournamentExport.lineups.forEach { lineupExport ->
                            val lineup = processLineup(
                                lineupExport,
                                team.id,
                                tournament.id,
                                playerIdMap,
                                result.lineups,
                                updateIfExists
                            )

                            processPlayerFieldPositions(
                                lineupExport.playerPositions,
                                playerIdMap,
                                lineup.id,
                                result.playerPositions,
                                updateIfExists
                            )

                            processPlayerNumberOverlays(
                                lineupExport.playerNumberOverlays,
                                playerIdMap,
                                lineup.id,
                                result.playerNumberOverlays,
                                updateIfExists
                            )
                        }
                    }
                }

                keepOneCurrentTeam(importedTeams)
                result
            }
        }
    }

    /**
     * A file's `main` flag says which team was current on the device it was exported from, so it
     * never replaces the current team here: [processTeam] leaves it out. Only a device left with
     * no current team takes one from the file - the one it marks as current, else the first.
     */
    private suspend fun keepOneCurrentTeam(importedTeams: List<Pair<Team, Boolean>>) {
        if (teamDao.getTeams().any { it.main }) {
            return
        }
        val team = importedTeams.firstOrNull { (_, wasMain) -> wasMain }?.first
            ?: importedTeams.firstOrNull()?.first
            ?: teamDao.getTeams().currentTeam()
            ?: return
        teamDao.updateTeam(team.copy(main = true))
    }

    private suspend fun processTeam(
        teamExport: TeamExport,
        counts: ImportCounts,
        updateIfExists: Boolean
    ): Team {
        val t = Team(
            id = 0L,
            name = teamExport.name,
            image = teamExport.image,
            type = teamExport.type,
            main = false,
            hash = teamExport.id,
            createdAt = teamExport.createdAt
        )

        val teamDb = teamDao.getTeamByHash(teamExport.id)
        return if (teamDb == null) {
            counts.recordInsert()
            t.copy(id = teamDao.insertTeam(t))
        } else if (updateIfExists) {
            counts.recordUpdate()
            val updated = t.copy(id = teamDb.id, main = teamDb.main)
            teamDao.updateTeam(updated)
            updated
        } else {
            teamDb
        }
    }

    private suspend fun processPlayer(
        playerExport: PlayerExport,
        teamId: Long,
        counts: ImportCounts,
        updateIfExists: Boolean
    ): Player {
        val licenseNumber = normalizeLicenseNumber(playerExport.licenseNumber)

        val p = Player(
            id = 0L,
            teamId = teamId,
            name = playerExport.name,
            shirtNumber = playerExport.shirtNumber,
            licenseNumber = licenseNumber,
            image = playerExport.image,
            positions = playerExport.positions,
            pitching = playerExport.pitching,
            batting = playerExport.batting,
            email = playerExport.email,
            phone = playerExport.phone,
            sex = playerExport.sex,
            hash = playerExport.id
        )

        val playerDb = playerDao.getPlayerByHash(playerExport.id)
        return if (playerDb == null) {
            counts.recordInsert()
            p.copy(id = playerDao.insertPlayer(p))
        } else if (updateIfExists) {
            counts.recordUpdate()
            val updated = p.copy(id = playerDb.id)
            playerDao.updatePlayer(updated)
            updated
        } else {
            playerDb
        }
    }

    /**
     * A tournament is its team's own: it is looked up in [teamId]'s tournaments only, so a file
     * listing the same tournament under two teams (as older versions shared them) gives each
     * team its own copy.
     */
    private suspend fun processTournament(
        export: TournamentExport,
        teamId: Long,
        counts: ImportCounts,
        updateIfExists: Boolean
    ): Tournament {
        val t = Tournament(
            0L, export.name, export.createdAt, export.startTime, export.endTime,
            export.address, export.id, teamId
        )

        // Tournament names are unique within a team: one exported from another device under a
        // name this team already uses here is the same tournament, not a second one.
        val sameName = tournamentDao.getTeamTournaments(teamId).withName(export.name)
        val tournamentDb = tournamentDao.getTournamentByHash(teamId, export.id) ?: sameName
        return if (tournamentDb == null) {
            counts.recordInsert()
            t.copy(id = tournamentDao.insertTournament(t))
        } else if (updateIfExists) {
            counts.recordUpdate()
            // A rename in the file to a name another tournament of the team already has here
            // keeps the local name instead: renaming would break the uniqueness of the names.
            val nameTaken = sameName != null && sameName.id != tournamentDb.id
            val updated = t.copy(
                id = tournamentDb.id,
                name = if (nameTaken) tournamentDb.name else t.name
            )
            tournamentDao.updateTournament(updated)
            updated
        } else {
            tournamentDb
        }
    }

    private suspend fun processLineup(
        lineup: LineupExport,
        teamId: Long,
        tournamentId: Long,
        players: Map<String, Long>,
        counts: ImportCounts,
        updateIfExists: Boolean
    ): Lineup {
        val newLineup = Lineup(
            0L,
            lineup.name,
            teamId,
            tournamentId,
            lineup.mode,
            lineup.strategy,
            lineup.extraHitters,
            lineup.eventTime,
            lineup.createdAt,
            lineup.editedAt,
            lineup.roster?.mapNotNull { players[it] }?.toSet(),
            lineup.id
        )

        val lineupDb = lineupDao.getLineupByHash(lineup.id)
        return if (lineupDb == null) {
            counts.recordInsert()
            newLineup.copy(id = lineupDao.insertLineup(newLineup))
        } else if (updateIfExists) {
            counts.recordUpdate()
            val updated = newLineup.copy(id = lineupDb.id)
            lineupDao.updateLineup(updated)
            updated
        } else {
            lineupDb
        }
    }

    /**
     * Writes a lineup's positions, and keeps the lineup playable: a position of the file and one
     * of this device can't both stay when they put a player in two places, or two players in
     * one. Overwriting, the file's stays and this device's goes; otherwise it is the other way
     * round. A file that clashes with itself keeps its first.
     */
    private suspend fun processPlayerFieldPositions(
        exports: List<PlayerPositionExport>,
        players: Map<String, Long>,
        lineupId: Long,
        counts: ImportCounts,
        updateIfExists: Boolean
    ) {
        val imported = exports
            .map { export ->
                PlayerFieldPosition(
                    0L, players[export.playerId] ?: 0L, lineupId,
                    export.position, export.x, export.y, export.order, export.flags, export.id
                ).onTheBenchIfUnknown().withoutLegacyBenchOrder()
            }
            .fold(emptyList<PlayerFieldPosition>()) { kept, position ->
                if (kept.any { it.clashesWith(position) }) kept else kept + position
            }
        val importedHashes = imported.map { it.hash }.toSet()
        val onlyHere = playerFieldPositionsDao.getAllPlayerFieldPositionsForLineup(lineupId)
            .filter { it.hash !in importedHashes }

        if (updateIfExists) {
            val replaced = onlyHere.filter { local ->
                imported.any { it.clashesWith(local) || it.sharesBattingSlotWith(local) }
            }
            if (replaced.isNotEmpty()) {
                playerFieldPositionsDao.deletePositions(replaced)
            }
        }
        imported.forEach { position ->
            val positionDb =
                playerFieldPositionsDao.getPlayerFieldPositionByHash(position.hash.orEmpty())
            if (positionDb != null) {
                if (updateIfExists) {
                    counts.recordUpdate()
                    playerFieldPositionsDao.updatePlayerFieldPosition(
                        position.copy(id = positionDb.id)
                    )
                }
            } else if (updateIfExists || onlyHere.none {
                    it.clashesWith(position) || it.sharesBattingSlotWith(position)
                }
            ) {
                counts.recordInsert()
                playerFieldPositionsDao.insertPlayerFieldPosition(position)
            }
        }
    }

    /** The same check for the per-lineup shirt numbers: a player has one per lineup. */
    private suspend fun processPlayerNumberOverlays(
        exports: List<PlayerNumberOverlayExport>,
        players: Map<String, Long>,
        lineupId: Long,
        counts: ImportCounts,
        updateIfExists: Boolean
    ) {
        val imported = exports
            .map { export ->
                PlayerNumberOverlay(
                    0L, lineupId, players[export.playerId] ?: 0L, export.number, export.id
                )
            }
            .distinctBy { it.playerId }
        val importedHashes = imported.map { it.hash }.toSet()
        val importedPlayers = imported.map { it.playerId }.toSet()
        val onlyHere = playerNumberOverlayDao.getPlayersNumberOverlay(lineupId)
            .filter { it.hash !in importedHashes && it.playerId in importedPlayers }
        val playersOnlyHere = onlyHere.map { it.playerId }.toSet()

        if (updateIfExists && onlyHere.isNotEmpty()) {
            playerNumberOverlayDao.deletePlayerNumberOverlays(onlyHere)
        }
        imported.forEach { overlay ->
            val overlayDb =
                playerNumberOverlayDao.getPlayerNumberOverlayByHash(overlay.hash.orEmpty())
            if (overlayDb != null) {
                if (updateIfExists) {
                    counts.recordUpdate()
                    playerNumberOverlayDao.updatePlayerNumberOverlay(
                        overlay.copy(id = overlayDb.id)
                    )
                }
            } else if (updateIfExists || overlay.playerId !in playersOnlyHere) {
                counts.recordInsert()
                playerNumberOverlayDao.insertPlayerNumberOverlay(overlay)
            }
        }
    }
}
