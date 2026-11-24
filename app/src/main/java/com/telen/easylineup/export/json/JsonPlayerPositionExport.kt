/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.telen.easylineup.domain.model.export.PlayerPositionExport

/**
 * Wire shape of a player field position entry in an `.elu` file. Field names/keys here are the
 * file format contract - they must not change without a compatibility plan, independently of
 * [PlayerPositionExport] which is free to evolve with the domain's own needs.
 */
@Serializable
internal data class JsonPlayerPositionExport(
    @SerialName("id") val id: String? = null,
    @SerialName("playerID") val playerId: String? = null,
    @SerialName("position") val position: Int = 0,
    @SerialName("x") val x: Float = 0f,
    @SerialName("y") val y: Float = 0f,
    @SerialName("flags") val flags: Int = 0,
    @SerialName("order") val order: Int = 0
)

internal fun PlayerPositionExport.toJson(): JsonPlayerPositionExport {
    return JsonPlayerPositionExport(
        id = id,
        playerId = playerId,
        position = position,
        x = x,
        y = y,
        flags = flags,
        order = order
    )
}

internal fun JsonPlayerPositionExport.toDomain(): PlayerPositionExport {
    return PlayerPositionExport(
        id = required(id, "player position id"),
        playerId = playerId,
        position = position,
        x = x,
        y = y,
        flags = flags,
        order = order
    )
}
