/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.PlayerNumberOverlay
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.domain.model.Tournament
import com.telen.easylineup.domain.model.clashesWith
import com.telen.easylineup.domain.model.currentTeam
import com.telen.easylineup.domain.model.export.ExportBase
import com.telen.easylineup.domain.model.export.LineupExport
import com.telen.easylineup.domain.model.export.PlayerExport
import com.telen.easylineup.domain.model.export.PlayerNumberOverlayExport
import com.telen.easylineup.domain.model.export.PlayerPositionExport
import com.telen.easylineup.domain.model.export.StrategyExport
import com.telen.easylineup.domain.model.export.TeamExport
import com.telen.easylineup.domain.model.export.TournamentExport
import com.telen.easylineup.domain.model.matchTypes
import com.telen.easylineup.domain.model.normalizeLicenseNumber
import com.telen.easylineup.domain.model.onTheBenchIfUnknown
import com.telen.easylineup.domain.model.sharesBattingSlotWith
import com.telen.easylineup.domain.model.toDefenseStrategy
import com.telen.easylineup.domain.model.usableStrategyFor
import com.telen.easylineup.domain.model.withName
import com.telen.easylineup.domain.model.withoutLegacyBenchOrder
import com.telen.easylineup.domain.ports.DispatcherProvider
import com.telen.easylineup.domain.ports.TransactionRunner
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.domain.ports.repository.PlayerFieldPositionRepository
import com.telen.easylineup.domain.ports.repository.PlayerNumberOverlayRepository
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.domain.ports.repository.StrategyRepository
import com.telen.easylineup.domain.ports.repository.TeamRepository
import com.telen.easylineup.domain.ports.repository.TournamentRepository
import java.util.UUID
import kotlinx.coroutines.withContext

/**
 * How many rows of one entity type were inserted vs. updated by an import, and how many of the
 * file's were left out (only strategies can be: see [ImportData]).
 */
class ImportCounts {
    var inserted: Int = 0
        private set
    var updated: Int = 0
        private set
    var skipped: Int = 0
        private set

    fun recordInsert() {
        inserted++
    }

    fun recordUpdate() {
        updated++
    }

    fun recordSkip() {
        skipped++
    }
}

/**
 * @property teams
 * @property players
 * @property tournaments
 * @property lineups
 * @property playerPositions
 * @property playerNumberOverlays
 * @property strategies a team's own strategies; the predefined ones are never in a file
 */
class ImportResult(
    val teams: ImportCounts = ImportCounts(),
    val players: ImportCounts = ImportCounts(),
    val tournaments: ImportCounts = ImportCounts(),
    val lineups: ImportCounts = ImportCounts(),
    val playerPositions: ImportCounts = ImportCounts(),
    val playerNumberOverlays: ImportCounts = ImportCounts(),
    val strategies: ImportCounts = ImportCounts()
) {
    /**
     * How many of a team's own strategies the file holds, whatever became of them: one already
     * here, and left as it is, is neither inserted, updated nor skipped.
     */
    var strategiesInFile: Int = 0
        private set

    fun recordStrategyInFile() {
        strategiesInFile++
    }
}

