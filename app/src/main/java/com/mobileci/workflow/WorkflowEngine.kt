package com.mobileci.workflow

import com.mobileci.build.BuildQueue
import com.mobileci.data.entity.BuildEntity
import com.mobileci.data.repository.BuildRepository
import com.mobileci.data.repository.ProjectRepository
import com.mobileci.runtime.ShellQuote
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkflowEngine @Inject constructor(
    private val workflowParser: WorkflowParser,
    private val buildQueue: BuildQueue,
    private val buildRepository: BuildRepository,
    private val projectRepository: ProjectRepository
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun triggerWorkflow(
        projectId: Long,
        workflowContent: String,
        trigger: String = "MANUAL",
        commitHash: String = "",
        commitMessage: String = ""
    ) {
        scope.launch {
            try {
                val project = projectRepository.getProjectById(projectId) ?: return@launch
                val workflow = workflowParser.parse(workflowContent)

                workflow.jobs.forEach { (jobName, job) ->
                    if (job.matrix.isEmpty()) {
                        enqueueBuild(
                            projectId = projectId,
                            workflowName = workflow.name,
                            jobName = jobName,
                            job = job,
                            trigger = trigger,
                            commitHash = commitHash,
                            commitMessage = commitMessage,
                            matrixKey = ""
                        )
                    } else {
                        // Expand matrix
                        val matrixCombinations = expandMatrix(job.matrix)
                        matrixCombinations.forEach { combination ->
                            val matrixKey = combination.entries.joinToString(",") { "${it.key}=${it.value}" }
                            enqueueBuild(
                                projectId = projectId,
                                workflowName = workflow.name,
                                jobName = jobName,
                                job = job,
                                trigger = trigger,
                                commitHash = commitHash,
                                commitMessage = commitMessage,
                                matrixKey = matrixKey,
                                extraEnv = combination
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("WorkflowEngine", "Error triggering workflow", e)
            }
        }
    }

    private suspend fun enqueueBuild(
        projectId: Long,
        workflowName: String,
        jobName: String,
        job: JobDefinition,
        trigger: String,
        commitHash: String,
        commitMessage: String,
        matrixKey: String,
        extraEnv: Map<String, String> = emptyMap()
    ) {
        val buildNumber = buildRepository.getNextBuildNumber(projectId)
        val command = buildCommandFromJob(job, extraEnv)

        val buildEntity = BuildEntity(
            projectId = projectId,
            buildNumber = buildNumber,
            status = "QUEUED",
            trigger = trigger,
            workflowName = workflowName,
            jobName = jobName,
            command = command,
            maxRetries = job.maxRetries,
            commitHash = commitHash,
            commitMessage = commitMessage,
            matrixKey = matrixKey
        )

        val buildId = buildRepository.insertBuild(buildEntity)
        buildQueue.enqueue(buildId)
    }

    private fun buildCommandFromJob(
        job: JobDefinition,
        extraEnv: Map<String, String>
    ): String {
        val exports = (job.env + extraEnv).entries.joinToString("") { entry ->
            val key = ShellQuote.safeKey(entry.key)
            val value = ShellQuote.quote(entry.value)

            "export $key=$value; "
        }

        val commands = job.steps
            .map { it.run }
            .filter { it.isNotBlank() }

        return exports + commands.joinToString(" && ")
    }

    private fun expandMatrix(matrix: Map<String, List<String>>): List<Map<String, String>> {
        if (matrix.isEmpty()) return listOf(emptyMap())

        val keys = matrix.keys.toList()
        val values = matrix.values.toList()

        fun combine(index: Int): List<Map<String, String>> {
            if (index == keys.size) return listOf(emptyMap())
            val rest = combine(index + 1)
            return values[index].flatMap { value ->
                rest.map { map ->
                    mapOf(keys[index] to value) + map
                }
            }
        }

        return combine(0)
    }

    fun startQueueProcessor() {
        buildQueue.startProcessing()
    }

    fun stopQueueProcessor() {
        buildQueue.stopProcessing()
    }
}