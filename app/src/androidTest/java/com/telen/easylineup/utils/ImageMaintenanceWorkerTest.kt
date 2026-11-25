/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

import android.graphics.Bitmap
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.telen.easylineup.R
import com.telen.easylineup.domain.ports.repository.PlayerRepository
import com.telen.easylineup.testing.SeedDatabaseRule
import com.telen.easylineup.testing.inject
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ImageMaintenanceWorkerTest {
    @get:Rule
    val seedRule = SeedDatabaseRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val players: PlayerRepository by inject()

    @Test
    fun theDailyCleanupIsScheduledOnceAtStart() {
        // The app already scheduled it starting up; scheduling again keeps that one.
        ImageMaintenanceWorker.schedule(context)

        val scheduled = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork("image-maintenance").get()
            .filter { !it.state.isFinished }
        assertEquals(1, scheduled.size)
        // Its first run may be on its way already.
        assertTrue(
            scheduled.single().state in setOf(WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING)
        )
    }

    @Test
    fun aRunCopiesInTheGalleryPhotosAndDropsTheOldOrphans() = runBlocking {
        val player = players.getPlayerById(seedRule.fixture.playerIds.first())
        players.updatePlayer(player.copy(image = galleryLink()))
        val images = File(context.filesDir, "images").apply { mkdirs() }
        val orphan = File(images, "orphan.jpg").apply {
            writeText("orphan")
            setLastModified(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(2))
        }

        val request = OneTimeWorkRequestBuilder<ImageMaintenanceWorker>().build()
        val workManager = WorkManager.getInstance(context)
        workManager.enqueue(request)
        val finished = withTimeout(TimeUnit.SECONDS.toMillis(30)) {
            workManager.getWorkInfoByIdFlow(request.id).first { it?.state?.isFinished == true }
        }

        assertEquals(WorkInfo.State.SUCCEEDED, finished?.state)
        val copy = players.getPlayerById(player.id).image.orEmpty()
        assertTrue(copy, copy.startsWith("file://"))
        assertTrue(File(copy.removePrefix("file://")).exists())
        assertFalse(orphan.exists())
    }

    /** A content:// link to an image, like the ones the app kept to the gallery's files. */
    private fun galleryLink(): String {
        val file = File(context.cacheDir, "gallery.png")
        file.outputStream().use {
            Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888)
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        val authority = context.getString(R.string.file_provider_authority)
        return FileProvider.getUriForFile(context, authority, file).toString()
    }
}
