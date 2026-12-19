/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

/**
 * A player's lineups at a glance.
 *
 * @property gamesPlayed the lineups where they played, see [playedTheGame]
 * @property positionCounts how many lineups they held each position in, whatever the strategy (see
 * [statisticsPosition]) and in field order, the bench left out: it is no position, and must never
 * come out as their main one
 */
data class PlayerPositionsSummary(
    val gamesPlayed: Int = 0,
    val positionCounts: Map<FieldPosition, Int> = emptyMap()
)
