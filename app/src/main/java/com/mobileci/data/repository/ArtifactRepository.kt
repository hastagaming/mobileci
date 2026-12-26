package com.mobileci.data.repository

import com.mobileci.data.database.ArtifactDao
import com.mobileci.data.entity.ArtifactEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ArtifactRepository @Inject constructor(
    private val artifactDao: ArtifactDao
) {
    fun getAllArtifacts(): Flow<List<ArtifactEntity>> = artifactDao.getAllArtifacts()

    fun getArtifactsForProject(projectId: Long): Flow<List<ArtifactEntity>> =
        artifactDao.getArtifactsForProject(projectId)

    fun getArtifactsForBuild(buildId: Long): Flow<List<ArtifactEntity>> =
        artifactDao.getArtifactsForBuild(buildId)

    fun getArtifactsByType(type: String): Flow<List<ArtifactEntity>> =
        artifactDao.getArtifactsByType(type)

    fun getInstallableArtifacts(): Flow<List<ArtifactEntity>> =
        artifactDao.getInstallableArtifacts()

    suspend fun getArtifactById(id: Long): ArtifactEntity? = artifactDao.getArtifactById(id)

    suspend fun insertArtifact(artifact: ArtifactEntity): Long =
        artifactDao.insertArtifact(artifact)

    suspend fun insertArtifacts(artifacts: List<ArtifactEntity>) =
        artifactDao.insertArtifacts(artifacts)

    suspend fun deleteArtifact(artifact: ArtifactEntity) = artifactDao.deleteArtifact(artifact)

    suspend fun getTotalSizeForProject(projectId: Long): Long =
        artifactDao.getTotalSizeForProject(projectId) ?: 0L

    suspend fun getArtifactCountForProject(projectId: Long): Int =
        artifactDao.getArtifactCountForProject(projectId)
}