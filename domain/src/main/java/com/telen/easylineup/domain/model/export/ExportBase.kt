/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model.export

data class ExportBase(
    val teams: List<TeamExport>
)

/**
 * This with every date moved by [millis]. A date never set (0, a tournament with no dates) stays
 * unset.
 */
fun ExportBase.shiftedBy(millis: Long): ExportBase {
    fun Long.shifted() = if (this > 0) this + millis else this
    return copy(teams = teams.map { team ->
        team.copy(
            createdAt = team.createdAt.shifted(),
            tournaments = team.tournaments.map { tournament ->
                tournament.copy(
                    createdAt = tournament.createdAt.shifted(),
                    startTime = tournament.startTime.shifted(),
                    endTime = tournament.endTime.shifted(),
                    lineups = tournament.lineups.map { lineup ->
                        lineup.copy(
                            eventTime = lineup.eventTime.shifted(),
                            createdAt = lineup.createdAt.shifted(),
                            editedAt = lineup.editedAt.shifted()
                        )
                    }
                )
            }
        )
    })
}
