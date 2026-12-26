package com.mobileci.data.database

import androidx.room.*
import com.mobileci.data.entity.BuildEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BuildDao {

    @Query("SELECT * FROM builds WHERE project_id = :projectId ORDER BY build_number DESC")
    fun getBuildsForProject(projectId: Long): Flow<List<BuildEntity>>

    @Query("SELECT * FROM builds ORDER BY started_at DESC LIMIT :limit")
    fun getRecentBuilds(limit: Int = 50): Flow<List<BuildEntity>>

    @Query("SELECT * FROM builds WHERE id = :id")
    suspend fun getBuildById(id: Long): BuildEntity?

    @Query("SELECT * FROM builds WHERE id = :id")
    fun getBuildByIdFlow(id: Long): Flow<BuildEntity?>

    @Query("SELECT * FROM builds WHERE status = 'QUEUED' ORDER BY started_at ASC")
    fun getQueuedBuilds(): Flow<List<BuildEntity>>

    @Query("SELECT * FROM builds WHERE status = 'RUNNING'")
    suspend fun getRunningBuilds(): List<BuildEntity>

    @Query("SELECT MAX(build_number) FROM builds WHERE project_id = :projectId")
    suspend fun getLastBuildNumber(projectId: Long): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBuild(build: BuildEntity): Long

    @Update
    suspend fun updateBuild(build: BuildEntity)

    @Query("""
        UPDATE builds 
        SET status = :status, 
            exit_code = :exitCode, 
            finished_at = :finishedAt, 
            duration_ms = :durationMs,
            error_message = :errorMessage
        WHERE id = :buildId
    """)
    suspend fun updateBuildStatus(
        buildId: Long,
        status: String,
        exitCode: Int,
        finishedAt: Long,
        durationMs: Long,
        errorMessage: String = ""
    )

    @Query("UPDATE builds SET status = :status WHERE id = :buildId")
    suspend fun updateBuildStatusOnly(buildId: Long, status: String)

    @Delete
    suspend fun deleteBuild(build: BuildEntity)

    @Query("DELETE FROM builds WHERE project_id = :projectId")
    suspend fun deleteBuildsForProject(projectId: Long)

    @Query("SELECT COUNT(*) FROM builds WHERE project_id = :projectId AND status = :status")
    suspend fun countBuildsByStatus(projectId: Long, status: String): Int

    @Query("SELECT COUNT(*) FROM builds WHERE status = 'SUCCESS'")
    suspend fun getTotalSuccessBuilds(): Int

    @Query("SELECT COUNT(*) FROM builds WHERE status = 'FAILED'")
    suspend fun getTotalFailedBuilds(): Int

    @Query("SELECT COUNT(*) FROM builds")
    suspend fun getTotalBuilds(): Int

    @Query("SELECT * FROM builds WHERE project_id = :projectId ORDER BY started_at DESC LIMIT 1")
    suspend fun getLatestBuildForProject(projectId: Long): BuildEntity?
}