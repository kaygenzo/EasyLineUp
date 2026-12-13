/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.telen.easylineup.domain.model.export.LineupExport

/**
 * Wire shape of a lineup entry in an `.elu` file. Field names/keys here are the file format
 * contract - they must not change without a compatibility plan, independently of [LineupExport]
 * which is free to evolve with the domain's own needs.
 */
@Serializable
internal data class JsonLineupExport(
    @SerialName("id") val id: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("eventTime") val eventTime: Long = 0L,
    @SerialName("createdAt") val createdAt: Long = 0L,
    @SerialName("editedAt") val editedAt: Long = 0L,
    @SerialName("mode") val mode: Int = 0,
    /** As an older version of the app reads it: kept written for those. */
    @SerialName("strategy") val strategy: Int = 0,
    /** The strategy's hash, absent from files written before strategies had one. */
    @SerialName("strategyHash") val strategyHash: String? = null,
    @SerialName("extraHitters") val extraHitters: Int = 0,
    @SerialName("roster") val roster: List<String>? = null,
    @SerialName("playerPositions") val playerPositions: List<JsonPlayerPositionExport>? = null,
    @SerialName("playerNumberOverlays")
    val playerNumberOverlays: List<JsonPlayerNumberOverlayExport>? = null
)

internal fun LineupExport.toJson(): JsonLineupExport {
    return JsonLineupExport(
        id = id,
        name = name,
        eventTime = eventTime,
        createdAt = createdAt,
        editedAt = editedAt,
        mode = mode,
        strategy = strategy,
        strategyHash = strategyHash,
        extraHitters = extraHitters,
        roster = roster,
        playerPositions = playerPositions.map { it.toJson() },
        playerNumberOverlays = playerNumberOverlays.map { it.toJson() }
    )
}

internal fun JsonLineupExport.toDomain(): LineupExport {
    return LineupExport(
        id = required(id, "lineup id"),
        name = required(name, "lineup name"),
        eventTime = eventTime,
        createdAt = createdAt,
        editedAt = editedAt,
        mode = mode,
        strategy = strategy,
        strategyHash = strategyHash,
        extraHitters = extraHitters,
        roster = roster,
        playerPositions = playerPositions.orEmpty().map { it.toDomain() },
        playerNumberOverlays = playerNumberOverlays.orEmpty().map { it.toDomain() }
    )
}
