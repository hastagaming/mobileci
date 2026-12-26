package com.mobileci.build

import com.mobileci.data.entity.BuildEntity
import com.mobileci.data.entity.ProjectEntity
import com.mobileci.data.repository.ArtifactRepository
import com.mobileci.data.repository.BuildRepository
import com.mobileci.data.repository.ProjectRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

data class BuildSummary(
    val totalBuilds: Int,
    val successBuilds: Int,
    val failedBuilds: Int,
    val successRate: Float,
    val recentBuilds: List<BuildEntity>
)

@Singleton
class BuildHistory @Inject constructor(
    private val buildRepository: BuildRepository,
    private val projectRepository: ProjectRepository,
    private val artifactRepository: ArtifactRepository
) {
    fun getRecentBuilds(limit: Int = 20): Flow<List<BuildEntity>> =
        buildRepository.getRecentBuilds(limit)

    fun getBuildsForProject(projectId: Long): Flow<List<BuildEntity>> =
        buildRepository.getBuildsForProject(projectId)

    suspend fun getBuildSummary(): BuildSummary {
        val total = buildRepository.getTotalBuilds()
        val success = buildRepository.getTotalSuccessBuilds()
        val failed = buildRepository.getTotalFailedBuilds()
        val successRate = if (total > 0) success.toFloat() / total.toFloat() else 0f
        val recent = buildRepository.getRecentBuilds(10)

        return BuildSummary(
            totalBuilds = total,
            successBuilds = success,
            failedBuilds = failed,
            successRate = successRate,
            recentBuilds = emptyList() // populated by caller via flow
        )
    }

    suspend fun deleteBuild(build: BuildEntity) {
        buildRepository.deleteBuild(build)
    }

    suspend fun getProjectForBuild(build: BuildEntity): ProjectEntity? {
        return projectRepository.getProjectById(build.projectId)
    }
}