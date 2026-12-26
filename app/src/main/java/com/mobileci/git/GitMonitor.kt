package com.mobileci.git

import android.content.Context
import com.mobileci.data.repository.ProjectRepository
import com.mobileci.workflow.WorkflowEngine
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GitMonitor @Inject constructor(
    private val context: Context,
    private val workflowEngine: WorkflowEngine,
    private val projectRepository: ProjectRepository
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val watchedProjects = mutableMapOf<Long, String>() // projectId -> last commit hash
    private var monitoringJob: Job? = null

    fun startMonitoring(intervalMs: Long = 30_000L) {
        if (monitoringJob?.isActive == true) return
        monitoringJob = scope.launch {
            while (isActive) {
                checkAllProjects()
                delay(intervalMs)
            }
        }
    }

    fun stopMonitoring() {
        monitoringJob?.cancel()
        monitoringJob = null
    }

    private suspend fun checkAllProjects() {
        val projects = projectRepository.getAllProjects().first()
        projects.filter { it.autoBuild }.forEach { project ->
            checkProject(project.id, project.path, project.gitBranch)
        }
    }

    private suspend fun checkProject(projectId: Long, projectPath: String, branch: String) {
        val currentHash = getCurrentCommitHash(projectPath, branch) ?: return
        val lastHash = watchedProjects[projectId]

        if (lastHash == null) {
            // First check — just record hash
            watchedProjects[projectId] = currentHash
            return
        }

        if (currentHash != lastHash) {
            watchedProjects[projectId] = currentHash
            val commitMessage = getCommitMessage(projectPath, currentHash)
            onNewCommit(projectId, currentHash, commitMessage)
        }
    }

    private suspend fun onNewCommit(projectId: Long, commitHash: String, commitMessage: String) {
        val project = projectRepository.getProjectById(projectId) ?: return
        val workflowFile = File(project.path, project.workflowPath)

        if (!workflowFile.exists()) {
            android.util.Log.w("GitMonitor", "Workflow file not found: ${workflowFile.path}")
            return
        }

        val workflowContent = workflowFile.readText()
        workflowEngine.triggerWorkflow(
            projectId = projectId,
            workflowContent = workflowContent,
            trigger = "GIT",
            commitHash = commitHash,
            commitMessage = commitMessage
        )
    }

    private suspend fun getCurrentCommitHash(projectPath: String, branch: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val process = ProcessBuilder("git", "rev-parse", "HEAD")
                    .directory(File(projectPath))
                    .redirectErrorStream(true)
                    .start()
                val output = process.inputStream.bufferedReader().readText().trim()
                process.waitFor()
                if (output.length == 40) output else null
            } catch (e: Exception) {
                null
            }
        }

    private suspend fun getCommitMessage(projectPath: String, hash: String): String =
        withContext(Dispatchers.IO) {
            try {
                val process = ProcessBuilder("git", "log", "--format=%s", "-1", hash)
                    .directory(File(projectPath))
                    .redirectErrorStream(true)
                    .start()
                val output = process.inputStream.bufferedReader().readText().trim()
                process.waitFor()
                output
            } catch (e: Exception) {
                ""
            }
        }

    suspend fun fetchLatest(projectPath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("git", "fetch", "--all")
                .directory(File(projectPath))
                .redirectErrorStream(true)
                .start()
            process.waitFor() == 0
        } catch (e: Exception) {
            false
        }
    }

    fun startWatchingProject(projectId: Long, lastKnownHash: String = "") {
        watchedProjects[projectId] = lastKnownHash
    }

    fun stopWatchingProject(projectId: Long) {
        watchedProjects.remove(projectId)
    }
}