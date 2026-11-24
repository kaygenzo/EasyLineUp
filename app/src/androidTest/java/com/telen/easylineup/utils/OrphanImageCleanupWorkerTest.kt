/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkInfo
import androidx.work.WorkManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrphanImageCleanupWorkerTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun theDailyCleanupIsScheduledOnceAtStart() {
        // The app already scheduled it starting up; scheduling again keeps that one.
        OrphanImageCleanupWorker.schedule(context)

        val scheduled = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork("orphan-image-cleanup").get()
            .filter { !it.state.isFinished }
        assertEquals(1, scheduled.size)
        // Its first run may be on its way already.
        assertTrue(
            scheduled.single().state in setOf(WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING)
        )
    }
}
