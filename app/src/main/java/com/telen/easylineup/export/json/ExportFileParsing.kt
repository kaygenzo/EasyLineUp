/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export.json

import com.telen.easylineup.domain.model.export.ExportBase
import com.telen.easylineup.domain.model.export.TeamExport
import java.io.Reader
import kotlinx.serialization.SerializationException

/**
 * The `.elu` file is not valid JSON, is empty, misses a field the import cannot do without, or
 * points at a player it doesn't contain.
 */
internal class InvalidExportFileException(message: String, cause: Throwable? = null) :
    Exception(message, cause)

/**
 * Reads an `.elu` file into the domain's [ExportBase], or throws [InvalidExportFileException].
 *
 * Files written by older versions may miss fields or set them to `null`, whatever their type,
 * and a hand-edited file anything at all. So the wire types declare every reference field
 * nullable (a number reads as 0 when missing), and the mapping to the domain checks
 * the ones an import needs (ids, which identify rows, and names) and treats a missing list as
 * empty: older files have no `playerNumberOverlays`, for one.
 *
 * A position or number overlay must also point at a player of its own team in the file: the
 * import could only write it with no player, which the database refuses, failing the whole
 * import after the user confirmed it. A roster entry with no such player is just left out.
 */
internal fun parseExportFile(reader: Reader): ExportBase {
    val text = reader.readText()
    if (text.isBlank()) {
        throw InvalidExportFileException("Empty .elu file")
    }
    val json = try {
        exportJson.decodeFromString(JsonExportBase.serializer(), text)
    } catch (e: SerializationException) {
        throw InvalidExportFileException("Not a valid .elu file", e)
    } catch (e: IllegalArgumentException) {
        throw InvalidExportFileException("Not a valid .elu file", e)
    }
    return json.toDomain().also { export -> export.teams.forEach(::checkPlayerReferences) }
}

private fun checkPlayerReferences(team: TeamExport) {
    val playerIds = team.players.mapTo(mutableSetOf()) { it.id }
    team.tournaments.flatMap { it.lineups }.forEach { lineup ->
        val referenced = lineup.playerPositions.map { it.playerId } +
            lineup.playerNumberOverlays.map { it.playerId }
        // A loop, not firstOrNull: the player found missing can be null itself.
        referenced.forEach { playerId ->
            if (playerId !in playerIds) {
                throw InvalidExportFileException(
                    "Lineup ${lineup.id} points at player $playerId, missing from team ${team.id}"
                )
            }
        }
    }
}

internal fun required(value: String?, field: String): String {
    if (value.isNullOrBlank()) {
        throw InvalidExportFileException("Missing $field")
    }
    return value
}
