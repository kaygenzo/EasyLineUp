/*
    Copyright (c) Karim Yarboua. 2010-2026
*/

package com.telen.easylineup.compose

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.decode.BitmapFactoryDecoder
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.allowHardware
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

/**
 * A photo can be a web link: the demo's are, and so are those of an old import. Coil 3 only
 * loads them with its network module, which nothing in the code refers to: without this test,
 * leaving it out would go unnoticed, every such player simply losing their photo.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class WebPhotoLoadingTest {
    private val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))

    @After
    fun stopServer() = server.close()

    @Test
    fun aPhotoGivenAsAWebLinkIsLoaded() {
        serveOnce(png())
        val context = ApplicationProvider.getApplicationContext<Context>()
        val request = ImageRequest.Builder(context)
            .data("http://127.0.0.1:${server.localPort}/photo.png".toUri())
            .allowHardware(false)
            .build()

        // Robolectric has no ImageDecoder, Coil's own choice on this SDK.
        val loader = ImageLoader.Builder(context)
            .components { add(BitmapFactoryDecoder.Factory()) }
            .build()
        val result = runBlocking { loader.execute(request) }

        (result as? ErrorResult)?.let { throw AssertionError("Not loaded", it.throwable) }
        assertEquals(SIDE, result.image?.width)
    }

    private fun png(): ByteArray = ByteArrayOutputStream().use { output ->
        Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
            .compress(Bitmap.CompressFormat.PNG, 100, output)
        output.toByteArray()
    }

    private fun serveOnce(body: ByteArray) {
        thread(isDaemon = true) {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader()
                while (!reader.readLine().isNullOrEmpty()) {
                    // The request's headers: nothing to read in them.
                }
                socket.getOutputStream().apply {
                    val headers = "HTTP/1.1 200 OK\r\nContent-Type: image/png\r\n" +
                        "Content-Length: ${body.size}\r\nConnection: close\r\n\r\n"
                    write(headers.toByteArray())
                    write(body)
                    flush()
                }
            }
        }
    }

    private companion object {
        const val SIDE = 8
    }
}
