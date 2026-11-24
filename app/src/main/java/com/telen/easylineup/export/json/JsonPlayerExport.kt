/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.telen.easylineup.domain.model.export.PlayerExport

/**
 * Wire shape of a player entry in an `.elu` file. Field names/keys here are the file format
 * contract - they must not change without a compatibility plan, independently of [PlayerExport]
 * which is free to evolve with the domain's own needs.
 */
@Serializable
internal data class JsonPlayerExport(
    @SerialName("id") val id: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("image") val image: String? = null,
    @SerialName("shirtNumber") val shirtNumber: Int = 0,
    @SerialName("licenseNumber") val licenseNumber: String? = null,
    @SerialName("positions") val positions: Int = 0,
    @SerialName("pitching") val pitching: Int = 0,
    @SerialName("batting") val batting: Int = 0,
    @SerialName("email") val email: String? = null,
    @SerialName("phone") val phone: String? = null,
    @SerialName("sex") val sex: Int = 0
)

internal fun PlayerExport.toJson(): JsonPlayerExport {
    return JsonPlayerExport(
        id = id,
        name = name,
        image = image,
        shirtNumber = shirtNumber,
        licenseNumber = licenseNumber,
        positions = positions,
        pitching = pitching,
        batting = batting,
        email = email,
        phone = phone,
        sex = sex
    )
}

internal fun JsonPlayerExport.toDomain(): PlayerExport {
    return PlayerExport(
        id = required(id, "player id"),
        name = required(name, "player name"),
        image = image,
        shirtNumber = shirtNumber,
        licenseNumber = licenseNumber.orEmpty(),
        positions = positions,
        pitching = pitching,
        batting = batting,
        email = email,
        phone = phone,
        sex = sex
    )
}
