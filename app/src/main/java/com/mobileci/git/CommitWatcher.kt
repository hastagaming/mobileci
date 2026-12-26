package com.mobileci.git

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class CommitInfo(
    val hash: String,
    val shortHash: String,
    val message: String,
    val author: String,
    val timestamp: Long,
    val branch: String
)

@Singleton
class CommitWatcher @Inject constructor() {

    suspend fun getRecentCommits(
        projectPath: String,
        count: Int = 10
    ): List<CommitInfo> = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder(
                "git", "log",
                "--format=%H|%h|%s|%an|%ct",
                "-$count"
            )
                .directory(File(projectPath))
                .redirectErrorStream(true)
                .start()

            val output = process.inputStream.bufferedReader().readText()
            process.waitFor()

            val branch = getCurrentBranch(projectPath)

            output.lines()
                .filter { it.isNotBlank() }
                .mapNotNull { line ->
                    val parts = line.split("|")
                    if (parts.size >= 5) {
                        CommitInfo(
                            hash = parts[0],
                            shortHash = parts[1],
                            message = parts[2],
                            author = parts[3],
                            timestamp = parts[4].toLongOrNull()?.times(1000L) ?: 0L,
                            branch = branch
                        )
                    } else null
                }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getCurrentBranch(projectPath: String): String = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("git", "rev-parse", "--abbrev-ref", "HEAD")
                .directory(File(projectPath))
                .redirectErrorStream(true)
                .start()
            val branch = process.inputStream.bufferedReader().readText().trim()
            process.waitFor()
            branch
        } catch (e: Exception) {
            "unknown"
        }
    }

    suspend fun isGitRepository(projectPath: String): Boolean = withContext(Dispatchers.IO) {
        File(projectPath, ".git").exists()
    }

    suspend fun getStatus(projectPath: String): String = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("git", "status", "--short")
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

    suspend fun getRemoteUrl(projectPath: String): String = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("git", "remote", "get-url", "origin")
                .directory(File(projectPath))
                .redirectErrorStream(true)
                .start()
            val url = process.inputStream.bufferedReader().readText().trim()
            process.waitFor()
            url
        } catch (e: Exception) {
            ""
        }
    }
}