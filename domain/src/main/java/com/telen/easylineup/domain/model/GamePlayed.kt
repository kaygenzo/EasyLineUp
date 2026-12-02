/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

/**
 * Whether a player at [position] in a lineup, batting at [order], played that game: on the
 * field (the DP or DH included), or batting as a substitute - the extra hitters the lineup
 * allows. A substitute on the bench only (order 0) didn't. Every count of games played (the
 * player's profile, a tournament's playing time, the team's most used player) goes by this.
 */
fun playedTheGame(position: Int?, order: Int?): Boolean {
    val fieldPosition = position?.let(FieldPosition::getFieldPositionById) ?: return false
    return !fieldPosition.isSubstitute() || (order ?: 0) > 0
}
