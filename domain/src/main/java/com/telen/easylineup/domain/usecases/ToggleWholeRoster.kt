/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.Constants
import com.telen.easylineup.domain.model.TeamRosterSummary
import com.telen.easylineup.domain.model.nobodySelected

/**
 * Selects every roster player when nobody is ([Constants.STATUS_ALL]), deselects them all
 * otherwise ([Constants.STATUS_PARTIAL]): one control does both, so a roster cleared by mistake
 * comes back in one tap.
 */
class ToggleWholeRoster {
    operator fun invoke(roster: TeamRosterSummary): TeamRosterSummary {
        val selectAll = roster.nobodySelected()
        return TeamRosterSummary(
            status = if (selectAll) Constants.STATUS_ALL else Constants.STATUS_PARTIAL,
            players = roster.players.map { it.copy(status = selectAll) }
        )
    }
}
