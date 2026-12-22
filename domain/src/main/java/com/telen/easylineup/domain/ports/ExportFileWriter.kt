/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports

import com.telen.easylineup.domain.model.export.ExportBase

/**
 * @property fileName the file actually written
 * @property folderName the picked folder's display name, when the provider exposes one
 */
data class WrittenExportFile(val fileName: String, val folderName: String?)

/**
 * Serializes an export and writes it to a user-picked directory, behind the platform's own storage
 * APIs (Android's Storage Access Framework) so domain stays platform-agnostic.
 */
interface ExportFileWriter {
    /**
     * Writes an export, photos included, to a new file. A photo that can't be read is left out.
     *
     * @param export the data to write
     * @param directoryUri the URI of the directory the user picked
     * @param fileName the name of the file to create, extension included
     * @return the names of the file and of its directory
     * @throws Exception if the directory can't be opened or the file can't be written; no partial
     *   file is then kept
     */
    fun write(export: ExportBase, directoryUri: String, fileName: String): WrittenExportFile
}
