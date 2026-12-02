/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

/**
 * @property lineupName
 * @property lineupId
 * @property position
 * @property playerName
 * @property playerId
 * @property order the batting order, 0 for nobody batting, null with no player
 */
data class PlayerInLineup(
    val lineupName: String = "",
    val lineupId: Long = 0,
    val position: Int?,
    val playerName: String?,
    val playerId: Long?,
    val order: Int? = 0
)
