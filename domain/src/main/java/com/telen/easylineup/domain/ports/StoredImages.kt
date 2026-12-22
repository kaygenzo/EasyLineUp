/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports

/**
 * The app's own copies of player and team photos, as files it can add, list and delete.
 *
 * Every call touches the disk: make it off the main thread.
 */
interface StoredImages {
    /**
     * Copies an image into the app's storage.
     *
     * @param uri the URI of the image to copy
     * @return the URI of the copy, or null if the image can't be read or stored
     */
    fun copyIn(uri: String): String?

    /**
     * Returns every stored copy.
     *
     * @return the copies, in no particular order
     */
    fun list(): List<StoredImage>

    /**
     * Deletes a stored copy.
     *
     * @param uri the URI of the copy, as returned by [copyIn] or [list]
     * @return true if the copy is gone, false if it can't be deleted or [uri] is not one of the
     *   copies
     */
    fun delete(uri: String): Boolean
}

/**
 * A stored photo: the [uri] players and teams point at, and when it was last written or reused,
 * [modifiedMillis].
 */
data class StoredImage(val uri: String, val modifiedMillis: Long)
