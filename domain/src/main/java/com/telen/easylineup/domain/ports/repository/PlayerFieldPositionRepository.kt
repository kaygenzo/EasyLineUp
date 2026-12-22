/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports.repository

import com.telen.easylineup.domain.model.PlayerFieldPosition
import com.telen.easylineup.domain.model.PlayerWithPosition
import com.telen.easylineup.domain.model.PositionWithLineup

/**
 * Stores the players' positions in the lineups: where each one plays, and when they bat.
 */
interface PlayerFieldPositionRepository {
    /**
     * Inserts positions.
     *
     * @param fieldPositions the positions to insert; each gets a new id if its own is 0
     * @throws RuntimeException if an id or hash is already used, or if a player or lineup doesn't
     *   exist
     */
    suspend fun insertPlayerFieldPositions(fieldPositions: List<PlayerFieldPosition>)

    /**
     * Updates the saved positions that have the same ids.
     *
     * @param fieldPositions the positions to save; those not saved yet are ignored
     * @throws RuntimeException if a hash is already used, or if a player or lineup doesn't exist
     */
    suspend fun updatePlayerFieldPositions(fieldPositions: List<PlayerFieldPosition>)

    /**
     * Updates the saved positions that have the same ids, and counts them.
     *
     * @param fieldPositions the positions to save; those not saved yet are ignored
     * @return how many positions were updated
     * @throws RuntimeException if a hash is already used, or if a player or lineup doesn't exist
     */
    suspend fun updatePlayerFieldPositionsWithRowCount(
        fieldPositions: List<PlayerFieldPosition>
    ): Int

    /**
     * Deletes a position.
     *
     * @param position the position to delete, found by its id
     */
    suspend fun deletePosition(position: PlayerFieldPosition)

    /**
     * Deletes positions.
     *
     * @param position the positions to delete, found by their ids
     */
    suspend fun deletePositions(position: List<PlayerFieldPosition>)

    /**
     * Updates the saved position that has the same id; does nothing if there is none.
     *
     * @param fieldPosition the position to save
     * @throws RuntimeException if its hash is already used, or if its player or lineup doesn't
     *   exist
     */
    suspend fun updatePlayerFieldPosition(fieldPosition: PlayerFieldPosition)

    /**
     * Inserts a position.
     *
     * @param fieldPosition the position to insert; it gets a new id if its own is 0
     * @return the id of the inserted position
     * @throws RuntimeException if its id or hash is already used, or if its player or lineup
     *   doesn't exist
     */
    suspend fun insertPlayerFieldPosition(fieldPosition: PlayerFieldPosition): Long

    /**
     * Returns the position with the given hash.
     *
     * @param hash the identifier that follows the position across exports and devices
     * @return the position, or null if none has this hash
     */
    suspend fun getPlayerFieldPositionByHash(hash: String): PlayerFieldPosition?

    /**
     * Returns the positions of every lineup.
     *
     * @return all the positions, empty if there is none
     */
    suspend fun getPlayerFieldPositions(): List<PlayerFieldPosition>

    /**
     * Returns the position with the given id.
     *
     * @param positionId the id of the position
     * @return the position
     * @throws IllegalStateException if no position has this id
     */
    suspend fun getPlayerFieldPosition(positionId: Long): PlayerFieldPosition

    /**
     * Returns the positions of a lineup.
     *
     * @param lineupId the id of the lineup
     * @return the positions, empty if the lineup has none
     */
    suspend fun getAllPlayerFieldPositionsForLineup(lineupId: Long): List<PlayerFieldPosition>

    /**
     * Returns the players who have a position in a lineup, along with that position.
     *
     * @param lineupId the id of the lineup
     * @return the players in batting order, those who don't bat (order 0) first
     */
    suspend fun getAllPlayersWithPositionsForLineup(lineupId: Long): List<PlayerWithPosition>

    /**
     * Returns the position of a player in a lineup.
     *
     * @param lineupId the id of the lineup
     * @param playerId the id of the player
     * @return the position, or null if the player has none in this lineup
     */
    suspend fun getPlayerPositionFor(lineupId: Long, playerId: Long): PlayerFieldPosition?

    /**
     * Returns the positions of a player in every lineup.
     *
     * @param playerId the id of the player
     * @return the positions with the names of their lineup and tournament, the most recently edited
     *   lineup first
     */
    suspend fun getAllPositionsForPlayer(playerId: Long): List<PositionWithLineup>
}
