/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain

import com.telen.easylineup.domain.ports.StoredImages
import com.telen.easylineup.domain.usecases.StorePickedImage
import com.telen.easylineup.domain.usecases.exceptions.ImageCopyException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito

internal class StorePickedImageTests {
    private val storedImages = Mockito.mock(StoredImages::class.java)
    private val storePickedImage = StorePickedImage(storedImages, testDispatcherProvider())

    @Test
    fun returnsTheCopysUri() = runTest {
        Mockito.`when`(storedImages.copyIn("content://photo")).thenReturn("file:///copy.jpg")

        assertEquals("file:///copy.jpg", storePickedImage("content://photo").getOrThrow())
    }

    @Test
    fun failsRatherThanKeepingALinkWhenThePhotoCannotBeCopied() = runTest {
        Mockito.`when`(storedImages.copyIn("content://photo")).thenReturn(null)

        assertTrue(storePickedImage("content://photo").exceptionOrNull() is ImageCopyException)
    }
}
