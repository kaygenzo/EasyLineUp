/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.telen.easylineup.domain.model.export.StrategyExport
import com.telen.easylineup.domain.model.export.StrategyPositionExport

/**
 * Wire shape of a team's own strategy in an `.elu` file, under the team's `strategies`: presets
 * are never written, every device has them. Field names/keys here are the file format contract -
 * they must not change without a compatibility plan, independently of [StrategyExport] which is
 * free to evolve with the domain's own needs. An older version of the app ignores the key.
 */
@Serializable
internal data class JsonStrategyExport(
    @SerialName("id") val id: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("matchType") val matchType: Int = 0,
    @SerialName("archived") val archived: Boolean = false,
    @SerialName("positions") val positions: List<JsonStrategyPositionExport>? = null
)

/** One position of a [JsonStrategyExport], `x`/`y` in percent of the field, in display order. */
@Serializable
internal data class JsonStrategyPositionExport(
    @SerialName("position") val position: Int = 0,
    @SerialName("x") val x: Float = 0f,
    @SerialName("y") val y: Float = 0f
)

internal fun StrategyExport.toJson(): JsonStrategyExport {
    return JsonStrategyExport(
        id = id,
        name = name,
        matchType = matchType,
        archived = archived,
        positions = positions.map { JsonStrategyPositionExport(it.position, it.x, it.y) }
    )
}

internal fun JsonStrategyExport.toDomain(): StrategyExport {
    return StrategyExport(
        id = required(id, "strategy id"),
        name = name,
        matchType = matchType,
        archived = archived,
        positions = positions.orEmpty().map { StrategyPositionExport(it.position, it.x, it.y) }
    )
}
