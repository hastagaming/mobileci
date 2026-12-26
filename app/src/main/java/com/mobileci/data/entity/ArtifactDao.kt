package com.mobileci.data.database

import androidx.room.*
import com.mobileci.data.entity.ArtifactEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ArtifactDao {

    @Query("SELECT * FROM artifacts WHERE build_id = :buildId ORDER BY created_at DESC")
    fun getArtifactsForBuild(buildId: Long): Flow<List<ArtifactEntity>>

    @Query("SELECT * FROM artifacts WHERE project_id = :projectId ORDER BY created_at DESC")
    fun getArtifactsForProject(projectId: Long): Flow<List<ArtifactEntity>>

    @Query("SELECT * FROM artifacts ORDER BY created_at DESC")
    fun getAllArtifacts(): Flow<List<ArtifactEntity>>

    @Query("SELECT * FROM artifacts WHERE id = :id")
    suspend fun getArtifactById(id: Long): ArtifactEntity?

    @Query("SELECT * FROM artifacts WHERE type = :type ORDER BY created_at DESC")
    fun getArtifactsByType(type: String): Flow<List<ArtifactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtifact(artifact: ArtifactEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtifacts(artifacts: List<ArtifactEntity>)

    @Delete
    suspend fun deleteArtifact(artifact: ArtifactEntity)

    @Query("DELETE FROM artifacts WHERE build_id = :buildId")
    suspend fun deleteArtifactsForBuild(buildId: Long)

    @Query("DELETE FROM artifacts WHERE project_id = :projectId")
    suspend fun deleteArtifactsForProject(projectId: Long)

    @Query("SELECT SUM(size_bytes) FROM artifacts WHERE project_id = :projectId")
    suspend fun getTotalSizeForProject(projectId: Long): Long?

    @Query("SELECT COUNT(*) FROM artifacts WHERE project_id = :projectId")
    suspend fun getArtifactCountForProject(projectId: Long): Int

    @Query("SELECT * FROM artifacts WHERE is_installable = 1 ORDER BY created_at DESC")
    fun getInstallableArtifacts(): Flow<List<ArtifactEntity>>
}