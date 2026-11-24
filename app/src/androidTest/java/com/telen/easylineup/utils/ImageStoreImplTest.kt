/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageStoreImplTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val store = ImageStoreImpl(context)

    private fun picked(width: Int, height: Int): Uri {
        val file = File(context.cacheDir, "picked_${width}x$height.png")
        file.outputStream().use {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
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
    fun aPhotoThatCannotBeReadKeepsItsLink() {
        val missing = Uri.fromFile(File(context.cacheDir, "missing.png")).toString()

        assertEquals(missing, store.copyIn(missing))
    }
}
