package com.mobileci.build

import com.mobileci.artifact.ArtifactManager
import com.mobileci.data.entity.BuildEntity
import com.mobileci.data.repository.BuildRepository
import com.mobileci.data.repository.ProjectRepository
import com.mobileci.notification.MobileCINotificationManager
import com.mobileci.workflow.WorkflowParser
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BuildQueue @Inject constructor(
    private val buildRepository: BuildRepository,
    private val projectRepository: ProjectRepository,
    private val workflowParser: WorkflowParser,
    private val buildRunner: BuildRunner,
    private val artifactManager: ArtifactManager,
    private val notificationManager: MobileCINotificationManager,
    private val retryManager: RetryManager
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val _currentBuildId = MutableStateFlow<Long?>(null)
    val currentBuildId: StateFlow<Long?> = _currentBuildId.asStateFlow()

    private val _buildLogs = MutableStateFlow<Map<Long, List<String>>>(emptyMap())
    val buildLogs: StateFlow<Map<Long, List<String>>> = _buildLogs.asStateFlow()

    private var processingJob: Job? = null
    private val queueLock = Object()

    fun enqueue(buildId: Long) {
        scope.launch {
            processNext()
        }
    }

    fun startProcessing() {
        if (processingJob?.isActive == true) return
        processingJob = scope.launch {
            // Check for any queued builds on startup
            processNext()
        }
    }

    fun stopProcessing() {
        processingJob?.cancel()
    }

    private suspend fun processNext() {
        synchronized(queueLock) {
            if (_currentBuildId.value != null) return
        }

        val queued = buildRepository.getQueuedBuilds().first()
        if (queued.isEmpty()) return

        val next = queued.first()
        executeBuild(next)
    }

    private suspend fun executeBuild(build: BuildEntity) {
        synchronized(queueLock) {
            _currentBuildId.value = build.id
        }

        val startTime = System.currentTimeMillis()
        val project = projectRepository.getProjectById(build.projectId)

        if (project == null) {
            buildRepository.updateBuildStatus(
                buildId = build.id,
                status = "FAILED",
                exitCode = -1,
                finishedAt = System.currentTimeMillis(),
                durationMs = 0L,
                errorMessage = "Project not found"
            )
            _currentBuildId.value = null
            return
        }

        buildRepository.updateBuildStatusOnly(build.id, "RUNNING")
        notificationManager.showBuildProgress(build.id, build.buildNumber, project.name)

        appendLog(build.id, "=== MobileCI Build #${build.buildNumber} ===\n")
        appendLog(build.id, "Project: ${project.name}\n")
        appendLog(build.id, "Command: ${build.command}\n")
        appendLog(build.id, "Working Dir: ${project.path}\n\n")

        var exitCode = 0
        var errorMessage = ""

        try {
            buildRunner.runCommand(
                command = build.command,
                workingDir = project.path,
                buildId = build.id
            ).collect { line ->
                appendLog(build.id, line)
            }
            exitCode = buildRunner.getLastExitCode()
        } catch (e: Exception) {
            exitCode = 1
            errorMessage = e.message ?: "Unknown error"
            appendLog(build.id, "ERROR: $errorMessage\n")
        }

        val finishedAt = System.currentTimeMillis()
        val durationMs = finishedAt - startTime

        val shouldRetry = exitCode != 0 &&
                retryManager.shouldRetry(build.retryCount, build.maxRetries)

        if (shouldRetry) {
            appendLog(build.id, "\nBuild failed. Scheduling retry ${build.retryCount + 1}/${build.maxRetries}...\n")
            val retryBuild = build.copy(
                id = 0,
                buildNumber = buildRepository.getNextBuildNumber(build.projectId),
                status = "QUEUED",
                retryCount = build.retryCount + 1,
                startedAt = System.currentTimeMillis()
            )
            buildRepository.updateBuildStatus(
                buildId = build.id,
                status = "FAILED",
                exitCode = exitCode,
                finishedAt = finishedAt,
                durationMs = durationMs,
                errorMessage = "Will retry (${build.retryCount + 1}/${build.maxRetries})"
            )
            buildRepository.insertBuild(retryBuild)
        } else {
            val finalStatus = if (exitCode == 0) "SUCCESS" else "FAILED"
            buildRepository.updateBuildStatus(
                buildId = build.id,
                status = finalStatus,
                exitCode = exitCode,
                finishedAt = finishedAt,
                durationMs = durationMs,
                errorMessage = errorMessage
            )
            projectRepository.updateLastBuildStatus(build.projectId, finalStatus)

            // Scan artifacts
            if (exitCode == 0) {
                scope.launch {
                    artifactManager.scanAndSave(project.path, build.id, build.projectId)
                }
            }

            // Send notification
            if (exitCode == 0) {
                notificationManager.showBuildSuccess(build.id, build.buildNumber, project.name)
            } else {
                notificationManager.showBuildFailure(build.id, build.buildNumber, project.name, errorMessage)
            }
        }

        synchronized(queueLock) {
            _currentBuildId.value = null
        }

        // Process next in queue
        processNext()
    }

    private fun appendLog(buildId: Long, line: String) {
        val current = _buildLogs.value.toMutableMap()
        val lines = current.getOrDefault(buildId, emptyList()).toMutableList()
        lines.add(line)
        current[buildId] = lines
        _buildLogs.value = current
    }

    fun getLogsForBuild(buildId: Long): List<String> {
        return _buildLogs.value[buildId] ?: emptyList()
    }

    fun clearLogs(buildId: Long) {
        val current = _buildLogs.value.toMutableMap()
        current.remove(buildId)
        _buildLogs.value = current
    }
}