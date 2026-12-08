/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.usecases.exceptions.LineupIncompleteException

/**
 * Throws [LineupIncompleteException] if [lineup] has no name or no tournament, naming every
 * field missing at once, so the form can point at all of them together. [hasNewTournament]: its
 * tournament is a new one, created along with it, so it has no id yet.
 */
internal fun requireCompleteLineup(lineup: Lineup, hasNewTournament: Boolean = false) {
    val nameMissing = lineup.name.isBlank()
    val tournamentMissing = lineup.tournamentId <= 0 && !hasNewTournament
    if (nameMissing || tournamentMissing) {
        throw LineupIncompleteException(nameMissing, tournamentMissing)
    }
}
