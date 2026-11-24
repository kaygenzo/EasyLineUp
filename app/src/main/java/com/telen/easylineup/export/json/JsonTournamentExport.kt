/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.telen.easylineup.domain.model.export.TournamentExport

/**
 * Wire shape of a tournament entry in an `.elu` file. Field names/keys here are the file format
 * contract - they must not change without a compatibility plan, independently of
 * [TournamentExport] which is free to evolve with the domain's own needs.
 */
@Serializable
internal data class JsonTournamentExport(
    @SerialName("id") val id: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("createdAt") val createdAt: Long = 0L,
    @SerialName("startTime") val startTime: Long = 0L,
    @SerialName("endTime") val endTime: Long = 0L,
    @SerialName("address") val address: String? = null,
    @SerialName("lineups") val lineups: List<JsonLineupExport>? = null
)

internal fun TournamentExport.toJson(): JsonTournamentExport {
    return JsonTournamentExport(
        id = id,
        name = name,
        createdAt = createdAt,
        startTime = startTime,
        endTime = endTime,
        address = address,
        lineups = lineups.map { it.toJson() }
    )
}

internal fun JsonTournamentExport.toDomain(): TournamentExport {
    return TournamentExport(
        id = required(id, "tournament id"),
        name = required(name, "tournament name"),
        createdAt = createdAt,
        startTime = startTime,
        endTime = endTime,
        address = address,
        lineups = lineups.orEmpty().map { it.toDomain() }
    )
}
