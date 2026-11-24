/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.telen.easylineup.domain.model.export.PlayerNumberOverlayExport

/**
 * Wire shape of a player number overlay entry in an `.elu` file. Field names/keys here are the
 * file format contract - they must not change without a compatibility plan, independently of
 * [PlayerNumberOverlayExport] which is free to evolve with the domain's own needs.
 */
@Serializable
internal data class JsonPlayerNumberOverlayExport(
    @SerialName("id") val id: String? = null,
    @SerialName("playerID") val playerId: String? = null,
    @SerialName("number") val number: Int = 0
)

internal fun PlayerNumberOverlayExport.toJson(): JsonPlayerNumberOverlayExport {
    return JsonPlayerNumberOverlayExport(
        id = id,
        playerId = playerId,
        number = number
    )
}

internal fun JsonPlayerNumberOverlayExport.toDomain(): PlayerNumberOverlayExport {
    return PlayerNumberOverlayExport(
        id = required(id, "player number overlay id"),
        playerId = playerId,
        number = number
    )
}
