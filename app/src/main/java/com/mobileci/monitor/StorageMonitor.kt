package com.mobileci.monitor

import android.os.Environment
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class StorageInfo(
    val totalBytes: Long,
    val availableBytes: Long,
    val usedBytes: Long,
    val usagePercent: Float,
    val path: String
)

@Singleton
class StorageMonitor @Inject constructor() {

    fun getStorageInfoFlow(intervalMs: Long = 5000L): Flow<StorageInfo> = flow {
        while (true) {
            emit(getInternalStorageInfo())
            kotlinx.coroutines.delay(intervalMs)
        }
    }.flowOn(Dispatchers.IO)

    fun getInternalStorageInfo(): StorageInfo {
        return getStorageInfo(Environment.getDataDirectory())
    }

    fun getExternalStorageInfo(): StorageInfo? {
        val externalDir = Environment.getExternalStorageDirectory()
        return if (externalDir.exists()) getStorageInfo(externalDir) else null
    }

    fun getStorageInfoForPath(path: String): StorageInfo {
        return getStorageInfo(File(path))
    }

    private fun getStorageInfo(dir: File): StorageInfo {
        return try {
            val stat = StatFs(dir.absolutePath)
            val total = stat.totalBytes
            val available = stat.availableBytes
            val used = total - available
            val usagePercent = if (total > 0) (used.toFloat() / total.toFloat()) * 100f else 0f

            StorageInfo(
                totalBytes = total,
                availableBytes = available,
                usedBytes = used,
                usagePercent = usagePercent.coerceIn(0f, 100f),
                path = dir.absolutePath
            )
        } catch (e: Exception) {
            StorageInfo(0, 0, 0, 0f, dir.absolutePath)
        }
    }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${"%.1f".format(bytes / (1024.0 * 1024.0))} MB"
            else -> "${"%.2f".format(bytes / (1024.0 * 1024.0 * 1024.0))} GB"
        }
    }
}