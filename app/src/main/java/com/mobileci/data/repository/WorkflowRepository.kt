package com.mobileci.data.repository

import com.mobileci.data.database.WorkflowDao
import com.mobileci.data.entity.WorkflowEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkflowRepository @Inject constructor(
    private val workflowDao: WorkflowDao
) {
    fun getWorkflowsForProject(projectId: Long): Flow<List<WorkflowEntity>> =
        workflowDao.getWorkflowsForProject(projectId)

    fun getAllActiveWorkflows(): Flow<List<WorkflowEntity>> =
        workflowDao.getAllActiveWorkflows()

    suspend fun getActiveWorkflowsForProject(projectId: Long): List<WorkflowEntity> =
        workflowDao.getActiveWorkflowsForProject(projectId)

    suspend fun getWorkflowById(id: Long): WorkflowEntity? = workflowDao.getWorkflowById(id)

    suspend fun insertWorkflow(workflow: WorkflowEntity): Long =
        workflowDao.insertWorkflow(workflow)

    suspend fun updateWorkflow(workflow: WorkflowEntity) = workflowDao.updateWorkflow(workflow)

    suspend fun deleteWorkflow(workflow: WorkflowEntity) = workflowDao.deleteWorkflow(workflow)

    suspend fun updateWorkflowContent(workflowId: Long, content: String) =
        workflowDao.updateWorkflowContent(workflowId, content)

    suspend fun setWorkflowActive(workflowId: Long, isActive: Boolean) =
        workflowDao.setWorkflowActive(workflowId, isActive)
}