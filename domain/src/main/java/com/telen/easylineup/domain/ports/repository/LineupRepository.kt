/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports.repository

import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.model.PlayerInLineup
import com.telen.easylineup.domain.model.TournamentWithLineup
import kotlinx.coroutines.flow.Flow

/**
 * Stores the lineups and the players picked for each.
 */
interface LineupRepository {
    /**
     * Inserts a lineup and its roster.
     *
     * @param lineup the lineup to insert; it gets a new id if its own is 0, and the players of its
     *   roster who no longer exist are left out
     * @return the id of the inserted lineup
     * @throws RuntimeException if its id or hash is already used, or if its team, tournament or
     *   strategy doesn't exist
     */
    suspend fun insertLineup(lineup: Lineup): Long

    /**
     * Updates the saved lineup that has the same id, and its roster.
     *
     * @param lineup the lineup to save; the players of its roster who no longer exist are left out
     * @throws RuntimeException if its hash is already used, or if its team, tournament or strategy
     *   doesn't exist
     */
    suspend fun updateLineup(lineup: Lineup)

    /**
     * Updates the saved lineups that have the same ids, and counts them. The players picked for
     * each are left as they are.
     *
     * @param lineups the lineups to save; those not saved yet are ignored
     * @return how many lineups were updated
     * @throws RuntimeException if a hash is already used, or if a team, tournament or strategy
     *   doesn't exist
     */
    suspend fun updateLineupsWithRowCount(lineups: List<Lineup>): Int

    /**
     * Deletes a lineup, with its positions, roster and number overlays.
     *
     * @param lineup the lineup to delete, found by its id
     */
    suspend fun deleteLineup(lineup: Lineup)

    /**
     * Deletes lineups, with their positions, rosters and number overlays.
     *
     * @param lineups the lineups to delete, found by their ids
     */
    suspend fun deleteLineups(lineups: List<Lineup>)

    /**
     * Returns the lineups of every team.
     *
     * @return all the lineups, empty if there is none
     */
    suspend fun getLineups(): List<Lineup>

    /**
     * Observes the lineup with the given id.
     *
     * @param lineupId the id of the lineup
     * @return a flow of the lineup, emitting again on each change; a blank lineup, with id 0, when
     *   none has this id, for instance once deleted
     */
    fun observeLineupById(lineupId: Long): Flow<Lineup>

    /**
     * Returns the lineup with the given hash.
     *
     * @param hash the identifier that follows the lineup across exports and devices
     * @return the lineup, or null if none has this hash
     */
    suspend fun getLineupByHash(hash: String): Lineup?

    /**
     * Returns the lineup with the given id.
     *
     * @param lineupId the id of the lineup
     * @return the lineup
     * @throws IllegalStateException if no lineup has this id
     */
    suspend fun getLineupById(lineupId: Long): Lineup

    /**
     * Returns the lineups of a team in a tournament.
     *
     * @param tournamentId the id of the tournament
     * @param teamId the id of the team
     * @return the lineups, empty if there is none
     */
    suspend fun getLineupsForTournament(tournamentId: Long, teamId: Long): List<Lineup>

    /**
     * Returns the lineup of a team that was edited last.
     *
     * @param teamId the id of the team
     * @return the lineup, or null if the team has none
     */
    suspend fun getLastLineup(teamId: Long): Lineup?

    /**
     * Observes the tournaments of a team, with their lineups and the positions in each.
     *
     * @param teamId the id of the team
     * @return a flow of one entry per position, the most recently created tournament first,
     *   emitting again on each change; a lineup without positions, or a tournament without lineups,
     *   has a single entry whose missing ids are 0
     */
    fun observeAllTournamentsWithLineups(teamId: Long): Flow<List<TournamentWithLineup>>

    /**
     * Returns the position of every player in the lineups of a tournament.
     *
     * @param tournamentId the id of the tournament
     * @param teamId the id of the team
     * @return one entry per player and lineup; a lineup without positions has a single entry,
     *   without a player
     */
    suspend fun getAllPlayerPositionsForTournament(
        tournamentId: Long,
        teamId: Long
    ): List<PlayerInLineup>

    /**
     * Returns the position of every player in the lineups of a team.
     *
     * @param teamId the id of the team
     * @return one entry per player and lineup, empty if there is none
     */
    suspend fun getAllPlayerPositionsForTeam(teamId: Long): List<PlayerInLineup>
}