class ImportData(
    private val teamDao: TeamRepository,
    private val playerDao: PlayerRepository,
    private val playerNumberOverlayDao: PlayerNumberOverlayRepository,
    private val tournamentDao: TournamentRepository,
    private val lineupDao: LineupRepository,
    private val playerFieldPositionsDao: PlayerFieldPositionRepository,
    private val strategyRepository: StrategyRepository,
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
                val retypedTeams = mutableListOf<Team>()
                val writtenStrategies = mutableListOf<WrittenStrategy>()

                exportBase.teams.forEach { teamExport ->
                    val team = processTeam(teamExport, result.teams, updateIfExists) {
                        retypedTeams += it
                    }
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

                    // before the lineups, which point at them by hash
                    teamExport.strategies.forEach { strategyExport ->
                        result.recordStrategyInFile()
                        processStrategy(
                            strategyExport,
                            team,
                            result.strategies,
                            updateIfExists
                        )?.let { writtenStrategies += it }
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
                                team,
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

                // after its lineups from the file, which already took a strategy it can use
                retypedTeams.forEach { fitLineupStrategiesTo(it) }
                keepOneCurrentTeam(importedTeams)
                // an overwritten or refitted lineup may have left an archived strategy unused
                strategyRepository.deleteOrphanStrategies()
                // counted only now: an archived one no lineup ended up on was just deleted
                writtenStrategies
                    .filter { strategyRepository.getStrategyById(it.id) != null }
                    .forEach {
                        if (it.inserted) {
                            result.strategies.recordInsert()
                        } else {
                            result.strategies.recordUpdate()
                        }
                    }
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

    /**
     * Inserts the file's team, or overwrites the one it has when asked. The app never changes
     * a team's type itself, but an overwrite can: [onRetyped] then receives it.
     */
    private suspend fun processTeam(
        teamExport: TeamExport,
        counts: ImportCounts,
        updateIfExists: Boolean,
        onRetyped: (Team) -> Unit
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
            if (updated.type != teamDb.type) {
                onRetyped(updated)
            }
            updated
        } else {
            teamDb
        }
    }

    /**
     * A team whose type changed keeps its lineups, but each one drawn with a strategy the new
     * type can't use moves to that type's default (see [usableStrategyFor]).
     */
    private suspend fun fitLineupStrategiesTo(team: Team) {
        val teamType = TeamType.getTypeById(team.type)
        val refitted = lineupDao.getLineups()
            .filter { it.teamId == team.id }
            .mapNotNull { lineup ->
                val current = strategyRepository.getStrategyById(lineup.strategyId)
                val usable = usableStrategyFor(teamType, team.id, current)
                lineup.takeIf { usable.id != lineup.strategyId }?.copy(strategyId = usable.id)
            }
        if (refitted.isNotEmpty()) {
            lineupDao.updateLineupsWithRowCount(refitted)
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
        team: Team,
        tournamentId: Long,
        players: Map<String, Long>,
        counts: ImportCounts,
        updateIfExists: Boolean
    ): Lineup {
        val newLineup = Lineup(
            0L,
            lineup.name,
            team.id,
            tournamentId,
            lineup.mode,
            resolveStrategyId(lineup, team),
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

    /** A strategy [processStrategy] wrote, counted once the import has cleaned up. */
    private class WrittenStrategy(val id: Long, val inserted: Boolean)

    /**
     * Adds a team's own strategy this device doesn't have, or, overwriting, brings back the
     * file's version of one it has, and returns it. Left out, and counted as such (the lineups
     * pointing at it then fall back as for an unknown hash, see [resolveStrategyId]): one the
     * team can't use (another match type than its type allows), one this version can't draw
     * (see [toDefenseStrategy]), and one whose hash is a predefined strategy's or another
     * team's - never touched.
     */
    private suspend fun processStrategy(
        strategyExport: StrategyExport,
        team: Team,
        counts: ImportCounts,
        updateIfExists: Boolean
    ): WrittenStrategy? {
        val strategy = strategyExport.toDefenseStrategy(team.id)
            ?.takeIf { it.matchType in TeamType.getTypeById(team.type).matchTypes() }
        val existing = strategy?.let { strategyRepository.getStrategyByHash(it.hash) }
        return when {
            strategy == null ||
                existing != null && (existing.isPreset || existing.teamId != team.id) -> {
                counts.recordSkip()
                null
            }
            existing == null ->
                WrittenStrategy(strategyRepository.insertStrategy(strategy), inserted = true)
            updateIfExists -> {
                strategyRepository.updateStrategy(strategy.copy(id = existing.id))
                WrittenStrategy(existing.id, inserted = false)
            }
            else -> null
        }
    }

    /**
     * The strategy a file's lineup points at, by hash. A file from before strategies were split
     * from match types has no hash, only the old `strategy` value; so does a lineup whose
     * strategy this device doesn't know - the old value, always written too, then stands for it.
     * Either one has to be usable by [team] (see [usableStrategyFor]): a hand-edited or
     * inconsistent file falls back to the team type's default rather than drawing the wrong
     * field.
     */
    private suspend fun resolveStrategyId(lineup: LineupExport, team: Team): Long {
        val byHash = lineup.strategyHash?.let { strategyRepository.getStrategyByHash(it) }
        return usableStrategyFor(
            TeamType.getTypeById(team.type),
            team.id,
            byHash,
            PresetStrategies.fromLegacy(lineup.strategy)
        ).id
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
