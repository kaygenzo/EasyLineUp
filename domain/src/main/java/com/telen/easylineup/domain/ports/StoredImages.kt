/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.ports

/**
 * The app's own copies of player and team photos, as files it can add, list and delete. Every
 * call touches the disk: make it off the main thread.
 */
interface StoredImages {
    /** Copies the image at [uri] in and returns the copy's URI, or null if it can't be read. */
    fun copyIn(uri: String): String?

    /** Every stored copy. */
    fun list(): List<StoredImage>

    /** Deletes the copy at [uri]; true if it is gone. */
    fun delete(uri: String): Boolean
}

/**
 * A stored photo: the [uri] players and teams point at, and when it was last written or reused,
 * [modifiedMillis].
 */
data class StoredImage(val uri: String, val modifiedMillis: Long)
