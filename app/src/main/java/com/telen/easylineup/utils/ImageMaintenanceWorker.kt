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
import com.telen.easylineup.domain.usecases.CopyGalleryImages
import com.telen.easylineup.domain.usecases.DeleteOrphanImages
import com.telen.easylineup.domain.usecases.runCatchingCancellable
import timber.log.Timber
import java.util.concurrent.TimeUnit

/**
 * Once a day, copies in the photos still linked to the gallery (see [CopyGalleryImages]), then
 * deletes the stored ones nothing points at any more (see [DeleteOrphanImages]): a replaced
 * photo, a deleted player's or team's, or one an import preview stored and was then cancelled.
 * Never on a low battery.
 */
class ImageMaintenanceWorker(
    context: Context,
    params: WorkerParameters,
    private val copyGalleryImages: CopyGalleryImages,
    private val deleteOrphanImages: DeleteOrphanImages
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = runCatchingCancellable {
        Timber.d("Copied %d gallery photos", copyGalleryImages())
        Timber.d("Deleted %d orphan photos", deleteOrphanImages())
    }.fold(
        onSuccess = { Result.success() },
        onFailure = {
            Timber.w(it, "Photo maintenance failed")
            Result.retry()
        }
    )

    companion object {
        private const val UNIQUE_NAME = "image-maintenance"

        /** Schedules the daily run; one already scheduled is kept as is. */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ImageMaintenanceWorker>(1, TimeUnit.DAYS)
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
