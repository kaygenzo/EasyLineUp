/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

import android.content.Context
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import com.telen.easylineup.domain.model.export.ExportBase
import com.telen.easylineup.domain.ports.ExportFileWriter
import com.telen.easylineup.domain.ports.WrittenExportFile
import com.telen.easylineup.export.DATA_FILE_EXTENSION
import com.telen.easylineup.export.writeExportArchive
import java.io.IOException

/**
 * Writes the export archive (see [writeExportArchive]): the data file and the photos, which
 * [imageStore] reads, the app's own copies as well as older gallery links.
 */
class ExportFileWriterImpl(
    private val context: Context,
    private val imageStore: ImageStore
) : ExportFileWriter {
    override fun write(
        export: ExportBase,
        directoryUri: String,
        fileName: String
    ): WrittenExportFile {
        val dir = DocumentFile.fromTreeUri(context, directoryUri.toUri())
        val file = dir?.createFile(ARCHIVE_MIME_TYPE, fileName)
            ?: throw Exception("Cannot open directory")
        try {
            val outputStream = context.contentResolver.openOutputStream(file.uri)
                ?: throw IOException("Cannot write in file")
            outputStream.use { stream ->
                writeExportArchive(
                    export = export,
                    dataFileName = fileName.substringBeforeLast('.') + DATA_FILE_EXTENSION,
                    output = stream,
                    readImage = imageStore::read
                )
            }
        } catch (e: Exception) {
            // Half an export must not be taken for a backup.
            runCatching { file.delete() }
            throw e
        }
        return WrittenExportFile(fileName = fileName, folderName = dir.name)
    }

    private companion object {
        const val ARCHIVE_MIME_TYPE = "application/zip"
    }
}
