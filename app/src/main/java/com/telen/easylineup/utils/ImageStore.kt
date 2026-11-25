/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import com.telen.easylineup.domain.ports.StoredImage
import com.telen.easylineup.domain.ports.StoredImages
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.DigestOutputStream
import java.security.MessageDigest
import timber.log.Timber

/**
 * Photo bytes in and out of the app's own copies (see [StoredImages]), for the export archive.
 * Both calls touch the disk: make them off the main thread.
 */
interface ImageStore {
    /** The bytes of the image at [uri], one of the app's copies or an older gallery link. */
    fun read(uri: String): ByteArray?

    /** Stores [bytes] as a copy and returns its URI. */
    fun save(bytes: ByteArray, extension: String): String
}

/**
 * The app's own copies of player and team photos. A picked photo used to be kept as a link to
 * the gallery's file: it vanished when the original was deleted, counted against Android's cap
 * on persisted permissions, and meant nothing on another device, so an export carried dead links.
 * The copies live in the app's private storage, not its cache, which Android may clear.
 */
class ImageStoreImpl(private val context: Context) : ImageStore, StoredImages {
    private val directory get() = File(context.filesDir, DIRECTORY).apply { mkdirs() }

    override fun copyIn(uri: String): String? = try {
        val source = uri.toUri()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val image = downscale(source)
            store(ByteArrayInputStream(image.bytes), image.extension)
        } else {
            copyAsIs(source)
        }
    } catch (e: Exception) {
        Timber.w(e, "Could not copy an image in")
        null
    }

    /** Only the app's copies and gallery links: never another of the app's own files. */
    override fun read(uri: String): ByteArray? = try {
        val parsed = uri.toUri()
        when (parsed.scheme) {
            ContentResolver.SCHEME_FILE -> ownCopy(uri)?.readBytes()
            ContentResolver.SCHEME_CONTENT -> open(parsed).use { it.readBytes() }
            else -> null
        }
    } catch (e: Exception) {
        Timber.w(e, "Could not read an image")
        null
    }

    override fun save(bytes: ByteArray, extension: String): String =
        store(ByteArrayInputStream(bytes), extension)

    // Every file, a write cut short included: pointed at by nothing, it goes as an orphan.
    override fun list(): List<StoredImage> = directory.listFiles().orEmpty()
        .filter { it.isFile }
        .map { StoredImage(Uri.fromFile(it).toString(), it.lastModified()) }

    override fun delete(uri: String): Boolean {
        val file = ownCopy(uri) ?: return false
        return file.delete() || !file.exists()
    }

    /** The file at [uri] if it is one of the copies, never a file outside their folder. */
    private fun ownCopy(uri: String): File? = uri.toUri().path?.let(::File)
        ?.takeIf { it.canonicalFile.parentFile == directory.canonicalFile }

    private fun open(source: Uri): InputStream = context.contentResolver.openInputStream(source)
        ?: throw IOException("Cannot open the image")

    /**
     * Writes [input] to a temporary file, then gives it its name in one step: a write cut short
     * never leaves half a photo under a name that is then taken for the whole one. The name
     * comes from the content: the same photo picked or imported twice is stored once.
     */
    private fun store(input: InputStream, extension: String): String {
        val temporary = File.createTempFile(TEMPORARY_PREFIX, null, directory)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            DigestOutputStream(temporary.outputStream(), digest).use { input.copyTo(it) }
            val hash = digest.digest().take(HASH_BYTES).joinToString("") { "%02x".format(it) }
            val file = File(directory, "$hash.$extension")
            if (file.exists() && file.length() == temporary.length()) {
                // Reused: stamped as new, so the daily cleanup's grace period covers it again.
                file.setLastModified(System.currentTimeMillis())
            } else if (!temporary.renameTo(file)) {
                throw IOException("Cannot name the stored image")
            }
            return Uri.fromFile(file).toString()
        } finally {
            temporary.delete()
        }
    }

    private class EncodedImage(val bytes: ByteArray, val extension: String)

    /**
     * The image at [source] at most [MAX_SIDE] pixels wide or tall, the photo's own orientation
     * applied. A JPEG, unless it has transparency, which a JPEG would turn black: a PNG then.
     */
    @RequiresApi(Build.VERSION_CODES.P)
    private fun downscale(source: Uri): EncodedImage {
        val bitmap = ImageDecoder.decodeBitmap(
            ImageDecoder.createSource(context.contentResolver, source)
        ) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > MAX_SIDE) {
                val scale = MAX_SIDE.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1)
                )
            }
        }
        val (format, extension) = if (bitmap.hasAlpha()) {
            Bitmap.CompressFormat.PNG to PNG_EXTENSION
        } else {
            Bitmap.CompressFormat.JPEG to JPEG_EXTENSION
        }
        val output = ByteArrayOutputStream()
        if (!bitmap.compress(format, JPEG_QUALITY, output)) {
            throw IOException("Cannot encode the image")
        }
        return EncodedImage(output.toByteArray(), extension)
    }

    /** Below Android 9, whose decoder can't both resize and apply the photo's orientation. */
    private fun copyAsIs(source: Uri): String {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(source).use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) {
            throw IOException("Not an image")
        }
        return open(source).use { store(it, extensionOf(bounds.outMimeType)) }
    }

    private fun extensionOf(mimeType: String?): String = when {
        mimeType.orEmpty().endsWith("png") -> PNG_EXTENSION
        mimeType.orEmpty().endsWith("webp") -> "webp"
        else -> JPEG_EXTENSION
    }

    private companion object {
        const val DIRECTORY = "images"
        const val TEMPORARY_PREFIX = "copy"
        const val MAX_SIDE = 1280
        const val JPEG_QUALITY = 85
        const val JPEG_EXTENSION = "jpg"
        const val PNG_EXTENSION = "png"
        const val HASH_BYTES = 16
    }
}
