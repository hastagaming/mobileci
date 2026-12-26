package com.mobileci.cache

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class CacheInfo(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val exists: Boolean
)

@Singleton
class CacheManager @Inject constructor(
    private val context: Context
) {
    private val gradleCache = GradleCache()
    private val mavenCache = MavenCache()
    private val cargoCache = CargoCache()
    private val npmCache = NpmCache()

    suspend fun getCacheInfoList(): List<CacheInfo> = withContext(Dispatchers.IO) {
        listOf(
            CacheInfo(
                name = "Gradle",
                path = gradleCache.getCachePath(),
                sizeBytes = gradleCache.getCacheSize(),
                exists = File(gradleCache.getCachePath()).exists()
            ),
            CacheInfo(
                name = "Maven",
                path = mavenCache.getCachePath(),
                sizeBytes = mavenCache.getCacheSize(),
                exists = File(mavenCache.getCachePath()).exists()
            ),
            CacheInfo(
                name = "Cargo",
                path = cargoCache.getCachePath(),
                sizeBytes = cargoCache.getCacheSize(),
                exists = File(cargoCache.getCachePath()).exists()
            ),
            CacheInfo(
                name = "NPM",
                path = npmCache.getCachePath(),
                sizeBytes = npmCache.getCacheSize(),
                exists = File(npmCache.getCachePath()).exists()
            )
        )
    }

    suspend fun clearCache(name: String): Boolean = withContext(Dispatchers.IO) {
        when (name.lowercase()) {
            "gradle" -> gradleCache.clear()
            "maven" -> mavenCache.clear()
            "cargo" -> cargoCache.clear()
            "npm" -> npmCache.clear()
            else -> false
        }
    }

    suspend fun clearAllCaches(): Boolean = withContext(Dispatchers.IO) {
        gradleCache.clear()
        mavenCache.clear()
        cargoCache.clear()
        npmCache.clear()
        true
    }

    suspend fun getTotalCacheSize(): Long = withContext(Dispatchers.IO) {
        listOf(
            gradleCache.getCacheSize(),
            mavenCache.getCacheSize(),
            cargoCache.getCacheSize(),
            npmCache.getCacheSize()
        ).sum()
    }

    fun formatSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${"%.1f".format(bytes / (1024.0 * 1024.0))} MB"
            else -> "${"%.2f".format(bytes / (1024.0 * 1024.0 * 1024.0))} GB"
        }
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    inner class GradleCache : com.mobileci.cache.GradleCache()
    inner class MavenCache : com.mobileci.cache.MavenCache()
    inner class CargoCache : com.mobileci.cache.CargoCache()
    inner class NpmCache : com.mobileci.cache.NpmCache()
}