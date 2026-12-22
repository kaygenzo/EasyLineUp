/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports.repository

import com.telen.easylineup.domain.model.PlayerNumberOverlay
import com.telen.easylineup.domain.model.ShirtNumberEntry
import kotlinx.coroutines.flow.Flow

/**
 * Stores the number overlays: the shirt numbers players wear in a single lineup, in place of their
 * own.
 */
interface PlayerNumberOverlayRepository {
    /**
     * Observes the number overlays of a lineup.
     *
     * @param lineupId the id of the lineup
     * @return a flow of the overlays, emitting again on each change
     */
    fun observePlayersNumberOverlay(lineupId: Long): Flow<List<PlayerNumberOverlay>>

    /**
     * Returns the number overlays of a lineup.
     *
     * @param lineupId the id of the lineup
     * @return the overlays, empty if the lineup has none
     */
    suspend fun getPlayersNumberOverlay(lineupId: Long): List<PlayerNumberOverlay>

    /**
     * Deletes number overlays.
     *
     * @param overlays the overlays to delete, found by their ids
     */
    suspend fun deletePlayerNumberOverlays(overlays: List<PlayerNumberOverlay>)

    /**
     * Updates the saved number overlays that have the same ids.
     *
     * @param overlays the overlays to save; those not saved yet are ignored
     * @throws RuntimeException if a hash is already used, or if a player or lineup doesn't exist
     */
    suspend fun updatePlayerNumberOverlays(overlays: List<PlayerNumberOverlay>)

    /**
     * Updates the saved number overlay that has the same id; does nothing if there is none.
     *
     * @param overlay the overlay to save
     * @throws RuntimeException if its hash is already used, or if its player or lineup doesn't
     *   exist
     */
    suspend fun updatePlayerNumberOverlay(overlay: PlayerNumberOverlay)

    /**
     * Inserts number overlays.
     *
     * @param overlays the overlays to insert; each gets a new id if its own is 0
     * @throws RuntimeException if an id or hash is already used, or if a player or lineup doesn't
     *   exist
     */
    suspend fun insertPlayerNumberOverlays(overlays: List<PlayerNumberOverlay>)

    /**
     * Inserts a number overlay.
     *
     * @param overlay the overlay to insert; it gets a new id if its own is 0
     * @throws RuntimeException if its id or hash is already used, or if its player or lineup
     *   doesn't exist
     */
    suspend fun insertPlayerNumberOverlay(overlay: PlayerNumberOverlay)

    /**
     * Returns the lineups in which a player of the team wore the given shirt number in place of
     * their own.
     *
     * @param teamId the id of the team
     * @param number the shirt number to look for
     * @return one entry per player and lineup, in no particular order
     */
    suspend fun getShirtNumberFromNumberOverlays(teamId: Long, number: Int): List<ShirtNumberEntry>

    /**
     * Returns the number overlay of a player in a lineup.
     *
     * @param playerId the id of the player
     * @param lineupId the id of the lineup
     * @return the overlay, or null if the player wears their own number
     */
    suspend fun getShirtNumberOverlay(playerId: Long, lineupId: Long): PlayerNumberOverlay?

    /**
     * Returns the number overlay with the given hash.
     *
     * @param hash the identifier that follows the number overlay across exports and devices
     * @return the number overlay, or null if none has this hash
     */
    suspend fun getPlayerNumberOverlayByHash(hash: String): PlayerNumberOverlay?
}
