/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

import android.content.Context
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.telen.easylineup.domain.model.export.ExportBase
import com.telen.easylineup.domain.ports.ImportFileReader
import com.telen.easylineup.export.readExportArchive

/**
 * Reads an export (see [readExportArchive]): an archive, whose photos [imageStore] stores on this
 * device, or a plain `.elu` file from before the archive.
 */
class ImportFileReaderImpl(
    private val context: Context,
    private val imageStore: ImageStore
) : ImportFileReader {
    override fun read(uri: String): ExportBase {
        val stream = context.contentResolver.openInputStream(uri.toUri())
            ?: throw IllegalArgumentException("Cannot open uri")
        return stream.use { readExportArchive(it, imageStore::save) }
    }

    override fun queryDisplayName(uri: String): String {
        val parsed = uri.toUri()
        context.contentResolver.query(parsed, null, null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) {
                return cursor.getString(index)
            }
        }
        return parsed.lastPathSegment.orEmpty()
    }
}
