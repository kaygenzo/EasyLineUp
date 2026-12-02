/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.repository.adapters.impl

import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.PlayerInLineup
import com.telen.easylineup.domain.model.TournamentWithLineup
import com.telen.easylineup.domain.ports.repository.LineupRepository
import com.telen.easylineup.repository.dao.LineupDao
import com.telen.easylineup.repository.model.toDomain
import com.telen.easylineup.repository.model.toNewRoom
import com.telen.easylineup.repository.model.toRoom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import timber.log.Timber

internal class LineupRepositoryImpl(private val lineupDao: LineupDao) : LineupRepository {
    init {
        Timber.i("LineupRepositoryImpl.init")
    }

    override suspend fun insertLineup(lineup: Lineup): Long {
        return lineupDao.insertLineup(lineup.toNewRoom(), lineup.roster.orEmpty())
    }

    override suspend fun updateLineup(lineup: Lineup) {
        lineupDao.updateLineup(lineup.toRoom(), lineup.roster.orEmpty())
    }

    /** The lineups' own fields only: their rosters stay as they are. */
    override suspend fun updateLineupsWithRowCount(lineups: List<Lineup>): Int {
        return lineupDao.updateLineupsWithRowCount(lineups.map { it.toRoom() })
    }

    override suspend fun deleteLineup(lineup: Lineup) {
        lineupDao.deleteLineup(lineup.toRoom())
    }

    override suspend fun deleteLineups(lineups: List<Lineup>) {
        lineupDao.deleteLineups(lineups.map { it.toRoom() })
    }

    override suspend fun getLineups(): List<Lineup> {
        return lineupDao.getLineups().map { it.toDomain() }
    }

    override fun observeLineupById(lineupId: Long): Flow<Lineup> {
        return lineupDao.observeLineupById(lineupId).map {
            it.firstOrNull()?.toDomain() ?: Lineup()
        }
    }

    override suspend fun getLineupByHash(hash: String): Lineup? {
        return lineupDao.getLineupByHash(hash)?.toDomain()
    }

    override suspend fun getLineupById(lineupId: Long): Lineup {
        return lineupDao.getLineupById(lineupId).toDomain()
    }

    override suspend fun getLineupsForTournament(tournamentId: Long, teamId: Long): List<Lineup> {
        return lineupDao.getLineupsForTournament(tournamentId, teamId)
            .map { it.toDomain() }
    }

    override suspend fun hasLineupsForTournament(tournamentId: Long): Boolean {
        return lineupDao.hasLineupsForTournament(tournamentId)
    }

    override suspend fun getLastLineup(teamId: Long): Lineup? {
        return lineupDao.getLastLineup(teamId)?.toDomain()
    }

    override fun observeAllTournamentsWithLineups(teamId: Long): Flow<List<TournamentWithLineup>> {
        return lineupDao.observeAllTournamentsWithLineups(teamId)
            .map { rows -> rows.map { it.toDomain() } }
    }

    override suspend fun getAllPlayerPositionsForTournament(
        tournamentId: Long,
        teamId: Long
    ): List<PlayerInLineup> {
        return lineupDao.getAllPlayerPositionsForTournament(tournamentId, teamId).map {
            it.toDomain()
        }
    }

    override suspend fun getAllPlayerPositionsForTeam(teamId: Long): List<PlayerInLineup> {
        return lineupDao.getAllPlayerPositionsForTeam(teamId).map { it.toDomain() }
    }
}
