/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.telen.easylineup.domain.model.export.TeamExport

/**
 * Wire shape of a team entry in an `.elu` file. Field names/keys here are the file format
 * contract - they must not change without a compatibility plan, independently of [TeamExport]
 * which is free to evolve with the domain's own needs.
 */
@Serializable
internal data class JsonTeamExport(
    @SerialName("id") val id: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("image") val image: String? = null,
    @SerialName("type") val type: Int = 0,
    @SerialName("main") val main: Boolean = false,
    @SerialName("createdAt") val createdAt: Long = 0L,
    @SerialName("players") val players: List<JsonPlayerExport>? = null,
    @SerialName("tournaments") val tournaments: List<JsonTournamentExport>? = null,
    @SerialName("strategies") val strategies: List<JsonStrategyExport>? = null
)

internal fun TeamExport.toJson(): JsonTeamExport {
    return JsonTeamExport(
        id = id,
        name = name,
        image = image,
        type = type,
        main = main,
        createdAt = createdAt,
        players = players.map { it.toJson() },
        tournaments = tournaments.map { it.toJson() },
        strategies = strategies.map { it.toJson() }
    )
}

internal fun JsonTeamExport.toDomain(): TeamExport {
    return TeamExport(
        id = required(id, "team id"),
        name = required(name, "team name"),
        image = image,
        type = type,
        main = main,
        createdAt = createdAt,
        players = players.orEmpty().map { it.toDomain() },
        tournaments = tournaments.orEmpty().map { it.toDomain() },
        strategies = strategies.orEmpty().map { it.toDomain() }
    )
}
