/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

import java.io.Serializable

/**
 * @property status
 * @property players
 */
data class TeamRosterSummary(
    val status: Int,
    val players: List<RosterPlayerStatus>
) : Serializable

/** Whether no player of the roster is selected - the whole-roster control then selects all. */
fun TeamRosterSummary.nobodySelected(): Boolean = players.none { it.status }
