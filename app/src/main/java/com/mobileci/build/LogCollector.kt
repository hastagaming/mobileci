package com.mobileci.build

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LogCollector @Inject constructor(
    private val context: Context
) {
    private val logsDir: File by lazy {
        File(context.filesDir, "logs").also { it.mkdirs() }
    }

    fun getLogFile(buildId: Long): File {
        return File(logsDir, "build_$buildId.log")
    }

    suspend fun readLog(buildId: Long): String = withContext(Dispatchers.IO) {
        val file = getLogFile(buildId)
        if (file.exists()) file.readText() else ""
    }

    suspend fun readLogLines(buildId: Long): List<String> = withContext(Dispatchers.IO) {
        val file = getLogFile(buildId)
        if (file.exists()) file.readLines() else emptyList()
    }

    suspend fun appendLog(buildId: Long, text: String) = withContext(Dispatchers.IO) {
        val file = getLogFile(buildId)
        file.appendText(text)
    }

    suspend fun deleteLog(buildId: Long) = withContext(Dispatchers.IO) {
        getLogFile(buildId).delete()
    }

    suspend fun getLogSize(buildId: Long): Long = withContext(Dispatchers.IO) {
        getLogFile(buildId).length()
    }

    suspend fun clearOldLogs(keepCount: Int = 50) = withContext(Dispatchers.IO) {
        val logFiles = logsDir.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?: return@withContext

        logFiles.drop(keepCount).forEach { it.delete() }
    }

    fun getLogsDir(): File = logsDir

    suspend fun getAllLogFiles(): List<File> = withContext(Dispatchers.IO) {
        logsDir.listFiles()?.toList() ?: emptyList()
    }
}