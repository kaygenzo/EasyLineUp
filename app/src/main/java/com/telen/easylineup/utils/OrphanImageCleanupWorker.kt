/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.telen.easylineup.domain.usecases.DeleteOrphanImages
import timber.log.Timber
import java.util.concurrent.TimeUnit

/**
 * Once a day, deletes the stored photos nothing points at any more (see [DeleteOrphanImages]):
 * a replaced photo, a deleted player's or team's, or one an import preview stored and was then
 * cancelled. Never on a low battery.
 */
class OrphanImageCleanupWorker(
    context: Context,
    params: WorkerParameters,
    private val deleteOrphanImages: DeleteOrphanImages
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val deleted = deleteOrphanImages()
        Timber.d("Deleted %d orphan photos", deleted)
        Result.success()
    } catch (e: Exception) {
        Timber.w(e, "Could not delete the orphan photos")
        Result.retry()
    }

    companion object {
        private const val UNIQUE_NAME = "orphan-image-cleanup"

        /** Schedules the daily run; one already scheduled is kept as is. */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<OrphanImageCleanupWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
