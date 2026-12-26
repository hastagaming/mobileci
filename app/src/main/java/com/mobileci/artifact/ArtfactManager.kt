package com.mobileci.artifact

import com.mobileci.data.entity.ArtifactEntity
import com.mobileci.data.repository.ArtifactRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ArtifactManager @Inject constructor(
    private val artifactScanner: ArtifactScanner,
    private val artifactRepository: ArtifactRepository,
    private val apkInstaller: ApkInstaller
) {
    suspend fun scanAndSave(
        projectPath: String,
        buildId: Long,
        projectId: Long
    ): List<ArtifactEntity> = withContext(Dispatchers.IO) {
        val scanned = artifactScanner.scanDirectory(projectPath)

        val entities = scanned.map { artifact ->
            ArtifactEntity(
                buildId = buildId,
                projectId = projectId,
                name = artifact.file.name,
                path = artifact.file.absolutePath,
                type = artifact.type,
                sizeBytes = artifact.sizeBytes,
                checksum = artifact.checksum,
                isInstallable = artifact.isInstallable,
                createdAt = artifact.file.lastModified()
            )
        }

        if (entities.isNotEmpty()) {
            artifactRepository.insertArtifacts(entities)
        }

        entities
    }

    suspend fun installApk(artifactId: Long): Boolean {
        val artifact = artifactRepository.getArtifactById(artifactId) ?: return false
        if (!artifact.isInstallable) return false
        return apkInstaller.install(artifact.path)
    }

    suspend fun deleteArtifact(artifactId: Long): Boolean {
        val artifact = artifactRepository.getArtifactById(artifactId) ?: return false
        val file = java.io.File(artifact.path)
        val deleted = file.delete()
        if (deleted) {
            artifactRepository.deleteArtifact(artifact)
        }
        return deleted
    }

    fun formatSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${"%.1f".format(bytes / (1024.0 * 1024.0))} MB"
            else -> "${"%.2f".format(bytes / (1024.0 * 1024.0 * 1024.0))} GB"
        }
    }
}