package com.mobileci.data.database

import androidx.room.*
import com.mobileci.data.entity.WorkflowEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkflowDao {

    @Query("SELECT * FROM workflows WHERE project_id = :projectId")
    fun getWorkflowsForProject(projectId: Long): Flow<List<WorkflowEntity>>

    @Query("SELECT * FROM workflows WHERE project_id = :projectId AND is_active = 1")
    suspend fun getActiveWorkflowsForProject(projectId: Long): List<WorkflowEntity>

    @Query("SELECT * FROM workflows WHERE id = :id")
    suspend fun getWorkflowById(id: Long): WorkflowEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkflow(workflow: WorkflowEntity): Long

    @Update
    suspend fun updateWorkflow(workflow: WorkflowEntity)

    @Delete
    suspend fun deleteWorkflow(workflow: WorkflowEntity)

    @Query("DELETE FROM workflows WHERE project_id = :projectId")
    suspend fun deleteWorkflowsForProject(projectId: Long)

    @Query("UPDATE workflows SET is_active = :isActive WHERE id = :workflowId")
    suspend fun setWorkflowActive(workflowId: Long, isActive: Boolean)

    @Query("UPDATE workflows SET raw_content = :content, updated_at = :updatedAt WHERE id = :workflowId")
    suspend fun updateWorkflowContent(workflowId: Long, content: String, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT * FROM workflows WHERE is_active = 1")
    fun getAllActiveWorkflows(): Flow<List<WorkflowEntity>>
}