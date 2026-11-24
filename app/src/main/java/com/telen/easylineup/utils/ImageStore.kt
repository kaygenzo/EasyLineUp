/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.core.net.toUri
import com.telen.easylineup.domain.ports.StoredImage
import com.telen.easylineup.domain.ports.StoredImages
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest

/**
 * The app's own copies of player and team photos. A picked photo used to be kept as a link to
 * the gallery's file: it vanished when the original was deleted, counted against Android's cap
 * on persisted permissions, and meant nothing on another device, so an export carried dead links.
 * The copies live in the app's private storage, not its cache, which Android may clear.
 */
interface ImageStore {
    /**
     * Copies the image at [uri] in and returns the copy's URI, or [uri] itself if it cannot be
     * read (the photo still shows for now, as before). Reads a file: call it off the main thread.
     */
    fun copyIn(uri: String): String

    /** The bytes of the image at [uri], one of the app's copies or an older gallery link. */
    fun read(uri: String): ByteArray?

    /** Stores [bytes] as a copy and returns its URI. */
    fun save(bytes: ByteArray, extension: String): String
}

class ImageStoreImpl(private val context: Context) : ImageStore, StoredImages {
    private val directory get() = File(context.filesDir, DIRECTORY).apply { mkdirs() }

    override fun copyIn(uri: String): String {
        val source = uri.toUri()
        return try {
            val downscaled = downscale(source)
            if (downscaled != null) {
                save(downscaled, JPEG_EXTENSION)
            } else {
                val bytes = read(uri) ?: return uri
                save(bytes, extensionOf(source))
            }
        } catch (e: Exception) {
            Timber.w(e, "Could not copy the picked image in")
            uri
        }
    }

    override fun read(uri: String): ByteArray? = try {
        val parsed = uri.toUri()
        if (parsed.scheme == "file") {
            parsed.path?.let { File(it).readBytes() }
        } else {
            context.contentResolver.openInputStream(parsed)?.use { it.readBytes() }
        }
    } catch (e: Exception) {
        Timber.w(e, "Could not read image %s", uri)
        null
    }

    override fun save(bytes: ByteArray, extension: String): String {
        // Named after the content: the same photo picked or imported twice is stored once.
        val file = File(directory, "${sha256(bytes)}.$extension")
        if (file.exists()) {
            // Reused: stamped as new, so the daily cleanup's grace period covers it again.
            file.setLastModified(System.currentTimeMillis())
        } else {
            file.writeBytes(bytes)
        }
        return Uri.fromFile(file).toString()
    }

    override fun list(): List<StoredImage> = directory.listFiles().orEmpty()
        .filter { it.isFile }
        .map { StoredImage(Uri.fromFile(it).toString(), it.lastModified()) }

    override fun delete(uri: String): Boolean {
        val file = uri.toUri().path?.let(::File) ?: return false
        // Only ever one of the copies: never a file a URI points at outside the folder.
        if (file.parentFile?.canonicalPath != directory.canonicalPath) {
            return false
        }
        return file.delete() || !file.exists()
    }

    /**
     * The image at [source] at most [MAX_SIDE] pixels wide or tall, as a JPEG, the photo's own
     * orientation applied; null below Android 9, whose decoder can't do both, or on a failure.
     */
    private fun downscale(source: Uri): ByteArray? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return null
        }
        val bitmap = ImageDecoder.decodeBitmap(
            ImageDecoder.createSource(context.contentResolver, source)
        ) { decoder, info, _ ->
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > MAX_SIDE) {
                val scale = MAX_SIDE.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * scale).toInt(),
                    (info.size.height * scale).toInt()
                )
            }
        }
        return ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            output.toByteArray()
        }
    }

    private fun extensionOf(source: Uri): String {
        val mime = context.contentResolver.getType(source).orEmpty()
        return when {
            mime.endsWith("png") -> "png"
            mime.endsWith("webp") -> "webp"
            else -> JPEG_EXTENSION
        }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .take(HASH_BYTES)
            .joinToString("") { "%02x".format(it) }

    private companion object {
        const val DIRECTORY = "images"
        const val MAX_SIDE = 1280
        const val JPEG_QUALITY = 85
        const val JPEG_EXTENSION = "jpg"
        const val HASH_BYTES = 16
    }
}
