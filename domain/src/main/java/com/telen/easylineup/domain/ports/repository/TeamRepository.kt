/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports.repository

import com.telen.easylineup.domain.model.Team
import kotlinx.coroutines.flow.Flow

/**
 * Stores the teams.
 */
interface TeamRepository {
    /**
     * Inserts a team.
     *
     * @param team the team to insert; it gets a new id if its own is 0
     * @return the id of the inserted team
     * @throws RuntimeException if another team already has its id or hash
     */
    suspend fun insertTeam(team: Team): Long

    /**
     * Deletes a team, with its players, tournaments, lineups and strategies.
     *
     * @param team the team to delete, found by its id
     */
    suspend fun deleteTeam(team: Team)

    /**
     * Deletes teams, with their players, tournaments, lineups and strategies.
     *
     * @param teams the teams to delete, found by their ids
     */
    suspend fun deleteTeams(teams: List<Team>)

    /**
     * Updates the saved team that has the same id; does nothing if there is none.
     *
     * @param team the team to save
     * @throws RuntimeException if another team already has its hash
     */
    suspend fun updateTeam(team: Team)

    /**
     * Updates the saved teams that have the same ids.
     *
     * @param teams the teams to save; those not saved yet are ignored
     * @throws RuntimeException if another team already has one of their hashes
     */
    suspend fun updateTeams(teams: List<Team>)

    /**
     * Updates the saved teams that have the same ids, and counts them.
     *
     * @param teams the teams to save; those not saved yet are ignored
     * @return how many teams were updated
     * @throws RuntimeException if another team already has one of their hashes
     */
    suspend fun updateTeamsWithRowCount(teams: List<Team>): Int

    /**
     * Returns the team with the given id.
     *
     * @param teamId the id of the team
     * @return the team
     * @throws IllegalStateException if no team has this id
     */
    suspend fun getTeamById(teamId: Long): Team

    /**
     * Returns the team with the given hash.
     *
     * @param hash the identifier that follows the team across exports and devices
     * @return the team, or null if none has this hash
     */
    suspend fun getTeamByHash(hash: String): Team?

    /**
     * Observes every team.
     *
     * @return a flow of all the teams, emitting again on each change
     */
    fun observeTeams(): Flow<List<Team>>

    /**
     * Returns every team.
     *
     * @return all the teams, empty if there is none
     */
    suspend fun getTeams(): List<Team>
}
