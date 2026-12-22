/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model.tiles

/**
 * The content of a dashboard tile.
 */
interface TileData {
    /**
     * Returns the tile's values, by key.
     *
     * @return the values under the `KEY_*` constants declared with each implementation, without
     *   those that are not set; empty if the tile has none
     */
    fun getData(): Map<Int, Any>
}
