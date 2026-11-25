/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageStoreImplTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val store = ImageStoreImpl(context)

    private fun picked(width: Int, height: Int, color: Int = Color.RED): Uri {
        val file = File(context.cacheDir, "picked_${width}x${height}_$color.png")
        file.outputStream().use {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                .apply { eraseColor(color) }
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        return Uri.fromFile(file)
    }

    @Test
    fun aPickedPhotoIsCopiedIntoTheAppsOwnStorage() {
        val copy = store.copyIn(picked(200, 100).toString())

        val file = File(Uri.parse(copy).path!!)
        assertTrue(file.path.startsWith(context.filesDir.path))
        assertTrue(file.exists())
    }

    @Test
    fun aLargePhotoIsDownscaledOnAndroid9AndUp() {
        val copy = store.copyIn(picked(2000, 1000).toString())

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(Uri.parse(copy).path, bounds)
        val expected = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) 1280 else 2000
        assertEquals(expected, bounds.outWidth)
    }

    @Test
    fun theSamePhotoPickedTwiceIsStoredOnce() {
        val uri = picked(300, 300).toString()

        assertEquals(store.copyIn(uri), store.copyIn(uri))
    }

    @Test
    fun aPhotoThatCannotBeReadIsNotCopied() {
        val missing = Uri.fromFile(File(context.cacheDir, "missing.png")).toString()

        assertNull(store.copyIn(missing))
    }

    @Test
    fun aFileThatIsNotAnImageIsNotCopied() {
        val text = File(context.cacheDir, "not_an_image.png").apply { writeText("not an image") }

        assertNull(store.copyIn(Uri.fromFile(text).toString()))
    }

    @Test
    fun aTransparentLogoStaysTransparent() {
        val copy = store.copyIn(picked(100, 100, Color.TRANSPARENT).toString())

        val pixel = BitmapFactory.decodeFile(Uri.parse(copy).path).getPixel(50, 50)
        assertEquals(0, Color.alpha(pixel))
    }

    @Test
    fun aCopyCutShortIsWrittenAgain() {
        val bytes = byteArrayOf(10, 11, 12, 13)
        val copy = store.save(bytes, "jpg")
        File(Uri.parse(copy).path!!).writeBytes(byteArrayOf(10))

        store.save(bytes, "jpg")

        assertArrayEquals(bytes, store.read(copy))
    }

    @Test
    fun storingLeavesNoTemporaryFileBehind() {
        store.save(byteArrayOf(20, 21), "jpg")
        store.save(byteArrayOf(20, 21), "jpg")

        assertTrue(store.list().none { it.uri.endsWith(".tmp") })
    }

    @Test
    fun anotherOfTheAppsFilesIsNeverRead() {
        val outside = File(context.filesDir, "private.txt").apply { writeText("secret") }

        assertNull(store.read(Uri.fromFile(outside).toString()))
        assertNull(store.read("file://${context.filesDir}/images/../private.txt"))
        outside.delete()
    }

    @Test
    fun aStoredCopyIsListedThenDeleted() {
        val copy = store.save(byteArrayOf(1, 2, 3), "jpg")

        assertTrue(store.list().any { it.uri == copy })
        assertTrue(store.delete(copy))
        assertFalse(store.list().any { it.uri == copy })
    }

    @Test
    fun storingTheSameBytesAgainStampsTheCopyAsNew() {
        val copy = store.save(byteArrayOf(4, 5, 6), "jpg")
        val file = File(Uri.parse(copy).path!!)
        file.setLastModified(0)

        store.save(byteArrayOf(4, 5, 6), "jpg")

        assertTrue(file.lastModified() > 0)
    }

    @Test
    fun aFileOutsideTheStoredCopiesIsNeverDeleted() {
        val outside = File(context.filesDir, "not-a-photo.txt").apply { writeText("keep") }

        assertFalse(store.delete(Uri.fromFile(outside).toString()))
        assertTrue(outside.exists())
        outside.delete()
    }
}
