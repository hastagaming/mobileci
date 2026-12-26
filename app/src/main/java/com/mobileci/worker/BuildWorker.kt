package com.mobileci.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.mobileci.build.BuildQueue
import com.mobileci.data.repository.BuildRepository
import com.mobileci.workflow.WorkflowEngine
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class BuildWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val workflowEngine: WorkflowEngine,
    private val buildQueue: BuildQueue,
    private val buildRepository: BuildRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val projectId = inputData.getLong(KEY_PROJECT_ID, -1L)
            val workflowContent = inputData.getString(KEY_WORKFLOW_CONTENT) ?: return Result.failure()
            val trigger = inputData.getString(KEY_TRIGGER) ?: "MANUAL"

            if (projectId == -1L) return Result.failure()

            workflowEngine.triggerWorkflow(
                projectId = projectId,
                workflowContent = workflowContent,
                trigger = trigger
            )

            Result.success()
        } catch (e: Exception) {
            android.util.Log.e("BuildWorker", "Build worker failed", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val KEY_PROJECT_ID = "projectId"
        const val KEY_WORKFLOW_CONTENT = "workflowContent"
        const val KEY_TRIGGER = "trigger"

        fun buildRequest(
            projectId: Long,
            workflowContent: String,
            trigger: String = "MANUAL"
        ): OneTimeWorkRequest {
            val data = workDataOf(
                KEY_PROJECT_ID to projectId,
                KEY_WORKFLOW_CONTENT to workflowContent,
                KEY_TRIGGER to trigger
            )
            return OneTimeWorkRequestBuilder<BuildWorker>()
                .setInputData(data)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresBatteryNotLow(false)
                        .build()
                )
                .build()
        }
    }
}