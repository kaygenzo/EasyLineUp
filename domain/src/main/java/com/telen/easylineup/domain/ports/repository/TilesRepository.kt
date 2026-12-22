/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports.repository

import com.telen.easylineup.domain.model.DashboardTile

/**
 * Stores which tiles the dashboard shows, and in which order.
 */
interface TilesRepository {
    /**
     * Returns every dashboard tile.
     *
     * @return the tiles by position, without their [DashboardTile.data]
     */
    suspend fun getTiles(): List<DashboardTile>

    /**
     * Inserts tiles, replacing those that have the same ids.
     *
     * @param tiles the tiles to save; their [DashboardTile.data] is not stored
     */
    suspend fun insertTiles(tiles: List<DashboardTile>)
}
