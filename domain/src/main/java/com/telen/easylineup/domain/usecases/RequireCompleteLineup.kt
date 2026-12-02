/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases

import com.telen.easylineup.domain.model.Lineup
import com.telen.easylineup.domain.usecases.exceptions.LineupIncompleteException

/**
 * Throws [LineupIncompleteException] if [lineup] has no name or no tournament, naming every
 * field missing at once, so the form can point at all of them together.
 */
internal fun requireCompleteLineup(lineup: Lineup) {
    val nameMissing = lineup.name.isBlank()
    val tournamentMissing = lineup.tournamentId <= 0
    if (nameMissing || tournamentMissing) {
        throw LineupIncompleteException(nameMissing, tournamentMissing)
    }
}
