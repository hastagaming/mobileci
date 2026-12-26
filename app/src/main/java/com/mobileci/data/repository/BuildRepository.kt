package com.mobileci.data.repository

import com.mobileci.data.database.BuildDao
import com.mobileci.data.entity.BuildEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BuildRepository @Inject constructor(
    private val buildDao: BuildDao
) {
    fun getBuildsForProject(projectId: Long): Flow<List<BuildEntity>> =
        buildDao.getBuildsForProject(projectId)

    fun getRecentBuilds(limit: Int = 50): Flow<List<BuildEntity>> =
        buildDao.getRecentBuilds(limit)

    fun getQueuedBuilds(): Flow<List<BuildEntity>> = buildDao.getQueuedBuilds()

    fun getBuildByIdFlow(id: Long): Flow<BuildEntity?> = buildDao.getBuildByIdFlow(id)

    suspend fun getBuildById(id: Long): BuildEntity? = buildDao.getBuildById(id)

    suspend fun getRunningBuilds(): List<BuildEntity> = buildDao.getRunningBuilds()

    suspend fun insertBuild(build: BuildEntity): Long = buildDao.insertBuild(build)

    suspend fun updateBuild(build: BuildEntity) = buildDao.updateBuild(build)

    suspend fun updateBuildStatus(
        buildId: Long,
        status: String,
        exitCode: Int,
        finishedAt: Long,
        durationMs: Long,
        errorMessage: String = ""
    ) = buildDao.updateBuildStatus(buildId, status, exitCode, finishedAt, durationMs, errorMessage)

    suspend fun updateBuildStatusOnly(buildId: Long, status: String) =
        buildDao.updateBuildStatusOnly(buildId, status)

    suspend fun getNextBuildNumber(projectId: Long): Int {
        return (buildDao.getLastBuildNumber(projectId) ?: 0) + 1
    }

    suspend fun getLatestBuildForProject(projectId: Long): BuildEntity? =
        buildDao.getLatestBuildForProject(projectId)

    suspend fun getTotalSuccessBuilds(): Int = buildDao.getTotalSuccessBuilds()
    suspend fun getTotalFailedBuilds(): Int = buildDao.getTotalFailedBuilds()
    suspend fun getTotalBuilds(): Int = buildDao.getTotalBuilds()

    suspend fun deleteBuild(build: BuildEntity) = buildDao.deleteBuild(build)
}