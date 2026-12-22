/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports.repository

import com.telen.easylineup.domain.model.Player
import com.telen.easylineup.domain.model.PlayerWithPosition
import com.telen.easylineup.domain.model.ShirtNumberEntry
import kotlinx.coroutines.flow.Flow

/**
 * Stores the players of every team.
 */
interface PlayerRepository {
    /**
     * Inserts a player.
     *
     * @param player the player to insert; they get a new id if theirs is 0
     * @return the id of the inserted player
     * @throws RuntimeException if another player already has their id or hash, or if their team
     *   doesn't exist
     */
    suspend fun insertPlayer(player: Player): Long

    /**
     * Deletes a player, with their positions and shirt numbers in every lineup.
     *
     * @param player the player to delete, found by their id
     */
    suspend fun deletePlayer(player: Player)

    /**
     * Updates the saved player who has the same id; does nothing if there is none.
     *
     * @param player the player to save
     * @throws RuntimeException if another player already has their hash, or if their team doesn't
     *   exist
     */
    suspend fun updatePlayer(player: Player)

    /**
     * Updates the saved players who have the same ids, and counts them.
     *
     * @param players the players to save; those not saved yet are ignored
     * @return how many players were updated
     * @throws RuntimeException if another player already has one of their hashes, or if one of
     *   their teams doesn't exist
     */
    suspend fun updatePlayersWithRowCount(players: List<Player>): Int

    /**
     * Returns the player with the given hash.
     *
     * @param hash the identifier that follows the player across exports and devices
     * @return the player, or null if none has this hash
     */
    suspend fun getPlayerByHash(hash: String): Player?

    /**
     * Observes the player with the given id.
     *
     * @param playerId the id of the player
     * @return a flow of the player, emitting again on each change; a blank player, with id 0, when
     *   none has this id, for instance once deleted
     */
    fun observePlayerById(playerId: Long): Flow<Player>

    /**
     * Returns the player with the given id.
     *
     * @param playerId the id of the player
     * @return the player
     * @throws IllegalStateException if no player has this id
     */
    suspend fun getPlayerById(playerId: Long): Player

    /**
     * Returns the players of a team.
     *
     * @param teamId the id of the team
     * @return the players, empty if the team has none
     */
    suspend fun getPlayersByTeamId(teamId: Long): List<Player>

    /**
     * Returns the players of every team.
     *
     * @return all the players, empty if there is none
     */
    suspend fun getPlayers(): List<Player>

    /**
     * Observes the players of a team.
     *
     * @param teamId the id of the team
     * @return a flow of the team's players, emitting again on each change
     */
    fun observePlayers(teamId: Long): Flow<List<Player>>

    /**
     * Observes every player of a lineup's team, with their position in that lineup if they have
     * one.
     *
     * @param lineupId the id of the lineup
     * @return a flow of the players by id, emitting again on each change; those without a position
     *   have a [PlayerWithPosition.fieldPositionId] of 0
     */
    fun getTeamPlayersAndMaybePositions(lineupId: Long): Flow<List<PlayerWithPosition>>

    /**
     * Returns the lineups in which players had a position, for the players whose own shirt number
     * is the given one. The numbers changed for a single lineup are in
     * [PlayerNumberOverlayRepository.getShirtNumberFromNumberOverlays].
     *
     * @param teamId the id of the team
     * @param number the shirt number to look for
     * @return one entry per player and lineup, in no particular order
     */
    suspend fun getShirtNumberFromPlayers(teamId: Long, number: Int): List<ShirtNumberEntry>
}
