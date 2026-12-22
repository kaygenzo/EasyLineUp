/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports.repository

import com.telen.easylineup.domain.model.Tournament
import kotlinx.coroutines.flow.Flow

/**
 * Stores the tournaments. They belong to a team: every lookup but [getTournaments] is scoped to
 * one.
 */
interface TournamentRepository {
    /**
     * Returns the tournaments of every team, for the operations on the whole database only.
     *
     * @return all the tournaments, the most recently created first
     */
    suspend fun getTournaments(): List<Tournament>

    /**
     * Returns the tournaments of a team.
     *
     * @param teamId the id of the team
     * @return the tournaments, the most recently created first
     */
    suspend fun getTeamTournaments(teamId: Long): List<Tournament>

    /**
     * Observes the tournaments of a team.
     *
     * @param teamId the id of the team
     * @return a flow of the tournaments, the most recently created first, emitting again on each
     *   change
     */
    fun observeTeamTournaments(teamId: Long): Flow<List<Tournament>>

    /**
     * Returns the tournament with the given hash in a team.
     *
     * @param teamId the id of the team
     * @param hash the identifier that follows the tournament across exports and devices
     * @return the tournament, or null if none has this hash
     */
    suspend fun getTournamentByHash(teamId: Long, hash: String): Tournament?

    /**
     * Inserts a tournament.
     *
     * @param tournament the tournament to insert; it gets a new id if its own is 0
     * @return the id of the inserted tournament
     * @throws RuntimeException if its id is already used, if its team already has a tournament with
     *   its name or hash, or if its team doesn't exist
     */
    suspend fun insertTournament(tournament: Tournament): Long

    /**
     * Updates the saved tournament that has the same id; does nothing if there is none.
     *
     * @param tournament the tournament to save
     * @throws RuntimeException if its team already has another tournament with its name or hash, or
     *   if its team doesn't exist
     */
    suspend fun updateTournament(tournament: Tournament)

    /**
     * Updates the saved tournaments that have the same ids, and counts them.
     *
     * @param tournaments the tournaments to save; those not saved yet are ignored
     * @return how many tournaments were updated
     * @throws RuntimeException if a team already has another tournament with the same name or hash,
     *   or if a team doesn't exist
     */
    suspend fun updateTournamentsWithRowCount(tournaments: List<Tournament>): Int

    /**
     * Deletes a tournament, with its lineups.
     *
     * @param tournament the tournament to delete, found by its id
     */
    suspend fun deleteTournament(tournament: Tournament)

    /**
     * Deletes tournaments, with their lineups.
     *
     * @param tournaments the tournaments to delete, found by their ids
     */
    suspend fun deleteTournaments(tournaments: List<Tournament>)
}
