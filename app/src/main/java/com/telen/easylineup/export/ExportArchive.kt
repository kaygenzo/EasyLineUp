/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.export

import com.telen.easylineup.domain.model.export.ExportBase
import com.telen.easylineup.export.json.parseExportFile
import com.telen.easylineup.export.json.writeExportFile
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/*
 * The export file: a zip holding the `.elu` data file and the photos it refers to, under
 * `images/`. The data file names each photo by its path in the zip, so an import can store the
 * photos on the new device and point the players and teams at them. A plain `.elu` file, from
 * before the zip, still imports: it never held a photo, at most a web link.
 */

/** Where the photos sit in the archive, and how the data file names them. */
private const val IMAGES_FOLDER = "images/"

/** An archive's first bytes: "PK", then 3 and 4. */
private val ZIP_SIGNATURE = byteArrayOf(0x50, 0x4B, 0x03, 0x04)

/** A larger entry is skipped rather than read in memory: no photo the app stores is near it. */
private const val MAX_ENTRY_BYTES = 20L * 1024 * 1024

/**
 * Writes [export] to [output] as an archive: the data file, named [dataFileName], and every
 * photo [readImage] can read. A photo it can't read (its gallery original deleted) is left out,
 * and the data file then has no photo for that player or team rather than a dead link. A link
 * to the web needs no photo file: it means the same on any device.
 */
internal fun writeExportArchive(
    export: ExportBase,
    dataFileName: String,
    output: OutputStream,
    readImage: (String) -> ByteArray?
) {
    ZipOutputStream(output).use { zip ->
        val packed = mutableMapOf<String, String?>()
        fun pack(image: String?): String? {
            if (image == null || isWebLink(image)) {
                return image
            }
            return packed.getOrPut(image) {
                readImage(image)?.let { bytes ->
                    val path = "$IMAGES_FOLDER${packed.size}.${extensionOf(image)}"
                    zip.putNextEntry(ZipEntry(path))
                    zip.write(bytes)
                    zip.closeEntry()
                    path
                }
            }
        }

        val withPaths = export.copy(
            teams = export.teams.map { team ->
                team.copy(
                    image = pack(team.image),
                    players = team.players.map { it.copy(image = pack(it.image)) }
                )
            }
        )
        zip.putNextEntry(ZipEntry(dataFileName))
        val writer = zip.bufferedWriter()
        writeExportFile(withPaths, writer)
        writer.flush()
        zip.closeEntry()
    }
}

/**
 * Reads an export from [input]: an archive, whose photos go through [saveImage] (bytes and file
 * extension in, the stored copy's URI out), or a plain `.elu` file from before the archive.
 * Throws [com.telen.easylineup.export.json.InvalidExportFileException] on anything else.
 */
internal fun readExportArchive(
    input: InputStream,
    saveImage: (ByteArray, String) -> String
): ExportBase {
    val buffered = BufferedInputStream(input)
    buffered.mark(ZIP_SIGNATURE.size)
    val head = ByteArray(ZIP_SIGNATURE.size)
    val read = buffered.read(head)
    buffered.reset()
    if (read < ZIP_SIGNATURE.size || !head.contentEquals(ZIP_SIGNATURE)) {
        return buffered.bufferedReader().use { parseExportFile(it) }
            .withImages(emptyMap())
    }

    var data: String? = null
    val images = mutableMapOf<String, String>()
    ZipInputStream(buffered).use { zip ->
        // Entry names are only matched against, never used as paths: nothing is written where
        // an archive's own names point.
        generateSequence { zip.nextEntry }.forEach { entry ->
            val bytes = zip.readBounded() ?: return@forEach
            when {
                entry.isDirectory -> Unit
                entry.name.startsWith(IMAGES_FOLDER) ->
                    images[entry.name] = saveImage(bytes, extensionOf(entry.name))
                entry.name.endsWith(DATA_FILE_EXTENSION) && data == null ->
                    data = bytes.toString(Charsets.UTF_8)
            }
        }
    }
    return parseExportFile((data ?: "").reader()).withImages(images)
}

/**
 * The export with its photos pointed at their stored copies, [images] by path in the archive. A
 * photo missing from it has nothing to point at: no photo then. Nor does any link but the web's
 * mean anything here, and one to a file of this device would not be the import's to choose: the
 * next export would carry that file away.
 */
private fun ExportBase.withImages(images: Map<String, String>): ExportBase {
    fun resolve(image: String?): String? = when {
        image == null -> null
        image.startsWith(IMAGES_FOLDER) -> images[image]
        isWebLink(image) -> image
        else -> null
    }
    return copy(
        teams = teams.map { team ->
            team.copy(
                image = resolve(team.image),
                players = team.players.map { it.copy(image = resolve(it.image)) }
            )
        }
    )
}

/** The data file's extension, inside the archive. */
internal const val DATA_FILE_EXTENSION = ".elu"

private fun ZipInputStream.readBounded(): ByteArray? {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(BUFFER_BYTES)
    var total = 0L
    while (true) {
        val count = read(buffer)
        if (count < 0) {
            return output.toByteArray()
        }
        total += count
        if (total > MAX_ENTRY_BYTES) {
            return null
        }
        output.write(buffer, 0, count)
    }
}

private const val BUFFER_BYTES = 8 * 1024

private fun isWebLink(image: String): Boolean =
    image.startsWith("https://") || image.startsWith("http://")

/** A photo's extension from its file name or URI: jpg unless it says png or webp. */
private fun extensionOf(name: String): String {
    val lower = name.lowercase()
    return when {
        lower.endsWith(".png") -> "png"
        lower.endsWith(".webp") -> "webp"
        else -> "jpg"
    }
}
