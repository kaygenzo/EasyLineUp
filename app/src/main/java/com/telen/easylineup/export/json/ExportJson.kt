/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export.json

import com.telen.easylineup.domain.model.export.ExportBase
import kotlinx.serialization.json.Json

/**
 * Reads and writes `.elu` files. It only ever sees [JsonExportBase] and its nested wire types,
 * which carry the file format's field names via `@SerialName` - the domain export models never
 * touch the serializer directly.
 *
 * Set up to write and read exactly what Gson, which it replaced, did: a null field is left out
 * of the file, every other field is written even at its default value, an unknown field is
 * skipped, a missing or null field reads as its default (0, or null), and a text written
 * without its quotes (a license number, in a file edited by hand) is read all the same.
 */
internal val exportJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
    coerceInputValues = true
    isLenient = true
}

/** Writes [export] in the `.elu` wire format: the one way the app ever produces that file. */
internal fun writeExportFile(export: ExportBase, writer: Appendable) {
    writer.append(exportJson.encodeToString(JsonExportBase.serializer(), export.toJson()))
}
