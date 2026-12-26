package com.mobileci.monitor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CpuMonitor @Inject constructor() {

    private var prevIdleTime = 0L
    private var prevTotalTime = 0L

    fun getCpuUsageFlow(intervalMs: Long = 2000L): Flow<Float> = flow {
        while (true) {
            emit(getCpuUsage())
            kotlinx.coroutines.delay(intervalMs)
        }
    }.flowOn(Dispatchers.IO)

    fun getCpuUsage(): Float {
        return try {
            val stat = File("/proc/stat").readLines().firstOrNull { it.startsWith("cpu ") }
                ?: return 0f

            val values = stat.trim().split("\\s+".toRegex()).drop(1).map { it.toLong() }
            val idle = values.getOrElse(3) { 0L } + values.getOrElse(4) { 0L }
            val total = values.sum()

            val diffIdle = idle - prevIdleTime
            val diffTotal = total - prevTotalTime

            prevIdleTime = idle
            prevTotalTime = total

            if (diffTotal == 0L) return 0f

            val usage = ((diffTotal - diffIdle).toFloat() / diffTotal.toFloat()) * 100f
            usage.coerceIn(0f, 100f)
        } catch (e: Exception) {
            0f
        }
    }

    fun getCpuCoreCount(): Int {
        return try {
            File("/sys/devices/system/cpu").listFiles()
                ?.count { it.name.matches(Regex("cpu[0-9]+")) }
                ?: Runtime.getRuntime().availableProcessors()
        } catch (e: Exception) {
            Runtime.getRuntime().availableProcessors()
        }
    }

    fun getCpuFrequency(core: Int = 0): Long {
        return try {
            val file = File("/sys/devices/system/cpu/cpu$core/cpufreq/scaling_cur_freq")
            if (file.exists()) file.readText().trim().toLong() / 1000L // Convert to MHz
            else 0L
        } catch (e: Exception) {
            0L
        }
    }
}