package com.mobileci.monitor

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

data class MemoryInfo(
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val usedRamBytes: Long,
    val usagePercent: Float,
    val isLowMemory: Boolean
)

@Singleton
class MemoryMonitor @Inject constructor(
    private val context: Context
) {
    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    fun getMemoryInfoFlow(intervalMs: Long = 2000L): Flow<MemoryInfo> = flow {
        while (true) {
            emit(getMemoryInfo())
            kotlinx.coroutines.delay(intervalMs)
        }
    }.flowOn(Dispatchers.IO)

    fun getMemoryInfo(): MemoryInfo {
        val info = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(info)

        val total = info.totalMem
        val available = info.availMem
        val used = total - available
        val usagePercent = if (total > 0) (used.toFloat() / total.toFloat()) * 100f else 0f

        return MemoryInfo(
            totalRamBytes = total,
            availableRamBytes = available,
            usedRamBytes = used,
            usagePercent = usagePercent.coerceIn(0f, 100f),
            isLowMemory = info.lowMemory
        )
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