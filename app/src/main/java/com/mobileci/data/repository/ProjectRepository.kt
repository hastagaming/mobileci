package com.mobileci.data.repository

import com.mobileci.data.database.ProjectDao
import com.mobileci.data.entity.ProjectEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProjectRepository @Inject constructor(
    private val projectDao: ProjectDao
) {
    fun getAllProjects(): Flow<List<ProjectEntity>> = projectDao.getAllProjects()

    fun getProjectByIdFlow(id: Long): Flow<ProjectEntity?> = projectDao.getProjectByIdFlow(id)

    suspend fun getProjectById(id: Long): ProjectEntity? = projectDao.getProjectById(id)

    fun searchProjects(query: String): Flow<List<ProjectEntity>> = projectDao.searchProjects(query)

    fun getAutoBuildProjects(): Flow<List<ProjectEntity>> = projectDao.getAutoBuildProjects()

    suspend fun addProject(project: ProjectEntity): Long = projectDao.insertProject(project)

    suspend fun updateProject(project: ProjectEntity) = projectDao.updateProject(project)

    suspend fun deleteProject(project: ProjectEntity) = projectDao.deleteProject(project)

    suspend fun deleteProjectById(id: Long) = projectDao.deleteProjectById(id)

    suspend fun updateLastBuildStatus(projectId: Long, status: String) {
        projectDao.updateLastBuildStatus(projectId, status, System.currentTimeMillis())
    }

    suspend fun getProjectCount(): Int = projectDao.getProjectCount()
}