/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

import java.io.Serializable

/**
 * @property player
 * @property status
 * @property playerNumberOverlay
 */
data class RosterPlayerStatus(
    val player: Player,
    val status: Boolean = true,
    val playerNumberOverlay: PlayerNumberOverlay?
) : Serializable

/**
 * What a lineup keeps of this roster (see [Lineup.roster]): the ids of the players picked, or null
 * when everyone is, which is the whole team, whoever joins it later included.
 */
fun List<RosterPlayerStatus>.toLineupRoster(): Set<Long>? =
    if (all { it.status }) null else filter { it.status }.map { it.player.id }.toSet()
