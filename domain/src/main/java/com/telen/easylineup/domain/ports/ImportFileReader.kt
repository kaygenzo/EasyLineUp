/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports

import com.telen.easylineup.domain.model.export.ExportBase

/**
 * Reads and parses a user-picked import file, behind the platform's own storage APIs (Android's
 * Storage Access Framework / ContentResolver) so domain stays platform-agnostic.
 */
interface ImportFileReader {
    /**
     * Reads an export file and stores the photos it holds on this device.
     *
     * @param uri the URI of the file the user picked
     * @return the content of the file, its photos pointing at their stored copies
     * @throws Exception if the file can't be opened or read, or is not a valid export
     */
    fun read(uri: String): ExportBase

    /**
     * Returns the name of a file, as shown to the user.
     *
     * @param uri the URI of the file
     * @return the display name, or the last segment of [uri] if the file's provider gives none
     */
    fun queryDisplayName(uri: String): String
}
