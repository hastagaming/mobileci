package com.mobileci.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.mobileci.git.GitMonitor
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class GitWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val gitMonitor: GitMonitor
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            gitMonitor.startMonitoring(intervalMs = 30_000L)
            Result.success()
        } catch (e: Exception) {
            android.util.Log.e("GitWorker", "Git worker failed", e)
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "mobileci_git_worker"

        fun buildPeriodicRequest(): PeriodicWorkRequest {
            return PeriodicWorkRequestBuilder<GitWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                        .build()
                )
                .build()
        }
    }
}