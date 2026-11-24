/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.telen.easylineup.domain.model.export.ExportBase

/**
 * Root wire shape of an `.elu` file. Field names/keys here are the file format contract - they
 * must not change without a compatibility plan, independently of [ExportBase] which is free to
 * evolve with the domain's own needs.
 *
 * This is the only type the serializer should ever see directly: [SettingsViewModel] serializes
 * into it before writing, [LoginViewModel] deserializes it before handing data to `ImportData`.
 */
@Serializable
internal data class JsonExportBase(
    @SerialName("teams") val teams: List<JsonTeamExport>? = null
)

internal fun ExportBase.toJson(): JsonExportBase {
    return JsonExportBase(teams = teams.map { it.toJson() })
}

internal fun JsonExportBase.toDomain(): ExportBase {
    return ExportBase(teams = teams.orEmpty().map { it.toDomain() })
}
