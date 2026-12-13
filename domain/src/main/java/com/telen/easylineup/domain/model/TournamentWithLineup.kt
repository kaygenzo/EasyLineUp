/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.model

/**
 * @property tournamentId
 * @property tournamentName
 * @property tournamentCreatedAt
 * @property tournamentStartTime
 * @property tournamentEndTime
 * @property tournamentAddress
 * @property fieldPositionId
 * @property lineupName
 * @property lineupId
 * @property lineupMode
 * @property lineupStrategyId
 * @property lineupExtraHittersSize
 * @property x
 * @property y
 * @property position
 * @property teamId
 * @property lineupEventTime
 * @property lineupCreatedTime
 */
data class TournamentWithLineup(
    val tournamentId: Long = 0,
    val tournamentName: String = "",
    val tournamentCreatedAt: Long = 0,
    val tournamentStartTime: Long = 0,
    val tournamentEndTime: Long = 0,
    val tournamentAddress: String? = null,
    val fieldPositionId: Long = 0,
    val lineupName: String? = "",
    val lineupId: Long = 0,
    val lineupMode: Int = 0,
    val lineupStrategyId: Long = PresetStrategies.CLASSIC_ID,
    val lineupExtraHittersSize: Int = 0,
    val x: Float = 0f,
    val y: Float = 0f,
    val position: Int = 0,
    val teamId: Long = 0,
    val lineupEventTime: Long = 0,
    val lineupCreatedTime: Long = 0
)

fun TournamentWithLineup.toTournament(): Tournament {
    return Tournament(
        id = tournamentId,
        name = tournamentName,
        createdAt = tournamentCreatedAt,
        startTime = tournamentStartTime,
        endTime = tournamentEndTime,
        address = tournamentAddress,
        teamId = teamId
    )
}

/** The lineup as the list shows it: neither its roster nor its hash, so never one to save. */
fun TournamentWithLineup.toLineup(): Lineup {
    return Lineup(
        id = lineupId,
        name = lineupName ?: "",
        tournamentId = tournamentId,
        eventTimeInMillis = lineupEventTime,
        teamId = teamId,
        mode = lineupMode,
        createdTimeInMillis = lineupCreatedTime,
        strategyId = lineupStrategyId,
        extraHitters = lineupExtraHittersSize
    )
}
