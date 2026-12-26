package com.mobileci.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.mobileci.build.BuildQueue
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class QueueWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val buildQueue: BuildQueue
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            buildQueue.startProcessing()
            Result.success()
        } catch (e: Exception) {
            android.util.Log.e("QueueWorker", "Queue worker failed", e)
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "mobileci_queue_worker"

        fun buildPeriodicRequest(): PeriodicWorkRequest {
            return PeriodicWorkRequestBuilder<QueueWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                        .build()
                )
                .build()
        }
    }
}