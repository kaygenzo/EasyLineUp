/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports.repository

import com.telen.easylineup.domain.model.Tournament
import kotlinx.coroutines.flow.Flow

/** Tournaments belong to a team: every lookup but [getTournaments] is scoped to one. */
interface TournamentRepository {
    /** Every team's tournaments, for the operations on the whole database only. */
    suspend fun getTournaments(): List<Tournament>
    suspend fun getTeamTournaments(teamId: Long): List<Tournament>
    fun observeTeamTournaments(teamId: Long): Flow<List<Tournament>>
    suspend fun getTournamentByHash(teamId: Long, hash: String): Tournament?
    suspend fun insertTournament(tournament: Tournament): Long
    suspend fun updateTournament(tournament: Tournament)
    suspend fun updateTournamentsWithRowCount(tournaments: List<Tournament>): Int
    suspend fun deleteTournament(tournament: Tournament)
    suspend fun deleteTournaments(tournaments: List<Tournament>)
}
